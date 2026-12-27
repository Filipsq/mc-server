package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;

/**
 * One race of one boat, from "start" to the finish: which gate is next, whether it was missed and how long everything took. Only
 * numbers. Times are in milliseconds and exact to a part of a tick, so that two boats seldom have the same.
 */
final class RaceRun {

    enum Event {
        NONE,
        /** Through the next gate. */
        GATE,
        /** Past the next gate, but beside it; told once, and it is still the next one. */
        MISSED,
        FINISH
    }

    static final int TICK = 50;

    /** So far beside a buoy a boat was meant to go through the gate and has missed it. */
    private static final double BESIDE = 14;

    /** Half a boat: the hull and not only its middle passes between the buoys, but nobody has to be exact. */
    private static final double RUB = 0.4;

    private final Track track;
    private final List<Integer> splits = new ArrayList<>();
    private double x;
    private double z;
    private int ticks;
    private boolean missed;

    /** The boat waits at the start line. */
    RaceRun(Track track) {
        this.track = track;
        x = track.startX();
        z = track.startZ();
    }

    /** One tick later the middle of the boat is there. A gate may be passed from both sides: whoever comes back does. */
    Event step(double toX, double toZ) {
        if (over()) {
            return Event.NONE;
        }
        Track.Gate gate = next();
        double before = gate.past(x, z);
        double after = gate.past(toX, toZ);
        double part = before == after ? 0 : before / (before - after);
        double aside = Math.abs(gate.aside(x + (toX - x) * part, z + (toZ - z) * part));
        boolean crossed = before < 0 != after < 0;
        x = toX;
        z = toZ;
        ticks++;
        if (crossed && aside <= gate.half() - RUB) {
            splits.add((int) Math.round((ticks - 1 + part) * TICK));
            missed = false;
            return over() ? Event.FINISH : Event.GATE;
        }
        if (crossed && after >= 0 && !missed && aside < gate.half() + BESIDE) {
            missed = true;
            return Event.MISSED;
        }
        return Event.NONE;
    }

    boolean over() {
        return splits.size() == track.gates.size();
    }

    /** The gate that comes now; the finish after the race. */
    Track.Gate next() {
        return track.gates.get(Math.min(passed(), track.gates.size() - 1));
    }

    int passed() {
        return splits.size();
    }

    boolean missed() {
        return missed;
    }

    /** Milliseconds since the start, or how long the whole race took. */
    int time() {
        return over() ? splits.getLast() : ticks * TICK;
    }

    int ticks() {
        return ticks;
    }

    /** The time at every gate so far. */
    List<Integer> splits() {
        return List.copyOf(splits);
    }

    /** "0:48,35". */
    static String clock(int time) {
        int hundredths = time / 10;
        return hundredths / 6000 + ":" + two(hundredths / 100 % 60) + "," + two(hundredths % 100);
    }

    /** A difference with its sign: "-0,31" is faster. */
    static String difference(int time) {
        int hundredths = Math.abs(time) / 10;
        return (time <= 0 ? "-" : "+") + hundredths / 100 + "," + two(hundredths % 100);
    }

    private static String two(int number) {
        return (number < 10 ? "0" : "") + number;
    }
}
