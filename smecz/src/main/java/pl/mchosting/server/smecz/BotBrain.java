package pl.mchosting.server.smecz;

import java.util.random.RandomGenerator;

/**
 * The training bot: runs to where the ball will land and plays it back. It is a little slower than
 * a player and sometimes misses, so it can be beaten, and it often sets itself before attacking, so
 * the player sees the whole set-and-spike pattern.
 */
final class BotBrain {

    /** Blocks per tick; a sprinting player makes about 0.28. */
    static final double SPEED = 0.32;
    /** How far from its chest the bot reaches the ball. */
    static final double REACH = 3.5;

    static final double CHEST = 1.3;
    /** Chance to miss a ball it could reach, decided once per ball. */
    static final double MISS_CHANCE = 0.12;
    /** How often the bot sets the ball to itself with its first touch instead of lobbing it back. */
    static final double SET_FIRST = 0.6;
    /** Ticks the bot waits with the ball before serving. */
    static final int SERVE_DELAY = 40;

    /** What the bot does this tick: where it walks and, if it plays the ball, how. */
    record Decision(Vec3 moveTo, Shots.Shot shot) {}

    private final int team;
    private final RandomGenerator random;
    private boolean missThisBall;
    private int lastBallId = -1;

    BotBrain(int team, RandomGenerator random) {
        this.team = team;
        this.random = random;
    }

    int team() {
        return team;
    }

    /** Where the bot waits between rallies and when the ball is on the other side. */
    Vec3 home() {
        return new Vec3(0, 0, Court.direction(team) * 5);
    }

    /**
     * @param ballId changes with every hit, so the bot decides once per ball whether it misses
     * @param ownTouches touches of the bot's team since the ball came over (0 when it did not touch)
     */
    Decision think(Vec3 bot, Vec3 ball, Vec3 landing, int ballId, int ownTouches) {
        if (ballId != lastBallId) {
            lastBallId = ballId;
            missThisBall = random.nextDouble() < MISS_CHANCE;
        }
        boolean comingHere = landing != null && Court.sideOf(landing.z()) == team;
        Vec3 target = comingHere ? landing.plus(new Vec3(0, 0, Court.direction(team) * 0.4)) : home();
        target = target.withY(0);
        Vec3 chest = bot.plus(new Vec3(0, CHEST, 0));
        boolean reachable = Court.sideOf(ball.z()) == team && ball.distance(chest) <= REACH;
        if (!reachable || missThisBall || ownTouches >= MatchRules.MAX_TOUCHES) {
            return new Decision(target, null);
        }
        return new Decision(target, play(ball, ownTouches));
    }

    private Shots.Shot play(Vec3 ball, int ownTouches) {
        if (ownTouches == 0 && random.nextDouble() < SET_FIRST) {
            // Set itself close to the net, then attack from there.
            Vec3 spot = new Vec3(Math.clamp(ball.x(), -3, 3), Court.BALL_RADIUS, Court.direction(team) * 2.5);
            return Shots.set(ball, spot);
        }
        Vec3 target = new Vec3(
                (random.nextDouble() * 2 - 1) * (Court.HALF_WIDTH - 1),
                Court.BALL_RADIUS,
                -Court.direction(team) * (3 + random.nextDouble() * (Court.HALF_LENGTH - 5)));
        if (ownTouches == 0) {
            // The same rule as for players: straight back with the first touch is only a lob.
            return Shots.lob(ball, target);
        }
        if (ball.y() > Court.NET_TOP + 0.6 && Math.abs(ball.z()) < 5) {
            return Shots.spike(ball, target);
        }
        return Shots.hit(ball, target);
    }

    /** Where the bot serves to: somewhere deep in the other half. */
    Vec3 serveTarget() {
        return new Vec3(
                (random.nextDouble() * 2 - 1) * (Court.HALF_WIDTH - 1.5),
                Court.BALL_RADIUS,
                -Court.direction(team) * (5 + random.nextDouble() * 8));
    }

    /** One step from {@code from} towards {@code to}, at most {@link #SPEED} long. */
    static Vec3 walk(Vec3 from, Vec3 to) {
        Vec3 delta = new Vec3(to.x() - from.x(), 0, to.z() - from.z());
        double length = delta.horizontalLength();
        if (length <= SPEED) {
            return new Vec3(to.x(), from.y(), to.z());
        }
        Vec3 step = delta.times(SPEED / length);
        return new Vec3(from.x() + step.x(), from.y(), from.z() + step.z());
    }
}
