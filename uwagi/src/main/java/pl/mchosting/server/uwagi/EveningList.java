package pl.mchosting.server.uwagi;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * What players said during one day, as lines for the server's log, which is where it is read from.
 * A day ends at {@link #CLOSES}, so the list of a date has everything since the list before it.
 *
 * <p>Every line starts with "LISTA date time number/how many", so a reader finds all of them and
 * sees whether any is missing.
 */
final class EveningList {

    static final ZoneId ZONE = ZoneId.of("Europe/Warsaw");
    /** Shortly before the list is read, so it has as much of the evening as it can. */
    static final LocalTime CLOSES = LocalTime.of(20, 30);
    /** Chat messages on one list. Ideas are always all there. */
    static final int MAX_CHAT = 800;
    /** The panel cuts longer lines (2000 bytes); some of that is the log's own time and name. */
    static final int MAX_LINE_BYTES = 1700;

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DAY_TIME = DateTimeFormatter.ofPattern("dd.MM HH:mm");
    private static final String BETWEEN = " " + Cleaner.SEPARATOR + " ";

    private final LocalDate date;
    private final List<Note> ideas;
    private final List<Note> chat;

    /** @param notes notes of any days, in any order; the list takes only its own */
    EveningList(LocalDate date, List<Note> notes) {
        this.date = date;
        Instant from = opens(date);
        Instant to = opens(date.plusDays(1));
        List<Note> own = notes.stream()
                .filter(note -> !note.at().isBefore(from) && note.at().isBefore(to))
                .sorted(Comparator.comparing(Note::at))
                .toList();
        this.ideas = own.stream().filter(note -> note.kind() == Kind.IDEA).toList();
        this.chat = own.stream().filter(note -> note.kind() == Kind.CHAT).toList();
    }

    /** The date of the list that is being filled at that moment. */
    static LocalDate dateOf(Instant moment) {
        ZonedDateTime local = moment.atZone(ZONE);
        return local.toLocalTime().isBefore(CLOSES)
                ? local.toLocalDate()
                : local.toLocalDate().plusDays(1);
    }

    /** The first moment that belongs to the list of that date. */
    static Instant opens(LocalDate date) {
        return date.minusDays(1).atTime(CLOSES).atZone(ZONE).toInstant();
    }

    int ideas() {
        return ideas.size();
    }

    int chat() {
        return chat.size();
    }

    /** When it begins, e.g. "28.12 20:30". */
    String since() {
        return DAY_TIME.format(opens(date).atZone(ZONE));
    }

    /** The lines to log; the first one has the numbers, also when nobody said anything. */
    List<String> lines(Instant now) {
        List<Note> shown = mostUseful(chat);
        long people = Stream.concat(ideas.stream(), chat.stream())
                .map(Note::nick)
                .distinct()
                .count();
        List<String> parts = new ArrayList<>();
        parts.add("od " + since() + ", pomysły: " + ideas.size() + ", czat: " + chat.size() + ", osoby: " + people
                + ", pominięte: " + (chat.size() - shown.size()));
        Stream.concat(ideas.stream(), shown.stream()).map(EveningList::entry).forEach(parts::add);

        String title = "LISTA " + date + " " + TIME.format(now.atZone(ZONE)) + " ";
        List<String> bodies = pack(parts, MAX_LINE_BYTES - bytes(title) - "9999/9999".length());
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < bodies.size(); i++) {
            lines.add(title + (i + 1) + "/" + bodies.size() + bodies.get(i));
        }
        return List.copyOf(lines);
    }

    /** On a day with too much talk: what sounds like a remark first, then the newest of the rest. */
    private static List<Note> mostUseful(List<Note> chat) {
        if (chat.size() <= MAX_CHAT) {
            return chat;
        }
        Set<Note> chosen = Stream.concat(
                        chat.reversed().stream().filter(note -> Remarks.soundsLikeOne(note.text())),
                        chat.reversed().stream().filter(note -> !Remarks.soundsLikeOne(note.text())))
                .distinct()
                .limit(MAX_CHAT)
                .collect(Collectors.toSet());
        return chat.stream().filter(chosen::contains).limit(MAX_CHAT).toList();
    }

    private static String entry(Note note) {
        return note.kind().label() + " " + TIME.format(note.at().atZone(ZONE)) + " " + note.nick() + " (" + note.place()
                + "): " + note.text();
    }

    /** As many parts in a line as fit, each after a separator. */
    private static List<String> pack(List<String> parts, int maxBytes) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        int used = 0;
        for (String part : parts) {
            int size = bytes(BETWEEN) + bytes(part);
            if (used > 0 && used + size > maxBytes) {
                lines.add(line.toString());
                line.setLength(0);
                used = 0;
            }
            line.append(BETWEEN).append(part);
            used += size;
        }
        lines.add(line.toString());
        return lines;
    }

    private static int bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8).length;
    }
}
