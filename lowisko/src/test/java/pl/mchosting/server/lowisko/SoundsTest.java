package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Every sound the code asks for is in the resource pack: the event in {@code resourcepack/audio/sounds.json}, its
 * files in {@code resourcepack/audio/lowisko}, each a Vorbis file the game can play. A missing sound is only silence
 * in the game, so it is found here. Skipped when the resource pack is not next to the module.
 */
final class SoundsTest {
    private static final Path AUDIO = Path.of("..", "resourcepack", "audio");
    private static final Path FILES = AUDIO.resolve("lowisko");
    private static final String OURS = "mchosting:";
    private static final long MOST_BYTES = 2048 * 1024;
    private static JsonObject book;

    @BeforeAll
    static void pack() throws IOException {
        assumeTrue(Files.isRegularFile(AUDIO.resolve("sounds.json")), "resource pack not found next to the module");
        book = JsonParser.parseString(Files.readString(AUDIO.resolve("sounds.json")))
                .getAsJsonObject();
    }

    /** Every key the code can play, without the namespace. */
    private static Set<String> asked() {
        Set<String> keys = new TreeSet<>();
        for (Sounds.Cue cue : Sounds.Cue.values()) {
            keys.add(event(cue.key));
        }
        for (Rarity rarity : Rarity.values()) {
            keys.add(event(Sounds.catchKey(rarity)));
        }
        return keys;
    }

    private static String event(String key) {
        assertTrue(key.startsWith(OURS), key);
        return key.substring(OURS.length());
    }

    /** The events of this game in the pack. */
    private static Set<String> packed() {
        Set<String> keys = new TreeSet<>();
        for (String key : book.keySet()) {
            if (key.startsWith("lowisko.")) {
                keys.add(key);
            }
        }
        return keys;
    }

    private static Path file(JsonElement sound) {
        String name = sound.getAsJsonObject().get("name").getAsString();
        assertTrue(name.startsWith(OURS + "lowisko/"), name);
        return FILES.resolve(name.substring((OURS + "lowisko/").length()) + ".ogg");
    }

    /** The first page of an Ogg Vorbis file: channels at byte 39, the sample rate behind them. */
    private static ByteBuffer vorbis(Path file) throws IOException {
        byte[] bytes = Files.readAllBytes(file);
        assertTrue(bytes.length > 64, file + " is too short");
        assertEquals("OggS", new String(bytes, 0, 4, StandardCharsets.ISO_8859_1), file + " is not Ogg");
        assertEquals(1, bytes[26], file + ": the first page holds one packet");
        assertEquals("\u0001vorbis", new String(bytes, 28, 7, StandardCharsets.ISO_8859_1), file + " is not Vorbis");
        return ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
    }

    /** How long a file plays: the count of samples written on its last page. */
    private static double seconds(Path file) throws IOException {
        ByteBuffer bytes = vorbis(file);
        int last = bytes.capacity() - 27;
        while (bytes.getInt(last) != 0x5367674F) {
            last--;
        }
        return (double) bytes.getLong(last + 6) / bytes.getInt(40);
    }

    @Test
    void theCodeAndThePackKnowTheSameEvents() {
        assertEquals(asked(), packed());
    }

    @Test
    void everyFileIsThereAndTheGameCanPlayIt() throws IOException {
        Set<Path> named = new TreeSet<>();
        for (String key : packed()) {
            boolean sea = key.equals(event(Sounds.Cue.SEA.key));
            boolean streamed = sea || key.startsWith(event(Sounds.Cue.MUSIC.key));
            for (JsonElement sound : book.getAsJsonObject(key).getAsJsonArray("sounds")) {
                Path file = file(sound);
                assertTrue(Files.isRegularFile(file), key + ": no file " + file);
                named.add(file);
                // One channel, or the game cannot give the sound a place; only the sea is all around.
                assertEquals(sea ? 2 : 1, vorbis(file).get(39), file + ": channels");
                JsonElement stream = sound.getAsJsonObject().get("stream");
                assertEquals(streamed, stream != null && stream.getAsBoolean(), key + ": stream");
            }
        }
        try (Stream<Path> files = Files.list(FILES)) {
            assertEquals(named, new TreeSet<>(files.toList()), "files that no event names");
        }
    }

    @Test
    void repeatedSoundsHaveSeveralFiles() {
        for (Sounds.Cue cue : new Sounds.Cue[] {
            Sounds.Cue.CAST,
            Sounds.Cue.LAND,
            Sounds.Cue.TRAIL,
            Sounds.Cue.BITE,
            Sounds.Cue.HOOK,
            Sounds.Cue.QUICK,
            Sounds.Cue.PERFECT,
            Sounds.Cue.AWAY,
            Sounds.Cue.BACK,
            Sounds.Cue.ICE,
            Sounds.Cue.LAVA,
            Sounds.Cue.DEEP,
            Sounds.Cue.CLICK,
            Sounds.Cue.SLACK,
            Sounds.Cue.WARN,
            Sounds.Cue.LEAP
        }) {
            int files = book.getAsJsonObject(event(cue.key))
                    .getAsJsonArray("sounds")
                    .size();
            assertTrue(files >= 3 && files <= 5, cue + " has " + files + " files");
        }
    }

    @Test
    void theSeaAndTheMusicRunOverTheirNextStart() throws IOException {
        double sea = seconds(FILES.resolve("morze.ogg"));
        double music = seconds(FILES.resolve("muzyka.ogg"));
        assertTrue(sea > Sounds.SEA_SECONDS + 1 && sea < Sounds.SEA_SECONDS + 5, "sea " + sea);
        assertTrue(music > Sounds.MUSIC_SECONDS + 1 && music < Sounds.MUSIC_SECONDS + 5, "music " + music);
        for (Sounds.Cue cue : new Sounds.Cue[] {Sounds.Cue.MUSIC_DAY, Sounds.Cue.MUSIC_NIGHT}) {
            String name = cue.key.substring(cue.key.lastIndexOf('.') + 1);
            double other = seconds(FILES.resolve(name + ".ogg"));
            assertTrue(other > 40 && other < Sounds.MUSIC_SECONDS + Sounds.MUSIC_RESTS, name + " " + other);
        }
    }

    /** The end of every run of a boat lies under the start of the next one: it has to be as long as the plugin thinks. */
    @Test
    void theVoicesOfTheBoatsRunOverTheirNextStart() throws IOException {
        for (Boat boat : Boat.values()) {
            for (Engine engine : Stream.concat(Engine.of(boat).stream(), Stream.of(Engine.water(boat)))
                    .toList()) {
                String name = engine.cue().key.substring(engine.cue().key.lastIndexOf('.') + 1);
                assertEquals(engine.run() / 20.0 + 0.2, seconds(FILES.resolve(name + ".ogg")), 0.03, name);
            }
        }
    }

    @Test
    void everyWaterHasItsTuneAndTheFarOnesTheirSound() {
        assertEquals(Sounds.Cue.MUSIC, Sounds.music(Island.PORT.x, Island.PORT.z));
        assertEquals(Sounds.Cue.MUSIC_DAY, Sounds.music(Island.ZATOKA.x, Island.ZATOKA.z));
        assertEquals(Sounds.Cue.MUSIC_NIGHT, Sounds.music(Island.FIORD.x, Island.FIORD.z));
        assertTrue(Sounds.water(Climate.WIECZOR).isEmpty());
        assertEquals(Sounds.Cue.ICE, Sounds.water(Climate.ZORZA).orElseThrow());
        assertEquals(Sounds.Cue.DEEP, Sounds.water(Climate.OTCHLAN).orElseThrow());
    }

    @Test
    void theSetStaysSmall() throws IOException {
        long bytes = 0;
        try (Stream<Path> files = Files.list(FILES)) {
            for (Path file : files.toList()) {
                bytes += Files.size(file);
            }
        }
        assertTrue(bytes < MOST_BYTES, bytes + " bytes of sound");
    }
}
