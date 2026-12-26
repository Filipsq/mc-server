package pl.mchosting.server.lowisko;

/**
 * Stages 8 to 10: white houses around a round aquarium with glass on all sides and a dome above it.
 *
 * @param radius of the water with its glass, {@code high} the blocks of water in height
 * @param plate half of the eight-cornered terrace
 * @param front the height of the towers in front, {@code rear} of those behind, 0 without them
 * @param wings arcades with a roof garden at both sides
 * @param dome the two blocks of the roofs
 */
record Palace(
        int stage, double radius, int high, int plate, int front, int rear, boolean wings, String[] dome, String trim) {

    private static final int DECK = Draft.DECK;
    private static final int FLOOR = Draft.FLOOR;
    private static final int SEA = Harbour.SEA;

    /** The middle of the terrace on the z axis. */
    private static final int MIDDLE = 11;

    private static final String WHITE = "smooth_quartz";
    private static final String PILLAR = "quartz_pillar[axis=y]";
    private static final String GLASS = "yellow_stained_glass";
    private static final String GOLD = "gold_block";
    private static final String ROD = "lightning_rod[facing=up,powered=false,waterlogged=false]";

    static Palace of(int stage) {
        return switch (stage) {
            case 8 ->
                new Palace(8, 5.4, 11, 12, 5, 0, false, new String[] {"cut_copper", "copper_block"}, "copper_block");
            case 9 ->
                new Palace(9, 5.9, 12, 13, 7, 14, true, new String[] {"dark_prismarine", "prismarine_bricks"}, GOLD);
            default ->
                new Palace(10, 6.9, 16, 13, 7, 21, true, new String[] {"oxidized_copper", "oxidized_cut_copper"}, GOLD);
        };
    }

    void build(Draft draft) {
        terrace(draft);
        column(draft);
        roof(draft);
        for (int side : new int[] {-1, 1}) {
            tower(draft, side * (plate - 2), stage == 8 ? 2 : 1, front, 2.1);
            if (rear > 0) {
                tower(draft, side * 10, 20, rear, 2.6);
            }
            if (wings) {
                wing(draft, side);
            } else {
                pergola(draft, side);
            }
            // The corners of the smaller terrace are cut off right beside the steps.
            int x = side * (stage == 8 ? 4 : 5);
            int z = stage == 8 ? 0 : -1;
            draft.box(x, FLOOR, z, x, FLOOR + 1, z, PILLAR);
            draft.set(x, FLOOR + 2, z, trim);
            draft.set(x, FLOOR + 3, z, "ochre_froglight[axis=y]");
        }
        rear(draft);
        pedestals(draft);
        draft.pier(MIDDLE + plate + 1, "prismarine_bricks", "prismarine_bricks");
    }

    /** How far out a block of the terrace is: straight sides with cut corners. */
    private static double out(int x, int z) {
        int dz = z - MIDDLE;
        return Math.max(Math.max(Math.abs(x), Math.abs(dz)), (Math.abs(x) + Math.abs(dz)) * 0.72);
    }

    private void terrace(Draft draft) {
        for (int x = -plate; x <= plate; x++) {
            for (int z = MIDDLE - plate; z <= MIDDLE + plate; z++) {
                double out = out(x, z);
                if (out > plate) {
                    continue;
                }
                boolean light = Math.floorMod(x + z, 2) == 0;
                draft.set(
                        x,
                        DECK,
                        z,
                        out > plate - 0.8
                                ? trim
                                : out > plate - 1.8 ? "prismarine_bricks" : light ? "polished_diorite" : WHITE);
                if (out > plate - 2) {
                    draft.set(x, SEA, z, "dark_prismarine");
                }
                if (out > plate - 2.7 && out <= plate - 1) {
                    boolean lamp = out > plate - 2 && Math.floorMod(x + z, 4) == 0;
                    draft.set(x, SEA - 1, z, lamp ? "sea_lantern" : "dark_prismarine");
                }
            }
        }
        int near = plate - 1;
        for (int side : new int[] {-1, 1}) {
            for (int[] foot : new int[][] {{near, -4}, {near, 4}, {5, -near}, {5, near}}) {
                draft.pile(side * foot[0], MIDDLE + foot[1], SEA - 2, "dark_prismarine");
            }
        }
        // The steps down to the pier.
        for (int z = MIDDLE - plate - 1; z >= Plot.FRONT || z >= -1; z--) {
            for (int x = -3; x <= 3; x++) {
                if (z >= Plot.FRONT) {
                    draft.set(x, DECK, z, Math.abs(x) == 3 ? trim : WHITE);
                }
            }
        }
        for (int side : new int[] {-1, 1}) {
            if (stage > 8) {
                draft.set(side * 6, FLOOR, 0, Draft.leaves(true));
                draft.set(side * 7, FLOOR, 0, Draft.leaves(false));
                draft.set(side * 7, FLOOR, 1, Draft.leaves(true));
            }
        }
    }

    /** The round aquarium between eight pillars. */
    private void column(Draft draft) {
        double inner = radius - 0.45;
        for (int y = FLOOR; y < FLOOR + high; y++) {
            draft.ring(0, y, MIDDLE, 0, inner, "water");
            draft.ring(0, y, MIDDLE, inner + 1e-6, radius + 0.6, "barrier");
        }
        draft.ring(0, DECK, MIDDLE, 0, inner, "sand");
        draft.ring(0, SEA, MIDDLE, 0, inner, "dark_prismarine");
        draft.ring(0, DECK, MIDDLE, inner + 1e-6, radius + 0.6, trim);
        double reef = radius * 0.3;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                double away = Math.hypot(dx, dz);
                if (away > reef) {
                    continue;
                }
                // A rock of corals in the middle, highest behind.
                int tall = (int) Math.max(2, high * (0.62 - 0.22 * away) + dz);
                for (int h = 0; h < Math.min(tall, high - 2); h++) {
                    boolean lamp = away < 1 && h % 4 == 2 || Math.floorMod(h * 3 + dx * 5 + dz * 7, 11) == 0;
                    draft.set(
                            dx, FLOOR + h, MIDDLE + dz, lamp ? "sea_lantern" : Draft.coral((h + dx * 2 + dz * 3) / 2));
                }
                if (Draft.chance(dx, dz, 61) < 0.7) {
                    draft.set(
                            dx,
                            FLOOR + Math.min(tall, high - 2),
                            MIDDLE + dz,
                            Draft.coral(dx + dz * 2).replace("_block", "") + "[waterlogged=true]");
                }
            }
        }
        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = -7; dz <= 7; dz++) {
                double away = Math.hypot(dx, dz);
                if (away <= inner
                        && away > reef
                        && draft.at(dx, FLOOR, MIDDLE + dz).equals("water")) {
                    double kind = Draft.chance(dx, dz, 63);
                    if (kind < 0.3) {
                        draft.set(
                                dx,
                                FLOOR,
                                MIDDLE + dz,
                                kind < 0.16 ? "seagrass" : "sea_pickle[pickles=4,waterlogged=true]");
                    }
                }
            }
        }
        for (int i = 0; i < 8; i++) {
            double angle = Math.toRadians(22.5 + 45 * i);
            int x = (int) Math.round(radius * Math.cos(angle));
            int z = MIDDLE + (int) Math.round(radius * Math.sin(angle));
            draft.box(x, FLOOR, z, x, FLOOR + high - 1, z, PILLAR);
            draft.set(x, FLOOR, z, trim);
            draft.set(x, FLOOR + high - 1, z, trim);
            double light = Math.toRadians(45 * i);
            draft.set(
                    (int) Math.round((radius - 1.6) * Math.cos(light)),
                    DECK,
                    MIDDLE + (int) Math.round((radius - 1.6) * Math.sin(light)),
                    "sea_lantern");
        }
        draft.tank(Tank.round(0, FLOOR, MIDDLE, radius, FLOOR + high - 1, reef));
    }

    private void roof(Draft draft) {
        int y = FLOOR + high;
        // The lid of the water is a lamp.
        draft.ring(0, y, MIDDLE, 0, radius - 1, "sea_lantern");
        draft.ring(0, y, MIDDLE, radius - 1, radius + 1.8, WHITE);
        draft.ring(0, y + 1, MIDDLE, radius - 1, radius + 0.9, WHITE);
        draft.ring(0, y + 1, MIDDLE, radius + 0.9 + 1e-6, radius + 1.8, trim);
        draft.ring(0, y + 2, MIDDLE, radius - 1.6, radius + 0.4, WHITE);
        double wide = radius - 0.1;
        double tall = radius + 1.1;
        for (int h = 0; h <= Math.ceil(tall); h++) {
            for (int dx = -8; dx <= 8; dx++) {
                for (int dz = -8; dz <= 8; dz++) {
                    double away = Math.hypot(Math.hypot(dx, dz) / wide, h / tall);
                    if (away <= 1.04 && away > 0.78) {
                        boolean rib = Math.min(Math.abs(dx), Math.abs(dz)) == 0 || Math.abs(dx) == Math.abs(dz);
                        int patch = Math.floorDiv(dx, 2) + 31 * Math.floorDiv(h, 2);
                        boolean first = Draft.chance(patch, Math.floorDiv(dz, 2), 4) > 0.3;
                        draft.set(dx, y + 3 + h, MIDDLE + dz, rib ? trim : dome[first ? 0 : 1]);
                    }
                }
            }
        }
        int top = y + 3 + (int) Math.round(tall);
        draft.ring(0, top, MIDDLE, 0, 1.6, trim);
        draft.set(0, top + 1, MIDDLE, trim);
        if (stage == Stage.MOST) {
            draft.statue(0, top + 2, MIDDLE);
        } else {
            draft.set(0, top + 2, MIDDLE, ROD);
        }
    }

    private void tower(Draft draft, int x, int z, int tall, double radius) {
        int reach = (int) Math.ceil(radius);
        for (int y = DECK; y < FLOOR + tall; y++) {
            boolean band = (y - FLOOR) % 6 == 4 && y > FLOOR;
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    double away = Math.hypot(dx, dz);
                    if (away <= radius) {
                        boolean rib = Math.floorMod(Math.round(Math.toDegrees(Math.atan2(dz, dx)) / 22.5), 2) == 1;
                        draft.set(
                                x + dx,
                                y,
                                z + dz,
                                away == 0
                                        ? WHITE
                                        : away < radius - 1.05 && y > DECK
                                                ? "air"
                                                : band ? trim : rib ? PILLAR : WHITE);
                    }
                }
            }
        }
        for (int corner = -1; corner <= 1; corner += 2) {
            draft.pile(x + corner, z - 1, DECK - 1, "dark_prismarine");
            draft.pile(x + corner, z + 1, DECK - 1, "dark_prismarine");
        }
        int wall = (int) Math.round(radius - 0.2);
        for (int low = 1; low + 2 < tall; low += 6) {
            for (int[] way : new int[][] {{0, -1}, {1, 0}, {-1, 0}, {0, 1}}) {
                draft.box(
                        x + way[0] * wall,
                        FLOOR + low,
                        z + way[1] * wall,
                        x + way[0] * wall,
                        FLOOR + low + 1,
                        z + way[1] * wall,
                        GLASS);
            }
            draft.set(x, FLOOR + low, z, "shroomlight");
        }
        int top = FLOOR + tall;
        draft.ring(x, top, z, 0, radius + 0.1, WHITE);
        draft.ring(x, top, z, radius + 0.1 + 1e-6, radius + 0.9, trim);
        double[] cone = radius > 2.5
                ? new double[] {3.6, 3.1, 2.7, 2.3, 2, 1.6, 1.2, 0.9, 0.5, 0.5}
                : new double[] {3, 2.5, 2.1, 1.6, 1.1, 0.6, 0.4};
        for (int i = 0; i < cone.length; i++) {
            draft.ring(x, top + 1 + i, z, 0, cone[i], dome[i % 3 == 1 ? 1 : 0]);
        }
        draft.set(x, top + 1 + cone.length, z, trim);
        draft.set(x, top + 2 + cone.length, z, ROD);
    }

    /** An arcade with flowers on its roof. */
    private void wing(Draft draft, int side) {
        int roof = FLOOR + 6;
        for (int z = 5; z <= 17; z++) {
            boolean pillar = (z - 5) % 3 == 0;
            for (int out = 9; out <= 12; out++) {
                draft.set(side * out, roof, z, out == 12 && z % 2 != 0 ? trim : WHITE);
            }
            if (pillar) {
                draft.box(side * 12, FLOOR, z, side * 12, roof - 1, z, PILLAR);
            } else {
                draft.set(side * 12, roof - 1, z, Draft.stairs("quartz", (z - 5) % 3 == 2 ? "south" : "north", true));
            }
            draft.set(side * 12, roof + 1, z, pillar ? "quartz_block" : "iron_bars");
            if ((z - 6) % 5 == 0) {
                draft.set(side * 10, roof + 1, z, Draft.leaves(true));
                draft.set(side * 10, roof + 2, z, Draft.leaves(z == 11));
                draft.set(side * 11, roof - 1, z, Draft.lantern(true));
            }
        }
    }

    /** Stage 8 has beams with leaves at its sides instead of stone wings. */
    private void pergola(Draft draft, int side) {
        for (int z = 7; z <= 15; z++) {
            if ((z - 7) % 4 == 0) {
                draft.box(side * 9, FLOOR, z, side * 9, FLOOR + 3, z, PILLAR);
                draft.box(side * 6, FLOOR + 4, z, side * 9, FLOOR + 4, z, Draft.log("stripped_oak_log", 'x'));
                draft.set(side * 8, FLOOR + 3, z, Draft.lantern(true));
            }
            draft.set(side * 9, FLOOR + 4, z, Draft.log("stripped_oak_log", 'z'));
            if (Draft.chance(side, z, 71) < 0.6) {
                draft.set(side * 9, FLOOR + 5, z, Draft.leaves(z % 2 == 0));
            }
            if (Draft.chance(side, z, 72) < 0.5 && z % 4 != 3) {
                draft.set(side * 8, FLOOR + 4, z, Draft.leaves(z % 3 == 0));
            }
        }
    }

    /** Open arches behind, so that who comes with a boat sees the fish from the pier. */
    private void rear(Draft draft) {
        int z = MIDDLE + plate - 3;
        int half = rear > 0 ? 7 : 5;
        int tall = 5;
        for (int x = -half; x <= half; x++) {
            boolean pillar = x != 0 && Math.abs(x) % 3 == 0 || Math.abs(x) == half;
            for (int h = 0; h < tall; h++) {
                draft.set(x, FLOOR + h, z, pillar ? PILLAR : "air");
            }
            draft.set(x, FLOOR + tall, z, WHITE);
            draft.set(x, FLOOR + tall + 1, z, pillar ? Draft.leaves(x % 2 == 0) : trim);
        }
        for (int side : new int[] {-1, 1}) {
            draft.set(side * 3, FLOOR, z + 1, "quartz_block");
            draft.set(side * 3, FLOOR + 1, z + 1, Draft.lantern(false));
        }
    }

    /** All around the terrace, so that the treasures are seen on the walk around the glass. */
    private void pedestals(Draft draft) {
        String stone = "chiseled_quartz_block";
        int count = Stage.of(stage).relics;
        int done = 0;
        int[][] places = {
            {3, 0}, {-3, 0}, {9, 7}, {-9, 7}, {9, 15}, {-9, 15}, {9, 11}, {-9, 11}, {4, 20}, {-4, 20}, {7, 3}, {-7, 3},
            {6, 19}, {-6, 19}, {11, 9}, {-11, 9}, {11, 13}, {-11, 13}, {10, 5}, {-10, 5}
        };
        int[][] small = {
            {3, 1}, {-3, 1}, {7, 7}, {-7, 7}, {7, 15}, {-7, 15}, {7, 11}, {-7, 11}, {3, 18}, {-3, 18}, {5, 4}, {-5, 4},
            {5, 17}
        };
        for (int[] place : stage == 8 ? small : places) {
            if (done++ < count) {
                draft.pedestal(place[0], FLOOR, place[1], stone);
            }
        }
    }
}
