package pl.mchosting.server.lowisko;

/**
 * What can be seen far out from the pier: the shapes of the four islands that come later, each with its own
 * outline, and closer in a wreck and an arch of rock. Nobody can walk there; they are made to be looked at.
 */
final class FarIsles {

    private static final int SEA = Harbour.SEA;
    private static final int NONE = Integer.MIN_VALUE;
    private static final int CORAL_X = -91;
    private static final int CORAL_Z = 28;
    private static final int FIRE_X = -86;
    private static final int FIRE_Z = -64;
    private static final int CITY_X = -82;
    private static final int CITY_Z = 65;

    /** The peaks of the frozen fjord: x, z, height and width at the water. */
    private static final int[][] PEAKS = {{-105, -36, 31, 13}, {-96, -20, 22, 11}, {-109, -17, 15, 9}};

    private FarIsles() {}

    static int height(int x, int z) {
        if (x > -56) {
            return NONE;
        }
        return Math.max(Math.max(coral(x, z), ice(x, z)), Math.max(fire(x, z), city(x, z)));
    }

    /** Koralowa Zatoka: two low humps of sand in shallow water. */
    private static int coral(int x, int z) {
        double reef = Math.hypot(x - CORAL_X, z - CORAL_Z);
        if (reef > 34) {
            return NONE;
        }
        double large = 1 - Math.hypot((x - CORAL_X + 2) / 13.0, (z - CORAL_Z - 2) / 8.0);
        double small = 1 - Math.hypot((x - CORAL_X - 9) / 6.0, (z - CORAL_Z + 8) / 5.0);
        double rise = Math.max(large * 5, small * 3.5);
        if (rise > 0) {
            return SEA + (int) Math.ceil(rise);
        }
        return reef < 24 ? SEA - 2 - (int) (Harbour.noise(x, z, 4, 61) * 2.5) : SEA - 3 - (int) ((reef - 24) * 1.2);
    }

    /** Zamarznięty Fiord: three sharp peaks with a gap between them. */
    private static int ice(int x, int z) {
        double best = -99;
        for (int[] peak : PEAKS) {
            double away = Math.hypot(x - peak[0], z - peak[1]) / peak[3];
            double rise = away < 1
                    ? peak[2] * Math.pow(1 - away, 1.15) + (Harbour.noise(x, z, 3, 63) - 0.5) * 5 * (1 - away)
                    : (1 - away) * peak[2] * 0.8;
            best = Math.max(best, rise);
        }
        return best < -20 ? NONE : SEA + (int) Math.floor(best);
    }

    /** Wulkaniczna Grota: a dark cone with a bowl of lava on top. */
    private static int fire(int x, int z) {
        double away = Math.hypot(x - FIRE_X, z - FIRE_Z);
        if (away > 40) {
            return NONE;
        }
        double rise = away < 22 ? 30 * Math.pow(1 - away / 22, 1.4) : (22 - away) * 1.2;
        if (away < 3) {
            rise = 21;
        } else if (away > 6 && away < 22) {
            rise += (Harbour.noise(x, z, 4, 65) - 0.5) * 2.5;
        }
        return SEA + (int) Math.floor(rise);
    }

    /** Zatopione Miasto: a flat shoal that carries the dome. */
    private static int city(int x, int z) {
        double away = Math.hypot(x - CITY_X, z - CITY_Z);
        return away < 18 ? SEA - 4 : away < 30 ? SEA - 4 - (int) ((away - 18) * 1.1) : NONE;
    }

    static void build(Plan plan) {
        coralBay(plan);
        fjord(plan);
        volcano(plan);
        sunkenCity(plan);
        wreck(plan, -55, -22);
        arch(plan, -52, 27);
    }

    private static void coralBay(Plan plan) {
        String[] kinds = {"tube", "brain", "bubble", "fire", "horn"};
        for (int x = CORAL_X - 26; x <= CORAL_X + 26; x++) {
            for (int z = CORAL_Z - 26; z <= CORAL_Z + 26; z++) {
                int top = Harbour.floor(x, z);
                if (coral(x, z) != top || top > SEA - 1 || top < SEA - 5) {
                    continue;
                }
                double roll = Harbour.chance(x, z, 62);
                String kind = kinds[(int) (Harbour.noise(x, z, 3, 64) * 4.99)];
                if (roll < 0.22) {
                    plan.set(x, top, z, kind + "_coral_block");
                    if (roll < 0.14) {
                        plan.set(x, top + 1, z, kind + (roll < 0.07 ? "_coral" : "_coral_fan") + "[waterlogged=true]");
                    }
                } else if (roll < 0.4) {
                    plan.set(x, top + 1, z, "seagrass");
                } else if (roll > 0.97) {
                    plan.set(x, top + 1, z, "sea_pickle[pickles=3,waterlogged=true]");
                }
            }
        }
        int[][] heads = {
            {9, 4, 3, 0},
            {13, -3, 2, 1},
            {4, -13, 3, 2},
            {-6, -12, 2, 3},
            {16, 8, 3, 4},
            {8, 14, 2, 1},
            {-16, 12, 3, 3},
            {-20, -4, 2, 0}
        };
        for (int[] head : heads) {
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    int x = CORAL_X + head[0] + dx;
                    int z = CORAL_Z + head[1] + dz;
                    for (int y = Harbour.floor(x, z) + 1; y <= SEA + head[2]; y++) {
                        double away =
                                Math.hypot(Math.hypot(dx, dz), (y - SEA + 1) * 0.8) + Harbour.chance(x, z, y) * 0.5;
                        if (away < head[2] && Harbour.floor(x, z) < SEA) {
                            plan.set(x, y, z, kinds[head[3]] + "_coral_block");
                        }
                    }
                }
            }
        }
        palm(plan, CORAL_X - 2, CORAL_Z + 2, 9, 1, 0);
        palm(plan, CORAL_X - 8, CORAL_Z + 4, 7, -1, 0);
        palm(plan, CORAL_X + 4, CORAL_Z + 1, 8, 0, -1);
        palm(plan, CORAL_X - 5, CORAL_Z - 1, 11, 0, 1);
        palm(plan, CORAL_X + 9, CORAL_Z - 8, 6, 1, 0);
    }

    private static void palm(Plan plan, int x, int z, int tall, int leanX, int leanZ) {
        int ground = Harbour.floor(x, z);
        for (int h = 1; h <= tall; h++) {
            if (h > 1 && h % 3 == 0) {
                x += leanX;
                z += leanZ;
                plan.set(x, ground + h - 1, z, "jungle_log[axis=y]");
            }
            plan.set(x, ground + h, z, "jungle_log[axis=y]");
        }
        String leaf = "jungle_leaves[persistent=true]";
        int top = ground + tall + 1;
        plan.set(x, top, z, leaf);
        for (int[] way : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            for (int out = 1; out <= 4; out++) {
                plan.set(x + way[0] * out, top - (out == 4 ? 1 : 0), z + way[1] * out, leaf);
                if (out >= 3) {
                    plan.set(x + way[0] * out, top - out + 2, z + way[1] * out, leaf);
                }
            }
            plan.set(x + way[0] + way[1], top, z + way[1] - way[0], leaf);
        }
    }

    private static void fjord(Plan plan) {
        for (int x = -124; x <= -82; x++) {
            for (int z = -52; z <= -5; z++) {
                int top = Harbour.floor(x, z);
                if (ice(x, z) != top || top < SEA - 3) {
                    continue;
                }
                for (int y = Math.max(top - 3, SEA - 3); y <= top; y++) {
                    double kind = Harbour.chance(x + y, z - y, 66);
                    String block = y >= SEA + 12 || y == top && y >= SEA + 4
                            ? "snow_block"
                            : y >= SEA + 4
                                    ? kind < 0.5 ? "stone" : kind < 0.8 ? "snow_block" : "packed_ice"
                                    : kind < 0.5 ? "packed_ice" : kind < 0.8 ? "blue_ice" : "stone";
                    plan.set(x, y, z, block);
                }
            }
        }
        for (int[] floe : new int[][] {{-84, -32, 3}, {-80, -22, 2}, {-86, -12, 3}, {-78, -38, 2}, {-90, -6, 2}}) {
            for (int dx = -floe[2]; dx <= floe[2]; dx++) {
                for (int dz = -floe[2]; dz <= floe[2]; dz++) {
                    int x = floe[0] + dx;
                    int z = floe[1] + dz;
                    if (Math.hypot(dx, dz) < floe[2] + Harbour.chance(x, z, 67) * 0.8
                            && Harbour.floor(x, z) < SEA - 1) {
                        plan.set(x, SEA, z, "packed_ice");
                        plan.set(x, SEA - 1, z, "blue_ice");
                    }
                }
            }
        }
    }

    private static void volcano(Plan plan) {
        double[] streams = {0.4, 2.3, -1.4};
        for (int x = FIRE_X - 24; x <= FIRE_X + 24; x++) {
            for (int z = FIRE_Z - 24; z <= FIRE_Z + 24; z++) {
                int top = Harbour.floor(x, z);
                if (fire(x, z) != top || top < SEA - 4) {
                    continue;
                }
                double away = Math.hypot(x - FIRE_X, z - FIRE_Z);
                for (int y = top - 2; y <= top; y++) {
                    double kind = Harbour.chance(x + y, z, 68);
                    plan.set(
                            x,
                            y,
                            z,
                            kind < 0.4
                                    ? "blackstone"
                                    : kind < 0.65
                                            ? "basalt[axis=y]"
                                            : kind < 0.85 ? "smooth_basalt" : "deepslate[axis=y]");
                }
                if (away < 3) {
                    plan.set(x, top + 1, z, "lava[level=0]");
                    continue;
                }
                double angle = Math.atan2(z - FIRE_Z, x - FIRE_X);
                for (double stream : streams) {
                    double off = Math.abs(Math.atan2(Math.sin(angle - stream), Math.cos(angle - stream)));
                    if (off * away < 1.1 && away < 12 + Harbour.chance(x, z, 69) * 5) {
                        plan.set(x, top, z, "magma_block");
                    }
                }
            }
        }
        for (int[] fire : new int[][] {{3, 2}, {-3, -2}, {2, -3}, {-2, 3}}) {
            int x = FIRE_X + fire[0];
            int z = FIRE_Z + fire[1];
            int top = Harbour.floor(x, z);
            plan.set(x, top, z, "hay_block[axis=y]");
            plan.set(x, top + 1, z, "campfire[facing=north,lit=true,signal_fire=true,waterlogged=false]");
        }
    }

    private static void sunkenCity(Plan plan) {
        int low = SEA - 3;
        for (int dx = -19; dx <= 19; dx++) {
            for (int dz = -19; dz <= 19; dz++) {
                int x = CITY_X + dx;
                int z = CITY_Z + dz;
                double away = Math.hypot(dx, dz);
                if (away >= 18) {
                    continue;
                }
                double roll = Harbour.chance(x, z, 72);
                if (roll < 0.6) {
                    plan.set(
                            x,
                            low - 1,
                            z,
                            roll < 0.3
                                    ? "prismarine"
                                    : roll < 0.45 ? "prismarine_bricks" : roll < 0.57 ? "stone_bricks" : "sea_lantern");
                } else if (roll > 0.85 && Harbour.floor(x, z) == low - 1 && plan.drawn(x, low, z) == null) {
                    plan.set(x, low, z, "seagrass");
                }
                double flat = Math.hypot(dx, dz);
                for (int dy = 0; dy <= 15; dy++) {
                    double shell = Math.hypot(flat, dy);
                    if (shell < 13.4 || shell > 14.4 || Math.hypot(Math.hypot(dx - 9, dz + 5), dy - 9) < 10.5) {
                        continue;
                    }
                    double turn = Math.atan2(dz, dx) / (Math.PI / 4);
                    boolean rib = Math.abs(turn - Math.round(turn)) * (Math.PI / 4) * flat < 0.75 || flat < 1.5;
                    plan.set(
                            x,
                            low + dy,
                            z,
                            rib
                                    ? "prismarine_bricks"
                                    : dy == 0 || dy == 7 ? "dark_prismarine" : "light_blue_stained_glass");
                }
            }
        }
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                double away = Math.hypot(dx, dz);
                if (away > 2.7 || away < 1.5) {
                    continue;
                }
                int tall = 6 + (int) (Harbour.noise(dx * 3, dz * 3, 4, 73) * 7);
                for (int dy = 0; dy <= tall; dy++) {
                    plan.set(
                            CITY_X - 2 + dx,
                            low + dy,
                            CITY_Z + 1 + dz,
                            dy % 4 == 3 ? "dark_prismarine" : "prismarine_bricks");
                }
            }
        }
        plan.box(CITY_X - 2, low, CITY_Z + 1, CITY_X - 2, low + 5, CITY_Z + 1, "sea_lantern");
        for (int at = 0; at < 6; at++) {
            int x = CITY_X + (int) Math.round(Math.cos(at * Math.PI / 3 + 0.5) * 8);
            int z = CITY_Z + (int) Math.round(Math.sin(at * Math.PI / 3 + 0.5) * 8);
            int tall = 4 + at * 3 % 5;
            plan.box(x, low, z, x, low + tall, z, "prismarine_bricks");
            plan.set(x, low + tall + 1, z, at % 2 == 0 ? "sea_lantern" : "dark_prismarine");
        }
    }

    /** A broken hull on a shoal north-west of the pier, its bow in the air. */
    private static void wreck(Plan plan, int x, int z) {
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -8; dz <= 8; dz++) {
                int top = SEA - 3 - (int) (Math.hypot(dx, dz * 0.7) * 0.9);
                for (int y = Harbour.floor(x + dx, z + dz) + 1; y <= top; y++) {
                    plan.set(x + dx, y, z + dz, Plan.rock(x + dx, z + dz, y));
                }
            }
        }
        for (int along = -7; along <= 7; along++) {
            int half = (int) Math.round(2.4 * Math.sqrt(1 - Math.pow(along / 8.0, 2)));
            int lift = (int) Math.round(-along * 0.45);
            for (int across = -half; across <= half; across++) {
                boolean edge = Math.abs(across) == half || Math.abs(along) == 7;
                plan.set(x + across, SEA - 2 + lift, z + along, "dark_oak_planks");
                if (edge) {
                    boolean rib = along % 3 == 0;
                    plan.set(
                            x + across,
                            SEA - 1 + lift,
                            z + along,
                            rib ? "stripped_dark_oak_log[axis=y]" : "dark_oak_planks");
                    plan.set(
                            x + across, SEA + lift, z + along, rib ? "stripped_dark_oak_log[axis=y]" : "spruce_planks");
                    if (rib || Harbour.chance(across, along, 74) < 0.5) {
                        plan.set(
                                x + across,
                                SEA + 1 + lift,
                                z + along,
                                rib ? "stripped_dark_oak_log[axis=y]" : "dark_oak_planks");
                    }
                }
            }
        }
        for (int h = 0; h <= 9; h++) {
            plan.set(x + h / 3, SEA - 1 + h, z + 1, "stripped_spruce_log[axis=y]");
            plan.set(x + (h + 1) / 3, SEA - 1 + h, z + 1, "stripped_spruce_log[axis=y]");
        }
        plan.box(x + 2, SEA + 6, z - 1, x + 2, SEA + 6, z + 3, "spruce_fence");
    }

    /** A wall of rock with a hole worn through it, south-west of the pier. */
    private static void arch(Plan plan, int x, int z) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -10; dz <= 10; dz++) {
                double shape = 1 - Math.pow(dz / 10.5, 2);
                if (shape <= 0) {
                    continue;
                }
                int top = SEA
                        + (int) (12 * Math.sqrt(shape) * (1 - dx * dx / 13.0 * 0.6)
                                + Harbour.chance(x + dx, z + dz, 75) * 1.5)
                        - 1;
                for (int y = Harbour.floor(x + dx, z + dz) + 1; y <= top; y++) {
                    boolean hole = y < SEA + 7 - dz * dz * 0.35;
                    if (!hole) {
                        plan.set(
                                x + dx,
                                y,
                                z + dz,
                                y == top && top > SEA + 7 ? "grass_block[snowy=false]" : Plan.rock(x + dx, z + dz, y));
                    }
                }
                if (top > SEA + 8 && Harbour.chance(x + dx, z + dz, 76) < 0.3) {
                    plan.set(x + dx, top + 1, z + dz, "short_grass");
                }
            }
        }
        Shore.spruce(plan, x, SEA + 9, z + 6, 5);
    }
}
