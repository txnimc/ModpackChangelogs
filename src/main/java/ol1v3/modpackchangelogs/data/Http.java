package ol1v3.modpackchangelogs.data;

import ol1v3.modpackchangelogs.ModpackChangelogs;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Downloads on a background thread of the mod's own, never the game's: a slow or missing connection can't hold up
 * the title screen. Every request gives up after a few seconds.
 */
public final class Http {
    public static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(3, runnable -> {
        Thread thread = new Thread(runnable, ModpackChangelogs.NAME + " download");
        thread.setDaemon(true);
        thread.setPriority(Thread.MIN_PRIORITY);
        return thread;
    });
    private static final HttpClient CLIENT = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(6))
        .followRedirects(HttpClient.Redirect.NORMAL)
        .executor(EXECUTOR)
        .build();

    private Http() {
    }

    /** The body of a URL, or an exception for anything but a 200 answer. */
    public static CompletableFuture<byte[]> get(String url) {
        HttpRequest request;
        try {
            request = HttpRequest.newBuilder(URI.create(encode(url)))
                .timeout(Duration.ofSeconds(12))
                .header("User-Agent", ModpackChangelogs.NAME + " (Minecraft mod)")
                .header("Cache-Control", "no-cache")
                .GET().build();
        } catch (Exception e) {
            return CompletableFuture.failedFuture(e);
        }
        return CLIENT.sendAsync(request, HttpResponse.BodyHandlers.ofByteArray()).thenApply(response -> {
            if (response.statusCode() != 200)
                throw new RuntimeException(new IOException("HTTP " + response.statusCode() + " for " + url));
            return response.body();
        });
    }

    public static CompletableFuture<String> getText(String url) {
        return get(url).thenApply(bytes -> new String(bytes, StandardCharsets.UTF_8));
    }

    /** Spaces and other characters a version name may have ("v62 HF") made safe for a URL. */
    static String encode(String url) {
        StringBuilder out = new StringBuilder(url.length());
        url.codePoints().forEach(c -> {
            if (c == ' ') out.append("%20");
            else if (c > 127) {
                for (byte b : new String(Character.toChars(c)).getBytes(StandardCharsets.UTF_8)) out.append('%').append(String.format("%02X", b & 0xFF));
            } else out.append((char) c);
        });
        return out.toString();
    }
}
