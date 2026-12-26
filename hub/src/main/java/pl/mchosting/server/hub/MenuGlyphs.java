package pl.mchosting.server.hub;

import java.util.List;

/**
 * The title of the game menu when players have the server resource pack: characters of the font
 * {@code mchosting:menu} that draw a dark background, a picture for each game tile and the header of
 * the open tab. Must match {@code resourcepack/generator.py}.
 *
 * <p>Tiles are 3 slots wide and 2 high, three in a row. The first two rows of tiles are in the chest
 * (rows 1–4), the other two cover the player's own inventory, which the menu borrows while open.
 */
final class MenuGlyphs {

    /** Tile kinds in the order of their pictures in the font. */
    static final List<String> TILE_KEYS = List.of(
            "LOWY",
            "SPLEEF",
            "TNT_RUN",
            "PARKOUR",
            "DUELS",
            "UNKNOWN",
            "SMECZ",
            "LEGENDY",
            "LOWISKO",
            "LOWISKO_BUDOWA");

    /** Picture of a game that is not on the server yet. */
    static final String UNKNOWN = "UNKNOWN";

    /** What a game's key ends with for its picture while it is still being built. */
    static final String UNDER_CONSTRUCTION = "_BUDOWA";

    static final int TILES_PER_ROW = 3;
    static final int TILE_ROWS = 4;
    static final int MAX_TILES = TILES_PER_ROW * TILE_ROWS;

    /** Background quarters (a glyph must fit in 256x256): top-left, top-right, bottom-left, bottom-right. */
    private static final char BACKGROUND = (char) 0xE008;

    private static final char FIRST_HEADER = (char) 0xE001;
    private static final char FIRST_TILE = (char) 0xE010;
    private static final int TILE_ROW_STEP = 0x10;
    private static final char LEFT = (char) 0xF801;
    private static final char RIGHT = (char) 0xF811;
    /** Each background quarter is 88 pixels wide and moves the pen by 89. */
    private static final int QUARTER_ADVANCE = 89;
    /** Bitmap glyphs move the pen by their width plus one pixel; two quarters side by side. */
    private static final int BACKGROUND_ADVANCE = 2 * QUARTER_ADVANCE - 1;

    private static final int TITLE_X = 8;
    private static final int TILE_WIDTH = 54;
    private static final int TILES_LEFT = 7;
    private static final int TILE_ADVANCE = TILE_WIDTH + 1;
    /** The tab name sits in the bottom chest row, right of the three tab buttons. */
    private static final int HEADER_X = 64;

    /** A slot of the chest ({@code top}) or of the player's own inventory (index as in {@code PlayerInventory}). */
    record Slot(boolean top, int index) {}

    private MenuGlyphs() {}

    /**
     * @param header 0 Polecane, 1 Popularne, 2 Wszystkie
     * @param tiles tile kinds in the order they are shown, at most {@link #MAX_TILES}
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
            int x = TILES_LEFT + TILE_WIDTH * (i % TILES_PER_ROW);
            int row = i / TILES_PER_ROW;
            title.append(move(x - pen)).append((char) (FIRST_TILE + TILE_ROW_STEP * row + index));
            pen = x + TILE_ADVANCE;
        }
        title.append(move(HEADER_X - pen)).append((char) (FIRST_HEADER + header));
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

    /**
     * The six slots under tile {@code i}, top row left to right, then the bottom row; the last one is
     * the bottom-right corner.
     */
    static List<Slot> slots(int i) {
        if (i < 0 || i >= MAX_TILES) {
            throw new IllegalArgumentException("tile " + i);
        }
        int col = (i % TILES_PER_ROW) * 3;
        int upper;
        int lower;
        boolean top;
        switch (i / TILES_PER_ROW) {
            case 0 -> {
                top = true;
                upper = 9 + col;
                lower = upper + 9;
            }
            case 1 -> {
                top = true;
                upper = 27 + col;
                lower = upper + 9;
            }
            case 2 -> {
                top = false;
                upper = 9 + col;
                lower = upper + 9;
            }
            default -> {
                // Last row of the backpack, then the hotbar (player inventory slots 0–8).
                top = false;
                upper = 27 + col;
                lower = col;
            }
        }
        return List.of(
                new Slot(top, upper),
                new Slot(top, upper + 1),
                new Slot(top, upper + 2),
                new Slot(top, lower),
                new Slot(top, lower + 1),
                new Slot(top, lower + 2));
    }
}
