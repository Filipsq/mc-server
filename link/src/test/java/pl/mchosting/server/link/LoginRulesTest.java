package pl.mchosting.server.link;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LoginRulesTest {

    @Test
    void anAccountHereIsOnlyEnteredWithoutAPasswordOnceLinked() {
        assertEquals(LoginRules.Action.ASK_ONCE, LoginRules.decide(true, false, true, false));
        assertEquals(LoginRules.Action.LOG_IN, LoginRules.decide(true, false, true, true));
    }

    @Test
    void aNewNameGetsAnAccount() {
        assertEquals(LoginRules.Action.REGISTER, LoginRules.decide(true, false, false, false));
    }

    @Test
    void nothingWithoutAuthMeOrWhenAlreadyLoggedIn() {
        assertEquals(LoginRules.Action.NOTHING, LoginRules.decide(false, false, true, true));
        assertEquals(LoginRules.Action.NOTHING, LoginRules.decide(true, true, true, false));
    }

    @Test
    void vouchesOnlyForLoggedInOrPremiumPlayers() {
        assertTrue(LoginRules.mayVouch(true, true, false));
        assertFalse(LoginRules.mayVouch(true, false, true));
        assertTrue(LoginRules.mayVouch(false, false, true));
        assertFalse(LoginRules.mayVouch(false, false, false));
    }
}
