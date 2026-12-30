package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class ClearanceTest {

    /** A boat in the middle of the sea; its bow looks south, as in the files. */
    private static Hull hull(Boat boat) {
        BoatLook look = BoatLook.of(boat);
        return new Hull(look.length(), look.width(), (x, z) -> false, 0, 0, 0);
    }

    @ParameterizedTest
    @EnumSource(Boat.class)
    void noBigFishLiesInTheBoatOfItsAngler(Boat boat) {
        Hull hull = hull(boat);
        for (Giant giant : Giant.values()) {
            Clearance clearance = new Clearance(giant, hull::over);
            double near = 3.2 + giant.length * 0.55;
            for (Vector3f seat : BoatLook.of(boat).seats()) {
                for (int turned = 0; turned < 360; turned += 5) {
                    double towards = Math.toRadians(turned);
                    for (double heading : new double[] {towards, towards + Math.PI / 2, towards - Math.PI / 2}) {
                        double far = clearance.off(seat.x, seat.z, towards, near, heading);
                        String words = giant + " beside " + boat + " at " + turned + " degrees";
                        assertFalse(
                                clearance.covered(
                                        seat.x + Math.sin(towards) * far, seat.z + Math.cos(towards) * far, heading, 0),
                                words);
                        assertTrue(far >= near && far < near + Clearance.MOST, words + ": " + far);
                    }
                }
            }
        }
    }

    @ParameterizedTest
    @EnumSource(Boat.class)
    void itsNoseComesRightBeforeTheEyes(Boat boat) {
        Hull hull = hull(boat);
        Vector3f seat = BoatLook.of(boat).seats().getFirst();
        for (Giant giant : Giant.values()) {
            Clearance clearance = new Clearance(giant, hull::over);
            double nose = GiantRig.of(giant).nose * 0.85;
            for (int turned = 0; turned < 360; turned += 5) {
                double look = Math.toRadians(turned);
                for (double heading : new double[] {look + Math.PI + 0.5, look + Math.PI - 0.5}) {
                    Clearance.Place place = clearance.before(seat.x, seat.z, look, 3.6, nose, heading);
                    double x = Math.sin(place.towards()) * place.far();
                    double z = Math.cos(place.towards()) * place.far();
                    String words = giant + " beside " + boat + " at " + turned + " degrees";
                    assertFalse(clearance.covered(seat.x + x, seat.z + z, heading, 0), words);
                    double noseX = x + Math.sin(heading) * nose;
                    double noseZ = z + Math.cos(heading) * nose;
                    assertEquals(
                            0,
                            Math.IEEEremainder(Math.atan2(noseX, noseZ) - look, Math.PI * 2),
                            1e-6,
                            words + ": beside");
                    assertTrue(Math.hypot(noseX, noseZ) < 3.6 + Clearance.MOST, words + ": too far away");
                }
            }
        }
    }

    @Test
    void withoutABoatItComesAsNearAsItLikes() {
        Clearance clearance = new Clearance(Giant.ORKA, (x, z, room) -> false);
        assertEquals(7, clearance.off(0, 0, 1, 7, 0));
        assertFalse(clearance.covered(0, 0, 0, 100));
    }

    @Test
    void looksAheadOnlyWhenItIsAsked() {
        Hull boat = new Hull(5, 2, (x, z) -> false, 0, 12, 0);
        Clearance clearance = new Clearance(Giant.ORKA, boat::over);
        assertFalse(clearance.covered(0, 0, 0, 0));
        assertTrue(clearance.covered(0, 0, 0, 8), "the boat is in the way of its leap");
        assertFalse(clearance.covered(0, 0, Math.PI, 8), "it leaps away from the boat");
        assertTrue(clearance.covered(0, 12, 1, 0), "right below it");
    }

    @Test
    void aBoatThatComesOverItIsNoticed() {
        Hull boat = new Hull(8, 3, (x, z) -> false, 0, -40, 0);
        Clearance clearance = new Clearance(Giant.PLETWAL, boat::over);
        boolean noticed = false;
        for (int i = 0; i < 400 && !noticed; i++) {
            boat.sail(Hull.Helm.ahead(0), 0.4, 4, false, Optional.empty());
            noticed = clearance.covered(0, 0, Math.PI / 2, 0);
        }
        assertTrue(noticed);
        assertTrue(boat.z() < -4, "already before the bow is over its back: " + boat.z());
    }
}
