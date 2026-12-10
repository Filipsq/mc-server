package pl.mchosting.server.rangi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class RankCodecTest {

    @Test
    void savedRanksComeBack() {
        UUID owner = UUID.randomUUID();
        UUID helper = UUID.randomUUID();
        RankBook book = new RankBook();
        book.set(owner, "Fiq", Rank.WLASCICIEL);
        book.set(helper, "Ala_2", Rank.POMOCNIK);

        RankBook read = RankCodec.decode(RankCodec.encode(book));

        assertEquals(Rank.WLASCICIEL, read.rank(owner));
        assertEquals(Rank.POMOCNIK, read.rank(helper));
        assertEquals(Rank.GRACZ, read.rank(UUID.randomUUID()));
        assertEquals(book.all(), read.all());
    }

    @Test
    void skipsBlankLinesAndComments() {
        UUID id = UUID.randomUUID();
        RankBook read = RankCodec.decode("\n# notatka\n\n" + id + " moderator Ala\n");
        assertEquals(Rank.MODERATOR, read.rank(id));
    }

    @Test
    void badUuidStopsLoading() {
        assertThrows(IllegalArgumentException.class, () -> RankCodec.decode("nie-uuid moderator Ala\n"));
    }

    @Test
    void damagedLineStopsLoading() {
        assertThrows(IllegalArgumentException.class, () -> RankCodec.decode(UUID.randomUUID() + " krol Fiq\n"));
    }
}
