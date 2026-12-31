package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

final class EngineTest {

    private static List<Engine> all() {
        List<Engine> all = new ArrayList<>();
        for (Boat boat : Boat.values()) {
            Engine.of(boat).ifPresent(all::add);
            all.add(Engine.water(boat));
        }
        return all;
    }

    @Test
    void whatHasNoOarsHasAVoiceOfItsOwn() {
        for (Boat boat : Boat.values()) {
            boolean rowed = boat == Boat.TRATWA || boat == Boat.LODZ || boat == Boat.SMOCZA;
            assertEquals(!rowed, Engine.of(boat).isPresent(), boat.label);
        }
    }

    @Test
    void theRunsMeetExactlyOnATick() {
        for (Engine engine : all()) {
            for (double fast = Engine.SILENT; fast < 3; fast += 0.01) {
                assertEquals(engine.run(), engine.every(fast) * engine.pitch(fast), 1e-9, engine.cue() + " " + fast);
                // The game plays nothing lower than half and nothing higher than twice as high.
                assertTrue(
                        engine.pitch(fast) >= 0.5 && engine.pitch(fast) <= 2, engine.cue() + " " + engine.pitch(fast));
            }
        }
    }

    @Test
    void theFasterTheHigherAndTheLouder() {
        for (Engine engine : all()) {
            for (double fast = Engine.SILENT; fast < 1; fast += 0.05) {
                assertTrue(engine.every(fast + 0.05) <= engine.every(fast), engine.cue().key);
                assertTrue(engine.volume(fast + 0.05) > engine.volume(fast), engine.cue().key);
            }
            assertTrue(engine.pitch(1) > engine.pitch(Engine.SILENT) * 1.1, engine.cue().key);
            // A turbo is heard too, but nothing gets louder than at full speed.
            assertTrue(engine.pitch(1.5) >= engine.pitch(1), engine.cue().key);
            assertEquals(engine.volume(1), engine.volume(1.5), engine.cue().key);
        }
    }

    @Test
    void aBoatDiesAwayAsItSailsOff() {
        assertEquals(1, Engine.left(0));
        for (int away = 0; away < Engine.EARSHOT; away++) {
            assertTrue(Engine.left(away + 1) < Engine.left(away), "at " + away);
        }
        assertEquals(0, Engine.left(Engine.EARSHOT));
        assertEquals(0, Engine.left(100));
    }
}
