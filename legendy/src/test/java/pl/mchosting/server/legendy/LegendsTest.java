package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

final class LegendsTest {
    @Test
    void oldTeamSurvivesCatalogueExpansion() {
        String old = "1,415,2,12,100,2," + "0,0,".repeat(13) + "45,3,14,0";
        Roster r = Roster.load(old);
        assertEquals(List.of(14, 0), r.team);
        assertEquals(45, r.xp[14]);
        assertEquals(3, r.stars[14]);
        assertEquals(0, r.xp[15]);
        assertEquals(12, r.pity);
        assertEquals(415, r.gems);
        assertEquals(2, r.unlocked);
        r.xp[20] = 1;
        assertTrue(r.toggle(20));
        assertEquals(r.save(), Roster.load(r.save()).save());
    }

    @Test
    void everyHeroCanBeSummoned() {
        for (int id = 0; id < Roster.NAMES.length; id++) {
            int rank = Roster.rank(id);
            int roll = IntStream.range(0, 100000)
                    .filter(i -> Roster.rarity(i) == rank)
                    .findFirst()
                    .orElseThrow();
            int choice = 0;
            for (int j = 0; j < id; j++) if (Roster.rank(j) == rank) choice++;
            int offset = choice;
            Random rng = new Random(1) {
                @Override
                public int nextInt(int bound) {
                    return bound == 100000 ? roll : offset;
                }
            };
            assertEquals(id, new Roster().summon(rng));
            assertFalse(Roster.skill(id).isEmpty());
        }
    }

    @Test
    void oddsAndProtection() {
        int[] counts = new int[7];
        IntStream.range(0, 100000).forEach(i -> counts[Roster.rarity(i)]++);
        assertArrayEquals(new int[] {50000, 30000, 14000, 5000, 900, 99, 1}, counts);
        Roster r = new Roster();
        Random rng = new Random(1);
        r.pity = 29;
        assertTrue(Roster.rank(r.summon(rng)) >= 4);
        assertEquals(0, r.pity);
        assertEquals(100, r.gems);
        r.gems = 49;
        assertEquals(-1, r.summon(rng));
        assertEquals(49, r.gems);
    }

    @Test
    void teamAndEvolutionSurviveReconnect() {
        Roster r = new Roster();
        assertFalse(r.toggle(0));
        assertFalse(r.toggle(1));
        for (int i = 1; i <= 4; i++) {
            r.xp[i] = 1;
            assertEquals(i != 4, r.toggle(i));
        }
        assertTrue(r.toggle(1));
        assertTrue(r.toggle(4));
        assertTrue(r.evolve(4));
        assertFalse(r.evolve(4));
        assertEquals(12, r.power(4));
        r.reward(0, true);
        r.pity = 13;
        assertEquals(r.save(), Roster.load(r.save()).save());
    }

    @Test
    void campaignCanBeCompletedWithoutRareHeroes() {
        Roster r = new Roster();
        for (int i = 1; i <= 3; i++) {
            r.xp[i] = 1;
            r.toggle(i);
        }
        r.gems = 0;
        for (int zone = 0; zone < 3; zone++) {
            assertEquals(zone, r.unlocked);
            int runs = 0;
            while (!clear(r, zone)) {
                assertTrue(++runs <= 6, "Too many retries in " + zone);
                if (zone > 0) assertTrue(clear(r, zone - 1));
                for (int id : r.team) r.evolve(id);
            }
            for (int id : r.team) r.evolve(id);
        }
        assertEquals(2, r.unlocked);
    }

    private boolean clear(Roster r, int zone) {
        Battle b = new Battle(zone, 1);
        for (int t = 0; t < 120; t++) {
            if (t % 6 == 0) b.cast(0, r.power(0), 0);
            Battle.Result result = b.tick(List.of(r));
            if (result == Battle.Result.WIN) return true;
            if (result == Battle.Result.LOSS) return false;
        }
        throw new AssertionError("Battle timeout");
    }

    @Test
    void defeatDoesNotUnlockZone() {
        Roster r = new Roster();
        Battle b = new Battle(0, 1);
        Battle.Result result = null;
        for (int i = 0; i < 100; i++) {
            result = b.tick(List.of(r));
            if (result == Battle.Result.LOSS || result == Battle.Result.WIN) break;
        }
        assertEquals(Battle.Result.LOSS, result);
        assertEquals(0, r.unlocked);
    }

    @Test
    void splitDamageAndRetarget() {
        Battle battle = new Battle(0, 1);
        assertEquals(44, battle.totalHp());
        assertEquals(0, battle.target(0));
        assertEquals(1, battle.target(1));
        assertEquals(2, battle.target(2));
        battle.cast(0, 4, 0);
        assertEquals(0, battle.hp(0));
        assertEquals(24, battle.totalHp());
        assertEquals(1, battle.target(0));
        assertEquals(2, battle.target(1));
        Roster roster = new Roster();
        assertEquals(Battle.Result.FIGHT, battle.tick(List.of(roster)));
        assertEquals(18, battle.totalHp());
        assertEquals(150, roster.gems);
    }

    @Test
    void duoEarnsSeparateRewards() {
        Roster r = new Roster(), friend = new Roster();
        Battle b = new Battle(0, 2);
        for (int i = 0; i < 5; i++) {
            assertEquals(i == 4 ? 1 : i + 3, b.count());
            b.cast(0, 1000, 0);
            b.tick(List.of(r, friend));
        }
        assertEquals(Battle.Result.WIN, b.tick(List.of(r, friend)));
        assertEquals(258, r.gems);
        assertEquals(1, friend.unlocked);
        assertEquals(r.save(), friend.save());
    }
}
