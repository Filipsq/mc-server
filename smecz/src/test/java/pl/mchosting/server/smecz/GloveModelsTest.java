package pl.mchosting.server.smecz;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** The gloves in the hands (resourcepack/smecz_gloves.py) fit what {@link GloveHands} puts there. */
class GloveModelsTest {

    private static final Path PACK = Path.of("..", "resourcepack", "pack", "assets", "mchosting");
    private static final Pattern MODEL = Pattern.compile("\"model\":\\s*\"mchosting:([^\"]+)\"");

    private static List<BallEffect> gloves() {
        return Arrays.stream(BallEffect.values())
                .filter(effect -> effect.kind() == BallEffect.Kind.GLOVES)
                .toList();
    }

    private static String item(String model) {
        try {
            return Files.readString(PACK.resolve("items").resolve(model + ".json"));
        } catch (IOException e) {
            throw new UncheckedIOException("no item " + model, e);
        }
    }

    @Test
    void everyPairHasItsModels() {
        assertEquals(7, gloves().size());
        for (BallEffect gloves : gloves()) {
            for (String name :
                    List.of(gloves.mainHandModel(true), gloves.mainHandModel(false), gloves.otherHandModel())) {
                Matcher model = MODEL.matcher(item(name));
                int found = 0;
                while (model.find()) {
                    found++;
                    Path file = PACK.resolve("models").resolve(model.group(1) + ".json");
                    assertTrue(Files.exists(file), name + " asks for " + file);
                }
                assertTrue(found >= 2, name);
            }
        }
    }

    @Test
    void bothArmsWearThemAndOnlyTheMainHandIsSeenByItsPlayer() {
        for (BallEffect gloves : gloves()) {
            for (String hand : List.of("righthand", "lefthand")) { // players choose which one is their main hand
                for (boolean picture : new boolean[] {true, false}) {
                    String main = item(gloves.mainHandModel(picture));
                    assertTrue(main.contains("thirdperson_" + hand), gloves + " " + hand);
                    assertTrue(main.contains("firstperson_" + hand), gloves + " " + hand);
                }
                String other = item(gloves.otherHandModel());
                assertTrue(other.contains("thirdperson_" + hand), gloves + " " + hand);
                assertFalse(other.contains("firstperson"), gloves + " would cover the player's view");
            }
        }
    }

    @Test
    void theOtherSlotsOfTheHotbarLookEmpty() {
        for (BallEffect gloves : gloves()) {
            assertTrue(item(gloves.mainHandModel(true)).contains("\"gui\""));
            assertFalse(item(gloves.mainHandModel(false)).contains("\"gui\""));
        }
    }
}
