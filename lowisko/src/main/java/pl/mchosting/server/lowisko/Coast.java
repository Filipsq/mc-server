package pl.mchosting.server.lowisko;

import java.util.ArrayDeque;
import java.util.BitSet;
import java.util.Deque;

/**
 * How far a place is from the shore of the islands. The shore is everything one can walk to from a pier without getting wet: the
 * land, bridges and platforms; rocks and wrecks out in the water are none. The first question takes a second, because the whole
 * sea is looked at then: ask it beside the main thread, see {@link #prepare}.
 */
final class Coast {

    /** So many blocks off the shore the good fish live: between three and four of the longest casts. */
    static final int SMALL = 45;

    private static final int[][] STEPS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private static final int WIDE = Sea.EAST - Sea.WEST;
    private static final int LONG = Sea.SOUTH - Sea.NORTH;

    /** The shore, and everything nearer to it than {@link #SMALL}. */
    private static final BitSet LAND = new BitSet(WIDE * LONG);

    private static final BitSet NEAR = new BitSet(WIDE * LONG);

    static {
        Sea sea = new Sea();
        Sea.docks().forEach(dock -> grow(sea, (int) Math.floor(dock.x()), (int) Math.floor(dock.z())));
        // Also far inside: there is a lake under the volcano.
        NEAR.or(LAND);
        for (int cell = LAND.nextSetBit(0); cell >= 0; cell = LAND.nextSetBit(cell + 1)) {
            if (beach(cell)) {
                around(cell);
            }
        }
    }

    private Coast() {}

    /** Looks at all the land now, so that nobody waits for it. */
    static void prepare() {
        near(0, 0);
    }

    /** Whether a place is the shore itself. */
    static boolean shore(double x, double z) {
        return LAND.get(cell((int) Math.floor(x), (int) Math.floor(z)));
    }

    /** Whether a place is so near to a shore that only small fish live there. */
    static boolean near(double x, double z) {
        return NEAR.get(cell((int) Math.floor(x), (int) Math.floor(z)));
    }

    /** How many blocks farther out the good fish are, 0 where they are already. */
    static int farther(double x, double z) {
        if (!near(x, z)) {
            return 0;
        }
        int fromX = (int) Math.floor(x);
        int fromZ = (int) Math.floor(z);
        double least = SMALL;
        for (int dx = -SMALL; dx <= SMALL; dx++) {
            for (int dz = -SMALL; dz <= SMALL; dz++) {
                double away = Math.hypot(dx, dz);
                if (away < least && LAND.get(cell(fromX + dx, fromZ + dz))) {
                    least = away;
                }
            }
        }
        return Math.max(1, (int) Math.ceil(SMALL - least));
    }

    /** "23 kratki". */
    static String blocks(int many) {
        return many + " " + Words.form(many, "kratkę", "kratki", "kratek");
    }

    /** One column of the map, or one behind the last of them for everything outside. */
    private static int cell(int x, int z) {
        return Sea.inside(x, z) ? (x - Sea.WEST) * LONG + z - Sea.NORTH : WIDE * LONG;
    }

    /** Whether somebody can stand there and is not in the water. */
    private static boolean dry(Sea sea, int x, int z) {
        return Sea.inside(x, z)
                && (Sea.floor(x, z) >= Sea.LEVEL
                        || built(sea.drawn(x, Sea.LEVEL, z))
                        || built(sea.drawn(x, Sea.LEVEL + 1, z)));
    }

    private static boolean built(String block) {
        return block != null && !block.equals("air") && !block.contains("water") && !block.contains("seagrass");
    }

    /** Everything one can walk to from a pier. */
    private static void grow(Sea sea, int fromX, int fromZ) {
        Deque<Integer> next = new ArrayDeque<>();
        LAND.set(cell(fromX, fromZ));
        next.add(cell(fromX, fromZ));
        while (!next.isEmpty()) {
            int at = next.remove();
            int x = Sea.WEST + at / LONG;
            int z = Sea.NORTH + at % LONG;
            for (int[] step : STEPS) {
                int cell = cell(x + step[0], z + step[1]);
                if (!LAND.get(cell) && dry(sea, x + step[0], z + step[1])) {
                    LAND.set(cell);
                    next.add(cell);
                }
            }
        }
    }

    /** Whether there is water beside it: only from there the way to the good fish is measured. */
    private static boolean beach(int cell) {
        return cell < LONG
                || !LAND.get(cell - 1)
                || !LAND.get(cell + 1)
                || !LAND.get(cell - LONG)
                || !LAND.get(cell + LONG);
    }

    private static void around(int cell) {
        int x = cell / LONG;
        int z = cell % LONG;
        for (int dx = -SMALL; dx <= SMALL; dx++) {
            if (x + dx >= 0 && x + dx < WIDE) {
                int half = (int) Math.sqrt(SMALL * SMALL - dx * dx);
                NEAR.set((x + dx) * LONG + Math.max(0, z - half), (x + dx) * LONG + Math.min(LONG, z + half + 1));
            }
        }
    }
}
