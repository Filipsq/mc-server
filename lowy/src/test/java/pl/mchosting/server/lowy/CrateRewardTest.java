package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CrateRewardTest {

    @Test
    void parsesKnownIds() {
        assertEquals(
                new CrateReward.Coins(100_000),
                CrateReward.parse("pieniadze-100k", 600).orElseThrow());
        assertEquals(
                new CrateReward.Coins(10_000_000_000_000L),
                CrateReward.parse("pieniadze-10000000m", 600).orElseThrow());
        assertEquals(
                new CrateReward.Boost(Boosts.Kind.PIENIADZE, 150, 600),
                CrateReward.parse("mnoznik-pieniedzy-x1.5", 600).orElseThrow());
        assertEquals(
                new CrateReward.Boost(Boosts.Kind.ZASIEG, 200, 600),
                CrateReward.parse("mnoznik-zasiegu-x2", 600).orElseThrow());
    }

    @Test
    void unknownIdsAreEmpty() {
        assertTrue(CrateReward.parse("cos", 600).isEmpty());
        assertTrue(CrateReward.parse("pieniadze-0", 600).isEmpty());
        assertTrue(CrateReward.parse("mnoznik-pieniedzy-x1", 600).isEmpty());
    }

    @Test
    void idRoundTrips() {
        for (String id :
                new String[] {"pieniadze-100k", "pieniadze-10000000m", "mnoznik-pieniedzy-x1.5", "mnoznik-zasiegu-x2"
                }) {
            assertEquals(id, CrateReward.parse(id, 600).orElseThrow().id());
        }
    }
}
