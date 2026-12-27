package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class WeightTest {

    @Test
    void everyClassIsAsRareAsItSays() {
        Map<Weight, Integer> caught = new EnumMap<>(Weight.class);
        for (int i = 0; i < Weight.ALL; i++) {
            Weight weight = Weight.of((int) (Weight.share((i + 0.5) / Weight.ALL) * Weight.WHOLE));
            caught.merge(weight, 1, Integer::sum);
        }
        for (Weight weight : Weight.values()) {
            // A fish at the very edge may be rounded into the class below.
            assertEquals(weight.chance, caught.get(weight), 1 + weight.chance / 100.0, weight.label);
        }
        assertEquals(Weight.MOST / (double) Weight.WHOLE, Weight.share(1), 1e-9);
    }

    @Test
    void aHeavierFishIsNeverSmallerCheaperOrLighter() {
        for (int i = 1; i <= Weight.ALL; i++) {
            assertTrue(Weight.share(i / (double) Weight.ALL) >= Weight.share((i - 1) / (double) Weight.ALL));
        }
        for (int share = 1; share <= Weight.MOST; share++) {
            assertTrue(Weight.worth(share) >= Weight.worth(share - 1), "worth of " + share);
            double grows = Weight.size(share / 1_000.0) - Weight.size((share - 1) / 1_000.0);
            assertTrue(grows >= 0 && grows < 0.01, "size of " + share);
        }
    }

    /** From class to class a fish is rarer from the middle on and always dearer; a monster is worth twenty others. */
    @Test
    void theHeavierTheRarerAndTheDearer() {
        for (int i = 1; i < Weight.values().length; i++) {
            Weight weight = Weight.values()[i];
            Weight below = Weight.values()[i - 1];
            assertTrue(weight.pays > below.pays, weight.label);
            if (i > Weight.SREDNIA.ordinal()) {
                assertTrue(weight.chance * 1.5 < below.chance, weight.label);
            }
        }
        assertEquals(100, Weight.SREDNIA.pays);
        assertEquals(2_000, Weight.POTWOR.pays);
    }

    /** What the prices of the rarities are balanced with: all in all the weight brings a little more than nothing. */
    @Test
    void onAverageTheWeightChangesLittle() {
        double sum = 0;
        for (int i = 0; i < Weight.ALL; i++) {
            sum += Weight.worth((int) (Weight.share((i + 0.5) / Weight.ALL) * Weight.WHOLE));
        }
        assertEquals(115, sum / Weight.ALL, 3);
    }

    @ParameterizedTest
    @EnumSource(Weight.class)
    void everySpeciesComesInEveryClass(Weight weight) {
        for (Species species : Species.values()) {
            double share = (weight.from + weight.to()) / 2.0 / Weight.WHOLE;
            double kilograms = species.lightest + (species.heaviest - species.lightest) * share;
            Fish fish = new Fish(species, kilograms, Optional.empty());
            assertEquals(weight, fish.weight(), species.label);
            assertEquals(weight, Weight.of(species, kilograms), species.label);
            assertTrue(fish.size() > 0.6 && fish.size() < 2.2, species.label);
        }
    }
}
