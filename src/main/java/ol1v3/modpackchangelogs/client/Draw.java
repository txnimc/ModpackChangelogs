package ol1v3.modpackchangelogs.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
//? if >=26.4 {
import net.minecraft.client.gui.GuiPipeline;
//?} else if >=26.1 {
/*import net.minecraft.client.renderer.RenderPipelines;
*///?} else {
/*import com.mojang.blaze3d.systems.RenderSystem;
*///?}

import java.net.URI;
import java.util.List;

/** The drawing and screen calls the mod needs that differ between game versions; everything else is shared. */
public final class Draw {
    private Draw() {
    }

    /** {@code uWidth} by {@code vHeight} of a texture, drawn into width by height. */
    public static void texture(GuiGraphicsExtractor g, Identifier texture, int x, int y, int width, int height,
                               float u, float v, int uWidth, int vHeight, int textureWidth, int textureHeight) {
        //? if >=26.4 {
        g.blit(GuiPipeline.TEXTURED, texture, x, y, u, v, width, height, uWidth, vHeight, textureWidth, textureHeight);
        //?} else if >=26.1 {
        /*g.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v, width, height, uWidth, vHeight, textureWidth, textureHeight);
        *///?} else {
        /*RenderSystem.enableBlend();
        g.blit(texture, x, y, width, height, u, v, uWidth, vHeight, textureWidth, textureHeight);
        RenderSystem.disableBlend();
        *///?}
    }

    /** The same, faded: {@code alpha} 0 to 1. */
    public static void texture(GuiGraphicsExtractor g, Identifier texture, int x, int y, int width, int height,
                               float u, float v, int uWidth, int vHeight, int textureWidth, int textureHeight, float alpha) {
        if (alpha >= 1f) {
            texture(g, texture, x, y, width, height, u, v, uWidth, vHeight, textureWidth, textureHeight);
            return;
        }
        //? if >=26.4 {
        g.blit(GuiPipeline.TEXTURED, texture, x, y, u, v, width, height, uWidth, vHeight, textureWidth, textureHeight, net.minecraft.util.ARGB.white(alpha));
        //?} else if >=26.1 {
        /*g.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v, width, height, uWidth, vHeight, textureWidth, textureHeight, net.minecraft.util.ARGB.white(alpha));
        *///?} else {
        /*RenderSystem.enableBlend();
        g.setColor(1f, 1f, 1f, alpha);
        g.blit(texture, x, y, width, height, u, v, uWidth, vHeight, textureWidth, textureHeight);
        g.setColor(1f, 1f, 1f, 1f);
        RenderSystem.disableBlend();
        *///?}
    }

    /** A color with its alpha multiplied by {@code alpha}. */
    public static int fade(int argb, float alpha) {
        int a = Math.round((argb >>> 24) * Math.max(0f, Math.min(1f, alpha)));
        return (a << 24) | (argb & 0xFFFFFF);
    }

    /** A whole texture drawn into width by height. */
    public static void image(GuiGraphicsExtractor g, Identifier texture, int x, int y, int width, int height) {
        texture(g, texture, x, y, width, height, 0, 0, 1, 1, 1, 1);
    }

    public static void push(GuiGraphicsExtractor g) {
        //? if >=26.1 {
        g.pose().pushMatrix();
        //?} else {
        /*g.pose().pushPose();
        *///?}
    }

    public static void pop(GuiGraphicsExtractor g) {
        //? if >=26.1 {
        g.pose().popMatrix();
        //?} else {
        /*g.pose().popPose();
        *///?}
    }

    public static void translate(GuiGraphicsExtractor g, float x, float y) {
        //? if >=26.1 {
        g.pose().translate(x, y);
        //?} else {
        /*g.pose().translate(x, y, 0);
        *///?}
    }

    public static void scale(GuiGraphicsExtractor g, float scale) {
        //? if >=26.1 {
        g.pose().scale(scale, scale);
        //?} else {
        /*g.pose().scale(scale, scale, 1);
        *///?}
    }

    /** A tooltip at the mouse; on old versions drawn at once, so call it last. */
    public static void tooltip(GuiGraphicsExtractor g, Font font, List<FormattedCharSequence> lines, int x, int y) {
        //? if >=26.1 {
        g.setTooltipForNextFrame(font, lines, x, y);
        //?} else {
        /*g.renderTooltip(font, lines, x, y);
        *///?}
    }

    public static void tooltip(GuiGraphicsExtractor g, Font font, Component text, int x, int y) {
        tooltip(g, font, font.split(text, 220), x, y);
    }

    /** Asks before opening a web page, as chat links do. */
    public static void confirmLink(Screen parent, String url) {
        //? if >=26.1 {
        ConfirmLinkScreen.confirmLinkNow(parent, URI.create(url), false);
        //?} else if >=1.21 {
        /*ConfirmLinkScreen.confirmLinkNow(parent, url, false);
        *///?} else {
        /*ConfirmLinkScreen.confirmLinkNow(url, parent, false);
        *///?}
    }

    /** Opens a web page the pack itself names (its CurseForge or Modrinth page) without asking. */
    public static void openLink(String url) {
        try {
            //? if >=26.4 {
            com.mojang.blaze3d.Blaze3D.openUri(URI.create(url));
            //?} else if >=26.1 {
            /*net.minecraft.util.Util.getPlatform().openUri(URI.create(url));
            *///?} else {
            /*net.minecraft.Util.getPlatform().openUri(URI.create(url));
            *///?}
        } catch (Exception e) {
            ol1v3.modpackchangelogs.ModpackChangelogs.LOG.warn("Could not open {}", url, e);
        }
    }

    public static void setScreen(Screen screen) {
        Minecraft.getInstance().gui.setScreen(screen);
    }

    public static Screen screen() {
        return Minecraft.getInstance().gui.screen();
    }

    public static void clickSound() {
        //? if >=26.4 {
        Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
            net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK));
        //?} else {
        /*Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
            net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1f));
        *///?}
    }
}
