package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;

/**
 * Guild money and statistics computed from the saved data (pure logic): the split between what was
 * recorded per player since the panel update and the whole history of the treasury, the deposit
 * ranking, and the checks of a deposit.
 */
final class GuildLedger {
    /** Largest single deposit (well above any real wallet; guards against typos and overflow). */
    static final long MAX_DEPOSIT = 1_000_000_000_000L;

    private GuildLedger() {}

    /**
     * Statistics of guild {@code g}. Since the update (with an author): {@code registered} deposits by
     * {@code depositors} players and {@code bosses} victories. Whole history: {@code balance} + {@code
     * spent} on upgrades = {@code total}; {@code unattributed} = the part of the total with no author
     * (older money), never given to any player.
     */
    record Stats(
            long registered,
            int depositors,
            long bosses,
            long balance,
            long spent,
            int upgrades,
            long total,
            long unattributed) {}

    static Stats stats(Properties data, String g) {
        long registered = 0, bosses = 0;
        int depositors = 0;
        String given = "given." + g + ".", won = "bosses." + g + ".";
        for (String key : data.stringPropertyNames()) {
            if (key.startsWith(given) && key.length() > given.length() && isUuid(key.substring(given.length()))) {
                long value = number(data.getProperty(key));
                if (value > 0) {
                    registered = saturatedAdd(registered, value);
                    depositors++;
                }
            } else if (key.startsWith(won) && isUuid(key.substring(won.length())))
                bosses = saturatedAdd(bosses, Math.max(0, number(data.getProperty(key))));
        }
        long balance = Math.max(0, number(data.getProperty("bank." + g)));
        int mask = (int) number(data.getProperty("tree." + g));
        long spent = GuildTree.spent(mask);
        long total = saturatedAdd(balance, spent);
        return new Stats(
                registered,
                depositors,
                bosses,
                balance,
                spent,
                GuildTree.bought(mask),
                total,
                Math.max(0, total - registered));
    }

    /** Deposits per player recorded for guild {@code g} (former members too), only positive ones. */
    static Map<UUID, Long> deposits(Properties data, String g) {
        Map<UUID, Long> out = new HashMap<>();
        String prefix = "given." + g + ".";
        for (String key : data.stringPropertyNames())
            if (key.startsWith(prefix) && isUuid(key.substring(prefix.length()))) {
                long value = number(data.getProperty(key));
                if (value > 0) out.put(UUID.fromString(key.substring(prefix.length())), value);
            }
        return out;
    }

    /** One ranking row: {@code place} is shared by equal amounts (1, 2, 2, 4). */
    record Row(UUID id, String name, long amount, int place) {}

    /** Ranking by amount (highest first), then name, then id; equal amounts share a place. */
    static List<Row> ranking(Map<UUID, Long> amounts, Map<UUID, String> names) {
        List<Map.Entry<UUID, Long>> sorted = new ArrayList<>(amounts.entrySet());
        sorted.removeIf(e -> e.getValue() <= 0);
        sorted.sort(Comparator.comparing((Map.Entry<UUID, Long> e) -> -e.getValue())
                .thenComparing(e -> names.getOrDefault(e.getKey(), "").toLowerCase(java.util.Locale.ROOT))
                .thenComparing(e -> e.getKey().toString()));
        List<Row> rows = new ArrayList<>();
        for (int i = 0; i < sorted.size(); i++) {
            var e = sorted.get(i);
            int place = i > 0 && rows.get(i - 1).amount() == e.getValue()
                    ? rows.get(i - 1).place()
                    : i + 1;
            rows.add(new Row(e.getKey(), names.getOrDefault(e.getKey(), "?"), e.getValue(), place));
        }
        return rows;
    }

    /** Index of {@code id} in the rows, or -1. */
    static int position(List<Row> rows, UUID id) {
        for (int i = 0; i < rows.size(); i++) if (rows.get(i).id().equals(id)) return i;
        return -1;
    }

    /** Number of pages for {@code size} rows ({@code per} on a page), at least 1. */
    static int pages(int size, int per) {
        return Math.max(1, (size + per - 1) / per);
    }

    /** {@code page} clamped to the existing pages. */
    static int clampPage(int page, int size, int per) {
        return Math.clamp(page, 0, pages(size, per) - 1);
    }

    static <T> List<T> page(List<T> rows, int page, int per) {
        int from = clampPage(page, rows.size(), per) * per;
        return rows.subList(Math.min(from, rows.size()), Math.min(rows.size(), from + per));
    }

    enum Check {
        OK("Można wpłacić"),
        NO_GUILD("Nie należysz do gildii"),
        NOT_POSITIVE("Kwota musi być większa od zera"),
        TOO_LARGE("Za duża kwota naraz"),
        NOT_ENOUGH("Masz za mało punktów gildii"),
        OVERFLOW("Skarbiec nie pomieści takiej kwoty");

        final String message;

        Check(String message) {
            this.message = message;
        }
    }

    /** Checks a deposit of {@code amount} from a wallet into a bank (and the player's recorded sum). */
    static Check deposit(boolean member, long amount, long wallet, long bank, long given) {
        if (!member) return Check.NO_GUILD;
        if (amount <= 0) return Check.NOT_POSITIVE;
        if (amount > MAX_DEPOSIT) return Check.TOO_LARGE;
        if (wallet < amount) return Check.NOT_ENOUGH;
        if (bank > Long.MAX_VALUE - amount || given > Long.MAX_VALUE - amount) return Check.OVERFLOW;
        return Check.OK;
    }

    /** Parses a typed amount ("1500", "1 500", "1.500", "1k", "2,5k"); -1 when not a valid number. */
    static long parseAmount(String text) {
        String t =
                text.trim().toLowerCase(java.util.Locale.ROOT).replace(" ", "").replace("\u202F", "");
        long factor = 1;
        if (t.endsWith("k")) {
            factor = 1000;
            t = t.substring(0, t.length() - 1).replace(',', '.');
        } else t = t.replace(".", "").replace(",", "");
        if (!t.matches("[0-9]{1,13}(\\.[0-9]{1,3})?")) return -1;
        try {
            long value = new java.math.BigDecimal(t)
                    .multiply(java.math.BigDecimal.valueOf(factor))
                    .longValueExact();
            return value;
        } catch (ArithmeticException notWhole) {
            return -1;
        }
    }

    static long number(String value) {
        if (value == null) return 0;
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    static long saturatedAdd(long a, long b) {
        long r = a + b;
        return ((a ^ r) & (b ^ r)) < 0 ? Long.MAX_VALUE : r;
    }

    private static boolean isUuid(String value) {
        if (value.length() != 36) return false;
        try {
            UUID.fromString(value);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
