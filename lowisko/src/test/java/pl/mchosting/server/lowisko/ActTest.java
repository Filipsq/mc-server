package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

final class ActTest {

    private static final int MOST = 70;

    private static final List<Almanac.Entry> ENTRIES =
            IntStream.range(0, 12).mapToObj(number -> Almanac.entry(number)).toList();

    /** How much there is to see: the sizes of all models together. */
    private static double shown(Act act, double age) {
        return IntStream.range(0, act.roles().size())
                .mapToObj(role -> act.pose(role, age))
                .flatMap(Optional::stream)
                .mapToDouble(pose -> pose.size().length())
                .sum();
    }

    @Test
    void everyModelIsInThePack() {
        for (Almanac.Entry entry : ENTRIES) {
            for (Act.Role role : Act.of(entry).roles()) {
                Path file =
                        Path.of("../resourcepack/pack/assets/mchosting/models/item/lowisko/" + role.model() + ".json");
                assertTrue(Files.exists(file), role.model());
            }
        }
    }

    @Test
    void aSceneIsSmallEnoughAndItsPosesCanBeDrawnAtEveryAge() {
        for (Almanac.Entry entry : ENTRIES) {
            Act act = Act.of(entry);
            assertTrue(act.roles().size() <= MOST, entry + " has " + act.roles().size());
            for (int age = Act.CALL; age <= Act.END; age += 7) {
                for (int role = 0; role < act.roles().size(); role++) {
                    String where =
                            entry.occasion() + " " + act.roles().get(role).model() + " at " + age;
                    act.pose(role, age).ifPresent(pose -> {
                        assertTrue(pose.at().isFinite() && pose.size().isFinite(), where);
                        assertEquals(1, pose.turn().lengthSquared(), 1e-3, where);
                        assertTrue(pose.at().length() < 110, where + " is at " + pose.at());
                    });
                }
            }
        }
    }

    @Test
    void itStirsWhenItIsAnnouncedAndNothingIsLeftAtTheEnd() {
        for (Almanac.Entry entry : ENTRIES) {
            Act act = Act.of(entry);
            assertTrue(shown(act, Act.CALL + 1200) > 3, entry.occasion() + " does not stir");
            assertTrue(shown(act, 3000) > shown(act, Act.CALL + 1200), entry.occasion() + " does not grow");
            assertEquals(0, shown(act, Act.END), entry.occasion() + " leaves something behind");
        }
    }

    /** A jump in the middle of a flight would look torn, as the game slides a model from one place to the next. */
    @Test
    void nothingJumpsWhileItIsSeen() {
        for (Almanac.Entry entry : ENTRIES) {
            Act act = Act.of(entry);
            for (int role = 0; role < act.roles().size(); role++) {
                Act.Role what = act.roles().get(role);
                Act.Pose before = null;
                for (int age = 2000; age < 5000; age++) {
                    Act.Pose now = act.pose(role, age).orElse(null);
                    if (now != null && before != null && before.size().y > 0.3 && now.size().y > 0.3) {
                        double moved = new Vector3f(now.at()).distance(before.at());
                        assertTrue(moved < 6, entry.occasion() + " " + what.model() + " at " + age + ": " + moved);
                    }
                    before = now;
                }
            }
        }
    }

    @Test
    void theCircleOfAStarIsWhereItsLightIs() {
        Almanac.Entry entry = ENTRIES.stream()
                .filter(each -> each.occasion() == Occasion.GWIAZDY)
                .findFirst()
                .orElseThrow();
        StarsAct act = new StarsAct(entry);
        List<Integer> circles = IntStream.range(0, act.roles().size())
                .filter(role -> act.roles().get(role).model().equals("event_krag"))
                .boxed()
                .toList();
        for (int age = 200; age < Act.END - 40; age += 11) {
            double second = age / 20.0;
            List<Act.Pose> drawn = circles.stream()
                    .flatMap(role -> act.pose(role, second * 20).stream())
                    .toList();
            List<Stars.Star> lit = Stars.seen(entry, second).stream()
                    .filter(star -> star.light(second) > 0)
                    .toList();
            assertEquals(lit.size(), drawn.size(), "at " + age);
            for (Stars.Star star : lit) {
                assertTrue(
                        drawn.stream()
                                .anyMatch(pose -> Math.hypot(
                                                pose.at().x + entry.spot().x() - star.x(),
                                                pose.at().z + entry.spot().z() - star.z())
                                        < 0.01),
                        "no circle around star " + star.number() + " at " + age);
            }
        }
    }
}
