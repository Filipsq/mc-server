package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Hunters who want to join a friend whose copy of the map is full, and what the friends said. Nobody is asked by two
 * at once, and a friend who said no is left alone for a while. Times are in seconds.
 */
final class JoinRequests {
    /** The question goes away after this long; that counts as a no. */
    static final int ANSWER_SECONDS = 20;
    /** A request that got nowhere ends after this long: the friend was busy, or no copy got ready. */
    static final int WAIT_SECONDS = 60;
    /** A friend who said no is not asked by the same hunter again for this long. */
    static final int REFUSED_SECONDS = 60;

    enum State {
        /** The friend is busy and has not seen the question yet. */
        QUEUED,
        /** The question is on the friend's screen. */
        ASKED,
        /** The friend said yes; both wait for a copy with room for them. */
        AGREED
    }

    static final class Request {
        final UUID joiner;
        final UUID friend;
        private State state = State.QUEUED;
        /** When it came into this state. */
        private long since;

        private Request(UUID joiner, UUID friend, long now) {
            this.joiner = joiner;
            this.friend = friend;
            this.since = now;
        }

        State state() {
            return state;
        }

        void become(State next, long now) {
            state = next;
            since = now;
        }

        boolean expired(long now) {
            return now - since >= (state == State.ASKED ? ANSWER_SECONDS : WAIT_SECONDS);
        }
    }

    private record Pair(UUID joiner, UUID friend) {}

    private final List<Request> open = new ArrayList<>();
    private final Map<Pair, Long> refused = new HashMap<>();

    /** False if one of the two is in another request now, or the friend has just said no. */
    boolean ask(UUID joiner, UUID friend, long now) {
        refused.values().removeIf(at -> now - at >= REFUSED_SECONDS);
        if (involves(joiner) || involves(friend) || refused.containsKey(new Pair(joiner, friend))) {
            return false;
        }
        open.add(new Request(joiner, friend, now));
        return true;
    }

    private boolean involves(UUID player) {
        return open.stream().anyMatch(request -> request.joiner.equals(player) || request.friend.equals(player));
    }

    /** True until it is closed: an answer to an old question changes nothing. */
    boolean isOpen(Request request) {
        return open.contains(request);
    }

    List<Request> open() {
        return List.copyOf(open);
    }

    void close(Request request) {
        open.remove(request);
    }

    void refuse(Request request, long now) {
        close(request);
        refused.put(new Pair(request.joiner, request.friend), now);
    }
}
