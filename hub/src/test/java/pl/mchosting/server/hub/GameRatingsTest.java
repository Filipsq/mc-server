package pl.mchosting.server.hub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class GameRatingsTest {

    private static UUID player(int n) {
        return new UUID(0L, n);
    }

    @Test
    void voteRecordsNewChangesAndIgnoresDuplicates() {
        GameRatings ratings = new GameRatings();
        UUID p1 = player(1);

        assertTrue(ratings.vote("lowy", p1, GameRatings.Vote.LIKE));
        assertFalse(ratings.vote("lowy", p1, GameRatings.Vote.LIKE));
        assertEquals(Optional.of(GameRatings.Vote.LIKE), ratings.voteOf("lowy", p1));

        assertTrue(ratings.vote("lowy", p1, GameRatings.Vote.DISLIKE));
        assertEquals(Optional.of(GameRatings.Vote.DISLIKE), ratings.voteOf("lowy", p1));
        assertEquals(new GameRatings.Summary(0, 1), ratings.summary("lowy"));
    }

    @Test
    void summaryCountsAndRoundsLikePercent() {
        GameRatings ratings = new GameRatings();

        assertEquals(new GameRatings.Summary(0, 0), ratings.summary("parkour"));
        assertEquals(OptionalInt.empty(), ratings.summary("parkour").likePercent());

        ratings.vote("parkour", player(1), GameRatings.Vote.LIKE);
        ratings.vote("parkour", player(2), GameRatings.Vote.DISLIKE);
        GameRatings.Summary even = ratings.summary("parkour");
        assertEquals(1, even.likes());
        assertEquals(1, even.dislikes());
        assertEquals(OptionalInt.of(50), even.likePercent());

        ratings.vote("parkour", player(3), GameRatings.Vote.LIKE);
        GameRatings.Summary twoToOne = ratings.summary("parkour");
        assertEquals(2, twoToOne.likes());
        assertEquals(1, twoToOne.dislikes());
        assertEquals(OptionalInt.of(67), twoToOne.likePercent());
    }

    @Test
    void voteRejectsInvalidGameIds() {
        GameRatings ratings = new GameRatings();
        UUID p1 = player(1);

        assertThrows(IllegalArgumentException.class, () -> ratings.vote("Lowy", p1, GameRatings.Vote.LIKE));
        assertThrows(IllegalArgumentException.class, () -> ratings.vote("lo wy", p1, GameRatings.Vote.LIKE));
        assertThrows(IllegalArgumentException.class, () -> ratings.vote("", p1, GameRatings.Vote.LIKE));
    }

    @Test
    void encodeAndLoadPreserveSummariesAndCountBrokenLines() {
        GameRatings original = new GameRatings();
        UUID p1 = player(1);
        UUID p2 = player(2);
        UUID p3 = player(3);
        original.vote("lowy", p1, GameRatings.Vote.LIKE);
        original.vote("lowy", p2, GameRatings.Vote.DISLIKE);
        original.vote("duels", p3, GameRatings.Vote.LIKE);

        List<String> encoded = original.encode();
        GameRatings reloaded = new GameRatings();
        assertEquals(0, reloaded.load(encoded));
        assertEquals(original.summary("lowy"), reloaded.summary("lowy"));
        assertEquals(original.summary("duels"), reloaded.summary("duels"));

        int broken = reloaded.load(List.of(
                "",
                "   ",
                "x",
                "lowy nie-uuid like",
                "lowy " + p1 + " meh",
                "lowy " + p1 + " like",
                "duels " + p2 + " dislike"));
        assertEquals(3, broken);
        assertEquals(new GameRatings.Summary(1, 0), reloaded.summary("lowy"));
        assertEquals(new GameRatings.Summary(0, 1), reloaded.summary("duels"));
    }

    @Test
    void loadClearsOldVotesWhileAddLayersOnTop() {
        GameRatings ratings = new GameRatings();
        UUID p1 = player(1);
        UUID p2 = player(2);
        ratings.vote("lowy", p1, GameRatings.Vote.LIKE);

        assertEquals(0, ratings.load(List.of("duels " + p2 + " like")));
        assertEquals(new GameRatings.Summary(0, 0), ratings.summary("lowy"));
        assertEquals(new GameRatings.Summary(1, 0), ratings.summary("duels"));

        assertEquals(0, ratings.add(List.of("duels " + p2 + " dislike", "lowy " + p1 + " like")));
        assertEquals(new GameRatings.Summary(0, 1), ratings.summary("duels"));
        assertEquals(new GameRatings.Summary(1, 0), ratings.summary("lowy"));
    }
}
