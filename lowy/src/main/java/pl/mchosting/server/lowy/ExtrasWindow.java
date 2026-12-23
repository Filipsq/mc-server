package pl.mchosting.server.lowy;

import java.util.List;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

/**
 * The painted window of the {@link ShotExtra}s: characters of the font {@code mchosting:lowy_dodatki}, made by {@code
 * resourcepack/lowy_extras_gui.py}, which has the same numbers. Over the window, which is the same for everybody, come
 * the pictures in the chosen pattern, the prices and the switches.
 */
final class ExtrasWindow {

    /** The button of a card: it can be bought, there are not enough mcoins, buy it for sure?, switched on or off. */
    enum Button {
        BUY,
        SHORT,
        ASK,
        ON,
        OFF
    }

    /** A card of the window; the price is shown until the extra is bought. */
    record Card(Button button, long price) {}

    static final Key FONT = Key.key("mchosting", "lowy_dodatki");

    static final int TILES = 0xE000;
    /** Three pictures of every {@link ExtraLook}, one for each card. */
    static final int PICTURES = 0xE020;
    /** The first pattern, in the element of the weapon. */
    static final int SWATCHES = 0xE050;

    static final int CHOSEN = 0xE060;
    static final int BUTTONS = 0xE061;
    static final int TRAIL = 0xE068;
    /** The button of the test shot in every state of {@link ShotWardrobe.Trial}, in two halves. */
    static final int TRIALS = 0xE069;

    static final int PRICE = 0xE080;
    static final int BALANCE = 0xE08A;

    /** Pixels from the left edge of the window, as everything here. */
    private static final int TITLE_X = 8;

    private static final int TILE = 44;
    private static final int TILES_IN_ROW = 4;
    private static final int TILE_ROWS = 4;
    private static final int CARD_X = 8;
    private static final int CARD_STEP = 54;
    private static final int PICTURE = 52;
    private static final int BUTTON = 50;
    private static final int SWATCH_X = 26;
    private static final int SWATCH_STEP = 36;
    private static final int SWATCH = 34;
    private static final int TRAIL_X = 26;
    private static final int TRAIL_WIDTH = 17;
    private static final int TRIAL_X = 44;
    private static final int TRIAL_HALF = 44;
    /** Where a price ends before its coin, from the left edge of the button; nearer to the words of the question. */
    private static final int PRICE_END = 30;

    private static final int ASKED_PRICE_END = 40;
    private static final int BALANCE_END = 156;

    private static final int DIGIT = 6;
    private static final int GROUP_GAP = 4;

    private static final TextColor SHORT = TextColor.color(0xFF7C86);
    private static final TextColor GOLD = TextColor.color(0xF6C453);

    private final TextComponent.Builder all = Component.text();
    /** Where the next character would be drawn. */
    private int pen = TITLE_X;

    private ExtrasWindow() {}

    /**
     * The title that draws the window for a hunter with this weapon and pattern; {@code trail} says whether they have
     * one of the old shot trails.
     */
    static Component title(
            Weapon weapon, ExtraStyle style, List<Card> cards, ShotWardrobe.Trial trial, boolean trail, long mcoins) {
        ExtrasWindow window = new ExtrasWindow();
        for (int i = 0; i < TILES_IN_ROW * TILE_ROWS; i++) {
            window.picture(TILES + i, i % TILES_IN_ROW * TILE, TILE);
        }
        window.number(BALANCE, mcoins, BALANCE_END, GOLD);
        ExtraLook look = ExtraLook.of(style, weapon);
        for (int i = 0; i < cards.size(); i++) {
            window.card(i, look, cards.get(i));
        }
        window.picture(SWATCHES + ExtraLook.of(ExtraStyle.ZYWIOL, weapon).ordinal(), SWATCH_X, SWATCH);
        window.picture(CHOSEN, SWATCH_X + SWATCH_STEP * style.ordinal(), SWATCH);
        if (trail) {
            window.picture(TRAIL, TRAIL_X, TRAIL_WIDTH);
        }
        for (int half = 0; half < 2; half++) {
            window.picture(TRIALS + 2 * trial.ordinal() + half, TRIAL_X + half * TRIAL_HALF, TRIAL_HALF);
        }
        return window.all.font(FONT).build();
    }

    private void card(int index, ExtraLook look, Card card) {
        int x = CARD_X + CARD_STEP * index;
        picture(PICTURES + 3 * look.ordinal() + index, x, PICTURE);
        picture(BUTTONS + card.button().ordinal(), x + 1, BUTTON);
        switch (card.button()) {
            case BUY -> number(PRICE, card.price(), x + 1 + PRICE_END, NamedTextColor.WHITE);
            case SHORT -> number(PRICE, card.price(), x + 1 + PRICE_END, SHORT);
            case ASK -> number(PRICE, card.price(), x + 1 + ASKED_PRICE_END, NamedTextColor.WHITE);
            case ON, OFF -> {
                // Nothing to pay any more.
            }
        }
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
