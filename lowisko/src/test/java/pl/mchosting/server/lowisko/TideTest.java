package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import java.util.EnumMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class TideTest {

    @Test
    void lewiatanComesEveryHalfHourAndIsAnnouncedBefore() {
        Tide tide = new Tide();
        Map<Tide.Turn, Integer> turns = new EnumMap<>(Tide.Turn.class);
        long midnight = 1_798_243_200L;
        long called = 0;
        for (long second = midnight + 1; second <= midnight + 3600; second++) {
            for (int tick = 0; tick < 20; tick++) {
                Tide.Turn turn = tide.turn(second);
                turns.merge(turn, 1, Integer::sum);
                if (turn == Tide.Turn.CALLS) called = second;
                if (turn == Tide.Turn.COMES) assertEquals(180, second - called);
            }
        }
        assertEquals(2, turns.get(Tide.Turn.CALLS));
        assertEquals(2, turns.get(Tide.Turn.SOON));
        assertEquals(2, turns.get(Tide.Turn.COMES));
        assertEquals(2, turns.get(Tide.Turn.GOES));
    }

    /** Whoever reads it after a fight reads what is still true. */
    @Test
    void theWordsKnowWhatTimeItIs() {
        long half = 1_798_243_200L;
        assertEquals("za 3 minuty", Tide.when(half - Tide.CALL));
        assertEquals("za 2 minuty", Tide.when(half - 115));
        assertEquals("za 40 sekund", Tide.when(half - 40));
        assertEquals("właśnie się wynurzył", Tide.when(half));
        assertEquals("właśnie się wynurzył", Tide.when(half + 25));
    }

    @Test
    void theWayIsTheOneOnTheMap() {
        assertEquals("na północ", Tide.way(0, -100));
        assertEquals("na południe", Tide.way(3, 100));
        assertEquals("na zachód", Tide.way(-100, 5));
        assertEquals("na północny zachód", Tide.way(-100, -90));
        assertEquals("na południowy wschód", Tide.way(80, 90));
    }
}
