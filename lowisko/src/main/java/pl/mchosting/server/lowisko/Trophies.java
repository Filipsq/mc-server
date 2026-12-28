package pl.mchosting.server.lowisko;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.random.RandomGenerator;

/**
 * The trophies of a player: how often each was won or found, and in which order they want them on their boat. A part of the
 * {@link Journal}.
 */
final class Trophies {

    /** Away from the shore a skull hangs on the line at one bite in so many: the first of a kind sooner than all after it. */
    static final int FIRST = 150;

    static final int AGAIN = 300;

    /** After so many bites without any skull the next one is there for sure. */
    static final int FIRST_SURE = 250;

    static final int AGAIN_SURE = 500;

    /** A trophy that hangs on a boat. */
    record Hung(Trophy trophy, Grade grade) {}

    /**
     * Something was won or found.
     *
     * @param times how often now
     * @param first there was no trophy of this kind before
     * @param better it has a better {@link Grade} than before, or is the first one
     */
    record Rise(Trophy trophy, Grade grade, int times, boolean first, boolean better) {

        /** How often it still has to be won or found for the next grade; 0 for the best. */
        int left() {
            return grade.next().map(next -> next.needs(trophy) - times).orElse(0);
        }
    }

    private final Map<Trophy, Integer> times = new EnumMap<>(Trophy.class);

    /** In the order in which the player wants them on the boat. */
    final Choice<Trophy> order = new Choice<>();

    /** What was caught away from the shore since the last skull. */
    int since;

    /** One that is still before the eyes of the player and not yet on the boat, or null. It counts already. */
    private Trophy coming;

    /** How often it was won or found. */
    int times(Trophy trophy) {
        return times.getOrDefault(trophy, 0);
    }

    Optional<Grade> grade(Trophy trophy) {
        return Grade.of(trophy, times(trophy));
    }

    int kinds() {
        return times.size();
    }

    /** What hangs on this boat, the best place first. */
    List<Hung> hung(Boat boat) {
        return order.first(Mount.of(boat).size()).stream()
                .map(trophy -> new Hung(trophy, grade(trophy).orElseThrow()))
                .toList();
    }

    /** Something won is shown to the player first; the place on the boat stays empty until {@link #arrived}. */
    void comes(Trophy trophy) {
        coming = trophy;
    }

    /** It is on the boat now. */
    void arrived(Trophy trophy) {
        if (coming == trophy) {
            coming = null;
        }
    }

    Optional<Trophy> coming() {
        return Optional.ofNullable(coming);
    }

    /** What the trophies on this boat give. */
    int value(Stat stat, Boat boat) {
        int sum = 0;
        for (Hung one : hung(boat)) {
            sum += one.trophy.gives(stat, one.grade);
        }
        return sum;
    }

    /** One more of a kind. A new trophy hangs on the boat at once if there is room. */
    Rise add(Trophy trophy) {
        Optional<Grade> before = grade(trophy);
        int now = times.merge(trophy, 1, Integer::sum);
        order.add(trophy);
        Grade grade = grade(trophy).orElseThrow();
        return new Rise(
                trophy,
                grade,
                now,
                before.isEmpty(),
                before.filter(grade::equals).isEmpty());
    }

    /** Whether the skull of these waters hangs on the line now. It counts only when it is out of the water, see {@link #landed}. */
    Optional<Trophy> bites(Island waters, RandomGenerator random) {
        Trophy skull = Trophy.of(waters);
        boolean first = times(skull) == 0;
        return since + 1 >= (first ? FIRST_SURE : AGAIN_SURE) || random.nextInt(first ? FIRST : AGAIN) == 0
                ? Optional.of(skull)
                : Optional.empty();
    }

    /** Something came out of the water away from the shore. */
    void landed(boolean skull) {
        since = skull ? 0 : since + 1;
    }

    JsonObject write() {
        JsonObject out = new JsonObject();
        JsonObject counted = new JsonObject();
        times.forEach((trophy, count) -> counted.addProperty(trophy.id(), count));
        out.add("times", counted);
        out.add("order", order.write());
        out.addProperty("since", since);
        return out;
    }

    /** Never throws; what cannot be read is counted in {@code in} and left out. */
    static Trophies read(Journal.Parts in) {
        Trophies trophies = new Trophies();
        Journal.Parts counted = new Journal.Parts(in.object("times"));
        for (Trophy trophy : Trophy.values()) {
            int count = (int) counted.whole(trophy.id(), 0, Integer.MAX_VALUE, 0);
            if (count > 0) {
                trophies.times.put(trophy, count);
            }
        }
        in.repaired += counted.repaired;
        trophies.order.restore(in.all("order", Trophy.class), trophies.times.keySet());
        trophies.since = (int) in.whole("since", 0, Integer.MAX_VALUE, 0);
        return trophies;
    }

    /** For whoever won against big fish before there were trophies: one of every kind, the hardest first. */
    static Trophies before(Journal journal) {
        Trophies trophies = new Trophies();
        List<Giant> won = new ArrayList<>(Arrays.asList(Giant.values()));
        won.retainAll(journal.giants.keySet());
        Collections.reverse(won);
        won.forEach(giant -> trophies.add(Trophy.of(giant)));
        return trophies;
    }
}
