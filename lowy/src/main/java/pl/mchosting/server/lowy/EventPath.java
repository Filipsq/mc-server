package pl.mchosting.server.lowy;

import java.util.random.RandomGenerator;

/**
 * Where the animals of a {@link ZoneEvent} are at every tick of it. It all follows from a seed, so before an event one
 * can look for a seed whose ways go round the trees and houses of the zone ({@link #clearest}).
 */
final class EventPath {

    /** A place on map 0 and the way the animal looks there. */
    record Pose(double x, double y, double z, float yaw) {}

    /** True where something solid stands on map 0. */
    interface Obstacles {
        boolean at(int x, int y, int z);
    }

    /** By this tick every event is over. */
    static final int TICKS = 760;

    /** The animals keep to the valley in the middle and off both gates. */
    static final int SIDE = 16;

    private static final double NEAR = 6;
    private static final double FAR = 80;
    /** Looking back at the hunters, who come from the stand. */
    private static final float AT_HUNTERS = 180;

    /** A burrow or a portal opens so many ticks before its animal comes out. */
    private static final int OPENING = 20;

    /** Parts of the course. */
    private static final int PARTS = 160;

    /** The animals on threads come down one after another, and again and again. */
    private static final int DANGLE_AFTER = 22;

    private static final int DANGLE_EVERY = 195;

    /** Out of its burrow an animal still stands so deep in it, for its size. */
    private static final double IN_BURROW = .12;

    private static final int TRIES = 8;
    private static final int PLACES = 8;
    private static final int LOOK_EVERY = 6;

    private final ZoneEvent event;
    private final Zone zone;
    private final Noise dice;
    /** The way that packs and caravans take, as points {x, 0, z} equally far from one another. */
    private final double[][] course;
    /** Where the animals that do not wander have their place, from the first time somebody asks. */
    private final double[][] homes;

    EventPath(ZoneEvent event, long seed) {
        this.event = event;
        this.zone = event.zone();
        this.dice = new Noise(seed);
        this.course = evenly(course());
        this.homes = new double[event.animals()][];
    }

    /** The best of a few random ways: the one with the fewest things standing in it. */
    static EventPath clearest(ZoneEvent event, RandomGenerator random, Obstacles obstacles) {
        EventPath best = null;
        int fewest = Integer.MAX_VALUE;
        for (int i = 0; i < TRIES && fewest > 0; i++) {
            EventPath path = new EventPath(event, random.nextLong());
            int bumps = path.bumps(obstacles);
            if (bumps < fewest) {
                fewest = bumps;
                best = path;
            }
        }
        return best;
    }

    /** How often an animal would walk through something. */
    int bumps(Obstacles obstacles) {
        int bumps = 0;
        for (int animal = 0; animal < event.animals(); animal++) {
            for (int tick = 0; tick < TICKS; tick += LOOK_EVERY) {
                Pose pose = at(animal, tick);
                if (pose == null || pose.y() > Layout.FIELD_Y + LandCanvas.OPEN_TO || over(pose) < -.2) continue;
                int x = (int) Math.floor(pose.x());
                int y = (int) Math.floor(pose.y() + .6);
                int z = (int) Math.floor(pose.z());
                if (obstacles.at(x, y, z) || obstacles.at(x, y + 1, z)) bumps++;
            }
        }
        return bumps;
    }

    /** How high over the ground a pose is: below zero while the animal is still partly in it. */
    double over(Pose pose) {
        return pose.y() - Layout.FIELD_Y - ground(pose.x() - .5, pose.z() - .5 - Layout.zoneStartZ(zone));
    }

    /** Where the animal is at a tick after the start of the event, or null while it is not there. */
    Pose at(int animal, int tick) {
        double[] now = place(animal, tick);
        if (now == null) return null;
        float yaw = AT_HUNTERS;
        if (now.length > 3) {
            yaw += (float) now[3];
        } else {
            double[] next = place(animal, tick + 1);
            double[] from = next == null ? place(animal, tick - 1) : now;
            double[] to = next == null ? now : next;
            if (from != null && Math.hypot(to[0] - from[0], to[2] - from[2]) > .004) {
                yaw = (float) Math.toDegrees(Math.atan2(from[0] - to[0], to[2] - from[2]));
            }
        }
        return pose(new double[] {Math.clamp(now[0], -SIDE, SIDE), now[1], now[2]}, yaw);
    }

    /** From the numbers of a zone, where whole ones are the middles of blocks, to a place on map 0. */
    private Pose pose(double[] at, float yaw) {
        return new Pose(.5 + at[0], Layout.FIELD_Y + at[1], Layout.zoneStartZ(zone) + .5 + at[2], yaw);
    }

    // ---- the ways ----

    /** {x, height over the floor block, z from the gate}, and for animals that stand still how far they turn. */
    private double[] place(int animal, double tick) {
        return switch (event.move()) {
            case RUN -> onCourse(animal, tick - animal * 16, 600, animal == 0 ? 0 : 1.6, 0, 0);
            case BOUNCE -> onCourse(animal, tick - animal * 13, 640, animal == 0 ? 0 : 1.5, animal == 0 ? 6 : 3.6, 26);
            case HERD -> inPack(animal, tick, 6, 292, 320);
            case CHARGE -> inPack(animal, tick, 4, 214, 175);
            case CARAVAN -> onCourse(animal, tick - animal * 32, 510, 0, 0, 0);
            case FLOCK -> flying(animal, tick);
            case DROP -> falling(animal, tick - animal * 38);
            case LEAP -> leaping(animal, tick - animal * 17);
            case PEEK -> peeking(animal, tick - OPENING - 75 * roll(animal, 1));
            case PORTAL -> strolling(animal, tick - OPENING - animal * 24);
            case THREAD -> dangling(animal, tick - animal * DANGLE_AFTER);
            case RISE -> standing(animal, tick - animal * 110);
            case SOULS -> rising(animal, tick - animal * 38);
            case BLINK -> blinking(animal, tick - animal * 17);
        };
    }

    /** From 0 to 1, always the same for the same animal and question. */
    private double roll(int animal, int what) {
        return dice.grain(animal, what, 0);
    }

    private double roll(int animal, int what, double from, double to) {
        return Noise.mix(from, to, roll(animal, what));
    }

    /** From the far end to the gate, winding; and back again for those who run there and back. */
    private double[][] course() {
        boolean back = event.move() == ZoneEvent.Move.RUN || event.move() == ZoneEvent.Move.BOUNCE;
        int legs = 6;
        double wide = event.move() == ZoneEvent.Move.CHARGE ? 3 : 5;
        double[][] way = new double[back ? 2 * legs + 1 : legs + 1][];
        for (int i = 0; i < way.length; i++) {
            double along = (double) Math.min(i, 2 * legs - i) / legs;
            // The way back swings to the other side, so the turn before the gate is wide.
            int side = i % 2 == 0 ^ i > legs ? 1 : -1;
            way[i] = new double[] {side * wide * roll(i, 50, .3, 1), 0, Noise.mix(FAR, NEAR, along)};
        }
        return way;
    }

    /** Along the course in {@code ticks} ticks, {@code aside} blocks next to it, with bounces if they have a height. */
    private double[] onCourse(int animal, double tick, double ticks, double aside, double bounce, double every) {
        if (tick < 0 || tick > ticks) return null;
        double[] at = beside(tick / ticks, animal % 2 == 0 ? aside : -aside);
        double u = every == 0 ? 0 : tick / every - Math.floor(tick / every);
        return new double[] {at[0], ground(at[0], at[2]) + bounce * 4 * u * (1 - u), at[2]};
    }

    /** In packs one after another, each in a loose bunch behind its first animal. */
    private double[] inPack(int animal, double tick, int size, double ticks, double every) {
        int pack = animal / size;
        int place = animal % size;
        double since = tick - pack * every - (place + 1) / 2 * 9 - roll(animal, 2) * 6;
        if (since < 0 || since > ticks) return null;
        double aside =
                place == 0 ? 0 : (place % 2 == 0 ? 1 : -1) * (.9 + (place + 1) / 2 * 1.05) + roll(animal, 3) - .5;
        double[] at = beside(since / ticks, aside);
        double side = pack % 2 == 0 ? at[0] : -at[0];
        double gallop = .28 * Math.abs(Math.sin(since * .32 + animal));
        return new double[] {side, ground(side, at[2]) + gallop, at[2]};
    }

    /** Points equally far from one another on a smooth line through all of {@code way}. */
    private static double[][] evenly(double[][] way) {
        int fine = 10 * PARTS;
        double[] walked = new double[fine + 1];
        double[] last = way[0];
        for (int i = 1; i <= fine; i++) {
            double[] at = LandCanvas.along(way, (double) i / fine);
            walked[i] = walked[i - 1] + Math.hypot(at[0] - last[0], at[2] - last[2]);
            last = at;
        }
        double[][] points = new double[PARTS + 1][];
        int i = 0;
        for (int part = 0; part <= PARTS; part++) {
            while (i < fine && walked[i] < walked[fine] * part / PARTS) i++;
            points[part] = LandCanvas.along(way, (double) i / fine);
        }
        return points;
    }

    /** A point next to the course at {@code t} (0 to 1) of it. */
    private double[] beside(double t, double aside) {
        double[] at = on(t);
        double[] next = on(t + .02);
        double[] last = on(t - .02);
        double dx = next[0] - last[0];
        double dz = next[2] - last[2];
        double length = Math.max(1e-6, Math.hypot(dx, dz));
        return new double[] {at[0] + dz / length * aside, 0, at[2] - dx / length * aside};
    }

    private double[] on(double t) {
        double at = Math.clamp(t, 0, 1) * PARTS;
        int i = Math.min(PARTS - 1, (int) at);
        return new double[] {
            Noise.mix(course[i][0], course[i + 1][0], at - i), 0, Noise.mix(course[i][2], course[i + 1][2], at - i)
        };
    }

    /** Round the zone in a long loop, everyone a little behind and outside of the one before. */
    private double[] flying(int animal, double tick) {
        int row = (animal + 1) / 2;
        double since = tick - row * 7;
        if (since < 0 || since > 680) return null;
        double angle = Math.TAU * since / 460;
        double aside = (animal % 2 == 0 ? 1 : -1) * row * 1.6;
        return new double[] {
            (7.5 + aside) * Math.sin(angle),
            9 + 1.8 * Math.sin(since * .023 + animal * .3),
            42 + (30 + aside) * Math.cos(angle)
        };
    }

    private double[] falling(int animal, double age) {
        double fall = 260;
        if (age < 0 || age > fall + 40) return null;
        double u = Math.min(1, age / fall);
        double x = roll(animal, 4, -10, 10) + (1 - u) * roll(animal, 5, -5, 5) + .7 * Math.sin(age * .06) * (1 - u);
        double z = roll(animal, 6, 9, 76) + (1 - u) * roll(animal, 7, -4, 4);
        return new double[] {x, Noise.mix(LandCanvas.CEILING - 4, ground(x, z), u), z, 25 * Math.sin(age * .03 + animal)
        };
    }

    private double[] leaping(int animal, double tick) {
        double every = 160;
        double jump = 80;
        int turn = (int) Math.floor(tick / every);
        double age = tick - turn * every - 14;
        if (tick < 0 || turn > 3 || age > jump + 12) return null;
        double u = Math.clamp(age / jump, 0, 1);
        int side = (animal + turn) % 2 == 0 ? 1 : -1;
        double fromX = side * roll(animal, 10 + turn, 12.5, 14.5);
        double toX = -side * roll(animal, 20 + turn, 12.5, 14.5);
        double fromZ = roll(animal, 30 + turn, 10, 74);
        double toZ = Math.clamp(fromZ + roll(animal, 40 + turn, -7, 7), 8, 78);
        double x = Noise.mix(fromX, toX, u);
        double z = Noise.mix(fromZ, toZ, u);
        double height = Noise.mix(ground(fromX, fromZ), ground(toX, toZ), u) + 7.5 * 4 * u * (1 - u);
        // Crouched before the jump and after it, looking the way it goes.
        return u > 0 && u < 1 ? new double[] {x, height, z} : new double[] {x, height, z, side > 0 ? -90 : 90};
    }

    /** The burrow or the portal of an animal, looking at the hunters: they are spread along the zone. */
    Pose home(int animal) {
        double[] at = homeOf(animal);
        // A portal stands at the side of the valley, turned half to its middle and half to the hunters.
        float yaw = AT_HUNTERS + (event.move() == ZoneEvent.Move.PORTAL ? (float) (-45 * Math.signum(at[0])) : 0);
        return pose(at, yaw);
    }

    /** When the burrow or the portal of an animal opens. */
    int opens(int animal) {
        return event.move() == ZoneEvent.Move.PORTAL ? animal * 24 : 0;
    }

    private double[] homeOf(int animal) {
        if (homes[animal] == null) {
            double strip = 66.0 / event.animals();
            double from = 10 + strip * animal;
            boolean portal = event.move() == ZoneEvent.Move.PORTAL;
            int side = animal % 2 == 0 ? 1 : -1;
            homes[animal] = portal
                    ? flattest(animal, side * 9.5, 1.5, from + strip / 2, strip * .4, 2)
                    : flattest(animal, 0, 10, from + strip / 2, strip * .4, 1);
        }
        return homes[animal];
    }

    /**
     * The flattest of a few places around {@code x, z}, at most {@code wide} and {@code far} away: what stands still
     * should not hang over an edge. It looks at {@code reach} blocks on every side.
     */
    private double[] flattest(int animal, double x, double wide, double z, double far, int reach) {
        double[] best = null;
        int flattest = Integer.MAX_VALUE;
        for (int i = 0; i < PLACES && flattest > 0; i++) {
            int blockX = (int) Math.round(x + roll(animal, 60 + 2 * i, -wide, wide));
            int blockZ = (int) Math.round(z + roll(animal, 61 + 2 * i, -far, far));
            int low = Integer.MAX_VALUE;
            int high = Integer.MIN_VALUE;
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    int top = top(blockX + dx, blockZ + dz);
                    low = Math.min(low, top);
                    high = Math.max(high, top);
                }
            }
            if (high - low < flattest) {
                flattest = high - low;
                best = new double[] {blockX, ground(blockX, blockZ), blockZ};
            }
        }
        return best;
    }

    private double[] peeking(int animal, double tick) {
        double every = 135;
        int turn = (int) Math.floor(tick / every);
        double age = tick - turn * every;
        if (tick < 0 || turn > 4 || age > 78) return null;
        double out = Noise.rise(age, 0, 9) - Noise.rise(age, 68, 78);
        double[] at = homeOf(animal);
        double deep = event.scale(animal) * Noise.mix(.75, IN_BURROW, out);
        return new double[] {at[0], at[1] - deep, at[2], 40 * Math.sin(age * .07 + animal)};
    }

    private double[] strolling(int animal, double tick) {
        double every = 205;
        int turn = (int) Math.floor(tick / every);
        double age = tick - turn * every;
        if (tick < 0 || turn > 2 || age > 156) return null;
        double[] at = homeOf(animal);
        double out = Noise.rise(age, 0, 52) - Noise.rise(age, 104, 156);
        double x = at[0] - Math.signum(at[0]) * 5 * out;
        double[] place = {x, ground(x, at[2]), at[2]};
        return age > 52 && age < 104 ? new double[] {place[0], place[1], place[2], 0} : place;
    }

    private double[] dangling(int animal, double tick) {
        int turn = (int) Math.floor(tick / DANGLE_EVERY);
        double age = tick - turn * DANGLE_EVERY;
        if (tick < 0 || turn > 2 || age > 180) return null;
        double down = Noise.rise(age, 0, 65) - Noise.rise(age, 125, 180);
        double swing = down * 1.6 * Math.sin(age * .055 + animal);
        double low = roll(animal, 30 + turn, 6.5, 10);
        double[] thread = threadOf(animal, turn);
        return new double[] {
            thread[0] + swing, Noise.mix(LandCanvas.CEILING - 6, low, down), thread[2], 30 * Math.sin(age * .05)
        };
    }

    /** Where the thread hangs from the roof on which an animal comes down at this tick. */
    Pose thread(int animal, int tick) {
        double[] at = threadOf(animal, (int) Math.floor((tick - DANGLE_AFTER * animal) / (double) DANGLE_EVERY));
        return pose(at, AT_HUNTERS);
    }

    private double[] threadOf(int animal, int turn) {
        return new double[] {roll(animal, 10 + turn, -9, 9), LandCanvas.CEILING, roll(animal, 20 + turn, 9, 76)};
    }

    private double[] standing(int animal, double age) {
        if (age < 0 || age > (animal == 0 ? 600 : 480)) return null;
        if (homes[animal] == null) {
            homes[animal] = flattest(
                    animal, new double[] {0, -8, 8}[animal % 3], 3, new double[] {42, 25, 60}[animal % 3], 5, 1);
        }
        double[] at = homes[animal];
        return new double[] {at[0], at[1], at[2], 0};
    }

    private double[] rising(int animal, double age) {
        if (age < 0 || age > 250) return null;
        double turn = age * .045 + animal * 2.4;
        double x = roll(animal, 4, -8.5, 8.5);
        double z = roll(animal, 5, 9, 76);
        double height = ground(x, z) - 1.5 + age * .095;
        return new double[] {x + 2.2 * Math.cos(turn), height, z + 2.2 * Math.sin(turn)};
    }

    private double[] blinking(int animal, double tick) {
        double every = 74;
        int turn = (int) Math.floor(tick / every);
        double age = tick - turn * every;
        if (tick < 0 || turn > 8 || age > 60) return null;
        double x = roll(animal, 10 + turn, -10, 10);
        double z = roll(animal, 30 + turn, 9, 76);
        return new double[] {x, ground(x, z), z, 0};
    }

    /** Height at which one stands at a place of the zone, smooth between the blocks. */
    private double ground(double x, double z) {
        double u = x - Math.floor(x);
        double v = z - Math.floor(z);
        int blockX = (int) Math.floor(x);
        int blockZ = (int) Math.floor(z);
        double here = Noise.mix(top(blockX, blockZ), top(blockX + 1, blockZ), u);
        double beyond = Noise.mix(top(blockX, blockZ + 1), top(blockX + 1, blockZ + 1), u);
        return Math.max(0, Noise.mix(here, beyond, v)) + 1;
    }

    private int top(int x, int z) {
        return Lands.groundY(zone, x, Layout.zoneStartZ(zone) + z) - Layout.FIELD_Y;
    }
}
