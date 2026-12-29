package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class GearPartTest {

    private static final Path PACK = Path.of("..", "resourcepack", "pack", "assets", "mchosting");

    @Test
    void readsPartsWithAndWithoutAJoint() {
        Map<Cosmetic, List<GearPart>> parts = GearPart.parse(List.of(
                "# a comment",
                "",
                "zbroja_feniksa zbroja_feniksa body 0.0 19.5 -1.0 0.54 own",
                "peleryna_feniksa peleryna_feniksa_2 cape 0.1 -3.0 1.7 0.46 0.0 -5.7 1.0"));
        GearPart body = parts.get(Cosmetic.ZBROJA_FENIKSA).getFirst();
        assertEquals("kosmetyki/zbroja_feniksa", body.model());
        assertEquals(GearPart.Hold.BODY, body.hold());
        assertEquals(new Vector3f(0, 19.5f, -1), body.middle());
        assertTrue(body.own());
        GearPart cape = parts.get(Cosmetic.PELERYNA_FENIKSA).getFirst();
        assertEquals(new Vector3f(0, -5.7f, 1), cape.joint());
        assertEquals(.46f, cape.size());
        assertThrows(IllegalArgumentException.class, () -> GearPart.parse(List.of("zbroja_feniksa x body 1 2 3")));
        assertThrows(IllegalArgumentException.class, () -> GearPart.parse(List.of("nic x body 1 2 3 4")));
    }

    /** The plugin's list and the resource pack are written by the same script: neither may be older than the other. */
    @Test
    void everyPartIsInTheResourcePack() {
        int found = 0;
        for (Cosmetic cosmetic : Cosmetic.values()) {
            for (GearPart part : GearPart.of(cosmetic)) {
                found++;
                item(part.model());
                if (part.own()) {
                    item(part.model() + "_own");
                    if (part.hold().armour()) {
                        item(part.model() + "_own_low");
                    }
                    if (part.hold().shoulder()) {
                        item(part.model() + "_own_ruch");
                        item(part.model() + "_own_low_ruch");
                    }
                }
            }
        }
        assertTrue(found > 0);
        for (Cosmetic cosmetic : Cosmetic.in(Slot.ZBROJA)) {
            List<GearPart.Hold> holds =
                    GearPart.of(cosmetic).stream().map(GearPart::hold).toList();
            assertEquals(
                    Set.of(GearPart.Hold.BODY, GearPart.Hold.SHOULDER_P, GearPart.Hold.SHOULDER_L),
                    holds.stream().filter(hold -> hold != GearPart.Hold.SKIRT).collect(Collectors.toSet()),
                    cosmetic.name());
            assertEquals(Set.copyOf(holds).size(), holds.size(), cosmetic.name());
            layers(Pack.layers(List.of(cosmetic)));
        }
    }

    /** One item on the chest shows armour and gloves together: the pack has a file for every choice. */
    @Test
    void everyChoiceOfThingsOnTheChestHasItsLayers() {
        assertEquals("kosmetyki/zbroja_feniksa", Pack.layers(List.of(Cosmetic.ZBROJA_FENIKSA)));
        for (Cosmetic armour : Cosmetic.in(Slot.ZBROJA)) {
            for (Cosmetic glove : Cosmetic.in(Slot.REKAWICE)) {
                layers(Pack.layers(List.of(armour, glove)));
            }
        }
    }

    /** Every cape hangs in boards that swing one under the other, and out of every backpack looks an animal. */
    @Test
    void everythingForTheBackMoves() {
        for (Cosmetic back : Cosmetic.in(Slot.PELERYNA)) {
            List<GearPart.Hold> holds =
                    GearPart.of(back).stream().map(GearPart::hold).toList();
            switch (back.mount()) {
                case CAPE -> {
                    assertEquals(GearPart.Hold.CAPE, holds.getFirst(), back.name());
                    assertEquals(GearPart.Hold.CAPE, holds.get(1), back.name());
                    assertTrue(holds.stream().allMatch(GearPart.Hold::cape), back.name());
                }
                case PACK -> {
                    assertEquals(GearPart.Hold.PACK, holds.getFirst(), back.name());
                    assertTrue(holds.contains(GearPart.Hold.FRIEND), back.name());
                    assertTrue(holds.stream().allMatch(GearPart.Hold::pack), back.name());
                    assertTrue(GearPart.of(back).stream().allMatch(GearPart::own), "out of the wearer's eyes");
                }
                case WINGS3D -> assertEquals(List.of(), holds, back.name());
            }
        }
    }

    private static void item(String model) {
        assertTrue(Files.exists(PACK.resolve("items/" + model + ".json")), model);
    }

    private static void layers(String equipment) {
        assertTrue(Files.exists(PACK.resolve("equipment/" + equipment + ".json")), equipment);
    }
}
