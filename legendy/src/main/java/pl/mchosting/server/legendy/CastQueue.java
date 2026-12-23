package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;

/**
 * The big attacks of one player's companions, one after another instead of all at the same moment (Fiq 2026-12-23).
 * An ability that was called for while another one is on waits here; its effects come with its attack and an order that
 * comes to nothing costs nothing. The time it waited counts towards its cooldown. Ticks are those of the combat clock.
 */
final class CastQueue {
    /** Ticks of one room frame, in which cooldowns are counted. */
    private static final int FRAME = 5;
    /** Frames that {@code Smoczy Cesarz} takes off all cooldowns of the party. */
    static final int COMMAND = 12;

    /** Companions with different cooldowns do not come back evenly, so a turn is a little shorter than its share. */
    private static final double SPARE = .9;

    private final List<Integer> waiting = new ArrayList<>();
    /** When the companions were called for. */
    private final Map<Integer, Integer> since = new HashMap<>();

    /** When the last attack began and how long it is. */
    private int begun, length;

    /** Calls for the ability of a companion; true when it has to wait, false when it goes at once or waits already. */
    boolean order(int hero, int now, Pace pace) {
        if (waiting.contains(hero)) return false;
        waiting.add(hero);
        since.put(hero, now);
        return waiting.size() > 1 || now < free(pace);
    }

    /** The companion whose turn it is now, or -1. */
    int next(int now, Pace pace) {
        return next(now, pace, hero -> false);
    }

    /** The same while a boss winds up its blow: those {@code held} let the others go first and wait for its end. */
    int next(int now, Pace pace, IntPredicate held) {
        if (now < free(pace)) return -1;
        for (int i = 0; i < waiting.size(); i++) if (!held.test(waiting.get(i))) return waiting.remove(i);
        return -1;
    }

    /** Whether the ability of this companion was called for and has not begun. */
    boolean waits(int hero) {
        return waiting.contains(hero);
    }

    /** The attack of this companion, {@code ticks} long, has begun. Returns the frames the companion has waited. */
    int begun(int hero, int now, int ticks) {
        waiting.remove(Integer.valueOf(hero));
        begun = now;
        length = ticks;
        Integer called = since.remove(hero);
        return called == null ? 0 : (now - called) / FRAME;
    }

    /** Ticks until the ability of this companion begins if all goes well, or 0 when it does not wait. */
    int left(int hero, int now, Pace pace) {
        int place = waiting.indexOf(hero);
        if (place < 0) return 0;
        return Math.max(0, free(pace) - now) + place * pace.between(waiting.size());
    }

    /**
     * When the next attack may begin: when the last one is over, but the long ones of the last upgrades let the next
     * one in earlier if others wait.
     */
    private int free(Pace pace) {
        return begun + Math.min(length, pace.between(waiting.size()));
    }

    void clear() {
        waiting.clear();
        since.clear();
        length = 0;
    }

    /**
     * How long an attack may keep the others waiting, so that waiting takes next to nothing from the team's strength.
     *
     * @param share ticks after which the team still uses its abilities as often as their cooldowns let it
     * @param round ticks after which the first of its companions is ready again
     */
    record Pace(int share, int round) {
        /** Those that wait and the one that attacks share the time until the first is ready again. */
        int between(int waiting) {
            return Math.max(share, round / (waiting + 1));
        }
    }

    static Pace pace(Roster owner, List<Roster> party) {
        double faster = 1;
        for (Roster r : party)
            for (int id : r.team) if (commands(id)) faster += (double) COMMAND / Affinity.cooldown(r, id);
        double often = 0, round = Double.MAX_VALUE;
        for (int id : owner.team) {
            double cooldown = Affinity.cooldown(owner, id) * FRAME / faster;
            often += 1 / cooldown;
            round = Math.min(round, cooldown);
        }
        return new Pace((int) (SPARE / often), (int) round);
    }

    /** Whether the ability of this companion shortens the cooldowns of the party. */
    static boolean commands(int hero) {
        return Ultimate.of(hero) == null && hero % Roster.GROUP == 11;
    }
}
