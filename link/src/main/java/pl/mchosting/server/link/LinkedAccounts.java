package pl.mchosting.server.link;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Accounts here whose owners proved they also own the same name on a linked server (see {@link
 * LoginRules}). Kept as lines {@code <server id> <name>} in a file; the plugin reads and writes it off
 * the main thread.
 */
final class LinkedAccounts {

    private final Set<String> links = ConcurrentHashMap.newKeySet();

    private static String line(String serverId, String playerName) {
        return serverId + " " + playerName.toLowerCase(Locale.ROOT);
    }

    boolean contains(String serverId, String playerName) {
        return links.contains(line(serverId, playerName));
    }

    /** Adds the link; returns the line to append to the file, or nothing when it was there already. */
    Optional<String> add(String serverId, String playerName) {
        String l = line(serverId, playerName);
        return links.add(l) ? Optional.of(l) : Optional.empty();
    }

    /** Takes in the file's lines, skipping anything that isn't one of ours. */
    void load(Collection<String> lines) {
        for (String raw : lines) {
            String[] parts = raw.strip().split(" ");
            if (parts.length == 2 && !parts[0].isEmpty() && !parts[1].isEmpty()) {
                links.add(line(parts[0], parts[1]));
            }
        }
    }

    List<String> lines() {
        return links.stream().sorted().toList();
    }
}
