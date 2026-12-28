package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.api.CosmeticPurchase;
import pl.mchosting.server.api.Cosmetics;
import pl.mchosting.server.api.DailyStreak;
import pl.mchosting.server.api.PlayerProfile;
import pl.mchosting.server.api.PlayerRank;
import pl.mchosting.server.api.ProfileService;
import pl.mchosting.server.api.RankService;

class AccountsTest {

    private static final UUID PLAYER = new UUID(1, 2);
    private static final Cosmetic CROWN = Cosmetic.GLOWA_KORONA_WLASCICIELA;

    private Cosmetics saved = Cosmetics.NONE;
    private long mcoins = 500;
    private RankService ranks = null;

    private final Accounts accounts = new Accounts(core(), () -> ranks);

    /** One account, changed by the same rules as in the core plugin. */
    private ProfileService core() {
        return (ProfileService) Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[] {ProfileService.class}, (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "buyCosmetic" -> {
                            if (saved.owns((String) args[1])) {
                                return CosmeticPurchase.ALREADY_OWNED;
                            }
                            if (mcoins < (long) args[2]) {
                                return CosmeticPurchase.TOO_FEW_MCOINS;
                            }
                            mcoins -= (long) args[2];
                            saved = saved.withOwned((String) args[1]);
                            return CosmeticPurchase.BOUGHT;
                        }
                        case "wearCosmetic" -> {
                            Optional<String> id = args[2] == null
                                    ? Optional.empty()
                                    : ((Optional<?>) args[2]).map(String.class::cast);
                            saved = saved.withWorn((String) args[1], id);
                            return profile();
                        }
                        case "profile" -> {
                            return PLAYER.equals(args[0]) ? Optional.of(profile()) : Optional.empty();
                        }
                        default -> throw new UnsupportedOperationException(method.getName());
                    }
                });
    }

    private PlayerProfile profile() {
        return new PlayerProfile(PLAYER, 0, 0, mcoins, DailyStreak.NONE, Map.of(), Instant.EPOCH, true, saved);
    }

    private void rank(String id) {
        ranks = player -> new PlayerRank(id, id, "gray", "", 0, true);
    }

    @Test
    void theOwnerPutsOnWhatTheRankGivesWithoutPaying() {
        rank(RankGifts.OWNER);
        assertTrue(accounts.of(PLAYER).owns(CROWN.id()));
        accounts.wear(PLAYER, CROWN.slot(), Optional.of(CROWN.id()));
        assertEquals(
                Optional.of(CROWN.id()), accounts.of(PLAYER).worn(CROWN.slot().id()));
        assertEquals(500, accounts.mcoins(PLAYER));
        accounts.wear(PLAYER, CROWN.slot(), Optional.empty());
        assertTrue(accounts.of(PLAYER).worn(CROWN.slot().id()).isEmpty());
        // And the whole outfit at once, the cape of the shop with it.
        for (Cosmetic part : Collection.WLASCICIEL.parts()) {
            accounts.wear(PLAYER, part.slot(), Optional.of(part.id()));
        }
        assertEquals(
                Collection.WLASCICIEL.parts().size(),
                accounts.of(PLAYER).equipped().size());
        assertEquals(500, accounts.mcoins(PLAYER));
    }

    @Test
    void withTheRankGoesTheOutfitAndWithItItComesBack() {
        rank(RankGifts.OWNER);
        accounts.wear(PLAYER, CROWN.slot(), Optional.of(CROWN.id()));
        rank("admin");
        assertFalse(accounts.of(PLAYER).owns(CROWN.id()));
        assertTrue(accounts.of(PLAYER).equipped().isEmpty());
        rank(RankGifts.OWNER);
        assertEquals(
                Optional.of(CROWN.id()), accounts.of(PLAYER).worn(CROWN.slot().id()));
    }

    @Test
    void nobodyElseGetsIt() {
        rank("admin");
        assertThrows(
                IllegalArgumentException.class, () -> accounts.wear(PLAYER, CROWN.slot(), Optional.of(CROWN.id())));
        ranks = null; // a server without the ranks plugin
        assertFalse(accounts.of(PLAYER).owns(CROWN.id()));
        assertThrows(
                IllegalArgumentException.class, () -> accounts.wear(PLAYER, CROWN.slot(), Optional.of(CROWN.id())));
        assertEquals(Cosmetics.NONE, saved);
    }

    /** Also not for all the mcoins in the world. */
    @Test
    void itCannotBeBought() {
        mcoins = 1_000_000;
        for (String rank : new String[] {"gracz", RankGifts.OWNER}) {
            rank(rank);
            assertThrows(IllegalArgumentException.class, () -> accounts.buy(PLAYER, CROWN, 0));
            assertThrows(IllegalArgumentException.class, () -> accounts.buy(PLAYER, CROWN, 1500));
        }
        assertEquals(CosmeticPurchase.BOUGHT, accounts.buy(PLAYER, Cosmetic.PELERYNA_MCHOSTING, 1500));
        assertEquals(1_000_000 - 1500, mcoins);
        assertEquals(Set.of(Cosmetic.PELERYNA_MCHOSTING.id()), saved.owned());
    }

    @Test
    void someoneWhoseAccountIsNotLoadedHasNothing() {
        rank(RankGifts.OWNER);
        assertEquals(Cosmetics.NONE, accounts.of(new UUID(3, 4)));
        assertEquals(0, accounts.mcoins(new UUID(3, 4)));
    }
}
