package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

final class GaitTest {

    private static final List<Rarity> BAR = List.of(Rarity.ZWYKLA, Rarity.NIEZWYKLA);

    @Test
    void everyIslandHasAllHabits() {
        for (Island island : Island.values()) {
            for (Rarity rarity : BAR) {
                EnumSet<Gait> habits = EnumSet.noneOf(Gait.class);
                Species.of(island, rarity).forEach(species -> habits.add(Gait.of(species)));
                assertEquals(EnumSet.allOf(Gait.class), habits, island + " " + rarity);
            }
        }
    }

    @Test
    void noFishIsWilderThanTheBarAllows() {
        for (Gait swim : Gait.values()) {
            for (Island island : Island.values()) {
                for (Rarity rarity : BAR) {
                    Rarity.Fight fight = swim.fight(rarity.fight, island);
                    String who = swim + " " + island + " " + rarity + " " + fight;
                    assertTrue(fight.speed() <= Gait.FASTEST, who);
                    assertTrue(fight.dashMax() <= Gait.FARTHEST && fight.dashMin() < fight.dashMax(), who);
                    assertTrue(fight.restMin() >= 10 && fight.restMin() < fight.restMax(), who);
                    assertEquals(rarity.fight.gain(), fight.gain(), who);
                }
            }
        }
    }

    @Test
    void theCalmFishOfThePortIsAsItAlwaysWas() {
        for (Rarity rarity : BAR) {
            assertEquals(rarity.fight, Gait.SPOKOJNA.fight(rarity.fight, Island.PORT));
        }
    }

    /** With the first stick and a usual connection hardly any fish gets away, whatever swims there. */
    @Test
    void everyFishCanBeCaughtWithTheFirstStick() {
        for (Gait swim : Gait.values()) {
            for (Island island : Island.values()) {
                Rarity.Fight fight = swim.fight(Rarity.NIEZWYKLA.fight, island);
                // Seeds next to each other would send the first dash the same way every time.
                SplittableRandom seeds = new SplittableRandom(1);
                long won = Arrays.stream(new int[1000])
                        .filter(any -> {
                            java.util.Random random = new java.util.Random(seeds.nextLong());
                            Reel reel =
                                    new Reel(fight, FightLevel.SREDNI, Grip.of(0.32), false, false, Power.BRAK, random);
                            return ReelTest.wins(reel, 9, random);
                        })
                        .count();
                assertTrue(won >= 970, swim + " " + island + " " + won);
            }
        }
    }
}
