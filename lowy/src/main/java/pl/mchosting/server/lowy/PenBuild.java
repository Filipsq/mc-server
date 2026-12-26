package pl.mchosting.server.lowy;

import java.util.HashMap;
import java.util.Map;

/**
 * Every block of one base, worked out without a server: the floor, the fence, the second floor and
 * the building of its level ({@link PenLandmark}).
 *
 * <p>Cells are counted from the north-west corner of the base: x to the east, z towards the plaza
 * (the pen is 0 to 14 with the gate in row 14, the yard 15 to 19), y up from the floor. Nothing can
 * be put outside of it, so no building ever reaches into a neighbour's base.
 */
final class PenBuild {

    static final int WIDTH = Plot.WIDTH;
    static final int LAST_X = WIDTH - 1;
    static final int MIDDLE = WIDTH / 2;
    /** Row of the fence with the gate. */
    static final int GATE = Plot.PEN_DEPTH - 1;
    /** Rows of the whole base, pen and yard. */
    static final int DEPTH = Plot.PEN_DEPTH + Plot.YARD_DEPTH;
    /** The highest block of any building. */
    static final int TOP = 20;

    record Cell(int x, int y, int z) {}

    private final Map<Cell, String> blocks = new HashMap<>();
    private final PenStyle style;
    private final boolean upper;

    private PenBuild(PenStyle style, boolean upper) {
        this.style = style;
        this.upper = upper;
    }

    /**
     * The blocks of a base as names with their state, like {@code "oak_log[axis=x]"}. Cells that are
     * not here are air.
     */
    static Map<Cell, String> of(PenStyle style) {
        boolean upper = style.upperFloor();
        PenBuild build = new PenBuild(style, upper);
        build.yard();
        build.ground();
        if (upper) {
            build.upperFloor();
        }
        PenLandmark.raise(build, style);
        return Map.copyOf(build.blocks);
    }

    // ---- the base every level has ----

    private void yard() {
        for (int x = 0; x < WIDTH; x++) {
            boolean side = x == 0 || x == LAST_X;
            for (int z = GATE + 1; z < DEPTH; z++) {
                boolean rim = side || z == GATE + 1 || z == DEPTH - 1;
                String deck = style == PenStyle.LAKA ? "spruce_planks" : name(style.floor);
                if (rim && style != PenStyle.LAKA) {
                    deck = name(x % 3 == 1 ? style.accent : style.pillar);
                }
                boolean spot = x == 1 && z == GATE + 1 + Plot.YARD_DEPTH / 2;
                set(x, 0, z, spot ? "gold_block" : deck);
                if (side) {
                    set(x, 1, z, style == PenStyle.LAKA ? "spruce_fence" : name(style.fence));
                }
            }
        }
    }

    private void ground() {
        int postHeight = upper ? Plot.UPPER_FLOOR - 1 : 2;
        for (int x = 0; x < WIDTH; x++) {
            for (int z = 0; z <= GATE; z++) {
                set(x, 0, z, name(style.tile(x, z)));
                if (!edge(x, z)) {
                    continue;
                }
                boolean gatePost = z == GATE && Math.abs(x - MIDDLE) == 1;
                boolean post = gatePost || (x % 7 == 0 && z % 7 == 0);
                if (z == GATE && x == MIDDLE) {
                    continue;
                }
                if (post) {
                    post(x, z, gatePost ? Math.max(postHeight, 3) : postHeight);
                } else {
                    set(x, 1, z, name(style.fence));
                }
            }
        }
        // A beam over the gate.
        for (int x = MIDDLE - 1; x <= MIDDLE + 1; x++) {
            set(x, 4, GATE, name(style.accent));
        }
    }

    private void post(int x, int z, int height) {
        for (int y = 1; y <= height; y++) {
            set(x, y, z, name(y == height && style != PenStyle.LAKA ? style.accent : style.pillar));
        }
    }

    /** The second floor over the whole pen, with a railing and stairs along the right wall. */
    private void upperFloor() {
        int floor = Plot.UPPER_FLOOR;
        int stairs = LAST_X - 1;
        int stairsTop = Plot.PEN_DEPTH / 2;
        for (int x = 0; x < WIDTH; x++) {
            for (int z = 0; z <= GATE; z++) {
                boolean run = z > stairsTop && z < GATE;
                if (x != stairs || !run) {
                    set(x, floor, z, name(style.tile(x, z)));
                }
                if (edge(x, z) || (Math.abs(x - stairs) == 1 && run)) {
                    set(x, floor + 1, z, name(style.fence));
                }
            }
        }
        // Steps from the gate side up to the back, filled underneath.
        for (int step = 0; step < floor; step++) {
            for (int y = 1; y <= step; y++) {
                set(stairs, y, GATE - 1 - step, name(style.pillar));
            }
            set(stairs, step + 1, GATE - 1 - step, "spruce_stairs[facing=north]");
        }
    }

    // ---- what the buildings are drawn with ----

    /** Puts a block; outside of the base nothing happens. Null takes the block away. */
    void set(int x, int y, int z, String block) {
        if (x < 0 || x >= WIDTH || z < 0 || z >= DEPTH || y < 0 || y > TOP) {
            return;
        }
        Cell cell = new Cell(x, y, z);
        if (block == null) {
            blocks.remove(cell);
        } else {
            blocks.put(cell, block.endsWith("_leaves") ? block + "[persistent=true]" : block);
        }
    }

    String at(int x, int y, int z) {
        return blocks.get(new Cell(x, y, z));
    }

    /** The same block on the left and, turned around, on the right. */
    void pair(int x, int y, int z, String block) {
        set(x, y, z, block);
        set(LAST_X - x, y, z, turned(block));
    }

    void column(int x, int z, int from, int to, String block) {
        for (int y = from; y <= to; y++) {
            set(x, y, z, block);
        }
    }

    void columns(int x, int z, int from, int to, String block) {
        for (int y = from; y <= to; y++) {
            pair(x, y, z, block);
        }
    }

    /**
     * A picture as seen from the plaza, in row z: the last line stands on height {@code bottom}. A
     * dot leaves what is there, a minus takes it away.
     */
    void front(int z, int bottom, Map<Character, String> key, String... lines) {
        for (int i = 0; i < lines.length; i++) {
            for (int x = 0; x < lines[i].length(); x++) {
                draw(x, bottom + lines.length - 1 - i, z, key, lines[i].charAt(x), false);
            }
        }
    }

    /** A picture of the west wall, its first letter at the back; the east wall gets the same. */
    void sides(int x, int bottom, Map<Character, String> key, String... lines) {
        for (int i = 0; i < lines.length; i++) {
            int y = bottom + lines.length - 1 - i;
            for (int z = 0; z < lines[i].length(); z++) {
                draw(x, y, z, key, lines[i].charAt(z), false);
                draw(LAST_X - x, y, z, key, lines[i].charAt(z), true);
            }
        }
    }

    /** A picture from above, at height y: the first line lies in row {@code back}. */
    void layer(int y, int back, Map<Character, String> key, String... lines) {
        for (int i = 0; i < lines.length; i++) {
            for (int x = 0; x < lines[i].length(); x++) {
                draw(x, y, back + i, key, lines[i].charAt(x), false);
            }
        }
    }

    private void draw(int x, int y, int z, Map<Character, String> key, char letter, boolean turned) {
        if (letter == '.') {
            return;
        }
        String block = letter == '-' ? null : key.get(letter);
        if (block == null && letter != '-') {
            throw new IllegalArgumentException("No block for " + letter);
        }
        set(x, y, z, turned && block != null ? turned(block) : block);
    }

    /** A round shape: every cell whose middle is inside gets the block, if {@code rough} lets it. */
    void ball(double x, double y, double z, double rx, double ry, double rz, double rough, String block) {
        for (int cx = 0; cx < WIDTH; cx++) {
            for (int cz = 0; cz < DEPTH; cz++) {
                for (int cy = 1; cy <= TOP; cy++) {
                    double far =
                            square((cx + 0.5 - x) / rx) + square((cy + 0.5 - y) / ry) + square((cz + 0.5 - z) / rz);
                    if (far <= 1 - rough * noise(cx, cy, cz)) {
                        set(cx, cy, cz, block);
                    }
                }
            }
        }
    }

    /** Always the same number from 0 to 1 for a cell, so a crown looks grown, not cut. */
    static double noise(int x, int y, int z) {
        long mixed = (x * 73856093L ^ y * 19349663L ^ z * 83492791L) * 0x9E3779B97F4A7C15L;
        return (mixed >>> 40) / (double) (1 << 24);
    }

    /** The gate of the level's own building takes the place of the plain posts and beam. */
    void ownGate() {
        for (int x = MIDDLE - 1; x <= MIDDLE + 1; x++) {
            for (int y = 1; y <= 4; y++) {
                set(x, y, GATE, null);
            }
            if (x != MIDDLE) {
                set(x, 1, GATE, name(style.fence));
            }
        }
    }

    static String turned(String block) {
        if (block.contains("=east")) {
            return block.replace("=east", "=west");
        }
        return block.replace("=west", "=east");
    }

    private static double square(double value) {
        return value * value;
    }

    private static boolean edge(int x, int z) {
        return x == 0 || x == LAST_X || z == 0 || z == GATE;
    }

    static String name(org.bukkit.Material material) {
        return material.name().toLowerCase(java.util.Locale.ROOT);
    }
}
