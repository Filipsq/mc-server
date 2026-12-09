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
    void damagedLineStopsLoading() {
        assertThrows(IllegalArgumentException.class, () -> RankCodec.decode(UUID.randomUUID() + " krol Fiq\n"));
    }
}
