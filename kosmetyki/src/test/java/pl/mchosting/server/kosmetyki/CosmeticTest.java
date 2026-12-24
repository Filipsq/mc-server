package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.api.Cosmetics;

class CosmeticTest {

    @Test
    void idsAreValidUniqueAndLookUp() {
        Set<String> ids = new HashSet<>();
        for (Cosmetic cosmetic : Cosmetic.values()) {
            assertTrue(Cosmetics.isValidId(cosmetic.id()));
            assertTrue(ids.add(cosmetic.id()));
            assertEquals(cosmetic, Cosmetic.byId(cosmetic.id()).orElseThrow());
        }
        for (Slot slot : Slot.values()) {
            assertTrue(Cosmetic.inCategory(slot.category()).size() >= 4, slot.name());
        }
        assertEquals(Cosmetic.values().length, ids.size());
        assertEquals(
                Cosmetic.values().length,
                Arrays.stream(Cosmetic.values()).map(Cosmetic::id).distinct().count());
    }

    /** Everything has a price, but what comes with a rank: that has none, and stands at the end of the list. */
    @Test
    void onlyTheThingsOfTheOwnerAreNotForSale() {
        List<Cosmetic> given = Arrays.stream(Cosmetic.values())
                .filter(cosmetic -> !cosmetic.forSale())
                .toList();
        assertEquals(
                List.of(
                        Cosmetic.GLOWA_KORONA_WLASCICIELA,
                        Cosmetic.ZBROJA_WLASCICIELA,
                        Cosmetic.REKAWICE_WLASCICIELA,
                        Cosmetic.BUTY_WLASCICIELA),
                given);
        for (Cosmetic cosmetic : Cosmetic.values()) {
            assertEquals(cosmetic.forSale(), cosmetic.price() > 0, cosmetic.name());
        }
    }

    /** Every slot is sold in one of the shop's eight categories, and the game shops' page lays out its tiles. */
    @Test
    void slotsBelongToTheShopsCategories() {
        for (Slot slot : Slot.values()) {
            assertTrue(Shelf.CATEGORIES.contains(slot.category()), slot.name());
            assertTrue(Cosmetic.inCategory(slot.category()).containsAll(Cosmetic.in(slot)), slot.name());
        }
        assertTrue(Shelf.CATEGORIES.size() <= ShopGlyphs.MAX_TILES);
        for (int count = 0; count <= ShopMenu.SECTION_MAX; count++) {
            assertEquals(count, ShopMenu.spaced(count).length);
        }
    }

    @Test
    void headwearAndPetsHaveModels() {
        Path items = Path.of("..", "resourcepack", "pack", "assets", "mchosting", "items");
        for (Slot slot : List.of(Slot.GLOWA, Slot.PET, Slot.LATAJACY)) {
            for (Cosmetic cosmetic : Cosmetic.in(slot)) {
                assertTrue(cosmetic.model().startsWith("kosmetyki/" + slot.id()), cosmetic.name());
                assertTrue(Files.exists(items.resolve(cosmetic.model() + ".json")), cosmetic.name());
            }
        }
    }

    /** Capes swing, backpacks are stiff, wings beat; only the back has a mount. */
    @Test
    void backThingsKnowHowTheyAreWorn() {
        assertEquals(BackMount.CAPE, Cosmetic.PELERYNA_BOHATERA.mount());
        assertEquals(BackMount.CAPE, Cosmetic.PELERYNA_ZORZY_POLARNEJ.mount());
        assertEquals(BackMount.WINGS3D, Cosmetic.SKRZYDLA_FENIKSA.mount());
        assertEquals(BackMount.WINGS3D, Cosmetic.SKRZYDLA_ZORZY.mount());
        assertEquals(BackMount.CAPE, Cosmetic.PLASZCZ_ZORZY.mount());
        assertEquals(BackMount.PACK, Cosmetic.PLECAK_LISEK.mount());
        assertEquals("peleryna.skrzydla_feniksa", Cosmetic.SKRZYDLA_FENIKSA.id());
        assertEquals(
                "kosmetyki/zestaw/zbroja_feniksa__rekawice_ogniste",
                Pack.layers(List.of(Cosmetic.ZBROJA_FENIKSA, Cosmetic.REKAWICE_OGNISTE)));
        for (Cosmetic cosmetic : Cosmetic.values()) {
            assertEquals(cosmetic.slot() == Slot.PELERYNA, cosmetic.mount() != null, cosmetic.name());
        }
    }
}
