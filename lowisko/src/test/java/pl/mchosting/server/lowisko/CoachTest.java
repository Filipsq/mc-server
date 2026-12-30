package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** What the picture of the space bar tells somebody who holds a fish for the first time. */
final class CoachTest {

    private static Reel reel(long seed) {
        return new Reel(
                Rarity.ZWYKLA.fight,
                FightLevel.SREDNI,
                Grip.of(FightLevel.SREDNI.field),
                false,
                true,
                Power.BRAK,
                new Random(seed));
    }

    /** Nothing has begun yet: one press begins it, and nobody says that it has to stay down. */
    @Test
    void theFirstPressIsAClick() {
        Coach coach = new Coach();
        for (int now = 0; now < 40; now++) {
            assertEquals(Gestures.Kind.TAP, coach.says(reel(1), true, now % 2 == 0, now));
        }
    }

    /** Whoever always does what the picture says wins, and it does not change its mind faster than a hand can follow. */
    @Test
    void whoFollowsThePictureCatchesTheFish() {
        for (int seed = 0; seed < 60; seed++) {
            Reel reel = reel(seed);
            Coach coach = new Coach();
            Set<Gestures.Kind> seen = EnumSet.noneOf(Gestures.Kind.class);
            boolean lifts = false;
            boolean wants = true;
            int since = 0;
            int now = 0;
            while (reel.state() == Reel.State.FIGHTING) {
                Gestures.Kind kind = coach.says(reel, !reel.begun(), lifts, now);
                seen.add(kind);
                boolean next = kind != Gestures.Kind.RELEASE && kind != Gestures.Kind.RELEASED;
                assertEquals(kind == Gestures.Kind.HELD || kind == Gestures.Kind.RELEASE, reel.begun() && lifts);
                if (next != wants) {
                    assertTrue(now <= 12 || now - since >= 9, "after " + (now - since) + " ticks");
                    wants = next;
                    since = now;
                }
                // A beginner needs a third of a second for it.
                if (now - since >= 6) {
                    lifts = wants;
                }
                reel.tick(lifts);
                assertTrue(++now < 2000);
            }
            assertEquals(Reel.State.CAUGHT, reel.state(), "seed " + seed + " after " + now);
            assertTrue(seen.size() >= 4, seen.toString());
        }
    }
}
