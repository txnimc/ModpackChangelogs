package ol1v3.modpackchangelogs.config;

import toni.lib.config.ConfigBase;

/**
 * config/modpackchangelogs-client.toml, read and written by TxniLib. Every pack setting may be left empty: it is then
 * taken from an existing Modpack Update Checker setup (config/modpack-update-checker/config.json) and from Better
 * Compatibility Checker (config/bcc-common.toml), so a pack can switch over without changing its configs.
 */
public class ClientConfig extends ConfigBase {

    public final ConfigGroup pack = group(0, "Pack",
        "The modpack this instance is. Empty values are read from Modpack Update Checker's and Better Compatibility Checker's configs.");

    public final ConfigString repository = s("", "Repository",
        "Where the changelogs live: the raw URL of the pack's folder, holding meta.json and versions/<version>/changelog.txt.",
        "Example: https://raw.githubusercontent.com/LunaPixelStudios/Modpack-Update-Checker/new/bmc4forge/");
    public final ConfigString packName = s("", "Pack Name", "The name shown above the changelogs.");
    public final ConfigString packAuthor = s("", "Pack Author", "Shown as \"By <author>\" under the name.");
    public final ConfigString installedVersion = s("", "Installed Version",
        "The version of the pack this instance has, as it is named in meta.json (for example v63).");
    public final ConfigString curseforge = s("", "CurseForge",
        "The pack's CurseForge page: a full URL or the project id. Empty: the project id from Better Compatibility Checker.");
    public final ConfigString modrinth = s("", "Modrinth", "The pack's Modrinth page: a full URL or the project slug. Empty: no Modrinth button.");

    public final ConfigGroup display = group(0, "Display", "What the mod shows on the title screen.");

    public final ConfigBool titleButton = b(true, "Title Button", "A Changelog button next to Options on the title screen.");
    public final ConfigBool updatePopup = b(true, "Update Popup",
        "When a new pack version is out, show its changelog once on the title screen.");
    public final ConfigBool updateToast = b(true, "Update Toast",
        "After the popup was seen, remind of the update with a small notice in the corner at each start.");
    public final ConfigBool darkMode = b(true, "Dark Mode", "Draw the changelog screens dark. The sun and moon button on the screen switches it too.");

    @Override
    public String getName() {
        return "client";
    }
}
