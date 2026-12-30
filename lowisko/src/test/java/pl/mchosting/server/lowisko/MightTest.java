package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/** One number for the angler and one for the fish. */
final class MightTest {

    @Test
    void everythingOneBuysForItAddsUp() {
        Journal journal = new Journal();
        assertEquals(Rod.PATYK.might, Might.of(journal));
        journal.rod = Rod.TROJZAB;
        journal.lure = Lure.PACZEK;
        journal.upgrades.put(Upgrade.WYCIAGARKA, 3);
        assertEquals(Rod.TROJZAB.might + Lure.PACZEK.might + 3 * Upgrade.STRONGER, Might.of(journal));
    }

    /** The rods of an island are enough for the rare fish of its waters, and for the rarest ones one needs a little more. */
    @Test
    void theRodsOfAnIslandAreMadeForItsFish() {
        for (Island island : Island.values()) {
            int strongest = Arrays.stream(Rod.values())
                    .filter(rod -> rod.island == island && !RodShelf.given(rod))
                    .mapToInt(rod -> rod.might)
                    .max()
                    .orElseThrow();
            int rarest = Might.needs(Rarity.values()[Rarity.values().length - 1], island);
            assertTrue(strongest >= Might.needs(Rarity.RZADKA, island), island.label);
            assertTrue(rarest <= strongest + 13, island + ": " + rarest + " with " + strongest);
        }
        // The easy fish of the bar need nothing at all.
        assertEquals(0, Might.needs(Rarity.ZWYKLA, Island.MIASTO));
        assertEquals(0, Might.needs(Rarity.NIEZWYKLA, Island.MIASTO));
    }

    @Test
    void rarerFishAndFartherWatersNeedMore() {
        for (Island island : Island.values()) {
            int before = 0;
            for (Rarity rarity : Rarity.values()) {
                int needs = Might.needs(rarity, island);
                assertTrue(needs >= before, rarity + " " + island);
                if (Tussle.fights(rarity) && island != Island.PORT) {
                    assertTrue(needs > Might.needs(rarity, Island.values()[island.ordinal() - 1]), rarity.name());
                }
                before = needs;
            }
        }
    }

    @Test
    void onePointMissingIsHardAndManyAreHopeless() {
        assertEquals(Might.Odds.GOOD, Might.odds(40, 40));
        assertEquals(Might.Odds.GOOD, Might.odds(40, 90));
        assertEquals(Might.Odds.HARD, Might.odds(40, 39));
        assertEquals(Might.Odds.HARD, Might.odds(40, 34));
        assertEquals(Might.Odds.NONE, Might.odds(40, 33));
    }

    @Test
    void friendsHelpUpToALimit() {
        assertEquals(
                List.of(0, 0, 6, 12, 18, 18, 18),
                List.of(0, 1, 2, 3, 4, 5, 40).stream().map(Might::friends).toList());
    }
}
