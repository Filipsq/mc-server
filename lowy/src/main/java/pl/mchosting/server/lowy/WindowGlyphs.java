package pl.mchosting.server.lowy;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Server;

/**
 * Titles of the smaller menus with the server resource pack: four characters of the font {@code
 * mchosting:okna} draw a dark 6 row window with a coloured header (the menu's name) over the title
 * line and the first row, so these menus leave row 0 empty. Without the pack the plain title shows.
 * Must match {@code windows()} in {@code resourcepack/generator.py}.
 */
final class WindowGlyphs {

    /** In the order of {@code WINDOWS} in the generator (the hub's profile is the last one there). */
    enum Window {
        GLOWNE,
        BRONIE,
        ULEPSZENIA,
        TARCZE,
        PODROZ,
        ODRODZENIE,
        ODRODZENIE_PYTANIE,
        WYGLAD,
        SKRZYNKI,
        SLADY
    }

    /** Every window menu has six rows: the header over row 0, content in rows 1–4, buttons in row 5. */
    static final int ROWS = 6;

    private static final Key FONT = Key.key("mchosting", "okna");
    private static final char FIRST = (char) 0xE200;
    private static final char LEFT = (char) 0xF801;
    private static final int TITLE_X = 8;
    /** Each quarter is 88 pixels wide and moves the pen by 89; two side by side. */
    private static final int ROW_ADVANCE = 2 * 89 - 1;

    private WindowGlyphs() {}

    /** The menu's title: the window picture with the pack, else {@code fallback} (MiniMessage). */
    static Component title(Server server, Window window, String fallback) {
        if (!BookGlyphs.packActive(server)) {
            return Text.text(fallback);
        }
        return Component.text(glyphs(window), NamedTextColor.WHITE).font(FONT);
    }

    static String glyphs(Window window) {
        char first = (char) (FIRST + 4 * window.ordinal());
        return left(TITLE_X)
                + first
                + left(1)
                + (char) (first + 1)
                + left(ROW_ADVANCE)
                + (char) (first + 2)
                + left(1)
                + (char) (first + 3);
    }

    /** Characters that move the pen left by {@code pixels}, at most 511. */
    private static String left(int pixels) {
        StringBuilder out = new StringBuilder();
        int rest = pixels;
        for (int bit = 0; rest > 0; bit++, rest >>= 1) {
            if ((rest & 1) != 0) {
                out.append((char) (LEFT + bit));
            }
        }
        return out.toString();
    }
}
