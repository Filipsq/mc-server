package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.TeamPlanner.Candidate;

final class TeamPlannerTest {
    @Test
    void aTrioBeatsTheFourStrongestWhenItIsWorthMore() {
        List<Candidate> owned = List.of(
                new Candidate(1, 100, Affinity.FIRE),
                new Candidate(2, 99, Affinity.WATER),
                new Candidate(3, 98, Affinity.STORM),
                new Candidate(4, 97, Affinity.SHADOW),
                new Candidate(5, 90, Affinity.ICE),
                new Candidate(6, 90, Affinity.ICE),
                new Candidate(7, 90, Affinity.ICE));
        List<Integer> team = TeamPlanner.recommend(owned, 4);
        assertEquals(4, team.size());
        assertTrue(team.containsAll(List.of(5, 6, 7)), team.toString());
    }

    @Test
    void withoutSynergiesTheStrongestPlay() {
        List<Candidate> owned = new ArrayList<>();
        Affinity[] spread = {Affinity.FIRE, Affinity.WATER, Affinity.ICE, Affinity.FIRE, Affinity.WATER};
        for (int i = 0; i < 5; i++) owned.add(new Candidate(i, 10 + i * 50, spread[i]));
        List<Integer> team = TeamPlanner.recommend(owned, 4);
        assertFalse(team.contains(0));
        assertEquals(4, team.size());
    }

    @Test
    void smallCollectionsAndEmptyOnes() {
        assertEquals(List.of(), TeamPlanner.recommend(List.of(), 4));
        assertEquals(List.of(3), TeamPlanner.recommend(List.of(new Candidate(3, 5, Affinity.WIND)), 4));
    }

    @Test
    void theScoreCountsPairs() {
        var fire = new Candidate(1, 50, Affinity.FIRE);
        var wind = new Candidate(2, 40, Affinity.WIND);
        var water = new Candidate(3, 40, Affinity.WATER);
        assertTrue(TeamPlanner.score(List.of(fire, wind)) > TeamPlanner.score(List.of(fire, water)));
    }
}
