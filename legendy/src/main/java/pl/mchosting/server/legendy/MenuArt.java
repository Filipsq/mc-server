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
    static final int HOME = 0, COMPASS = 1, STATS = 2, MAP_FIRST = 3, EGG = 14, HATCHERY = 15;
    /** The Colosseum stations (legendy_gui_stations.py). */
    static final int RECORDS = 18, DAILY = 19, GALLERY = 20, TRADE = 21;
    /** Windows of the hatchery rebuild: where to go in the hatchery (compass) and the result of a hatch. */
    static final int HATCH_TRAVEL = 30, HATCH_RESULT = 31;
    /** The rainbow egg of the ultimate companions (legendy_gui_rainbow.py). */
    static final int RAINBOW = 32;
    /** The alchemist and the cards of his wares, {@code WARE + ware.ordinal()} (legendy_gui_alchemist.py). */
    static final int ALCHEMIST = 33, WARE = 34;
    /** Playing in two (legendy_gui_duo.py): the lists, the switches, the two players, how it works. */
    static final int DUO_LIST = 43, DUO_SETTINGS = 44, DUO_PAIR = 45, DUO_HELP = 46;
    /** The window of a party that has fallen (legendy_gui_revival.py). */
    static final int REVIVAL = 47;

    /** Width of the window in GUI pixels; header counters are right-aligned at {@code RIGHT}. */
    static final int RIGHT = 176 - 11;

    // Digit lines (index into LINES of the Python side).
    static final int PILL_TOP = 0, PILL_BOTTOM = 1, ODDS = 3, PEDESTAL = 4, ROW4 = 5, ROW5 = 6, TITLE = 12;
    /** Top of the digits of every line, in GUI pixels (LINES of the Python side). */
    static final int[] LINE_Y = {9, 23, 41, 59, 77, 95, 113, 45, 63, 81, 99, 16, 6};
    // Small digit lines (SMALL_LINES). SMALL_ROW + r: the lower half of row r (1..4).
    static final int SMALL_GUARANTEE = 1, SMALL_SHELF_BOTTOM = 3, SMALL_ROW = 3, SMALL_ROW5 = 10;
    /** The three numbers on a card of the hatchery list, in its upper and its lower row. */
    static final int[] SMALL_CARD_TOP = {4, 0, 5}, SMALL_CARD_BOTTOM = {6, 11, 7};
    /** The upper of the two prices of a talisman. */
    static final int SMALL_STEP = 11;

    /** Top of the small digits of every line (SMALL_LINES of the Python side). */
    static final int[] SMALL_Y = {53, 75, 57, 93, 44, 62, 80, 98, 64, 100, 116, 89};

    static final String CHARSET = "0123456789/%.:+-x◆s";
    private static final int DIGITS = 0xE300, SMALL = 0xE100, STRIDE = 0x13;

    // Overlays: character and width in GUI pixels.
    static final char LOCK = '\uE2FF';
    static final char PIP = '\uE2FB', PIP_GOLD = '\uE2FA';
    static final int LOCK_WIDTH = 12, PIP_WIDTH = 9;
    // Egg window: the name of region r is REGION_NAME + r; one of four status strips in the bottom row.
    static final char REGION_NAME = '\uE2DC',
            EGG_NEED = '\uE2E6',
            EGG_SHORT = '\uE2E7',
            EGG_READY = '\uE2E8',
            EGG_FULL = '\uE1E4';
    static final int REGION_NAME_WIDTH = 62, EGG_STATUS_WIDTH = 122;
    // Buttons that light up when they can be used; the painted window shows them grey.
    static final char HATCH_1 = '\uE2E9', HATCH_4 = '\uE2EA', HATCH_10 = '\uE2EB', AGAIN = '\uE2EC';
    static final char DAILY_CLAIM = '\uE0C6', DAILY_DONE = '\uE0C7';
    static final int BUTTON_WIDTH = 52, WIDE_WIDTH = 160;
    // Rainbow egg: the clover while it waits for the second click and while it works, the button that opens the egg
    // when that can be done and before dungeon 50, and one of ten steps to the sure companion.
    static final char CLOVER_ASK = '\uE0F0', CLOVER_ON = '\uE0F1', RAINBOW_OPEN = '\uE0F2', RAINBOW_CLOSED = '\uE0F3';
    static final char RAINBOW_PIP = '\uE0F4';
    static final int CLOVER_WIDTH = 52, RAINBOW_WIDTH = 70, RAINBOW_PIP_WIDTH = 4;
    // Alchemist (legendy_gui_alchemist.py: PIECES). In the shop: the coin after a price and the plate under a number,
    // each for the potions and, one character further, for the talismans; what stands in place of a price.
    static final char SHOP_COIN = '\uE1E8', EGGS_COIN = '\uE1EA', SHOP_BADGE = '\uE1EB';
    static final char POTION_SOLD = '\uE1ED', TALISMAN_MAX = '\uE1EE', EGGS_SOLD = '\uE1EF';
    static final int SHOP_COIN_WIDTH = 7, EGGS_COIN_WIDTH = 9, SHOP_BADGE_WIDTH = 13;
    static final int PRICE_WIDTH = 36, EGGS_SOLD_WIDTH = 32;
    // On a card: a price that is paid and the next one; every button when it can be paid and, one character further,
    // waiting for the second click; what covers the buttons when nothing is left to buy; the plate under a number.
    static final char STEP_DONE = '\uE1F0', STEP_NEXT = '\uE1F1';
    static final char BUY_COIN = '\uE1F2', BUY_GEM = '\uE1F4', BUY_WIDE = '\uE1F6';
    static final char CARD_MAX = '\uE1F8', CARD_SOLD = '\uE1F9', CARD_BADGE = '\uE1FA';
    /** {@code BUY_GEM + 1} with the whole lower line for a long number. */
    static final char BUY_GEM_LONG = '\uE1FB';

    static final int STEP_WIDTH = 32, BUY_COIN_WIDTH = 72, BUY_GEM_WIDTH = 54, BUY_WIDE_WIDTH = 126;
    static final int CARD_BADGE_WIDTH = 18;
    // A fallen party: the button that brings it back when it can be paid, waiting for the second click, and sold out.
    static final char RISE_ON = '\uE1FC', RISE_ASK = '\uE1FD', RISE_SOLD = '\uE1FE';
    static final int RISE_WIDTH = 72;
    // Playing in two. In rows 1..4: the button for a state of somebody (DuoState), the small signs before it (a new
    // friend, "no", a friend) and in rows 1..3 the switches. Then the tabs (DuoScreen.Tab), idle and active, the circle
    // of the number of invitations and the two states of the button "friend" of the pair window.
    private static final char DUO = '\uE220';
    static final char DUO_BADGE = DUO + 56, DUO_BEFRIEND = DUO + 57, DUO_BEFRIENDED = DUO + 58;
    static final int DUO_BUTTON_X = 116, DUO_SMALL_X = 98, DUO_SWITCH_X = 134;
    static final int DUO_SMALL_WIDTH = 16, DUO_SWITCH_WIDTH = 34, DUO_BADGE_WIDTH = 8;

    static char duoButton(DuoState state, int row) {
        return (char) (DUO + 4 * state.ordinal() + row - 1);
    }

    static char duoAdd(int row) {
        return (char) (DUO + 28 + row - 1);
    }

    static char duoRefuse(int row) {
        return (char) (DUO + 32 + row - 1);
    }

    static char duoFriend(int row) {
        return (char) (DUO + 36 + row - 1);
    }

    static char duoSwitch(boolean on, int row) {
        return (char) (DUO + (on ? 43 : 40) + row - 1);
    }

    static char duoTab(int tab, boolean active) {
        return (char) (DUO + 46 + 2 * tab + (active ? 1 : 0));
    }

    /** The green tick of row r is TICK + r (legendy_gui_squad.py). */
    private static final char TICK = '\uE600';

    private static final int TICK_WIDTH = 7;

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
        return c == '.' || c == ':' ? 3 : c == ' ' ? 4 : 5;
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
        RIGHT;

        /** Where something {@code width} pixels wide begins that has its left end, middle or right end at {@code x}. */
        int start(int x, int width) {
            return switch (this) {
                case LEFT -> x;
                case CENTER -> x - width / 2;
                case RIGHT -> x - width;
            };
        }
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

        /**
         * Writes {@code value} on digit line {@code line} so that it ends at {@code right} and never begins before
         * {@code left}, where something is painted: in the normal digits, else in the largest letters that fit there.
         */
        Title balance(String value, int line, int left, int right, String hex) {
            if (MenuArt.width(value, false) <= right - left) return digits(value, line, right, Align.RIGHT, hex);
            boolean medium = Letters.width(Letters.Size.M, value) <= right - left;
            return letters(value, medium ? Letters.Size.M : Letters.Size.S, LINE_Y[line], left, right, hex);
        }

        /** Like {@link #balance}, in the small digits of line {@code line}. */
        Title smallBalance(String value, int line, int left, int right, String hex) {
            if (MenuArt.width(value, true) <= right - left) return small(value, line, right, Align.RIGHT, hex);
            return letters(value, Letters.Size.S, SMALL_Y[line], left, right, hex);
        }

        private Title letters(String value, Letters.Size size, int digitsTop, int left, int right, String hex) {
            int top = digitsTop - (size == Letters.Size.M ? 1 : 0);
            return text(
                    size,
                    Letters.fit(size, value, right - left),
                    right,
                    top,
                    Align.RIGHT,
                    TextColor.fromHexString(hex));
        }

        /**
         * Writes {@code value} in live letters with their upper edge at {@code top} of the window, its left end, middle or
         * right end at {@code x}. A {@link Letters.Sign} keeps its own colours.
         */
        Title text(Letters.Size size, String value, int x, int top, Align align, TextColor color) {
            int width = Letters.width(size, value), start = align.start(x, width);
            Key font = Letters.font(size, top);
            parts = parts.append(Component.text(LegendStyle.move(start - pen)).font(FONT));
            for (Letters.Run run : Letters.runs(size, value))
                parts = parts.append(Component.text(run.chars(), run.sign() ? NamedTextColor.WHITE : color)
                        .font(font));
            pen = start + width;
            return this;
        }

        private Title write(String value, int line, int x, Align align, String hex, boolean small) {
            int width = width(value, small);
            return glyphs(chars(value, line, small), align.start(x, width), width + 1, TextColor.fromHexString(hex));
        }

        /** Draws overlay {@code glyph} ({@code width} pixels wide) with its left edge at {@code x}. */
        Title overlay(char glyph, int width, int x) {
            return glyphs(LegendStyle.wide(glyph, width), x, width + 1, NamedTextColor.WHITE);
        }

        /** Draws characters of another font, {@code width} pixels of the pen wide, with their left edge at {@code x}. */
        Title stamp(Key font, String chars, int x, int width) {
            return stamp(font, chars, x, width, NamedTextColor.WHITE);
        }

        /** Like {@link #stamp(Key, String, int, int)}, white pictures drawn in {@code color}. */
        Title stamp(Key font, String chars, int x, int width, TextColor color) {
            parts = parts.append(Component.text(LegendStyle.move(x - pen)).font(FONT))
                    .append(Component.text(chars, color).font(font));
            pen = x + width;
            return this;
        }

        /** A small green tick in the corner of {@code slot}: owned, done, in use. */
        Title tick(int slot) {
            return overlay((char) (TICK + slot / 9), TICK_WIDTH, 7 + slot % 9 * 18 + 11);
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
