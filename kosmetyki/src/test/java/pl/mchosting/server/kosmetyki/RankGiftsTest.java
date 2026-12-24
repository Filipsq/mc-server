package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.api.Cosmetics;

class RankGiftsTest {

    private static final String CROWN = Cosmetic.GLOWA_KORONA_WLASCICIELA.id();
    private static final String BOOTS = Cosmetic.BUTY_LODOWE.id();

    /** Someone who bought and wears ice boots. */
    private static final Cosmetics PLAYER =
            Cosmetics.NONE.withOwned(BOOTS).withWorn(Slot.BUTY.id(), Optional.of(BOOTS));

    @Test
    void onlyTheOwnerGetsTheOutfit() {
        Set<String> outfit =
                Collection.WLASCICIEL.parts().stream().map(Cosmetic::id).collect(Collectors.toSet());
        assertEquals(outfit, RankGifts.of(RankGifts.OWNER));
        Cosmetics owner = RankGifts.seen(PLAYER, RankGifts.OWNER);
        assertTrue(owner.owned().containsAll(outfit));
        assertTrue(owner.owns(BOOTS), "keeps what they bought");
        assertEquals(PLAYER.equipped(), owner.equipped(), "nothing is put on by itself");
        for (String rank : new String[] {null, "gracz", "admin", "moderator", "Wlasciciel"}) {
            assertTrue(RankGifts.of(rank).isEmpty(), rank);
            assertSame(PLAYER, RankGifts.seen(PLAYER, rank), rank);
        }
    }

    /** The account remembers what the owner wore, but it neither shows nor belongs to someone without the rank. */
    @Test
    void whoLosesTheRankLosesItsThings() {
        Cosmetics account = PLAYER.withOwned(CROWN).withWorn(Slot.GLOWA.id(), Optional.of(CROWN));
        assertEquals(
                Optional.of(CROWN), RankGifts.seen(account, RankGifts.OWNER).worn(Slot.GLOWA.id()));
        for (String rank : new String[] {null, "gracz", "admin"}) {
            Cosmetics seen = RankGifts.seen(account, rank);
            assertFalse(seen.owns(CROWN));
            assertTrue(seen.worn(Slot.GLOWA.id()).isEmpty());
            assertEquals(PLAYER, seen);
        }
    }

    /** Asked on every tick: an account with everything in it already is not built again. */
    @Test
    void anOwnerWhoWoreItAllHasItInTheirAccount() {
        Cosmetics account = PLAYER;
        for (Cosmetic part : Collection.WLASCICIEL.parts()) {
            account = account.withOwned(part.id());
        }
        assertSame(account, RankGifts.seen(account, RankGifts.OWNER));
    }

    /** The cape of the outfit is for sale too: who bought it keeps it whatever their rank is. */
    @Test
    void aBoughtCapeStays() {
        String cape = Cosmetic.PELERYNA_MCHOSTING.id();
        Cosmetics account = PLAYER.withOwned(cape).withWorn(Slot.PELERYNA.id(), Optional.of(cape));
        assertSame(account, RankGifts.seen(account, "gracz"));
    }
}
