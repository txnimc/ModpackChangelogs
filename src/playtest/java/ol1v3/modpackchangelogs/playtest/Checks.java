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

        // The checks below press things the way a player does: the mouse is moved, pressed and released through the
        // game's own mouse handler, so the button number is the game's and not the test's.

        // java mpc_title_button  -> clicks the mod's Changelog button on the title screen (a vanilla button: this
        // proves the test's click is a real left click)
        ol1v3.comparator.api.Checks.register("mpc_title_button", () -> {
            if (!(Draw.screen() instanceof TitleScreen title)) return result(false, "the open screen is " + screenName());
            for (var child : title.children()) {
                if (child instanceof ol1v3.modpackchangelogs.client.ChangelogTitleButton b) {
                    return mouseClick(b.getX() + b.getWidth() / 2, b.getY() + b.getHeight() / 2, "clicked the title button");
                }
            }
            return result(false, "no Changelog button on the title screen");
        });
        // java mpc_click Done  -> the mod's own button with this label (theme: the sun and moon button)
        registerWithArgument("mpc_click", arg -> {
            try {
                if (!(Draw.screen() instanceof ol1v3.modpackchangelogs.client.BaseScreen screen)) return result(false, "the open screen is " + screenName());
                var field = ol1v3.modpackchangelogs.client.BaseScreen.class.getDeclaredField("buttons");
                field.setAccessible(true);
                for (Object o : (java.util.List<?>) field.get(screen)) {
                    var b = (ol1v3.modpackchangelogs.client.UiButton) o;
                    boolean wanted = b.label == null ? arg.trim().equals("theme") && b.x > screen.width / 2 && b.y < 20 : b.label.getString().equals(arg.trim());
                    if (b.visible && wanted) return mouseClick(b.x + b.width / 2, b.y + b.height / 2, "clicked " + arg.trim());
                }
                return result(false, "no button " + arg.trim() + " on " + screenName());
            } catch (ReflectiveOperationException e) {
                return result(false, e.toString());
            }
        });
        // java mpc_click_row 2  -> the third version in the list of the changelog screen
        registerWithArgument("mpc_click_row", arg -> {
            try {
                if (!(Draw.screen() instanceof ChangelogScreen screen)) return result(false, "the open screen is " + screenName());
                int index = Integer.parseInt(arg.trim());
                var list = (ol1v3.modpackchangelogs.client.ScrollArea) field(screen, "list");
                var top = ChangelogScreen.class.getDeclaredMethod("listTop");
                top.setAccessible(true);
                int y = list.y + 1 + (int) top.invoke(screen) + 24 * index + 12 - (int) list.offset();
                return mouseClick(list.x + list.width / 3, y, "clicked row " + index);
            } catch (ReflectiveOperationException e) {
                return result(false, e.toString());
            }
        });
        // java mpc_selected_row 2  -> which version of the list is selected
        registerWithArgument("mpc_selected_row", arg -> {
            try {
                if (!(Draw.screen() instanceof ChangelogScreen screen)) return result(false, "the open screen is " + screenName());
                var rows = ChangelogScreen.class.getDeclaredMethod("rows");
                rows.setAccessible(true);
                int index = ((java.util.List<?>) rows.invoke(screen)).indexOf(field(screen, "selected"));
                return result(index == Integer.parseInt(arg.trim()), "selected row " + index + " (" + field(screen, "selected") + "), expected " + arg.trim());
            } catch (ReflectiveOperationException e) {
                return result(false, e.toString());
            }
        });
        // java mpc_key down | up  -> an arrow key on the open screen, with the key number this Minecraft uses
        registerWithArgument("mpc_key", arg -> {
            var screen = Draw.screen();
            if (screen == null) return result(false, "no screen");
            int key = arg.trim().equals("down") ? com.mojang.blaze3d.platform.InputConstants.KEY_DOWN : com.mojang.blaze3d.platform.InputConstants.KEY_UP;
            //? if >=26.4 {
            boolean handled = screen.keyPressed(new net.minecraft.client.input.KeyEvent(key, key, 0, false));
            //?} else if >=1.21.9 {
            /*boolean handled = screen.keyPressed(new net.minecraft.client.input.KeyEvent(key, 0, 0));
            *///?} else {
            /*boolean handled = screen.keyPressed(key, 0, 0);
            *///?}
            return result(handled, "key " + arg.trim() + " (" + key + ") handled: " + handled);
        });
        // java mpc_is_dark true
        registerWithArgument("mpc_is_dark", arg -> {
            boolean dark = ModpackChangelogsClient.config().darkMode.get();
            return result(dark == Boolean.parseBoolean(arg.trim()), "dark mode " + dark + ", expected " + arg.trim());
        });
    }

    private static String screenName() {
        return Draw.screen() == null ? "none" : Draw.screen().getClass().getSimpleName();
    }

    private static Object field(Object screen, String name) throws ReflectiveOperationException {
        var f = screen.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(screen);
    }

    private static final int LEFT = com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT;

    /**
     * A left click the way a player's arrives: the mouse is moved to the GUI position, pressed and released through
     * the game's own mouse handler. The mouse is parked in a corner afterwards, so screenshots show no hover.
     */
    private static ol1v3.comparator.api.Checks.Result mouseClick(int x, int y, String what) {
        try {
            Minecraft mc = Minecraft.getInstance();
            var handler = mc.mouseHandler;
            //? if >=1.21.9 {
            long window = mc.getWindow().handle();
            //?} else {
            /*long window = mc.getWindow().getWindow();
            *///?}
            java.lang.reflect.Method move = null, button = null;
            for (var m : handler.getClass().getDeclaredMethods()) {
                if (m.getName().equals("onMove")) move = m;
                if (m.getName().equals("onButton") || m.getName().equals("onPress")) button = m;
            }
            if (move == null || button == null) return result(false, "the mouse handler has no onMove / onButton");
            move.setAccessible(true);
            button.setAccessible(true);
            moveMouse(move, handler, window, x, y);
            //? if >=1.21.9 {
            button.invoke(handler, window, new net.minecraft.client.input.MouseButtonInfo(LEFT, 0), 1);
            button.invoke(handler, window, new net.minecraft.client.input.MouseButtonInfo(LEFT, 0), 0);
            //?} else {
            /*button.invoke(handler, window, LEFT, 1, 0);
            button.invoke(handler, window, LEFT, 0, 0);
            *///?}
            moveMouse(move, handler, window, 1, 1);
            return result(true, what + " at " + x + "," + y + ", now " + screenName());
        } catch (ReflectiveOperationException e) {
            return result(false, what + ": " + (e.getCause() != null ? e.getCause() : e));
        }
    }

    private static void moveMouse(java.lang.reflect.Method move, Object handler, long window, int x, int y) throws ReflectiveOperationException {
        var w = Minecraft.getInstance().getWindow();
        double px = (x + 0.5) * w.getScreenWidth() / w.getGuiScaledWidth();
        double py = (y + 0.5) * w.getScreenHeight() / w.getGuiScaledHeight();
        if (move.getParameterCount() == 5) move.invoke(handler, window, px, py, 0.0, 0.0);
        else move.invoke(handler, window, px, py);
    }
}
