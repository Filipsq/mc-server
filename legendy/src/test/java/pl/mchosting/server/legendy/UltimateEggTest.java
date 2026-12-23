package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.UltimateEgg.Drop;
import pl.mchosting.server.legendy.UltimateEgg.Prize;

/** The rainbow egg: its odds, the guarantee, the clover and where its shells come from. */
final class UltimateEggTest {
    @Test
    void theOddsAddUpAndTheCloverMovesThemToTheUltimateOnes() {
        for (boolean lucky : new boolean[] {false, true}) {
            int sum = 0;
            for (Prize prize : Prize.values()) sum += prize.chance(lucky);
            assertEquals(100_000, sum);
        }
        assertEquals("5%", CompanionBook.percent(Prize.ULTIMATE.chance(false)));
        assertEquals("7,5%", CompanionBook.percent(Prize.ULTIMATE.chance(true)));
        assertEquals("52,5%", CompanionBook.percent(Prize.GEMS.chance(true)));
        for (boolean lucky : new boolean[] {false, true}) {
            int[] seen = new int[Prize.values().length];
            for (int roll = 0; roll < 100_000; roll++)
                seen[UltimateEgg.pick(roll, lucky).ordinal()]++;
            for (Prize prize : Prize.values()) assertEquals(prize.chance(lucky), seen[prize.ordinal()], prize.name());
        }
    }

    @Test
    void anEggCostsTenShellsAndGivesWhatItSays() {
        Roster r = new Roster();
        Random dice = new Random(5);
        r.shells = 9;
        assertNull(UltimateEgg.open(r, dice));
        assertEquals(9, r.shells);
        Set<Prize> seen = new HashSet<>();
        for (int i = 0; i < 400; i++) {
            int gems = r.gems;
            r.shells = 13;
            Drop drop = UltimateEgg.open(r, dice);
            assertEquals(3, r.shells);
            seen.add(drop.prize());
            if (drop.prize() == Prize.GEMS) {
                assertEquals(-1, drop.hero());
                assertEquals(gems + UltimateEgg.GEMS, r.gems);
                continue;
            }
            assertEquals(gems, r.gems);
            assertEquals(drop.prize().rank, Roster.rank(drop.hero()));
            assertTrue(r.owns(drop.hero()));
            assertEquals(drop.fresh(), r.copies[drop.hero()] == 0);
        }
        assertEquals(Set.of(Prize.values()), seen);
    }

    @Test
    void nothingGivesThePrizeAwayWhileTheEggOpens() {
        Random dice = new Random(8);
        Set<Prize> seen = new HashSet<>();
        for (int i = 0; i < 400; i++) {
            Roster r = new Roster();
            r.shells = UltimateEgg.SHELLS;
            List<Integer> team = List.copyOf(r.team);
            int gems = r.gems;
            r.secret = UltimateEgg.open(r, 1, dice);
            Drop drop = r.secret.getFirst();
            seen.add(drop.prize());
            assertEquals(team, r.shownTeam());
            assertEquals(gems, r.shownGems());
            // It is all there in the save, and shown when the show is over.
            Roster saved = Roster.load(r.save());
            r.secret = List.of();
            for (Roster now : List.of(r, saved)) {
                assertEquals(drop.hero() < 0 ? team : List.of(team.getFirst(), drop.hero()), now.shownTeam());
                assertEquals(drop.hero() < 0 ? gems + UltimateEgg.GEMS : gems, now.shownGems());
            }
        }
        assertEquals(Set.of(Prize.values()), seen);
    }

    @Test
    void severalEggsOpenAtOnceOnlyWhenThereAreShellsForAll() {
        Random dice = new Random(11);
        for (int count : new int[] {1, 4, 10}) {
            int cost = count * UltimateEgg.SHELLS;
            Roster r = new Roster();
            r.shells = cost - 1;
            assertNull(UltimateEgg.open(r, count, dice));
            assertEquals(cost - 1, r.shells, "nothing is taken for nothing");
            assertEquals("Brakuje Ci 1 skorupki", UltimateEgg.missing(r.shells, count));
            r.shells = cost + 3;
            int gems = r.gems;
            List<Integer> team = List.copyOf(r.team);
            r.secret = UltimateEgg.open(r, count, dice);
            assertEquals(count, r.secret.size());
            assertEquals(3, r.shells);
            // None of the ten is given away while they hatch.
            assertEquals(team, r.shownTeam());
            assertEquals(gems, r.shownGems());
            long crystals = r.secret.stream().filter(drop -> drop.hero() < 0).count();
            assertEquals(gems + crystals * UltimateEgg.GEMS, r.gems);
        }
    }

    @Test
    void everyThirtiethEggIsSureAndGivesTheMissingOnesFirst() {
        Roster r = new Roster();
        // Dice that never roll an ultimate companion by themselves.
        Random unlucky = new Random(1) {
            @Override
            public int nextInt(int bound) {
                return bound == 100_000 ? 0 : super.nextInt(bound);
            }
        };
        r.clover = 2;
        for (int round = 1; round <= Ultimate.COUNT + 1; round++)
            for (int egg = 1; egg <= UltimateEgg.PITY; egg++) {
                r.shells = UltimateEgg.SHELLS;
                Drop drop = UltimateEgg.open(r, unlucky);
                assertEquals(egg == UltimateEgg.PITY, drop.sure());
                assertEquals(egg == UltimateEgg.PITY ? Prize.ULTIMATE : Prize.GEMS, drop.prize());
                if (drop.sure()) assertEquals(round <= Ultimate.COUNT, drop.fresh(), "round " + round);
            }
        for (Ultimate ultimate : Ultimate.values()) assertTrue(r.owns(ultimate.id()), ultimate.label);
        assertEquals(0, r.rainbow);
        assertEquals(0, r.clover, "two eggs used the two clovers up");
    }

    @Test
    void aSureEggKeepsTheClover() {
        Roster r = new Roster();
        r.shells = 10;
        r.rainbow = UltimateEgg.PITY - 1;
        r.clover = 1;
        assertTrue(UltimateEgg.open(r, new Random(3)).sure());
        assertEquals(1, r.clover);
    }

    @Test
    void allFifteenTakeAboutTwoHundredAndThirtySixEggs() {
        Random dice = new Random(11);
        long eggs = 0;
        int players = 400;
        for (int player = 0; player < players; player++) {
            Roster r = new Roster();
            int found = 0;
            while (found < Ultimate.COUNT) {
                r.shells = UltimateEgg.SHELLS;
                eggs++;
                if (UltimateEgg.open(r, dice).prize() == Prize.ULTIMATE) found++;
            }
        }
        assertEquals(15, Ultimate.COUNT);
        assertEquals(236, eggs / (double) players, 7);
    }

    @Test
    void anUltimateCompanionHatchesGrownAndIsALittleStrongerThanASecretOne() {
        Roster r = new Roster();
        int hero = Ultimate.HETMAN.id();
        r.receive(hero);
        assertEquals(30, r.level(hero));
        assertEquals(Ultimate.STARS, r.stars[hero]);
        assertEquals(144, r.power(hero));
        assertTrue(r.team.contains(hero));
        r.xp[hero] = r.xp[14] = 500;
        r.stars[hero] = r.stars[14] = Roster.MAX_STARS;
        assertEquals(345, r.power(hero));
        assertEquals(313, r.power(14));
        assertFalse(r.trade(hero, new Roster(), 14));
        assertFalse(Roster.fair(hero, 14));
        assertTrue(Roster.fair(hero, Ultimate.WALGAR.id()));
    }

    @Test
    void shellsComeFromTheTrials() {
        assertEquals(0, UltimateEgg.shells(Challenge.NORMAL, 49, 1, 0));
        assertEquals(0, UltimateEgg.shells(Challenge.NIGHTMARE, 39, 1, 0));
        assertEquals(3, UltimateEgg.shells(Challenge.NIGHTMARE, 40, 1, 0));
        int rush = 0, tower = 0, again = 0;
        for (int floor = 1; floor <= 10; floor++) rush += UltimateEgg.shells(Challenge.RUSH, 4, floor, 0);
        for (int floor = 1; floor <= 20; floor++) {
            tower += UltimateEgg.shells(Challenge.TOWER, 4, floor, 0);
            again += UltimateEgg.shells(Challenge.TOWER, 4, floor, 15);
        }
        assertEquals(5, rush);
        assertEquals(8, tower);
        assertEquals(2, again, "a floor pays once a day");
        assertEquals(5, UltimateEgg.shells(Challenge.RAID, 49, 1, 0));
        assertEquals(0, UltimateEgg.shells(Challenge.RAID, 49, 1, 1));
        for (Challenge trial : Challenge.TRIALS)
            assertFalse(UltimateEgg.rewards(trial).isEmpty());
    }

    @Test
    void aWeekStartsOnMonday() {
        int monday = (int) java.time.LocalDate.of(2026, 12, 21).toEpochDay();
        assertEquals(
                java.time.DayOfWeek.MONDAY,
                java.time.LocalDate.ofEpochDay(monday).getDayOfWeek());
        for (int day = 0; day < 7; day++) assertEquals(Shells.week(monday), Shells.week(monday + day));
        assertEquals(Shells.week(monday) - 1, Shells.week(monday - 1));
        assertEquals(Shells.week(monday) + 1, Shells.week(monday + 7));
    }

    @Test
    void everyUltimateAbilityDoesWhatItsTextSays() {
        for (Ultimate ultimate : Ultimate.values()) {
            Battle b = new Battle(49, 1);
            b.health = 40;
            int strike = 70, before = b.enemy;
            int damage = b.prepareCast(ultimate.id(), 200, strike);
            assertEquals(before, b.enemy, "the hit lands with the attack");
            assertTrue(damage >= strike, ultimate.label);
            switch (ultimate) {
                case WALGAR -> assertTrue(b.health == 60 && b.regen == 3 && b.freeze == 1);
                case KAIRON -> assertTrue(b.freeze == 3 && b.marks == 4);
                case KARMELO -> assertTrue(b.fire == 3 && b.burn == 200);
                case RECHOT -> assertNotNull(b.outcome);
                case ARLEKIN -> {
                    assertEquals(67, b.health);
                    b.prepareCast(ultimate.id(), 200, strike);
                    assertEquals(4, b.freeze);
                    assertEquals(8 * strike, b.prepareCast(ultimate.id(), 200, strike));
                }
                case HETMAN -> assertEquals(7 * strike, damage);
                case ORBIT -> assertEquals(600, b.reflection);
                case TROJPYSK -> assertTrue(b.fire == 3 && b.freeze == 1 && b.marks == 1);
                case ZAROGRZYW -> {
                    assertEquals(2, b.freeze);
                    b.enemy = b.maxEnemy() / 4;
                    assertTrue(b.prepareCast(ultimate.id(), 200, strike) > damage);
                }
                case GIEWONT -> assertEquals(4, b.freeze);
                case ZACMIENIE -> assertTrue(b.fire == 2 && b.burn == 200 && b.freeze == 2 && damage == 3 * strike);
                case OLBRZYMY -> assertTrue(b.shield == 16 && damage == 5 * strike);
                case LESZY -> assertTrue(b.marks == 3 && b.regen == 3);
                case TWARDOWSKI -> assertTrue(b.reflection == 400 && b.marks == 2);
                case SMOCZA_JAMA -> assertTrue(b.fire == 4 && b.burn == 200 && b.freeze == 1);
            }
        }
        // The cauldron has four potions.
        Set<String> potions = new HashSet<>();
        Battle b = new Battle(49, 1);
        for (int i = 0; i < 200; i++) {
            b.prepareCast(Ultimate.RECHOT.id(), 200, 70);
            potions.add(b.outcome);
        }
        assertEquals(4, potions.size());
        b.prepareCast(0, 10, 10);
        assertNull(b.outcome, "an ordinary ability has no surprise");
    }

    @Test
    void anUltimateCompanionCountsForEveryElementItHas() {
        Roster r = new Roster();
        r.team.clear();
        r.team.addAll(List.of(Ultimate.KARMELO.id(), Ultimate.HETMAN.id(), Ultimate.WALGAR.id()));
        assertTrue(Affinity.WIND.trio(r));
        assertFalse(Affinity.FIRE.trio(r));
        // Fire and wind in one companion are no pair by themselves, fire here and wind there are.
        assertFalse(SynergyView.paired(List.of(Ultimate.KARMELO.id()), Affinity.Pair.TORNADO));
        assertTrue(SynergyView.paired(r.team, Affinity.Pair.TORNADO));
        assertFalse(Affinity.Pair.TORNADO.matches(Ultimate.KARMELO.id(), Ultimate.KARMELO.id()));
        for (Ultimate ultimate : Ultimate.values()) {
            assertTrue(ultimate.elements.size() >= 2, ultimate.label);
            var trio = SynergyView.trio(r, ultimate.id());
            assertTrue(ultimate.elements.contains(trio.element()));
            assertNotNull(SynergyView.combo(r, ultimate.id()));
        }
        assertEquals(
                SynergyView.State.ACTIVE,
                SynergyView.trio(r, Ultimate.WALGAR.id()).state());
    }
}
