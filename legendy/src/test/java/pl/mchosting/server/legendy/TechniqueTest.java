package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

final class TechniqueTest {
    @Test
    void menusTellWhatAnAttackDoesOnTheLevelOfTheCompanion() {
        for (int id = 0; id < Roster.NAMES.length; id++) {
            assertFalse(Technique.of(id).name().isBlank());
            for (int stars = 0; stars <= Roster.MAX_STARS; stars++) {
                String text = Technique.of(id).description(stars);
                assertTrue(text.startsWith(CombatData.acts().of(id, stars).look()), text);
                assertTrue(text.matches(".+ • zasięg \\d+,\\d • promień \\d+,\\d"), text);
            }
        }
    }

    /** They hide in their shells when they attack, so both have to be parts of their own. */
    @Test
    void turtlesHaveRetractableLimbs() {
        for (int id : new int[] {21, 66, 96, 156})
            for (int tier = 0; tier <= Roster.MAX_STARS; tier++) {
                var parts = Arrays.asList(CompanionGait.of(id, tier).parts());
                assertTrue(parts.contains(CompanionGait.Part.HEAD));
                assertTrue(parts.contains(CompanionGait.Part.LEG));
            }
    }

    @Test
    void healingAndControlRemainInstantWhileDamageWaitsForContact() {
        Battle battle = new Battle(49, 1);
        battle.health = 50;
        int hp = battle.enemy;
        battle.prepareCast(6, 25, 10);
        assertEquals(74, battle.health);
        battle.revived = true;
        battle.prepareCast(10, 25, 10);
        assertFalse(battle.phoenix);
        assertEquals(11, battle.shield);
        assertEquals(40, battle.prepareCast(9, 25, 10));
        assertEquals(1, battle.freeze);
        assertEquals(hp, battle.enemy);
    }
}
