package pl.mchosting.server.kosmetyki;

/**
 * What all windows of the mcoin shop share: characters that move the pen in their fonts ({@code resourcepack/shop3.py})
 * and the slots under the pictures of the sections, two by two like in the game menu in the hub.
 */
final class ShopGlyphs {

    private static final int TILES_PER_ROW = 4;
    static final int MAX_TILES = TILES_PER_ROW * 2;

    private static final char LEFT = (char) 0xF801;
    private static final char RIGHT = (char) 0xF811;

    private ShopGlyphs() {}

    /** Characters that move the pen by {@code pixels} (negative is left), at most 511 either way. */
    static String move(int pixels) {
        if (Math.abs(pixels) > 511) {
            throw new IllegalArgumentException("too far: " + pixels);
        }
        char base = pixels < 0 ? LEFT : RIGHT;
        int left = Math.abs(pixels);
        StringBuilder out = new StringBuilder();
        for (int bit = 0; left > 0; bit++, left >>= 1) {
            if ((left & 1) != 0) {
                out.append((char) (base + bit));
            }
        }
        return out.toString();
    }

    /** Menu slots of tile {@code i}: two by two, rows 2-3 then rows 4-5. */
    static int[] slots(int i) {
        int row = i < TILES_PER_ROW ? 2 : 4;
        int col = (i % TILES_PER_ROW) * 2;
        int first = row * 9 + col;
        return new int[] {first, first + 1, first + 9, first + 10};
    }
}
