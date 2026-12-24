package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.SfxPlan.Cue;
import pl.mchosting.server.legendy.combat.Element;
import pl.mchosting.server.legendy.combat.Move;
import pl.mchosting.server.legendy.combat.WeaponSpec;
import pl.mchosting.server.legendy.combat.WeaponSpec.Slot;

/**
 * Every sound the Java code can ask for exists: custom ones as an event in {@code resourcepack/audio/sounds.json}
 * whose files are in {@code resourcepack/audio/legendy}, vanilla ones as a constant of Bukkit's {@code Sound}. A
 * missing sound is silent in game and a badly spelled key stops the class from loading, so this is checked here.
 * Skipped when the resource pack is not next to the module.
 */
final class SfxPackTest {
    private static final Path AUDIO = Path.of("..", "resourcepack", "audio");
    private static final Path SOURCES = Path.of("src", "main", "java", "pl", "mchosting", "server", "legendy");
    private static final Pattern KEY = Pattern.compile("[a-z0-9_.\\-/]+:[a-z0-9_.\\-/]+");
    private static JsonObject book;

    @BeforeAll
    static void pack() throws IOException {
        assumeTrue(Files.isRegularFile(AUDIO.resolve("sounds.json")), "resource pack not found next to the module");
        book = JsonParser.parseString(Files.readString(AUDIO.resolve("sounds.json")))
                .getAsJsonObject();
    }

    private static List<Move> moves(WeaponSpec weapon, Slot slot) {
        List<Move> moves = new ArrayList<>(slot == Slot.BASIC ? weapon.combo() : List.of(weapon.move(slot, 0)));
        for (int i = 0; i < moves.size(); i++)
            if (moves.get(i).then() != null) moves.add(moves.get(i).then());
        return moves;
    }

    /** Every key the plan can produce, for every weapon, button, combo step, critical or not, first hit or not. */
    private static Set<String> planned() {
        Set<String> keys = new TreeSet<>();
        List<Cue> cues = new ArrayList<>();
        for (WeaponSpec weapon : CombatData.armory().all()) {
            for (Slot slot : Slot.values()) {
                List<Move> moves = moves(weapon, slot);
                for (int step = 0; step < moves.size(); step++) {
                    Move move = moves.get(step);
                    cues.addAll(SfxPlan.start(weapon, move, slot));
                    cues.addAll(SfxPlan.release(weapon, move, slot, step));
                    cues.addAll(SfxPlan.miss(weapon, move, 0));
                    for (int repeat = 0; repeat < 3; repeat++) {
                        cues.addAll(SfxPlan.hit(weapon, move, slot, false, repeat));
                        cues.addAll(SfxPlan.hit(weapon, move, slot, true, repeat));
                    }
                }
                cues.addAll(SfxPlan.burst(weapon, slot));
            }
            for (String event : List.of("equip", "unequip", "ultimate_end")) keys.add(SfxPlan.key(weapon, event));
        }
        // Attacks with recordings of their own.
        keys.addAll(CombatData.sounds().keys());
        cues.add(SfxPlan.kill());
        for (Element element : Element.values()) cues.add(SfxPlan.companion(element));
        for (Cue cue : cues) keys.add(cue.key());
        for (int rank = 0; rank < 7; rank++) keys.add(SfxPlan.eggReveal(rank));
        keys.addAll(List.of(
                SfxPlan.EGG_ACTIVATE,
                SfxPlan.EGG_TENSION,
                SfxPlan.EGG_WOBBLE,
                SfxPlan.EGG_CRACK,
                SfxPlan.EGG_HIGHLIGHT,
                SfxPlan.STAGE,
                SfxPlan.STAGE_ULTIMATE,
                SfxPlan.STAGE_BURST,
                SfxPlan.STAGE_BURST_RARE,
                SfxPlan.STAGE_BURST_ULTIMATE,
                SfxPlan.STAGE_RESULT));
        for (Tale tale : Tales.ALL) for (Tale.Sound sound : tale.sounds()) keys.add(sound.key());
        for (SfxPlan.Vanilla vanilla : SfxPlan.VANILLA.values())
            keys.addAll(List.of(vanilla.skill(), vanilla.ultimate()));
        return keys;
    }

    /** Keys written out in the sources: shared sounds by name and whole keys in quotes. */
    private static Set<String> literal() throws IOException {
        Set<String> keys = new TreeSet<>();
        Pattern shared = Pattern.compile(
                "sfx\\.shared\\((?:\\w+,\\s*)?\\s*(?:[^;]*?\\?\\s*)?\"(\\w+)\"(?:\\s*:\\s*\"(\\w+)\")?");
        Pattern weapon = Pattern.compile("sfx\\.weapon\\([^;]*?\"(\\w+)\"");
        Pattern whole = Pattern.compile("\"(mchosting:legendy\\.[a-z0-9_.]+[a-z0-9_])\"");
        try (Stream<Path> files = Files.walk(SOURCES)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                String text = Files.readString(file);
                Matcher m = shared.matcher(text);
                while (m.find()) {
                    keys.add(SfxPlan.shared(m.group(1)));
                    if (m.group(2) != null) keys.add(SfxPlan.shared(m.group(2)));
                }
                m = weapon.matcher(text);
                while (m.find())
                    for (WeaponSpec spec : CombatData.armory().all()) keys.add(SfxPlan.key(spec, m.group(1)));
                m = whole.matcher(text);
                while (m.find()) keys.add(m.group(1));
            }
        }
        return keys;
    }

    @Test
    void everySoundTheCodePlaysExists() throws IOException {
        Set<String> keys = planned();
        Set<String> written = literal();
        assertTrue(written.contains("mchosting:legendy.walka.dash"), "the scan of the sources found nothing");
        assertTrue(written.contains("mchosting:legendy.walka.odkrycie_wielkie"));
        keys.addAll(written);
        Set<String> missing = new TreeSet<>();
        for (String key : keys) {
            assertTrue(KEY.matcher(key).matches(), "not a valid sound key: " + key);
            if (key.startsWith("minecraft:")) {
                String constant = key.substring("minecraft:".length())
                        .toUpperCase(Locale.ROOT)
                        .replace('.', '_');
                try {
                    org.bukkit.Sound.class.getField(constant);
                } catch (NoSuchFieldException e) {
                    missing.add(key);
                }
            } else if (!book.has(key.substring("mchosting:".length()))) missing.add(key);
        }
        assertEquals(Set.of(), missing, "sounds missing from sounds.json or from the game");
        assertTrue(keys.size() > 300, "expected the full set of weapon sounds, got " + keys.size());
    }

    @Test
    void everyLegendySoundEventPointsAtFilesThatExist() {
        Set<String> missing = new TreeSet<>();
        int events = 0;
        for (var entry : book.entrySet()) {
            if (!entry.getKey().startsWith("legendy.")) continue;
            events++;
            assertTrue(KEY.matcher("mchosting:" + entry.getKey()).matches(), entry.getKey());
            var sounds = entry.getValue().getAsJsonObject().getAsJsonArray("sounds");
            assertTrue(!sounds.isEmpty(), entry.getKey());
            for (JsonElement sound : sounds) {
                String name = sound.getAsJsonObject().get("name").getAsString();
                assertTrue(name.startsWith("mchosting:legendy/"), entry.getKey() + ": " + name);
                Path file = AUDIO.resolve(name.substring("mchosting:".length()) + ".ogg");
                if (!Files.isRegularFile(file)) missing.add(entry.getKey() + " -> " + name);
            }
        }
        assertEquals(Set.of(), missing, "sound files missing from resourcepack/audio/legendy");
        assertTrue(events > 300, "expected the Legendy sound events, got " + events);
    }

    @Test
    void attacksThatRepeatOftenHaveSeveralRecordings() {
        for (WeaponSpec weapon : CombatData.armory().all()) {
            for (String event : List.of("swing", "hit", "element")) {
                String key = SfxPlan.key(weapon, event).substring("mchosting:".length());
                assertTrue(
                        book.getAsJsonObject(key).getAsJsonArray("sounds").size() >= 3,
                        key + " needs at least three variants");
            }
        }
    }
}
