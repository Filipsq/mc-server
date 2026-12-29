package pl.mchosting.server.lowisko;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * The great moments of everybody, kept for those who were not there: who comes back reads what the others have done in the
 * meantime. All times are seconds since 1970.
 */
final class Chronicle {

    /** What is worth telling, and how much: of many moments the greatest are told first. */
    enum Kind {
        SEKRETNA(8, 0xFF5C8A),
        PRADAWNA(7, 0xFF9A3C),
        POTWOR(7, 0xFF9A3C),
        WYSPA(6, 0x8FE9FF),
        MITYCZNA(5, 0xFF6BD0),
        WIELKA(5, 0x5FE0C8),
        DOM(4, 0xFFC93C),
        WYSCIG(4, 0x6BEB6B),
        LEGENDARNA(3, 0xFFC93C);

        final int greatness;
        final int colour;

        Kind(int greatness, int colour) {
            this.greatness = greatness;
            this.colour = colour;
        }
    }

    /** @param what our own words, "nowa wyspa: Zamarznięty Fiord" */
    record Entry(long at, UUID id, String name, Kind kind, String what) {}

    /** Older moments are forgotten. */
    static final long KEEPS = 14 * 24 * 3600;

    static final int MOST = 120;

    /** Whoever was away for a shorter time has not missed much. */
    static final long AWAY = 6 * 3600;

    private static final Comparator<Entry> GREATEST = Comparator.comparingInt((Entry entry) -> -entry.kind.greatness)
            .thenComparing(Comparator.comparingLong(Entry::at).reversed());

    /** The oldest first. */
    private final List<Entry> entries = new ArrayList<>();

    /** When everybody was in the game last. */
    private final Map<UUID, Long> seen = new HashMap<>();

    private boolean changed;

    /** Which kind of moment a fish is, if any. */
    static Optional<Kind> of(Catch fish) {
        return switch (fish.rarity()) {
            case SEKRETNA -> Optional.of(Kind.SEKRETNA);
            case PRADAWNA -> Optional.of(Kind.PRADAWNA);
            case MITYCZNA -> Optional.of(fish.weight() == Weight.POTWOR ? Kind.POTWOR : Kind.MITYCZNA);
            case LEGENDARNA -> Optional.of(fish.weight() == Weight.POTWOR ? Kind.POTWOR : Kind.LEGENDARNA);
            default -> fish.weight() == Weight.POTWOR ? Optional.of(Kind.POTWOR) : Optional.empty();
        };
    }

    void add(Entry entry) {
        if (entry.kind == Kind.DOM) {
            // Somebody who builds three stages in one evening is told of once, with the last of them.
            entries.removeIf(old -> old.kind == Kind.DOM && old.id.equals(entry.id));
        }
        entries.add(entry);
        entries.removeIf(old -> old.at < entry.at - KEEPS);
        if (entries.size() > MOST) {
            entries.removeFirst();
        }
        changed = true;
    }

    /** Somebody is in the game at this second. */
    void sees(UUID id, long now) {
        seen.put(id, now);
        changed = true;
    }

    /** How long somebody was away, if it was long enough to tell them what they missed; nothing for somebody new. */
    Optional<Long> away(UUID id, long now) {
        return Optional.ofNullable(seen.get(id)).map(last -> now - last).filter(time -> time >= AWAY);
    }

    /** What the others have done since then, the greatest first, and everybody once before anybody twice. */
    List<Entry> since(UUID reader, long from, int most) {
        List<Entry> found = entries.stream()
                .filter(entry -> entry.at >= from && !entry.id.equals(reader))
                .sorted(GREATEST)
                .toList();
        Set<UUID> told = new HashSet<>();
        List<Entry> first = new ArrayList<>();
        List<Entry> more = new ArrayList<>();
        for (Entry entry : found) {
            (told.add(entry.id) ? first : more).add(entry);
        }
        first.addAll(more);
        return List.copyOf(first.subList(0, Math.min(most, first.size())));
    }

    /** The newest first, for the board on the market. */
    List<Entry> newest(int most) {
        return entries.reversed().stream().limit(most).toList();
    }

    /** "8 godzin", "1 dzień", "3 dni". */
    static String length(long seconds) {
        long hours = seconds / 3600;
        long days = hours / 24;
        return days == 0
                ? hours + " " + Words.form(hours, "godzinę", "godziny", "godzin")
                : days + " " + (days == 1 ? "dzień" : "dni");
    }

    /** The text to save, if something is different since the last time. */
    Optional<String> write() {
        if (!changed) {
            return Optional.empty();
        }
        changed = false;
        JsonArray list = new JsonArray();
        for (Entry entry : entries) {
            JsonObject one = new JsonObject();
            one.addProperty("at", entry.at);
            one.addProperty("id", entry.id.toString());
            one.addProperty("name", entry.name);
            one.addProperty("kind", entry.kind.name());
            one.addProperty("what", entry.what);
            list.add(one);
        }
        JsonObject last = new JsonObject();
        seen.forEach((id, at) -> last.addProperty(id.toString(), at));
        JsonObject out = new JsonObject();
        out.add("entries", list);
        out.add("seen", last);
        return Optional.of(out.toString());
    }

    /**
     * Adds what was saved before the last start.
     *
     * @throws RuntimeException if the text is damaged; what was read until there is kept
     */
    void restore(String json) {
        JsonObject in = JsonParser.parseString(json).getAsJsonObject();
        in.getAsJsonObject("seen")
                .entrySet()
                .forEach(one -> seen.putIfAbsent(
                        UUID.fromString(one.getKey()), one.getValue().getAsLong()));
        List<Entry> old = new ArrayList<>();
        for (JsonElement element : in.getAsJsonArray("entries")) {
            JsonObject one = element.getAsJsonObject();
            old.add(new Entry(
                    one.get("at").getAsLong(),
                    UUID.fromString(one.get("id").getAsString()),
                    one.get("name").getAsString(),
                    Kind.valueOf(one.get("kind").getAsString()),
                    one.get("what").getAsString()));
        }
        entries.addAll(0, old);
    }
}
