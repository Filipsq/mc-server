package pl.mchosting.server.smecz;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PlayerStatsTest {

    @Test
    void bestSpikeLiczyTylkoSpike() {
        PlayerStats s = new PlayerStats();
        s.hit(ShotKind.SERVE, 120);
        assertEquals(0, s.bestSpike());
        s.hit(ShotKind.SPIKE, 80);
        assertEquals(80, s.bestSpike());
        s.hit(ShotKind.SPIKE, 60);
        assertEquals(80, s.bestSpike());
    }
}
