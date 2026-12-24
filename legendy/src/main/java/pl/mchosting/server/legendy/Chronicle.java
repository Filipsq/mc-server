package pl.mchosting.server.legendy;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Guild chronicle entries (pure logic): the old text format {@code event.<g>.<n % 90>} = "dd.MM.yyyy
 * HH:mm • nick • action" and the new one {@code log.<g>.<n % 240>} = "n|epochSecond|type|uuid|nick|
 * amount|detail". Old entries are classified by their action text; anything unknown stays {@link
 * Type#OTHER} with its raw text, nothing is invented.
 */
final class Chronicle {
    static final ZoneId ZONE = ZoneId.of("Europe/Warsaw");
    /** Slots of the old ring and of the new one. */
    static final int OLD_RING = 90, RING = 240;

    static final DateTimeFormatter OLD_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    enum Type {
        FOUNDED("Założenie gildii"),
        DEPOSIT("Wpłata"),
        JOIN("Nowa osoba w gildii"),
        LEAVE("Odejście"),
        KICK("Usunięcie z gildii"),
        LEADER("Nowy lider"),
        OFFICER("Nowy zastępca"),
        DEMOTE("Odebranie rangi"),
        UPGRADE("Nowe ulepszenie"),
        BOSS("Wygrana walka"),
        GOAL_SET("Nowy cel"),
        GOAL_FUNDED("Cel zebrany"),
        OTHER("Wpis");

        final String label;

        Type(String label) {
            this.label = label;
        }
    }

    /** What the chronicle can be narrowed down to (the tabs of its window). */
    enum Filter {
        ALL,
        /** The treasury: what came in and what it was spent on. */
        MONEY,
        PEOPLE,
        BOSSES;

        boolean accepts(Type type) {
            return switch (this) {
                case ALL -> true;
                case MONEY ->
                    type == Type.DEPOSIT || type == Type.UPGRADE || type == Type.GOAL_SET || type == Type.GOAL_FUNDED;
                case PEOPLE ->
                    type == Type.FOUNDED
                            || type == Type.JOIN
                            || type == Type.LEAVE
                            || type == Type.KICK
                            || type == Type.LEADER
                            || type == Type.OFFICER
                            || type == Type.DEMOTE;
                case BOSSES -> type == Type.BOSS;
            };
        }
    }

    /**
     * One entry. {@code time} is local Polish time (null when the old text had no readable date),
     * {@code player} the nick written with it ("" if none), {@code id} the player's UUID when known,
     * {@code amount} points for deposits and purchases (0 otherwise), {@code detail} a short extra text
     * (target nick, upgrade, boss), {@code raw} the original text of an old entry.
     */
    record Entry(
            long seq, LocalDateTime time, Type type, UUID id, String player, long amount, String detail, String raw) {

        /** Whose deed it is: the first line of the entry. */
        String who() {
            if (type == Type.GOAL_FUNDED) return "Skarbiec";
            return player.isEmpty() ? type == Type.OTHER ? "Wpis" : "Ktoś" : player;
        }

        /** What was done: the second line, a sentence together with {@link #who}. */
        String what() {
            return switch (type) {
                case FOUNDED -> "zakłada gildię";
                case DEPOSIT -> "wpłaca " + points(amount);
                case JOIN -> "dołącza do gildii";
                case LEAVE -> "odchodzi z gildii";
                case KICK -> "usuwa z gildii: " + detail;
                case LEADER -> "oddaje władzę: " + detail;
                case OFFICER -> "daje rangę zastępcy: " + detail;
                case DEMOTE -> "odbiera rangę: " + detail;
                case UPGRADE -> "kupuje: " + upgrade();
                case BOSS -> detail.isEmpty() ? "pokonuje bossa" : "wygrywa: " + detail;
                case GOAL_SET -> "ustawia cel: " + upgrade();
                case GOAL_FUNDED -> "ma już dość na: " + upgrade();
                case OTHER -> raw;
            };
        }

        /** {@link #what} for one line of the window: a nightmare names its dungeon without the room. */
        String line() {
            return type == Type.BOSS ? what().replaceFirst("(Koszmar, loch \\d+) • [^•]+ • ", "$1 • ") : what();
        }

        /** "Splot ostrzy" for "Furia • Splot ostrzy". */
        private String upgrade() {
            int dot = detail.indexOf(" • ");
            return dot < 0 ? detail : detail.substring(dot + 3);
        }

        String sentence() {
            return type == Type.OTHER ? raw : who() + " " + what();
        }
    }

    private Chronicle() {}

    /** Parses an old entry; never fails (unreadable text becomes OTHER with the raw text). */
    static Entry parseOld(long seq, String text) {
        String[] parts = text.split(" • ", 3);
        LocalDateTime time = null;
        try {
            time = LocalDateTime.parse(parts[0].trim(), OLD_TIME);
        } catch (DateTimeParseException ignored) {
            // keep null: shown without a date
        }
        if (time == null || parts.length < 3) return new Entry(seq, time, Type.OTHER, null, "", 0, "", text);
        String player = parts[1].trim(), action = parts[2].trim();
        Type type = Type.OTHER;
        long amount = 0;
        String detail = "";
        if (action.equals("Założenie gildii")) type = Type.FOUNDED;
        else if (action.equals("Dołączenie")) type = Type.JOIN;
        else if (action.equals("Odejście")) type = Type.LEAVE;
        else if (action.startsWith("Przekazanie władzy • ")) {
            type = Type.LEADER;
            detail = action.substring("Przekazanie władzy • ".length());
        } else if (action.startsWith("Usunięcie • ")) {
            type = Type.KICK;
            detail = action.substring("Usunięcie • ".length());
        } else if (action.matches("\\+[0-9]{1,18} PG")) {
            type = Type.DEPOSIT;
            amount = Long.parseLong(action.substring(1, action.length() - 3));
        } else if (action.matches("[−-][0-9]{1,18} PG • .+")) {
            type = Type.UPGRADE;
            int space = action.indexOf(' ');
            amount = Long.parseLong(action.substring(1, space));
            String label = action.substring(action.indexOf(" • ") + 3);
            int index = GuildTree.fromLegacy(label);
            detail = index >= 0 ? GuildTree.label(index) : label;
        }
        return new Entry(seq, time, type, null, player, amount, detail, text);
    }

    /** Text of a new entry. */
    static String format(long seq, long epochSecond, Type type, UUID id, String player, long amount, String detail) {
        return seq + "|" + epochSecond + "|" + type.name() + "|" + (id == null ? "-" : id) + "|" + clean(player) + "|"
                + amount + "|" + detail.replace('\n', ' ');
    }

    /** Parses a new entry, or null when the slot holds another number (overwritten) or is unreadable. */
    static Entry parse(long seq, String text) {
        String[] p = text.split("\\|", 7);
        if (p.length < 7) return null;
        try {
            if (Long.parseLong(p[0]) != seq) return null;
            LocalDateTime time = LocalDateTime.ofInstant(Instant.ofEpochSecond(Long.parseLong(p[1])), ZONE);
            Type type;
            try {
                type = Type.valueOf(p[2]);
            } catch (IllegalArgumentException unknown) {
                type = Type.OTHER;
            }
            UUID id = p[3].equals("-") ? null : UUID.fromString(p[3]);
            return new Entry(seq, time, type, id, p[4], Long.parseLong(p[5]), p[6], p[6]);
        } catch (IllegalArgumentException | java.time.DateTimeException broken) {
            return null;
        }
    }

    private static String clean(String value) {
        return value.replace('|', '/').replace('\n', ' ');
    }

    /**
     * Sequence numbers still readable, newest first: new entries {@code [max(logFrom, seq-RING+1),
     * seq]} and before them the last {@link #OLD_RING} old ones ({@code logFrom} 0 = no new entry yet).
     */
    static List<Long> readable(long seq, long logFrom) {
        List<Long> out = new ArrayList<>();
        long oldTop = logFrom > 0 ? logFrom - 1 : seq;
        if (logFrom > 0) for (long n = seq; n >= Math.max(logFrom, seq - RING + 1) && n >= 1; n--) out.add(n);
        for (long n = oldTop; n >= Math.max(1, oldTop - OLD_RING + 1); n--) out.add(n);
        return out;
    }

    /** Whether number {@code n} lives in the new ring. */
    static boolean isNew(long n, long logFrom) {
        return logFrom > 0 && n >= logFrom;
    }

    static List<Entry> filter(List<Entry> entries, Filter filter) {
        return entries.stream().filter(e -> filter.accepts(e.type())).toList();
    }

    /** "dziś", "wczoraj" or "01.12.2026". */
    static String day(LocalDate date, LocalDate today) {
        if (date.equals(today)) return "dziś";
        if (date.equals(today.minusDays(1))) return "wczoraj";
        return date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"));
    }

    /** "dziś 18:05", "wczoraj 21:35", "01.12 9:12" or "24.12.2025"; "bez daty" for an old entry without one. */
    static String when(LocalDateTime time, LocalDate today) {
        if (time == null) return "bez daty";
        LocalDate date = time.toLocalDate();
        String clock = time.format(DateTimeFormatter.ofPattern("H:mm"));
        if (!date.isBefore(today.minusDays(1)) && !date.isAfter(today)) return day(date, today) + " " + clock;
        if (date.getYear() != today.getYear()) return day(date, today);
        return date.format(DateTimeFormatter.ofPattern("dd.MM")) + " " + clock;
    }

    /** "1 punkt gildii", "3 punkty gildii", "25 punktów gildii". */
    static String points(long value) {
        return count(value, "punkt gildii", "punkty gildii", "punktów gildii");
    }

    /** A number and the form of a word that goes with it. */
    static String count(long value, String one, String few, String many) {
        long ten = Math.abs(value % 10), hundred = Math.abs(value % 100);
        String word = value == 1 ? one : ten >= 2 && ten <= 4 && (hundred < 12 || hundred > 14) ? few : many;
        return number(value) + " " + word;
    }

    /** 12450 → "12 450" (narrow no-break space between groups). */
    static String number(long value) {
        String digits = Long.toString(Math.abs(value));
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < digits.length(); i++) {
            if (i > 0 && (digits.length() - i) % 3 == 0) out.append('\u202F');
            out.append(digits.charAt(i));
        }
        return (value < 0 ? "-" : "") + out;
    }
}
