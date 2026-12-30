package pl.mchosting.server.lowisko;

import java.util.Optional;
import java.util.function.Predicate;

/** The things that bring a player to a place while the right button is held, see {@link Keepsakes}. */
enum Keepsake {
    /** From the first house on. */
    HOME("Do domu", 60, 0x8FE9FF, Course::homeward),
    /** From the end of the lessons on: the bell of the port. */
    BELL("Do Portu", 130, 0xFFC93C, Course::bell);

    /** Above the progress. */
    final String label;

    /** So many ticks the button has to be held. */
    final int ticks;

    final int colour;
    private final Predicate<Journal> owned;

    Keepsake(String label, int ticks, int colour, Predicate<Journal> owned) {
        this.label = label;
        this.ticks = ticks;
        this.colour = colour;
        this.owned = owned;
    }

    /** Whether the horn and the golden fish may have their slots: whoever still learns needs the two ways back more. */
    static boolean yields(Journal journal) {
        return journal.schooling.course().over();
    }

    /**
     * Where it lies in the hotbar. The horn and the golden fish have their own slots, so only one of the two is there next to one of
     * them, and none next to both.
     *
     * @return empty if the player does not have it or has no room for it
     */
    Optional<Integer> slot(Journal journal) {
        if (!owned.test(journal)) {
            return Optional.empty();
        }
        boolean horn = yields(journal) && journal.can(Skill.ROG);
        boolean wish = yields(journal) && journal.wishes > 0;
        return switch (this) {
            case HOME -> horn ? wish ? Optional.empty() : Optional.of(Hotbar.BELL) : Optional.of(Hotbar.HOME);
            case BELL -> horn || wish ? Optional.empty() : Optional.of(Hotbar.BELL);
        };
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
