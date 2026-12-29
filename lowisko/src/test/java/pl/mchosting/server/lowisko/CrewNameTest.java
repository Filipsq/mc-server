package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

final class CrewNameTest {

    @Test
    void ordinaryNamesAreFine() {
        for (String name : List.of(
                "Wesołe Mewy",
                "Łódź",
                "ABC",
                "Moby Dick",
                "Gwałtowne Fale",
                "Leszczyny",
                "Sekstans",
                "Oporni",
                "Naziemni",
                "Ciotki Klotki",
                "Duplikaty",
                "Zażółć gęślą",
                "Kapitan 7",
                "Szuka Skarbów",
                "Rybki z Pucka",
                "1234567890123456".substring(0, 12) + "a")) {
            assertEquals(java.util.Optional.empty(), CrewName.wrong(name), name);
        }
    }

    @Test
    void someThingsAreNoNames() {
        for (String name : List.of(
                "",
                "ab",
                "abcdefghijklmnopq",
                " Mewy",
                "Mewy ",
                "Me  wy",
                "<red>Mewy",
                "Mewy!",
                "Me\nwy",
                "123",
                "Мewy",
                "🐟🐟🐟",
                "Kurwy",
                "K u r w y",
                "KURW4",
                "Chuje",
                "Pierd0ły",
                "J3bani",
                "Kut4sy")) {
            assertTrue(CrewName.wrong(name).isPresent(), name);
        }
    }

    @Test
    void theSameNameIsTheSameWithoutAccentsAndSpaces() {
        assertEquals("wesolemewy", CrewName.key("Wesołe Mewy"));
        assertEquals(CrewName.key("ŻÓŁTE ŁODZIE"), CrewName.key("zolte lodzie"));
        assertNotEquals(CrewName.key("Mewy"), CrewName.key("Mewy 2"));
        assertEquals("Wesołe Mewy", CrewName.neat("  Wesołe   Mewy "));
    }
}
