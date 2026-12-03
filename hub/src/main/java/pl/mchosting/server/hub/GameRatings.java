package pl.mchosting.server.hub;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Likes and dislikes of games, one vote per player and game (a new vote replaces the old one).
 * Saved as text lines {@code <game> <player uuid> like|dislike}. Not thread-safe: main thread only.
 */
final class GameRatings {

    enum Vote {
        LIKE,
        DISLIKE
    }

    /** Votes of one game. */
    record Summary(int likes, int dislikes) {

        int votes() {
            return likes + dislikes;
        }

        /** Share of likes, 0–100, empty if nobody voted yet. */
        OptionalInt likePercent() {
            int votes = votes();
            return votes == 0 ? OptionalInt.empty() : OptionalInt.of((int) Math.round(likes * 100.0 / votes));
        }
    }

    private static final Pattern GAME_ID = Pattern.compile("[a-z0-9_]{1,32}");

    private final Map<String, Map<UUID, Vote>> votes = new HashMap<>();

    Optional<Vote> voteOf(String gameId, UUID playerId) {
        return Optional.ofNullable(votes.getOrDefault(gameId, Map.of()).get(playerId));
    }

    /** Records the vote. Returns false if the player already voted the same way. */
    boolean vote(String gameId, UUID playerId, Vote vote) {
        if (!GAME_ID.matcher(gameId).matches()) {
            throw new IllegalArgumentException("bad game id " + gameId);
        }
        return votes.computeIfAbsent(gameId, id -> new HashMap<>()).put(playerId, vote) != vote;
    }

    Summary summary(String gameId) {
        int likes = 0;
        int dislikes = 0;
        for (Vote vote : votes.getOrDefault(gameId, Map.of()).values()) {
            if (vote == Vote.LIKE) {
                likes++;
            } else {
                dislikes++;
            }
        }
        return new Summary(likes, dislikes);
    }

    List<String> encode() {
        List<String> lines = new ArrayList<>();
        votes.forEach((gameId, byPlayer) -> byPlayer.forEach((playerId, vote) ->
                lines.add(gameId + " " + playerId + " " + vote.name().toLowerCase(Locale.ROOT))));
        lines.sort(null);
        return lines;
    }

    /** Replaces all votes with the saved lines. Broken lines are skipped and counted. */
    int load(List<String> lines) {
        votes.clear();
        return add(lines);
    }

    /** Adds the saved lines on top of the current votes. Broken lines are skipped and counted. */
    int add(List<String> lines) {
        int broken = 0;
        for (String line : lines) {
            if (line.isBlank()) {
                continue;
            }
            String[] parts = line.trim().split(" ");
            try {
                if (parts.length != 3) {
                    throw new IllegalArgumentException(line);
                }
                vote(parts[0], UUID.fromString(parts[1]), Vote.valueOf(parts[2].toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException e) {
                broken++;
            }
        }
        return broken;
    }
}
