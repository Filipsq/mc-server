package pl.mchosting.server.legendy.act;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import pl.mchosting.server.legendy.vfx.Layer;
import pl.mchosting.server.legendy.vfx.Timeline;

/**
 * The signature attack of one companion on one level of its upgrades, on a clock of its own that starts at the click.
 * Pure data, read by {@link ActBook}.
 *
 * @param name what players know it by, and {@code look} what it does on this level, in a few words
 * @param color main colour of the companion's magic and {@code second} the other one; they tint the shapes shared by
 *     everyone
 * @param radius blocks around the spot of a hit in which enemies are hurt
 * @param end tick on which the companion stands beside its player again
 * @param pivot height the body turns around, as a share of its own: 0 at the feet, 0.5 in the middle
 * @param pair what the first and the second of a pair do, each on their own on top of the {@code body}, which is about
 *     both; empty for all others
 * @param show what is seen around the companion and at its target
 * @param flights what rides on its {@code shots} and what those leave behind
 * @param struck what is seen on every enemy a hit reaches
 * @param basic what flies in the shots it takes on its own all through a fight, and {@code tap} what that leaves
 */
public record Act(
        String name,
        String look,
        int color,
        int second,
        double radius,
        int end,
        double pivot,
        List<Hit> hits,
        Track body,
        List<Track> pair,
        Timeline show,
        List<Shot> shots,
        Timeline flights,
        List<Beam> beams,
        Timeline struck,
        List<Note> notes,
        Timeline basic,
        Timeline tap) {

    /**
     * One of the blows of an attack.
     *
     * @param weight its share of the damage, compared to the others
     * @param next true when it goes on to another enemy, if there is one near the last
     */
    public record Hit(int tick, double weight, boolean next) {}

    /**
     * A shape stretched from the companion to its enemy.
     *
     * @param pos where it begins, in blocks from the companion's feet: right, up, forward
     * @param aim where it ends, counted from the ground under the enemy: right and forward in radii of the hit, up in
     *     blocks, NaN for the enemy's middle
     */
    public record Beam(Layer layer, double[] pos, double[] aim) {}

    /** One recording; heard at the enemy when {@code far}, otherwise at the companion. */
    public record Note(String play, int tick, double volume, double pitch, boolean far) {}

    /** True when the companion itself goes to the enemy, false when it stays with its player. */
    public boolean charges() {
        return body.most(Track.Channel.WAY) >= .5;
    }

    /**
     * The part of {@code total} damage that belongs to hit number {@code index}; the parts add up to it exactly. Also the
     * lightest blow of a weak companion does one point, as long as there are enough of them.
     */
    public int damage(int total, int index) {
        double all = 0, before = 0;
        for (int i = 0; i < hits.size(); i++) {
            all += hits.get(i).weight;
            if (i < index) before += hits.get(i).weight;
        }
        int least = total < hits.size() ? 0 : 1, rest = total - least * hits.size();
        double after = before + hits.get(index).weight;
        return least + (int) (Math.round(rest * after / all) - Math.round(rest * before / all));
    }

    /**
     * The hit a tick of the attack is about, counted from 0: the last one that has begun, when each begins {@code lead}
     * ticks before it lands; the first one before that.
     */
    public int hitAt(double tick, int lead) {
        int index = 0;
        while (index + 1 < hits.size() && hits.get(index + 1).tick - lead <= tick) index++;
        return index;
    }

    static double number(Map<String, Object> raw, String key, double fallback) {
        return raw.get(key) instanceof Number n ? n.doubleValue() : fallback;
    }

    /** Numbers of a list; one left empty ({@code ~}) is NaN and one that is not there {@code fallback}. */
    static double[] list(Object value, int size, double fallback) {
        double[] out = new double[size];
        Arrays.fill(out, fallback);
        if (value instanceof List<?> list)
            for (int i = 0; i < Math.min(size, list.size()); i++)
                out[i] = list.get(i) == null ? Double.NaN : ((Number) list.get(i)).doubleValue();
        return out;
    }
}
