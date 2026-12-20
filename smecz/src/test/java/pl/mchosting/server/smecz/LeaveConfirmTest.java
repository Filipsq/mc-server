package pl.mchosting.server.smecz;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class LeaveConfirmTest {

    private final UUID player = UUID.randomUUID();

    @Test
    void oneClickOnlyAsks() {
        assertFalse(new LeaveConfirm().click(player, 1000));
    }

    @Test
    void secondClickInTimeLeaves() {
        LeaveConfirm confirm = new LeaveConfirm();
        confirm.click(player, 1000);

        assertTrue(confirm.click(player, 1000 + LeaveConfirm.WINDOW_MILLIS));
    }

    @Test
    void lateSecondClickAsksAgain() {
        LeaveConfirm confirm = new LeaveConfirm();
        confirm.click(player, 1000);

        assertFalse(confirm.click(player, 1001 + LeaveConfirm.WINDOW_MILLIS));
        assertTrue(confirm.click(player, 1500 + LeaveConfirm.WINDOW_MILLIS));
    }

    @Test
    void anotherPlayersClickDoesNotCount() {
        LeaveConfirm confirm = new LeaveConfirm();
        confirm.click(UUID.randomUUID(), 1000);

        assertFalse(confirm.click(player, 1200));
    }
}
