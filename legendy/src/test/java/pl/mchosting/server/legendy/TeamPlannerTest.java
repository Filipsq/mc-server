package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.SynergyView.Bond;
import pl.mchosting.server.legendy.TeamPlanner.Candidate;

final class TeamPlannerTest {
    private static Candidate one(int id, int power, Affinity element) {
        return new Candidate(id, power, EnumSet.of(element));
    }

    private static final List<Candidate> OWNED = List.of(
            one(1, 100, Affinity.FIRE),
            one(2, 99, Affinity.WATER),
            one(3, 98, Affinity.STORM),
            one(4, 97, Affinity.SHADOW),
            one(5, 90, Affinity.ICE),
            one(6, 90, Affinity.ICE),
            one(7, 90, Affinity.ICE));

    @Test
    void theStrengthIsThePowerWithTheWorthOfTheBonuses() {
        var fire = one(1, 50, Affinity.FIRE);
        var wind = one(2, 40, Affinity.WIND);
        var water = one(3, 40, Affinity.WATER);
        assertEquals(90, TeamPlanner.strength(List.of(fire, water)));
        // Two elements are worth 80% of the weaker companion.
        assertEquals(90 + 32, TeamPlanner.strength(List.of(fire, wind)));
        assertEquals(32, TeamPlanner.worth(List.of(wind, fire), Bond.of(Affinity.Pair.TORNADO)));
        // Three of one element: 60% of all three.
        var ice = List.of(one(5, 10, Affinity.ICE), one(6, 20, Affinity.ICE), one(7, 30, Affinity.ICE));
        assertEquals(60 + 36, TeamPlanner.strength(ice));
        assertEquals(0, TeamPlanner.worth(ice.subList(0, 2), Bond.trio(Affinity.ICE)));
        assertEquals(0, TeamPlanner.strength(List.of()));
    }

    @Test
    void aBonusBeatsTheStrongestWhenItIsWorthMore() {
        List<Integer> team = TeamPlanner.best(OWNED, List.of(), null);
        assertEquals(new HashSet<>(List.of(5, 6, 7)), new HashSet<>(team));
    }

    @Test
    void withoutBonusesTheStrongestPlay() {
        List<Candidate> owned = new ArrayList<>();
        Affinity[] spread = {Affinity.FIRE, Affinity.WATER, Affinity.ICE, Affinity.FIRE, Affinity.WATER};
        for (int i = 0; i < 5; i++) owned.add(one(i, 10 + i * 50, spread[i]));
        assertEquals(List.of(4, 3, 2), TeamPlanner.best(owned, List.of(), null));
    }

    @Test
    void smallCollectionsAndEmptyOnes() {
        assertEquals(List.of(), TeamPlanner.best(List.of(), List.of(), null));
        assertEquals(List.of(3), TeamPlanner.best(List.of(one(3, 5, Affinity.WIND)), List.of(), null));
    }

    @Test
    void aTeamWithAChosenBonus() {
        List<Integer> team = TeamPlanner.best(OWNED, List.of(5, 6, 7), Bond.of(Affinity.Pair.CHAIN));
        assertEquals(new HashSet<>(List.of(1, 2, 3)), new HashSet<>(team));
        // Nobody of wind: that pair cannot be had.
        assertEquals(List.of(), TeamPlanner.best(OWNED, List.of(5, 6, 7), Bond.of(Affinity.Pair.TORNADO)));
    }

    @Test
    void whoStaysKeepsTheirPlaceAndNobodyIsSwappedForNothing() {
        assertEquals(List.of(6, 5, 7), TeamPlanner.best(OWNED, List.of(6, 5, 7), null));
        assertEquals(List.of(1, 5, 9), TeamPlanner.seated(List.of(4, 5, 6), List.of(5, 1, 9)));
        assertEquals(List.of(4, 9, 6), TeamPlanner.seated(List.of(4, 5, 6), List.of(6, 9, 4)));
        assertEquals(List.of(2, 7, 1), TeamPlanner.seated(List.of(2), List.of(7, 1, 2)));
        // Two teams just as strong: the one the player has stays.
        List<Candidate> equal = new ArrayList<>();
        for (int i = 0; i < 6; i++) equal.add(one(i, 50, Affinity.FIRE));
        assertEquals(List.of(5, 3, 4), TeamPlanner.best(equal, List.of(5, 3, 4), null));
    }

    @Test
    void noOtherTeamIsStronger() {
        Random random = new Random(24);
        for (int round = 0; round < 60; round++) {
            List<Candidate> owned = new ArrayList<>();
            for (int id = 0; id < 3 + round % 14; id++) {
                List<Affinity> elements = new ArrayList<>(List.of(Affinity.values()));
                java.util.Collections.shuffle(elements, random);
                int many = random.nextInt(6) == 0 ? 2 : 1;
                owned.add(new Candidate(id, 1 + random.nextInt(120), EnumSet.copyOf(elements.subList(0, many))));
            }
            int most = 0;
            for (Candidate a : owned)
                for (Candidate b : owned)
                    for (Candidate c : owned)
                        if (a.id() < b.id() && b.id() < c.id())
                            most = Math.max(most, TeamPlanner.strength(List.of(a, b, c)));
            List<Integer> team = TeamPlanner.best(owned, List.of(), null);
            assertEquals(3, new HashSet<>(team).size());
            assertEquals(
                    most,
                    TeamPlanner.strength(
                            owned.stream().filter(c -> team.contains(c.id())).toList()),
                    "round " + round);
        }
    }
}
