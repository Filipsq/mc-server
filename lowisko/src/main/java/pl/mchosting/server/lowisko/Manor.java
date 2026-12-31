package pl.mchosting.server.lowisko;

/**
 * Stages 3 to 7: half-timbered houses with a gable to the pier, each larger than the one before. Downstairs one sits behind the
 * aquarium and looks at the fish; from stage 4 on a winding staircase leads up to a room under the roof with a balcony.
 *
 * @param half blocks from the middle to the wall at the side
 * @param back where the back wall is
 * @param tankLeft the first column of water, up to {@code tankRight}
 * @param tankHigh blocks of water in height, {@code tankDeep} from the glass to the back
 * @param storey blocks of the upper floor, 0 without one
 * @param towers none, one at the right side, or one on both sides
 * @param garden beds with flowers and a tree at the left side
 */
record Manor(
        int stage,
        int half,
        int back,
        int tankLeft,
        int tankRight,
        int tankHigh,
        int tankDeep,
        int storey,
        String roof,
        String ridge,
        String trim,
        int towers,
        boolean garden) {

    private static final int DECK = Draft.DECK;
    private static final int FLOOR = Draft.FLOOR;
    private static final String BEAM = "stripped_dark_oak_log";
    private static final String POST = "dark_oak_log";
    private static final String FENCE = "dark_oak_fence";
    private static final String WALL = "smooth_quartz";
    private static final String GLASS = "yellow_stained_glass";

    static Manor of(int stage) {
        return switch (stage) {
            case 3 -> new Manor(3, 6, 10, -5, 0, 3, 3, 0, "cut_copper", "cut_copper", BEAM, 0, false);
            case 4 ->
                new Manor(4, 7, 12, -6, 1, 4, 3, 4, "weathered_cut_copper", "weathered_cut_copper", BEAM, 0, false);
            case 5 -> new Manor(5, 8, 13, -6, 2, 5, 4, 5, "oxidized_cut_copper", "oxidized_cut_copper", BEAM, 0, false);
            case 6 -> new Manor(6, 8, 14, -6, 2, 6, 5, 5, "oxidized_cut_copper", "oxidized_cut_copper", BEAM, 1, true);
            default -> new Manor(7, 8, 15, -6, 2, 9, 6, 5, "dark_prismarine", "dark_prismarine", "gold_block", 2, true);
        };
    }

    /** The floor above the tank. */
    private int upper() {
        return FLOOR + tankHigh + 1;
    }

    /** Where the roof begins. */
    private int eaves() {
        return storey == 0 ? upper() : upper() + storey;
    }

    /** The door is two blocks wide, right of the tank. */
    private int door() {
        return tankRight + 3;
    }

    void build(Draft draft) {
        deck(draft);
        ground(draft);
        draft.tank(
                tankLeft,
                FLOOR,
                3,
                tankRight,
                FLOOR + tankHigh - 1,
                2 + tankDeep,
                stage < 5 ? 1 : 2,
                BEAM,
                "dark_prismarine");
        draft.reef(tankLeft, tankRight, FLOOR, 2 + tankDeep, 2 + tankDeep, 0.62, Math.min(4, tankHigh - 2), 3);
        if (stage >= 5) {
            draft.reef(tankLeft, tankRight, FLOOR, 1 + tankDeep, 1 + tankDeep, 0.3, 2, 8);
        }
        window(draft);
        entrance(draft);
        room(draft);
        if (storey > 0) {
            floorAbove(draft);
            loft(draft);
        } else {
            veranda(draft);
        }
        roof(draft);
        if (towers > 0) {
            tower(draft, 11, 11, eaves() + 3);
        }
        if (towers > 1) {
            tower(draft, -11, 11, eaves() + 3);
        }
        if (garden) {
            garden(draft);
        }
        things(draft);
        draft.pier(back + 3, "oak_planks", Draft.log(POST, 'y'));
    }

    /** Half of the deck: with towers it is as wide as the plot allows. */
    private int wide() {
        return towers > 0 ? 13 : half + 2;
    }

    private void deck(Draft draft) {
        int wide = wide();
        int end = back + 2;
        for (int x = -wide; x <= wide; x++) {
            for (int z = -1; z <= end; z++) {
                boolean side = Math.abs(x) == wide;
                boolean front = z == -1 || z == end;
                draft.set(
                        x,
                        DECK,
                        z,
                        side
                                ? Draft.log(BEAM, 'z')
                                : front
                                        ? Draft.log(BEAM, 'x')
                                        : Draft.chance(x, Math.floorDiv(z, 4), 3) > 0.18
                                                ? "oak_planks"
                                                : "birch_planks");
            }
        }
        for (int x : new int[] {-wide, -4, 4, wide}) {
            for (int z : new int[] {-1, 5, 10, end}) {
                draft.pile(x, z, DECK - 1, Math.abs(x) == wide ? Draft.log(POST, 'y') : "stone_bricks");
            }
        }
        for (int x : new int[] {-wide, wide}) {
            for (int z = 0; z < end; z++) {
                draft.set(x, FLOOR, z, FENCE);
            }
            draft.lamp(x, FLOOR, -1, FENCE);
            draft.lamp(x, FLOOR, end, FENCE);
        }
    }

    private boolean corner(int x, int z) {
        return Math.abs(x) == half && (z == 2 || z == back || z == 8);
    }

    private void ground(Draft draft) {
        for (int y = FLOOR; y < upper(); y++) {
            for (int x = -half; x <= half; x++) {
                for (int z = 2; z <= back; z++) {
                    if (Math.abs(x) == half || z == 2 || z == back) {
                        draft.set(
                                x,
                                y,
                                z,
                                corner(x, z) || z == back && Math.abs(x) % 4 == 0
                                        ? Draft.log(BEAM, 'y')
                                        : y == FLOOR ? "stone_bricks" : WALL);
                    }
                }
            }
        }
        draft.box(-half + 1, upper(), 3, half - 1, upper(), back - 1, "oak_planks");
        // Windows at the sides and at the back, one above the other in a high hall.
        for (int y = FLOOR + 1; y + 1 < upper() - 1 && y <= FLOOR + 5; y += 4) {
            for (int z : new int[] {6, 10, 11}) {
                if (z < back - 1) {
                    draft.box(half, y, z, half, y + 1, z, GLASS);
                    draft.box(-half, y, z, -half, y + 1, z, GLASS);
                }
            }
            for (int x : new int[] {-6, -5, 5, 6}) {
                if (Math.abs(x) < half) {
                    draft.box(x, y, back, x, y + 1, back, GLASS);
                }
            }
        }
    }

    /** Windows behind the tank and beside it, so that one sees the fish from the room and on the way in as well. */
    private void window(Draft draft) {
        int wall = 3 + tankDeep;
        int top = FLOOR + tankHigh - 1;
        draft.window(tankLeft, FLOOR + 1, wall, tankRight, top, wall);
        draft.window(tankRight + 1, FLOOR + 1, 4, tankRight + 1, top, wall - 1);
        // Next to them no coral may hide the fish.
        draft.box(tankLeft + 1, FLOOR + 1, wall - 1, tankRight, top, wall - 1, "water");
        draft.box(tankRight, FLOOR + 1, 4, tankRight, top, wall - 1, "water");
    }

    private void entrance(Draft draft) {
        int x = door();
        doors(draft, x, 2);
        draft.box(x - 1, FLOOR + 2, 2, x + 2, FLOOR + 2, 2, Draft.log(BEAM, 'x'));
        if (tankHigh > 3) {
            draft.box(x, FLOOR + 3, 2, x + 1, FLOOR + 3, 2, GLASS);
        }
        if (tankHigh > 6) {
            draft.box(x, FLOOR + 5, 2, x + 1, FLOOR + 7, 2, GLASS);
        }
        for (int side = x - 1; side <= x + 2; side++) {
            draft.set(side, FLOOR + 2, 1, Draft.trapdoor("dark_oak", "north", false, true));
        }
        draft.set(x - 1, FLOOR + 1, 1, Draft.lantern(true));
        draft.set(x + 2, FLOOR + 1, 1, Draft.lantern(true));
        // The way out to the pier behind the house.
        doors(draft, -1, back);
    }

    /** Two of them side by side that open to both walls, so that the whole way between them is free. */
    private static void doors(Draft draft, int x, int z) {
        draft.door("dark_oak", x, FLOOR, z, "right", true);
        draft.door("dark_oak", x + 1, FLOOR, z, "left", true);
    }

    /** Carpet, books, light and a bench to look at the fish from; the way from door to door stays free. */
    private void room(Draft draft) {
        int first = 4 + tankDeep;
        for (int x = -half + 1; x < half; x++) {
            for (int z = first; z < back; z++) {
                boolean rim = z == first || z == back - 1;
                draft.set(x, FLOOR, z, rim ? "light_blue_carpet" : "blue_carpet");
            }
        }
        // Behind the first two rows begins the staircase, where there is one.
        int shelves = storey > 0 ? first + 2 : back - 1;
        for (int z = first; z < shelves; z++) {
            draft.box(half - 1, FLOOR, z, half - 1, FLOOR + 1, z, z % 3 == 0 ? "fletching_table" : "bookshelf");
        }
        draft.box(half - 1, FLOOR, 4, half - 1, FLOOR + 1, 4, "bookshelf");
        draft.set(-half + 2, upper() - 1, back - 2, Draft.lantern(true));
        draft.set(0, upper() - 1, back - 2, Draft.lantern(true));
        draft.set(door(), upper() - 1, 5, Draft.lantern(true));
        if (storey > 0) {
            Winding.build(draft, half - 2, back - 2, FLOOR, upper() + 1);
            for (int x = -4; x <= -2; x++) {
                draft.set(x, FLOOR, first + 3, Draft.stairs("dark_oak", "south", false));
            }
            draft.set(-5, FLOOR, first + 3, "barrel[facing=up]");
            draft.set(-5, FLOOR + 1, first + 3, Draft.lantern(false));
        } else {
            draft.set(half - 2, upper() - 1, back - 2, Draft.lantern(true));
            bed(draft, -4, FLOOR, back - 1);
        }
    }

    /** A bed along the wall at the back, its head to the left. */
    private static void bed(Draft draft, int x, int y, int z) {
        draft.set(x, y, z, "white_bed[facing=west,part=head]");
        draft.set(x + 1, y, z, "white_bed[facing=west,part=foot]");
    }

    /** Stage 3 has no floor above: a roof on posts in front of the glass instead. */
    private void veranda(Draft draft) {
        int y = upper();
        for (int x = -half - 1; x <= half + 1; x++) {
            draft.set(x, y, 0, Draft.slab("dark_oak", false));
            draft.set(x, y, 1, Draft.slab("dark_oak", false));
        }
        for (int x : new int[] {-half - 1, tankRight + 1, half + 1}) {
            draft.box(x, FLOOR, 0, x, y - 1, 0, Draft.log(BEAM, 'y'));
        }
        draft.set(-2, y - 1, 0, Draft.lantern(true));
        draft.set(half - 1, y - 1, 0, Draft.lantern(true));
    }

    private void floorAbove(Draft draft) {
        int y = upper();
        int wide = half + 1;
        for (int x = -wide; x <= wide; x++) {
            for (int z = 0; z <= back + 1; z++) {
                if (Math.abs(x) == wide || z <= 1 || z == back + 1) {
                    draft.set(
                            x,
                            y,
                            z,
                            Math.abs(x) == wide
                                    ? Draft.log(BEAM, 'z')
                                    : z == 0 || z == back + 1 ? Draft.log(BEAM, 'x') : "oak_planks");
                }
            }
            draft.set(x, y + 1, 0, FENCE);
        }
        for (int x = -half; x <= half; x++) {
            draft.set(x, y, 2, Draft.log(BEAM, 'x'));
            draft.set(x, y, back, Draft.log(BEAM, 'x'));
        }
        for (int z = 3; z < back; z++) {
            draft.set(-half, y, z, Draft.log(BEAM, 'z'));
            draft.set(half, y, z, Draft.log(BEAM, 'z'));
        }
        for (int x = -half; x <= half; x += 4) {
            draft.set(x, y - 1, 1, Draft.stairs("dark_oak", "south", true));
        }
        for (int h = y + 1; h < y + storey; h++) {
            for (int x = -half; x <= half; x++) {
                for (int z = 2; z <= back; z++) {
                    boolean side = Math.abs(x) == half;
                    boolean front = z == 2 || z == back;
                    if (side || front) {
                        boolean post = front && Math.floorMod(x + half, 4) == 0 || side && (z % 4 == 1 || corner(x, z));
                        draft.set(x, h, z, post ? Draft.log(BEAM, 'y') : WALL);
                    }
                }
            }
        }
        for (int x = -half; x <= half; x++) {
            draft.set(x, y + storey, 2, Draft.log(BEAM, 'x'));
            draft.set(x, y + storey, back, Draft.log(BEAM, 'x'));
        }
        for (int z = 2; z <= back; z++) {
            draft.set(-half, y + storey, z, Draft.log(BEAM, 'z'));
            draft.set(half, y + storey, z, Draft.log(BEAM, 'z'));
        }
        // Between the posts are windows, with shutters in front.
        for (int left = -half + 1; left < half; left += 4) {
            int right = Math.min(left + 2, half - 1);
            for (int wall : new int[] {2, back}) {
                draft.box(left, y + 2, wall, right, y + 3, wall, GLASS);
            }
            for (int h = y + 2; h <= y + 3; h++) {
                draft.set(left, h, 1, Draft.trapdoor("dark_oak", "west", true, false));
                draft.set(right, h, 1, Draft.trapdoor("dark_oak", "east", true, false));
            }
        }
        for (int z : new int[] {3, 6, 7, 10, 11}) {
            if (z < back - 1) {
                draft.box(-half, y + 2, z, -half, y + 3, z, GLASS);
                draft.box(half, y + 2, z, half, y + 3, z, GLASS);
            }
        }
        for (int x : new int[] {-wide, wide}) {
            draft.set(x, y + 1, 1, FENCE);
            draft.set(x, y + 2, 0, Draft.lantern(false));
        }
        draft.set(-4, y + 2, 0, Draft.lantern(false));
        draft.set(4, y + 2, 0, Draft.lantern(false));
        for (int x = half - 3; x < half; x++) {
            draft.set(x, y + 1, 1, Draft.leaves(x % 2 == 0));
            draft.set(-x, y + 1, 1, Draft.leaves(x % 2 != 0));
        }
    }

    /** The room upstairs: a carpet, a bed, books, charts and light under two beams; a door leads out to the balcony. */
    private void loft(Draft draft) {
        int floor = upper() + 1;
        int beam = upper() + storey;
        for (int z : new int[] {5, back - 4}) {
            draft.box(-half + 1, beam, z, half - 1, beam, z, Draft.log(BEAM, 'x'));
            for (int x : new int[] {-half + 3, 0, half - 3}) {
                draft.set(x, beam - 1, z, Draft.lantern(true));
            }
        }
        for (int x = -3; x <= 2; x++) {
            for (int z = 4; z <= back - 4; z++) {
                boolean rim = x == -3 || x == 2 || z == 4 || z == back - 4;
                draft.set(x, floor, z, rim ? "light_blue_carpet" : "blue_carpet");
            }
        }
        // In the middle of the window next to the middle of the house.
        draft.door("dark_oak", -half + 2 + (half - 1) / 4 * 4, floor, 2, "left", true);
        bed(draft, -half + 1, floor, back - 1);
        draft.set(-half + 3, floor, back - 1, "barrel[facing=up]");
        draft.set(-half + 3, floor + 1, back - 1, Draft.lantern(false));
        for (int z : new int[] {5, 9}) {
            if (z < back - 2) {
                draft.box(-half + 1, floor, z, -half + 1, floor + 1, z, "bookshelf");
            }
        }
        draft.set(half - 1, floor, 3, "cartography_table");
        draft.set(half - 1, floor, 5, "bookshelf");
        draft.set(half - 1, floor + 1, 5, "bookshelf");
    }

    /** The ridge goes from the front to the back. */
    private void roof(Draft draft) {
        int wide = half + 2;
        int low = eaves();
        for (int step = 0; step < wide; step++) {
            int y = low + step;
            int x = wide - step;
            for (int z = 0; z <= back + 2; z++) {
                boolean rim = z == 0 || z == back + 2;
                if (rim && step % 3 == 0 && !trim.equals(BEAM)) {
                    draft.set(-x, y, z, trim);
                    draft.set(x, y, z, trim);
                } else {
                    draft.set(-x, y, z, Draft.stairs(roof, "east", false));
                    draft.set(x, y, z, Draft.stairs(roof, "west", false));
                }
                if (rim && x > 1) {
                    draft.set(-x + 1, y, z, ridge);
                    draft.set(x - 1, y, z, ridge);
                }
            }
            if (step >= 1) {
                for (int side = -x + 1; side < x; side++) {
                    for (int z : new int[] {2, back}) {
                        boolean post = side == 0 || Math.abs(side) == x - 1;
                        draft.set(side, y, z, post ? Draft.log(BEAM, 'y') : step == 4 ? Draft.log(BEAM, 'x') : WALL);
                    }
                }
            }
        }
        int top = low + wide;
        // A round window in the gable, on both ends.
        int eye = low + (half >= 8 ? 3 : 2);
        double round = half >= 8 ? 2.3 : 1.5;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                double away = Math.hypot(dx, dy);
                if (away <= round) {
                    String block = away > round - 0.8 ? Draft.log(BEAM, 'x') : GLASS;
                    draft.set(dx, eye + dy, 2, block);
                    draft.set(dx, eye + dy, back, block);
                }
            }
        }
        draft.box(0, eye + 1, 3, 0, top - 1, 3, "iron_chain[axis=y,waterlogged=false]");
        draft.set(0, eye, 3, Draft.lantern(true));
        for (int z = 1; z <= back + 1; z++) {
            draft.set(0, top, z, Draft.slab(roof, false));
        }
        draft.set(0, top, 0, trim.equals(BEAM) ? ridge : trim);
        draft.set(0, top, back + 2, trim.equals(BEAM) ? ridge : trim);
        draft.set(0, top + 1, 0, "lightning_rod[facing=up,powered=false,waterlogged=false]");
        if (towers < 2) {
            // It begins in the roof itself, for whoever looks up from the room below.
            Hut.chimney(draft, half - 3, back - 3, low + 5, low + half + (storey == 0 ? 2 : 1));
        }
    }

    /** A round tower with a pointed roof and a lamp that is seen from the sea. */
    private void tower(Draft draft, int x, int z, int top) {
        double radius = 2.3;
        for (int y = DECK; y < top; y++) {
            boolean band = (y - FLOOR) % 6 == 5;
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    double away = Math.hypot(dx, dz);
                    if (away <= radius) {
                        boolean wall = away > radius - 1.1;
                        draft.set(
                                x + dx,
                                y,
                                z + dz,
                                wall
                                        ? band
                                                ? trim.equals(BEAM) ? Draft.log(BEAM, 'y') : trim
                                                : y < FLOOR + 2 ? "stone_bricks" : WALL
                                        : dx == 0 && dz == 0 ? Draft.log(BEAM, 'y') : "air");
                    }
                }
            }
            if ((y - FLOOR) % 6 == 2 || (y - FLOOR) % 6 == 3) {
                int out = x > 0 ? 2 : -2;
                draft.set(x + out, y, z, GLASS);
                draft.set(x, y, z - 2, GLASS);
                draft.set(x, y, z + 2, GLASS);
                draft.set(x, y, z, "shroomlight");
            }
        }
        for (int corner = -1; corner <= 1; corner += 2) {
            draft.pile(x + corner, z - 1, DECK - 1, "stone_bricks");
            draft.pile(x + corner, z + 1, DECK - 1, "stone_bricks");
        }
        draft.ring(x, top, z, 0, 3.1, trim.equals(BEAM) ? "dark_oak_planks" : trim);
        // The lamp room.
        for (int y = top + 1; y <= top + 2; y++) {
            draft.ring(x, y, z, 0, 0.5, "ochre_froglight[axis=y]");
            for (int dx = -2; dx <= 2; dx += 2) {
                for (int dz = -2; dz <= 2; dz += 2) {
                    if (dx != 0 && dz != 0) {
                        draft.set(x + dx, y, z + dz, Draft.log(BEAM, 'y'));
                    }
                }
            }
        }
        double[] cone = {3.1, 2.7, 2.2, 1.7, 1.1, 0.6, 0.4};
        for (int i = 0; i < cone.length; i++) {
            draft.ring(x, top + 3 + i, z, 0, cone[i], ridge);
        }
        draft.set(x, top + 3 + cone.length, z, "lightning_rod[facing=up,powered=false,waterlogged=false]");
    }

    /** Beds with flowers along the left side and a small tree in blossom. */
    private void garden(Draft draft) {
        for (int z = 0; z <= 6; z++) {
            draft.set(-12, FLOOR, z, "moss_block");
            if (z % 2 == 0) {
                draft.set(-12, FLOOR + 1, z, z % 4 == 0 ? "pink_tulip" : "allium");
            }
        }
        draft.box(-12, FLOOR, 2, -11, FLOOR, 3, "moss_block");
        draft.box(-12, FLOOR + 1, 3, -12, FLOOR + 4, 3, Draft.log("cherry_log", 'y'));
        String blossom = "cherry_leaves[persistent=true]";
        for (int dx = -2; dx <= 1; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = 0; dy <= 2; dy++) {
                    boolean stem = dx == 0 && dz == 0 && dy == 0;
                    if (!stem && Math.hypot(Math.hypot(dx, dz), dy - 0.6) <= 2.2 && Math.abs(-12 + dx) <= Plot.WIDE) {
                        draft.set(-12 + dx, FLOOR + 4 + dy, 3 + dz, blossom);
                    }
                }
            }
        }
        for (int x = -10; x <= -8; x++) {
            draft.set(x, FLOOR, -1, Draft.leaves(x % 2 == 0));
        }
        for (int z = 1; z <= 5; z++) {
            draft.set(12, FLOOR, z, Draft.leaves(z % 2 == 0));
        }
    }

    /** Barrels at the wall and the pedestals: some in front of the house, the others in the rooms. */
    private void things(Draft draft) {
        String stone = stage < 6 ? "chiseled_stone_bricks" : "chiseled_quartz_block";
        int right = door() + 2;
        if (stage < 6) {
            draft.set(half + 1, FLOOR, 3, "barrel[facing=up]");
            draft.set(half + 1, FLOOR, 4, "barrel[facing=up]");
            draft.set(half + 1, FLOOR + 1, 4, "barrel[facing=up]");
        }
        for (int x = -half; x <= -half + 1; x++) {
            draft.set(x, FLOOR, -1, Draft.leaves(x % 2 == 0));
        }
        int above = upper() + 1;
        int[][] places = {
            {right, FLOOR, 0},
            {tankLeft - 1, FLOOR, 1},
            {-half + 1, FLOOR, back - 1},
            {-half + 1, above, 3},
            {right + 1, FLOOR, -1},
            {-half + 1, FLOOR, 5 + tankDeep},
            {-9, FLOOR, 0},
            {9, FLOOR, 0},
            {-half + 1, above, 7},
            {half - 1, above, 7}
        };
        for (int i = 0; i < Stage.of(stage).relics; i++) {
            draft.pedestal(places[i][0], places[i][1], places[i][2], stone);
        }
    }
}
