package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.Breed.Strike;
import pl.mchosting.server.legendy.rig.Build;

final class BreedTest {
    @Test
    void theFamiliesAgreeWithTheModelsOfTheResourcePack() {
        // legendy_foes.FAMILIES writes the build of every model to moby/rigi.txt; a wolf drawn as a beast must also
        // be moved as one.
        for (int id = 0; id < 100; id++)
            assertEquals(Breed.of(id).build, Pack.rig(id).build(), "model " + id);
    }

    @Test
    void everyRoleOfARegionAttacksItsOwnWay() {
        for (int region = 0; region < 10; region++) {
            Set<Strike> strikes = new HashSet<>();
            for (int role = 0; role < 10; role++)
                if (role != 6) strikes.add(Breed.of(10 * region + role).strike(role));
            assertTrue(strikes.size() >= 8, "region " + region + ": " + strikes);
        }
    }

    @Test
    void theNewFamiliesHaveTheirSignatureAttacks() {
        assertEquals(Strike.SLAM, Breed.of(9).strike(9), "stone guardian");
        assertEquals(Strike.STING, Breed.of(13).strike(3), "scorpion");
        assertEquals(Strike.POUNCE, Breed.of(28).strike(8), "ice wolf");
        assertEquals(Strike.POUNCE, Breed.of(78).strike(8), "crystal wolf");
        assertEquals(Strike.SLAM, Breed.of(55).strike(5), "magma brute");
        assertEquals(Strike.REAP, Breed.of(93).strike(3), "reaper");
        assertEquals(Strike.THRUST, Breed.of(18).strike(8), "the pharaoh's spearman");
        assertEquals(Strike.BASH, Breed.of(0).strike(0), "goblin warrior");
        assertEquals(Strike.NONE, Breed.of(16).strike(6), "the treasurer never attacks");
        assertEquals(Strike.FUSE, Breed.of(54).strike(4), "a bomber always bursts");
    }

    @Test
    void aCreatureOfItsOwnHasANameOfItsOwn() {
        Breed[] regions = {
            Breed.GOBLIN, Breed.MUMMY, Breed.YETI, Breed.FISHMAN, Breed.MUSHROOM,
            Breed.IMP, Breed.FROG, Breed.GOLEM, Breed.HARPY, Breed.WRAITH
        };
        Set<String> names = new HashSet<>();
        for (int id = 0; id < 100; id++) {
            if (Breed.of(id) == regions[id / 10]) continue;
            assertNotEquals(Pack.NAMES[id % 10], Pack.name(id), "model " + id);
            assertTrue(names.add(Pack.name(id)), "one name per model: " + Pack.name(id));
        }
        assertEquals("Łucznik", Pack.name(41), "the others go by their role");
    }

    @Test
    void everyFamilyIsUsed() {
        Set<Breed> used = EnumSet.noneOf(Breed.class);
        for (int id = 0; id < 100; id++) used.add(Breed.of(id));
        assertEquals(EnumSet.allOf(Breed.class), used);
    }

    @Test
    void aMeleeBlowReachesThePreyButNotFurther() {
        Strike thrust = Strike.THRUST;
        float own = thrust.blow(0, 0).z();
        assertEquals(own, thrust.blow(0, .1f).z(), 1e-6, "never shorter than its own lunge");
        assertEquals(own * 1.5f, thrust.blow(0, 5).z(), 1e-6, "never more than half again");
        assertEquals(.55f, thrust.blow(0, .55f).z(), 1e-6);
        assertEquals(Strike.BOW.blow(0, 3).z(), Strike.BOW.blow(0, 0).z(), "an arrow does not lunge");
        assertEquals(.3f, Strike.SLAM.blow(.3f, 0).y() - Strike.SLAM.blow(0, 0).y(), 1e-6, "keeps its hover");
    }

    @Test
    void floatersFloatAndWalkersStand() {
        for (Breed breed : Breed.values())
            assertEquals(breed.build == Build.FLOATER, breed.gait.legs() == 0, breed.name());
    }
}
