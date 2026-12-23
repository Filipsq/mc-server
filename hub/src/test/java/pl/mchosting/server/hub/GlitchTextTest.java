package pl.mchosting.server.hub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.random.RandomGenerator;
import org.junit.jupiter.api.Test;

class GlitchTextTest {

    private static final String NAME = "Przeklęty Las";

    private final GlitchText text = new GlitchText(NAME, RandomGenerator.of("L64X128MixRandom"));

    @Test
    void theWholeNameBreaksAtTheStartOfARound() {
        text.step();
        for (int i = 0; i < NAME.length(); i++) {
            assertEquals(NAME.charAt(i) == ' ', text.look(i) == GlitchText.Look.CLEAR, "letter " + i);
        }
    }

    @Test
    void mostOfTheNameCanBeReadBetweenTheRounds() {
        int decoded = GlitchText.ALL_BROKEN + NAME.length() + 1;
        for (int step = 0; step < GlitchText.ROUND; step++) {
            text.step();
            if (step < decoded) {
                continue;
            }
            int clear = 0;
            for (int i = 0; i < NAME.length(); i++) {
                if (text.look(i) == GlitchText.Look.CLEAR) {
                    assertEquals(NAME.charAt(i), text.at(i));
                    clear++;
                }
            }
            assertTrue(clear >= NAME.length() - 3, "only " + clear + " letters at step " + step);
        }
    }
}
