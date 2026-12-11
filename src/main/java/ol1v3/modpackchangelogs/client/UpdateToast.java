package ol1v3.modpackchangelogs.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import ol1v3.modpackchangelogs.data.Changelogs;
import ol1v3.modpackchangelogs.data.PackVersion;
//? if >=26.1 {
import net.minecraft.client.input.MouseButtonEvent;
//?}

/**
 * The update notice in the title screen's top right corner, shown on each start after the popup was seen: it slides
 * in, stays a while (longer while the mouse is on it) and slides out. A click opens that update's changelog.
 */
public final class UpdateToast extends AbstractWidget {
    private static final int WIDTH = 172, HEIGHT = 32, MARGIN = 6;
    private static final long SLIDE = 350, STAY = 9000;
    private final TitleScreen screen;
    /** Time the notice was held under the mouse, added to its stay. */
    private static long held;
    private static long lastFrame;

    public UpdateToast(TitleScreen screen) {
        super(0, 0, WIDTH, HEIGHT, Component.translatable("modpackchangelogs.toast.title"));
        this.screen = screen;
        // always 'visible' so the game keeps asking it to draw; while hidden it is inactive and off the screen
        this.active = false;
    }

    /** 0 hidden to 1 fully in. */
    private float slide() {
        if (TitleHooks.toastVersion == null || TitleHooks.toastStart == 0) return 0;
        long age = System.currentTimeMillis() - TitleHooks.toastStart - held;
        if (age < 0) return 0;
        if (age < SLIDE) return ease(age / (float) SLIDE);
        if (age < SLIDE + STAY) return 1;
        if (age < 2 * SLIDE + STAY) return ease(1 - (age - SLIDE - STAY) / (float) SLIDE);
        return 0;
    }

    private static float ease(float t) {
        float u = 1 - t;
        return 1 - u * u * u;
    }

    private void place() {
        float slide = slide();
        active = slide > 0;
        setX(screen.width - MARGIN - WIDTH + Math.round((1 - slide) * (WIDTH + MARGIN + 2)));
        setY(MARGIN);
    }

    private void paint(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        long now = System.currentTimeMillis();
        place();
        boolean hover = active && isMouseOver(mouseX, mouseY);
        if (hover && lastFrame != 0 && slide() >= 1) held += now - lastFrame;
        lastFrame = now;
        if (!active) return;
        Theme theme = Theme.DARK;
        Font font = Minecraft.getInstance().font;
        int x = getX(), y = getY();
        BaseScreen.panel(g, x, y, WIDTH, HEIGHT, theme);
        if (hover) {
            g.fill(x, y, x + WIDTH, y + 1, 0xFFFFFFFF);
            g.fill(x, y + HEIGHT - 1, x + WIDTH, y + HEIGHT, 0xFFFFFFFF);
            g.fill(x, y, x + 1, y + HEIGHT, 0xFFFFFFFF);
            g.fill(x + WIDTH - 1, y, x + WIDTH, y + HEIGHT, 0xFFFFFFFF);
        }
        g.fill(x + 1, y + 1, x + 3, y + HEIGHT - 1, theme.accent());
        UiButton.Icons.draw(g, UiButton.Icons.CHANGELOG, x + 8, y + 8, true);
        g.text(font, Component.translatable("modpackchangelogs.toast.title"), x + 30, y + 7, theme.accent(), true);
        PackVersion update = TitleHooks.toastVersion;
        PackVersion installed = Changelogs.get().installed();
        String line = hover ? Component.translatable("modpackchangelogs.toast.click").getString()
            : installed == null ? update.id() : installed.id() + "  »  " + update.id();
        if (font.width(line) > WIDTH - 36) line = font.plainSubstrByWidth(line, WIDTH - 36 - font.width("...")) + "...";
        g.text(font, line, x + 30, y + 18, hover ? theme.title() : theme.text(), false);
    }

    private void open() {
        PackVersion update = TitleHooks.toastVersion;
        TitleHooks.toastStart = 1; // long gone
        Draw.setScreen(new ChangelogScreen(screen, update));
    }

    //? if >=26.4 {
    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
        paint(g, g.mouseX(), g.mouseY());
    }
    //?} else if >=26.1 {
    /*@Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        paint(g, mouseX, mouseY);
    }
    *///?} else {
    /*@Override
    protected void renderWidget(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        paint(g, mouseX, mouseY);
    }
    *///?}

    //? if >=26.1 {
    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        open();
    }
    //?} else {
    /*@Override
    public void onClick(double mouseX, double mouseY) {
        open();
    }
    *///?}

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return active && mouseX >= getX() && mouseY >= getY() && mouseX < getX() + WIDTH && mouseY < getY() + HEIGHT;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        if (active) output.add(NarratedElementType.TITLE, getMessage());
    }
}
