package pl.mchosting.server.lowisko;

import com.google.gson.JsonArray;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Things of which a player can have many while only the first few are in use: the trophies that hang on the boat, the animals
 * that sail along. What is new goes to the end, so it is in use at once as long as there is room, and another boat with more room
 * simply shows more of them.
 */
final class Choice<E extends Enum<E>> {

    private final List<E> order = new ArrayList<>();

    /** Nothing happens with one that is there already. */
    void add(E one) {
        if (!order.contains(one)) {
            order.add(one);
        }
    }

    void remove(E one) {
        order.remove(one);
    }

    List<E> all() {
        return Collections.unmodifiableList(order);
    }

    /** Those in use when there is room for so many. */
    List<E> first(int room) {
        return List.copyOf(order.subList(0, Math.min(room, order.size())));
    }

    /** Puts one into a place; the one that was there goes where this one has been. */
    void put(E one, int place) {
        int before = order.indexOf(one);
        if (before >= 0 && place >= 0 && place < order.size()) {
            Collections.swap(order, before, place);
        }
    }

    JsonArray write() {
        JsonArray out = new JsonArray();
        order.forEach(one -> out.add(one.name().toLowerCase(Locale.ROOT)));
        return out;
    }

    /** What was saved, without what the player does not have, and with everything they have. */
    void restore(Collection<E> saved, Collection<E> owned) {
        order.clear();
        saved.stream().filter(owned::contains).forEach(this::add);
        owned.forEach(this::add);
    }
}
