package pl.mchosting.server.smecz;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Score and rules of one match, without Bukkit. A team gets a point when the ball lands in the
 * other half, when the other team plays it out, touches it more than {@link #MAX_TOUCHES} times
 * in a row or keeps it on its side longer than the shot clock. The team that wins a point serves
 * next. A match is played in sets: a set goes to {@link #POINTS_TO_WIN} with a two point lead, and
 * {@link #MAX_POINTS} always ends it; the deciding set is shorter ({@link #LAST_SET_POINTS}, {@link
 * #LAST_SET_MAX}). The team that wins {@link #SETS_TO_WIN} sets wins the match. The team that lost a
 * set serves first in the next one.
 */
final class MatchRules {

    static final int POINTS_TO_WIN = 9;
    static final int MAX_POINTS = 13;
    /** Sets a team needs to win the match: two out of three. */
    static final int SETS_TO_WIN = 2;
    /** The deciding set is shorter. */
    static final int LAST_SET_POINTS = 7;

    static final int LAST_SET_MAX = 11;
    static final int MAX_TOUCHES = 3;
    /** Ticks the ball may stay on one side, like the shot clock in the video: 8 seconds. */
    static final int SHOT_CLOCK = 8 * 20;
    /** The last ticks of the shot clock, counted down out loud to the team that has the ball. */
    static final int CLOCK_WARNING = 3 * 20;

    enum Reason {
        LANDED("Piłka w boisku!"),
        OUT("Aut!"),
        TOUCHES("Za dużo odbić!"),
        SHOT_CLOCK("Koniec czasu! 8 s po jednej stronie"),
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
    record Point(int winner, Reason reason, UUID scorer, ShotKind lastShot, boolean ace, boolean setWon) {

        boolean kill() {
            return scorer != null && !ace;
        }
    }

    private final int[] score = new int[2];
    private final int[] sets = new int[2];
    /** Scores of the finished sets, blue first. */
    private final List<int[]> setScores = new ArrayList<>();

    private int totalPoints;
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

    /** Sets won by {@code team}. */
    int sets(int team) {
        return sets[team];
    }

    /** The set being played now, from 1. */
    int set() {
        return setScores.size() + 1;
    }

    /** Is the set being played now the deciding one? */
    boolean decidingSet() {
        return set() == SETS_TO_WIN * 2 - 1;
    }

    /** Points needed to win the set being played. */
    int pointsToWin() {
        return decidingSet() ? LAST_SET_POINTS : POINTS_TO_WIN;
    }

    /** Would one more point win the set being played for {@code team}? (A set point.) */
    boolean setPoint(int team) {
        if (finished()) {
            return false;
        }
        int after = score[team] + 1;
        int max = decidingSet() ? LAST_SET_MAX : MAX_POINTS;
        return after >= max || (after >= pointsToWin() && after - score[Court.opponent(team)] >= 2);
    }

    /** A set point that would also win the match. */
    boolean matchPoint(int team) {
        return setPoint(team) && sets[team] + 1 >= SETS_TO_WIN;
    }

    /** Scores of the finished sets as {blue, red}. */
    List<int[]> setScores() {
        return setScores.stream().map(int[]::clone).toList();
    }

    /** Points of both teams in all sets together. */
    int totalPoints() {
        return totalPoints;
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

    /**
     * 3, 2 or 1 on the tick a whole second of the shot clock's last three begins, otherwise 0:
     * the moments to warn the team that has the ball that it must send it over.
     */
    int clockWarning() {
        return clock > 0 && clock <= CLOCK_WARNING && clock % 20 == 0 ? clock / 20 : 0;
    }

    /** True while the shot clock is in its last three seconds. */
    boolean clockRunningOut() {
        return clock > 0 && clock <= CLOCK_WARNING;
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

    /**
     * Practice: a ball machine on {@code from}'s side sent the ball over; the other side gets its
     * three touches, like after a serve.
     */
    void fed(int from) {
        touchTeam = from;
        touches = MAX_TOUCHES;
        lastToucher = null;
        lastShot = ShotKind.SERVE;
        receiverTouched = false;
        rally = 0;
        clock = SHOT_CLOCK;
        clockSide = from;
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
        score[team]++;
        totalPoints++;
        serving = team;
        touchTeam = -1;
        touches = 0;
        clockSide = -1;
        clock = SHOT_CLOCK;
        int lead = score[team] - score[Court.opponent(team)];
        int max = decidingSet() ? LAST_SET_MAX : MAX_POINTS;
        boolean setWon = score[team] >= max || (score[team] >= pointsToWin() && lead >= 2);
        if (setWon) {
            sets[team]++;
            setScores.add(new int[] {score[Court.BLUE], score[Court.RED]});
            if (sets[team] >= SETS_TO_WIN) {
                winner = team;
            } else {
                score[0] = 0;
                score[1] = 0;
                serving = Court.opponent(team);
            }
        }
        return new Point(team, reason, scorer, lastShot, ace, setWon);
    }
}
