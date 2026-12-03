package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

class HunterCodecTest {

    @Test
    void roundTripWithMoneyRangeWeaponAndAnimals() {
        Hunter hunter = Hunter.fresh();
        hunter.addMoney(50_000);
        hunter.addRange(3_200);
        hunter.buyNextWeapon();
        hunter.buyNextTarget();

        Specimen chicken = new Specimen(Species.KURCZAK, Size.ZWYKLY, Finish.ZWYKLY);
        Specimen fox = new Specimen(Species.LIS, Size.DUZY, Finish.ZLOTY);
        for (int i = 0; i < 8; i++) {
            hunter.addCatch(chicken);
        }
        hunter.addCatch(fox);

        Map<String, String> encoded = HunterCodec.encode(hunter);
        Hunter decoded = HunterCodec.decode(encoded);
        assertEquals(encoded, HunterCodec.encode(decoded));
    }

    @Test
    void emptyMapProducesFreshHunter() {
        assertEquals(HunterCodec.encode(Hunter.fresh()), HunterCodec.encode(HunterCodec.decode(Map.of())));
    }

    @Test
    void ignoresUnknownEntriesAndBadNumbers() {
        Hunter decoded = HunterCodec.decode(Map.of(
                "money",
                "abc",
                "range",
                "xyz",
                "weapon",
                "XYZ",
                "target",
                "NONE",
                "animals",
                "SMOK/DUZY/ZLOTY/1,KROWA/WIELKI/ZLOTY/1"));

        assertEquals(0, decoded.money());
        assertEquals(0, decoded.range());
        assertEquals(Weapon.LUK_MYSLIWEGO, decoded.weapon());
        assertEquals(TargetTier.SLOMA, decoded.target());
        assertEquals(1, decoded.animals().size());
        assertEquals(Species.KROWA, decoded.animals().getFirst().specimen().species());
    }
}
