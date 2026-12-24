package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.combat.Loadout;
import pl.mchosting.server.legendy.combat.WeaponSpec;

final class WeaponBookTest {
    @BeforeAll
    static void load() {
        CombatData.load();
    }

    /** The strongest weapon the player has comes first, and an upgrade moves it up. */
    @Test
    void ownWeaponsComeByStrengthAndTheOthersByRarity() {
        var armory = CombatData.armory();
        Loadout loadout = new Loadout(armory.starter());
        loadout.grant(armory.get("terron"));
        loadout.grant(armory.get("raigen"));
        List<WeaponSpec> order = WeaponBook.order(loadout, armory.all());
        assertEquals(armory.all().size(), order.size());
        assertEquals(List.of("raigen", "kazen", "terron"), ids(order.subList(0, 3)));
        for (int k = 4; k < order.size(); k++)
            assertTrue(order.get(k - 1).rarity().compareTo(order.get(k).rarity()) <= 0);
        for (int level = 1; level < WeaponSpec.MAX_LEVEL; level++) loadout.forge("terron");
        assertEquals(
                "terron", WeaponBook.order(loadout, armory.all()).getFirst().id());
    }

    private static List<String> ids(List<WeaponSpec> weapons) {
        return weapons.stream().map(WeaponSpec::id).toList();
    }

    @Test
    void theWayToTheNextLevelIsCountedInHits() {
        assertEquals(60, WeaponBook.hits(0));
        assertEquals(1, WeaponBook.hits(59));
        assertEquals(120, WeaponBook.hits(60));
        assertEquals(0, WeaponBook.hits(Loadout.needed(WeaponSpec.MAX_LEVEL)));
        assertEquals(0, WeaponBook.filled(0));
        assertEquals(9, WeaponBook.filled(59));
        assertEquals(0, WeaponBook.filled(60));
        assertEquals(7, WeaponBook.filled(150));
        assertEquals(WeaponBook.BAR, WeaponBook.filled(Loadout.needed(WeaponSpec.MAX_LEVEL)));
    }
}
