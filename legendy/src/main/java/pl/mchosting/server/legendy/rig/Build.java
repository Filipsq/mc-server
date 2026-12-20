package pl.mchosting.server.legendy.rig;

import java.util.Locale;

/**
 * How a creature is put together, which decides what its six parts stand for. Every build uses the same parts (body,
 * head, two arms, two legs), so an enemy never needs more displays than a person-shaped one.
 */
public enum Build {
    /** Stands on two legs: arms are arms, legs are legs. */
    BIPED,
    /** Walks on four legs: the arms are the front legs and the legs are the hind legs (wolves). */
    QUADRUPED,
    /**
     * A scorpion: the head is the tail with the sting (its joint at the back of the body), the arms are the claws and
     * each leg holds all the walking legs of its side.
     */
    SCORPION,
    /** Floats without legs (wraiths, fire spirits). */
    FLOATER;

    /** Name of the build in the joint table. */
    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    static Build parse(String key) {
        for (Build build : values()) if (build.key().equals(key)) return build;
        throw new IllegalArgumentException("Unknown build: " + key);
    }
}
