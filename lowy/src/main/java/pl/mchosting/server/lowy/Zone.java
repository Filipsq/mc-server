package pl.mchosting.server.lowy;

import java.util.Optional;

/**
 * Hunting grounds along the tunnel, from the stand outwards: overworld biomes, then the Nether,
 * then the End. Each needs more range (from hits on the training target), and pays more: a zone's
 * animals earn about four times as much as the zone before.
 */
enum Zone {
    LAKA("Łąka", "#7cdb4c", 0),
    LAS("Las", "#3fa34d", 300),
    SAWANNA("Sawanna", "#d9a23b", 800),
    PUSTYNIA("Pustynia", "#f1d77a", 2_000),
    DZUNGLA("Dżungla", "#38c24a", 5_000),
    BAGNO("Bagno", "#6f9a74", 13_000),
    GRZYBY("Wyspa grzybowa", "#c46ad1", 35_000),
    TAJGA("Tajga", "#5f9a6a", 90_000),
    SZCZYTY("Szczyty", "#b8c4cc", 240_000),
    TUNDRA("Tundra", "#bfe9ff", 620_000),
    JASKINIE("Jaskinie", "#a08a78", 1_600_000),
    GLEBINY("Głębiny", "#2fa3b5", 4_200_000),
    KARMAZYNOWY("Karmazynowy las", "#e04848", 11_000_000),
    WYPACZONY("Wypaczony las", "#2bd6bf", 28_000_000),
    DOLINA_DUSZ("Dolina dusz", "#7fe3f0", 75_000_000),
    END("Kraina Endu", "#e8e08a", 190_000_000);

    /** First zone of the second third of the tunnel (zone 6), where rebirths open. */
    static final int SECOND_STAGE = 5;
    /** First zone of the last third (zone 11). */
    static final int THIRD_STAGE = 10;

    private final String displayName;
    private final String color;
    private final long requiredRange;

    Zone(String displayName, String color, long requiredRange) {
        this.displayName = displayName;
        this.color = color;
        this.requiredRange = requiredRange;
    }

    String displayName() {
        return displayName;
    }

    /** Colour of the zone's name, as {@code #rrggbb}. */
    String color() {
        return color;
    }

    /**
     * Range needed to open the zone. Zones 6 to 10 need 3 times and 11 to 16 need 9 times their
     * base number: there the game slows down, so a rebirth pays off (it is never a must).
     */
    long requiredRange() {
        return requiredRange * stageFactor();
    }

    /** 0 for zones 1 to 5, 1 for 6 to 10, 2 for 11 to 16: the thirds of the tunnel. */
    int stage() {
        return ordinal() >= THIRD_STAGE ? 2 : ordinal() >= SECOND_STAGE ? 1 : 0;
    }

    private long stageFactor() {
        return switch (stage()) {
            case 0 -> 1;
            case 1 -> 3;
            default -> 9;
        };
    }

    /** Coins per second of the zone's most common animal: 4 to the power of the zone's number. */
    long baseIncome() {
        long income = 1;
        for (int i = 0; i < ordinal(); i++) {
            income *= 4;
        }
        return income;
    }

    boolean isUnlocked(long range) {
        return range >= requiredRange();
    }

    boolean isNether() {
        return compareTo(KARMAZYNOWY) >= 0 && compareTo(DOLINA_DUSZ) <= 0;
    }

    Optional<Zone> next() {
        Zone[] all = values();
        return ordinal() + 1 < all.length ? Optional.of(all[ordinal() + 1]) : Optional.empty();
    }

    /** The farthest zone a player with this range can hunt in. */
    static Zone farthestUnlocked(long range) {
        Zone best = LAKA;
        for (Zone zone : values()) {
            if (zone.isUnlocked(range)) {
                best = zone;
            }
        }
        return best;
    }
}
