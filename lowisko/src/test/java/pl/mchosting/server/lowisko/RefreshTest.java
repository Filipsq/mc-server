package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** An open shop follows the shells without getting in the way of clicks. */
final class RefreshTest {

    private static Refresh shop(long shells, long... prices) {
        Refresh refresh = new Refresh();
        refresh.paint(shells, Window.purse(shells), 0);
        for (long price : prices) {
            refresh.price(price);
        }
        return refresh;
    }

    private static Refresh.Answer look(Refresh refresh, long shells, int tick) {
        return refresh.look(shells, Window.purse(shells), tick);
    }

    @Test
    void theButtonTurnsGreenAtOnceWhenThereIsEnough() {
        Refresh refresh = shop(990, 200, 1_000, 5_000);
        assertEquals(Refresh.Answer.NOTHING, look(refresh, 999, Refresh.LOOK));
        assertEquals(Refresh.Answer.ENOUGH, look(refresh, 1_000, Refresh.LOOK));
        // Also right after a click: nobody has to wait for it.
        refresh.click(Refresh.LOOK);
        assertEquals(Refresh.Answer.ENOUGH, look(refresh, 1_003, Refresh.LOOK));
        refresh.paint(1_003, Window.purse(1_003), Refresh.LOOK);
        refresh.price(1_000);
        assertEquals(Refresh.Answer.NOTHING, look(refresh, 1_010, 2 * Refresh.LOOK));
    }

    @Test
    void itTurnsGreyAgainWithoutASound() {
        assertEquals(Refresh.Answer.PAINT, look(shop(1_200, 1_000), 700, Refresh.LOOK));
    }

    @Test
    void aNumberAloneIsPaintedNowAndThenAndNeverRightAfterAClick() {
        Refresh refresh = shop(100, 1_000);
        assertEquals(Refresh.Answer.NOTHING, look(refresh, 105, Refresh.CALM - 1));
        assertEquals(Refresh.Answer.PAINT, look(refresh, 105, Refresh.CALM));
        refresh.click(Refresh.CALM);
        assertEquals(Refresh.Answer.NOTHING, look(refresh, 106, Refresh.CALM + Refresh.CLICKED - 1));
        assertEquals(Refresh.Answer.PAINT, look(refresh, 106, Refresh.CALM + Refresh.CLICKED));
    }

    @Test
    void theSameWordsNeedNoNewPicture() {
        Refresh rich = shop(2_210_000);
        assertEquals(Refresh.Answer.NOTHING, look(rich, 2_210_000, 10_000));
        assertEquals(Refresh.Answer.NOTHING, look(rich, 2_299_999, 10_000));
        assertEquals(Refresh.Answer.PAINT, look(rich, 2_300_000, 10_000));
        // Nothing but a price can change a window without numbers.
        Refresh plain = new Refresh();
        plain.paint(5, "", 0);
        assertEquals(Refresh.Answer.NOTHING, plain.look(9_000, "", 10_000));
    }

    /** The clicks that get lost while a new picture is on its way: at most one moment in three seconds. */
    @Test
    void somebodyWhoEarnsAllTheTimeCanStillClick() {
        Refresh refresh = new Refresh();
        int painted = 0;
        for (int tick = 0; tick < 20 * 60; tick += Refresh.LOOK) {
            long shells = 100 + tick;
            if (tick == 0 || look(refresh, shells, tick) != Refresh.Answer.NOTHING) {
                refresh.paint(shells, Window.purse(shells), tick);
                painted++;
            }
        }
        assertTrue(painted <= 20, "painted " + painted + " times in a minute");
    }
}
