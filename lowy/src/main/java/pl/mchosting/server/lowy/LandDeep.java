package pl.mchosting.server.lowy;

/** Głębiny: a sunken city under glass; the sea stands behind the walls and over the roof. */
final class LandDeep implements Land {

    private static final Noise NOISE = new Noise(1212);
    private static final int RING_Z = 58;
    private static final String[] CORALS = {"tube", "brain", "bubble", "fire", "horn"};

    @Override
    public int height(int x, int z) {
        double land = 1.5 + 1.3 * NOISE.at(x, z, 9);
        double side = Math.abs(x) - 17 - 3 * NOISE.at(x < 0 ? 0 : 60, z, 8);
        land += Noise.rise(side, 0, 8) * (3.5 + 3 * NOISE.at(x < 0 ? 300 : 400, z, 7));
        if (z < 5) land = Math.min(land, 1);
        return (int) Math.round(Math.clamp(land, 0, Math.abs(x) <= LandCanvas.OPEN_SIDE ? 3 : 8));
    }

    @Override
    public String biome() {
        return "warm_ocean";
    }

    /** Dark growth creeps in from the far end of the city. */
    private static boolean sculk(int x, int z) {
        return (z - 72) / 9.0 + 1.5 * NOISE.at(x, z, 5) > .3;
    }

    @Override
    public void draw(LandCanvas c) {
        c.ground(this, (x, y, z, depth, top) -> {
            if (sculk(x, z)) return depth == 0 ? "sculk" : "deepslate";
            double spot = NOISE.at(x, z, 5);
            if (Math.abs(x) < 6 + 2 * NOISE.at(z, 7, 5) && depth == 0)
                return c.pickAt(x, y, z, "prismarine_bricks", "prismarine", "dark_prismarine", "sand");
            if (depth > 1) return "sandstone";
            return spot > .4 ? "gravel" : spot < -.45 ? "clay" : "sand";
        });
        sea(c);
        c.gate(
                LandCanvas.Arch.round(20, 9, 26),
                LandCanvas.CEILING,
                "prismarine_bricks",
                "sea_lantern",
                "dark_prismarine",
                "prismarine",
                "prismarine_bricks",
                "dark_prismarine");
        LandHouses.cave(c, "dark_prismarine", "prismarine", "prismarine_bricks", "deepslate_bricks");
        for (int i = 0; i < 4; i++) arcade(c, 12 + i * 11);
        ring(c);
        LandHouses.ship(
                c,
                -19,
                1,
                70,
                -.5,
                -.42,
                23,
                new LandHouses.Ship("dark_oak_planks", "stripped_dark_oak_log", "spruce_planks", "gray_wool", .3));
        dome(c, 19, 74);
        for (int i = 0; i < 46; i++) {
            int x = (i % 2 == 0 ? -1 : 1) * (12 + c.random.nextInt(16));
            int z = 5 + c.random.nextInt(66);
            if (c.nearMachine(x, z) && Math.abs(x) > 18 || c.get(x, c.top(x, z) + 1, z) != null) continue;
            coral(c, x, z, CORALS[c.random.nextInt(CORALS.length)], 2 + c.random.nextInt(5));
        }
        LandTrees.boulder(c, 9, 20, 1.8, "prismarine", "mossy_cobblestone");
        LandTrees.boulder(c, -9, 34, 2, "prismarine", "stone");
        for (String kind : CORALS)
            c.meadow(
                    60,
                    (x, z) -> !sculk(x, z),
                    kind + "_coral[waterlogged=false]",
                    kind + "_coral_fan[waterlogged=false]");
        c.meadow(
                40,
                (x, z) -> !sculk(x, z),
                "sea_pickle[pickles=3,waterlogged=false]",
                "sea_pickle[pickles=2,waterlogged=false]");
    }

    /** Glass between ribs of stone, and behind it water that gets darker towards the bottom. */
    private static void sea(LandCanvas c) {
        c.walls((side, y, z) -> {
            if (y <= c.top(side * LandCanvas.SIDE, z)) return "prismarine";
            return z % 11 == 1 || y % 12 == 0 ? "dark_prismarine" : "light_blue_stained_glass";
        });
        c.ceiling((x, y, z) -> z % 11 == 1 || Math.abs(x) == 14 || Math.abs(x) == LandCanvas.WALL
                ? "dark_prismarine"
                : "light_blue_stained_glass");
        for (int z = 0; z < LandCanvas.DEPTH; z++) {
            for (int side = -1; side <= 1; side += 2) {
                for (int y = 0; y <= LandCanvas.CEILING; y++) {
                    c.set(side * (LandCanvas.WALL + 1), y, z, "water");
                    double deep = y + 3 * NOISE.at(side * 50, y, z, 6);
                    c.set(
                            side * (LandCanvas.WALL + 2),
                            y,
                            z,
                            deep < 11 ? "blue_concrete" : deep < 23 ? "cyan_concrete" : "light_blue_concrete");
                }
            }
            for (int x = -LandCanvas.WALL; x <= LandCanvas.WALL; x++) c.set(x, LandCanvas.CEILING + 1, z, "water");
        }
    }

    /** Two columns and the arch they once carried over the street. */
    private static void arcade(LandCanvas c, int z) {
        int gap = (int) (c.noise.grain(z, 1, 1) * 9) - 4;
        for (int side = -1; side <= 1; side += 2) {
            for (int x = 13; x <= 15; x++) {
                for (int dz = -1; dz <= 1; dz++) {
                    boolean corner = x != 14 && dz != 0;
                    for (int y = c.top(side * x, z + dz); y <= 15; y++) {
                        boolean wide = y > 13 || y < c.top(side * 14, z) + 3;
                        if (!corner || wide)
                            c.set(
                                    side * x,
                                    y,
                                    z + dz,
                                    wide
                                            ? "prismarine_bricks"
                                            : c.pickAt(x, y, dz, "quartz_pillar", "quartz_pillar", "prismarine"));
                    }
                }
            }
        }
        for (int x = -15; x <= 15; x++) {
            double bow = 15.4 + 6.5 * Math.sqrt(Math.max(0, 1 - LandCanvas.square(x / 14.6)));
            boolean broken = z % 2 == 0 && Math.abs(x - gap) < 3 + c.noise.grain(x, 2, z);
            if (broken) continue;
            for (int y = (int) bow; y <= bow + 1.9; y++) {
                for (int dz = -1; dz <= 1; dz++)
                    c.set(
                            x,
                            y,
                            z + dz,
                            x % 7 == 0 && dz == -1
                                    ? "sea_lantern"
                                    : c.pickAt(x, y, z + dz, "prismarine_bricks", "prismarine", "dark_prismarine"));
            }
        }
    }

    /** A ring as high as the city, half in the sand; the way of the hunters goes through it. */
    private static void ring(LandCanvas c) {
        for (int x = -18; x <= 18; x++) {
            for (int y = -9; y <= 27; y++) {
                double far = Math.hypot(x, y - 9.5);
                if (far < 13.3 || far > 17.4 || y < c.top(x, RING_Z)) continue;
                double angle = Math.atan2(y - 9.5, x);
                int part = Math.floorMod((int) Math.round(angle * 12 / Math.PI), 24);
                boolean rim = far < 14.4 || far > 16.3;
                for (int dz = -1; dz <= 1; dz++) {
                    if (rim && dz != 0) c.set(x, y, RING_Z + dz, "prismarine_bricks");
                    else
                        c.set(
                                x,
                                y,
                                RING_Z + dz,
                                dz != 0 && part % 3 == 0
                                        ? "sea_lantern"
                                        : dz != 0 && part % 3 == 1 ? "gold_block" : "dark_prismarine");
                }
            }
        }
        for (int x = -19; x <= 19; x++) {
            for (int step = 0; step < 2; step++) {
                if (Math.abs(x) < 10) continue;
                for (int dz = -3 + step; dz <= 3 - step; dz++)
                    c.set(x, c.top(x, RING_Z) + 1 + step, RING_Z + dz, "prismarine_brick_slab[type=double]");
            }
        }
    }

    /** A temple with a dome of copper and glass, cracked on top. */
    private static void dome(LandCanvas c, int x, int z) {
        int y = LandHouses.floor(c, x - 6, z - 6, x + 6, z + 6);
        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = -7; dz <= 7; dz++) {
                double far = Math.hypot(dx, dz);
                if (far <= 7.3)
                    c.box(x + dx, c.top(x + dx, z + dz), z + dz, x + dx, y + 1, z + dz, "polished_deepslate");
                boolean post = far > 5.6
                        && far <= 6.6
                        && Math.floorMod((int) Math.round(Math.atan2(dz, dx) * 6 / Math.PI), 2) == 0;
                if (post) c.box(x + dx, y + 2, z + dz, x + dx, y + 8, z + dz, "quartz_pillar");
                if (far <= 7.3 && far > 4.5) c.set(x + dx, y + 9, z + dz, "dark_prismarine");
                for (int h = 0; h <= 7; h++) {
                    double shell = Math.sqrt(dx * dx + dz * dz + h * h);
                    boolean broken = c.noise.at(x + dx, h, z + dz, 3) > .45 && h > 2;
                    if (shell <= 6.6 && shell > 5.5 && !broken)
                        c.set(
                                x + dx,
                                y + 10 + h,
                                z + dz,
                                (dx + dz) % 3 == 0 ? "oxidized_cut_copper" : "oxidized_copper");
                }
            }
        }
        c.box(x, y + 2, z, x, y + 4, z, "sea_lantern");
        c.set(x, y + 5, z, "conduit[waterlogged=false]");
    }

    private static void coral(LandCanvas c, int x, int z, String kind, int size) {
        String block = kind + "_coral_block";
        int y = c.top(x, z);
        c.line(new double[] {x, y, z}, new double[] {x, y + size, z}, size > 4 ? 1 : .5, .5, block);
        for (int i = 0; i < size; i++) {
            double angle = c.random(0, Math.TAU);
            double far = 1.2 + size * .38;
            double from = y + size * c.random(.35, .8);
            double ex = x + Math.cos(angle) * far;
            double ez = z + Math.sin(angle) * far;
            double ey = from + size * .45;
            c.line(new double[] {x, from, z}, new double[] {ex, ey, ez}, .5, .5, block);
            c.add(
                    (int) Math.round(ex),
                    (int) Math.round(ey) + 1,
                    (int) Math.round(ez),
                    kind + (i % 2 == 0 ? "_coral_fan" : "_coral") + "[waterlogged=false]");
        }
    }
}
