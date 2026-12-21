package pl.mchosting.server.legendy;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.Player;

/**
 * The painted windows of the area "menu" and the live parts written into their titles. Every number
 * here mirrors {@code resourcepack/legendy_gui_menu.py} (window indices, digit lines, overlays).
 */
final class MenuArt {
    // Window indices (legendy_gui_menu.py: HOME, COMPASS, ...).
    static final int HOME = 0, COMPASS = 1, STATS = 2, MAP_FIRST = 3, CHALLENGES = 13, EGG = 14, HATCHERY = 15;
    static final int ARMORY = 16, BOARD = 17;
    /** Windows of the hatchery rebuild: where to go in the hatchery (compass) and the result of a hatch. */
    static final int HATCH_TRAVEL = 30, HATCH_RESULT = 31;

    /** Width of the window in GUI pixels; header counters are right-aligned at {@code RIGHT}. */
    static final int RIGHT = 176 - 11;

    // Digit lines (index into LINES of the Python side).
    static final int PILL_TOP = 0, PILL_BOTTOM = 1, ROW4 = 5, ROW5 = 6, CARD_ROW1 = 7, PRICE = 9, BUTTONS = 10;
    static final int HEADER_PILL = 11, COMPACT_PILL = 12;
    // Small digit lines (SMALL_LINES).
    static final int SMALL_ODDS = 0, SMALL_GUARANTEE = 1, SMALL_SHELF_TOP = 2, SMALL_SHELF_BOTTOM = 3;

    static final String CHARSET = "0123456789/%.:+-x◆s";
    private static final int DIGITS = 0xE300, SMALL = 0xE290, STRIDE = 0x13;

    // Overlays: character and width in GUI pixels.
    static final char LOCK = '\uE2FF', CARD = '\uE2FE', SEALED = '\uE2FD', NIGHTMARE = '\uE2FC';
    static final char PIP = '\uE2FB', PIP_GOLD = '\uE2FA';
    static final int LOCK_WIDTH = 12, CARD_WIDTH = 38, SEALED_WIDTH = 150, NIGHTMARE_WIDTH = 52, PIP_WIDTH = 9;
    // Egg window: the name of region r is REGION_NAME + r; one of three status strips in the bottom row.
    static final char REGION_NAME = '\uE2DC', EGG_NEED = '\uE2E6', EGG_SHORT = '\uE2E7', EGG_READY = '\uE2E8';
    static final int REGION_NAME_WIDTH = 62, EGG_STATUS_WIDTH = 122;

    private static final Key FONT = Key.key("mchosting", "legendy_gui");
    private static final Key DEFAULT = Key.key("minecraft", "default");

    private MenuArt() {}

    /** First character of window {@code index}. */
    static int window(int index) {
        return LegendStyle.MENU + 4 * index;
    }

    /** Pen advance of {@code c} in the normal digits (glyph width + 1). */
    static int advance(char c) {
        return c == '.' || c == ':' ? 3 : c == ' ' ? 4 : 6;
    }

    /** Pen advance of {@code c} in the small digits. */
    static int smallAdvance(char c) {
        return c == '.' || c == ':' ? 2 : c == ' ' ? 3 : 4;
    }

    /** Width in pixels of {@code value} written with the normal (or small) digits. */
    static int width(String value, boolean small) {
        int width = -1;
        for (char c : value.toCharArray()) width += small ? smallAdvance(c) : advance(c);
        return Math.max(0, width);
    }

    /** The glyphs that write {@code value} on digit line {@code line} (spaces become pen moves). */
    static String chars(String value, int line, boolean small) {
        StringBuilder chars = new StringBuilder();
        int base = (small ? SMALL : DIGITS) + STRIDE * line;
        for (char c : value.toCharArray()) {
            int index = CHARSET.indexOf(c);
            if (index < 0) chars.append(LegendStyle.move(small ? smallAdvance(' ') : advance(' ')));
            else chars.append((char) (base + index));
        }
        return chars.toString();
    }

    enum Align {
        LEFT,
        CENTER,
        RIGHT
    }

    /** The window's title: the painted window plus live digits, overlays and one text label. */
    static final class Title {
        private final int window;
        private Component parts = Component.empty();
        private Component label;
        private int labelX;
        private int pen;

        Title(int index) {
            this(window(index), true);
        }

        /** A title over the window whose first character is {@code firstChar} (another area's window). */
        Title(int firstChar, boolean raw) {
            this.window = firstChar;
        }

        private Title glyphs(String chars, int x, int width, TextColor color) {
            parts = parts.append(
                    Component.text(LegendStyle.move(x - pen) + chars, color).font(FONT));
            pen = x + width;
            return this;
        }

        /** Writes {@code value} (characters of {@link #CHARSET}, spaces) on digit line {@code line}. */
        Title digits(String value, int line, int x, Align align, String hex) {
            return write(value, line, x, align, hex, false);
        }

        Title small(String value, int line, int x, Align align, String hex) {
            return write(value, line, x, align, hex, true);
        }

        private Title write(String value, int line, int x, Align align, String hex, boolean small) {
            int width = width(value, small);
            int start = switch (align) {
                case LEFT -> x;
                case CENTER -> x - width / 2;
                case RIGHT -> x - width;
            };
            return glyphs(chars(value, line, small), start, width + 1, TextColor.fromHexString(hex));
        }

        /** Draws overlay {@code glyph} ({@code width} pixels wide) with its left edge at {@code x}. */
        Title overlay(char glyph, int width, int x) {
            return glyphs(LegendStyle.wide(glyph, width), x, width + 1, NamedTextColor.WHITE);
        }

        /** Text in the normal font on the title line, starting at {@code x} (only one, written last). */
        Title label(Component text, int x) {
            label = text;
            labelX = x;
            return this;
        }

        /** The title for {@code player}: the painted window with the pack, else {@code fallback}. */
        Component build(Player player, String fallback) {
            if (!player.hasResourcePack()) return LegendStyle.text(fallback);
            Component all = parts;
            if (label != null)
                all = all.append(Component.text(LegendStyle.move(labelX - pen)).font(FONT))
                        .append(label.font(DEFAULT));
            // LegendStyle.title leaves the pen at labelX + 1; -1 starts our parts at the window's left edge.
            return LegendStyle.title(player, window, all, -1);
        }
    }
}
