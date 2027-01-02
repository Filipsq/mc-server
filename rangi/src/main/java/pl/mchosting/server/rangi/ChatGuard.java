package pl.mchosting.server.rangi;

import java.text.Normalizer;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Decides which messages reach the chat. It exists because of bots that join, make an account and a
 * few seconds later all write the same thing (2.01.2027). An ordinary player should never notice it.
 * No Bukkit here. Times are milliseconds from any clock that only goes forward. Used from the chat's
 * threads and the main one, so everything is synchronized.
 */
final class ChatGuard {

    /** A new player's first minute in the game is without the chat: bots wrote after 3-8 seconds. */
    static final long NEWCOMER_MS = 60_000;

    /** So many messages in {@link #BURST_MS}; the next one has to wait. */
    static final int BURST = 4;

    static final long BURST_MS = 8_000;

    /** The same message from one player: twice is fine ("gg", "gg"), more is spam. */
    static final int REPEATS = 2;

    static final long REPEAT_MS = 30_000;

    /** So many players may write the same sentence within {@link #CROWD_MS}. */
    static final int CROWD = 2;

    static final long CROWD_MS = 15_000;

    /** Shorter ones many people do write at once: "siema", "gg", "dzień dobry". */
    static final int CROWD_LETTERS = 12;

    /** With so many players writing the same it is an attack and the staff hear about it. */
    static final int ATTACK = 4;

    static final long ALARM_MS = 60_000;

    /** How long the ones who wrote the same are remembered for {@code /czat boty}. */
    static final long SUSPECT_MS = 10 * 60_000;

    /** Accounts that have played longer are never taken for bots. */
    static final long FRESH_MS = 10 * 60_000;

    /** So many fresh accounts named alike ("bot12", "bot57"...) within {@link #SERIES_MS} are bots. */
    static final int SERIES = 4;

    static final long SERIES_MS = 5 * 60_000;

    /** The same beginning of a nick has to be at least this long to mean anything. */
    private static final int SERIES_LETTERS = 4;

    /** An address of a page or a server, also written with spaces around the dot. Ours is fine. */
    private static final Pattern LINK = Pattern.compile(
            "https?://|www\\.|[\\p{L}\\p{N}-]{2,} ?[.,] ?(?:gg|pl|com|net|org|eu|xyz|me|io|tk|ru|fun|shop|online|club|pro|link)(?![\\p{L}\\p{N}])",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern OURS =
            Pattern.compile("(?:https?://)?(?:www\\.)?mchosting\\.pl(?![\\p{L}\\p{N}.-])", Pattern.CASE_INSENSITIVE);

    enum Answer {
        OK,
        CLOSED,
        NEWCOMER,
        SERIES,
        LINK,
        TOO_FAST,
        REPEATED,
        CROWD
    }

    /**
     * @param waitMs how long until the player can write, for {@link Answer#NEWCOMER}, {@link Answer#SERIES} and {@link Answer#LINK}
     * @param attackers above zero when the staff should be told now: how many wrote the same
     */
    record Verdict(Answer answer, long waitMs, int attackers) {}

    private record Said(long at, String text) {}

    private static final class Sentence {
        private long lastAt;
        private final Map<UUID, Long> authors = new LinkedHashMap<>();
    }

    private final Map<UUID, Deque<Said>> said = new HashMap<>();
    private final Map<String, Sentence> sentences = new HashMap<>();
    private final Map<UUID, Long> suspects = new HashMap<>();
    /** Fresh accounts that joined lately, by the beginning of their nicks: when each one did. */
    private final Map<String, Map<UUID, Long>> joined = new HashMap<>();
    /** Members of a series of nicks. */
    private final Set<UUID> series = new HashSet<>();

    private boolean closed;
    private long lastAlarm = Long.MIN_VALUE;

    synchronized boolean closed() {
        return closed;
    }

    synchronized void setClosed(boolean closed) {
        this.closed = closed;
    }

    /** A player has come in. Bots often have one name and a number after it. */
    synchronized void joined(UUID id, String name, long playedMs, long now) {
        joined.values().forEach(members -> members.values().removeIf(at -> now - at >= SERIES_MS));
        joined.values().removeIf(Map::isEmpty);
        String start = name.toLowerCase(Locale.ROOT).replaceAll("[0-9_]+$", "");
        if (playedMs >= FRESH_MS || start.length() < SERIES_LETTERS || start.length() == name.length()) {
            return;
        }
        Map<UUID, Long> members = joined.computeIfAbsent(start, key -> new HashMap<>());
        members.put(id, now);
        if (members.size() >= SERIES) {
            members.keySet().forEach(member -> {
                series.add(member);
                suspects.put(member, now);
            });
        }
    }

    /**
     * A message from a player who is not staff. Stopped ones count too, so bots whose first message
     * was too early are still seen writing the same.
     *
     * @param playedMs how long the player has been on the server in all
     */
    synchronized Verdict message(UUID id, long playedMs, String text, long now) {
        String plain = plain(text);
        int together = together(id, playedMs, plain, now);
        int attackers = 0;
        if (together >= ATTACK && (lastAlarm == Long.MIN_VALUE || now - lastAlarm >= ALARM_MS)) {
            lastAlarm = now;
            attackers = together;
        }
        Answer answer = answer(id, playedMs, text, plain, together, now);
        long until = answer == Answer.NEWCOMER ? NEWCOMER_MS : FRESH_MS;
        return new Verdict(answer, Math.max(0, until - playedMs), attackers);
    }

    private Answer answer(UUID id, long playedMs, String text, String plain, int together, long now) {
        if (closed) {
            return Answer.CLOSED;
        }
        if (playedMs < NEWCOMER_MS) {
            return Answer.NEWCOMER;
        }
        if (playedMs < FRESH_MS && series.contains(id)) {
            return Answer.SERIES;
        }
        if (playedMs < FRESH_MS && hasLink(text)) {
            return Answer.LINK;
        }
        if (together > CROWD) {
            return Answer.CROWD;
        }
        Deque<Said> mine = said.computeIfAbsent(id, key -> new ArrayDeque<>());
        mine.removeIf(old -> now - old.at() >= REPEAT_MS);
        if (mine.stream().filter(old -> now - old.at() < BURST_MS).count() >= BURST) {
            return Answer.TOO_FAST;
        }
        if (mine.stream().filter(old -> old.text().equals(plain)).count() >= REPEATS) {
            return Answer.REPEATED;
        }
        mine.addLast(new Said(now, plain));
        return Answer.OK;
    }

    /** How many players, this one too, have just written this sentence. */
    private int together(UUID id, long playedMs, String plain, long now) {
        sentences.values().removeIf(old -> now - old.lastAt >= CROWD_MS);
        if (plain.length() < CROWD_LETTERS) {
            return 1;
        }
        Sentence sentence = sentences.computeIfAbsent(plain, key -> new Sentence());
        sentence.lastAt = now;
        sentence.authors.put(id, playedMs);
        if (sentence.authors.size() > CROWD) {
            sentence.authors.forEach((writer, played) -> {
                if (played < FRESH_MS) {
                    suspects.put(writer, now);
                }
            });
        }
        return sentence.authors.size();
    }

    static boolean hasLink(String text) {
        return LINK.matcher(OURS.matcher(text).replaceAll(" ")).find();
    }

    /** Fresh accounts that are named alike or have lately written the same as others, and forgets them. */
    synchronized Set<UUID> takeSuspects(long now) {
        Set<UUID> result = new LinkedHashSet<>();
        suspects.forEach((id, at) -> {
            if (now - at < SUSPECT_MS) {
                result.add(id);
            }
        });
        suspects.clear();
        return result;
    }

    /** Forgets what nobody will ask about any more. The suspects stay: a bot may come right back. */
    synchronized void forgetOld(long now) {
        said.values().removeIf(mine -> now - mine.getLast().at() >= REPEAT_MS);
        sentences.values().removeIf(old -> now - old.lastAt >= CROWD_MS);
        suspects.values().removeIf(at -> now - at >= SUSPECT_MS);
        series.retainAll(suspects.keySet());
    }

    /**
     * Only the letters and digits, small and each once in a row, so "Siema!!!" and "siemaaa" are one
     * message. Digits at the end don't count: bots add random ones. Something without any letter
     * ("?", "123") stays as written.
     */
    static String plain(String text) {
        String small = Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .replace('ł', 'l');
        String letters = small.replaceAll("[^\\p{L}\\p{N}]+", "")
                .replaceAll("\\p{N}+$", "")
                .replaceAll("(.)\\1+", "$1");
        return letters.isEmpty() ? text.strip() : letters;
    }
}
