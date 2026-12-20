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
    /** A set lands at most this far from where it was played (the whole own half). */
    static final double MAX_SET = 24;

    /** A lob serve: high and slow, it floats so the other team has time to run to it. */
    static final int SERVE_TICKS = 60;
    /** An aggressive serve: low and fast, straight ahead. */
    static final int FAST_SERVE_TICKS = 32;

    static final int SET_TICKS = 46;
    static final int DIG_TICKS = 50;
    private static final int LONGEST_ARC = 120;
    /** An attack always lands at least this far behind the net. */
    static final double MIN_OVER = 3;
    /** A set lands at least this far from the net, on the own side. */
    static final double NET_GAP = 1.5;
    /** How far one movement key moves the aimed spot. */
    static final double NUDGE = 3;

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

    /**
     * Where an attack or a serve of {@code team} goes when the player looks along {@code look}: the
     * spot on the floor they look at if it is in the other half, otherwise a spot in the other half in
     * the direction they look, deeper the higher they look (from just over the net when looking well
     * down to the end line when looking a little up). So a player can aim anywhere from anywhere.
     */
    static Vec3 aimAcross(Vec3 eye, Vec3 look, int team) {
        double other = -Court.direction(team);
        Vec3 onFloor = aim(eye, look);
        boolean lookingDown = look.y() < -0.02;
        if (lookingDown && onFloor.z() * other >= MIN_OVER && inReach(onFloor)) {
            return onFloor;
        }
        double pitch = Math.toDegrees(Math.asin(Math.clamp(look.y(), -1.0, 1.0)));
        double share = Math.clamp((pitch + 25) / 40, 0.0, 1.0);
        double depth = MIN_OVER + share * (Court.HALF_LENGTH - 1 - MIN_OVER);
        double targetZ = other * depth;
        double dz = targetZ - eye.z();
        double x;
        if (look.z() * other > 0.05) {
            // Along the look direction until the wanted depth.
            x = eye.x() + look.x() / look.z() * dz;
        } else {
            x = eye.x();
        }
        return new Vec3(Math.clamp(x, -Court.HALF_WIDTH - 1, Court.HALF_WIDTH + 1), Court.BALL_RADIUS, targetZ);
    }

    /** Looking this far down (degrees) serves just over the net. */
    static final double SERVE_SHORT_PITCH = -35;
    /** Looking straight ahead or higher serves to the end line. */
    static final double SERVE_LONG_PITCH = 0;

    /**
     * Where a serve of {@code team} goes: only the height of the look sets the depth, so it is easy
     * to steer from the serve line: looking higher serves farther, lower serves closer to the net
     * (from just over the net at {@link #SERVE_SHORT_PITCH} to the end line at
     * {@link #SERVE_LONG_PITCH}). Left and right follow the look direction.
     */
    static Vec3 aimServe(Vec3 eye, Vec3 look, int team) {
        double other = -Court.direction(team);
        double pitch = Math.toDegrees(Math.asin(Math.clamp(look.y(), -1.0, 1.0)));
        double share = Math.clamp((pitch - SERVE_SHORT_PITCH) / (SERVE_LONG_PITCH - SERVE_SHORT_PITCH), 0.0, 1.0);
        double depth = MIN_OVER + share * (Court.HALF_LENGTH - 1 - MIN_OVER);
        double targetZ = other * depth;
        double x = eye.x();
        if (look.z() * other > 0.05) {
            x += look.x() / look.z() * (targetZ - eye.z());
        }
        return new Vec3(Math.clamp(x, -Court.HALF_WIDTH + 0.5, Court.HALF_WIDTH - 0.5), Court.BALL_RADIUS, targetZ);
    }

    private static boolean inReach(Vec3 spot) {
        return Math.abs(spot.x()) <= Court.HALF_WIDTH + 1.5 && Math.abs(spot.z()) <= Court.HALF_LENGTH + 1.5;
    }

    /**
     * Where a set of {@code team} goes: the spot the player looks at, kept in the own half (a set
     * never crosses the net), so from the back of the court a player can set the ball up at the net.
     */
    static Vec3 aimOwn(Vec3 eye, Vec3 look, int team) {
        double own = Court.direction(team);
        Vec3 spot = aim(eye, look);
        double depth = Math.clamp(spot.z() * own, NET_GAP, Court.HALF_LENGTH - 1);
        double x = Math.clamp(spot.x(), -Court.HALF_WIDTH + 0.5, Court.HALF_WIDTH - 0.5);
        return new Vec3(x, Court.BALL_RADIUS, own * depth);
    }

    /**
     * Moves an aimed spot with the movement keys, relative to where the player looks: forward
     * pushes it farther, back pulls it closer, left and right move it sideways.
     */
    static Vec3 nudge(Vec3 spot, Vec3 look, boolean forward, boolean back, boolean left, boolean right) {
        Vec3 flat = new Vec3(look.x(), 0, look.z());
        double length = flat.horizontalLength();
        if (length < 1e-6) {
            return spot;
        }
        Vec3 ahead = flat.times(1 / length);
        // Minecraft: with yaw facing +z, the player's left is +x.
        Vec3 leftward = new Vec3(ahead.z(), 0, -ahead.x());
        double along = (forward ? NUDGE : 0) - (back ? NUDGE : 0);
        double side = (left ? NUDGE : 0) - (right ? NUDGE : 0);
        return spot.plus(ahead.times(along)).plus(leftward.times(side));
    }

    /** A serve from {@code ball} towards {@code target}, always high enough to pass the net. */
    static Shot serve(Vec3 ball, Vec3 target, boolean fast) {
        if (fast) {
            return new Shot(ShotKind.FAST_SERVE, arcOverNet(ball, target, FAST_SERVE_TICKS), target);
        }
        return new Shot(
                ShotKind.SERVE,
                arcOverNet(ball, target, SERVE_TICKS, BallPhysics.SERVE_GRAVITY),
                target,
                BallPhysics.SERVE_GRAVITY);
    }

    /** A normal hit: an arc whose height grows with the distance, over the net if it has to cross. */
    static Shot hit(Vec3 ball, Vec3 target) {
        return hit(ball, target, 1);
    }

    /** A hit that flies {@code speed} times faster (a long rally speeds the ball up). */
    static Shot hit(Vec3 ball, Vec3 target, double speed) {
        double distance = ball.horizontalDistance(target);
        int ticks = RallyPace.faster(Math.clamp(Math.round(distance * 1.2), 18, 48), speed);
        return new Shot(ShotKind.HIT, arcOverNet(ball, target, ticks), target);
    }

    /** A lob flies at least this long, so the other team always has time to get under it. */
    static final int LOB_TICKS = 38;

    /**
     * A lob: the ball sent straight back over the net with the team's first touch. High and slow
     * (it floats like a lob serve), so playing the ball in the team first, with a set and then an
     * attack, is always the stronger choice.
     */
    static Shot lob(Vec3 ball, Vec3 target) {
        double distance = ball.horizontalDistance(target);
        int ticks = Math.clamp(Math.round(distance * 2.0), LOB_TICKS, SERVE_TICKS);
        return new Shot(
                ShotKind.LOB,
                arcOverNet(ball, target, ticks, BallPhysics.SERVE_GRAVITY),
                target,
                BallPhysics.SERVE_GRAVITY);
    }

    /** A ball played from far to the side or from behind the back flies this much slower. */
    static final double WEAK_SPEED = 0.7;

    /**
     * A weak hit: the ball was far to the side of the player or behind their back, so it goes over
     * slower and higher than a clean hit and is never a spike.
     */
    static Shot weak(Vec3 ball, Vec3 target) {
        double distance = ball.horizontalDistance(target);
        int ticks = (int) Math.round(Math.clamp(Math.round(distance * 1.2), 18, 48) / WEAK_SPEED);
        return new Shot(ShotKind.HIT, arcOverNet(ball, target, ticks), target);
    }

    /**
     * A spike: fast and steep. If the straight line would hit the net it is slowed down into a
     * flatter, slower arc that just passes, so a good jump near the net is what makes it fast.
     */
    static Shot spike(Vec3 ball, Vec3 target) {
        return spike(ball, target, 1);
    }

    /** A spike that flies {@code speed} times faster (a long rally). */
    static Shot spike(Vec3 ball, Vec3 target, double speed) {
        double distance = ball.horizontalDistance(target);
        // Slow enough that the other team can still reach the marked spot.
        int ticks = RallyPace.faster(Math.clamp(Math.round(distance / 1.0), 10, 22), speed);
        return new Shot(ShotKind.SPIKE, arcOverNet(ball, target, ticks), target);
    }

    /**
     * A quick attack: the ball is hit at the net right after a teammate's set, before it gets
     * high, so it is flatter and quicker than a spike and comes before the block is ready.
     */
    static Shot quick(Vec3 ball, Vec3 target, double speed) {
        double distance = ball.horizontalDistance(target);
        int ticks = RallyPace.faster(Math.clamp(Math.round(distance / 1.3), 8, 16), speed);
        return new Shot(ShotKind.QUICK, arcOverNet(ball, target, ticks), target);
    }

    /**
     * A set: up high and soft to the aimed spot, at most {@link #MAX_SET} blocks away. Longer sets
     * fly a little longer, so they stay high and slow.
     */
    static Shot set(Vec3 ball, Vec3 target) {
        Vec3 flat = new Vec3(target.x() - ball.x(), 0, target.z() - ball.z());
        double distance = flat.horizontalLength();
        Vec3 spot = target;
        if (distance > MAX_SET) {
            Vec3 cut = flat.times(MAX_SET / distance);
            spot = new Vec3(ball.x() + cut.x(), Court.BALL_RADIUS, ball.z() + cut.z());
            distance = MAX_SET;
        }
        int ticks = (int) Math.round(SET_TICKS + distance * 0.8);
        return new Shot(
                ShotKind.SET, arcOverNet(ball, spot, ticks, BallPhysics.SET_GRAVITY), spot, BallPhysics.SET_GRAVITY);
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
            case QUICK -> 4;
            case FAST_SERVE -> 5;
            case HIT, SERVE, BLOCK -> 3;
            case LOB -> 2;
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
