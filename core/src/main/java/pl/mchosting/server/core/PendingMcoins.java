package pl.mchosting.server.core;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Mcoins bought on the website for a player who was not online to get them, by lower-case nick. Kept
 * in a small text file ({@code nick=mcoins} per line), so a restart does not lose them; the player gets
 * them on the next join.
 */
final class PendingMcoins {

    private final Map<String, Long> byNick = new LinkedHashMap<>();

    void add(String nick, long mcoins) {
        if (mcoins > 0) {
            byNick.merge(key(nick), mcoins, Long::sum);
        }
    }

    /** Takes out everything waiting for the nick; 0 when nothing waits. */
    long take(String nick) {
        Long kept = byNick.remove(key(nick));
        return kept == null ? 0 : kept;
    }

    boolean isEmpty() {
        return byNick.isEmpty();
    }

    /** Adds everything from the other list to this one. */
    void addAll(PendingMcoins other) {
        other.byNick.forEach(this::add);
    }

    String write() {
        StringBuilder text = new StringBuilder();
        byNick.forEach(
                (nick, mcoins) -> text.append(nick).append('=').append(mcoins).append('\n'));
        return text.toString();
    }

    /** Reads what {@link #write} wrote; broken lines are skipped. */
    static PendingMcoins read(String text) {
        PendingMcoins pending = new PendingMcoins();
        for (String line : text.split("\n")) {
            int eq = line.lastIndexOf('=');
            if (eq <= 0) {
                continue;
            }
            try {
                pending.add(
                        line.substring(0, eq).trim(),
                        Long.parseLong(line.substring(eq + 1).trim()));
            } catch (NumberFormatException e) {
                // skip the broken line, keep the rest
            }
        }
        return pending;
    }

    private static String key(String nick) {
        return nick.toLowerCase(Locale.ROOT);
    }
}
