package ol1v3.modpackchangelogs.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
//? if >=26.1 {
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
//?}

import java.util.ArrayList;
import java.util.List;

/**
 * The mod's screens: everything drawn by the mod in its theme, the screen they came from (the title screen) shown
 * blurred and dimmed behind. This class turns each game version's screen methods into one set the screens use, so
 * they hold no version branches of their own.
 */
public abstract class BaseScreen extends Screen {
    protected final Screen parent;
    protected final List<UiButton> buttons = new ArrayList<>();
    /** The button the mouse went down on, pressed when it comes up on it. */
    private UiButton pressed;

    protected BaseScreen(Component title, Screen parent) {
        super(title);
        this.parent = parent;
    }

    /** Everything but the backdrop. */
    protected abstract void draw(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick);

    protected boolean click(double x, double y, int button) {
        return false;
    }

    protected void release(double x, double y, int button) {
    }

    protected boolean drag(double x, double y, int button, double dx, double dy) {
        return false;
    }

    protected boolean scroll(double x, double y, double amount) {
        return false;
    }

    protected boolean key(int keyCode) {
        return false;
    }

    protected Theme theme() {
        return Theme.current();
    }

    @Override
    protected void init() {
        buttons.clear();
        if (parent != null && (parent.width != width || parent.height != height)) {
            //? if >=26.1 {
            parent.resize(width, height);
            //?} else {
            /*// a parent that was never shown has no Minecraft yet: resize alone keeps it that way here
            if (parent.width == 0) parent.init(minecraft, width, height);
            else parent.resize(minecraft, width, height);
            *///?}
        }
    }

    @Override
    public void onClose() {
        Draw.setScreen(parent);
    }

    protected boolean behindIsTitle() {
        return parent instanceof TitleScreen;
    }

    protected void drawButtons(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        Theme theme = theme();
        for (UiButton button : buttons) button.draw(g, font, theme, mouseX, mouseY);
    }

    /** The tooltip of the button under the mouse, if it has one; drawn last. */
    protected void drawButtonTooltip(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        for (UiButton button : buttons)
            if (button.visible && button.tooltip != null && button.over(mouseX, mouseY)) Draw.tooltip(g, font, button.tooltip, mouseX, mouseY);
    }

    /**
     * Whether a mouse button number is the left button. The number differs between Minecraft versions (0 up to 26.3,
     * 1 since 26.4), so it is never compared with a number written here. The same goes for key codes.
     */
    protected static boolean leftButton(int button) {
        return button == InputConstants.MOUSE_BUTTON_LEFT;
    }

    private boolean pressButtons(double x, double y, int button) {
        if (!leftButton(button)) return false;
        for (UiButton b : buttons) {
            if (b.visible && b.active && b.over(x, y)) {
                pressed = b;
                return true;
            }
        }
        return false;
    }

    private void releaseButtons(double x, double y) {
        UiButton was = pressed;
        pressed = null;
        if (was != null && was.visible && was.active && was.over(x, y)) {
            Draw.clickSound();
            was.action.run();
        }
    }

    /**
     * Blurs what is behind. A frame can only be blurred once, and other mods (FancyMenu, Blur+, Smooth GUI) may
     * already have done it while the title screen behind was drawn: then the game refuses before changing anything,
     * and the blur that is already there is kept.
     */
    private static void blurOnce(Runnable blur) {
        try {
            blur.run();
        } catch (IllegalStateException alreadyBlurred) {
            // Blurred earlier this frame.
        }
    }

    // --- the game's screen methods, per version ---

    //? if >=26.4 {
    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        if (behindIsTitle()) {
            extractBackgroundScreen(g, parent);
            g.nextStratum();
            blurOnce(() -> extractBlurredBackground(g));
        } else super.extractBackground(g);
        g.fill(0, 0, width, height, theme().dim());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        draw(g, g.mouseX(), g.mouseY(), g.partialTicks());
        super.extractRenderState(g);
    }
    //?} else if >=26.1 {
    /*@Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        if (behindIsTitle()) {
            parent.extractBackground(g, -1, -1, partialTick);
            g.nextStratum();
            parent.extractRenderState(g, -1, -1, partialTick);
            g.nextStratum();
            blurOnce(() -> extractBlurredBackground(g));
        } else super.extractBackground(g, mouseX, mouseY, partialTick);
        g.fill(0, 0, width, height, theme().dim());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        draw(g, mouseX, mouseY, partialTick);
        super.extractRenderState(g, mouseX, mouseY, partialTick);
    }
    *///?} else if >=1.20.5 {
    /*@Override
    public void renderBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        if (behindIsTitle()) {
            parent.render(g, -1, -1, partialTick);
            g.flush();
            renderBlurredBackground(partialTick);
        } else super.renderBackground(g, mouseX, mouseY, partialTick);
        g.fill(0, 0, width, height, theme().dim());
    }

    @Override
    public void render(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g, mouseX, mouseY, partialTick);
        draw(g, mouseX, mouseY, partialTick);
    }
    *///?} else {
    /*@Override
    public void render(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        if (behindIsTitle()) {
            parent.render(g, -1, -1, partialTick);
            // the title screen's text is still batched: draw it now and forget its depth, or it ends up on top
            g.flush();
            com.mojang.blaze3d.systems.RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, net.minecraft.client.Minecraft.ON_OSX);
        } else renderBackground(g);
        g.fill(0, 0, width, height, theme().dim());
        draw(g, mouseX, mouseY, partialTick);
    }
    *///?}

    //? if >=26.1 {
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (pressButtons(event.x(), event.y(), event.button()) || click(event.x(), event.y(), event.button())) return true;
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        releaseButtons(event.x(), event.y());
        release(event.x(), event.y(), event.button());
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        return drag(event.x(), event.y(), event.button(), dx, dy) || super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        return key(event.key()) || super.keyPressed(event);
    }
    //?} else {
    /*@Override
    public boolean mouseClicked(double x, double y, int button) {
        if (pressButtons(x, y, button) || click(x, y, button)) return true;
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        releaseButtons(x, y);
        release(x, y, button);
        return super.mouseReleased(x, y, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        return drag(x, y, button, dx, dy) || super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return key(keyCode) || super.keyPressed(keyCode, scanCode, modifiers);
    }
    *///?}

    //? if >=1.20.5 {
    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        return scroll(x, y, scrollY) || super.mouseScrolled(x, y, scrollX, scrollY);
    }
    //?} else {
    /*@Override
    public boolean mouseScrolled(double x, double y, double amount) {
        return scroll(x, y, amount) || super.mouseScrolled(x, y, amount);
    }
    *///?}

    // --- shared drawing ---

    /** A raised panel in the game's style: light top-left edge, dark bottom-right edge, black outline. */
    public static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h, Theme theme) {
        g.fill(x, y, x + w, y + h, theme.panelEdge());
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, theme.panel());
        g.fill(x + 1, y + 1, x + w - 2, y + 2, theme.panelLight());
        g.fill(x + 1, y + 1, x + 2, y + h - 2, theme.panelLight());
        g.fill(x + 2, y + h - 2, x + w - 1, y + h - 1, theme.panelShade());
        g.fill(x + w - 2, y + 2, x + w - 1, y + h - 1, theme.panelShade());
    }

    /** A sunken well for content: dark top-left edge, light bottom-right edge. */
    public static void well(GuiGraphicsExtractor g, int x, int y, int w, int h, Theme theme) {
        g.fill(x, y, x + w, y + h, theme.well());
        g.fill(x, y, x + w - 1, y + 1, theme.wellShade());
        g.fill(x, y, x + 1, y + h - 1, theme.wellShade());
        g.fill(x + 1, y + h - 1, x + w, y + h, theme.wellLight());
        g.fill(x + w - 1, y + 1, x + w, y + h, theme.wellLight());
    }

    public static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }
}
