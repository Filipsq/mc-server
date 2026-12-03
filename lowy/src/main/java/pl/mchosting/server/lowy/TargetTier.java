package pl.mchosting.server.lowy;

import java.util.Optional;

/** Training targets, bought one after another. Every hit on the target adds {@code rangePerHit}. */
enum TargetTier {
    SLOMA("Słomiana tarcza", 0, 2),
    DREWNO("Drewniana tarcza", 500, 6),
    KAMIEN("Kamienna tarcza", 5_000, 15),
    ZELAZO("Żelazna tarcza", 40_000, 40),
    ZLOTO("Złota tarcza", 300_000, 100),
    DIAMENT("Diamentowa tarcza", 3_000_000, 250),
    SZMARAGD("Szmaragdowa tarcza", 30_000_000, 600),
    NETHERYT("Netherytowa tarcza", 400_000_000, 1_500);

    private final String displayName;
    private final long price;
    private final long rangePerHit;

    TargetTier(String displayName, long price, long rangePerHit) {
        this.displayName = displayName;
        this.price = price;
        this.rangePerHit = rangePerHit;
    }

    String displayName() {
        return displayName;
    }

    long price() {
        return price;
    }

    long rangePerHit() {
        return rangePerHit;
    }

    Optional<TargetTier> next() {
        TargetTier[] all = values();
        return ordinal() + 1 < all.length ? Optional.of(all[ordinal() + 1]) : Optional.empty();
    }
}
