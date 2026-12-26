package pl.mchosting.server.lowisko;

/**
 * What stands on a plot that nobody has right now: five small places to walk around in, so that a settlement with a few houses is a
 * nice one, too. All leave the way through the plot free.
 */
final class Vacant {

    /** How many different ones there are; neighbours have different ones. */
    static final int KINDS = 5;

    private static final int DECK = Draft.DECK;
    private static final int FLOOR = Draft.FLOOR;
    private static final int SEA = Harbour.SEA;

    private static final String LOG = "spruce_log";
    private static final String FENCE = "spruce_fence";

    private Vacant() {}

    static void draw(int kind, Draft draft) {
        switch (kind) {
            case 0 -> garden(draft);
            case 1 -> yard(draft);
            case 2 -> reef(draft);
            case 3 -> gazebo(draft);
            default -> islet(draft);
        }
    }

    /** A deck with a rim of beams on piles, open where the way goes through. */
    private static void deck(Draft draft, int half, int from, int to) {
        for (int x = -half; x <= half; x++) {
            for (int z = from; z <= to; z++) {
                boolean end = z == from || z == to;
                boolean side = Math.abs(x) == half;
                draft.set(
                        x,
                        DECK,
                        z,
                        side
                                ? Draft.log("stripped_spruce_log", 'z')
                                : end ? Draft.log("stripped_spruce_log", 'x') : plank(x, z));
                if (side && (z - from) % 5 == 0 || end && Math.abs(x) % 5 == 2) {
                    draft.pile(x, z, DECK - 1, Draft.log(LOG, 'y'));
                }
            }
        }
        for (int z = 0; z < from; z++) {
            for (int x = -1; x <= 1; x++) {
                draft.set(x, DECK, z, plank(x, z));
            }
        }
        draft.pier(to + 1, "spruce_planks", Draft.log(LOG, 'y'));
    }

    private static String plank(int x, int z) {
        return Draft.chance(x * 3, z, 41) < 0.2 ? "oak_planks" : "spruce_planks";
    }

    // ---------------------------------------------------------------- the five

    /** Two beds of flowers with a cherry tree in each, and two benches that look at each other. */
    private static void garden(Draft draft) {
        deck(draft, 8, 3, 15);
        Side side = new Side(draft.site, 0);
        for (int half : new int[] {-1, 1}) {
            for (int x = 4; x <= 7; x++) {
                for (int z = 4; z <= 14; z++) {
                    boolean rim = x == 4 || z == 4 || z == 14;
                    draft.set(
                            half * x,
                            DECK,
                            z,
                            rim ? "stripped_oak_log[axis=" + (x == 4 ? "z" : "x") + "]" : "grass_block");
                    double kind = Draft.chance(half * x, z, 43);
                    if (!rim && kind < 0.7) {
                        draft.set(
                                half * x,
                                FLOOR,
                                z,
                                kind < 0.12
                                        ? "pink_tulip"
                                        : kind < 0.24
                                                ? "allium"
                                                : kind < 0.36
                                                        ? "oxeye_daisy"
                                                        : kind < 0.46
                                                                ? "cornflower"
                                                                : kind < 0.56 ? "poppy" : "short_grass");
                    }
                }
            }
            Greens.cherry(side, half * 6, half < 0 ? 7 : 11, 4, 0);
            for (int z = half < 0 ? 10 : 6; z <= (half < 0 ? 12 : 8); z++) {
                draft.set(half * 3, FLOOR, z, Draft.stairs("spruce", half < 0 ? "west" : "east", false));
            }
            draft.lamp(half * 3, FLOOR, half < 0 ? 5 : 13, FENCE);
        }
    }

    /** A boat that is being built: the keel, the ribs and the first planks, with the tools beside it. */
    private static void yard(Draft draft) {
        deck(draft, 8, 2, 16);
        for (int z = 4; z <= 14; z++) {
            // Broad in the middle and pointed at both ends.
            double half = 2.6 * Math.sqrt(Math.max(0, 1 - Math.pow((z - 9) / 6.2, 2)));
            draft.set(5, FLOOR + 1, z, Draft.log("stripped_oak_log", 'z'));
            if (z == 5 || z == 9 || z == 13) {
                draft.set(5, FLOOR, z, "scaffolding[bottom=false,distance=0,waterlogged=false]");
            }
            int wide = (int) Math.round(half);
            for (int side : new int[] {-1, 1}) {
                // Every second row has a rib, from the keel out and up; on the first rows the planks are nailed on
                // already.
                for (int out = 1; out <= wide; out++) {
                    if (z % 2 == 0 || z < 8) {
                        draft.set(5 + side * out, FLOOR + 1, z, z < 8 ? "oak_planks" : Draft.slab("oak", true));
                    }
                }
                if (wide > 0 && z % 2 == 0) {
                    draft.box(5 + side * wide, FLOOR + 2, z, 5 + side * wide, FLOOR + 3, z, "oak_fence");
                }
                if (wide > 0 && z < 8) {
                    draft.set(5 + side * wide, FLOOR + 2, z, "oak_planks");
                }
            }
        }
        draft.box(5, FLOOR + 1, 15, 5, FLOOR + 3, 15, Draft.log("stripped_oak_log", 'y'));
        for (int z = 5; z <= 8; z++) {
            draft.box(-6, FLOOR, z, -5, FLOOR, z, Draft.log("oak_log", 'z'));
        }
        draft.box(-6, FLOOR + 1, 6, -6, FLOOR + 1, 8, Draft.log("oak_log", 'z'));
        draft.set(-5, FLOOR, 11, "crafting_table");
        draft.set(-6, FLOOR, 11, "smithing_table");
        draft.set(-6, FLOOR, 12, "barrel[facing=up,open=false]");
        draft.set(-6, FLOOR + 1, 11, Draft.lantern(false));
        draft.box(-6, FLOOR, 14, -4, FLOOR, 14, "oak_planks");
        draft.box(-6, FLOOR + 1, 14, -5, FLOOR + 1, 14, Draft.slab("oak", false));
        draft.lamp(-7, FLOOR, 3, FENCE);
        draft.lamp(3, FLOOR, 3, FENCE);
    }

    /** A round walk above a garden of corals with lights in it. */
    private static void reef(Draft draft) {
        double middle = 9.5;
        for (int x = -8; x <= 8; x++) {
            for (int z = 1; z <= 18; z++) {
                double away = Math.hypot(x, z - middle);
                if (away > 5 && away <= 8.2) {
                    draft.set(
                            x, DECK, z, away > 7.3 || away < 5.9 ? Draft.log("stripped_spruce_log", 'x') : plank(x, z));
                    if (away <= 5.9 && Math.abs(x) > 1) {
                        draft.set(x, FLOOR, z, FENCE);
                    }
                    if (away > 7.6 && Math.floorMod(x * 2 + z, 5) == 0) {
                        draft.pile(x, z, DECK - 1, Draft.log(LOG, 'y'));
                    }
                } else if (away <= 5) {
                    // A hill of corals up to just below the surface.
                    int top = (int) Math.round(SEA - 1.5 - away * 1.15 - 2.2 * Draft.chance(x, z, 47));
                    for (int y = Plot.LOW; y <= top; y++) {
                        draft.set(
                                x,
                                y,
                                z,
                                y < top - 2
                                        ? "calcite"
                                        : Draft.chance(x, z * 3, 48) < 0.12
                                                ? "sea_lantern"
                                                : Draft.coral((int)
                                                        (Draft.chance(Math.floorDiv(x + 9, 2), Math.floorDiv(z, 2), 49)
                                                                * 5)));
                    }
                    if (Draft.chance(z, x, 50) < 0.35) {
                        draft.set(x, top + 1, z, "sea_pickle[pickles=4,waterlogged=true]");
                    }
                }
            }
        }
        for (int z = 0; z <= 1; z++) {
            for (int x = -1; x <= 1; x++) {
                draft.set(x, DECK, z, plank(x, z));
            }
        }
        for (int half : new int[] {-1, 1}) {
            draft.lamp(half * 6, FLOOR, 5, FENCE);
            draft.lamp(half * 6, FLOOR, 14, FENCE);
            for (int z = 8; z <= 10; z++) {
                draft.set(half * 7, FLOOR, z, Draft.stairs("spruce", half < 0 ? "west" : "east", false));
            }
        }
        draft.pier(18, "spruce_planks", Draft.log(LOG, 'y'));
    }

    /** A pavilion with eight posts and a table in the middle; the way goes around it. */
    private static void gazebo(Draft draft) {
        deck(draft, 8, 2, 17);
        double middle = 9.5;
        for (int i = 0; i < 8; i++) {
            double angle = Math.toRadians(22.5 + i * 45);
            int x = (int) Math.round(Math.cos(angle) * 5.2);
            int z = (int) Math.round(middle + Math.sin(angle) * 5.2);
            draft.box(x, FLOOR, z, x, FLOOR + 3, z, Draft.log("stripped_dark_oak_log", 'y'));
        }
        for (int step = 0; step <= 4; step++) {
            double out = 6.4 - step * 1.35;
            for (int x = -7; x <= 7; x++) {
                for (int z = 2; z <= 17; z++) {
                    double away = Math.hypot(x, z - middle);
                    if (away <= out && (away > out - 1.75 || step == 4)) {
                        draft.set(x, FLOOR + 4 + step, z, step == 4 ? "gold_block" : "dark_prismarine");
                    }
                }
            }
        }
        draft.box(-1, FLOOR + 7, 9, 0, FLOOR + 7, 10, "dark_prismarine");
        draft.set(0, FLOOR + 6, 9, Draft.lantern(true));
        for (int half : new int[] {-1, 1}) {
            // Two tables beside the way, with seats.
            draft.set(half * 3, FLOOR, 9, FENCE);
            draft.set(half * 3, FLOOR + 1, 9, "spruce_pressure_plate[powered=false]");
            draft.set(half * 3, FLOOR, 7, Draft.stairs("spruce", "north", false));
            draft.set(half * 3, FLOOR, 11, Draft.stairs("spruce", "south", false));
            draft.set(half * 7, FLOOR, 4, "potted_flowering_azalea_bush");
            draft.set(half * 7, FLOOR, 15, "potted_azalea_bush");
            draft.lamp(half * 7, FLOOR, 9, FENCE);
        }
    }

    /** A tiny island of sand with a palm and a sunshade. */
    private static void islet(Draft draft) {
        for (int x = -11; x <= 11; x++) {
            for (int z = -1; z <= 21; z++) {
                double away = Math.hypot(x, z - 10) + 1.6 * Harbour.noise(x, z, 4, 1451) - 0.8;
                int top = (int) Math.round(DECK + 0.4 - Math.pow(Math.max(0, away - 5.2), 1.5) * 1.4);
                if (top < Plot.LOW || away > 10.5) {
                    continue;
                }
                draft.box(x, Plot.LOW, z, x, Math.min(top, DECK), z, "sand");
            }
        }
        for (int z = 0; z <= 4; z++) {
            for (int x = -1; x <= 1; x++) {
                draft.set(x, DECK, z, plank(x, z));
            }
        }
        draft.pier(16, "spruce_planks", Draft.log(LOG, 'y'));
        for (int z = 5; z < 16; z++) {
            for (int x = -1; x <= 1; x++) {
                draft.set(x, DECK, z, Draft.chance(x, z, 53) < 0.3 ? "smooth_sandstone" : "sand");
            }
        }
        palm(draft, -4, 8, 8, -2, 1);
        palm(draft, 4, 13, 6, 2, 1);
        draft.box(4, FLOOR, 7, 4, FLOOR + 2, 7, FENCE);
        for (int x = 2; x <= 6; x++) {
            for (int z = 5; z <= 9; z++) {
                if (Math.abs(x - 4) + Math.abs(z - 7) <= 3) {
                    draft.set(x, FLOOR + 3, z, Math.floorMod(x, 2) == 0 ? "orange_wool" : "white_wool");
                }
            }
        }
        draft.set(3, FLOOR, 8, "orange_carpet");
        draft.set(3, FLOOR, 9, "orange_carpet");
        draft.set(-3, FLOOR, 12, "barrel[facing=up,open=false]");
        draft.set(-4, FLOOR, 12, "chest[facing=east,type=single,waterlogged=false]");
        draft.lamp(-3, FLOOR, 5, FENCE);
    }

    /** A palm that stands on the island; the one of {@link Site} asks the sea how high the ground is. */
    private static void palm(Draft draft, int x, int z, int tall, int leanX, int leanZ) {
        int atX = x;
        int atZ = z;
        for (int h = 0; h <= tall; h++) {
            double bend = Math.pow(h / (double) tall, 1.7);
            int nextX = x + (int) Math.round(leanX * bend);
            int nextZ = z + (int) Math.round(leanZ * bend);
            if (nextX != atX || nextZ != atZ) {
                draft.set(nextX, DECK + h - 1, nextZ, Draft.log("jungle_log", 'y'));
            }
            atX = nextX;
            atZ = nextZ;
            draft.set(atX, DECK + h, atZ, Draft.log("jungle_log", 'y'));
        }
        String leaf = "jungle_leaves[persistent=true]";
        int top = DECK + tall + 1;
        draft.set(atX, top, atZ, leaf);
        for (int frond = 0; frond < 8; frond++) {
            double angle = (frond + Draft.chance(x, z, 55)) * Math.PI / 4;
            double reach = 4 + Draft.chance(x + frond, z, 56) * 1.2;
            for (double out = 0.8; out <= reach; out += 0.5) {
                double part = out / reach;
                int leafX = atX + (int) Math.round(Math.cos(angle) * out);
                int leafZ = atZ + (int) Math.round(Math.sin(angle) * out);
                draft.set(leafX, top + (int) Math.round(1.5 * part - 4 * part * part * part), leafZ, leaf);
            }
        }
    }
}
