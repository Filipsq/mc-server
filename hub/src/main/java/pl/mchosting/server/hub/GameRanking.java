package pl.mchosting.server.hub;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Orders game tiles for the tabs of the game menu. "Polecane" mixes what the player likes, where
 * their friends play, how others rate the game and how many play it now; games that cannot be
 * played yet always come last.
 */
final class GameRanking {

    /** Ratings from fewer votes than this are not trusted yet and count as an average game. */
    static final int TRUSTED_VOTES = 5;

    /**
     * What the ranking knows about one tile.
     *
     * @param key tile id, unique in the list
     * @param open whether the game can be joined now
     * @param players players in the game now
     * @param rating votes of all players
     * @param myGames how many times this player played it
     * @param myVote this player's own vote
     * @param friendsPlaying friends of this player in the game now
     */
    record Candidate(
            String key,
            boolean open,
            int players,
            GameRatings.Summary rating,
            long myGames,
            Optional<GameRatings.Vote> myVote,
            int friendsPlaying) {

        Candidate {
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(rating, "rating");
            Objects.requireNonNull(myVote, "myVote");
        }
    }

    enum Tab {
        POLECANE("Polecane dla Ciebie"),
        POPULARNE("Popularne teraz"),
        WSZYSTKIE("Wszystkie gry");

        private final String title;

        Tab(String title) {
            this.title = title;
        }

        String title() {
            return title;
        }
    }

    private GameRanking() {}

    /** The tiles in the order of {@code tab}. {@code WSZYSTKIE} keeps the given order. */
    static List<Candidate> order(List<Candidate> candidates, Tab tab) {
        Comparator<Candidate> openFirst = Comparator.comparing(candidate -> !candidate.open());
        Comparator<Candidate> order = switch (tab) {
            case POLECANE ->
                openFirst.thenComparing(
                        Comparator.comparingDouble(GameRanking::score).reversed());
            case POPULARNE ->
                openFirst
                        .thenComparing(
                                Comparator.comparingInt(Candidate::players).reversed())
                        .thenComparing(Comparator.comparingDouble(GameRanking::ratingPoints)
                                .reversed());
            case WSZYSTKIE -> (left, right) -> 0;
        };
        return candidates.stream().sorted(order).toList();
    }

    /** Higher is more recommended. */
    static double score(Candidate candidate) {
        double score = 0;
        // Friends are the strongest reason to pick a game, but a few are enough.
        score += 40.0 * Math.min(candidate.friendsPlaying(), 3);
        score += switch (candidate.myVote().orElse(null)) {
            case LIKE -> 30;
            case DISLIKE -> -50;
            case null -> 0;
        };
        // New games get a push so players discover them; played ones count a little per match.
        score += candidate.myGames() == 0 ? 15 : Math.min(candidate.myGames(), 20);
        score += ratingPoints(candidate);
        score += 8.0 * (Math.log(candidate.players() + 1.0) / Math.log(2));
        return score;
    }

    /** 0–30 points from the like percentage, 15 while there are too few votes. */
    static double ratingPoints(Candidate candidate) {
        GameRatings.Summary rating = candidate.rating();
        if (rating.votes() < TRUSTED_VOTES) {
            return 15;
        }
        return 0.3 * rating.likePercent().orElse(50);
    }
}
