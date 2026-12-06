package pl.mchosting.server.smecz;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * The Smecz! leaderboards: wins in matches against players and the fastest spike of every player.
 * Kept as one line per player, so the file stays readable and new columns can be added later.
 */
final class SmeczRanking {

    /** One player: name for the boards, wins and games against players, fastest spike in km/h. */
    record Entry(UUID id, String name, int wins, int games, int bestSpike) {

        String line() {
            return id + "\t" + name + "\t" + wins + "\t" + games + "\t" + bestSpike;
        }

        static Optional<Entry> parse(String line) {
            String[] parts = line.split("\t");
            if (parts.length < 5) {
                return Optional.empty();
            }
            try {
                return Optional.of(new Entry(
                        UUID.fromString(parts[0]),
                        parts[1],
                        Integer.parseInt(parts[2]),
                        Integer.parseInt(parts[3]),
                        Integer.parseInt(parts[4])));
            } catch (IllegalArgumentException e) {
                return Optional.empty();
            }
        }

        /** This player's numbers together with numbers kept elsewhere (loaded later). */
        Entry with(Entry other) {
            return new Entry(id, name, wins + other.wins, games + other.games, Math.max(bestSpike, other.bestSpike));
        }
    }

    static final Comparator<Entry> BY_WINS = Comparator.comparingInt(Entry::wins)
            .reversed()
            .thenComparingInt(Entry::games)
            .thenComparing(Entry::name);

    static final Comparator<Entry> BY_SPIKE =
            Comparator.comparingInt(Entry::bestSpike).reversed().thenComparing(Entry::name);

    private final Map<UUID, Entry> entries = new HashMap<>();

    /**
     * Adds what was saved. Numbers recorded before the file was read (right after a start) are added
     * to the saved ones, not lost.
     */
    void merge(List<String> lines) {
        for (String line : lines) {
            Entry.parse(line).ifPresent(saved -> entries.merge(saved.id(), saved, (now, old) -> now.with(old)));
        }
    }

    List<String> lines() {
        List<String> lines = new ArrayList<>();
        for (Entry entry : entries.values().stream().sorted(BY_WINS).toList()) {
            lines.add(entry.line());
        }
        return lines;
    }

    /**
     * After a match. Wins and games count only against other players ({@code counted}); the fastest
     * spike counts everywhere, a bot cannot make a spike faster.
     */
    Entry played(UUID id, String name, boolean counted, boolean won, int spikeKmh) {
        Entry old = entries.getOrDefault(id, new Entry(id, name, 0, 0, 0));
        Entry entry = new Entry(
                id,
                name,
                old.wins() + (counted && won ? 1 : 0),
                old.games() + (counted ? 1 : 0),
                Math.max(old.bestSpike(), spikeKmh));
        if (entry.games() > 0 || entry.bestSpike() > 0) {
            entries.put(id, entry);
        }
        return entry;
    }

    Optional<Entry> of(UUID id) {
        return Optional.ofNullable(entries.get(id));
    }

    List<Entry> topWins(int count) {
        return entries.values().stream()
                .filter(entry -> entry.wins() > 0)
                .sorted(BY_WINS)
                .limit(count)
                .toList();
    }

    List<Entry> topSpikes(int count) {
        return entries.values().stream()
                .filter(entry -> entry.bestSpike() > 0)
                .sorted(BY_SPIKE)
                .limit(count)
                .toList();
    }

    /** Place on the wins board, from 1; empty without a win. */
    Optional<Integer> placeByWins(UUID id) {
        Entry entry = entries.get(id);
        if (entry == null || entry.wins() == 0) {
            return Optional.empty();
        }
        long better = entries.values().stream()
                .filter(other -> BY_WINS.compare(other, entry) < 0)
                .count();
        return Optional.of((int) better + 1);
    }
}
