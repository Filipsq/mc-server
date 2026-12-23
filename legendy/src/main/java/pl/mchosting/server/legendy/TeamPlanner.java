package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * "Dobierz drużynę" (Fiq 2026-12-20): a recommended team of up to {@link Roster#TEAM_MAX} owned companions. It weighs each companion's
 * power and the synergies the team turns on (trios of one element, element pairs), so a trio can win over the
 * strongest. It is an approximation (seeds and swaps, not every combination), so the menu calls it a recommendation.
 * Pure: it works on a snapshot and can run off the server thread.
 */
final class TeamPlanner {
    /** One owned companion: its id, power and elements. */
    record Candidate(int id, int power, List<Affinity> elements) {
        Candidate(int id, int power, Affinity element) {
            this(id, power, List.of(element));
        }
    }

    /** Share of the members' power a trio adds (it fires with every ability of the element). */
    static final double TRIO_SHARE = .6;
    /** Share of the weaker partner's power a pair adds (both abilities within 4 s). */
    static final double PAIR_SHARE = .8;

    private TeamPlanner() {}

    /** Score of a team: power plus the value of its synergies. */
    static double score(List<Candidate> team) {
        double power = 0;
        Map<Affinity, List<Candidate>> by = new EnumMap<>(Affinity.class);
        for (Candidate c : team) {
            power += c.power();
            for (Affinity element : c.elements())
                by.computeIfAbsent(element, k -> new ArrayList<>()).add(c);
        }
        double bonus = 0;
        for (var e : by.entrySet())
            if (e.getValue().size() >= SynergyView.TRIO)
                bonus += TRIO_SHARE
                        * e.getValue().stream().mapToInt(Candidate::power).sum();
        for (Affinity.Pair p : Affinity.Pair.values()) bonus += PAIR_SHARE * pair(by.get(p.a), by.get(p.b));
        return power + bonus;
    }

    /** The weaker one of the strongest two companions that make a pair, or 0. */
    private static int pair(List<Candidate> a, List<Candidate> b) {
        int best = 0;
        if (a != null && b != null)
            for (Candidate x : a)
                for (Candidate y : b) if (x != y) best = Math.max(best, Math.min(x.power(), y.power()));
        return best;
    }

    /** The recommended team (ids, strongest first), at most {@code size} of the owned companions. */
    static List<Integer> recommend(List<Candidate> owned, int size) {
        if (owned.isEmpty()) return List.of();
        List<Candidate> sorted = new ArrayList<>(owned);
        sorted.sort(Comparator.comparingInt(Candidate::power).reversed().thenComparingInt(Candidate::id));
        int n = Math.min(size, sorted.size());
        List<List<Candidate>> seeds = new ArrayList<>();
        seeds.add(new ArrayList<>(sorted.subList(0, n)));
        // One seed per element that can make a trio: its three strongest, the rest by power.
        for (Affinity element : Affinity.values()) {
            List<Candidate> of =
                    sorted.stream().filter(c -> c.elements().contains(element)).toList();
            if (of.size() < SynergyView.TRIO || n < SynergyView.TRIO) continue;
            List<Candidate> seed = new ArrayList<>(of.subList(0, SynergyView.TRIO));
            for (Candidate c : sorted) if (seed.size() < n && !seed.contains(c)) seed.add(c);
            seeds.add(seed);
        }
        List<Candidate> best = null;
        double bestScore = -1;
        for (List<Candidate> seed : seeds) {
            List<Candidate> team = improve(seed, sorted);
            double s = score(team);
            if (s > bestScore + 1e-9) {
                best = team;
                bestScore = s;
            }
        }
        List<Candidate> result = new ArrayList<>(best);
        result.sort(Comparator.comparingInt(Candidate::power).reversed().thenComparingInt(Candidate::id));
        return result.stream().map(Candidate::id).toList();
    }

    /** Swaps one member at a time for a better candidate until no single swap helps (at most 50 rounds). */
    private static List<Candidate> improve(List<Candidate> start, List<Candidate> pool) {
        List<Candidate> team = new ArrayList<>(start);
        double current = score(team);
        for (int round = 0; round < 50; round++) {
            boolean better = false;
            for (int i = 0; i < team.size(); i++)
                for (Candidate c : pool) {
                    if (team.contains(c)) continue;
                    Candidate old = team.set(i, c);
                    double s = score(team);
                    if (s > current + 1e-9) {
                        current = s;
                        better = true;
                    } else team.set(i, old);
                }
            if (!better) break;
        }
        return team;
    }
}
