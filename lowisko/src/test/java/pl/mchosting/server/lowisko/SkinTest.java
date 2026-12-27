package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** The picture of a player goes onto the parts of their double, square by square. */
final class SkinTest {

    private static final Path PACK = Path.of("../resourcepack/pack/assets/mchosting");

    /** Every pixel has its own colour, which tells where it comes from; the second layer is empty. */
    private static Skin plain(boolean slim) {
        int[] pixels = new int[Skin.SIDE * Skin.SIDE];
        for (int i = 0; i < pixels.length; i++) {
            boolean over = i / Skin.SIDE < 16 && i % Skin.SIDE >= 32;
            pixels[i] = over ? 0 : 0xFF000000 | i;
        }
        return new Skin(pixels, slim);
    }

    /** As many colours as squares, or some of them would stay white. */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void everySquareOfTheModelsGetsAColour(boolean slim) throws IOException {
        for (Skin.Limb limb : Skin.Limb.values()) {
            String name = limb.model(slim).substring("lowisko/".length());
            JsonObject item = JsonParser.parseString(Files.readString(PACK.resolve("items/lowisko/" + name + ".json")))
                    .getAsJsonObject()
                    .getAsJsonObject("model");
            int tints = item.getAsJsonArray("tints").size();
            assertEquals(tints, plain(slim).colours(limb).size(), name);
        }
    }

    @Test
    void theFaceIsInFront() {
        List<Integer> head = plain(false).colours(Skin.Limb.HEAD);
        // The face begins eight pixels from the left and from the top, row by row.
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                assertEquals((8 + y) * Skin.SIDE + 8 + x, head.get(y * 8 + x));
            }
        }
    }

    @Test
    void theSecondLayerLiesOnTheFirst() {
        int[] pixels = new int[Skin.SIDE * Skin.SIDE];
        java.util.Arrays.fill(pixels, 0xFF112233);
        int hat = 8 * Skin.SIDE + 40;
        pixels[hat] = 0xFFAABBCC;
        pixels[hat + 1] = 0x10AABBCC;
        List<Integer> head = new Skin(pixels, false).colours(Skin.Limb.HEAD);
        assertEquals(0xAABBCC, head.get(0));
        assertEquals(0x112233, head.get(1), "what one can look through is not there");
    }

    @Test
    void aPictureOfAnotherSizeIsNoSkin() {
        assertThrows(IllegalArgumentException.class, () -> new Skin(new int[64 * 32], false));
        assertTrue(Skin.SIDE == 64);
    }
}
