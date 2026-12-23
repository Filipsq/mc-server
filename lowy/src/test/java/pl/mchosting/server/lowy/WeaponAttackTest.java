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
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Plays the attack of every weapon from the pulled string to the last tick of the hit, on animals of all sizes. */
final class WeaponAttackTest {

    private static final Path PACK = Path.of("..", "resourcepack");
    private static final int FLIGHT_TICKS = 25;
    /** Each model is an entity that the hunter's client moves every tick. */
    private static final int MOST_MODELS = 70;

    private static final Vector3dc HAND = new Vector3d(0, 64, 0);
    private static final Vector3dc AHEAD = new Vector3d(.6, 0, .8);

    /** Notes what is drawn and heard. Models are counted by tick: a key may stand for one model only. */
    private static final class Notes implements ShotStage {
        final Set<String> models = new TreeSet<>();
        final Set<String> sounds = new TreeSet<>();
        final Set<String> keys = new HashSet<>();
        int most;
        double farthest;
        int heard;
        Vector3dc middle = HAND;

        void tick() {
            keys.clear();
        }

        private void at(Vector3dc place) {
            assertTrue(place.isFinite(), "a place that is no place");
            farthest = Math.max(farthest, Math.hypot(place.x() - middle.x(), place.z() - middle.z()));
        }

        @Override
        public void model(String key, String model, int colour, Vector3dc at, Quaternionfc turn, Vector3dc size) {
            assertTrue(keys.add(key), "two models are called " + key);
            most = Math.max(most, keys.size());
            assertTrue(turn.isFinite() && size.isFinite(), "a broken turn or size of " + key);
            assertTrue(size.x() >= 0 && size.y() >= 0 && size.z() >= 0, key + " is inside out");
            at(at);
            models.add(model);
        }

        @Override
        public void flicker(String key, String model, int colour, Vector3dc at, Quaternionfc turn, Vector3dc size) {
            model(key, model, colour, at, turn, size);
        }

        @Override
        public void sign(String key, String model, int colour, Vector3dc at, double size) {
            model(key, model, colour, at, new Quaternionf(), new Vector3d(size));
        }

        @Override
        public void dust(Vector3dc at, int colour, double size) {
            at(at);
        }

        @Override
        public void spark(Vector3dc from, Vector3dc to, int colour, int ticks) {
            at(from);
            at(to);
            assertTrue(ticks > 0, "a spark that takes no time");
        }

        @Override
        public void puff(Puff puff, Vector3dc at, Vector3dc speed) {
            at(at);
            assertTrue(speed.isFinite());
        }

        @Override
        public void crumbs(Crumb crumb, Vector3dc at, int count, double wide) {
            at(at);
            assertTrue(count > 0 && wide >= 0);
        }

        @Override
        public void sound(String key, double volume, double pitch) {
            heard++;
            sounds.add(key);
            assertTrue(volume > 0 && volume <= 1, key + " is as loud as " + volume);
            assertTrue(pitch >= .5 && pitch <= 2, "Minecraft cannot play " + key + " at " + pitch);
        }
    }

    private static ShotShow show(Weapon weapon) {
        return ShotShows.of(weapon, new Random(7)::nextDouble);
    }

    private static Notes play(Weapon weapon, double width, double height) {
        return play(weapon, width, height, AHEAD);
    }

    private static Notes play(Weapon weapon, double width, double height, Vector3dc ahead) {
        ShotShow show = show(weapon);
        Notes notes = new Notes();
        for (int age = 0; age < 30; age++) {
            notes.tick();
            show.draw(notes, HAND, ahead, age, ShotShows.drawn(weapon, age));
        }
        Vector3d at = new Vector3d(HAND);
        for (int age = 0; age < FLIGHT_TICKS; age++) {
            notes.tick();
            notes.middle = new Vector3d(at);
            show.fly(notes, new ShotShow.Flight(HAND, at, ahead, 2.5, age));
            at = new Vector3d(ahead).mul(2.5).add(at);
        }
        // Shots along the tunnel hit animals on the ground, the others those that hang or fly above the hunter.
        Vector3d feet = new Vector3d(at.x, ahead.y() == 0 ? 58 : at.y, at.z);
        notes.middle = feet;
        Vector3d touch = new Vector3d(feet).add(0, height * Math.clamp(.6 - .6 * ahead.y(), 0, 1), 0);
        Set<Integer> heard = new HashSet<>();
        for (int age = 0; age <= show.hitTicks(); age++) {
            notes.tick();
            int before = notes.heard;
            show.hit(notes, new ShotShow.Hit(feet, width, height, touch, ahead, 2.5, age));
            if (notes.heard > before) heard.add(age);
        }
        // A sound may start two ticks early: the shark leaps before it bites.
        for (int moment : new int[] {2, show.blow()}) {
            assertTrue(
                    IntStream.rangeClosed(moment - 2, moment).anyMatch(heard::contains),
                    "tick " + moment + " of the hit is silent, heard at " + heard);
        }
        return notes;
    }

    @ParameterizedTest
    @EnumSource(Weapon.class)
    void everyAttackCanBePlayedOnAnimalsOfAllSizes(Weapon weapon) {
        for (double[] body : new double[][] {{.4, .7}, {.9, 1.4}, {1.4, .9}, {.6, 2.9}, {2.1, 2.6}}) {
            Notes notes = play(weapon, body[0], body[1]);
            assertTrue(notes.most > 0 && notes.most <= MOST_MODELS, "models at once: " + notes.most);
            assertTrue(notes.farthest < 16, "drawn " + notes.farthest + " blocks away from the animal");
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
            Notes notes = play(weapon, .9, 1.4, ahead);
            assertTrue(notes.farthest < 16, "drawn " + notes.farthest + " blocks away from the animal, shot " + ahead);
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
                .filter(key -> key.startsWith("lowy.bron."))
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
