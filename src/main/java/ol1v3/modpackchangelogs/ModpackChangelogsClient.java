package ol1v3.modpackchangelogs;


/** Client-only setup, called by each loader's client entry after {@link ModpackChangelogs#init}. Never runs on a dedicated server. */
public final class ModpackChangelogsClient {
    private ModpackChangelogsClient() {
    }

    public static void init() {
        ModpackChangelogs.LOG.info("{} client ready", ModpackChangelogs.NAME);
    }
}
