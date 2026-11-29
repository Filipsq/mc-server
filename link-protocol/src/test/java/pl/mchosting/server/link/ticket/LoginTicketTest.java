package pl.mchosting.server.link.ticket;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class LoginTicketTest {

    private static final KeyPair KEYS = LinkKeys.generate();
    private static final Instant NOW = Instant.parse("2026-11-29T12:00:00Z");

    private static LoginTicket.Signed signed(LoginTicket ticket, KeyPair keys) {
        return LoginTicket.parse(ticket.sign(keys.getPrivate())).orElseThrow();
    }

    @Test
    void validForTheTargetAndThePlayer() {
        var t = signed(new LoginTicket("a1", "b2", "Bob", NOW), KEYS);
        assertEquals("a1", t.unverified().from());
        assertEquals(LoginTicket.Verdict.VALID, t.check(KEYS.getPublic(), "b2", "bob", NOW.plusSeconds(30)));
    }

    @Test
    void rejectsAnotherKeyTargetPlayerOrTime() {
        var t = signed(new LoginTicket("a1", "b2", "Bob", NOW), KEYS);
        assertEquals(
                LoginTicket.Verdict.BAD_SIGNATURE, t.check(LinkKeys.generate().getPublic(), "b2", "Bob", NOW));
        assertEquals(LoginTicket.Verdict.OTHER_SERVER, t.check(KEYS.getPublic(), "c3", "Bob", NOW));
        assertEquals(LoginTicket.Verdict.OTHER_PLAYER, t.check(KEYS.getPublic(), "b2", "Alice", NOW));
        assertEquals(LoginTicket.Verdict.EXPIRED, t.check(KEYS.getPublic(), "b2", "Bob", NOW.plusSeconds(121)));
        assertEquals(LoginTicket.Verdict.FROM_FUTURE, t.check(KEYS.getPublic(), "b2", "Bob", NOW.minusSeconds(600)));
    }

    @Test
    void anEditedCookieFailsTheSignature() {
        String cookie =
                new String(new LoginTicket("a1", "b2", "Bob", NOW).sign(KEYS.getPrivate()), StandardCharsets.US_ASCII);
        String forged = new String(
                new LoginTicket("a1", "b2", "Admin", NOW)
                        .sign(LinkKeys.generate().getPrivate()),
                StandardCharsets.US_ASCII);
        String mixed = forged.substring(0, forged.lastIndexOf('.')) + cookie.substring(cookie.lastIndexOf('.'));
        var t = LoginTicket.parse(mixed.getBytes(StandardCharsets.US_ASCII)).orElseThrow();
        assertEquals(LoginTicket.Verdict.BAD_SIGNATURE, t.check(KEYS.getPublic(), "b2", "Admin", NOW));
    }

    @Test
    void aReturnTicketIsNotALoginTicket() {
        byte[] ret = new ReturnTicket("a1", "Bob", NOW).sign(KEYS.getPrivate());
        assertTrue(LoginTicket.parse(ret).isEmpty());
        assertTrue(LoginTicket.parse(new byte[0]).isEmpty());
        assertTrue(LoginTicket.parse("mchs1.???.!!".getBytes(StandardCharsets.US_ASCII))
                .isEmpty());
    }
}
