package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The settlements where every player has a house: warm lagoons far east of the map, each with a round square in the middle, a
 * pier around it and twelve {@link Plot}s. They all look the same, one every {@link #STEP} blocks, so there are as many as are
 * needed and none costs anything until somebody goes there. Only the first one is drawn; the others are copies of it.
 */
final class Lagoon implements Isle {

    /** The middle of the first settlement; all lie on z = 0. */
    static final int FIRST = 1024;

    /** From one settlement to the next; a multiple of 16, so that whole chunks are the same. */
    static final int STEP = 512;

    /** Here the world of the settlements begins. */
    static final int WEST = FIRST - STEP / 2;

    /** Boats are turned back so far from the middle. */
    static final int RIM = 170;

    /** How far from the middle the gates to the port stand, one on every side. */
    static final int GATE = 126;

    /** From the middle to the pier that goes around. */
    static final int RING = 42;

    private static final int SEA = Harbour.SEA;
    private static final int DECK = Harbour.DECK;

    private static final String BEAM = "stripped_spruce_log";
    private static final String POST = "spruce_fence";
    private static final String CORNERS = "stripped_birch_log[axis=y]";

    private static final String[] CORALS = {"tube", "brain", "bubble", "fire", "horn"};

    /** Small green islands: place, radius and height, off the ways the boats take. */
    private static final int[][] ISLETS = {
        {-97, -90, 14, 66},
        {92, -98, 13, 66},
        {100, 92, 14, 66},
        {-92, 99, 13, 65},
        {-133, 55, 13, 66},
        {54, -134, 12, 65},
        {135, -54, 13, 66},
        {-56, -138, 11, 65},
        {-54, 136, 12, 66}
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

    /** Blocks from the middle of the settlement a place belongs to. */
    static double away(double x, double z) {
        return Math.hypot(x - middle(number(x)), z);
    }

    /** Whether players and boats may be there. */
    static boolean inside(double x, double z) {
        return here(x) && away(x, z) < STEP / 2.0 - 40;
    }

    /** The nearest gate to the port, as x and z: the only way from here to everything else. */
    static double[] gate(double x, double z) {
        double beside = x - middle(number(x));
        return Math.abs(beside) > Math.abs(z)
                ? new double[] {x - beside + Math.copySign(GATE, beside), 0}
                : new double[] {x - beside, Math.copySign(GATE, z)};
    }

    /** The quiet water between the piers: no boat gets out of there. */
    static boolean pond(double x, double z) {
        return here(x) && Math.max(Math.abs(x - middle(number(x))), Math.abs(z)) < RING;
    }

    /** The current at the rim carries boats back to the middle. */
    static Optional<Edge> edge(double x, double z, double soft) {
        double away = away(x, z);
        return away < RIM - soft
                ? Optional.empty()
                : Optional.of(new Edge(
                        (middle(number(x)) - x) / away, -z / away, (away - RIM + soft) / soft, Optional.empty()));
    }

    /** The same place in the first settlement. */
    private static int first(int x) {
        return x - number(x) * STEP;
    }

    @Override
    public int height(int x, int z) {
        int dx = first(x) - FIRST;
        double away = Math.hypot(dx, z);
        double shallow = 51.5 + 3.5 * Harbour.noise(dx, z, 22, 1201) + 1.6 * Harbour.noise(dx, z, 7, 1202);
        double floor = shallow - 14 * Site.smooth((away - 135) / 70);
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
        boolean green = top > SEA + 2 || top == SEA + 2 && Harbour.noise(dx, z, 5, 1208) > 0.3;
        return y == top ? green ? "grass_block" : "sand" : y < SEA + 2 ? "sand" : "dirt";
    }

    /** Everything that stands in the first settlement but what belongs to the plots. */
    @Override
    public void build(Plan plan) {
        Site site = new Site(plan, FIRST, 0);
        nature(site);
        for (int side : new int[] {-RING, RING}) {
            walk(site, -RING - 2, side - 2, RING + 2, side + 2, true);
        }
        for (int side : new int[] {-RING, RING}) {
            walk(site, side - 2, -RING - 2, side + 2, RING + 2, false);
        }
        walk(site, -2, -RING + 2, 2, -13, false);
        walk(site, -2, 13, 2, RING - 2, false);
        walk(site, -RING + 2, -2, -13, 2, true);
        walk(site, 13, -2, RING - 2, 2, true);
        square(site);
        for (int place = 0; place < Plot.PLACES; place++) {
            Plot plot = new Plot(place);
            for (int z = -5; z < 0; z++) {
                for (int x = -1; x <= 1; x++) {
                    plan.set(plot.x(x, z), DECK, plot.z(x, z), plank(plot.x(x, z), plot.z(x, z)));
                }
            }
            // The post with the name of the owner, and the head of the plot's own pier.
            plan.pile(plot.x(2, -4), plot.z(2, -4), DECK, "spruce_log[axis=y]");
            plan.box(plot.x(2, -4), DECK + 1, plot.z(2, -4), plot.x(2, -4), DECK + 2, plot.z(2, -4), POST);
            for (int z = Plot.PIER; z <= Plot.HEAD; z++) {
                for (int x = -1; x <= 1; x++) {
                    plan.set(plot.x(x, z), DECK, plot.z(x, z), plank(plot.x(x, z), plot.z(x, z)));
                }
            }
            for (int z = Plot.PIER; z <= Plot.HEAD; z += Plot.HEAD - Plot.PIER) {
                for (int x = -1; x <= 1; x += 2) {
                    plan.pile(plot.x(x, z), plot.z(x, z), DECK, "spruce_log[axis=y]");
                }
            }
            lamp(plan, plot.x(-1, Plot.HEAD), plot.z(-1, Plot.HEAD));
            lamp(plan, plot.x(1, Plot.HEAD), plot.z(1, Plot.HEAD));
        }
    }

    private static void lamp(Plan plan, int x, int z) {
        plan.box(x, DECK + 1, z, x, DECK + 2, z, POST);
        plan.set(x, DECK + 3, z, Plan.lantern(false));
    }

    private static String plank(int x, int z) {
        return Harbour.chance(x, z, 1221) > 0.2 ? "spruce_planks" : "oak_planks";
    }

    /** A pier with beams along its sides, piles below and a lamp now and then. */
    private static void walk(Site site, int x1, int z1, int x2, int z2, boolean along) {
        for (int x = x1; x <= x2; x++) {
            for (int z = z1; z <= z2; z++) {
                String there = site.at(x, DECK, z);
                if (there.startsWith("stripped")) {
                    continue;
                }
                boolean rim = along ? z == z1 || z == z2 : x == x1 || x == x2;
                int step = along ? x : z;
                site.set(
                        x, DECK, z, rim ? BEAM + (along ? "[axis=x]" : "[axis=z]") : plank(x + site.x(), z + site.z()));
                if (rim && Math.floorMod(step, 8) == 0) {
                    site.pile(x, z, DECK - 1, "spruce_log[axis=y]");
                    // Never in the middle of a side: there the way to a house and the one to the square begin.
                    if (Math.floorMod(step, 16) == 8) {
                        lamp(site.plan(), site.x() + x, site.z() + z);
                    }
                }
            }
        }
    }

    /** The round square with the fountain. */
    private static void square(Site site) {
        for (int x = -15; x <= 15; x++) {
            for (int z = -15; z <= 15; z++) {
                double away = Math.hypot(x, z);
                if (away <= 14.4) {
                    site.set(
                            x,
                            DECK,
                            z,
                            away > 13.4
                                    ? BEAM + "[axis=y]"
                                    : away > 5.6 && away < 7
                                            ? "prismarine_bricks"
                                            : (x + z) % 2 == 0 ? "cut_sandstone" : "smooth_sandstone");
                }
            }
        }
        for (int i = 0; i < 16; i++) {
            double angle = i * Math.PI / 8 + 0.196;
            int x = (int) Math.round(13.6 * Math.cos(angle));
            int z = (int) Math.round(13.6 * Math.sin(angle));
            site.pile(x, z, DECK, "spruce_log[axis=y]");
            if (i % 2 == 0) {
                lamp(site.plan(), site.x() + x, site.z() + z);
            }
        }
        site.round(0, DECK + 1, 0, 4, 5, "quartz_block");
        site.round(0, DECK + 1, 0, 0, 3.99, "water");
        site.box(0, DECK + 1, 0, 0, DECK + 2, 0, "prismarine_bricks");
        site.set(0, DECK + 3, 0, "sea_lantern");
        for (int i = 0; i < 6; i++) {
            double angle = i * Math.PI / 3 + 0.5;
            int x = (int) Math.round(9.6 * Math.cos(angle));
            int z = (int) Math.round(9.6 * Math.sin(angle));
            site.set(
                    x,
                    DECK + 1,
                    z,
                    i % 2 == 0 ? "azalea_leaves[persistent=true]" : "flowering_azalea_leaves[persistent=true]");
            site.set(x, DECK + 2, z, "flowering_azalea_leaves[persistent=true]");
        }
    }

    /** Corals and grass under water, palms and rocks on the small islands. */
    private static void nature(Site site) {
        int reach = 165;
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                if (Math.hypot(x, z) > reach) {
                    continue;
                }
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

    /** The piers behind the houses of the settlement a place belongs to. */
    static List<Dock> docks(double x) {
        List<Dock> docks = new ArrayList<>();
        for (int place = 0; place < Plot.PLACES; place++) {
            docks.add(new Plot(number(x) * Plot.PLACES + place).dock());
        }
        return docks;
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
