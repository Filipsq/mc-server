package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

/** Descriptions under the cursor: long lines continue on the next one, colours stay, no double empty lines. */
class TooltipTest {
    private static List<String> plain(List<Component> lines) {
        return lines.stream()
                .map(PlainTextComponentSerializer.plainText()::serialize)
                .toList();
    }

    @Test
    void aShortLineStaysAsItIs() {
        Component line = LegendStyle.text("<!italic><#F6C453>Cena: <#F1F5FF>116");
        assertEquals(List.of(line), Tooltip.wrap(line, Tooltip.WIDTH));
    }

    @Test
    void aLongLineIsCutAtSpacesAndNothingIsLost() {
        String text = "Efekty innych graczy: pełne, uproszczone albo ukryte. Obrażenia i zasięg są zawsze takie same, "
                + "a ostrzeżenia bossów widać na każdym ustawieniu.";
        List<Component> lines = Tooltip.wrap(LegendStyle.text(text), Tooltip.WIDTH);
        assertTrue(lines.size() > 1);
        for (Component line : lines) assertTrue(Tooltip.width(line) <= Tooltip.WIDTH + 8, line.toString());
        assertEquals(
                text, String.join(" ", plain(lines).stream().map(String::strip).toList()));
    }

    @Test
    void aSeparatorNeverStartsOrEndsALineAndNumbersStayWithTheirWord() {
        List<String> lines = plain(Tooltip.wrap(LegendStyle.text("Fale wiru ×4 • zasięg 20,0 • promień 2,7"), 90));
        for (String line : lines) {
            assertTrue(!line.strip().startsWith("•") && !line.strip().endsWith("•"), line);
            assertTrue(!Character.isDigit(line.strip().charAt(0)), line);
        }
    }

    @Test
    void coloursAndPlayersTextSurviveTheCut() {
        Component line = LegendStyle.text(
                "<#F6C453>Gildia: <guild> <#64E99B>zaprasza Cię do wspólnej gry w Legendach",
                Placeholder.unparsed("guild", "<red>Smoki"));
        List<Component> lines = Tooltip.wrap(line, 100);
        assertTrue(lines.size() > 1);
        assertTrue(plain(lines).getFirst().contains("<red>Smoki"), "tags of a player stay plain text");
        Component last = lines.getLast();
        while (!last.children().isEmpty()) last = last.children().getLast();
        assertEquals(TextColor.fromHexString("#64E99B"), last.color());
    }

    @Test
    void emptyLinesNeverComeInPairsNorAtTheEnds() {
        Component a = Component.text("a"), none = Component.empty();
        assertEquals(List.of("a", "", "a"), plain(Tooltip.lines(List.of(none, a, none, none, a, none))));
    }

    @Test
    void aCompanionsSkillIsOneLinePerEffect() {
        assertEquals(1, Roster.skills(0).size());
        assertEquals(2, Roster.skills(20).size());
        assertEquals(
                "Zasadzka: zatrzymanie i podwójny cios",
                plain(List.of(LegendStyle.text(Roster.skills(20).get(0)))).getFirst());
    }
}
