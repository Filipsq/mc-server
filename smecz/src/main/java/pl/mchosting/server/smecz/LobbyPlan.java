package pl.mchosting.server.smecz;

import java.util.List;
import java.util.Optional;

/** Indoor volleyball centre. All positions are relative to the middle of the hall. */
final class LobbyPlan {
    static final int HALF_WIDTH = 36;
    static final int HALF_LENGTH = 48;
    static final int COURT_Z = -12;
    static final int FLIGHT_STEPS = 24;

    /** Two mirrored parabolas with a low bounce at each baseline. */
    static Vec3 ballPosition(int step) {
        double t = (double) (step % FLIGHT_STEPS) / FLIGHT_STEPS;
        double direction = step < FLIGHT_STEPS ? 1 : -1;
        double along = direction * (2 * t - 1);
        return new Vec3(5 * along, 0.9 + 32 * t * (1 - t), COURT_Z + 15 * along);
    }

    static final int PAD_HALF = 2;

    record Pad(Mode mode, int x, int z, String block) {}

    static final List<Pad> PADS = List.of(
            new Pad(Mode.SOLO, -20, 24, "WHITE_CONCRETE"),
            new Pad(Mode.DUO, -12, 24, "LIGHT_BLUE_CONCRETE"),
            new Pad(Mode.TRIO, -4, 24, "BLUE_CONCRETE"),
            new Pad(Mode.RANKED, 4, 24, "PURPLE_CONCRETE"),
            new Pad(Mode.BOT, 12, 24, "RED_CONCRETE"),
            new Pad(Mode.PRACTICE, 20, 24, "LIME_CONCRETE"));

    static final Vec3 SPAWN = new Vec3(0, 0, 36);
    static final Vec3 SHOP = new Vec3(-17, 0, 15);

    private LobbyPlan() {}

    /** The pad under a point of the lobby, if any. */
    static Optional<Pad> padAt(double x, double z) {
        for (Pad pad : PADS) {
            // Block x covers [x - 0.5, x + 0.5] in centred coordinates.
            if (Math.abs(x - pad.x()) <= PAD_HALF + 0.5 && Math.abs(z - pad.z()) <= PAD_HALF + 0.5) {
                return Optional.of(pad);
            }
        }
        return Optional.empty();
    }

    static Pad sector(Mode mode) {
        return PADS.stream().filter(pad -> pad.mode() == mode).findFirst().orElseThrow();
    }

    static boolean inSector(Mode mode, Vec3 point) {
        return padAt(point.x(), point.z()).map(pad -> pad.mode() == mode).orElse(false);
    }

    static boolean outside(Vec3 position) {
        return Math.abs(position.x()) >= HALF_WIDTH
                || Math.abs(position.z()) >= HALF_LENGTH
                || position.y() < -1
                || position.y() >= HallPlan.roof((int) Math.round(position.x()));
    }

    private static final HallPlan.Surface SURFACE = new HallPlan.Surface(10, 20, 7, 16, 24);
    private final HallPlan structure = new HallPlan(HALF_WIDTH, HALF_LENGTH, LobbyPlan::floor);

    static List<CourtPlan.Placement> blocks() {
        LobbyPlan hall = new LobbyPlan();
        hall.net();
        for (int side : new int[] {-1, 1}) {
            hall.structure.stands(side, 18, COURT_Z, 8);
            hall.board(side);
            hall.trophy(side * 20);
            hall.kiosk(side * 17, side < 0 ? "ORANGE_WOOL" : "CYAN_WOOL");
        }
        hall.volleyball();
        hall.structure.scoreboard(-1);
        return hall.structure.blocks();
    }

    private void put(int x, int y, int z, String material) {
        structure.put(x, y, z, material);
    }

    private static String floor(int x, int z) {
        int dx = Math.abs(x);
        int dz = Math.abs(z - COURT_Z);
        if (dx <= SURFACE.surroundX() && dz <= SURFACE.surroundZ()) {
            return SURFACE.floor(dx, dz);
        }
        for (Pad pad : PADS) {
            int px = Math.abs(x - pad.x());
            int pz = Math.abs(z - pad.z());
            if (px <= PAD_HALF && pz <= PAD_HALF) {
                if (px == PAD_HALF && pz == PAD_HALF) {
                    return "SEA_LANTERN";
                }
                return px == PAD_HALF || pz == PAD_HALF ? "GOLD_BLOCK" : pad.block();
            }
            if (px <= 1 && z == 28 + px) {
                return pad.block();
            }
        }
        if (z > 12 && dx < 24) {
            // Mirrored team chevrons point from the spawn towards the six entry pads.
            if (z >= 32 && z <= 41 && dx >= 5 && dx <= 17) {
                int stripe = z - Math.abs(dx - 11);
                if (stripe == 32 || stripe == 36) {
                    return "WHITE_CONCRETE";
                }
                if (stripe == 33 || stripe == 34 || stripe == 37 || stripe == 38) {
                    return x < 0 ? "BLUE_CONCRETE" : "ORANGE_CONCRETE";
                }
            }
            if (dx == 2 || dx == 22 || z == 31 || z == 42) {
                return (dx + z) % 6 == 0 ? "OCHRE_FROGLIGHT" : "STRIPPED_DARK_OAK_WOOD";
            }
            return dx < 2 ? "CYAN_CONCRETE" : "BIRCH_PLANKS";
        }
        return (dx + dz) % 8 == 0 ? "POLISHED_ANDESITE" : "SMOOTH_STONE";
    }

    private void net() {
        for (int x = -12; x <= 12; x++) {
            if (Math.abs(x) == 12) {
                for (int y = 0; y < 5; y++) {
                    put(x, y, COURT_Z, y == 4 ? "OCHRE_FROGLIGHT" : x < 0 ? "BLUE_CONCRETE" : "RED_CONCRETE");
                }
            } else {
                put(x, 1, COURT_Z, "BLACK_STAINED_GLASS_PANE");
                put(x, 2, COURT_Z, "BLACK_STAINED_GLASS_PANE");
                put(x, 3, COURT_Z, "WHITE_STAINED_GLASS_PANE");
            }
        }
    }

    private void board(int side) {
        String team = side < 0 ? "LIGHT_BLUE_CONCRETE" : "ORANGE_CONCRETE";
        for (int z : new int[] {20, 32}) {
            for (int i = -4; i <= 4; i++) {
                for (int y = 0; y < 7; y++) {
                    boolean edge = Math.abs(i) == 4 || y == 0 || y == 6;
                    put(30 * side, y, z + i, edge ? (y == 6 ? "SEA_LANTERN" : team) : "BLACK_CONCRETE");
                }
            }
        }
    }

    private void trophy(int center) {
        for (int x = -3; x <= 3; x++) {
            for (int z = -2; z <= 2; z++) {
                put(center + x, 0, 40 + z, "POLISHED_BLACKSTONE");
                put(
                        center + x,
                        1,
                        40 + z,
                        Math.abs(x) == 3 ? "OCHRE_FROGLIGHT" : center < 0 ? "BLUE_CONCRETE" : "ORANGE_CONCRETE");
            }
        }
        for (int y = 2; y <= 8; y++) {
            int radius = switch (y) {
                case 2, 6 -> 1;
                case 7, 8 -> 2;
                default -> 0;
            };
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx * dx + dz * dz <= radius * radius + 1) {
                        put(center + dx, y, 40 + dz, y == 8 ? "OCHRE_FROGLIGHT" : "GOLD_BLOCK");
                    }
                }
            }
        }
        for (int side : new int[] {-1, 1}) {
            for (int i = 0; i < 3; i++) {
                put(center + side * (2 + i), 8, 40, "GOLD_BLOCK");
                put(center + side * 4, 8 - i, 40, "GOLD_BLOCK");
                put(center + side * (2 + i), 6, 40, "GOLD_BLOCK");
            }
        }
    }

    private void kiosk(int center, String color) {
        for (int dx = -4; dx <= 4; dx++) {
            for (int z = 13; z <= 17; z++) {
                put(center + dx, 4, z, dx % 2 == 0 ? color : "WHITE_WOOL");
            }
            put(center + dx, 0, 16, dx % 3 == 0 ? "OCHRE_FROGLIGHT" : "SPRUCE_PLANKS");
            for (int y = 0; y < 4; y++) {
                put(center + dx, y, 13, y == 2 ? color : "DARK_OAK_PLANKS");
                if (Math.abs(dx) == 4) {
                    put(center + dx, y, 16, "STRIPPED_SPRUCE_LOG");
                }
            }
        }
        for (int dx : new int[] {-3, 3}) {
            put(center + dx, 3, 16, "SEA_LANTERN");
        }
    }

    /** Suspended blue, white and gold volleyball with a light ring over the entrance. */
    private void volleyball() {
        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                int r = x * x + z * z;
                if (r >= 30 && r <= 40) {
                    put(x, 9, 24 + z, (x + z) % 3 == 0 ? "SEA_LANTERN" : "LIGHT_BLUE_STAINED_GLASS");
                }
                for (int y = -4; y <= 4; y++) {
                    int d = r + y * y;
                    if (d >= 12 && d <= 20) {
                        int stripe = Math.floorMod(x + y + Math.abs(z), 9);
                        put(
                                x,
                                14 + y,
                                24 + z,
                                stripe < 3 ? "BLUE_CONCRETE" : stripe < 6 ? "YELLOW_CONCRETE" : "WHITE_CONCRETE");
                    }
                }
            }
        }
        for (int y = 19; y < 26; y++) {
            put(0, y, 24, "IRON_BLOCK");
        }
    }
}
