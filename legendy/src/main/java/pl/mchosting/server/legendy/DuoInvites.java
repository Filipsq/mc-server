package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Who asked whom to play in two, and until when. Plain rules without Bukkit; main thread only. Times are in
 * milliseconds.
 */
final class DuoInvites {
    /** How long an invitation waits for an answer. */
    static final long VALID = 120_000;
    /** How long the same player cannot be asked again: after an invitation, and after a refusal. */
    static final long PAUSE = 30_000, REFUSED = 120_000;
    /** How many invitations of one player may wait at the same time, so nobody writes to the whole server. */
    static final int MAX_SENT = 5;

    /** An open invitation. */
    record Invite(UUID from, UUID to, long until) {
        /** Whole seconds left, at least 1. */
        int seconds(long now) {
            return (int) Math.max(1, (until - now + 999) / 1000);
        }
    }

    enum Answer {
        SENT,
        /** The other player had already asked: joining them is the answer. */
        INVITED_YOU,
        /** This invitation is still waiting. */
        WAITING,
        /** They were asked a moment ago, or refused; see {@link #pause}. */
        TOO_SOON,
        /** {@link #MAX_SENT} invitations are waiting. */
        TOO_MANY,
        SELF
    }

    private record Pair(UUID from, UUID to) {}

    private final Map<Pair, Invite> open = new HashMap<>();
    /** Until when a player may not ask the same player again. */
    private final Map<Pair, Long> quiet = new HashMap<>();

    Answer send(UUID from, UUID to, long now) {
        forgetOld(now);
        Pair pair = new Pair(from, to);
        if (from.equals(to)) return Answer.SELF;
        if (open.containsKey(new Pair(to, from))) return Answer.INVITED_YOU;
        if (open.containsKey(pair)) return Answer.WAITING;
        if (quiet.containsKey(pair)) return Answer.TOO_SOON;
        if (sent(from, now).size() >= MAX_SENT) return Answer.TOO_MANY;
        open.put(pair, new Invite(from, to, now + VALID));
        quiet.put(pair, now + PAUSE);
        return Answer.SENT;
    }

    /** Seconds until {@code from} may ask {@code to} again, or 0. */
    int pause(UUID from, UUID to, long now) {
        long until = quiet.getOrDefault(new Pair(from, to), now);
        return until <= now ? 0 : (int) ((until - now + 999) / 1000);
    }

    Optional<Invite> find(UUID from, UUID to, long now) {
        return Optional.ofNullable(open.get(new Pair(from, to))).filter(invite -> invite.until() > now);
    }

    /** Invitations waiting for the answer of {@code to}, the newest first. */
    List<Invite> received(UUID to, long now) {
        List<Invite> all = new ArrayList<>();
        for (Invite invite : open.values()) if (invite.to().equals(to) && invite.until() > now) all.add(invite);
        all.sort(Comparator.comparingLong(Invite::until).reversed().thenComparing(Invite::from));
        return all;
    }

    /** Invitations {@code from} sent that still wait, the newest first. */
    List<Invite> sent(UUID from, long now) {
        List<Invite> all = new ArrayList<>();
        for (Invite invite : open.values()) if (invite.from().equals(from) && invite.until() > now) all.add(invite);
        all.sort(Comparator.comparingLong(Invite::until).reversed().thenComparing(Invite::to));
        return all;
    }

    /** Takes an invitation back (or uses it up); false when there was none. */
    boolean cancel(UUID from, UUID to, long now) {
        boolean was = find(from, to, now).isPresent();
        open.remove(new Pair(from, to));
        return was;
    }

    /** {@code to} does not want to play with {@code from} now, who cannot ask again for a while. */
    boolean refuse(UUID from, UUID to, long now) {
        if (!cancel(from, to, now)) return false;
        quiet.put(new Pair(from, to), now + REFUSED);
        return true;
    }

    /** {@code from} went somewhere nobody can join them: into a dungeon, out of Legends, into another duo. */
    void withdraw(UUID from) {
        open.keySet().removeIf(pair -> pair.from().equals(from));
    }

    /** Everything about a player who left the server. The pauses stay: they run out by themselves. */
    void forget(UUID player) {
        open.keySet().removeIf(pair -> pair.from().equals(player) || pair.to().equals(player));
    }

    private void forgetOld(long now) {
        open.values().removeIf(invite -> invite.until() <= now);
        quiet.values().removeIf(until -> until <= now);
    }
}
