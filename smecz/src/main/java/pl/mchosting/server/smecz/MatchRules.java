package pl.mchosting.server.smecz;

import java.util.Optional;
import java.util.UUID;

/**
 * Score and rules of one match, without Bukkit. A team gets a point when the ball lands in the
 * other half, when the other team plays it out, touches it more than {@link #MAX_TOUCHES} times
 * in a row or keeps it on its side longer than the shot clock. The team that wins a point serves
 * next. First to {@link #POINTS_TO_WIN} with a two point lead wins, and {@link #MAX_POINTS} always
 * ends the match.
 */
final class MatchRules {

    static final int POINTS_TO_WIN = 9;
    static final int MAX_POINTS = 13;
    static final int MAX_TOUCHES = 3;
    /** Ticks the ball may stay on one side, like the shot clock in the video: 8 seconds. */
    static final int SHOT_CLOCK = 8 * 20;

    enum Reason {
        LANDED("Piłka w boisku!"),
        OUT("Aut!"),
        TOUCHES("Za dużo odbić!"),
        SHOT_CLOCK("Koniec czasu!"),
        WALKOVER("Rywal wyszedł z meczu");

        private final String text;

        Reason(String text) {
            this.text = text;
        }

        String text() {
            return text;
        }
    }

    /**
     * A point that was just played.
     *
     * @param scorer the player who earned it with a hit (kill or ace), or null for an error of the
     *     other team
     */
    record Point(int winner, Reason reason, UUID scorer, ShotKind lastShot, boolean ace) {

        boolean kill() {
            return scorer != null && !ace;
        }
    }

    private final int[] score = new int[2];
    private int serving;
    /** Team that touched the ball last, or -1 before the serve. */
    private int touchTeam = -1;

    private int touches;
    private UUID lastToucher;
    private ShotKind lastShot;
    private boolean receiverTouched;
    private int rally;
    private int clock = SHOT_CLOCK;
    private int clockSide = -1;
    private int winner = -1;

    MatchRules(int firstServe) {
        this.serving = firstServe;
    }

    int score(int team) {
        return score[team];
    }

    int serving() {
        return serving;
    }

    /** Times the ball crossed the net in this rally. */
    int rally() {
        return rally;
    }

    /** Touches of the team that has the ball now. */
    int touches() {
        return touches;
    }

    int touchTeam() {
        return touchTeam;
    }

    /** Shot clock in ticks for the side that has the ball. */
    int clock() {
        return clock;
    }

    boolean finished() {
        return winner >= 0;
    }

    /** Winning team, or -1 while playing. */
    int winner() {
        return winner;
    }

    /** Starts a rally: the serving team's player hits the ball. */
    void served(UUID player, ShotKind kind) {
        touchTeam = serving;
        // The serve is the serving team's only touch before the ball has to cross.
        touches = MAX_TOUCHES;
        lastToucher = player;
        lastShot = kind;
        receiverTouched = false;
        rally = 0;
        clock = SHOT_CLOCK;
        clockSide = serving;
    }

    /** A player of {@code team} played the ball; a fourth touch in a row loses the point. */
    Optional<Point> touched(UUID player, int team, ShotKind kind) {
        if (team != touchTeam) {
            touchTeam = team;
            touches = 1;
        } else {
            touches++;
        }
        if (team != serving) {
            receiverTouched = true;
        }
        lastToucher = player;
        lastShot = kind;
        if (touches > MAX_TOUCHES) {
            return Optional.of(award(Court.opponent(team), Reason.TOUCHES, null, false));
        }
        return Optional.empty();
    }

    /**
     * A player of {@code team} blocked the ball at the net. Like in real volleyball a block is not
     * one of the team's three touches.
     */
    void blocked(UUID player, int team) {
        touchTeam = team;
        touches = 0;
        if (team != serving) {
            receiverTouched = true;
        }
        lastToucher = player;
        lastShot = ShotKind.BLOCK;
    }

    /** The ball flew over the net to {@code side}. */
    void crossed(int side) {
        rally++;
        clock = SHOT_CLOCK;
        clockSide = side;
    }

    /** One tick of play with the ball on {@code side}; the shot clock may run out. */
    Optional<Point> tick(int side) {
        if (side != clockSide) {
            clockSide = side;
            clock = SHOT_CLOCK;
        }
        clock--;
        if (clock <= 0) {
            return Optional.of(award(Court.opponent(side), Reason.SHOT_CLOCK, null, false));
        }
        return Optional.empty();
    }

    /** The ball touched the floor at ({@code x}, {@code z}). */
    Point landed(double x, double z) {
        int hitter = touchTeam < 0 ? serving : touchTeam;
        if (!Court.inBounds(x, z)) {
            return award(Court.opponent(hitter), Reason.OUT, null, false);
        }
        int pointTo = Court.opponent(Court.sideOf(z));
        if (pointTo == hitter) {
            boolean ace = lastShot != null && lastShot.isServe() && !receiverTouched;
            return award(pointTo, Reason.LANDED, lastToucher, ace);
        }
        // Dropped on the own side after the own touch: an error, nobody scores it.
        return award(pointTo, Reason.LANDED, null, false);
    }

    /** A team has no players left: the other team wins at once. */
    void walkover(int leaving) {
        winner = Court.opponent(leaving);
    }

    private Point award(int team, Reason reason, UUID scorer, boolean ace) {
        Point point = new Point(team, reason, scorer, lastShot, ace);
        score[team]++;
        serving = team;
        touchTeam = -1;
        touches = 0;
        clockSide = -1;
        clock = SHOT_CLOCK;
        int lead = score[team] - score[Court.opponent(team)];
        if (score[team] >= MAX_POINTS || (score[team] >= POINTS_TO_WIN && lead >= 2)) {
            winner = team;
        }
        return point;
    }
}
