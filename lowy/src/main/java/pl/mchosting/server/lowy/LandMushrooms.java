package pl.mchosting.server.lowy;

/** Kraina grzybów: mushrooms as tall as houses, and some that are houses. */
final class LandMushrooms implements Land {

    private static final Noise NOISE = new Noise(707);

    /** The mushrooms somebody lives in: x, z and the height of their ground. */
    private static final int[][] HOUSES = {{17, 60, 3}, {-15, 68, 2}, {20, 13, 4}};

    private static double path(double z) {
        return 5.5 * Math.sin(z / 10.5 + 2) + 1;
    }

    @Override
    public int height(int x, int z) {
        double land = 1.7 + 1.6 * NOISE.at(x, z, 8);
        // Terraces: the ground climbs in broad steps of three blocks.
        double side = Math.abs(x) - 14 - 3.5 * NOISE.at(x < 0 ? 0 : 60, z, 9);
        double climb = side <= 0 ? 0 : side / 4.2 + .5 * NOISE.at(x, z, 6);
        double step = Math.floor(climb);
        land += 3 * (step + Noise.rise(climb - step, .72, 1)) * .95;
        land = Math.min(land, Math.max(1, (Math.abs(x - path(z)) - 1.8) * .8));
        for (int[] house : HOUSES) land = LandMeadow.pad(land, x, z, house[0], house[1], 4.5, house[2]);
        if (z < 5) land = Math.min(land, Math.max(1, Math.abs(x) - 16));
        return (int) Math.round(Math.clamp(land, 0, Math.abs(x) <= LandCanvas.OPEN_SIDE ? 3 : 13));
    }

    @Override
    public String biome() {
        return "mushroom_fields";
    }

    @Override
    public void draw(LandCanvas c) {
        c.ground(this, (x, y, z, depth, top) -> {
            if (c.slope(x, z) > 1 && depth > 0) return NOISE.at(x, y, z, 4) > .1 ? "mushroom_stem" : "packed_mud";
            if (depth > 1) return "dirt";
            return depth == 0 ? "mycelium" : "dirt";
        });
        c.walls((side, y, z) -> {
            if (y <= c.top(side * LandCanvas.SIDE, z)) return "packed_mud";
            return LandCanvas.SKY;
        });
        c.ceiling((x, y, z) -> LandCanvas.SKY);
        c.gate(
                LandCanvas.Arch.round(20, 7, 22),
                24,
                "mushroom_stem",
                "pearlescent_froglight",
                "red_mushroom_block",
                "red_mushroom_block",
                "brown_mushroom_block",
                "mushroom_stem");
        c.trail(LandMushrooms::path, 1.7, "dirt_path", "dirt_path", "packed_mud");
        big(c, -17, 16, 19, 9.5, "red_mushroom_block", true);
        big(c, 18, 26, 23, 11, "brown_mushroom_block", false);
        big(c, -19, 36, 24, 10.5, "purple_wool", true);
        big(c, 18, 47, 18, 8.5, "red_mushroom_block", true);
        big(c, -18, 57, 21, 11.5, "brown_mushroom_block", false);
        big(c, 20, 76, 24, 11, "red_mushroom_block", true);
        big(c, -20, 78, 17, 8, "purple_wool", true);
        house(c, HOUSES[0], 5, 3.4, "red_mushroom_block");
        house(c, HOUSES[1], 4, 3, "brown_mushroom_block");
        house(c, HOUSES[2], 4, 3.1, "purple_wool");
        // A crowd on the highest terrace closes the view.
        for (int z = 7; z < LandCanvas.DEPTH; z += 9) {
            for (int side = -1; side <= 1; side += 2) {
                int x = side * (25 + z % 4);
                String cap = z % 27 == 7 ? "purple_wool" : z % 2 == 0 ? "brown_mushroom_block" : "red_mushroom_block";
                LandTrees.mushroom(
                        c, x, c.top(x, z), z + side, 5 + z % 5, 4.6 + z % 3 * .7, cap, !cap.startsWith("brown"));
            }
        }
        for (int i = 0; i < 34; i++) {
            int x = (i % 2 == 0 ? -1 : 1) * (12 + c.random.nextInt(15));
            int z = 5 + c.random.nextInt(76);
            if (c.get(x, c.top(x, z) + 1, z) != null || c.get(x, c.top(x, z) + 5, z) != null || nearHouse(x, z))
                continue;
            int high = 2 + c.random.nextInt(4);
            LandTrees.mushroom(c, x, z, high, 1 + high * .4, i % 3 != 0);
        }
        for (int[] lamp : new int[][] {{3, 12}, {-4, 27}, {9, 42}, {-7, 55}, {8, 70}}) lamp(c, lamp[0], lamp[1]);
        c.hang(26, 5, block -> block.equals("purple_wool"), "weeping_vines_plant", "weeping_vines");
        c.meadow(5, (x, z) -> NOISE.at(x, z, 6) > 0, "red_mushroom", "brown_mushroom", "red_mushroom");
        c.meadow(26, (x, z) -> true, "pink_petals[flower_amount=4]", "allium", "brown_mushroom");
    }

    private static boolean nearHouse(int x, int z) {
        for (int[] house : HOUSES) {
            if (Math.hypot(x - house[0], z + 3 - house[1]) < 9) return true;
        }
        return false;
    }

    /** A mushroom with a bent stem and rings under its cap, higher than the way of the hunters. */
    private static void big(LandCanvas c, int x, int z, int height, double wide, String cap, boolean dome) {
        int y = c.top(x, z);
        double lean = -Math.signum(x) * 2.2;
        double thick = wide * .2;
        double tx = x + lean;
        c.curve(
                thick * 1.35,
                thick,
                new String[] {"mushroom_stem"},
                new double[] {x, y - 1, z},
                new double[] {x - lean * .5, y + height * .45, z + 1},
                new double[] {tx, y + height, z});
        // A collar on the stem, like a skirt.
        for (int layer = 0; layer < 2; layer++) {
            c.blob(
                    x - lean * .25,
                    y + height * .62 - layer,
                    z + .8,
                    thick + 1.5 + layer * .8,
                    .6,
                    thick + 1.5 + layer * .8,
                    .3,
                    "mushroom_stem");
        }
        boolean glows = cap.equals("purple_wool");
        double high = dome ? wide * .62 : wide * .2;
        int top = y + height;
        for (int dx = (int) -wide - 1; dx <= wide + 1; dx++) {
            for (int dz = (int) -wide - 1; dz <= wide + 1; dz++) {
                int px = (int) Math.round(tx) + dx;
                double far = Math.hypot(dx, dz) + .6 * c.noise.at(px, z + dz, 4);
                if (far > wide) continue;
                double part = far / wide;
                double skin = high * Math.sqrt(1 - part * part);
                double under = dome ? skin - 1.8 - 1.2 * part : -.6 - 1.4 * Noise.rise(part, .7, 1);
                int low = (int) Math.floor(under);
                for (int dy = low; dy <= skin; dy++) {
                    double spot = c.noise.at(px * 1.1, dy * 1.1, (z + dz) * 1.1, 3);
                    String block = dy == low && dy < skin - .5
                            ? glows
                                    ? c.noise.grain(px, dy, z + dz) < .12
                                            ? "pearlescent_froglight"
                                            : "magenta_terracotta"
                                    : "mushroom_stem"
                            : dome && spot > .42 ? glows ? "magenta_wool" : "mushroom_stem" : cap;
                    c.set(px, top + dy, z + dz, block);
                }
            }
        }
    }

    /** A mushroom somebody lives in: a round stem with a door and windows under a big cap. */
    private static void house(LandCanvas c, int[] at, int height, double radius, String cap) {
        int x = at[0];
        int z = at[1];
        int y = LandHouses.site(c, x - 4, z - 4, x + 4, z + 4, height, "packed_mud");
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                double far = Math.hypot(dx, dz);
                if (far > radius + .3) continue;
                boolean shell = far > radius - .9;
                for (int h = 1; h <= height; h++) {
                    boolean window = h == 3 && shell && (Math.abs(dx) == Math.abs(dz) || dx == 0 && dz > 0);
                    c.set(
                            x + dx,
                            y + h,
                            z + dz,
                            window ? "yellow_stained_glass" : shell ? "mushroom_stem" : LandCanvas.AIR);
                }
            }
        }
        LandTrees.mushroom(c, x, y, z, height, radius + 2.2, cap, true);
        for (int h = 0; h < height - 1; h++) c.blob(x, y + 1 + h, z, radius - 1.2, .4, radius - 1.2, 0, LandCanvas.AIR);
        int door = z - (int) Math.round(radius);
        c.set(x, y + 1, door, "spruce_door[facing=south,half=lower]");
        c.set(x, y + 2, door, "spruce_door[facing=south,half=upper]");
        c.set(x + 1, y + 3, door - 1, "lantern");
        c.set(x + 1, y + 1, door - 1, "spruce_fence");
        c.set(x + 1, y + 2, door - 1, "spruce_fence");
        c.box(x + 2, y + height + 1, z + 1, x + 2, y + height + 4, z + 1, "mud_brick_wall");
        c.set(x + 2, y + height + 5, z + 1, "campfire[lit=true]");
    }

    /** A small mushroom that lights the path. */
    private static void lamp(LandCanvas c, int x, int z) {
        int y = c.top(x, z);
        c.set(x, y + 1, z, "mushroom_stem");
        c.set(x, y + 2, z, "shroomlight");
        for (int[] side : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}})
            c.set(x + side[0], y + 2, z + side[1], "red_mushroom_block");
        c.set(x, y + 3, z, "red_mushroom_block");
    }
}
