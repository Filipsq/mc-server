package pl.mchosting.server.legendy.combat;

import java.util.ArrayList;
import java.util.List;

/** What armour gives: one part, a complete set, or everything a player wears. */
public final class ArmorBonus {
    public static final ArmorBonus NONE = new ArmorBonus(new double[ArmorStat.values().length]);

    private final double[] values;

    private ArmorBonus(double[] values) {
        this.values = values;
    }

    static ArmorBonus of(ArmorStat stat, double value) {
        return NONE.and(stat, value);
    }

    /** The same bonus with {@code value} more of {@code stat}. */
    ArmorBonus and(ArmorStat stat, double value) {
        double[] sum = values.clone();
        sum[stat.ordinal()] += value;
        return new ArmorBonus(sum);
    }

    ArmorBonus and(ArmorBonus other) {
        double[] sum = values.clone();
        for (int i = 0; i < sum.length; i++) sum[i] += other.values[i];
        return new ArmorBonus(sum);
    }

    /** The same bonus made better by a share: .1 gives a tenth more of everything. */
    ArmorBonus better(double share) {
        double[] more = values.clone();
        for (int i = 0; i < more.length; i++) more[i] *= 1 + share;
        return new ArmorBonus(more);
    }

    public double get(ArmorStat stat) {
        return values[stat.ordinal()];
    }

    /** A stat that is counted in whole points. */
    public int points(ArmorStat stat) {
        return (int) Math.round(get(stat));
    }

    /** Every stat this gives, in words. */
    public List<String> lines() {
        List<String> lines = new ArrayList<>();
        for (ArmorStat stat : ArmorStat.values()) if (get(stat) > 1e-9) lines.add(stat.describe(get(stat)));
        return lines;
    }
}
