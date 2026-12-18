package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class PenWaveTest {
    @Test
    void waveStartsAtTheGateAndReachesFartherRowsLater() {
        assertEquals(0, PenWave.start(0, 0));
        assertTrue(PenWave.start(5, 0) > PenWave.start(4, 0));
        assertEquals(PenWave.start(5, 0), PenWave.start(-5, 0));
        assertTrue(PenWave.start(3, 9) > PenWave.start(3, 0));
        assertEquals(PenWave.start(2, 0) + PenWave.FLIP_FRAMES, PenWave.end(PenWave.start(2, 0)));
    }

    @Test
    void wholePenIsRebuiltInAboutThreeSeconds() {
        int last = PenWave.end(PenWave.start(Plot.PEN_DEPTH + Plot.YARD_DEPTH, Plot.UPPER_FLOOR + 4));
        assertTrue(last * 2 <= 70, "frames: " + last);
    }

    @Test
    void rainbowGoesThroughPureColours() {
        assertEquals(0xFF0000, PenWave.rainbow(0));
        assertEquals(0x00FF00, PenWave.rainbow(1 / 3.0));
        assertEquals(0x0000FF, PenWave.rainbow(2 / 3.0));
        assertEquals(0xFF0000, PenWave.rainbow(1));
    }
}
