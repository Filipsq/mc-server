package pl.mchosting.server.lowisko;

import java.util.List;

/**
 * Ways on foot through a {@link Lagoon}: over the streets and the market, around the fountain, the stalls, the portals, the trees and the houses. It
 * looks at the settlement as it is drawn, so a way stays right when something is moved there. Pure; all places are counted from the
 * middle of the settlement. The first way takes a moment because the whole ground is looked at, so ask beside the main thread.
 */
final class Walkway {

    /** The ground that is looked at, in blocks from the middle to every side: past the last house of the outer street. */
    private static final int REACH = 152;

    private static final int SIDE = 2 * REACH + 1;

    private Walkway() {}

    /** Looked at when the first way is asked for. */
    private static final class Ground {
        private static final Paths PATHS = look();

        private static Paths look() {
            boolean[][] free = new boolean[SIDE][SIDE];
            for (int column = 0; column < SIDE; column++) {
                for (int row = 0; row < SIDE; row++) {
                    int x = Lagoon.FIRST + column - REACH;
                    int z = row - REACH;
                    free[column][row] = !Portals.on(column - REACH, row - REACH)
                            && floor(Lagoon.at(x, Harbour.DECK, z))
                            && feet(Lagoon.at(x, Harbour.DECK + 1, z))
                            && Lagoon.at(x, Harbour.DECK + 2, z).equals("air");
                }
            }
            // What stands on the plots changes, and nobody runs through the houses of others.
            for (int number = 0; number < Plot.PLACES; number++) {
                Plot plot = new Plot(number);
                for (int x = -Plot.WIDE; x <= Plot.WIDE; x++) {
                    for (int z = Plot.FRONT; z <= plot.head(); z++) {
                        int column = plot.x(x, z) - Lagoon.FIRST + REACH;
                        int row = plot.z(x, z) + REACH;
                        if (column >= 0 && column < SIDE && row >= 0 && row < SIDE) {
                            free[column][row] = false;
                        }
                    }
                }
            }
            return new Paths(-REACH, -REACH, 1, SIDE, SIDE, (column, row) -> free[column][row]);
        }
    }

    /** Something whole to stand on. */
    static boolean floor(String block) {
        String kind = kind(block);
        return !kind.equals("air")
                && !kind.equals("water")
                && !kind.equals("ladder")
                && !kind.endsWith("_carpet")
                && !kind.endsWith("_slab")
                && !kind.endsWith("_stairs")
                && !kind.endsWith("_fence")
                && !kind.endsWith("_trapdoor")
                && !kind.endsWith("leaves");
    }

    /** An arrow has to be seen there, so nobody is led through flowers. */
    static boolean feet(String block) {
        return block.equals("air") || kind(block).endsWith("_carpet");
    }

    private static String kind(String block) {
        int state = block.indexOf('[');
        return state < 0 ? block : block.substring(0, state);
    }

    /** What a step onto the block at this place costs, or 0 where nobody can walk. */
    static int cost(double x, double z) {
        return Ground.PATHS.cost(x, z);
    }

    /** The corners of the way from one place to another as in {@link Paths#way}. */
    static List<Paths.Point> way(Paths.Point from, Paths.Point to) {
        return Ground.PATHS.way(from, to);
    }

    /** Whether nothing stands on the straight line between two places. */
    static boolean clear(Paths.Point from, Paths.Point to) {
        return Ground.PATHS.line(from, to) < Double.MAX_VALUE;
    }
}
