package pl.mchosting.server.minigry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import pl.mchosting.server.api.Reward;

class ParkourSmallPartsTest {

    @Test
    void formatsRaceTimesAndRejectsNegative() {
        assertEquals("1:05.250", RaceTime.format(65_250));
        assertEquals("0:00.000", RaceTime.format(0));
        assertEquals("60:00.000", RaceTime.format(3_600_000));
        assertEquals("0:09.8", RaceTime.formatShort(9_800));
        assertThrows(IllegalArgumentException.class, () -> RaceTime.format(-1));
    }

    @Test
    void calculatesFirstFinishRewardsAndRejectsInvalidDifficulty() {
        assertEquals(new Reward(30, 15), ParkourRewards.firstFinish(1));
        assertEquals(new Reward(300, 150), ParkourRewards.firstFinish(10));
        assertThrows(IllegalArgumentException.class, () -> ParkourRewards.firstFinish(0));
        assertThrows(IllegalArgumentException.class, () -> ParkourRewards.firstFinish(11));
    }
}
