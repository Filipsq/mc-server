package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

final class CalfTest {

    private static final double WIDE = 1.5;
    private static final double LONG = 4;

    @Test
    void keepsUpWithTheFastestBoat() {
        Calf calf = new Calf(new Random(1));
        double pace = Boat.WIDMO.speed / 20 * (1 + 0.08 * Upgrade.NAPED.most()) * 1.15 * Sprint.FAST;
        double z = 0;
        calf.appear(0, 0, 0, WIDE);
        double lastX = calf.x();
        double lastZ = calf.z();
        for (int i = 0; i < 2000; i++) {
            z += pace;
            calf.swim(0, z, 0, pace, LONG, WIDE);
            double away = Math.hypot(calf.x(), calf.z() - z);
            assertTrue(away < 12, "tick " + i + " is " + away + " away");
            assertTrue(Math.hypot(calf.x() - lastX, calf.z() - lastZ) < pace + 0.6, "tick " + i + " jumps");
            lastX = calf.x();
            lastZ = calf.z();
        }
        assertTrue(Math.abs(calf.x()) > WIDE, "it swims beside the boat, not in it: " + calf.x());
    }

    @Test
    void swimsAroundABoatThatLiesStill() {
        Calf calf = new Calf(new Random(2));
        calf.appear(10, 20, 45, WIDE);
        double least = Double.MAX_VALUE;
        double most = 0;
        boolean[] seen = new boolean[4];
        for (int i = 0; i < 1500; i++) {
            calf.swim(10, 20, 45, 0, LONG, WIDE);
            double away = Math.hypot(calf.x() - 10, calf.z() - 20);
            least = Math.min(least, away);
            most = Math.max(most, away);
            seen[(calf.x() > 10 ? 1 : 0) + (calf.z() > 20 ? 2 : 0)] = true;
        }
        assertTrue(least > WIDE + 1, "through the boat: " + least);
        assertTrue(most < LONG + 5, "too far: " + most);
        for (boolean side : seen) assertTrue(side, "it goes all the way round");
    }

    @Test
    void leapsNowAndThenAndComesBackIntoTheWater() {
        Calf calf = new Calf(new Random(3));
        calf.appear(0, 0, 0, WIDE);
        int leaps = 0;
        int landed = 0;
        double highest = 0;
        double z = 0;
        for (int i = 0; i < 20 * 120; i++) {
            z += 0.4;
            Calf.Turn turn = calf.swim(0, z, 0, 0.4, LONG, WIDE);
            leaps += turn == Calf.Turn.LEAPS ? 1 : 0;
            landed += turn == Calf.Turn.LANDS ? 1 : 0;
            GiantRig.Pose pose = calf.pose(0);
            highest = Math.max(highest, pose.y());
            assertTrue(calf.flies() || pose.y() < 0.1, "it hangs in the air");
        }
        assertTrue(leaps >= 6 && leaps <= 16, leaps + " leaps in two minutes");
        assertTrue(leaps - landed <= 1);
        assertTrue(highest > 1.2 && highest < 2.5, "leaps " + highest + " blocks high");
    }

    @Test
    void comesUpBesideABoatThatWasMovedFarAway() {
        Calf calf = new Calf(new Random(4));
        calf.appear(0, 0, 0, WIDE);
        calf.swim(500, -300, 90, 0, LONG, WIDE);
        assertTrue(Math.hypot(calf.x() - 500, calf.z() + 300) < 6);
        assertFalse(calf.flies());
    }

    @Test
    void aLittleOneHasTheShapeOfTheBigOne() {
        GiantRig rig = GiantRig.of(Giant.LEWIATAN);
        GiantRig.Pose pose = new GiantRig.Pose(0, 0, 0, 0.7, 0.2, 0, 0.3, 1.1, 1);
        double size = Calf.LONG / Giant.LEWIATAN.length;
        var big = rig.bend(pose, 0);
        var little = rig.bend(pose, 0, size);
        for (int i = 0; i < big.size(); i++) {
            assertEquals(big.get(i).m30() * size, little.get(i).m30(), 1e-4);
            assertEquals(big.get(i).m31() * size, little.get(i).m31(), 1e-4);
            assertEquals(big.get(i).m32() * size, little.get(i).m32(), 1e-4);
        }
    }
}
