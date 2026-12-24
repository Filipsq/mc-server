package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import pl.mchosting.server.legendy.SynergyView.Bond;

/**
 * How strong a team is, and the strongest one a player can have ("Najlepsi"). The strength is one number for all
 * windows: the power of the companions and what their bonuses are worth. A bonus has no power of its own, so its worth
 * is a share of the power of those who bring it. Pure.
 */
final class TeamPlanner {
    /** One owned companion: its id, power and elements (as a set of bits, the search looks at them all the time). */
    record Candidate(int id, int power, EnumSet<Affinity> elements) {}

    /** Percent of their power that the bonus of three with one element is worth: it fires with every ability. */
    private static final int TRIO_SHARE = 60;
    /** The same for two elements, of the weaker companion's power: both abilities have to come within 4 s. */
    private static final int PAIR_SHARE = 80;

    private TeamPlanner() {}

    /** The power of a team with the worth of its bonuses. */
    static int strength(List<Candidate> team) {
        int all = 0;
        for (Candidate c : team) all += c.power();
        for (Bond bond : Bond.ALL) all += worth(team, bond);
        return all;
    }

    /** What a bonus adds to the strength of a team, 0 when the team does not have it. */
    static int worth(List<Candidate> team, Bond bond) {
        if (bond.pair() == null) {
            int members = 0, power = 0;
            for (Candidate c : team)
                if (c.elements().contains(bond.element())) {
                    members++;
                    power += c.power();
                }
            return members < SynergyView.TRIO ? 0 : power * TRIO_SHARE / 100;
        }
        int weaker = 0;
        for (Candidate a : team)
            for (Candidate b : team)
                if (a != b
                        && a.elements().contains(bond.pair().a)
                        && b.elements().contains(bond.pair().b))
                    weaker = Math.max(weaker, Math.min(a.power(), b.power()));
        return weaker * PAIR_SHARE / 100;
    }

    /**
     * The strongest team of up to {@link Roster#TEAM_MAX} companions, those who are in it now on their old places. It is
     * another one than {@code now} only when it is stronger.
     *
     * @param with a bonus the team has to have, or null
     * @return the team, or an empty list when nobody has the bonus
     */
    static List<Integer> best(List<Candidate> owned, List<Integer> now, Bond with) {
        List<Candidate> pool = strongest(owned);
        var search = new Search(pool, Math.min(Roster.TEAM_MAX, owned.size()), with);
        search.look(owned.stream().filter(c -> now.contains(c.id())).toList());
        search.extend(0, new ArrayList<>());
        List<Integer> ids = search.best.stream().map(Candidate::id).toList();
        return seated(now, ids);
    }

    /**
     * The three strongest of all that have the same elements, the strongest first: nobody else can be in the best team,
     * as the stronger one of two with the same elements never does worse.
     */
    private static List<Candidate> strongest(List<Candidate> owned) {
        List<Candidate> sorted = new ArrayList<>(owned);
        sorted.sort(Comparator.comparingInt(Candidate::power).reversed().thenComparingInt(Candidate::id));
        Map<Set<Affinity>, Integer> seen = new HashMap<>();
        sorted.removeIf(c -> seen.merge(c.elements(), 1, Integer::sum) > Roster.TEAM_MAX);
        return sorted;
    }

    /** {@code next} with everyone who stays on their old place, and on their old key; the others fill the rest. */
    static List<Integer> seated(List<Integer> now, List<Integer> next) {
        List<Integer> coming = new ArrayList<>(next), seats = new ArrayList<>();
        for (int place = 0; place < next.size(); place++) {
            Integer old = place < now.size() ? now.get(place) : null;
            seats.add(coming.remove(old) ? old : null);
        }
        seats.replaceAll(id -> id != null ? id : coming.removeFirst());
        return List.copyOf(seats);
    }

    /** Goes through all teams of one size. */
    private static final class Search {
        private final List<Candidate> pool;
        private final int size;
        private final Bond with;
        private List<Candidate> best = List.of();
        private int strength = -1;

        Search(List<Candidate> pool, int size, Bond with) {
            this.pool = pool;
            this.size = size;
            this.with = with;
        }

        void look(List<Candidate> team) {
            if (with != null && worth(team, with) == 0) return;
            int now = strength(team);
            if (now <= strength) return;
            strength = now;
            best = List.copyOf(team);
        }

        void extend(int from, List<Candidate> team) {
            if (team.size() == size) {
                look(team);
                return;
            }
            for (int i = from; i < pool.size(); i++) {
                team.add(pool.get(i));
                extend(i + 1, team);
                team.removeLast();
            }
        }
    }
}
