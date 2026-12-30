package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** What the pack has to know for {@link Bob}: a float for every rod and a small bait for every {@link Lure}, there and in the hand. */
final class BobTest {

    private static final Path ASSETS = Path.of("../resourcepack/pack/assets");
    private static final Path PACK = ASSETS.resolve("mchosting");

    /** Faces of a bait: everybody around draws it as well. */
    private static final int BAIT = 120;

    private static final int FLOAT = 80;

    @Test
    void everyRodHasItsFloatWithEveryBaitBelowIt() throws IOException {
        Set<String> all = Stream.of(Lure.values()).map(Lure::id).collect(Collectors.toSet());
        for (Rod rod : Rod.values()) {
            assertTrue(faces("splawik_" + rod.id()) <= FLOAT, rod.label);
            for (boolean gold : Mastery.rods().contains(rod) ? new boolean[] {false, true} : new boolean[1]) {
                List<String> items = List.of(
                        "lowisko/" + Bob.model(rod, gold),
                        Tackle.model(rod, gold).getKey(),
                        Tackle.unseen(rod, gold).getKey());
                for (String item : items) {
                    String look = Files.readString(PACK.resolve("items/" + item + ".json"));
                    assertEquals(all, baits(JsonParser.parseString(look)), item);
                }
            }
        }
        for (Lure lure : Lure.values()) {
            assertTrue(faces("haczyk_maly_" + lure.id()) <= BAIT, lure.label);
        }
    }

    /** Otherwise the red and white one of the game would swim in the middle of ours. */
    @Test
    void theFloatOfTheGameCannotBeSeen() throws IOException {
        BufferedImage picture = ImageIO.read(ASSETS.resolve("minecraft/textures/entity/fishing/fishing_hook.png")
                .toFile());
        for (int x = 0; x < picture.getWidth(); x++) {
            for (int y = 0; y < picture.getHeight(); y++) {
                assertEquals(0, picture.getRGB(x, y) >>> 24);
            }
        }
    }

    private static int faces(String model) throws IOException {
        JsonObject shape = JsonParser.parseString(
                        Files.readString(PACK.resolve("models/item/lowisko/" + model + ".json")))
                .getAsJsonObject();
        int faces = 0;
        for (JsonElement box : shape.getAsJsonArray("elements")) {
            faces += box.getAsJsonObject().getAsJsonObject("faces").size();
        }
        return faces;
    }

    /** Every word that the look of an item knows for its bait. */
    private static Set<String> baits(JsonElement look) {
        if (look.isJsonArray()) {
            return look.getAsJsonArray().asList().stream()
                    .flatMap(one -> baits(one).stream())
                    .collect(Collectors.toSet());
        }
        if (!look.isJsonObject()) {
            return Set.of();
        }
        JsonObject one = look.getAsJsonObject();
        if (one.has("property") && one.get("property").getAsString().equals("minecraft:custom_model_data")) {
            return one.getAsJsonArray("cases").asList().stream()
                    .map(row -> row.getAsJsonObject().get("when").getAsString())
                    .collect(Collectors.toSet());
        }
        return one.asMap().values().stream()
                .flatMap(value -> baits(value).stream())
                .collect(Collectors.toSet());
    }
}
