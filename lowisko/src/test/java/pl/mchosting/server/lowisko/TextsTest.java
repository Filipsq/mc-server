package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Optional;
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

    /** A fish that has fallen out of somebody is called by its name, see {@link Thieves}. */
    @Test
    void theNameOfAStolenFishFits() {
        for (Species species : Species.values()) {
            String name = Thieves.name(Fish.of(species, Optional.empty(), 0.5));
            assertTrue(Texts.fits(species.label, name.contains("<b>")), name);
        }
        assertTrue(Texts.fits("Czarna flaga!", true));
        assertTrue(Texts.width("Zarzuć w złoty krąg: kto pierwszy?", false) * 2 <= Texts.SCREEN);
        assertTrue(Texts.width("Zarzuć w złoty krąg, a wróci!", false) * 2 <= Texts.SCREEN);
        assertTrue(Texts.width("Prawy: szarpnij, lewy: puść", false) * 2 <= Texts.SCREEN);
    }

    @Test
    void aLongTitleLosesItsBoldLetters() {
        assertTrue(Texts.fits("NOWY ZWIERZAK!", true));
        assertFalse(Texts.fits("Wędka Szczęściarza", true));
        assertTrue(Texts.fits("Wędka Szczęściarza", false));
        // It would fit across a big screen, but not across the window the game starts in.
        assertFalse(Texts.fits("Wędka Wielorybnika", true));
        assertTrue(Texts.fits("Wędka Wielorybnika", false));
        assertFalse(Texts.fits("Grota Kamiennego Żółwia", false));
    }
}
