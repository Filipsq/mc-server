package pl.mchosting.server.hub;

import java.util.List;

/**
 * The title of the game menu when players have the server resource pack: characters of the font
 * {@code mchosting:menu} that draw a dark background, a picture for each game tile and the header of
 * the open tab. Must match {@code resourcepack/generator.py}.
 */
final class MenuGlyphs {

    /** Tile keys in the order of their pictures in the font (row A at U+E010, row B at U+E020). */
    static final List<String> TILE_KEYS =
            List.of("LOWY", "SPLEEF", "TNT_RUN", "PARKOUR", "DUELS", "ALEJA", "AMFITEATR", "SPAWN");

    static final int TILES_PER_ROW = 4;
    static final int MAX_TILES = TILES_PER_ROW * 2;

    /** Background quarters (a glyph must fit in 256x256): top-left, top-right, bottom-left, bottom-right. */
    private static final char BACKGROUND = (char) 0xE008;

    private static final char FIRST_HEADER = (char) 0xE001;
    private static final char ROW_A = (char) 0xE010;
    private static final char ROW_B = (char) 0xE020;
    private static final char LEFT = (char) 0xF801;
    private static final char RIGHT = (char) 0xF811;
    /** Each background quarter is 88 pixels wide and moves the pen by 89. */
    private static final int QUARTER_ADVANCE = 89;
    /** Bitmap glyphs move the pen by their width plus one pixel; two quarters side by side. */
    private static final int BACKGROUND_ADVANCE = 2 * QUARTER_ADVANCE - 1;

    private static final int TITLE_X = 8;
    private static final int TILE = 36;
    private static final int TILES_LEFT = 7;
    private static final int TILE_ADVANCE = TILE + 1;

    private MenuGlyphs() {}

    /**
     * @param header 0 Polecane, 1 Popularne, 2 Wszystkie
     * @param tiles tile keys in the order they are shown, at most {@link #MAX_TILES}
     */
    static String title(int header, List<String> tiles) {
        if (header < 0 || header > 2) {
            throw new IllegalArgumentException("header " + header);
        }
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
                throw new IllegalArgumentException("no picture for " + tiles.get(i));
            }
            int x = TILES_LEFT + TILE * (i % TILES_PER_ROW);
            title.append(move(x - pen)).append((char) ((i < TILES_PER_ROW ? ROW_A : ROW_B) + index));
            pen = x + TILE_ADVANCE;
        }
        title.append(move(TITLE_X - pen)).append((char) (FIRST_HEADER + header));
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

    /** Menu slots of tile {@code i}: two by two, left to right, then the second row of tiles. */
    static int[] slots(int i) {
        int row = i < TILES_PER_ROW ? 2 : 4;
        int col = (i % TILES_PER_ROW) * 2;
        int first = row * 9 + col;
        return new int[] {first, first + 1, first + 9, first + 10};
    }
}
