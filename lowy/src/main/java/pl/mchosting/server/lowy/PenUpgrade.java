package pl.mchosting.server.lowy;

import java.util.List;
import java.util.Optional;

/** Bigger pens: how many animals earn at once. Every pen starts with {@link #BASE_SLOTS}. */
record PenUpgrade(int slots, long price) {

    static final int BASE_SLOTS = 8;

    static final List<PenUpgrade> ALL = List.of(
            new PenUpgrade(10, 10_000),
            new PenUpgrade(12, 5_000_000),
            new PenUpgrade(14, 5_000_000_000L),
            new PenUpgrade(16, 5_000_000_000_000L),
            new PenUpgrade(20, 5_000_000_000_000_000L),
            new PenUpgrade(24, 2_000_000_000_000_000_000L));

    static int maxSlots() {
        return ALL.getLast().slots();
    }

    /** The upgrade after a pen of {@code slots}, empty if it is already the biggest. */
    static Optional<PenUpgrade> after(int slots) {
        return ALL.stream().filter(upgrade -> upgrade.slots() > slots).findFirst();
    }
}
