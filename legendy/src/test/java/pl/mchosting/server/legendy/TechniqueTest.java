package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import org.junit.jupiter.api.Test;

final class TechniqueTest {
    @Test
    void everyModelHasItsOwnPatternAndEveryImpactReachesTheFocus() {
        var names = new HashSet<String>();
        var patterns = new HashSet<String>();
        var roster = new Roster();
        for (int id = 0; id < Roster.NAMES.length; id++) {
            var skill = Technique.of(id);
            assertTrue(names.add(skill.name()), "h" + id);
            assertTrue(
                    patterns.add(skill.motion() + "/" + skill.hits() + "/" + skill.beat() + "/" + skill.width()),
                    "h" + id);
            assertTrue(skill.duration() <= 40);
            for (int hit = 0; hit < skill.hits(); hit++) {
                var end = skill.path(hit, 1);
                assertEquals(1, end.along(), .001);
                assertEquals(0, end.side(), .001);
                assertEquals(0, end.up(), .001);
                assertEquals(skill.flight() + hit * skill.beat(), skill.impact(hit));
            }
            for (int tier = 0; tier <= Roster.MAX_STARS; tier++) {
                roster.stars[id] = tier;
                Battle battle = new Battle(49, 1);
                int before = battle.enemy;
                int base = roster.basePower(id);
                int damage = Math.max(base, battle.prepareCast(id, roster.power(id), base));
                assertEquals(before, battle.enemy);
                int total = 0;
                for (int hit = 0; hit < skill.hits(); hit++) {
                    int part = skill.damage(damage, tier, hit);
                    assertTrue(part > 0, skill.name());
                    total += part;
                }
                assertEquals(Math.round(damage * (1 + .04 * tier)), total);
                if (tier > 0) {
                    assertTrue(skill.radius(tier) > skill.radius(tier - 1));
                    assertTrue(skill.range(tier) > skill.range(tier - 1));
                    assertTrue(skill.sparks(tier) > skill.sparks(tier - 1));
                    assertTrue(skill.scale(tier) > skill.scale(tier - 1));
                }
            }
        }
        assertEquals(Roster.NAMES.length, names.size());
    }

    @Test
    void wingedHammerJumpsTwiceAndTurtlesHaveRetractableLimbs() {
        var hammer = Technique.of(149);
        assertEquals(Technique.Motion.SLAM, hammer.motion());
        assertEquals(2, hammer.hits());
        assertTrue(hammer.path(0, .5).up() > hammer.path(1, .5).up());
        assertTrue(hammer.path(1, .5).up() > 2);
        for (int id : new int[] {21, 66, 96, 156}) {
            assertEquals(Technique.Motion.SHELL, Technique.of(id).motion());
            for (int tier = 0; tier <= Roster.MAX_STARS; tier++) {
                var parts = java.util.Arrays.asList(CompanionGait.of(id, tier).parts());
                assertTrue(parts.contains(CompanionGait.Part.HEAD));
                assertTrue(parts.contains(CompanionGait.Part.LEG));
            }
        }
    }

    @Test
    void healingAndControlRemainInstantWhileDamageWaitsForContact() {
        Battle battle = new Battle(49, 1);
        battle.health = 50;
        int hp = battle.enemy;
        battle.prepareCast(6, 25, 10);
        assertEquals(68, battle.health);
        battle.revived = true;
        battle.prepareCast(10, 25, 10);
        assertFalse(battle.phoenix);
        assertEquals(8, battle.shield);
        assertEquals(40, battle.prepareCast(9, 25, 10));
        assertEquals(1, battle.freeze);
        assertEquals(hp, battle.enemy);
    }
}
