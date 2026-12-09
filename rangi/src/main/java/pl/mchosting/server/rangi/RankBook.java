package pl.mchosting.server.rangi;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Who has which rank. Players without an entry are plain players. Changed on the main thread;
 * {@link #rank} is also read from the chat thread. */
final class RankBook {

    /** One player with a rank; the name is the last one we saw, for the staff list. */
    record Entry(UUID id, String name, Rank rank) {}

    private final Map<UUID, Entry> entries = new ConcurrentHashMap<>();
    private long changes;

    Rank rank(UUID id) {
        Entry entry = entries.get(id);
        return entry == null ? Rank.GRACZ : entry.rank();
    }

    /** Gives a rank; {@link Rank#GRACZ} takes the rank away. */
    void set(UUID id, String name, Rank rank) {
        Entry old = rank == Rank.GRACZ ? entries.remove(id) : entries.put(id, new Entry(id, name, rank));
        if (old == null ? rank != Rank.GRACZ : !old.equals(new Entry(id, name, rank))) {
            changes++;
        }
    }

    /** Keeps the saved name up to date when a player with a rank changed their nick. */
    void rename(UUID id, String name) {
        Entry entry = entries.get(id);
        if (entry != null && !entry.name().equals(name)) {
            entries.put(id, new Entry(id, name, entry.rank()));
            changes++;
        }
    }

    /** Everyone with a rank, highest rank first, then by name. */
    List<Entry> all() {
        return entries.values().stream()
                .sorted(Comparator.comparing(Entry::rank)
                        .thenComparing(entry -> entry.name().toLowerCase(Locale.ROOT)))
                .toList();
    }

    /** Grows on every change; the store saves when it differs from the last save. */
    long changes() {
        return changes;
    }
}
