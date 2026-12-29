package pl.mchosting.server.lowisko;

/**
 * How the little Lewiatan of {@link CalfLesson} moves: it swims to places, circles, lifts its head out of the water and looks
 * at somebody, dives, leaps and turns somersaults. Everything glides from one into the other. Only numbers; {@link CalfFriend}
 * shows them.
 */
final class CalfSwim {

    /**
     * What {@link CalfBody} shows.
     *
     * @param turn how far its head is turned to the left, on its own
     * @param nod how far its head is lifted, on its own
     * @param tilt how far its head leans to its right side
     */
    record Pose(GiantRig.Pose body, double turn, double nod, double tilt) {}

    /** How long it is, in blocks, with a head as small as that of a grown one. */
    static final double LONG = 5.2;

    /** Where its middle is when only its back is over the water. */
    static final double SWIMS = Beast.SURFACE - 0.16;

    /** Blocks from its middle to the middle of its head. */
    static final double HEAD = GiantRig.of(Giant.LEWIATAN).nose * LONG / Giant.LEWIATAN.length * 0.87;

    /** How far it can turn its head, in radians. */
    private static final double NECKS = 1.2;

    /** How far its middle comes up when it stands in the water, how steep it is then, and how far the neck bends back down. */
    private static final double RISES = 0.72;

    private static final double STEEP = 0.82;
    private static final double NECK = 0.62;

    /** Ticks in which it ducks before a leap. */
    private static final int DUCKS = 6;

    /** Radians it can turn in a tick. */
    private static final double TURNS = 0.2;

    /** What happened in a tick. */
    enum Turn {
        NOTHING,
        /** It breaks through the top of the water. */
        OUT,
        /** It falls back into it. */
        IN
    }

    /** How it feels, while it stands in the water. */
    enum Mood {
        CALM,
        /** It wants something and puts its head to one side and to the other. */
        ASKS,
        /** It hops and claps. */
        GLAD
    }

    /** Something that follows its goal with some weight. */
    private static final class Spring {
        private double at;
        private double by;

        void to(double goal, double pull, double drag) {
            by += (goal - at) * pull - by * drag;
            at += by;
        }
    }

    private final Spring height = new Spring();
    private final Spring pitch = new Spring();
    private final Spring roll = new Spring();
    private final Spring arch = new Spring();
    private final Spring turn = new Spring();
    private final Spring nod = new Spring();
    private final Spring tilt = new Spring();
    private double x;
    private double z;
    private double heading;
    private double pace;
    private double spin;
    private double beat;
    private double effort = 1;
    private int age;

    private double goalX;
    private double goalZ;
    private double fast = 0.3;
    private double radius;
    private boolean stands;
    private double deep;
    private double sinks;
    private Mood mood = Mood.CALM;
    private double watchX;
    private double watchZ;

    private int ducks;
    private int flight;
    private int length;
    private double fromX;
    private double fromY;
    private double fromZ;
    private double toX;
    private double toZ;
    private double high;
    private double flips;

    double x() {
        return x;
    }

    double y() {
        return height.at;
    }

    double z() {
        return z;
    }

    double pace() {
        return pace;
    }

    /** From now on it is at another place, and nobody has seen how it came there. */
    void appear(double atX, double atZ, double looks, double down) {
        x = atX;
        z = atZ;
        goalX = atX;
        goalZ = atZ;
        heading = looks;
        deep = down;
        sinks = down;
        height.at = SWIMS - down;
        height.by = 0;
        pitch.at = 0;
        pitch.by = 0;
        roll.at = 0;
        arch.at = 0;
        pace = 0;
        spin = 0;
        flight = 0;
        ducks = 0;
        radius = 0;
        stands = false;
    }

    /** Swims to a place and slows down there. */
    void swim(double atX, double atZ, double blocks) {
        goalX = atX;
        goalZ = atZ;
        fast = blocks;
        radius = 0;
        stands = false;
    }

    /** Swims around a place. */
    void circle(double atX, double atZ, double wide, double blocks) {
        goalX = atX;
        goalZ = atZ;
        radius = wide;
        fast = blocks;
        stands = false;
    }

    /** Swims to a place, lifts its head out of the water there and looks at what it {@link #watch watches}. */
    void stand(double atX, double atZ, double blocks) {
        swim(atX, atZ, blocks);
        stands = true;
    }

    /** How far below the top of the water it swims; 0 is with its back out of it. */
    void dive(double blocks) {
        deep = blocks;
    }

    void feels(Mood now) {
        mood = now;
    }

    void watch(double atX, double atZ) {
        watchX = atX;
        watchZ = atZ;
    }

    /**
     * Ducks and leaps.
     *
     * @param atX where it falls into the water again
     * @param blocks how high its middle goes
     * @param ticks how long that takes
     * @param somersaults how often it turns over backwards on the way
     */
    void leap(double atX, double atZ, double blocks, int ticks, double somersaults) {
        if (leaps()) {
            return;
        }
        toX = atX;
        toZ = atZ;
        high = blocks;
        length = ticks;
        flips = somersaults;
        ducks = DUCKS;
        stands = false;
    }

    /** Whether it ducks for a leap or is in the air. */
    boolean leaps() {
        return ducks > 0 || flight > 0;
    }

    /** Whether it is in the air. */
    boolean flies() {
        return flight > 0;
    }

    /** Whether it has come to its place. */
    boolean there() {
        return !leaps() && far() < 1.2;
    }

    /** Whether its head is up and it looks at somebody. */
    boolean looks() {
        return stands && there();
    }

    private double far() {
        return Math.hypot(goalX - x, goalZ - z);
    }

    Turn tick() {
        age++;
        head();
        if (flight > 0) {
            return fly();
        }
        sinks += (deep - sinks) * 0.12;
        double before = height.at;
        if (ducks > 0) {
            duck();
        } else if (stands && far() < 1.2) {
            stand();
        } else {
            go();
        }
        beat += 0.16 + Math.min(0.6, pace * 1.3) + (looks() && mood == Mood.GLAD ? 0.45 : 0);
        boolean breaks = before < Beast.SURFACE - 0.1 && height.at >= Beast.SURFACE - 0.1;
        return breaks ? Turn.OUT : Turn.NOTHING;
    }

    /** Its head looks before the rest of it turns, and it looks back at whom it leads. */
    private void head() {
        double off = around(Math.atan2(watchX - x, watchZ - z));
        boolean sees = Math.abs(off) < 2.95 || Math.signum(off) == Math.signum(turn.at);
        turn.to(ducks > 0 || !sees ? 0 : Math.clamp(off, -NECKS, NECKS) * (flight > 0 ? 0.6 : 1), 0.09, 0.42);
        // Level again while the body is steep, a little.
        double steep = pitch.at - arch.at;
        nod.to(looks() ? 0 : Math.clamp(-Math.IEEEremainder(steep, Math.PI * 2) * 0.35, -0.35, 0.35), 0.12, 0.5);
        double leans = !looks()
                ? 0
                : switch (mood) {
                    case CALM -> 0.07 * Math.sin(age * 0.07);
                    // It holds its head to one side for a while and then to the other.
                    case ASKS -> 0.4 * Math.tanh(4 * Math.sin(age * 0.085));
                    case GLAD -> 0.24 * Math.sin(age * 0.26);
                };
        tilt.to(leans, 0.11, 0.44);
    }

    /** Down for a moment, and on towards the place where it comes down again. */
    private void duck() {
        ducks--;
        double way = Math.hypot(toX - x, toZ - z);
        if (way > 1.6) {
            steer(toX, toZ, Math.max(pace, Math.min(0.42, way / length)));
        } else {
            steer(x + Math.sin(heading), z + Math.cos(heading), 0.08);
        }
        height.to(SWIMS - 0.75, 0.09, 0.3);
        pitch.to(-0.25, 0.12, 0.42);
        arch.to(0.25, 0.1, 0.4);
        roll.to(0, 0.1, 0.4);
        if (ducks == 0) {
            flight = 1;
            fromX = x;
            fromY = height.at;
            fromZ = z;
        }
    }

    private void go() {
        double nearX = goalX;
        double nearZ = goalZ;
        double wished = fast;
        if (radius > 0) {
            // The goal runs ahead of it on the circle.
            double round = Math.atan2(x - goalX, z - goalZ) + Math.min(1.1, 1.6 / radius);
            nearX = goalX + Math.sin(round) * radius;
            nearZ = goalZ + Math.cos(round) * radius;
        } else {
            wished = Math.min(fast, 0.03 + 0.11 * far());
        }
        steer(nearX, nearZ, wished);
        // Its back comes out of the water and goes under again, the more the faster it is.
        double waves = Math.min(1, pace / 0.3) * Math.max(0, 1 - sinks);
        double wished2 = SWIMS - sinks + 0.17 * waves * Math.sin(age * 0.24) - 0.02;
        height.to(wished2, 0.05, 0.36);
        double climbs = Math.atan2(height.by * 1.3, Math.max(0.14, pace));
        pitch.to(Math.clamp(climbs, -1.05, 1.05), 0.16, 0.6);
        arch.to(-0.1 * waves * Math.sin(age * 0.24), 0.1, 0.45);
        roll.to(Math.clamp(-spin * 2.6, -0.5, 0.5), 0.09, 0.45);
        effort += (0.9 + pace * 0.8 - effort) * 0.12;
    }

    /** It turns its nose there bit by bit and swims where that points. */
    private void steer(double atX, double atZ, double wished) {
        double wayX = atX - x;
        double wayZ = atZ - z;
        double off = Math.hypot(wayX, wayZ) < 0.25 ? 0 : around(Math.atan2(wayX, wayZ));
        spin += (Math.clamp(off * 0.28, -TURNS, TURNS) - spin) * 0.36;
        heading += spin;
        double along = wished * (0.3 + 0.7 * Math.max(0, Math.cos(off)));
        pace += Math.clamp(along - pace, -0.03, 0.035);
        x += Math.sin(heading) * pace;
        z += Math.cos(heading) * pace;
    }

    private double around(double towards) {
        return Math.IEEEremainder(towards - heading, Math.PI * 2);
    }

    private void stand() {
        double off = around(Math.atan2(watchX - x, watchZ - z));
        spin += (Math.clamp(off * 0.2, -0.16, 0.16) - spin) * 0.3;
        heading += spin;
        pace *= 0.72;
        x += Math.sin(heading) * pace + (goalX - x) * 0.06;
        z += Math.cos(heading) * pace + (goalZ - z) * 0.06;
        double hops = mood == Mood.GLAD ? 0.42 * Math.abs(Math.sin(age * 0.26)) : 0;
        double nods = mood == Mood.GLAD ? 0.14 * Math.sin(age * 0.52) : 0.06 * Math.sin(age * 0.11);
        height.to(SWIMS + RISES + hops + 0.07 * Math.sin(age * 0.13), 0.085, 0.33);
        pitch.to(STEEP + nods, 0.09, 0.36);
        arch.to(NECK + nods * 0.5, 0.09, 0.36);
        roll.to(mood == Mood.GLAD ? 0.2 * Math.sin(age * 0.26) : 0, 0.1, 0.42);
        effort += ((mood == Mood.GLAD ? 1.7 : 1.1) - effort) * 0.12;
    }

    private Turn fly() {
        flight++;
        double part = Math.min(1, flight / (double) length);
        double before = height.at;
        double wayX = toX - fromX;
        double wayZ = toZ - fromZ;
        double wide = Math.hypot(wayX, wayZ);
        x = fromX + wayX * part;
        z = fromZ + wayZ * part;
        double down = SWIMS - 0.4;
        height.at = fromY + (down - fromY) * part + high * 4 * part * (1 - part);
        if (wide > 1) {
            heading += around(Math.atan2(wayX, wayZ)) * Math.min(1, 0.2 + part);
        }
        double steep = Math.atan2(height.at - before, Math.max(0.05, wide / length));
        double over = Math.clamp((part - 0.08) / 0.84, 0, 1);
        double turned = flips * Math.PI * 2 * over * over * (3 - 2 * over);
        // Nose first out of the water, and nose first into it.
        double ease = Math.min(1, 0.3 + part * 4);
        pitch.at += around(steep + turned, pitch.at) * ease;
        arch.at += ((flips == 0 ? 0.52 : -0.75) * Math.sin(Math.PI * part) - arch.at) * 0.5;
        roll.at += (0 - roll.at) * 0.3;
        beat += 0.5;
        effort += (1.3 - effort) * 0.3;
        Turn turn = Turn.NOTHING;
        if (before < Beast.SURFACE && height.at >= Beast.SURFACE) {
            turn = Turn.OUT;
        } else if (part > 0.5 && before >= Beast.SURFACE && height.at < Beast.SURFACE) {
            turn = Turn.IN;
        }
        if (part >= 1) {
            flight = 0;
            // It goes on under the water with what it has left.
            height.by = Math.max(-0.34, (height.at - before) * 0.7);
            pitch.at = Math.IEEEremainder(pitch.at, Math.PI * 2);
            pitch.by = 0;
            arch.by = 0;
            roll.by = 0;
            spin = 0;
            pace = Math.clamp(wide / length, 0.12, 0.45);
        }
        return turn;
    }

    private static double around(double towards, double from) {
        return Math.IEEEremainder(towards - from, Math.PI * 2);
    }

    /** Which way its neck points, up and down. */
    private double neck() {
        return pitch.at - arch.at;
    }

    double headX() {
        return x + Math.sin(heading) * Math.cos(neck()) * HEAD;
    }

    double headZ() {
        return z + Math.cos(heading) * Math.cos(neck()) * HEAD;
    }

    double headY() {
        return height.at + Math.sin(neck()) * HEAD + 0.08;
    }

    Mood mood() {
        return mood;
    }

    Pose pose() {
        return new Pose(
                new GiantRig.Pose(x, height.at, z, heading, pitch.at, roll.at, arch.at, beat, effort),
                turn.at,
                nod.at,
                tilt.at);
    }
}
