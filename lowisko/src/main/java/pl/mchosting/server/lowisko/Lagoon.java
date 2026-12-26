package pl.mchosting.server.lowisko;

import java.util.List;

/**
 * The settlements where every player has a house: warm lagoons far east of the map. In the middle of each lies a paved island with the
 * market and the harbour ({@link Square}, {@link Marina}); around it stand fifty {@link Plot}s in two rows, over the water and
 * joined by wooden {@link Streets}. They all look the same, one every {@link #STEP} blocks, so there are as many as are needed and none
 * costs anything until somebody goes there. Only the first one is drawn; the others are copies of it.
 */
final class Lagoon implements Isle {

    /**
     * The middle of the first settlement; all lie on z = 0. The land from 854 to 1194 and beyond was made for the first, smaller
     * settlements, and finished land never changes: nothing may be put there again.
     */
    static final int FIRST = 4096;

    /** From one settlement to the next; a multiple of 16, so that whole chunks are the same. */
    static final int STEP = 640;

    /** Here the world of the settlements begins. */
    static final int WEST = FIRST - STEP / 2;

    /** The paved island reaches from -ISLAND to ISLAND on both axes; its last block is the wall. */
    static final int ISLAND = 81;

    /** From the middle to the street around the island, and to the one between the two rows of houses. */
    static final int STREET = 78;

    static final int OUTER = 118;

    /** A street is five blocks wide: its middle and so many on both sides. */
    static final int HALF_STREET = 2;

    /** The shallow water reaches so far from the middle; nothing is built behind it. */
    private static final int SHALLOW = 168;

    private static final int SEA = Harbour.SEA;

    private static final String[] CORALS = {"tube", "brain", "bubble", "fire", "horn"};

    /** So far from the middle to both sides lie the four islands between the streets, see {@link Corners}. */
    static final int CORNER = 98;

    /** Small green islands: place, radius and height. First those between the streets, then some to look at from the last houses. */
    private static final int[][] ISLETS = {
        {-CORNER, -CORNER, 11, 65},
        {CORNER, -CORNER, 11, 65},
        {CORNER, CORNER, 11, 64},
        {-CORNER, CORNER, 11, 65},
        {-34, -188, 14, 66},
        {116, -184, 12, 65},
        {190, -72, 14, 66},
        {187, 64, 12, 65},
        {-190, 26, 14, 66},
        {-184, -112, 11, 65},
        {-76, 190, 14, 66},
        {92, 188, 12, 65}
    };

    /** Whether a place belongs to the settlements and not to the old sea. */
    static boolean here(double x) {
        return x >= WEST;
    }

    /** The number of the settlement whose square of the world this is; only where {@link #here} is true. */
    static int number(double x) {
        return (int) Math.floor((x - WEST) / STEP);
    }

    /** The middle of a settlement on the x axis. */
    static int middle(int number) {
        return FIRST + number * STEP;
    }

    /** Whether players may be there. */
    static boolean inside(double x, double z) {
        return here(x) && Math.hypot(x - middle(number(x)), z) < STEP / 2.0 - 40;
    }

    /** Whether a boat may be there: in the harbour. */
    static boolean harbour(int x, int z) {
        return here(x) && Marina.sailed(x - middle(number(x)), z);
    }

    /** The gate to the port, as x and z: the only way from the harbour to everything else. */
    static double[] gate(double x) {
        return new double[] {middle(number(x)) + 0.5, Marina.GATE_Z};
    }

    /** The same place in the first settlement. */
    private static int first(int x) {
        return x - number(x) * STEP;
    }

    /** Whether the ground there is the island in the middle. */
    static boolean paved(int dx, int dz) {
        return Math.abs(dx) <= ISLAND && Math.abs(dz) <= ISLAND && !Marina.water(dx, dz);
    }

    @Override
    public int height(int x, int z) {
        int dx = first(x) - FIRST;
        if (paved(dx, z)) {
            return Harbour.DECK - 1;
        }
        double shallow = 51.5 + 3.5 * Harbour.noise(dx, z, 22, 1201) + 1.6 * Harbour.noise(dx, z, 7, 1202);
        // A square with round corners, like the settlement itself.
        double away = Math.sqrt(Math.hypot((double) dx * dx, (double) z * z));
        double floor = shallow - 14 * Site.smooth((away - SHALLOW) / 60);
        for (int[] islet : ISLETS) {
            double beside = Math.hypot(dx - islet[0], z - islet[1]) + 3 * Harbour.noise(dx, z, 6, 1203) - 1.5;
            if (beside < islet[2] * 2.1) {
                floor = Math.max(
                        floor,
                        floor + (islet[3] - floor) * Site.smooth(1 - (beside - islet[2] * 0.45) / (islet[2] * 1.65)));
            }
        }
        return (int) Math.round(floor);
    }

    @Override
    public String ground(int x, int y, int z, int top) {
        int dx = first(x) - FIRST;
        if (paved(dx, z)) {
            return "sandstone";
        }
        boolean green = top > SEA + 2 || top == SEA + 2 && Harbour.noise(dx, z, 5, 1208) > 0.3;
        return y == top ? green ? "grass_block" : "sand" : y < SEA + 2 ? "sand" : "dirt";
    }

    /** Everything that stands in the first settlement but what belongs to the plots. */
    @Override
    public void build(Plan plan) {
        Site site = new Site(plan, FIRST, 0);
        nature(site);
        Quays.build(site);
        Square.build(site);
        Streets.build(site);
        Corners.build(site);
    }

    /** Corals and grass under water, palms and rocks on the small islands. */
    private static void nature(Site site) {
        int reach = SHALLOW + 14;
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                int floor = site.floor(x, z);
                double kind = Harbour.noise(x, z, 9, 1231);
                double chance = Harbour.chance(x, z, 1241);
                if (floor < SEA - 4) {
                    if (kind > 0.72 && chance < 0.42) {
                        String coral = CORALS[(int) (Harbour.noise(x, z, 8, 1251) * 4.99)] + "_coral";
                        int tall = 1 + (int) (Harbour.chance(x, z, 1243) * 2.4);
                        site.box(x, floor + 1, z, x, floor + tall, z, coral + "_block");
                        if (Harbour.chance(x, z, 1244) < 0.5) {
                            site.set(x, floor + tall + 1, z, coral + "[waterlogged=true]");
                        }
                    } else if (kind > 0.5 && Harbour.chance(x, z, 1245) < 0.16) {
                        site.set(x, floor + 1, z, "seagrass");
                    }
                } else if (floor >= SEA + 2
                        && Harbour.chance(x, z, 1246) < 0.16
                        && Sea.ground(site.x() + x, site.z() + z)
                                .at(site.x() + x, floor, site.z() + z)
                                .equals("grass_block")) {
                    site.set(x, floor + 1, z, chance < 0.7 ? "short_grass" : chance < 0.85 ? "poppy" : "cornflower");
                }
            }
        }
        for (int[] islet : ISLETS) {
            if (Math.abs(islet[0]) == CORNER && Math.abs(islet[1]) == CORNER) {
                continue;
            }
            for (int i = 0; i <= islet[2] / 2.6; i++) {
                double angle = i * 2.4 + islet[0];
                double away = islet[2] * 0.42 * Math.sqrt(Harbour.chance(islet[0], islet[1], i));
                site.palm(
                        (int) Math.round(islet[0] + away * Math.cos(angle)),
                        (int) Math.round(islet[1] + away * Math.sin(angle)),
                        7 + (int) (Harbour.chance(islet[0], i, 1253) * 4),
                        (Harbour.chance(islet[0], i, 1254) - 0.5) * 6,
                        (Harbour.chance(islet[0], i, 1255) - 0.5) * 6);
            }
            for (int i = 0; i < 4; i++) {
                double angle = Harbour.chance(islet[0], i, 1258) * Math.PI * 2;
                int x = (int) Math.round(islet[0] + islet[2] * 1.05 * Math.cos(angle));
                int z = (int) Math.round(islet[1] + islet[2] * 1.05 * Math.sin(angle));
                site.plan()
                        .boulder(
                                site.x() + x,
                                SEA - 1,
                                z,
                                2 + Harbour.chance(islet[0], i, 1259) * 2.4,
                                2 + Harbour.chance(islet[1], i, 1259) * 2.6,
                                site.floor(x, z) - 1,
                                1260 + i);
            }
        }
    }

    /** The quays of the harbour of the settlement a place belongs to. */
    static List<Dock> docks(double x) {
        return Marina.docks(number(x));
    }

    /** Everybody behind a counter of the market of a settlement; they look at the harbour. */
    static List<Isle.Stand> stands(int settlement) {
        return Square.SELLERS.stream()
                .map(seller -> new Isle.Stand(
                        seller.role(), Island.PORT, middle(settlement) + seller.x(), Harbour.DECK + 1, seller.z(), 0))
                .toList();
    }

    /** The settlement as it is drawn: the first one, with nothing on its plots. */
    static Plan plan() {
        return Drawn.PLAN;
    }

    /** What is at a place of any settlement by nature, before a house stands there. */
    static String at(int x, int y, int z) {
        return Drawn.PLAN.at(first(x), y, z);
    }

    /** Drawn when it is asked for the first time. */
    private static final class Drawn {
        private static final Plan PLAN = draw();

        private static Plan draw() {
            Plan plan = new Plan();
            Sea.LAGOON.build(plan);
            Joins.connect(plan);
            return plan;
        }
    }
}
