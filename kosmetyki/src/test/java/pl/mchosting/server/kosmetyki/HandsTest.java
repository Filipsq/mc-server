package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.key.Key;
import org.junit.jupiter.api.Test;

class HandsTest {

    private static final Path ITEMS = Path.of("..", "resourcepack", "pack", "assets", "mchosting", "items");
    private static final Path KNOWN = Path.of("src", "main", "resources", "rece.txt");

    @Test
    void onlyKnownThingsHaveALookWithADressedArm() {
        Set<String> known = Set.of("mchosting:lowy/karabin", "minecraft:compass");
        assertEquals(
                Key.key("mchosting:kosmetyki/reka/lowy/karabin"),
                Hands.dressed(Key.key("mchosting:lowy/karabin"), known));
        assertEquals(
                Key.key("mchosting:kosmetyki/reka/minecraft/compass"),
                Hands.dressed(Key.key("minecraft:compass"), known));
        assertNull(Hands.dressed(Key.key("mchosting:compass"), known));
    }

    @Test
    void theNamesOfTheThingItselfStayInTheirPlaces() {
        assertEquals(
                List.of("", "", "", "", "", "", "", "", "zbroja", ""), Hands.with(List.of(), List.of("zbroja", "")));
        assertEquals(
                List.of("feniks", "", "", "", "", "", "", "", "", "rekawice"),
                Hands.with(List.of("feniks"), List.of("", "rekawice")));
    }

    @Test
    void bedrockPlayersSeeWhatIsReallyHeld() {
        assertTrue(Hands.bedrock(UUID.fromString("00000000-0000-0000-0009-01f2c4a7b3d5")));
        assertFalse(Hands.bedrock(UUID.nameUUIDFromBytes("OfflinePlayer:Manek".getBytes(StandardCharsets.UTF_8))));
    }

    /** The plugin's list and the resource pack are written by the same script: neither may be older than the other. */
    @Test
    void everyLookIsInTheResourcePackAndKnowsAllThatIsWornOnTheArms() throws IOException {
        Set<String> known = Set.copyOf(Files.readAllLines(KNOWN).stream()
                .filter(line -> !line.startsWith("#"))
                .toList());
        assertTrue(known.size() > 100);
        for (String thing : known) {
            Path look = look(Hands.dressed(Key.key(thing), known));
            assertTrue(Files.exists(look), thing);
            Key plain = Key.key(thing);
            if (plain.namespace().equals(Pack.NAMESPACE)) {
                assertTrue(Files.exists(look(plain)), thing);
            }
        }
        String empty = Files.readString(look(Key.key("mchosting:kosmetyki/reka/pusta")));
        for (Slot slot : List.of(Slot.ZBROJA, Slot.REKAWICE)) {
            for (Cosmetic worn : Cosmetic.in(slot)) {
                for (GearPart part : GearPart.of(worn)) {
                    if (part.hold().arm() || part.hold().shoulder()) {
                        assertTrue(empty.contains("\"" + worn.name().toLowerCase(Locale.ROOT) + "\""), worn.name());
                        assertTrue(empty.contains("item/" + part.model() + "\""), part.model());
                    }
                }
            }
        }
    }

    private static Path look(Key key) {
        return ITEMS.resolve(key.value() + ".json");
    }
}
