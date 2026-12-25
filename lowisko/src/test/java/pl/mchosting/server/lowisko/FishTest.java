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
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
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

    /** The names of the models of a species: its two parts, plain and in every mutation. */
    private static List<String> models(Species species) {
        List<String> models = new ArrayList<>();
        for (String part : List.of("cialo", "ogon")) {
            models.add("lowisko/" + species.id() + "_" + part);
            for (Mutation mutation : Mutation.values()) {
                models.add("lowisko/" + species.id() + "_" + part + "_" + mutation.id());
            }
        }
        return models;
    }

    @Test
    void thePageOfTheHarbourHasTwentyFourFishSplitAsTheDesignSays() {
        assertEquals(24, Species.values().length);
        Map<Rarity, Integer> split = Map.of(
                Rarity.ZWYKLA, 9,
                Rarity.NIEZWYKLA, 6,
                Rarity.RZADKA, 4,
                Rarity.EPICKA, 3,
                Rarity.LEGENDARNA, 1,
                Rarity.MITYCZNA, 1);
        for (Rarity rarity : Rarity.values()) {
            assertEquals(split.get(rarity), Species.of(rarity).size(), rarity.label);
        }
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

    /** The limits of the game's own reader, as in PackModelsTest of the other games, and ours for the number of faces. */
    @Test
    void theModelsOfTheFishAreOnesTheGameCanDraw() throws IOException {
        assumeTrue(Files.isDirectory(PACK), "resource pack not found next to the module");
        Set<String> sides = Set.of("down", "up", "north", "south", "west", "east");
        Set<String> problems = new TreeSet<>();
        for (Species species : Species.values()) {
            int faces = 0;
            for (String part : List.of("cialo", "ogon")) {
                String id = species.id() + "_" + part;
                Path file = PACK.resolve("models")
                        .resolve("item")
                        .resolve("lowisko")
                        .resolve(id + ".json");
                if (!Files.isRegularFile(file)) continue;
                var boxes = read(file).getAsJsonArray("elements");
                if (boxes == null || boxes.isEmpty()) problems.add(id + " has no boxes");
                else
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
                        JsonObject shown = box.getAsJsonObject("faces");
                        if (shown == null || shown.isEmpty()) problems.add(id + " has a box without a face");
                        else
                            for (var face : shown.entrySet()) {
                                if (!sides.contains(face.getKey())
                                        || !face.getValue().getAsJsonObject().has("texture"))
                                    problems.add(id + " has a face " + face);
                                faces++;
                            }
                    }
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
                Arrays.stream(Rarity.values()).mapToInt(rarity -> rarity.weight).sum());
        for (Rarity rarity : Rarity.values()) assertFalse(Species.of(rarity).isEmpty(), rarity.label);
    }

    @Test
    void fishBiteAsOftenAsTheirRaritySays() {
        Random random = new Random(1);
        Map<Rarity, Integer> caught = new EnumMap<>(Rarity.class);
        int all = 200_000;
        for (int i = 0; i < all; i++) {
            Fish fish = Fish.roll(random);
            caught.merge(fish.species().rarity, 1, Integer::sum);
            assertTrue(fish.share() >= 0 && fish.share() <= 1);
        }
        assertEquals(0.55, caught.get(Rarity.ZWYKLA) / (double) all, 0.01);
        assertEquals(0.01, caught.get(Rarity.LEGENDARNA) / (double) all, 0.002);
        assertEquals(0.002, caught.get(Rarity.MITYCZNA) / (double) all, 0.0005);
    }

    @Test
    void weightsAreWrittenThePolishWay() {
        assertEquals("0,42 kg", Fish.weight(0.42));
        assertEquals("14,2 kg", Fish.weight(14.24));
        assertEquals("231 kg", Fish.weight(230.9));
    }
}
