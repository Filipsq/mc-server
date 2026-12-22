package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.GuardianIdle.Kind;

final class GuardianIdleTest {
    private static final Skyline SKY = Skyline.lobby();
    /** A tick at which no champion is in the middle of its gesture. */
    private static final int REST = GuardianIdle.GESTURE + 10;

    @Test
    void fourMonumentalGuardiansOnTheBastionsOutsideTheWall() {
        assertEquals(4, SKY.bastions().size());
        int displays = 0;
        for (Kind kind : Kind.values()) {
            assertTrue(kind.parts() <= 26, kind + " uses at most 26 displays");
            displays += kind.parts();
            double height = kind.height();
            assertTrue(height >= 18 && height <= 30, kind + " is 18-30 blocks tall: " + height);
            assertTrue(height <= Skyline.GUARDIAN_TOP, "the dragon's clearance covers " + kind);
        }
        assertTrue(displays <= 100);
        for (Skyline.Bastion b : SKY.bastions())
            assertTrue(Math.hypot(b.x(), b.z()) > SKY.wallRadius() + 3, "behind the wall, never over the plaza");
    }

    @Test
    void facesTheArenaAtRest() {
        for (int i = 0; i < 4; i++) {
            Skyline.Bastion base = SKY.bastions().get(i);
            Kind kind = Kind.values()[i];
            Vector3f face = part(kind, GuardianIdle.pose(kind, base, REST, 0), "head")
                    .rotation()
                    .transform(new Vector3f(0, 0, -1));
            Vector3d toCentre = new Vector3d(-base.x(), 0, -base.z()).normalize();
            assertTrue(face.x * toCentre.x + face.z * toCentre.z > .95, "looks into the Colosseum");
            assertEquals(0, GuardianIdle.lookAt(base, -base.x(), -base.z()), 1e-9);
        }
    }

    @Test
    void headTurnsTowardsAPlayerAndNotBehindItsBack() {
        Skyline.Bastion base = SKY.bastions().get(1);
        // A player on the plaza to one side of the line to the centre.
        double px = -base.x() * .6 + 20, pz = -base.z() * .6 + 10;
        double yaw = GuardianIdle.lookAt(base, px, pz);
        assertFalse(Double.isNaN(yaw));
        Vector3f face = part(Kind.TROLL, GuardianIdle.pose(Kind.TROLL, base, REST, yaw), "head")
                .rotation()
                .transform(new Vector3f(0, 0, -1));
        Vector3d want = new Vector3d(px, 0, pz).normalize();
        Vector3f rest = part(Kind.TROLL, GuardianIdle.pose(Kind.TROLL, base, REST, 0), "head")
                .rotation()
                .transform(new Vector3f(0, 0, -1));
        assertTrue(face.x * want.x + face.z * want.z > rest.x * want.x + rest.z * want.z, "turned towards the player");
        assertTrue(Double.isNaN(GuardianIdle.lookAt(base, base.x(), base.z())), "ignores players behind it");
    }

    @Test
    void gazeTurnsSlowlyAndNotTooFar() {
        GuardianIdle.Gaze gaze = new GuardianIdle.Gaze();
        gaze.follow(2, 8);
        assertEquals(GuardianIdle.TURN * 8, gaze.yaw, 1e-9, "a slow, heavy turn");
        for (int i = 0; i < 100; i++) gaze.follow(2, 8);
        assertEquals(GuardianIdle.REACH, gaze.yaw, 1e-9, "never looks over its shoulder");
        for (int t = 0; t < 5000; t += 50)
            for (Kind kind : Kind.values()) assertTrue(Math.abs(GuardianIdle.scan(kind, t)) <= GuardianIdle.REACH);
    }

    private static ShowPart part(Kind kind, List<ShowPart> pose, String bone) {
        return pose.get(kind.rig.index(bone));
    }

    @Test
    void breathesWhileFeetAndWeaponStayPlanted() {
        for (Kind kind : Kind.values()) {
            Skyline.Bastion base = SKY.bastions().get(kind.ordinal());
            int start = still(kind);
            var first = GuardianIdle.pose(kind, base, start, 0);
            double low = 1e9, high = -1e9;
            for (int t = start; t < start + 2 * GuardianIdle.BREATH; t += 2) {
                List<ShowPart> pose = GuardianIdle.pose(kind, base, t, GuardianIdle.scan(kind, t));
                assertEquals(kind.parts(), pose.size());
                double y = part(kind, pose, "chest").position().y;
                low = Math.min(low, y);
                high = Math.max(high, y);
                for (String bone : new String[] {"foot_r", "foot_l", "paw_r", "paw_l", "weapon"})
                    assertEquals(
                            0,
                            part(kind, first, bone)
                                    .position()
                                    .distance(part(kind, pose, bone).position()),
                            .04,
                            kind + " " + bone);
            }
            assertTrue(high - low > .1 && high - low < .6, kind + " breathes visibly but calmly: " + (high - low));
        }
    }

    /** A tick right after the gesture of a champion. */
    private static int still(Kind kind) {
        int t = 0;
        while (GuardianIdle.gesture(kind, t) != GuardianIdle.GESTURE) t++;
        return t;
    }

    @Test
    void championsTakeTurnsWithTheirGestures() {
        for (int t = 0; t < GuardianIdle.PERIOD; t++) {
            int busy = 0;
            for (Kind kind : Kind.values()) if (GuardianIdle.gesture(kind, t) < GuardianIdle.GESTURE) busy++;
            assertTrue(busy <= 1, "one at a time");
        }
        for (Kind kind : Kind.values()) {
            int blows = 0;
            for (int t = 0; t < 3 * GuardianIdle.PERIOD; t += Guardians.QUICK)
                if (GuardianIdle.struck(kind, t, t + Guardians.QUICK)) blows++;
            assertEquals(3, blows, kind + " strikes once in every gesture");
        }
    }

    @Test
    void movesSmoothlyAndStaysClearOfTheDragon() {
        for (Kind kind : Kind.values()) {
            Skyline.Bastion base = SKY.bastions().get(kind.ordinal());
            var before = GuardianIdle.pose(kind, base, 0, 0);
            for (int t = 2; t < 5 * GuardianIdle.PERIOD; t += 2) {
                var now = GuardianIdle.pose(kind, base, t, 0);
                for (int i = 0; i < now.size(); i++) {
                    String bone = kind.rig.bones().get(i).name();
                    var at = now.get(i).position();
                    assertTrue(at.distance(before.get(i).position()) < 3.2, kind + " " + bone + " jumps at " + t);
                    double turn =
                            Math.abs(now.get(i).rotation().dot(before.get(i).rotation()));
                    assertTrue(turn > .93, kind + " " + bone + " snaps at " + t);
                    assertTrue(at.y < base.y() + Skyline.GUARDIAN_TOP, kind + " " + bone + " is too high");
                }
                before = now;
            }
        }
    }

    @Test
    void weaponsNeverSinkIntoTheRoof() {
        double[] length = {20, 20.6, 20.2, 21.2};
        for (Kind kind : Kind.values()) {
            Skyline.Bastion base = SKY.bastions().get(kind.ordinal());
            for (int t = 0; t < GuardianIdle.PERIOD; t += 2) {
                var pose = GuardianIdle.pose(kind, base, t, 0);
                double tip = GuardianIdle.point(kind, pose, "weapon", 0, -length[kind.ordinal()], 0).y - base.y();
                assertTrue(tip < Skyline.GUARDIAN_TOP, kind + " does not reach the dragon: " + tip);
                assertTrue(tip > -2.8, kind + " at " + t + ": " + tip);
                if (GuardianIdle.gesture(kind, t) >= GuardianIdle.GESTURE)
                    assertTrue(tip < .3 && tip > -.9, kind + " rests on its weapon: " + tip);
            }
        }
    }

    @Test
    void energyPulses() {
        for (Kind kind : Kind.values()) {
            int hot = 0;
            for (int t = 0; t < 2000; t++) if (GuardianIdle.hot(kind, t)) hot++;
            assertTrue(hot > 300 && hot < 1200, kind + " pulses: " + hot);
        }
    }

    @Test
    void theHandStaysOnTheHandle() {
        for (Kind kind : Kind.values()) {
            Skyline.Bastion base = SKY.bastions().get(kind.ordinal());
            for (int t = 0; t < GuardianIdle.PERIOD; t += 2) {
                int g = GuardianIdle.gesture(kind, t);
                // The lord of magma lets go of the sword that sticks in the floor.
                if (kind == Kind.MAGMA && g > 50 && g < 138) continue;
                var pose = GuardianIdle.pose(kind, base, t, 0);
                var fist = GuardianIdle.point(kind, pose, "paw_r", 0, -3.2, 0);
                double off = 1e9;
                for (double y = 0; y < 7; y += .25)
                    off = Math.min(off, fist.distance(GuardianIdle.point(kind, pose, "weapon", 0, y, 0)));
                assertTrue(off < .6, kind + " holds its weapon at " + g + ": " + off);
            }
        }
    }
}
