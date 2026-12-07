package pl.mchosting.server.smecz;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ShotsTest {

    @Test
    void aimHitsTheFloorWhereThePlayerLooks() {
        Vec3 eye = new Vec3(0, 1.62 + 0.0, -5);
        // 45 degrees down towards +z.
        Vec3 look = new Vec3(0, -Math.sqrt(0.5), Math.sqrt(0.5));

        Vec3 aim = Shots.aim(eye, look);

        assertEquals(-5 + (1.62 - Court.BALL_RADIUS), aim.z(), 1e-6);
        assertEquals(Court.BALL_RADIUS, aim.y(), 1e-9);
    }

    @Test
    void lookingUpAimsFarAhead() {
        Vec3 aim = Shots.aim(new Vec3(0, 1.6, -5), new Vec3(0, 0.5, 0.8));

        assertEquals(-5 + Shots.FAR_AIM, aim.z(), 1e-6);
    }

    @Test
    void everyServeFromTheEndLineClearsTheNet() {
        Vec3 ball = new Vec3(0, 1.6, -Court.HALF_LENGTH - 1.5);
        for (double z = 1; z <= Court.HALF_LENGTH; z += 1.5) {
            for (boolean fast : new boolean[] {false, true}) {
                Shots.Shot shot = Shots.serve(ball, new Vec3(2, Court.BALL_RADIUS, z), fast);
                assertTrue(BallPhysics.clearsNet(ball, shot.velocity()), "serve to z=" + z + " fast=" + fast);
            }
        }
    }

    @Test
    void spikeNearTheNetIsFast() {
        Vec3 ball = new Vec3(0, 3.2, -1);
        Shots.Shot shot = Shots.spike(ball, new Vec3(0, Court.BALL_RADIUS, 5));

        assertTrue(BallPhysics.clearsNet(ball, shot.velocity()));
        assertTrue(BallPhysics.kmh(shot.velocity()) > 60, "kmh " + BallPhysics.kmh(shot.velocity()));
    }

    @Test
    void setStaysCloseAndOnTheOwnSide() {
        Vec3 ball = new Vec3(0, 1.5, -6);
        Shots.Shot shot = Shots.set(ball, new Vec3(0, Court.BALL_RADIUS, -20));

        assertEquals(Shots.MAX_SET, ball.horizontalDistance(shot.target()), 1e-6);
        Vec3 landing =
                BallPhysics.landing(ball, shot.velocity(), shot.gravity()).orElseThrow();
        assertEquals(Court.BLUE, Court.sideOf(landing.z()));
    }

    @Test
    void setFloatsHigherThanAHit() {
        Vec3 ball = new Vec3(0, 1.5, -6);
        Vec3 target = new Vec3(0, Court.BALL_RADIUS, -2);
        assertTrue(apex(ball, Shots.set(ball, target)) > apex(ball, Shots.hit(ball, target)) + 2);
        assertTrue(apex(ball, Shots.set(ball, target)) > 6, "set apex " + apex(ball, Shots.set(ball, target)));
    }

    private static double apex(Vec3 from, Shots.Shot shot) {
        Vec3 p = from;
        Vec3 v = shot.velocity();
        double top = p.y();
        while (true) {
            BallPhysics.Step step = BallPhysics.step(p, v, shot.gravity());
            if (step.event() == BallPhysics.Event.LANDED) {
                return top;
            }
            p = step.position();
            v = step.velocity();
            top = Math.max(top, p.y());
        }
    }

    @Test
    void blockDropsIntoTheOtherHalf() {
        Vec3 ball = new Vec3(1, 3, -0.4);
        Vec3 start = Shots.blockStart(ball, Court.BLUE);
        Shots.Shot shot = Shots.block(start, Court.BLUE);

        Vec3 landing = BallPhysics.landing(start, shot.velocity()).orElseThrow();
        assertEquals(Court.RED, Court.sideOf(landing.z()));
        assertTrue(Court.inBounds(landing.x(), landing.z()));
    }

    @Test
    void pilkaPoBlokuZawszeLadujeNaPolowieDruzynyKtoraJaPrzebila() {
        Vec3 ball = new Vec3(2, 2.8, -0.3);
        Vec3 start = Shots.blockStart(ball, Court.BLUE);
        Shots.Shot shot = Shots.block(start, Court.BLUE);
        Vec3 landing = BallPhysics.landing(start, shot.velocity()).orElseThrow();
        assertEquals(Court.RED, Court.sideOf(landing.z()));

        Vec3 ball2 = new Vec3(-1, 2.5, 0.2);
        Vec3 start2 = Shots.blockStart(ball2, Court.RED);
        Shots.Shot shot2 = Shots.block(start2, Court.RED);
        Vec3 landing2 = BallPhysics.landing(start2, shot2.velocity()).orElseThrow();
        assertEquals(Court.BLUE, Court.sideOf(landing2.z()));
    }

    @Test
    void blockStartJestPoDrugiejStronieSiatki() {
        Vec3 ball = new Vec3(0, 2.5, -0.2);
        Vec3 start = Shots.blockStart(ball, Court.BLUE);
        assertTrue(start.z() > 0);
        assertTrue(start.y() >= Court.NET_TOP + 0.5);
    }
}
