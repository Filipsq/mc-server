package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.combat.ArmorPart;
import pl.mchosting.server.legendy.combat.ArmorSet;
import pl.mchosting.server.legendy.combat.ArmorStat;
import pl.mchosting.server.legendy.combat.Wardrobe;

final class ArmorTest {
    @Test
    void theFirstDungeonGivesTheFirstSetWholeAndOnlyOnce() {
        Wardrobe wardrobe = new Wardrobe();
        assertTrue(wardrobe.win(0).gift());
        assertTrue(wardrobe.complete(ArmorSet.GOBLIN));
        assertEquals(ArmorSet.GOBLIN, wardrobe.worn(ArmorPart.HEAD));
        assertNull(wardrobe.win(0).set());
    }

    @Test
    void aRegionGivesFragmentsForAPartAndTheForgeTakesThem() {
        Wardrobe wardrobe = new Wardrobe();
        for (int level = 25; level < 30; level++)
            assertEquals(ArmorSet.KRAGOR, wardrobe.win(level).set());
        assertEquals(6, wardrobe.fragments(ArmorSet.KRAGOR));
        assertTrue(wardrobe.forge(ArmorSet.KRAGOR, ArmorPart.CHEST));
        assertFalse(wardrobe.forge(ArmorSet.KRAGOR, ArmorPart.HEAD));
        assertEquals(2, wardrobe.fragments(ArmorSet.KRAGOR));
        assertEquals(ArmorSet.KRAGOR, wardrobe.worn(ArmorPart.CHEST));
        for (int i = 0; i < 99; i++) wardrobe.win(29);
        assertEquals(12, wardrobe.fragments(ArmorSet.KRAGOR), "no more than the other three parts take");
    }

    @Test
    void aWholeSetOfKragorIsWorthTheOldPathOfStrength() {
        Wardrobe wardrobe = new Wardrobe();
        AdminTools.armor(wardrobe, ArmorSet.KRAGOR);
        assertEquals(.15, wardrobe.bonus().get(ArmorStat.DAMAGE), 1e-9);
        wardrobe.takeOff(ArmorPart.FEET);
        assertEquals(.09, wardrobe.bonus().get(ArmorStat.DAMAGE), 1e-9);
    }

    @Test
    void aWardrobeSurvivesASaveAndABrokenOneIsEmpty() {
        Wardrobe wardrobe = new Wardrobe();
        AdminTools.armor(wardrobe, ArmorSet.NOX);
        wardrobe.win(10);
        wardrobe.takeOff(ArmorPart.LEGS);
        Wardrobe loaded = Wardrobe.load(wardrobe.save());
        assertEquals(wardrobe.save(), loaded.save());
        assertEquals(1, loaded.fragments(ArmorSet.SKELD));
        assertNull(loaded.worn(ArmorPart.LEGS));
        for (String broken : List.of("", "1", "1;a,b,c,d;nox:x:1", "2;;"))
            assertTrue(Wardrobe.load(broken).bonus().lines().isEmpty(), broken);
    }

    @Test
    void hiddenArmourIsNotSeenButCountsAndStaysHiddenAfterASave() {
        Wardrobe wardrobe = new Wardrobe();
        AdminTools.armor(wardrobe, ArmorSet.VEYRA);
        wardrobe.hide(true);
        Wardrobe loaded = Wardrobe.load(wardrobe.save());
        assertTrue(loaded.hidden());
        for (ArmorPart part : ArmorPart.values()) {
            assertNull(loaded.seen(part));
            assertEquals(ArmorSet.VEYRA, loaded.worn(part));
        }
        assertEquals(.1, loaded.bonus().get(ArmorStat.SPEED), 1e-9);
        loaded.hide(false);
        assertFalse(Wardrobe.load(loaded.save()).hidden());
        assertEquals(ArmorSet.VEYRA, loaded.seen(ArmorPart.HEAD));
    }

    @Test
    void puttingAPartOnShowsHiddenArmourAgain() {
        Wardrobe wardrobe = new Wardrobe();
        AdminTools.allArmor(wardrobe);
        for (Runnable puttingOn : List.<Runnable>of(
                () -> wardrobe.wear(ArmorSet.NOX, ArmorPart.HEAD), () -> wardrobe.wearAll(ArmorSet.SKELD))) {
            wardrobe.hide(true);
            wardrobe.takeOff(ArmorPart.FEET);
            assertTrue(wardrobe.hidden());
            puttingOn.run();
            assertFalse(wardrobe.hidden());
        }
    }

    @Test
    void nothingIsTakenOffUnderThePointer() {
        // A window comes up with the pointer over the middle of its lowest row.
        assertEquals(49, ArmorScreen.HELP);
        for (int[] button : List.of(ArmorScreen.ARMOR, ArmorScreen.SHOP, ArmorScreen.DUMMY))
            assertTrue(Arrays.stream(button).noneMatch(slot -> slot == ArmorScreen.HELP));
    }

    @Test
    void theThingsFromTheShopStayOffAfterASaveWithoutTheArmour() {
        Wardrobe wardrobe = new Wardrobe();
        AdminTools.armor(wardrobe, ArmorSet.VEYRA);
        assertFalse(wardrobe.bare());
        wardrobe.strip(true);
        Wardrobe loaded = Wardrobe.load(wardrobe.save());
        assertTrue(loaded.bare());
        assertFalse(loaded.hidden());
        assertEquals(ArmorSet.VEYRA, loaded.seen(ArmorPart.CHEST));
    }

    @Test
    void armourOfThePartyAddsHealthAndHealsAfterARoom() {
        Wardrobe wardrobe = new Wardrobe();
        AdminTools.armor(wardrobe, ArmorSet.ZARODNIK);
        Roster roster = new Roster();
        Battle battle = new Battle(0, 1);
        battle.wear(List.of(wardrobe.bonus()));
        assertEquals(116, battle.vigor);
        assertEquals(116, battle.health);
        battle.hurt(50);
        battle.enemy = 0;
        assertEquals(Battle.Result.CLEAR, battle.tick(List.of(roster)));
        assertEquals(74, battle.health);
    }

    @Test
    void theBonusesOfEveryWholeSetFitUnderTheDummy() {
        for (ArmorSet set : ArmorSet.values()) {
            List<ArmorScreen.Sum> sums = ArmorScreen.sums(set.whole());
            assertEquals(set.whole().lines().size(), sums.size(), set.title);
            for (int i = 0; i < sums.size(); i++) {
                ArmorScreen.Sum sum = sums.get(i);
                assertTrue(sum.end() <= ArmorScreen.SUM_RIGHT && sum.line() < ArmorScreen.SUM_LINES, set.title);
                if (i > 0 && sums.get(i - 1).line() == sum.line())
                    assertTrue(sums.get(i - 1).end() < sum.x(), set.title);
            }
        }
    }

    @Test
    void allArmourLeavesOnWhatIsWorn() {
        Wardrobe wardrobe = new Wardrobe();
        AdminTools.armor(wardrobe, ArmorSet.SKELD);
        wardrobe.hide(true);
        assertEquals(20, AdminTools.allArmor(wardrobe));
        assertEquals(4, wardrobe.worn(ArmorSet.SKELD));
        assertTrue(wardrobe.hidden());
        assertTrue(wardrobe.complete(ArmorSet.NOX));
    }
}
