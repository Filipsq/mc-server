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
        var chips = SynergyView.chips(team, 3);
        assertEquals(Affinity.ICE, chips.get(0).element());
        assertTrue(chips.get(0).active());
        assertEquals(Affinity.Pair.ECLIPSE, chips.get(1).pair());
        assertEquals(Affinity.SHADOW, chips.get(2).element());
        assertEquals(1, chips.get(2).count());
        assertFalse(chips.get(2).active());
        assertTrue(SynergyView.chips(List.of(0), 0).isEmpty());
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
    void collectionFiltersSortsAndPages() {
        Roster r = owning(20, 100, 3);
        r.stars[100] = 5;
        var all = CompanionBook.list(r, CompanionBook.Filter.ALL, CompanionBook.Sort.OWNED);
        assertEquals(Roster.NAMES.length, all.size());
        assertEquals(List.of(0, 3, 20, 100), all.subList(0, 4));
        assertEquals(7, CompanionBook.pages(all.size()));
        assertEquals(Roster.NAMES.length - 6 * 27, CompanionBook.page(all, 99).size());
        assertEquals(27, CompanionBook.page(all, -3).size());
        var power = CompanionBook.list(r, CompanionBook.Filter.MINE, CompanionBook.Sort.POWER);
        assertEquals(100, power.getFirst());
        assertEquals(4, power.size());
        var number = CompanionBook.list(r, CompanionBook.Filter.ALL, CompanionBook.Sort.NUMBER);
        assertEquals(0, number.get(0));
        assertEquals(1, number.get(1));
        assertEquals(
                Roster.NAMES.length - 4,
                CompanionBook.list(r, CompanionBook.Filter.MISSING, CompanionBook.Sort.OWNED)
                        .size());
        for (var f : CompanionBook.Filter.values()) {
            if (f.element != null)
                for (int id : CompanionBook.list(r, f, CompanionBook.Sort.RARITY)) assertTrue(f.element.in(id));
            assertEquals(f, f.step(1).step(-1));
        }
        assertEquals(3, CompanionBook.pageOf(all, all.get(3 * 27 + 5)));
        assertEquals(1, CompanionBook.pages(0));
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

    @Test
    void collectionPagesShowEveryCompanionOnce() {
        Roster r = owning(7, 44, 164);
        for (var sort : CompanionBook.Sort.values()) {
            var ids = CompanionBook.list(r, CompanionBook.Filter.ALL, sort);
            Set<Integer> seen = new HashSet<>();
            for (int page = 0; page < CompanionBook.pages(ids.size()); page++)
                for (int id : CompanionBook.page(ids, page)) assertTrue(seen.add(id));
            assertEquals(Roster.NAMES.length, seen.size());
        }
    }
}
