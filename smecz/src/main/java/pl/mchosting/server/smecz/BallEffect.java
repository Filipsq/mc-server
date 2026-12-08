package pl.mchosting.server.smecz;

import java.util.Optional;

/**
 * Looks for the ball bought with mcoins in the Smecz! lobby: a trail behind a ball the player hit
 * and a show when they win a point (the ball hits the floor). Only looks, never faster or harder
 * shots.
 */
enum BallEffect {
    TRAIL_FLAME(Kind.TRAIL, "ogien", "Ognisty ślad", 60),
    TRAIL_HEARTS(Kind.TRAIL, "serca", "Serduszka", 40),
    TRAIL_SPARKS(Kind.TRAIL, "iskry", "Iskry", 50),
    TRAIL_SNOW(Kind.TRAIL, "snieg", "Śnieżynki", 40),
    TRAIL_NOTES(Kind.TRAIL, "nutki", "Nutki", 40),
    SPIKE_FIREWORK(Kind.SPIKE, "fajerwerki", "Fajerwerki", 70),
    SPIKE_LIGHTNING(Kind.SPIKE, "blyskawica", "Błyskawica", 90),
    SPIKE_CONFETTI(Kind.SPIKE, "konfetti", "Konfetti", 60),
    SPIKE_BLAST(Kind.SPIKE, "wybuch", "Wybuch", 80);

    enum Kind {
        TRAIL("smecz_slad", "Ślad piłki"),
        SPIKE("smecz_smecz", "Efekt punktu");

        private final String slot;
        private final String displayName;

        Kind(String slot, String displayName) {
            this.slot = slot;
            this.displayName = displayName;
        }

        /** Cosmetic slot on the player's account. */
        String slot() {
            return slot;
        }

        String displayName() {
            return displayName;
        }
    }

    private final Kind kind;
    private final String key;
    private final String displayName;
    private final long price;

    BallEffect(Kind kind, String key, String displayName, long price) {
        this.kind = kind;
        this.key = key;
        this.displayName = displayName;
        this.price = price;
    }

    Kind kind() {
        return kind;
    }

    /** Cosmetic id on the account, like {@code smecz.slad.ogien}. */
    String id() {
        return (kind == Kind.TRAIL ? "smecz.slad." : "smecz.smecz.") + key;
    }

    String displayName() {
        return displayName;
    }

    /** Price in mcoins. */
    long price() {
        return price;
    }

    static Optional<BallEffect> byId(String id) {
        for (BallEffect effect : values()) {
            if (effect.id().equals(id)) {
                return Optional.of(effect);
            }
        }
        return Optional.empty();
    }
}
