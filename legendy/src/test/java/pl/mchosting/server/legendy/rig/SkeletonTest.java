package pl.mchosting.server.legendy.rig;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.junit.jupiter.api.Test;

class SkeletonTest {
    private static Map<Integer, Skeleton> table() throws IOException {
        try (var in = new BufferedReader(new InputStreamReader(
                Objects.requireNonNull(SkeletonTest.class.getResourceAsStream("/moby/rigi.txt")),
                StandardCharsets.UTF_8))) {
            return Skeleton.parse(in.lines().toList());
        }
    }

    @Test
    void everyModelHasABodyAndAHead() throws IOException {
        Map<Integer, Skeleton> table = table();
        assertEquals(100, table.size());
        for (int id = 0; id < 100; id++) {
            Skeleton skeleton = table.get(id);
            assertTrue(skeleton.has(Limb.BODY), "model " + id);
            assertTrue(skeleton.has(Limb.HEAD), "model " + id);
            assertTrue(skeleton.height() > .5 && skeleton.height() < 2, "height of model " + id);
        }
    }

    @Test
    void onlyFloatersHaveNoLegsAndBeastsHaveAllFour() throws IOException {
        Map<Integer, Skeleton> table = table();
        for (int id = 0; id < 100; id++) {
            Skeleton skeleton = table.get(id);
            assertEquals(skeleton.build() == Build.FLOATER, skeleton.legless(), "model " + id);
            if (skeleton.build() == Build.QUADRUPED || skeleton.build() == Build.SCORPION)
                for (Limb limb : Limb.values())
                    if (limb.above() == null) assertTrue(skeleton.has(limb), limb + " of model " + id);
        }
    }

    @Test
    void aBeastsFrontLegsStandAheadOfItsHindLegs() throws IOException {
        for (Skeleton skeleton : table().values()) {
            if (skeleton.build() != Build.QUADRUPED) continue;
            assertTrue(skeleton.joint(Limb.ARM_R)[2] > 0 && skeleton.joint(Limb.LEG_R)[2] < 0);
        }
    }

    @Test
    void jointsStayInsideTheModelAndMirror() throws IOException {
        for (Skeleton skeleton : table().values()) {
            for (Limb limb : Limb.values()) {
                if (!skeleton.has(limb)) continue;
                for (float v : skeleton.joint(limb)) assertTrue(Math.abs(v) <= 1, limb + " " + v);
            }
            for (Limb limb : Limb.values())
                if (skeleton.has(limb) && limb.above() != null) assertTrue(skeleton.has(limb.above()), limb + "");
            for (Limb[] pair : new Limb[][] {
                {Limb.ARM_R, Limb.ARM_L},
                {Limb.LEG_R, Limb.LEG_L},
                {Limb.FORE_R, Limb.FORE_L},
                {Limb.SHIN_R, Limb.SHIN_L}
            }) {
                if (!skeleton.has(pair[0])) continue;
                float[] right = skeleton.joint(pair[0]), left = skeleton.joint(pair[1]);
                assertTrue(right[0] > 0, "right side at +x");
                assertEquals(right[0], -left[0], 1e-4);
                assertEquals(right[1], left[1], 1e-4);
            }
        }
    }

    @Test
    void buildAndHeightAreRead() {
        Skeleton skeleton =
                Skeleton.parse(List.of("28 build quadruped", "28 height 0.9")).get(28);
        assertEquals(Build.QUADRUPED, skeleton.build());
        assertEquals(.9f, skeleton.height(), 1e-6);
        assertEquals(
                Build.BIPED, Skeleton.parse(List.of("3 body 0 -0.5 0")).get(3).build());
    }

    @Test
    void aMissingLimbStandsAtTheFeet() {
        Skeleton skeleton =
                Skeleton.parse(List.of("# comment", "", "3 body 0 -0.5 0")).get(3);
        assertTrue(skeleton.has(Limb.BODY));
        assertFalse(skeleton.has(Limb.ARM_R));
        assertEquals(-.5f, skeleton.joint(Limb.ARM_R)[1]);
    }

    @Test
    void badLinesAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> Skeleton.parse(List.of("0 tail 0 0 0")));
        assertThrows(IllegalArgumentException.class, () -> Skeleton.parse(List.of("0 body 0 0")));
        assertThrows(IllegalArgumentException.class, () -> Skeleton.parse(List.of("0 build robot")));
        assertThrows(IllegalArgumentException.class, () -> Skeleton.parse(List.of("x body 0 0 0")));
    }
}
