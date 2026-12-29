package pl.mchosting.server.smecz;

import java.util.Optional;

/**
 * Looks bought with mcoins in the Smecz! lobby: a trail behind a ball the player hit, a show when
 * they win a point (the ball hits the floor) and gloves with their own particles. Only looks, never
 * faster or harder shots.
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
    SPIKE_BLAST(Kind.SPIKE, "wybuch", "Wybuch", 80),
    GLOVES_FIRE(Kind.GLOVES, "ogniste", "Ogniste rękawice", 120),
    GLOVES_SHADOW(Kind.GLOVES, "cieniste", "Cieniste rękawice", 120),
    GLOVES_ICE(Kind.GLOVES, "lodowe", "Lodowe rękawice", 100),
    GLOVES_STORM(Kind.GLOVES, "burzowe", "Burzowe rękawice", 120),
    GLOVES_FLOWER(Kind.GLOVES, "kwiatowe", "Kwiatowe rękawice", 90),
    GLOVES_SPACE(Kind.GLOVES, "kosmiczne", "Kosmiczne rękawice", 150),
    GLOVES_GOLD(Kind.GLOVES, "zlote", "Złote rękawice", 200);

    enum Kind {
        TRAIL("smecz_slad", "Ślad piłki", "smecz.slad.", "slad_"),
        SPIKE("smecz_smecz", "Efekt punktu", "smecz.smecz.", "punkt_"),
        GLOVES("smecz_rekawice", "Rękawice", "smecz.rekawice.", "rekawice_");

        private final String slot;
        private final String displayName;
        private final String idPrefix;
        private final String iconPrefix;

        Kind(String slot, String displayName, String idPrefix, String iconPrefix) {
            this.slot = slot;
            this.displayName = displayName;
            this.idPrefix = idPrefix;
            this.iconPrefix = iconPrefix;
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
        return kind.idPrefix + key;
    }

    /** The shop picture in the resource pack, like {@code smecz/sklep/slad_ogien}. */
    String icon() {
        return "smecz/sklep/" + kind.iconPrefix + key;
    }

    /**
     * Gloves only: the model in the main hand, seen by the player and by everybody else.
     *
     * @param picture whether its slot shows a picture of the gloves or looks empty
     */
    String mainHandModel(boolean picture) {
        return "smecz/dlon/" + key + (picture ? "" : "_pusty");
    }

    /** Gloves only: the model in the other hand, which the player sees from outside only. */
    String otherHandModel() {
        return "smecz/aura/" + key;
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
