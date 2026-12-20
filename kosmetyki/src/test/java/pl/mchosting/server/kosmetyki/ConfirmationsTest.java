package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class ConfirmationsTest {

    private static final UUID PLAYER = UUID.randomUUID();

    @Test
    void yesBuysOnceAfterTheWindowWasSeen() {
        Confirmations<String> confirmations = new Confirmations<>();
        confirmations.ask(PLAYER, "aureola", 1_000);
        assertTrue(confirmations.confirm(PLAYER, "aureola", 1_000 + Confirmations.MIN_MILLIS));
        assertFalse(confirmations.confirm(PLAYER, "aureola", 5_000));
    }

    @Test
    void aDoubleClickOnBuyDoesNotBuyButTheWindowKeepsAsking() {
        Confirmations<String> confirmations = new Confirmations<>();
        confirmations.ask(PLAYER, "aureola", 1_000);
        assertFalse(confirmations.confirm(PLAYER, "aureola", 1_100));
        assertTrue(confirmations.confirm(PLAYER, "aureola", 2_000));
    }

    @Test
    void onlyWhatIsAskedAboutAndOnlyUntilForgotten() {
        Confirmations<String> confirmations = new Confirmations<>();
        assertFalse(confirmations.confirm(PLAYER, "aureola", 5_000));
        confirmations.ask(PLAYER, "aureola", 1_000);
        assertFalse(confirmations.confirm(PLAYER, "korona", 5_000));
        assertFalse(confirmations.confirm(UUID.randomUUID(), "aureola", 5_000));
        confirmations.forget(PLAYER);
        assertFalse(confirmations.confirm(PLAYER, "aureola", 5_000));
    }
}
