package ol1v3.modpackchangelogs;

import ol1v3.modpackchangelogs.client.RemoteImages;
import ol1v3.modpackchangelogs.config.ClientConfig;
import ol1v3.modpackchangelogs.data.Changelogs;
import ol1v3.modpackchangelogs.data.PackSetup;
import ol1v3.modpackchangelogs.data.SeenUpdates;
import ol1v3.modpackchangelogs.platform.Platform;
import toni.lib.config.ConfigBase;
import toni.lib.config.ConfigType;

import java.nio.file.Path;

/** Client-only setup, called by each loader's client entry after {@link ModpackChangelogs#init}. Never runs on a dedicated server. */
public final class ModpackChangelogsClient {
    private static ClientConfig config;
    private static SeenUpdates seen;

    private ModpackChangelogsClient() {
    }

    public static void init() {
        config = ConfigBase.register(ModpackChangelogs.MOD_ID, ConfigType.CLIENT, ClientConfig::new);
        Path dataDir = Platform.get().gameDir().resolve(ModpackChangelogs.MOD_ID);
        seen = new SeenUpdates(dataDir);
        RemoteImages.init(dataDir);
        // the download starts now, so the title screen usually has the answer when it first shows
        Changelogs.start(PackSetup.read(config, Platform.get().configDir()), dataDir);
        ModpackChangelogs.LOG.info("{} client ready", ModpackChangelogs.NAME);
    }

    public static ClientConfig config() {
        return config;
    }

    public static SeenUpdates seen() {
        return seen;
    }
}
