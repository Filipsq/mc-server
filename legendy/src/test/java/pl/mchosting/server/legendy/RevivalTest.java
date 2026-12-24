package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** A fallen party that rises for mcoins: where it may, how long it can think, and in what state it comes back. */
final class RevivalTest {
    private static final int TODAY = 20_000;

    @Test
    void mcoinsReviveInOrdinaryDungeonsOnly() {
        for (Challenge mode : Challenge.values())
            assertEquals(mode == Challenge.NORMAL, Revival.sold(mode, false), mode.title);
        assertFalse(Revival.sold(Challenge.NORMAL, true), "not in the tutorial");
    }

    @Test
    void theClockCountsTwentySecondsAndEndsOnce() {
        Revival revival = new Revival("Porażka");
        assertEquals(20, revival.seconds());
        int ticks = 0;
        for (int frame = 1; frame < Revival.FRAMES; frame++) {
            assertFalse(revival.step(), "frame " + frame);
            assertTrue(revival.seconds() >= 1, "frame " + frame);
            assertEquals(frame >= Revival.DEAF, revival.hears(), "frame " + frame);
            if (revival.tick()) assertEquals(20 - ++ticks, revival.seconds());
        }
        assertEquals(19, ticks);
        assertTrue(revival.step());
        assertEquals(0, revival.seconds());
    }

    @Test
    void theRunEndsWhenNobodyWantsToGoOn() {
        UUID ada = new UUID(0, 1), ben = new UUID(0, 2);
        Revival alone = new Revival("");
        assertTrue(alone.leave(ada, List.of(ada)));
        Revival both = new Revival("");
        assertFalse(both.leave(ada, List.of(ada, ben)));
        assertFalse(both.leave(ada, List.of(ada, ben)), "one player has one vote");
        assertTrue(both.left(ada));
        assertFalse(both.left(ben));
        assertTrue(both.leave(ben, List.of(ada, ben)));
    }

    @Test
    void thePartyComesBackWholeAndTheEnemiesWait() {
        Battle battle = new Battle(0, 1);
        battle.freeze = 0;
        battle.shield = 0;
        int enemy = battle.enemy;
        battle.hurt(100_000);
        assertEquals(0, Math.max(0, battle.health));
        battle.rise();
        assertEquals(battle.vigor, battle.health);
        assertEquals(enemy, battle.enemy, "the enemies keep the wounds they have, and heal none");
        assertTrue(battle.freeze >= Revival.CALM);
        assertFalse(battle.phoenix, "a paid revival is no feather");
    }

    @Test
    void theFreeFeatherStillWorksFirstAndIsSeen() {
        Battle battle = new Battle(0, 1);
        battle.shield = 0;
        battle.phoenix = true;
        assertFalse(battle.rose);
        battle.hurt(100_000);
        assertEquals(Battle.FEATHER, battle.health);
        assertTrue(battle.rose);
        assertFalse(battle.phoenix);
        battle.hurt(100_000);
        assertTrue(battle.health <= 0, "one feather, one time");
    }

    @Test
    void aRevivalGetsDearerDuringTheDayAndIsUsedUpAtOnce() {
        WarePrices prices = CombatData.prices();
        Satchel satchel = new Satchel();
        for (int piece = 0; piece < Ware.STEPS; piece++) {
            assertEquals(piece, satchel.step(Ware.REVIVAL, TODAY));
            assertEquals(
                    prices.mcoins(Ware.STRENGTH, piece), prices.mcoins(Ware.REVIVAL, piece), "as dear as a potion");
            satchel.buy(Ware.REVIVAL, prices.mcoins(Ware.REVIVAL, piece), false, 1, TODAY);
            assertEquals(0, satchel.left(Ware.REVIVAL), "nothing to keep for later");
        }
        assertEquals(Ware.STEPS, satchel.step(Ware.REVIVAL, TODAY));
        assertEquals(0, satchel.step(Ware.STRENGTH, TODAY), "potions are counted apart");
        assertEquals(
                Ware.STEPS, Satchel.load(satchel.save()).step(Ware.REVIVAL, TODAY), "also after a visit elsewhere");
        assertEquals(0, satchel.step(Ware.REVIVAL, TODAY + 1));
        assertFalse(Ware.STALL.contains(Ware.REVIVAL), "sold where a party falls, not on the square");
    }

    @Test
    void theMousePointerDoesNotOpenOnAButton() {
        Set<Integer> taken = new HashSet<>(Set.of(RevivalScreen.CLOCK));
        for (int[] area : List.of(RevivalScreen.ABOUT, RevivalScreen.STEPS, RevivalScreen.LEAVE, RevivalScreen.RISE))
            for (int slot : area) assertTrue(taken.add(slot), "slot " + slot);
        assertEquals(45, taken.size(), "the window has no dead slot under its bar");
    }
}
