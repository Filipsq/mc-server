package pl.mchosting.server.znajomi;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * The friend list as plain text, one line per player and per friendship, easy to read by hand:
 *
 * <pre>
 * gracz 1b2c...-uuid 1764770000 Fiq
 * znajomi 1b2c...-uuid 9f8e...-uuid 1764770100
 * </pre>
 *
 * Times are seconds since 1970 (UTC). Lines starting with {@code #} and empty lines are skipped.
 */
final class FriendCodec {

    private static final String PERSON = "gracz";
    private static final String FRIENDS = "znajomi";

    private FriendCodec() {}

    static String encode(FriendBook book) {
        StringBuilder text = new StringBuilder("# MchostingZnajomi: gracze i znajomości\n");
        book.people().entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> text.append(PERSON)
                        .append(' ')
                        .append(entry.getKey())
                        .append(' ')
                        .append(entry.getValue().lastSeen().getEpochSecond())
                        .append(' ')
                        .append(entry.getValue().name())
                        .append('\n'));
        book.friendships().stream()
                .sorted((a, b) -> a.first().equals(b.first())
                        ? a.second().compareTo(b.second())
                        : a.first().compareTo(b.first()))
                .forEach(friendship -> text.append(FRIENDS)
                        .append(' ')
                        .append(friendship.first())
                        .append(' ')
                        .append(friendship.second())
                        .append(' ')
                        .append(friendship.since().getEpochSecond())
                        .append('\n'));
        return text.toString();
    }

    /**
     * Reads a saved list.
     *
     * @throws IllegalArgumentException with the line number if a line is damaged
     */
    static FriendBook decode(String text) {
        FriendBook book = new FriendBook();
        String[] lines = text.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].strip();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            try {
                read(book, line.split(" "));
            } catch (IllegalArgumentException | java.time.DateTimeException e) {
                throw new IllegalArgumentException("damaged line " + (i + 1) + ": " + line, e);
            }
        }
        return book;
    }

    private static void read(FriendBook book, String[] parts) {
        if (parts.length != 4) {
            throw new IllegalArgumentException("expected 4 parts, got " + parts.length);
        }
        switch (parts[0]) {
            case PERSON ->
                book.seen(UUID.fromString(parts[1]), parts[3], Instant.ofEpochSecond(Long.parseLong(parts[2])));
            case FRIENDS ->
                book.link(
                        UUID.fromString(parts[1]),
                        UUID.fromString(parts[2]),
                        Instant.ofEpochSecond(Long.parseLong(parts[3])));
            default -> throw new IllegalArgumentException("unknown kind " + parts[0]);
        }
    }
}
