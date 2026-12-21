package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

final class CompanionOrbitTest {
    @Test
    void twentyTwoCompanionsFlyLikeTheirModels() {
        int count = 0;
        for (int id = 0; id < Roster.NAMES.length; id++) if (CompanionOrbit.flies(id)) count++;
        assertEquals(22, count);
        assertTrue(CompanionOrbit.flies(5) && CompanionOrbit.flies(19) && !CompanionOrbit.flies(0));
    }

    @Test
    void walkersGoRoundButKeepTheMiddleOfTheViewClear() {
        double fx = 0, fz = 1;
        for (int total = 1; total <= 4; total++)
            for (int i = 0; i < total; i++) {
                boolean seenAhead = false, seenBehind = false;
                for (long frame = 0; frame < CompanionOrbit.WALK_TURN; frame++) {
                    double[] o = CompanionOrbit.offset(i, total, false, false, frame, fx, fz);
                    double r = Math.hypot(o[0], o[2]);
                    assertTrue(r > 2.5 && r < 7, "distance " + r);
                    assertEquals(0, o[1]);
                    double ahead = (o[0] * fx + o[2] * fz) / r;
                    if (ahead > Math.cos(CompanionOrbit.VIEW) + 1e-6) fail("walker in the middle of the view");
                    if (ahead > .5) seenAhead = true;
                    if (ahead < -.5) seenBehind = true;
                }
                assertTrue(seenAhead && seenBehind, "walker " + i + "/" + total + " goes all the way round");
            }
    }

    @Test
    void flyersCircleHighAndComeLowerInAFight() {
        for (long frame = 0; frame < 200; frame++) {
            double[] high = CompanionOrbit.offset(1, 3, true, false, frame, 1, 0);
            double[] low = CompanionOrbit.offset(1, 3, true, true, frame, 1, 0);
            assertTrue(high[1] >= CompanionOrbit.SOAR - .6);
            assertTrue(low[1] <= CompanionOrbit.LOW_FLIGHT + .6 && low[1] > 2);
            assertTrue(Math.hypot(high[0], high[2]) < CompanionOrbit.SKY + 1);
        }
    }
}
