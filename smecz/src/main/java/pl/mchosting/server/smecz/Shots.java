package pl.mchosting.server.smecz;

/**
 * Turns a click into the ball's new velocity. Players aim with their eyes: the ball goes to the
 * spot on the floor they look at, so aiming is a skill but never a fight with physics.
 */
final class Shots {

    /** A player looking at the sky aims this far ahead. */
    static final double FAR_AIM = 18;
    /** Farther spots on the floor are pulled in to this distance. */
    static final double MAX_AIM = 32;
    /** A set lands at most this far from where it was played. */
    static final double MAX_SET = 8;

    static final int SERVE_TICKS = 42;
    static final int FAST_SERVE_TICKS = 30;
    static final int SET_TICKS = 46;
    static final int DIG_TICKS = 50;
    private static final int LONGEST_ARC = 120;
    /** An attack always lands at least this far behind the net. */
    static final double MIN_OVER = 3;

    /** A shot: the ball's new velocity, where it is aimed and the gravity it flies with. */
    record Shot(ShotKind kind, Vec3 velocity, Vec3 target, double gravity) {

        Shot(ShotKind kind, Vec3 velocity, Vec3 target) {
            this(kind, velocity, target, BallPhysics.GRAVITY);
        }
    }

    private Shots() {}

    /** The spot on the floor (at ball height) a player looking along {@code look} from {@code eye} aims at. */
    static Vec3 aim(Vec3 eye, Vec3 look) {
        Vec3 flat = new Vec3(look.x(), 0, look.z());
        double flatLength = flat.horizontalLength();
        if (flatLength < 1e-6) {
            // Looking straight up or down: aim right under the player.
            return new Vec3(eye.x(), Court.BALL_RADIUS, eye.z());
        }
        double distance;
        if (look.y() < -0.02) {
            double t = (eye.y() - Court.BALL_RADIUS) / -look.y();
            distance = Math.min(t * flatLength, MAX_AIM);
        } else {
            distance = FAR_AIM;
        }
        Vec3 dir = flat.times(1 / flatLength);
        return new Vec3(eye.x() + dir.x() * distance, Court.BALL_RADIUS, eye.z() + dir.z() * distance);
    }

    /** A serve from {@code ball} towards {@code target}, always high enough to pass the net. */
    static Shot serve(Vec3 ball, Vec3 target, boolean fast) {
        int ticks = fast ? FAST_SERVE_TICKS : SERVE_TICKS;
        return new Shot(fast ? ShotKind.FAST_SERVE : ShotKind.SERVE, arcOverNet(ball, target, ticks), target);
    }

    /** A normal hit: an arc whose height grows with the distance, over the net if it has to cross. */
    static Shot hit(Vec3 ball, Vec3 target) {
        double distance = ball.horizontalDistance(target);
        int ticks = Math.clamp(Math.round(distance * 1.2), 18, 48);
        return new Shot(ShotKind.HIT, arcOverNet(ball, target, ticks), target);
    }

    /**
     * A spike: fast and steep. If the straight line would hit the net it is slowed down into a
     * flatter, slower arc that just passes, so a good jump near the net is what makes it fast.
     */
    static Shot spike(Vec3 ball, Vec3 target) {
        double distance = ball.horizontalDistance(target);
        // Slow enough that the other team can still reach the marked spot.
        int ticks = Math.clamp(Math.round(distance / 1.0), 10, 22);
        return new Shot(ShotKind.SPIKE, arcOverNet(ball, target, ticks), target);
    }

    /** A set: up high and soft, at most {@link #MAX_SET} blocks away in the look direction. */
    static Shot set(Vec3 ball, Vec3 target) {
        Vec3 flat = new Vec3(target.x() - ball.x(), 0, target.z() - ball.z());
        double distance = flat.horizontalLength();
        Vec3 spot = target;
        if (distance > MAX_SET) {
            Vec3 cut = flat.times(MAX_SET / distance);
            spot = new Vec3(ball.x() + cut.x(), Court.BALL_RADIUS, ball.z() + cut.z());
        }
        return new Shot(
                ShotKind.SET,
                arcOverNet(ball, spot, SET_TICKS, BallPhysics.SET_GRAVITY),
                spot,
                BallPhysics.SET_GRAVITY);
    }

    /**
     * A block at the net by a player of {@code team}: the ball drops fast into the other half, a
     * little behind the net. Starts just on the other side of the net, so it never hits the net.
     */
    static Shot block(Vec3 ball, int team) {
        double other = -Court.direction(team);
        Vec3 start = new Vec3(ball.x(), Math.max(ball.y(), Court.NET_TOP + 0.5), other * 0.5);
        Vec3 spot = new Vec3(
                Math.clamp(ball.x(), -Court.HALF_WIDTH + 0.5, Court.HALF_WIDTH - 0.5), Court.BALL_RADIUS, other * 3.5);
        return new Shot(ShotKind.BLOCK, BallPhysics.velocityFor(start, spot, 10), spot);
    }

    /** Where a block starts: the ball moved just over the net, to the blocked team's side. */
    static Vec3 blockStart(Vec3 ball, int team) {
        return new Vec3(ball.x(), Math.max(ball.y(), Court.NET_TOP + 0.5), -Court.direction(team) * 0.5);
    }

    /**
     * A dive save: the ball goes up high and slow, like a set, towards the middle of the own half
     * near the net, so a teammate (or the same player, after getting up) can attack it.
     */
    static Shot dig(Vec3 ball, int team) {
        Vec3 spot = new Vec3(ball.x() * 0.4, Court.BALL_RADIUS, Court.direction(team) * 4);
        return new Shot(
                ShotKind.DIG,
                BallPhysics.velocityFor(ball, spot, DIG_TICKS, BallPhysics.SET_GRAVITY),
                spot,
                BallPhysics.SET_GRAVITY);
    }

    /**
     * An attack of {@code team} always goes over: a spot on the own side (a player standing far
     * behind the court looks at the floor near them) is moved into the other half, keeping x.
     */
    static Vec3 overTheNet(Vec3 target, int team) {
        double other = -Court.direction(team);
        double depth = target.z() * other;
        if (depth >= MIN_OVER) {
            return target;
        }
        return new Vec3(target.x(), target.y(), other * MIN_OVER);
    }

    /** Ticks the ball stands still after a shot, so a strong hit feels strong. */
    static int hitStop(ShotKind kind) {
        return switch (kind) {
            case SPIKE -> 7;
            case FAST_SERVE -> 5;
            case HIT, SERVE, BLOCK -> 3;
            case SET, DIG -> 0;
        };
    }

    /**
     * The velocity to reach {@code target} in {@code ticks}, or in more ticks (a higher arc) if the
     * quicker one would hit the net. Shots that stay on one side are never changed.
     */
    static Vec3 arcOverNet(Vec3 from, Vec3 target, int ticks) {
        return arcOverNet(from, target, ticks, BallPhysics.GRAVITY);
    }

    static Vec3 arcOverNet(Vec3 from, Vec3 target, int ticks, double gravity) {
        Vec3 velocity = BallPhysics.velocityFor(from, target, ticks, gravity);
        if (Court.sideOf(from.z()) == Court.sideOf(target.z())) {
            return velocity;
        }
        for (int t = ticks; t <= LONGEST_ARC; t += 2) {
            velocity = BallPhysics.velocityFor(from, target, t, gravity);
            if (BallPhysics.clearsNet(from, velocity, gravity)) {
                return velocity;
            }
        }
        return velocity;
    }
}
