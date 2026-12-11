package ol1v3.modpackchangelogs.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import ol1v3.modpackchangelogs.data.Changelogs;

/**
 * The square Changelog button beside Options: the game's own button with the mod's page icon on it, and a green
 * dot in its corner while an update is out.
 */
public final class ChangelogTitleButton extends Button {
    public ChangelogTitleButton(int x, int y, TitleScreen screen) {
        super(x, y, 20, 20, Component.translatable("modpackchangelogs.button"), button -> Draw.setScreen(new ChangelogScreen(screen, null)), DEFAULT_NARRATION);
        setTooltip(Tooltip.create(Component.translatable("modpackchangelogs.button")));
    }

    private void icon(GuiGraphicsExtractor g) {
        Draw.texture(g, UiButton.Icons.SHEET, getX() + 2, getY() + 2, 16, 16, UiButton.Icons.CHANGELOG * 16, 0, 16, 16, 64, 16, alpha);
        Changelogs data = Changelogs.get();
        if (data != null && data.update() != null) {
            int x = getX() + getWidth() - 6, y = getY() + 1;
            g.fill(x, y, x + 5, y + 5, Draw.fade(0xFF0E2A10, alpha));
            g.fill(x + 1, y + 1, x + 4, y + 4, Draw.fade(Theme.DARK.accent(), alpha));
        }
    }

    //? if >=26.4 {
    @Override
    protected void extractContents(GuiGraphicsExtractor g) {
        extractDefaultSprite(g);
        icon(g);
    }
    //?} else if >=26.1 {
    /*@Override
    protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        extractDefaultSprite(g);
        icon(g);
    }
    *///?} else {
    /*@Override
    protected void renderWidget(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        Component message = getMessage();
        setMessage(Component.empty());
        super.renderWidget(g, mouseX, mouseY, partialTick);
        setMessage(message);
        icon(g);
    }
    *///?}
}
