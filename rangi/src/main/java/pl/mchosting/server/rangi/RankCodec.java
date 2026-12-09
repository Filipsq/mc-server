package pl.mchosting.server.rangi;

import java.util.UUID;

/** {@code rangi.txt}: one line per player, {@code uuid rank name}. Lines starting with # are notes. */
final class RankCodec {

    private RankCodec() {}

    static String encode(RankBook book) {
        StringBuilder text = new StringBuilder("# uuid ranga nick\n");
        for (RankBook.Entry entry : book.all()) {
            text.append(entry.id())
                    .append(' ')
                    .append(entry.rank().id())
                    .append(' ')
                    .append(entry.name())
                    .append('\n');
        }
        return text.toString();
    }

    /** @throws IllegalArgumentException if a line is damaged */
    static RankBook decode(String text) {
        RankBook book = new RankBook();
        for (String raw : text.split("\n")) {
            String line = raw.strip();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] parts = line.split(" ");
            if (parts.length != 3) {
                throw new IllegalArgumentException("bad line: " + line);
            }
            Rank rank = Rank.byId(parts[1]).orElseThrow(() -> new IllegalArgumentException("unknown rank: " + line));
            book.set(UUID.fromString(parts[0]), parts[2], rank);
        }
        return book;
    }
}
