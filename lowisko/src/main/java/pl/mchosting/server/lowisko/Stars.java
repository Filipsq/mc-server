package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;

/**
 * The stars that fall during {@link Occasion#GWIAZDY}. Each leaves a circle of light on the water for a while. Where and
 * when follows from the clock, so that what players see and what bites there agree.
 */
final class Stars {

    /** Seconds from one star to the next. */
    static final int EVERY = 6;

    /** Seconds for which the water shines. */
    static final int SHINES = 24;

    /** From the middle of the light to its rim, in blocks. */
    static final double WIDE = 3.5;

    /** Seconds a star needs from the sky to the water. */
    static final double FLIGHT = 1.2;

    /**
     * A star.
     *
     * @param lands when it reaches the water, in seconds since the event began
     */
    record Star(long number, double x, double z, double lands) {

        /** How much of its light is left at a time: 0 before it lands and after it is gone. */
        double light(double second) {
            double age = second - lands;
            return age < 0 || age >= SHINES ? 0 : Math.min(1, (SHINES - age) / 6);
        }
    }

    private Stars() {}

    /** A star of an event, counted from 0. */
    static Star star(Almanac.Entry entry, long number) {
        double angle =
                (number * 0.618034 + Harbour.chance((int) entry.number(), (int) number, 611) * 0.2) * 2 * Math.PI;
        double away = 5 + Harbour.chance((int) number, (int) entry.number(), 612) * (Almanac.REACH - 10);
        return new Star(
                number,
                entry.spot().x() + Math.sin(angle) * away,
                entry.spot().z() + Math.cos(angle) * away,
                number * EVERY + FLIGHT);
    }

    /** The stars that shine on the water, and those on their way down. */
    static List<Star> seen(Almanac.Entry entry, double second) {
        List<Star> seen = new ArrayList<>();
        long last = (long) Math.floor(second / EVERY);
        for (long number = Math.max(0, last - SHINES / EVERY - 1); number <= last; number++) {
            Star star = star(entry, number);
            if (second < star.lands() + SHINES && number * EVERY < Almanac.STAYS) {
                seen.add(star);
            }
        }
        return seen;
    }

    /** Whether a float at this place lies in the light of a star. */
    static boolean lit(Almanac.Entry entry, double second, double x, double z) {
        return seen(entry, second).stream()
                .anyMatch(star -> star.light(second) > 0 && Math.hypot(x - star.x(), z - star.z()) <= WIDE);
    }
}
