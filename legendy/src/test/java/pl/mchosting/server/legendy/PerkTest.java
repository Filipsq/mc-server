package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.combat.Loadout;
import pl.mchosting.server.legendy.combat.Perk;
import pl.mchosting.server.legendy.combat.WeaponSpec;
import pl.mchosting.server.legendy.combat.WeaponSpec.Slot;

/** Which move opens at which level of the weapon (Fiq 2026-12-23). */
final class PerkTest {
    @Test
    void aNewWeaponHasOnlyItsCombo() {
        assertTrue(Perk.open(Slot.BASIC, 1));
        for (Slot slot : Slot.values()) if (slot != Slot.BASIC) assertFalse(Perk.open(slot, 1), slot.name());
        assertEquals(Optional.of(Perk.HEAVY), Perk.next(1));
    }

    @Test
    void movesOpenOneAfterAnother() {
        int[] levels = {2, 4, 8, 12};
        Slot[] slots = {Slot.HEAVY, Slot.SKILL1, Slot.SKILL2, Slot.ULTIMATE};
        for (int i = 0; i < slots.length; i++) {
            assertFalse(Perk.open(slots[i], levels[i] - 1));
            assertTrue(Perk.open(slots[i], levels[i]));
        }
        assertEquals(16, Perk.next(12).orElseThrow().level);
        assertEquals(20, Perk.next(16).orElseThrow().level);
        assertEquals(Optional.empty(), Perk.next(WeaponSpec.MAX_LEVEL));
    }

    @Test
    void aJumpOverSeveralLevelsOpensAllOfThem() {
        assertEquals(List.of(), Perk.between(4, 7));
        assertEquals(List.of(Perk.SKILL2), Perk.between(7, 8));
        assertEquals(List.of(Perk.HEAVY, Perk.SKILL1), Perk.between(1, 5));
        assertEquals(List.of(), Perk.between(12, 3));
        assertEquals(List.of(Perk.values()), Perk.between(1, WeaponSpec.MAX_LEVEL));
    }

    @Test
    void masteryShortensWhatTheArmourLeaves() {
        assertEquals(.2, Perk.haste(.2, 15), 1e-9);
        assertEquals(.15, Perk.haste(0, 16), 1e-9);
        assertEquals(1 - .8 * .85, Perk.haste(.2, 20), 1e-9);
    }

    /** Everybody starts with one hit for a point: the first new move comes within the first dungeon. */
    @Test
    void theFirstMoveIsCloseByAndTheUltimateIsFar() {
        assertEquals(60, Loadout.needed(Perk.HEAVY.level));
        assertEquals(360, Loadout.needed(Perk.SKILL1.level));
        assertEquals(3960, Loadout.needed(Perk.ULTIMATE.level));
    }

    @Test
    void everyPerkSaysWhatItGives() {
        for (WeaponSpec weapon : CombatData.armory().all())
            for (Perk perk : Perk.values()) {
                assertFalse(perk.title(weapon).isBlank());
                assertTrue(perk.line(weapon).contains(perk.title(weapon)));
                if (perk.slot != null) assertTrue(perk.line(weapon).startsWith(perk.key));
            }
    }
}
