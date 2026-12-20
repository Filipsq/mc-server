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

    /** Ranking points of a player before the first ranked match. */
    static final int START_RATING = 1000;
    /** The most points one ranked match can move. */
    static final int K = 32;

    /** Leagues by ranking points, lowest first. */
    enum League {
        BRAZ("Brąz", 0, "#c8834b"),
        SREBRO("Srebro", 1100, "#c9d1d9"),
        ZLOTO("Złoto", 1250, "#ffcf3f"),
        DIAMENT("Diament", 1400, "#5fe0ff"),
        MISTRZ("Mistrz", 1600, "#c86bff");

        private final String displayName;
        private final int from;
        private final String color;

        League(String displayName, int from, String color) {
            this.displayName = displayName;
            this.from = from;
            this.color = color;
        }

        String displayName() {
            return displayName;
        }

        int from() {
            return from;
        }

        String color() {
            return color;
        }

        static League of(int rating) {
            League league = BRAZ;
            for (League next : values()) {
                if (rating >= next.from) {
                    league = next;
                }
            }
            return league;
        }
    }

    /**
     * One player: name for the boards, wins and games against players, fastest spike in km/h, and
     * ranking points with the number of ranked matches.
     */
    record Entry(UUID id, String name, int wins, int games, int bestSpike, int rating, int rankedGames) {

        Entry(UUID id, String name) {
            this(id, name, 0, 0, 0, START_RATING, 0);
        }

        League league() {
            return League.of(rating);
        }

        String line() {
            return id + "\t" + name + "\t" + wins + "\t" + games + "\t" + bestSpike + "\t" + rating + "\t"
                    + rankedGames;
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
                        Integer.parseInt(parts[4]),
                        parts.length > 5 ? Integer.parseInt(parts[5]) : START_RATING,
                        parts.length > 6 ? Integer.parseInt(parts[6]) : 0));
            } catch (IllegalArgumentException e) {
                return Optional.empty();
            }
        }

        /** This player's numbers together with numbers kept elsewhere (loaded later). */
        Entry with(Entry other) {
            return new Entry(
                    id,
                    name,
                    wins + other.wins,
                    games + other.games,
                    Math.max(bestSpike, other.bestSpike),
                    Math.max(0, rating + other.rating - START_RATING),
                    rankedGames + other.rankedGames);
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
        Entry old = entries.getOrDefault(id, new Entry(id, name));
        Entry entry = new Entry(
                id,
                name,
                old.wins() + (counted && won ? 1 : 0),
                old.games() + (counted ? 1 : 0),
                Math.max(old.bestSpike(), spikeKmh),
                old.rating(),
                old.rankedGames());
        if (entry.games() > 0 || entry.bestSpike() > 0 || entry.rankedGames() > 0) {
            entries.put(id, entry);
        }
        return entry;
    }

    /** What a ranked match changed for both players. */
    record RankedResult(Entry winner, int winnerChange, Entry loser, int loserChange) {}

    /**
     * Points a player gets (or loses, below zero) for a ranked match: more for beating a stronger
     * player, fewer for beating a weaker one (Elo). Always at least one point either way.
     */
    static int ratingChange(int own, int other, boolean won) {
        double expected = 1.0 / (1.0 + Math.pow(10, (other - own) / 400.0));
        long change = Math.round(K * ((won ? 1.0 : 0.0) - expected));
        if (won) {
            return (int) Math.max(1, change);
        }
        return (int) Math.min(-1, change);
    }

    /**
     * A ranked match ended (a walkover too: leaving a ranked match loses it). With {@code
     * winnerGains} false (a walkover before a real match was played) only the loser's rating moves:
     * two accounts cannot climb the ladder by leaving at once, and leaving still costs points.
     */
    RankedResult ranked(UUID winnerId, String winnerName, UUID loserId, String loserName, boolean winnerGains) {
        Entry winner = entries.getOrDefault(winnerId, new Entry(winnerId, winnerName));
        Entry loser = entries.getOrDefault(loserId, new Entry(loserId, loserName));
        int up = winnerGains ? ratingChange(winner.rating(), loser.rating(), true) : 0;
        int down = Math.max(-loser.rating(), ratingChange(loser.rating(), winner.rating(), false));
        Entry newWinner = new Entry(
                winnerId,
                winnerName,
                winner.wins(),
                winner.games(),
                winner.bestSpike(),
                winner.rating() + up,
                winner.rankedGames() + 1);
        Entry newLoser = new Entry(
                loserId,
                loserName,
                loser.wins(),
                loser.games(),
                loser.bestSpike(),
                loser.rating() + down,
                loser.rankedGames() + 1);
        entries.put(winnerId, newWinner);
        entries.put(loserId, newLoser);
        return new RankedResult(newWinner, up, newLoser, down);
    }

    List<Entry> topRating(int count) {
        return entries.values().stream()
                .filter(entry -> entry.rankedGames() > 0)
                .sorted(Comparator.comparingInt(Entry::rating).reversed().thenComparing(Entry::name))
                .limit(count)
                .toList();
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
