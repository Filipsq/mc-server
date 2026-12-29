package pl.mchosting.server.lowisko;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Who wants to come aboard the boat of a player, who was let in and who was put ashore. It is remembered for as long as the owner
 * plays. Only the rules are here: {@link Boats} asks them. All times are in ticks.
 */
final class Guests {

    /** So long the owner can answer. */
    static final int ANSWER = 60 * 20;

    /** After this somebody may knock once more. */
    static final int AGAIN = 8 * 20;

    /** The same after a no. */
    static final int REFUSED = 2 * 60 * 20;

    /** So long somebody who was put ashore stays there, unless the owner lets them in. */
    static final int ASHORE = 10 * 60 * 20;

    /** Whoever fights with a fish may finish that first, but not for ever: a beginner cannot lose their first one. */
    static final int PATIENCE = 30 * 20;

    /** What somebody who wants to come aboard is told. */
    enum Reply {
        ASKED,
        WAITS,
        REFUSED,
        ASHORE
    }

    private final Map<UUID, Integer> asked = new HashMap<>();
    private final Map<UUID, Integer> refused = new HashMap<>();
    private final Map<UUID, Integer> ashore = new HashMap<>();
    private final Set<UUID> welcome = new HashSet<>();

    /** Somebody asks to come aboard. */
    Reply ask(UUID guest, int now) {
        if (banished(guest, now)) {
            return Reply.ASHORE;
        }
        if (recent(refused, guest, now, REFUSED)) {
            return Reply.REFUSED;
        }
        if (recent(asked, guest, now, AGAIN)) {
            return Reply.WAITS;
        }
        asked.put(guest, now);
        return Reply.ASKED;
    }

    private static boolean recent(Map<UUID, Integer> times, UUID guest, int now, int length) {
        Integer at = times.get(guest);
        return at != null && now - at < length;
    }

    /** Whether somebody waits for an answer. */
    boolean asks(UUID guest, int now) {
        return recent(asked, guest, now, ANSWER);
    }

    /** Everybody who waits for an answer, whoever has waited longest first. */
    List<UUID> asking(int now) {
        return asked.entrySet().stream()
                .filter(one -> now - one.getValue() < ANSWER)
                .sorted(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .toList();
    }

    /** The owner lets somebody in, whatever was before. */
    void welcome(UUID guest) {
        forget(guest);
        welcome.add(guest);
    }

    boolean welcomed(UUID guest) {
        return welcome.contains(guest);
    }

    void refuse(UUID guest, int now) {
        forget(guest);
        refused.put(guest, now);
    }

    /** Somebody has to leave the boat. */
    void banish(UUID guest, int now) {
        forget(guest);
        ashore.put(guest, now);
    }

    /** Everybody who was put ashore and cannot come back by themselves yet. */
    List<UUID> ashore(int now) {
        return ashore.keySet().stream().filter(guest -> banished(guest, now)).toList();
    }

    boolean banished(UUID guest, int now) {
        return recent(ashore, guest, now, ASHORE);
    }

    /** Minutes until somebody who was put ashore may come again by themselves. */
    int minutes(UUID guest, int now) {
        return banished(guest, now) ? Math.ceilDiv(ASHORE - (now - ashore.get(guest)), 60 * 20) : 0;
    }

    private void forget(UUID guest) {
        asked.remove(guest);
        refused.remove(guest);
        ashore.remove(guest);
        welcome.remove(guest);
    }
}
