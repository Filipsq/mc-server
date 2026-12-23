package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.joml.Vector3dc;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Plays the attack of every weapon with all extras in every pattern, and looks for their pictures in the pack. */
final class ShotExtrasTest {

    private static final Path PACK = Path.of("..", "resourcepack");
    private static final Path ASSETS = PACK.resolve(Path.of("pack", "assets", "mchosting"));
    /** Each model is an entity that the clients of up to five hunters move every tick. */
    private static final int MOST_MODELS = 100;
    /** The ribbons and their loose pieces hang in the air for a second where the shot flew by. */
    private static final double FARTHEST = 60;

    private static final Set<ShotExtra> ALL = Set.of(ShotExtra.values());

    private static ShotShow show(Weapon weapon, ExtraStyle style) {
        return ShotShows.of(weapon, new Outfit(ALL, style), new Random(7)::nextDouble);
    }

    private static ShotNotes play(Weapon weapon, ExtraStyle style, Vector3dc ahead) {
        return ShotNotes.of(show(weapon, style), weapon, .9, 1.4, ahead);
    }

    private static JsonObject read(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }

    @ParameterizedTest
    @EnumSource(Weapon.class)
    void everyWeaponCanWearEveryPattern(Weapon weapon) {
        for (ExtraStyle style : ExtraStyle.values()) {
            for (Vector3dc ahead :
                    List.of(ShotNotes.AHEAD, ShotKit.way(0, 1, 0), ShotKit.way(0, -1, 0), ShotKit.way(.3, 1, .4))) {
                ShotNotes notes = play(weapon, style, ahead);
                String shot = weapon + " with " + style + " along " + ahead;
                assertTrue(notes.most() <= MOST_MODELS, notes.most() + " models at once: " + shot);
                assertTrue(notes.farthest() < FARTHEST, "drawn " + notes.farthest() + " blocks away: " + shot);
            }
        }
    }

    @ParameterizedTest
    @EnumSource(Weapon.class)
    void theAttackItselfStaysAsItIs(Weapon weapon) {
        ShotShow plain = ShotShows.of(weapon, new Random(7)::nextDouble);
        ShotShow dressed = show(weapon, ExtraStyle.SAKURA);
        assertEquals(plain.blow(), dressed.blow());
        assertEquals(plain.view(), dressed.view());
        Set<String> models = ShotNotes.of(plain, weapon, .9, 1.4, ShotNotes.AHEAD).models;
        assertTrue(play(weapon, ExtraStyle.SAKURA, ShotNotes.AHEAD).models.containsAll(models));
        assertEquals(
                plain.getClass(),
                ShotShows.of(weapon, Outfit.PLAIN, new Random(7)::nextDouble).getClass());
    }

    @Test
    void aFinaleIsOverWhenTheHunterStopsWatching() {
        for (Weapon weapon : Weapon.values()) {
            for (int watched : new int[] {30, 45, 80}) {
                ShotShow show = show(weapon, ExtraStyle.GALAKTYKA);
                show.watched(watched);
                int plain = ShotShows.of(weapon, new Random(7)::nextDouble).hitTicks();
                int most = Math.max(Math.max(watched, plain), show.blow() + 18);
                assertTrue(show.hitTicks() <= most, weapon + " takes " + show.hitTicks() + " ticks of " + watched);
            }
        }
    }

    @Test
    void theirModelsAndSoundsAreInTheResourcePack() throws IOException {
        Set<String> missing = new TreeSet<>();
        Set<String> asked = new TreeSet<>();
        for (Weapon weapon : Weapon.values()) {
            for (ExtraStyle style : ExtraStyle.values()) {
                ShotNotes notes = play(weapon, style, ShotNotes.AHEAD);
                for (String model : notes.models) {
                    if (!Files.isRegularFile(ASSETS.resolve(Path.of("items", model + ".json")))) missing.add(model);
                }
                Set<String> sounds = notes.sounds.stream()
                        .filter(key -> key.startsWith("dodatki."))
                        .collect(Collectors.toSet());
                assertEquals(ShotExtra.values().length, sounds.size(), weapon + " with " + style + ": " + sounds);
                sounds.forEach(key -> asked.add("lowy.bron." + key));
            }
        }
        assertEquals(Set.of(), missing);
        JsonObject book = read(PACK.resolve(Path.of("audio", "sounds.json")));
        Set<String> given = book.keySet().stream()
                .filter(key -> key.startsWith("lowy.bron.dodatki."))
                .collect(Collectors.toCollection(TreeSet::new));
        assertEquals(asked, given);
        for (String key : given) {
            for (JsonElement sound : book.getAsJsonObject(key).getAsJsonArray("sounds")) {
                String name = sound.getAsJsonObject().get("name").getAsString();
                Path file = PACK.resolve(Path.of("audio", name.substring("mchosting:".length()) + ".ogg"));
                assertTrue(Files.isRegularFile(file), "no file " + file);
            }
        }
    }

    /** The model of a weapon has the sparks of every look in it: for the eyes of the hunter and for everybody else. */
    @ParameterizedTest
    @EnumSource(Weapon.class)
    void everyWeaponHasSparksInTheHand(Weapon weapon) throws IOException {
        String name = weapon.name().toLowerCase(Locale.ROOT);
        // The weapon itself comes first, then what is around it as long as nobody pulls its string.
        JsonObject views = read(ASSETS.resolve(Path.of("items", "lowy", name + ".json")))
                .getAsJsonObject("model")
                .getAsJsonArray("models")
                .get(1)
                .getAsJsonObject()
                .getAsJsonObject("on_false");
        assertEquals("minecraft:display_context", views.get("property").getAsString());
        JsonArray cases = views.getAsJsonArray("cases");
        assertEquals(2, cases.size(), "first person and third person");
        for (JsonElement view : cases) {
            JsonObject looks = view.getAsJsonObject().getAsJsonObject("model");
            assertEquals("minecraft:custom_model_data", looks.get("property").getAsString());
            Set<String> given = new TreeSet<>();
            for (JsonElement look : looks.getAsJsonArray("cases")) {
                given.add(look.getAsJsonObject().get("when").getAsString());
            }
            for (ExtraStyle style : ExtraStyle.values()) {
                String id = ExtraLook.of(style, weapon).id();
                assertTrue(given.contains(id), name + " has no sparks of " + id + ", only " + given);
            }
        }
    }

    @Test
    void theShopWindowHasAllItsCharacters() throws IOException {
        Set<Integer> drawn = new TreeSet<>();
        for (JsonElement provider :
                read(ASSETS.resolve(Path.of("font", "lowy_dodatki.json"))).getAsJsonArray("providers")) {
            JsonObject font = provider.getAsJsonObject();
            if (font.get("type").getAsString().equals("space")) {
                font.getAsJsonObject("advances").keySet().forEach(key -> drawn.add(key.codePointAt(0)));
                continue;
            }
            String file = font.get("file").getAsString().substring("mchosting:".length());
            assertTrue(Files.isRegularFile(ASSETS.resolve(Path.of("textures", file))), "no picture " + file);
            for (JsonElement row : font.getAsJsonArray("chars")) {
                row.getAsString().codePoints().forEach(drawn::add);
            }
        }
        Set<String> missing = new TreeSet<>();
        for (Weapon weapon : Weapon.values()) {
            for (ExtraStyle style : ExtraStyle.values()) {
                for (ExtrasWindow.Button button : ExtrasWindow.Button.values()) {
                    ExtrasWindow.Card card = new ExtrasWindow.Card(button, 150);
                    for (ShotWardrobe.Trial trial : ShotWardrobe.Trial.values()) {
                        String title = PlainTextComponentSerializer.plainText()
                                .serialize(ExtrasWindow.title(
                                        weapon, style, List.of(card, card, card), trial, true, 1_234_567_890L));
                        title.codePoints()
                                .filter(character -> !drawn.contains(character))
                                .forEach(character -> missing.add(Integer.toHexString(character)));
                    }
                }
            }
        }
        assertEquals(Set.of(), missing);
    }

    @Test
    void oldTrailsBecomeAFreeRibbon() {
        Hunter hunter = Hunter.fresh();
        hunter.addTrail(Trail.NUTKI);
        Hunter read = HunterCodec.decode(HunterCodec.encode(hunter));
        assertAll(
                () -> assertTrue(read.extras().wears(ShotExtra.WSTEGA)),
                () -> assertTrue(read.extras().takeGift()),
                () -> assertFalse(read.extras().takeGift(), "told once"));
        read.extras().toggle(ShotExtra.WSTEGA);
        read.extras().choose(ExtraStyle.FENIKS);
        Hunter again = HunterCodec.decode(HunterCodec.encode(read));
        assertAll(
                () -> assertTrue(again.extras().owns(ShotExtra.WSTEGA)),
                () -> assertFalse(again.extras().wears(ShotExtra.WSTEGA), "switched off stays off"),
                () -> assertFalse(again.extras().takeGift(), "no second gift"),
                () -> assertEquals(ExtraStyle.FENIKS, again.extras().style()));
    }
}
