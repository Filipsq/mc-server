package pl.mchosting.server.lowy;

import java.util.List;
import java.util.Optional;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

/**
 * The painted window of the {@link HunterClass}es: characters of the font {@code mchosting:lowy_klasy}, made by {@code
 * resourcepack/lowy_klasy_gui.py}, which has the same numbers. Over the window, which is the same for everybody, come
 * the levels, the buttons and the labels of the four cards.
 */
final class ClassesWindow {

    /** The button of a card: the next level can be bought, there are not enough mcoins, buy it for sure?, none left. */
    enum Button {
        BUY,
        SHORT,
        ASK,
        FULL
    }

    /** The label on the portrait of a class the hunter has: worn, can be put on, not before tomorrow. */
    enum State {
        WORN,
        READY,
        TOMORROW
    }

    /** The bar at the bottom: no class yet, it can be changed today, it was changed today. */
    enum Note {
        CHOOSE,
        FREE,
        CHANGED
    }

    /** A card of the window; {@code state} is empty for a class the hunter does not have. */
    record Card(int level, Button button, long price, Optional<State> state) {}

    static final Key FONT = Key.key("mchosting", "lowy_klasy");

    static final int TILES = 0xE000;
    /** The three bonuses of each class, for 0 to 3 levels bought. */
    static final int LEVELS = 0xE010;
    /** The bars at the bottom, each in three parts. */
    static final int NOTES = 0xE020;

    static final int BALANCE = 0xE030;
    /** From here on there is one of each for the upper two cards, and one for the lower two {@link #STRIDE} further. */
    static final int BUTTONS = 0xE040;

    static final int STATES = 0xE048;
    /** The frame around the class that is worn, in two halves. */
    static final int WORN = 0xE04C;

    static final int PRICE = 0xE050;
    static final int STRIDE = 0x20;

    /** Pixels from the left edge of the window, as everything here. */
    private static final int TITLE_X = 8;

    private static final int TILE = 44;
    private static final int TILES_IN_ROW = 4;
    private static final int TILE_ROWS = 4;
    private static final int CARD_X = 7;
    private static final int CARD_STEP = 90;
    /** From the left edge of a card. */
    private static final int LEVELS_X = 32;

    private static final int LEVELS_WIDTH = 39;
    private static final int BUTTON_X = 36;
    private static final int BUTTON = 34;
    private static final int STATE_X = 3;
    private static final int STATE = 30;
    private static final int WORN_HALF = 36;
    /** Where a price ends before its coin. */
    private static final int PRICE_END = 57;

    private static final int NOTE_X = 26;
    private static final int NOTE_PART = 48;
    private static final int NOTE_PARTS = 3;
    private static final int BALANCE_END = 156;

    private static final int DIGIT = 6;
    private static final int GROUP_GAP = 4;

    private static final TextColor SHORT = TextColor.color(0xFF7C86);
    private static final TextColor GOLD = TextColor.color(0xF6C453);

    private final TextComponent.Builder all = Component.text();
    /** Where the next character would be drawn. */
    private int pen = TITLE_X;

    private ClassesWindow() {}

    /** The title that draws the window; the cards are in the order of {@link HunterClass}. */
    static Component title(List<Card> cards, Note note, long mcoins) {
        ClassesWindow window = new ClassesWindow();
        for (int i = 0; i < TILES_IN_ROW * TILE_ROWS; i++) {
            window.picture(TILES + i, i % TILES_IN_ROW * TILE, TILE);
        }
        window.number(BALANCE, mcoins, BALANCE_END, GOLD);
        for (int i = 0; i < cards.size(); i++) {
            window.card(i, cards.get(i));
        }
        for (int part = 0; part < NOTE_PARTS; part++) {
            window.picture(NOTES + NOTE_PARTS * note.ordinal() + part, NOTE_X + NOTE_PART * part, NOTE_PART);
        }
        return window.all.font(FONT).build();
    }

    private void card(int index, Card card) {
        int x = CARD_X + CARD_STEP * (index % 2);
        int row = STRIDE * (index / 2);
        picture(LEVELS + (HunterClass.MAX_LEVEL + 1) * index + card.level(), x + LEVELS_X, LEVELS_WIDTH);
        picture(BUTTONS + row + card.button().ordinal(), x + BUTTON_X, BUTTON);
        switch (card.button()) {
            case BUY -> number(PRICE + row, card.price(), x + PRICE_END, NamedTextColor.WHITE);
            case SHORT -> number(PRICE + row, card.price(), x + PRICE_END, SHORT);
            case ASK, FULL -> {
                // Words instead of a price.
            }
        }
        if (card.state().isEmpty()) {
            return;
        }
        State state = card.state().get();
        if (state == State.WORN) {
            for (int half = 0; half < 2; half++) {
                picture(WORN + row + half, x + WORN_HALF * half, WORN_HALF);
            }
        }
        picture(STATES + row + state.ordinal(), x + STATE_X, STATE);
    }

    private void picture(int glyph, int x, int width) {
        write(String.valueOf((char) glyph), x, width, NamedTextColor.WHITE);
    }

    /** Digits that end right before {@code end}; {@code zero} is the first of the ten in their line. */
    private void number(int zero, long value, int end, TextColor colour) {
        String digits = Long.toString(value);
        StringBuilder text = new StringBuilder();
        int width = -1;
        for (int i = 0; i < digits.length(); i++) {
            if (i > 0 && (digits.length() - i) % 3 == 0) {
                text.append(WindowGlyphs.move(GROUP_GAP));
                width += GROUP_GAP;
            }
            text.append((char) (zero + digits.charAt(i) - '0'));
            width += DIGIT;
        }
        write(text.toString(), end - width, width, colour);
    }

    /** Every character moves the pen one pixel past its own width. */
    private void write(String text, int x, int width, TextColor colour) {
        all.append(Component.text(WindowGlyphs.move(x - pen) + text, colour));
        pen = x + width + 1;
    }
}
