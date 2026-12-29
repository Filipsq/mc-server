package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

final class BootyActTest {

    private static final Vector3f BAG = new Vector3f(9, 1.6f, -6);

    private static BootyAct act(Species species, double share) {
        Fish fish = Fish.of(species, Optional.empty(), share);
        Catch note = new Catch(
                species.id(), Island.FIORD, species.rarity, 1000, Prices.share(fish), Optional.empty(), false, false);
        return new BootyAct(new Booty(UUID.randomUUID(), UUID.randomUUID(), note, 0, 0, 0), fish, BAG);
    }

    @ParameterizedTest
    @EnumSource(Species.class)
    void everyFishStaysInItsRingAndCanBeSeen(Species species) {
        for (double share : new double[] {0, 0.5, 1, 2.2}) {
            BootyAct act = act(species, share);
            double ahead = FishSize.of(species.id()).ahead();
            for (int age = Booty.FLIES; age < Booty.OVER; age++) {
                Act.Pose body = act.pose(1, age).orElseThrow();
                double reach = Math.hypot(body.at().x, body.at().z) + ahead * body.size().x;
                assertTrue(reach < Booty.RING, species + " reaches " + reach + " at " + age);
                assertTrue(body.at().y > -1 && body.at().y < 1, species + " is at " + body.at().y + " at " + age);
            }
        }
    }

    @ParameterizedTest
    @EnumSource(Species.class)
    void allItsModelsAreInThePack(Species species) {
        for (Act.Role role : act(species, 0.5).roles()) {
            Path file = Path.of("../resourcepack/pack/assets/mchosting/items/lowisko/" + role.model() + ".json");
            assertTrue(Files.exists(file), role.model());
        }
    }

    @Test
    void itComesOutOfTheBagOfItsOwner() {
        Act.Pose begins =
                act(Species.of(Island.FIORD).getFirst(), 0.5).pose(1, 0).orElseThrow();
        assertEquals(0, begins.at().distance(BAG), 1e-3);
    }

    @Test
    void nothingJumpsOnItsWay() {
        for (Species species : Species.of(Island.FIORD)) {
            BootyAct act = act(species, 1);
            for (int role = 0; role < act.roles().size(); role++) {
                Act.Pose before = null;
                for (int age = 0; age <= BootyAct.ENDS; age++) {
                    Act.Pose now = act.pose(role, age).orElse(null);
                    if (now != null) {
                        assertTrue(now.at().isFinite() && now.size().isFinite());
                        assertEquals(1, now.turn().lengthSquared(), 1e-3);
                    }
                    if (now != null && before != null) {
                        double moved = new Vector3f(now.at()).distance(before.at());
                        assertTrue(moved < 1.6, act.roles().get(role).model() + " moves " + moved + " at " + age);
                    }
                    before = now;
                }
            }
        }
    }

    @Test
    void theRingOpensAndNothingIsLeftOfIt() {
        BootyAct act = act(Species.of(Island.FIORD).getFirst(), 0.5);
        double open = act.pose(0, 60).orElseThrow().size().x;
        assertEquals(Booty.RING, open * 1.5, 0.1);
        for (int role = 0; role < act.roles().size(); role++) {
            assertTrue(act.pose(role, BootyAct.ENDS)
                    .filter(pose -> pose.size().x > 0.01)
                    .isEmpty());
        }
    }

    @Test
    void itFliesBeforeItSwimsAndIsGoneInTheEnd() {
        Booty booty = act(Species.of(Island.FIORD).getFirst(), 0.5).booty;
        assertFalse(booty.swims(Booty.FLIES - 1));
        assertTrue(booty.swims(Booty.FLIES));
        assertTrue(booty.swims(Booty.OVER - 1));
        assertFalse(booty.swims(Booty.OVER));
        assertEquals(15, booty.seconds(Booty.FLIES));
        assertEquals(1, booty.seconds(Booty.OVER - 1));
        assertEquals(0, booty.seconds(Booty.OVER));
    }
}
