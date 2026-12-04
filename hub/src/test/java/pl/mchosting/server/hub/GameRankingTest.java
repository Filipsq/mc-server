package pl.mchosting.server.hub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class GameRankingTest {

    private static final GameRatings.Summary NEUTRAL_RATING = new GameRatings.Summary(0, 0);
    private static final GameRatings.Summary HIGH_RATING = new GameRatings.Summary(5, 0);
    private static final GameRatings.Summary LOW_RATING = new GameRatings.Summary(1, 4);

    private static GameRanking.Candidate tile(String key, boolean open, int players) {
        return new GameRanking.Candidate(key, open, players, NEUTRAL_RATING, 1, Optional.empty(), 0);
    }

    private static List<String> keys(List<GameRanking.Candidate> ordered) {
        return ordered.stream().map(GameRanking.Candidate::key).toList();
    }

    @Test
    void closedGamesComeLastExceptInWszystkie() {
        GameRanking.Candidate closedPopular =
                new GameRanking.Candidate("closed", false, 99, HIGH_RATING, 0, Optional.of(GameRatings.Vote.LIKE), 3);
        GameRanking.Candidate openQuiet = tile("open", true, 0);

        List<GameRanking.Candidate> input = List.of(closedPopular, openQuiet);

        assertEquals(List.of("open", "closed"), keys(GameRanking.order(input, GameRanking.Tab.POLECANE)));
        assertEquals(List.of("open", "closed"), keys(GameRanking.order(input, GameRanking.Tab.POPULARNE)));
        assertEquals(List.of("closed", "open"), keys(GameRanking.order(input, GameRanking.Tab.WSZYSTKIE)));
    }

    @Test
    void wszystkieKeepsInputOrder() {
        List<GameRanking.Candidate> input =
                List.of(tile("third", false, 100), tile("first", true, 1), tile("second", true, 50));

        assertEquals(List.of("third", "first", "second"), keys(GameRanking.order(input, GameRanking.Tab.WSZYSTKIE)));
    }

    @Test
    void popularneOrdersByPlayersThenRating() {
        GameRanking.Candidate mostPlayers =
                new GameRanking.Candidate("most", true, 12, LOW_RATING, 0, Optional.empty(), 0);
        GameRanking.Candidate tiedBetterRated =
                new GameRanking.Candidate("better", true, 5, HIGH_RATING, 0, Optional.empty(), 0);
        GameRanking.Candidate tiedWorseRated =
                new GameRanking.Candidate("worse", true, 5, LOW_RATING, 0, Optional.empty(), 0);

        List<GameRanking.Candidate> ordered =
                GameRanking.order(List.of(tiedWorseRated, mostPlayers, tiedBetterRated), GameRanking.Tab.POPULARNE);

        assertEquals(List.of("most", "better", "worse"), keys(ordered));
    }

    @Test
    void polecanePrefersLikesFriendsAndNewGames() {
        GameRanking.Candidate liked =
                new GameRanking.Candidate("liked", true, 4, NEUTRAL_RATING, 2, Optional.of(GameRatings.Vote.LIKE), 0);
        GameRanking.Candidate neutral =
                new GameRanking.Candidate("neutral", true, 4, NEUTRAL_RATING, 2, Optional.empty(), 0);
        GameRanking.Candidate disliked = new GameRanking.Candidate(
                "disliked", true, 4, NEUTRAL_RATING, 2, Optional.of(GameRatings.Vote.DISLIKE), 0);
        assertEquals(
                List.of("liked", "neutral", "disliked"),
                keys(GameRanking.order(List.of(disliked, neutral, liked), GameRanking.Tab.POLECANE)));

        GameRanking.Candidate withFriend =
                new GameRanking.Candidate("with_friend", true, 4, NEUTRAL_RATING, 2, Optional.empty(), 1);
        GameRanking.Candidate solo = new GameRanking.Candidate("solo", true, 4, NEUTRAL_RATING, 2, Optional.empty(), 0);
        assertEquals(
                List.of("with_friend", "solo"),
                keys(GameRanking.order(List.of(solo, withFriend), GameRanking.Tab.POLECANE)));

        GameRanking.Candidate unplayed =
                new GameRanking.Candidate("unplayed", true, 4, NEUTRAL_RATING, 0, Optional.empty(), 0);
        GameRanking.Candidate playedOnce =
                new GameRanking.Candidate("played_once", true, 4, NEUTRAL_RATING, 1, Optional.empty(), 0);
        assertEquals(
                List.of("unplayed", "played_once"),
                keys(GameRanking.order(List.of(playedOnce, unplayed), GameRanking.Tab.POLECANE)));
    }

    @Test
    void ratingPointsUseNeutralDefaultBelowTrustedVotes() {
        GameRanking.Candidate fewVotes = new GameRanking.Candidate(
                "few", true, 0, new GameRatings.Summary(GameRanking.TRUSTED_VOTES - 1, 0), 0, Optional.empty(), 0);
        GameRanking.Candidate allLikes = new GameRanking.Candidate(
                "all_likes", true, 0, new GameRatings.Summary(GameRanking.TRUSTED_VOTES, 0), 0, Optional.empty(), 0);
        GameRanking.Candidate allDislikes = new GameRanking.Candidate(
                "all_dislikes", true, 0, new GameRatings.Summary(0, GameRanking.TRUSTED_VOTES), 0, Optional.empty(), 0);

        assertEquals(15.0, GameRanking.ratingPoints(fewVotes), 1e-9);
        assertEquals(30.0, GameRanking.ratingPoints(allLikes), 1e-9);
        assertEquals(0.0, GameRanking.ratingPoints(allDislikes), 1e-9);
        assertTrue(GameRanking.score(allLikes) > GameRanking.score(allDislikes));
    }
}
