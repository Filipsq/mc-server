package pl.mchosting.server.smecz;

import java.util.Optional;

/**
 * How the ball flies, one server tick at a time: gravity, no air drag, a bounce back off the net and
 * off the side and end walls (not the sky), and a stop on the floor. The same steps predict where the ball will land, so the marker on the floor is
 * always right.
 */
final class BallPhysics {

    /** Blocks per tick squared. A 30-tick arc rises about 4.5 blocks above its chord. */
    static final double GRAVITY = 0.04;
    /** A set floats: lower gravity, so it hangs longer and players have time to jump for it. */
    static final double SET_GRAVITY = 0.022;
    /** A lob serve floats a little too, so there is time to run to it. */
    static final double SERVE_GRAVITY = 0.03;
    /** Longest flight followed when predicting the landing; real shots land far sooner. */
    static final int MAX_TICKS = 400;
    /** Speed the ball keeps when it bounces off a wall. */
    static final double WALL_BOUNCE = 0.75;
    /** Where the ball's centre turns at the side walls and the end walls. */
    static final double WALL_X = CourtPlan.WALL_X - 0.5 - Court.BALL_RADIUS;

    static final double WALL_Z = CourtPlan.WALL_Z - 0.5 - Court.BALL_RADIUS;

    enum Event {
        NONE,
        /** The ball hit the net and dropped back on the side it came from. */
        NET,
        /** The ball bounced off a side or end wall and stays in play. */
        WALL,
        /** The ball reached the floor (in or out); its velocity is zero now. */
        LANDED
    }

    record Step(Vec3 position, Vec3 velocity, Event event) {}

    private BallPhysics() {}

    static Step step(Vec3 position, Vec3 velocity) {
        return step(position, velocity, GRAVITY);
    }

    static Step step(Vec3 position, Vec3 velocity, double gravity) {
        Vec3 v = new Vec3(velocity.x(), velocity.y() - gravity, velocity.z());
        Vec3 next = position.plus(v);
        if (crossesNet(position, next)) {
            double t = position.z() / (position.z() - next.z());
            double y = position.y() + (next.y() - position.y()) * t;
            double x = position.x() + (next.x() - position.x()) * t;
            if (y < Court.NET_TOP + Court.BALL_RADIUS && Math.abs(x) <= Court.NET_HALF_SPAN) {
                double side = Math.signum(position.z());
                Vec3 back = new Vec3(x, Math.max(y, Court.BALL_RADIUS), side * Court.BALL_RADIUS);
                Vec3 bounce = new Vec3(v.x() * 0.4, Math.min(v.y(), 0) * 0.5, -v.z() * 0.25);
                return new Step(back, bounce, Event.NET);
            }
        }
        if (next.y() <= Court.BALL_RADIUS) {
            double t = v.y() == 0 ? 1 : (position.y() - Court.BALL_RADIUS) / -v.y();
            t = Math.clamp(t, 0, 1);
            Vec3 floor = new Vec3(position.x() + v.x() * t, Court.BALL_RADIUS, position.z() + v.z() * t);
            return new Step(floor, Vec3.ZERO, Event.LANDED);
        }
        if (Math.abs(next.x()) > WALL_X || Math.abs(next.z()) > WALL_Z) {
            double x = next.x();
            double z = next.z();
            double vx = v.x();
            double vz = v.z();
            if (Math.abs(x) > WALL_X) {
                x = Math.signum(x) * (2 * WALL_X - Math.abs(x));
                vx = -vx * WALL_BOUNCE;
            }
            if (Math.abs(z) > WALL_Z) {
                z = Math.signum(z) * (2 * WALL_Z - Math.abs(z));
                vz = -vz * WALL_BOUNCE;
            }
            return new Step(new Vec3(x, next.y(), z), new Vec3(vx, v.y(), vz), Event.WALL);
        }
        return new Step(next, v, Event.NONE);
    }

    private static boolean crossesNet(Vec3 from, Vec3 to) {
        return from.z() != 0 && Math.signum(from.z()) != Math.signum(to.z());
    }

    /**
     * Start velocity that takes the ball from {@code from} to {@code to} in exactly {@code ticks}
     * steps of {@link #step} (if nothing is in the way).
     */
    static Vec3 velocityFor(Vec3 from, Vec3 to, int ticks) {
        return velocityFor(from, to, ticks, GRAVITY);
    }

    static Vec3 velocityFor(Vec3 from, Vec3 to, int ticks, double gravity) {
        if (ticks < 1) {
            throw new IllegalArgumentException("ticks " + ticks);
        }
        double vx = (to.x() - from.x()) / ticks;
        double vz = (to.z() - from.z()) / ticks;
        double vy = (to.y() - from.y() + gravity * ticks * (ticks + 1) / 2.0) / ticks;
        return new Vec3(vx, vy, vz);
    }

    /** Where a flying ball will touch the floor, net bounces included. */
    static Optional<Vec3> landing(Vec3 position, Vec3 velocity) {
        return landing(position, velocity, GRAVITY);
    }

    static Optional<Vec3> landing(Vec3 position, Vec3 velocity, double gravity) {
        Vec3 p = position;
        Vec3 v = velocity;
        for (int i = 0; i < MAX_TICKS; i++) {
            Step step = step(p, v, gravity);
            if (step.event() == Event.LANDED) {
                return Optional.of(step.position());
            }
            p = step.position();
            v = step.velocity();
        }
        return Optional.empty();
    }

    /** Ticks until a flying ball touches the floor, or -1 if it does not land soon. */
    static int ticksToLand(Vec3 position, Vec3 velocity, double gravity) {
        Vec3 p = position;
        Vec3 v = velocity;
        for (int i = 1; i <= MAX_TICKS; i++) {
            Step step = step(p, v, gravity);
            if (step.event() == Event.LANDED) {
                return i;
            }
            p = step.position();
            v = step.velocity();
        }
        return -1;
    }

    /** True if the ball flies over the net without touching it (or never reaches the net). */
    static boolean clearsNet(Vec3 position, Vec3 velocity) {
        return clearsNet(position, velocity, GRAVITY);
    }

    static boolean clearsNet(Vec3 position, Vec3 velocity, double gravity) {
        Vec3 p = position;
        Vec3 v = velocity;
        for (int i = 0; i < MAX_TICKS; i++) {
            Step step = step(p, v, gravity);
            if (step.event() == Event.NET) {
                return false;
            }
            if (step.event() == Event.LANDED) {
                return true;
            }
            p = step.position();
            v = step.velocity();
        }
        return true;
    }

    /** Speed for the screen, in km/h (one block is one metre, 20 ticks a second). */
    static int kmh(Vec3 velocity) {
        return (int) Math.round(velocity.length() * 20 * 3.6);
    }
}
