package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.joml.Vector3dc;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Plays the attack of every weapon from the pulled string to the last tick of the hit, on animals of all sizes. */
final class WeaponAttackTest {

    private static final Path PACK = Path.of("..", "resourcepack");
    /** Each model is an entity that the clients move every tick. */
    private static final int MOST_MODELS = 70;

    private static ShotShow show(Weapon weapon) {
        return ShotShows.of(weapon, new Random(7)::nextDouble);
    }

    private static ShotNotes play(Weapon weapon, double width, double height, Vector3dc ahead) {
        ShotShow show = show(weapon);
        ShotNotes notes = ShotNotes.of(show, weapon, width, height, ahead);
        // A sound may start two ticks early: the shark leaps before it bites.
        for (int moment : new int[] {2, show.blow()}) {
            assertTrue(
                    IntStream.rangeClosed(moment - 2, moment).anyMatch(notes.heardInHit::contains),
                    "tick " + moment + " of the hit is silent, heard at " + notes.heardInHit);
        }
        return notes;
    }

    private static ShotNotes play(Weapon weapon, double width, double height) {
        return play(weapon, width, height, ShotNotes.AHEAD);
    }

    @ParameterizedTest
    @EnumSource(Weapon.class)
    void everyAttackCanBePlayedOnAnimalsOfAllSizes(Weapon weapon) {
        for (double[] body : new double[][] {{.4, .7}, {.9, 1.4}, {1.4, .9}, {.6, 2.9}, {2.1, 2.6}}) {
            ShotNotes notes = play(weapon, body[0], body[1]);
            assertTrue(notes.most() > 0 && notes.most() <= MOST_MODELS, "models at once: " + notes.most());
            assertTrue(notes.farthest() < 16, "drawn " + notes.farthest() + " blocks away from the animal");
        }
    }

    /** Spiders hang from the roof over the hunter, chickens come down on parachutes. */
    @ParameterizedTest
    @EnumSource(Weapon.class)
    void everyAttackCanBePlayedStraightUpAndDown(Weapon weapon) {
        for (Vector3dc ahead : List.of(
                ShotKit.way(0, 2, 0),
                ShotKit.way(0, -2, 0),
                ShotKit.way(.02, 1, .01),
                ShotKit.way(.3, 1, .4),
                ShotKit.way(-.3, -1, .4))) {
            ShotNotes notes = play(weapon, .9, 1.4, ahead);
            assertTrue(
                    notes.farthest() < 16, "drawn " + notes.farthest() + " blocks away from the animal, shot " + ahead);
        }
    }

    @ParameterizedTest
    @EnumSource(Weapon.class)
    void theBlowComesBeforeTheEndAndLetsTheAnimalDownAgain(Weapon weapon) {
        ShotShow show = show(weapon);
        assertTrue(show.blow() > 0 && show.blow() < show.hitTicks(), "blow " + show.blow() + " of " + show.hitTicks());
        assertTrue(show.hitTicks() <= 40, "a hit may not hold the hunter up: " + show.hitTicks());
        assertEquals(0, show.lift(show.hitTicks() + ShotShow.THROWN), 1e-6, "the animal stays in the air");
        for (int age = 0; age <= show.hitTicks(); age++) {
            assertTrue(show.lift(age) > -1 && show.lift(age) < 4, "lift at " + age + ": " + show.lift(age));
        }
    }

    @Test
    void everyWeaponHasAnAttackOfItsOwn() {
        Set<Class<?>> classes = Arrays.stream(Weapon.values())
                .map(weapon -> show(weapon).getClass())
                .collect(Collectors.toSet());
        assertEquals(Weapon.values().length, classes.size());
    }

    @Test
    void theModelsAreInTheResourcePack() {
        Path items = PACK.resolve(Path.of("pack", "assets", "mchosting", "items"));
        assumeTrue(Files.isDirectory(items), "resource pack not found next to the module");
        Set<String> missing = new TreeSet<>();
        for (Weapon weapon : Weapon.values()) {
            for (String model : play(weapon, .9, 1.4).models) {
                if (!Files.isRegularFile(items.resolve(model + ".json"))) missing.add(weapon + ": " + model);
            }
        }
        assertEquals(Set.of(), missing);
    }

    @Test
    void everyWeaponHasSoundsOfItsOwnAndNoneIsMissing() throws IOException {
        Path audio = PACK.resolve("audio");
        assumeTrue(Files.isRegularFile(audio.resolve("sounds.json")), "resource pack not found next to the module");
        JsonObject book = JsonParser.parseString(Files.readString(audio.resolve("sounds.json")))
                .getAsJsonObject();
        Set<String> asked = new TreeSet<>();
        for (Weapon weapon : Weapon.values()) {
            Set<String> sounds = play(weapon, .9, 1.4).sounds;
            String own = weapon.name().toLowerCase(Locale.ROOT) + ".";
            assertTrue(sounds.size() >= 3, weapon + " has only " + sounds);
            assertTrue(sounds.stream().allMatch(key -> key.startsWith(own)), weapon + " borrows from " + sounds);
            assertTrue(sounds.contains(ShotShows.shotSound(weapon)), weapon + " shoots without a sound");
            assertEquals(!weapon.gun(), sounds.contains(ShotShows.drawSound(weapon)), weapon + " and its string");
            sounds.forEach(key -> asked.add("lowy.bron." + key));
        }
        Set<String> given = book.keySet().stream()
                .filter(key -> key.startsWith("lowy.bron.") && !key.startsWith("lowy.bron.dodatki."))
                .collect(Collectors.toSet());
        assertEquals(asked, new TreeSet<>(given));
        for (String key : given) {
            for (JsonElement sound : book.getAsJsonObject(key).getAsJsonArray("sounds")) {
                String file = sound.getAsJsonObject().get("name").getAsString();
                assertTrue(file.startsWith("mchosting:lowy/"), key + " plays " + file);
                Path ogg = audio.resolve(file.substring("mchosting:".length()) + ".ogg");
                assertTrue(Files.isRegularFile(ogg), "no file " + ogg);
            }
        }
    }

    @Test
    void aStringIsPulledAsLongAsMinecraftTakes() {
        assertAll(
                () -> assertEquals(0, ShotShows.drawn(Weapon.LUK_CISOWY, 0)),
                () -> assertEquals(.5, ShotShows.drawn(Weapon.LUK_CISOWY, 10)),
                () -> assertEquals(1, ShotShows.drawn(Weapon.LUK_CISOWY, 20)),
                () -> assertEquals(1, ShotShows.drawn(Weapon.LUK_CISOWY, 90)),
                () -> assertEquals(1, ShotShows.drawn(Weapon.TROJZAB_GLEBIN, 10)));
        for (Weapon weapon : List.of(Weapon.KUSZA_TRAPERSKA, Weapon.KUSZA_BURZY, Weapon.KUSZA_OTCHLANI)) {
            assertFalse(ShotShows.drawn(weapon, 3) >= 1, weapon + " loads at once");
            assertEquals(1, ShotShows.drawn(weapon, 25));
        }
    }
}
