package pl.mchosting.server.smecz;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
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
                assertTrue(
                        BallPhysics.clearsNet(ball, shot.velocity(), shot.gravity()),
                        "serve to z=" + z + " fast=" + fast);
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
    void longSetsAreCutToMaxSetAndStayOnTheOwnSide() {
        Vec3 ball = new Vec3(0, 1.5, -6);
        Shots.Shot shot = Shots.set(ball, new Vec3(0, Court.BALL_RADIUS, -40));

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
    void serveGoesWhereThePlayerLooksAcrossTheWholeOtherHalf() {
        Vec3 eye = new Vec3(0, 1.6, -Court.HALF_LENGTH - 1);
        Vec3 down = new Vec3(0, -Math.sin(Math.toRadians(25)), Math.cos(Math.toRadians(25)));
        Vec3 up = new Vec3(0, Math.sin(Math.toRadians(15)), Math.cos(Math.toRadians(15)));
        Vec3 right = new Vec3(-0.3, 0, 0.95);

        assertEquals(Shots.MIN_OVER, Shots.aimAcross(eye, down, Court.BLUE).z(), 0.01);
        assertEquals(Court.HALF_LENGTH - 1, Shots.aimAcross(eye, up, Court.BLUE).z(), 0.01);
        assertTrue(Shots.aimAcross(eye, right, Court.BLUE).x() < -3);
        for (Vec3 look : List.of(down, up, right)) {
            Vec3 target = Shots.aimAcross(eye, look, Court.BLUE);
            assertTrue(BallPhysics.clearsNet(eye, Shots.serve(eye, target, true).velocity()), "look " + look);
        }
    }

    @Test
    void serveGoesFartherTheHigherThePlayerLooks() {
        for (int team : new int[] {Court.BLUE, Court.RED}) {
            Vec3 eye = Court.serveSpot(team).plus(new Vec3(0, 1.62, 0));
            double ahead = -Court.direction(team);
            double last = 0;
            for (double pitch = -45; pitch <= 30; pitch += 5) {
                double radians = Math.toRadians(pitch);
                Vec3 look = new Vec3(0, Math.sin(radians), ahead * Math.cos(radians));
                Vec3 target = Shots.aimServe(eye, look, team);
                double depth = target.z() * ahead;
                assertTrue(depth >= last, "pitch " + pitch);
                last = depth;
                for (boolean fast : new boolean[] {false, true}) {
                    Vec3 ball = eye.plus(new Vec3(0, 0.7, ahead * 0.5));
                    Shots.Shot shot = Shots.serve(ball, target, fast);
                    Vec3 landing = BallPhysics.landing(ball, shot.velocity(), shot.gravity())
                            .orElseThrow();
                    assertEquals(team == Court.BLUE ? Court.RED : Court.BLUE, Court.sideOf(landing.z()));
                    assertTrue(Court.inBounds(landing.x(), landing.z()), "pitch " + pitch);
                }
            }
            Vec3 down = new Vec3(0, -Math.sin(Math.toRadians(40)), ahead * Math.cos(Math.toRadians(40)));
            Vec3 straight = new Vec3(0, 0, ahead);
            assertEquals(
                    Shots.MIN_OVER, Math.abs(Shots.aimServe(eye, down, team).z()), 0.01);
            assertEquals(
                    Court.HALF_LENGTH - 1,
                    Math.abs(Shots.aimServe(eye, straight, team).z()),
                    0.01);
        }
    }

    @Test
    void lookingAtTheFloorAcrossTheNetAimsThere() {
        Vec3 eye = new Vec3(0, Court.NET_TOP + 1.5, -1);
        Vec3 look = new Vec3(0.2, -0.5, 0.84);
        Vec3 floor = Shots.aim(eye, look);

        assertEquals(floor, Shots.aimAcross(eye, look, Court.BLUE));
    }

    @Test
    void setsGoWhereThePlayerLooksButStayOnTheOwnSide() {
        Vec3 back = new Vec3(0, 1.6, -15);
        Vec3 atTheNet = Shots.aimOwn(back, new Vec3(0, 0.1, 1), Court.BLUE);

        assertEquals(-Shots.NET_GAP, atTheNet.z(), 1e-9);
        Shots.Shot set = Shots.set(new Vec3(0, 2.5, -15), atTheNet);
        assertEquals(atTheNet, set.target());
        assertTrue(BallPhysics.landing(new Vec3(0, 2.5, -15), set.velocity(), set.gravity())
                        .orElseThrow()
                        .z()
                < 0);
    }

    @Test
    void movementKeysMoveTheAimRelativeToTheLook() {
        Vec3 spot = new Vec3(0, Court.BALL_RADIUS, -5);
        Vec3 look = new Vec3(0, 0, 1);

        assertEquals(
                -5 + Shots.NUDGE,
                Shots.nudge(spot, look, true, false, false, false).z(),
                1e-9);
        assertEquals(
                -5 - Shots.NUDGE,
                Shots.nudge(spot, look, false, true, false, false).z(),
                1e-9);
        assertEquals(
                Shots.NUDGE, Shots.nudge(spot, look, false, false, true, false).x(), 1e-9);
        assertEquals(
                -Shots.NUDGE, Shots.nudge(spot, look, false, false, false, true).x(), 1e-9);
    }

    @Test
    void aQuickAttackIsFasterThanASpikeAndClearsTheNet() {
        Vec3 ball = new Vec3(0, Court.NET_TOP + 0.2, -1.5);
        Vec3 target = new Vec3(2, Court.BALL_RADIUS, 6);

        Shots.Shot quick = Shots.quick(ball, target, 1);
        Shots.Shot spike = Shots.spike(ball, target);

        assertEquals(ShotKind.QUICK, quick.kind());
        assertTrue(BallPhysics.clearsNet(ball, quick.velocity()));
        assertTrue(BallPhysics.ticksToLand(ball, quick.velocity(), BallPhysics.GRAVITY)
                <= BallPhysics.ticksToLand(ball, spike.velocity(), BallPhysics.GRAVITY));
    }

    @Test
    void aFasterRallyMakesAttacksFaster() {
        Vec3 ball = new Vec3(0, 4.5, -2);
        Vec3 target = new Vec3(0, Court.BALL_RADIUS, 12);

        int normal = BallPhysics.ticksToLand(ball, Shots.spike(ball, target, 1).velocity(), BallPhysics.GRAVITY);
        int fast = BallPhysics.ticksToLand(ball, Shots.spike(ball, target, 1.3).velocity(), BallPhysics.GRAVITY);

        assertTrue(fast < normal, fast + " < " + normal);
    }
}
