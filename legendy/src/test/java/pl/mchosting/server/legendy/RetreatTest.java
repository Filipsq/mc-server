package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.Retreat.Answer;

final class RetreatTest {
    private static final UUID ANN = new UUID(0, 1), BOB = new UUID(0, 2);

    @Test
    void onePlayerIsAskedFirst() {
        Retreat retreat = new Retreat();
        assertEquals(Answer.ASKED, retreat.use(ANN, true, List.of(ANN), 0), "nobody has asked yet");
        assertEquals(Answer.ASKED, retreat.use(ANN, false, List.of(ANN), 4), "a held button never agrees");
        assertEquals(Answer.LEAVE, retreat.use(ANN, true, List.of(ANN), 11));
        retreat.clear();
        assertEquals(Answer.ASKED, retreat.use(ANN, true, List.of(ANN), 12));
        assertEquals(Answer.ASKED, retreat.use(ANN, true, List.of(ANN), 16), "sneaking with the button held");
        assertEquals(Answer.ASKED, retreat.use(ANN, true, List.of(ANN), 12 + Retreat.OPEN), "too late");
    }

    @Test
    void aDuetLeavesOnlyTogether() {
        Retreat retreat = new Retreat();
        List<UUID> party = List.of(ANN, BOB);
        retreat.use(ANN, false, party, 0);
        assertEquals(Answer.WAITING, retreat.use(ANN, true, party, 8));
        assertEquals(Answer.WAITING, retreat.use(ANN, true, party, 16), "twice the same player is not both");
        assertEquals(Answer.LEAVE, retreat.use(BOB, true, party, 100));
        retreat.clear();
        retreat.use(ANN, false, party, 200);
        retreat.use(ANN, true, party, 208);
        assertEquals(Answer.ASKED, retreat.use(BOB, true, party, 208 + Retreat.OPEN), "the old answer is forgotten");
        assertEquals(Answer.WAITING, retreat.use(BOB, true, party, 220 + Retreat.OPEN));
    }
}
