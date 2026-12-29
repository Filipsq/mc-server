package pl.mchosting.server.lowisko;

import java.util.Optional;

/**
 * The soft edge of the waters a boat may sail: around islands whose sea it is not built for, and around the whole map.
 *
 * @param outX the way back, one block long
 * @param depth 0 where it begins to be felt, 1 where no boat gets any farther
 * @param water why, or nothing at the end of the map
 */
record Edge(double outX, double outZ, double depth, Optional<Water> water) {

    /** So far from the middle of its island a sea begins that not every boat is built for. */
    static final int RIM = 125;

    /** Blocks from where the current is felt to where it is as strong as any boat. */
    private static final double SOFT = 16;

    /** So far from the edge of the map the current is as strong as any boat. */
    private static final double SHORE = 14;

    /** So deep into the end of the map even the slowest boat gets, and there the current turns it round. */
    static final double TURNS = 0.33;

    static Optional<Edge> at(double x, double z, Boat boat) {
        if (Lagoon.here(x)) {
            return Optional.empty(); // the quays are the edge there
        }
        Island near = Sea.zone(x, z);
        double away = near.away(x, z);
        if (!boat.sails(near.water) && away < RIM + SOFT) {
            double far = Math.max(1, away);
            return Optional.of(new Edge(
                    (x - near.x) / far, (z - near.z) / far, (RIM + SOFT - away) / SOFT, Optional.of(near.water)));
        }
        double west = x - Sea.WEST;
        double east = Sea.EAST - x;
        double north = z - Sea.NORTH;
        double south = Sea.SOUTH - z;
        double least = Math.min(Math.min(west, east), Math.min(north, south));
        if (least >= SHORE + SOFT) {
            return Optional.empty();
        }
        double depth = (SHORE + SOFT - least) / SOFT;
        if (least == west || least == east) {
            return Optional.of(new Edge(least == west ? 1 : -1, 0, depth, Optional.empty()));
        }
        return Optional.of(new Edge(0, least == north ? 1 : -1, depth, Optional.empty()));
    }

    /** Whether the map ends here; else there are only waters that this boat is not built for. */
    boolean ends() {
        return water.isEmpty();
    }

    /** Where one looks on the way back, counted as the game does: 0 is south and 90 west. */
    float back() {
        return (float) Math.toDegrees(Math.atan2(-outX, outZ));
    }

    /** What a captain reads at the end of the map: also where the islands are. */
    String words() {
        String side = outX != 0 ? outX < 0 ? "na zachodzie" : "na wschodzie" : outZ < 0 ? "na północy" : "na południu";
        return "Prąd zawraca łódkę. Wyspy są " + side + ".";
    }

    /** The cheapest boat for a water, to tell a player what helps. */
    static Boat helps(Water water) {
        for (Boat boat : Boat.values()) {
            if (boat.sails(water)) {
                return boat;
            }
        }
        throw new IllegalArgumentException("no boat for " + water);
    }
}
