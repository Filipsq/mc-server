package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class LagTest {

    private static final AuraPattern.Offset HERE = new AuraPattern.Offset(0, 0, 0);

    private static Lag after(int ticks) {
        Lag lag = new Lag();
        for (int i = 0; i < ticks; i++) {
            lag.tick(new AuraPattern.Offset(0.2, 0, -0.1));
        }
        return lag;
    }

    private static void same(double x, double y, double z, AuraPattern.Offset at) {
        assertEquals(x, at.x(), 1e-9);
        assertEquals(y, at.y(), 1e-9);
        assertEquals(z, at.z(), 1e-9);
    }

    @Test
    void theOthersSeeARunnerWhereTheServerHadThemAMomentAgo() {
        same(-0.2, 0, 0.1, after(1).others(0));
        same(-0.6, 0, 0.3, after(3).others(0));
        same(-0.6, 0, 0.3, after(20).others(0));
    }

    @Test
    void theRunnerIsFurtherOnInTheirOwnGameTheLongerTheWayToIt() {
        same(0, 0, 0, after(20).own(0, 0));
        same(0.2, 0, -0.1, after(20).own(50, 0));
        same(0.5, 0, -0.25, after(20).own(125, 0));
        same(0.8, 0, -0.4, after(20).own(3000, 0));
    }

    @Test
    void aRingIsSentAheadOfARunnerSoThatTheyRunIntoItsMiddle() {
        same(0, 0, 0, after(20).others(Lag.AROUND));
        same(0.6, 0, -0.3, after(20).own(0, Lag.AROUND));
        same(0.7, 0, -0.35, after(20).own(25, Lag.AROUND));
        same(0.8, 0, -0.4, after(20).own(150, Lag.AROUND));
    }

    @Test
    void somebodyWhoStandsOrWasPutElsewhereIsWhereTheyAre() {
        Lag stopped = after(20);
        for (int i = 0; i < 3; i++) {
            stopped.tick(HERE);
        }
        same(0, 0, 0, stopped.others(0));
        same(0, 0, 0, stopped.own(100, 0));
        Lag gone = after(20);
        gone.jump();
        same(0, 0, 0, gone.others(0));
        same(0, 0, 0, gone.own(100, 0));
    }
}
