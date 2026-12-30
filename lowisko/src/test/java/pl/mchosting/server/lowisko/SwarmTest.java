package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/** The birds, the groundbait on the water and the small fish of both; {@link ActTest} looks at the events. */
final class SwarmTest {

    private static final int BIRDS = 32;
    private static final int GROUNDBAIT = 14;

    /** Every scene with the age at which it is over. */
    private static final Map<Act, Integer> ACTS = new LinkedHashMap<>();

    static {
        for (Island island : Island.values()) {
            ACTS.put(new FlockAct(Flock.at(island, 0, 1_814_400_000L)), FlockAct.LEAVES);
            for (Thrower tool : Thrower.values()) {
                Groundbait kind = Groundbait.values()[tool.ordinal() + 1];
                Patch patch = Patch.of(new UUID(1, 2), kind, tool, island.x + 150, island.z + 20, 777);
                ACTS.put(new BaitAct(patch), patch.ends() - patch.begins());
            }
        }
    }

    private static double shown(Act act, double age) {
        return IntStream.range(0, act.roles().size())
                .mapToObj(role -> act.pose(role, age))
                .flatMap(Optional::stream)
                .mapToDouble(pose -> pose.size().length())
                .sum();
    }

    @Test
    void everyModelIsInThePack() {
        List<String> missing = new ArrayList<>();
        for (Act act : ACTS.keySet()) {
            for (Act.Role role : act.roles()) {
                Path file =
                        Path.of("../resourcepack/pack/assets/mchosting/models/item/lowisko/" + role.model() + ".json");
                if (!Files.exists(file) && !missing.contains(role.model())) missing.add(role.model());
            }
        }
        for (Groundbait kind : Groundbait.values()) {
            assertTrue(Files.exists(
                    Path.of("../resourcepack/pack/assets/mchosting/models/item/lowisko/krag_" + kind.id() + ".json")));
        }
        assertEquals(List.of(), missing);
    }

    /** They are there all the time and for everybody, so they are much smaller than an event. */
    @Test
    void aSceneIsSmallAndItsPosesCanBeDrawnAtEveryAge() {
        ACTS.forEach((act, end) -> {
            assertTrue(
                    act.roles().size() <= (act instanceof FlockAct ? BIRDS : GROUNDBAIT),
                    "models " + act.roles().size());
            for (int age = 0; age <= end; age += 7) {
                for (int role = 0; role < act.roles().size(); role++) {
                    String where = act.roles().get(role).model() + " at " + age;
                    act.pose(role, age).ifPresent(pose -> {
                        assertTrue(pose.at().isFinite() && pose.size().isFinite(), where);
                        assertEquals(1, pose.turn().lengthSquared(), 1e-3, where);
                        assertTrue(pose.at().length() < 110, where + " is at " + pose.at());
                    });
                }
            }
        });
    }

    @Test
    void itGrowsAndNothingIsLeftAtTheEnd() {
        ACTS.forEach((act, end) -> {
            String what = act.roles().getFirst().model();
            assertEquals(0, shown(act, 0), 0.05, what + " is there at once");
            assertTrue(shown(act, end / 2.0) > 3, what + " is not there in the middle");
            assertEquals(0, shown(act, end), what + " leaves something behind");
        });
    }

    @Test
    void nothingJumpsWhileItIsSeen() {
        ACTS.forEach((act, end) -> {
            for (int role = 0; role < act.roles().size(); role++) {
                String model = act.roles().get(role).model();
                Act.Pose before = null;
                for (int age = 0; age < end; age++) {
                    Act.Pose now = act.pose(role, age).orElse(null);
                    if (now != null && before != null && before.size().y > 0.3 && now.size().y > 0.3) {
                        double moved = new Vector3f(now.at()).distance(before.at());
                        assertTrue(moved < 2.5, model + " at " + age + ": " + moved);
                    }
                    before = now;
                }
            }
        });
    }

    /** The ring shows how far groundbait works, and the fish stay in it. */
    @Test
    void theRingIsAsWideAsTheGroundbaitWorks() {
        ACTS.forEach((act, end) -> {
            double radius = act instanceof BaitAct bait ? bait.patch.radius() : Flock.REACH;
            double middle = end / 2.0;
            // The picture of a ring is three blocks wide.
            assertEquals(radius, 1.5 * act.pose(0, middle).orElseThrow().size().x, radius * 0.03);
            Fry fry = act instanceof BaitAct bait ? bait.fry : ((FlockAct) act).fry;
            for (double age = 300; age < end - 300; age += 13) {
                for (int role = 0; role < fry.roles().size(); role++) {
                    int each = role;
                    double at = age;
                    fry.pose(role, age).ifPresent(pose -> {
                        double away = Math.hypot(pose.at().x, pose.at().z);
                        assertTrue(
                                away < radius + 2,
                                fry.roles().get(each).model() + " at " + at + " is " + away + " away");
                    });
                }
            }
        });
    }

    /** In the herbs the small fish are asleep: they circle, and none of them leaps. */
    @Test
    void nothingLeapsWhereTheFishAreCalm() {
        BaitAct act = new BaitAct(Patch.of(new UUID(1, 2), Groundbait.MELISA, Thrower.RAKIETA, 150, 20, 777));
        assertEquals(0, act.fry.fish());
        assertTrue(act.roles().size() > 2);
        IntStream.range(0, act.roles().size())
                .forEach(role -> assertTrue(act.pose(role, 1_000).isPresent()));
    }

    @Test
    void somethingLeapsNowAndThenWhereverOneFishes() {
        for (Act act : ACTS.keySet()) {
            Fry fry = act instanceof BaitAct bait ? bait.fry : ((FlockAct) act).fry;
            assertEquals(Fry.LEAPERS, fry.fish());
            long leaps = IntStream.range(300, 1900)
                    .filter(age -> IntStream.range(0, fry.fish())
                            .anyMatch(fish -> fry.leap(fish, age).isPresent()))
                    .count();
            assertTrue(leaps > 100, "only " + leaps + " ticks with a fish in the air");
        }
    }
}
