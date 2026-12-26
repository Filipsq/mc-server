package pl.mchosting.server.lowisko;

/**
 * The wooden streets over the water of a {@link Lagoon}: the long one between the two rows of houses, the ways that join it with the
 * market at the corners and in the middle of every side, the bridge over the canal and the ways to the houses.
 */
final class Streets {

    private static final int DECK = Harbour.DECK;

    private static final String BEAM = "stripped_spruce_log";
    private static final String POST = "spruce_fence";
    private static final String LOG = "spruce_log[axis=y]";

    /** Half of the avenues in the middle of a side, without the middle. */
    static final int AVENUE = 5;

    /** The outer street ends so far behind the way to its last house. */
    private static final int PAST = 6;

    private Streets() {}

    static void build(Site site) {
        for (int turn = 0; turn < 4; turn++) {
            Side side = new Side(site, turn);
            outer(side);
            for (int x : new int[] {-Lagoon.STREET, Lagoon.STREET}) {
                // Straight on from the street around the market.
                walk(side, x, Lagoon.ISLAND + 1, Lagoon.OUTER - Lagoon.HALF_STREET - 1, Lagoon.CORNER);
            }
            if (turn == 0) {
                bridge(side);
            } else {
                avenue(side);
            }
        }
        for (int place = 0; place < Plot.PLACES; place++) {
            door(site.plan(), new Plot(place));
        }
    }

    /** How far to the side the outer street goes: past the last house in the north and south, to the corner in the others. */
    private static int reach(int turn) {
        return turn == 0 ? 143 + PAST : turn == 2 ? 135 + PAST : Lagoon.OUTER - Lagoon.HALF_STREET - 1;
    }

    private static void outer(Side side) {
        int reach = reach(side.turn());
        int low = Lagoon.OUTER - Lagoon.HALF_STREET;
        int high = Lagoon.OUTER + Lagoon.HALF_STREET;
        for (int x = -reach; x <= reach; x++) {
            if (side.turn() == 0 && Math.abs(x) <= Marina.CANAL + 1) {
                continue;
            }
            for (int z = low; z <= high; z++) {
                side.set(x, DECK, z, z == low || z == high ? BEAM + "[axis=x]" : plank(side, x, z));
            }
            // Lamps between two houses, never before a door.
            int gap = side.turn() == 0 ? Math.abs(x) - 8 : side.turn() == 2 ? Math.abs(x) : Math.abs(x) + 15;
            boolean lamp = Math.floorMod(gap, Plot.APART) == 0;
            for (int z : new int[] {low, high}) {
                if (Math.floorMod(x, 6) == 0 || lamp) {
                    side.pile(x, z, DECK - 1, LOG);
                }
                if (lamp && Math.abs(x) > AVENUE) {
                    lamp(side, x, z);
                }
            }
            if (Math.floorMod(gap, Plot.APART) == 2 && Math.abs(x) > AVENUE + 2) {
                ladder(side, x, high + 1, "south");
                ladder(side, x, low - 1, "north");
            }
        }
    }

    /** A street of the usual width that leads away from the middle, with lamps on both sides of one place. */
    private static void walk(Side side, int middle, int from, int to, int lamps) {
        for (int z = from; z <= to; z++) {
            for (int x = -Lagoon.HALF_STREET; x <= Lagoon.HALF_STREET; x++) {
                boolean rim = Math.abs(x) == Lagoon.HALF_STREET;
                side.set(middle + x, DECK, z, rim ? BEAM + "[axis=z]" : plank(side, middle + x, z));
                if (rim && (Math.floorMod(z - from, 6) == 3)) {
                    side.pile(middle + x, z, DECK - 1, LOG);
                }
                if (rim && Math.abs(z - lamps) == 9) {
                    lamp(side, middle + x, z);
                }
            }
        }
    }

    /** The way straight out from the market: two walks with trees and flowers between them. */
    private static void avenue(Side side) {
        int from = Lagoon.ISLAND + 1;
        int to = Lagoon.OUTER - Lagoon.HALF_STREET - 1;
        for (int z = from; z <= to; z++) {
            boolean bed = z >= from + 3 && z <= to - 4;
            for (int x = -AVENUE; x <= AVENUE; x++) {
                boolean rim = Math.abs(x) == AVENUE;
                boolean green = bed && Math.abs(x) <= 1;
                side.set(
                        x,
                        DECK,
                        z,
                        rim || bed && Math.abs(x) == 2 ? BEAM + "[axis=z]" : green ? "grass_block" : plank(side, x, z));
                if (green) {
                    flower(side, x, z);
                }
                if ((rim || Math.abs(x) <= 1) && Math.floorMod(z - from, 7) == 3) {
                    side.pile(x, z, DECK - 1, LOG);
                }
                if (rim && Math.floorMod(z - from, 14) == 10) {
                    lamp(side, x, z);
                }
            }
        }
        for (int z = from + 6; z < to - 4; z += 9) {
            Greens.cherry(side, 0, z, 5);
        }
    }

    private static void flower(Side side, int x, int z) {
        double kind = Harbour.chance(side.x(x, z), side.z(x, z), 1273);
        if (kind < 0.62) {
            side.set(
                    x,
                    DECK + 1,
                    z,
                    kind < 0.25
                            ? "short_grass"
                            : kind < 0.36
                                    ? "allium"
                                    : kind < 0.46 ? "oxeye_daisy" : kind < 0.55 ? "poppy" : "cornflower");
        }
    }

    /** The outer street goes over the canal in an arch. */
    private static void bridge(Side side) {
        int end = Marina.CANAL + 1;
        for (int z = Lagoon.OUTER - Lagoon.HALF_STREET; z <= Lagoon.OUTER + Lagoon.HALF_STREET; z++) {
            boolean rim = Math.abs(z - Lagoon.OUTER) == Lagoon.HALF_STREET;
            for (int x = -end; x <= end; x++) {
                // Half a block up with every step, and flat in the middle.
                int up = Math.min(4, end + 1 - Math.abs(x));
                int y = DECK + up / 2;
                side.set(x, y, z, up % 2 == 0 ? rim ? BEAM + "[axis=x]" : "spruce_planks" : Plan.slab("spruce", false));
                if (up % 2 != 0) {
                    side.set(x, y - 1, z, BEAM + "[axis=x]");
                }
                if (rim) {
                    side.set(x, y + 1, z, POST);
                }
            }
            for (int x : new int[] {-end, end}) {
                side.pile(x, z, DECK - 1, LOG);
            }
        }
    }

    /** The way from the street to a house, the post with the name of its owner and the jetty behind it. */
    private static void door(Plan plan, Plot plot) {
        for (int z = plot.firstRow() ? -3 : -4; z < 0; z++) {
            for (int x = -1; x <= 1; x++) {
                plan.set(plot.x(x, z), DECK, plot.z(x, z), plank(plot.x(x, z), plot.z(x, z)));
            }
        }
        if (!plot.firstRow()) {
            plan.pile(plot.x(2, -4), plot.z(2, -4), DECK, LOG);
        }
        plan.box(plot.x(2, -4), DECK + 1, plot.z(2, -4), plot.x(2, -4), DECK + 2, plot.z(2, -4), POST);
        int head = plot.head();
        for (int z = Plot.PIER; z <= head; z++) {
            for (int x = -1; x <= 1; x++) {
                plan.set(plot.x(x, z), DECK, plot.z(x, z), plank(plot.x(x, z), plot.z(x, z)));
            }
        }
        if (!plot.firstRow()) {
            for (int z : new int[] {Plot.PIER, head}) {
                for (int x = -1; x <= 1; x += 2) {
                    plan.pile(plot.x(x, z), plot.z(x, z), DECK, LOG);
                }
            }
            for (int x = -1; x <= 1; x += 2) {
                plan.box(plot.x(x, head), DECK + 1, plot.z(x, head), plot.x(x, head), DECK + 2, plot.z(x, head), POST);
                plan.set(plot.x(x, head), DECK + 3, plot.z(x, head), Plan.lantern(false));
            }
        }
    }

    private static void lamp(Side side, int x, int z) {
        side.pile(x, z, DECK, LOG);
        side.box(x, DECK + 1, z, x, DECK + 2, z, POST);
        side.set(x, DECK + 3, z, Plan.lantern(false));
    }

    /** Out of the water; what it hangs on is the pile behind it. */
    private static void ladder(Side side, int x, int z, String facing) {
        side.pile(x, z + (facing.equals("south") ? -1 : 1), DECK, LOG);
        for (int y = Harbour.SEA - 2; y <= DECK; y++) {
            side.set(x, y, z, Plan.ladder(facing, y <= Harbour.SEA));
        }
    }

    private static String plank(Side side, int x, int z) {
        return plank(side.site().x() + side.x(x, z), side.site().z() + side.z(x, z));
    }

    static String plank(int x, int z) {
        return Harbour.chance(x, z, 1221) > 0.2 ? "spruce_planks" : "oak_planks";
    }
}
