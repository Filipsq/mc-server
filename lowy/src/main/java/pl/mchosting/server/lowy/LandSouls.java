package pl.mchosting.server.lowy;

/** Dolina dusz: hunters walk in through the mouth of a skull and on between the ribs of the giant it belonged to. */
final class LandSouls implements Land {

    private static final Noise NOISE = new Noise(1515);
    private static final int FIRST_RIB = 13;
    private static final int LAST_RIB = 67;

    /** The spine bends over the valley: its x at a place along it. */
    private static double spine(double z) {
        return 3.4 * Math.sin(z / 13.0);
    }

    @Override
    public int height(int x, int z) {
        double land = 1.6 + 1.9 * NOISE.at(x, z, 10);
        double side = Math.abs(x) - 18 - 3 * NOISE.at(x < 0 ? 0 : 60, z, 9);
        land += Noise.rise(side, 0, 9) * (8 + 4 * NOISE.at(x < 0 ? 300 : 400, z, 9));
        if (z < 5) land = Math.min(land, Math.max(1, Math.abs(x) - 17));
        return (int) Math.round(Math.clamp(land, 0, Math.abs(x) <= LandCanvas.OPEN_SIDE ? 3 : 13));
    }

    @Override
    public String biome() {
        return "soul_sand_valley";
    }

    private static String rock(int x, int y, int z) {
        double spot = NOISE.at(x, y, z, 7);
        double vein = NOISE.at(x + 300, y, z, 3);
        if (vein > .68 && y > 12) return "crying_obsidian";
        return spot > .25 ? "blackstone" : spot > -.15 ? "basalt" : spot > -.45 ? "smooth_basalt" : "deepslate";
    }

    @Override
    public void draw(LandCanvas c) {
        c.ground(this, (x, y, z, depth, top) -> {
            double spot = NOISE.at(x, y, z, 5);
            if (depth > 1) return top > 6 ? rock(x, y, z) : "soul_soil";
            return spot > .1 ? "soul_sand" : spot > -.5 ? "soul_soil" : "gravel";
        });
        c.walls((side, y, z) -> rock(side * LandCanvas.WALL, y, z));
        c.vault(
                (x, z) -> 34.5 - 14 * Math.pow(Math.abs(x) / 28.0, 3.4) + 3 * NOISE.at(x, z, 9),
                (x, y, z, depth, top) -> rock(x, y, z));
        c.bulge(4, (x, y, z, depth, top) -> rock(x, y, z));
        mouth(c);
        LandHouses.cave(c, "blackstone", "basalt", "smooth_basalt", "soul_soil");
        skeleton(c);
        for (int[] cluster : new int[][] {
            {-21, 9, 15},
            {21, 12, 12},
            {-23, 28, 19},
            {23, 24, 16},
            {-21, 47, 14},
            {-24, 62, 18},
            {22, 60, 17},
            {19, 76, 21},
            {-19, 77, 17}
        }) columns(c, cluster[0], cluster[1], cluster[2]);
        for (int i = 0; i < 60; i++) {
            int x = (i % 2 == 0 ? -1 : 1) * (14 + c.random.nextInt(12));
            int z = 5 + c.random.nextInt(77);
            if (c.nearMachine(x, z) || c.get(x, c.top(x, z) + 1, z) != null) continue;
            c.pave(x, z, "soul_soil");
            c.set(x, c.top(x, z) + 1, z, "soul_fire");
        }
        for (int i = 0; i < 16; i++) {
            int x = c.random.nextInt(25) - 12;
            int z = 6 + c.random.nextInt(75);
            c.plant(x, z, c.random.nextBoolean() ? "bone_block[axis=x]" : "bone_block[axis=z]");
        }
        for (int[] lamp : new int[][] {{8, 20}, {-9, 38}, {9, 56}, {-8, 74}}) {
            int y = c.top(lamp[0], lamp[1]);
            c.box(lamp[0], y + 1, lamp[1], lamp[0], y + 2, lamp[1], "polished_blackstone_wall");
            c.set(lamp[0], y + 3, lamp[1], "soul_lantern");
        }
        c.hang(30, 6, block -> block.contains("basalt") || block.equals("blackstone"), "basalt", "basalt");
        c.meadow(22, (x, z) -> true, "nether_sprouts", "warped_roots", "crimson_roots");
        c.meadow(40, (x, z) -> true, "soul_torch", "wither_rose");
    }

    /** The gate is a face: eyes that glow, a hole for a nose and teeth over the way. */
    private static void mouth(LandCanvas c) {
        LandCanvas.Arch arch = LandCanvas.Arch.round(19, 9, 20);
        c.gate(
                arch,
                LandCanvas.CEILING,
                "bone_block",
                "bone_block",
                "bone_block",
                "bone_block",
                "calcite",
                "bone_block");
        for (int x = -LandCanvas.SIDE; x <= LandCanvas.SIDE; x++) {
            for (int y = 1; y < LandCanvas.CEILING; y++) {
                double eye = Math.hypot((Math.abs(x) - 10) / 1.15, y - 27 + (Math.abs(x) - 10) * .18);
                double nose = Math.abs(x) * 1.3 + Math.max(0, y - 22) * .55;
                // The skull ends at the cheeks; behind it is the dark rock of the valley.
                double skull = Math.hypot(x / 25.0, (y - 21) / 17.0);
                if (skull > 1 + .05 * c.noise.at(x, y, 3) && y > 6 || Math.abs(x) > 25) {
                    for (int z = 0; z < 3; z++) if (c.get(x, y, z) != null) c.set(x, y, z, rock(x, y, z));
                }
                if (eye < 4.6) {
                    c.set(x, y, 0, eye > 3.7 ? "smooth_basalt" : LandCanvas.AIR);
                    c.set(x, y, 1, eye < 1.6 ? "sea_lantern" : eye < 2.8 ? "light_blue_concrete" : "black_concrete");
                } else if (nose < 2.6 && y >= 21 && y <= 24) {
                    c.set(x, y, 0, LandCanvas.AIR);
                    c.set(x, y, 1, "black_concrete");
                }
            }
        }
        // Teeth hang from the upper jaw, only where they stay out of the way.
        for (int x = -18; x <= 18; x++) {
            if (Math.floorMod(x, 4) == 3) continue;
            int top = 1;
            while (top < 30 && arch.at(top) > Math.abs(x)) top++;
            int length = Math.abs(x) > 12 ? 4 : 3;
            for (int i = 1; i <= length; i++)
                c.set(
                        x,
                        top - i,
                        0,
                        i == length && Math.floorMod(x, 4) != 1 ? "smooth_quartz_slab[type=top]" : "smooth_quartz");
        }
    }

    private static void skeleton(LandCanvas c) {
        String[] bone = {"bone_block", "bone_block", "calcite"};
        for (double z = FIRST_RIB - 3; z <= LAST_RIB + 9; z += .5) {
            double tail = Noise.rise(z, LAST_RIB - 8, LAST_RIB + 9);
            double y = 26 - 5 * tail;
            c.ball(spine(z), y, z, 1.7 - tail * .8, "bone_block[axis=z]");
            if (Math.floorMod((int) (z * 2), 6) == 0) {
                c.box(
                        (int) Math.round(spine(z)),
                        (int) y + 2,
                        (int) z,
                        (int) Math.round(spine(z)),
                        (int) y + 4 - (int) (2 * tail),
                        (int) z,
                        "bone_block");
            }
        }
        int number = 0;
        for (int z = FIRST_RIB; z <= LAST_RIB; z += 6) {
            double size = 1 - .35 * Noise.rise(z, 45, LAST_RIB);
            for (int side = -1; side <= 1; side += 2) {
                number++;
                double middle = spine(z);
                double[][] rib = {
                    {middle, 26, z},
                    {middle + side * 9 * size, 25.5, z + 1},
                    {side * (17.5 * size + 1), 18, z + 2},
                    {side * (18.5 * size + .5), 9, z + 3},
                    {side * (15.5 * size + 1.5), 1, z + 3.5}
                };
                // Some ribs have broken off half way, also those that would stand before the machine.
                boolean before = side == c.machine && Math.abs(z + 2.5 - Lands.MACHINE_Z) < 6;
                double end = before || number % 5 == 3 ? .52 : number % 7 == 5 ? .7 : 1;
                for (double t = 0; t <= end; t += .006) {
                    double[] at = LandCanvas.along(rib, t);
                    c.ball(at[0], at[1], at[2], 1.35 - .5 * t, bone);
                }
                if (end < 1)
                    c.line(new double[] {side * 14, 1.5, z - 1}, new double[] {side * 19, 2.5, z + 4}, .9, .5, bone);
            }
        }
    }

    /** Basalt that has cooled into pillars of different heights. */
    private static void columns(LandCanvas c, int x, int z, int height) {
        for (int i = 0; i < 16; i++) {
            double angle = i * 2.4;
            double far = Math.sqrt(i) * 1.15;
            int px = (int) Math.round(x + Math.cos(angle) * far);
            int pz = (int) Math.round(z + Math.sin(angle) * far);
            if (Math.abs(px) > LandCanvas.SIDE || pz < 4 || pz >= LandCanvas.DEPTH) continue;
            int high = (int) (height * (1 - far * .17) * c.random(.75, 1.05));
            for (int y = c.top(px, pz); y <= high; y++) c.set(px, y, pz, y == high ? "polished_basalt" : "basalt");
        }
    }
}
