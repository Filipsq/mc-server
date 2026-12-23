package pl.mchosting.server.legendy;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Breaking a dungeon or a trial off (Fiq 2026-12-23: "jak wyjść np. z mapy lub Boss Rusha"): the star asks, sneaking with
 * the star agrees. In a duet both have to agree, so nobody loses a fight to the other one. Ticks are those of the combat
 * clock.
 */
final class Retreat {
    /** Ticks in which the question can be answered and an answer counts. */
    static final int OPEN = 20 * 20;

    /** A button that is held down is used again every four ticks: only a new press answers. */
    static final int PRESS = 7;

    enum Answer {
        /** The question has just been asked: nothing happens yet. */
        ASKED,
        /** This player agrees and the partner has not yet. */
        WAITING,
        /** Everybody agrees. */
        LEAVE
    }

    private final Map<UUID, Integer> agreed = new HashMap<>();
    private final Map<UUID, Integer> used = new HashMap<>();
    private int asked = -OPEN;

    /** A player uses the star; only {@code sure} answers a question that has been asked before. */
    Answer use(UUID player, boolean sure, Collection<UUID> party, int now) {
        Integer last = used.put(player, now);
        boolean held = last != null && now - last < PRESS;
        if (!sure || held || now - asked >= OPEN) {
            if (now - asked >= OPEN) agreed.clear();
            if (!held || now - asked >= OPEN) asked = now;
            return Answer.ASKED;
        }
        agreed.put(player, now);
        for (UUID id : party) if (now - agreed.getOrDefault(id, -OPEN) >= OPEN) return Answer.WAITING;
        return Answer.LEAVE;
    }

    void clear() {
        agreed.clear();
        used.clear();
        asked = -OPEN;
    }
}
