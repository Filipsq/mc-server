package pl.mchosting.server.kosmetyki;

import net.kyori.adventure.key.Key;

/**
 * The windows of the mcoin shop 3.0 as characters of the font {@code mchosting:sklep3}: every window is a
 * picture over the whole 6 row chest, cut into four rows of four pieces, and the player's mcoins are written
 * over its header with the digits of the same font. Must match {@code resourcepack/shop3.py}.
 */
final class ShopFont {

    static final Key KEY = Key.key(Pack.NAMESPACE, "sklep3");

    /** Windows in the order of {@code WINDOWS} in shop3.py. */
    static final int MAIN = 0;

    static final char FIRST_WINDOW = (char) 0xE400;
    static final char DIGITS = (char) 0xE3F0;

    /** A piece is 44 pixels wide and moves the pen by one more. */
    static final int PIECE_ADVANCE = 45;

    static final int PIECES = 4;
    static final int ROWS = 4;
    static final int DIGIT_ADVANCE = 6;
    static final int GROUP_GAP = 2;

    /** The mcoins end at this x of the window and never start before {@link #BALANCE_LEFT}. */
    static final int BALANCE_RIGHT = 162;

    static final int BALANCE_LEFT = 119;

    /** The title starts this far right of the window's left edge. */
    private static final int TITLE_X = 8;

    private ShopFont() {}

    /** The title that draws window {@code index} with {@code mcoins} in its header. */
    static String title(int index, long mcoins) {
        StringBuilder out = new StringBuilder();
        int pen = TITLE_X;
        for (int row = 0; row < ROWS; row++) {
            out.append(ShopGlyphs.move(-pen));
            for (int piece = 0; piece < PIECES; piece++) {
                if (piece > 0) {
                    out.append(ShopGlyphs.move(-1));
                }
                out.append((char) (FIRST_WINDOW + 16 * index + PIECES * row + piece));
            }
            pen = (PIECES - 1) * (PIECE_ADVANCE - 1) + PIECE_ADVANCE;
        }
        String number = balance(mcoins);
        out.append(ShopGlyphs.move(BALANCE_RIGHT - width(number) - pen));
        for (int i = 0; i < number.length(); i++) {
            char c = number.charAt(i);
            out.append(c == ' ' ? ShopGlyphs.move(GROUP_GAP) : String.valueOf((char) (DIGITS + (c - '0'))));
        }
        return out.toString();
    }

    /** The number with its thousands apart ("75 602") while that fits the header, else without gaps. */
    static String balance(long mcoins) {
        String plain = Long.toString(Math.max(0, mcoins));
        StringBuilder grouped = new StringBuilder();
        for (int i = 0; i < plain.length(); i++) {
            if (i > 0 && (plain.length() - i) % 3 == 0) {
                grouped.append(' ');
            }
            grouped.append(plain.charAt(i));
        }
        return width(grouped.toString()) <= BALANCE_RIGHT - BALANCE_LEFT ? grouped.toString() : plain;
    }

    /** How many pixels the number takes. */
    static int width(String number) {
        int width = 0;
        for (int i = 0; i < number.length(); i++) {
            width += number.charAt(i) == ' ' ? GROUP_GAP : DIGIT_ADVANCE;
        }
        return width;
    }
}
