package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextColor;

/**
 * The painted window "Skrzynie": three tabs with the crates, a tile for every reward of the open one with its chance, and
 * three buttons that open one, five or ten. {@code resourcepack/lowy_skrzynki_gui.py} makes its pictures and letters and
 * has the same numbers. Pure.
 */
final class CratesWindow {

    /** A button: it can be paid, there are not enough mcoins, buy it for sure? */
    enum Button {
        BUY,
        SHORT,
        ASK
    }

    /** A crate over the tiles: the keys the hunter has to it, and what one costs. */
    record Tab(int keys, long price) {}

    record Offer(CrateOrder order, Button button) {}

    /** Characters in one font and colour. */
    record Piece(String font, String text, int colour) {}

    /** How many crates the buttons open. */
    static final List<Integer> COUNTS = List.of(1, 5, 10);

    /** There is room for so many rewards. */
    static final int TILES = 12;

    static final int COLUMNS = 3;

    static final int WINDOW = 0xE000;
    static final int PLATES = 0xE040;
    static final int BUTTONS = 0xE090;
    /** The keys on the tabs, and {@link CrateDraw#LOOKS} further those on the buttons. */
    static final int KEYS = 0xE0A0;
    /** The coin on a tab, and after it the one on a button. */
    static final int COINS = 0xE0A8;

    static final int BALANCE = 0xE0B0;
    /** This character of every font moves the pen by nothing, those around it by quarters of a pixel. */
    static final int MOVE = 0xF000;

    static final int MOVES = 640;

    static final String FONTS = "lowy_skrzynie/";
    private static final String PAINTED = "okno";

    // From here on everything is in quarters of a pixel from the left edge of the window.

    private static final int Q = 4;
    private static final int TITLE_X = 8 * Q;
    private static final int PART = 44 * Q;
    private static final int PARTS = 16;
    private static final int TILE_X = 7 * Q;
    private static final int TILE = 54 * Q;
    /** From the left edge of a tile or a tab. */
    private static final int WORDS_X = 17 * Q + 1;

    private static final int WORDS_END = 52 * Q + 2;
    private static final int CHANCE_END = 51 * Q + 2;
    private static final int PRICE_X = 19 * Q + 3;
    private static final int KEY_X = 19 * Q + 2;
    private static final int KEYS_X = 28 * Q + 2;
    private static final int TAB_END = 53 * Q;

    private static final int[] BUTTON_X = {25 * Q, 61 * Q, 115 * Q};
    private static final int[] BUTTON = {36 * Q, 54 * Q, 54 * Q};
    private static final int KEY = 8 * Q;
    private static final int COIN = 7 * Q;
    private static final int SMALL_COIN = 6 * Q;
    private static final int GAP = Q;
    /** Before and after the plus between the keys and the mcoins. */
    private static final int PLUS_GAP = 6;

    private static final int BALANCE_END = 156 * Q;
    private static final int DIGIT = 6 * Q;
    private static final int GROUP_GAP = 4 * Q;

    /** A letter stands this far from the left of its picture, and the pen moves on by the whole picture. */
    private static final int LETTER_BEFORE = Q;

    private static final int LETTER_STEP = 11 * Q;

    private static final int WHITE = 0xFFFFFF;
    private static final int KEY_COLOUR = 0xFFE9A8;
    private static final int PRICE = 0xFFE38A;
    private static final int GOLD = 0xF6C453;
    private static final int TOO_MUCH = 0xFF8C94;

    private final List<Piece> pieces = new ArrayList<>();
    private int pen = TITLE_X;

    private CratesWindow() {}

    /** The rewards in the order of the tiles: the three signs under each other in columns first, then the rest. */
    static List<CrateCard> order(List<CrateCard> cards) {
        return cards.stream()
                .sorted(Comparator.comparing((CrateCard card) -> card.kind().ordinal() >= COLUMNS)
                        .thenComparing(
                                Comparator.comparingDouble(CrateCard::chance).reversed())
                        .thenComparing(CrateCard::kind))
                .toList();
    }

    /**
     * What to write as the title of the window.
     *
     * @param open the open tab
     * @param tabs one for each of {@link CrateDraw#LOOKS}; empty for a crate that is not sold
     * @param cards the rewards of the open crate, in their {@link #order}
     * @param offers one for each of {@link #COUNTS}
     */
    static List<Piece> pieces(
            int open, List<Optional<Tab>> tabs, List<CrateCard> cards, List<Offer> offers, long mcoins) {
        CratesWindow window = new CratesWindow();
        for (int i = 0; i < PARTS; i++) {
            window.picture(WINDOW + PARTS * open + i, i % 4 * PART, PART, WHITE);
        }
        window.balance(mcoins);
        for (int i = 0; i < tabs.size(); i++) {
            Optional<Tab> tab = tabs.get(i);
            if (tab.isPresent()) {
                window.tab(i, tab.get());
            }
        }
        for (int i = 0; i < Math.min(TILES, cards.size()); i++) {
            window.tile(i, cards.get(i));
        }
        for (int i = 0; i < offers.size(); i++) {
            window.button(i, open, offers.get(i));
        }
        return window.pieces;
    }

    static Component title(List<Piece> pieces) {
        TextComponent.Builder all = Component.text();
        for (Piece piece : pieces) {
            all.append(Component.text(piece.text(), TextColor.color(piece.colour()))
                    .font(Key.key("mchosting", FONTS + piece.font())));
        }
        return all.build();
    }

    private void tab(int index, Tab tab) {
        int x = TILE_X + TILE * index;
        if (tab.keys() > 0) {
            picture(KEYS + index, x + KEY_X, KEY, WHITE);
            String count = Text.number(tab.keys());
            String text = count + " " + CrateCard.counted(tab.keys(), "klucz", "klucze", "kluczy");
            int room = TAB_END - KEYS_X;
            boolean fits = CrateLetters.width("zakladka", text) <= room;
            words("zakladka", "zakladka", fits ? text : count, x + KEYS_X, room, KEY_COLOUR);
        } else {
            String text = Text.number(tab.price());
            words("zakladka", "zakladka", text, x + PRICE_X, TAB_END - PRICE_X - SMALL_COIN, GOLD);
            picture(COINS, x + PRICE_X + CrateLetters.width("zakladka", text) + GAP, SMALL_COIN, WHITE);
        }
    }

    private void tile(int index, CrateCard card) {
        int row = index / COLUMNS;
        int x = TILE_X + TILE * (index % COLUMNS);
        CrateRank rank = card.rank();
        int plate = PLATES + 20 * row + 4 * card.kind().ordinal() + rank.ordinal();
        picture(plate, x, TILE, WHITE);
        words("nazwa" + row, "nazwa", card.title(), x + WORDS_X, WORDS_END - WORDS_X, WHITE);
        String chance = card.percent();
        int wide = CrateLetters.width("szansa", chance);
        String time = card.kind() == CrateCard.Kind.WOREK ? card.big() : card.small();
        words("czas" + row, "czas", time, x + WORDS_X, CHANCE_END - wide - Q - WORDS_X, rank.pale());
        words("szansa" + row, "szansa", chance, x + CHANCE_END - wide, wide, rank.words());
    }

    /** What a button costs: keys, mcoins, or both. */
    private void button(int index, int open, Offer offer) {
        picture(BUTTONS + 3 * index + offer.button().ordinal(), BUTTON_X[index], BUTTON[index], WHITE);
        if (offer.button() == Button.ASK) {
            return;
        }
        String size = "przycisk";
        CrateOrder order = offer.order();
        String keys = order.used() > 0 ? Text.number(order.used()) : "";
        String price = order.missing() > 0 ? Text.number(order.price()) : "";
        String plus = keys.isEmpty() || price.isEmpty() ? "" : "+";
        int wide = CrateLetters.width(size, keys + plus + price)
                + (keys.isEmpty() ? 0 : GAP + KEY)
                + (plus.isEmpty() ? 0 : 2 * PLUS_GAP)
                + (price.isEmpty() ? 0 : GAP + COIN);
        int x = BUTTON_X[index] + (BUTTON[index] - wide) / 2;
        if (!keys.isEmpty()) {
            x = words(size, size, keys, x, BUTTON[index], WHITE) + GAP;
            picture(KEYS + CrateDraw.LOOKS.size() + open, x, KEY, WHITE);
            x += KEY;
        }
        if (!plus.isEmpty()) {
            x = words(size, size, plus, x + PLUS_GAP, BUTTON[index], WHITE) + PLUS_GAP;
        }
        if (!price.isEmpty()) {
            int colour = offer.button() == Button.SHORT ? TOO_MUCH : PRICE;
            x = words(size, size, price, x, BUTTON[index], colour) + GAP;
            picture(COINS + 1, x, COIN, WHITE);
        }
    }

    private void balance(long mcoins) {
        String digits = Long.toString(mcoins);
        int x = BALANCE_END + Q - DIGIT * digits.length() - GROUP_GAP * ((digits.length() - 1) / 3);
        for (int i = 0; i < digits.length(); i++) {
            if (i > 0 && (digits.length() - i) % 3 == 0) {
                x += GROUP_GAP;
            }
            picture(BALANCE + digits.charAt(i) - '0', x, DIGIT - Q, GOLD);
            x += DIGIT;
        }
    }

    private void picture(int glyph, int x, int width, int colour) {
        add(PAINTED, move(x - pen) + (char) glyph, colour);
        // Every picture moves the pen one pixel past its own width.
        pen = x + width + Q;
    }

    /** Writes the beginning of a text that fits into {@code room}; gives where it ends. */
    private int words(String font, String size, String text, int x, int room, int colour) {
        StringBuilder out = new StringBuilder();
        int at = x;
        for (int letter : CrateLetters.fitting(size, text, room).codePoints().toArray()) {
            int width = CrateLetters.width(size, letter);
            if (letter != ' ') {
                out.append(move(at - LETTER_BEFORE - pen)).appendCodePoint(letter);
                pen = at - LETTER_BEFORE + LETTER_STEP;
            }
            at += width;
        }
        if (!out.isEmpty()) {
            add(font, out.toString(), colour);
        }
        return at;
    }

    private void add(String font, String text, int colour) {
        Piece last = pieces.isEmpty() ? null : pieces.getLast();
        if (last != null && last.font().equals(font) && last.colour() == colour) {
            pieces.set(pieces.size() - 1, new Piece(font, last.text() + text, colour));
        } else {
            pieces.add(new Piece(font, text, colour));
        }
    }

    private static String move(int quarters) {
        StringBuilder out = new StringBuilder();
        for (int left = quarters; left != 0; ) {
            int step = Math.clamp(left, -MOVES, MOVES);
            out.append((char) (MOVE + step));
            left -= step;
        }
        return out.toString();
    }
}
