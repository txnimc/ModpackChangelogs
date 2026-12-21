package ol1v3.modpackchangelogs.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import ol1v3.modpackchangelogs.ModpackChangelogs;
import ol1v3.modpackchangelogs.data.Http;
import toni.lib.utils.VersionUtils;
//? if >=26.4 {
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
//?} else if >=26.1 {
/*import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import net.minecraft.client.renderer.texture.DynamicTexture;
*///?} else {
/*import net.minecraft.client.renderer.texture.DynamicTexture;
*///?}

import javax.imageio.ImageIO;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Pictures from changelogs (PNG, JPG and GIF, the first frame), downloaded and decoded off the game's thread, kept
 * on disk for the next start and turned into textures on the game's thread. Large pictures are scaled down once,
 * smoothly, so they stay sharp and light on video memory.
 */
public final class RemoteImages {
    public enum State { LOADING, READY, FAILED }

    /** A picture: {@code width} and {@code height} are its pixel size, for the aspect ratio. */
    public record Picture(State state, Identifier texture, int width, int height) {
    }

    private static final int MAX_SIDE = 1024;
    private static final Picture LOADING = new Picture(State.LOADING, null, 16, 9);
    private static final Picture FAILED = new Picture(State.FAILED, null, 16, 9);
    private static final Map<String, Picture> PICTURES = new ConcurrentHashMap<>();
    private static Path cacheDir;
    private static int counter;

    private RemoteImages() {
    }

    public static void init(Path dataDir) {
        cacheDir = dataDir.resolve("cache").resolve("images");
    }

    /** The picture at a URL, starting its download the first time it is asked for. */
    public static Picture get(String url) {
        Picture picture = PICTURES.get(url);
        if (picture != null) return picture;
        PICTURES.put(url, LOADING);
        load(url);
        return LOADING;
    }

    private static void load(String url) {
        Path file = cacheDir == null ? null : cacheDir.resolve(hash(url) + ".png");
        CompletableFuture<byte[]> png;
        if (file != null && Files.isRegularFile(file)) {
            png = CompletableFuture.supplyAsync(() -> {
                try {
                    return Files.readAllBytes(file);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }, Http.EXECUTOR);
        } else {
            png = Http.get(url).thenApplyAsync(bytes -> {
                byte[] encoded = toPng(bytes);
                if (file != null) {
                    try {
                        Files.createDirectories(file.getParent());
                        Files.write(file, encoded);
                    } catch (Exception e) {
                        ModpackChangelogs.LOG.warn("Could not keep picture {}", url, e);
                    }
                }
                return encoded;
            }, Http.EXECUTOR);
        }
        png.whenComplete((bytes, error) -> {
            if (error != null) {
                ModpackChangelogs.LOG.warn("Could not load picture {}: {}", url, error.toString());
                PICTURES.put(url, FAILED);
                return;
            }
            Minecraft.getInstance().execute(() -> upload(url, bytes));
        });
    }

    /** Any format Java can read, as a PNG the game can, at most {@link #MAX_SIDE} pixels wide or high. */
    private static byte[] toPng(byte[] bytes) {
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
            if (image == null) throw new IllegalArgumentException("not a picture Java can read");
            image = shrink(image);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(image, "png", out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /** Halves the picture until it fits, which looks far better than one big step. */
    private static BufferedImage shrink(BufferedImage image) {
        BufferedImage current = toArgb(image);
        while (current.getWidth() > MAX_SIDE || current.getHeight() > MAX_SIDE) {
            double factor = Math.max(0.5, (double) MAX_SIDE / Math.max(current.getWidth(), current.getHeight()));
            int width = Math.max(1, (int) Math.round(current.getWidth() * factor));
            int height = Math.max(1, (int) Math.round(current.getHeight() * factor));
            BufferedImage next = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            var graphics = next.createGraphics();
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            graphics.drawImage(current, 0, 0, width, height, null);
            graphics.dispose();
            current = next;
        }
        return current;
    }

    private static BufferedImage toArgb(BufferedImage image) {
        if (image.getType() == BufferedImage.TYPE_INT_ARGB) return image;
        BufferedImage out = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_ARGB);
        var graphics = out.createGraphics();
        graphics.drawImage(image, 0, 0, null);
        graphics.dispose();
        return out;
    }

    private static void upload(String url, byte[] png) {
        try {
            // The byte[] overload copies the whole file onto LWJGL's 64 KB stack on 1.21.1 and older, which
            // crashes the game for any bigger picture. The stream overload reads into ordinary memory.
            NativeImage image = NativeImage.read(new ByteArrayInputStream(png));
            int width = image.getWidth(), height = image.getHeight();
            Identifier id = VersionUtils.resource(ModpackChangelogs.MOD_ID, "changelog_image_" + (counter++));
            //? if >=26.4 {
            TextureResources texture = TextureResources.from2dImage(id::toString, image,
                RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            image.close();
            Minecraft.getInstance().getTextureManager().registerProvider(id, new ExternalTextureProvider(texture));
            //?} else if >=26.1 {
            /*DynamicTexture texture = new DynamicTexture(id::toString, image) {
                {
                    this.sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
                }
            };
            Minecraft.getInstance().getTextureManager().register(id, texture);
            *///?} else {
            /*DynamicTexture texture = new DynamicTexture(image);
            texture.setFilter(true, false);
            Minecraft.getInstance().getTextureManager().register(id, texture);
            *///?}
            PICTURES.put(url, new Picture(State.READY, id, width, height));
        } catch (Exception e) {
            ModpackChangelogs.LOG.warn("Could not show picture {}", url, e);
            PICTURES.put(url, FAILED);
        }
    }

    private static String hash(String text) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            return Integer.toHexString(text.hashCode());
        }
    }
}
