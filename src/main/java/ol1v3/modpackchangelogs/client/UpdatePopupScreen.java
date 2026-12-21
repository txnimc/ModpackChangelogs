package ol1v3.modpackchangelogs.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import ol1v3.modpackchangelogs.data.Changelogs;
import ol1v3.modpackchangelogs.data.PackSetup;
import ol1v3.modpackchangelogs.data.PackVersion;

/**
 * Shown once on the title screen when a new version of the pack is out: what changed, scrolling, and a button to
 * the pack's page. Closing it returns to the title screen.
 */
public final class UpdatePopupScreen extends BaseScreen {
    private static final int PAD = 10;
    private final PackVersion version;
    private final MarkdownView markdown;
    private final ScrollArea content = new ScrollArea();
    private int boxX, boxY, boxW, boxH;
    private long openedAt;

    public UpdatePopupScreen(Screen parent, PackVersion version) {
        super(Component.translatable("modpackchangelogs.popup.title"), parent);
        this.version = version;
        this.markdown = new MarkdownView(net.minecraft.client.Minecraft.getInstance().font);
    }

    @Override
    protected void init() {
        super.init();
        if (openedAt == 0) openedAt = System.currentTimeMillis();
        boxW = Math.min(width - 24, 380);
        boxH = Math.min(height - 24, 300);
        boxX = (width - boxW) / 2;
        boxY = (height - boxH) / 2;
        content.bounds(boxX + PAD, boxY + 44, boxW - 2 * PAD, boxH - 44 - 34);

        PackSetup setup = Changelogs.get().setup();
        String url = !setup.curseforgeUrl().isEmpty() ? setup.curseforgeUrl() : setup.modrinthUrl();
        int buttonsY = boxY + boxH - 28;
        int half = (boxW - 2 * PAD - 6) / 2;
        UiButton view;
        if (!url.isEmpty()) {
            boolean curseforge = !setup.curseforgeUrl().isEmpty();
            view = new UiButton(boxX + PAD, buttonsY, half, 20,
                Component.translatable(curseforge ? "modpackchangelogs.popup.curseforge" : "modpackchangelogs.popup.modrinth"),
                () -> Draw.openLink(url)).mark(curseforge ? 0xFFF16436 : 0xFF1BD96A).tooltip(Component.literal(url));
        } else {
            view = new UiButton(boxX + PAD, buttonsY, half, 20, Component.translatable("modpackchangelogs.popup.all"),
                () -> Draw.setScreen(new ChangelogScreen(parent, version)));
        }
        buttons.add(view);
        buttons.add(new UiButton(boxX + PAD + half + 6, buttonsY, boxW - 2 * PAD - 6 - half, 20,
            Component.translatable("modpackchangelogs.popup.close"), this::onClose));
    }

    @Override
    protected void draw(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        Theme theme = theme();
        // a short rise and fade as it opens
        float t = Math.min(1f, (System.currentTimeMillis() - openedAt) / 180f);
        float ease = 1 - (1 - t) * (1 - t);
        int rise = Math.round((1 - ease) * 8);
        Draw.push(g);
        Draw.translate(g, 0, rise);
        panel(g, boxX, boxY, boxW, boxH, theme);

        Changelogs data = Changelogs.get();
        PackSetup setup = data.setup();
        UiButton.Icons.draw(g, UiButton.Icons.CHANGELOG, boxX + PAD, boxY + PAD + 2, true);
        int textX = boxX + PAD + 21;
        g.text(font, Component.translatable("modpackchangelogs.popup.title"), textX, boxY + PAD, theme.accent(), theme.dark());
        String name = setup.name().isEmpty() ? Component.translatable("modpackchangelogs.pack").getString() : setup.name();
        PackVersion installed = data.installed();
        Component line = installed == null
            ? Component.translatable("modpackchangelogs.popup.out", name, version.id())
            : Component.translatable("modpackchangelogs.popup.out_from", name, version.id(), installed.id());
        int lineY = boxY + PAD + 11;
        for (var part : font.split(line, boxW - 2 * PAD - 21)) {
            if (lineY > boxY + 40) break;
            g.text(font, part, textX, lineY, theme.text(), false);
            lineY += 10;
        }

        well(g, content.x, content.y, content.width, content.height, theme);
        int innerX = content.x + 8, innerW = content.width - 16 - (content.scrollable() ? ScrollArea.BAR + 2 : 0);
        int top = content.y + 1, bottom = content.y + content.height - 1;
        Changelogs.Text text = data.text(version);
        if (text.state() == Changelogs.TextState.READY && !text.markdown().isBlank()) {
            markdown.setText(text.markdown());
            content.content(markdown.height(innerW, theme) + 16);
            content.tick();
            g.enableScissor(content.x + 1, top, content.x + content.width - 1, bottom);
            markdown.draw(g, innerX, content.y + 8 - content.offset(), innerW, top, bottom, mouseX, mouseY - rise, theme);
            g.disableScissor();
            content.drawBar(g, theme, mouseX, mouseY - rise);
        } else {
            String message = text.state() == Changelogs.TextState.LOADING
                ? Component.translatable("modpackchangelogs.loading").getString() + ".".repeat((int) (System.currentTimeMillis() / 400 % 4))
                : Component.translatable("modpackchangelogs.text_failed").getString();
            g.centeredText(font, message, content.x + content.width / 2, content.y + content.height / 2 - 4, theme.quiet());
        }
        drawButtons(g, mouseX, mouseY - rise);
        Draw.pop(g);
        drawButtonTooltip(g, mouseX, mouseY);
        if (text.state() == Changelogs.TextState.READY) {
            String link = markdown.linkAt(innerX, content.y + 8 - content.offset(), mouseX, mouseY, top, bottom);
            if (link != null) Draw.tooltip(g, font, Component.literal(link), mouseX, mouseY);
        }
    }

    @Override
    protected boolean click(double x, double y, int button) {
        if (content.click(x, y)) return true;
        if (leftButton(button) && content.over(x, y)) {
            String link = markdown.linkAt(content.x + 8, content.y + 8 - content.offset(), (int) x, (int) y, content.y + 1, content.y + content.height - 1);
            if (link != null) {
                Draw.clickSound();
                Draw.confirmLink(this, link);
                return true;
            }
        }
        return false;
    }

    @Override
    protected void release(double x, double y, int button) {
        content.release();
    }

    @Override
    protected boolean drag(double x, double y, int button, double dx, double dy) {
        return content.drag(y);
    }

    @Override
    protected boolean scroll(double x, double y, double amount) {
        return content.scroll(x, y, amount);
    }
}
