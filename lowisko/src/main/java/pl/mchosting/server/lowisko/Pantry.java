package pl.mchosting.server.lowisko;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** The groundbait of a player and what they spread it with: a part of the {@link Journal}. */
final class Pantry {

    /** Portions of one kind a player can have, and how many are bought at once. */
    static final int MOST = 99;

    static final int PACK = 5;

    private final Map<Groundbait, Integer> portions = new EnumMap<>(Groundbait.class);

    /** The kind that is thrown next. */
    Groundbait chosen = Groundbait.OKRUSZKI;

    final Set<Thrower> throwers = EnumSet.of(Thrower.REKA);

    /** What it is thrown with, always one of {@link #throwers}. */
    Thrower thrower = Thrower.REKA;

    /** Circles made so far. */
    int thrown;

    int left(Groundbait kind) {
        return portions.getOrDefault(kind, 0);
    }

    boolean empty() {
        return portions.isEmpty();
    }

    /** More of a kind, never over {@link #MOST}. */
    void add(Groundbait kind, int more) {
        portions.put(kind, Math.min(MOST, left(kind) + more));
    }

    /** Whether there is enough of the chosen kind for one circle. */
    boolean ready() {
        return left(chosen) >= thrower.portions;
    }

    /** Takes what one circle needs; call it only when {@link #ready()}. When a kind is used up, the best other one is next. */
    void take() {
        int rest = left(chosen) - thrower.portions;
        if (rest > 0) {
            portions.put(chosen, rest);
        } else {
            portions.remove(chosen);
        }
        thrown++;
        if (rest <= 0) {
            best().ifPresent(kind -> chosen = kind);
        }
    }

    /** The best kind there is any of; one that calls no fish only if there is nothing else. */
    Optional<Groundbait> best() {
        return portions.keySet().stream()
                .max(Comparator.comparing((Groundbait kind) -> !kind.calms()).thenComparing(Comparator.naturalOrder()));
    }

    /** Takes the next kind there is any of into the hand; false if there is no other. */
    boolean turn() {
        Groundbait[] all = Groundbait.values();
        Optional<Groundbait> next = Arrays.stream(all)
                .map(kind -> all[(chosen.ordinal() + 1 + kind.ordinal()) % all.length])
                .filter(kind -> left(kind) > 0 && kind != chosen)
                .findFirst();
        next.ifPresent(kind -> chosen = kind);
        return next.isPresent();
    }

    JsonObject write() {
        JsonObject out = new JsonObject();
        JsonObject all = new JsonObject();
        portions.forEach((kind, count) -> all.addProperty(kind.id(), count));
        out.add("portions", all);
        out.addProperty("chosen", chosen.id());
        JsonArray tools = new JsonArray();
        throwers.forEach(thrower -> tools.add(thrower.id()));
        out.add("throwers", tools);
        out.addProperty("thrower", thrower.id());
        out.addProperty("thrown", thrown);
        return out;
    }

    /** Never throws; what cannot be read is counted in {@code in} and left out. */
    static Pantry read(Journal.Parts in) {
        Pantry pantry = new Pantry();
        Journal.Parts all = new Journal.Parts(in.object("portions"));
        for (Groundbait kind : Groundbait.values()) {
            int count = (int) all.whole(kind.id(), 0, MOST, 0);
            if (count > 0) {
                pantry.portions.put(kind, count);
            }
        }
        in.repaired += all.repaired;
        pantry.chosen = in.one("chosen", Groundbait.class).orElse(Groundbait.OKRUSZKI);
        pantry.throwers.addAll(in.all("throwers", Thrower.class));
        pantry.thrower = in.one("thrower", Thrower.class)
                .filter(pantry.throwers::contains)
                .orElseGet(() ->
                        pantry.throwers.stream().max(Comparator.naturalOrder()).orElse(Thrower.REKA));
        pantry.thrown = (int) in.whole("thrown", 0, Integer.MAX_VALUE, 0);
        return pantry;
    }
}
