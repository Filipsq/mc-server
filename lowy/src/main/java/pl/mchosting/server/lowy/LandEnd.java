package pl.mchosting.server.lowy;

/** Kraina Endu: a narrow land over an abyss full of stars, with floating islands, pillars and a city tower. */
final class LandEnd implements Land {

    private static final Noise NOISE = new Noise(1616);
    private static final int CITY_X = 20;
    private static final int CITY_Z = 56;

    private static double edge(int x, int z) {
        return Math.abs(x) - 14.6 - 2.2 * NOISE.at(x < 0 ? 0 : 60, z, 6);
    }

    @Override
    public int height(int x, int z) {
        if (z < 6 && Math.abs(x) < 20) return 1;
        double land = 1.8 + 1.7 * NOISE.at(x, z, 8);
        return edge(x, z) > 0
                ? LandCanvas.DEEPEST + 1
                : (int) Math.round(Math.clamp(land, 0, Math.abs(x) <= LandCanvas.OPEN_SIDE ? 3 : 4));
    }

    @Override
    public String biome() {
        return "the_end";
    }

    /** The night of the End: black, with a cloud of colour here and there. */
    static String night(double x, double y, double z) {
        double cloud = NOISE.at(x, y, z, 15) + .35 * NOISE.at(x, y, z, 5);
        return cloud > .62
                ? "magenta_concrete"
                : cloud > .5
                        ? "purple_concrete"
                        : cloud > .36 ? "crying_obsidian" : cloud > .24 ? "obsidian" : "black_concrete";
    }

    /** What closes the tunnel behind the last zone: a turning galaxy in the night. */
    static String galaxy(int x, int y) {
        // Seen at a slant: wide along one axis, flat across it.
        double along = x * .95 + (y - 17) * .3;
        double across = ((y - 17) * .95 - x * .3) * 1.45;
        double far = Math.hypot(along, across);
        if (far < 1.6) return "white_concrete";
        if (NOISE.grain(x, y, 7) > .985) return "sea_lantern";
        double turn = Math.atan2(across, along) - 1.9 * Math.log(far);
        double arm = Math.pow(.5 + .5 * Math.cos(2 * turn), 1.4);
        double fade = Math.max(0, 1 - far / 30);
        double light = 1.25 * arm * fade + 1.3 * Math.exp(-far / 4.2) + .22 * NOISE.at(x, y, 0, 2.6) * fade;
        if (light > 1.12) return "pearlescent_froglight";
        if (light > .86) return "pink_concrete";
        if (light > .62) return "magenta_concrete";
        if (light > .4) return "purple_concrete";
        return light > .22 ? "blue_concrete" : light > .14 ? "obsidian" : "black_concrete";
    }

    @Override
    public void draw(LandCanvas c) {
        c.ground(this, (x, y, z, depth, top) -> {
            if (top < -5) return night(x, y, z);
            return NOISE.at(x, y, z, 5) > .45 ? "end_stone_bricks" : "end_stone";
        });
        c.walls((side, y, z) -> night(side * LandCanvas.WALL, y, z));
        c.ceiling(LandEnd::night);
        stars(c);
        c.gate(
                LandCanvas.Arch.round(19, 9, 25),
                LandCanvas.CEILING,
                "purpur_block",
                "pearlescent_froglight",
                "end_stone_bricks",
                "end_stone",
                "end_stone_bricks",
                "purpur_block");
        for (double[] island : new double[][] {
            {-21, 5, 14, 5},
            {22, 9, 32, 5.5},
            {-22, 13, 38, 5},
            {-20, 3, 61, 6},
            {21, 17, 74, 5},
            {-23, 18, 76, 4.5},
            {22, 2, 14, 4},
            {24, 20, 18, 3.5},
            {-24, 23, 24, 3.5}
        }) island(c, island);
        pillar(c, -20, 26, 27, 3);
        pillar(c, 20, 23, 21, 2.6);
        pillar(c, -21, 49, 23, 2.8);
        pillar(c, 19, 80, 25, 3);
        city(c);
        for (int i = 0; i < 16; i++)
            chorus(
                    c,
                    (i % 2 == 0 ? -1 : 1) * (8 + c.random.nextInt(6)),
                    7 + c.random.nextInt(74),
                    3 + c.random.nextInt(6));
        for (int[] lamp : new int[][] {{-9, 11}, {9, 11}, {-9, 32}, {9, 44}, {-9, 56}, {9, 68}, {-9, 78}}) {
            int y = c.top(lamp[0], lamp[1]);
            c.box(lamp[0], y + 1, lamp[1], lamp[0], y + 2, lamp[1], "purpur_pillar");
            c.set(lamp[0], y + 3, lamp[1], "end_rod[facing=up]");
        }
    }

    /** Small lights on the walls, the roof and the bottom of the abyss. */
    private static void stars(LandCanvas c) {
        for (int i = 0; i < 520; i++) {
            int z = LandCanvas.DEPTH - 1 - c.random.nextInt(LandCanvas.DEPTH - 4);
            int side = c.random.nextBoolean() ? 1 : -1;
            int kind = c.random.nextInt(5);
            if (kind < 3)
                c.add(
                        side * LandCanvas.SIDE,
                        LandCanvas.DEEPEST + 3 + c.random.nextInt(LandCanvas.CEILING - LandCanvas.DEEPEST - 4),
                        z,
                        "end_rod[facing=" + (side < 0 ? "east" : "west") + "]");
            else if (kind == 3)
                c.add(
                        c.random.nextInt(2 * LandCanvas.SIDE + 1) - LandCanvas.SIDE,
                        LandCanvas.CEILING - 1,
                        z,
                        "end_rod[facing=down]");
            else {
                int x = side * (17 + c.random.nextInt(11));
                if (c.top(x, z) < -5) c.add(x, c.top(x, z) + 1, z, "end_rod[facing=up]");
            }
        }
    }

    private static void island(LandCanvas c, double[] at) {
        double wide = at[3];
        for (int dx = (int) -wide - 1; dx <= wide + 1; dx++) {
            for (int dz = (int) -wide - 1; dz <= wide + 1; dz++) {
                double far = Math.hypot(dx, dz) / wide + .22 * NOISE.at(at[0] + dx, at[2] + dz, 3);
                if (far > 1) continue;
                int down = (int) Math.round((1 - far * far) * wide * 1.15 + NOISE.at(at[0] + dx, at[2] + dz, 1.7));
                for (int y = -down; y <= 0; y++)
                    c.set(
                            (int) at[0] + dx,
                            (int) at[1] + y,
                            (int) at[2] + dz,
                            NOISE.at(at[0] + dx, y, dz, 4) > .5 ? "end_stone_bricks" : "end_stone");
            }
        }
        for (int i = 0; i < 3; i++) {
            int x = (int) at[0] + c.random.nextInt(5) - 2;
            int z = (int) at[2] + c.random.nextInt(5) - 2;
            chorus(c, x, (int) at[1], z, 4 + c.random.nextInt(6));
        }
    }

    private static void chorus(LandCanvas c, int x, int z, int height) {
        if (edge(x, z) < -1 && c.get(x, c.top(x, z) + 1, z) == null) chorus(c, x, c.top(x, z), z, height);
    }

    /** A plant of the End: a stem that forks, with a flower on every end. */
    private static void chorus(LandCanvas c, int x, int y, int z, int height) {
        int fork = Math.max(1, height / 2);
        stem(c, x, y, z, height, "down=true,up=true");
        for (int side = -1; side <= 1; side += 2) {
            boolean across = c.random.nextBoolean();
            int bx = x + (across ? side : 0);
            int bz = z + (across ? 0 : side);
            String back = across ? side > 0 ? "west" : "east" : side > 0 ? "north" : "south";
            if (c.get(bx, y + fork, bz) != null) continue;
            c.set(bx, y + fork, bz, "chorus_plant[up=true," + back + "=true]");
            stem(c, bx, y + fork, bz, Math.max(1, height - fork - 1), "down=true,up=true");
        }
    }

    private static void stem(LandCanvas c, int x, int y, int z, int height, String joins) {
        for (int h = 1; h <= height; h++) c.set(x, y + h, z, "chorus_plant[" + joins + "]");
        c.set(x, y + height + 1, z, c.random.nextInt(3) == 0 ? "chorus_flower[age=5]" : "chorus_flower[age=0]");
    }

    /** A pillar from the bottom of the abyss with a crystal in a cage on its top. */
    private static void pillar(LandCanvas c, int x, int z, int top, double radius) {
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                if (Math.hypot(dx, dz) > radius + .3) continue;
                c.box(x + dx, LandCanvas.DEEPEST, z + dz, x + dx, top, z + dz, "obsidian");
            }
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean cage = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                for (int h = 1; h <= 4; h++) if (cage) c.set(x + dx, top + h, z + dz, "iron_bars");
                c.set(x + dx, top + 5, z + dz, cage ? "obsidian" : "iron_bars");
            }
        }
        c.set(x, top + 1, z, "bedrock");
        c.set(x, top + 2, z, "pearlescent_froglight");
        c.set(x, top + 3, z, "magenta_stained_glass");
    }

    /** A tower of the cities at the end of the world, on an island of its own, with a bridge to the land. */
    private static void city(LandCanvas c) {
        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -8; dz <= 8; dz++) {
                double far = Math.hypot(dx, dz) / 8 + .2 * NOISE.at(dx + 40, dz, 3);
                int down = (int) Math.round((1 - far * far) * 9);
                for (int y = -down; far <= 1 && y <= 2; y++) c.set(CITY_X + dx, y, CITY_Z + dz, "end_stone");
            }
        }
        floors(c, 3, 11, 3);
        floors(c, 12, 19, 5);
        floors(c, 20, 26, 3);
        for (int h = 0; h < 4; h++) {
            int half = 4 - h;
            c.box(
                    CITY_X - half,
                    27 + h,
                    CITY_Z - half,
                    CITY_X + half,
                    27 + h,
                    CITY_Z + half,
                    h % 2 == 0 ? "purpur_block" : "purpur_pillar");
        }
        c.box(CITY_X, 31, CITY_Z, CITY_X, 33, CITY_Z, "end_rod[facing=up]");
        for (int x = 12; x <= CITY_X - 4; x++) {
            for (int z = CITY_Z - 1; z <= CITY_Z + 1; z++) c.set(x, 3, z, "purpur_slab[type=top]");
        }
    }

    private static void floors(LandCanvas c, int from, int to, int half) {
        for (int dx = -half; dx <= half; dx++) {
            for (int dz = -half; dz <= half; dz++) {
                boolean sideX = Math.abs(dx) == half;
                boolean sideZ = Math.abs(dz) == half;
                c.set(CITY_X + dx, from, CITY_Z + dz, "end_stone_bricks");
                c.set(CITY_X + dx, to, CITY_Z + dz, "end_stone_bricks");
                if (!sideX && !sideZ) continue;
                for (int y = from + 1; y < to; y++) {
                    boolean window = (sideX ? Math.abs(dz) : Math.abs(dx)) % 2 == 1 && (y - from) % 4 > 1;
                    c.set(
                            CITY_X + dx,
                            y,
                            CITY_Z + dz,
                            sideX && sideZ ? "purpur_pillar" : window ? "magenta_stained_glass" : "purpur_block");
                }
            }
        }
        for (int corner = 0; corner < 4; corner++) {
            int dx = corner % 2 == 0 ? half + 1 : -half - 1;
            int dz = corner < 2 ? half : -half;
            c.set(CITY_X + dx, to - 1, CITY_Z + dz, "end_rod[facing=" + (dx > 0 ? "east" : "west") + "]");
        }
    }
}
