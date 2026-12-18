package pl.mchosting.server.lowy;

import java.util.Optional;
import java.util.random.RandomGenerator;

/**
 * The nursery, a machine in the wall of the tunnel: animals left there for a few hours do not earn
 * in the pen, but can come back one size bigger. The time runs on the clock, also while the player
 * is offline.
 */
final class Nursery {

    /** Places every hunter has; more come from the rebirth shop ({@link RebirthPerk#ZLOBEK}). */
    static final int BASE_PLACES = 1;

    private static final long HOUR_MILLIS = 3_600_000L;

    /** How long an animal can stay and the chance in percent that it grows. */
    enum Stay {
        GODZINA(1, 20),
        CZTERY(4, 60),
        OSIEM(8, 100);

        private final int hours;
        private final int growPercent;

        Stay(int hours, int growPercent) {
            this.hours = hours;
            this.growPercent = growPercent;
        }

        int hours() {
            return hours;
        }

        int growPercent() {
            return growPercent;
        }

        long millis() {
            return hours * HOUR_MILLIS;
        }
    }

    /** An animal in the nursery and when (clock time in milliseconds) it can be picked up grown. */
    record Guest(Specimen specimen, Stay stay, long readyAtMillis) {

        boolean ready(long nowMillis) {
            return nowMillis >= readyAtMillis;
        }

        long secondsLeft(long nowMillis) {
            return Math.max(0, (readyAtMillis - nowMillis + 999) / 1000);
        }
    }

    private Nursery() {}

    /** The biggest animals have nothing to grow into. */
    static boolean accepts(Specimen specimen) {
        return grown(specimen).isPresent();
    }

    /** The same animal one size bigger, empty for the biggest size. */
    static Optional<Specimen> grown(Specimen specimen) {
        Size[] sizes = Size.values();
        int next = specimen.size().ordinal() + 1;
        return next < sizes.length
                ? Optional.of(new Specimen(specimen.species(), sizes[next], specimen.finish()))
                : Optional.empty();
    }

    /**
     * The animal as it leaves: picked up early it is the same; after the whole stay it has the
     * stay's chance to be one size bigger.
     */
    static Specimen pickUp(Guest guest, long nowMillis, RandomGenerator random) {
        if (!guest.ready(nowMillis) || random.nextInt(100) >= guest.stay().growPercent()) {
            return guest.specimen();
        }
        return grown(guest.specimen()).orElse(guest.specimen());
    }
}
