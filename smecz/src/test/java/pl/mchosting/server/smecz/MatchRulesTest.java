package pl.mchosting.server.smecz;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class MatchRulesTest {

    private static final UUID A = UUID.randomUUID();
    private static final UUID B = UUID.randomUUID();

    @Test
    void serveLandingUntouchedIsAnAce() {
        MatchRules rules = new MatchRules(Court.BLUE);
        rules.served(A, ShotKind.SERVE);
        rules.crossed(Court.RED);

        MatchRules.Point point = rules.landed(0, 4);

        assertEquals(Court.BLUE, point.winner());
        assertTrue(point.ace());
        assertEquals(A, point.scorer());
        assertEquals(1, rules.score(Court.BLUE));
        assertEquals(Court.BLUE, rules.serving());
    }

    @Test
    void outGivesThePointToTheOtherTeam() {
        MatchRules rules = new MatchRules(Court.BLUE);
        rules.served(A, ShotKind.SERVE);
        rules.crossed(Court.RED);
        rules.touched(B, Court.RED, ShotKind.HIT);

        MatchRules.Point point = rules.landed(0, -30);

        assertEquals(Court.BLUE, point.winner());
        assertEquals(MatchRules.Reason.OUT, point.reason());
    }

    @Test
    void fourthTouchIsAFault() {
        MatchRules rules = new MatchRules(Court.BLUE);
        rules.served(A, ShotKind.SERVE);
        rules.crossed(Court.RED);
        assertTrue(rules.touched(B, Court.RED, ShotKind.HIT).isEmpty());
        assertTrue(rules.touched(B, Court.RED, ShotKind.SET).isEmpty());
        assertTrue(rules.touched(B, Court.RED, ShotKind.HIT).isEmpty());

        MatchRules.Point point = rules.touched(B, Court.RED, ShotKind.HIT).orElseThrow();

        assertEquals(Court.BLUE, point.winner());
        assertEquals(MatchRules.Reason.TOUCHES, point.reason());
    }

    @Test
    void blockIsNotATouchAndScoresForTheBlocker() {
        MatchRules rules = new MatchRules(Court.BLUE);
        rules.served(A, ShotKind.SERVE);
        rules.crossed(Court.RED);
        rules.touched(B, Court.RED, ShotKind.SET);
        rules.touched(B, Court.RED, ShotKind.SPIKE);
        rules.blocked(A, Court.BLUE);
        assertEquals(0, rules.touches());

        MatchRules.Point point = rules.landed(1, 2.5);

        assertEquals(Court.BLUE, point.winner());
        assertEquals(A, point.scorer());
        assertEquals(ShotKind.BLOCK, point.lastShot());
    }

    @Test
    void shotClockRunsOut() {
        MatchRules rules = new MatchRules(Court.RED);
        rules.served(B, ShotKind.SERVE);
        rules.crossed(Court.BLUE);
        for (int i = 1; i < MatchRules.SHOT_CLOCK; i++) {
            assertTrue(rules.tick(Court.BLUE).isEmpty());
        }

        MatchRules.Point point = rules.tick(Court.BLUE).orElseThrow();

        assertEquals(Court.RED, point.winner());
        assertEquals(MatchRules.Reason.SHOT_CLOCK, point.reason());
    }

    @Test
    void theLastThreeSecondsOfTheShotClockAreCountedDown() {
        MatchRules rules = new MatchRules(Court.RED);
        rules.served(B, ShotKind.SERVE);
        rules.crossed(Court.BLUE);
        StringBuilder calls = new StringBuilder();
        int warned = 0;
        for (int i = 1; i < MatchRules.SHOT_CLOCK; i++) {
            rules.tick(Court.BLUE);
            int second = rules.clockWarning();
            if (second > 0) {
                calls.append(second);
                assertTrue(rules.clockRunningOut());
            }
            if (rules.clockRunningOut()) {
                warned++;
            }
        }

        assertEquals("321", calls.toString());
        assertEquals(MatchRules.CLOCK_WARNING, warned);
    }

    @Test
    void theShotClockWarningStopsWhenTheBallCrosses() {
        MatchRules rules = new MatchRules(Court.RED);
        rules.served(B, ShotKind.SERVE);
        rules.crossed(Court.BLUE);
        for (int i = 0; i < MatchRules.SHOT_CLOCK - MatchRules.CLOCK_WARNING; i++) {
            rules.tick(Court.BLUE);
        }
        assertEquals(3, rules.clockWarning());

        rules.crossed(Court.RED);

        assertEquals(0, rules.clockWarning());
        assertFalse(rules.clockRunningOut());
    }

    @Test
    void aSetNeedsTwoPointsLeadUntilTheCap() {
        MatchRules rules = new MatchRules(Court.BLUE);
        for (int i = 0; i < 8; i++) {
            win(rules, Court.BLUE);
            win(rules, Court.RED);
        }
        win(rules, Court.BLUE);
        assertEquals(0, rules.sets(Court.BLUE), "9:8 is not enough");
        MatchRules.Point point = win(rules, Court.BLUE);
        assertTrue(point.setWon());
        assertEquals(1, rules.sets(Court.BLUE));
        assertEquals(0, rules.score(Court.BLUE), "a new set starts at 0");
        assertEquals(2, rules.set());
        assertEquals(Court.RED, rules.serving(), "the loser of the set serves first");
        assertFalse(rules.finished());
    }

    @Test
    void capEndsALongSet() {
        MatchRules rules = new MatchRules(Court.BLUE);
        for (int i = 0; i < MatchRules.MAX_POINTS - 1; i++) {
            win(rules, Court.BLUE);
            win(rules, Court.RED);
        }
        assertTrue(win(rules, Court.RED).setWon());
        assertEquals(1, rules.sets(Court.RED));
    }

    @Test
    void twoSetsWinTheMatch() {
        MatchRules rules = new MatchRules(Court.BLUE);
        winSet(rules, Court.RED);
        winSet(rules, Court.RED);

        assertTrue(rules.finished());
        assertEquals(Court.RED, rules.winner());
        assertEquals(2, rules.setScores().size());
        assertEquals(MatchRules.POINTS_TO_WIN, rules.setScores().getFirst()[Court.RED]);
        assertEquals(MatchRules.POINTS_TO_WIN * 2, rules.totalPoints());
    }

    @Test
    void theDecidingSetIsShorter() {
        MatchRules rules = new MatchRules(Court.BLUE);
        winSet(rules, Court.RED);
        winSet(rules, Court.BLUE);
        assertTrue(rules.decidingSet());
        assertEquals(MatchRules.LAST_SET_POINTS, rules.pointsToWin());

        for (int i = 0; i < MatchRules.LAST_SET_POINTS; i++) {
            win(rules, Court.BLUE);
        }

        assertTrue(rules.finished());
        assertEquals(Court.BLUE, rules.winner());
        assertEquals(2, rules.sets(Court.BLUE));
        assertEquals(1, rules.sets(Court.RED));
    }

    @Test
    void setPointNeedsTheNextPointToWinTheSet() {
        MatchRules rules = new MatchRules(Court.BLUE);
        for (int i = 0; i < MatchRules.POINTS_TO_WIN - 2; i++) {
            win(rules, Court.BLUE);
        }
        assertFalse(rules.setPoint(Court.BLUE));

        win(rules, Court.BLUE);

        assertTrue(rules.setPoint(Court.BLUE));
        assertFalse(rules.setPoint(Court.RED));
        assertFalse(rules.matchPoint(Court.BLUE));
    }

    @Test
    void aSetPointInTheLastNeededSetIsAMatchPoint() {
        MatchRules rules = new MatchRules(Court.BLUE);
        winSet(rules, Court.RED);
        for (int i = 0; i < MatchRules.POINTS_TO_WIN - 1; i++) {
            win(rules, Court.RED);
        }

        assertTrue(rules.matchPoint(Court.RED));
        assertFalse(rules.matchPoint(Court.BLUE));
    }

    @Test
    void aTieNeedsATwoPointLead() {
        MatchRules rules = new MatchRules(Court.BLUE);
        for (int i = 0; i < MatchRules.POINTS_TO_WIN - 1; i++) {
            win(rules, Court.BLUE);
            win(rules, Court.RED);
        }

        assertFalse(rules.setPoint(Court.BLUE));
        assertFalse(rules.setPoint(Court.RED));
        win(rules, Court.RED);
        assertTrue(rules.setPoint(Court.RED));
    }

    private static void winSet(MatchRules rules, int team) {
        int set = rules.set();
        while (rules.set() == set && !rules.finished()) {
            win(rules, team);
        }
    }

    private static MatchRules.Point win(MatchRules rules, int team) {
        int server = rules.serving();
        rules.served(A, ShotKind.SERVE);
        // The ball lands in the other team's half after the winners played it last.
        if (server != team) {
            rules.touched(B, team, ShotKind.HIT);
        }
        return rules.landed(0, -Court.direction(team) * 4);
    }
}
