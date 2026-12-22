package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Numbers that make a shot feel strong ("juice"): the push back on the shooter, sparks sprayed in
 * the direction of the hit, the animal's squash on impact and the coin number that pops out of a
 * catch. No Bukkit here; {@link HuntGame} turns these into particles, sounds and displays.
 */
final class ShotFeel {

    /** Ticks of the squash after a hit, see {@link #squash(int)}. */
    static final int SQUASH_TICKS = 4;

    /** Ticks the hunter's view shakes after the blow of an attack; in the last one it is still again. */
    static final int SHAKE_TICKS = 5;

    /** How far the blow knocks the view aside at first, in blocks. */
    private static final double SHAKE = .28;

    /** Ticks the coin number stays above a catch. */
    static final int POPUP_TICKS = 30;

    private static final double[] SQUASH = {1.4, 1.22, 1.08, 1.0};

    private ShotFeel() {}

    /**
     * How hard a shot pushes the shooter back (blocks per tick). Guns and tridents kick more than
     * bows; stronger weapons a little more.
     */
    static double recoil(Weapon weapon) {
        double base = switch (weapon.kind()) {
            case BOW -> 0.10;
            case CROSSBOW -> 0.16;
            case THROWN -> 0.20;
            case GUN -> 0.24;
        };
        return base + Math.min(0.10, weapon.ordinal() * 0.004);
    }

    /** A sound pitch around {@code pitch}, up to 10% higher or lower, so repeats never sound the same. */
    static float vary(float pitch, RandomGenerator random) {
        return (float) (pitch * (0.9 + random.nextDouble() * 0.2));
    }

    /**
     * Speeds of sparks sprayed from a hit, going on in the direction the shot flew: within a cone
     * of {@code spread} around {@code direction}, each a bit faster or slower.
     */
    static List<Point> spray(Point direction, int count, double spread, double speed, RandomGenerator random) {
        Point forward = normalize(direction);
        List<Point> sparks = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            Point jitter = new Point(
                    (random.nextDouble() * 2 - 1) * spread,
                    (random.nextDouble() * 2 - 1) * spread,
                    (random.nextDouble() * 2 - 1) * spread);
            Point spark =
                    normalize(new Point(forward.x() + jitter.x(), forward.y() + jitter.y(), forward.z() + jitter.z()));
            double scale = speed * (0.6 + random.nextDouble() * 0.8);
            sparks.add(new Point(spark.x() * scale, spark.y() * scale, spark.z() * scale));
        }
        return sparks;
    }

    /**
     * Points every {@code step} blocks from {@code from} (excluded) to {@code to} (included), so a
     * fast arrow leaves a solid trail instead of dots.
     */
    static List<Point> between(Point from, Point to, double step) {
        double dx = to.x() - from.x();
        double dy = to.y() - from.y();
        double dz = to.z() - from.z();
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        int parts = Math.max(1, Math.min(12, (int) Math.ceil(length / step)));
        List<Point> points = new ArrayList<>(parts);
        for (int i = 1; i <= parts; i++) {
            double t = (double) i / parts;
            points.add(new Point(from.x() + dx * t, from.y() + dy * t, from.z() + dz * t));
        }
        return points;
    }

    /** Size of a hit animal against its normal size, {@code age} ticks after the hit: puffs up, settles. */
    static double squash(int age) {
        if (age < 0 || age >= SQUASH.length) {
            return 1.0;
        }
        return SQUASH[age];
    }

    /** How far aside the hunter's view is {@code since} ticks after the blow. */
    static Point shake(int since, RandomGenerator random) {
        if (since < 0 || since >= SHAKE_TICKS) {
            return new Point(0, 0, 0);
        }
        double wide = SHAKE * Math.exp(-since / 2.0);
        double angle = random.nextDouble() * 2 * Math.PI;
        return new Point(Math.cos(angle) * wide, (since % 2 == 0 ? 1 : -1) * wide, Math.sin(angle) * wide);
    }

    /** Size of the coin number: bigger for rarer catches, like a critical hit. */
    static float popupScale(Rarity rarity) {
        return (float) Math.min(3.0, 1.2 + rarity.ordinal() * 0.3);
    }

    /**
     * Height of the coin number above its start, {@code age} ticks after it appeared: jumps up
     * fast, then floats.
     */
    static double popupRise(int age) {
        double t = Math.min(1.0, Math.max(0, age) / (double) POPUP_TICKS);
        return 1.2 * (1 - Math.pow(1 - t, 3));
    }

    private static Point normalize(Point point) {
        double length = Math.sqrt(point.x() * point.x() + point.y() * point.y() + point.z() * point.z());
        if (length < 1e-9) {
            return new Point(0, 0, 1);
        }
        return new Point(point.x() / length, point.y() / length, point.z() / length);
    }
}
