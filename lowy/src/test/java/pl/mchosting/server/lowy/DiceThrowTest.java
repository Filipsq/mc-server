package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class DiceThrowTest {

    @Test
    void waitNeverGivesTheResultAway() {
        DiceThrow lucky = DiceThrow.of(new DiceRoll.Pair(6, 6), 3);
        DiceThrow unlucky = DiceThrow.of(new DiceRoll.Pair(6, 2), 3);
        for (double phase = 0; phase <= 1; phase += .01) {
            assertEquals(lucky.tension(phase), unlucky.tension(phase));
            for (int die = 0; die < 2; die++) assertEquals(lucky.way(die, phase), unlucky.way(die, phase));
        }
        assertTrue(lucky.tension(.8) > .5);
        assertEquals(0, lucky.tension(.95));
    }

    @Test
    void theSixLandsFirst() {
        DiceThrow plan = DiceThrow.of(new DiceRoll.Pair(2, 6), 4);
        assertTrue(plan.tense());
        assertTrue(plan.rest(1) < plan.rest(0));
        assertFalse(DiceThrow.of(new DiceRoll.Pair(2, 5), 4).tense());
        assertFalse(DiceThrow.of(new DiceRoll.Pair(6, 6), 0).tense());
    }

    @Test
    void diceGoFromTheHandToTheirPlace() {
        Point hand = new Point(0, 2, 0);
        Point ground = new Point(4, 0, 0);
        Point place = new Point(5, 1, 0);
        assertEquals(hand, DiceThrow.path(hand, ground, place, 0));
        assertEquals(0, DiceThrow.path(hand, ground, place, DiceThrow.BOUNCE).y(), 1e-9);
        Point end = DiceThrow.path(hand, ground, place, 1);
        assertEquals(place.x(), end.x(), 1e-9);
        assertEquals(place.y(), end.y(), 1e-9);
        DiceThrow plan = DiceThrow.of(new DiceRoll.Pair(1, 6), 5);
        assertEquals(0, plan.turnsLeft(0, 1));
        assertEquals(0, plan.turnsLeft(1, 1));
    }
}
