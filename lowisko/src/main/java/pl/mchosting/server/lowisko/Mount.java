package pl.mchosting.server.lowisko;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A place on a boat where a trophy hangs, or where an animal sits. They were found on the finished models by
 * resourcepack/lowisko_trophies.py, the best place of a boat first.
 *
 * @param label where it is, for players
 * @param at the nail, or the ground under the paws: in blocks like everything in a {@link BoatLook}
 * @param turn which way the thing looks: without any it looks to the bow
 * @param scale how big the model is drawn there
 */
record Mount(String label, Vector3f at, Quaternionf turn, float scale) {

    private static final Map<Boat, List<Mount>> TROPHIES = read("trophies");

    private static final Map<Boat, List<Mount>> ANIMALS = read("animals");

    /** Where the trophies hang. */
    static List<Mount> of(Boat boat) {
        return Objects.requireNonNull(TROPHIES.get(boat));
    }

    /** Where the animals sit. */
    static List<Mount> animals(Boat boat) {
        return Objects.requireNonNull(ANIMALS.get(boat));
    }

    private static Map<Boat, List<Mount>> read(String kind) {
        JsonObject table = BoatLook.table("/trofea.json").getAsJsonObject(kind);
        Map<Boat, List<Mount>> all = new EnumMap<>(Boat.class);
        for (Boat boat : Boat.values()) {
            List<Mount> places = new ArrayList<>();
            for (JsonElement element : table.getAsJsonArray(boat.id())) {
                places.add(place(element.getAsJsonObject()));
            }
            all.put(boat, List.copyOf(places));
        }
        return all;
    }

    private static Mount place(JsonObject row) {
        JsonArray at = row.getAsJsonArray("at");
        // The game draws items turned around by half a circle, see BoatLook; so what looks up in the file has to look
        // down here.
        return new Mount(
                row.get("name").getAsString(),
                new Vector3f(
                        -at.get(0).getAsFloat(),
                        at.get(1).getAsFloat(),
                        -at.get(2).getAsFloat()),
                new Quaternionf()
                        .rotateY((float) Math.toRadians(row.get("yaw").getAsFloat()))
                        .rotateX((float) -Math.toRadians(row.get("pitch").getAsFloat())),
                row.get("scale").getAsFloat());
    }
}
