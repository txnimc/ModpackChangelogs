package ol1v3.modpackchangelogs.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import ol1v3.modpackchangelogs.ModpackChangelogsClient;
import ol1v3.modpackchangelogs.data.Changelogs;
import ol1v3.modpackchangelogs.data.PackSetup;
import ol1v3.modpackchangelogs.data.PackVersion;

import java.util.ArrayList;
import java.util.List;

/**
 * Every version's changelog. Left: the versions, newest first, under a Modpack Info entry; the installed and the
 * newest version are tagged. Right: the pack's name and links, then the chosen changelog, scrolling.
 */
public final class ChangelogScreen extends BaseScreen {
    private static final int MARGIN = 8, TOP = 26, ROW = 24, INFO_ROW = 22, GAP = 6, HEADER = 44, PAD = 8;

    private final MarkdownView markdown;
    private final ScrollArea list = new ScrollArea(), content = new ScrollArea();
    /** The chosen version, or null for the Modpack Info page. */
    private PackVersion selected;
    private boolean infoSelected;
    private int seenGeneration = -1;
    private String shownKey;
    private UiButton retry, theme;

    // layout, set in init
    private int sideX, sideY, sideW, sideH, mainX, mainY, mainW, mainH;

    public ChangelogScreen(Screen parent, PackVersion select) {
        super(Component.translatable("modpackchangelogs.screen.title"), parent);
        this.markdown = new MarkdownView(net.minecraft.client.Minecraft.getInstance().font);
        Changelogs data = Changelogs.get();
        if (select == null && data != null) select = data.update() != null ? data.update() : data.installed() != null ? data.installed() : data.latest();
        this.selected = select;
        this.infoSelected = select == null && data != null && !data.setup().info().isEmpty() && data.versions().isEmpty();
    }

    @Override
    protected void init() {
        super.init();
        int bottom = height - 34;
        sideX = MARGIN;
        sideY = TOP;
        sideW = Math.max(104, Math.min(150, width / 4));
        sideH = bottom - TOP;
        mainX = sideX + sideW + GAP;
        mainY = TOP;
        mainW = width - MARGIN - mainX;
        mainH = sideH;
        list.bounds(sideX + 3, sideY + 3, sideW - 6, sideH - 6);
        content.bounds(mainX + 3, mainY + HEADER + 3, mainW - 6, mainH - HEADER - 6);

        int doneWidth = Math.min(200, width - 2 * MARGIN);
        buttons.add(new UiButton((width - doneWidth) / 2, height - 27, doneWidth, 20, CommonComponents.GUI_DONE, this::onClose));
        theme = new UiButton(width - MARGIN - 20, 3, 20, 20, null, () -> {
            ModpackChangelogsClient.config().darkMode.set(!ModpackChangelogsClient.config().darkMode.get());
            ModpackChangelogsClient.config().save();
        });
        buttons.add(theme);
        retry = new UiButton(0, 0, 80, 20, Component.translatable("modpackchangelogs.retry"), () -> Changelogs.get().reload());
        retry.visible = false;
        buttons.add(retry);
        linkButtons();
    }

    /** CurseForge and Modrinth, at the right of the header. */
    private void linkButtons() {
        Changelogs data = Changelogs.get();
        if (data == null) return;
        PackSetup setup = data.setup();
        int x = mainX + mainW - PAD;
        int y = mainY + PAD;
        if (!setup.modrinthUrl().isEmpty()) {
            Component label = Component.translatable("modpackchangelogs.modrinth");
            int w = font.width(label) + 20;
            x -= w;
            buttons.add(new UiButton(x, y, w, 18, label, () -> Draw.openLink(setup.modrinthUrl())).mark(0xFF1BD96A)
                .tooltip(Component.literal(setup.modrinthUrl())));
            x -= 4;
        }
        if (!setup.curseforgeUrl().isEmpty()) {
            Component label = Component.translatable("modpackchangelogs.curseforge");
            int w = font.width(label) + 20;
            x -= w;
            buttons.add(new UiButton(x, y, w, 18, label, () -> Draw.openLink(setup.curseforgeUrl())).mark(0xFFF16436)
                .tooltip(Component.literal(setup.curseforgeUrl())));
        }
    }

    /** Versions newest first. */
    private List<PackVersion> rows() {
        Changelogs data = Changelogs.get();
        List<PackVersion> rows = new ArrayList<>(data == null ? List.of() : data.versions());
        java.util.Collections.reverse(rows);
        return rows;
    }

    private boolean hasInfo() {
        return Changelogs.get() != null && !Changelogs.get().setup().info().isEmpty();
    }

    private int listTop() {
        return hasInfo() ? INFO_ROW + 3 : 0;
    }

    @Override
    protected void draw(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        Theme theme = theme();
        Changelogs data = Changelogs.get();
        if (data != null && data.generation() != seenGeneration) {
            seenGeneration = data.generation();
            if (selected == null && !infoSelected) selected = data.update() != null ? data.update() : data.installed() != null ? data.installed() : data.latest();
        }
        this.theme.icon = theme.dark() ? UiButton.Icons.SUN : UiButton.Icons.MOON;
        this.theme.tooltip = Component.translatable(theme.dark() ? "modpackchangelogs.theme.light" : "modpackchangelogs.theme.dark");

        g.centeredText(font, title, width / 2, 9, 0xFFFFFFFF);
        panel(g, sideX, sideY, sideW, sideH, theme);
        panel(g, mainX, mainY, mainW, mainH, theme);
        drawList(g, theme, mouseX, mouseY);
        drawMain(g, theme, mouseX, mouseY);
        drawStatus(g, theme);
        drawButtons(g, mouseX, mouseY);
        drawButtonTooltip(g, mouseX, mouseY);
    }

    // --- the version list ---

    private void drawList(GuiGraphicsExtractor g, Theme theme, int mouseX, int mouseY) {
        well(g, list.x, list.y, list.width, list.height, theme);
        List<PackVersion> rows = rows();
        list.content(listTop() + rows.size() * ROW + 2);
        list.tick();
        int top = list.y + 1, bottom = list.y + list.height - 1;
        g.enableScissor(list.x + 1, top, list.x + list.width - 1, bottom);
        int y = list.y + 1 - list.offset();
        int rowW = list.width - 2 - (list.scrollable() ? ScrollArea.BAR + 2 : 0);
        int x = list.x + 1;
        if (hasInfo()) {
            boolean hover = inside(mouseX, mouseY, x, y, rowW, INFO_ROW) && mouseY >= top && mouseY < bottom;
            rowBack(g, theme, x, y, rowW, INFO_ROW, infoSelected, hover);
            UiButton.Icons.draw(g, UiButton.Icons.INFO, x + 3, y + 3, true);
            g.text(font, Component.translatable("modpackchangelogs.info"), x + 21, y + 7, theme.text(), theme.dark());
            g.fill(x + 3, y + INFO_ROW + 1, x + rowW - 3, y + INFO_ROW + 2, theme.rule());
            y += INFO_ROW + 3;
        }
        Changelogs data = Changelogs.get();
        PackVersion installed = data == null ? null : data.installed(), update = data == null ? null : data.update();
        for (PackVersion version : rows) {
            if (y + ROW >= top && y <= bottom) {
                boolean chosen = !infoSelected && version.equals(selected);
                boolean hover = inside(mouseX, mouseY, x, y, rowW, ROW) && mouseY >= top && mouseY < bottom;
                rowBack(g, theme, x, y, rowW, ROW, chosen, hover);
                // the tag at the right, then the name cut to the room left
                Component tag = version.equals(update) ? Component.translatable("modpackchangelogs.tag.new")
                    : version.equals(installed) ? Component.translatable("modpackchangelogs.tag.installed")
                    : version.upcoming() ? Component.translatable("modpackchangelogs.tag.upcoming") : null;
                int tagColor = version.equals(update) ? theme.accent() : version.equals(installed) ? theme.installed() : theme.upcoming();
                // the tag goes next to the name when the whole name fits there, else next to the date
                String date = version.upcoming() ? Component.translatable("modpackchangelogs.releasing", version.date()).getString() : version.date();
                int tagW = tag == null ? 0 : font.width(tag.getString()) + 10;
                boolean tagOnName = tag != null && font.width(version.id()) <= rowW - 10 - tagW;
                boolean tagOnDate = tag != null && !tagOnName && font.width(date) <= rowW - 10 - tagW;
                // too narrow for the label: a small square in its color, the label as a tooltip
                boolean compact = tag != null && !tagOnName && !tagOnDate;
                int nameRoom = rowW - 10 - (tagOnName ? tagW : compact ? 9 : 0);
                if (tagOnName || tagOnDate) drawTag(g, tag, x + rowW - 5, tagOnName ? y + 4 : y + 14, tagColor, theme);
                else if (compact) {
                    int sx = x + rowW - 10, sy = y + 5;
                    g.fill(sx, sy, sx + 5, sy + 5, tagColor);
                    if (hover) Draw.tooltip(g, font, tag, mouseX, mouseY);
                }
                g.text(font, cut(version.id(), nameRoom), x + 5, y + 4, chosen || hover ? theme.title() : theme.text(), theme.dark());
                int dateRoom = rowW - 10 - (tagOnDate ? tagW : 0);
                if (!date.isEmpty() && dateRoom > font.width("...")) g.text(font, cut(date, dateRoom), x + 5, y + 14, theme.quiet(), false);
            }
            y += ROW;
        }
        g.disableScissor();
        list.drawBar(g, theme, mouseX, mouseY);
    }

    private void rowBack(GuiGraphicsExtractor g, Theme theme, int x, int y, int w, int h, boolean chosen, boolean hover) {
        if (chosen) {
            g.fill(x, y, x + w, y + h, theme.rowSelected());
            g.fill(x, y, x + 2, y + h, theme.rowSelectedEdge());
        } else if (hover) g.fill(x, y, x + w, y + h, theme.rowHover());
    }

    /** A small colored label ending at {@code right}; returns its width. */
    private int drawTag(GuiGraphicsExtractor g, Component tag, int right, int y, int color, Theme theme) {
        String text = tag.getString();
        int w = font.width(text) + 6;
        int x = right - w;
        g.fill(x, y - 1, x + w, y + 9, Draw.fade(color, theme.dark() ? 0.22f : 0.18f));
        g.fill(x, y - 1, x + 1, y + 9, color);
        g.text(font, text, x + 4, y, color, false);
        return w;
    }

    private String cut(String text, int width) {
        if (font.width(text) <= width) return text;
        return font.plainSubstrByWidth(text, Math.max(0, width - font.width("..."))) + "...";
    }

    // --- the chosen changelog ---

    private void drawMain(GuiGraphicsExtractor g, Theme theme, int mouseX, int mouseY) {
        Changelogs data = Changelogs.get();
        PackSetup setup = data == null ? null : data.setup();
        int x = mainX + PAD, y = mainY + PAD;
        int textRoom = mainW - 2 * PAD - linkButtonsWidth();
        String name = setup == null || setup.name().isEmpty() ? Component.translatable("modpackchangelogs.pack").getString() : setup.name();
        g.text(font, cut(name, textRoom), x, y, theme.title(), theme.dark());
        String second;
        if (infoSelected) second = Component.translatable("modpackchangelogs.info").getString();
        else if (selected != null) {
            String date = selected.date();
            second = selected.id() + (date.isEmpty() ? "" : "  ·  " + Component.translatable(selected.upcoming() ? "modpackchangelogs.releasing" : "modpackchangelogs.released", date).getString());
        } else second = "";
        g.text(font, cut(second, textRoom), x, y + 11, theme.text(), false);
        if (setup != null && !setup.author().isEmpty())
            g.text(font, cut(Component.translatable("modpackchangelogs.by", setup.author()).getString(), textRoom), x, y + 22, theme.quiet(), false);

        well(g, content.x, content.y, content.width, content.height, theme);
        int innerX = content.x + 8, innerW = content.width - 16 - (content.scrollable() ? ScrollArea.BAR + 2 : 0);
        int top = content.y + 1, bottom = content.y + content.height - 1;
        retry.visible = false;

        String message = null;
        boolean showRetry = false;
        if (data == null || data.status() == Changelogs.Status.NOT_SET_UP) message = Component.translatable("modpackchangelogs.not_set_up").getString();
        else if (infoSelected) setMarkdown("info", setup.info());
        else if (selected == null) {
            if (data.status() == Changelogs.Status.FAILED) {
                message = Component.translatable("modpackchangelogs.failed").getString();
                showRetry = true;
            } else if (data.status() == Changelogs.Status.LOADING) message = loading();
            else message = Component.translatable("modpackchangelogs.empty").getString();
        } else {
            Changelogs.Text text = data.text(selected);
            if (text.state() == Changelogs.TextState.READY) setMarkdown("v:" + selected.id(), text.markdown().isBlank()
                ? Component.translatable("modpackchangelogs.no_changelog").getString() : text.markdown());
            else if (text.state() == Changelogs.TextState.FAILED) {
                message = Component.translatable("modpackchangelogs.text_failed").getString();
                showRetry = true;
            } else message = loading();
        }

        if (message != null) {
            content.content(0);
            List<net.minecraft.util.FormattedCharSequence> lines = font.split(Component.literal(message), Math.max(40, innerW - 20));
            int ty = content.y + content.height / 2 - lines.size() * 5 - (showRetry ? 14 : 0);
            for (var line : lines) {
                g.centeredText(font, line, content.x + content.width / 2, ty, theme.quiet());
                ty += 10;
            }
            if (showRetry) {
                retry.visible = true;
                retry.x = content.x + (content.width - retry.width) / 2;
                retry.y = ty + 6;
            }
            return;
        }
        content.content(markdown.height(innerW, theme) + 16);
        content.tick();
        g.enableScissor(content.x + 1, top, content.x + content.width - 1, bottom);
        markdown.draw(g, innerX, content.y + 8 - content.offset(), innerW, top, bottom, mouseX, mouseY, theme);
        g.disableScissor();
        content.drawBar(g, theme, mouseX, mouseY);
        String link = markdown.linkAt(innerX, content.y + 8 - content.offset(), mouseX, mouseY, top, bottom);
        if (link != null) Draw.tooltip(g, font, Component.literal(link), mouseX, mouseY);
    }

    private void setMarkdown(String key, String text) {
        if (!key.equals(shownKey)) {
            shownKey = key;
            content.reset();
        }
        markdown.setText(text);
    }

    private int linkButtonsWidth() {
        int left = mainX + mainW;
        for (UiButton b : buttons)
            if (b.mark != 0) left = Math.min(left, b.x);
        return mainX + mainW - left;
    }

    private static String loading() {
        int dots = (int) (System.currentTimeMillis() / 400 % 4);
        return Component.translatable("modpackchangelogs.loading").getString() + ".".repeat(dots);
    }

    /** Offline or failed: one quiet line at the bottom left. */
    private void drawStatus(GuiGraphicsExtractor g, Theme theme) {
        Changelogs data = Changelogs.get();
        if (data == null || data.status() != Changelogs.Status.OFFLINE) return;
        Component text = Component.translatable("modpackchangelogs.offline");
        int doneLeft = (width - Math.min(200, width - 2 * MARGIN)) / 2;
        if (font.width(text) < doneLeft - MARGIN - 4) g.text(font, text, MARGIN, height - 21, 0xFFB0B0B0, true);
    }

    // --- input ---

    @Override
    protected boolean click(double x, double y, int button) {
        if (list.click(x, y) || content.click(x, y)) return true;
        if (leftButton(button) && list.over(x, y)) {
            double rel = y - list.y - 1 + list.offset();
            if (hasInfo()) {
                if (rel < INFO_ROW) {
                    select(null, true);
                    return true;
                }
                rel -= INFO_ROW + 3;
            }
            int index = (int) Math.floor(rel / ROW);
            List<PackVersion> rows = rows();
            if (rel >= 0 && index < rows.size()) {
                select(rows.get(index), false);
                return true;
            }
        }
        if (leftButton(button) && content.over(x, y)) {
            int innerX = content.x + 8;
            String link = markdown.linkAt(innerX, content.y + 8 - content.offset(), (int) x, (int) y, content.y + 1, content.y + content.height - 1);
            if (link != null) {
                Draw.clickSound();
                Draw.confirmLink(this, link);
                return true;
            }
        }
        return false;
    }

    private void select(PackVersion version, boolean info) {
        if (info == infoSelected && java.util.Objects.equals(version, selected)) return;
        Draw.clickSound();
        selected = version;
        infoSelected = info;
        content.reset();
    }

    @Override
    protected void release(double x, double y, int button) {
        list.release();
        content.release();
    }

    @Override
    protected boolean drag(double x, double y, int button, double dx, double dy) {
        return list.drag(y) || content.drag(y);
    }

    @Override
    protected boolean scroll(double x, double y, double amount) {
        return list.scroll(x, y, amount) || content.scroll(x, y, amount);
    }

    @Override
    protected boolean key(int keyCode) {
        // up and down walk the versions, page keys scroll the changelog
        List<PackVersion> rows = rows();
        int index = infoSelected ? -1 : rows.indexOf(selected);
        if (keyCode == InputConstants.KEY_UP && (index > 0 || (index == 0 && hasInfo()))) {
            if (index == 0) select(null, true);
            else select(rows.get(index - 1), false);
            return true;
        }
        if (keyCode == InputConstants.KEY_DOWN && index < rows.size() - 1) {
            select(rows.get(index + 1), false);
            return true;
        }
        if (keyCode == InputConstants.KEY_PAGEUP) {
            content.scrollTo(content.offset() - content.height + 20);
            return true;
        }
        if (keyCode == InputConstants.KEY_PAGEDOWN) {
            content.scrollTo(content.offset() + content.height - 20);
            return true;
        }
        return false;
    }
}
