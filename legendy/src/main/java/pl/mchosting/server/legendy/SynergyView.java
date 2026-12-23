package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * What the companion menu says about synergies, computed from the roster only (no Bukkit), so it is tested and
 * always matches {@link Affinity#enhance}: the trio of one element (three or more companions of that element in
 * the team) and the element pairs (both elements in the team, abilities used one after the other).
 */
final class SynergyView {
    private SynergyView() {}

    /** A companion needs this many of its element in the team for the trio bonus. */
    static final int TRIO = 3;

    /** How a synergy or a companion stands for the selected companion. Colour and symbol always go together. */
    enum State {
        /** Works now. */
        ACTIVE("✓", "aktywne"),
        /** One change in the team turns it on. */
        AVAILABLE("○", "możliwe"),
        /** A companion from the collection that fits. */
        MATCH("◆", "pasuje"),
        /** Nobody in the collection can turn it on yet. */
        LOCKED("✗", "niedostępne"),
        /** The team loses it with the planned change. */
        LOSS("✗", "stracisz");
        final String symbol, word;

        State(String symbol, String word) {
            this.symbol = symbol;
            this.word = word;
        }
    }

    /** One synergy: a trio (pair null) or a pair (element null). */
    record Bond(Affinity element, Affinity.Pair pair) {
        static Bond trio(Affinity element) {
            return new Bond(element, null);
        }

        static Bond of(Affinity.Pair pair) {
            return new Bond(null, pair);
        }

        String name() {
            return pair != null ? pair.name : "Trio " + element.trio;
        }
    }

    /** One chip of the "active synergies" strip: an element with its count in the team, or an active pair. */
    record Chip(Affinity element, Affinity.Pair pair, int count) {
        boolean active() {
            return pair != null || count >= TRIO;
        }
    }

    static Affinity.Pair pairOf(Affinity element) {
        for (Affinity.Pair p : Affinity.Pair.values()) if (p.a == element || p.b == element) return p;
        throw new IllegalStateException("No pair for " + element);
    }

    static Affinity partner(Affinity element) {
        Affinity.Pair p = pairOf(element);
        return p.a == element ? p.b : p.a;
    }

    static int count(List<Integer> team, Affinity element) {
        return (int) team.stream().filter(element::in).count();
    }

    /** Whether two companions of the team make the pair, each with its own element. */
    static boolean paired(List<Integer> team, Affinity.Pair pair) {
        for (int x : team) for (int y : team) if (pair.matches(x, y)) return true;
        return false;
    }

    /** The synergies a team has: trios of three or more and pairs with both elements. */
    static Set<Bond> active(List<Integer> team) {
        Set<Bond> bonds = new LinkedHashSet<>();
        for (Affinity element : Affinity.values()) if (count(team, element) >= TRIO) bonds.add(Bond.trio(element));
        for (Affinity.Pair p : Affinity.Pair.values()) if (paired(team, p)) bonds.add(Bond.of(p));
        return bonds;
    }

    /**
     * The strip under the team, most useful first: active trios, active pairs, then the other elements by count.
     * At most {@code limit}; the rest is in the tooltip of the strip.
     */
    static List<Chip> chips(List<Integer> team, int limit) {
        List<Chip> all = new ArrayList<>();
        for (Affinity element : Affinity.values()) {
            int n = count(team, element);
            if (n >= TRIO) all.add(new Chip(element, null, n));
        }
        for (Affinity.Pair p : Affinity.Pair.values()) if (paired(team, p)) all.add(new Chip(null, p, 2));
        List<Chip> rest = new ArrayList<>();
        for (Affinity element : Affinity.values()) {
            int n = count(team, element);
            if (n > 0 && n < TRIO) rest.add(new Chip(element, null, n));
        }
        rest.sort(Comparator.comparingInt(Chip::count).reversed());
        all.addAll(rest);
        return all.subList(0, Math.min(limit, all.size()));
    }

    /** What changes in the team's synergies: gained and lost ones. */
    record Change(List<Bond> gained, List<Bond> lost) {
        boolean none() {
            return gained.isEmpty() && lost.isEmpty();
        }
    }

    /**
     * The change of putting {@code in} on the team in place of {@code out}; {@code out} -1 adds {@code in}, {@code in}
     * -1 removes {@code out}.
     */
    static Change change(List<Integer> team, int in, int out) {
        List<Integer> after = new ArrayList<>(team);
        int index = out < 0 ? -1 : after.indexOf(out);
        if (in < 0) after.remove(Integer.valueOf(out));
        else if (index >= 0) after.set(index, in);
        else if (!after.contains(in)) after.add(in);
        Set<Bond> before = active(team), now = active(after);
        List<Bond> gained = new ArrayList<>(), lost = new ArrayList<>();
        for (Bond b : now) if (!before.contains(b)) gained.add(b);
        for (Bond b : before) if (!now.contains(b)) lost.add(b);
        return new Change(gained, lost);
    }

    /** The trio of the selected companion's element. */
    record Trio(Affinity element, State state, List<Integer> members, List<Integer> candidates, int missing) {}

    /** The trio of the companion; of one with more elements the one that is nearest. */
    static Trio trio(Roster r, int hero) {
        Trio best = null;
        for (Affinity element : Affinity.all(hero)) {
            Trio trio = trio(r, hero, element);
            if (best == null
                    || trio.state.ordinal() < best.state.ordinal()
                    || trio.state == best.state && trio.missing < best.missing) best = trio;
        }
        return best;
    }

    private static Trio trio(Roster r, int hero, Affinity element) {
        List<Integer> members = new ArrayList<>();
        for (int id : r.team) if (element.in(id)) members.add(id);
        List<Integer> candidates = owned(r, element);
        int reach = members.size() + candidates.size();
        int missing = Math.max(0, TRIO - members.size());
        // Swapping out companions of other elements is always allowed, so only the collection limits the trio.
        State state =
                members.size() >= TRIO ? State.ACTIVE : r.owns(hero) && reach >= TRIO ? State.AVAILABLE : State.LOCKED;
        return new Trio(element, state, members, candidates, missing);
    }

    /** The element pair of the selected companion. */
    record Combo(Affinity.Pair pair, Affinity partner, State state, List<Integer> inTeam, List<Integer> owned) {}

    /** The pair of the companion; of one with more elements the one that is nearest. */
    static Combo combo(Roster r, int hero) {
        Combo best = null;
        for (Affinity element : Affinity.all(hero)) {
            Combo combo = combo(r, hero, element);
            if (best == null || combo.state.ordinal() < best.state.ordinal()) best = combo;
        }
        return best;
    }

    private static Combo combo(Roster r, int hero, Affinity element) {
        Affinity other = partner(element);
        List<Integer> inTeam = new ArrayList<>();
        for (int id : r.team) if (id != hero && other.in(id)) inTeam.add(id);
        List<Integer> owned = new ArrayList<>(owned(r, other));
        owned.remove(Integer.valueOf(hero));
        State state;
        if (!r.owns(hero)) state = State.LOCKED;
        else if (r.team.contains(hero) && !inTeam.isEmpty()) state = State.ACTIVE;
        else if (!inTeam.isEmpty() || !owned.isEmpty()) state = State.AVAILABLE;
        else state = State.LOCKED;
        return new Combo(pairOf(element), other, state, inTeam, owned);
    }

    /** Owned companions of {@code element} that are not on the team, strongest first. */
    static List<Integer> owned(Roster r, Affinity element) {
        List<Integer> found = new ArrayList<>();
        for (int id = 0; id < Roster.NAMES.length; id++)
            if (r.owns(id) && !r.team.contains(id) && element.in(id)) found.add(id);
        found.sort(Comparator.comparingInt(r::power).reversed().thenComparingInt(id -> id));
        return found;
    }

    /** Companions of {@code element} in the whole collection (owned or not). */
    static int total(Affinity element) {
        int n = 0;
        for (int id = 0; id < Roster.NAMES.length; id++) if (element.in(id)) n++;
        return n;
    }

    /** The trio bonus of {@code element} when a companion with {@code power} uses its ability (as in enhance). */
    static String trioEffect(Affinity element, int power) {
        return switch (element) {
            case FIRE -> "podpalenie: " + power + " obrażeń 3 razy";
            case WIND -> "+16 energii ultimate";
            case WATER -> "+9 ❤ dla drużyny";
            case STORM -> "+1 znak podwójnego trafienia";
            case ICE -> "+1 s zamrożenia (do 5 s)";
            case SHADOW -> "dodatkowy cios za " + power * 2;
        };
    }

    /** The pair bonus when the second ability comes from a companion with {@code power} (as in enhance). */
    static String pairEffect(Affinity.Pair pair, int power) {
        return switch (pair) {
            case TORNADO -> "+" + power * 3 + " obrażeń, obszar 6 bloków";
            case CHAIN -> "+" + power * 2 + " obrażeń i 3 znaki, obszar 6 bloków";
            case ECLIPSE -> "+2 s zamrożenia (do 5 s) i +13 osłony";
        };
    }

    /** The elements present in a team, for tooltips. */
    static Set<Affinity> elements(List<Integer> team) {
        Set<Affinity> found = EnumSet.noneOf(Affinity.class);
        for (int id : team) found.addAll(Affinity.all(id));
        return found;
    }
}
