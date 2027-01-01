package pl.mchosting.server.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.core.ResetRequest.Order;

class ResetConsentTest {

    private static final UUID OWNER = new UUID(1, 2);
    private static final Instant NOW = Instant.parse("2027-01-02T10:00:00Z");

    private final ResetConsent consent = new ResetConsent(new Random(1));

    @Test
    void theCodeWorksOnce() {
        String code = consent.ask(OWNER, Order.RESET, NOW);
        assertEquals(Optional.of(Order.RESET), consent.answer(OWNER, code, NOW.plusSeconds(119)));
        assertEquals(Optional.empty(), consent.answer(OWNER, code, NOW.plusSeconds(119)));
    }

    @Test
    void aWrongOrLateCodeDoesNothingAndUsesTheQuestionUp() {
        String code = consent.ask(OWNER, Order.RESET, NOW);
        assertEquals(Optional.empty(), consent.answer(OWNER, "1", NOW));
        assertEquals(Optional.empty(), consent.answer(OWNER, code, NOW));

        code = consent.ask(OWNER, Order.RESET, NOW);
        assertEquals(Optional.empty(), consent.answer(OWNER, code, NOW.plusSeconds(120)));
    }

    @Test
    void onlyTheOneWhoAskedCanAgree() {
        String code = consent.ask(OWNER, Order.UNDO, NOW);
        assertEquals(Optional.empty(), consent.answer(new UUID(3, 4), code, NOW));
        assertEquals(Optional.of(Order.UNDO), consent.answer(OWNER, code, NOW));
    }
}
