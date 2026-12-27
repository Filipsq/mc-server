package pl.mchosting.server.lowisko;

/**
 * How deep a submarine is, see {@link Trait#NUREK}. The space bar sends it down and up again. It keeps off the ground, comes up
 * by itself where the sea is too shallow, and also when its air is used up.
 */
final class Dive {

    /** Blocks below its place on the water. */
    static final double DEEP = 5.5;

    /** With less water than this its tower would look out: there it stays on top. */
    static final double LEAST = 3.4;

    /** Ticks it stays below, at the most. */
    static final int AIR = 20 * 25;

    /** Ticks on top until it can go down again. */
    static final int REST = 20 * 4;

    /** Blocks a tick, down and up; out of the way of the ground it goes faster. */
    private static final double SINKS = 0.09;

    private static final double RISES = 0.13;
    private static final double FLEES = 0.4;

    /** Changes of its speed in a tick. */
    private static final double WEIGHT = 0.012;

    /** What happened in this tick. */
    enum Turn {
        NOTHING,
        DIVES,
        /** The captain, the ground or the air bring it up. */
        RISES,
        /** The captain wants to go down, and here is not enough water. */
        SHALLOW
    }

    private boolean down;
    private double depth;
    private double speed;
    private int air = AIR;
    private int rest;

    /**
     * For every tick.
     *
     * @param pressed the space bar went down
     * @param manned somebody steers
     * @param here how deep it can be where it is, in blocks
     * @param soon the same for the way it sails in the next second
     */
    Turn tick(boolean pressed, boolean manned, double here, double soon) {
        rest = Math.max(0, rest - 1);
        double room = Math.min(here, soon);
        Turn turn = Turn.NOTHING;
        if (down) {
            air--;
            if (pressed || !manned || air <= 0 || room < LEAST) {
                turn = Turn.RISES;
                surface();
            }
        } else if (pressed && rest == 0 && depth == 0) {
            turn = room < LEAST ? Turn.SHALLOW : Turn.DIVES;
            if (turn == Turn.DIVES) {
                down = true;
                air = AIR;
            }
        }
        sink(down ? Math.min(DEEP, room) : 0, depth > room + 0.5);
        depth = Math.clamp(depth, 0, Math.max(0, here));
        return turn;
    }

    /** @param flees the ground ahead is higher than the keel */
    private void sink(double goal, boolean flees) {
        // It slows down before it is there.
        double wish = Math.clamp((goal - depth) * 0.12, flees ? -FLEES : -RISES, SINKS);
        speed += Math.clamp(wish - speed, flees ? -WEIGHT * 4 : -WEIGHT, WEIGHT);
        depth += speed;
        if (goal == 0 && depth < 0.03) {
            depth = 0;
            speed = 0;
        }
    }

    /** It comes up, whatever the captain wants. */
    void surface() {
        if (down) {
            down = false;
            rest = REST;
        }
    }

    /** Whether it is on its way down or below. */
    boolean down() {
        return down;
    }

    /** Whether any of it is under the water. */
    boolean below() {
        return depth > 0;
    }

    /** Blocks below its place on the water. */
    double depth() {
        return depth;
    }

    /** Degrees the bow points up. */
    double nose() {
        return -speed * 75;
    }

    /** Seconds of air that are left. */
    int air() {
        return Math.ceilDiv(air, 20);
    }

    /** Seconds until it can go down again. */
    int rest() {
        return Math.ceilDiv(rest, 20);
    }
}
