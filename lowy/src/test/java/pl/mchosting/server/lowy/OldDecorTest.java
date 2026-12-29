package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.math.BigInteger;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The decorations of the pen are gone (Fiq 23.12); whoever bought some has the coins back. */
class OldDecorTest {

    @Test
    void theCoinsComeBackOnce() {
        Map<String, String> old = Map.of("money", "100", "decor", "KWIATY,MUR");
        Hunter hunter = HunterCodec.decode(old);
        // The leaderboards read the save of a player who is away the same way.
        assertEquals(hunter.money(), HunterCodec.money(old));
        assertEquals(new BigInteger("2005000100"), hunter.money());
        Map<String, String> saved = HunterCodec.encode(hunter);
        assertFalse(saved.containsKey("decor"));
        assertEquals(hunter.money(), HunterCodec.decode(saved).money());
    }

    @Test
    void theDearestSetComesBackWhole() {
        Hunter hunter = HunterCodec.decode(Map.of("decor", "KWIATY,LATARNIE,MUR,SCIANY,ZLOTA_POSADZKA"));
        assertEquals(new BigInteger("50302105000000"), hunter.money());
    }

    @Test
    void otherSavesKeepTheirMoney() {
        assertEquals(
                BigInteger.TEN,
                HunterCodec.decode(Map.of("money", "10", "decor", "")).money());
        assertEquals(
                BigInteger.TEN,
                HunterCodec.decode(Map.of("money", "10", "decor", "NIEZNANE")).money());
        assertEquals(BigInteger.TEN, HunterCodec.decode(Map.of("money", "10")).money());
    }
}
