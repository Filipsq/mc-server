package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

final class FishTest {
    private static final Path RESOURCE_PACK = Path.of("..", "resourcepack");
    private static final Path PACK =
            RESOURCE_PACK.resolve("pack").resolve("assets").resolve("mchosting");

    /** More than this and the fish is too heavy to draw for everybody who stands on the pier. */
    private static final int MOST_FACES = 850;

    private static JsonObject read(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }

    /** How the names of the models of a species may end: with nothing, or with one of the mutations it can have. */
    private static List<String> endings(Species species) {
        List<String> endings = new ArrayList<>(List.of(""));
        if (!species.alone()) {
            for (Mutation mutation : Mutation.values()) endings.add("_" + mutation.id());
        }
        return endings;
    }

    /** The names of the models of a species: its two parts, plain and in every mutation. */
    private static List<String> models(Species species) {
        List<String> models = new ArrayList<>();
        for (String part : List.of("cialo", "ogon")) {
            for (String ending : endings(species)) {
                models.add("lowisko/" + species.id() + "_" + part + ending);
            }
        }
        return models;
    }

    @Test
    void thePageOfEveryIslandHasTwentyFourFishSplitAsTheDesignSays() {
        for (Island island : Island.values()) {
            assertEquals(Island.SPECIES, Species.of(island).size(), island.label);
            for (Rarity rarity : Rarity.values()) {
                // The rarest ones live in the same waters, but they are on a page of their own.
                int kinds = rarity.compareTo(Rarity.PRADAWNA) >= 0 ? 1 : Island.slots(rarity);
                assertEquals(kinds, Species.of(island, rarity).size(), island.label + ", " + rarity.label);
            }
            assertTrue(Species.of(island).stream().noneMatch(Species::alone), island.label);
        }
        assertEquals(6, Species.of(Page.PRADAWNE).size());
        assertEquals(
                1,
                Arrays.stream(Species.values())
                        .filter(fish -> fish.rarity == Rarity.SEKRETNA)
                        .count());
        for (Species species : Species.values()) {
            assertTrue(species.lightest > 0 && species.lightest < species.heaviest, species.label);
        }
        assertEquals(
                Species.values().length,
                Arrays.stream(Species.values())
                        .map(species -> species.label)
                        .distinct()
                        .count());
    }

    /** Whoever reads a name has to know whether it is a fish for the album or one of the big ones of the open sea. */
    @Test
    void noFishIsCalledLikeABigFish() {
        for (Giant giant : Giant.values()) {
            for (Species species : Species.values()) {
                assertNotEquals(giant.id(), species.id());
                assertNotEquals(giant.label, species.label);
            }
        }
    }

    /** The picture with the colours of a fish: every page has its own, and every mutation of it. */
    private static String palette(Species species, String mutation) {
        String page = species.page() == Page.PORT ? "" : "_" + species.page().id();
        return "mchosting:item/lowisko/paleta" + page + mutation;
    }

    @Test
    void everyPageHasItsOwnColours() throws IOException {
        assumeTrue(Files.isDirectory(PACK), "resource pack not found next to the module");
        Set<String> problems = new TreeSet<>();
        for (Species species : Species.values()) {
            for (String part : List.of("cialo", "ogon")) {
                for (String ending : endings(species)) {
                    String id = species.id() + "_" + part + ending;
                    JsonObject shape = read(PACK.resolve("models/item/lowisko/" + id + ".json"));
                    String picture = shape.getAsJsonObject("textures").get("p").getAsString();
                    if (!picture.equals(palette(species, ending))) problems.add(id + " is painted with " + picture);
                    var image = ImageIO.read(PACK.resolve("textures")
                            .resolve(picture.substring(picture.indexOf(':') + 1) + ".png")
                            .toFile());
                    // One pixel is one colour, so there are never more than 256.
                    if (image.getWidth() != 16 || image.getHeight() != 16) problems.add(picture + " is not 16 by 16");
                }
            }
        }
        assertEquals(Set.of(), problems, "run python3 resourcepack/lowisko.py");
    }

    /** The game shows a purple and black cube for a model that is missing, and only to the player who caught it. */
    @Test
    void everySpeciesHasBothPartsInEveryMutationInThePack() throws IOException {
        assumeTrue(Files.isDirectory(PACK), "resource pack not found next to the module");
        Set<String> problems = new TreeSet<>();
        for (Species species : Species.values()) {
            for (String id : models(species)) {
                Path item = PACK.resolve("items").resolve(id + ".json");
                Path model = PACK.resolve("models").resolve("item").resolve(id + ".json");
                if (!Files.isRegularFile(item) || !Files.isRegularFile(model)) {
                    problems.add(id + " is missing");
                    continue;
                }
                String shown = read(item).getAsJsonObject("model").get("model").getAsString();
                if (!shown.equals("mchosting:item/" + id)) problems.add(id + " shows " + shown);
                JsonObject shape = read(model);
                String picture = shape.getAsJsonObject("textures").get("p").getAsString();
                if (!Files.isRegularFile(
                        PACK.resolve("textures").resolve(picture.substring(picture.indexOf(':') + 1) + ".png"))) {
                    problems.add(id + " has no picture " + picture);
                }
                if (shape.has("parent")) {
                    String parent = shape.get("parent").getAsString();
                    if (!Files.isRegularFile(
                            PACK.resolve("models").resolve(parent.substring(parent.indexOf(':') + 1) + ".json"))) {
                        problems.add(id + " has no parent " + parent);
                    }
                }
            }
        }
        assertEquals(Set.of(), problems, "run python3 resourcepack/lowisko.py");
    }

    /** The column, the rings and the wheel of light that come with an epic fish and with every rarer one. */
    @Test
    void theLightOfTheRarestFishIsInThePack() throws IOException {
        assumeTrue(Files.isDirectory(PACK), "resource pack not found next to the module");
        Set<String> problems = new TreeSet<>();
        int seen = 0;
        for (Rarity rarity : Rarity.values()) {
            if (!Fanfare.worth(rarity)) continue;
            for (String part : Fanfare.PARTS) {
                String id = Fanfare.model(part, rarity);
                Path item = PACK.resolve("items").resolve(id + ".json");
                if (!Files.isRegularFile(item)) {
                    problems.add(id + " is missing");
                    continue;
                }
                String shown = read(item).getAsJsonObject("model").get("model").getAsString();
                if (!shown.equals("mchosting:item/" + id)) problems.add(id + " shows " + shown);
                if (faces(id, problems) > MOST_FACES) problems.add(id + " has too many faces");
                seen++;
            }
        }
        assertEquals(Set.of(), problems, "run python3 resourcepack/lowisko.py");
        assertEquals(3 * (Rarity.values().length - Rarity.EPICKA.ordinal()), seen);
    }

    /** Counts the faces of a model and notes everything that the game's own reader would refuse. */
    private static int faces(String id, Set<String> problems) throws IOException {
        JsonObject shape = read(PACK.resolve("models").resolve("item").resolve(id + ".json"));
        String picture = shape.getAsJsonObject("textures").get("p").getAsString();
        if (!Files.isRegularFile(
                PACK.resolve("textures").resolve(picture.substring(picture.indexOf(':') + 1) + ".png"))) {
            problems.add(id + " has no picture " + picture);
        }
        var boxes = shape.getAsJsonArray("elements");
        if (boxes == null || boxes.isEmpty()) {
            problems.add(id + " has no boxes");
            return 0;
        }
        Set<String> sides = Set.of("down", "up", "north", "south", "west", "east");
        int faces = 0;
        for (JsonElement element : boxes) {
            JsonObject box = element.getAsJsonObject();
            for (String corner : List.of("from", "to"))
                for (JsonElement at : box.getAsJsonArray(corner))
                    if (at.getAsDouble() < -16 || at.getAsDouble() > 32)
                        problems.add(id + " has a box too far out: " + box.get(corner));
            for (int axis = 0; axis < 3; axis++)
                if (box.getAsJsonArray("from").get(axis).getAsDouble()
                        >= box.getAsJsonArray("to").get(axis).getAsDouble())
                    problems.add(id + " has a box that is flat or inside out");
            double light = box.has("light_emission") ? box.get("light_emission").getAsDouble() : 0;
            if (light < 0 || light > 15 || light != Math.rint(light)) problems.add(id + " shines with " + light);
            JsonObject shown = box.getAsJsonObject("faces");
            if (shown == null || shown.isEmpty()) {
                problems.add(id + " has a box without a face");
                continue;
            }
            for (var face : shown.entrySet()) {
                if (!sides.contains(face.getKey())
                        || !face.getValue().getAsJsonObject().has("texture")) problems.add(id + " has a face " + face);
                faces++;
            }
        }
        return faces;
    }

    /** The limits of the game's own reader, as in PackModelsTest of the other games, and ours for the number of faces. */
    @Test
    void theModelsOfTheFishAreOnesTheGameCanDraw() throws IOException {
        assumeTrue(Files.isDirectory(PACK), "resource pack not found next to the module");
        Set<String> problems = new TreeSet<>();
        for (Species species : Species.values()) {
            int faces = 0;
            for (String part : List.of("cialo", "ogon")) {
                faces += faces("lowisko/" + species.id() + "_" + part, problems);
            }
            if (faces > MOST_FACES) problems.add(species.id() + " has " + faces + " faces of " + MOST_FACES);
        }
        assertEquals(Set.of(), problems, "models the game cannot read or that are too heavy");
    }

    /** The generator writes down where it put the joint of every animal; the game turns the tail around the same. */
    @Test
    void theTailWagsAroundTheJointOfTheModel() throws IOException {
        Path table = RESOURCE_PACK.resolve("lowisko_ryby.json");
        assumeTrue(Files.isRegularFile(table), "resource pack not found next to the module");
        JsonObject joints = read(table);
        Set<String> names = new TreeSet<>();
        for (Species species : Species.values()) {
            names.add(species.id());
            assertTrue(joints.has(species.id()), species.id() + " is not in resourcepack/lowisko_ryby.json");
            assertEquals(joints.getAsJsonObject(species.id()).get("pivot").getAsInt(), species.tail, species.id());
        }
        assertEquals(names, new TreeSet<>(joints.keySet()), "fish with models and fish in Species.java");
    }

    @Test
    void everyRarityHasAFishAndTheChancesAddUp() {
        assertEquals(
                Rarity.ALL,
                Arrays.stream(Rarity.values()).mapToInt(rarity -> rarity.chance).sum());
        for (Rarity rarity : Rarity.values())
            assertFalse(Species.of(Island.PORT, rarity).isEmpty(), rarity.label);
    }

    @Test
    void aFishIsOfTheIslandAndTheRarityThatWereAskedFor() {
        Random random = new Random(1);
        for (Island island : Island.values()) {
            for (Rarity rarity : Rarity.values()) {
                Fish fish = Fish.roll(island, rarity, random);
                assertEquals(rarity, fish.species().rarity);
                assertTrue(fish.share() >= 0 && fish.share() <= Weight.MOST / Weight.WHOLE);
            }
        }
    }

    @Test
    void weightsAreWrittenThePolishWay() {
        assertEquals("0,42 kg", Fish.weight(0.42));
        assertEquals("14,2 kg", Fish.weight(14.24));
        assertEquals("231 kg", Fish.weight(230.9));
    }
}
