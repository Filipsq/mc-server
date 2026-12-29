package pl.mchosting.server.lowisko;

import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;

/**
 * Taking fish from others with the rod. Far out on the sea a float that hits somebody in another boat hooks on, and with a pull one
 * of their fish falls into the water. Whoever gets it out first has it, and that may be its owner. Over whoever has pulled a black
 * flag flies for a while. Only the rules are here: {@link Outlaws} knows who has such a flag, {@link Booty} is the fish in the
 * water, and {@link Thieves} brings all of it into the game. Times are in seconds.
 */
final class Theft {

    /** How long the black flag flies. */
    static final int FLAG = 10 * 60;

    /** After a loss nobody else can take anything for so long, from somebody with a black flag only for the second time. */
    static final int PEACE = 15 * 60;

    static final int TRUCE = 2 * 60;

    /** Nobody can take something from the same player again for so long. */
    static final int AGAIN = 60 * 60;

    /** What a stolen fish is worth, in percent of its price. */
    static final int HALF = 50;

    /** Only who has been to this island can take fish and lose them. Everybody before it learns to fish in peace. */
    static final Island FROM = Island.FIORD;

    /** So near to an event and to the waters of Lewiatan nobody has to fear for their fish, in blocks: there people meet. */
    private static final double FEAST = 50;

    /** How wide around its middle somebody is for a float, and how tall, in blocks. A little more than they are. */
    private static final double WIDE = 1.1;

    private static final double LOW = -0.4;
    private static final double HIGH = 2.4;

    /** So far apart the way of a float is looked at, in blocks. */
    private static final double STEP = 0.4;

    /** Why nothing can be taken from somebody, as far as it is about the two players and not about the place. */
    enum Shield {
        /** Whoever wants something has not been to {@link #FROM} yet. */
        EARLY,
        /** They have got enough from others today, see {@link Allowance}. */
        ENOUGH,
        /** The other one has not been there yet. */
        NEW,
        /** The other one has lost something a short time ago. */
        PEACE,
        /** The same two had this already. */
        AGAIN,
        /** The other one has no fish but those that stay aboard. */
        EMPTY
    }

    /** Somewhere in the air, in blocks. */
    record Point(double x, double y, double z) {}

    private Theft() {}

    /**
     * Whether a float hooks on to people at a place.
     *
     * @param second now, for Lewiatan
     * @param event the one that everybody is called to right now
     */
    static boolean wild(double x, double z, long second, Optional<Almanac.Entry> event) {
        return Sea.reach(x, z) == Reach.GLEBIA
                && event.filter(entry -> entry.away(x, z) <= FEAST).isEmpty()
                && !(Tide.calls(second) && Math.hypot(x - Sea.ABYSS_X, z - Sea.ABYSS_Z) <= Sea.ABYSS + FEAST);
    }

    /** Whether a float that flies from one place to another hits somebody on its way; {@code feet} is where they are. */
    static boolean hits(Point from, Point to, Point feet) {
        double far = Math.sqrt(Math.pow(to.x - from.x, 2) + Math.pow(to.y - from.y, 2) + Math.pow(to.z - from.z, 2));
        int steps = Math.max(1, (int) Math.ceil(far / STEP));
        for (int i = 0; i <= steps; i++) {
            double way = i / (double) steps;
            double up = from.y + (to.y - from.y) * way - feet.y;
            if (up >= LOW
                    && up <= HIGH
                    && Math.hypot(from.x + (to.x - from.x) * way - feet.x, from.z + (to.z - from.z) * way - feet.z)
                            <= WIDE) {
                return true;
            }
        }
        return false;
    }

    /** What can fall out of somebody: neither what they keep nor what waits for an animal or for the cook. */
    static List<Catch> loose(Journal owner) {
        return owner.net.stream()
                .filter(fish -> !fish.stays() && fish.seen().isPresent())
                .toList();
    }

    /** What falls out of somebody. Everything that can has the same chance. It is gone from their fish then. */
    static Optional<Catch> falls(Journal owner, RandomGenerator random) {
        List<Catch> loose = loose(owner);
        if (loose.isEmpty()) {
            return Optional.empty();
        }
        Catch fish = loose.get(random.nextInt(loose.size()));
        owner.net.remove(fish);
        return Optional.of(fish);
    }

    /** The same fish for whoever was faster than its owner. What was stolen once does not get any cheaper. */
    static Catch stolen(Catch fish) {
        return fish.given().paid(Math.max(HALF, fish.pays() * HALF / Catch.PLAIN));
    }
}
