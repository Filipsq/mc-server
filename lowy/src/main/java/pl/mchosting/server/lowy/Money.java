package pl.mchosting.server.lowy;

import java.math.BigInteger;

/** Hunter coins: adding without overflow and short Polish numbers ("12,5 tys."). */
final class Money {

    /** Polish long scale, in steps of three decimal places. */
    private static final String[] UNITS = {
        "tys.",
        "mln",
        "mld",
        "bln",
        "bld",
        "tryl.",
        "tryliard",
        "kwadrylion",
        "kwadryliard",
        "kwintylion",
        "kwintyliard",
        "sekstylion"
    };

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
        return format(BigInteger.valueOf(amount));
    }

    static String format(BigInteger amount) {
        if (amount.signum() < 0) return "-" + format(amount.negate());
        String digits = amount.toString();
        int group = (digits.length() - 1) / 3;
        if (group == 0) return digits;
        int n = digits.length() - group * 3;
        String unit = group <= UNITS.length ? UNITS[group - 1] : "e" + (group * 3);
        String fraction = n < 3 && digits.charAt(n) != '0' ? "," + digits.charAt(n) : "";
        return digits.substring(0, n) + fraction + " " + unit;
    }
}
