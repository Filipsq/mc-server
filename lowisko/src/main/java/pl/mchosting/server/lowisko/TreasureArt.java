package pl.mchosting.server.lowisko;

import java.util.Arrays;
import java.util.List;

/**
 * The picture of one treasure map: a plan of the ground around the X as an old sailor drew it with a brush and ink on
 * parchment. It is made from the {@link Survey}, so it always fits the world. Not on the main thread.
 */
final class TreasureArt {

    static final int SIDE = ChartArt.SIDE;

    /** Pixels of a block. */
    static final int ZOOM = SIDE / Survey.SIDE;

    /** A pixel without parchment: the edge of the map is torn. */
    static final int NOTHING = -1;

    /** How much of a wrong colour the next pixels make good. */
    private static final double GIVES = 0.85;

    private static final int INK = 0x3A2414;
    private static final int SEPIA = 0x7A5230;
    private static final int PAPER = 0xE9CF9E;
    private static final int BURNT = 0x6A3F1E;
    private static final int RED = 0xC2241C;

    /** The islands are painted over the paper with thin colours. */
    private static int wash(Survey.Land land) {
        return switch (land) {
            case WATER -> 0x9CC4BC;
            case LAVA -> 0xF07A2A;
            case SAND -> 0xF6E2AC;
            case GRASS -> 0xA9B56A;
            case SNOW -> 0xF4F4F0;
            case ICE -> 0xB4D2E2;
            case ROCK -> 0xB8A88E;
            case DARK -> 0x8E7A6C;
            case RUIN -> 0x9DBFA4;
            case CORAL -> 0xE09A96;
            case DECK -> 0xC79A5E;
            case ROOF -> 0xB8523A;
            case WALL -> 0x6E5440;
        };
    }

    private static final String[] X = {
        "##.......##",
        "###.....###",
        ".###...###.",
        "..###.###..",
        "...#####...",
        "....###....",
        "...#####...",
        "..###.####.",
        ".###...####",
        "###.....##.",
        "##........."
    };

    private static final String[] ANCHOR = {
        "...###...",
        "...#.#...",
        "...###...",
        ".#######.",
        "....#....",
        "#...#...#",
        "##..#..##",
        ".#######.",
        "...###..."
    };
    private static final String[] FISH = {
        ".........",
        "...###..#",
        "..#####.#",
        ".#.######",
        "#########",
        ".########",
        "..#####.#",
        "...###..#",
        "........."
    };
    private static final String[] HOOK = {
        "....###..",
        "....#.#..",
        "....###..",
        ".....#...",
        ".#...#...",
        "###..#...",
        ".#...#...",
        ".#...#...",
        "..###...."
    };
    private static final String[] BOAT = {
        "....#....",
        "...##....",
        "..###.#..",
        ".####.##.",
        "......###",
        "#########",
        ".#######.",
        "..#####..",
        "........."
    };
    private static final String[] BOOK = {
        ".........",
        ".###.###.",
        "#...#...#",
        "#.#.#.#.#",
        "#...#...#",
        "#.#.#.#.#",
        "#...#...#",
        "####.####",
        "....#...."
    };
    private static final String[] STAR = {
        "....#....",
        "....#....",
        "...###...",
        "#########",
        ".#######.",
        "..#####..",
        "..##.##..",
        ".##...##.",
        "........."
    };

    private static final String[] FIR = {
        "...#...", "..o#...", "..o##..", ".oo##..", "..o##..", ".oo###.", "oooo###", "...#...", "...#..."
    };
    private static final String[] ROUND = {
        "..###..", ".ooo##.", "#ooo###", "#oo####", "#o#####", ".#####.", "...#...", "...#..."
    };
    private static final String[] PALM = {
        ".##.##.", "#oo#oo#", "#.o#o.#", "#..#..#", "...#...", "...##..", "....#..", "....#.."
    };

    private final Spot spot;
    private final Survey survey;
    private final int[] picture = new int[SIDE * SIDE];

    /** Pixels from the next shore, for the lines around the coast. */
    private final int[] shore = new int[SIDE * SIDE];

    private TreasureArt(Sea sea, Spot spot) {
        this.spot = spot;
        this.survey = new Survey(sea, spot);
        Arrays.fill(picture, PAPER);
        shores();
        for (int y = 0; y < SIDE; y++) {
            for (int x = 0; x < SIDE; x++) {
                picture[y * SIDE + x] = ground(x, y);
            }
        }
        trees();
        Trail.Start start = Trail.start(spot);
        trail(start);
        drawing(X, crossX(), crossY(), RED, 0x7A120E, RED);
        drawing(sign(start.sign()), column(start.x()), row(start.z()), INK, PAPER, INK);
        boolean low = crossY() > SIDE / 2;
        rose(crossX() > SIDE / 2 ? 19 : SIDE - 20, low ? SIDE - 20 : 19);
        title(low ? 7 : SIDE - 22);
        paper();
    }

    /**
     * The whole map in the colours the game has, row by row. None of them looks like parchment, so what a pixel misses is
     * given on to the next ones, which also makes the grain of the paper. Where the map is torn off it is see-through.
     */
    static byte[] draw(Sea sea, Spot spot, MapInk ink) {
        int[] picture = new TreasureArt(sea, spot).picture;
        byte[] inks = new byte[picture.length];
        double[][] rest = new double[picture.length + SIDE + 2][3];
        for (int place = 0; place < picture.length; place++) {
            if (picture[place] == NOTHING) {
                continue;
            }
            int wanted = 0;
            for (int part = 0; part < 3; part++) {
                int shift = 16 - part * 8;
                wanted |=
                        (int) Math.clamp((picture[place] >> shift & 255) + rest[place][part] * GIVES, 0, 255) << shift;
            }
            inks[place] = ink.of(wanted);
            int shown = MapInk.shown(inks[place]);
            for (int part = 0; part < 3; part++) {
                int shift = 16 - part * 8;
                double miss = (wanted >> shift & 255) - (shown >> shift & 255);
                rest[place + 1][part] += miss * 7 / 16;
                rest[place + SIDE - 1][part] += miss * 3 / 16;
                rest[place + SIDE][part] += miss * 5 / 16;
                rest[place + SIDE + 1][part] += miss / 16;
            }
        }
        return inks;
    }

    private int crossX() {
        return (spot.x() - spot.left()) * ZOOM + ZOOM / 2;
    }

    private int crossY() {
        return (spot.z() - spot.top()) * ZOOM + ZOOM / 2;
    }

    private int column(double x) {
        return (int) ((x - spot.left()) * ZOOM);
    }

    private int row(double z) {
        return (int) ((z - spot.top()) * ZOOM);
    }

    /** The hand of the sailor shook: every pixel looks up its block a little beside where it should. */
    private static int shake(int x, int y, int seed) {
        return (int) Math.floor((x + (Harbour.noise(x, y, 5, seed) - 0.5) * 2.6) / ZOOM);
    }

    private int blockX(int x, int y) {
        return shake(x, y, 521);
    }

    private int blockY(int x, int y) {
        return (int) Math.floor((y + (Harbour.noise(x, y, 5, 522) - 0.5) * 2.6) / ZOOM);
    }

    private Survey.Land land(int x, int y) {
        return survey.land(blockX(x, y), blockY(x, y));
    }

    private int height(int x, int y) {
        return survey.height(blockX(x, y), blockY(x, y));
    }

    private void shores() {
        int far = 99;
        for (int i = 0; i < shore.length; i++) {
            shore[i] = land(i % SIDE, i / SIDE) == Survey.Land.WATER ? far : 0;
        }
        for (int round = 0; round < 12; round++) {
            for (int y = 0; y < SIDE; y++) {
                for (int x = 0; x < SIDE; x++) {
                    int place = y * SIDE + x;
                    int near = shore[place];
                    near = x > 0 ? Math.min(near, shore[place - 1] + 1) : near;
                    near = x < SIDE - 1 ? Math.min(near, shore[place + 1] + 1) : near;
                    near = y > 0 ? Math.min(near, shore[place - SIDE] + 1) : near;
                    near = y < SIDE - 1 ? Math.min(near, shore[place + SIDE] + 1) : near;
                    shore[place] = near;
                }
            }
        }
    }

    private int ground(int x, int y) {
        Survey.Land land = land(x, y);
        int wash = wash(land);
        if (land == Survey.Land.WATER) {
            return water(shore[y * SIDE + x], x, y, wash);
        }
        double grain = Harbour.noise(x, y, 4, 523) * 0.16 - 0.08;
        int colour = ChartArt.shade(
                ChartArt.mix(PAPER, wash, land == Survey.Land.ROOF ? 0.85 : land == Survey.Land.WALL ? 0.6 : 0.72),
                1 + grain);
        boolean outline = false;
        int step = 0;
        for (int side = 0; side < 4; side++) {
            int nx = x + (side == 0 ? 1 : side == 1 ? -1 : 0);
            int ny = y + (side == 2 ? 1 : side == 3 ? -1 : 0);
            Survey.Land next = land(nx, ny);
            outline |= next == Survey.Land.WATER
                    || next == Survey.Land.LAVA && land != Survey.Land.LAVA
                    || (land == Survey.Land.ROOF || land == Survey.Land.WALL) && next != land;
            // Only the upper side of a step gets the line.
            step = Math.max(step, height(x, y) - height(nx, ny));
        }
        if (outline) {
            return INK;
        }
        if (land == Survey.Land.WALL) {
            return Math.floorMod(x + y, 4) == 0 ? ChartArt.mix(colour, INK, 0.55) : colour;
        }
        if (land == Survey.Land.ROOF) {
            return Math.floorMod(x - y, 4) == 0 ? ChartArt.mix(colour, INK, 0.35) : colour;
        }
        if (land == Survey.Land.DECK && y % 3 == 0) {
            colour = ChartArt.mix(colour, SEPIA, 0.4);
        }
        if (land == Survey.Land.LAVA && Math.floorMod(x + 2 * (y / 2), 7) < 2 && y % 4 == 0) {
            colour = 0xFFD86A;
        }
        return step >= 2 ? ChartArt.mix(colour, INK, 0.6) : step == 1 ? ChartArt.mix(colour, SEPIA, 0.42) : colour;
    }

    /** Close to the land the sea has its colour; farther out only lines are left that repeat the coast. */
    private static int water(int away, int x, int y, int wash) {
        double colour = Math.clamp(0.85 - away * 0.055, 0.2, 0.85);
        int sea = ChartArt.mix(PAPER, wash, colour);
        boolean gap = Harbour.noise(x, y, 6, 524) > 0.62;
        return away == 4 && !gap || away == 8 && !gap ? ChartArt.mix(sea, 0x3E6E6C, away == 4 ? 0.55 : 0.35) : sea;
    }

    private void trees() {
        boolean[] taken = new boolean[Survey.SIDE * Survey.SIDE];
        for (int row = 1; row < Survey.SIDE - 1; row++) {
            for (int column = 1; column < Survey.SIDE - 1; column++) {
                Survey.Tree tree = survey.tree(column, row);
                if (tree == null || taken[row * Survey.SIDE + column] || crown(column, row) < 5) {
                    continue;
                }
                for (int dz = -3; dz <= 3; dz++) {
                    for (int dx = -3; dx <= 3; dx++) {
                        int place = Math.clamp(row + dz, 0, Survey.SIDE - 1) * Survey.SIDE
                                + Math.clamp(column + dx, 0, Survey.SIDE - 1);
                        taken[place] = true;
                    }
                }
                switch (tree) {
                    case FIR -> drawing(FIR, column * ZOOM, row * ZOOM, INK, NOTHING, 0x6E8A5E);
                    case PALM -> drawing(PALM, column * ZOOM, row * ZOOM, INK, NOTHING, 0x7E9A4A);
                    case ROUND -> drawing(ROUND, column * ZOOM, row * ZOOM, INK, NOTHING, 0x8EA24E);
                }
            }
        }
    }

    /** How many places around are under a crown too: a single leaf is no tree. */
    private int crown(int column, int row) {
        int leaves = 0;
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                leaves += survey.tree(column + dx, row + dz) != null ? 1 : 0;
            }
        }
        return leaves;
    }

    private void trail(Trail.Start start) {
        List<double[]> way = Trail.way(survey, spot, start);
        double since = 0;
        for (int i = 1; i < way.size(); i++) {
            double[] at = way.get(i);
            double[] before = way.get(i - 1);
            since += Math.hypot(at[0] - before[0], at[1] - before[1]) * ZOOM;
            int x = (int) (at[0] * ZOOM);
            int y = (int) (at[1] * ZOOM);
            boolean free = Math.hypot(x - crossX(), y - crossY()) > 8
                    && Math.hypot(x - column(start.x()), y - row(start.z())) > 7;
            if (since >= 5.5 && free) {
                since = 0;
                for (int dot = 0; dot < 9; dot++) {
                    dot(
                            x + dot % 3 - 1,
                            y + dot / 3 - 1,
                            dot == 0 || dot == 2 || dot == 6 || dot == 8 ? RED : 0x8A1A14);
                }
            }
        }
    }

    private static String[] sign(Trail.Sign sign) {
        return switch (sign) {
            case PRZYSTAN -> ANCHOR;
            case RYBAK -> FISH;
            case WEDKARZ -> HOOK;
            case SZKUTNIK -> BOAT;
            case KRONIKARZ -> BOOK;
            case MIEJSCE -> STAR;
            case BRZEG -> new String[0];
        };
    }

    /**
     * A little drawing with its middle at a place.
     *
     * @param edge the colour around it, or {@link #NOTHING}
     * @param light the colour of what is marked with "o"
     */
    private void drawing(String[] rows, int middleX, int middleY, int colour, int edge, int light) {
        for (int pass = edge == NOTHING ? 1 : 0; pass < 2; pass++) {
            for (int y = 0; y < rows.length; y++) {
                for (int x = 0; x < rows[y].length(); x++) {
                    char kind = rows[y].charAt(x);
                    int px = middleX - rows[y].length() / 2 + x;
                    int py = middleY - rows.length / 2 + y;
                    if (kind == '.') {
                        continue;
                    }
                    if (pass == 1) {
                        dot(px, py, kind == 'o' ? light : colour);
                        continue;
                    }
                    for (int side = 0; side < 9; side++) {
                        dot(px + side % 3 - 1, py + side / 3 - 1, edge);
                    }
                }
            }
        }
    }

    private void dot(int x, int y, int rgb) {
        if (x >= 0 && y >= 0 && x < SIDE && y < SIDE) {
            picture[y * SIDE + x] = rgb;
        }
    }

    /** Eight points and an N. */
    private void rose(int middleX, int middleY) {
        for (int dy = -9; dy <= 9; dy++) {
            for (int dx = -9; dx <= 9; dx++) {
                int ax = Math.abs(dx);
                int ay = Math.abs(dy);
                double away = Math.hypot(dx, dy);
                boolean point = ax * 4 + ay <= 9 || ay * 4 + ax <= 9;
                if (point) {
                    boolean light = ax > ay ? dy < 0 : dx < 0;
                    dot(middleX + dx, middleY + dy, dy < 0 && ay > ax ? RED : light ? SEPIA : INK);
                } else if (away > 5.4 && away < 6.5) {
                    dot(middleX + dx, middleY + dy, SEPIA);
                }
            }
        }
    }

    /** The name of the island on a ribbon, in the letters of the sea map but twice as big. */
    private void title(int top) {
        String name = spot.island().name();
        int width = MapLetters.width(name) * 2;
        int left = (SIDE - width) / 2;
        for (int y = 0; y < 16; y++) {
            for (int x = -12; x < width + 12; x++) {
                boolean tail = x < -5 || x >= width + 5;
                int end = Math.min(x + 12, width + 11 - x);
                // The ends of the ribbon hang lower and are cut like a tail of a swallow.
                int py = top + y + (tail ? 2 : 0);
                if (tail && end < 3 - Math.abs(y - 8) / 2) {
                    continue;
                }
                boolean edge = y == 0 || y == 15 || x == -6 || x == width + 5 || tail && end <= 3 - Math.abs(y - 8) / 2;
                dot(left + x, py, edge ? INK : tail ? 0xC9A468 : 0xF3E0B4);
            }
        }
        MapLetters.write(
                (x, y, rgb) -> {
                    if (rgb == INK) {
                        for (int part = 0; part < 4; part++) {
                            dot(left + x * 2 + part % 2, top + 3 + y * 2 + part / 2, INK);
                        }
                    }
                },
                name,
                0,
                0,
                INK,
                PAPER);
    }

    /** Folds, stains and the torn, burnt edge. */
    private void paper() {
        for (int y = 0; y < SIDE; y++) {
            for (int x = 0; x < SIDE; x++) {
                int place = y * SIDE + x;
                int rim = Math.min(Math.min(x, y), Math.min(SIDE - 1 - x, SIDE - 1 - y));
                double torn = Harbour.noise(x + spot.x(), y + spot.z(), 7, 525) * 4 + Harbour.chance(x, y, 526) * 0.8;
                if (rim < torn - 0.6) {
                    picture[place] = NOTHING;
                    continue;
                }
                int colour = picture[place];
                double burnt = Math.clamp(1 - (rim - torn) / 6, 0, 1);
                colour = ChartArt.mix(colour, BURNT, burnt * burnt * 0.9);
                double stain = Harbour.noise(x + spot.z(), y + spot.x(), 38, 527);
                colour = stain > 0.62 ? ChartArt.mix(colour, SEPIA, Math.min(0.2, (stain - 0.62) * 1.4)) : colour;
                boolean fold = x == 43 || x == 85 || y == 64;
                boolean light = x == 44 || x == 86 || y == 65;
                colour = fold
                        ? ChartArt.mix(colour, SEPIA, 0.22)
                        : light ? ChartArt.mix(colour, 0xFFF6DC, 0.25) : colour;
                picture[place] = colour;
            }
        }
    }
}
