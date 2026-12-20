package pl.mchosting.server.smecz;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ContactAndLobTest {

    private static final Vec3 EYE = new Vec3(0, 1.6, -6);
    /** Looking at the net (+z) and a little down. */
    private static final Vec3 LOOK = new Vec3(0, -0.3, 1);

    @Test
    void ballInFrontAboveOrALittleBehindIsClean() {
        assertEquals(Contact.Quality.CLEAN, Contact.of(EYE, LOOK, new Vec3(0, 3, -5)));
        assertEquals(Contact.Quality.CLEAN, Contact.of(EYE, LOOK, new Vec3(0, 3.5, -6)));
        assertEquals(Contact.Quality.CLEAN, Contact.of(EYE, LOOK, new Vec3(1.5, 2, -7)));
        // Looking straight down for a spike still counts.
        assertEquals(Contact.Quality.CLEAN, Contact.of(EYE, new Vec3(0, -1, 0), new Vec3(0.5, 3, -5)));
    }

    @Test
    void ballFarToTheSideOrBehindTheBackIsWeak() {
        assertEquals(Contact.Quality.WEAK, Contact.of(EYE, LOOK, new Vec3(3.2, 2, -6)));
        assertEquals(Contact.Quality.WEAK, Contact.of(EYE, LOOK, new Vec3(0, 2, -8)));
    }

    @Test
    void lobIsSlowerThanAHitAndClearsTheNet() {
        Vec3 ball = new Vec3(0, 2, -8);
        Vec3 target = new Vec3(2, Court.BALL_RADIUS, 10);
        Shots.Shot lob = Shots.lob(ball, target);
        Shots.Shot hit = Shots.hit(ball, target);
        assertEquals(ShotKind.LOB, lob.kind());
        int lobTicks = BallPhysics.ticksToLand(ball, lob.velocity(), lob.gravity());
        int hitTicks = BallPhysics.ticksToLand(ball, hit.velocity(), hit.gravity());
        assertTrue(lobTicks >= Shots.LOB_TICKS, "lob " + lobTicks);
        assertTrue(lobTicks > hitTicks, "lob " + lobTicks + " hit " + hitTicks);
        assertTrue(BallPhysics.clearsNet(ball, lob.velocity(), lob.gravity()));
    }

    @Test
    void weakHitIsSlowerThanACleanOne() {
        Vec3 ball = new Vec3(0, 2, -4);
        Vec3 target = new Vec3(0, Court.BALL_RADIUS, 12);
        Shots.Shot weak = Shots.weak(ball, target);
        Shots.Shot clean = Shots.hit(ball, target);
        assertTrue(BallPhysics.ticksToLand(ball, weak.velocity(), weak.gravity())
                > BallPhysics.ticksToLand(ball, clean.velocity(), clean.gravity()));
    }
}
