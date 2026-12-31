package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * The game draws a purple and black block instead of a model it cannot read, and says so only in the player's own log.
 */
class PackModelsTest {
    private static final Path PACK = Path.of("..", "resourcepack", "pack", "assets", "mchosting");
    private static final Path MODELS = PACK.resolve("models");
    private static final Path TRAINING = PACK.resolve("items").resolve("lowy").resolve("trening");

    private static JsonObject read(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }

    private static List<Path> jsonIn(Path folder) throws IOException {
        try (Stream<Path> files = Files.walk(folder)) {
            return files.filter(file -> file.toString().endsWith(".json")).toList();
        }
    }

    /** The picture behind a name like {@code #rim}, which may stand for another name. */
    private static String picture(Map<String, JsonElement> textures, String name) {
        String found = name;
        for (int i = 0; i < 8 && found.startsWith("#"); i++) {
            JsonElement next = textures.get(found.substring(1));
            if (next == null) return found;
            found = next.getAsString();
        }
        return found;
    }

    /** What the faces of a model show; one without boxes of its own hands its pictures to its parent. */
    private static Set<String> pictures(JsonObject model) {
        Map<String, JsonElement> textures =
                model.has("textures") ? model.getAsJsonObject("textures").asMap() : Map.of();
        Set<String> pictures = new TreeSet<>();
        if (model.has("elements")) {
            for (JsonElement element : model.getAsJsonArray("elements")) {
                for (JsonElement face : element.getAsJsonObject()
                        .getAsJsonObject("faces")
                        .asMap()
                        .values()) {
                    pictures.add(picture(
                            textures, face.getAsJsonObject().get("texture").getAsString()));
                }
            }
        } else {
            textures.forEach((name, value) -> {
                if (!name.equals("particle")) pictures.add(picture(textures, value.getAsString()));
            });
        }
        pictures.removeIf(picture -> picture.startsWith("#"));
        return pictures;
    }

    /**
     * Since Minecraft 1.21.11 all pictures of one model must come from the same sheet: from {@code textures/item} or
     * from {@code textures/block}, also the game's own ones. The targets of the shooting range had both (23.12). Looks
     * at the models of all games, because the rule is the same for everybody.
     */
    @Test
    void everyModelTakesItsPicturesFromOneSheet() throws IOException {
        Set<String> problems = new TreeSet<>();
        int checked = 0;
        for (Path file : jsonIn(MODELS.resolve("item"))) {
            Set<String> sheets = new TreeSet<>();
            for (String picture : pictures(read(file))) {
                String path = picture.substring(picture.indexOf(':') + 1);
                sheets.add(path.contains("/") ? path.substring(0, path.indexOf('/')) : path);
                if (picture.startsWith("mchosting:") && !Files.exists(PACK.resolve("textures/" + path + ".png"))) {
                    problems.add(MODELS.relativize(file) + " has no picture " + picture);
                }
            }
            if (sheets.size() > 1) problems.add(MODELS.relativize(file) + " takes pictures from " + sheets);
            checked++;
        }
        assertTrue(checked > 10_000, "the models are there (" + checked + ")");
        assertEquals(Set.of(), problems, "models the game cannot read");
    }

    @Test
    void everyTargetAndTheGoldenFieldHaveAnItemWithAModel() throws IOException {
        List<Path> items = jsonIn(TRAINING);
        assertEquals(TargetTier.values().length + 1, items.size());
        Set<String> missing = new TreeSet<>();
        for (Path file : items) {
            String model = read(file).getAsJsonObject("model").get("model").getAsString();
            if (!Files.exists(MODELS.resolve(model.substring(model.indexOf(':') + 1) + ".json"))) missing.add(model);
        }
        assertEquals(Set.of(), missing);
    }

    /**
     * The weapon of the shooting range shoots by itself, so the player's game must neither lower it when its pose
     * changes nor after a click: both would hide the pose for a moment (Fiq 30.12).
     */
    @Test
    void theWeaponOfTheRangeIsNeverLowered() throws IOException {
        Path poses = PACK.resolve("items").resolve("lowy").resolve("cwiczenie");
        for (Weapon weapon : Weapon.values()) {
            JsonObject item = read(poses.resolve(weapon.name().toLowerCase(Locale.ROOT) + ".json"));
            assertFalse(item.get("hand_animation_on_swap").getAsBoolean(), weapon.name());
            assertEquals(0f, item.get("swap_animation_scale").getAsFloat(), weapon.name());
        }
    }
}
