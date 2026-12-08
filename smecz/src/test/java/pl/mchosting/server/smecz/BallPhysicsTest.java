package pl.mchosting.server.smecz;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BallPhysicsTest {

    @Test
    void velocityForLandsExactlyOnTarget() {
        Vec3 from = new Vec3(1, 3, -6);
        Vec3 to = new Vec3(-2, Court.BALL_RADIUS, 5);
        Vec3 velocity = BallPhysics.velocityFor(from, to, 30);

        Vec3 landing = BallPhysics.landing(from, velocity).orElseThrow();

        assertEquals(to.x(), landing.x(), 0.05);
        assertEquals(to.z(), landing.z(), 0.05);
    }

    @Test
    void lowBallBouncesOffTheNet() {
        Vec3 from = new Vec3(0, 1, -2);
        Vec3 velocity = new Vec3(0, 0.05, 0.4);

        assertFalse(BallPhysics.clearsNet(from, velocity));
        Vec3 landing = BallPhysics.landing(from, velocity).orElseThrow();
        assertEquals(Court.BLUE, Court.sideOf(landing.z()));
    }

    @Test
    void highBallClearsTheNet() {
        Vec3 from = new Vec3(0, 3, -4);
        Vec3 velocity = BallPhysics.velocityFor(from, new Vec3(0, Court.BALL_RADIUS, 4), 30);

        assertTrue(BallPhysics.clearsNet(from, velocity));
    }

    @Test
    void stepStopsOnTheFloor() {
        BallPhysics.Step step = BallPhysics.step(new Vec3(0, 0.35, -3), new Vec3(0, -0.5, 0));

        assertEquals(BallPhysics.Event.LANDED, step.event());
        assertEquals(Court.BALL_RADIUS, step.position().y(), 1e-9);
    }

    @Test
    void theBallBouncesOffTheSideAndEndWallsAndStaysInPlay() {
        Vec3 near = new Vec3(BallPhysics.WALL_X - 0.1, 3, 5);
        BallPhysics.Step step = BallPhysics.step(near, new Vec3(0.5, 0, 0.0));

        assertEquals(BallPhysics.Event.WALL, step.event());
        assertTrue(step.position().x() < BallPhysics.WALL_X);
        assertTrue(step.velocity().x() < 0);

        BallPhysics.Step end = BallPhysics.step(new Vec3(0, 3, BallPhysics.WALL_Z - 0.1), new Vec3(0, 0, 0.5));
        assertEquals(BallPhysics.Event.WALL, end.event());
        assertTrue(end.velocity().z() < 0);
        assertTrue(
                BallPhysics.landing(near, new Vec3(0.5, 0.3, 0)).orElseThrow().x() < BallPhysics.WALL_X);
    }

    @Test
    void ticksToLandMatchesTheShot() {
        Vec3 from = new Vec3(0, 3, -5);
        Vec3 to = new Vec3(0, Court.BALL_RADIUS, -10);
        Vec3 velocity = BallPhysics.velocityFor(from, to, 20);

        int ticks = BallPhysics.ticksToLand(from, velocity, BallPhysics.GRAVITY);

        assertTrue(ticks >= 19 && ticks <= 21, "ticks " + ticks);
    }
}
