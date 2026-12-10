package pl.mchosting.server.znajomi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FriendBookTest {

    private static final Instant NOW = Instant.ofEpochSecond(1_000_000);

    private static UUID id(int n) {
        return new UUID(0L, n);
    }

    @Test
    void inviteRulesAndMutualAutoAccept() {
        FriendBook book = new FriendBook();
        UUID a = id(1);
        UUID b = id(2);

        assertEquals(FriendBook.Invite.SELF, book.invite(a, a, NOW));
        assertEquals(FriendBook.Invite.SENT, book.invite(a, b, NOW));
        assertEquals(FriendBook.Invite.ALREADY_SENT, book.invite(a, b, NOW.plusSeconds(10)));
        assertEquals(List.of(a), book.requestsFor(b, NOW.plusSeconds(10)));

        // B inviting A back while A's request is pending immediately makes them friends.
        assertEquals(FriendBook.Invite.BECAME_FRIENDS, book.invite(b, a, NOW.plusSeconds(20)));
        assertTrue(book.areFriends(a, b));
        assertTrue(book.areFriends(b, a));
        assertEquals(Set.of(b), book.friendsOf(a));
        assertEquals(Set.of(a), book.friendsOf(b));
        assertEquals(Optional.of(NOW.plusSeconds(20)), book.friendsSince(a, b));
        assertTrue(book.requestsFor(b, NOW.plusSeconds(20)).isEmpty());

        assertEquals(FriendBook.Invite.ALREADY_FRIENDS, book.invite(a, b, NOW.plusSeconds(30)));
    }

    @Test
    void acceptWithoutRequestAndRequestExpiry() {
        FriendBook book = new FriendBook();
        UUID a = id(1);
        UUID b = id(2);

        assertEquals(FriendBook.Answer.NO_REQUEST, book.accept(b, a, NOW));

        assertEquals(FriendBook.Invite.SENT, book.invite(a, b, NOW));
        Instant justBeforeExpiry = NOW.plus(FriendBook.REQUEST_TIME);
        assertEquals(List.of(a), book.requestsFor(b, justBeforeExpiry));

        Instant afterExpiry = NOW.plus(FriendBook.REQUEST_TIME).plusSeconds(1);
        assertEquals(FriendBook.Answer.NO_REQUEST, book.accept(b, a, afterExpiry));
        assertTrue(book.requestsFor(b, afterExpiry).isEmpty());
        assertFalse(book.areFriends(a, b));
    }

    @Test
    void declineRemovesRequestWithoutBefriending() {
        FriendBook book = new FriendBook();
        UUID a = id(1);
        UUID b = id(2);

        assertEquals(FriendBook.Answer.NO_REQUEST, book.decline(b, a, NOW));

        assertEquals(FriendBook.Invite.SENT, book.invite(a, b, NOW));
        assertEquals(FriendBook.Answer.DECLINED, book.decline(b, a, NOW.plusSeconds(5)));
        assertTrue(book.requestsFor(b, NOW.plusSeconds(5)).isEmpty());
        assertFalse(book.areFriends(a, b));
        assertEquals(FriendBook.Answer.NO_REQUEST, book.accept(b, a, NOW.plusSeconds(6)));
    }

    @Test
    void friendLimitOnInviteAndAccept() {
        UUID fullPlayer = id(1000);
        UUID other = id(2000);

        FriendBook inviteSenderFull = new FriendBook();
        fillFriends(inviteSenderFull, fullPlayer, 1);
        assertEquals(FriendBook.Invite.YOUR_LIST_FULL, inviteSenderFull.invite(fullPlayer, other, NOW));

        FriendBook inviteTargetFull = new FriendBook();
        fillFriends(inviteTargetFull, fullPlayer, 1);
        assertEquals(FriendBook.Invite.THEIR_LIST_FULL, inviteTargetFull.invite(other, fullPlayer, NOW));

        // Request sent before receiver hit the limit, then receiver fills up before accepting.
        FriendBook acceptReceiverFull = new FriendBook();
        assertEquals(FriendBook.Invite.SENT, acceptReceiverFull.invite(other, fullPlayer, NOW));
        fillFriends(acceptReceiverFull, fullPlayer, 1);
        assertEquals(
                FriendBook.Answer.YOUR_LIST_FULL, acceptReceiverFull.accept(fullPlayer, other, NOW.plusSeconds(5)));
        assertFalse(acceptReceiverFull.areFriends(fullPlayer, other));

        // Request sent before sender hit the limit, then sender fills up before receiver accepts.
        FriendBook acceptSenderFull = new FriendBook();
        assertEquals(FriendBook.Invite.SENT, acceptSenderFull.invite(fullPlayer, other, NOW));
        fillFriends(acceptSenderFull, fullPlayer, 1);
        assertEquals(FriendBook.Answer.THEIR_LIST_FULL, acceptSenderFull.accept(other, fullPlayer, NOW.plusSeconds(5)));
        assertFalse(acceptSenderFull.areFriends(fullPlayer, other));
    }

    @Test
    void removeUnlinksBothDirectionsOnce() {
        FriendBook book = new FriendBook();
        UUID a = id(1);
        UUID b = id(2);

        book.link(a, b, NOW);
        assertTrue(book.areFriends(a, b));
        assertTrue(book.areFriends(b, a));

        assertTrue(book.remove(a, b));
        assertFalse(book.remove(a, b));
        assertFalse(book.areFriends(a, b));
        assertFalse(book.areFriends(b, a));
        assertEquals(0, book.count(a));
        assertEquals(0, book.count(b));
    }

    @Test
    void linkSelfIsRejected() {
        FriendBook book = new FriendBook();
        UUID a = id(1);
        assertThrows(IllegalArgumentException.class, () -> book.link(a, a, NOW));
    }

    @Test
    void idByNameIgnoresCaseAndPrefersMostRecentlySeen() {
        FriendBook book = new FriendBook();
        UUID older = id(1);
        UUID newer = id(2);

        assertEquals(Optional.empty(), book.idByName("Fiq"));

        book.seen(older, "Fiq", NOW);
        assertEquals(Optional.of(older), book.idByName("fIq"));

        book.seen(newer, "FIQ", NOW.plus(Duration.ofMinutes(1)));
        assertEquals(Optional.of(newer), book.idByName("fiq"));
    }

    @Test
    void changesTracksPersistentMutationsOnly() {
        FriendBook book = new FriendBook();
        UUID a = id(1);
        UUID b = id(2);
        UUID c = id(3);

        assertEquals(0, book.changes());

        assertEquals(FriendBook.Invite.SENT, book.invite(a, b, NOW));
        assertEquals(0, book.changes());

        assertEquals(FriendBook.Answer.DECLINED, book.decline(b, a, NOW));
        assertEquals(0, book.changes());

        book.seen(a, "Ala", NOW);
        assertEquals(1, book.changes());

        book.link(a, b, NOW);
        assertEquals(2, book.changes());

        assertFalse(book.remove(a, c));
        assertEquals(2, book.changes());

        assertTrue(book.remove(a, b));
        assertEquals(3, book.changes());
    }

    private static void fillFriends(FriendBook book, UUID owner, int firstFriendId) {
        for (int i = 0; i < FriendBook.MAX_FRIENDS; i++) {
            book.link(owner, id(firstFriendId + i), NOW);
        }
    }
}
