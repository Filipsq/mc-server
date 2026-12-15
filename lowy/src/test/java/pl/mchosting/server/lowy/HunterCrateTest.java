package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class HunterCrateTest {

    @Test
    void keysAndRewards() {
        Hunter hunter = Hunter.fresh();
        hunter.addKeys("drewniana", 2);
        assertTrue(hunter.takeKey("drewniana"));
        assertEquals(1, hunter.keys("drewniana"));
        assertFalse(hunter.takeKey("zlota"));

        long before = hunter.money().longValueExact();
        hunter.receive(new CrateReward.Coins(5_000));
        assertEquals(before + 5_000, hunter.money().longValueExact());
        hunter.receive(new CrateReward.Boost(Boosts.Kind.PIENIADZE, 200, 30));
        assertEquals(200, hunter.boosts().multiplier(Boosts.Kind.PIENIADZE));

        assertFalse(hunter.chooseTrail(Optional.of(Trail.SERDUSZKA)));
        hunter.addTrail(Trail.SERDUSZKA);
        assertTrue(hunter.chooseTrail(Optional.of(Trail.SERDUSZKA)));
    }

    @Test
    void codecKeepsKeysBoostsAndTrail() {
        Hunter hunter = Hunter.fresh();
        hunter.addKeys("drewniana", 3);
        hunter.receive(new CrateReward.Boost(Boosts.Kind.ZASIEG, 150, 40));
        hunter.addTrail(Trail.NUTKI);
        hunter.chooseTrail(Optional.of(Trail.NUTKI));

        Hunter read = HunterCodec.decode(HunterCodec.encode(hunter));
        assertEquals(3, read.keys("drewniana"));
        assertEquals(150, read.boosts().multiplier(Boosts.Kind.ZASIEG));
        assertEquals(Optional.of(Trail.NUTKI), read.trail());
    }

    @Test
    void oldSaveWithoutCrateFieldsLoads() {
        Hunter read = HunterCodec.decode(Map.of("money", "10", "range", "1"));
        assertEquals(0, read.keys("drewniana"));
        assertEquals(Boosts.NONE, read.boosts().multiplier(Boosts.Kind.PIENIADZE));
        assertTrue(read.trail().isEmpty());
    }
}
