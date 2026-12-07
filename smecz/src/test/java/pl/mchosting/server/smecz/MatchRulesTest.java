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
    void needsTwoPointsLeadUntilTheCap() {
        MatchRules rules = new MatchRules(Court.BLUE);
        for (int i = 0; i < 8; i++) {
            win(rules, Court.BLUE);
            win(rules, Court.RED);
        }
        win(rules, Court.BLUE);
        assertFalse(rules.finished(), "9:8 is not enough");
        win(rules, Court.BLUE);
        assertTrue(rules.finished());
        assertEquals(Court.BLUE, rules.winner());
    }

    @Test
    void capEndsALongMatch() {
        MatchRules rules = new MatchRules(Court.BLUE);
        for (int i = 0; i < MatchRules.MAX_POINTS - 1; i++) {
            win(rules, Court.BLUE);
            win(rules, Court.RED);
        }
        win(rules, Court.RED);
        assertTrue(rules.finished());
        assertEquals(Court.RED, rules.winner());
    }

    @Test
    void autPoDotknieciuDruzynyPrzyjmujacejDajePunktSerwujacym() {
        MatchRules rules = new MatchRules(Court.BLUE);
        rules.served(A, ShotKind.SERVE);
        rules.crossed(Court.RED);
        rules.touched(B, Court.RED, ShotKind.HIT);

        MatchRules.Point point = rules.landed(10, 4);

        assertEquals(Court.BLUE, point.winner());
        assertEquals(MatchRules.Reason.OUT, point.reason());
    }

    @Test
    void wygranaPunktuPrzezPrzyjmujacychZmieniaSerwujacego() {
        MatchRules rules = new MatchRules(Court.BLUE);
        assertEquals(Court.BLUE, rules.serving());
        rules.served(A, ShotKind.SERVE);
        rules.crossed(Court.RED);
        rules.touched(B, Court.RED, ShotKind.HIT);

        MatchRules.Point point = rules.landed(0, -4);

        assertEquals(Court.RED, point.winner());
        assertEquals(Court.RED, rules.serving());
    }

    @Test
    void walkoverUstawiaZwyciezce() {
        MatchRules rules = new MatchRules(Court.BLUE);
        rules.walkover(Court.RED);
        assertTrue(rules.finished());
        assertEquals(Court.BLUE, rules.winner());
    }

    private static void win(MatchRules rules, int team) {
        int server = rules.serving();
        rules.served(A, ShotKind.SERVE);
        // The ball lands in the other team's half after the winners played it last.
        if (server != team) {
            rules.touched(B, team, ShotKind.HIT);
        }
        rules.landed(0, -Court.direction(team) * 4);
    }
}
