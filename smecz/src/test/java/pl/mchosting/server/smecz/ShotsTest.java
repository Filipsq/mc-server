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
    void spikeNearTheNetIsFasterThanAHitButCatchable() {
        Vec3 ball = new Vec3(0, Court.NET_TOP + 1.2, -1);
        Vec3 target = new Vec3(0, Court.BALL_RADIUS, 10);
        Shots.Shot spike = Shots.spike(ball, target);
        Shots.Shot hit = Shots.hit(ball, target);

        assertTrue(BallPhysics.clearsNet(ball, spike.velocity()));
        assertTrue(
                BallPhysics.kmh(spike.velocity()) > BallPhysics.kmh(hit.velocity()) + 15,
                "kmh " + BallPhysics.kmh(spike.velocity()));
        // At least half a second in the air: enough to see the red zone and move.
        assertTrue(BallPhysics.landing(ball, spike.velocity()).isPresent());
    }

    @Test
    void attacksFromFarBehindStillGoOver() {
        Vec3 ownSide = new Vec3(2, Court.BALL_RADIUS, -12);

        assertEquals(Shots.MIN_OVER, Shots.overTheNet(ownSide, Court.BLUE).z(), 1e-9);
        assertEquals(2, Shots.overTheNet(ownSide, Court.BLUE).x(), 1e-9);
        Vec3 deep = new Vec3(0, Court.BALL_RADIUS, 12);
        assertEquals(deep, Shots.overTheNet(deep, Court.BLUE));
        Vec3 ball = new Vec3(0, 2, -Court.HALF_LENGTH - 4);
        Shots.Shot shot = Shots.hit(ball, Shots.overTheNet(ownSide, Court.BLUE));
        assertTrue(BallPhysics.clearsNet(ball, shot.velocity()));
    }

    @Test
    void aDiveSendsTheBallUpHighOnTheOwnSide() {
        Vec3 ball = new Vec3(3, 0.8, -10);
        Shots.Shot dig = Shots.dig(ball, Court.BLUE);

        assertTrue(dig.velocity().y() > 0.5);
        assertTrue(dig.target().z() < 0);
        assertEquals(0, Shots.hitStop(ShotKind.DIG));
        assertTrue(Shots.hitStop(ShotKind.SPIKE) > Shots.hitStop(ShotKind.HIT));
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
}
