package pl.mchosting.server.link;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.link.ticket.LinkKeys;

class NetworkConfigTest {

    private static final String KEY = LinkKeys.encode(LinkKeys.generate().getPublic());

    private static Map<String, Object> entry(String id, String name, String host, int port, String key) {
        return Map.of("id", id, "name", name, "host", host, "port", port, "public-key", key);
    }

    @Test
    void readsServersAndTheLobby() {
        List<String> problems = new ArrayList<>();
        var net = NetworkConfig.from(
                List.of(entry("a1", "IronBox", "ironbox.mchosting.pl", 25565, KEY)), "a1", problems::add);
        assertEquals(1, net.servers().size());
        assertEquals("ironbox", net.byName("IRONBOX").orElseThrow().name());
        assertEquals("a1", net.lobby().orElseThrow().id());
        assertTrue(problems.isEmpty());
    }

    @Test
    void skipsBadEntriesAndAnUnknownLobby() {
        List<String> problems = new ArrayList<>();
        var net = NetworkConfig.from(
                List.of(
                        entry("a1", "ok", "ok.mchosting.pl", 25565, KEY),
                        entry("b2", "ok", "dup.mchosting.pl", 25565, KEY),
                        entry("c3", "bad host", "evil.pl:1/x", 25565, KEY),
                        entry("d4", "nokey", "x.mchosting.pl", 25565, "zzz"),
                        entry("e5", "port", "x.mchosting.pl", 70000, KEY)),
                "nope",
                problems::add);
        assertEquals(
                List.of("a1"),
                net.servers().stream().map(NetworkConfig.Sibling::id).toList());
        assertTrue(net.lobby().isEmpty());
        assertEquals(4, problems.size());
    }
}
