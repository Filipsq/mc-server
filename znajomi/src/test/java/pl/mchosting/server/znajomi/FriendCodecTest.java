package pl.mchosting.server.znajomi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FriendCodecTest {

    private static final Instant T1 = Instant.ofEpochSecond(1_000_000);
    private static final Instant T2 = Instant.ofEpochSecond(1_000_500);
    private static final Instant T3 = Instant.ofEpochSecond(1_001_000);

    @Test
    void encodeDecodeRoundTripPreservesPlayersAndFriendships() {
        FriendBook book = new FriendBook();
        UUID a = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID b = UUID.fromString("00000000-0000-0000-0000-000000000002");
        UUID c = UUID.fromString("00000000-0000-0000-0000-000000000003");

        book.seen(b, "Bartek", T2);
        book.seen(a, "Ala", T1);
        book.seen(c, "Celina", T3);
        book.link(c, a, T3);
        book.link(a, b, T2);

        String encoded = FriendCodec.encode(book);
        FriendBook decoded = FriendCodec.decode(encoded);

        assertEquals(encoded, FriendCodec.encode(decoded));
        assertEquals(Optional.of(new FriendBook.Person("Ala", T1)), decoded.person(a));
        assertEquals(Optional.of(new FriendBook.Person("Bartek", T2)), decoded.person(b));
        assertTrue(decoded.areFriends(a, b));
        assertTrue(decoded.areFriends(a, c));
        assertEquals(Optional.of(T2), decoded.friendsSince(a, b));
    }

    @Test
    void emptyTextAndCommentsDecodeToEmptyBook() {
        FriendBook fromEmpty = FriendCodec.decode("");
        assertTrue(fromEmpty.people().isEmpty());
        assertTrue(fromEmpty.friendships().isEmpty());

        FriendBook fromComments = FriendCodec.decode("# naglowek\n\n   # kolejny komentarz\n   \n");
        assertTrue(fromComments.people().isEmpty());
        assertTrue(fromComments.friendships().isEmpty());
    }

    @Test
    void damagedLinesThrowIllegalArgumentExceptionWithLineNumber() {
        String badUuid = "# komentarz\ngracz nie-uuid 1000000 Ala\n";
        IllegalArgumentException badUuidEx =
                assertThrows(IllegalArgumentException.class, () -> FriendCodec.decode(badUuid));
        assertTrue(badUuidEx.getMessage().contains("2"), badUuidEx.getMessage());

        String badParts = "# komentarz\n# drugi\ngracz 00000000-0000-0000-0000-000000000001 1000000\n";
        IllegalArgumentException badPartsEx =
                assertThrows(IllegalArgumentException.class, () -> FriendCodec.decode(badParts));
        assertTrue(badPartsEx.getMessage().contains("3"), badPartsEx.getMessage());

        String unknownKind = "wrog 00000000-0000-0000-0000-000000000001 1000000 Ala\n";
        IllegalArgumentException unknownKindEx =
                assertThrows(IllegalArgumentException.class, () -> FriendCodec.decode(unknownKind));
        assertTrue(unknownKindEx.getMessage().contains("1"), unknownKindEx.getMessage());

        String badFriendsUuid = "znajomi 00000000-0000-0000-0000-000000000001 zly-uuid 1000000\n";
        IllegalArgumentException badFriendsEx =
                assertThrows(IllegalArgumentException.class, () -> FriendCodec.decode(badFriendsUuid));
        assertTrue(badFriendsEx.getMessage().contains("1"), badFriendsEx.getMessage());
    }
}
