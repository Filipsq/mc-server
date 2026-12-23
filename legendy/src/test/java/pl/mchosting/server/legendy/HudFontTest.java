package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.combat.WeaponSpec;

/** Lays the combat HUD out with the pictures of the resource pack, the way the game does. */
final class HudFontTest {
    private static final Path PACK = Path.of("..", "resourcepack", "pack", "assets", "mchosting");
    private static final Map<Integer, Integer> advances = new HashMap<>();

    @BeforeAll
    static void font() throws IOException {
        Path file = PACK.resolve("font").resolve("legendy_hud.json");
        assumeTrue(Files.isRegularFile(file), "resource pack not found next to the module");
        for (var element :
                JsonParser.parseString(Files.readString(file)).getAsJsonObject().getAsJsonArray("providers")) {
            var provider = element.getAsJsonObject();
            if (provider.get("type").getAsString().equals("space")) {
                for (var e : provider.getAsJsonObject("advances").entrySet())
                    advances.put(e.getKey().codePointAt(0), e.getValue().getAsInt());
                continue;
            }
            var image = ImageIO.read(PACK.resolve("textures")
                    .resolve(provider.get("file").getAsString().substring("mchosting:".length()))
                    .toFile());
            assertTrue(image.getWidth() <= 256 && image.getHeight() <= 256, "too large for the game: " + provider);
            int used = 0;
            for (int x = 0; x < image.getWidth(); x++)
                for (int y = 0; y < image.getHeight(); y++) if (image.getRGB(x, y) >>> 24 != 0) used = x + 1;
            double scale = provider.get("height").getAsDouble() / image.getHeight();
            int glyph = provider.getAsJsonArray("chars").get(0).getAsString().codePointAt(0);
            assertNull(advances.put(glyph, (int) (.5 + used * scale) + 1), "character used twice: " + provider);
        }
    }

    @Test
    void everyWeaponHasItsPictures() {
        assertEquals(
                CombatData.armory().all().stream().map(WeaponSpec::id).collect(Collectors.toSet()),
                Map.copyOf(HudFace.WEAPONS.stream().collect(Collectors.toMap(id -> id, id -> id)))
                        .keySet());
    }

    @Test
    void everyStateIsDrawnAndTheLineEndsWhereItBegan() {
        for (String weapon : HudFace.WEAPONS)
            for (int charge : new int[] {0, 1, 50, 99, 100})
                for (int cooldown : new int[] {0, 1, 20, 220, 1200})
                    for (boolean affordable : new boolean[] {true, false}) {
                        HudFace.Clock[] clocks = {new HudFace.Clock(), new HudFace.Clock()};
                        clocks[0].update(220, 0);
                        clocks[0].update(cooldown, 10);
                        clocks[1].update(cooldown, 10);
                        String line =
                                HudFace.skills(weapon, clocks, new boolean[] {affordable, !affordable}, charge, 10);
                        int pen = 0;
                        for (int glyph : line.codePoints().toArray()) {
                            assertTrue(advances.containsKey(glyph), "missing U+" + Integer.toHexString(glyph));
                            pen += advances.get(glyph);
                        }
                        assertEquals(0, pen, "the HUD would jump sideways");
                    }
    }

    /** Left button on the left, right button on the right, and nothing over the hotbar or the off-hand slot. */
    @Test
    void everyAttackHasItsPlaceBesideTheHotbar() {
        for (String weapon : HudFace.WEAPONS) {
            HudFace.Clock[] clocks = {new HudFace.Clock(), new HudFace.Clock()};
            String line = HudFace.skills(weapon, clocks, new boolean[] {true, true}, 100, 0);
            int pen = 0, left = 0, right = 0;
            for (int glyph : line.codePoints().toArray()) {
                int advance = advances.get(glyph);
                if (glyph < 0xF800) {
                    int end = pen + advance - 1;
                    assertTrue(end <= -120 || pen > 91, "over the hotbar: U+" + Integer.toHexString(glyph));
                    assertTrue(pen >= -213 && end <= 240, "off a small screen: U+" + Integer.toHexString(glyph));
                    if (end <= -120) left++;
                    else right++;
                }
                pen += advance;
            }
            assertEquals(4, left, "two pictures with their buttons");
            assertEquals(7, right, "three pictures with their buttons and the glow of the ultimate");
        }
    }

    @Test
    void ringRunsFromEmptyToFullAndTheSkillShinesOnce() {
        HudFace.Clock clock = new HudFace.Clock();
        assertFalse(clock.shines(0));
        clock.update(120, 0);
        assertEquals(0, clock.step());
        clock.update(60, 60);
        assertEquals(HudFace.RING_STEPS / 2, clock.step());
        clock.update(0, 120);
        assertEquals(HudFace.RING_STEPS, clock.step());
        assertTrue(clock.shines(120));
        assertFalse(clock.shines(120 + HudFace.SHINE));
    }
}
