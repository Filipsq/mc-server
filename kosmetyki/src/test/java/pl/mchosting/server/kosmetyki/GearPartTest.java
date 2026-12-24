package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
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
                    if (part.hold() == GearPart.Hold.BODY) {
                        item(part.model() + "_own_low");
                    }
                }
            }
        }
        assertTrue(found > 0);
        for (Cosmetic cosmetic : Cosmetic.in(Slot.ZBROJA)) {
            assertEquals(1, GearPart.of(cosmetic).size(), cosmetic.name());
            layers(Pack.layers(List.of(cosmetic)));
        }
    }

    /** One item on the chest shows armour, gloves and a cloak together: the pack has a file for every choice. */
    @Test
    void everyChoiceOfThingsOnTheChestHasItsLayers() {
        List<Cosmetic> cloaks = Cosmetic.in(Slot.PELERYNA).stream()
                .filter(back -> back.mount() == BackMount.WINGS)
                .toList();
        assertEquals("kosmetyki/zbroja_feniksa", Pack.layers(List.of(Cosmetic.ZBROJA_FENIKSA)));
        assertEquals(
                "kosmetyki/zestaw/zbroja_feniksa__rekawice_ogniste__plaszcz_zorzy",
                Pack.layers(List.of(Cosmetic.ZBROJA_FENIKSA, Cosmetic.REKAWICE_OGNISTE, Cosmetic.PLASZCZ_ZORZY)));
        for (Cosmetic glove : Cosmetic.in(Slot.REKAWICE)) {
            cloaks.forEach(cloak -> layers(Pack.layers(List.of(glove, cloak))));
        }
        for (Cosmetic armour : Cosmetic.in(Slot.ZBROJA)) {
            cloaks.forEach(cloak -> layers(Pack.layers(List.of(armour, cloak))));
            for (Cosmetic glove : Cosmetic.in(Slot.REKAWICE)) {
                layers(Pack.layers(List.of(armour, glove)));
                cloaks.forEach(cloak -> layers(Pack.layers(List.of(armour, glove, cloak))));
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
