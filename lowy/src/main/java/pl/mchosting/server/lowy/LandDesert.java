package pl.mchosting.server.lowy;

/** Pustynia: a canyon that bends through banded rock, with natural bridges, a temple in its wall and an oasis. */
final class LandDesert implements Land {

    private static final Noise NOISE = new Noise(404);
    private static final int TEMPLE_Z = 34;
    private static final int POOL_X = 13;
    private static final int POOL_Z = 68;

    private static double bend(double z) {
        return 4.5 * Math.sin(z / 12.5 + 1.1);
    }

    private static double pool(int x, int z) {
        return Math.hypot(x - POOL_X, (z - POOL_Z) / 1.4) + 1.1 * NOISE.at(x, z, 4);
    }

    @Override
    public int height(int x, int z) {
        double floor = 1 + 1.1 * NOISE.at(x, z, 10);
        double foot = Math.abs(x - bend(z)) - 13.5 - 2.6 * NOISE.at(x < 0 ? 0 : 60, z, 7);
        if (x > 0) foot -= 8 * (1 - Noise.rise(Math.abs(z - POOL_Z), 7, 15));
        // The rock climbs in three steps with ledges between them.
        double rock = 7.5 * Noise.rise(foot, 0, 1.6)
                + 7 * Noise.rise(foot, 3.6, 5)
                + 8.5 * Noise.rise(foot, 7.4, 9)
                + 1.6 * NOISE.at(x, z, 5);
        double land = foot <= 0 ? floor : floor + Math.max(0, rock);
        // The temple stands in a flat wall.
        if (x < 0 && Math.abs(z - TEMPLE_Z) <= 9) land = x > -18 ? Math.min(land, 1) : Math.max(land, 24);
        land = Math.min(land, Math.max(0, (pool(x, z) - 6) * .6) + (x > 24 ? 20 : 0));
        if (z < 4) land = foot <= 1 ? Math.min(land, 1) : land;
        return (int) Math.round(Math.abs(x) <= LandCanvas.OPEN_SIDE ? Math.min(land, 3) : land);
    }

    @Override
    public String biome() {
        return "desert";
    }

    private static String rock(int x, int y, int z) {
        int band = Math.floorMod((int) Math.round(y + 1.7 * NOISE.at(x, z, 13)), 16);
        return switch (band) {
            case 0, 1, 7, 8 -> "orange_terracotta";
            case 2 -> "orange_terracotta";
            case 3, 4 -> "red_sandstone";
            case 5 -> "white_terracotta";
            case 6 -> "yellow_terracotta";
            case 9, 10 -> "terracotta";
            case 11 -> "light_gray_terracotta";
            case 12, 13 -> "smooth_red_sandstone";
            case 14 -> "red_terracotta";
            default -> "terracotta";
        };
    }

    @Override
    public void draw(LandCanvas c) {
        c.ground(this, (x, y, z, depth, top) -> {
            if (top > 4 && (depth > 0 || top < 18) || c.slope(x, z) > 1 && Math.abs(x) > 11) return rock(x, y, z);
            if (top > 4) return NOISE.at(x, z, 3) > 0 ? "red_sand" : "orange_terracotta";
            if (depth > 1) return "sandstone";
            double spot = NOISE.at(x, z, 7);
            return spot > .45 ? "red_sand" : spot < -.5 ? "smooth_sandstone" : "sand";
        });
        c.walls((side, y, z) ->
                y <= c.top(side * LandCanvas.SIDE, z) ? rock(side * LandCanvas.WALL, y, z) : LandCanvas.SKY);
        c.ceiling((x, y, z) -> LandCanvas.SKY);
        c.gate(
                LandCanvas.Arch.square(20, 20, 3),
                26,
                "cut_sandstone",
                "ochre_froglight",
                "smooth_sandstone",
                "sandstone",
                "chiseled_sandstone",
                "red_sandstone");
        LandHouses.cave(c, "red_sandstone", "orange_terracotta", "terracotta", "smooth_red_sandstone");
        bridge(c, 16, -20, 13, 23, 15, 2.6);
        bridge(c, 57, -19, 17, 22, 12, 3.2);
        temple(c);
        oasis(c);
        for (int i = 0; i < 26; i++)
            cactus(c, (i % 2 == 0 ? -1 : 1) * (9 + c.random.nextInt(9)), 5 + c.random.nextInt(76));
        bones(c, -9, 73);
        LandTrees.boulder(c, 10, 28, 2, "red_sandstone", "orange_terracotta");
        LandTrees.boulder(c, -11, 55, 2.4, "red_sandstone", "terracotta");
        LandTrees.boulder(c, 12, 82, 1.7, "red_sandstone", "smooth_red_sandstone");
        c.meadow(
                16,
                (x, z) -> c.top(x, z) < 4 && pool(x, z) > 9,
                "dead_bush",
                "dead_bush",
                "short_dry_grass",
                "tall_dry_grass");
        c.meadow(20, (x, z) -> c.top(x, z) > 6, "dead_bush", "short_dry_grass");
    }

    /** A bridge of rock that wind and water have left over the canyon. */
    private static void bridge(LandCanvas c, int z, double x1, double y1, double x2, double y2, double thick) {
        double[][] line = {
            {x1, y1, z - 2}, {x1 * .45, 19.5, z}, {x2 * .25, 20.5, z + 1}, {x2 * .7, 18, z + 1}, {x2, y2, z + 2}
        };
        for (double t = 0; t <= 1; t += .01) {
            double[] at = LandCanvas.along(line, t);
            double size = thick + 1.6 * LandCanvas.square(2 * t - 1);
            for (int x = (int) (at[0] - size); x <= at[0] + size; x++) {
                for (int y = (int) (at[1] - size); y <= at[1] + size; y++) {
                    for (int dz = (int) -size - 2; dz <= size + 2; dz++) {
                        double far = Math.sqrt(LandCanvas.square(x - at[0])
                                + LandCanvas.square(y - at[1])
                                + LandCanvas.square(dz / 1.5));
                        int bz = (int) Math.round(at[2]) + dz;
                        if (far <= size + .7 * NOISE.at(x, y, bz, 3)) c.set(x, y, bz, rock(x, y, bz));
                    }
                }
            }
        }
    }

    /** The front of a temple, cut into the west wall. */
    private static void temple(LandCanvas c) {
        int face = -18;
        for (int dz = -8; dz <= 8; dz++) {
            int z = TEMPLE_Z + dz;
            int far = Math.abs(dz);
            for (int y = 1; y <= 22; y++) {
                boolean pillar = far == 2 || far == 5 || far == 8;
                double gable = 19.5 - far * .62;
                String block = y <= 2
                        ? "smooth_sandstone"
                        : y == 11 || y == 12
                                ? "cut_sandstone"
                                : y > gable
                                        ? null
                                        : y > gable - 1.3
                                                ? "smooth_sandstone_slab[type=double]"
                                                : pillar ? "chiseled_sandstone" : "smooth_sandstone";
                if (block != null) c.set(face, y, z, block);
                if (block != null && pillar && y < gable)
                    c.set(face + 1, y, z, y == 10 || y == 3 || y == 13 ? "cut_sandstone" : "sandstone_wall");
                if (y == 11 || y == 12)
                    c.set(face + 1, y, z, y == 11 ? "cut_sandstone" : "smooth_sandstone_slab[type=bottom]");
            }
        }
        // The door, and a light far behind it.
        for (int dz = -1; dz <= 1; dz++) {
            for (int depth = 0; depth <= 5; depth++) {
                for (int y = 3; y <= (dz == 0 ? 9 : 8); y++)
                    c.set(face - depth, y, TEMPLE_Z + dz, depth == 5 ? "chiseled_red_sandstone" : LandCanvas.AIR);
            }
        }
        c.set(face - 4, 3, TEMPLE_Z, "gold_block");
        c.set(face - 4, 4, TEMPLE_Z, "decorated_pot");
        c.set(face - 3, 9, TEMPLE_Z, "lantern[hanging=true]");
        for (int side = -1; side <= 1; side += 2) {
            c.set(face, 15, TEMPLE_Z + side * 3, "blue_terracotta");
            c.set(face, 16, TEMPLE_Z + side * 3, "orange_terracotta");
            c.set(face + 1, 6, TEMPLE_Z + side * 3, "wall_torch[facing=east]");
        }
        c.box(face, 14, TEMPLE_Z, face, 16, TEMPLE_Z, "chiseled_red_sandstone");
        c.set(face, 15, TEMPLE_Z, "ochre_froglight");
        // Steps down to the sand.
        for (int step = 0; step < 3; step++) {
            for (int dz = -5; dz <= 5; dz++) {
                for (int y = 0; y <= 2 - step; y++)
                    c.set(
                            face + 1 + step,
                            y,
                            TEMPLE_Z + dz,
                            y == 2 - step ? "smooth_sandstone_stairs[facing=west]" : "smooth_sandstone");
            }
        }
    }

    private static void oasis(LandCanvas c) {
        for (int x = 2; x <= 26; x++) {
            for (int z = POOL_Z - 14; z <= POOL_Z + 14 && z < LandCanvas.DEPTH; z++) {
                double far = pool(x, z);
                if (far < 4.6) {
                    c.set(x, 0, z, "water");
                    c.set(x, -1, z, "sand");
                } else if (far < 7.6 && c.top(x, z) < 4) {
                    c.pave(x, z, NOISE.at(x, z, 3) > -.3 ? "grass_block" : "sand");
                    if (far < 5.4 && c.noise.grain(x, 2, z) < .35) {
                        for (int h = 1; h <= 2 + (int) (2 * c.noise.grain(z, 3, x)); h++)
                            c.set(x, c.top(x, z) + h, z, "sugar_cane");
                    }
                }
            }
        }
        for (int[] palm : new int[][] {{16, 60, 11}, {20, 72, 12}, {15, 77, 9}, {21, 65, 9}, {17, 81, 7}})
            LandTrees.palm(c, palm[0], palm[1], palm[2]);
        c.meadow(
                3,
                (x, z) -> pool(x, z) < 8,
                "short_grass",
                "fern",
                "short_grass",
                "tall_grass",
                "orange_tulip",
                "allium");
        LandHouses.tent(c, 21, 77, 2, 3, "red_wool", "yellow_wool");
    }

    private static void cactus(LandCanvas c, int x, int z) {
        int y = c.top(x, z);
        if (y > 4 || pool(x, z) < 10 || Math.abs(z - TEMPLE_Z) < 10 && x < 0) return;
        if (!"sand".equals(c.get(x, y, z)) && !"red_sand".equals(c.get(x, y, z))) return;
        for (int[] next : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}})
            if (c.get(x + next[0], y + 1, z + next[1]) != null) return;
        int high = 1 + c.random.nextInt(3);
        for (int h = 1; h <= high; h++) c.set(x, y + h, z, "cactus");
        if (high > 1 && c.random.nextBoolean()) c.set(x, y + high + 1, z, "cactus_flower");
    }

    /** Ribs of something big that did not make it to the water. */
    private static void bones(LandCanvas c, int x, int z) {
        for (int i = -4; i <= 4; i++) c.set(x, c.top(x, z) + 1, z + i, "bone_block[axis=z]");
        for (int i = -3; i <= 3; i += 2) {
            int y = c.top(x, z) + 1;
            double high = 3.6 - Math.abs(i) * .5;
            for (int side = -1; side <= 1; side += 2) {
                c.curve(
                        .4,
                        .4,
                        new String[] {"bone_block"},
                        new double[] {x, y, z + i},
                        new double[] {x + side * 2.4, y + high * .45, z + i},
                        new double[] {x + side * 1.8, y + high, z + i});
            }
        }
        c.box(x - 1, c.top(x, z) + 1, z + 5, x + 1, c.top(x, z) + 2, z + 6, "bone_block");
    }
}
