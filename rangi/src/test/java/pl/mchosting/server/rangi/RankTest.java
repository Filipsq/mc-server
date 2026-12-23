package pl.mchosting.server.rangi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RankTest {

    @Test
    void byIdIgnoresCase() {
        assertEquals(Rank.ADMIN, Rank.byId("ADMIN").orElseThrow());
        assertTrue(Rank.byId("krol").isEmpty());
    }

    @Test
    void idsAreUniqueAndPlain() {
        Set<String> ids = new HashSet<>();
        for (Rank rank : Rank.values()) {
            assertTrue(ids.add(rank.id()));
            assertTrue(rank.id().matches("[a-z0-9_]+"));
        }
    }

    @Test
    void plainPlayerHasNoTagAndOnlyTopRanksAreTop() {
        assertFalse(Rank.GRACZ.hasTag());
        assertTrue(Rank.GRACZ.permissions().isEmpty());
        for (Rank rank : Rank.values()) {
            assertEquals(rank == Rank.WLASCICIEL || rank == Rank.ADMIN, rank.isTop());
            assertEquals(rank.isTop(), rank.permissions().contains(Permissions.LEGENDY_GALLERY));
            assertEquals(rank.isTop(), rank.permissions().contains(Permissions.LEGENDY_ADMIN));
            assertEquals(rank.isTop(), rank.permissions().contains(Permissions.CLOSED_GAMES));
            if (rank != Rank.GRACZ) {
                assertTrue(rank.hasTag());
            }
        }
    }
}
