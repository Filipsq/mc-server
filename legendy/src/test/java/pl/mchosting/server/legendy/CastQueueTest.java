package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.CastQueue.Pace;

final class CastQueueTest {
    @Test
    void whoIsHeldWhileABossWindsUpLetsTheOthersGoFirst() {
        var casts = new CastQueue();
        for (int hero : new int[] {5, 7, 2}) casts.order(hero, 100, PACE);
        assertEquals(7, casts.next(100, PACE, hero -> hero == 5));
        casts.begun(7, 100, 30);
        assertEquals(-1, casts.next(130, PACE, hero -> true));
        assertTrue(casts.waits(5) && casts.waits(2) && !casts.waits(7));
        assertEquals(5, casts.next(130, PACE), "and keeps its turn");
    }

    private static final Pace PACE = new Pace(30, 100);

    private static Roster team(int stars, List<Integer> team) {
        Roster r = new Roster();
        r.team.clear();
        r.team.addAll(team);
        for (int id : team) r.stars[id] = stars;
        return r;
    }

    @Test
    void attacksGoOneAfterAnotherInTheOrderTheyWereCalledFor() {
        CastQueue casts = new CastQueue();
        assertFalse(casts.order(5, 100, PACE));
        assertEquals(5, casts.next(100, PACE));
        casts.begun(5, 100, 30);
        assertTrue(casts.order(7, 103, PACE));
        assertTrue(casts.order(2, 104, PACE));
        assertFalse(casts.order(7, 105, PACE), "it waits already");
        assertEquals(25, casts.left(7, 105, PACE));
        assertEquals(58, casts.left(2, 105, PACE));
        assertEquals(0, casts.left(5, 105, PACE));
        assertEquals(-1, casts.next(129, PACE));
        assertEquals(7, casts.next(130, PACE));
        assertEquals(5, casts.begun(7, 130, 30), "frames it waited");
        assertEquals(-1, casts.next(131, PACE));
        assertEquals(2, casts.next(160, PACE));
        assertEquals(-1, casts.next(500, PACE));
    }

    @Test
    void aLongAttackIsCutShortOnlyAsMuchAsTheOthersNeed() {
        CastQueue casts = new CastQueue();
        casts.begun(5, 0, 76);
        casts.order(7, 1, PACE);
        assertEquals(-1, casts.next(49, PACE));
        casts.order(2, 2, PACE);
        assertEquals(-1, casts.next(32, PACE));
        assertEquals(7, casts.next(33, PACE));
    }

    @Test
    void oneThatGoesOutOfTurnWaitsNoMoreAndAnEndedFightForgetsAll() {
        CastQueue casts = new CastQueue();
        casts.begun(5, 0, 30);
        casts.order(9, 1, PACE);
        casts.begun(9, 2, 30);
        assertEquals(-1, casts.next(400, PACE));
        casts.order(5, 401, PACE);
        casts.clear();
        assertEquals(-1, casts.next(402, PACE));
        assertFalse(casts.order(5, 403, PACE));
    }

    /** A player who calls for every companion the very moment it is ready: how many attacks, how many at once. */
    @Test
    void waitingTakesNextToNothingFromTheTeamAndThreeAreHardlyEverSeenAtOnce() {
        for (int stars = 0; stars <= Roster.MAX_STARS; stars++)
            for (List<Integer> team : List.of(List.of(0, 1, 2), List.of(3, 9, 14), List.of(144, 1, 27), List.of(8))) {
                Roster r = team(stars, team);
                Pace pace = CastQueue.pace(r, List.of(r));
                CastQueue casts = new CastQueue();
                int[] ready = new int[team.size()], end = new int[team.size()];
                int done = 0, ticks = 12_000;
                double could = 0;
                for (int id : team) could += ticks / (Affinity.cooldown(r, id) * 5.0);
                for (int now = 0; now < ticks; now++) {
                    int busy = 0;
                    for (int i = 0; i < ready.length; i++) {
                        if (now >= ready[i] && now >= end[i]) casts.order(team.get(i), now, pace);
                        if (now < end[i]) busy++;
                    }
                    // Only companions of the last region, whose cooldown is shorter, may get that close.
                    assertTrue(busy <= 2 || team.contains(144), team + " " + stars + ": all three at once");
                    int hero = casts.next(now, pace);
                    if (hero < 0) continue;
                    done++;
                    int length = CombatData.acts().of(hero, stars).end();
                    int waited = casts.begun(hero, now, length), i = team.indexOf(hero);
                    ready[i] = now + (Affinity.cooldown(r, hero) - waited) * 5;
                    end[i] = now + length;
                }
                double least = stars < 4 ? .9 : .8;
                assertTrue(done >= could * least, team + " " + stars + ": " + done + " of " + could);
            }
    }

    @Test
    void theCommandOfTheDragonEmperorShortensTheWaiting() {
        Roster plain = team(0, List.of(0, 1, 2)), emperor = team(0, List.of(0, 1, 11));
        Pace usual = CastQueue.pace(plain, List.of(plain));
        assertTrue(CastQueue.pace(emperor, List.of(emperor)).share() < usual.share());
        assertTrue(CastQueue.pace(plain, List.of(plain, emperor)).round() < usual.round());
    }
}
