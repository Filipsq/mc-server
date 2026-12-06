package pl.mchosting.server.rangi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class RankBookTest {

    @Test
    void missingPlayerIsPlain() {
        RankBook book = new RankBook();
        assertEquals(Rank.GRACZ, book.rank(UUID.randomUUID()));
    }

    @Test
    void plainRankRemovesTheEntry() {
        UUID id = UUID.randomUUID();
        RankBook book = new RankBook();
        book.set(id, "Ala", Rank.MODERATOR);
        book.set(id, "Ala", Rank.GRACZ);
        assertTrue(book.all().isEmpty());
        assertEquals(Rank.GRACZ, book.rank(id));
    }

    @Test
    void listIsSortedByRankThenName() {
        UUID high = UUID.randomUUID();
        UUID zed = UUID.randomUUID();
        UUID ala = UUID.randomUUID();
        RankBook book = new RankBook();
        book.set(zed, "Zed", Rank.MODERATOR);
        book.set(ala, "ala", Rank.MODERATOR);
        book.set(high, "Beata", Rank.ADMIN);
        assertEquals(ListNames(book), java.util.List.of("Beata", "ala", "Zed"));
    }

    @Test
    void changesCountRealEdits() {
        UUID id = UUID.randomUUID();
        RankBook book = new RankBook();
        book.set(id, "Ala", Rank.MODERATOR);
        long afterGrant = book.changes();
        book.set(id, "Ala", Rank.MODERATOR);
        assertEquals(afterGrant, book.changes());
        book.set(id, "Ala", Rank.POMOCNIK);
        assertEquals(afterGrant + 1, book.changes());
        book.rename(id, "Ala");
        assertEquals(afterGrant + 1, book.changes());
        book.rename(id, "Ola");
        assertEquals(afterGrant + 2, book.changes());
    }

    private static java.util.List<String> ListNames(RankBook book) {
        return book.all().stream().map(RankBook.Entry::name).toList();
    }
}
