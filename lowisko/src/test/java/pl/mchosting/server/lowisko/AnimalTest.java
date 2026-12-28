package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.Random;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** The animals that sail along: how they look, where they sit and how they move. */
final class AnimalTest {

    private static final Path PACK = Path.of("../resourcepack/pack/assets/mchosting/items/lowisko");

    /** Blocks from the seat to the eyes of whoever sits there. */
    private static final float EYES = 1.2f;

    @ParameterizedTest
    @EnumSource(Animal.class)
    void everyOneHasItsModels(Animal animal) {
        for (String model : new String[] {
            "zwierz_" + animal.id() + "_cialo", "zwierz_" + animal.id() + "_glowa", "mala_zwierz_" + animal.id()
        }) {
            assertTrue(Files.exists(PACK.resolve(model + ".json")), model);
        }
        assertEquals(Optional.of(animal), Animal.named(animal.id()));
        assertTrue(
                AnimalBody.tall(animal) > 0.4 && AnimalBody.tall(animal) < 2, animal + " " + AnimalBody.tall(animal));
        if (animal.rare()) {
            AnimalBody.Drift drift = AnimalBody.drift(animal);
            assertTrue(Files.exists(PACK.resolve(drift.model() + ".json")), drift.model());
            // It sits on the water, in its ring even a little in it, and not in the air.
            assertTrue(drift.seat() > -0.2 && drift.seat() < 1.6, animal + " " + drift);
        }
    }

    /** Those of the sea are worth the search: in what they give they beat every one of the islands by far. */
    @Test
    void thoseOfTheSeaHelpMuchMore() {
        for (Animal rare : Animal.ofTheSea()) {
            assertTrue(rare.boons.size() >= 2, rare.label);
            for (Animal.Boon boon : rare.boons) {
                for (Animal island : Animal.values()) {
                    assertTrue(island.rare() || island.gives(boon.stat()) * 3 <= boon.value(), rare + " " + island);
                }
            }
        }
    }

    /** Nobody has an animal before their eyes while they steer, and none sits where a trophy hangs. */
    @ParameterizedTest
    @EnumSource(Boat.class)
    void nobodyIsInTheWay(Boat boat) {
        Vector3f eyes = new Vector3f(BoatLook.of(boat).seats().getFirst()).add(0, EYES, 0);
        for (Mount place : Mount.animals(boat)) {
            Vector3f middle = new Vector3f(place.at()).add(0, 0.5f * place.scale(), 0);
            assertTrue(middle.distance(eyes) > 0.9, boat + " " + place + " is " + middle.distance(eyes) + " away");
            for (Mount trophy : Mount.of(boat)) {
                assertTrue(middle.distance(trophy.at()) > 0.3, boat + " " + place + " and " + trophy);
            }
            for (Mount other : Mount.animals(boat)) {
                assertTrue(other == place || other.at().distance(place.at()) > 0.8, boat + " " + place + " " + other);
            }
        }
    }

    /** However often it is told to look somewhere or to be glad, nothing twists its neck, and it lands on its feet. */
    @Test
    void itMovesLikeAnAnimal() {
        Random random = new Random(3);
        for (Animal animal : Animal.values()) {
            Poise poise = new Poise(random, animal.calm());
            double before = 0;
            for (int tick = 0; tick < 4_000; tick += 2) {
                if (random.nextInt(60) == 0) {
                    poise.watch(random.nextInt(-180, 181), random.nextInt(-90, 91));
                }
                if (random.nextInt(200) == 0) {
                    poise.cheer(random.nextInt(1, 4));
                }
                Poise.Pose pose = poise.step(2);
                assertTrue(pose.lift() >= 0 && pose.lift() <= Poise.HIGH, animal + " " + pose);
                assertTrue(Math.abs(pose.yaw()) <= Poise.WIDE, animal + " " + pose);
                assertTrue(pose.pitch() >= -30 && pose.pitch() <= 35, animal + " " + pose);
                assertTrue(pose.stretch() > 0.85 && pose.stretch() < 1.15, animal + " " + pose);
                assertTrue(poise.cheers() || pose.lift() == 0, animal + " hangs in the air: " + pose);
                assertTrue(Math.abs(pose.lift() - before) <= 0.3, animal + " jumps from " + before + " to " + pose);
                before = pose.lift();
            }
        }
    }
}
