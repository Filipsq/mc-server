package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.lowisko.Rights.Answer;
import pl.mchosting.server.lowisko.Rights.Doing;

final class RightsTest {

    private static final int MINUTE = 60 * 20;

    @Test
    void atFirstOnlyAStrangerAsks() {
        Rights rights = new Rights();
        assertEquals(Answer.TAK, rights.of(Doing.WEJSC, Set.of(Kin.ZALOGA)));
        assertEquals(Answer.TAK, rights.of(Doing.WEJSC, Set.of(Kin.ZNAJOMY)));
        assertEquals(Answer.PYTA, rights.of(Doing.WEJSC, Set.of(Kin.OBCY)));
        for (Kin kin : Kin.values()) {
            assertTrue(rights.may(Doing.LOWIC, Set.of(kin)));
            assertFalse(rights.may(Doing.STEROWAC, Set.of(kin)));
        }
    }

    @Test
    void whoeverIsBothGetsTheBetterAnswer() {
        Rights rights = new Rights();
        rights.turn(Doing.WEJSC, Kin.ZALOGA);
        rights.turn(Doing.WEJSC, Kin.ZALOGA);
        assertEquals(Answer.NIE, rights.of(Doing.WEJSC, Kin.ZALOGA));
        assertEquals(Answer.TAK, rights.of(Doing.WEJSC, Set.of(Kin.ZALOGA, Kin.ZNAJOMY)));
        rights.turn(Doing.WEJSC, Kin.ZNAJOMY);
        assertEquals(Answer.PYTA, rights.of(Doing.WEJSC, Set.of(Kin.ZALOGA, Kin.ZNAJOMY)));
    }

    @Test
    void theAnswersGoRound() {
        Rights rights = new Rights();
        for (Doing doing : Doing.values()) {
            for (Kin kin : Kin.values()) {
                Answer first = rights.of(doing, kin);
                int turns = 0;
                do {
                    if (!rights.turn(doing, kin)) {
                        assertEquals(Doing.STEROWAC, doing);
                        assertEquals(Kin.OBCY, kin);
                        assertEquals(Answer.NIE, rights.of(doing, kin));
                        break;
                    }
                    assertTrue(doing == Doing.WEJSC || rights.of(doing, kin) != Answer.PYTA);
                    turns++;
                } while (rights.of(doing, kin) != first);
                assertTrue(turns == 0 || turns == (doing == Doing.WEJSC ? 3 : 2));
            }
        }
    }

    @Test
    void theTableIsSavedAndADamagedOneStartsAnew() {
        Rights rights = new Rights();
        rights.turn(Doing.STEROWAC, Kin.ZALOGA);
        rights.turn(Doing.LOWIC, Kin.OBCY);
        Journal.Parts in = new Journal.Parts(rights.write());
        assertEquals(rights.write(), Rights.read(in).write());
        assertEquals(0, in.repaired);
        in = new Journal.Parts(JsonParser.parseString(
                        "{\"wejsc\":{\"zaloga\":7,\"obcy\":\"nie\"},\"sterowac\":{\"obcy\":\"tak\",\"zaloga\":\"pyta\"}}")
                .getAsJsonObject());
        Rights read = Rights.read(in);
        assertEquals(1, in.repaired);
        assertEquals(Answer.TAK, read.of(Doing.WEJSC, Kin.ZALOGA));
        assertEquals(Answer.NIE, read.of(Doing.WEJSC, Kin.OBCY));
        assertEquals(Answer.NIE, read.of(Doing.STEROWAC, Kin.OBCY), "a stranger never steers, whatever the file says");
        assertEquals(Answer.NIE, read.of(Doing.STEROWAC, Kin.ZALOGA));
    }

    @Test
    void whoeverAsksIsAnsweredOnce() {
        Guests guests = new Guests();
        UUID one = UUID.randomUUID();
        UUID two = UUID.randomUUID();
        assertEquals(Guests.Reply.ASKED, guests.ask(one, 100));
        assertEquals(Guests.Reply.WAITS, guests.ask(one, 100 + 7 * 20));
        assertEquals(Guests.Reply.ASKED, guests.ask(two, 200));
        assertEquals(List.of(one, two), guests.asking(300));
        assertEquals(List.of(two), guests.asking(100 + MINUTE));
        assertFalse(guests.asks(one, 100 + MINUTE));
        assertEquals(Guests.Reply.ASKED, guests.ask(one, 100 + 8 * 20));
        guests.refuse(one, 400);
        assertFalse(guests.asks(one, 401));
        assertEquals(Guests.Reply.REFUSED, guests.ask(one, 400 + 2 * MINUTE - 1));
        assertEquals(Guests.Reply.ASKED, guests.ask(one, 400 + 2 * MINUTE));
        guests.welcome(one);
        assertTrue(guests.welcomed(one));
        assertFalse(guests.asks(one, 401));
    }

    @Test
    void whoeverWasPutAshoreStaysThereForAWhile() {
        Guests guests = new Guests();
        UUID one = UUID.randomUUID();
        guests.welcome(one);
        guests.banish(one, 1000);
        assertFalse(guests.welcomed(one));
        assertTrue(guests.banished(one, 1000 + 10 * MINUTE - 1));
        assertEquals(List.of(one), guests.ashore(1000 + 10 * MINUTE - 1), "the owner can still call them back");
        assertTrue(guests.ashore(1000 + 10 * MINUTE).isEmpty());
        assertEquals(10, guests.minutes(one, 1000));
        assertEquals(1, guests.minutes(one, 1000 + 10 * MINUTE - 1));
        assertEquals(0, guests.minutes(one, 1000 + 10 * MINUTE));
        assertEquals(Guests.Reply.ASHORE, guests.ask(one, 1500));
        assertFalse(guests.banished(one, 1000 + 10 * MINUTE));
        guests.welcome(one);
        assertFalse(guests.banished(one, 1500), "the owner may change their mind");
    }
}
