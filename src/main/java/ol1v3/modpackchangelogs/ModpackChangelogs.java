package ol1v3.modpackchangelogs;

import ol1v3.modpackchangelogs.platform.Platform;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Common entry point. Every loader's entry class (platform/<loader>) calls {@link #init} first, on the client and on
 * a dedicated server. Keep loader-specific code out of here: ask {@link Platform#get()} for what differs.
 */
public final class ModpackChangelogs {
    public static final String MOD_ID = "modpackchangelogs";
    public static final String NAME = "Modpack Changelogs";
    public static final Logger LOG = LoggerFactory.getLogger(NAME);

    private ModpackChangelogs() {
    }

    public static void init(Platform platform) {
        Platform.set(platform);
        LOG.info("{} loaded on {}", NAME, platform.loader());
    }
}
