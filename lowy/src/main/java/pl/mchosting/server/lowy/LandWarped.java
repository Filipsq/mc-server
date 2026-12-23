package pl.mchosting.server.lowy;

/** Las wypaczony: blue fungi and vines that grow upwards, a bridge of a fortress and a portal as high as the cave. */
final class LandWarped implements Land {

    private static final Noise NOISE = new Noise(1414);
    private static final int BRIDGE_Z = 27;
    private static final int PORTAL_Z = 60;

    private static double path(double z) {
        return 5 * Math.sin(z / 10.0 + .5);
    }

    @Override
    public int height(int x, int z) {
        double land = 1.6 + 1.8 * NOISE.at(x, z, 7);
        double side = Math.abs(x) - 16 - 3 * NOISE.at(x < 0 ? 0 : 60, z, 9);
        // Ledges like mushrooms on a trunk, one over the other.
        land += 4 * Noise.rise(side, 0, 1.2) + 4 * Noise.rise(side, 4.2, 5.4) + 3 * Noise.rise(side, 8.4, 9.4);
        land = Math.min(land, Math.max(1, (Math.abs(x - path(z)) - 1.5) * .9));
        if (Math.abs(z - PORTAL_Z) < 5) land = Math.min(land, 2);
        if (z < 5) land = Math.min(land, Math.max(1, Math.abs(x) - 16));
        return (int) Math.round(Math.clamp(land, 0, Math.abs(x) <= LandCanvas.OPEN_SIDE ? 3 : 13));
    }

    @Override
    public String biome() {
        return "warped_forest";
    }

    private static String rock(int x, int y, int z) {
        double spot = NOISE.at(x, y, z, 6);
        double vein = NOISE.at(x + 300, y, z, 3);
        if (vein > .66) return y > 14 ? "glowstone" : "nether_quartz_ore";
        return spot > .3 ? "warped_wart_block" : spot < -.45 ? "blackstone" : vein < -.6 ? "basalt" : "netherrack";
    }

    @Override
    public void draw(LandCanvas c) {
        c.ground(this, (x, y, z, depth, top) -> {
            if (depth > 0) return c.slope(x, z) > 2 && NOISE.at(x, y, z, 4) > -.1 ? "warped_wart_block" : rock(x, y, z);
            return NOISE.at(x, z, 5) > .45 ? "netherrack" : "warped_nylium";
        });
        c.walls((side, y, z) -> rock(side * LandCanvas.WALL, y, z));
        c.vault(
                (x, z) -> 33 - 12 * Math.pow(Math.abs(x) / 28.0, 3) + 4 * NOISE.at(x, z, 9) + 1.2 * NOISE.at(x, z, 3),
                (x, y, z, depth, top) -> rock(x, y, z));
        c.bulge(4, (x, y, z, depth, top) -> rock(x, y, z));
        c.gate(
                LandCanvas.Arch.round(20, 6, 23),
                LandCanvas.CEILING,
                "warped_hyphae",
                "shroomlight",
                "warped_wart_block",
                "netherrack",
                "warped_wart_block",
                "warped_planks");
        c.trail(LandWarped::path, 1.7, "soul_soil", "soul_sand", "blackstone");
        bridge(c);
        portal(c);
        for (double[] tree : new double[][] {
            {-17, 13, 18, 7},
            {19, 12, 13, 5.5},
            {17, 42, 20, 8},
            {-18, 43, 17, 7},
            {-24, 52, 12, 5},
            {25, 51, 13, 5},
            {-17, 74, 20, 8},
            {18, 77, 17, 7},
            {25, 68, 11, 4.5}
        }) {
            LandTrees.fungus(c, tree[0], tree[1], (int) tree[2], tree[3], "warped_hyphae", "warped_wart_block");
        }
        for (int i = 0; i < 60; i++) {
            int x = (i % 2 == 0 ? -1 : 1) * (12 + c.random.nextInt(16));
            int z = 5 + c.random.nextInt(77);
            int y = c.top(x, z);
            int high = 3 + c.random.nextInt(9);
            if (c.get(x, y + 1, z) != null) continue;
            for (int h = 1; h <= high && c.get(x, y + h, z) == null; h++)
                c.set(x, y + h, z, h == high ? "twisting_vines[age=25]" : "twisting_vines_plant");
        }
        for (int[] lamp : new int[][] {{-8, 12}, {8, 38}, {-9, 50}, {9, 73}}) {
            int y = c.top(lamp[0], lamp[1]);
            c.box(lamp[0], y + 1, lamp[1], lamp[0], y + 2, lamp[1], "warped_fence");
            c.set(lamp[0], y + 3, lamp[1], "soul_lantern");
        }
        c.meadow(
                3,
                (x, z) -> NOISE.at(x, z, 6) > -.05,
                "warped_roots",
                "nether_sprouts",
                "nether_sprouts",
                "warped_fungus");
        c.meadow(16, (x, z) -> true, "nether_sprouts", "warped_fungus", "warped_roots");
    }

    /** A piece of a fortress: a bridge of dark bricks high over the way, on arches. */
    private static void bridge(LandCanvas c) {
        for (int x = -LandCanvas.SIDE; x <= LandCanvas.SIDE; x++) {
            int far = Math.abs(x);
            for (int z = BRIDGE_Z - 3; z <= BRIDGE_Z + 3; z++) {
                boolean edge = Math.abs(z - BRIDGE_Z) == 3;
                c.set(x, 18, z, "nether_bricks");
                c.set(x, 17, z, "nether_bricks");
                if (edge) c.set(x, 19, z, x % 6 == 0 ? "chiseled_nether_bricks" : "nether_brick_fence");
                if (edge && x % 6 == 0)
                    c.set(x, 20, z, x % 12 == 0 ? "soul_lantern" : "nether_brick_slab[type=bottom]");
                // Between the pillars the arches get lower towards them.
                double under =
                        far < 13 ? 16.5 - 0 : 6 + 10 * Math.sqrt(Math.max(0, 1 - LandCanvas.square((far - 21) / 6.0)));
                boolean pillar = far >= 12 && far <= 15 || far >= 27;
                for (int y = c.top(x, z); y < 17; y++) {
                    if (pillar || far > 15 && y > under)
                        c.set(
                                x,
                                y,
                                z,
                                c.pickAt(
                                        x,
                                        y,
                                        z,
                                        "nether_bricks",
                                        "nether_bricks",
                                        "cracked_nether_bricks",
                                        "red_nether_bricks"));
                }
            }
        }
        for (int x = -11; x <= 11; x++) {
            for (int dz = -2; dz <= 2; dz += 4) if (Math.abs(x) > 8) c.set(x, 16, BRIDGE_Z + dz, "nether_bricks");
        }
    }

    /** A frame of obsidian around the way; its film has torn open in the middle. */
    private static void portal(LandCanvas c) {
        for (int x = -17; x <= 17; x++) {
            for (int y = -1; y <= 26; y++) {
                int far = Math.abs(x);
                boolean frame = far >= 14 && far <= 16 || y >= 22 && y <= 24 && far <= 16;
                boolean broken = y > 17 && x > 6 && c.noise.at(x, y, 3) + (x + y - 36) * .06 > .1;
                if (frame && !broken) {
                    for (int dz = -1; dz <= 1; dz++)
                        c.set(
                                x,
                                y,
                                PORTAL_Z + dz,
                                c.noise.at(x, y, dz + 60, 2.6) > .25 ? "crying_obsidian" : "obsidian");
                } else if (!frame && far < 14 && y > 0 && y < 22) {
                    double torn = Math.hypot(x / 11.5, (y - 9) / 8.5) + .2 * c.noise.at(x, y, 2.5);
                    if (torn > 1.12)
                        c.set(x, y, PORTAL_Z, torn > 1.3 ? "purple_stained_glass" : "magenta_stained_glass");
                }
            }
        }
        // Rubble and the corruption around it.
        for (int i = 0; i < 40; i++) {
            int x = c.random.nextInt(43) - 21;
            int z = PORTAL_Z - 5 + c.random.nextInt(11);
            if (Math.abs(x) < 8 || c.get(x, c.top(x, z) + 1, z) != null) continue;
            c.pave(x, z, c.pick("magma_block", "crying_obsidian", "netherrack", "blackstone"));
            if (i % 3 == 0) c.set(x, c.top(x, z) + 1, z, c.pick("obsidian", "crying_obsidian", "gold_block"));
        }
    }
}
