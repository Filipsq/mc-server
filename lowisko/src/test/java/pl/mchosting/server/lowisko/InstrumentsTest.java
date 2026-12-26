package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
        String unknown = Instruments.line(-60, 30, yaw, yaw, 0.25, Set.of(), Optional.empty(), true);
        assertTrue(unknown.contains("Nieznany ląd"), unknown);
        assertTrue(unknown.contains("10 węzłów"), unknown);
        String known = Instruments.line(-60, 30, yaw, yaw, 0.25, Set.of("zatoka"), Optional.empty(), true);
        assertTrue(known.contains("Koralowa Zatoka"), known);
        assertFalse(known.contains("ryba"));
    }

    @Test
    void theSonarTellsWhereTheFishIs() {
        String line = Instruments.line(
                -300, 0, 0, 90, 0.5, Set.of(), Optional.of(new Instruments.Fish("Orka", -340, 0)), true);
        assertTrue(line.contains("⬆ Orka 40 m"), line);
        assertTrue(Instruments.range(1) < Instruments.range(2) && Instruments.range(2) < Instruments.range(3));
        assertEquals(3, Upgrade.ECHOSONDA.most());
    }

    @Test
    void theWayOutOfASettlementIsTheNearestGate() {
        double middle = Lagoon.middle(3);
        assertEquals(
                new Instruments.Fish("Brama do portu", middle + Lagoon.GATE, 0), Instruments.gate(middle + 60, 40));
        assertEquals(new Instruments.Fish("Brama do portu", middle, -Lagoon.GATE), Instruments.gate(middle + 60, -75));
        String line =
                Instruments.line(middle, 100, 0, 0, 0, Set.of(), Optional.of(Instruments.gate(middle, 100)), true);
        assertTrue(line.contains("⬆ Brama do portu 26 m"), line);
        assertFalse(line.contains("Nieznany ląd"), line);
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
