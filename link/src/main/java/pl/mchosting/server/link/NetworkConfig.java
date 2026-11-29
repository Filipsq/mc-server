package pl.mchosting.server.link;

import java.security.PublicKey;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import pl.mchosting.server.link.ticket.LinkKeys;

/**
 * The owner's other servers this one is linked with ("Połącz z moimi serwerami" in the panel): where
 * {@code /serwer <name>} and {@code /lobby} send players, and whose login tickets this server trusts.
 * The panel writes the list on every start; this server is never in it.
 *
 * @param lobby the server {@code /lobby} sends to; empty when the owner picked none, or picked this one
 */
record NetworkConfig(List<Sibling> servers, Optional<Sibling> lobby) {

    /** One linked server. {@code name} is what players type: its address without ".mchosting.pl". */
    record Sibling(String id, String name, String host, int port, PublicKey key) {}

    static final NetworkConfig NONE = new NetworkConfig(List.of(), Optional.empty());

    private static final Pattern ID = Pattern.compile("[A-Za-z0-9_-]{1,64}");
    private static final Pattern NAME = Pattern.compile("[a-z0-9_-]{1,32}");
    private static final Pattern HOST =
            Pattern.compile("(?i)[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?(?:\\.[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?)*");

    /** Builds the list from the raw config entries, leaving out (and reporting) any that don't check out. */
    static NetworkConfig from(List<? extends Map<?, ?>> raw, String lobbyId, Consumer<String> problems) {
        List<Sibling> servers = new ArrayList<>();
        for (Map<?, ?> entry : raw) {
            Optional<Sibling> s = sibling(entry);
            if (s.isEmpty()) {
                problems.accept("network.servers: skipping an invalid entry " + entry.get("name"));
            } else if (servers.stream().anyMatch(o -> o.name().equals(s.get().name()))) {
                problems.accept("network.servers: " + s.get().name() + " is listed twice");
            } else {
                servers.add(s.get());
            }
        }
        Optional<Sibling> lobby = servers.stream()
                .filter(s -> lobbyId != null && s.id().equals(lobbyId.strip()))
                .findFirst();
        return new NetworkConfig(List.copyOf(servers), lobby);
    }

    private static Optional<Sibling> sibling(Map<?, ?> entry) {
        String id = text(entry.get("id"));
        String name = text(entry.get("name")).toLowerCase(Locale.ROOT);
        String host = text(entry.get("host"));
        int port = entry.get("port") instanceof Number n ? n.intValue() : -1;
        if (!ID.matcher(id).matches()
                || !NAME.matcher(name).matches()
                || host.length() > 253
                || !HOST.matcher(host).matches()
                || port < 1
                || port > 65535) {
            return Optional.empty();
        }
        return LinkKeys.publicKey(text(entry.get("public-key"))).map(key -> new Sibling(id, name, host, port, key));
    }

    private static String text(Object value) {
        return value == null ? "" : value.toString().strip();
    }

    Optional<Sibling> byName(String name) {
        String n = name.toLowerCase(Locale.ROOT);
        return servers.stream().filter(s -> s.name().equals(n)).findFirst();
    }

    Optional<Sibling> byId(String id) {
        return servers.stream().filter(s -> s.id().equals(id)).findFirst();
    }
}
