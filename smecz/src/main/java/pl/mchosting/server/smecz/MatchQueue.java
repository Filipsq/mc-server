package pl.mchosting.server.smecz;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Players waiting for a match, first come first served, one queue per {@link Mode}. */
final class MatchQueue {

    /** Two teams of players, ready to start. */
    record Teams(Mode mode, List<UUID> blue, List<UUID> red) {}

    private final Map<Mode, LinkedHashSet<UUID>> waiting = new EnumMap<>(Mode.class);

    MatchQueue() {
        for (Mode mode : Mode.values()) {
            waiting.put(mode, new LinkedHashSet<>());
        }
    }

    /** Puts the player in the queue of {@code mode}, leaving any other queue. */
    void join(UUID player, Mode mode) {
        leave(player);
        waiting.get(mode).add(player);
    }

    /** True if the player was waiting. */
    boolean leave(UUID player) {
        boolean removed = false;
        for (LinkedHashSet<UUID> queue : waiting.values()) {
            removed |= queue.remove(player);
        }
        return removed;
    }

    Optional<Mode> modeOf(UUID player) {
        for (Map.Entry<Mode, LinkedHashSet<UUID>> entry : waiting.entrySet()) {
            if (entry.getValue().contains(player)) {
                return Optional.of(entry.getKey());
            }
        }
        return Optional.empty();
    }

    int waiting(Mode mode) {
        return waiting.get(mode).size();
    }

    /** Players waiting for {@code mode}, first come first. */
    List<UUID> waitingIn(Mode mode) {
        return List.copyOf(waiting.get(mode));
    }

    int waitingTotal() {
        int total = 0;
        for (LinkedHashSet<UUID> queue : waiting.values()) {
            total += queue.size();
        }
        return total;
    }

    /**
     * Takes the first players for a match of {@code mode} out of the queue if there are enough.
     * Players who came together (one after another) go to opposite teams, so friends can play
     * against each other.
     */
    Optional<Teams> poll(Mode mode) {
        LinkedHashSet<UUID> queue = waiting.get(mode);
        if (queue.size() < mode.players()) {
            return Optional.empty();
        }
        List<UUID> blue = new ArrayList<>();
        List<UUID> red = new ArrayList<>();
        Iterator<UUID> next = queue.iterator();
        for (int i = 0; i < mode.players(); i++) {
            UUID player = next.next();
            next.remove();
            (i % 2 == 0 ? blue : red).add(player);
        }
        return Optional.of(new Teams(mode, List.copyOf(blue), List.copyOf(red)));
    }
}
