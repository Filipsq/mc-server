package pl.mchosting.server.smecz;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TeamPlayTest {
    private final UUID a = UUID.randomUUID();
    private final UUID b = UUID.randomUUID();
    private final UUID c = UUID.randomUUID();
    private final TeamPlay play = new TeamPlay();

    @Test
    void duoGetsTwoShares() {
        play.touch(a, 0, ShotKind.DIG);
        play.touch(b, 0, ShotKind.SET);
        play.touch(a, 0, ShotKind.SPIKE);
        assertEquals(new TeamPlay.Credit(b, Set.of(a, b)), play.credit(a, 0));
    }

    @Test
    void quickComboAndReset() {
        play.touch(a, 0, ShotKind.SET);
        play.touch(b, 0, ShotKind.SET);
        play.touch(c, 0, ShotKind.QUICK);
        assertEquals(Set.of(a, b, c), play.credit(c, 0).combo());
        play.touch(a, 1, ShotKind.BLOCK);
        assertNull(play.credit(a, 1).assistant());
        play.touch(a, 1, ShotKind.SERVE);
        play.touch(b, 1, ShotKind.SET);
        play.touch(c, 1, ShotKind.SPIKE);
        assertEquals(new TeamPlay.Credit(b, Set.of()), play.credit(c, 1));
    }

    @Test
    void noSelfAssistOrOpponentCredit() {
        play.touch(a, 0, ShotKind.SET);
        play.touch(a, 0, ShotKind.HIT);
        assertNull(play.credit(a, 0).assistant());
        play.touch(b, 0, ShotKind.SET);
        play.touch(c, 1, ShotKind.SPIKE);
        assertNull(play.credit(c, 1).assistant());
    }

    @Test
    void perfectNeedsBothTimingAndPosition() {
        assertTrue(TeamPlay.perfect(-.1, 2));
        assertFalse(TeamPlay.perfect(.4, 2));
        assertFalse(TeamPlay.perfect(.1, 3));
    }

    @Test
    void bonusOnlyForEligibleMatches() {
        var base = SmeczRewards.payout(4, false, true, 2, 12, 0);
        var bonus = SmeczRewards.payout(4, false, true, 2, 12, 2);
        assertEquals(base.reward().xp() + 10, bonus.reward().xp());
        assertEquals(base.mcoins(), bonus.mcoins());
        assertEquals(base.reward().coins(), bonus.reward().coins());
        assertEquals(
                base.reward().xp() + 50,
                SmeczRewards.payout(4, false, true, 2, 12, 15).reward().xp());
        assertEquals(SmeczRewards.Payout.NONE, SmeczRewards.payout(4, false, true, 2, 0, 2));
        assertEquals(SmeczRewards.payout(2, true, true, 2, 12, 0), SmeczRewards.payout(2, true, true, 2, 12, 2));
    }
}
