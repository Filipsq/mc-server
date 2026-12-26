package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigInteger;
import org.junit.jupiter.api.Test;

class PenLookTest {

    private static Hunter withSlots(int slots) {
        return Hunter.of(new BigInteger("9000000000000000000"), 0, 0, Weapon.LUK_MYSLIWEGO, TargetTier.SLOMA, slots);
    }

    @Test
    void anEarlierLookKeepsThePlacesOfTheBestPen() {
        Hunter hunter = withSlots(42);
        assertEquals(PenStyle.AURORA, hunter.penLook());
        assertTrue(hunter.usePenLook(PenStyle.LAS));
        assertEquals(PenStyle.LAS, hunter.penLook());
        assertEquals(PenStyle.AURORA, hunter.penLevel());
        assertEquals(42, hunter.slots());
        assertTrue(hunter.usePenLook(PenStyle.AURORA));
        assertEquals(PenStyle.AURORA, hunter.penLook());
    }

    @Test
    void aLookNotBoughtYetStaysLocked() {
        Hunter hunter = withSlots(12);
        assertFalse(hunter.usePenLook(PenStyle.BURSZTYN));
        assertEquals(PenStyle.SAD, hunter.penLook());
    }

    @Test
    void aBiggerPenShowsItsOwnBuilding() {
        Hunter hunter = withSlots(36);
        hunter.usePenLook(PenStyle.LAKA);
        assertEquals(Hunter.Purchase.BOUGHT, hunter.buySlots());
        assertEquals(PenStyle.AURORA, hunter.penLook());
    }

    @Test
    void theLookIsSaved() {
        Hunter hunter = withSlots(30);
        hunter.usePenLook(PenStyle.LOD);
        Hunter loaded = HunterCodec.decode(HunterCodec.encode(hunter));
        assertEquals(PenStyle.LOD, loaded.penLook());
        assertEquals(30, loaded.slots());
    }

    @Test
    void aSavedLookThatIsNotBoughtIsIgnored() {
        var values = HunterCodec.encode(withSlots(10));
        values.put("penLook", "AURORA");
        assertEquals(PenStyle.LAS, HunterCodec.decode(values).penLook());
    }
}
