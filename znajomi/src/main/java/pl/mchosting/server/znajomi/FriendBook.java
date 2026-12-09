package pl.mchosting.server.znajomi;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Who is friends with whom, open friend requests, and the last known nick of every player. Plain
 * rules without Bukkit; main thread only. Friendships and nicks are saved ({@link FriendCodec}),
 * requests live only in memory and run out after {@link #REQUEST_TIME}.
 */
final class FriendBook {

    static final int MAX_FRIENDS = 100;
    static final Duration REQUEST_TIME = Duration.ofMinutes(5);

    /** What happened to a friend request. */
    enum Invite {
        SENT,
        /** The other player had already asked us, so this accepted their request. */
        BECAME_FRIENDS,
        ALREADY_FRIENDS,
        ALREADY_SENT,
        SELF,
        YOUR_LIST_FULL,
        THEIR_LIST_FULL
    }

    /** What happened when a player answered a request. */
    enum Answer {
        BECAME_FRIENDS,
        DECLINED,
        NO_REQUEST,
        YOUR_LIST_FULL,
        THEIR_LIST_FULL
    }

    /** A known player: last nick and when they were last online. */
    record Person(String name, Instant lastSeen) {}

    private final Map<UUID, Map<UUID, Instant>> friends = new HashMap<>();
    private final Map<UUID, Person> people = new HashMap<>();
    /** Requests by receiver, then by sender, with the time they were sent. */
    private final Map<UUID, Map<UUID, Instant>> requests = new HashMap<>();

    private long changes;

    // ---- friendships ----

    boolean areFriends(UUID first, UUID second) {
        return friends.getOrDefault(first, Map.of()).containsKey(second);
    }

    Set<UUID> friendsOf(UUID playerId) {
        return Set.copyOf(friends.getOrDefault(playerId, Map.of()).keySet());
    }

    int count(UUID playerId) {
        return friends.getOrDefault(playerId, Map.of()).size();
    }

    /** When the two became friends, if they are. */
    Optional<Instant> friendsSince(UUID first, UUID second) {
        return Optional.ofNullable(friends.getOrDefault(first, Map.of()).get(second));
    }

    /** Makes the two friends without any checks; used when loading the saved list. */
    void link(UUID first, UUID second, Instant since) {
        if (first.equals(second)) {
            throw new IllegalArgumentException("a player cannot be their own friend");
        }
        friends.computeIfAbsent(first, id -> new HashMap<>()).put(second, since);
        friends.computeIfAbsent(second, id -> new HashMap<>()).put(first, since);
        changes++;
    }

    /** Ends a friendship. Returns false if they were not friends. */
    boolean remove(UUID first, UUID second) {
        boolean removed = unlinkOneWay(first, second);
        unlinkOneWay(second, first);
        if (removed) {
            changes++;
        }
        return removed;
    }

    private boolean unlinkOneWay(UUID from, UUID to) {
        Map<UUID, Instant> list = friends.get(from);
        if (list == null || list.remove(to) == null) {
            return false;
        }
        if (list.isEmpty()) {
            friends.remove(from);
        }
        return true;
    }

    // ---- requests ----

    Invite invite(UUID from, UUID to, Instant now) {
        if (from.equals(to)) {
            return Invite.SELF;
        }
        if (areFriends(from, to)) {
            return Invite.ALREADY_FRIENDS;
        }
        if (hasRequest(from, to, now)) {
            return switch (accept(from, to, now)) {
                case BECAME_FRIENDS -> Invite.BECAME_FRIENDS;
                case YOUR_LIST_FULL -> Invite.YOUR_LIST_FULL;
                case THEIR_LIST_FULL -> Invite.THEIR_LIST_FULL;
                case DECLINED, NO_REQUEST -> throw new IllegalStateException("request vanished");
            };
        }
        if (count(from) >= MAX_FRIENDS) {
            return Invite.YOUR_LIST_FULL;
        }
        if (count(to) >= MAX_FRIENDS) {
            return Invite.THEIR_LIST_FULL;
        }
        if (hasRequest(to, from, now)) {
            return Invite.ALREADY_SENT;
        }
        requests.computeIfAbsent(to, id -> new LinkedHashMap<>()).put(from, now);
        return Invite.SENT;
    }

    /** {@code receiver} accepts the request from {@code sender}. */
    Answer accept(UUID receiver, UUID sender, Instant now) {
        if (!hasRequest(receiver, sender, now)) {
            return Answer.NO_REQUEST;
        }
        if (count(receiver) >= MAX_FRIENDS) {
            return Answer.YOUR_LIST_FULL;
        }
        if (count(sender) >= MAX_FRIENDS) {
            dropRequest(receiver, sender);
            return Answer.THEIR_LIST_FULL;
        }
        dropRequest(receiver, sender);
        dropRequest(sender, receiver);
        link(receiver, sender, now);
        return Answer.BECAME_FRIENDS;
    }

    /** {@code receiver} declines the request from {@code sender}. */
    Answer decline(UUID receiver, UUID sender, Instant now) {
        if (!hasRequest(receiver, sender, now)) {
            return Answer.NO_REQUEST;
        }
        dropRequest(receiver, sender);
        return Answer.DECLINED;
    }

    /** Senders of requests waiting for {@code receiver}, oldest first. */
    List<UUID> requestsFor(UUID receiver, Instant now) {
        forgetExpired(now);
        return List.copyOf(requests.getOrDefault(receiver, Map.of()).keySet());
    }

    /** Drops requests older than {@link #REQUEST_TIME}. */
    void forgetExpired(Instant now) {
        Instant limit = now.minus(REQUEST_TIME);
        requests.values().forEach(bySender -> bySender.values().removeIf(sent -> sent.isBefore(limit)));
        requests.values().removeIf(Map::isEmpty);
    }

    private boolean hasRequest(UUID receiver, UUID sender, Instant now) {
        Instant sent = requests.getOrDefault(receiver, Map.of()).get(sender);
        return sent != null && !sent.isBefore(now.minus(REQUEST_TIME));
    }

    private void dropRequest(UUID receiver, UUID sender) {
        Map<UUID, Instant> bySender = requests.get(receiver);
        if (bySender != null) {
            bySender.remove(sender);
            if (bySender.isEmpty()) {
                requests.remove(receiver);
            }
        }
    }

    // ---- nicks ----

    /** Remembers the nick of a player who is online now. */
    void seen(UUID playerId, String name, Instant now) {
        people.put(playerId, new Person(name, now));
        changes++;
    }

    Optional<Person> person(UUID playerId) {
        return Optional.ofNullable(people.get(playerId));
    }

    /** Nick to show, falling back to a short id for players never seen. */
    String nameOf(UUID playerId) {
        Person person = people.get(playerId);
        return person != null ? person.name() : playerId.toString().substring(0, 8);
    }

    /** A known player by nick, ignoring case. The most recently seen wins if a nick changed hands. */
    Optional<UUID> idByName(String name) {
        String wanted = name.toLowerCase(Locale.ROOT);
        UUID best = null;
        Instant bestSeen = Instant.MIN;
        for (Map.Entry<UUID, Person> entry : people.entrySet()) {
            Person person = entry.getValue();
            if (person.name().toLowerCase(Locale.ROOT).equals(wanted)
                    && person.lastSeen().isAfter(bestSeen)) {
                best = entry.getKey();
                bestSeen = person.lastSeen();
            }
        }
        return Optional.ofNullable(best);
    }

    // ---- saving ----

    /** Grows with every change that should be saved; the saver compares it with the last saved one. */
    long changes() {
        return changes;
    }

    Map<UUID, Person> people() {
        return Collections.unmodifiableMap(people);
    }

    /** Every friendship once, as (first, second, since) with first < second. */
    List<Friendship> friendships() {
        List<Friendship> all = new ArrayList<>();
        for (Map.Entry<UUID, Map<UUID, Instant>> entry : friends.entrySet()) {
            UUID first = entry.getKey();
            for (Map.Entry<UUID, Instant> friend : entry.getValue().entrySet()) {
                if (first.compareTo(friend.getKey()) < 0) {
                    all.add(new Friendship(first, friend.getKey(), friend.getValue()));
                }
            }
        }
        return all;
    }

    record Friendship(UUID first, UUID second, Instant since) {}
}
