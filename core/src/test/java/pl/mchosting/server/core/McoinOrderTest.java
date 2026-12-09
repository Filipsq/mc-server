package pl.mchosting.server.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class McoinOrderTest {

    @Test
    void readsOrders() {
        String json = "{\"orders\":[{\"id\":\"a1\",\"nick\":\"Steve\",\"mcoins\":650},"
                + "{\"id\":\"a2\",\"nick\":\".BedrockGuy\",\"mcoins\":10}]}";
        assertEquals(
                List.of(new McoinOrder("a1", "Steve", 650), new McoinOrder("a2", ".BedrockGuy", 10)),
                McoinOrder.parse(json));
    }

    @Test
    void skipsBrokenEntries() {
        String json = "{\"orders\":[{\"id\":\"a1\",\"mcoins\":5},{\"id\":\"a2\",\"nick\":\"Alex\",\"mcoins\":-3},"
                + "{\"id\":\"a3\",\"nick\":\"Alex\",\"mcoins\":120},7]}";
        assertEquals(List.of(new McoinOrder("a3", "Alex", 120)), McoinOrder.parse(json));
    }

    @Test
    void brokenAnswerGivesNothing() {
        assertTrue(McoinOrder.parse("not json {").isEmpty());
        assertTrue(McoinOrder.parse("[]").isEmpty());
        assertTrue(McoinOrder.parse("{\"orders\":\"x\"}").isEmpty());
    }

    @Test
    void writesRequest() {
        assertEquals("{\"nicks\":[\"Steve\",\"Alex\"]}", McoinOrder.request(List.of("Steve", "Alex")));
    }
}
