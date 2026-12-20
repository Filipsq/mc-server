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
    void everyRegionHasABodyAndAHead() throws IOException {
        Map<Integer, Skeleton> table = table();
        assertEquals(10, table.size());
        for (int region = 0; region < 10; region++) {
            Skeleton skeleton = table.get(region);
            assertTrue(skeleton.has(Limb.BODY), "region " + region);
            assertTrue(skeleton.has(Limb.HEAD), "region " + region);
        }
    }

    @Test
    void onlyTheWraithFloats() throws IOException {
        Map<Integer, Skeleton> table = table();
        for (int region = 0; region < 10; region++)
            assertEquals(region == 9, table.get(region).legless(), "region " + region);
    }

    @Test
    void jointsStayInsideTheModelAndMirror() throws IOException {
        for (Skeleton skeleton : table().values()) {
            for (Limb limb : Limb.values()) {
                if (!skeleton.has(limb)) continue;
                for (float v : skeleton.joint(limb)) assertTrue(Math.abs(v) <= 1, limb + " " + v);
            }
            for (Limb[] pair : new Limb[][] {{Limb.ARM_R, Limb.ARM_L}, {Limb.LEG_R, Limb.LEG_L}}) {
                if (!skeleton.has(pair[0])) continue;
                float[] right = skeleton.joint(pair[0]), left = skeleton.joint(pair[1]);
                assertTrue(right[0] > 0, "right side at +x");
                assertEquals(right[0], -left[0], 1e-4);
                assertEquals(right[1], left[1], 1e-4);
            }
        }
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
    }
}
