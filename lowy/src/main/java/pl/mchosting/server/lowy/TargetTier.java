package pl.mchosting.server.lowy;

import java.util.Optional;

/** Training targets, bought one after another. Every hit on the target adds {@code rangePerHit}. */
enum TargetTier {
    SLOMA("Słomiana tarcza", 2),
    DREWNO("Drewniana tarcza", 5),
    KAMIEN("Kamienna tarcza", 13),
    MIEDZ("Miedziana tarcza", 34),
    ZELAZO("Żelazna tarcza", 90),
    ZLOTO("Złota tarcza", 230),
    LAPIS("Lazurowa tarcza", 600),
    SZMARAGD("Szmaragdowa tarcza", 1_500),
    DIAMENT("Diamentowa tarcza", 4_000),
    AMETYST("Ametystowa tarcza", 10_000),
    NETHERYT("Netherytowa tarcza", 27_000),
    OBSYDIAN("Obsydianowa tarcza", 70_000),
    PURPUR("Purpurowa tarcza", 180_000),
    GWIEZDNA("Gwiezdna tarcza", 470_000),
    KRYSZTAL("Kryształowa tarcza", 1_200_000),
    ZORZA("Tarcza zorzy", 3_100_000),
    PUSTKA("Tarcza pustki", 8_000_000),
    KOSMICZNA("Kosmiczna tarcza", 21_000_000);

    private static final double FIRST_PRICE = 400;
    private static final double PRICE_STEP = 6.2;

    private final String displayName;
    private final long rangePerHit;

    TargetTier(String displayName, long rangePerHit) {
        this.displayName = displayName;
        this.rangePerHit = rangePerHit;
    }

    String displayName() {
        return displayName;
    }

    /** Free first target, then 400 and about 6 times more for each next one. */
    long price() {
        return ordinal() == 0 ? 0 : Money.nice(FIRST_PRICE * Math.pow(PRICE_STEP, ordinal() - 1));
    }

    long rangePerHit() {
        return rangePerHit;
    }

    Optional<TargetTier> next() {
        TargetTier[] all = values();
        return ordinal() + 1 < all.length ? Optional.of(all[ordinal() + 1]) : Optional.empty();
    }
}
