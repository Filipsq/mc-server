package pl.mchosting.server.lowy;

import java.math.BigInteger;
import java.util.List;
import java.util.Optional;

/**
 * Bigger pens: how many animals earn at once. Every pen starts with {@link #BASE_SLOTS}. Over
 * {@link Plot#GROUND_SPOTS} the pen gets a second floor (Poziom 2) for the rest.
 */
record PenUpgrade(int slots, BigInteger price) {
    PenUpgrade(int slots, long price) {
        this(slots, BigInteger.valueOf(price));
    }

    static final int BASE_SLOTS = 8;

    static final List<PenUpgrade> ALL = List.of(
            new PenUpgrade(10, 100_000),
            new PenUpgrade(12, 50_000_000),
            new PenUpgrade(14, 20_000_000_000L),
            new PenUpgrade(16, 5_000_000_000_000L),
            new PenUpgrade(20, 2_000_000_000_000_000L),
            new PenUpgrade(24, 50_000_000_000_000_000L),
            new PenUpgrade(30, 500_000_000_000_000_000L),
            new PenUpgrade(36, 3_000_000_000_000_000_000L),
            new PenUpgrade(42, 9_000_000_000_000_000_000L));

    static int maxSlots() {
        return ALL.getLast().slots();
    }

    /** The upgrade after a pen of {@code slots}, empty if it is already the biggest. */
    static Optional<PenUpgrade> after(int slots) {
        return ALL.stream().filter(upgrade -> upgrade.slots() > slots).findFirst();
    }

    /** True if a pen of this size has the second floor. */
    static boolean upperFloor(int slots) {
        return slots > Plot.GROUND_SPOTS;
    }

    /** "16 miejsc" or "42 miejsca". */
    static String places(int slots) {
        boolean few = slots % 10 >= 2 && slots % 10 <= 4 && (slots % 100 < 12 || slots % 100 > 14);
        return slots + (few ? " miejsca" : " miejsc");
    }

    /** "12", or "30 (Poziom 2)" for the first size with the second floor. */
    static String describe(int slots) {
        return upperFloor(slots) ? slots + " (Poziom 2)" : Integer.toString(slots);
    }
}
