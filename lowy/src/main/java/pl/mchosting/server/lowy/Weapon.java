package pl.mchosting.server.lowy;

import java.math.BigInteger;
import java.util.Optional;

/**
 * Weapons from the shop, bought one after another. Better ones give more luck when rolling a
 * catch and shoot faster arrows. Arrows in the game fly straight (no gravity), so speed means an
 * easier hit on far, moving animals. Each costs ten times the one before.
 */
enum Weapon {
    LUK_MYSLIWEGO("Łuk myśliwego", false, 1.0, 1.0, "#c8a165", "#8a6a3d"),
    LUK_CISOWY("Łuk cisowy", false, 1.4, 1.1, "#d9b77a", "#6f8f3d"),
    KUSZA_TRAPERSKA("Kusza traperska", true, 2.0, 1.2, "#b0b0b0", "#7a5230"),
    LUK_ELFI("Łuk elfi", false, 3.0, 1.3, "#9dff8a", "#2fbf71"),
    KUSZA_STRAZNIKA("Kusza strażnika", true, 4.5, 1.4, "#e0e0ff", "#6a7bff"),
    LUK_PLOMIENI("Łuk płomieni", false, 7.0, 1.5, "#ffd23f", "#ff4b1f"),
    KUSZA_BURZY("Kusza burzy", true, 11.0, 1.6, "#9ee7ff", "#3b6bff"),
    LUK_MROZU("Łuk mrozu", false, 17.0, 1.7, "#ffffff", "#7fd8ff"),
    LUK_DUSZ("Łuk dusz", false, 27.0, 1.8, "#7ff6ff", "#1f7f9a"),
    KUSZA_ENDU("Kusza Endu", true, 42.0, 1.9, "#e8b3ff", "#6b2fbf"),
    LUK_SMOKA("Łuk smoka", false, 65.0, 2.0, "#ff6bf0", "#4a0f6b"),
    LUK_GWIAZD("Łuk gwiazd", false, 100.0, 2.2, "#fff7a8", "#ff7af5"),
    PISTOLET("Pistolet łowcy", Kind.GUN, 150.0, 2.6, "#d0d0d0", "#5a5a5a"),
    REWOLWER("Rewolwer szeryfa", Kind.GUN, 230.0, 2.9, "#ffd88a", "#b5651d"),
    KARABIN("Karabin tropiciela", Kind.GUN, 350.0, 3.3, "#9effc2", "#1f8f5a"),
    SNAJPERKA("Snajperka kosmiczna", Kind.GUN, 520.0, 3.8, "#8ad8ff", "#b45cff"),
    STRZELBA_BURZY("Strzelba burzy", Kind.GUN, 800.0, 4.2, "#c9f0ff", "#2a5bd7"),
    LUK_FENIKSA("Łuk feniksa", false, 1_250.0, 4.5, "#ffe08a", "#ff3d00"),
    KUSZA_OTCHLANI("Kusza otchłani", true, 1_900.0, 4.8, "#b388ff", "#3a0070"),
    DZIALO_GWIEZDNE("Działo gwiezdne", Kind.GUN, 3_000.0, 5.4, "#fff7a8", "#7a5cff"),
    TROJZAB_GLEBIN("Trójząb głębin", Kind.THROWN, 4_600.0, 5.8, "#7fffd4", "#0a6d9c"),
    TROJZAB_SZTORMU("Trójząb sztormu", Kind.THROWN, 7_000.0, 6.4, "#e0f7ff", "#4a2fd0");

    /** How the weapon shoots. */
    enum Kind {
        /** Hold and let go: an arrow. */
        BOW,
        /** Charge, then shoot: an arrow. */
        CROSSBOW,
        /** A click shoots a bullet at once, no arrows needed; has a built-in scope. */
        GUN,
        /** Hold and let go: the weapon itself flies, and a new one is back in the hand at once. */
        THROWN
    }

    private static final long FIRST_PRICE = 1_000;
    /** Up to this weapon each costs ten times the one before; after it twice as much. */
    private static final int TENFOLD_UP_TO = 15;

    private final String displayName;
    private final Kind kind;
    private final double luck;
    private final double speed;
    private final String colorFrom;
    private final String colorTo;

    Weapon(String displayName, boolean crossbow, double luck, double speed, String colorFrom, String colorTo) {
        this(displayName, crossbow ? Kind.CROSSBOW : Kind.BOW, luck, speed, colorFrom, colorTo);
    }

    Weapon(String displayName, Kind kind, double luck, double speed, String colorFrom, String colorTo) {
        this.displayName = displayName;
        this.kind = kind;
        this.luck = luck;
        this.speed = speed;
        this.colorFrom = colorFrom;
        this.colorTo = colorTo;
    }

    String displayName() {
        return displayName;
    }

    /** The name with its colour gradient, as MiniMessage. */
    String fancyName() {
        return "<gradient:" + colorFrom + ":" + colorTo + ">" + displayName + "</gradient>";
    }

    Kind kind() {
        return kind;
    }

    boolean crossbow() {
        return kind == Kind.CROSSBOW;
    }

    boolean gun() {
        return kind == Kind.GUN;
    }

    boolean thrown() {
        return kind == Kind.THROWN;
    }

    /** "łuk", "kusza", "broń palna" for the shop. */
    String noun() {
        return switch (kind) {
            case BOW -> "łuk";
            case CROSSBOW -> "kusza";
            case GUN -> "broń palna";
            case THROWN -> "broń rzucana";
        };
    }

    /** The first weapon is free; then 1 000, 10 000, 100 000... and the last ones twice as much each. */
    BigInteger price() {
        if (ordinal() == 0) {
            return BigInteger.ZERO;
        }
        BigInteger price = BigInteger.valueOf(FIRST_PRICE);
        for (int i = 1; i < ordinal(); i++) {
            price = price.multiply(i < TENFOLD_UP_TO ? BigInteger.TEN : BigInteger.TWO);
        }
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
