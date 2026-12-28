package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class ShadeTest {

    private static final Path PACK = Path.of("../resourcepack/pack/assets/mchosting");

    private static JsonObject read(String file) throws IOException {
        return JsonParser.parseString(Files.readString(PACK.resolve(file))).getAsJsonObject();
    }

    /** The deeper the fish the paler its shadow: the game may only colour what the model lets it. */
    @ParameterizedTest
    @EnumSource(Species.class)
    void everyFishHasAShadowThatCanFade(Species species) throws IOException {
        for (String part : List.of("cialo", "ogon")) {
            String shadow = "cien_" + species.id() + "_" + part;
            JsonObject item = read("items/lowisko/" + shadow + ".json").getAsJsonObject("model");
            assertEquals("mchosting:item/lowisko/" + shadow, item.get("model").getAsString());
            JsonObject tint = item.getAsJsonArray("tints").get(0).getAsJsonObject();
            assertEquals("minecraft:custom_model_data", tint.get("type").getAsString(), shadow);
            JsonObject model = read("models/item/lowisko/" + shadow + ".json");
            assertEquals(
                    "mchosting:item/lowisko/" + species.id() + "_" + part,
                    model.get("parent").getAsString());
            for (JsonElement element : read("models/item/lowisko/" + species.id() + "_" + part + ".json")
                    .getAsJsonArray("elements")) {
                element.getAsJsonObject()
                        .getAsJsonObject("faces")
                        .asMap()
                        .values()
                        .forEach(face -> assertEquals(
                                0, face.getAsJsonObject().get("tintindex").getAsInt(), shadow));
            }
        }
    }

    /** An angler reads from it what is coming: a heavier fish has a larger one, and also the smallest is easy to see. */
    @ParameterizedTest
    @EnumSource(Species.class)
    void aShadowTellsHowLargeTheFishIs(Species species) {
        double last = 0;
        for (int lot = 0; lot <= 100; lot++) {
            Fish fish = Fish.of(species, Optional.empty(), Weight.share(lot / 100.0));
            double size = Shade.size(fish);
            assertTrue(size >= last, species + " " + fish.kilograms());
            assertTrue(fish.size() > 1.5 || size > fish.size() * 1.3, species + " " + fish.kilograms());
            assertTrue(
                    Shade.reach(fish) < 3, "it has room in front of the angler: " + species + " " + fish.kilograms());
            last = size;
        }
    }

    @Test
    void aShadowLiesFlatOnTheWaterHoweverTheFishIsTurned() {
        Quaternionf turn = new Quaternionf().rotateY(1.2f).rotateX(-0.7f).rotateZ(0.9f);
        Transformation flat = Shade.flat(new Vector3f(1.5f, 7, -2), turn, new Vector3f(2, 0.004f, 2));
        double entity = Shade.above(null, 0, 0).getY();
        assertEquals(Shade.WATER, entity + flat.getTranslation().y, 0.03, "right on the water, and not in it");
        assertTrue(entity + flat.getTranslation().y > Shade.WATER);
        assertTrue(entity > Harbour.SEA + 1, "it has the light of the air above the water");
        // First the model is turned, then pressed: so its thickness never shows.
        assertEquals(new Quaternionf(), flat.getLeftRotation());
        assertEquals(new Vector3f(2, 0.004f, 2), flat.getScale());
        assertEquals(turn, flat.getRightRotation());
    }

    @Test
    void aHookedFishStaysUnderTheWater() {
        double last = Lurker.hangs(0);
        assertTrue(last > 1, "deep down when it has just taken the hook");
        for (int percent = 5; percent <= 100; percent += 5) {
            double now = Lurker.hangs(percent / 100.0);
            assertTrue(now < last, "every pull brings it higher");
            last = now;
        }
        assertTrue(last > 0.5, "nobody sees it before it is out");
    }
}
