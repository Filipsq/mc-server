package pl.mchosting.server.rangi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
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
            assertEquals(rank.isTop(), rank.permissions().contains(Permissions.UWAGI_ADMIN));
            assertEquals(rank == Rank.WLASCICIEL, rank.permissions().contains(Permissions.FULL_RESET));
            assertEquals(
                    rank.isTop() || rank == Rank.MODERATOR, rank.permissions().contains(Permissions.CHAT_STAFF));
            if (rank != Rank.GRACZ) {
                assertTrue(rank.hasTag());
            }
        }
    }

    @Test
    void everyTagHasABadgeInThePack() throws Exception {
        String font = Files.readString(Path.of("../resourcepack/pack/assets/mchosting/font/tab.json"));
        for (Rank rank : Rank.values()) {
            String glyph = PlainTextComponentSerializer.plainText()
                    .serialize(MiniMessage.miniMessage().deserialize(rank.badge()));
            assertEquals(rank.hasTag() ? 1 : 0, glyph.length(), rank.id());
            assertTrue(font.contains(glyph), rank.id());
        }
    }
}
