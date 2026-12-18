package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class DiceRollTest {
    @Test
    void doublesAdvanceExactlyOneTier() {
        var rng = new java.util.Random(763);
        for (var event : SafariEvent.values()) {
            for (int i = 0; i < 100; i++) {
                var roll = DiceRoll.roll(Species.values()[0], i * i, event, rng);
                int tier = roll.specimen().rarity().ordinal();
                assertEquals(
                        Math.min(tier + 1, Rarity.values().length - 1),
                        roll.rounds().size());
                for (int j = 0; j < roll.rounds().size(); j++) {
                    var pair = roll.rounds().get(j);
                    assertEquals(j < tier, pair.upgrade());
                    assertTrue(pair.left() >= 1 && pair.left() <= 6 && pair.right() >= 1 && pair.right() <= 6);
                }
                if (event == SafariEvent.GHOST)
                    assertNotEquals(Finish.ZWYKLY, roll.specimen().finish());
            }
        }
    }

    @Test
    void luckIncreasesDoubles() {
        var rng = new java.util.Random(12);
        for (double luck : new double[] {0, 1e20}) {
            var roll = DiceRoll.roll(Species.values()[0], luck, null, rng);
            assertEquals(luck > 0, roll.rounds().getFirst().upgrade());
        }
    }
}
