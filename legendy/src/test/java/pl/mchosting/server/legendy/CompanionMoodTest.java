package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.act.Gesture;

class CompanionMoodTest {
    private static CompanionMood mood(CompanionMood.Company company, long seed) {
        return new CompanionMood(CombatData.gestures().of(15), company, new Random(seed));
    }

    @Test
    void itWaitsAWhileThenDoesSomethingAndWaitsAgain() {
        for (long seed = 0; seed < 50; seed++) {
            var company = new CompanionMood.Company();
            var mood = mood(company, seed);
            int ticks = 0;
            while (!mood.tick(true)) ticks++;
            assertTrue(ticks >= CompanionMood.SOON - 1 && ticks <= CompanionMood.LATER, "after " + ticks);
            Gesture first = mood.gesture();
            while (mood.gesture() != null) {
                company.tick();
                mood.tick(true);
            }
            int rest = 0;
            while (!mood.tick(true)) rest++;
            assertTrue(rest >= CompanionMood.LEAST - 1 && rest <= CompanionMood.MOST, "after " + rest);
            assertNotSame(first, mood.gesture(), "not the same twice");
        }
    }

    @Test
    void walkingOffEndsItGently() {
        var mood = mood(new CompanionMood.Company(), 3);
        while (!mood.tick(true)) {}
        for (int i = 0; i < 20; i++) mood.tick(true);
        assertEquals(1, mood.share());
        double before = 1;
        int ticks = 0;
        while (mood.gesture() != null) {
            mood.tick(false);
            assertTrue(before - mood.share() < .3, "a jump from " + before + " to " + mood.share());
            assertFalse(mood.busy());
            before = mood.share();
            ticks++;
        }
        assertTrue(ticks <= CompanionMood.GOES + 1, "gone after " + ticks);
        for (int i = 0; i < 1000; i++) assertFalse(mood.tick(false), "nothing while it walks");
    }

    @Test
    void oneTeamDoesNotBeginAllAtOnce() {
        var company = new CompanionMood.Company();
        var team = List.of(mood(company, 1), mood(company, 2), mood(company, 3));
        int last = -1000;
        for (int tick = 0; tick < 6000; tick++) {
            company.tick();
            for (var mood : team)
                if (mood.tick(true)) {
                    assertTrue(tick - last >= CompanionMood.APART - 1, "after " + (tick - last));
                    last = tick;
                }
        }
        assertTrue(last > 0);
    }

    @Test
    void whatIsItsOwnComesMoreOftenThanWhatAnybodyDoes() {
        var company = new CompanionMood.Company();
        // A golem has two gestures of its own and a plain one.
        var mood = new CompanionMood(CombatData.gestures().of(24), company, new Random(5));
        int own = 0, plain = 0;
        for (int tick = 0; tick < 200_000; tick++) {
            company.tick();
            if (mood.tick(true))
                if (mood.gesture().plain()) plain++;
                else own++;
        }
        assertTrue(plain > 0 && own > 3 * plain, own + " of its own, " + plain + " plain");
    }

    @Test
    void anAttackEndsItAtOnce() {
        var mood = mood(new CompanionMood.Company(), 3);
        while (!mood.tick(true)) {}
        mood.stop();
        assertNull(mood.gesture());
        assertEquals(0, mood.share());
    }
}
