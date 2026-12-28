package pl.mchosting.server.lowisko;

/**
 * The light and the weather over every part of the sea: evening in the port, noon in the bay, night in the fjord. Each
 * player has their own time of the day, which follows them from water to water.
 */
enum Climate {
    WIECZOR(12200, false),
    POLUDNIE(5400, false),
    ZORZA(13900, false),
    POZOGA(12900, false),
    SZTORM(18000, true),
    /** Over the Abyss: a night without rain, so that the water is all there is to look at. */
    OTCHLAN(17000, false),
    /** While stars fall, wherever that is: the darkest hour, and never a cloud. */
    GWIAZDY(18000, false);

    /** Ticks of the day that go by in one tick on the way from one water to the next. */
    static final int SPEED = 8;

    /** From this time of the day on the sea is so dark that nobody sees a shadow in it; in the grotto of the volcano it always is. */
    private static final int DARK = 12_500;

    /** How far around the city the storm reaches. */
    private static final int STORM = 215;

    /** How far around falling stars it is night. */
    private static final int NIGHT = 85;

    private static final int DAY = 24000;

    /** The time of the day, in ticks. */
    final int time;

    final boolean rain;

    Climate(int time, boolean rain) {
        this.time = time;
        this.rain = rain;
    }

    /** Whether it is so dark that what swims there has to shine a little to be seen. */
    boolean night() {
        return time > DARK;
    }

    static Climate of(double x, double z) {
        if (Lagoon.here(x)) {
            return POLUDNIE;
        }
        if (Math.hypot(x - Sea.ABYSS_X, z - Sea.ABYSS_Z) < Sea.ABYSS + 30) {
            return OTCHLAN;
        }
        Island zone = Sea.zone(x, z);
        return switch (zone) {
            case PORT -> WIECZOR;
            case ZATOKA -> POLUDNIE;
            case FIORD -> ZORZA;
            case WULKAN -> POZOGA;
            case MIASTO -> zone.away(x, z) < STORM ? SZTORM : ZORZA;
        };
    }

    /** The light at a place while an event is on or announced. */
    static Climate of(double x, double z, Almanac.Entry entry, long second) {
        boolean night = entry.occasion() == Occasion.GWIAZDY && entry.told(second) && entry.away(x, z) < NIGHT;
        return night ? GWIAZDY : of(x, z);
    }

    /** One tick on the way from one time of the day to another, the shorter way round. */
    static int step(int now, int target) {
        int way = Math.floorMod(target - now + DAY / 2, DAY) - DAY / 2;
        return Math.floorMod(now + Math.clamp(way, -SPEED, SPEED), DAY);
    }
}
