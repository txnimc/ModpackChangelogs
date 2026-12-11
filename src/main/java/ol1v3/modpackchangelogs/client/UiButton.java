package ol1v3.modpackchangelogs.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * A button drawn in the theme, shaped like the game's: a beveled face, a white outline under the mouse. It may show
 * an icon from the mod's icon sheet before its label, or only the icon, and a colored mark (the pack's site color).
 */
public final class UiButton {
    public int x, y, width, height;
    public Component label;
    public Component tooltip;
    public final Runnable action;
    public boolean active = true, visible = true;
    /** An icon of {@link Icons}, or -1. */
    public int icon = -1;
    /** A small color mark at the left, or 0 for none. */
    public int mark;
    /** Drawn pressed in, as a tab that is chosen. */
    public boolean selected;

    public UiButton(int x, int y, int width, int height, Component label, Runnable action) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.label = label;
        this.action = action;
    }

    public UiButton icon(int icon) {
        this.icon = icon;
        return this;
    }

    public UiButton tooltip(Component tooltip) {
        this.tooltip = tooltip;
        return this;
    }

    public UiButton mark(int color) {
        this.mark = color;
        return this;
    }

    public boolean over(double mx, double my) {
        return mx >= x && my >= y && mx < x + width && my < y + height;
    }

    public void draw(GuiGraphicsExtractor g, Font font, Theme theme, int mouseX, int mouseY) {
        if (!visible) return;
        boolean hover = active && over(mouseX, mouseY);
        int face = hover ? theme.buttonHover() : theme.button();
        g.fill(x, y, x + width, y + height, theme.panelEdge());
        g.fill(x + 1, y + 1, x + width - 1, y + height - 1, face);
        if (selected) {
            g.fill(x + 1, y + 1, x + width - 1, y + 2, theme.buttonShade());
            g.fill(x + 1, y + 1, x + 2, y + height - 1, theme.buttonShade());
        } else if (active) {
            g.fill(x + 1, y + 1, x + width - 1, y + 2, theme.buttonLight());
            g.fill(x + 1, y + 1, x + 2, y + height - 2, theme.buttonLight());
            g.fill(x + 1, y + height - 2, x + width - 1, y + height - 1, theme.buttonShade());
            g.fill(x + width - 2, y + 2, x + width - 1, y + height - 1, theme.buttonShade());
        }
        if (hover) {
            int white = theme.dark() ? 0xFFFFFFFF : 0xFFFFFFFF;
            g.fill(x, y, x + width, y + 1, white);
            g.fill(x, y + height - 1, x + width, y + height, white);
            g.fill(x, y, x + 1, y + height, white);
            g.fill(x + width - 1, y, x + width, y + height, white);
        }
        int color = active ? theme.buttonText() : theme.buttonDisabledText();
        int textWidth = label == null ? 0 : font.width(label);
        int content = textWidth + (icon >= 0 ? 16 + (textWidth > 0 ? 3 : 0) : 0) + (mark != 0 ? 7 : 0);
        int cx = x + (width - content) / 2;
        if (mark != 0) {
            int my = y + (height - 4) / 2;
            g.fill(cx, my, cx + 4, my + 4, mark);
            cx += 7;
        }
        if (icon >= 0) {
            Icons.draw(g, icon, cx, y + (height - 16) / 2, active);
            cx += 16 + (textWidth > 0 ? 3 : 0);
        }
        if (label != null && textWidth > 0) {
            // labels too long for the button are cut with an ellipsis
            Component shown = label;
            if (textWidth > width - 8) {
                String cut = font.plainSubstrByWidth(label.getString(), width - 8 - font.width("...")) + "...";
                shown = Component.literal(cut);
                cx = x + 4;
            }
            g.text(font, shown, cx, y + (height - 8) / 2, color, theme.dark());
        }
    }

    /** The mod's 16 by 16 icons, in a row on one sheet. */
    public static final class Icons {
        public static final int CHANGELOG = 0, INFO = 1, SUN = 2, MOON = 3;
        public static final Identifier SHEET = toni.lib.utils.VersionUtils.resource(ol1v3.modpackchangelogs.ModpackChangelogs.MOD_ID, "textures/gui/icons.png");

        private Icons() {
        }

        public static void draw(GuiGraphicsExtractor g, int icon, int x, int y, boolean active) {
            Draw.texture(g, SHEET, x, y, 16, 16, icon * 16, 0, 16, 16, 64, 16);
        }
    }
}
