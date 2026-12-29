package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CallsTest {

    /** Lines in the chat and horns in one hour, for somebody at one place. */
    private static int[] hour(double away, int points, boolean busy) {
        Tide tide = new Tide();
        Herald herald = new Herald();
        boolean called = false;
        int[] heard = new int[2];
        for (long second = 1_798_500_000L / 3600 * 3600 + 600; heard.length > 0; second++) {
            if (second % 3600 == 600 && second > 1_798_500_000L / 3600 * 3600 + 600) {
                return heard;
            }
            count(heard, Calls.lewiatan(tide.turn(second), away, busy));
            Herald.Word word = herald.turn(Almanac.next(second), second);
            count(heard, Calls.event(word, called, points, busy));
            called = word == Herald.Word.CALLS || called && word == Herald.Word.NOTHING;
        }
        return heard;
    }

    private static void count(int[] heard, Calls loud) {
        heard[0] += loud == Calls.NOTHING ? 0 : 1;
        heard[1] += loud == Calls.LOUD ? 1 : 0;
    }

    @Test
    void aCalmHourHasFourCalls() {
        int[] heard = hour(480, 0, false);
        assertEquals(4, heard[0]);
        assertEquals(4, heard[1]);
    }

    @Test
    void whoTakesPartHearsMore() {
        // Lewiatan comes up beside them twice, and two events end.
        assertEquals(8, hour(100, 5, false)[0]);
    }

    @Test
    void noHornInTheMiddleOfAFight() {
        assertEquals(4, hour(480, 0, true)[0]);
        assertEquals(0, hour(480, 0, true)[1]);
    }

    @Test
    void whoComesInTheMiddleOfAnEventIsTold() {
        assertEquals(Calls.LOUD, Calls.event(Herald.Word.BEGINS, false, 0, false));
        assertEquals(Calls.NOTHING, Calls.event(Herald.Word.BEGINS, true, 0, false));
    }
}
