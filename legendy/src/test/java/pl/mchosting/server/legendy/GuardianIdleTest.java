package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.GuardianIdle.Kind;

final class GuardianIdleTest {
    private static final Skyline SKY = Skyline.lobby();

    @Test
    void fourMonumentalGuardiansOnTheBastionsOutsideTheWall() {
        assertEquals(4, SKY.bastions().size());
        int displays = 0;
        for (Kind kind : Kind.values()) {
            assertTrue(kind.parts() <= 8, kind + " uses at most 8 displays");
            displays += kind.parts();
            double height = kind.height();
            assertTrue(height >= 18 && height <= 30, kind + " is 18-30 blocks tall: " + height);
            assertTrue(height <= Skyline.GUARDIAN_TOP, "the dragon's clearance covers " + kind);
        }
        assertTrue(displays <= 32);
        for (Skyline.Bastion b : SKY.bastions())
            assertTrue(Math.hypot(b.x(), b.z()) > SKY.wallRadius() + 3, "behind the wall, never over the plaza");
    }

    @Test
    void facesTheArenaAtRest() {
        for (int i = 0; i < 4; i++) {
            Skyline.Bastion base = SKY.bastions().get(i);
            List<ShowPart> pose = GuardianIdle.pose(Kind.values()[i], base, 0, 0);
            Vector3f face = pose.get(2).rotation().transform(new Vector3f(0, 0, -1));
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
        List<ShowPart> pose = GuardianIdle.pose(Kind.TROLL, base, 0, yaw);
        Vector3f face = pose.get(2).rotation().transform(new Vector3f(0, 0, -1));
        Vector3d want = new Vector3d(px, 0, pz).normalize();
        Vector3f rest =
                GuardianIdle.pose(Kind.TROLL, base, 0, 0).get(2).rotation().transform(new Vector3f(0, 0, -1));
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

    @Test
    void breathesAndStaysInOnePiece() {
        for (Kind kind : Kind.values()) {
            Skyline.Bastion base = SKY.bastions().get(kind.ordinal());
            double low = 1e9, high = -1e9, neck = -1;
            for (int t = 0; t < GuardianIdle.BREATH; t += 2) {
                List<ShowPart> pose = GuardianIdle.pose(kind, base, t, GuardianIdle.scan(kind, t));
                assertEquals(kind.parts(), pose.size());
                double y = pose.get(1).position().y;
                low = Math.min(low, y);
                high = Math.max(high, y);
                double d = pose.get(1).position().distance(pose.get(2).position());
                if (neck < 0) neck = d;
                assertEquals(neck, d, neck * .03, kind + ": the head stays on the neck (the chest swells a little)");
                assertEquals(pose.get(1).position(), pose.get(5).position(), "the glow rides on the torso");
                double feet = pose.get(0).position().y - kind.legs[1] * kind.scale / 16;
                assertEquals(base.y(), feet, .05, kind + " stands on the bastion");
            }
            assertTrue(high - low > .1 && high - low < .5, kind + " breathes visibly but calmly: " + (high - low));
        }
    }

    @Test
    void energyPulsesAndWeaponShiftsNowAndThen() {
        for (Kind kind : Kind.values()) {
            int hot = 0, shifting = 0;
            for (int t = 0; t < 2000; t++) {
                if (GuardianIdle.hot(kind, t)) hot++;
                if (GuardianIdle.shift(kind, t) > .01) shifting++;
            }
            assertTrue(hot > 300 && hot < 1000, kind + " pulses: " + hot);
            assertTrue(shifting > 100 && shifting < 700, kind + " shifts its weight sometimes: " + shifting);
        }
    }

    @Test
    void jointsMatchTheModelGenerator() throws IOException {
        Path generator = Path.of("..", "resourcepack", "legendy_guardians.py");
        if (!Files.exists(generator)) return;
        String text = Files.readString(generator);
        for (Kind kind : Kind.values()) {
            Matcher row = Pattern.compile(
                            '"' + kind.id + "\": dict\\(([^)]*\\)[^)]*\\)[^)]*\\)[^)]*\\)[^)]*\\)[^)]*\\))")
                    .matcher(text);
            assertTrue(row.find(), "joints of " + kind + " in the generator");
            String joints = row.group(1);
            check(joints, "legs", kind.legs);
            check(joints, "torso", kind.torso);
            check(joints, "head", kind.head);
            check(joints, "arm_l", kind.armL);
            check(joints, "arm_r", kind.armR);
            if (kind.hand != null) check(joints, "hand", kind.hand);
        }
    }

    private static void check(String joints, String name, float[] want) {
        Matcher m = Pattern.compile("\\b" + name + "=\\(([-\\d.]+), ([-\\d.]+), ([-\\d.]+)\\)")
                .matcher(joints);
        assertTrue(m.find(), name + " in " + joints);
        for (int i = 0; i < 3; i++) assertEquals(want[i], Float.parseFloat(m.group(i + 1)), 1e-6, name);
    }
}
