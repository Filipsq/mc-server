package pl.mchosting.server.lowy;

/** Dżungla: a river falls from a cliff and runs across the way, past a temple of steps and under a rope bridge. */
final class LandJungle implements Land {

    private static final Noise NOISE = new Noise(505);
    /** The middle of the river: x, z. */
    private static final double[][] RIVER = {
        {26, 0, 17}, {17, 0, 20}, {6, 0, 27}, {-7, 0, 33}, {-17, 0, 44}, {-30, 0, 47}
    };

    private static final int TEMPLE_X = -24;
    private static final int TEMPLE_Z = 65;
    private static final int STEPS = 6;

    /** Blocks from the middle of the river. */
    private static double river(int x, int z) {
        double best = 99;
        for (double t = 0; t <= 1; t += .02) {
            double[] at = LandCanvas.along(RIVER, t);
            best = Math.min(best, Math.hypot(x - at[0], z - at[2]));
        }
        return best + .8 * NOISE.at(x, z, 5);
    }

    @Override
    public int height(int x, int z) {
        double land = 2 + 1.7 * NOISE.at(x, z, 9);
        double side = Math.abs(x) - 17 - 4 * NOISE.at(x < 0 ? 0 : 60, z, 10);
        land += Noise.rise(side, 0, 7) * (11 + 5 * NOISE.at(x < 0 ? 300 : 400, z, 9) + 2 * NOISE.at(x, z, 4));
        // The cliff the water falls from.
        double cliff = 1 - Noise.rise(Math.abs(z - 17), 5, 13);
        if (x > 23) land = Noise.mix(land, 19, cliff);
        double water = river(x, z);
        if (x <= 23) land = Math.min(land, Math.max(0, (water - 4) * .8));
        if (Math.abs(x - TEMPLE_X) < 14 && Math.abs(z - TEMPLE_Z) < 14) land = Math.min(land, 2);
        if (z < 5) land = Math.min(land, Math.max(1, Math.abs(x) - 16));
        return (int) Math.round(Math.abs(x) <= LandCanvas.OPEN_SIDE ? Math.min(land, 3) : land);
    }

    @Override
    public String biome() {
        return "jungle";
    }

    @Override
    public void draw(LandCanvas c) {
        c.ground(this, (x, y, z, depth, top) -> {
            double spot = NOISE.at(x, y, z, 5);
            if (c.slope(x, z) > 2) return spot > .2 ? "mossy_cobblestone" : spot > -.2 ? "stone" : "moss_block";
            if (depth > 2) return "stone";
            if (c.slope(x, z) > 0) return spot > .4 ? "mossy_cobblestone" : "moss_block";
            if (depth > 0) return "dirt";
            return spot > .4 ? "podzol" : spot > .1 ? "moss_block" : "grass_block";
        });
        c.walls((side, y, z) -> {
            if (y <= c.top(side * LandCanvas.SIDE, z)) return y % 5 == 0 ? "mossy_cobblestone" : "stone";
            double gap = c.noise.at(side * 40, y, z, 5) + (y - 21) * .06;
            return gap > .25 ? LandCanvas.SKY : Math.floorMod(z, 9) == 4 ? "jungle_log" : "jungle_leaves";
        });
        c.ceiling((x, y, z) -> LandCanvas.SKY);
        c.gate(
                LandCanvas.Arch.square(20, 19, 7),
                24,
                "mossy_stone_bricks",
                "verdant_froglight",
                "moss_block",
                "mossy_cobblestone",
                "jungle_leaves",
                "mossy_stone_bricks");
        water(c);
        temple(c);
        LandTrees.giant(c, -18, 14, 23, 2.4, 7, .6, 9, "jungle_log", "jungle_wood", "jungle_leaves");
        LandTrees.giant(c, 18.5, 39, 25, 2.6, 8, .6, 9.5, "jungle_log", "jungle_wood", "jungle_leaves");
        LandTrees.giant(c, -19, 36, 24, 2.3, 7, .62, 8.5, "jungle_log", "jungle_wood", "jungle_leaves");
        LandTrees.giant(c, 18, 74, 24, 2.5, 7, .6, 9.5, "jungle_log", "jungle_wood", "jungle_leaves");
        LandHouses.ropeBridge(c, -17, 18, 16, 17, 37, 3, 1.9, "jungle");
        head(c, 17, 56);
        bamboo(c);
        for (int i = 0; i < 30; i++) {
            LandTrees.bush(
                    c,
                    (i % 2 == 0 ? -1 : 1) * (12 + c.random.nextInt(15)),
                    5 + c.random.nextInt(76),
                    c.random(1.1, 2.4),
                    i % 4 == 0 ? "flowering_azalea_leaves" : "jungle_leaves");
        }
        c.hang(9, 8, block -> block.equals("jungle_leaves"), "vine[north=true]", "vine[north=true]");
        c.hang(11, 6, block -> block.equals("jungle_leaves"), "vine[east=true]", "vine[east=true]");
        c.meadow(3, (x, z) -> NOISE.at(x, z, 6) > .1, "fern", "large_fern", "short_grass", "tall_grass");
        c.meadow(18, (x, z) -> river(x, z) > 5, "melon", "blue_orchid", "allium", "fern", "pink_tulip", "bush");
    }

    private static void water(LandCanvas c) {
        for (int x = -LandCanvas.SIDE; x <= LandCanvas.SIDE; x++) {
            for (int z = 3; z < LandCanvas.DEPTH; z++) {
                double far = river(x, z);
                double pool = Math.hypot(x - 19, z - 18) + .8 * NOISE.at(x, z, 4);
                if ((far < 3.4 || pool < 6) && c.top(x, z) <= 1) {
                    for (int y = 1; y <= c.top(x, z); y++) c.set(x, y, z, LandCanvas.AIR);
                    c.set(x, 0, z, "water");
                    c.set(x, -1, z, "mud");
                } else if ((far < 5 || pool < 7.5) && c.top(x, z) < 3) {
                    c.pave(x, z, c.pickAt(x, 0, z, "mud", "gravel", "moss_block"));
                }
            }
        }
        // The fall: a sheet of water over the edge of the cliff.
        for (int z = 13; z <= 21; z++) {
            boolean stone = z == 15 || z == 19;
            int edge = 23 - (stone ? 1 : 0);
            int top = c.top(26, z);
            for (int y = 0; y <= top; y++)
                c.set(edge, y, z, stone && y < top - 2 ? "mossy_cobblestone" : y == top ? "water" : "water[level=8]");
            for (int x = edge + 1; x <= LandCanvas.SIDE; x++) c.set(x, top, z, "water");
        }
        for (int i = 0; i < 26; i++) {
            int x = c.random.nextInt(40) - 24;
            int z = 14 + c.random.nextInt(34);
            if ("water".equals(c.get(x, 0, z)) && Math.hypot(x - 21, z - 17) > 6) c.set(x, 1, z, "lily_pad");
        }
    }

    /** Terraces with a flight of steps to a small temple, half in the hill behind it. */
    private static void temple(LandCanvas c) {
        String[] wall = {"mossy_stone_bricks", "stone_bricks", "mossy_cobblestone", "cracked_stone_bricks"};
        for (int step = 0; step < STEPS; step++) {
            int half = 12 - step * 2;
            for (int x = TEMPLE_X - half; x <= TEMPLE_X + half; x++) {
                for (int z = TEMPLE_Z - half; z <= TEMPLE_Z + half; z++) {
                    boolean rim = x == TEMPLE_X + half || Math.abs(z - TEMPLE_Z) == half;
                    if (x < -LandCanvas.SIDE
                            || !rim
                                    && step < STEPS - 1
                                    && half > 2
                                    && x < TEMPLE_X + half - 2
                                    && Math.abs(z - TEMPLE_Z) < half - 2) continue;
                    for (int y = step * 2; y <= step * 2 + 2; y++) c.set(x, y + 1, z, c.pickAt(x, y, z, wall));
                    if (rim && c.noise.grain(x, step, z) < .1) c.set(x, step * 2 + 4, z, "jungle_leaves");
                }
            }
            // The steps: two for every terrace.
            for (int z = TEMPLE_Z - 2; z <= TEMPLE_Z + 2; z++) {
                for (int i = 0; i < 2; i++) {
                    int x = TEMPLE_X + half + 1 - i;
                    int y = step * 2 + 1 + i;
                    for (int below = 0; below < y; below++) c.set(x, below, z, "stone_bricks");
                    c.set(
                            x,
                            y,
                            z,
                            Math.abs(z - TEMPLE_Z) == 2 ? "chiseled_stone_bricks" : "stone_brick_stairs[facing=west]");
                }
            }
        }
        int y = STEPS * 2 + 2;
        for (int x = TEMPLE_X - 3; x <= TEMPLE_X + 2; x++) {
            for (int z = TEMPLE_Z - 3; z <= TEMPLE_Z + 3; z++) {
                boolean post = (x == TEMPLE_X + 2 || x == TEMPLE_X - 3)
                        && (Math.abs(z - TEMPLE_Z) == 3 || Math.abs(z - TEMPLE_Z) == 1);
                for (int h = 0; h < 4; h++) c.set(x, y + h, z, post ? "chiseled_stone_bricks" : LandCanvas.AIR);
                c.set(x, y - 1, z, "mossy_stone_bricks");
                c.set(x, y + 4, z, c.pickAt(x, y, z, wall));
                if (Math.abs(z - TEMPLE_Z) < 3) c.set(x, y + 5, z, c.pickAt(x, y, z, wall));
                if (Math.abs(z - TEMPLE_Z) < 2) c.set(x, y + 6, z, "mossy_stone_bricks");
            }
        }
        c.set(TEMPLE_X, y, TEMPLE_Z, "gold_block");
        c.set(TEMPLE_X, y + 1, TEMPLE_Z, "emerald_block");
        c.set(TEMPLE_X, y + 2, TEMPLE_Z, "gold_block");
        c.set(TEMPLE_X + 10, 3, TEMPLE_Z - 4, "soul_lantern");
        c.set(TEMPLE_X + 10, 3, TEMPLE_Z + 4, "soul_lantern");
    }

    /** A stone head that has been here longer than the trees. */
    private static void head(LandCanvas c, int x, int z) {
        int y = c.top(x, z);
        c.blob(x + 1, y + 4.5, z, 4.2, 5.4, 4, .25, "mossy_cobblestone", "stone", "cobblestone", "moss_block");
        int face = x - 3;
        for (int dz = -3; dz <= 3; dz++) {
            c.box(face, y + 2, z + dz, x, y + 8, z + dz, Math.abs(dz) == 3 ? "mossy_cobblestone" : "stone");
        }
        c.box(face - 1, y + 3, z, face - 1, y + 6, z, "stone");
        c.box(face - 1, y + 3, z - 1, face - 1, y + 3, z + 1, "stone_stairs[facing=east]");
        for (int side = -1; side <= 1; side += 2) {
            c.set(face, y + 6, z + side * 2, "verdant_froglight");
            c.set(face - 1, y + 7, z + side * 2, "stone_slab[type=bottom]");
        }
        c.box(face, y + 2, z - 1, face, y + 2, z + 1, "blackstone");
        c.box(face, y + 9, z - 2, x + 2, y + 9, z + 2, "moss_block");
    }

    private static void bamboo(LandCanvas c) {
        for (int[] clump : new int[][] {{14, 48}, {-14, 22}, {22, 64}, {-14, 82}, {15, 81}}) {
            for (int i = 0; i < 26; i++) {
                int x = clump[0] + (int) Math.round(c.random.nextGaussian() * 1.9);
                int z = clump[1] + (int) Math.round(c.random.nextGaussian() * 1.9);
                if (Math.abs(x) <= LandCanvas.OPEN_SIDE
                        || z < 4
                        || z >= LandCanvas.DEPTH
                        || c.get(x, c.top(x, z) + 1, z) != null) continue;
                int high = 7 + c.random.nextInt(8);
                for (int h = 1; h <= high; h++) {
                    String leaves = h == high || h == high - 1 ? "large" : h == high - 2 ? "small" : "none";
                    c.set(x, c.top(x, z) + h, z, "bamboo[age=1,leaves=" + leaves + "]");
                }
            }
        }
    }
}
