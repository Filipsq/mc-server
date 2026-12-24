package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.Roster.TeamChange;
import pl.mchosting.server.legendy.SynergyView.Bond;
import pl.mchosting.server.legendy.SynergyView.State;

final class CompanionTeamTest {
    /** Ids by element (hero % 15): ICE 0,2,14  WIND 1,7  FIRE 3,10,11  STORM 4,9  SHADOW 5,13  WATER 6,8,12. */
    private static Roster owning(int... ids) {
        Roster r = new Roster();
        for (int id : ids) r.xp[id] = 1;
        return r;
    }

    @Test
    void equipNeedsOwnershipRoomAndNoDuplicate() {
        Roster r = owning(1, 2, 3, 4, 5);
        assertEquals(TeamChange.NOT_OWNED, r.equip(6));
        assertEquals(TeamChange.IN_TEAM, r.equip(0));
        assertEquals(TeamChange.DONE, r.equip(1));
        assertEquals(TeamChange.DONE, r.equip(2));
        assertEquals(TeamChange.FULL, r.equip(3));
        assertEquals(List.of(0, 1, 2), r.team);
        assertEquals(TeamChange.NOT_OWNED, r.equip(-1));
        assertEquals(TeamChange.NOT_OWNED, r.equip(Roster.NAMES.length));
    }

    @Test
    void unequipKeepsTheLastCompanion() {
        Roster r = owning(1);
        assertEquals(TeamChange.LAST, r.unequip(0));
        assertEquals(TeamChange.NOT_IN_TEAM, r.unequip(1));
        r.equip(1);
        assertEquals(TeamChange.DONE, r.unequip(0));
        assertEquals(List.of(1), r.team);
        assertEquals(TeamChange.LAST, r.unequip(1));
    }

    @Test
    void replaceKeepsTheSlotAndRejectsBadSwaps() {
        Roster r = owning(1, 2, 3, 4);
        r.equip(1);
        r.equip(2);
        assertEquals(TeamChange.DONE, r.replace(1, 4));
        assertEquals(List.of(0, 4, 2), r.team);
        assertEquals(TeamChange.IN_TEAM, r.replace(4, 2));
        assertEquals(TeamChange.IN_TEAM, r.replace(4, 4));
        assertEquals(TeamChange.NOT_IN_TEAM, r.replace(3, 1));
        assertEquals(TeamChange.NOT_OWNED, r.replace(4, 9));
        assertEquals(List.of(0, 4, 2), r.team);
        assertEquals(r.save(), Roster.load(r.save()).save());
        assertEquals(r.team, Roster.load(r.save()).team);
    }

    @Test
    void oldSavesStillLoadTheSameTeam() {
        // Format 4 as written before this change: gems, unlocked, pity, 165 x (xp, stars, copies), 8 x mastery, team.
        StringBuilder old = new StringBuilder("4,320,3,7");
        for (int id = 0; id < 165; id++)
            old.append(',')
                    .append(id < 4 ? 15 : 0)
                    .append(',')
                    .append(id == 2 ? 1 : 0)
                    .append(",0");
        old.append(",0,0".repeat(8)).append(",2,0,3");
        Roster r = Roster.load(old.toString());
        assertEquals(List.of(2, 0, 3), r.team);
        assertEquals(320, r.gems);
        assertEquals(1, r.stars[2]);
        // Saved again in the current format: the shared egg counter (7) went to every egg.
        assertEquals(7, r.pity[42]);
        assertEquals(r.save(), Roster.load(r.save()).save());
    }

    /** A save of a player whose team had four companions. */
    private static Roster fromFour(Roster r, Integer... team) {
        String save = r.save();
        return Roster.load(save.substring(0, save.length() - 1) + ""
                + String.join(
                        ",", java.util.Arrays.stream(team).map(String::valueOf).toList()));
    }

    @Test
    void aTeamOfFourKeepsItsBestThreeAndLosesNobody() {
        Roster r = owning(1, 6, 13);
        r.xp[6] = 200;
        r.stars[1] = 2;
        r.copies[1] = 3;
        Roster now = fromFour(r, 0, 1, 6, 13);
        assertEquals(Roster.TEAM_MAX, now.team.size());
        assertEquals(1, now.benched.size());
        int out = now.benched.getFirst();
        for (int id : List.of(0, 1, 6, 13)) assertTrue(now.owns(id) && (now.team.contains(id) || id == out));
        for (int id : now.team) assertTrue(now.power(id) >= now.power(out) || out != 0);
        assertEquals(2, now.stars[1]);
        assertEquals(3, now.copies[1]);
        assertEquals(200, now.xp[6]);
        // The next time there is nothing left to tell.
        assertEquals(List.of(), Roster.load(now.save()).benched);
        // The trio of ice stays together, though the one of fire alone is a little stronger than each of them.
        Roster ice = owning(2, 14, 3);
        ice.xp[3] = 150;
        assertEquals(List.of(3), fromFour(ice, 0, 3, 2, 14).benched);
    }

    @Test
    void threeCompanionsAreAsStrongAsFourWere() {
        Roster r = new Roster();
        for (int id = 0; id < Roster.NAMES.length; id += 7)
            for (int xp : new int[] {1, 100, 290, 490})
                for (int stars = 0; stars <= Roster.MAX_STARS; stars++) {
                    r.xp[id] = xp;
                    r.stars[id] = stars;
                    int before = 5 + (Ultimate.of(id) != null ? Ultimate.BONUS : Roster.rank(id) * 2) + r.level(id);
                    assertEquals(4 * before, 3 * r.basePower(id), 1.5);
                    assertEquals(4 * before * (2 + stars) / 2.0, 3 * r.power(id), 1.5);
                }
    }

    @Test
    void activeSynergiesFollowEnhance() {
        // Three ice companions: the ice trio; ice and shadow: the frost abyss pair.
        List<Integer> team = List.of(0, 2, 14, 5);
        assertEquals(Set.of(Bond.trio(Affinity.ICE), Bond.of(Affinity.Pair.ECLIPSE)), SynergyView.active(team));
        Roster r = owning(2, 14, 5);
        r.team.clear();
        r.team.addAll(team);
        assertTrue(Affinity.ICE.trio(r));
        assertFalse(Affinity.SHADOW.trio(r));
        assertEquals(Set.of(), SynergyView.active(List.of(0)));
    }

    @Test
    void theStrengthOfATeamCountsExactlyItsBonuses() {
        assertEquals(9, Bond.ALL.size());
        for (Bond bond : Bond.ALL) assertEquals(bond, Bond.ALL.get(bond.number()));
        Roster r = new Roster();
        for (int id = 0; id < Roster.NAMES.length; id++) r.xp[id] = 1 + id % 9 * 40;
        // Every team of neighbours, the ultimate ones with two and three elements among them.
        for (int first = 0; first < Roster.NAMES.length - 2; first++) {
            List<Integer> team = List.of(first, first + 1, first + 2);
            Set<Bond> active = SynergyView.active(team);
            for (Bond bond : Bond.ALL)
                assertEquals(active.contains(bond), r.worth(team, bond) > 0, () -> team + " " + bond.name());
            int power = team.stream().mapToInt(r::power).sum();
            int worth = Bond.ALL.stream().mapToInt(b -> r.worth(team, b)).sum();
            assertEquals(power + worth, r.strength(team));
        }
    }

    @Test
    void swapShowsGainsAndLosses() {
        List<Integer> team = List.of(0, 2, 14, 3);
        // Wind for fire: the tornado needs fire, so nothing is gained.
        var change = SynergyView.change(team, 1, 3);
        assertTrue(change.none());
        // Fire for ice: trio lost, no pair (fire + fire).
        change = SynergyView.change(List.of(0, 2, 14, 1), 3, 14);
        assertEquals(List.of(Bond.trio(Affinity.ICE)), change.lost());
        assertEquals(List.of(Bond.of(Affinity.Pair.TORNADO)), change.gained());
        // Adding to a team with room, and removing.
        assertEquals(
                List.of(Bond.of(Affinity.Pair.TORNADO)),
                SynergyView.change(List.of(3), 1, -1).gained());
        assertEquals(
                List.of(Bond.of(Affinity.Pair.TORNADO)),
                SynergyView.change(List.of(3, 1), -1, 1).lost());
    }

    @Test
    void detailStatesForTheSelectedCompanion() {
        Roster r = owning(3, 1, 10, 11, 7);
        r.equip(3);
        // Fire 3 in team, fire 10 and 11 owned: the trio is one change away; wind owned but not in team: pair
        // available.
        var trio = SynergyView.trio(r, 3);
        assertEquals(State.AVAILABLE, trio.state());
        assertEquals(List.of(3), trio.members());
        assertEquals(List.of(11, 10), trio.candidates());
        assertEquals(2, trio.missing());
        var combo = SynergyView.combo(r, 3);
        assertEquals(Affinity.Pair.TORNADO, combo.pair());
        assertEquals(State.AVAILABLE, combo.state());
        r.equip(1);
        assertEquals(State.ACTIVE, SynergyView.combo(r, 3).state());
        assertEquals(List.of(1), SynergyView.combo(r, 3).inTeam());
        // Not owned: nothing can be turned on with it.
        assertEquals(State.LOCKED, SynergyView.combo(r, 6).state());
        assertEquals(State.LOCKED, SynergyView.trio(owning(), 4).state());
        // Water: nobody owned of storm or water.
        Roster lone = owning(6);
        assertEquals(State.LOCKED, SynergyView.combo(lone, 6).state());
        assertEquals(State.LOCKED, SynergyView.trio(lone, 6).state());
    }

    @Test
    void effectsUseTheCompanionsPower() {
        assertEquals("+30 obrażeń, obszar 6 bloków", SynergyView.pairEffect(Affinity.Pair.TORNADO, 10));
        assertEquals("dodatkowy cios za 14", SynergyView.trioEffect(Affinity.SHADOW, 7));
        for (Affinity a : Affinity.values()) {
            assertEquals(a, SynergyView.partner(SynergyView.partner(a)));
            assertTrue(SynergyView.total(a) > 0);
        }
    }

    @Test
    void theCollectionStartsWithTheTeamAndThenTheStrongest() {
        Roster r = owning(20, 100, 3, 10);
        r.stars[100] = 5;
        r.stars[20] = 3;
        r.team.clear();
        r.team.addAll(List.of(3, 0));
        assertEquals(List.of(3, 0, 100, 20, 10), CompanionBook.mine(r, null));
        assertEquals(
                CompanionBook.owned(r, null).size(), CompanionBook.mine(r, null).size());
        assertEquals(100, CompanionBook.owned(r, null).getFirst());
        assertEquals(List.of(3, 100, 10), CompanionBook.mine(r, Affinity.FIRE));
        assertEquals(List.of(), CompanionBook.spare(r, null));
        r.copies[10] = 2;
        assertEquals(List.of(10), CompanionBook.spare(r, null));
        assertEquals(List.of(), CompanionBook.spare(r, Affinity.ICE));
    }

    @Test
    void theChoiceStartsWithWhoHelpsTheTeamMost() {
        // Two of ice and one of fire: the third of ice helps more than a stronger one of water.
        Roster r = owning(2, 3, 14, 6);
        while (r.power(6) <= r.power(14)) r.xp[6] += 10;
        r.team.clear();
        r.team.addAll(List.of(0, 2, 3));
        var choices = CompanionBook.choices(r, 3, null);
        assertEquals(
                List.of(14, 6), choices.stream().map(CompanionBook.Choice::hero).toList());
        for (var choice : choices)
            assertEquals(r.strength(SynergyView.after(r.team, choice.hero(), 3)) - r.strength(r.team), choice.gain());
        assertEquals(1, CompanionBook.choices(r, 3, Affinity.WATER).size());
        // Onto a free place anybody is a gain.
        r.team.remove(Integer.valueOf(3));
        for (var choice : CompanionBook.choices(r, -1, null)) assertTrue(choice.gain() >= r.power(choice.hero()));
    }

    @Test
    void pagesHoldEverythingOnce() {
        List<Integer> ids = java.util.stream.IntStream.range(0, 31).boxed().toList();
        assertEquals(3, CompanionBook.pages(ids.size(), CompanionBook.PAGE));
        assertEquals(1, CompanionBook.pages(0, CompanionBook.PAGE));
        assertEquals(1, CompanionBook.pages(12, CompanionBook.PAGE));
        assertEquals(7, CompanionBook.page(ids, 2, CompanionBook.PAGE).size());
        assertEquals(List.of(), CompanionBook.page(ids, 5, CompanionBook.PAGE));
        // The album: the fifteen of the beginning, ten regions, the ultimate ones.
        assertEquals(12, CompanionBook.ALBUM_PAGES);
        Set<Integer> seen = new HashSet<>();
        for (int page = 0; page < CompanionBook.ALBUM_PAGES; page++)
            for (int id : CompanionBook.album(page)) assertTrue(seen.add(id));
        assertEquals(Roster.NAMES.length, seen.size());
        assertEquals(Roster.ULTIMATE, CompanionBook.album(11).getFirst());
        assertEquals(2, CompanionBook.found(owning(7), List.of(0, 7, 9)));
    }

    @Test
    void everyCompanionCanBeHatchedSomewhere() {
        Set<Integer> eggs = new HashSet<>();
        for (int id = 0; id < Roster.ULTIMATE; id++) {
            var source = CompanionBook.source(id);
            assertNotNull(source, "companion " + id);
            assertTrue(source.chance() > 0);
            eggs.add(source.egg());
        }
        assertTrue(eggs.size() > 10);
        for (Ultimate ultimate : Ultimate.values()) assertNull(CompanionBook.source(ultimate.id()));
        assertEquals("30%", CompanionBook.percent(30000));
        assertEquals("0,9%", CompanionBook.percent(900));
        assertEquals("0,001%", CompanionBook.percent(1));
        assertEquals("13,4%", CompanionBook.percent(13400));
    }
}
