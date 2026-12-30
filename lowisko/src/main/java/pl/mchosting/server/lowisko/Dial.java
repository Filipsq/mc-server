package pl.mchosting.server.lowisko;

import java.util.List;

/**
 * The clock beside the hotbar that shows how fast a boat goes, made of pictures of the font {@code mchosting:lowisko_licznik}
 * (resourcepack/lowisko_dial.py, the numbers must match). They belong to the line above the hotbar and hang far below it. From behind
 * the words of that line the pen goes to the place of the clock and in the end back to where it was, so neither moves the other.
 *
 * @param knots what is written on it
 * @param hand which of its hands is seen, from the lowest speed to the highest
 */
record Dial(int knots, int hand) {

    static final String FONT = "lowisko_licznik";

    /** From the middle of the screen to its left edge: a little beside the hotbar, which ends 91 pixels to the right. */
    static final int LEFT = 97;

    static final int WIDE = 66;

    static final int HANDS = 25;

    /** Up to here goes the hand at the full speed of the boat; the rest is for a turbo, a sprint or a leap. */
    private static final double FULL = 0.72;

    /** How many times its own speed brings the hand to the end. */
    private static final double MOST = 1.7;

    /** The middle of the plate with the number, a digit with its edge and the step to the next one, and the room before the word. */
    private static final int MIDDLE = 33;

    private static final int DIGIT = 9;
    private static final int STEP = 7;
    private static final int GAP = 2;

    /** How wide "węzeł", "węzły" and "węzłów" are. */
    private static final int[] WORDS = {26, 26, 33};

    private static final int WHITE = 0xFFFFFF;

    /** The number when the boat goes faster than it can by itself. */
    private static final int WILD = 0xFFC95C;

    private static final char FACE = '\uE000';
    private static final char DIGITS = '\uE010';
    private static final char WORD = '\uE020';
    private static final char RIGHT_STEP = '\uE030';
    private static final char LEFT_STEP = '\uE040';
    private static final char HAND = '\uE100';

    /**
     * What it shows.
     *
     * @param pace blocks a tick
     * @param full the speed the boat reaches by itself
     */
    static Dial of(double pace, double full) {
        double fast = pace / full;
        double part = fast <= 1 ? fast * FULL : FULL + (fast - 1) / (MOST - 1) * (1 - FULL);
        return new Dial(
                Math.min(99, Instruments.speed(20 * pace)), (int) Math.round(Math.clamp(part, 0, 1) * (HANDS - 1)));
    }

    private boolean wild() {
        return hand > Math.round(FULL * (HANDS - 1)) + 1;
    }

    /**
     * The pictures, to be written right behind the words of the line.
     *
     * @param words how many pixels the words before it take
     */
    List<ReelBar.Piece> behind(int words) {
        // The game puts the middle of the whole line into the middle of the screen, and rounds down.
        int start = LEFT + words / 2 - words;
        String number = String.valueOf(knots);
        int form = form(knots);
        int wide = STEP * number.length() + GAP + WORDS[form];
        int left = MIDDLE - (wide + 1) / 2;
        StringBuilder face = new StringBuilder(step(start));
        put(face, FACE, WIDE, 0);
        put(face, (char) (HAND + hand), WIDE, 0);
        StringBuilder digits = new StringBuilder(step(left));
        for (int i = 0; i < number.length(); i++) {
            put(digits, (char) (DIGITS + number.charAt(i) - '0'), DIGIT, STEP);
        }
        StringBuilder word = new StringBuilder(step(GAP - 1));
        put(word, (char) (WORD + form), WORDS[form], 0);
        word.append(step(-start - left - STEP * number.length() - GAP + 1));
        return List.of(
                new ReelBar.Piece(face.toString(), WHITE),
                new ReelBar.Piece(digits.toString(), wild() ? WILD : WHITE),
                new ReelBar.Piece(word.toString(), WHITE));
    }

    /** One picture, with the pen so many pixels behind its left edge afterwards. */
    private static void put(StringBuilder line, char glyph, int wide, int then) {
        line.append(glyph).append(step(then - wide - 1));
    }

    private static int form(int knots) {
        return switch (Instruments.knots(knots)) {
            case "węzeł" -> 0;
            case "węzły" -> 1;
            default -> 2;
        };
    }

    /** Moves the pen without drawing. */
    static String step(int pixels) {
        StringBuilder steps = new StringBuilder();
        int left = Math.abs(pixels);
        for (int bit = 8; bit >= 0; bit--) {
            while (left >= 1 << bit) {
                steps.append((char) ((pixels > 0 ? RIGHT_STEP : LEFT_STEP) + bit));
                left -= 1 << bit;
            }
        }
        return steps.toString();
    }
}
