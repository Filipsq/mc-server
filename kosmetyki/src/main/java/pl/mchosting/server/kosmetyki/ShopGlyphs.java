package pl.mchosting.server.kosmetyki;

import java.util.List;

/**
 * The title of the mcoin shop when players have the server resource pack: characters of the font
 * {@code mchosting:sklep} that draw a dark background with the shop's name and a picture for each section,
 * two by two slots like the game menu in the hub. Must match {@code resourcepack/generator.py}.
 */
final class ShopGlyphs {

    /** Section keys in the order of their pictures in the font (row A at U+E010, row B at U+E020). */
    static final List<String> TILE_KEYS = List.of(
            "AURY", "SKRZYDLA", "NAKRYCIA", "PETY", "SKRZYNKI", "SLADY", "PETY_LATAJACE", "GLOWA", "REKAWICE", "BUTY");

    static final int TILES_PER_ROW = 4;
    static final int MAX_TILES = TILES_PER_ROW * 2;

    /** Background quarters: top-left, top-right, bottom-left, bottom-right. */
    private static final char BACKGROUND = (char) 0xE008;

    private static final char ROW_A = (char) 0xE010;
    private static final char ROW_B = (char) 0xE020;
    private static final char LEFT = (char) 0xF801;
    private static final char RIGHT = (char) 0xF811;
    private static final int QUARTER_ADVANCE = 89;
    private static final int BACKGROUND_ADVANCE = 2 * QUARTER_ADVANCE - 1;

    /** The title starts this far right of the window's left edge. */
    private static final int TITLE_X = 8;

    private static final int TILE = 36;
    private static final int TILES_LEFT = 7;
    private static final int TILE_ADVANCE = TILE + 1;

    private ShopGlyphs() {}

    /** The title for these section keys in this order; keys without a picture leave an empty place. */
    static String title(List<String> tiles) {
        if (tiles.size() > MAX_TILES) {
            throw new IllegalArgumentException("too many tiles: " + tiles.size());
        }
        StringBuilder title = new StringBuilder();
        int pen = TITLE_X;
        for (int row = 0; row < 2; row++) {
            title.append(move(-pen)).append((char) (BACKGROUND + row * 2));
            title.append(move(-1)).append((char) (BACKGROUND + row * 2 + 1));
            pen = BACKGROUND_ADVANCE;
        }
        for (int i = 0; i < tiles.size(); i++) {
            int index = TILE_KEYS.indexOf(tiles.get(i));
            if (index < 0) {
                continue;
            }
            int x = TILES_LEFT + TILE * (i % TILES_PER_ROW);
            title.append(move(x - pen)).append((char) ((i < TILES_PER_ROW ? ROW_A : ROW_B) + index));
            pen = x + TILE_ADVANCE;
        }
        return title.toString();
    }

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
