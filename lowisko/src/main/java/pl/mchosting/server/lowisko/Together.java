package pl.mchosting.server.lowisko;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * The haul of the week: one aim for everybody, each at the hour they like. Every fish counts one, so somebody new helps as
 * much as somebody with the best rod. How many are needed follows from who fished the week before, and how much.
 */
final class Together {

    /** Fish for every person of the last week, at most: a little less than two hours. */
    static final int EACH = 300;

    /** And at least; between the two it is a little less than the haul of that week. */
    static final int LEAST = 150;

    /** For more people than this the aim does not grow any more. */
    static final int CROWD = 20;

    /** Whoever has caught so many has helped: about seven minutes. */
    static final int HELPS = 20;

    /** Percent of what the gold of a race pays at the farthest island a player knows. */
    static final int PAYS = 40;

    record Share(UUID id, String name, int fish) {}

    private long week = -1;
    private int goal = LEAST;
    private int sum;
    private boolean done;
    private final Map<UUID, Share> shares = new HashMap<>();

    /** Who still gets something for an aim that was reached: perhaps they were not there. */
    private final Set<UUID> owed = new HashSet<>();

    private boolean changed;

    /** The week of a day since 1970; weeks begin on Monday. */
    static long week(long day) {
        return Math.floorDiv(day + 3, 7);
    }

    /**
     * The aim of a new week.
     *
     * @param people who helped in the last one
     * @param fish what everybody caught in it
     */
    static int goal(long people, int fish) {
        int crowd = Math.clamp(people, 1, CROWD);
        return Math.clamp(fish * 8L / 10, LEAST * crowd, EACH * crowd) / 10 * 10;
    }

    static long pays(Journal journal) {
        return Track.of(journal.farthest()).prize * PAYS / 100;
    }

    /** Begins a new week when it is time. */
    void turn(long day) {
        long now = week(day);
        if (now <= week) {
            return;
        }
        if (week >= 0) {
            goal = goal(helpers(), sum);
        }
        week = now;
        sum = 0;
        done = false;
        shares.clear();
        changed = true;
    }

    private long helpers() {
        return shares.values().stream().filter(share -> share.fish >= HELPS).count();
    }

    /**
     * Somebody has caught a fish.
     *
     * @return true for the one fish that reaches the aim
     */
    boolean caught(UUID id, String name, long day) {
        turn(day);
        Share share = shares.merge(id, new Share(id, name, 1), (old, one) -> new Share(id, name, old.fish + 1));
        sum++;
        changed = true;
        if (!done && sum >= goal) {
            done = true;
            shares.values().stream().filter(one -> one.fish >= HELPS).forEach(one -> owed.add(one.id));
            return true;
        }
        if (done && share.fish == HELPS) {
            // Late, but in the same week.
            owed.add(id);
        }
        return false;
    }

    /** Whether something waits for a player; the answer is yes only once for every aim. */
    boolean claim(UUID id) {
        boolean some = owed.remove(id);
        changed |= some;
        return some;
    }

    int goal() {
        return goal;
    }

    int sum() {
        return sum;
    }

    boolean done() {
        return done;
    }

    /** Whoever has caught the most first. */
    List<Share> best(int most) {
        return shares.values().stream()
                .sorted(Comparator.comparingInt((Share share) -> -share.fish).thenComparing(Share::name))
                .limit(most)
                .toList();
    }

    /** The text to save, if something is different since the last time. */
    Optional<String> write() {
        if (!changed) {
            return Optional.empty();
        }
        changed = false;
        JsonArray list = new JsonArray();
        for (Share share : shares.values()) {
            JsonObject one = new JsonObject();
            one.addProperty("id", share.id.toString());
            one.addProperty("name", share.name);
            one.addProperty("fish", share.fish);
            list.add(one);
        }
        JsonArray waiting = new JsonArray();
        owed.forEach(id -> waiting.add(id.toString()));
        JsonObject out = new JsonObject();
        out.addProperty("week", week);
        out.addProperty("goal", goal);
        out.addProperty("done", done);
        out.add("shares", list);
        out.add("owed", waiting);
        return Optional.of(out.toString());
    }

    /**
     * Takes what was saved before the last start; fish that were caught before the file was read are added to it.
     *
     * @throws RuntimeException if the text is damaged; then nothing is taken from it
     */
    void restore(String json) {
        JsonObject in = JsonParser.parseString(json).getAsJsonObject();
        long oldWeek = in.get("week").getAsLong();
        int oldGoal = in.get("goal").getAsInt();
        boolean oldDone = in.get("done").getAsBoolean();
        Map<UUID, Share> old = new HashMap<>();
        for (JsonElement element : in.getAsJsonArray("shares")) {
            JsonObject one = element.getAsJsonObject();
            UUID id = UUID.fromString(one.get("id").getAsString());
            old.put(
                    id,
                    new Share(id, one.get("name").getAsString(), one.get("fish").getAsInt()));
        }
        Set<UUID> waiting = new HashSet<>();
        in.getAsJsonArray("owed").forEach(one -> waiting.add(UUID.fromString(one.getAsString())));

        List<Share> early = List.copyOf(shares.values());
        shares.clear();
        shares.putAll(old);
        owed.addAll(waiting);
        long now = week;
        week = oldWeek;
        goal = oldGoal;
        done = oldDone;
        sum = shares.values().stream().mapToInt(Share::fish).sum();
        if (now > oldWeek) {
            turn(now * 7 - 3);
        }
        for (Share share : early) {
            shares.merge(share.id, share, (one, two) -> new Share(one.id, two.name, one.fish + two.fish));
            sum += share.fish;
        }
        changed = true;
    }
}
