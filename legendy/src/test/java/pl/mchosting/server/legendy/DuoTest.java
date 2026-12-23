package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.DuoInvites.Answer;

/** The rules of playing in two: invitations, who may send them and what the button of a row says. */
final class DuoTest {
    private final UUID ala = new UUID(0, 1), olek = new UUID(0, 2);
    private final DuoInvites invites = new DuoInvites();

    @Test
    void anInvitationWaitsTwoMinutes() {
        assertEquals(Answer.SENT, invites.send(ala, olek, 0));
        assertEquals(Answer.WAITING, invites.send(ala, olek, 1));
        assertEquals(Answer.INVITED_YOU, invites.send(olek, ala, 1));
        assertEquals(120, invites.find(ala, olek, 0).orElseThrow().seconds(0));
        assertTrue(invites.find(ala, olek, DuoInvites.VALID).isEmpty());
        assertEquals(Answer.SENT, invites.send(ala, olek, DuoInvites.VALID));
    }

    @Test
    void whoSaidNoIsNotAskedAgainAtOnce() {
        invites.send(ala, olek, 0);
        assertTrue(invites.refuse(ala, olek, 1000));
        assertFalse(invites.refuse(ala, olek, 1000));
        assertEquals(Answer.TOO_SOON, invites.send(ala, olek, DuoInvites.REFUSED));
        assertEquals(1, invites.pause(ala, olek, DuoInvites.REFUSED));
        assertEquals(Answer.SENT, invites.send(ala, olek, DuoInvites.REFUSED + 1000));
    }

    @Test
    void nobodyWritesToTheWholeServer() {
        for (int i = 0; i < DuoInvites.MAX_SENT; i++) assertEquals(Answer.SENT, invites.send(ala, new UUID(1, i), 0));
        assertEquals(Answer.TOO_MANY, invites.send(ala, olek, 0));
        invites.withdraw(ala);
        assertEquals(Answer.SENT, invites.send(ala, olek, 0));
    }

    @Test
    void theSettingsSurviveSaving() {
        for (int off = 0; off < 8; off++) assertEquals(off, DuoPrivacy.of(off).off());
        assertEquals(DuoPrivacy.OPEN, DuoPrivacy.of(0));
        DuoPrivacy friendsOnly = DuoPrivacy.OPEN.toggleOthers();
        assertTrue(friendsOnly.allows(true));
        assertFalse(friendsOnly.allows(false));
    }

    @Test
    void theButtonSaysWhatCanBeDone() {
        assertEquals(DuoState.OFFLINE, DuoState.of(false, false, false, true, false, false));
        assertEquals(DuoState.INVITE, DuoState.of(true, false, false, true, false, false));
        assertEquals(DuoState.CLOSED, DuoState.of(true, false, false, false, false, false));
        assertEquals(DuoState.SENT, DuoState.of(true, false, false, true, false, true));
        assertEquals(DuoState.JOIN, DuoState.of(true, false, false, false, true, false));
    }
}
