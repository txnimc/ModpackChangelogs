package ol1v3.modpackchangelogs.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import ol1v3.modpackchangelogs.ModpackChangelogs;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The pack's versions and their changelogs, from its repository folder: {@code meta.json} lists the versions,
 * {@code versions/<version>/changelog.txt} holds each changelog (markdown). Modpack Update Checker's layout, so the
 * same folders serve both mods.
 *
 * <p>Everything downloaded is kept on disk, and what was kept is shown first: offline, or when GitHub is slow or
 * refuses, the screens still have the last versions and changelogs seen. Nothing here blocks the calling thread;
 * screens read the current state each frame and lay out again when {@link #generation()} changes.
 */
public final class Changelogs {
    public enum Status { NOT_SET_UP, LOADING, ONLINE, OFFLINE, FAILED }

    public enum TextState { LOADING, READY, FAILED }

    /** A changelog's text, or why there is none yet. */
    public record Text(TextState state, String markdown) {
    }

    private static Changelogs instance;

    private final PackSetup setup;
    private final Path cacheDir;
    private volatile List<PackVersion> versions = List.of();
    private volatile Status status;
    private final Map<String, Text> texts = new ConcurrentHashMap<>();
    /** Versions whose changelog was asked for in this session: each is downloaded once a session at most. */
    private final Map<String, Boolean> requested = new ConcurrentHashMap<>();
    private volatile int generation;

    private Changelogs(PackSetup setup, Path dataDir) {
        this.setup = setup;
        this.cacheDir = dataDir.resolve("cache").resolve(shortHash(setup.repository()));
        this.status = setup.configured() ? Status.LOADING : Status.NOT_SET_UP;
    }

    public static Changelogs get() {
        return instance;
    }

    /** Reads what was kept, then asks the repository for what is new. Call once, early in the client's start. */
    public static void start(PackSetup setup, Path dataDir) {
        instance = new Changelogs(setup, dataDir);
        if (setup.configured()) instance.load();
        else ModpackChangelogs.LOG.info("No changelog repository is set up: set one in config/{}-client.toml", ModpackChangelogs.MOD_ID);
    }

    public PackSetup setup() {
        return setup;
    }

    public Status status() {
        return status;
    }

    public List<PackVersion> versions() {
        return versions;
    }

    /** Changes whenever the versions or any changelog text changed. */
    public int generation() {
        return generation;
    }

    /** Fetches the meta again (the Retry button). */
    public void reload() {
        if (!setup.configured()) return;
        status = Status.LOADING;
        requested.clear();
        changed();
        fetchMeta();
    }

    // --- what the screens ask ---

    /** The newest version out now (not one announced for later), or null. */
    public PackVersion latest() {
        PackVersion latest = null;
        long now = System.currentTimeMillis();
        for (PackVersion version : versions)
            if (version.releasedAt() <= now) latest = version;
        return latest;
    }

    /** The version this instance has, or null when it is not set or not in the list. */
    public PackVersion installed() {
        String want = PackVersion.normalize(setup.installed());
        if (want.isEmpty()) return null;
        for (PackVersion version : versions)
            if (PackVersion.normalize(version.id()).equals(want)) return version;
        return null;
    }

    /** The newest version when it is newer than the one installed; null when up to date or unknown. */
    public PackVersion update() {
        PackVersion latest = latest(), installed = installed();
        if (latest == null || installed == null) return null;
        return versions.indexOf(latest) > versions.indexOf(installed) ? latest : null;
    }

    /** A version's changelog: kept text at once, and a download of the current one once per session. */
    public Text text(PackVersion version) {
        if (requested.putIfAbsent(version.id(), Boolean.TRUE) == null) fetchText(version);
        Text text = texts.get(version.id());
        return text != null ? text : new Text(TextState.LOADING, "");
    }

    // --- loading ---

    private void load() {
        Http.EXECUTOR.execute(() -> {
            try {
                Path kept = cacheDir.resolve("meta.json");
                if (Files.isRegularFile(kept)) {
                    versions = parseMeta(Files.readString(kept, StandardCharsets.UTF_8));
                    for (PackVersion version : versions) {
                        Path file = textFile(version);
                        if (Files.isRegularFile(file))
                            texts.put(version.id(), new Text(TextState.READY, Files.readString(file, StandardCharsets.UTF_8)));
                    }
                    changed();
                }
            } catch (Exception e) {
                ModpackChangelogs.LOG.warn("Could not read the kept changelogs in {}", cacheDir, e);
            }
            fetchMeta();
        });
    }

    private void fetchMeta() {
        Http.getText(setup.repository() + "meta.json").whenComplete((body, error) -> {
            if (error != null) {
                ModpackChangelogs.LOG.warn("Could not download the pack's version list from {}: {}", setup.repository(), rootMessage(error));
                status = versions.isEmpty() ? Status.FAILED : Status.OFFLINE;
                changed();
                return;
            }
            try {
                List<PackVersion> parsed = parseMeta(body);
                versions = parsed;
                status = Status.ONLINE;
                write(cacheDir.resolve("meta.json"), body);
            } catch (Exception e) {
                ModpackChangelogs.LOG.warn("The pack's meta.json could not be read", e);
                status = versions.isEmpty() ? Status.FAILED : Status.OFFLINE;
            }
            changed();
            // what the title screen will show: the newest changelog, for the popup
            PackVersion update = update();
            if (update != null) text(update);
        });
    }

    private void fetchText(PackVersion version) {
        String url = setup.repository() + "versions/" + version.id() + "/changelog.txt";
        Http.getText(url).whenComplete((body, error) -> {
            if (error != null) {
                ModpackChangelogs.LOG.warn("Could not download the changelog of {}: {}", version.id(), rootMessage(error));
                texts.putIfAbsent(version.id(), new Text(TextState.FAILED, ""));
            } else {
                texts.put(version.id(), new Text(TextState.READY, body));
                write(textFile(version), body);
            }
            changed();
        });
    }

    private void changed() {
        generation++;
    }

    static List<PackVersion> parseMeta(String json) {
        JsonObject meta = JsonParser.parseString(json).getAsJsonObject();
        JsonArray array = meta.getAsJsonArray("versions");
        List<PackVersion> out = new ArrayList<>();
        if (array == null) return out;
        for (JsonElement element : array) {
            // a plain list of names ("1.7", "1.8") is enough, oldest first
            if (element.isJsonPrimitive()) out.add(new PackVersion(element.getAsString(), 0L, ""));
            if (!element.isJsonObject()) continue;
            JsonObject object = element.getAsJsonObject();
            if (!object.has("id")) continue;
            long releasedAt = object.has("releasedAt") && object.get("releasedAt").isJsonPrimitive() ? object.get("releasedAt").getAsLong() : 0L;
            String type = object.has("updateType") && object.get("updateType").isJsonPrimitive() ? object.get("updateType").getAsString() : "";
            out.add(new PackVersion(object.get("id").getAsString(), releasedAt, type.toLowerCase(Locale.ROOT)));
        }
        // the file is usually in release order already; a stable sort keeps the author's order for equal times
        if (out.stream().allMatch(v -> v.releasedAt() > 0)) out.sort(java.util.Comparator.comparingLong(PackVersion::releasedAt));
        return Collections.unmodifiableList(out);
    }

    private Path textFile(PackVersion version) {
        return cacheDir.resolve("versions").resolve(shortHash(version.id()) + ".md");
    }

    private static void write(Path file, String text) {
        try {
            Files.createDirectories(file.getParent());
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(temp, text, StandardCharsets.UTF_8);
            Files.move(temp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            ModpackChangelogs.LOG.warn("Could not keep {}", file, e);
        }
    }

    static String shortHash(String text) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-1").digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest, 0, 8);
        } catch (Exception e) {
            return Integer.toHexString(text.hashCode());
        }
    }

    static String rootMessage(Throwable error) {
        while (error.getCause() != null) error = error.getCause();
        return error.getClass().getSimpleName() + (error.getMessage() != null ? ": " + error.getMessage() : "");
    }
}
