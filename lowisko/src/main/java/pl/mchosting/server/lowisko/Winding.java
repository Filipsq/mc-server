package pl.mchosting.server.lowisko;

/**
 * A winding staircase in the back corner of a room, where both x and z are greatest: slabs around a post, three by three blocks, so
 * that one walks up to the next floor without a jump.
 */
final class Winding {

    /** The places around the post, one after the other as they are climbed; the second to the fourth lie towards the front. */
    private static final int[][] RING = {{-1, 0}, {-1, -1}, {0, -1}, {1, -1}, {1, 0}, {1, 1}, {0, 1}, {-1, 1}};

    /** Over so many steps before the last one the floor above is open, or one would hit it with the head. */
    private static final int OPEN = 7;

    private static final String KIND = "dark_oak";

    private Winding() {}

    /**
     * @param x where the post stands, like {@code z}; the walls are two blocks away, towards greater x and greater z
     * @param low the first free block above the floor where it begins, {@code high} above the one where it ends
     */
    static void build(Draft draft, int x, int z, int low, int high) {
        int steps = 2 * (high - low);
        int first = first(steps);
        draft.box(x, low, z, x, high - 1, z, Draft.log("stripped_" + KIND + "_log", 'y'));
        draft.set(x, high, z, KIND + "_fence");
        draft.set(x, high + 1, z, Draft.lantern(false));
        for (int step = 0; step < steps - 1; step++) {
            int[] at = place(first + step);
            if (step >= steps - OPEN) {
                draft.set(x + at[0], high - 1, z + at[1], "air");
                rail(draft, x, z, at, high);
            }
            draft.set(x + at[0], low + step / 2, z + at[1], Draft.slab(KIND, step % 2 == 1));
        }
    }

    private static int[] place(int number) {
        return RING[number % RING.length];
    }

    /** Whether a place borders on the room and not only on the walls. */
    private static boolean open(int number) {
        int[] at = place(number);
        return at[0] < 0 || at[1] < 0;
    }

    /** The place of the first step: from there and from the last two one has to get into the room. */
    private static int first(int steps) {
        int first = 0;
        while (!open(first) || !open(first + steps - 1) || !open(first + steps)) {
            first++;
        }
        return first;
    }

    /** Nobody shall fall down the hole who only looks at the room. */
    private static void rail(Draft draft, int x, int z, int[] at, int high) {
        if (at[0] < 0) {
            draft.set(x - 2, high, z + at[1], KIND + "_fence");
        }
        if (at[1] < 0) {
            draft.set(x + at[0], high, z - 2, KIND + "_fence");
        }
        if (at[0] < 0 && at[1] < 0) {
            draft.set(x - 2, high, z - 2, KIND + "_fence");
        }
    }
}
