package pl.mchosting.server.legendy.act;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import pl.mchosting.server.legendy.vfx.Easing;

/**
 * How the body of a companion moves through its attack: a few keys, each naming the channels it sets. A channel goes
 * from key to key along the curve of the later one, stays where the last key left it and comes back to rest over the
 * last {@link #HOMEWARD} ticks of the attack. Pure maths.
 */
public final class Track {
    /** Ticks at the end of an attack in which everything that was not brought back by its own key comes to rest. */
    public static final int HOMEWARD = 8;

    /** What a key can move. Angles are in degrees, lengths in units of the companion (see {@link Size#unit}). */
    public enum Channel {
        /** Share of the way from its place to where it strikes: 0 at home, 1 in front of the enemy. */
        WAY(0),
        /** Forward, to the right and up, on top of the way. */
        FWD(0),
        SIDE(0),
        UP(0),
        /** Turn to the right, nose down, bank to the right. */
        YAW(0),
        LEAN(0),
        ROLL(0),
        /** Its size, and its height alone: 0.7 is a crouch, 1.2 a stretch; the width gives way. */
        SIZE(1),
        TALL(1),
        /** How much it trembles, 0 to 1. */
        SHAKE(0),
        /** How far the legs run, the wings beat and the tail wags, on a beat of their own. */
        RUN(0),
        FLAP(0),
        WAG(0),
        /**
         * The arm with the weapon (the left one, seen from behind) and the other one: 0 hangs, 90 points forward, 180
         * overhead. {@code OPEN} spreads both to the sides, and several tails into a fan.
         */
        ARM(0),
        ARM2(0),
        OPEN(0),
        /** The same two arms: how far a hand held out in front turns in towards the other one. */
        CROSS(0),
        CROSS2(0),
        /** Wings raised, front and hind legs stretched apart (a kick for two legs). */
        WINGS(0),
        LEGS(0),
        /** How far head, legs and tail are drawn in: 1 is a turtle in its shell. */
        TUCK(0),
        /** Head down, head to the right and head tilted to the right. */
        HEAD(0),
        TURN(0),
        TILT(0),
        /** Tail to the side and tail up. */
        TAIL(0),
        CURL(0),
        /** How far it sits: 1 is down on its hind legs, or on the floor with its legs ahead for one that has two. */
        SIT(0),
        /** A bow, in degrees: the body goes down from the hips and the legs stay where they are. */
        BOW(0),
        /** Only for a full skeleton: the mouth open (a frog blows up its throat instead) and the front knees bent. */
        JAW(0),
        KNEE(0),
        /** How large is what it carries (the bones called load): 0 when it has just thrown it. */
        LOAD(1),
        /** How many times faster the moves it makes by itself go: the mill on its back, the planets around it. */
        PACE(1),
        /** Of three heads, how much the left one, the middle one and the right one do of what the head does. */
        LEFT(1),
        MIDDLE(1),
        RIGHT(1);

        /** The value of a companion that does nothing. */
        public final double rest;

        Channel(double rest) {
            this.rest = rest;
        }

        /** Where a channel at {@code value} comes to rest: a body that turned round twice does not unwind itself. */
        private double restFrom(double value) {
            return this == YAW || this == LEAN || this == ROLL ? 360 * Math.round(value / 360) : rest;
        }
    }

    private record Key(double tick, double value, Easing ease) {}

    private final Map<Channel, List<Key>> keys = new EnumMap<>(Channel.class);
    private final int end;
    private int homeward = -1;

    private Track(int end) {
        this.end = end;
    }

    /** Reads the keys of an attack that is over at tick {@code end}. */
    static Track parse(List<Map<String, Object>> raw, int end) {
        Track track = new Track(end);
        for (Map<String, Object> key : raw) {
            if (!(key.get("t") instanceof Number at))
                throw new IllegalArgumentException("A key needs its tick t: " + key);
            double tick = at.doubleValue();
            if (tick < 0 || tick > end)
                throw new IllegalArgumentException("Key at " + tick + " of an attack of " + end + " ticks");
            Easing ease =
                    Easing.valueOf(key.getOrDefault("ease", "smooth").toString().toUpperCase(Locale.ROOT));
            for (var entry : key.entrySet()) {
                String name = entry.getKey();
                if (name.equals("t") || name.equals("ease")) continue;
                double value = ((Number) entry.getValue()).doubleValue();
                if (name.equals("arms")) {
                    track.add(Channel.ARM, new Key(tick, value, ease));
                    track.add(Channel.ARM2, new Key(tick, value, ease));
                } else track.add(Channel.valueOf(name.toUpperCase(Locale.ROOT)), new Key(tick, value, ease));
            }
        }
        for (var entry : track.keys.entrySet()) track.close(entry.getKey(), entry.getValue());
        return track;
    }

    private void add(Channel channel, Key key) {
        keys.computeIfAbsent(channel, c -> new ArrayList<>()).add(key);
    }

    /** Rest at both ends: the companion begins and ends as it stands beside its player. */
    private void close(Channel channel, List<Key> list) {
        list.sort(Comparator.comparingDouble(Key::tick));
        for (int i = 1; i < list.size(); i++)
            if (list.get(i).tick == list.get(i - 1).tick)
                throw new IllegalArgumentException("Two keys for " + channel + " at " + list.get(i).tick);
        if (list.getFirst().tick > 0) list.addFirst(new Key(0, channel.rest, Easing.LINEAR));
        Key last = list.getLast();
        double rest = channel.restFrom(last.value);
        if (last.tick >= end) {
            if (Math.abs(last.value - rest) > 1e-6)
                throw new IllegalArgumentException(channel + " is not back at rest when the attack is over");
            return;
        }
        if (channel == Channel.WAY && last.value >= .5) homeward = (int) Math.max(last.tick, end - HOMEWARD);
        if (last.tick < end - HOMEWARD) list.add(new Key(end - HOMEWARD, last.value, Easing.LINEAR));
        list.add(new Key(end, rest, Easing.SMOOTH));
    }

    public int end() {
        return end;
    }

    /** True when the attack sets this channel at all. */
    public boolean moves(Channel channel) {
        return keys.containsKey(channel);
    }

    /** Value of a channel at a tick of the attack. */
    public double at(Channel channel, double tick) {
        List<Key> list = keys.get(channel);
        if (list == null) return channel.rest;
        if (tick <= list.getFirst().tick) return list.getFirst().value;
        for (int i = 1; i < list.size(); i++) {
            Key to = list.get(i);
            if (tick > to.tick) continue;
            Key from = list.get(i - 1);
            return from.value + (to.value - from.value) * to.ease.at((tick - from.tick) / (to.tick - from.tick));
        }
        return list.getLast().value;
    }

    /**
     * The tick on which the companion sets out for its place on its own, with no key that leads it there: it goes in one
     * hop then. -1 when its keys bring it home, or when it never left.
     */
    public int homeward() {
        return homeward;
    }

    /** The highest value a channel reaches at any tick. */
    public double most(Channel channel) {
        double most = Double.NEGATIVE_INFINITY;
        for (int tick = 0; tick <= end; tick++) most = Math.max(most, at(channel, tick));
        return most;
    }
}
