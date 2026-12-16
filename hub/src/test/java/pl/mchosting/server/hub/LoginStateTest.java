package pl.mchosting.server.hub;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class LoginStateTest {
    @Test
    void restoreOncePerStableLoginAndForgetOnQuit() {
        LoginState state = new LoginState();
        UUID id = UUID.randomUUID();
        for (int session = 0; session < 2; session++) {
            assertFalse(state.ready(id));
            assertFalse(state.sample(id, true));
            assertFalse(state.ready(id));
            assertFalse(state.sample(id, false));
            assertFalse(state.sample(id, true));
            assertTrue(state.sample(id, true));
            assertTrue(state.ready(id));
            assertFalse(state.sample(id, true));
            assertFalse(state.ready(UUID.randomUUID()));
            assertFalse(state.sample(id, false));
        }
    }
}
