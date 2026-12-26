package pl.mchosting.server.lowisko;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.EnumSet;
import java.util.Set;

/** The maps a player holds and the treasures they have dug up: a part of the {@link Journal}. */
final class Hoard {

    /** The treasures the player has found. */
    final Set<Relic> relics = EnumSet.noneOf(Relic.class);

    JsonObject write() {
        JsonObject out = new JsonObject();
        JsonArray found = new JsonArray();
        relics.forEach(relic -> found.add(relic.id()));
        out.add("relics", found);
        return out;
    }

    /** Never throws; what cannot be read is counted in {@code in} and left out. */
    static Hoard read(Journal.Parts in) {
        Hoard hoard = new Hoard();
        hoard.relics.addAll(in.all("relics", Relic.class));
        return hoard;
    }
}
