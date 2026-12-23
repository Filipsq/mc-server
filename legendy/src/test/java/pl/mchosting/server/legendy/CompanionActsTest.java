package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.act.Act;
import pl.mchosting.server.legendy.act.ActBook;
import pl.mchosting.server.legendy.act.ActRules;
import pl.mchosting.server.legendy.vfx.Layer;
import pl.mchosting.server.legendy.vfx.Turned;

/** The attacks of all companions, as they are written in {@code pomocnicy/ataki}. */
final class CompanionActsTest {
    private static final Path SHAPES =
            Path.of("..", "resourcepack", "pack", "assets", "mchosting", "items", "legendy", "fx");

    @Test
    void everyCompanionHasAnAttackWithANameOfItsOwn() {
        ActBook book = CombatData.acts();
        assertEquals(IntStream.range(0, Roster.NAMES.length).boxed().collect(Collectors.toSet()), book.heroes());
        Map<String, Integer> names = new HashMap<>();
        for (int hero : book.heroes()) {
            Integer other = names.put(book.of(hero, 0).name(), hero);
            assertEquals(null, other, "the same name as companion " + hero);
        }
    }

    @Test
    void everyAttackKeepsToTheRulesOnEveryLevel() {
        assumeTrue(Files.isDirectory(SHAPES), "resource pack not found next to the module");
        List<String> wrong = new ArrayList<>();
        for (int hero : CombatData.acts().heroes())
            wrong.addAll(ActRules.broken(
                    CombatData.acts(), hero, shape -> Files.isRegularFile(SHAPES.resolve(shape + ".json"))));
        assertEquals("", String.join("\n", wrong));
    }

    @Test
    void thePackHasEveryTurnedPictureWithItsFadeSteps() {
        assumeTrue(Files.isDirectory(SHAPES), "resource pack not found next to the module");
        List<String> missing = new ArrayList<>();
        for (String model : Turned.models())
            for (int fade = 0; fade < Layer.FADE_STEPS; fade++) {
                String file = model + (fade == 0 ? "" : "_" + fade) + ".json";
                if (!Files.isRegularFile(SHAPES.resolve(file))) missing.add(file);
            }
        assertEquals("", String.join("\n", missing));
    }

    @Test
    void theBlowsOfAnAttackShareItsDamageAndUpgradesReachFurther() {
        ActBook book = CombatData.acts();
        for (int hero : book.heroes())
            for (int stars = 0; stars <= Roster.MAX_STARS; stars++) {
                Act act = book.of(hero, stars);
                for (int total : new int[] {0, 1, 8, 37, 100, 99_999}) {
                    int sum = 0;
                    for (int hit = 0; hit < act.hits().size(); hit++) {
                        int part = act.damage(total, hit);
                        assertTrue(part > 0 || total < act.hits().size(), act.name() + ": a blow that does nothing");
                        sum += part;
                    }
                    assertEquals(total, sum, act.name());
                }
                if (stars == 0) continue;
                Act before = book.of(hero, stars - 1);
                assertTrue(act.radius() > before.radius(), act.name());
                assertTrue(book.range(hero, stars) > book.range(hero, stars - 1), act.name());
            }
    }
}
