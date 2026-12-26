package pl.mchosting.server.lowisko;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Who has the most shells right now, playing or not: they wear the pirate crown ({@link Crown}). Somebody else takes it over
 * only with a real lead, or it would jump between two equal players with every fish.
 */
final class Fortune {

    /** So many percent more than the one with the crown somebody needs to take it. */
    static final int LEAD = 2;

    /** Fewer shells are no fortune. */
    static final long LEAST = 500;

    /** The most players that are remembered; the others are far away from the crown. */
    private static final int MOST = 100;

    /** At most so often the change is told, in milliseconds. */
    static final long QUIET = 10 * 60_000L;

    record Rich(UUID id, String name, long shells) {}

    private final Map<UUID, Rich> rich = new HashMap<>();
    private UUID holder;

    /** Who everybody was told of, and when. */
    private UUID told;

    private long toldAt;
    private boolean changed;

    /** A player has so many shells now. */
    void put(UUID id, String name, long shells) {
        Rich now = new Rich(id, name, shells);
        changed |= !now.equals(rich.put(id, now));
    }

    /** Gives the crown to whom it belongs now. */
    Optional<Rich> settle() {
        Optional<Rich> first = rich.values().stream()
                .filter(one -> one.shells >= LEAST)
                .max(Comparator.comparingLong(Rich::shells).thenComparing(Rich::id));
        Rich now = holder == null ? null : rich.get(holder);
        if (now == null || now.shells < LEAST || first.isPresent() && first.get().shells >= needs(now.shells)) {
            UUID next = first.map(Rich::id).orElse(null);
            changed |= next != null ? !next.equals(holder) : holder != null;
            holder = next;
        }
        return holder();
    }

    private static long needs(long shells) {
        return shells + Math.max(1, shells * LEAD / 100);
    }

    Optional<Rich> holder() {
        return Optional.ofNullable(holder).map(rich::get);
    }

    /** Shells this player still needs for the crown; 0 for the one who has it. */
    long missing(UUID id, long shells) {
        return holder().filter(one -> !one.id.equals(id))
                .map(one -> Math.max(1, needs(one.shells) - shells))
                .orElseGet(() -> holder == null ? Math.max(0, LEAST - shells) : 0L);
    }

    /** Who has the crown now, if everybody should hear of it: once for every change, and not all the time. */
    Optional<Rich> news(long now) {
        if (holder == null || holder.equals(told) || now - toldAt < QUIET) {
            return Optional.empty();
        }
        told = holder;
        toldAt = now;
        changed = true;
        return holder();
    }

    /** The text to save, if something is different since the last time. */
    Optional<String> write() {
        if (!changed) {
            return Optional.empty();
        }
        changed = false;
        List<Rich> kept = rich.values().stream()
                .sorted(Comparator.comparingLong(Rich::shells).reversed())
                .limit(MOST)
                .toList();
        JsonArray list = new JsonArray();
        for (Rich one : kept) {
            JsonObject entry = new JsonObject();
            entry.addProperty("id", one.id.toString());
            entry.addProperty("name", one.name);
            entry.addProperty("shells", one.shells);
            list.add(entry);
        }
        JsonObject out = new JsonObject();
        out.add("players", list);
        if (holder != null) {
            out.addProperty("holder", holder.toString());
        }
        if (told != null) {
            out.addProperty("told", told.toString());
            out.addProperty("toldAt", toldAt);
        }
        return Optional.of(out.toString());
    }

    /**
     * Adds what was saved before the last start; who has played since then is known better.
     *
     * @throws RuntimeException if the text is damaged; then the list fills itself again while people play
     */
    void restore(String json) {
        JsonObject in = JsonParser.parseString(json).getAsJsonObject();
        for (JsonElement element : in.getAsJsonArray("players")) {
            JsonObject one = element.getAsJsonObject();
            UUID id = UUID.fromString(one.get("id").getAsString());
            rich.putIfAbsent(
                    id,
                    new Rich(
                            id, one.get("name").getAsString(), one.get("shells").getAsLong()));
        }
        if (in.has("holder")) {
            holder = UUID.fromString(in.get("holder").getAsString());
        }
        if (in.has("told")) {
            told = UUID.fromString(in.get("told").getAsString());
            toldAt = in.get("toldAt").getAsLong();
        }
    }
}
