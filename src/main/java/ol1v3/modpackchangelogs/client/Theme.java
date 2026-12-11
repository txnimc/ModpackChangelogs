package ol1v3.modpackchangelogs.client;

import ol1v3.modpackchangelogs.ModpackChangelogsClient;

/**
 * The colors of the mod's screens, dark (the default) or light. Both keep the game's own shapes: a raised panel
 * with a light top-left edge and a dark bottom-right one, sunken wells for content, white-outlined buttons on hover.
 * All colors are ARGB.
 */
public record Theme(
    boolean dark,
    int dim,
    int panel, int panelLight, int panelShade, int panelEdge,
    int well, int wellLight, int wellShade,
    int title, int text, int quiet, int faint,
    int heading, int link, int linkHover,
    int row, int rowHover, int rowSelected, int rowSelectedEdge,
    int button, int buttonLight, int buttonShade, int buttonHover, int buttonText, int buttonDisabledText,
    int rule, int quoteBar, int quoteText, int codeBack, int codeText,
    int scrollTrack, int scrollThumb, int scrollThumbHover,
    int accent, int accentText, int installed, int upcoming
) {
    public static final Theme DARK = new Theme(
        true,
        0xA0000000,
        0xF2202126, 0xFF3A3B43, 0xFF0E0E11, 0xFF000000,
        0xFF141519, 0xFF2C2D33, 0xFF08080A,
        0xFFFFFFFF, 0xFFDCDCE0, 0xFF9A9AA4, 0xFF6C6C76,
        0xFFFFFFFF, 0xFF7DB8FF, 0xFFB5D6FF,
        0x00000000, 0x22FFFFFF, 0xFF2C3E57, 0xFF5D8BC9,
        0xFF34353D, 0xFF4E4F59, 0xFF1A1A1F, 0xFF41424C, 0xFFFFFFFF, 0xFF70707A,
        0xFF33343C, 0xFF4A4B57, 0xFFB4B4BE, 0xFF26272E, 0xFFE8C887,
        0xFF0B0B0D, 0xFF505260, 0xFF7A7C8C,
        0xFF55C254, 0xFF0D2410, 0xFF7DB8FF, 0xFFE8B84A
    );

    public static final Theme LIGHT = new Theme(
        false,
        0x70000000,
        0xF2C6C6C6, 0xFFFFFFFF, 0xFF555555, 0xFF000000,
        0xFFEDEDED, 0xFFFFFFFF, 0xFF8B8B8B,
        0xFF3F3F3F, 0xFF2B2B2B, 0xFF6E6E6E, 0xFF9A9A9A,
        0xFF1C1C1C, 0xFF1F5FBF, 0xFF3F84E8,
        0x00000000, 0x18000000, 0xFFC4D7F2, 0xFF5D8BC9,
        0xFFB4B4B4, 0xFFE2E2E2, 0xFF6A6A6A, 0xFFC4C4C4, 0xFF202020, 0xFF8A8A8A,
        0xFFC2C2C2, 0xFFA8A8A8, 0xFF555555, 0xFFDDDDDD, 0xFF7A4E12,
        0xFFD6D6D6, 0xFF8B8B8B, 0xFF6B6B6B,
        0xFF2E9B2D, 0xFFFFFFFF, 0xFF1F5FBF, 0xFFA8740B
    );

    public static Theme current() {
        return ModpackChangelogsClient.config() == null || ModpackChangelogsClient.config().darkMode.get() ? DARK : LIGHT;
    }
}
