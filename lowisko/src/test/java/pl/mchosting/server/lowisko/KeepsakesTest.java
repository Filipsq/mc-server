package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** The bell and the house have a picture for every tick in which they move. */
final class KeepsakesTest {

    private static final Path PACK = Path.of("../resourcepack/pack/assets/mchosting");

    @Test
    void everyPictureIsInThePack() throws IOException {
        for (String thing : new String[] {"powrot_dom", "powrot_dzwon"}) {
            JsonObject item = JsonParser.parseString(Files.readString(PACK.resolve("items/lowisko/" + thing + ".json")))
                    .getAsJsonObject();
            assertFalse(item.get("hand_animation_on_swap").getAsBoolean(), "the hand would dip with every picture");
            assertEquals(
                    Keepsakes.PICTURES,
                    item.getAsJsonObject("model").getAsJsonArray("entries").size(),
                    thing);
            for (int each = 0; each < Keepsakes.PICTURES; each++) {
                Path model = PACK.resolve("models/item/lowisko/powrot/" + thing + "_" + each + ".json");
                assertTrue(Files.exists(model), model.toString());
            }
        }
    }
}
