package pl.mchosting.server.hub;

/** Pieces that the entrances of the games share. An entrance opens at d = 0, three blocks to each side. */
final class GateParts {

    /** Half the width of every tunnel, without its middle column. */
    static final int HALF = 3;

    /** Blocks from the portal to the first arch of the {@link #whirl} behind it. */
    static final int DEPTH = 4;

    private GateParts() {}

    /** Whether a place is inside a round arch whose curve starts at height {@code spring}. */
    static boolean arch(int u, int h, int half, int spring) {
        int side = Math.abs(u);
        return side <= half && h <= spring + Math.sqrt(half * half + 1 - side * side) - .2;
    }

    /** Whether a place is on the ring of blocks around the opening. */
    static boolean ring(int u, int h, int spring) {
        return !arch(u, h, HALF, spring) && arch(u, h - 1, HALF + 1, spring);
    }

    /** Digs the tunnel from {@code d0} to {@code d1}. */
    static void dig(Frame l, int d0, int d1, int spring) {
        for (int u = -HALF; u <= HALF; u++) {
            for (int h = 1; arch(u, h, HALF, spring); h++) {
                l.box(u, h, d0, u, h, d1, BlockMap.AIR);
            }
        }
    }

    /**
     * The end of a tunnel, seen through the portal: arches inside arches, each one deeper and brighter than the one
     * around it. Its light comes from nothing one can see, so that only the veil draws the eye.
     */
    static void whirl(Frame l, int d0, int spring, String... rings) {
        for (int u = -HALF; u <= HALF; u++) {
            int top = 1;
            while (arch(u, top + 1, HALF, spring)) {
                top++;
            }
            for (int h = 1; h <= top; h++) {
                int ring = Math.min(HALF - Math.abs(u), top - h);
                if (h == 1) {
                    ring = Math.min(ring, 2);
                }
                int depth = Math.min(ring, 2);
                l.box(u, h, d0, u, h, d0 + depth, BlockMap.AIR);
                l.set(u, h, d0 + depth, rings[Math.min(ring, rings.length - 1)]);
            }
        }
        l.set(0, 2, d0 - 1, "light[level=15]");
    }

    /** A wooden board, {@code half} blocks to each side of the middle and three high, on lanterns. */
    static void board(Frame l, int h, int d, int half, String middle) {
        for (int u = -half; u <= half; u++) {
            for (int k = 0; k <= 2; k++) {
                String block = Math.abs(u) == half
                        ? Paint.log("stripped_dark_oak_log", "y")
                        : k == 1 ? middle : Paint.log("stripped_dark_oak_log", l.axisU());
                l.set(u, h + k, d, block);
            }
        }
        for (int side : new int[] {-half, half}) {
            l.set(side, h + 3, d, "gold_block");
            l.set(side, h - 1, d, Paint.HANGING_LANTERN);
        }
    }

    /** The height at which a text of this size sits in the middle of a {@link #board}. */
    static double onBoard(int h, double scale) {
        return h + 1.5 - .125 * scale;
    }
}
