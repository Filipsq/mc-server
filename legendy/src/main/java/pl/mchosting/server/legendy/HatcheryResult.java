package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import pl.mchosting.server.legendy.SynergyView.Bond;

/**
 * What the result window says about a freshly hatched companion: how it compares with the team and which synergies it
 * has or would bring. Uses the same numbers as the collection ({@link Roster#power}, {@link SynergyView}). Pure.
 */
final class HatcheryResult {
    /** One distinct companion of a hatch with how many times it came out. */
    record Drop(int hero, int amount, boolean fresh) {}

    /**
     * The companion against the team: its power, the team's weakest member, how many team members it beats and what
     * "equip" would do.
     */
    record Compare(int power, int weakest, int weakestPower, int beaten, boolean inTeam, boolean room) {
        /** True when it would make the team stronger in place of the weakest member. */
        boolean upgrade() {
            return !inTeam && power > weakestPower;
        }
    }

    /** The distinct companions of a hatch, rarest first (ties: first hatched first). */
    static List<Drop> drops(List<Integer> pulls, List<Boolean> fresh) {
        Map<Integer, int[]> seen = new LinkedHashMap<>();
        for (int i = 0; i < pulls.size(); i++) {
            int[] entry = seen.computeIfAbsent(pulls.get(i), hero -> new int[2]);
            entry[0]++;
            if (i < fresh.size() && fresh.get(i)) entry[1] = 1;
        }
        List<Drop> drops = new ArrayList<>();
        seen.forEach((hero, entry) -> drops.add(new Drop(hero, entry[0], entry[1] == 1)));
        drops.sort((a, b) -> Roster.rank(b.hero()) - Roster.rank(a.hero()));
        return drops;
    }

    static Compare compare(Roster r, int hero) {
        int power = r.power(hero), weakest = -1, beaten = 0;
        for (int id : r.team) {
            if (id == hero) continue;
            if (weakest < 0 || r.power(id) < r.power(weakest)) weakest = id;
            if (power > r.power(id)) beaten++;
        }
        return new Compare(
                power,
                weakest,
                weakest < 0 ? 0 : r.power(weakest),
                beaten,
                r.team.contains(hero),
                r.team.size() < Roster.TEAM_MAX);
    }

    /** The comparison with the team in words (MiniMessage lines). */
    static List<String> teamLines(Roster r, int hero) {
        Compare c = compare(r, hero);
        List<String> lines = new ArrayList<>();
        lines.add("<#F1F5FF>Siła: <#F6C453>" + c.power());
        if (c.inTeam()) {
            lines.add("<#64E99B>✓ Jest w Twojej drużynie");
            return lines;
        }
        int others = r.team.size();
        lines.add("<#9AA8C4>Silniejszy od <#F1F5FF>" + c.beaten() + " z " + others + "<#9AA8C4> w drużynie");
        if (c.weakest() >= 0)
            lines.add("<#9AA8C4>Najsłabszy w drużynie: <#F1F5FF>" + Roster.NAMES[c.weakest()] + " <#9AA8C4>• siła "
                    + c.weakestPower());
        if (c.room()) lines.add("<#64E99B>✓ Masz wolne miejsce w drużynie");
        else if (c.upgrade())
            lines.add("<#64E99B>▲ Wzmocni drużynę o " + (c.power() - c.weakestPower()) + " siły (za najsłabszego)");
        else lines.add("<#9AA8C4>○ Nie jest silniejszy od nikogo z drużyny");
        return lines;
    }

    /** The companion's two synergies and what putting it on the team would change (MiniMessage lines). */
    static List<String> synergyLines(Roster r, int hero) {
        List<String> lines = new ArrayList<>();
        var trio = SynergyView.trio(r, hero);
        lines.add(state(trio.state()) + " Trio " + trio.element().trio + " <#9AA8C4>• "
                + Math.min(SynergyView.TRIO, trio.members().size()) + "/" + SynergyView.TRIO + " "
                + trio.element().label + " w drużynie");
        var combo = SynergyView.combo(r, hero);
        lines.add(state(combo.state()) + " " + combo.pair().name + " <#9AA8C4>• z żywiołem " + combo.partner().label);
        if (!r.team.contains(hero)) {
            Compare c = compare(r, hero);
            var change = SynergyView.change(r.team, hero, c.room() ? -1 : c.weakest());
            if (!change.gained().isEmpty()) lines.add("<#64E99B>✓ Zyskasz: " + names(change.gained()));
            if (!change.lost().isEmpty()) lines.add("<#FF6464>✗ Stracisz: " + names(change.lost()));
            if (change.none()) lines.add("<#9AA8C4>○ Bez zmian w synergiach drużyny");
        }
        return lines;
    }

    private static String state(SynergyView.State state) {
        String color = switch (state) {
            case ACTIVE -> "<#64E99B>";
            case AVAILABLE, MATCH -> "<#5AA9FF>";
            default -> "<#9AA8C4>";
        };
        return color + state.symbol + " " + state.word + ":<#F1F5FF>";
    }

    private static String names(List<Bond> bonds) {
        return String.join(", ", bonds.stream().map(Bond::name).toList());
    }

    private HatcheryResult() {}
}
