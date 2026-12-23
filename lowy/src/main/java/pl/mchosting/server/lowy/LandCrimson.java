package pl.mchosting.server.lowy;

/** Las karmazynowy: a red cave of huge fungi with lava falling on both sides and a bastion full of gold. */
final class LandCrimson implements Land {

    private static final Noise NOISE = new Noise(1313);
    /** Pools of lava: x, z and radius; each is fed by a fall from the wall. */
    private static final double[][] POOLS = {{-22, 21, 5.5}, {22, 40, 5}, {-23, 68, 6}};

    private static final int KEEP_Z = 65;

    private static double pool(int x, int z) {
        double best = 99;
        for (double[] pool : POOLS) best = Math.min(best, Math.hypot(x - pool[0], (z - pool[1]) * .8) - pool[2]);
        return best + .7 * NOISE.at(x, z, 3);
    }

    @Override
    public int height(int x, int z) {
        double land = 1.7 + 1.7 * NOISE.at(x, z, 8);
        double side = Math.abs(x) - 15 - 3.5 * NOISE.at(x < 0 ? 0 : 60, z, 8);
        land += Noise.rise(side, 0, 7) * (7 + 4 * NOISE.at(x < 0 ? 300 : 400, z, 7))
                + (side > 1 ? 1.4 * NOISE.at(x, z, 3) : 0);
        double lava = pool(x, z);
        if (lava < 4) land = lava < 0 ? 1 : Noise.mix(3, land, Noise.rise(lava, 1, 4));
        if (x > 12 && Math.abs(z - KEEP_Z) < 13) land = Math.min(land, 2);
        if (z < 5) land = Math.min(land, Math.max(1, Math.abs(x) - 16));
        return (int) Math.round(Math.clamp(land, 0, Math.abs(x) <= LandCanvas.OPEN_SIDE ? 3 : 14));
    }

    @Override
    public String biome() {
        return "crimson_forest";
    }

    private static String rock(int x, int y, int z) {
        double spot = NOISE.at(x, y, z, 6);
        double vein = NOISE.at(x + 300, y, z, 3);
        if (vein > .66) return y > 14 ? "glowstone" : "nether_gold_ore";
        return spot > .42 ? "blackstone" : spot < -.5 ? "nether_wart_block" : vein < -.6 ? "magma_block" : "netherrack";
    }

    @Override
    public void draw(LandCanvas c) {
        c.ground(this, (x, y, z, depth, top) -> {
            if (pool(x, z) < 1.5) return "blackstone";
            if (depth > 0) return rock(x, y, z);
            return NOISE.at(x, z, 5) > .38
                    ? "netherrack"
                    : NOISE.at(x + 40, z, 4) > .5 ? "nether_wart_block" : "crimson_nylium";
        });
        c.walls((side, y, z) -> rock(side * LandCanvas.WALL, y, z));
        c.vault(
                (x, z) -> 32 - 13 * Math.pow(Math.abs(x) / 28.0, 3) + 4 * NOISE.at(x, z, 8) + 1.3 * NOISE.at(x, z, 3),
                (x, y, z, depth, top) -> rock(x, y, z));
        c.bulge(4.5, (x, y, z, depth, top) -> rock(x, y, z));
        c.gate(
                LandCanvas.Arch.square(20, 22, 8),
                LandCanvas.CEILING,
                "polished_blackstone_bricks",
                "shroomlight",
                "blackstone",
                "netherrack",
                "blackstone",
                "gilded_blackstone");
        for (double[] pool : POOLS) lava(c, pool);
        bastion(c);
        for (double[] tree : new double[][] {
            {-16, 12, 16, 6.5},
            {17, 15, 19, 7.5},
            {-18, 34, 21, 8},
            {17, 28, 15, 6},
            {-17, 51, 17, 7},
            {-15, 79, 19, 7.5},
            {25, 9, 12, 5},
            {-26, 45, 12, 5},
            {17, 82, 14, 5.5}
        }) {
            LandTrees.fungus(c, tree[0], tree[1], (int) tree[2], tree[3], "crimson_hyphae", "nether_wart_block");
        }
        c.hang(
                9,
                9,
                block -> block.equals("nether_wart_block") || block.equals("netherrack"),
                "weeping_vines_plant",
                "weeping_vines[age=25]");
        LandTrees.boulder(c, 9, 32, 2, "blackstone", "magma_block", "basalt");
        LandTrees.boulder(c, -9, 60, 1.8, "blackstone", "basalt");
        c.meadow(
                4,
                (x, z) -> NOISE.at(x, z, 6) > -.1,
                "crimson_roots",
                "crimson_roots",
                "crimson_roots",
                "crimson_fungus");
        c.meadow(30, (x, z) -> true, "crimson_fungus", "crimson_roots", "red_mushroom");
    }

    /** A pool with a rim of stone, and the fall that feeds it. */
    private static void lava(LandCanvas c, double[] pool) {
        int side = pool[0] < 0 ? -1 : 1;
        for (int x = (int) (pool[0] - pool[2] - 3); x <= pool[0] + pool[2] + 3; x++) {
            for (int z = (int) (pool[1] - pool[2] * 1.4 - 3); z <= pool[1] + pool[2] * 1.4 + 3; z++) {
                if (Math.abs(x) > LandCanvas.SIDE || pool(x, z) >= 0) continue;
                for (int y = 2; y <= c.top(x, z); y++) c.set(x, y, z, LandCanvas.AIR);
                c.set(x, 0, z, "blackstone");
                c.set(x, 1, z, "lava");
                // The bulging wall must not close the pool.
                for (int y = 2; y < 13; y++) if (Math.abs(x) < 26) c.set(x, y, z, LandCanvas.AIR);
            }
        }
        for (int z = (int) pool[1] - 2; z <= pool[1] + 2; z++) {
            for (int y = 2; y <= 19; y++) {
                c.set(side * 25, y, z, y == 19 ? "lava" : "lava[level=8]");
                for (int x = 26; x <= LandCanvas.SIDE; x++) c.set(side * x, y, z, y == 19 ? "lava" : "blackstone");
            }
            c.box(side * 26, 20, z, side * LandCanvas.SIDE, 21, z, LandCanvas.AIR);
        }
    }

    /** The corner of a bastion: thick walls with loopholes, chains, and gold behind the gate. */
    private static void bastion(LandCanvas c) {
        String[] wall = {
            "polished_blackstone_bricks", "blackstone", "cracked_polished_blackstone_bricks", "gilded_blackstone"
        };
        for (int z = KEEP_Z - 10; z <= KEEP_Z + 10; z++) {
            int along = Math.abs(z - KEEP_Z);
            boolean tower = along >= 7;
            int face = tower ? 14 : 16;
            double high = (tower ? 19 : 14) + 1.6 * c.noise.at(z, 9, 2.4) - (z > KEEP_Z + 6 ? 4 : 0);
            for (int x = face; x <= LandCanvas.SIDE; x++) {
                boolean edge = x == face || x == face + 1 || along == 10 || along == 7 && x < 21;
                for (int y = 1; y <= high; y++) {
                    boolean gate = along <= 2 && y <= 7 && y + along <= 8;
                    boolean hole = tower && along == 9 && x == face && (y == 7 || y == 13);
                    boolean battlement = y > high - 1 && (z + x) % 2 == 0;
                    boolean band = y % 7 == 6;
                    if (gate || hole || battlement || !edge && !tower) c.set(x, y, z, LandCanvas.AIR);
                    else c.set(x, y, z, band ? "chiseled_polished_blackstone" : c.pickAt(x, y, z, wall));
                }
            }
        }
        // The treasure.
        for (int x = 20; x <= 26; x++) {
            for (int z = KEEP_Z - 4; z <= KEEP_Z + 4; z++) {
                double heap = 3.4 - Math.hypot(x - 24, z - KEEP_Z) * .75 + .8 * c.noise.at(x, z, 2);
                for (int y = 1; y <= heap; y++)
                    c.set(x, y + 1, z, c.noise.grain(x, y, z) < .3 ? "raw_gold_block" : "gold_block");
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            c.set(18, 2, KEEP_Z + side * 3, "chest[facing=west]");
            c.box(15, 9, KEEP_Z + side * 4, 15, 12, KEEP_Z + side * 4, "iron_chain");
            c.set(15, 8, KEEP_Z + side * 4, "lantern[hanging=true]");
            c.set(15, 13, KEEP_Z + side * 4, "polished_blackstone_bricks");
        }
    }
}
