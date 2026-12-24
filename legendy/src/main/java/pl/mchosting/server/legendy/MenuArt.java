package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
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
    /** The Colosseum stations (legendy_gui_stations.py) and the armour (legendy_gui_armor.py). */
    static final int RECORDS = 18, DAILY = 19, GALLERY = 20, TRADE = 21, ARMOR = 23;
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
    static final int PILL_TOP = 0, PILL_BOTTOM = 1, ODDS = 3, PEDESTAL = 4, ROW4 = 5, ROW5 = 6;
    static final int COMPACT_PILL = 12;
    /** Top of the digits of every line, in GUI pixels (LINES of the Python side). */
    static final int[] LINE_Y = {9, 23, 41, 59, 77, 95, 113, 45, 63, 81, 99, 16, 6};
    // Small digit lines (SMALL_LINES). SMALL_ROW + r: the lower half of row r (1..4).
    static final int SMALL_GUARANTEE = 1, SMALL_SHELF_TOP = 2, SMALL_SHELF_BOTTOM = 3, SMALL_ROW = 3;
    static final int SMALL_PRICE_TOP = 8, SMALL_PRICE_BOTTOM = 9, SMALL_ROW5 = 10;
    /** The upper of the two prices of a talisman. */
    static final int SMALL_STEP = 11;

    /** Top of the small digits of every line (SMALL_LINES of the Python side). */
    static final int[] SMALL_Y = {58, 75, 57, 93, 44, 62, 80, 98, 64, 100, 116, 89};

    static final String CHARSET = "0123456789/%.:+-x◆s";
    private static final int DIGITS = 0xE300, SMALL = 0xE100, STRIDE = 0x13;

    // Overlays: character and width in GUI pixels.
    static final char LOCK = '\uE2FF', NIGHTMARE = '\uE2FC';
    static final char PIP = '\uE2FB', PIP_GOLD = '\uE2FA';
    static final int LOCK_WIDTH = 12, NIGHTMARE_WIDTH = 52, PIP_WIDTH = 9;
    // Egg window: the name of region r is REGION_NAME + r; one of three status strips in the bottom row.
    static final char REGION_NAME = '\uE2DC', EGG_NEED = '\uE2E6', EGG_SHORT = '\uE2E7', EGG_READY = '\uE2E8';
    static final int REGION_NAME_WIDTH = 62, EGG_STATUS_WIDTH = 122;
    // Buttons that light up when they can be used; the painted window shows them grey.
    static final char HATCH_1 = '\uE2E9', HATCH_4 = '\uE2EA', HATCH_10 = '\uE2EB', AGAIN = '\uE2EC';
    static final char DAILY_CLAIM = '\uE0C6', DAILY_DONE = '\uE0C7';
    static final int BUTTON_WIDTH = 52, WIDE_WIDTH = 160;
    // Armour: the white frame of part p is ARMOR_FRAME + p, n fragments of a set FRAGMENTS + n - 1, and the sign of a
    // bonus STAT + 9 * line + the number of the stat. The two buttons for the armour and for the things from the shop
    // while these are taken off, and grey while there is nothing to take off; the note over a dummy in hidden armour.
    static final char ARMOR_FRAME = '\uE0C8', FRAGMENTS = '\uE0CC', STAT = '\uE0D0';
    static final char ARMOR_OFF = '\uE0E2', ARMOR_HIDDEN = '\uE0E3', ARMOR_NONE = '\uE0E4';
    static final char SHOP_OFF = '\uE0E5', SHOP_NONE = '\uE0E6';
    static final int SLOT_WIDTH = 18, FRAGMENTS_WIDTH = 14, STAT_WIDTH = 7, ARMOR_HIDDEN_WIDTH = 32;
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
        RIGHT
    }

    /** A part of a heading in its own colour ("#RRGGBB" or the name of one, as in {@link Roster#COLORS}). */
    record Words(String text, String colour) {
        TextColor value() {
            return colour.startsWith("#") ? TextColor.fromHexString(colour) : NamedTextColor.NAMES.value(colour);
        }
    }

    /** The letters a heading can have, the most readable first. */
    enum Letters {
        /** The game's own. */
        GAME,
        /** Those of the painted windows (the fonts of the guild windows), two sizes. */
        MEDIUM,
        SMALL;

        private GuildCanvas.Size size() {
            return this == MEDIUM ? GuildCanvas.Size.M : GuildCanvas.Size.S;
        }

        int width(String text) {
            return this == GAME ? Tooltip.width(text) : GuildCanvas.width(size(), text);
        }

        String printable(String text) {
            return this == GAME ? text : GuildCanvas.printable(size(), text);
        }

        /** The font that puts these letters on the line of the painted title. */
        Key font() {
            return this == GAME ? DEFAULT : GuildCanvas.font(size(), this == MEDIUM ? 4 : 6);
        }
    }

    /** A heading as it is written: its letters and its parts, cut with "…" where there is no room. */
    record Heading(Letters letters, List<Words> words) {
        /**
         * The first {@link Letters} in which all parts together are at most {@code max} pixels wide. What is too wide
         * even in the smallest loses its end, the widest part first.
         */
        static Heading fit(int max, Words... parts) {
            for (var letters : Letters.values()) {
                var all = new Heading(letters, List.of(parts));
                if (all.width() <= max) return all;
            }
            var words = new ArrayList<>(List.of(parts));
            var cut = new Heading(Letters.SMALL, words);
            while (cut.width() > max) {
                int widest = 0;
                for (int i = 1; i < parts.length; i++) if (cut.width(i) > cut.width(widest)) widest = i;
                String shorter = GuildCanvas.fit(Letters.SMALL.size(), parts[widest].text(), cut.width(widest) - 1);
                words.set(widest, new Words(shorter, parts[widest].colour()));
            }
            return cut;
        }

        private int width(int part) {
            return letters.width(words.get(part).text());
        }

        int width() {
            return IntStream.range(0, words.size()).map(this::width).sum();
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
            boolean medium = Letters.MEDIUM.width(value) - 1 <= right - left;
            return letters(value, medium ? Letters.MEDIUM : Letters.SMALL, LINE_Y[line], left, right, hex);
        }

        /** Like {@link #balance}, in the small digits of line {@code line}. */
        Title smallBalance(String value, int line, int left, int right, String hex) {
            if (MenuArt.width(value, true) <= right - left) return small(value, line, right, Align.RIGHT, hex);
            return letters(value, Letters.SMALL, SMALL_Y[line], left, right, hex);
        }

        private Title letters(String value, Letters letters, int digitsTop, int left, int right, String hex) {
            // The advance of the last letter has a free pixel at its end.
            String shown = GuildCanvas.fit(letters.size(), value, right - left + 1);
            int width = letters.width(shown), top = digitsTop - (letters == Letters.MEDIUM ? 1 : 0);
            return stamp(
                    GuildCanvas.font(letters.size(), top),
                    shown,
                    right + 1 - width,
                    width,
                    TextColor.fromHexString(hex));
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

        /** Like {@link #overlay(char, int, int)}, a white picture drawn in {@code color}. */
        Title overlay(char glyph, int width, int x, TextColor color) {
            return glyphs(LegendStyle.wide(glyph, width), x, width + 1, color);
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

        /** A heading on the title bar, its end at {@code right}. */
        Title heading(int right, Heading heading) {
            var letters = heading.letters();
            int x = right - heading.width();
            for (Words words : heading.words()) {
                String text = letters.printable(words.text());
                parts = parts.append(Component.text(LegendStyle.move(x - pen)).font(FONT))
                        .append(Component.text(text, words.value()).font(letters.font()));
                x += letters.width(text);
                pen = x;
            }
            return this;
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
