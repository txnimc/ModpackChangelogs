package ol1v3.modpackchangelogs.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import ol1v3.modpackchangelogs.ModpackChangelogs;
import ol1v3.modpackchangelogs.config.ClientConfig;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Which pack this instance is and where its changelogs are, from this mod's config first, then Modpack Update
 * Checker's config.json and modpack-info.txt, then Better Compatibility Checker's bcc-common.toml.
 *
 * @param repository  the pack's folder URL, ending in a slash; empty when nothing is set up
 * @param info        the text of the Modpack Info page (markdown); empty for none
 */
public record PackSetup(String repository, String name, String author, String installed, String curseforgeUrl,
                        String modrinthUrl, String info) {

    public boolean configured() {
        return !repository.isEmpty();
    }

    public static PackSetup read(ClientConfig config, Path configDir) {
        JsonObject mpuc = readJson(configDir.resolve("modpack-update-checker").resolve("config.json"));
        String bcc = readText(configDir.resolve("bcc-common.toml"));
        boolean bccEnabled = mpuc == null || bool(mpuc, "bccEnabled", true);

        String repository = first(config.repository.get(), string(mpuc, "githubRepo"), string(mpuc, "updateCheckerId"));
        if (!repository.isEmpty() && !repository.endsWith("/")) repository += "/";

        String installed = first(config.installedVersion.get(), bccEnabled ? toml(bcc, "modpackVersion") : "", string(mpuc, "currentVersion"));
        String name = first(config.packName.get(), toml(bcc, "modpackName"), string(mpuc, "modpackName"));
        String author = first(config.packAuthor.get(), string(mpuc, "modpackAuthor"));

        String curseforge = config.curseforge.get().trim();
        if (curseforge.isEmpty()) curseforge = toml(bcc, "modpackProjectID");
        if (curseforge.matches("\\d+")) curseforge = "https://www.curseforge.com/projects/" + curseforge;
        String modrinth = config.modrinth.get().trim();
        if (!modrinth.isEmpty() && !modrinth.contains("/")) modrinth = "https://modrinth.com/modpack/" + modrinth;

        String info = readText(configDir.resolve(ModpackChangelogs.MOD_ID).resolve("info.md"));
        if (info.isBlank()) info = readText(configDir.resolve("modpack-update-checker").resolve("modpack-info.txt"));
        return new PackSetup(repository, name, author, installed, curseforge, modrinth, info.strip());
    }

    private static String first(String... values) {
        for (String value : values)
            if (value != null && !value.isBlank()) return value.trim();
        return "";
    }

    private static String readText(Path file) {
        try {
            return Files.isRegularFile(file) ? Files.readString(file, StandardCharsets.UTF_8) : "";
        } catch (Exception e) {
            ModpackChangelogs.LOG.warn("Could not read {}", file, e);
            return "";
        }
    }

    private static JsonObject readJson(Path file) {
        String text = readText(file);
        if (text.isBlank()) return null;
        try {
            JsonElement element = JsonParser.parseString(text);
            return element.isJsonObject() ? element.getAsJsonObject() : null;
        } catch (Exception e) {
            ModpackChangelogs.LOG.warn("Could not parse {}", file, e);
            return null;
        }
    }

    /** A value at the top of the object or in its "advanced" section. */
    private static JsonElement find(JsonObject json, String key) {
        if (json == null) return null;
        if (json.has(key)) return json.get(key);
        if (json.has("advanced") && json.get("advanced").isJsonObject() && json.getAsJsonObject("advanced").has(key))
            return json.getAsJsonObject("advanced").get(key);
        return null;
    }

    private static String string(JsonObject json, String key) {
        JsonElement element = find(json, key);
        return element != null && element.isJsonPrimitive() ? element.getAsString() : "";
    }

    private static boolean bool(JsonObject json, String key, boolean otherwise) {
        JsonElement element = find(json, key);
        return element != null && element.isJsonPrimitive() ? element.getAsBoolean() : otherwise;
    }

    /** A key = value line of a TOML file, quotes taken off: enough for bcc-common.toml. */
    private static String toml(String text, String key) {
        Matcher matcher = Pattern.compile("(?m)^\\s*" + Pattern.quote(key) + "\\s*=\\s*\"?([^\"\\r\\n#]*)\"?").matcher(text);
        return matcher.find() ? matcher.group(1).trim() : "";
    }
}
