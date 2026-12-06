package pl.mchosting.server.smecz;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The Smecz! lobby: a round sandy island next to the courts. Players arrive at {@link #SPAWN},
 * see four coloured pads in front of them (standing on one queues for that match, the red one starts
 * training with the bot) and the shop stall behind the pads. Coordinates are relative to the lobby's
 * centre block, like {@link CourtPlan}.
 */
final class LobbyPlan {

    static final int RADIUS = 16;
    /** Pads are 5×5: two blocks around their centre. */
    static final int PAD_HALF = 2;

    /** A queue pad: standing on it waits for {@code mode}. */
    record Pad(Mode mode, int x, int z, String block) {}

    static final List<Pad> PADS = List.of(
            new Pad(Mode.SOLO, -9, -5, "WHITE_CONCRETE"),
            new Pad(Mode.DUO, -3, -5, "LIGHT_BLUE_CONCRETE"),
            new Pad(Mode.TRIO, 3, -5, "BLUE_CONCRETE"),
            new Pad(Mode.BOT, 9, -5, "RED_CONCRETE"),
            new Pad(Mode.RANKED, 0, 1, "PURPLE_CONCRETE"));

    /** Where players appear, looking north at the pads. */
    static final Vec3 SPAWN = new Vec3(0, 0, 8);
    /** Where the shopkeeper stands, behind the counter. */
    static final Vec3 SHOP = new Vec3(0, 0, -13);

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

    static List<CourtPlan.Placement> blocks() {
        List<CourtPlan.Placement> list = new ArrayList<>();
        for (int x = -RADIUS - 2; x <= RADIUS + 2; x++) {
            for (int z = -RADIUS - 2; z <= RADIUS + 2; z++) {
                double d = Math.hypot(x, z);
                if (d <= RADIUS + 0.5) {
                    list.add(new CourtPlan.Placement(x, -1, z, floor(x, z, d)));
                    list.add(new CourtPlan.Placement(x, -2, z, d > RADIUS - 3 ? "ORANGE_TERRACOTTA" : "SANDSTONE"));
                } else if (d <= RADIUS + 1.5) {
                    for (int y = 0; y < 4; y++) {
                        list.add(new CourtPlan.Placement(x, y, z, "BARRIER"));
                    }
                }
            }
        }
        // The shop stall: a counter, four posts and a striped roof.
        for (int x = -2; x <= 2; x++) {
            list.add(new CourtPlan.Placement(x, 0, -12, "SPRUCE_PLANKS"));
            for (int z = -14; z <= -12; z++) {
                list.add(new CourtPlan.Placement(x, 3, z, x % 2 == 0 ? "ORANGE_WOOL" : "WHITE_WOOL"));
            }
        }
        for (int x = -2; x <= 2; x += 4) {
            for (int y = 0; y < 3; y++) {
                list.add(new CourtPlan.Placement(x, y, -14, "SPRUCE_FENCE"));
                if (y > 0) {
                    list.add(new CourtPlan.Placement(x, y, -12, "SPRUCE_FENCE"));
                }
            }
        }
        return list;
    }

    private static String floor(int x, int z, double d) {
        for (Pad pad : PADS) {
            int dx = Math.abs(x - pad.x());
            int dz = Math.abs(z - pad.z());
            if (dx <= PAD_HALF && dz <= PAD_HALF) {
                return dx == PAD_HALF || dz == PAD_HALF ? "GOLD_BLOCK" : pad.block();
            }
        }
        if (d > RADIUS - 1) {
            return "ORANGE_CONCRETE";
        }
        // A volleyball drawn on the floor around the spawn.
        double toSpawn = Math.hypot(x - SPAWN.x(), z - SPAWN.z());
        if (toSpawn <= 3.5) {
            return toSpawn > 2.6 ? "BLUE_CONCRETE" : (x + z) % 3 == 0 ? "YELLOW_CONCRETE" : "WHITE_CONCRETE";
        }
        return "SMOOTH_SANDSTONE";
    }
}
