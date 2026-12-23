package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.combat.Targeting;
import pl.mchosting.server.legendy.combat.Vec;

class PullTest {
    private static final Vec PLAYER = new Vec(10, 4, 10);

    private static Vec beside(double x, double z) {
        return PLAYER.add(new Vec(x, 0, z));
    }

    @Test
    void enemiesPulledToThePlayerStopAtArmsLength() {
        assertEquals(1.5, Targeting.drawn(beside(0, 5), PLAYER, PLAYER, 1.5), 1e-9);
        assertEquals(0.8, Targeting.drawn(beside(3, 0), PLAYER, PLAYER, 1.5), 1e-9);
        assertEquals(0, Targeting.drawn(beside(0, -2.2), PLAYER, PLAYER, 1.5), 1e-9);
    }

    @Test
    void oneThatStandsCloserAlreadyStaysWhereItIs() {
        assertEquals(0, Targeting.drawn(beside(1.2, 0), PLAYER, PLAYER, 3), 1e-9);
        assertEquals(0, Targeting.drawn(PLAYER, PLAYER, PLAYER, 3), 1e-9);
    }

    @Test
    void farFromThePlayerAPullGoesAllTheWayToItsMiddle() {
        Vec middle = beside(0, 9);
        assertEquals(3, Targeting.drawn(beside(0, 14), middle, PLAYER, 3), 1e-9);
        assertEquals(1.2, Targeting.drawn(beside(2, 9), middle, PLAYER, 3), 1e-9);
        assertEquals(3, Targeting.drawn(beside(0, 1), middle, PLAYER, 3), 1e-9);
    }

    @Test
    void anEnemyIsNotDraggedThroughThePlayer() {
        Vec middle = beside(0, 6);
        for (double x = -3; x <= 3; x += 0.25) {
            Vec at = beside(x, -4), way = middle.sub(at).unit();
            double step = Targeting.drawn(at, middle, PLAYER, 20);
            for (double t = 0; t <= step; t += 0.05)
                assertTrue(at.add(way.mul(t)).sub(PLAYER).length() > 2.2 - 1e-6, "too close from " + x);
        }
    }
}
