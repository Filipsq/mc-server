package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.combat.Loadout;
import pl.mchosting.server.legendy.combat.WeaponSpec;

final class AdminToolsTest {
    @Test
    void crystalsNeverGoBelowZeroOrOverflow() {
        Roster roster = new Roster();
        assertEquals(1150, AdminTools.addGems(roster, 1000));
        assertEquals(0, AdminTools.addGems(roster, -5000));
        assertEquals(Integer.MAX_VALUE, AdminTools.addGems(roster, Long.MAX_VALUE / 2));
    }

    @Test
    void shellsAndASureRainbowEgg() {
        Roster roster = new Roster();
        assertEquals(25, AdminTools.addShells(roster, 25));
        assertEquals(0, AdminTools.addShells(roster, -40));
        AdminTools.sureEgg(roster);
        var drop = UltimateEgg.open(roster, new java.util.Random(2));
        assertEquals(UltimateEgg.Prize.ULTIMATE, drop.prize());
        assertEquals(0, roster.shells);
    }

    @Test
    void dungeonsOpenUpToTheChosenOne() {
        Roster roster = new Roster();
        assertEquals(10, AdminTools.unlockUpTo(roster, 10));
        assertEquals(9, roster.unlocked);
        assertEquals(50, AdminTools.unlockUpTo(roster, 99));
        assertEquals(49, roster.unlocked);
        assertEquals(1, AdminTools.unlockUpTo(roster, 0));
    }

    @Test
    void allCompanionsKeepTheTeamAndSurviveASave() {
        Roster roster = new Roster();
        assertEquals(Roster.NAMES.length - 1, AdminTools.allCompanions(roster, 10));
        assertEquals(java.util.List.of(0), roster.team);
        assertTrue(roster.merge(42));
        Roster loaded = Roster.load(roster.save());
        assertEquals(1, loaded.stars[42]);
        assertEquals(8, loaded.copies[42]);
        assertEquals(0, AdminTools.allCompanions(loaded, 0));
    }

    @Test
    void everyWeaponJoinsAndLevelsAreSetExactly() {
        var armory = CombatData.armory();
        Loadout loadout = new Loadout(armory.starter());
        assertEquals(armory.all().size() - 1, AdminTools.allWeapons(loadout, armory));
        assertEquals(0, AdminTools.allWeapons(loadout, armory));
        String id = armory.starter().id();
        assertEquals(7, AdminTools.setLevel(loadout, id, 7));
        assertEquals(WeaponSpec.MAX_LEVEL, AdminTools.setLevel(loadout, id, 99));
        assertEquals(1, AdminTools.setLevel(loadout, id, 1));
        assertEquals(0, AdminTools.setLevel(loadout, "nie-ma", 5));
        AdminTools.masterWeapons(loadout, armory);
        for (WeaponSpec weapon : armory.all())
            assertEquals(WeaponSpec.MAX_LEVEL, loadout.state(weapon.id()).level());
    }

    @Test
    void enemyKindsCanBeTypedWithoutPolishLetters() {
        assertEquals("lucznik", AdminTools.key("Łucznik"));
        assertEquals("skrytobojca", AdminTools.key("Skrytobójca"));
        assertEquals(1, AdminTools.role("lucznik"));
        assertEquals(1, AdminTools.role("Łucznik"));
        assertEquals(3, AdminTools.role("skrytobojca"));
        assertEquals(-1, AdminTools.role("smok"));
        for (int role = 0; role < Pack.NAMES.length; role++)
            assertEquals(role, AdminTools.role(AdminTools.key(Pack.NAMES[role])));
    }

    @Test
    void theTestArenaNeverEndsAFight() {
        Battle battle = new Battle(0, 1);
        battle.practice = true;
        battle.enemy = 0;
        assertEquals(Battle.Result.FIGHT, battle.tick(java.util.List.of(new Roster()), true, false, () -> {}));
        assertEquals(1, battle.wave);
        battle.hurt(500);
        assertEquals(100, battle.health);
        assertEquals(1, battle.knockouts);
        battle.freeze = 2;
        battle.tick(java.util.List.of(), true, false, () -> {});
        assertEquals(1, battle.freeze);
    }
}
