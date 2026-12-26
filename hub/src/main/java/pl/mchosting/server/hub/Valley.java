package pl.mchosting.server.hub;

import java.util.Set;

/**
 * The ground of the hub: one floating island with a meadow in the middle, a stream, the terrace
 * where players arrive and hills with woods behind the entrances. North is behind the terrace; a
 * player who arrives looks south at the great tree.
 */
final class Valley {

    /** Where every entrance stands: x and z of the middle of its first row of blocks. */
    static final int[] HUNTERS = {25, 10};

    static final int[] TOURNAMENT = {0, 18};
    static final int[] LEGENDS = {-26, 10};
    static final int[] RUIN = {36, -10};
    private static final int[][] ENTRANCES = {HUNTERS, TOURNAMENT, LEGENDS, RUIN};

    /** The entrance on the islet out in the void; the {@link Alley} leads there. */
    static final int[] LAGOON = {-60, -11};

    /** z of the middle of the meadow; its x is 0. */
    static final int MEADOW_Z = -3;

    /** x of the pool where the stream south of the alley begins. */
    private static final int ALLEY_POOL = -20;

    /** Ground without anything on it. */
    private static final Set<String> GROUND = Set.of(Paint.GRASS, Paint.FOREST, "smooth_sandstone", Paint.COBBLE);

    private static final String[] FLOWERS = {
        "wildflowers",
        "allium",
        "oxeye_daisy",
        "cornflower",
        "firefly_bush",
        "lily_of_the_valley",
        "pink_petals",
        "fern"
    };

    private final BlockMap map;

    Valley(BlockMap map) {
        this.map = map;
    }

    /** The bare island and the terrace; everything else is built on them. */
    void ground() {
        for (int x = -BlockMap.REACH; x <= BlockMap.REACH; x++) {
            for (int z = -BlockMap.REACH; z <= BlockMap.REACH; z++) {
                if (inland(x, z) > 0) {
                    island(x, z);
                }
            }
        }
        terrace();
    }

    /** The stream, the pond, cabins, woods and lamps, once the entrances and the great tree stand. */
    void furnish(Scene scene) {
        streams();
        bridge();
        pond();
        hosts(scene);
        Shapes.cabin(new Frame(map, 15, 3, -33, Side.NORTH), Shapes.Roof.THATCH, 1);
        Shapes.cabin(new Frame(map, -16, 3, -33, Side.NORTH), Shapes.Roof.MOSSY, -1);
        woods();
        Ways.lamps(map);
        lamps();
        hedge();
    }

    /** Grass and flowers on everything that is still bare; after {@link Paint#finish}. */
    void plant() {
        for (int x = -BlockMap.REACH; x <= BlockMap.REACH; x++) {
            for (int z = -BlockMap.REACH; z <= BlockMap.REACH; z++) {
                if (map.top(x, z) == 0) {
                    String prop = Ways.prop(x, z);
                    if (prop != null && Paint.solid(map.get(x, 0, z))) {
                        map.set(x, 1, z, prop);
                    }
                }
                for (int h = 0; h < 16; h++) {
                    String soil = BlockMap.name(map.get(x, h, z));
                    boolean fertile = soil.equals("grass_block") || soil.equals("moss_block") || soil.equals("podzol");
                    if (fertile && map.isAir(x, h + 1, z)) {
                        plant(x, h + 1, z, soil.equals("podzol"));
                    }
                }
            }
        }
    }

    private void plant(int x, int h, int z, boolean forest) {
        if (Noise.at(x, z, 54) > .25 + Ways.wild(x, z)) {
            return;
        }
        double chance = Noise.at(x, z, 51);
        boolean meadow = Noise.soft(x, 0, z, 52, 6) > .52;
        if (chance < .47) {
            map.set(x, h, z, forest ? "fern" : "short_grass");
        } else if (chance < (meadow ? .93 : .53)) {
            int kind = (int) (Noise.soft(x, 0, z, 53, 9) * 1.4 * FLOWERS.length) % FLOWERS.length;
            map.set(x, h, z, FLOWERS[kind]);
        } else if (chance > .992) {
            map.set(x, h, z, "flowering_azalea");
        }
    }

    // ---- shape of the island ----------------------------------------------

    /** 0 at the uneven edge of the ground, higher the further from it, below 0 outside. */
    static double inland(double x, double z) {
        return Math.max(valley(x, z), LeviathanGate.islet(x, z));
    }

    /** {@link #inland} of the great island: about 1 in its middle. */
    private static double valley(double x, double z) {
        double angle = Math.atan2(z - 5, x);
        double bays = Noise.soft(Math.cos(angle) * 30 + 50, 0, Math.sin(angle) * 30 + 50, 41, 9) - .5;
        // The bay that the bridge to the lagoon crosses.
        double bay = Math.max(0, 1 - Math.hypot((x + 53) / 22, (z + 9) / 21));
        return 1 + bays * .22 - Math.hypot(x / (x < 0 ? 48 : 50), (z - 5) / 52) - bay;
    }

    /** Distance from a point to the straight line between two others. */
    private static double toLine(double x, double z, double ax, double az, double bx, double bz) {
        double dx = bx - ax;
        double dz = bz - az;
        double t = Math.clamp(((x - ax) * dx + (z - az) * dz) / (dx * dx + dz * dz), 0, 1);
        return Math.hypot(x - ax - t * dx, z - az - t * dz);
    }

    /** Height of the ground: 0 in the open middle, hills around it, the highest under the great tree. */
    private static int height(int x, int z) {
        double valley = valley(x, z);
        if (valley <= 0) {
            return 0;
        }
        double open = Math.min(Math.hypot(x, z - MEADOW_Z) - 19, Ways.distance(x, z) - 5);
        for (int[] entrance : ENTRANCES) {
            double stretch = Math.abs(entrance[0]) > 30 ? 1 : 1.2;
            open = Math.min(open, Math.hypot(x - entrance[0], (z - entrance[1]) * stretch) - 13);
        }
        open = Math.min(open, Math.max(Math.abs(x) - 9, Math.abs(z + 25) - 8));
        // The land on both sides of the alley is low, so that the lagoon is seen from the terrace.
        open = Math.min(open, toLine(x, z, 0, -22, -44, -14) - 8);
        open = Math.min(open, toLine(x, z, -14, -5, -44, -3) - 8);
        double rise = Math.clamp(open / 11, 0, 1);
        double hills = rise * (2 + Noise.soft(x, 0, z, 31, 12) * 7) * Math.min(1, valley * 5);
        double mound = Math.max(0, 1 - Math.hypot(x / 34.0, (z - 42) / 20.0));
        return (int) Math.round(hills + (z > 26 ? Math.min(8, mound * 18) : 0));
    }

    private static String cover(int x, int z, int height) {
        String paving = Ways.paving(x, z);
        if (paving != null) {
            return paving;
        }
        return height > 2 && Noise.soft(x, 0, z, 34, 7) > .6 ? Paint.FOREST : Paint.GRASS;
    }

    /** One column: cover, soil, and rock that ends in points far below. */
    private void island(int x, int z) {
        double inland = inland(x, z);
        int top = height(x, z);
        double thick = Math.max(
                Math.pow(Math.clamp(valley(x, z) * 1.15, 0, 1), .8) * 30,
                Math.pow(Math.clamp(LeviathanGate.islet(x, z) * 5, 0, 1), .7) * 22);
        double deep = 5
                + thick * (.5 + Noise.soft(x, 0, z, 43, 8))
                + Math.max(0, Noise.soft(x, 0, z, 45, 3.4) - .6) * 46 * Math.min(1, inland * 4);
        for (int h = top; h > -deep; h--) {
            boolean soil = h > -4 && (inland > .02 || h > top - 4);
            map.set(x, h, z, h == top ? cover(x, z, top) : soil ? Paint.DIRT : Paint.ROCK);
        }
        boolean mossy = inland < .06 && Noise.soft(x, 0, z, 46, 5) > .6 && Noise.at(x, z, 48) < .6;
        if (mossy) {
            int length = 2 + (int) (Noise.at(x, z, 47) * 6);
            int bottom = -(int) Math.ceil(deep);
            for (int k = 0; k < length; k++) {
                map.setIfAir(x, bottom - k + 1, z, Paint.OAK_LEAVES);
            }
        }
    }

    private void terrace() {
        String wall = "mossy_stone_brick_wall";
        for (int x = -7; x <= 7; x++) {
            for (int z = -30; z <= -19; z++) {
                if (z < -27 && Math.abs(x) > 5) {
                    continue;
                }
                map.column(x, z, 0, 1, Paint.STONE);
                map.set(x, 2, z, Paint.PATH);
                map.column(x, z, 3, 7, BlockMap.AIR);
                boolean steps = z == -19 && Math.abs(x) <= 4;
                boolean back = z == -30 || z == -27 && Math.abs(x) > 5 || z < -27 && Math.abs(x) == 5;
                boolean edge = Math.abs(x) == 7 || z == -19 || back;
                if (edge && !steps) {
                    map.set(x, 3, z, wall);
                }
            }
        }
        for (int x = -4; x <= 4; x++) {
            map.set(x, 2, -19, Paint.stairs("stone_brick", Side.NORTH, false));
            map.set(x, 1, -18, Paint.stairs("stone_brick", Side.NORTH, false));
        }
        for (int x : new int[] {-5, 5}) {
            map.column(x, -18, 1, 3, Paint.STONE);
            map.set(x, 4, -18, Paint.LANTERN);
            map.set(x, 1, -17, "flowering_azalea");
        }
        // The middle, where players appear.
        for (int x = -2; x <= 2; x++) {
            for (int z = -25; z <= -21; z++) {
                int ring = Math.max(Math.abs(x), Math.abs(z + 23));
                map.set(x, 2, z, ring == 2 ? "polished_andesite" : ring == 1 ? "gold_block" : "sea_lantern");
            }
        }
    }

    // ---- water ------------------------------------------------------------

    /** z of the middle of the stream. In the west it runs along the alley. */
    private static double streamZ(int x) {
        int far = Math.abs(x);
        double middle = -12.5 - far * .27 + Math.sin(x * .21) * 1.3 - Math.max(0, far - 20) * .12;
        return x < 0 ? Math.max(middle, -18.4 + Math.sin(x * .3) * .5) : middle;
    }

    /** The streams of the valley; they fall off the island at its edges. */
    private void streams() {
        for (int x = -60; x <= 60; x++) {
            stream(x, streamZ(x), 2.2);
        }
        // A second one on the other side of the alley, from a small pool.
        for (int x = -60; x <= ALLEY_POOL; x++) {
            stream(x, -5.4 + Math.sin(x * .4) * .4, Math.min(1.5, Math.sqrt(ALLEY_POOL - x)));
        }
    }

    /** One row of blocks across a stream that is {@code half} blocks wide to each side of its middle. */
    private void stream(int x, double middle, double half) {
        double bank = half + 1.4;
        for (int z = (int) (middle - bank); z <= middle + bank; z++) {
            double off = Math.abs(z - middle);
            if (valley(x, z) <= 0 || off > bank) {
                continue;
            }
            for (int h = 1; h <= 9; h++) {
                if (map.get(x, h, z).startsWith("@")) {
                    map.set(x, h, z, BlockMap.AIR);
                }
            }
            if (off > half + Noise.at(x, z, 5) * .8) {
                map.set(x, 0, z, Noise.at(x, z, 6) < .5 ? Paint.COBBLE : "moss_block");
                continue;
            }
            map.set(x, 0, z, "water");
            map.set(x, -1, z, Noise.at(x, z, 7) < .12 ? "sea_lantern" : Paint.COBBLE);
            map.set(x, -2, z, Paint.ROCK);
            if (Noise.at(x, z, 8) < .06) {
                map.set(x, 1, z, "lily_pad");
            }
            if (Math.abs(x) > 24 && valley(x, z) < .05) {
                fall(x, z);
            }
        }
    }

    private void fall(int x, int z) {
        int out = Integer.signum(x);
        int edge = x;
        while (valley(edge, z) > 0) {
            map.set(edge, 0, z, "water");
            map.set(edge, 1, z, BlockMap.AIR);
            edge += out;
        }
        int length = 24 + (int) (Noise.at(x, z, 3) * 12);
        map.column(edge, z, 1 - length, 0, "water");
    }

    private void bridge() {
        for (int z = -17; z <= -8; z++) {
            boolean top = z >= -15 && z <= -10;
            boolean arch = z >= -14 && z <= -11;
            for (int x = -3; x <= 3; x++) {
                if (Math.abs(x) == 3) {
                    map.set(x, 1, z, Paint.STONE);
                    map.set(x, 2, z, top ? "mossy_stone_brick_wall" : Paint.slab("mossy_stone_brick"));
                    continue;
                }
                map.set(x, 1, z, top ? Paint.STONE : Paint.slab("stone_brick"));
                if (arch) {
                    map.set(x, 0, z, "water");
                }
            }
        }
        for (int x : new int[] {-3, 3}) {
            map.set(x, 3, -15, Paint.LANTERN);
            map.set(x, 3, -10, Paint.LANTERN);
        }
    }

    /** A round pond in the middle of the meadow with four standing stones around it. */
    private void pond() {
        for (int x = -4; x <= 4; x++) {
            for (int z = -6; z <= 2; z++) {
                double r = Math.hypot(x, z + 2);
                if (r >= 4.4) {
                    continue;
                }
                boolean rim = r > 3.4;
                String floor = Math.floorMod(x + z, 2) == 0 ? "sea_lantern" : "prismarine_bricks";
                map.set(x, 0, z, rim ? "mossy_stone_bricks" : floor);
                map.set(x, 1, z, rim ? Paint.slab("mossy_stone_brick") : "water");
                if (r < 3 && Noise.at(x, z, 12) < .25) {
                    map.set(x, 2, z, "lily_pad");
                }
            }
        }
        for (int side : new int[] {-1, 1}) {
            for (int k = 0; k < 2; k++) {
                int x = side * (6 + k * 3);
                int z = 2 - k * 5;
                int height = 3 + k;
                map.column(x, z, 1, height, Paint.STONE);
                map.set(x, 2, z, "verdant_froglight[axis=y]");
                map.set(x, height, z, "chiseled_stone_bricks");
                map.set(x, height + 1, z, Paint.LANTERN);
            }
        }
    }

    /** The two who welcome everybody at the end of the bridge, turned to whoever arrives. */
    private void hosts(Scene scene) {
        String stand = "mossy_stone_brick";
        scene.host(
                new Frame(map, 8, 0, -9, Side.SOUTH),
                0,
                0,
                -32,
                stand,
                "legendy/herold",
                Set.of(),
                3.7,
                Scene.Errand.GAME_MENU,
                "",
                "Herold",
                "Wszystkie gry",
                "#ffe27a");
        scene.host(
                new Frame(map, -8, 0, -9, Side.SOUTH),
                0,
                0,
                32,
                stand,
                "legendy/kupiec",
                Set.of(),
                3.7,
                Scene.Errand.SHOP,
                "",
                "Kupiec",
                "Sklep mcoin",
                "#8ff0d0");
    }

    // ---- woods ------------------------------------------------------------

    private int soil(int x, int z, int highest) {
        return Math.min(highest, map.top(x, z));
    }

    private void woods() {
        int[][] oaks = {
            {41, 8, 6},
            {38, -24, 6},
            {28, -33, 5},
            {42, 20, 6},
            {-41, 24, 6},
            {-43, 17, 5},
            {6, -40, 5},
            {-8, -41, 6}
        };
        for (int[] tree : oaks) {
            Shapes.tree(map, tree[0], soil(tree[0], tree[1], 9), tree[1], tree[2], 3.3, "oak_log", Paint.ELF_LEAVES);
        }
        String cherry = Paint.leaves("cherry");
        Shapes.tree(map, 15, soil(15, -22, 9), -22, 5, 3.2, "cherry_log", cherry);
        Shapes.tree(map, -27, soil(-27, -35, 9), -35, 5, 3.2, "cherry_log", cherry);
        Shapes.tree(map, 46, soil(46, 4, 6), 4, 6, 3.6, "cherry_log", cherry);
        int[][] mushrooms = {{41, -19, 5}, {19, -22, 4}, {41, 14, 5}, {22, -30, 7}};
        for (int[] m : mushrooms) {
            int ground = soil(m[0], m[1], 9);
            boolean big = m[2] > 4;
            String cap = (m[0] & 3) != 1 ? "red_mushroom_block" : "brown_mushroom_block";
            Shapes.mushroom(map, m[0], ground, m[1], m[2], big ? 3 : 2, cap);
            map.setIfAir(m[0] + 1, ground + 1, m[1], "red_mushroom");
            if (big) {
                map.set(m[0], ground + m[2] - 1, m[1] + 1, Paint.HANGING_LANTERN);
            }
        }
    }

    /** Lanterns on bent posts around the meadow. */
    private void lamps() {
        for (int k = 0; k < 8; k++) {
            double angle = Math.PI * 2 * (k + .5) / 8;
            int x = (int) Math.round(Math.cos(angle) * 17.6);
            int z = (int) Math.round(MEADOW_Z + Math.sin(angle) * 17.6);
            if (Ways.distance(x, z) < 3 || z < -17) {
                continue;
            }
            Side inwards = Side.towards(-x, MEADOW_Z - z);
            map.column(x, z, 1, 3, "spruce_fence");
            map.set(x + inwards.dx, 3, z + inwards.dz, "spruce_fence");
            map.set(x + inwards.dx, 2, z + inwards.dz, Paint.HANGING_LANTERN);
        }
    }

    /** A low hedge along the edge, so nobody walks off by accident. */
    private void hedge() {
        for (int x = -BlockMap.REACH; x <= BlockMap.REACH; x++) {
            for (int z = -BlockMap.REACH; z <= BlockMap.REACH; z++) {
                double inland = inland(x, z);
                int top = map.top(x, z);
                boolean bare = GROUND.contains(map.get(x, top, z));
                if (bare && inland > .012 && inland <= .034) {
                    map.set(x, top + 1, z, Paint.OAK_LEAVES);
                }
            }
        }
    }
}
