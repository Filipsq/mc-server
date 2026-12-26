package pl.mchosting.server.lowisko;

/** The ground of the port's island: quay, beach, hill, the rock of the lighthouse and the life under water. */
final class Shore {

    static final int ROCK_X = 20;
    static final int ROCK_Z = -29;

    /** The ground of the terrace with the upper house. */
    static final int TERRACE = Harbour.DECK + 5;

    /** As far as the shallows reach; at these borders they have sunk into the sea floor, so no edge shows. */
    private static final int WEST = -30;

    private static final int EAST = 118;
    private static final int NORTH = -88;
    private static final int SOUTH = 92;

    private static final int SEA = Harbour.SEA;
    private static final int DECK = Harbour.DECK;

    private Shore() {}

    /** The flat, paved ground of the port. */
    static boolean town(int x, int z) {
        return x >= 9 && x <= 33 && z >= -15 && z <= 21;
    }

    private static boolean terrace(int x, int z) {
        return x >= 40 && x <= 51 && z >= -9 && z <= 4;
    }

    /** How far inland a place is, in blocks; below zero it is the way out to sea. */
    private static double land(int x, int z) {
        double core = (1 - Math.hypot((x - 42) / 31.0, (z - 2) / 36.0)) * 31;
        double north = (1 - Math.hypot((x - 19) / 12.0, (z + 29) / 11.0)) * 11;
        double south = (1 - Math.hypot((x - 24) / 17.0, (z - 33) / 11.0)) * 11;
        return Math.max(core, Math.max(north, south)) + (Harbour.noise(x, z, 7, 3) - 0.5) * 3;
    }

    private static double shore(int x, int z) {
        return x < 9 && z >= -16 && z <= 22 ? x - 9 : land(x, z);
    }

    private static double fromRock(int x, int z) {
        return Math.hypot(x - ROCK_X, z - ROCK_Z);
    }

    /** The top block of the island and of the shallows around it, or a very low number far away. */
    static int height(int x, int z) {
        if (x < WEST || x > EAST || z < NORTH || z > SOUTH) {
            return Integer.MIN_VALUE;
        }
        if (town(x, z)) {
            return DECK;
        }
        double shore = shore(x, z);
        int top;
        if (shore <= 0) {
            top = SEA - 2 - (int) (-shore * 0.32);
        } else {
            double flat = z > 21 && x < 36 ? 6 : 2;
            double rise = Math.min(13, (shore - flat) * 0.55) + Harbour.noise(x, z, 6, 21) * 1.5;
            top = shore < flat ? shore < 1.2 ? SEA : DECK : DECK + Math.max(0, (int) rise);
            double away = Math.hypot(Math.max(Math.max(9 - x, x - 33), 0), Math.max(Math.max(-15 - z, z - 21), 0));
            top = Math.min(top, DECK + (int) (away * 0.7));
            if (terrace(x, z)) {
                top = TERRACE;
            }
        }
        top = Math.max(top, DECK + 4 - (int) Math.ceil(Math.max(0, fromRock(x, z) - 7.5) * 1.4));
        if (x >= 18 && x <= 22 && z >= -22 && z <= -16) {
            top = DECK + Math.min(4, (-14 - z) / 2);
        }
        // The steps from the lighthouse down to the flat rock at the water.
        double length = Math.hypot(3, 4.5);
        double along = ((x - 14.5) * -3 + (z + 32) * -4.5) / (length * length);
        double part = Math.max(0, Math.min(1, along));
        if (Math.hypot(x - (14.5 - 3 * part), z - (-32 - 4.5 * part)) < 1.7) {
            top = DECK + (int) Math.round(4 * (1 - part));
        }
        if (Math.hypot(x - 10.5, z + 38.5) < 3.3) {
            top = DECK;
        }
        return top;
    }

    static void build(Plan plan) {
        for (int x = WEST; x <= EAST; x++) {
            for (int z = NORTH; z <= SOUTH; z++) {
                int top = height(x, z);
                if (top < Harbour.floor(x, z)) {
                    continue;
                }
                if (top >= SEA) {
                    ground(plan, x, top, z);
                } else {
                    seabed(plan, x, top, z);
                }
            }
        }
        quay(plan);
        for (int[] rock : new int[][] {{4, -30, 3}, {30, -42, 3}, {-2, 26, 2}, {41, 44, 3}, {3, 45, 2}, {7, -22, 2}}) {
            plan.boulder(rock[0], SEA - 1, rock[1], rock[2], rock[2] + 0.5, Harbour.floor(rock[0], rock[1]), rock[2]);
        }
    }

    private static void ground(Plan plan, int x, int top, int z) {
        double roll = Harbour.chance(x, z, 41);
        if (town(x, z)) {
            plan.set(x, top, z, paving(x, z));
            return;
        }
        double shore = shore(x, z);
        if (fromRock(x, z) < 12.5 || Math.hypot(x - 10.5, z + 38.5) < 4) {
            plan.set(x, top, z, Plan.rock(x, z, 5));
            plan.set(x, top - 1, z, Plan.rock(x, z, 6));
            if (roll < 0.05 && top > DECK) {
                plan.set(x, top + 1, z, "short_grass");
            }
            return;
        }
        boolean path = x >= 34 && x <= 39 && z >= -3 && z <= -1 || x >= 20 && x <= 22 && z >= 22 && z <= 28;
        if (top <= DECK && (shore < 6.5 || z > 21 && x < 36 && shore < 7.5) && !path) {
            plan.set(x, top, z, "sand");
            plan.set(x, top - 1, z, "sand");
            plan.set(x, top - 2, z, "sandstone");
            if (roll < 0.03 && top == DECK) {
                plan.set(x, top + 1, z, "dead_bush");
            }
            return;
        }
        plan.set(x, top - 1, z, "dirt");
        plan.set(x, top - 2, z, "dirt");
        if (path) {
            plan.set(x, top, z, roll < 0.5 ? "gravel" : roll < 0.8 ? "coarse_dirt" : "cobblestone");
            return;
        }
        plan.set(x, top, z, "grass_block[snowy=false]");
        boolean free = !terrace(x, z) && !(x >= 16 && x <= 24 && z >= -24 && z <= -14);
        if (roll > 0.972 && shore > 7 && free && !terrace(x - 3, z) && !terrace(x + 3, z + 3) && !terrace(x, z - 3)) {
            if (Harbour.chance(x, z, 43) < 0.75) {
                spruce(plan, x, top, z, 7 + (int) (Harbour.chance(x, z, 44) * 5));
            } else {
                birch(plan, x, top, z, 5 + (int) (Harbour.chance(x, z, 44) * 2));
            }
        } else if (roll < 0.16) {
            plan.set(x, top + 1, z, "short_grass");
        } else if (roll < 0.2) {
            plan.set(x, top + 1, z, "fern");
        } else if (roll < 0.235) {
            plan.set(x, top + 1, z, roll < 0.21 ? "poppy" : roll < 0.222 ? "oxeye_daisy" : "cornflower");
        }
    }

    private static String paving(int x, int z) {
        double stone = Harbour.chance(x, z, 70);
        if (x == 9) {
            return stone < 0.7 ? "stone_bricks" : "polished_andesite";
        }
        return stone < 0.36
                ? "cobblestone"
                : stone < 0.62
                        ? "andesite"
                        : stone < 0.82 ? "stone_bricks" : stone < 0.92 ? "gravel" : "mossy_cobblestone";
    }

    /** Sand, stones and plants that can be seen through the shallow water. */
    private static void seabed(Plan plan, int x, int top, int z) {
        double patch = Harbour.noise(x, z, 5, 31);
        double roll = Harbour.chance(x, z, 33);
        int deep = SEA - top;
        boolean stone = patch < 0.24;
        if (stone) {
            plan.set(x, top, z, Plan.rock(x, z, 8));
        } else if (patch > 0.7) {
            plan.set(x, top, z, "gravel");
        }
        boolean garden = Math.hypot(x - 2, z - 13) < 5.5;
        if (garden && roll < 0.5) {
            String coral =
                    new String[] {"tube", "brain", "bubble", "fire", "horn"}[(int) (Harbour.chance(x, z, 35) * 5)];
            plan.set(x, top, z, coral + "_coral_block");
            if (roll < 0.3) {
                plan.set(x, top + 1, z, coral + (roll < 0.15 ? "_coral" : "_coral_fan") + "[waterlogged=true]");
            }
        } else if (stone && roll < 0.3) {
            plan.set(x, top + 1, z, "sea_pickle[pickles=" + (2 + (int) (roll * 10)) + ",waterlogged=true]");
        } else if (roll < 0.3) {
            plan.set(x, top + 1, z, "seagrass");
        } else if (roll < 0.36 && deep >= 3) {
            plan.set(x, top + 1, z, "tall_seagrass[half=lower]");
            plan.set(x, top + 2, z, "tall_seagrass[half=upper]");
        } else if (roll > 0.9 && deep >= 5 && Harbour.noise(x, z, 6, 37) > 0.45) {
            kelp(plan, x, top, z, SEA - 1 - (int) (Harbour.chance(x, z, 38) * 3));
        }
    }

    static void kelp(Plan plan, int x, int floor, int z, int top) {
        for (int y = floor + 1; y < top; y++) {
            plan.set(x, y, z, "kelp_plant");
        }
        plan.set(x, top, z, "kelp[age=25]");
    }

    /** The wall of the quay, with stone steps down to the water for those who fell in. */
    private static void quay(Plan plan) {
        for (int z = -15; z <= 21; z++) {
            for (int y = Harbour.floor(8, z); y < DECK; y++) {
                double moss = Harbour.chance(y, z, 71);
                plan.set(
                        9,
                        y,
                        z,
                        moss < 0.3 ? "mossy_stone_bricks" : moss < 0.4 ? "cracked_stone_bricks" : "stone_bricks");
            }
        }
        for (int z = 13; z <= 15; z++) {
            plan.pile(8, z, SEA, "stone_bricks");
            plan.pile(7, z, SEA - 1, "stone_bricks");
            plan.set(8, DECK, z, Plan.stairs("stone_brick", "east", false, false));
            plan.set(7, SEA, z, Plan.stairs("stone_brick", "east", false, true));
        }
        for (int z = -12; z <= 18; z += 6) {
            if (Math.abs(z) > 4 && (z < 12 || z > 16)) {
                plan.set(9, DECK + 1, z, "cobblestone_wall");
            }
        }
    }

    static void spruce(Plan plan, int x, int ground, int z, int tall) {
        String leaves = "spruce_leaves[persistent=true]";
        int top = ground + tall;
        plan.soft(x, top + 2, z, leaves);
        for (int down = 0; down <= tall - 3; down++) {
            int reach = down == 0 ? 1 : 1 + down % 2 + down / 4;
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    if (Math.abs(dx) + Math.abs(dz) <= reach + (reach > 1 ? 1 : 0)) {
                        plan.soft(x + dx, top + 1 - down, z + dz, leaves);
                    }
                }
            }
        }
        plan.box(x, ground + 1, z, x, top, z, "spruce_log[axis=y]");
    }

    static void birch(Plan plan, int x, int ground, int z, int tall) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = -1; dy <= 2; dy++) {
                    if (Math.hypot(Math.hypot(dx, dz), dy * 1.3) + Harbour.chance(x + dx, z + dz, dy) * 0.6 < 2.7) {
                        plan.soft(x + dx, ground + tall + dy, z + dz, "birch_leaves[persistent=true]");
                    }
                }
            }
        }
        plan.box(x, ground + 1, z, x, ground + tall, z, "birch_log[axis=y]");
    }
}
