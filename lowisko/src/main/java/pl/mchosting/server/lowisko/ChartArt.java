package pl.mchosting.server.lowisko;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;

/**
 * The picture of the whole sea as it lies under the clouds of the map: how deep it is, coasts, piers and the borders of
 * the waters. It is painted from the real ground and the real blocks, so it always fits the world. That takes a moment:
 * do it once and not on the main thread.
 */
final class ChartArt {

    /** Pixels of one side of the map, and the blocks one pixel stands for. */
    static final int SIDE = 128;

    static final double BLOCKS = (double) Sea.CELL * Sea.CELLS / SIDE;

    /** Samples on each axis of a pixel, including pixels spanning a fractional number of blocks. */
    private static final int SAMPLES = 5;

    /** What a place looks like from above. */
    private enum Kind {
        SAND(0xF0DC98),
        GRASS(0x7FB238),
        LEAVES(0x2E8B2E),
        SNOW(0xFFFFFF),
        ICE(0xB4C8FF),
        ROCK(0x8A8A8A),
        DARK(0x4C4650),
        LAVA(0xFF7A26),
        WOOD(0x9C7440),
        RUIN(0x6FC8B4),
        CORAL(0xF27FA5),
        ROOF(0xC0493A);

        private final int colour;

        Kind(int colour) {
            this.colour = colour;
        }
    }

    /** Depths in blocks at which the colour of the water changes. */
    private static final double[] DEPTHS = {4, 9, 14, 20, 27, 40};

    /** The colours of every water from the shallows to the deepest place. */
    private static final int[] BLUE = {0xA8F5E6, 0x5CDBD5, 0x58B8E8, 0x4A8AF0, 0x3F6EDC, 0x334CB2, 0x1B285E};

    private static final int[] CORAL = {0xD2FFE6, 0x7FF0DC, 0x4FD0C8, 0x40AFC4, 0x4A8AD8, 0x334CB2, 0x1B285E};
    private static final int[] ICE = {0xF4FBFF, 0xDCDCE4, 0xA0A8FF, 0x88ACE8, 0x6699D8, 0x5884BA, 0x2A3566};
    private static final int[] HOT = {0xFFC98A, 0xF09050, 0xC8685A, 0x9C4C62, 0x7A3C60, 0x5A2C50, 0x2A1838};
    private static final int[] STORM = {0xA8D8C4, 0x6CA89C, 0x4C8488, 0x3C6A78, 0x2E5266, 0x223C50, 0x121E2E};

    /** The line where harder waters begin. */
    private static final Map<Water, Integer> BORDERS = new EnumMap<>(
            Map.of(Water.CALM, 0xFFFFFF, Water.ICE, 0xFFFFFF, Water.HOT, 0xFFB03A, Water.STORM, 0xE58CFF));

    /** The finished picture, row by row, as red, green and blue. */
    private final int[] picture = new int[SIDE * SIDE];

    private final double[] height = new double[SIDE * SIDE];
    private final double[] depth = new double[SIDE * SIDE];
    private final Kind[] kind = new Kind[SIDE * SIDE];

    /** The row under the last land of every island, for its name. */
    private final int[] under = new int[Island.values().length];

    ChartArt(Sea sea) {
        look(sea);
        soften();
        for (int y = 0; y < SIDE; y++) {
            for (int x = 0; x < SIDE; x++) {
                picture[y * SIDE + x] = kind[y * SIDE + x] == null ? water(x, y) : land(x, y);
            }
        }
        borders();
        // Below the fog, so it shows only where somebody has been. It never covers a mark or a name.
        for (Archipelago.Stop stop : Archipelago.STOPS) {
            ChartMarks.pennant((x, y, rgb) -> picture[y * SIDE + x] = rgb, pixelX(stop.x()), pixelY(stop.z()));
        }
        for (Island island : Island.values()) {
            under[island.ordinal()] = under(island);
        }
    }

    int[] picture() {
        return picture.clone();
    }

    int under(Island island, int gap) {
        return under[island.ordinal()] + gap;
    }

    static int pixelX(double x) {
        return (int) Math.floor((x - Sea.WEST) / BLOCKS);
    }

    static int pixelY(double z) {
        return (int) Math.floor((z - Sea.NORTH) / BLOCKS);
    }

    private static double worldX(int pixel) {
        return Sea.WEST + (pixel + 0.5) * BLOCKS;
    }

    private static double worldZ(int pixel) {
        return Sea.NORTH + (pixel + 0.5) * BLOCKS;
    }

    /** Looks down on the sea: the ground, and what was built on it or over the water. */
    private void look(Sea sea) {
        int wide = Sea.CELL * Sea.CELLS;
        short[] top = new short[wide * wide];
        Kind[] roof = new Kind[wide * wide];
        sea.each((spot, block) -> {
            if (spot.y() > Sea.LEVEL && Sea.inside(spot.x(), spot.z())) {
                int place = (spot.z() - Sea.NORTH) * wide + spot.x() - Sea.WEST;
                Kind seen = kind(block);
                if (seen != null && spot.y() > top[place]) {
                    top[place] = (short) spot.y();
                    roof[place] = seen;
                }
            }
        });
        int looks = SAMPLES * SAMPLES;
        for (int y = 0; y < SIDE; y++) {
            for (int x = 0; x < SIDE; x++) {
                int[] kinds = new int[Kind.values().length];
                int dry = 0;
                double high = 0;
                double deep = 0;
                for (int look = 0; look < looks; look++) {
                    int wx = Sea.WEST + (int) ((x + (look % SAMPLES + 0.5) / SAMPLES) * BLOCKS);
                    int wz = Sea.NORTH + (int) ((y + (look / SAMPLES + 0.5) / SAMPLES) * BLOCKS);
                    int place = (wz - Sea.NORTH) * wide + wx - Sea.WEST;
                    Sea.Ground ground = Sea.ground(wx, wz);
                    Kind seen = roof[place];
                    int level = Math.max(ground.top(), top[place]);
                    // The halls inside of a mountain are drawn too, but from above one sees its peak.
                    if ((seen == null || ground.top() > top[place]) && ground.top() >= Sea.LEVEL) {
                        seen = kind(ground.at(wx, ground.top(), wz));
                    }
                    if (seen != null) {
                        kinds[seen.ordinal()]++;
                        dry++;
                        high += level - Sea.LEVEL;
                    }
                    deep += Math.max(0, Sea.LEVEL - ground.top());
                }
                int place = y * SIDE + x;
                depth[place] = deep / looks;
                // A pier is thinner than a pixel and still has to be seen.
                if (dry * 5 >= looks * 2 || kinds[Kind.WOOD.ordinal()] * 4 >= looks) {
                    int most = 0;
                    for (int i = 1; i < kinds.length; i++) {
                        most = kinds[i] > kinds[most] ? i : most;
                    }
                    kind[place] = Kind.values()[most];
                    height[place] = high / dry;
                }
            }
        }
    }

    /** What a block looks like from far above, null for what is too small to be seen. */
    private static Kind kind(String block) {
        String name = block.contains("[") ? block.substring(0, block.indexOf('[')) : block;
        if (has(
                name,
                "air",
                "water",
                "lantern",
                "torch",
                "chain",
                "rail",
                "seagrass",
                "kelp",
                "fence",
                "ladder",
                "flower")) {
            return null;
        }
        if (has(name, "lava", "magma", "fire", "shroomlight", "orange_con", "orange_stained")) {
            return Kind.LAVA;
        }
        if (has(name, "coral", "pink", "magenta")) {
            return Kind.CORAL;
        }
        if (has(name, "snow", "white_wool", "white_con", "calcite", "quartz")) {
            return Kind.SNOW;
        }
        if (has(name, "ice")) {
            return Kind.ICE;
        }
        if (has(name, "leaves", "azalea", "bamboo", "vine")) {
            return Kind.LEAVES;
        }
        if (has(name, "grass", "moss", "podzol", "fern")) {
            return Kind.GRASS;
        }
        if (has(name, "basalt", "blackstone", "deepslate", "obsidian", "tuff", "black_", "netherrack", "coal")) {
            return Kind.DARK;
        }
        if (has(name, "prismarine", "copper", "sculk")) {
            return Kind.RUIN;
        }
        if (has(name, "brick", "terracotta", "red_", "acacia", "mangrove", "crimson")) {
            return Kind.ROOF;
        }
        if (has(name, "sand", "gravel", "path", "end_stone", "hay")) {
            return Kind.SAND;
        }
        if (has(
                name,
                "plank",
                "log",
                "wood",
                "slab",
                "stairs",
                "barrel",
                "spruce",
                "oak",
                "birch",
                "jungle",
                "trapdoor")) {
            return Kind.WOOD;
        }
        return Kind.ROCK;
    }

    private static boolean has(String name, String... parts) {
        return Arrays.stream(parts).anyMatch(name::contains);
    }

    /** The sea floor is rough; on a map only its broad shapes are drawn. */
    private void soften() {
        double[] rough = depth.clone();
        for (int y = 0; y < SIDE; y++) {
            for (int x = 0; x < SIDE; x++) {
                double sum = 0;
                double parts = 0;
                for (int dy = -2; dy <= 2; dy++) {
                    for (int dx = -2; dx <= 2; dx++) {
                        if (x + dx >= 0 && x + dx < SIDE && y + dy >= 0 && y + dy < SIDE) {
                            double part = 1.0 / (1 + dx * dx + dy * dy);
                            sum += rough[(y + dy) * SIDE + x + dx] * part;
                            parts += part;
                        }
                    }
                }
                depth[y * SIDE + x] = sum / parts;
            }
        }
    }

    private int water(int x, int y) {
        Island island = Sea.zone(worldX(x), worldZ(y));
        int[] colours = switch (island.water) {
            case CALM -> island == Island.ZATOKA ? CORAL : BLUE;
            case ICE -> ICE;
            case HOT -> HOT;
            case STORM -> STORM;
        };
        double deep = depth[y * SIDE + x];
        int band = 0;
        while (band < DEPTHS.length && deep >= DEPTHS[band]) {
            band++;
        }
        if (coast(x, y, false, 1)) {
            return mix(colours[0], 0xFFFFFF, 0.55);
        }
        if (coast(x, y, false, 2)) {
            return colours[Math.min(band, 1)];
        }
        return mix(colours[band], strokes(island.water, x, y, colours[band]), 1);
    }

    /** Waves, floes and glowing spots: every water is drawn in its own way. */
    private static int strokes(Water water, int x, int y, int colour) {
        // One stroke in every field of 10 by 7 pixels, moved about in it.
        int column = Math.floorDiv(x, 10);
        int row = Math.floorDiv(y, 7);
        double chance = Harbour.chance(column, row, 401);
        int left = column * 10 + (int) (Harbour.chance(column, row, 402) * 5);
        int top = row * 7 + (int) (Harbour.chance(column, row, 403) * 4);
        int dx = x - left;
        int dy = y - top;
        return switch (water) {
            case CALM, HOT -> {
                boolean wave = dy == 1 && (dx == 0 || dx == 4)
                        || dy == 0 && dx >= 1 && dx <= 3 && dx != 2
                        || dy == 1 && dx == 2;
                boolean seen = chance < 0.62 && wave;
                int light = water == Water.CALM ? 0xFFFFFF : 0xFFB45A;
                yield seen ? mix(colour, light, water == Water.CALM ? 0.38 : 0.6) : colour;
            }
            case ICE -> {
                boolean floe = dx >= 0 && dy >= 0 && dx + dy >= 1 && dx <= 3 && dy <= 2 && dx + dy <= 4;
                yield chance < 0.8 && floe ? dy == 2 ? mix(colour, 0x5A70B4, 0.5) : 0xFFFFFF : colour;
            }
            case STORM -> {
                boolean wave = dy == 0 && dx >= 1 && dx <= 5 || dy == 1 && (dx == 0 || dx == 1 || dx == 5 || dx == 6);
                boolean flash = chance > 0.88
                        && (dx == 2 && dy <= 1 && dy >= 0
                                || dx == 1 && dy == 2
                                || dx == 2 && dy == 2
                                || dx == 1 && dy == 3);
                yield flash ? 0xFFE45A : chance < 0.75 && wave ? mix(colour, 0xBFF0E4, 0.42) : colour;
            }
        };
    }

    private int land(int x, int y) {
        int place = y * SIDE + x;
        // The light comes from the north-west, as on every old map.
        double rise = height(x + 1, y + 1) - height(x - 1, y - 1);
        double grain = Harbour.chance(x, y, 404) * 0.08 - 0.04;
        double light = Math.clamp(1 + rise * 0.045 + grain, 0.62, 1.22);
        int colour = shade(kind[place].colour, light);
        return coast(x, y, true, 1) ? shade(colour, 0.7) : colour;
    }

    private double height(int x, int y) {
        return x < 0 || y < 0 || x >= SIDE || y >= SIDE ? 0 : height[y * SIDE + x];
    }

    /** True for water that touches land within {@code reach} pixels, or for land that touches water. */
    private boolean coast(int x, int y, boolean ashore, int reach) {
        for (int dy = -reach; dy <= reach; dy++) {
            for (int dx = -reach; dx <= reach; dx++) {
                boolean near = Math.abs(dx) + Math.abs(dy) <= reach;
                boolean inside = x + dx >= 0 && x + dx < SIDE && y + dy >= 0 && y + dy < SIDE;
                if (near && inside) {
                    Kind there = kind[(y + dy) * SIDE + x + dx];
                    // A pier stands in the water and makes no coast.
                    if (ashore
                            ? there == null && kind[y * SIDE + x] != Kind.WOOD
                            : there != null && there != Kind.WOOD) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private void borders() {
        for (int y = 0; y < SIDE - 1; y++) {
            for (int x = 0; x < SIDE - 1; x++) {
                Water here = Sea.zone(worldX(x), worldZ(y)).water;
                Water east = Sea.zone(worldX(x + 1), worldZ(y)).water;
                Water south = Sea.zone(worldX(x), worldZ(y + 1)).water;
                Water harder = here.compareTo(east) >= 0 ? here : east;
                harder = harder.compareTo(south) >= 0 ? harder : south;
                if (here != east || here != south) {
                    boolean dash = Math.floorMod(x + y, 6) < 4;
                    picture[y * SIDE + x] = dash ? BORDERS.get(harder) : mix(picture[y * SIDE + x], 0x101830, 0.55);
                }
            }
        }
    }

    private int under(Island island) {
        int middleX = pixelX(island.x);
        int middleY = pixelY(island.z);
        int last = middleY;
        for (int y = middleY; y < Math.min(SIDE, middleY + 16); y++) {
            for (int x = Math.max(0, middleX - 6); x < Math.min(SIDE, middleX + 7); x++) {
                if (kind[y * SIDE + x] != null && island.away(worldX(x), worldZ(y)) <= 100) {
                    last = y;
                }
            }
        }
        return last + 1;
    }

    static int mix(int from, int to, double part) {
        int colour = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int a = from >> shift & 255;
            int b = to >> shift & 255;
            colour |= (int) Math.round(a + (b - a) * part) << shift;
        }
        return colour;
    }

    static int shade(int colour, double light) {
        return light <= 1 ? mix(0, colour, light) : mix(colour, 0xFFFFFF, light - 1);
    }
}
