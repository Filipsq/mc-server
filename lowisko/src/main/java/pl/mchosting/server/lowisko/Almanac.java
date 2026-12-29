package pl.mchosting.server.lowisko;

import java.util.List;

/**
 * When and where an {@link Occasion} takes place: every half hour, in the middle between two visits of Lewiatan
 * ({@link Tide}), each time beside another island. Everything follows from the clock alone: all players see the same, and
 * an event goes on when the server was started anew.
 */
final class Almanac {

    static final int EVERY = 30 * 60;

    /** Events begin at a quarter past and a quarter to every hour. */
    static final int OFFSET = 15 * 60;

    /** Everybody is told where to sail so many seconds before it begins. */
    static final int CALL = 2 * 60;

    static final int STAYS = 8 * 60;

    /** How far from its middle an event works, in blocks. All of that is open water. */
    static final int REACH = 26;

    /** Seconds that have to be left for fishing when somebody arrives, or it was not worth the way. */
    static final int WORTH = 60;

    /** No boat sails as the crow flies: how much longer than that the way is. */
    private static final double ROUND = 1.15;

    /** A place on the open sea, away from everything that is built, which every boat can reach. */
    record Spot(Island near, int x, int z) {

        /** "110 kratek na południe od Portu Latarnia". */
        String where() {
            int dx = x - near.x;
            int dz = z - near.z;
            return Math.round(Math.hypot(dx, dz) / 10) * 10 + " kratek " + Tide.way(dx, dz) + " od " + near.of;
        }
    }

    /** Neighbours in this list are never at the same island. */
    static final List<Spot> SPOTS = List.of(
            new Spot(Island.PORT, 0, 110),
            new Spot(Island.WULKAN, -640, 298),
            new Spot(Island.ZATOKA, -270, 260),
            new Spot(Island.MIASTO, -700, -52),
            new Spot(Island.FIORD, -330, -92),
            new Spot(Island.PORT, -110, 0),
            new Spot(Island.WULKAN, -467, 112),
            new Spot(Island.ZATOKA, -151, 163),
            new Spot(Island.MIASTO, -521, -201),
            new Spot(Island.FIORD, -151, -279));

    /**
     * One event.
     *
     * @param number grows by one with every event there has ever been
     */
    record Entry(long number, Occasion occasion, Spot spot) {

        /** In seconds since 1970, like all times here. */
        long begins() {
            return number * EVERY + OFFSET;
        }

        long ends() {
            return begins() + STAYS;
        }

        boolean on(long second) {
            return second >= begins() && second < ends();
        }

        /** Players have been told of it and it is not over. */
        boolean told(long second) {
            return second >= begins() - CALL && second < ends();
        }

        double away(double x, double z) {
            return Math.hypot(x - spot.x, z - spot.z);
        }

        /** Whether a float at this place takes part. */
        boolean reaches(double x, double z) {
            return away(x, z) <= REACH;
        }

        /** Whether somebody at a place comes before the end of it. */
        boolean inTime(double x, double z, double speed, long second) {
            double way = Math.max(0, away(x, z) - REACH) * ROUND;
            return second + way / speed <= ends() - WORTH;
        }
    }

    private Almanac() {}

    static Entry entry(long number) {
        // The second part shifts the kinds by one with every round, so that in time each happens everywhere.
        long kind = number + Math.floorDiv(number, SPOTS.size());
        return new Entry(
                number,
                Occasion.values()[Math.floorMod(kind, Occasion.values().length)],
                SPOTS.get(Math.floorMod(number, SPOTS.size())));
    }

    /** The event that is on now, or else the one that comes next. */
    static Entry next(long second) {
        return entry(Math.floorDiv(second - OFFSET - STAYS, EVERY) + 1);
    }
}
