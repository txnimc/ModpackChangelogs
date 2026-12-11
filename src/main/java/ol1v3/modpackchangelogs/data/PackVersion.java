package ol1v3.modpackchangelogs.data;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * One version of the pack as meta.json lists it.
 *
 * @param releasedAt epoch milliseconds; 0 when the file gives none
 * @param updateType Modpack Update Checker's kind of update ("minor", "minor_breaking", "major"...), lower case
 */
public record PackVersion(String id, long releasedAt, String updateType) {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ROOT);

    /** Announced for a later date: listed, but not counted as out. */
    public boolean upcoming() {
        return releasedAt > System.currentTimeMillis();
    }

    /** The release day in the player's time zone, or empty. */
    public String date() {
        return releasedAt <= 0 ? "" : DATE.format(Instant.ofEpochMilli(releasedAt).atZone(ZoneId.systemDefault()));
    }

    /** "v44" and "44", "V63" and "v63" name the same version. */
    public static String normalize(String id) {
        String out = id == null ? "" : id.trim().toLowerCase(Locale.ROOT);
        return out.startsWith("v") && out.length() > 1 && Character.isDigit(out.charAt(1)) ? out.substring(1) : out;
    }
}
