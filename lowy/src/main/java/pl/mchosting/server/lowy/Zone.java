package pl.mchosting.server.lowy;

import java.util.Optional;

/**
 * Hunting grounds, from the stand outwards. Each needs more range: hits on training targets raise
 * it, and arrows of a player fly only over the zones they unlocked.
 */
enum Zone {
    LAKA("Łąka", "green", 0),
    LAS("Las", "dark_green", 400),
    SAWANNA("Sawanna", "gold", 3_000),
    PUSTYNIA("Pustynia", "yellow", 20_000),
    TUNDRA("Tundra", "aqua", 120_000),
    BAGNO("Bagno", "dark_aqua", 600_000);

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

    /** MiniMessage colour name, like {@code green}. */
    String color() {
        return color;
    }

    long requiredRange() {
        return requiredRange;
    }

    boolean isUnlocked(long range) {
        return range >= requiredRange;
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
