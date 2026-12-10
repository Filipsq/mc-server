package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class ShopConfigTest {

    @Test
    void parsesCratePathsWithSlashes() {
        ShopConfig shop = ShopConfig.parse(Map.of(
                "skrzynki/drewniana/cena-klucza-mcoin", 15,
                "skrzynki/drewniana/nagrody/pieniadze-100k", 4,
                "skrzynki/drewniana/nagrody/mnoznik-pieniedzy-x1.5", 1));
        Crate crate = shop.crate("drewniana").orElseThrow();
        assertEquals(15, crate.keyPrice());
        assertEquals(2, crate.rewards().size());
        assertTrue(shop.problems().isEmpty());
    }

    @Test
    void skipsBrokenCratesAndUnknownRewards() {
        ShopConfig shop = ShopConfig.parse(Map.of(
                "skrzynki/bez-ceny/nagrody/pieniadze-100k", 1,
                "skrzynki/bez-nagrod/cena-klucza-mcoin", 5,
                "skrzynki/zla/cena-klucza-mcoin", 5,
                "skrzynki/zla/nagrody/cos", 3,
                "skrzynki/zla/nagrody/pieniadze-1k", 2));
        assertTrue(shop.crate("bez-ceny").isEmpty());
        assertTrue(shop.crate("bez-nagrod").isEmpty());
        assertTrue(shop.crate("zla").isPresent());
        String problems = String.join("\n", shop.problems());
        assertTrue(problems.contains("brak cena-klucza-mcoin"));
        assertTrue(problems.contains("brak nagród"));
        assertTrue(problems.contains("nieznana nagroda"));
    }
}
