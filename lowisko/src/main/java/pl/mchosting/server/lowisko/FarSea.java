package pl.mchosting.server.lowisko;

/** The places far out, for those with a better boat: some funny, some eerie, and the teeth around the Abyss. */
final class FarSea {

    static final OpenSea.Bank CASTAWAY = new OpenSea.Bank(-64, 156, 14, 10, 2.3, 0.5, "sand");
    static final OpenSea.Bank MUSHROOMS = new OpenSea.Bank(-424, 312, 21, 17, 4.6, 0.6, "mycelium");
    static final int BALLOON_X = -160;
    static final int BALLOON_Z = 232;
    static final int PIRATES_X = -452;
    static final int PIRATES_Z = 166;

    static final int GHOST_X = -520;
    static final int GHOST_Z = -272;
    static final int HAND_X = -588;
    static final int HAND_Z = -88;
    static final int SMOKERS_X = -548;
    static final int SMOKERS_Z = 52;

    private static final int SEA = Harbour.SEA;

    /** Beside his treasure, on the free part of the deck. */
    static final Isle.Stand PIRATE =
            new Isle.Stand(Isle.Role.PIRAT, Island.ZATOKA, PIRATES_X - 1.5, SEA + 1, PIRATES_Z + 3.5, 0);

    private static final String BARREL = "barrel[facing=up,open=false]";

    private FarSea() {}

    static void build(Plan plan) {
        castaway(new Site(plan, CASTAWAY.x(), CASTAWAY.z()));
        mushrooms(new Site(plan, MUSHROOMS.x(), MUSHROOMS.z()));
        balloon(new Site(plan, BALLOON_X, BALLOON_Z));
        pirates(new Site(plan, PIRATES_X, PIRATES_Z));
        ghost(new Site(plan, GHOST_X, GHOST_Z));
        hand(new Site(plan, HAND_X, HAND_Z));
        smokers(new Site(plan, SMOKERS_X, SMOKERS_Z));
        teeth(new Site(plan, Sea.ABYSS_X, Sea.ABYSS_Z));
    }

    private static final String[] SOS = {"### ### ###", "#   # # #  ", "### # # ###", "  # # #   #", "### ### ###"};

    /** Palms, a raft that never got away, a hut of leaves and three letters that are read far out at sea. */
    private static void castaway(Site site) {
        site.palm(-7, -3, 11, -4, -2);
        site.palm(-5, 6, 8, -2, 3);
        site.palm(10, 3, 7, 3, 2);
        for (int row = 0; row < SOS.length; row++) {
            for (int at = 0; at < SOS[row].length(); at++) {
                int dx = at - 3;
                int dz = row - 1;
                int top = site.floor(dx, dz);
                if (SOS[row].charAt(at) == '#' && top >= SEA) {
                    site.set(dx, top + 1, dz, Plan.slab("dark_oak", false));
                }
            }
        }
        sail(site, -1, -8);
        shelter(site, -10, 2);
        int camp = site.floor(-4, -5);
        site.set(-4, camp + 1, -5, "campfire[facing=north,lit=true,signal_fire=true,waterlogged=false]");
        for (int[] log : new int[][] {{-6, -5}, {-4, -3}}) {
            site.set(
                    log[0],
                    site.floor(log[0], log[1]) + 1,
                    log[1],
                    "stripped_oak_log[axis=" + (log[0] == -6 ? "z" : "x") + "]");
        }
        for (int dx = 11; dx <= 16; dx++) {
            for (int dz = -4; dz <= 0; dz++) {
                site.set(dx, SEA, dz, Math.floorMod(dz, 2) == 0 ? "stripped_oak_log[axis=x]" : "oak_log[axis=x]");
            }
        }
        site.box(13, SEA + 1, -2, 13, SEA + 5, -2, "spruce_fence");
        site.box(13, SEA + 3, -1, 13, SEA + 5, -1, "white_wool");
        site.set(13, SEA + 4, 0, "white_wool");
        site.set(15, SEA + 1, -3, BARREL);
        // What the waves have brought: wood, a barrel, and coral that has settled around the island.
        site.set(5, site.floor(5, 7) + 1, 7, "stripped_spruce_log[axis=x]");
        site.set(6, site.floor(6, 7) + 1, 7, "stripped_spruce_log[axis=x]");
        site.set(1, site.floor(1, 7) + 1, 7, BARREL);
        String[] corals = {"tube", "brain", "bubble", "fire", "horn"};
        for (int dx = -24; dx <= 24; dx++) {
            for (int dz = -18; dz <= 18; dz++) {
                int top = site.floor(dx, dz);
                double roll = Harbour.chance(site.x() + dx, site.z() + dz, 803);
                if (top >= SEA - 6 && top <= SEA - 2 && roll < 0.16) {
                    String kind = Site.patch(site.x() + dx, site.z() + dz, 5, 804, corals);
                    site.soft(
                            dx,
                            top + 1,
                            dz,
                            roll < 0.05
                                    ? "seagrass"
                                    : kind + "_coral" + (roll < 0.1 ? "" : "_fan") + "[waterlogged=true]");
                } else if (top == SEA && roll < 0.04) {
                    site.soft(dx, top + 1, dz, "dead_bush");
                }
            }
        }
    }

    /** The sail of the lost ship between two poles, with red letters for ships from the north and from the south. */
    private static void sail(Site site, int west, int dz) {
        for (int side = 0; side <= 1; side++) {
            for (int across = 0; across <= 12; across++) {
                for (int up = 0; up <= 6; up++) {
                    int row = 5 - up;
                    int at = side == 0 ? 11 - across : across - 1;
                    boolean letter = row >= 0 && row <= 4 && at >= 0 && at <= 10 && SOS[row].charAt(at) == '#';
                    boolean torn = up == 0 && (across + 1) % 5 < 2 || up == 6 && across == 5;
                    if (!torn) {
                        site.set(west + across, SEA + 4 + up, dz + side, letter ? "red_wool" : "white_wool");
                    }
                }
            }
        }
        for (int pole : new int[] {west - 1, west + 13}) {
            for (int side = 0; side <= 1; side++) {
                site.pile(pole, dz + side, SEA + 11, "stripped_spruce_log[axis=y]");
            }
            site.set(pole, SEA + 12, dz, Plan.lantern(false));
        }
        site.box(west, SEA + 11, dz, west + 12, SEA + 11, dz, "spruce_fence");
    }

    /** A roof of leaves on the sand, open towards the fire, with a bed of hay and a lamp. */
    private static void shelter(Site site, int west, int middle) {
        int ground = site.floor(west + 2, middle);
        for (int dx = west; dx <= west + 4; dx++) {
            boolean rim = dx == west || dx == west + 4;
            for (int step = 0; step <= 3; step++) {
                for (int side : new int[] {-1, 1}) {
                    int dz = middle + side * (3 - step);
                    int low = step == 0 ? site.floor(dx, dz) + 1 : ground + 1 + step;
                    site.box(
                            dx,
                            low,
                            dz,
                            dx,
                            Math.max(low, ground + 1 + step),
                            dz,
                            rim
                                    ? "stripped_jungle_log[axis=y]"
                                    : (dx + step) % 3 == 0 ? "hay_block[axis=x]" : "jungle_leaves[persistent=true]");
                }
            }
            for (int dz = middle - 2; dz <= middle + 2; dz++) {
                for (int y = ground + 1; y <= ground + 3 - Math.abs(dz - middle); y++) {
                    site.set(dx, y, dz, "air");
                }
                site.set(dx, ground, dz, "sand");
                if (site.floor(dx, dz) < ground - 1) {
                    site.pile(dx, dz, ground - 1, "sandstone");
                }
            }
        }
        site.set(west + 2, ground + 3, middle, Plan.lantern(true));
        site.set(west + 1, ground + 1, middle + 1, "hay_block[axis=x]");
        site.set(west + 2, ground + 1, middle + 1, "hay_block[axis=x]");
        site.set(west + 1, ground + 1, middle - 1, BARREL);
    }

    /** Mushrooms as tall as houses; somebody small lives in one of them. */
    private static void mushrooms(Site site) {
        for (int dx = -22; dx <= 22; dx++) {
            for (int dz = -18; dz <= 18; dz++) {
                int top = site.floor(dx, dz);
                double roll = Harbour.chance(site.x() + dx, site.z() + dz, 811);
                if (top > SEA && roll < 0.09) {
                    site.set(dx, top + 1, dz, roll < 0.045 ? "red_mushroom" : "brown_mushroom");
                } else if (top > SEA && roll > 0.985) {
                    site.set(dx, top, dz, "shroomlight");
                }
            }
        }
        mushroom(site, 0, 0, 13, 7.4, "red_mushroom_block");
        mushroom(site, -11, 5, 8, 5.2, "brown_mushroom_block");
        mushroom(site, 10, -5, 9, 5, "red_mushroom_block");
        mushroom(site, 8, 8, 5, 3.6, "brown_mushroom_block");
        mushroom(site, -9, -7, 6, 4, "red_mushroom_block");
        int ground = site.floor(0, 0);
        site.box(3, ground + 1, 0, 3, ground + 2, 0, "spruce_planks");
        site.set(4, ground + 3, 0, Plan.lantern(true));
        site.set(4, ground + 4, 0, "mushroom_stem");
        site.set(3, ground + 6, 1, "ochre_froglight[axis=y]");
        site.set(3, ground + 6, -1, "ochre_froglight[axis=y]");
    }

    private static void mushroom(Site site, int cx, int cz, int tall, double wide, String cap) {
        int ground = site.floor(cx, cz);
        double stem = wide * 0.42;
        for (int y = ground - 2; y <= ground + tall; y++) {
            double here = stem * (1.12 - 0.3 * (y - ground) / tall);
            site.round(cx, y, cz, 0, here, "mushroom_stem");
        }
        boolean red = cap.startsWith("red");
        double high = red ? wide * 0.72 : wide * 0.3;
        int under = ground + tall;
        site.shell(cx, under, cz, wide, high, wide, 0, (x, y, z) -> {
            if (y < under) {
                return null;
            }
            double flat = Math.hypot(x - site.x() - cx, z - site.z() - cz);
            if (y == under && flat < wide - 1.6) {
                return Math.abs(flat - wide * 0.55) < 0.6 ? "shroomlight" : "mushroom_stem";
            }
            boolean dot = red && dotted(x - site.x() - cx, y - under, z - site.z() - cz, wide, high);
            return dot ? "white_wool" : cap;
        });
    }

    /** The white dots of a red cap, spread evenly from its rim to its top. */
    private static boolean dotted(double dx, double dy, double dz, double wide, double high) {
        int dots = (int) (wide * 2.2);
        double size = wide > 6 ? 1.5 : 1.05;
        for (int i = 0; i < dots; i++) {
            double up = (i + 0.7) / dots;
            double out = wide * Math.sqrt(1 - up * up);
            double turn = i * 2.4;
            if (Math.hypot(Math.hypot(dx - out * Math.cos(turn), dz - out * Math.sin(turn)), dy - up * high) < size) {
                return true;
            }
        }
        return false;
    }

    /** A balloon that came down here; its cloth still holds some air. */
    private static void balloon(Site site) {
        String[] cloth = {"red_wool", "yellow_wool", "white_wool", "light_blue_wool"};
        for (int dx = -11; dx <= 11; dx++) {
            for (int dz = -11; dz <= 11; dz++) {
                for (int y = SEA - 2; y <= SEA + 17; y++) {
                    double sag = (y - SEA - 7) / 9.4;
                    double lean = (y - SEA) * 0.18;
                    double away = Math.hypot(Math.hypot((dx - lean + 1) / 10.0, dz / 9.4), sag);
                    boolean torn = Math.hypot(Math.hypot(dx - 7, dz - 5), y - SEA - 5) < 5.2;
                    if (away > 1 || away < 0.88 || torn) {
                        continue;
                    }
                    int stripe = (int) Math.floor((Math.atan2(dz, dx - lean + 1) + Math.PI) * 12 / (2 * Math.PI));
                    site.set(dx, y, dz, y == SEA + 7 || y == SEA + 8 ? "white_wool" : cloth[Math.floorMod(stripe, 4)]);
                }
            }
        }
        // The basket floats beside it on its side.
        for (int dx = 13; dx <= 17; dx++) {
            for (int dz = 5; dz <= 9; dz++) {
                boolean edge = dx == 13 || dx == 17 || dz == 5 || dz == 9;
                site.set(dx, SEA, dz, "spruce_planks");
                if (edge) {
                    site.set(dx, SEA + 1, dz, "stripped_spruce_log[axis=" + (dz == 5 || dz == 9 ? "x" : "z") + "]");
                    site.set(dx, SEA + 2, dz, "spruce_fence");
                }
            }
        }
        site.set(15, SEA + 1, 7, "campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]");
        site.set(14, SEA + 1, 6, BARREL);
        site.beam(13, SEA + 2, 6, 9, SEA + 5, 3, 0.4, Site.of("spruce_fence"));
        for (int[] sack : new int[][] {{19, 3}, {12, 11}, {20, 9}}) {
            site.set(sack[0], SEA, sack[1], "hay_block[axis=y]");
        }
    }

    /** A raft with a tent, a cannon, more gold than it can carry, and a flag that says stay away. */
    private static void pirates(Site site) {
        for (int dx = -9; dx <= 9; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                if (Math.abs(dx) == 9 && Harbour.chance(dz, dx, 821) < 0.4) {
                    continue;
                }
                site.set(dx, SEA - 1, dz, Math.floorMod(dx, 5) == 0 ? BARREL : "dark_oak_log[axis=x]");
                site.set(dx, SEA, dz, Math.floorMod(dz, 3) == 0 ? "stripped_dark_oak_log[axis=x]" : "dark_oak_planks");
            }
        }
        for (int dz = -6; dz <= 6; dz++) {
            for (int dx : new int[] {-8, 8}) {
                site.set(dx, SEA + 1, dz, Math.abs(dz) % 3 == 0 ? "spruce_fence" : "air");
            }
        }
        // The mast and the flag.
        site.box(0, SEA + 1, 0, 0, SEA + 17, 0, "stripped_dark_oak_log[axis=y]");
        String[] flag = {
            "BBBBBBBBB", "BBBWWWBBB", "BBWBWBWBB", "BBWWWWWBB", "BBBWBWBBB", "BWBBBBBWB", "BBWWBWWBB", "BBBBWBBBB"
        };
        for (int row = 0; row < flag.length; row++) {
            for (int at = 0; at < flag[row].length(); at++) {
                site.set(1 + at, SEA + 17 - row, 0, flag[row].charAt(at) == 'W' ? "white_wool" : "black_wool");
            }
        }
        site.set(0, SEA + 18, 0, Plan.lantern(false));
        // The tent.
        for (int step = 0; step <= 3; step++) {
            for (int dz = -5; dz <= -1; dz++) {
                site.set(-7 + step, SEA + 1 + step, dz, dz % 2 == 0 ? "red_wool" : "black_wool");
                site.set(-1 - step, SEA + 1 + step, dz, dz % 2 == 0 ? "red_wool" : "black_wool");
            }
        }
        site.set(-4, SEA + 1, -3, "red_wool");
        site.set(-4, SEA + 2, -4, Plan.lantern(false));
        site.set(-4, SEA + 1, -4, BARREL);
        // The treasure.
        site.lump(4, SEA + 1, 3, 3, 2.2, 2.4, (x, y, z) -> y <= SEA ? null : "gold_block");
        site.set(4, SEA + 4, 3, "gold_block");
        site.set(2, SEA + 2, 2, "emerald_block");
        site.set(6, SEA + 2, 4, "diamond_block");
        site.set(5, SEA + 1, 0, BARREL);
        site.set(6, SEA + 1, 1, "barrel[facing=west,open=true]");
        site.set(-5, SEA + 1, 4, BARREL);
        site.set(-6, SEA + 1, 4, BARREL);
        site.set(-6, SEA + 2, 4, BARREL);
        // The cannon looks to the east, where the merchants come from.
        site.box(5, SEA + 1, -4, 6, SEA + 1, -4, "dark_oak_planks");
        site.box(5, SEA + 2, -4, 9, SEA + 2, -4, "polished_blackstone");
        site.set(4, SEA + 2, -4, "blackstone");
    }

    /** A ship without anybody on board; its lamps burn blue and its sails are rags. */
    private static void ghost(Site site) {
        for (int along = -15; along <= 15; along++) {
            double part = along / 15.0;
            int half = (int) Math.round(4.3 * Math.pow(1 - Math.pow(Math.abs(part), part > 0 ? 2.4 : 4), 0.6));
            int lift = (int) Math.round((part > 0 ? 3.4 : 2.2) * Math.pow(Math.abs(part), 2.6));
            for (int across = -half; across <= half; across++) {
                boolean edge = Math.abs(across) == half;
                double worn = Harbour.chance(along, across, 831);
                site.set(along, SEA - 2, across, "dark_oak_planks");
                site.set(
                        along,
                        SEA + 2 + lift,
                        across,
                        worn < 0.12 && !edge ? "air" : worn < 0.6 ? "warped_planks" : "dark_oak_planks");
                if (edge || Math.abs(along) == 15) {
                    for (int y = SEA - 1; y <= SEA + 3 + lift; y++) {
                        boolean hole =
                                Harbour.noise(along + 40, y * 2 + (across > 0 ? 90 : 0), 3, 832) > 0.74 && y > SEA;
                        if (y == SEA + 1 && Math.floorMod(along, 4) == 2) {
                            // Something still burns behind the portholes.
                            site.set(along, y, across, "verdant_froglight[axis=y]");
                        } else if (!hole) {
                            site.set(
                                    along,
                                    y,
                                    across,
                                    y == SEA + 3 + lift
                                            ? "stripped_warped_stem[axis=x]"
                                            : (y + along / 5) % 3 == 0 ? "warped_planks" : "dark_oak_planks");
                        }
                    }
                } else {
                    site.box(along, SEA - 1, across, along, SEA + 1, across, "air");
                }
            }
        }
        // The castle at the stern with its lit windows.
        for (int dx = -15; dx <= -9; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                boolean edge = dx == -15 || dx == -9 || Math.abs(dz) == 3;
                for (int y = SEA + 4; y <= SEA + 8; y++) {
                    boolean window = edge && y == SEA + 6 && (dx + dz) % 2 == 0 && dx != -9;
                    if (edge && !(dx == -9 && dz == 0 && y < SEA + 7)) {
                        site.set(dx, y, dz, window ? "verdant_froglight[axis=y]" : "warped_planks");
                    }
                }
                site.set(dx, SEA + 9, dz, "dark_oak_planks");
                if (edge) {
                    site.set(dx, SEA + 10, dz, "warped_fence");
                }
            }
        }
        for (int[] mast : new int[][] {{7, 20}, {-2, 24}, {-11, 21}}) {
            int foot = mast[0] == -11 ? SEA + 10 : SEA + 2;
            site.box(mast[0], foot, 0, mast[0], SEA + mast[1], 0, "stripped_dark_oak_log[axis=y]");
            for (int yard = SEA + mast[1] - 2; yard > SEA + 11; yard -= 7) {
                int half = 4 + (SEA + mast[1] - yard) / 5;
                site.box(mast[0], yard, -half, mast[0], yard, half, "stripped_dark_oak_log[axis=z]");
                for (int side = -half; side <= half; side++) {
                    int rags = (int) (Harbour.noise(side * 2 + mast[0] * 5, yard, 3, 833) * 8);
                    for (int down = 1; down <= Math.min(rags, 5); down++) {
                        // A hole ends the rag, or its lower end would hang in the air.
                        if (side == 0 || Harbour.chance(side + mast[0], yard - down, 834) > 0.95) {
                            break;
                        }
                        site.set(mast[0] + 1, yard - down, side, down == rags ? "light_gray_wool" : "gray_wool");
                    }
                    if (side != 0 && rags > 0) {
                        site.set(mast[0] + 1, yard, side, "gray_wool");
                    }
                }
                for (int end : new int[] {-half, half}) {
                    site.set(mast[0], yard - 1, end, "soul_lantern[hanging=true,waterlogged=false]");
                }
            }
        }
        site.beam(14, SEA + 6, 0, 22, SEA + 10, 0, 0.5, Site.of("stripped_dark_oak_log[axis=x]"));
        for (int[] lamp : new int[][] {{12, 7, 0}, {3, 3, 3}, {-6, 3, -3}, {-15, 11, 0}}) {
            int top = SEA + lamp[1];
            while (!site.at(lamp[0], top, lamp[2]).equals("air")) {
                top++;
            }
            if (Joins.solid(site.at(lamp[0], top - 1, lamp[2]))) {
                site.set(lamp[0], top, lamp[2], "soul_lantern[hanging=false,waterlogged=false]");
            }
        }
    }

    /** A hand of stone that holds up a pearl of light. */
    private static void hand(Site site) {
        Site.Paint stone = (x, y, z) -> Site.mix(
                x,
                y,
                z,
                841,
                "stone_bricks",
                "mossy_stone_bricks",
                "stone",
                "andesite",
                y < SEA + 3 ? "prismarine" : "stone");
        site.beam(-1, SEA - 18, 0, 0, SEA + 3, 0, 4, stone);
        site.lump(0, SEA + 8, 0, 3.6, 6.4, 6.4, stone);
        int[][] fingers = {{-5, 9}, {-2, 12}, {2, 12}, {5, 10}};
        for (int[] finger : fingers) {
            int dz = finger[0];
            double top = SEA + 12 + finger[1] * 0.62;
            site.beam(-1, SEA + 11, dz, -1.4, top, dz * 1.25, 1.7, stone);
            site.beam(-1.4, top, dz * 1.25, 2.6, top + finger[1] * 0.42, dz * 1.1, 1.5, stone);
        }
        site.beam(1, SEA + 6, 6, 4.5, SEA + 11, 9, 1.8, stone);
        site.beam(4.5, SEA + 11, 9, 6, SEA + 14.5, 7, 1.5, stone);
        site.lump(
                5.4,
                SEA + 14.4,
                0,
                3,
                3,
                3,
                (x, y, z) -> Site.mix(
                        x, y, z, 842, "pearlescent_froglight[axis=y]", "pearlescent_froglight[axis=y]", "sea_lantern"));
        site.box(3, SEA + 11, -1, 5, SEA + 11, 1, "stone_bricks");
        for (int[] ring : new int[][] {{-3, -6}, {-1, -5}}) {
            site.set(ring[0] + 1, SEA + 14, ring[1], "gold_block");
        }
    }

    /** Chimneys of the deep that have grown out of the water; the sea around them boils. */
    private static void smokers(Site site) {
        int[][] chimneys = {
            {0, 0, 17, 4}, {9, 5, 11, 3}, {-8, 7, 8, 3}, {5, -10, 13, 3}, {-10, -6, 5, 2}, {15, -5, 6, 2}
        };
        for (int[] chimney : chimneys) {
            int floor = site.floor(chimney[0], chimney[1]);
            for (int y = floor + 1; y <= SEA + chimney[2]; y++) {
                double part = (SEA + chimney[2] - y) / (double) (SEA + chimney[2] - floor);
                double wide = chimney[3] * (0.62 + part * 0.9)
                        + (Harbour.noise(y, chimney[0] * 9, 4, 851) - 0.5) * 0.4 * chimney[3];
                int height = y;
                for (int dx = -9; dx <= 9; dx++) {
                    for (int dz = -9; dz <= 9; dz++) {
                        double away = Math.hypot(dx, dz) + Harbour.chance(dx + y, dz, 852) * 0.6;
                        if (away > wide) {
                            continue;
                        }
                        boolean crack =
                                Harbour.noise(site.x() + chimney[0] + dx * 2 + height, dz * 2 + height, 4, 853) > 0.76;
                        site.set(
                                chimney[0] + dx,
                                y,
                                chimney[1] + dz,
                                crack
                                        ? "magma_block"
                                        : Site.mix(dx, y, dz, 854, "basalt[axis=y]", "blackstone", "smooth_basalt"));
                    }
                }
            }
            int top = SEA + chimney[2];
            site.set(chimney[0], top, chimney[1], "hay_block[axis=y]");
            site.set(
                    chimney[0],
                    top + 1,
                    chimney[1],
                    "campfire[facing=north,lit=true,signal_fire=true,waterlogged=false]");
            site.set(chimney[0] + 1, top + 1, chimney[1], "air");
        }
    }

    /** Black teeth of rock in a ring, bent over the deepest water of the sea. Between them every boat gets through. */
    private static void teeth(Site site) {
        int count = 14;
        Site.Paint black = (x, y, z) -> {
            double roll = Harbour.chance(x + y, z - y, 861);
            return roll < 0.5
                    ? "blackstone"
                    : roll < 0.75 ? "deepslate[axis=y]" : roll < 0.9 ? "smooth_basalt" : "obsidian";
        };
        for (int tooth = 0; tooth < count; tooth++) {
            double angle = tooth * 2 * Math.PI / count + (Harbour.chance(tooth, 1, 862) - 0.5) * 0.12;
            double wayX = Math.cos(angle);
            double wayZ = Math.sin(angle);
            double away = 67 + (Harbour.chance(tooth, 2, 862) - 0.5) * 6;
            double tall = 12 + Harbour.chance(tooth, 3, 862) * 17;
            double wide = 3.4 + tall * 0.09;
            int steps = 60;
            for (int step = 0; step <= steps; step++) {
                double part = step / (double) steps;
                double y = SEA - 24 + part * (24 + tall);
                double over = Math.max(0, (y - SEA) / tall);
                double bend = 10 * over * over;
                double here =
                        y < SEA ? wide * (1.3 - 0.3 * (y - SEA + 24) / 24) : wide * (1 - Math.pow(over, 1.5) * 0.86);
                site.lump(wayX * (away - bend), y, wayZ * (away - bend), here, 1.2, here, black);
            }
            // Green eyes up each of them, inside and outside, or they would be lost in the night.
            for (int up = 3; up < tall; up += 4) {
                double over = up / tall;
                double middle = away - 10 * over * over;
                double here = wide * (1 - Math.pow(over, 1.5) * 0.86) - 0.6;
                double out = up % 8 == 3 ? middle - here : middle + here;
                site.set(
                        (int) Math.round(wayX * out),
                        SEA + up,
                        (int) Math.round(wayZ * out),
                        up % 3 == 0 ? "crying_obsidian" : "verdant_froglight[axis=y]");
            }
            if (tooth % 2 == 0) {
                int lampX = (int) Math.round(wayX * (away - wide - 0.4));
                int lampZ = (int) Math.round(wayZ * (away - wide - 0.4));
                site.set(lampX, SEA + 4, lampZ, "crying_obsidian");
                site.set(lampX, SEA + 5, lampZ, "verdant_froglight[axis=y]");
            }
        }
    }
}
