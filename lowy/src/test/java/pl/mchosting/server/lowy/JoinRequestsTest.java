package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class JoinRequestsTest {
    private final UUID ola = new UUID(0, 1);
    private final UUID jan = new UUID(0, 2);
    private final UUID ela = new UUID(0, 3);
    private final JoinRequests requests = new JoinRequests();

    @Test
    void nobodyIsAskedByTwoAtOnce() {
        assertTrue(requests.ask(ola, jan, 0));
        assertFalse(requests.ask(ela, jan, 0));
        assertFalse(requests.ask(jan, ola, 0));
        assertFalse(requests.ask(ola, ela, 0));
        requests.close(requests.open().getFirst());
        assertTrue(requests.ask(ela, jan, 0));
    }

    @Test
    void aFriendWhoSaidNoHasPeaceForAWhile() {
        requests.ask(ola, jan, 0);
        JoinRequests.Request request = requests.open().getFirst();
        requests.refuse(request, 10);
        assertFalse(requests.isOpen(request));
        assertFalse(requests.ask(ola, jan, 9 + JoinRequests.REFUSED_SECONDS));
        assertTrue(requests.ask(ela, jan, 11));
        requests.close(requests.open().getFirst());
        assertTrue(requests.ask(ola, jan, 10 + JoinRequests.REFUSED_SECONDS));
    }

    @Test
    void theTimeToAnswerStartsWithTheQuestion() {
        requests.ask(ola, jan, 0);
        JoinRequests.Request request = requests.open().getFirst();
        assertFalse(request.expired(JoinRequests.ANSWER_SECONDS));
        request.become(JoinRequests.State.ASKED, 30);
        assertFalse(request.expired(29 + JoinRequests.ANSWER_SECONDS));
        assertTrue(request.expired(30 + JoinRequests.ANSWER_SECONDS));
        assertEquals(JoinRequests.State.ASKED, request.state());
    }
}
