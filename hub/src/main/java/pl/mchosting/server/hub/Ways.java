package pl.mchosting.server.hub;

import java.util.List;

/**
 * The paths of the meadow. All of them start as the same trail at the pond, and each one takes on the
 * stone of the entrance it leads to: the closer to the gate, the more of it. Beside a path the stone
 * breaks up and its last pieces lie in the grass, so no floor of an entrance ends at a line.
 */
final class Ways {

    /** Half the width of a path far from its entrance. */
    private static final double NARROW = 2.7;

    /** How far from a doorstep its yard is still wider than the path. */
    private static final double YARD = 12;

    /** How far from a doorstep the last stones of the entrance lie. */
    private static final double FADE = 19;

    /** Up to this many half widths from the middle of a path there are still single stones in the grass. */
    private static final double LAST_STONES = 1.8;

    /** From this share of the half width on, the path is trodden earth between its stones. */
    private static final double RIM = .62;

    /** Two shades between sand and earth. */
    private static final String LIGHT_WOOD = "stripped_birch_wood[axis=x]";

    private static final String WARM_WOOD = "stripped_oak_wood[axis=x]";

    /** Radius of the path around the pond. */
    private static final double RING = 7;

    /**
     * What entrances are paved with, from the doorstep outwards. Every group is one shade closer to the
     * {@link #ROAD} than the one before; a block that is written twice is twice as common.
     */
    private static final String[][] OBSIDIAN = {
        {"obsidian", "polished_blackstone_bricks", "obsidian", "blackstone"},
        {"blackstone", "polished_blackstone_bricks", "obsidian", "cracked_polished_blackstone_bricks"},
        {"deepslate_tiles", "blackstone", "cobbled_deepslate", "deepslate_tiles"},
        {"cobbled_deepslate", "deepslate_bricks", "polished_deepslate", "cracked_deepslate_bricks"},
        {"tuff_bricks", "cobbled_deepslate", "tuff", "tuff_bricks"},
        {"tuff_bricks", "tuff", "andesite", "stone_bricks"}
    };

    private static final String[][] FOREST_FLOOR = {
        {"podzol", "rooted_dirt", "podzol", "moss_block"},
        {"podzol", "rooted_dirt", "coarse_dirt", "moss_block"},
        {"rooted_dirt", "coarse_dirt", "moss_block", "packed_mud"},
        {"coarse_dirt", "dirt_path", "mossy_cobblestone", "rooted_dirt"},
        {"mossy_cobblestone", "dirt_path", "cobblestone", "coarse_dirt"}
    };

    private static final String[][] SAND = {
        {"smooth_sandstone", "smooth_sandstone", "sandstone"},
        {"smooth_sandstone", "sandstone", "sandstone"},
        {"sandstone", LIGHT_WOOD, "smooth_sandstone", LIGHT_WOOD},
        {LIGHT_WOOD, WARM_WOOD, "sandstone", WARM_WOOD},
        {WARM_WOOD, "dirt_path", LIGHT_WOOD, "dirt_path"},
        {"dirt_path", "andesite", "dirt_path", "stone_bricks"}
    };

    private static final String[][] PLANKS = {
        {"spruce_planks", "stripped_spruce_wood[axis=x]", "spruce_planks"},
        {"spruce_planks", "coarse_dirt", "stripped_spruce_wood[axis=x]", "dirt_path"},
        {"dirt_path", "coarse_dirt", "spruce_planks", "packed_mud"},
        {"dirt_path", "cobblestone", "dirt_path", "andesite"}
    };

    private static final String[][] RUBBLE = {
        {"mossy_cobblestone", "cobblestone", "mossy_stone_bricks", "stone_bricks"},
        {"mossy_cobblestone", "cobblestone", "stone_bricks"}
    };

    private static final String[] ROAD = {
        "stone_bricks", "cobblestone", "andesite", "stone_bricks", "cobblestone", "cracked_stone_bricks"
    };

    private static final String[] MOSSY_ROAD = {
        "mossy_cobblestone", "mossy_stone_bricks", "mossy_cobblestone", "stone_bricks"
    };

    private static final String[] EARTH = {"dirt_path", "coarse_dirt", "dirt_path", "rooted_dirt", "dirt_path"};

    /** What the ground beside a path is like, between its last stones and the grass. */
    private static final String[] MYCELIUM = {"mycelium", "mycelium", "tuff", "mycelium", "cobbled_deepslate"};

    private static final String[] UNDERWOOD = {"podzol", "moss_block", "podzol", "coarse_dirt"};
    private static final String[] BEACH = {"dirt_path", WARM_WOOD, "sandstone", LIGHT_WOOD};
    private static final String[] BANK = {"dirt_path", "coarse_dirt", "sandstone", "moss_block"};
    private static final String[] MOSS = {"moss_block", "mossy_cobblestone", "dirt_path"};

    /**
     * What one entrance does to the ground on the way to it.
     *
     * @param stones what the path is paved with
     * @param rim the ground beside the stones
     * @param vein lines that run through both, or null
     * @param props small things that grow there, more of them closer to the gate
     * @param lamp the blocks of a lamp, from the ground up
     */
    private record Ground(String[][] stones, String[] rim, String vein, String[] props, String... lamp) {}

    private static final Ground LEGENDS = new Ground(
            OBSIDIAN,
            MYCELIUM,
            "crying_obsidian",
            new String[] {
                "amethyst_cluster[facing=up]", "medium_amethyst_bud[facing=up]", "large_amethyst_bud[facing=up]"
            },
            "polished_blackstone_brick_wall",
            "polished_blackstone_brick_wall",
            "soul_lantern[hanging=false]");

    private static final Ground HUNTERS = new Ground(
            FOREST_FLOOR,
            UNDERWOOD,
            "spruce_wood[axis=y]",
            new String[] {
                litter("north", 4), litter("east", 2), litter("south", 3), litter("west", 4), "fern", "red_mushroom"
            },
            "mossy_cobblestone_wall",
            "spruce_fence",
            Paint.LANTERN);

    private static final Ground TOURNAMENT = new Ground(
            SAND, BEACH, null, new String[] {"short_dry_grass"}, "birch_fence", "birch_fence", Paint.LANTERN);

    private static final Ground LAGOON = new Ground(
            PLANKS,
            BANK,
            null,
            new String[] {"short_dry_grass", "fern"},
            "spruce_fence",
            "spruce_fence",
            Paint.LANTERN);

    private static final Ground RUIN = new Ground(
            RUBBLE, MOSS, "moss_block", new String[] {"fern", "short_grass"}, "mossy_stone_brick_wall", Paint.LANTERN);

    private static final Ground NOTHING = new Ground(new String[0][], EARTH, null, new String[0]);

    private static String litter(String facing, int leaves) {
        return "leaf_litter[facing=" + facing + ",segment_amount=" + leaves + "]";
    }

    /** A path as a line of points, with the way that is left from each of them to the doorstep. */
    private record Way(Vec[] points, double[] left, double yard, Ground ground) {

        private static final int PARTS = 24;

        /** A curve from the middle of the meadow to the doorstep, pulled towards b and c. */
        static Way to(double[] b, double[] c, double[] end, double yard, Ground ground) {
            return of(new double[] {0, Valley.MEADOW_Z}, b, c, end, yard, ground);
        }

        static Way of(double[] a, double[] b, double[] c, double[] end, double yard, Ground ground) {
            Vec[] points = new Vec[PARTS + 1];
            for (int i = 0; i <= PARTS; i++) {
                points[i] = Vec.onCurve(at(a), at(b), at(c), at(end), i / (double) PARTS);
            }
            double[] left = new double[PARTS + 1];
            for (int i = PARTS - 1; i >= 0; i--) {
                left[i] =
                        left[i + 1] + Math.hypot(points[i + 1].x() - points[i].x(), points[i + 1].z() - points[i].z());
            }
            return new Way(points, left, yard, ground);
        }

        private static Vec at(double[] place) {
            return new Vec(place[0], 0, place[1]);
        }

        Near near(double x, double z) {
            double best = Double.MAX_VALUE;
            double rest = 0;
            for (int i = 0; i < PARTS; i++) {
                double dx = points[i + 1].x() - points[i].x();
                double dz = points[i + 1].z() - points[i].z();
                double t =
                        Math.clamp(((x - points[i].x()) * dx + (z - points[i].z()) * dz) / (dx * dx + dz * dz), 0, 1);
                double off = Math.hypot(x - points[i].x() - t * dx, z - points[i].z() - t * dz);
                if (off < best) {
                    best = off;
                    rest = left[i] + (left[i + 1] - left[i]) * t;
                }
            }
            return new Near(this, best, rest);
        }

        /** The place on the path from where it is {@code rest} blocks to the doorstep. */
        Vec at(double rest) {
            int i = 0;
            while (i < PARTS - 1 && left[i + 1] > rest) {
                i++;
            }
            return points[i].towards(points[i + 1], (left[i] - rest) / (left[i] - left[i + 1]), 0);
        }

        /** Half the width of the path where {@code left} blocks are left to the doorstep. */
        double half(double left) {
            double open = Math.clamp(1 - left / YARD, 0, 1);
            return NARROW + (yard - NARROW) * open * open * (3 - 2 * open);
        }
    }

    /** The place of a path that is nearest to somebody: how far it is, and how far from there to the doorstep. */
    private record Near(Way way, double off, double left) {

        /** 0 in the middle of the path, 1 at its edge. */
        double edge() {
            return off / way.half(left);
        }
    }

    private static final List<Way> WAYS = List.of(
            Way.to(at(9, -1), at(24, -4), at(Valley.HUNTERS, 0, -1), 9, HUNTERS),
            Way.to(at(0, 3), at(0, 8), at(Valley.TOURNAMENT, 0, -1), 9, TOURNAMENT),
            Way.to(at(-9, -1), at(-25, -4), at(Valley.LEGENDS, 0, -1), 10, LEGENDS),
            Way.to(at(-9, -3.5), at(-9, -11), at(Valley.LAGOON, 1 - Alley.START, 0), 3.2, LAGOON),
            Way.to(at(10, -4), at(22, -10), at(Valley.RUIN, -1, 0), 6, RUIN),
            Way.of(at(0, -24), at(0, -17), at(0, -10), at(0, Valley.MEADOW_Z), NARROW, NOTHING),
            Way.of(at(5, -1), at(8, 1), at(12, 3), at(Climb.START_X, Climb.START_Z), NARROW, NOTHING));

    private Ways() {}

    private static double[] at(double x, double z) {
        return new double[] {x, z};
    }

    private static double[] at(int[] entrance, int dx, int dz) {
        return new double[] {entrance[0] + dx, entrance[1] + dz};
    }

    /** Distance to the middle of the nearest path. */
    static double distance(double x, double z) {
        double nearest = Double.MAX_VALUE;
        for (Way way : WAYS) {
            nearest = Math.min(nearest, way.near(x, z).off);
        }
        return nearest;
    }

    /** The path a place belongs to: the one of whose width it is the fewest away. */
    private static Near nearest(double x, double z) {
        Near near = null;
        for (Way way : WAYS) {
            Near other = way.near(x, z);
            if (near == null || other.edge() < near.edge()) {
                near = other;
            }
        }
        return near;
    }

    /** Where a place is across the path around the pond: 0 in its middle, 1 at its edge. */
    private static double ring(double x, double z) {
        return Math.abs(Math.hypot(x, z - Valley.MEADOW_Z) - RING) / 1.9;
    }

    /** From 0 on a path to 1 where nobody walks; the grass grows higher there. */
    static double wild(double x, double z) {
        return Math.clamp(Math.min(nearest(x, z).edge(), ring(x, z) * .8) - .9, 0, 1);
    }

    /** What the ground at a place is paved with, or null where it is bare. */
    static String paving(int x, int z) {
        Near near = nearest(x, z);
        Ground ground = near.way.ground;
        double patch = Noise.soft(x, 0, z, 91, 3) - .5;
        double grain = Noise.at(x, z, 92) - .5;
        double edge = Math.min(near.edge(), ring(x, z));
        double ragged = edge + patch * .6 + grain * .3;
        double left = near.left / FADE;
        if (ground.vein != null && edge < LAST_STONES && left < 1) {
            double line = Math.abs(Noise.soft(x, 0, z, 97, 7) - .5);
            if (line < .034 * (1.15 - left) * Math.min(1, 2.2 - edge)) {
                return ground.vein;
            }
        }
        boolean beside = ragged > 1;
        if (beside && Noise.at(x, z, 93) > .55 * (LAST_STONES - edge)) {
            return null;
        }
        String[][] stones = ground.stones;
        double shade = left * stones.length + Math.max(0, near.edge() - .45) * 3.2 + patch * 1.6 + grain;
        int step = (int) Math.max(0, shade);
        double pick = Noise.at(x, z, 94);
        boolean rim = ragged > RIM && left < 1.1 && step > stones.length / 2;
        if (rim) {
            return one(ground.rim, pick);
        }
        if (step < stones.length) {
            return one(stones[step], pick);
        }
        if (ragged > RIM) {
            return one(EARTH, pick);
        }
        return one(Noise.soft(x, 0, z, 95, 4) > .58 ? MOSSY_ROAD : ROAD, pick);
    }

    /** A small thing that grows beside the path at a place, or null for none. */
    static String prop(int x, int z) {
        Near near = nearest(x, z);
        String[] props = near.way.ground.props;
        double edge = near.edge();
        double many = .3 * (1.1 - near.left / FADE) * Math.min(1, (LAST_STONES - edge) * 2);
        if (props.length == 0 || edge < .6 || Noise.at(x, z, 98) > many) {
            return null;
        }
        return one(props, Noise.at(x, z, 99));
    }

    /** Lamps on both sides of every path, in the style of the entrance it leads to. */
    static void lamps(BlockMap map) {
        for (Way way : WAYS) {
            String[] lamp = way.ground.lamp;
            for (double left = 10; lamp.length > 0 && left < way.left[0] - 9; left += 7) {
                Vec from = way.at(left + .5);
                Vec to = way.at(left - .5);
                double off = (way.half(left) + 1) / Math.hypot(to.x() - from.x(), to.z() - from.z());
                for (int side : new int[] {-1, 1}) {
                    int x = (int) Math.round(way.at(left).x() - (to.z() - from.z()) * off * side);
                    int z = (int) Math.round(way.at(left).z() + (to.x() - from.x()) * off * side);
                    if (open(map, x, z)) {
                        for (int h = 0; h < lamp.length; h++) {
                            map.set(x, h + 1, z, lamp[h]);
                        }
                    }
                }
            }
        }
    }

    /** Whether nothing stands at a place or next to it, and no path goes over it. */
    private static boolean open(BlockMap map, int x, int z) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (map.top(x + dx, z + dz) != 0 || map.get(x + dx, 0, z + dz).equals("water")) {
                    return false;
                }
            }
        }
        return nearest(x, z).edge() > 1 && ring(x, z) > 1.2;
    }

    private static String one(String[] blocks, double pick) {
        return blocks[(int) (pick * blocks.length)];
    }
}
