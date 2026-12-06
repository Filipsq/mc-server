package pl.mchosting.server.rangi;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import pl.mchosting.server.rangi.RankPolicy.Authority;
import pl.mchosting.server.rangi.RankPolicy.Decision;

class RankPolicyTest {

    @Test
    void ownerMayGiveAdmin() {
        assertEquals(Decision.OK, RankPolicy.check(Authority.ALL, Rank.GRACZ, Rank.ADMIN));
    }

    @Test
    void adminMayGiveRanksBelowAdmin() {
        assertEquals(Decision.OK, RankPolicy.check(Authority.BELOW_ADMIN, Rank.GRACZ, Rank.MODERATOR));
        assertEquals(Decision.RANK_TOO_HIGH, RankPolicy.check(Authority.BELOW_ADMIN, Rank.GRACZ, Rank.ADMIN));
        assertEquals(Decision.TARGET_TOO_HIGH, RankPolicy.check(Authority.BELOW_ADMIN, Rank.WLASCICIEL, Rank.GRACZ));
    }

    @Test
    void sameRankIsAlreadyHas() {
        assertEquals(Decision.ALREADY_HAS, RankPolicy.check(Authority.ALL, Rank.MODERATOR, Rank.MODERATOR));
    }

    @Test
    void adminCannotChangeAnotherAdmin() {
        assertEquals(Decision.TARGET_TOO_HIGH, RankPolicy.check(Authority.BELOW_ADMIN, Rank.ADMIN, Rank.MODERATOR));
    }

    @Test
    void ownerCanTakeAdminAway() {
        assertEquals(Decision.OK, RankPolicy.check(Authority.ALL, Rank.ADMIN, Rank.GRACZ));
    }

    @Test
    void playersMayNotGiveRanks() {
        assertEquals(Decision.NOT_ALLOWED, RankPolicy.check(Authority.NONE, Rank.GRACZ, Rank.TWORCA));
    }
}
