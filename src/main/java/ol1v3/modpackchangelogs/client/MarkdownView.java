package ol1v3.modpackchangelogs.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.FormattedCharSequence;
import ol1v3.modpackchangelogs.ModpackChangelogs;
import ol1v3.modpackchangelogs.markdown.Markdown;
import ol1v3.modpackchangelogs.markdown.Markdown.Block;
import ol1v3.modpackchangelogs.markdown.Markdown.Run;
import toni.lib.utils.VersionUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Markdown laid out for a column of a given width and drawn with the game's font: headings, wrapped paragraphs,
 * lists with their bullets or numbers, quotes with a bar, rules, code and pictures. Links are colored, underlined
 * under the mouse and report their URL for a click. The owner scrolls it: {@link #height()} is the full height and
 * {@link #draw} takes the scroll offset.
 */
public final class MarkdownView {
    private static final int LINE = 10, PARAGRAPH_GAP = 6, ITEM_GAP = 2, INDENT = 12, BULLET_SPACE = 10, QUOTE_INDENT = 9;
    private static final int MAX_PICTURE_HEIGHT = 260;

    /** A drawn line of text; {@code links} are its clickable spans, x relative to the line. */
    private record Line(int x, int y, float scale, FormattedCharSequence text, List<Span> links) {
    }

    private record Span(int x0, int x1, String url) {
    }

    /** A plain rectangle (rules, quote bars, code backgrounds, bullets). */
    private record Box(int x0, int y0, int x1, int y1, int color) {
    }

    private record Picture(int x, int y, int width, int height, String url, String link, RemoteImages.State state) {
    }

    private record Placed(String text, int x, int y, int color) {
    }

    private final Font font;
    private List<Block> blocks = List.of();
    private String source = null;
    private int laidOutWidth = -1;
    private Theme laidOutTheme;
    private final List<Line> lines = new ArrayList<>();
    private final List<Box> boxes = new ArrayList<>();
    private final List<Picture> pictures = new ArrayList<>();
    private final List<Placed> labels = new ArrayList<>();
    private int height;

    public MarkdownView(Font font) {
        this.font = font;
    }

    /** New text; laid out again on the next draw. Setting the same text again keeps the layout. */
    public void setText(String markdown) {
        if (markdown.equals(source)) return;
        source = markdown;
        try {
            blocks = Markdown.parse(markdown);
        } catch (Exception e) {
            ModpackChangelogs.LOG.warn("Could not read a changelog's markdown", e);
            blocks = List.of(new Markdown.Paragraph(List.of(new Run(markdown, false, false, false, false, null, -1)), 0));
        }
        laidOutWidth = -1;
    }

    public int height(int width, Theme theme) {
        layout(width, theme);
        return height;
    }

    // --- layout ---

    private void layout(int width, Theme theme) {
        boolean picturesChanged = false;
        for (Picture picture : pictures)
            if (RemoteImages.get(picture.url).state() != picture.state) picturesChanged = true;
        if (width == laidOutWidth && theme == laidOutTheme && !picturesChanged) return;
        laidOutWidth = width;
        laidOutTheme = theme;
        lines.clear();
        boxes.clear();
        pictures.clear();
        labels.clear();
        int y = 0;
        Block previous = null;
        for (Block block : blocks) {
            y += gapBefore(previous, block);
            y = place(block, y, width, theme);
            previous = block;
        }
        height = y;
    }

    private static int gapBefore(Block previous, Block block) {
        if (previous == null) return 0;
        if (block instanceof Markdown.Heading heading) return heading.level() <= 2 ? 12 : 9;
        if (block instanceof Markdown.Item && previous instanceof Markdown.Item) return ITEM_GAP;
        if (previous instanceof Markdown.Heading heading) return heading.level() == 1 ? 6 : 5;
        return PARAGRAPH_GAP;
    }

    private int place(Block block, int y, int width, Theme theme) {
        if (block instanceof Markdown.Heading heading) {
            float scale = heading.level() == 1 ? 2f : 1f;
            Style style = Style.EMPTY.withColor(TextColor.fromRgb(theme.heading() & 0xFFFFFF)).withBold(heading.level() >= 2);
            int color = heading.level() >= 3 ? theme.text() : theme.heading();
            if (heading.level() >= 3) style = style.withColor(TextColor.fromRgb(color & 0xFFFFFF));
            y = text(heading.runs(), style, 0, y, width, scale, theme);
            if (heading.level() == 2) {
                boxes.add(new Box(0, y + 2, width, y + 3, theme.rule()));
                y += 3;
            }
            return y;
        }
        if (block instanceof Markdown.Paragraph paragraph) {
            int x = quoteBars(paragraph.quote(), y, theme);
            int start = y;
            y = text(paragraph.runs(), base(theme, paragraph.quote()), x, y, width - x, 1f, theme);
            quoteBarsEnd(paragraph.quote(), start, y, theme);
            return y;
        }
        if (block instanceof Markdown.Item item) {
            int x = quoteBars(item.quote(), y, theme);
            int start = y;
            int indent = x + 3 + item.depth() * INDENT;
            if (item.number() >= 0) {
                String number = item.number() + ".";
                labels.add(new Placed(number, indent + BULLET_SPACE - 3 - font.width(number), y, theme.quiet()));
            } else if (item.depth() == 0) {
                boxes.add(new Box(indent + 1, y + 3, indent + 4, y + 6, theme.quiet()));
            } else {
                // inner bullets: an open square
                boxes.add(new Box(indent + 1, y + 3, indent + 4, y + 4, theme.quiet()));
                boxes.add(new Box(indent + 1, y + 5, indent + 4, y + 6, theme.quiet()));
                boxes.add(new Box(indent + 1, y + 4, indent + 2, y + 5, theme.quiet()));
                boxes.add(new Box(indent + 3, y + 4, indent + 4, y + 5, theme.quiet()));
            }
            int textX = indent + BULLET_SPACE;
            y = text(item.runs(), base(theme, item.quote()), textX, y, width - textX, 1f, theme);
            quoteBarsEnd(item.quote(), start, y, theme);
            return y;
        }
        if (block instanceof Markdown.Rule) {
            boxes.add(new Box(0, y + 2, width, y + 3, theme.rule()));
            return y + 5;
        }
        if (block instanceof Markdown.Code code) {
            int top = y;
            y += 4;
            for (String line : code.lines()) {
                FormattedCharSequence text = FormattedCharSequence.forward(font.plainSubstrByWidth(line, width - 10),
                    Style.EMPTY.withColor(TextColor.fromRgb(theme.codeText() & 0xFFFFFF)));
                lines.add(new Line(5, y, 1f, text, List.of()));
                y += LINE;
            }
            y += 3;
            boxes.add(0, new Box(0, top, width, y, theme.codeBack()));
            return y;
        }
        if (block instanceof Markdown.Image image) {
            RemoteImages.Picture picture = RemoteImages.get(image.url());
            int w, h;
            if (picture.state() == RemoteImages.State.READY) {
                w = Math.min(width, picture.width());
                h = Math.round((float) w * picture.height() / Math.max(1, picture.width()));
                if (h > MAX_PICTURE_HEIGHT) {
                    h = MAX_PICTURE_HEIGHT;
                    w = Math.round((float) h * picture.width() / Math.max(1, picture.height()));
                }
            } else if (picture.state() == RemoteImages.State.FAILED) {
                w = width;
                h = 20;
            } else {
                w = Math.min(width, 320);
                h = w * 9 / 16;
            }
            pictures.add(new Picture((width - w) / 2, y, w, h, image.url(), image.link(), picture.state()));
            return y + h;
        }
        return y;
    }

    private Style base(Theme theme, int quote) {
        return Style.EMPTY.withColor(TextColor.fromRgb((quote > 0 ? theme.quoteText() : theme.text()) & 0xFFFFFF));
    }

    /** Where text inside quotes starts. */
    private static int quoteBars(int quote, int y, Theme theme) {
        return quote * QUOTE_INDENT;
    }

    private void quoteBarsEnd(int quote, int top, int bottom, Theme theme) {
        for (int i = 0; i < quote; i++)
            boxes.add(new Box(i * QUOTE_INDENT, top - 1, i * QUOTE_INDENT + 2, bottom, theme.quoteBar()));
    }

    /** Wrapped runs from (x, y); returns the y under the last line. */
    private int text(List<Run> runs, Style base, int x, int y, int width, float scale, Theme theme) {
        MutableComponent component = Component.empty();
        for (Run run : runs) component.append(Component.literal(run.text()).withStyle(style(run, base, theme)));
        int wrap = Math.max(20, (int) (width / scale));
        int lineHeight = Math.round(LINE * scale);
        for (FormattedCharSequence sequence : font.split(component, wrap)) {
            lines.add(new Line(x, y, scale, sequence, spans(sequence, scale)));
            y += lineHeight;
        }
        // the font leaves a row under the letters; the next block's gap already covers it
        return y - Math.round(scale);
    }

    private Style style(Run run, Style base, Theme theme) {
        Style style = base;
        if (run.bold()) style = style.withBold(true);
        if (run.italic()) style = style.withItalic(true);
        if (run.strike()) style = style.withStrikethrough(true);
        if (run.code()) style = style.withColor(TextColor.fromRgb(theme.codeText() & 0xFFFFFF));
        if (run.link() != null) style = style.withColor(TextColor.fromRgb(theme.link() & 0xFFFFFF)).withInsertion(run.link());
        if (run.isDot()) {
            style = style.withColor(TextColor.fromRgb(run.dot())).withBold(false);
            //? if >=1.21.9 {
            style = style.withFont(new net.minecraft.network.chat.FontDescription.Resource(DOTS));
            //?} else {
            /*style = style.withFont(DOTS);
            *///?}
        }
        return style;
    }

    private static final net.minecraft.resources.Identifier DOTS = VersionUtils.resource(ModpackChangelogs.MOD_ID, "dots");

    /** The link spans of a laid out line, measured the way the font draws it. */
    private List<Span> spans(FormattedCharSequence sequence, float scale) {
        List<Span> spans = new ArrayList<>();
        int[] x = {0};
        String[] open = {null};
        int[] start = {0};
        sequence.accept((index, style, codePoint) -> {
            int w = font.width(FormattedCharSequence.forward(new String(Character.toChars(codePoint)), style));
            String url = style.getInsertion();
            if (!java.util.Objects.equals(url, open[0])) {
                if (open[0] != null) spans.add(new Span(start[0], x[0], open[0]));
                open[0] = url;
                start[0] = x[0];
            }
            x[0] += w;
            return true;
        });
        if (open[0] != null) spans.add(new Span(start[0], x[0], open[0]));
        return spans;
    }

    // --- drawing ---

    /**
     * Draws the part between {@code top} and {@code bottom} of the screen, with the text's top at {@code y}
     * (already scrolled). {@code mouseX}/{@code mouseY} underline the link under the mouse.
     */
    public void draw(GuiGraphicsExtractor g, int x, int y, int width, int top, int bottom, int mouseX, int mouseY, Theme theme) {
        layout(width, theme);
        String hovered = linkAt(x, y, mouseX, mouseY, top, bottom);
        for (Box box : boxes) {
            if (y + box.y1 < top || y + box.y0 > bottom) continue;
            g.fill(x + box.x0, y + box.y0, x + box.x1, y + box.y1, box.color);
        }
        for (Placed label : labels) {
            if (y + label.y + LINE < top || y + label.y > bottom) continue;
            g.text(font, label.text, x + label.x, y + label.y, label.color, false);
        }
        for (Line line : lines) {
            int lineHeight = Math.round(LINE * line.scale);
            if (y + line.y + lineHeight < top || y + line.y > bottom) continue;
            if (line.scale == 1f) {
                g.text(font, line.text, x + line.x, y + line.y, theme.text(), false);
            } else {
                Draw.push(g);
                Draw.translate(g, x + line.x, y + line.y);
                Draw.scale(g, line.scale);
                g.text(font, line.text, 0, 0, theme.text(), false);
                Draw.pop(g);
            }
            if (hovered != null) {
                for (Span span : line.links) {
                    if (!span.url.equals(hovered)) continue;
                    int lx0 = x + line.x + Math.round(span.x0 * line.scale), lx1 = x + line.x + Math.round(span.x1 * line.scale);
                    int ly = y + line.y + Math.round(9 * line.scale);
                    g.fill(lx0, ly, lx1 - Math.round(line.scale), ly + Math.max(1, Math.round(line.scale)), theme.linkHover());
                }
            }
        }
        for (Picture picture : pictures) {
            if (y + picture.y + picture.height < top || y + picture.y > bottom) continue;
            drawPicture(g, x + picture.x, y + picture.y, picture, theme, mouseX, mouseY);
        }
    }

    private void drawPicture(GuiGraphicsExtractor g, int x, int y, Picture picture, Theme theme, int mouseX, int mouseY) {
        RemoteImages.Picture loaded = RemoteImages.get(picture.url);
        if (loaded.state() == RemoteImages.State.READY && loaded.texture() != null) {
            Draw.image(g, loaded.texture(), x, y, picture.width, picture.height);
            if (picture.link != null && inside(mouseX, mouseY, x, y, picture.width, picture.height))
                g.fill(x, y, x + picture.width, y + picture.height, 0x20FFFFFF);
            return;
        }
        g.fill(x, y, x + picture.width, y + picture.height, theme.codeBack());
        String label;
        if (loaded.state() == RemoteImages.State.FAILED) label = Component.translatable("modpackchangelogs.picture.failed").getString();
        else {
            // a slow shine across the box while it loads
            long now = System.currentTimeMillis();
            int band = (int) ((now / 6) % (picture.width + 60)) - 30;
            int x0 = Math.max(0, band), x1 = Math.min(picture.width, band + 30);
            if (x1 > x0) g.fill(x + x0, y, x + x1, y + picture.height, theme.dark() ? 0x0CFFFFFF : 0x14FFFFFF);
            label = Component.translatable("modpackchangelogs.picture.loading").getString();
        }
        int w = font.width(label);
        g.text(font, label, x + (picture.width - w) / 2, y + (picture.height - 8) / 2, theme.faint(), false);
    }

    /** The URL of the link or linked picture at the mouse, or null. */
    public String linkAt(int x, int y, int mouseX, int mouseY, int top, int bottom) {
        if (mouseY < top || mouseY >= bottom) return null;
        for (Line line : lines) {
            int lineHeight = Math.round(LINE * line.scale);
            int ly = y + line.y;
            if (mouseY < ly - 1 || mouseY >= ly + lineHeight - 1) continue;
            for (Span span : line.links) {
                int x0 = x + line.x + Math.round(span.x0 * line.scale), x1 = x + line.x + Math.round(span.x1 * line.scale);
                if (mouseX >= x0 && mouseX < x1) return span.url;
            }
        }
        for (Picture picture : pictures)
            if (picture.link != null && inside(mouseX, mouseY, x + picture.x, y + picture.y, picture.width, picture.height))
                return picture.link;
        return null;
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }
}
