package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** A name in the middle of the screen is never cut off at its edges. */
final class TextsTest {

    @Test
    void everyNameFitsAcrossTheScreen() {
        Stream.of(
                        Arrays.stream(Rod.values()).map(rod -> rod.label),
                        Arrays.stream(Boat.values()).map(boat -> boat.label),
                        Arrays.stream(Lure.values()).map(lure -> lure.label),
                        Arrays.stream(Animal.values()).map(animal -> animal.label + "!"),
                        Sea.sights().stream().map(Isle.Sight::label))
                .flatMap(names -> names)
                .forEach(name -> assertTrue(Texts.fits(name, false), name));
    }

    @Test
    void whatANewAnimalGivesFitsBelowTheTitle() {
        for (Animal animal : Animal.values()) {
            assertTrue(Texts.width(animal.brief(), false) * 2 <= Texts.SCREEN, animal.brief());
        }
    }

    @Test
    void aLongTitleLosesItsBoldLetters() {
        assertTrue(Texts.fits("NOWY ZWIERZAK!", true));
        assertFalse(Texts.fits("Wędka Szczęściarza", true));
        assertTrue(Texts.fits("Wędka Szczęściarza", false));
        assertFalse(Texts.fits("Grota Kamiennego Żółwia", false));
    }
}
