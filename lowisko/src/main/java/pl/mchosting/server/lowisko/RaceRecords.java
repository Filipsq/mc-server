package pl.mchosting.server.lowisko;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** The best times of the whole server, {@link #MOST} on every track; nobody stands twice on one of them. */
final class RaceRecords {

    static final int MOST = 10;

    record Entry(UUID id, String name, int time) {}

    private final Map<Track, List<Entry>> tables = new EnumMap<>(Track.class);
    private boolean changed;

    /** The fastest first. */
    List<Entry> of(Track track) {
        return List.copyOf(tables.getOrDefault(track, List.of()));
    }

    /**
     * Somebody has finished a race.
     *
     * @return the place, 1 for the fastest, if this very time stands in the table now
     */
    Optional<Integer> put(Track track, UUID id, String name, int time) {
        List<Entry> table = tables.computeIfAbsent(track, key -> new ArrayList<>());
        Optional<Entry> before =
                table.stream().filter(entry -> entry.id.equals(id)).findFirst();
        if (before.filter(entry -> entry.time <= time).isPresent()) {
            return Optional.empty();
        }
        before.ifPresent(table::remove);
        Entry entry = new Entry(id, name, time);
        // Whoever had the same time first stays before the others.
        int place = (int) table.stream().filter(other -> other.time <= time).count();
        if (place >= MOST) {
            return Optional.empty();
        }
        table.add(place, entry);
        if (table.size() > MOST) {
            table.removeLast();
        }
        changed = true;
        return Optional.of(place + 1);
    }

    /** The text to save, if something is different since the last time. */
    Optional<String> write() {
        if (!changed) {
            return Optional.empty();
        }
        changed = false;
        JsonObject out = new JsonObject();
        tables.forEach((track, table) -> {
            JsonArray list = new JsonArray();
            for (Entry entry : table) {
                JsonObject one = new JsonObject();
                one.addProperty("id", entry.id.toString());
                one.addProperty("name", entry.name);
                one.addProperty("time", entry.time);
                list.add(one);
            }
            out.add(track.id(), list);
        });
        return Optional.of(out.toString());
    }

    /**
     * Adds what was saved before the last start.
     *
     * @throws RuntimeException if the text is damaged; what was read until there is kept
     */
    void restore(String json) {
        JsonObject in = JsonParser.parseString(json).getAsJsonObject();
        for (Track track : Track.values()) {
            if (!in.has(track.id())) {
                continue;
            }
            for (JsonElement element : in.getAsJsonArray(track.id())) {
                JsonObject one = element.getAsJsonObject();
                put(
                        track,
                        UUID.fromString(one.get("id").getAsString()),
                        one.get("name").getAsString(),
                        one.get("time").getAsInt());
            }
        }
    }
}
