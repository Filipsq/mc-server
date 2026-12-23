package pl.mchosting.server.lowy;

/** Sawanna: a wide golden plain between flat mountains, with a waterhole, a baobab and a rock to rule from. */
final class LandSavanna implements Land {

    private static final Noise NOISE = new Noise(303);
    private static final int POOL_X = -5;
    private static final int POOL_Z = 47;
    private static final int BAOBAB_X = 19;
    private static final int BAOBAB_Z = 33;

    private static double pool(int x, int z) {
        return Math.hypot((x - POOL_X) / 1.15, z - POOL_Z) + 1.4 * NOISE.at(x, z, 5);
    }

    @Override
    public int height(int x, int z) {
        double land = 1.6 + 1.5 * NOISE.at(x, z, 14);
        double cliff = 25.5 + 2.6 * NOISE.at(x < 0 ? 0 : 70, z, 8);
        double plateau = 12 + 6 * NOISE.at(x < 0 ? 300 : 400, z, 12);
        if (Math.abs(x) > cliff) land = plateau;
        else if (Math.abs(x) > cliff - 3) land = Math.max(land, plateau * .3 + NOISE.at(x, z, 3));
        else if (Math.abs(x) > cliff - 6) land += 1;
        land = Math.min(land, Math.max(0, (pool(x, z) - 7.5) * .5));
        if (z < 5) land = Math.min(land, 1);
        return (int) Math.round(Math.abs(x) <= LandCanvas.OPEN_SIDE ? Math.min(land, 3) : land);
    }

    @Override
    public String biome() {
        return "savanna";
    }

    private static String rock(int x, int y, int z) {
        int band = Math.floorMod((int) Math.round(y + 1.2 * NOISE.at(x, z, 9)), 11);
        return switch (band) {
            case 0, 1, 2 -> "terracotta";
            case 3, 4 -> "orange_terracotta";
            case 5 -> "yellow_terracotta";
            case 6, 7 -> "terracotta";
            case 8 -> "brown_terracotta";
            case 9 -> "red_terracotta";
            default -> "orange_terracotta";
        };
    }

    @Override
    public void draw(LandCanvas c) {
        c.ground(this, (x, y, z, depth, top) -> {
            if (c.slope(x, z) > 2) return depth == 0 && c.top(x, z) > 8 ? "coarse_dirt" : rock(x, y, z);
            if (depth > 2) return "terracotta";
            if (depth > 0) return "coarse_dirt";
            double spot = NOISE.at(x, z, 6);
            return spot > .42 ? "coarse_dirt" : spot < -.52 ? "packed_mud" : "grass_block";
        });
        c.walls((side, y, z) ->
                y <= c.top(side * LandCanvas.SIDE, z) ? rock(side * LandCanvas.WALL, y, z) : LandCanvas.SKY);
        c.ceiling((x, y, z) -> LandCanvas.SKY);
        c.gate(
                LandCanvas.Arch.square(21, 21, 6),
                23,
                "stripped_acacia_wood",
                "ochre_froglight",
                "terracotta",
                "orange_terracotta",
                "mud_bricks",
                "packed_mud");
        water(c);
        baobab(c);
        pride(c);
        for (int[] mound : new int[][] {
            {-20, 17, 6}, {-17, 20, 4}, {14, 52, 5}, {21, 47, 7}, {-22, 40, 5}, {12, 12, 3}, {-14, 78, 5}
        }) mound(c, mound[0], mound[1], mound[2]);
        for (int[] tree : new int[][] {
            {-17, 11, 7},
            {17, 16, 8},
            {-22, 29, 7},
            {-17, 35, 10},
            {18, 47, 7},
            {22, 56, 8},
            {-16, 54, 8},
            {17, 80, 9},
            {-21, 81, 7}
        }) LandTrees.acacia(c, tree[0], tree[1], tree[2]);
        for (int side = -1; side <= 1; side += 2) {
            for (int z = 10; z < LandCanvas.DEPTH; z += 13) LandTrees.acacia(c, side * 27, z + (side > 0 ? 5 : 0), 5);
        }
        camp(c);
        LandTrees.boulder(c, 8, 30, 1.7, "granite", "terracotta");
        LandTrees.boulder(c, -9, 25, 1.4, "granite", "terracotta");
        c.meadow(
                4,
                (x, z) -> NOISE.at(x, z, 8) > .05 && c.top(x, z) < 9,
                "tall_dry_grass",
                "tall_grass",
                "short_grass",
                "tall_grass",
                "short_dry_grass");
        c.meadow(12, (x, z) -> true, "short_dry_grass", "short_grass", "short_grass", "bush", "dead_bush");
        c.meadow(90, (x, z) -> c.top(x, z) < 9, "orange_tulip", "dandelion");
    }

    private static void water(LandCanvas c) {
        for (int x = -LandCanvas.SIDE; x <= LandCanvas.SIDE; x++) {
            for (int z = 3; z < LandCanvas.DEPTH; z++) {
                double far = pool(x, z);
                if (far < 5.6) {
                    c.set(x, 0, z, "water");
                    c.set(x, -1, z, "mud");
                } else if (far < 8.2) {
                    c.pave(x, z, c.pickAt(x, 0, z, "mud", "packed_mud", "coarse_dirt"));
                    if (far < 6.4 && c.noise.grain(x, 1, z) < .3) {
                        for (int h = 1; h <= 1 + (int) (3 * c.noise.grain(z, 1, x)); h++) c.set(x, h, z, "sugar_cane");
                    }
                }
            }
        }
        for (int i = 0; i < 9; i++) {
            int x = POOL_X + c.random.nextInt(11) - 5;
            int z = POOL_Z + c.random.nextInt(9) - 4;
            if ("water".equals(c.get(x, 0, z))) c.set(x, 1, z, "lily_pad");
        }
    }

    /** A trunk like a barrel with a small flat crown far up. */
    private static void baobab(LandCanvas c) {
        int y = c.top(BAOBAB_X, BAOBAB_Z);
        for (int h = -1; h <= 17; h++) {
            double thick = 4.6 - 1.7 * Noise.rise(h, 6, 17) + (h < 3 ? (3 - h) * .55 : 0);
            for (int dx = -7; dx <= 7; dx++) {
                for (int dz = -7; dz <= 7; dz++) {
                    double rib = .45 * Math.cos(7 * Math.atan2(dz, dx));
                    if (Math.hypot(dx, dz) <= thick + rib) c.set(BAOBAB_X + dx, y + h, BAOBAB_Z + dz, "acacia_wood");
                }
            }
        }
        for (int i = 0; i < 9; i++) {
            double angle = i * Math.TAU / 9 + .3;
            double far = 5 + i % 3 * 1.8;
            double ex = BAOBAB_X + Math.cos(angle) * far;
            double ez = BAOBAB_Z + Math.sin(angle) * far;
            double ey = y + 20 + i % 2 * 2;
            c.curve(
                    1.3,
                    .5,
                    new String[] {"acacia_wood"},
                    new double[] {BAOBAB_X, y + 15, BAOBAB_Z},
                    new double[] {BAOBAB_X + Math.cos(angle) * far * .6, y + 17, BAOBAB_Z + Math.sin(angle) * far * .6},
                    new double[] {ex, ey, ez});
            c.crown(ex, ey + .6, ez, 3.2, 1.7, "acacia_leaves");
        }
    }

    /** A ledge that sticks out over the plain, like the rock of a lion king. */
    private static void pride(LandCanvas c) {
        for (int x = -LandCanvas.WALL + 1; x <= -12; x++) {
            double out = x + LandCanvas.WALL;
            double top = 9.5 + out * .24;
            double under = Math.max(-1, top - 11 + out * .6);
            double wide = 8.5 - out * .36;
            for (int z = 58; z <= 78; z++) {
                double edge = Math.abs(z - 67.5) + 1.3 * NOISE.at(x, z, 3);
                if (edge > wide) continue;
                double round = LandCanvas.square(edge / wide);
                for (int y = (int) Math.floor(under + 3 * round); y <= top - 2 * round; y++) {
                    c.set(
                            x,
                            y,
                            z,
                            y >= top - 2 * round - 1 && round < .6
                                    ? c.pickAt(x, y, z, "smooth_sandstone", "sandstone")
                                    : rock(x, y, z));
                }
            }
        }
    }

    private static void mound(LandCanvas c, int x, int z, int height) {
        int y = c.top(x, z);
        for (int h = 0; h <= height; h++) {
            double radius = (1 - (double) h / (height + 1)) * height * .42 + .3;
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    if (Math.hypot(dx, dz) <= radius + .5 * c.noise.at(x + dx, h, z + dz, 1.7))
                        c.set(
                                x + dx,
                                y + h,
                                z + dz,
                                c.pickAt(x + dx, h, z + dz, "packed_mud", "terracotta", "mud_bricks"));
                }
            }
        }
    }

    /** Two tents and a fire: somebody watches the animals too. */
    private static void camp(LandCanvas c) {
        LandHouses.tent(c, 20, 66, 3, 5, "white_wool", "orange_wool");
        LandHouses.tent(c, 13, 70, 2, 4, "white_wool", "light_gray_wool");
        int y = c.top(15, 62);
        c.set(15, y + 1, 62, "campfire[lit=true]");
        c.set(13, c.top(13, 62) + 1, 62, "stripped_acacia_log[axis=z]");
        c.set(13, c.top(13, 63) + 1, 63, "stripped_acacia_log[axis=z]");
        c.set(17, c.top(17, 61) + 1, 61, "stripped_acacia_log[axis=z]");
        c.set(17, c.top(17, 62) + 1, 62, "stripped_acacia_log[axis=z]");
        c.set(23, c.top(23, 63) + 1, 63, "barrel");
        c.set(24, c.top(24, 63) + 1, 63, "barrel[facing=up]");
        c.set(23, c.top(23, 63) + 2, 63, "lantern");
    }
}
