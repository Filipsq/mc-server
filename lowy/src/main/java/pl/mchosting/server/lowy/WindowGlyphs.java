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

    /** With their place in {@code WINDOWS} of the generator (other modules use the numbers between). */
    enum Window {
        GLOWNE(0),
        BRONIE(1),
        ULEPSZENIA(2),
        TARCZE(3),
        PODROZ(4),
        ODRODZENIE(5),
        ODRODZENIE_PYTANIE(6),
        SKRZYNKI(8),
        /** Low header over the title line only: all six rows stay for the animals. */
        ZAGRODA(21),
        DRUZYNA(22),
        BANKIER(24),
        HANDEL(25),
        KOLO(26),
        MIESZALNIK(32),
        KUZNIA(33),
        KUZNIA_MLOT(34),
        ZLOBEK(35),
        ZLOBEK_CZAS(36),
        MIESZALNIK_WYNIK(37),
        KOMPAS(38),
        WYGLAD_ZAGRODY(39);

        private final int index;

        Window(int index) {
            this.index = index;
        }
    }

    /** Every window menu has six rows: the header over row 0, content in rows 1–4, buttons in row 5. */
    static final int ROWS = 6;

    private static final Key FONT = Key.key("mchosting", "okna");
    private static final char FIRST = (char) 0xE200;
    private static final char LEFT = (char) 0xF801;
    private static final char RIGHT = (char) 0xF811;
    private static final int TITLE_X = 8;
    /** Each quarter is 88 pixels wide and moves the pen by 89; two side by side. */
    private static final int ROW_ADVANCE = 2 * 89 - 1;
    /** After the window the pen is at x=177; the counter starts at x=136 (right of the name). */
    private static final int COUNTER_BACK = 177 - 136;

    private WindowGlyphs() {}

    /** The menu's title: the window picture with the pack, else {@code fallback} (MiniMessage). */
    static Component title(Server server, Window window, String fallback) {
        if (!BookGlyphs.packActive(server)) {
            return Text.text(fallback);
        }
        return Component.text(glyphs(window), NamedTextColor.WHITE).font(FONT);
    }

    /**
     * Like {@link #title}, with {@code counter} (MiniMessage, e.g. "12/30") written into the right
     * part of a low header.
     */
    static Component title(Server server, Window window, String fallback, String counter) {
        if (!BookGlyphs.packActive(server)) {
            return Text.text(fallback + " <dark_gray>(" + counter + ")");
        }
        return Component.text(glyphs(window) + left(COUNTER_BACK), NamedTextColor.WHITE)
                .font(FONT)
                .append(Text.text("<white>" + counter).font(Key.key("minecraft", "default")));
    }

    static Component dynamicTitle(Server server, Window window, Component label) {
        if (!BookGlyphs.packActive(server)) {
            return label;
        }
        return Component.text(glyphs(window) + left(177 - TITLE_X), NamedTextColor.WHITE)
                .font(FONT)
                .append(label.font(Key.key("minecraft", "default")));
    }

    static String glyphs(Window window) {
        char first = (char) (FIRST + 4 * window.index);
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
        return move(-pixels);
    }

    /** Characters that move the pen right, or left if {@code pixels} is negative; at most 511 either way. */
    static String move(int pixels) {
        StringBuilder out = new StringBuilder();
        char first = pixels < 0 ? LEFT : RIGHT;
        int rest = Math.abs(pixels);
        for (int bit = 0; rest > 0; bit++, rest >>= 1) {
            if ((rest & 1) != 0) {
                out.append((char) (first + bit));
            }
        }
        return out.toString();
    }
}
