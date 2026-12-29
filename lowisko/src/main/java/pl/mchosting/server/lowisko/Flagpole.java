package pl.mchosting.server.lowisko;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.joml.Vector3f;

/**
 * Where the flag of a {@link Crew} flies on a boat. The numbers come from resourcepack/lowisko_crew.py, which also makes the flag.
 *
 * @param at the lower corner of the cloth at the pole, in blocks like everything in a {@link BoatLook}
 * @param scale how big the model is drawn there
 * @param length which of the poles this boat has
 * @param instead the model of a small flag that the boat has anyway and that gives way
 */
record Flagpole(Vector3f at, float scale, int length, Optional<String> instead) {

    private static final Map<Boat, Flagpole> ALL = read();

    static Flagpole of(Boat boat) {
        return Objects.requireNonNull(ALL.get(boat));
    }

    private static Map<Boat, Flagpole> read() {
        JsonObject table = BoatLook.table("/flagi.json");
        Map<Boat, Flagpole> all = new EnumMap<>(Boat.class);
        for (Boat boat : Boat.values()) {
            JsonObject row = table.getAsJsonObject(boat.id());
            JsonArray at = row.getAsJsonArray("at");
            all.put(
                    boat,
                    new Flagpole(
                            // The game draws items turned around by half a circle, see BoatLook.
                            new Vector3f(
                                    -at.get(0).getAsFloat(),
                                    at.get(1).getAsFloat(),
                                    -at.get(2).getAsFloat()),
                            row.get("scale").getAsFloat(),
                            row.get("pole").getAsInt(),
                            row.get("instead").isJsonNull()
                                    ? Optional.empty()
                                    : Optional.of(row.get("instead").getAsString())));
        }
        return all;
    }
}
