package pl.mchosting.server.smecz;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class SmeczRewardsTest {

    @Test
    void mniejNiz5PunktowRazemDajeNic() {
        assertEquals(SmeczRewards.Payout.NONE, SmeczRewards.payout(4, false, true, 2, 4));
        assertEquals(SmeczRewards.Payout.NONE, SmeczRewards.payout(2, true, true, 1, 0));
    }

    @Test
    void meczZBotemDajeTylkoNagrodeZaGreI0Mcoinow() {
        SmeczRewards.Payout payout = SmeczRewards.payout(1, true, true, 3, 10);
        assertTrue(payout.mcoins() == 0);
        assertNotEquals(pl.mchosting.server.api.Reward.NONE, payout.reward());
        // przegrana z botem tez tylko nagroda za gre
        SmeczRewards.Payout loss = SmeczRewards.payout(1, true, false, 0, 10);
        assertEquals(0, loss.mcoins());
        assertNotEquals(pl.mchosting.server.api.Reward.NONE, loss.reward());
    }

    @Test
    void wygranyZGraczamiDostaje2McoinyPrzegrany0() {
        SmeczRewards.Payout win = SmeczRewards.payout(4, false, true, 3, 12);
        assertEquals(2, win.mcoins());
        SmeczRewards.Payout lose = SmeczRewards.payout(4, false, false, 1, 12);
        assertEquals(0, lose.mcoins());
    }
}
