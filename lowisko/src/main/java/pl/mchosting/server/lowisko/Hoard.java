package pl.mchosting.server.lowisko;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** The maps a player holds and the treasures they have dug up: a part of the {@link Journal}. What it means is in {@link Loot}. */
final class Hoard {

    /** Maps a player can hold at the same time. */
    static final int MAPS = 3;

    /** The treasures the player has found. */
    final Set<Relic> relics = EnumSet.noneOf(Relic.class);

    /** Where the maps lead, the oldest first; never the same spot twice. */
    final List<Spot> maps = new ArrayList<>();

    /** Chests dug up, ever. */
    int dug;

    /** Chests since the last one with a relic in it. */
    int dry;

    boolean full() {
        return maps.size() >= MAPS;
    }

    /** Whether all four of an island are found. */
    boolean complete(Island island) {
        return relics.containsAll(Relic.of(island));
    }

    /** Whether all twenty are found. */
    boolean complete() {
        return relics.size() == Relic.values().length;
    }

    JsonObject write() {
        JsonObject out = new JsonObject();
        JsonArray found = new JsonArray();
        relics.forEach(relic -> found.add(relic.id()));
        out.add("relics", found);
        JsonArray spots = new JsonArray();
        maps.forEach(spot -> spots.add(spot.id()));
        out.add("maps", spots);
        out.addProperty("dug", dug);
        out.addProperty("dry", dry);
        return out;
    }

    /** Never throws; what cannot be read is counted in {@code in} and left out. */
    static Hoard read(Journal.Parts in) {
        Hoard hoard = new Hoard();
        hoard.relics.addAll(in.all("relics", Relic.class));
        for (JsonElement map : in.list("maps")) {
            if (hoard.full()) {
                break;
            }
            if (map.isJsonPrimitive()) {
                hoard.maps.add(hoard.spot(map.getAsString()));
            } else {
                in.repaired++;
            }
        }
        hoard.dug = (int) in.whole("dug", 0, Integer.MAX_VALUE, 0);
        hoard.dry = (int) in.whole("dry", 0, Integer.MAX_VALUE, 0);
        return hoard;
    }

    /** Where a saved map leads. If that spot is not in the game any more, it leads to another one of the same island. */
    private Spot spot(String id) {
        return Spot.of(id)
                .filter(spot -> !maps.contains(spot))
                .orElseGet(() -> Spot.ALL.stream()
                        .filter(spot -> !maps.contains(spot))
                        .filter(spot -> id.startsWith(spot.island().id()))
                        .findFirst()
                        .orElseGet(() -> Spot.ALL.stream()
                                .filter(spot -> !maps.contains(spot))
                                .findFirst()
                                .orElseThrow()));
    }
}
