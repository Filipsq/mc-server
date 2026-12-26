package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Everything that comes from a table fits its place in the windows and can be written with the letters of the pack. */
final class WindowArtTest {

    /** From the picture of the thing to the right edge of the plate. */
    private static final double NAME = 97;

    /** The big plate at the bottom, and how many lines it has above the last one. */
    private static final double PLATE = 150;

    private static final int LINES = 3;

    private static void fits(WindowArt.Size size, String words, double most) {
        words.codePoints()
                .filter(code -> code != ' ')
                .forEach(code -> assertTrue(
                        WindowArt.knows(size, code), "no letter " + Character.toString(code) + " in " + size));
        double width = WindowArt.width(size, words);
        assertTrue(width <= most, words + " is " + width + " pixels wide, the place has " + most);
    }

    private static void told(String words) {
        List<String> lines = WindowArt.lines(WindowArt.Size.S, words, PLATE);
        assertTrue(lines.size() <= LINES, words);
        lines.forEach(line -> fits(WindowArt.Size.S, line, PLATE));
    }

    @Test
    void namesAndDescriptionsOfAllThingsFit() {
        for (Rod rod : Rod.values()) {
            fits(WindowArt.Size.M, rod.label.replace("Wędka ", ""), NAME);
            if (rod.power != Power.BRAK) {
                fits(WindowArt.Size.M, "Moc: " + rod.power.label, PLATE);
                told(rod.power.words);
            }
        }
        for (Boat boat : Boat.values()) {
            fits(WindowArt.Size.M, boat.label, NAME);
        }
        for (Upgrade upgrade : Upgrade.values()) {
            fits(WindowArt.Size.M, upgrade.label, NAME);
            told(upgrade.words);
        }
        for (Island island : Island.values()) {
            // The header ends where the shells begin.
            fits(WindowArt.Size.S, island.label, 95);
        }
    }

    @Test
    void theLongestPricesFitTheirButton() {
        long most = 0;
        for (Rod rod : Rod.values()) most = Math.max(most, rod.price);
        for (Boat boat : Boat.values()) most = Math.max(most, boat.price);
        for (Upgrade upgrade : Upgrade.values()) most = Math.max(most, upgrade.price(upgrade.most()));
        assertTrue(most >= 100_000);
        fits(WindowArt.Size.M, "Kup" + Market.number(9_999_999), 80);
        fits(WindowArt.Size.L, "+" + Market.number(999_999_999), 145);
    }

    @Test
    void polishNumbersOfThings() {
        assertEquals("1 muszelka", Words.shells(1));
        assertEquals("3 muszelki", Words.shells(3));
        assertEquals("12 muszelek", Words.shells(12));
        assertEquals("22 muszelki", Words.shells(22));
        assertEquals("25 muszelek", Words.shells(25));
        assertEquals("1 ryba", Words.fish(1));
        assertEquals("4 ryby", Words.fish(4));
        assertEquals("112 ryb", Words.fish(112));
    }
}
