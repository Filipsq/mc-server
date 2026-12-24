package pl.mchosting.server.kosmetyki;

import java.util.List;
import net.kyori.adventure.key.Key;

/**
 * The windows of the mcoin shop 3.0 as characters of the font {@code mchosting:sklep3}: every window is a
 * picture over the whole 6 row chest, cut into four rows of four pieces; names, tabs, product cards and
 * numbers are smaller pictures written over it. Must match {@code resourcepack/shop3.py}. Plain logic.
 */
final class ShopFont {

    static final Key KEY = Key.key(Pack.NAMESPACE, "sklep3");

    /** Windows in the order of {@code WINDOWS} in shop3.py. */
    static final int MAIN = 0;

    static final int CARDS = 1;
    static final int PRODUCT_WINDOW = 2;
    static final int CONFIRM = 3;
    static final int WARDROBE = 4;

    /** The favourites and the list of collections have their own names and emblems, after those of the categories. */
    static final int FAVOURITES = 8;

    static final int COLLECTIONS = 9;

    /** An outfit that came with a rank has an emblem of its own. */
    static final int GIVEN = 10;

    static final char FIRST_WINDOW = (char) 0xE400;
    static final char DIGITS = (char) 0xE3F0;
    static final char SUB_DIGITS = (char) 0xE3E0;
    static final char PRICE_DIGITS = (char) 0xE3D0;
    static final char PAGE_DIGITS = (char) 0xE3C0;
    static final char CARD = (char) 0xE3B0;
    static final char FILTER_ON = (char) 0xE3B3;
    /** Empty window over "only mine" and "favourites", for lists without these filters. */
    static final char NO_FILTER = (char) 0xE3B5;

    static final char EMBLEM = (char) 0xE390;
    static final char TITLE = (char) 0xE380;
    static final char TAB = (char) 0xE300;
    static final char PRODUCT = (char) 0xE800;
    static final char BIG = (char) 0xEA00;
    static final char NAME = (char) 0xEE00;
    static final char BUTTON = (char) 0xE360;
    /** "The whole collection", under the big picture of a product that belongs to one. */
    static final char COLLECTION_BUTTON = (char) 0xE366;

    static final char CHIP = (char) 0xE368;

    /** The wardrobe's switch of other players' effects: shown, hidden. */
    static final char EFFECTS_SWITCH = (char) 0xE36A;

    static final char BIG_PRICE_DIGITS = (char) 0xE3A0;
    static final char AFTER_DIGITS = (char) 0xE370;
    static final char TILE_ON = (char) 0xE36C;
    static final char SMALL = (char) 0xEC00;

    /** For every collection, by its number: a figure that wears all of it, its name in two pieces ... */
    static final char COLLECTION_BIG = (char) 0xEB00;

    static final char COLLECTION_NAME = (char) 0xEB20;
    /** ... the figure on a card, and the button with its things. */
    static final char COLLECTION_CARD = (char) 0xEB40;

    static final char COLLECTION_PARTS = (char) 0xEB60;
    /**
     * A line of text in the place of the tabs, three pieces each: over the collections, over the things of one, over the
     * things of one that is not for sale.
     */
    static final char COLLECTION_HINT = (char) 0xEB80;

    /** The middle of the wardrobe of someone whose rank came with an outfit, in two pieces. */
    static final char OWN_OUTFIT = (char) 0xEB90;

    /** "With the rank" in the place of "owned": a card, and the line of a window. */
    static final char GIVEN_CARD = (char) 0xEB92;

    static final char GIVEN_CHIP = (char) 0xEB93;

    /** Columns and rows of the wardrobe's tiles, in the order of {@link Shelf#CATEGORIES}. */
    static final int[][] WARDROBE_TILES = {{1, 2}, {0, 2}, {0, 3}, {1, 3}, {7, 2}, {8, 2}, {7, 3}, {8, 3}};

    /** Buttons of a product's window, in the order of their pictures. */
    static final int TRY_ON = 0;

    static final int BUY = 1;
    static final int PUT_ON = 2;
    static final int TAKE_OFF = 3;
    static final int STAR_OFF = 4;
    static final int STAR_ON = 5;

    /** A piece of a window is 44 pixels wide; every picture moves the pen by its width and one more. */
    static final int PIECE = 44;

    static final int PIECES = 4;
    static final int ROWS = 4;
    static final int DIGIT_ADVANCE = 6;
    static final int SMALL_ADVANCE = 5;
    static final int GROUP_GAP = 2;

    /** The mcoins end at this x of the window and never start before the left limit of their window. */
    static final int BALANCE_RIGHT = 162;

    static final int BALANCE_LEFT = 119;
    static final int SUB_BALANCE_LEFT = 124;

    static final int CARD_WIDTH = 36;
    static final int CARDS_LEFT = 7;
    static final int PICTURE_WIDTH = 30;
    static final int PAGE_CENTRE = 88;

    /** The title starts this far right of the window's left edge. */
    private static final int TITLE_X = 8;

    /** A card of a product or a collection: its picture's number, its price and whether it is for sale, owned or worn. */
    record Card(int picture, long price, State state) {}

    enum State {
        SALE(CARD),
        OWNED((char) (CARD + 1)),
        WORN((char) (CARD + 2)),
        /** Theirs without buying it: it came with their rank. */
        GIVEN(GIVEN_CARD);

        private final char card;

        State(char card) {
            this.card = card;
        }
    }

    private ShopFont() {}

    /** The title that draws window {@code index} with {@code mcoins} in its header. */
    static String title(int index, long mcoins) {
        Canvas canvas = new Canvas().window(index);
        String number = balance(mcoins, BALANCE_RIGHT - BALANCE_LEFT);
        return canvas.number(number, DIGITS, DIGIT_ADVANCE, BALANCE_RIGHT - width(number))
                .toString();
    }

    /**
     * The title of a category's window.
     *
     * @param category which category, in the order of {@link Shelf#CATEGORIES}
     * @param tabWidth width of a tab in pixels
     * @param tabs the shelves shown as tabs, by their number in the category
     * @param chosen which of {@code tabs} is open
     * @param page the page shown, from 1
     */
    static String category(
            int category,
            int tabWidth,
            List<Integer> tabs,
            int chosen,
            List<Card> cards,
            int page,
            int pages,
            boolean onlyMine,
            boolean onlyFavourites,
            long mcoins) {
        Canvas canvas = framed(CARDS, category, mcoins);
        canvas.at(26).glyph((char) (TITLE + category), 64);
        for (int i = 0; i < tabs.size(); i++) {
            char tab = (char) (TAB + 8 * category + 2 * tabs.get(i) + (i == chosen ? 1 : 0));
            canvas.at(CARDS_LEFT + tabWidth * i).glyph(tab, tabWidth);
        }
        cards(canvas, cards, PRODUCT, page, pages);
        if (onlyMine) {
            canvas.at(CARDS_LEFT + 18 * 3).glyph(FILTER_ON, 18);
        }
        if (onlyFavourites) {
            canvas.at(CARDS_LEFT + 18 * 5).glyph((char) (FILTER_ON + 1), 18);
        }
        return canvas.toString();
    }

    /** The title of the list of collections: a card for each of them, with a figure that wears it. */
    static String collections(List<Card> cards, int page, int pages, boolean onlyMine, long mcoins) {
        Canvas canvas = framed(CARDS, COLLECTIONS, mcoins);
        canvas.at(26).glyph((char) (TITLE + COLLECTIONS), 64);
        hint(canvas, 0);
        cards(canvas, cards, COLLECTION_CARD, page, pages);
        if (onlyMine) {
            canvas.at(CARDS_LEFT + 18 * 3).glyph(FILTER_ON, 18);
        }
        canvas.at(CARDS_LEFT + 18 * 5).glyph((char) (NO_FILTER + 1), 18);
        return canvas.toString();
    }

    /** The title of the list of the things of one collection. */
    static String collectionParts(int collection, boolean sold, List<Card> cards, int page, int pages, long mcoins) {
        Canvas canvas = named(CARDS, sold ? COLLECTIONS : GIVEN, COLLECTION_NAME + 2 * collection, mcoins);
        hint(canvas, sold ? 1 : 2);
        cards(canvas, cards, PRODUCT, page, pages);
        canvas.at(CARDS_LEFT + 18 * 3).glyph(NO_FILTER, 18);
        canvas.at(CARDS_LEFT + 18 * 5).glyph((char) (NO_FILTER + 1), 18);
        return canvas.toString();
    }

    private static void hint(Canvas canvas, int line) {
        for (int i = 0; i < 3; i++) {
            canvas.at(CARDS_LEFT + 54 * i).glyph((char) (COLLECTION_HINT + 3 * line + i), 54);
        }
    }

    /** A window with the mcoins and the emblem of a category in its header. */
    private static Canvas framed(int window, int category, long mcoins) {
        Canvas canvas = new Canvas().window(window);
        String number = balance(mcoins, BALANCE_RIGHT - SUB_BALANCE_LEFT);
        canvas.number(number, SUB_DIGITS, DIGIT_ADVANCE, BALANCE_RIGHT - width(number));
        return canvas.at(8).glyph((char) (EMBLEM + category), 16);
    }

    /** The same with a name that is two pieces long, from the character {@code name}. */
    private static Canvas named(int window, int category, int name, long mcoins) {
        Canvas canvas = framed(window, category, mcoins);
        return canvas.at(26).glyph((char) name, 64).at(90).glyph((char) (name + 1), 16);
    }

    /** The cards of a list, their pictures counted from {@code pictures}, and the number of the page. */
    private static void cards(Canvas canvas, List<Card> cards, char pictures, int page, int pages) {
        for (int i = 0; i < cards.size(); i++) {
            Card card = cards.get(i);
            int x = CARDS_LEFT + CARD_WIDTH * i;
            canvas.at(x).glyph(card.state().card, CARD_WIDTH);
            canvas.at(x + 3).glyph((char) (pictures + card.picture()), PICTURE_WIDTH);
            if (card.state() == State.SALE) {
                String price = Long.toString(card.price());
                // Five digits stand a pixel closer, so they stay beside the coin.
                int advance = price.length() > 4 ? SMALL_ADVANCE - 1 : SMALL_ADVANCE;
                canvas.number(price, PRICE_DIGITS, advance, x + 32 - price.length() * advance);
            }
        }
        String pageText = page + "/" + pages;
        canvas.number(pageText, PAGE_DIGITS, SMALL_ADVANCE, PAGE_CENTRE - pageText.length() * SMALL_ADVANCE / 2);
    }

    /**
     * The title of a product's own window: its name and big picture, the price or "owned" / "worn", and
     * the labels of the three buttons.
     */
    static String product(
            int category, int picture, long price, State state, boolean favourite, boolean collection, long mcoins) {
        Canvas canvas = named(PRODUCT_WINDOW, category, NAME + 2 * picture, mcoins);
        canvas.at(20).glyph((char) (BIG + picture), 64);
        if (collection) {
            canvas.at(56).glyph(COLLECTION_BUTTON, 64);
        }
        offer(canvas, price, state);
        canvas.at(101).glyph((char) (BUTTON + (favourite ? STAR_ON : STAR_OFF)), 64);
        return canvas.toString();
    }

    /**
     * The title of a collection's own window: a figure that wears all of it, what the rest of it costs or "owned" /
     * "worn", the buttons and the row of its things.
     */
    static String collection(int collection, boolean sold, long price, State state, long mcoins) {
        Canvas canvas = named(PRODUCT_WINDOW, sold ? COLLECTIONS : GIVEN, COLLECTION_NAME + 2 * collection, mcoins);
        canvas.at(20).glyph((char) (COLLECTION_BIG + collection), 64);
        offer(canvas, price, state);
        canvas.at(101).glyph((char) (COLLECTION_PARTS + collection), 64);
        return canvas.toString();
    }

    /** The price or "owned" / "worn", and the labels of the upper two buttons. */
    private static void offer(Canvas canvas, long price, State state) {
        if (state == State.SALE) {
            String text = Long.toString(price);
            canvas.number(text, BIG_PRICE_DIGITS, DIGIT_ADVANCE, 161 - width(text));
        } else {
            char chip = state == State.GIVEN ? GIVEN_CHIP : (char) (CHIP + (state == State.WORN ? 1 : 0));
            canvas.at(101).glyph(chip, 64);
        }
        int action = state == State.SALE ? BUY : state == State.WORN ? TAKE_OFF : PUT_ON;
        canvas.at(101).glyph((char) (BUTTON + TRY_ON), 64);
        canvas.at(101).glyph((char) (BUTTON + action), 64);
    }

    /** The title of "do you really buy it?": the price and the mcoins left afterwards. */
    static String confirm(int category, int picture, long price, long mcoins) {
        Canvas canvas = named(CONFIRM, category, NAME + 2 * picture, mcoins);
        canvas.at(20).glyph((char) (BIG + picture), 64);
        return bill(canvas, price, mcoins);
    }

    /** The same for a whole collection, or for what is missing of it. */
    static String confirmCollection(int collection, long price, long mcoins) {
        Canvas canvas = named(CONFIRM, COLLECTIONS, COLLECTION_NAME + 2 * collection, mcoins);
        canvas.at(20).glyph((char) (COLLECTION_BIG + collection), 64);
        return bill(canvas, price, mcoins);
    }

    private static String bill(Canvas canvas, long price, long mcoins) {
        String text = Long.toString(price);
        canvas.number(text, BIG_PRICE_DIGITS, DIGIT_ADVANCE, 161 - width(text));
        String left = Long.toString(Math.max(0, mcoins - price));
        return canvas.number(left, AFTER_DIGITS, DIGIT_ADVANCE, 161 - width(left))
                .toString();
    }

    /**
     * The title of the wardrobe: a lit tile with a small picture for every category in which something is
     * worn.
     *
     * @param worn for every category of {@link Shelf#CATEGORIES} the picture of what is worn, or -1
     * @param ownOutfit whether an outfit came with the player's rank: then it stands in the middle
     */
    static String wardrobe(int[] worn, boolean othersHidden, boolean ownOutfit, long mcoins) {
        Canvas canvas = new Canvas().window(WARDROBE);
        if (ownOutfit) {
            for (int i = 0; i < 2; i++) {
                canvas.at(CARDS_LEFT + 18 * 2 + 1 + PIECE * i).glyph((char) (OWN_OUTFIT + i), PIECE);
            }
        }
        canvas.at(CARDS_LEFT + 18 * 3).glyph((char) (EFFECTS_SWITCH + (othersHidden ? 1 : 0)), 54);
        String number = balance(mcoins, BALANCE_RIGHT - SUB_BALANCE_LEFT);
        canvas.number(number, SUB_DIGITS, DIGIT_ADVANCE, BALANCE_RIGHT - width(number));
        for (int i = 0; i < worn.length; i++) {
            if (worn[i] < 0) {
                continue;
            }
            int x = CARDS_LEFT + 18 * WARDROBE_TILES[i][0];
            int row = WARDROBE_TILES[i][1] - 2;
            canvas.at(x).glyph((char) (TILE_ON + row), 18);
            canvas.at(x + 1).glyph((char) (SMALL + 0x100 * row + worn[i]), 16);
        }
        return canvas.toString();
    }

    /** The number with its thousands apart ("75 602") while that fits {@code room} pixels, else without gaps. */
    static String balance(long mcoins, int room) {
        String plain = Long.toString(Math.max(0, mcoins));
        StringBuilder grouped = new StringBuilder();
        for (int i = 0; i < plain.length(); i++) {
            if (i > 0 && (plain.length() - i) % 3 == 0) {
                grouped.append(' ');
            }
            grouped.append(plain.charAt(i));
        }
        return width(grouped.toString()) <= room ? grouped.toString() : plain;
    }

    /** How many pixels the mcoins take. */
    static int width(String number) {
        int width = 0;
        for (int i = 0; i < number.length(); i++) {
            width += number.charAt(i) == ' ' ? GROUP_GAP : DIGIT_ADVANCE;
        }
        return width;
    }

    /** Writes pictures at places of the window, keeping track of where the pen is. */
    static final class Canvas {

        private final StringBuilder out = new StringBuilder();
        private int pen = TITLE_X;

        /** Moves the pen to this x of the window. */
        Canvas at(int x) {
            out.append(ShopGlyphs.move(x - pen));
            pen = x;
            return this;
        }

        /** Writes a picture {@code width} pixels wide. */
        Canvas glyph(char character, int width) {
            out.append(character);
            pen += width + 1;
            return this;
        }

        Canvas window(int index) {
            for (int row = 0; row < ROWS; row++) {
                for (int piece = 0; piece < PIECES; piece++) {
                    at(piece * PIECE).glyph((char) (FIRST_WINDOW + 16 * index + PIECES * row + piece), PIECE);
                }
            }
            return this;
        }

        /**
         * Writes a number from {@code left}: its digits are the ten characters from {@code digits} (a slash
         * is the eleventh), each {@code advance} apart; a space is a small gap.
         */
        Canvas number(String text, char digits, int advance, int left) {
            int x = left;
            for (int i = 0; i < text.length(); i++) {
                char c = text.charAt(i);
                if (c == ' ') {
                    x += GROUP_GAP;
                    continue;
                }
                at(x);
                out.append((char) (digits + (c == '/' ? 10 : c - '0')));
                pen += digits == PRICE_DIGITS || digits == PAGE_DIGITS ? SMALL_ADVANCE : DIGIT_ADVANCE;
                x += advance;
            }
            return this;
        }

        @Override
        public String toString() {
            return out.toString();
        }
    }
}
