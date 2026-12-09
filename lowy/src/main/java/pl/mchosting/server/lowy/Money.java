package pl.mchosting.server.lowy;

/** Hunter coins: adding without overflow and short Polish numbers ("12,5 tys."). */
final class Money {

    /** Short names of 10^3, 10^6, 10^9, 10^12, 10^15 and 10^18. */
    private static final String[] UNITS = {"tys.", "mln", "mld", "bln", "bld", "tryl."};

    private Money() {}

    /** {@code a + b}, stopping at {@link Long#MAX_VALUE} instead of wrapping around. */
    static long add(long a, long b) {
        long sum = a + b;
        if (((a ^ sum) & (b ^ sum)) < 0) {
            return a < 0 ? Long.MIN_VALUE : Long.MAX_VALUE;
        }
        return sum;
    }

    /** {@code a * b} for non-negative numbers, stopping at {@link Long#MAX_VALUE}. */
    static long times(long a, long b) {
        if (a < 0 || b < 0) {
            throw new IllegalArgumentException("Negative amount");
        }
        if (a != 0 && b > Long.MAX_VALUE / a) {
            return Long.MAX_VALUE;
        }
        return a * b;
    }

    /** Rounds a price to two leading digits: 1 234 567 becomes 1 200 000. */
    static long nice(double value) {
        if (value >= Long.MAX_VALUE) {
            return Long.MAX_VALUE;
        }
        if (value < 100) {
            return Math.round(value);
        }
        double step = Math.pow(10, Math.floor(Math.log10(value)) - 1);
        return (long) (Math.round(value / step) * step);
    }

    /**
     * "950", "1,2 tys.", "34,5 mln", "120 mld". Rounds down, so a player never sees more coins
     * than they have.
     */
    static String format(long amount) {
        if (amount < 0) {
            return "-" + format(amount == Long.MIN_VALUE ? Long.MAX_VALUE : -amount);
        }
        if (amount < 1_000) {
            return Long.toString(amount);
        }
        long unit = 1_000;
        int index = 0;
        while (index < UNITS.length - 1 && amount / unit >= 1_000) {
            unit *= 1_000;
            index++;
        }
        long tenths = amount / (unit / 10);
        long whole = tenths / 10;
        long fraction = tenths % 10;
        if (whole >= 100 || fraction == 0) {
            return whole + " " + UNITS[index];
        }
        return whole + "," + fraction + " " + UNITS[index];
    }
}
