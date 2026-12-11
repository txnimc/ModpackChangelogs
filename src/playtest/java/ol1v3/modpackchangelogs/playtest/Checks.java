package ol1v3.modpackchangelogs.playtest;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import ol1v3.comparator.api.CheckSet;
import ol1v3.modpackchangelogs.ModpackChangelogsClient;
import ol1v3.modpackchangelogs.client.ChangelogScreen;
import ol1v3.modpackchangelogs.client.Draw;
import ol1v3.modpackchangelogs.client.UpdatePopupScreen;
import ol1v3.modpackchangelogs.data.Changelogs;
import ol1v3.modpackchangelogs.data.PackSetup;
import ol1v3.modpackchangelogs.data.PackVersion;
import ol1v3.modpackchangelogs.platform.Platform;

import static ol1v3.comparator.api.Checks.registerWithArgument;
import static ol1v3.comparator.api.Checks.result;

/**
 * Checks for the screenshot scripts: point the mod at a pack, open its screens, pick versions, switch the theme,
 * change the GUI scale and the window size.
 */
public final class Checks implements CheckSet {
    @Override
    public void register() {
        ol1v3.comparator.api.Checks.register("platform", () -> result(Platform.get() != null, "platform " + (Platform.get() == null ? "missing" : Platform.get().loader())));

        // java mpc_pack <repository> | <installed> | <name> | <author> | <curseforge>
        registerWithArgument("mpc_pack", arg -> {
            String[] p = arg.split("\\|", -1);
            String info = "If you are using the CurseForge Launcher, you can update the modpack by clicking the **Change Version** button "
                + "within the launcher.\n\nUpdating will not damage your world, unless the changelog says so. Make a copy of your "
                + "saves folder first all the same. Need help? Join our discord at https://lunapixel.studio/discord.";
            PackSetup setup = new PackSetup(p[0].trim(), p[2].trim(), p[3].trim(), p[1].trim(), p[4].trim(), "", info);
            java.nio.file.Path dataDir = Platform.get().gameDir().resolve("modpackchangelogs");
            try {
                // a fresh start: the popup not yet seen, the title screen not yet decided
                java.nio.file.Files.deleteIfExists(dataDir.resolve("seen.json"));
                var seen = ModpackChangelogsClient.class.getDeclaredField("seen");
                seen.setAccessible(true);
                seen.set(null, new ol1v3.modpackchangelogs.data.SeenUpdates(dataDir));
                var hooks = Class.forName("ol1v3.modpackchangelogs.client.TitleHooks");
                for (String field : new String[]{"decided", "titleSince", "toastStart"}) {
                    var f = hooks.getDeclaredField(field);
                    f.setAccessible(true);
                    if (f.getType() == boolean.class) f.setBoolean(null, false);
                    else f.setLong(null, 0L);
                }
            } catch (Exception e) {
                return result(false, e.toString());
            }
            Changelogs.start(setup, dataDir);
            return result(true, "pack set to " + p[0].trim());
        });
        ol1v3.comparator.api.Checks.register("mpc_ready", () -> {
            Changelogs data = Changelogs.get();
            return result(data.status() == Changelogs.Status.ONLINE, "status " + data.status() + ", " + data.versions().size()
                + " versions, update " + data.update() + ", installed " + data.installed());
        });
        ol1v3.comparator.api.Checks.register("mpc_title", () -> {
            Draw.setScreen(new TitleScreen());
            return result(true, "title screen");
        });
        // java mpc_popup [version id]: the popup for that version, else for the update
        registerWithArgument("mpc_popup", arg -> {
            Changelogs data = Changelogs.get();
            PackVersion version = data.update() != null ? data.update() : data.latest();
            for (PackVersion v : data.versions()) if (v.id().equals(arg.trim())) version = v;
            Draw.setScreen(new UpdatePopupScreen(new TitleScreen(), version));
            return result(version != null, "popup for " + version);
        });
        registerWithArgument("mpc_changelog", arg -> {
            Changelogs data = Changelogs.get();
            PackVersion version = null;
            for (PackVersion v : data.versions()) if (v.id().equals(arg.trim())) version = v;
            Draw.setScreen(new ChangelogScreen(new TitleScreen(), version));
            return result(arg.isBlank() || version != null, "changelog " + version);
        });
        registerWithArgument("mpc_dark", arg -> {
            ModpackChangelogsClient.config().darkMode.set(Boolean.parseBoolean(arg.trim()));
            return result(true, "dark " + arg.trim());
        });
        registerWithArgument("mpc_scale", arg -> {
            Minecraft mc = Minecraft.getInstance();
            mc.options.guiScale().set(Integer.parseInt(arg.trim()));
            //? if >=26.1 {
            mc.resizeGui();
            //?} else {
            /*mc.resizeDisplay();
            *///?}
            return result(true, "gui scale " + arg.trim());
        });
        // java mpc_window 1920x1080
        registerWithArgument("mpc_window", arg -> {
            String[] size = arg.trim().split("x");
            Minecraft.getInstance().getWindow().setWindowed(Integer.parseInt(size[0]), Integer.parseInt(size[1]));
            return result(true, "window " + arg.trim());
        });
        ol1v3.comparator.api.Checks.register("mpc_toast", () -> {
            try {
                var hooks = Class.forName("ol1v3.modpackchangelogs.client.TitleHooks");
                var version = hooks.getDeclaredField("toastVersion");
                var start = hooks.getDeclaredField("toastStart");
                version.setAccessible(true);
                start.setAccessible(true);
                Changelogs data = Changelogs.get();
                version.set(null, data.update() != null ? data.update() : data.latest());
                start.set(null, System.currentTimeMillis() - 400);
                return result(true, "toast shown");
            } catch (Exception e) {
                return result(false, e.toString());
            }
        });
    }
}
