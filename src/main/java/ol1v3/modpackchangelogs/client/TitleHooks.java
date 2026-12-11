package ol1v3.modpackchangelogs.client;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.contents.TranslatableContents;
import ol1v3.modpackchangelogs.ModpackChangelogsClient;
import ol1v3.modpackchangelogs.config.ClientConfig;
import ol1v3.modpackchangelogs.data.Changelogs;
import ol1v3.modpackchangelogs.data.PackVersion;

import java.util.List;

/**
 * What the mod adds to the title screen: the Changelog button beside Options, and once the pack's versions are
 * known, the update popup (the first time an update is seen) or the update notice in the corner (every later start).
 */
public final class TitleHooks {
    /** Decided once per start: the popup or the notice is shown at most once a session. */
    private static boolean decided;
    /** The update the corner notice is about, and when it started showing; 0 while it hasn't. */
    static PackVersion toastVersion;
    static long toastStart;
    private static long titleSince;

    private TitleHooks() {
    }

    /** At the end of the title screen's init: add the button and the notice. */
    public static List<AbstractWidget> init(TitleScreen screen, List<? extends GuiEventListener> children) {
        List<AbstractWidget> add = new java.util.ArrayList<>();
        ClientConfig config = ModpackChangelogsClient.config();
        if (config == null || Changelogs.get() == null) return add;
        if (titleSince == 0) titleSince = System.currentTimeMillis();
        if (config.titleButton.get()) {
            int[] spot = buttonSpot(screen, children);
            if (spot != null) add.add(new ChangelogTitleButton(spot[0], spot[1], screen));
        }
        add.add(new UpdateToast(screen));
        return add;
    }

    /** Left of Options, moving further left past anything already there (the language button on 1.20.1). */
    private static int[] buttonSpot(TitleScreen screen, List<? extends GuiEventListener> children) {
        AbstractWidget options = null;
        for (GuiEventListener child : children)
            if (child instanceof Button button && button.getMessage().getContents() instanceof TranslatableContents key && key.getKey().equals("menu.options"))
                options = button;
        if (options == null) return null;
        int x = options.getX() - 24, y = options.getY();
        boolean moved = true;
        while (moved && x > 0) {
            moved = false;
            for (GuiEventListener child : children) {
                if (child instanceof AbstractWidget widget && widget.getY() < y + 20 && widget.getY() + widget.getHeight() > y
                    && widget.getX() < x + 20 && widget.getX() + widget.getWidth() > x) {
                    x = widget.getX() - 24;
                    moved = true;
                }
            }
        }
        return new int[]{x, y};
    }

    /** Each tick of the title screen: open the popup or start the notice once the answer is in. */
    public static void tick(TitleScreen screen) {
        if (decided) return;
        Changelogs data = Changelogs.get();
        ClientConfig config = ModpackChangelogsClient.config();
        if (data == null || config == null) return;
        Changelogs.Status status = data.status();
        if (status == Changelogs.Status.LOADING || status == Changelogs.Status.NOT_SET_UP) {
            // the version list is still coming: wait, but not forever
            if (status == Changelogs.Status.NOT_SET_UP || System.currentTimeMillis() - titleSince > 20_000) decided = true;
            return;
        }
        PackVersion update = data.update();
        if (update == null) {
            decided = true;
            return;
        }
        // let the title screen settle, and give the changelog a moment to arrive so the popup opens full
        long shown = System.currentTimeMillis() - titleSince;
        Changelogs.Text text = data.text(update);
        if (shown < 700 || (text.state() == Changelogs.TextState.LOADING && shown < 4000)) return;
        decided = true;
        String repository = data.setup().repository();
        if (config.updatePopup.get() && !ModpackChangelogsClient.seen().popupShown(repository, update)) {
            ModpackChangelogsClient.seen().markPopupShown(repository, update);
            Draw.setScreen(new UpdatePopupScreen(screen, update));
        } else if (config.updateToast.get()) {
            toastVersion = update;
            toastStart = System.currentTimeMillis();
        }
    }
}
