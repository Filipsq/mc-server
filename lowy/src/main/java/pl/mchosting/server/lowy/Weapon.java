package pl.mchosting.server.lowy;

import java.util.Optional;

/**
 * Weapons from the shop, bought one after another. Better ones give more luck when rolling a
 * catch and shoot faster arrows ({@code speed}), so far zones are easier to hit.
 */
enum Weapon {
    LUK_MYSLIWEGO("Łuk myśliwego", false, 0, 1.0, 1.0),
    LUK_CISOWY("Łuk cisowy", false, 2_000, 1.5, 1.1),
    KUSZA_TRAPERSKA("Kusza traperska", true, 25_000, 2.5, 1.25),
    LUK_ELFI("Łuk elfi", false, 400_000, 4.0, 1.35),
    KUSZA_Z_LUNETA("Kusza z lunetą", true, 6_000_000, 7.0, 1.5),
    LUK_BURZY("Łuk burzy", false, 100_000_000, 12.0, 1.65),
    KUSZA_ENDU("Kusza Endu", true, 2_000_000_000L, 20.0, 1.8),
    LUK_SMOKA("Łuk smoka", false, 50_000_000_000L, 35.0, 2.0);

    private final String displayName;
    private final boolean crossbow;
    private final long price;
    private final double luck;
    private final double speed;

    Weapon(String displayName, boolean crossbow, long price, double luck, double speed) {
        this.displayName = displayName;
        this.crossbow = crossbow;
        this.price = price;
        this.luck = luck;
        this.speed = speed;
    }

    String displayName() {
        return displayName;
    }

    boolean crossbow() {
        return crossbow;
    }

    long price() {
        return price;
    }

    double luck() {
        return luck;
    }

    /** Arrow speed against a plain bow or crossbow. */
    double speed() {
        return speed;
    }

    Optional<Weapon> next() {
        Weapon[] all = values();
        return ordinal() + 1 < all.length ? Optional.of(all[ordinal() + 1]) : Optional.empty();
    }
}
