package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class InstrumentsTest {

    @Test
    void theArrowPointsFromWhereThePlayerLooks() {
        // Looking south (0), west is to the right and east to the left.
        assertEquals('⬆', Instruments.arrow(0, 0, 0, 0, 50));
        assertEquals('➡', Instruments.arrow(0, 0, 0, -50, 0));
        assertEquals('⬅', Instruments.arrow(0, 0, 0, 50, 0));
        assertEquals('⬇', Instruments.arrow(0, 0, 0, 0, -50));
        assertEquals('⬈', Instruments.arrow(0, 0, 0, -50, 50));
        assertEquals('⬆', Instruments.arrow(0, 0, 90, -50, 0));
        assertEquals('⬆', Instruments.arrow(0, 0, -270, -50, 0));
    }

    @Test
    void namesTheIslandAheadOnlyWhenItWasFound() {
        double yaw = Math.toDegrees(Math.atan2(-Island.ZATOKA.x, Island.ZATOKA.z));
        assertEquals(Optional.of(Island.ZATOKA), Instruments.ahead(-60, 30, yaw));
        String unknown = line(-60, 30, yaw, yaw, 0.25, Set.of(), Optional.empty(), false);
        assertTrue(unknown.contains("Nieznany ląd"), unknown);
        assertTrue(unknown.contains("10 węzłów"), unknown);
        String known = line(-60, 30, yaw, yaw, 0.25, Set.of("zatoka"), Optional.empty(), true);
        assertTrue(known.contains("Koralowa Zatoka"), known);
        // Whoever has the clock does not read the speed twice.
        assertFalse(known.contains("węz"), known);
        assertFalse(known.contains("ryba"));
    }

    @Test
    void theSonarTellsWhereTheFishIs() {
        String line = line(-300, 0, 0, 90, 0.5, Set.of(), Optional.of(new Instruments.Fish("Orka", -340, 0)), true);
        assertTrue(line.contains("⬆ Orka 40 m"), line);
        assertTrue(Instruments.range(1) < Instruments.range(2) && Instruments.range(2) < Instruments.range(3));
        assertEquals(3, Upgrade.ECHOSONDA.most());
    }

    /** The settlements lie beyond the map, and no island is ahead there. */
    @Test
    void inASettlementNoLandIsAhead() {
        String line = line(Lagoon.middle(3) + 0.5, 47.5, 90, 90, 0.2, Set.of(), Optional.empty(), true);
        assertFalse(line.contains(" m"), line);
    }

    /** Everything at once is wider than a small screen: the way to the fish and what the space bar does stay. */
    @Test
    void whatMattersLeastGivesWayOnASmallScreen() {
        Map<Instruments.Part, String> parts = Instruments.parts(
                -154,
                10,
                90,
                90,
                0,
                Set.of(Island.WULKAN.id()),
                Optional.of(new Instruments.Fish("Tuńczyk Błękitny", -200, 60)),
                true,
                true);
        String all = Instruments.line(parts);
        assertTrue(all.contains("płyń") && all.contains("Wulkaniczna Grota") && all.contains("Tuńczyk"), all);
        parts.put(Instruments.Part.FEAT, Instruments.key("zanurz się", 0));
        parts.put(Instruments.Part.SPRINT, Instruments.sprint(new Sprint(), "Ctrl"));
        String fits = Instruments.line(parts);
        assertTrue(Texts.width(Texts.text(fits)) <= Instruments.ROOM, fits);
        assertFalse(fits.contains("Wulkaniczna Grota"), fits);
        assertTrue(fits.contains("Tuńczyk Błękitny") && fits.contains("zanurz się") && fits.contains("zryw"), fits);
        assertFalse(fits.contains("    ") || fits.endsWith(" "), fits);
    }

    private static String line(
            double x,
            double z,
            double bow,
            double look,
            double pace,
            Set<String> found,
            Optional<Instruments.Fish> fish,
            boolean clock) {
        return Instruments.line(Instruments.parts(x, z, bow, look, pace, found, fish, true, clock));
    }

    @Test
    void knotsAreCountedAsInPolish() {
        assertEquals("węzeł", Instruments.knots(1));
        assertEquals("węzły", Instruments.knots(3));
        assertEquals("węzłów", Instruments.knots(5));
        assertEquals("węzłów", Instruments.knots(12));
        assertEquals("węzły", Instruments.knots(22));
        assertEquals("węzłów", Instruments.knots(0));
    }
}
