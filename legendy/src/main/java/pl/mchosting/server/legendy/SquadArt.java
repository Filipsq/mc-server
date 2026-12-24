package pl.mchosting.server.legendy;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.Player;
import pl.mchosting.server.legendy.MenuArt.Align;
import pl.mchosting.server.legendy.SynergyView.Bond;

/**
 * The windows of the companions and the pictures laid over them: names, numbers, signs and buttons, all characters of
 * the font {@code mchosting:legendy_druzyna}. Every number here mirrors {@code resourcepack/legendy_gui_squad.py}.
 */
final class SquadArt {
    /** The windows (area "team" of legendy_gui.py; 6 are the settings). */
    static final int TEAM = 0, THREE = 1, CARD = 2, COLLECTION = 3, ALBUM = 4, TWO = 5, BONUSES = 7;

    static final Key FONT = Key.key("mchosting", "legendy_druzyna");
    /** The first character of the first sheet. */
    static final int FIRST = 0xE000;
    /** Pixels from one card, or one tile, to the next. */
    static final int STEP = 54;
    /** The right end of what stands in the title bar and in the strip. */
    static final int TITLE_END = 166, STRIP_END = 163;
    /** The middle of the first card, and of the window. */
    static final int CARD_MIDDLE = 34, WINDOW_MIDDLE = 88;

    // Colours of words and numbers.
    static final TextColor GAIN = TextColor.color(0x64E99B), LOSS = TextColor.color(0xFF8C94);
    static final TextColor GOLD = TextColor.color(0xFFD873), LABEL = TextColor.color(0x9FB3DA);
    static final TextColor TITLE_LABEL = TextColor.color(0xBFE9DC), SECOND = TextColor.color(0xC2CFEE);
    static final TextColor UNKNOWN = TextColor.color(0x7F8DB0), PALE = TextColor.color(0xC9D6F5);

    /** The colour of a name for each of {@link Roster#RANKS}, light enough for the dark cards. */
    private static final int[] RANKS = {0xF1F5FF, 0x64E99B, 0x5FD8FF, 0xE9A0FF, 0xFFC04D, 0xFF7C86, 0xFF8AD8, 0xB9A2FF};

    private SquadArt() {}

    /**
     * The sheets of the font in their order. A sheet is a column of pictures of one size ({@code rows}); some are there
     * for several heights of the window ({@code heights}). {@code left} is where the first picture lies.
     */
    enum Sheet {
        // The title bar.
        TITLE(29, 120, 20),
        /** Whole names; at the second height on the strip that says who is coming. */
        FULL_NAME(9, 120, 180, 2),
        RANK(127, 40, 8),
        TITLE_DIGIT(0, 7, 13),
        TITLE_ARROW(0, 9, 1),
        TITLE_WORD(0, 24, 2),
        // A card. The signs of its elements stand one under another.
        PODIUM(13, 42, 6),
        CARD_SIGN(9, 10, 6, 3),
        LEVEL(44, 15, 6),
        CARD_NAME(9, 51, 45),
        CARD_TITLE(9, 51, 40),
        CARD_WORD(0, 14, 1),
        CARD_DIGIT(0, 7, 13),
        CARD_BUTTON(9, 50, 11),
        CARD_CHANGE(0, 6, 13),
        EMPTY_TOP(7, 54, 4),
        EMPTY_LOW(7, 54, 4),
        FRAME_TOP(7, 54, 1),
        FRAME_LOW(7, 54, 1),
        MIDDLE(74, 28, 2),
        CHANGE(0, 11, 13),
        CHANGE_WORD(64, 48, 1),
        // The strip under the cards and the last row.
        STRIP(7, 163, 38),
        CHIP(7, 64, 27),
        STRIP_DIGIT(0, 7, 13),
        WIDE(25, 126, 10),
        BEST_OFF(79, 54, 1),
        GO(97, 54, 2),
        PAGE_DIGIT(0, 6, 13),
        // Tiles; the heights are the rows of the window.
        TAB_ALL(7, 54, 1),
        TAB(61, 18, 6),
        PLATE(7, 54, 3, 5),
        /** Short names; the last height is the title bar. */
        TILE_NAME(25, 35, 45, 6),
        TILE_SIGN(26, 6, 6, 5),
        TILE_DIGIT(0, 6, 13, 5),
        TILE_CHANGE(0, 6, 13, 5),
        TILE_WORD(25, 36, 3, 5),
        NOBODY(28, 120, 1),
        // One companion.
        UPGRADE(9, 51, 6),
        GROWS(0, 14, 1),
        GROWS_DIGIT(0, 6, 13),
        PRICE(9, 50, 2),
        PRICE_DIGIT(0, 6, 13),
        CRYSTAL(0, 9, 1),
        COPIES(9, 50, 3),
        TOPMOST(9, 50, 1),
        STAGE(9, 51, 6),
        PAUSE(48, 11, 2),
        POWER_WORD(0, 16, 1),
        POWER_DIGIT(0, 8, 13),
        RISES(9, 51, 50),
        ELEMENT(9, 51, 6),
        ELEMENT_LINE(14, 46, 6, 5),
        TRIO(9, 51, 6),
        COUNT(17, 35, 24),
        /** What a companion does: the first and the second line of the strip, and one line alone in its middle. */
        SKILL(7, 163, 55, 3),
        /** The nine bonuses a player has the companions for, then those that work; heights: rows 1, 2 and 4. */
        BOND(7, 54, 18, 3);
        final int left, width, rows, heights;
        private int first;

        static {
            int code = FIRST;
            for (Sheet sheet : values()) {
                sheet.first = code;
                code += sheet.rows * sheet.heights * sheet.parts();
            }
        }

        Sheet(int left, int width, int rows) {
            this(left, width, rows, 1);
        }

        Sheet(int left, int width, int rows, int heights) {
            this.left = left;
            this.width = width;
            this.rows = rows;
            this.heights = heights;
        }

        /** Characters side by side that make up one picture. */
        int parts() {
            return (width + LegendStyle.PART - 1) / LegendStyle.PART;
        }

        int code(int row, int height) {
            if (row < 0 || row >= rows || height < 0 || height >= heights)
                throw new IllegalArgumentException("No picture " + row + " at height " + height + " in " + this);
            return first + (height * rows + row) * parts();
        }

        /** The characters of one picture; the pen ends {@code width + 1} to the right. */
        String chars(int row, int height) {
            int code = code(row, height);
            StringBuilder chars = new StringBuilder().append((char) code);
            for (int part = 1; part < parts(); part++)
                chars.append(LegendStyle.move(-1)).append((char) (code + part));
            return chars.toString();
        }
    }

    // The rows of some sheets by name.

    /** The titles; the pages of the album come after them. */
    enum Title {
        COLLECTION,
        WHO,
        COPY,
        BEST,
        WITH_BONUS,
        WHOM,
        SWAP,
        TRADE
    }

    /** The lower end of a card: a button, or a word about the companion. */
    enum Button {
        CHANGE,
        CHANGE_OFF,
        ADD,
        /** With room for a number. */
        SWAP,
        CHOOSE,
        STAYS,
        NEW,
        LEAVES,
        COMES,
        GIVEN,
        TAKEN
    }

    /** A card with nobody on it. */
    enum Place {
        FREE,
        EGG,
        COPY,
        PARTNER
    }

    /** What the strip says; before these are the nine bonuses as they are, as new and as lost ones. */
    enum Strip {
        NO_BONUS,
        FEW,
        STILL_NO_BONUS,
        COMING,
        CHOOSE,
        PARTNER_CHOOSES,
        AGREE,
        AGREED,
        PARTNER_AGREED,
        UNFAIR,
        NO_COPY;
        static final int NEW = Bond.ALL.size(), LOST = 2 * NEW, FIRST = 3 * NEW;
    }

    /** The large button in the last row. */
    enum Wide {
        TAKE,
        DISMISS,
        ONLY,
        SWAP,
        SET,
        BEST,
        SAME,
        AGREE,
        AGREE_OFF,
        DISAGREE
    }

    /** Numbers of one size: how far the pen goes after a digit, after a sign and after a stroke (or a space). */
    enum Digits {
        TITLE(Sheet.TITLE_DIGIT, 5, 6, 3),
        CARD(Sheet.CARD_DIGIT, 5, 6, 3),
        /** On the button of a card. */
        BUTTON(Sheet.CARD_CHANGE, 4, 5, 2),
        /** The large change between two cards. */
        CHANGE(Sheet.CHANGE, 9, 11, 5),
        STRIP(Sheet.STRIP_DIGIT, 5, 6, 3),
        PAGE(Sheet.PAGE_DIGIT, 4, 5, 2),
        TILE(Sheet.TILE_DIGIT, 4, 5, 2),
        TILE_CHANGE(Sheet.TILE_CHANGE, 4, 5, 2),
        GROWS(Sheet.GROWS_DIGIT, 4, 5, 2),
        PRICE(Sheet.PRICE_DIGIT, 4, 5, 2),
        POWER(Sheet.POWER_DIGIT, 6, 7, 3);

        private static final String CHARSET = "0123456789/+−";

        private final Sheet sheet;
        private final int digit, sign, stroke;

        Digits(Sheet sheet, int digit, int sign, int stroke) {
            this.sheet = sheet;
            this.digit = digit;
            this.sign = sign;
            this.stroke = stroke;
        }

        private int advance(char c) {
            return c == '+' || c == '−' ? sign : c == '/' || c == ' ' ? stroke : digit;
        }

        int width(String value) {
            return value.chars().map(c -> advance((char) c)).sum();
        }

        /** The characters that write {@code value}; the pen ends right behind it. */
        String chars(String value, int height) {
            StringBuilder chars = new StringBuilder();
            for (char c : value.toCharArray()) {
                if (c == ' ') chars.append(LegendStyle.move(stroke));
                else
                    chars.append(sheet.chars(CHARSET.indexOf(c), height))
                            .append(LegendStyle.move(advance(c) - sheet.width - 1));
            }
            return chars.toString();
        }
    }

    /** A change as it is written: "+42", "−15" or "0". */
    static String signed(int change) {
        return change > 0 ? "+" + change : change < 0 ? "−" + -change : "0";
    }

    static TextColor sign(int change) {
        return change > 0 ? GAIN : change < 0 ? LOSS : LABEL;
    }

    static TextColor rank(int hero) {
        return TextColor.color(RANKS[Roster.rank(hero)]);
    }

    // Names are drawn once for all companions that share them: the fifteen kinds and the ten regions, then the first
    // fifteen companions, then the ultimate ones.

    /** The row of the first line of a name on a card and of the short name on a tile. */
    static int nameRow(int hero) {
        if (hero < Roster.GROUP) return Roster.GROUP + hero;
        return hero < Roster.ULTIMATE ? hero % Roster.GROUP : 2 * Roster.GROUP + hero - Roster.ULTIMATE;
    }

    /** The row of the second line of a name on a card. */
    static int titleRow(int hero) {
        int regions = Atlas.REGIONS.length;
        if (hero < Roster.GROUP) return regions + hero;
        return hero < Roster.ULTIMATE ? hero / Roster.GROUP - 1 : regions + Roster.GROUP + hero - Roster.ULTIMATE;
    }

    /** The title of a window while it is put together, seen from one card or tile of it. */
    static final class Canvas {
        private final MenuArt.Title title;
        private final int dx, height;

        Canvas(int window) {
            this(new MenuArt.Title(LegendStyle.TEAM + 4 * window, true), 0, 0);
        }

        private Canvas(MenuArt.Title title, int dx, int height) {
            this.title = title;
            this.dx = dx;
            this.height = height;
        }

        /** One of the three cards. */
        Canvas card(int column) {
            return new Canvas(title, column * STEP, 0);
        }

        /** One of the tiles, three in every row of the window. */
        Canvas tile(int row, int column) {
            return new Canvas(title, column * STEP, row);
        }

        /** What is drawn here comes {@code pixels} further to the right. */
        Canvas right(int pixels) {
            return new Canvas(title, dx + pixels, height);
        }

        /** What is drawn here comes at another height of its sheet. */
        Canvas lower(int height) {
            return new Canvas(title, dx, height);
        }

        Canvas draw(Sheet sheet, Enum<?> row) {
            return draw(sheet, row.ordinal());
        }

        Canvas draw(Sheet sheet, int row) {
            return draw(sheet, row, NamedTextColor.WHITE);
        }

        Canvas strip(Strip row) {
            return draw(Sheet.STRIP, Strip.FIRST + row.ordinal());
        }

        Canvas draw(Sheet sheet, int row, TextColor color) {
            title.stamp(FONT, sheet.chars(row, height), sheet.left + dx, sheet.width + 1, color);
            return this;
        }

        /** Writes a number with its left end, middle or right end at {@code x}. */
        Canvas number(Digits digits, String value, int x, Align align, TextColor color) {
            int width = digits.width(value);
            int start = switch (align) {
                case LEFT -> x;
                case CENTER -> x - width / 2;
                case RIGHT -> x - width;
            };
            title.stamp(FONT, digits.chars(value, height), start + dx, width, color);
            return this;
        }

        /** A word of {@code wide} pixels and a number behind it, together in the middle of the card. */
        Canvas labelled(Sheet word, int wide, TextColor label, Digits digits, String value, TextColor color) {
            int start = CARD_MIDDLE - (wide + 2 + digits.width(value)) / 2;
            right(start).draw(word, 0, label);
            return number(digits, value, start + wide + 2, Align.LEFT, color);
        }

        MenuArt.Title title() {
            return title;
        }

        Component build(Player player, String fallback) {
            return title.build(player, "<dark_gray>" + fallback);
        }
    }
}
