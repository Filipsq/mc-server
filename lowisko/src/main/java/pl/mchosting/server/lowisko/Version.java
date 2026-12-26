package pl.mchosting.server.lowisko;

import java.util.Locale;
import java.util.Optional;

/**
 * The five looks in which every fish can be collected in the {@link Klaser}: the ordinary one and one for every
 * {@link Mutation}. The name in lower case is saved for the players, so it stays.
 */
enum Version {
    ZWYKLA("Zwykła", 0xC4D6E4, null),
    BLYSZCZACA(Mutation.BLYSZCZACA, 0xFF8FD8),
    LODOWA(Mutation.LODOWA, 0x5CC8FF),
    ZLOTA(Mutation.ZLOTA, 0xFFB52E),
    WIDMOWA(Mutation.WIDMOWA, 0x4FF0B8);

    final String label;

    /** The colour of its gem: farther from the others than the colours of the mutations are, because a gem is tiny. */
    final int colour;

    /** Null for the ordinary one. */
    final Mutation mutation;

    Version(String label, int colour, Mutation mutation) {
        this.label = label;
        this.colour = colour;
        this.mutation = mutation;
    }

    Version(Mutation mutation, int colour) {
        this(mutation.label, colour, mutation);
    }

    static Version of(Optional<Mutation> mutation) {
        return mutation.map(kind -> values()[kind.ordinal() + 1]).orElse(ZWYKLA);
    }

    /** How many times more it is worth than the ordinary one. */
    int worth() {
        return mutation == null ? 1 : mutation.worth;
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The picture of a fish in this look for a slot, or the large one for its own page. */
    String icon(Species species, boolean large) {
        return "lowisko/" + (large ? "duza_" : "ikona_") + species.id() + (mutation == null ? "" : "_" + mutation.id());
    }
}
