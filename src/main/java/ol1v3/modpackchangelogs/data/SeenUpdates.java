package ol1v3.modpackchangelogs.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import ol1v3.modpackchangelogs.ModpackChangelogs;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Which updates already had their popup, kept in {@code <game folder>/modpackchangelogs/seen.json} so it outlives
 * restarts and pack updates (an update replaces the config folder's files, not this one). Each entry is the
 * repository and the version, so two packs sharing a game folder don't mix.
 */
public final class SeenUpdates {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private final Path file;
    private final Set<String> popups = new LinkedHashSet<>();

    public SeenUpdates(Path dataDir) {
        this.file = dataDir.resolve("seen.json");
        try {
            if (Files.isRegularFile(file)) {
                JsonObject json = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
                if (json.has("popups")) json.getAsJsonArray("popups").forEach(e -> popups.add(e.getAsString()));
            }
        } catch (Exception e) {
            ModpackChangelogs.LOG.warn("Could not read {}", file, e);
        }
    }

    public synchronized boolean popupShown(String repository, PackVersion version) {
        return popups.contains(key(repository, version));
    }

    public synchronized void markPopupShown(String repository, PackVersion version) {
        if (!popups.add(key(repository, version))) return;
        JsonObject json = new JsonObject();
        JsonArray array = new JsonArray();
        popups.forEach(array::add);
        json.add("popups", array);
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, GSON.toJson(json), StandardCharsets.UTF_8);
        } catch (Exception e) {
            ModpackChangelogs.LOG.warn("Could not write {}", file, e);
        }
    }

    private static String key(String repository, PackVersion version) {
        return repository + "|" + PackVersion.normalize(version.id());
    }
}
