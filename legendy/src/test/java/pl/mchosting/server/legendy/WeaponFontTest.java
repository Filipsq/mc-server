package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.SquadArt.Digits;
import pl.mchosting.server.legendy.WeaponArt.Hits;
import pl.mchosting.server.legendy.WeaponArt.Sheet;
import pl.mchosting.server.legendy.combat.Perk;
import pl.mchosting.server.legendy.combat.Rarity;
import pl.mchosting.server.legendy.combat.WeaponSpec;

/** The pictures of the weapon windows are in the resource pack where {@link WeaponArt} looks for them. */
final class WeaponFontTest {
    private static DrawnFont font;

    @BeforeAll
    static void font() throws IOException {
        CombatData.load();
        font = new DrawnFont("legendy_bron");
    }

    @Test
    void theFontHoldsTheSheets() {
        font.holds(Sheet.values());
        font.counts(Digits.HITS);
        font.counts(Digits.STATE);
    }

    @Test
    void everyWeaponAndEveryMoveHasAPictureOfItsOwn() {
        var weapons = CombatData.armory().all();
        assertEquals(WeaponArt.WEAPONS, weapons.size());
        Set<Integer> next = new HashSet<>(), moves = new HashSet<>();
        for (WeaponSpec weapon : weapons)
            for (Perk perk : Perk.values()) {
                next.add(WeaponArt.next(weapon, perk));
                if (perk.slot == null) continue;
                moves.add(WeaponArt.move(weapon, perk, true));
                moves.add(WeaponArt.move(weapon, perk, false));
            }
        next.add(WeaponArt.next(weapons.getFirst(), null));
        assertEquals(Sheet.NEXT_NAME.pictures().rows(), next.size());
        // The other pictures of the strip are the combos.
        assertEquals(Sheet.MOVE.pictures().rows(), WeaponArt.WEAPONS + moves.size());
        assertEquals(WeaponArt.WEAPONS, moves.stream().min(Integer::compare).orElseThrow());
        assertEquals(
                WeaponArt.MOVES,
                Stream.of(Perk.values()).filter(p -> p.slot != null).count());
        for (Rarity rarity : Rarity.values()) assertNotNull(WeaponArt.color(rarity));
    }

    @Test
    void hitsAreCountedInPolish() {
        assertEquals(
                "1 trafienie, 2 trafienia, 5 trafień, 12 trafień, 22 trafienia, 112 trafień, 1140 trafień",
                String.join(
                        ", ",
                        Stream.of(1, 2, 5, 12, 22, 112, 1140)
                                .map(n -> n + " " + Hits.of(n).word)
                                .toList()));
    }
}
