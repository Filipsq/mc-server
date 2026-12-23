package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.combat.Targeting;
import pl.mchosting.server.legendy.combat.Vec;

/** Pictures of a blow inside the body of an enemy are drawn in front of it, so it has to be known where it ends. */
final class BodyTest {
    private static final Targeting.Body BODY = new Targeting.Body(new Vec(10, 64, 20), .7, 2.5);
    private static final Vec MIDDLE = new Vec(10, 65.2, 20);

    @Test
    void whatIsInsideIsNotSeen() {
        assertTrue(BODY.holds(MIDDLE));
        assertTrue(BODY.holds(new Vec(10.5, 64, 20.3)));
        assertFalse(BODY.holds(new Vec(11.2, 65.2, 20)));
        assertFalse(BODY.holds(new Vec(10, 66.8, 20)));
        assertFalse(BODY.holds(new Vec(10, 63.5, 20)));
    }

    @Test
    void itComesOutOnTheSideItIsLookedAtFrom() {
        for (int degrees = 0; degrees < 360; degrees += 15) {
            Vec way = Vec.ofYaw(degrees);
            double out = BODY.out(MIDDLE, way.mul(6));
            assertFalse(BODY.holds(MIDDLE.add(way.mul(out))));
            assertTrue(BODY.holds(MIDDLE.add(way.mul(out - .2))));
            // What is nearer to that side already has just the rest of the way.
            assertEquals(out - .3, BODY.out(MIDDLE.add(way.mul(.3)), way), 1e-9);
        }
    }
}
