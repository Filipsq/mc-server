package pl.mchosting.server.lowisko;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Birds that circle over a place where fish bite sooner and better. There are always {@link #EACH} flocks out on the sea around every
 * island. Where they are follows from the clock alone, as in the {@link Almanac}: all players see the same.
 *
 * @param number grows by one with every place a flock has ever had
 */
record Flock(Island island, int index, long number, int x, int z) {

    static final int EACH = 2;

    /** Seconds a flock stays before it flies on. */
    static final int STAYS = 10 * 60;

    /** Seconds it needs to come and to go, a part of the time it stays. */
    static final int FLIES = 8;

    /** So far around the middle fish bite better, in blocks. All of that is open water. */
    static final int REACH = 14;

    /** How far from the middle of the island a flock looks for a place. */
    private static final int NEAREST = Sea.WATERS + REACH + 4;

    private static final int FARTHEST = 245;

    /** Blocks between a flock and everything else: another flock, a pier, a place to find or an event. */
    private static final int ROOM = 50;

    private static final int DEEP = 5;

    /** All flocks at a moment, in seconds since 1970. */
    static List<Flock> at(long second) {
        return Arrays.stream(Island.values())
                .flatMap(island -> IntStream.range(0, EACH).mapToObj(index -> at(island, index, second)))
                .toList();
    }

    static Flock at(Island island, int index, long second) {
        long number = Math.floorDiv(second + shift(island, index), STAYS);
        Place place = place(island, index, number);
        return new Flock(island, index, number, place.x, place.z);
    }

    /** They do not all fly on in the same moment. */
    private static int shift(Island island, int index) {
        return STAYS * (island.ordinal() * EACH + index) / (Island.values().length * EACH);
    }

    long begins() {
        return number * STAYS - shift(island, index);
    }

    long ends() {
        return begins() + STAYS;
    }

    double away(double toX, double toZ) {
        return Math.hypot(toX - x, toZ - z);
    }

    boolean over(double toX, double toZ) {
        return away(toX, toZ) <= REACH;
    }

    /** The nearest flock to a place. */
    static Optional<Flock> nearest(double x, double z, long second) {
        return at(second).stream().min(Comparator.comparingDouble(flock -> flock.away(x, z)));
    }

    private record Place(int x, int z) {}

    private static Place place(Island island, int index, long number) {
        int salt = 31 * island.ordinal() + index;
        // Each flock of an island keeps to its own half of the sea around it, and that half turns with the time.
        double half = 2 * Math.PI * (index / (double) EACH + Harbour.chance((int) (number >>> 1), 7, island.ordinal()));
        return IntStream.range(0, 400)
                .mapToObj(attempt -> {
                    double wide = 2 * Math.PI / EACH * 0.8 * (1 + attempt / 40);
                    double angle = half + wide * (Harbour.chance((int) number, attempt, salt) - 0.5);
                    double away = NEAREST + (FARTHEST - NEAREST) * Harbour.chance((int) number, attempt, salt + 500);
                    return new Place((int) Math.round(island.x + Math.sin(angle) * away), (int)
                            Math.round(island.z + Math.cos(angle) * away));
                })
                .filter(place -> free(island, place.x, place.z))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("no place for a flock at " + island));
    }

    /** Whether a flock can be at a place: deep, open water that belongs to its island, with nothing else around. */
    static boolean free(Island island, int x, int z) {
        if (Sea.zone(x, z) != island
                || x < Sea.WEST + ROOM
                || x > Sea.EAST - ROOM
                || z < Sea.NORTH + ROOM
                || z > Sea.SOUTH - ROOM) {
            return false;
        }
        if (Archipelago.busy(x, z, ROOM)) {
            return false;
        }
        boolean busy = Stream.of(
                        Almanac.SPOTS.stream().map(spot -> new Place(spot.x(), spot.z())),
                        Sea.docks().stream().map(dock -> new Place((int) dock.boatX(), (int) dock.boatZ())),
                        Sea.sights().stream().map(sight -> new Place((int) sight.x(), (int) sight.z())),
                        Stream.of(
                                new Place(Sea.ABYSS_X, Sea.ABYSS_Z), new Place((int) Gates.PORT_X, (int) Gates.PORT_Z)))
                .flatMap(places -> places)
                .anyMatch(place -> Math.hypot(place.x - x, place.z - z) < ROOM);
        if (busy) {
            return false;
        }
        for (int step = 0; step < 24; step++) {
            double angle = step * Math.PI / 4;
            double away = REACH * (1 + step / 8) / 3.0;
            int atX = (int) Math.round(x + Math.sin(angle) * away);
            int atZ = (int) Math.round(z + Math.cos(angle) * away);
            if (Sea.reach(atX, atZ) == Reach.BRZEG || Sea.floor(atX, atZ) > Sea.LEVEL - DEEP) {
                return false;
            }
        }
        return true;
    }
}
