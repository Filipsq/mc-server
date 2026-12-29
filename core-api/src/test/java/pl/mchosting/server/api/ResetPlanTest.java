package pl.mchosting.server.api;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class ResetPlanTest {

    @Test
    void rulesNameFilesTheWayTheySay() {
        ResetPlan plan = new ResetPlan("Gra")
                .keepFiles("gracze/szef.txt", "szef")
                .wipeFiles("gracze/*.txt", "gracze")
                .wipeFiles("kopie/**", "kopie");

        assertEquals(
                ResetPlan.Fate.KEEP, plan.file("gracze/szef.txt").orElseThrow().fate());
        assertEquals(
                ResetPlan.Fate.WIPE, plan.file("gracze/ala.txt").orElseThrow().fate());
        assertTrue(plan.file("kopie/a/b.zip").isPresent());
        assertFalse(plan.file("gracze/ala.txt.tmp").isPresent());
        assertFalse(plan.file("gracze/a/b.txt").isPresent());
        assertFalse(plan.file("graczeXala.txt").isPresent());
        assertThrows(IllegalArgumentException.class, () -> plan.wipeOnPlayers("*:poziom", "poziom"));
    }

    @Test
    void propertiesKeepEveryCharacterAndNeverTheDate() throws Exception {
        Map<String, String> values =
                Map.of("a", "Zażółć #1 = 2:3 \\ ", "#b c", " x\ty\nz", "skin", "a/b+c==", "!", "", "ą", "😀");

        byte[] file = ResetPlan.writeProperties(values);

        assertEquals(values, ResetPlan.readProperties(file));
        assertArrayEquals(file, ResetPlan.writeProperties(values));
        // Nothing to change: not even the order of the lines or the date in the file.
        byte[] saved = "#Mon Dec 28\nb=1\na=2\n".getBytes(StandardCharsets.UTF_8);
        assertArrayEquals(saved, ResetPlan.properties(Optional::of).of(saved).orElseThrow());
    }

    /** A plugin whose saves the reset does not know would keep it from starting on the day itself. */
    @Test
    void everyPluginOfTheServerHasAPlan() throws IOException {
        List<String> without = new ArrayList<>();
        try (Stream<Path> modules = Files.list(Path.of(".."))) {
            for (Path module : modules.toList()) {
                Path about = module.resolve("src/main/resources/paper-plugin.yml");
                // The plugin for other people's servers is not on ours.
                if (!Files.exists(about) || module.endsWith("link")) {
                    continue;
                }
                try (Stream<Path> code = Files.walk(module.resolve("src/main/java"))) {
                    boolean plan = false;
                    for (Path file : code.filter(path -> path.toString().endsWith("Plugin.java"))
                            .toList()) {
                        plan |= Files.readString(file).contains(".register(ResetPlan.class,");
                    }
                    if (!plan) {
                        without.add(module.getFileName().toString());
                    }
                }
            }
        }
        assertEquals(List.of(), without, "register a ResetPlan in onLoad, see docs/pelny-reset.md");
    }
}
