package pl.mchosting.server.lowisko;

/** The empty deck of a plot that is for sale, and the first two stages of the house: small, of wood and on stilts. */
final class Hut {

    private static final int DECK = Draft.DECK;
    private static final int FLOOR = Draft.FLOOR;
    private static final String FENCE = "spruce_fence";
    private static final String LOG = "spruce_log";
    private static final String BARREL = "barrel[facing=up]";

    private Hut() {}

    /** Bare planks between four lamps, with some wood that waits for somebody who builds. */
    static void lot(Draft draft) {
        for (int x = -6; x <= 5; x++) {
            for (int z = 0; z <= 9; z++) {
                boolean rim = x == -6 || x == 5 || z == 0 || z == 9;
                if (rim && Draft.chance(x, z, 3) < 0.12 && Math.abs(x) > 1) {
                    continue;
                }
                draft.set(x, DECK, z, board(x, z));
            }
        }
        stilts(draft);
        for (int x : new int[] {-6, 5}) {
            for (int z : new int[] {0, 9}) {
                draft.set(x, DECK, z, "spruce_planks");
                draft.lamp(x, FLOOR, z, "birch_fence");
            }
        }
        for (int z = 6; z <= 7; z++) {
            draft.box(-4, FLOOR, z, -2, FLOOR, z, Draft.log("stripped_oak_log", 'x'));
        }
        draft.box(-4, FLOOR + 1, 7, -2, FLOOR + 1, 7, Draft.log("stripped_oak_log", 'x'));
        draft.box(2, FLOOR, 7, 3, FLOOR, 7, "hay_block[axis=y]");
        draft.set(3, FLOOR, 6, BARREL);
        draft.pier(10, "spruce_planks", Draft.log(LOG, 'y'));
    }

    private static String board(int x, int z) {
        double kind = Draft.chance(x * 3, z, 7);
        return kind < 0.16 ? "oak_planks" : kind < 0.24 ? Draft.log("stripped_oak_log", 'z') : "spruce_planks";
    }

    private static void stilts(Draft draft) {
        for (int x : new int[] {-6, -1, 5}) {
            for (int z : new int[] {0, 5, 9}) {
                draft.pile(x, z, DECK, Draft.log(LOG, 'y'));
            }
        }
    }

    /** Stage 1: crooked, patched and thatched, with a tank for three fish and just enough room for a bed behind it. */
    static void shed(Draft draft) {
        String frame = "stripped_oak_log";
        for (int x = -6; x <= 5; x++) {
            for (int z = 0; z <= 9; z++) {
                boolean rim = x == -6 || x == 5 || z == 0 || z == 9;
                if (!rim || Math.abs(x) <= 1 || x == 5 || Draft.chance(x, z, 3) > 0.17) {
                    draft.set(x, DECK, z, board(x, z));
                }
            }
        }
        stilts(draft);
        for (int y = FLOOR; y < FLOOR + 3; y++) {
            for (int x = -5; x <= 4; x++) {
                for (int z = 3; z <= 8; z++) {
                    boolean side = x == -5 || x == 4;
                    boolean front = z == 3 || z == 8;
                    if (side || front) {
                        double kind = Draft.chance(x * 5 + y, y * 3 + z, 4);
                        draft.set(
                                x,
                                y,
                                z,
                                side && front
                                        ? Draft.log(LOG, 'y')
                                        : kind < 0.2
                                                ? "oak_planks"
                                                : kind < 0.32
                                                        ? Draft.log("stripped_spruce_log", front ? 'x' : 'z')
                                                        : "spruce_planks");
                    }
                }
            }
        }
        draft.door("spruce", 3, FLOOR, 3, "left", true);
        draft.tank(-4, FLOOR, 3, -1, FLOOR + 1, 4, 1, frame, "spruce_planks");
        draft.window(-3, FLOOR, 5, -1, FLOOR + 1, 5);
        draft.box(-5, FLOOR + 2, 2, 0, FLOOR + 2, 3, Draft.log(frame, 'x'));
        draft.box(-4, FLOOR + 2, 4, -1, FLOOR + 2, 4, "sea_lantern");
        draft.set(-4, FLOOR, 4, Draft.coral(0));
        draft.set(-3, FLOOR, 4, "seagrass");
        draft.set(-1, FLOOR, 4, Draft.coral(3));
        draft.set(-1, FLOOR + 1, 4, "fire_coral[waterlogged=true]");
        thatch(draft);
        den(draft);
        // On the left, because the way to the boat goes around the right side.
        draft.set(-6, FLOOR, 4, BARREL);
        draft.set(-6, FLOOR, 5, BARREL);
        draft.set(-6, FLOOR + 1, 5, BARREL);
        draft.box(-6, FLOOR, 0, -6, FLOOR + 2, 0, FENCE);
        draft.set(-5, FLOOR + 2, 0, FENCE);
        draft.set(-5, FLOOR + 1, 0, Draft.lantern(true));
        draft.pedestal(1, FLOOR, 2, BARREL);
        draft.pier(10, "spruce_planks", Draft.log(LOG, 'y'));
    }

    /** Inside the first house: a bed, a net full of barrels and one lamp. */
    private static void den(Draft draft) {
        draft.box(-4, FLOOR + 3, 6, 3, FLOOR + 3, 6, Draft.log(LOG, 'x'));
        draft.set(1, FLOOR + 2, 6, Draft.lantern(true));
        draft.set(-3, FLOOR + 2, 6, Draft.lantern(true));
        draft.set(-4, FLOOR, 7, "white_bed[facing=west,part=head]");
        draft.set(-3, FLOOR, 7, "white_bed[facing=west,part=foot]");
        draft.box(3, FLOOR, 7, 3, FLOOR + 1, 7, BARREL);
        draft.set(2, FLOOR, 7, "crafting_table");
        for (int x = -2; x <= 2; x++) {
            draft.set(x, FLOOR, 6, "white_carpet");
        }
        draft.box(1, FLOOR, 5, 2, FLOOR, 5, "white_carpet");
    }

    private static void thatch(Draft draft) {
        for (int step = 0; step < 4; step++) {
            for (int x = -6; x <= 5; x++) {
                int y = FLOOR + 3 + step;
                draft.set(x, y, 2 + step, Draft.chance(x, step, 11) > 0.12 ? "hay_block[axis=x]" : "moss_block");
                draft.set(x, y, 9 - step, Draft.chance(x, step, 12) > 0.1 ? "hay_block[axis=x]" : "moss_block");
            }
        }
        for (int step = 1; step < 4; step++) {
            for (int z = 2 + step; z <= 9 - step; z++) {
                draft.set(-5, FLOOR + 2 + step, z, "spruce_planks");
                draft.set(4, FLOOR + 2 + step, z, step == 1 ? "oak_planks" : "spruce_planks");
            }
        }
        for (int x = -6; x <= 5; x++) {
            draft.set(x, FLOOR + 3, 1, Draft.slab("spruce", true));
            draft.set(x, FLOOR + 3, 10, Draft.slab("spruce", true));
            draft.set(x, FLOOR + 7, 5, Draft.slab("spruce", false));
            draft.set(x, FLOOR + 7, 6, Draft.slab("spruce", false));
        }
    }

    /** Stage 2: straight, painted and dry, with a stove, flowers and a tank three blocks high. */
    static void cottage(Draft draft) {
        String frame = "stripped_dark_oak_log";
        String beam = "stripped_spruce_log";
        for (int x = -8; x <= 7; x++) {
            for (int z = -1; z <= 11; z++) {
                boolean rim = x == -8 || x == 7;
                draft.set(
                        x,
                        DECK,
                        z,
                        rim ? Draft.log(beam, 'z') : z == -1 || z == 11 ? Draft.log(beam, 'x') : board(x, z));
            }
        }
        for (int x : new int[] {-8, -1, 7}) {
            for (int z : new int[] {-1, 5, 11}) {
                draft.pile(x, z, DECK - 1, Draft.log(LOG, 'y'));
            }
        }
        for (int y = FLOOR; y < FLOOR + 4; y++) {
            for (int x = -7; x <= 5; x++) {
                for (int z = 3; z <= 9; z++) {
                    boolean side = x == -7 || x == 5;
                    boolean front = z == 3 || z == 9;
                    if (side || front) {
                        draft.set(
                                x,
                                y,
                                z,
                                side && front || side && z == 6
                                        ? Draft.log(LOG, 'y')
                                        : y == FLOOR
                                                ? "cobblestone"
                                                : y == FLOOR + 3
                                                        ? Draft.log(beam, front ? 'x' : 'z')
                                                        : "white_terracotta");
                    }
                }
            }
        }
        draft.door("spruce", 3, FLOOR, 3, "left", true);
        draft.set(2, FLOOR, 3, "cobblestone");
        draft.set(4, FLOOR + 1, 3, "yellow_stained_glass");
        for (int z : new int[] {4, 5, 7, 8}) {
            draft.set(5, FLOOR + 1, z, "yellow_stained_glass");
            draft.set(6, FLOOR + 1, z, Draft.trapdoor("spruce", z % 3 == 1 ? "south" : "north", true, false));
        }
        for (int x : new int[] {-4, -3, 1, 2}) {
            draft.set(x, FLOOR + 1, 9, "yellow_stained_glass");
        }
        draft.tank(-6, FLOOR, 3, -1, FLOOR + 2, 5, 1, frame, "stripped_spruce_wood");
        // Low, or it would hide the fish from who looks from inside.
        draft.reef(-6, -1, FLOOR, 5, 5, 0.6, 1, 30);
        draft.window(-5, FLOOR + 1, 6, -2, FLOOR + 2, 6);
        draft.window(0, FLOOR + 1, 4, 0, FLOOR + 2, 5);

        // The roof: warm shingles with a ridge along the front.
        for (int step = 0; step <= 4; step++) {
            for (int x = -8; x <= 6; x++) {
                int y = FLOOR + 4 + step;
                draft.set(x, y, 2 + step, Draft.stairs("mangrove", "south", false));
                draft.set(x, y, 10 - step, Draft.stairs("mangrove", "north", false));
                if (step > 0 && (x == -7 || x == 5)) {
                    for (int z = 3 + step - 1; z <= 9 - step + 1; z++) {
                        draft.set(x, y - 1, z, step == 2 && z == 6 ? "yellow_stained_glass" : "white_terracotta");
                    }
                }
            }
        }
        draft.box(-8, FLOOR + 8, 6, 6, FLOOR + 8, 6, Draft.slab("mangrove", false));
        chimney(draft, 2, 8, FLOOR + 5, FLOOR + 9);
        parlour(draft, beam);
        // A little roof over the door and lamps on both sides.
        draft.set(3, FLOOR + 2, 2, Draft.slab("mangrove", true));
        draft.set(2, FLOOR + 2, 2, Draft.slab("mangrove", true));
        draft.set(4, FLOOR + 2, 2, Draft.slab("mangrove", true));
        draft.set(2, FLOOR + 1, 2, Draft.lantern(true));
        draft.set(4, FLOOR + 1, 2, Draft.lantern(true));
        for (int z = 0; z <= 10; z++) {
            draft.set(-8, FLOOR, z, FENCE);
            if (z > 5) {
                draft.set(7, FLOOR, z, FENCE);
            }
        }
        for (int x : new int[] {-8, 7}) {
            draft.lamp(x, FLOOR, -1, FENCE);
            draft.lamp(x, FLOOR, 11, FENCE);
        }
        draft.set(7, FLOOR, 4, BARREL);
        draft.set(7, FLOOR, 5, BARREL);
        draft.set(7, FLOOR + 1, 5, BARREL);
        for (int x = -7; x <= -5; x++) {
            draft.set(x, FLOOR, -1, Draft.leaves(x % 2 == 0));
        }
        draft.pedestal(1, FLOOR, 1, "chiseled_stone_bricks");
        draft.pedestal(6, FLOOR, 1, "chiseled_stone_bricks");
        draft.pier(12, "spruce_planks", Draft.log(LOG, 'y'));
    }

    /** Inside the second house: a stove under the chimney, a bed, books, a carpet and two lamps under a beam. */
    private static void parlour(Draft draft, String beam) {
        draft.box(3, FLOOR, 8, 3, FLOOR + 4, 8, "bricks");
        draft.set(3, FLOOR, 8, "smoker[facing=north,lit=true]");
        draft.box(-6, FLOOR + 4, 7, 4, FLOOR + 4, 7, Draft.log(beam, 'x'));
        for (int x : new int[] {-4, 1}) {
            draft.set(x, FLOOR + 3, 7, Draft.lantern(true));
        }
        draft.set(-6, FLOOR, 8, "white_bed[facing=west,part=head]");
        draft.set(-5, FLOOR, 8, "white_bed[facing=west,part=foot]");
        draft.set(-4, FLOOR, 8, BARREL);
        draft.set(4, FLOOR, 8, BARREL);
        draft.box(1, FLOOR, 8, 2, FLOOR, 8, "bookshelf");
        for (int x = -4; x <= 2; x++) {
            draft.set(x, FLOOR, 7, "blue_carpet");
        }
        draft.box(1, FLOOR, 5, 3, FLOOR, 6, "blue_carpet");
    }

    /** Two by two bricks with a fire hidden on top, so that it smokes by itself. */
    static void chimney(Draft draft, int x, int z, int low, int top) {
        draft.box(x, low, z, x + 1, top, z + 1, "bricks");
        draft.set(x, top, z, "campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]");
        draft.set(x + 1, top + 1, z + 1, "brick_wall");
    }
}
