package pl.mchosting.server.lowisko;

import java.util.Optional;

/**
 * The leap onto the boat of somebody of the own crew, see {@link Perk#SZALUPA}. It spares the way there and nothing else: fish
 * have to be sold first, and it goes only to waters that the player has already sailed to in a boat of their own.
 */
final class Skiff {

    private Skiff() {}

    /** Seconds until a player can use it again. */
    static long rests(Journal journal, long now) {
        return Math.clamp(journal.dues.dinghy - now, 0, 60L * journal.perks.amount(Perk.SZALUPA));
    }

    /** It was used just now. */
    static void used(Journal journal, long now) {
        journal.dues.dinghy = now + 60L * journal.perks.amount(Perk.SZALUPA);
    }

    /** Why the waters of a place are not for a player yet; empty if they are. Settlements and the open sea are for everybody. */
    static Optional<String> waters(Journal journal, double x, double z) {
        Island zone = Sea.zone(x, z);
        if (Lagoon.here(x) || zone.away(x, z) > Edge.RIM) {
            return Optional.empty();
        }
        if (!Voyage.sails(journal, x, z)) {
            return Optional.of("Na te wody trzeba mieć własną łódkę: " + Edge.helps(zone.water).label + ".");
        }
        return Voyage.knows(journal, zone) ? Optional.empty() : Optional.of("Najpierw odkryj tę wyspę własną łódką.");
    }
}
