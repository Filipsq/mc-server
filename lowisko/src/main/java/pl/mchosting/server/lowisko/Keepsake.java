package pl.mchosting.server.lowisko;

import java.util.Optional;
import java.util.function.Predicate;

/** The things that bring a player to a place while the right button is held, see {@link Keepsakes}. */
enum Keepsake {
    /** From the first house on. */
    HOME(60, 0x8FE9FF, Course::homeward),
    /** From the end of the lessons on: the bell of the port, which can learn the way to other islands, see {@link Travel}. */
    BELL(130, 0xFFC93C, Course::bell);

    /** So many ticks the button has to be held. */
    final int ticks;

    final int colour;
    private final Predicate<Journal> owned;

    Keepsake(int ticks, int colour, Predicate<Journal> owned) {
        this.ticks = ticks;
        this.colour = colour;
        this.owned = owned;
    }

    /** Whether the horn and the golden fish may lie in the hotbar: whoever still learns has enough to look at. */
    static boolean yields(Journal journal) {
        return journal.schooling.course().over();
    }

    /** Where it lies in the hotbar; empty if the player does not have it. */
    Optional<Integer> slot(Journal journal) {
        return owned.test(journal) ? Optional.of(this == HOME ? Hotbar.HOME : Hotbar.BELL) : Optional.empty();
    }

    /** The one in a slot. */
    static Optional<Keepsake> in(Journal journal, int slot) {
        for (Keepsake each : values()) {
            if (each.slot(journal).filter(place -> place == slot).isPresent()) {
                return Optional.of(each);
            }
        }
        return Optional.empty();
    }
}
