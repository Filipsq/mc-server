package pl.mchosting.server.lowy;

/** Łąka: farmland between green hills, with a brook, a windmill, a barn and an old oak. */
final class LandMeadow implements Land {

    private static final Noise NOISE = new Noise(101);
    private static final int MILL_X = -19;
    private static final int MILL_Z = 34;
    private static final int BARN_X = 20;
    private static final int BARN_Z = 58;
    private static final int OAK_X = -18;
    private static final int OAK_Z = 64;

    private static double brook(double z) {
        return 5.5 * Math.sin(z / 12.5 + .6) - 1;
    }

    private static double path(double z) {
        return 6 * Math.sin(z / 19 + 2.6) + 2;
    }

    @Override
    public int height(int x, int z) {
        double hills = 1.4 + 1.6 * NOISE.at(x, z, 13);
        double side = Math.abs(x) - 14 - 2.5 * NOISE.at(x < 0 ? 0 : 50, z, 17);
        hills += Noise.rise(side, 0, 13) * (12 + 4.5 * NOISE.at(x < 0 ? 300 : 400, z, 15) + 1.5 * NOISE.at(x, z, 5));
        hills = pad(hills, x, z, MILL_X, MILL_Z, 5, 5);
        hills = pad(hills, x, z, BARN_X, BARN_Z - 14, 9, 1);
        hills = pad(hills, x, z, BARN_X + 1, BARN_Z + 6, 8, 2);
        hills = pad(hills, x, z, OAK_X, OAK_Z, 4, 4);
        double water = Math.abs(x - brook(z));
        hills = Math.min(hills, Math.max(0, (water - 3.2) * .7));
        if (z < 6) hills = Math.min(hills, Math.max(0, z - 3) + Math.max(0, Math.abs(x) - 14) * 1.5);
        return (int) Math.round(Math.abs(x) <= LandCanvas.OPEN_SIDE ? Math.min(hills, 3) : hills);
    }

    /** Level ground around a place, sloping into the land further out. */
    static double pad(double height, int x, int z, int px, int pz, double radius, double level) {
        return Noise.mix(level, height, Noise.rise(Math.hypot(x - px, z - pz), radius, radius + 5));
    }

    @Override
    public String biome() {
        return "sunflower_plains";
    }

    @Override
    public void draw(LandCanvas c) {
        c.ground(this, (x, y, z, depth, top) -> {
            // Grass shows brown sides on a slope; moss keeps the hills green.
            boolean bank = c.slope(x, z) > 0 && NOISE.at(x, y, z, 5) > -.25;
            return depth == 0
                    ? bank ? "moss_block" : "grass_block"
                    : depth < 3 ? bank ? "moss_block" : "dirt" : "stone";
        });
        c.walls((side, y, z) -> y <= c.top(side * LandCanvas.SIDE, z) ? "dirt" : LandCanvas.SKY);
        c.ceiling((x, y, z) -> LandCanvas.SKY);
        waters(c);
        c.gate(
                LandCanvas.Arch.round(20, 13, 25),
                28,
                "stripped_oak_log",
                "ochre_froglight",
                "moss_block",
                "oak_leaves",
                "mossy_cobblestone");
        mill(c);
        field(c);
        barn(c);
        LandTrees.giant(c, OAK_X, OAK_Z, 10, 1.7, 5, .55, 5.5, "oak_log", "oak_wood", "oak_leaves");
        c.set(OAK_X + 2, c.top(OAK_X, OAK_Z) + 6, OAK_Z - 1, "bee_nest[facing=north]");
        balloon(c, 17, 27, 24);
        hedges(c);
        lamps(c);
        flowers(c);
    }

    private static void waters(LandCanvas c) {
        for (int z = 3; z < LandCanvas.DEPTH; z++) {
            for (int x = -LandCanvas.SIDE; x <= LandCanvas.SIDE; x++) {
                double far = Math.abs(x - brook(z));
                double way = Math.abs(x - path(z) - .8 * NOISE.at(x, z, 4));
                if (far < 1.7) {
                    c.set(x, 0, z, "water");
                    c.set(x, -1, z, "clay");
                } else if (far < 3.4 && NOISE.at(x, z, 4) > -.1) {
                    c.pave(x, z, c.noise.grain(x, 0, z) < .3 ? "gravel" : "sand");
                }
                if (way > 1.7) continue;
                if (far < 3.2) {
                    c.set(x, 1, z, far > 2.4 ? "spruce_slab[type=bottom]" : "spruce_planks");
                } else {
                    c.pave(x, z, "dirt_path");
                }
            }
        }
    }

    /** The windmill: a round tower with four sails turned to the hunters. */
    private static void mill(LandCanvas c) {
        int y = c.top(MILL_X, MILL_Z);
        for (int h = 0; h <= 14; h++) {
            double radius = 4.3 - h * .11;
            for (int dx = -5; dx <= 5; dx++) {
                for (int dz = -5; dz <= 5; dz++) {
                    double far = Math.hypot(dx, dz);
                    if (far > radius) continue;
                    int x = MILL_X + dx;
                    int z = MILL_Z + dz;
                    boolean band = h % 5 == 0;
                    boolean window = h % 5 == 3 && (dx == 0 || dz == 0);
                    c.set(
                            x,
                            y + h,
                            z,
                            h < 2
                                    ? "cobblestone"
                                    : window
                                            ? "yellow_stained_glass"
                                            : band
                                                    ? "stripped_spruce_wood"
                                                    : c.pickAt(x, y + h, z, "calcite", "calcite", "diorite"));
                }
            }
        }
        for (int h = 0; h <= 5; h++) {
            c.blob(
                    MILL_X,
                    y + 15 + h,
                    MILL_Z,
                    4.6 - h * .9,
                    .6,
                    4.6 - h * .9,
                    0,
                    h % 2 == 0 ? "dark_oak_planks" : "spruce_planks");
        }
        int hub = y + 13;
        int front = MILL_Z - 5;
        c.box(MILL_X, hub, front, MILL_X, hub, MILL_Z - 3, "stripped_dark_oak_log[axis=z]");
        for (int i = 0; i < 4; i++) {
            double angle = .42 + i * Math.PI / 2;
            double ox = Math.cos(angle);
            double oy = Math.sin(angle);
            for (double far = 1; far <= 8.6; far += .5) {
                c.set((int) Math.round(MILL_X + ox * far), (int) Math.round(hub + oy * far), front, "dark_oak_planks");
                for (double out = 1; out <= 2 && far > 2; out += .5) {
                    c.add(
                            (int) Math.round(MILL_X + ox * far - oy * out),
                            (int) Math.round(hub + oy * far + ox * out),
                            front,
                            "white_wool");
                }
            }
        }
        c.set(MILL_X + 1, y + 1, MILL_Z - 4, "spruce_door[facing=south,half=lower]");
        c.set(MILL_X + 1, y + 2, MILL_Z - 4, "spruce_door[facing=south,half=upper]");
    }

    private static void barn(LandCanvas c) {
        int y = LandHouses.house(
                c,
                15,
                BARN_Z,
                25,
                BARN_Z + 12,
                6,
                true,
                new LandHouses.House(
                        "quartz_pillar",
                        "mangrove_planks",
                        "dark_oak",
                        "dark_oak_planks",
                        "white_stained_glass",
                        "stone_bricks"));
        // The big door with a white cross, and the window of the hayloft over it.
        for (int dx = -3; dx <= 3; dx++) {
            for (int dy = 1; dy <= 5; dy++) {
                boolean frame = Math.abs(dx) == 3 || dy == 5;
                boolean cross = dy < 5 && Math.abs(Math.abs(dx) - Math.abs(dy - 2.5)) < .8;
                c.set(20 + dx, y + dy, BARN_Z, frame || cross ? "smooth_quartz" : "mangrove_planks");
            }
        }
        c.box(19, y + 8, BARN_Z, 21, y + 9, BARN_Z, "smooth_quartz");
        c.set(20, y + 8, BARN_Z, "hay_block");
        c.set(20, y + 9, BARN_Z, "hay_block");
    }

    /** A striped balloon over the hills. */
    private static void balloon(LandCanvas c, int x, int y, int z) {
        String[] stripes = {"red_wool", "white_wool", "yellow_wool", "white_wool"};
        for (int dy = -7; dy <= 6; dy++) {
            double radius = dy >= -1 ? 5.6 * Math.sqrt(1 - LandCanvas.square(dy / 6.6)) : 5.5 + (dy + 1) * .68;
            for (int dx = -6; dx <= 6; dx++) {
                for (int dz = -6; dz <= 6; dz++) {
                    double far = Math.hypot(dx, dz);
                    if (far > radius || far < radius - 1.5 && dy > -7 && dy < 5) continue;
                    int stripe = (int) Math.floor((Math.atan2(dz, dx) / Math.TAU + 1) * 16) % 4;
                    c.set(x + dx, y + dy, z + dz, dy == 6 || dy == -7 ? "red_wool" : stripes[stripe]);
                }
            }
        }
        c.box(x - 1, y - 11, z - 1, x + 1, y - 10, z + 1, "spruce_planks");
        c.box(x, y - 10, z, x, y - 10, z, "hay_block");
        for (int dx = -1; dx <= 1; dx += 2) {
            for (int dz = -1; dz <= 1; dz += 2) c.box(x + dx, y - 9, z + dz, x + dx, y - 8, z + dz, "spruce_fence");
        }
    }

    /** Wheat, carrots and sunflowers in rows behind a fence, with hay before the barn. */
    private static void field(LandCanvas c) {
        for (int x = 14; x <= 26; x++) {
            for (int z = BARN_Z - 20; z <= BARN_Z - 8; z++) {
                int y = c.top(x, z);
                boolean fence = x == 14 || x == 26 || z == BARN_Z - 20 || z == BARN_Z - 8;
                if (fence) {
                    c.set(x, y + 1, z, "oak_fence");
                } else if (x == 20) {
                    c.set(x, y, z, "water");
                } else {
                    c.set(x, y, z, "farmland[moisture=7]");
                    c.set(x, y + 1, z, x < 18 ? "carrots[age=7]" : "wheat[age=7]");
                }
            }
        }
        int y = c.top(19, BARN_Z - 14);
        c.set(19, y + 1, BARN_Z - 14, "oak_fence");
        c.set(19, y + 2, BARN_Z - 14, "hay_block");
        c.set(18, y + 2, BARN_Z - 14, "oak_fence");
        c.set(20, y + 2, BARN_Z - 14, "oak_fence");
        c.set(19, y + 3, BARN_Z - 14, "carved_pumpkin[facing=north]");
        for (int[] bale :
                new int[][] {{14, 3, 0}, {15, 3, 0}, {14, 3, 1}, {25, 4, 0}, {26, 4, 0}, {26, 4, 1}, {13, 6, 0}}) {
            int bz = BARN_Z - bale[1];
            c.set(bale[0], c.top(bale[0], bz) + 1 + bale[2], bz, bale[2] == 0 ? "hay_block[axis=x]" : "hay_block");
        }
    }

    private static void hedges(LandCanvas c) {
        for (int side = -1; side <= 1; side += 2) {
            for (int z = 7; z < LandCanvas.DEPTH; z += 5 + c.random.nextInt(4)) {
                int x = side * (23 + c.random.nextInt(5));
                if (c.get(x, c.top(x, z) + 2, z) != null) continue;
                LandTrees.leafy(
                        c,
                        x,
                        z,
                        4 + c.random.nextInt(3),
                        c.random.nextInt(3) == 0 ? "birch_log" : "oak_log",
                        c.random.nextInt(3) == 0 ? "birch_leaves" : "oak_leaves");
            }
        }
        LandTrees.boulder(c, 13, 14, 2, "mossy_cobblestone", "stone", "andesite");
        LandTrees.boulder(c, -13, 50, 1.6, "stone", "mossy_cobblestone");
        for (int i = 0; i < 14; i++) {
            LandTrees.bush(
                    c,
                    (i % 2 == 0 ? -1 : 1) * (13 + c.random.nextInt(9)),
                    6 + c.random.nextInt(75),
                    c.random(1, 1.7),
                    "flowering_azalea_leaves");
        }
    }

    /** Posts with lanterns along the path. */
    private static void lamps(LandCanvas c) {
        for (int z = 9; z < LandCanvas.DEPTH; z += 15) {
            int side = z % 2 == 0 ? 3 : -3;
            int x = (int) Math.round(path(z)) + side;
            if (Math.abs(x - brook(z)) < 3) x -= 2 * side;
            int y = c.top(x, z);
            c.box(x, y + 1, z, x, y + 2, z, "spruce_fence");
            c.set(x, y + 3, z, "lantern");
        }
    }

    private static void flowers(LandCanvas c) {
        // Every kind of flower keeps to its own patches.
        c.meadow(3, (x, z) -> NOISE.at(x, z, 9) > .3, "poppy", "poppy", "red_tulip");
        c.meadow(3, (x, z) -> NOISE.at(x + 90, z, 9) > .34, "cornflower", "allium", "cornflower");
        c.meadow(4, (x, z) -> NOISE.at(x, z + 90, 10) > .36, "dandelion", "oxeye_daisy", "orange_tulip");
        c.meadow(
                5,
                (x, z) -> NOISE.at(x + 33, z + 44, 8) > .3,
                "pink_petals[flower_amount=4]",
                "wildflowers[flower_amount=4]");
        c.meadow(26, (x, z) -> Math.abs(x) > 12, "sunflower", "lilac", "rose_bush");
        c.meadow(
                6,
                (x, z) -> true,
                "short_grass",
                "short_grass",
                "short_grass",
                "short_grass",
                "short_grass",
                "tall_grass");
    }
}
