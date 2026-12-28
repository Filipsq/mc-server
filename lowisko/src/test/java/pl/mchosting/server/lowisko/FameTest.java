package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

class FameTest {

    private static Catch fish(Species species, Weight weight) {
        int share = (weight.from + weight.to()) / 2;
        double kilograms = species.lightest + (species.heaviest - species.lightest) * share / Weight.WHOLE;
        return new Catch(
                species.id(),
                species.island == null ? Island.WULKAN : species.island,
                species.rarity,
                (int) Math.round(kilograms * 1000),
                share,
                Optional.empty(),
                false,
                false);
    }

    private static String told(Catch fish, String name) {
        return PlainTextComponentSerializer.plainText()
                .serialize(MiniMessage.miniMessage()
                        .deserialize(Fame.of(fish).orElseThrow(), Placeholder.unparsed("imie", name)));
    }

    /** Everybody hears of the oldest kinds and of monsters, and of nothing else: it has to stay something special. */
    @Test
    void onlyAWonderIsTold() {
        for (Species species : Species.values()) {
            for (Weight weight : Weight.values()) {
                boolean wonder = weight == Weight.POTWOR || species.rarity.compareTo(Rarity.PRADAWNA) >= 0;
                assertEquals(wonder, Fame.of(fish(species, weight)).isPresent(), species.label + ", " + weight.label);
            }
        }
    }

    @Test
    void theWordsAreRightAndTheNameIsOnlyAName() {
        assertEquals(
                "★ Na wędkę gracza <red>Fiq trafia Sekretna ryba: Gumowa Kaczka,",
                told(fish(Species.KACZKA, Weight.SREDNIA), "<red>Fiq").replaceAll(", .*", ","));
        String both = told(fish(Species.KACZKA, Weight.POTWOR), "Fiq");
        assertTrue(both.contains("Sekretna ryba i potwór"), both);
        for (Species species : Species.values()) {
            String monster = told(fish(species, Weight.POTWOR), "Fiq");
            assertTrue(monster.contains(species.label) && monster.contains("muszel"), monster);
            assertFalse(monster.contains("<") || monster.contains(">"), monster);
        }
    }
}
