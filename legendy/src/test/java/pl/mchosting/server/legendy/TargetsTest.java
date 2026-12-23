package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.combat.Targeting;

/** Who weapons can hit. For half a day no weapon could hurt a boss: its arena had no targets (2026-12-23). */
final class TargetsTest {
    @Test
    void aBossWithoutAWaveIsTheOnlyTarget() {
        assertEquals(List.of("boss"), Targeting.targets(true, null, "boss", "dummy"));
    }

    @Test
    void aWaveIsHitOnlyByWhoHasComeOut() {
        assertEquals(List.of("a", "b"), Targeting.targets(true, List.of("a", "b"), null, "dummy"));
        assertEquals(List.of(), Targeting.targets(true, List.of(), null, "dummy"), "all still under the ground");
    }

    @Test
    void aFallenBossLeavesNothingToHit() {
        assertEquals(List.of(), Targeting.targets(true, null, null, "dummy"));
    }

    @Test
    void outsideOfFightsThereIsTheDummy() {
        assertEquals(List.of("dummy"), Targeting.targets(false, null, null, "dummy"));
        assertEquals(List.of("dummy"), Targeting.targets(false, null, "left over", "dummy"));
    }
}
