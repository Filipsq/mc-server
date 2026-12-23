package pl.mchosting.server.legendy.act;

import java.util.List;
import java.util.Map;

/**
 * Something a companion does while nobody needs it (Fiq 2026-12-23: "żeby nasi kompanowie sprawiali wrażenie żywych
 * stworzeń"): it sits down, looks round, stretches. Pure data, read by {@link GestureBook}.
 *
 * @param end tick on which it stands as before
 * @param pivot height the body turns around, as a share of its own
 * @param pair what the first and the second of a pair do, empty for all others
 * @param plain whether anybody could do it: such a one comes less often than what is a companion's own
 */
public record Gesture(
        String name,
        int end,
        double pivot,
        Track body,
        List<Track> pair,
        List<Puff> puffs,
        List<Noise> noises,
        boolean plain) {

    /** What little there is to be seen beside the companion itself. */
    public enum Kind {
        /** In the colour of its magic. */
        MAGIC,
        SMOKE,
        SPARKS,
        SNOW,
        DROPS,
        EMBERS,
        LIGHT,
        LEAVES
    }

    /**
     * A few particles, every {@code every} ticks from {@code start} to {@code end}.
     *
     * @param pos where, in heights of the companion from its feet: right, up, forward
     * @param ring when not 0 they circle around that spot this far from it, in heights of the companion
     */
    public record Puff(Kind kind, int start, int end, int every, double[] pos, double ring, int count, double spread) {
        /** Whether there is something of it at a tick of the gesture. */
        public boolean at(int tick) {
            return tick >= start && tick <= end && (tick - start) % every == 0;
        }

        /** Where in a tick, from the feet of the companion, in its heights: right, up, forward. */
        public double[] place(int tick) {
            if (ring == 0) return pos;
            double turn = 2 * Math.PI * (tick - start) / 16;
            return new double[] {pos[0] + ring * Math.cos(turn), pos[1], pos[2] + ring * Math.sin(turn)};
        }
    }

    /** A quiet sound of the game itself. */
    public record Noise(String play, int tick, double volume, double pitch) {}

    static Puff puff(Map<String, Object> raw) {
        int start = (int) Act.number(raw, "t", 0);
        return new Puff(
                Kind.valueOf(raw.get("what").toString().toUpperCase(java.util.Locale.ROOT)),
                start,
                (int) Act.number(raw, "end", start),
                Math.max(1, (int) Act.number(raw, "every", 2)),
                Act.list(raw.get("pos"), 3, 0),
                Act.number(raw, "ring", 0),
                (int) Act.number(raw, "count", 1),
                Act.number(raw, "spread", 0));
    }

    static Noise noise(Map<String, Object> raw) {
        return new Noise(
                raw.get("play").toString(),
                (int) Act.number(raw, "t", 0),
                Act.number(raw, "volume", .3),
                Act.number(raw, "pitch", 1));
    }
}
