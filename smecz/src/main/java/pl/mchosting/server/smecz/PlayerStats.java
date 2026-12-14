package pl.mchosting.server.smecz;

import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** What one player did in a match, for the summary and the MVP. */
final class PlayerStats {

    private int assists;
    private int combos;
    private int perfects;

    void assist() {
        assists++;
    }

    void combo() {
        combos++;
    }

    void perfect() {
        perfects++;
    }

    int assists() {
        return assists;
    }

    int combos() {
        return combos;
    }

    int perfects() {
        return perfects;
    }

    private int points;
    private int hits;
    private int spikes;
    private int aces;
    private int bestKmh;
    private int blocks;
    private int bestSpike;

    void hit(ShotKind kind, int kmh) {
        hits++;
        if (kind == ShotKind.SPIKE || kind == ShotKind.QUICK) {
            spikes++;
            bestSpike = Math.max(bestSpike, kmh);
        } else if (kind == ShotKind.BLOCK) {
            blocks++;
        }
        bestKmh = Math.max(bestKmh, kmh);
    }

    void scored(boolean ace) {
        points++;
        if (ace) {
            aces++;
        }
    }

    int points() {
        return points;
    }

    int hits() {
        return hits;
    }

    int spikes() {
        return spikes;
    }

    int aces() {
        return aces;
    }

    int blocks() {
        return blocks;
    }

    /** The fastest spike, for the leaderboard (serves do not count). */
    int bestSpike() {
        return bestSpike;
    }

    int bestKmh() {
        return bestKmh;
    }

    /** Points first, then assists, touches, then spikes. Nobody is MVP of a match without a single touch. */
    static Optional<UUID> mvp(Map<UUID, PlayerStats> stats) {
        return stats.entrySet().stream()
                .filter(entry -> entry.getValue().hits > 0)
                .max(Comparator.<Map.Entry<UUID, PlayerStats>>comparingInt(entry -> entry.getValue().points)
                        .thenComparingInt(entry -> entry.getValue().assists)
                        .thenComparingInt(entry -> entry.getValue().hits)
                        .thenComparingInt(entry -> entry.getValue().spikes))
                .map(Map.Entry::getKey);
    }
}
