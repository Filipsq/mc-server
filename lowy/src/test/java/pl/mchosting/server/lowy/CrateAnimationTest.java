package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class CrateAnimationTest {

    @Test
    void chestFallsAndLands() {
        assertTrue(CrateAnimation.body(0).lift() > 2.5f);
        assertEquals(0f, CrateAnimation.body(CrateAnimation.LAND).lift(), 1e-6);
        assertTrue(CrateAnimation.body(CrateAnimation.LAND).scaleY() < 0.8f, "squashed on landing");
    }

    @Test
    void lidStaysShutUntilTheSlamThenOpensWide() {
        for (int tick = 0; tick < CrateAnimation.CROUCH; tick++) {
            assertTrue(CrateAnimation.body(tick).lid() < 10f, "only rattles at tick " + tick);
        }
        for (int tick = CrateAnimation.CROUCH; tick < CrateAnimation.SLAM; tick++) {
            assertEquals(0f, CrateAnimation.body(tick).lid(), 1e-6);
        }
        assertTrue(CrateAnimation.body(CrateAnimation.SLAM).lid() > 110f, "slams past open");
        assertEquals(100f, CrateAnimation.body(CrateAnimation.FADE - 1).lid(), 0.01);
    }

    @Test
    void squashKeepsTheVolume() {
        for (int tick = 0; tick < CrateAnimation.END; tick++) {
            CrateAnimation.Body body = CrateAnimation.body(tick);
            float volume = body.scaleX() * body.scaleX() * body.scaleY();
            assertEquals(1f, volume, 0.01, "tick " + tick);
        }
    }

    @Test
    void chestFreezesAfterTheSlam() {
        CrateAnimation.Body first = CrateAnimation.body(CrateAnimation.SLAM);
        for (int tick = CrateAnimation.SLAM; tick < CrateAnimation.UNFREEZE; tick++) {
            assertEquals(first, CrateAnimation.body(tick));
        }
    }

    @Test
    void springsUpBeforeTheSlam() {
        CrateAnimation.Body peak = CrateAnimation.body(CrateAnimation.PEAK);
        assertTrue(peak.lift() > 0.5f);
        assertTrue(peak.scaleY() > 1.3f, "stretched tall");
        assertTrue(CrateAnimation.body(CrateAnimation.JUMP - 1).scaleY() < 0.75f, "crouched first");
    }

    @Test
    void wobbleSpeedsUp() {
        List<Integer> knocks = new ArrayList<>();
        for (int tick = 0; tick < CrateAnimation.END; tick++) {
            if (CrateAnimation.knock(tick)) {
                knocks.add(tick);
            }
        }
        assertTrue(knocks.size() >= 8, "knocks: " + knocks);
        int firstGap = knocks.get(1) - knocks.get(0);
        int lastGap = knocks.getLast() - knocks.get(knocks.size() - 2);
        assertTrue(lastGap < firstGap, "knocks: " + knocks);
        assertTrue(CrateAnimation.knockPitch(CrateAnimation.CROUCH - 1)
                > CrateAnimation.knockPitch(CrateAnimation.SHAKE + 1));
    }

    @Test
    void ringRunsOutOnTheSlamAndGoes() {
        assertEquals(0f, CrateAnimation.ring(CrateAnimation.SLAM - 1));
        float last = 0;
        int tick = CrateAnimation.SLAM;
        while (CrateAnimation.ring(tick) > 0) {
            assertTrue(CrateAnimation.ring(tick) > last);
            last = CrateAnimation.ring(tick);
            tick++;
        }
        assertTrue(last > 5f);
        assertTrue(tick < CrateAnimation.REVEAL + 10);
    }

    @Test
    void starsFlyOutThenPop() {
        int count = CrateAnimation.Tier.EPICKA.stars();
        for (int i = 0; i < count; i++) {
            assertEquals(
                    0f, CrateAnimation.star(i, count, CrateAnimation.STARS - 1).size());
            CrateAnimation.Star flying = CrateAnimation.star(i, count, CrateAnimation.popTick(i) - 1);
            assertTrue(Math.hypot(flying.x(), flying.z()) > 1, "star " + i + " flew out");
            assertTrue(flying.y() > 1);
            assertTrue(CrateAnimation.star(i, count, CrateAnimation.popTick(i)).size() > flying.size(), "swells");
            assertEquals(
                    0f,
                    CrateAnimation.star(i, count, CrateAnimation.popTick(i) + 3).size());
        }
    }

    @Test
    void rewardRisesAfterTheSlam() {
        assertEquals(0f, CrateAnimation.reward(CrateAnimation.REVEAL - 1).size());
        CrateAnimation.Reward up = CrateAnimation.reward(CrateAnimation.REVEAL + 20);
        assertTrue(up.lift() > 1.3f);
        assertEquals(1f, up.size(), 0.01);
        assertTrue(CrateAnimation.REVEAL > CrateAnimation.SLAM);
    }

    @Test
    void everythingIsGoneAtTheEnd() {
        assertEquals(0f, CrateAnimation.body(CrateAnimation.END).size());
        assertEquals(0f, CrateAnimation.rays(CrateAnimation.END));
        assertEquals(0f, CrateAnimation.reward(CrateAnimation.END).size());
        assertEquals(1f, CrateAnimation.body(CrateAnimation.FADE - 1).size());
    }

    @Test
    void rarerRewardsShineMore() {
        assertEquals(CrateAnimation.Tier.ZWYKLA, CrateAnimation.Tier.of(0.3));
        assertEquals(CrateAnimation.Tier.RZADKA, CrateAnimation.Tier.of(0.05));
        assertEquals(CrateAnimation.Tier.EPICKA, CrateAnimation.Tier.of(0.001));
        assertTrue(CrateAnimation.Tier.EPICKA.stars() > CrateAnimation.Tier.ZWYKLA.stars());
    }
}
