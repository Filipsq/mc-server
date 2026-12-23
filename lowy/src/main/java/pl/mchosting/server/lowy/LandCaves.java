package pl.mchosting.server.lowy;

/** Jaskinie: a closed cave with teeth of stone, a split geode, a mine railway overhead and a green lake at its end. */
final class LandCaves implements Land {

    private static final Noise NOISE = new Noise(1111);
    private static final int LAKE_X = -6;
    private static final int LAKE_Z = 64;
    private static final int TRACK_Z = 35;
    private static final String[] ORES = {
        "coal_ore", "iron_ore", "copper_ore", "gold_ore", "redstone_ore", "lapis_ore", "diamond_ore", "emerald_ore"
    };

    private static double lake(int x, int z) {
        return Math.hypot((x - LAKE_X) / 1.2, (z - LAKE_Z) / 1.35) + 1.4 * NOISE.at(x, z, 5);
    }

    /** Green and damp at the far end, dry stone at the entrance. */
    private static double lush(int x, int z) {
        return (z - 50) / 9.0 + 1.6 * NOISE.at(x, z, 7);
    }

    private static String rock(int x, int y, int z) {
        double vein = NOISE.at(x + 400, y, z, 3.2);
        if (vein > .62) return ORES[(int) (Math.abs(NOISE.at(x / 9, y / 9 + 300, z / 9, 1.7)) * 23) % ORES.length];
        double spot = NOISE.at(x, y * 1.5, z, 8);
        if (lush(x, z) + NOISE.at(x, y, z, 4) > .6) return spot > .1 ? "moss_block" : spot > -.2 ? "stone" : "clay";
        if (z > 24 && z < 52 && spot < .05) return "dripstone_block";
        return spot > .3 ? "andesite" : spot > -.1 ? "stone" : spot > -.35 ? "tuff" : "deepslate";
    }

    @Override
    public int height(int x, int z) {
        double land = 1.6 + 1.7 * NOISE.at(x, z, 8);
        double side = Math.abs(x) - 14 - 3 * NOISE.at(x < 0 ? 0 : 60, z, 8);
        land += Noise.rise(side, 0, 9) * (7 + 3.5 * NOISE.at(x < 0 ? 300 : 400, z, 7))
                + (side > 2 ? 1.5 * NOISE.at(x, z, 3) : 0);
        land = Math.min(land, Math.max(0, (lake(x, z) - 7.4) * .8));
        if (z < 5) land = Math.min(land, Math.max(1, Math.abs(x) - 16));
        return (int) Math.round(Math.clamp(land, 0, Math.abs(x) <= LandCanvas.OPEN_SIDE ? 3 : 13));
    }

    @Override
    public String biome() {
        return "lush_caves";
    }

    @Override
    public void draw(LandCanvas c) {
        c.ground(this, (x, y, z, depth, top) -> depth == 0 && lush(x, z) > .3 ? "moss_block" : rock(x, y, z));
        c.walls((side, y, z) -> rock(side * LandCanvas.WALL, y, z));
        c.vault(
                (x, z) -> 31.5
                        - 14 * Math.pow(Math.abs(x) / 28.0, 2.6)
                        + 4.5 * NOISE.at(x, z, 8)
                        + 1.4 * NOISE.at(x, z, 3),
                (x, y, z, depth, top) -> rock(x, y, z));
        c.bulge(5, (x, y, z, depth, top) -> rock(x, y, z));
        c.gate(
                LandCanvas.Arch.round(19, 7, 23),
                LandCanvas.CEILING,
                "polished_tuff",
                "ochre_froglight",
                "tuff",
                "stone",
                "dripstone_block",
                "andesite");
        teeth(c);
        geode(c);
        track(c);
        green(c);
        c.meadow(
                14,
                (x, z) -> lush(x, z) < .3 && (x < 15 || Math.abs(z - 19) > 11),
                "brown_mushroom",
                "dead_bush",
                "red_mushroom");
    }

    private static void teeth(LandCanvas c) {
        for (int i = 0; i < 90; i++) {
            int x = c.random.nextInt(2 * LandCanvas.SIDE - 2) - LandCanvas.SIDE + 1;
            int z = 5 + c.random.nextInt(77);
            if (Math.abs(z - TRACK_Z) < 5) continue;
            int roof = LandCanvas.CEILING;
            while (roof > c.top(x, z) + 3 && c.get(x, roof - 1, z) != null) roof--;
            if (i % 3 == 0 && Math.abs(x) > 13 && lake(x, z) > 9 && !c.nearMachine(x, z))
                tooth(c, x, c.top(x, z), z, 1, 3 + c.random.nextInt(7));
            else tooth(c, x, roof, z, -1, 3 + c.random.nextInt(9));
        }
    }

    /** A stalactite ({@code way} -1) or a stalagmite (1). */
    private static void tooth(LandCanvas c, int x, int y, int z, int way, int length) {
        double thick = .7 + length * .17;
        String body = lush(x, z) > .8 ? "moss_block" : "dripstone_block";
        for (int i = 0; i < length; i++) {
            double radius = thick * (1 - (double) i / length);
            if (i >= length - 2) break;
            c.blob(x, y + way * i, z, radius + .2, .5, radius + .2, .3, body);
        }
        String side = "vertical_direction=" + (way < 0 ? "down" : "up") + "]";
        c.add(x, y + way * (length - 2), z, "pointed_dripstone[thickness=frustum," + side);
        c.add(x, y + way * (length - 1), z, "pointed_dripstone[thickness=tip," + side);
    }

    /** A hollow stone twenty blocks high, full of crystals and split so that the hunters look in. */
    private static void geode(LandCanvas c) {
        double cx = 19.5;
        double cy = 11;
        double cz = 19;
        for (int x = 13; x <= LandCanvas.WALL + 3; x++) {
            for (int y = 0; y <= 23; y++) {
                for (int z = 6; z <= 32; z++) {
                    double far = Math.sqrt(LandCanvas.square(x - cx)
                                    + LandCanvas.square(y - cy)
                                    + LandCanvas.square((z - cz) * .92))
                            + .5 * NOISE.at(x, y, z, 3);
                    if (far > 11) continue;
                    boolean split = x < 17.5 + 1.6 * NOISE.at(y, z, 2.5);
                    if (split || far < 7.9) {
                        if (far < 9.4) c.set(x, y, z, LandCanvas.AIR);
                    } else if (far > 10) {
                        c.set(x, y, z, "smooth_basalt");
                    } else if (far > 9) {
                        c.set(x, y, z, "calcite");
                    } else {
                        c.set(x, y, z, c.noise.grain(x, y, z) < .2 ? "budding_amethyst" : "amethyst_block");
                    }
                }
            }
        }
        for (int x = 17; x <= LandCanvas.SIDE; x++) {
            for (int y = 2; y <= 20; y++) {
                for (int z = 8; z <= 30; z++) {
                    if (c.get(x, y, z) == null && c.random.nextInt(5) < 2) crystal(c, x, y, z);
                }
            }
        }
    }

    /** A crystal growing out of the amethyst next to this place, if there is some. */
    private static void crystal(LandCanvas c, int x, int y, int z) {
        String facing = amethyst(c, x + 1, y, z)
                ? "west"
                : amethyst(c, x, y - 1, z)
                        ? "up"
                        : amethyst(c, x, y + 1, z)
                                ? "down"
                                : amethyst(c, x, y, z - 1) ? "south" : amethyst(c, x, y, z + 1) ? "north" : null;
        if (facing == null) return;
        String kind = c.random.nextInt(4) == 0 ? "large_amethyst_bud" : "amethyst_cluster";
        c.set(x, y, z, kind + "[facing=" + facing + "]");
    }

    private static boolean amethyst(LandCanvas c, int x, int y, int z) {
        String block = c.get(x, y, z);
        return "amethyst_block".equals(block) || "budding_amethyst".equals(block);
    }

    /** A railway of miners on tall trestles, from one hole in the wall to another. */
    private static void track(LandCanvas c) {
        int y = 17;
        for (int side = -1; side <= 1; side += 2) {
            // The hole goes on into the dark.
            c.box(
                    side * (LandCanvas.WALL + 1),
                    y,
                    TRACK_Z - 3,
                    side * (LandCanvas.WALL + 3),
                    y + 5,
                    TRACK_Z + 3,
                    "black_concrete");
            c.box(side * 24, y + 1, TRACK_Z - 2, side * (LandCanvas.WALL + 2), y + 4, TRACK_Z + 2, LandCanvas.AIR);
            c.box(side * 24, y + 5, TRACK_Z - 3, side * LandCanvas.WALL, y + 5, TRACK_Z + 3, "tuff");
            c.box(side * 27, y, TRACK_Z - 3, side * 27, y + 5, TRACK_Z - 3, "spruce_log");
            c.box(side * 27, y, TRACK_Z + 3, side * 27, y + 5, TRACK_Z + 3, "spruce_log");
            c.box(side * 27, y + 5, TRACK_Z - 3, side * 27, y + 5, TRACK_Z + 3, "stripped_spruce_log[axis=z]");
        }
        for (int x = -LandCanvas.WALL; x <= LandCanvas.WALL; x++) {
            for (int dz = -1; dz <= 1; dz++)
                if (dz == 0 || c.noise.grain(x, 9, dz) > .12) c.set(x, y, TRACK_Z + dz, "spruce_planks");
            c.set(x, y + 1, TRACK_Z, "rail[shape=east_west]");
            if (Math.floorMod(x, 9) == 4) c.set(x, y - 1, TRACK_Z + 1, "lantern[hanging=true]");
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int post = 13; post <= 23; post += 5) {
                for (int dz = -1; dz <= 1; dz += 2) c.post(side * post, y - 1, TRACK_Z + dz, "stripped_spruce_log");
                for (int h = c.top(side * post, TRACK_Z) + 3; h < y; h += 4)
                    c.set(side * post, h, TRACK_Z, "spruce_planks");
            }
        }
        // Two loaded carts.
        for (int x : new int[] {-4, 7}) {
            c.set(x, y + 1, TRACK_Z, "cauldron");
            c.set(x, y + 2, TRACK_Z, x < 0 ? "raw_gold_block" : "raw_iron_block");
        }
    }

    private static void green(LandCanvas c) {
        for (int x = -LandCanvas.SIDE; x <= LandCanvas.SIDE; x++) {
            for (int z = 3; z < LandCanvas.DEPTH; z++) {
                double far = lake(x, z);
                if (far < 6.8 && c.top(x, z) == 0) {
                    c.set(x, 0, z, "water");
                    c.set(x, -1, z, NOISE.at(x, z, 2.5) > .45 ? "verdant_froglight" : "clay");
                } else if (far < 8.5 && c.top(x, z) < 3) {
                    c.pave(x, z, "clay");
                }
            }
        }
        for (int i = 0; i < 40; i++) {
            int x = LAKE_X + c.random.nextInt(19) - 9;
            int z = LAKE_Z + c.random.nextInt(21) - 10;
            if (!"water".equals(c.get(x, 0, z)) || c.get(x, 1, z) != null) continue;
            if (i % 3 == 0) {
                c.set(x, 1, z, "big_dripleaf_stem[facing=north]");
                c.set(x, 2, z, "big_dripleaf[facing=north,tilt=none]");
            } else {
                c.set(x, 1, z, "lily_pad");
            }
        }
        for (int[] tree : new int[][] {{16, 60, 6}, {-20, 73, 7}, {19, 76, 8}, {-21, 56, 5}}) {
            int y = c.top(tree[0], tree[1]);
            c.box(tree[0], y + 1, tree[1], tree[0], y + tree[2], tree[1], "oak_log");
            c.crown(tree[0], y + tree[2] + 1, tree[1], 3.6, 2.2, "flowering_azalea_leaves");
        }
        c.hang(
                5,
                9,
                block -> block.equals("moss_block") || block.equals("clay"),
                "cave_vines_plant[berries=true]",
                "cave_vines[age=25,berries=true]");
        c.hang(26, 1, block -> block.equals("moss_block"), "", "spore_blossom");
        c.meadow(
                4,
                (x, z) -> lush(x, z) > .3,
                "short_grass",
                "moss_carpet",
                "fern",
                "azalea",
                "flowering_azalea",
                "tall_grass",
                "moss_carpet");
    }
}
