package pl.mchosting.server.lowisko;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Who has a black flag, and from whom nothing can be taken for a while, see {@link Theft}. Leaving the game does not end any of it.
 * It is not saved: nobody loses more than a few minutes of peace when the server starts anew. Times are in seconds, and
 * {@code now} is always given.
 */
final class Outlaws {

    private record Pair(UUID thief, UUID owner) {}

    /** When a black flag comes down. */
    private final Map<UUID, Long> flags = new HashMap<>();

    /** When somebody has lost a fish the last time. */
    private final Map<UUID, Long> lost = new HashMap<>();

    /** When one has taken something from another the last time. */
    private final Map<Pair, Long> taken = new HashMap<>();

    /** Seconds that the black flag of a player still flies; 0 without one. */
    long flag(UUID player, long now) {
        return Math.max(0, flags.getOrDefault(player, now) - now);
    }

    /** Whoever tries it out has it for so long, or not at all any more. */
    void flag(UUID player, long seconds, long now) {
        flags.put(player, now + seconds);
    }

    /** Seconds for which nobody can take anything from a player. */
    long peace(UUID owner, long now) {
        int peace = flag(owner, now) > 0 ? Theft.TRUCE : Theft.PEACE;
        return lost.containsKey(owner) ? Math.max(0, lost.get(owner) + peace - now) : 0;
    }

    /** Seconds until one can take something from the same other one again. */
    long again(UUID thief, UUID owner, long now) {
        Long last = taken.get(new Pair(thief, owner));
        return last == null ? 0 : Math.max(0, last + Theft.AGAIN - now);
    }

    /** What is in the way when one wants to take something from another, if anything is. */
    Optional<Theft.Shield> shield(UUID thief, Journal thiefs, UUID owner, Journal owners, long now, long today) {
        if (!Voyage.knows(thiefs, Theft.FROM)) {
            return Optional.of(Theft.Shield.EARLY);
        }
        if (!Voyage.knows(owners, Theft.FROM)) {
            return Optional.of(Theft.Shield.NEW);
        }
        if (peace(owner, now) > 0) {
            return Optional.of(Theft.Shield.PEACE);
        }
        if (again(thief, owner, now) > 0) {
            return Optional.of(Theft.Shield.AGAIN);
        }
        if (thiefs.allowance.left(today, thiefs.farthest()) <= 0) {
            return Optional.of(Theft.Shield.ENOUGH);
        }
        return Theft.loose(owners).isEmpty() ? Optional.of(Theft.Shield.EMPTY) : Optional.empty();
    }

    /**
     * One has pulled a fish out of another. Taking something from somebody with a black flag is no theft.
     *
     * @return whether a black flag flies over them for it
     */
    boolean pulled(UUID thief, UUID owner, long now) {
        boolean theft = flag(owner, now) == 0;
        lost.put(owner, now);
        taken.put(new Pair(thief, owner), now);
        if (theft) {
            flags.put(thief, now + Theft.FLAG);
        }
        return theft;
    }

    /** Forgets what is over. */
    void tidy(long now) {
        flags.values().removeIf(until -> until <= now);
        lost.values().removeIf(at -> at + Theft.PEACE <= now);
        taken.values().removeIf(at -> at + Theft.AGAIN <= now);
    }

    /** Whether there is anything to remember. */
    boolean calm() {
        return flags.isEmpty() && lost.isEmpty() && taken.isEmpty();
    }
}
