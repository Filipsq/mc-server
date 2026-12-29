package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class FishCardTest {

    private static final Pattern FACTOR = Pattern.compile("×([0-9]+(?:,[0-9]+)?) za .*");

    private static Catch caught(Species species, int share, Optional<Mutation> mutation, int pays) {
        double kilograms = species.lightest + (species.heaviest - species.lightest) * share / Weight.WHOLE;
        return new Catch(
                species.id(),
                species.island == null ? Island.WULKAN : species.island,
                species.rarity,
                (int) Math.round(kilograms * 1000),
                share,
                mutation,
                true,
                true,
                false,
                false,
                pays);
    }

    private static FishCard card(Species species, Catch fish) {
        return new FishCard(
                new Fish(species, fish.grams() / 1000.0, fish.mutation()), fish, false, fish.pays() == Tussle.TOP, 100);
    }

    private static List<String> lines(FishCard card, int step) {
        return Arrays.stream(PlainTextComponentSerializer.plainText()
                        .serialize(card.after(step))
                        .split("\n", -1))
                .map(String::strip)
                .toList();
    }

    /** What stands on the card can be counted again by the angler and gives the sum below it. */
    @ParameterizedTest
    @EnumSource(Species.class)
    void theLinesGiveTheSum(Species species) {
        for (Weight weight : Weight.values()) {
            List<Optional<Mutation>> kinds = new ArrayList<>(List.of(Optional.empty()));
            if (!species.alone()) {
                Arrays.stream(Mutation.values()).map(Optional::of).forEach(kinds::add);
            }
            for (Optional<Mutation> kind : kinds) {
                for (int pays : Tussle.LADDER) {
                    Catch fish = caught(species, (weight.from + weight.to()) / 2, kind, pays);
                    List<String> lines = lines(card(species, fish), 99);
                    double product = 0;
                    for (String line : lines) {
                        Matcher factor = FACTOR.matcher(line);
                        if (line.endsWith(" za rzadkość")) {
                            product = number(line.replace(" za rzadkość", ""));
                        } else if (factor.matches()) {
                            product *= number(factor.group(1));
                        }
                    }
                    // The parts of a shell are left out twice: before the fight counts and after it.
                    assertTrue(product - fish.value() < 1 + pays / 100.0, String.join(" | ", lines));
                    assertTrue(product - fish.value() > -1e-6 || fish.value() <= 2, String.join(" | ", lines));
                    assertTrue(lines.stream().anyMatch(line -> line.startsWith("= ")), String.join(" | ", lines));
                }
            }
        }
    }

    private static double number(String words) {
        return Double.parseDouble(words.replaceAll("[^0-9,]", "").replace(',', '.'));
    }

    /** One line after another appears, and none of them moves. */
    @Test
    void theCardIsAsHighFromTheFirstStepToTheLast() {
        FishCard card = card(Species.MIECZNIK, caught(Species.MIECZNIK, 800, Optional.of(Mutation.ZLOTA), Tussle.TOP));
        List<String> all = lines(card, card.steps());
        assertEquals(card.lines(), all.size());
        for (int step = 0; step < card.steps(); step++) {
            List<String> now = lines(card, step);
            assertEquals(all.size(), now.size());
            for (int i = 0; i < now.size(); i++) {
                assertTrue(now.get(i).isEmpty() || now.get(i).equals(all.get(i)), "step " + step + ": " + now);
            }
        }
        assertTrue(lines(card, card.steps() - 1).stream().noneMatch(line -> line.startsWith("= ")), "the sum is last");
    }

    /** Beside every fish there is as much room as the widest card needs. */
    @Test
    void noCardIsTooWideForTheScreen() {
        for (Species species : Species.values()) {
            for (Mutation mutation : Mutation.values()) {
                FishCard card = card(species, caught(species, 3_900, Optional.of(mutation), Tussle.TOP));
                assertTrue(FishShow.wide(card) < 3.9, species.label + " " + FishShow.wide(card));
            }
        }
    }

    @Test
    void aStolenFishIsWorthHalfAndSaysSo() {
        Species species = Species.of(Island.FIORD, Rarity.RZADKA).getFirst();
        Catch fish = caught(species, 500, Optional.empty(), Tussle.TOP);
        Catch stolen = Theft.stolen(fish);
        Fish seen = stolen.seen().orElseThrow();
        List<String> lines = lines(FishCard.stolen(seen, stolen), 99);
        assertTrue(lines.contains("Kradziona: połowa ceny"), String.join(" | ", lines));
        assertTrue(lines.stream().noneMatch(line -> line.contains("XP")), String.join(" | ", lines));
        assertEquals(fish.grams() / 1000.0, seen.kilograms(), 0.01);

        lines = lines(FishCard.stolen(seen, Theft.stolen(fish.paid(Catch.PLAIN))), 99);
        assertTrue(lines.contains("×0,5 bo kradziona"), String.join(" | ", lines));

        lines = lines(FishCard.back(seen, fish, "Ciebie"), 99);
        assertTrue(lines.contains("Wraca do: Ciebie"), String.join(" | ", lines));
    }
}
