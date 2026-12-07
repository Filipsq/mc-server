package pl.mchosting.server.smecz;

import static org.junit.jupiter.api.Assertions.*;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PlayerStatsTest {

    @Test
    void mvpWybieraPoPunktachPotemOdbiciachPotemSmeczach() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        UUID c = UUID.randomUUID();
        PlayerStats sa = new PlayerStats();
        PlayerStats sb = new PlayerStats();
        PlayerStats sc = new PlayerStats();

        // a: 2 punkty, 2 odbicia, 1 smecz
        sa.hit(ShotKind.SPIKE, 50);
        sa.scored(false);
        sa.hit(ShotKind.HIT, 20);
        sa.scored(false);
        // b: 2 punkty, 3 odbicia, 0 smeczy
        sb.hit(ShotKind.HIT, 20);
        sb.scored(false);
        sb.hit(ShotKind.HIT, 20);
        sb.hit(ShotKind.HIT, 20);
        sb.scored(false);
        // c: 2 punkty, 3 odbicia, 2 smecze
        sc.hit(ShotKind.SPIKE, 40);
        sc.scored(false);
        sc.hit(ShotKind.SPIKE, 40);
        sc.hit(ShotKind.HIT, 10);
        sc.scored(false);

        Map<UUID, PlayerStats> map = new LinkedHashMap<>();
        map.put(a, sa);
        map.put(b, sb);
        map.put(c, sc);
        assertEquals(c, PlayerStats.mvp(map).orElseThrow());
    }

    @Test
    void graczBezOdbicNigdyNieJestMvp() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        PlayerStats sa = new PlayerStats(); // brak odbić, ale dajmy 0 punktów
        PlayerStats sb = new PlayerStats();
        sb.hit(ShotKind.HIT, 10);
        Map<UUID, PlayerStats> map = new LinkedHashMap<>();
        map.put(a, sa);
        map.put(b, sb);
        assertEquals(b, PlayerStats.mvp(map).orElseThrow());

        // tylko gracz bez odbić
        Map<UUID, PlayerStats> only = Map.of(a, sa);
        assertTrue(PlayerStats.mvp(only).isEmpty());
    }

    @Test
    void bestSpikeLiczyTylkoSpike() {
        PlayerStats s = new PlayerStats();
        s.hit(ShotKind.SERVE, 120); // szybka zagrywka nie liczy sie jako spike
        assertEquals(0, s.bestSpike());
        s.hit(ShotKind.SPIKE, 80);
        assertEquals(80, s.bestSpike());
        s.hit(ShotKind.SPIKE, 60);
        assertEquals(80, s.bestSpike());
    }
}
