package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Collectors;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.combat.WeaponSpec;

/** Measures the small letters under the crosshair the way the game does. */
final class WhisperFontTest {
    private static final Path PACK = Path.of("..", "resourcepack", "pack", "assets", "mchosting");

    @Test
    void everyLetterIsDrawnAndLeavesOnePixelBehindIt() throws Exception {
        var providers = JsonParser.parseString(Files.readString(PACK.resolve("font/legendy_szept.json")))
                .getAsJsonObject()
                .getAsJsonArray("providers");
        var steps = providers.get(0).getAsJsonObject().getAsJsonObject("advances");
        var letters = providers.get(1).getAsJsonObject();
        var image = ImageIO.read(PACK.resolve("textures")
                .resolve(letters.get("file").getAsString().substring("mchosting:".length()))
                .toFile());
        var rows = letters.getAsJsonArray("chars");
        int wide = image.getWidth() / rows.get(0).getAsString().length(), high = image.getHeight() / rows.size();
        // A subtitle is twice as large as its font: only then is a pixel of the picture one GUI pixel.
        assertEquals(high, 2 * letters.get("height").getAsInt());
        var known = new StringBuilder(" ");
        for (int row = 0; row < rows.size(); row++) {
            String line = rows.get(row).getAsString();
            for (int column = 0; column < line.length(); column++) {
                char c = line.charAt(column);
                if (c == 0) continue;
                known.append(c);
                int used = 0;
                for (int x = 0; x < wide; x++)
                    for (int y = 0; y < high; y++)
                        if (image.getRGB(column * wide + x, row * high + y) >>> 24 != 0) used = x + 1;
                assertTrue(used > 1, "empty: " + c);
                String behind = LegendsHud.spaced(String.valueOf(c)).substring(1);
                double pen = (int) (.5 + used * .5) + 1 + steps.get(behind).getAsDouble();
                // The picture ends with the column of the shadow, which is the gap.
                assertEquals(used, 2 * pen, 1e-9, "gap behind " + c);
            }
        }
        for (char c : LegendsHud.WHISPERS.toCharArray())
            assertTrue(known.indexOf(String.valueOf(c)) >= 0, "missing: " + c);
    }

    @Test
    void everyAttackCanBeNamedInThem() {
        for (WeaponSpec weapon : CombatData.armory().all())
            for (WeaponSpec.Slot slot : WeaponSpec.Slot.values()) {
                String name = weapon.move(slot, 0).name();
                assertEquals(
                        "",
                        name.chars()
                                .filter(c -> LegendsHud.WHISPERS.indexOf(c) < 0)
                                .mapToObj(Character::toString)
                                .collect(Collectors.joining()),
                        name);
            }
    }
}
