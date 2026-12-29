package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.combat.ArmorSet;
import pl.mchosting.server.legendy.combat.Loadout;
import pl.mchosting.server.legendy.combat.Wardrobe;

class LegendyResetTest {
    @Test
    void companionsGoAndCloversStay() {
        Roster roster = new Roster();
        roster.gems = 9000;
        roster.unlocked = 30;
        roster.discover(170);
        assertEquals(Optional.empty(), LegendyReset.roster(roster.save()));

        roster.clover = 3;
        String after = LegendyReset.roster(roster.save()).orElseThrow();
        Roster fresh = new Roster();
        fresh.clover = 3;
        assertEquals(fresh.save(), Roster.load(after).save());
        assertEquals(Optional.of(after), LegendyReset.roster(after));
        assertThrows(IllegalArgumentException.class, () -> LegendyReset.roster(""));
    }

    @Test
    void onlyWhatMcoinsPaidForStaysInTheSatchel() {
        Satchel crystals = new Satchel();
        crystals.buy(Ware.STRENGTH_TALISMAN, 3000, true, 1, 1);
        crystals.gift(2);
        assertEquals(Optional.empty(), LegendyReset.satchel(crystals.save()));

        Satchel both = new Satchel();
        both.buy(Ware.STRENGTH_TALISMAN, 3000, true, 1, 1);
        both.buy(Ware.STRENGTH_TALISMAN, 300, false, 2, 1);
        both.buy(Ware.LUCK_TALISMAN, 100, false, 3, 1);
        both.buy(Ware.LUCK_TALISMAN, 12000, true, 4, 1);
        both.buy(Ware.LUCK_TALISMAN, 35000, true, 5, 1);
        both.buy(Ware.ARMOR_TALISMAN, 3000, true, 6, 1);
        both.buy(Ware.EGGS, 20, false, 7, 1);
        String after = LegendyReset.satchel(both.save()).orElseThrow();
        Satchel left = Satchel.load(after);
        assertEquals(2, left.level(Ware.STRENGTH_TALISMAN), "the level paid with mcoins needs the one below");
        assertEquals(1, left.level(Ware.LUCK_TALISMAN));
        assertEquals(0, left.level(Ware.ARMOR_TALISMAN));
        assertEquals(both.left(Ware.EGGS), left.left(Ware.EGGS));
        assertEquals(420, left.spentMcoins());
        assertEquals(0, left.spentCrystals());
        assertEquals(Optional.of(after), LegendyReset.satchel(after));
    }

    @Test
    void aLevelPaidWithMcoinsStaysAlsoAfterAnAdminEmptiedTheSatchel() {
        Satchel satchel = new Satchel();
        satchel.buy(Ware.STRENGTH_TALISMAN, 3000, true, 1, 1);
        satchel.empty();
        satchel.buy(Ware.STRENGTH_TALISMAN, 100, false, 2, 1);

        Satchel left = Satchel.load(LegendyReset.satchel(satchel.save()).orElseThrow());

        assertEquals(1, left.level(Ware.STRENGTH_TALISMAN));
    }

    @Test
    void undoAddsWhatMcoinsPaidForSince() {
        Satchel before = new Satchel();
        before.buy(Ware.LUCK_TALISMAN, 100, false, 1, 1);
        before.buy(Ware.LUCK_TALISMAN, 12000, true, 2, 1);
        before.buy(Ware.EGGS, 20, false, 3, 1);
        Satchel now = Satchel.load(LegendyReset.satchel(before.save()).orElseThrow());
        while (now.freeEgg()) {}
        now.buy(Ware.LUCK_TALISMAN, 300, false, 4, 2);
        now.buy(Ware.ARMOR_TALISMAN, 3000, true, 5, 2);
        now.buy(Ware.EGGS, 20, false, 6, 2);

        String saved = LegendyReset.satchelBack(before.save(), now.save());

        Satchel after = Satchel.load(saved);
        assertEquals(3, after.level(Ware.LUCK_TALISMAN), "two levels from before and the one bought since");
        assertEquals(0, after.level(Ware.ARMOR_TALISMAN), "crystals were of the progress that goes");
        assertEquals(2 * before.left(Ware.EGGS), after.left(Ware.EGGS));
        assertEquals(440, after.spentMcoins());
        assertEquals(12000, after.spentCrystals());
        assertEquals(5, after.purchases().size());
        assertEquals(6, after.purchases().getFirst().minute());
        assertEquals(before.save(), LegendyReset.satchelBack(before.save(), before.save()));

        Roster roster = new Roster();
        roster.gems = 9000;
        roster.clover = 1;
        Roster later = new Roster();
        later.clover = 4;
        Roster both = Roster.load(LegendyReset.rosterBack(roster.save(), later.save()));
        assertEquals(9000, both.gems);
        assertEquals(4, both.clover);
    }

    @Test
    void weaponsAndArmourGoAndSettingsStay() {
        CombatData.load();
        Loadout loadout = Loadout.load(null, CombatData.armory());
        loadout.train(loadout.equipped(), 5000);
        assertEquals(Optional.empty(), Loadout.settings(loadout.save()));
        assertEquals(Optional.empty(), Loadout.settings("broken"));
        loadout.volume = 40;
        loadout.others = 2;
        String after = Loadout.settings(loadout.save()).orElseThrow();
        Loadout fresh = Loadout.load(after, CombatData.armory());
        assertEquals(40, fresh.volume);
        assertEquals(2, fresh.others);
        assertEquals(1, fresh.state(fresh.equipped()).level());
        assertEquals(1, fresh.owned().size());
        assertEquals(Optional.of(after), Loadout.settings(after));

        Wardrobe wardrobe = new Wardrobe();
        wardrobe.give(ArmorSet.GOBLIN);
        assertEquals(Optional.empty(), LegendyReset.wardrobe(wardrobe.save()));
        wardrobe.strip(true);
        String bare = LegendyReset.wardrobe(wardrobe.save()).orElseThrow();
        assertTrue(Wardrobe.load(bare).bare());
        assertFalse(Wardrobe.load(bare).complete(ArmorSet.GOBLIN));
        assertEquals(Optional.of(bare), LegendyReset.wardrobe(bare));
    }
}
