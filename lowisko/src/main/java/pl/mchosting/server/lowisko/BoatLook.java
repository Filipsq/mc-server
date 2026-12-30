package pl.mchosting.server.lowisko;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.joml.Vector3f;

/**
 * What a boat is put together from. The numbers come from resourcepack/lowisko_boats.py, where the models are sculpted,
 * so that the seats and the joints always fit them, and from lowisko_boats_stands.py, which looks for places on them.
 *
 * <p>Places are in blocks from the middle of the boat at the water, turned the way the game draws the models: the bow
 * looks to +z and the left side of the boat is +x.
 *
 * @param height blocks from the water to the highest point, be it a mast
 * @param seats where players sit, the captain first
 * @param smoke the top of the funnel
 * @param coats the colours from the shipyard of what a player may paint: the hull, its trim and the sail or the roof; none for
 *     a boat that cannot be painted
 * @param places where an angler can stand in a fight with a fish, for many directions
 * @param views for every seat, how much of the boat somebody has before them who looks anywhere, see {@link #blocks}
 */
record BoatLook(
        double length,
        double width,
        double height,
        List<Vector3f> seats,
        List<Piece> pieces,
        Optional<Vector3f> smoke,
        List<Integer> coats,
        List<Place> places,
        List<String> views) {

    /**
     * Somewhere to stand.
     *
     * @param at between the feet
     * @param way where one looks from there, flat
     * @param eyes from where one sees who stands there
     * @param entry how they come running
     * @param side from which side one can see them from beside, see {@link Footing}
     * @param front whether one can see them from the front
     */
    record Place(Vector3f at, Vector3f way, Footing.Eyes eyes, Footing.Entry entry, int side, boolean front) {

        /** Whether something there is in the way of somebody who stands here or comes running. */
        boolean near(Vector3f thing, double room) {
            return at.distance(thing) < room
                    || entry.way().stream()
                            .map(point -> new Vector3f(
                                            point.x * way.z + point.z * way.x,
                                            point.y,
                                            point.z * way.z - point.x * way.x)
                                    .add(at))
                            .anyMatch(point -> point.distance(thing) < room / 2);
        }
    }

    /** How a piece moves against the hull. */
    enum Motion {
        STILL,
        /** Swings with the turns and in the wind, around the mast. */
        SAIL,
        OAR_LEFT,
        OAR_RIGHT,
        /** The long oar at the stern that steers. */
        RUDDER,
        /** Rolls like the wheel of a mill. */
        WHEEL,
        /** Turns around the way ahead, the faster the boat, the faster too. */
        SCREW,
        /** A flag at its pole, which is its joint. */
        FLAG,
        /** Turns slowly around its post all the time. */
        RADAR,
        /** The white water, which grows with the speed. */
        FOAM
    }

    /**
     * One model.
     *
     * @param joint the point it turns around
     * @param scale how much bigger than in the file it is drawn
     */
    record Piece(String model, Motion motion, Vector3f joint, float scale) {}

    private static final Map<Boat, BoatLook> ALL = read();

    /** The radius of the water a boat wants for itself. */
    double room() {
        return (length + width) / 4;
    }

    /** Blocks over the water up to which the hull is what somebody points at: a little higher than its highest deck. */
    double rail() {
        return places.stream().mapToDouble(place -> place.at.y).max().orElseThrow() + 0.8;
    }

    /**
     * How much of the boat is in the way of somebody on a seat, with everything fitted to it that there is.
     *
     * @param left where they look, in radians from the bow to the left
     * @return from 0 for nothing to 1 for all they would see there
     */
    double blocks(int seat, double left) {
        String view = views.get(seat);
        int at = (int) Math.round(left / (2 * Math.PI) * view.length());
        return (view.charAt(Math.floorMod(at, view.length())) - '0') / 9.0;
    }

    static BoatLook of(Boat boat) {
        return Objects.requireNonNull(ALL.get(boat));
    }

    private static Map<Boat, BoatLook> read() {
        JsonObject table = table("/lodki.json");
        JsonObject places = table("/miejsca.json");
        Map<Boat, BoatLook> all = new EnumMap<>(Boat.class);
        for (Boat boat : Boat.values()) {
            all.put(boat, look(table.getAsJsonObject(boat.id()), places.getAsJsonObject(boat.id())));
        }
        return all;
    }

    static JsonObject table(String file) {
        try (var in = Objects.requireNonNull(BoatLook.class.getResourceAsStream(file))) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                    .getAsJsonObject();
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    private static BoatLook look(JsonObject row, JsonObject from) {
        List<Vector3f> seats = new ArrayList<>();
        for (JsonElement seat : row.getAsJsonArray("seats")) {
            seats.add(place(seat.getAsJsonArray()));
        }
        List<Piece> pieces = new ArrayList<>();
        for (JsonElement element : row.getAsJsonArray("parts")) {
            JsonObject part = element.getAsJsonObject();
            pieces.add(new Piece(
                    part.get("model").getAsString(),
                    Motion.valueOf(part.get("motion").getAsString()),
                    place(part.getAsJsonArray("joint")),
                    part.get("scale").getAsFloat()));
        }
        List<Integer> coats = new ArrayList<>();
        if (row.has("coats")) {
            row.getAsJsonArray("coats")
                    .forEach(colour ->
                            coats.add(Integer.parseInt(colour.getAsString().substring(1), 16)));
        }
        return new BoatLook(
                row.get("length").getAsDouble(),
                row.get("width").getAsDouble(),
                row.get("height").getAsDouble(),
                List.copyOf(seats),
                List.copyOf(pieces),
                Optional.ofNullable(row.getAsJsonArray("smoke")).map(BoatLook::place),
                List.copyOf(coats),
                from.getAsJsonArray("places").asList().stream()
                        .map(one -> stand(one.getAsJsonObject()))
                        .toList(),
                from.getAsJsonArray("views").asList().stream()
                        .map(JsonElement::getAsString)
                        .toList());
    }

    private static Place stand(JsonObject row) {
        JsonArray turned = row.getAsJsonArray("way");
        Vector3f at = place(row.getAsJsonArray("at"));
        Vector3f way =
                new Vector3f(-turned.get(0).getAsFloat(), 0, -turned.get(1).getAsFloat()).normalize();
        JsonElement wide = row.get("wide");
        return new Place(
                at,
                way,
                eyes(row.getAsJsonArray("eyes")),
                new Footing.Entry(
                        wide.isJsonNull() ? null : eyes(wide.getAsJsonArray()),
                        row.getAsJsonArray("run").asList().stream()
                                .map(point -> seen(place(point.getAsJsonArray()).sub(at), way))
                                .toList(),
                        row.get("after").getAsInt()),
                row.get("beside").getAsInt(),
                row.get("front").getAsBoolean());
    }

    private static Footing.Eyes eyes(JsonArray numbers) {
        return new Footing.Eyes(
                numbers.get(0).getAsDouble(),
                numbers.get(1).getAsDouble(),
                numbers.get(2).getAsDouble());
    }

    /** Something as somebody has it before them who looks one way: to their left, up and ahead. */
    private static Vector3f seen(Vector3f off, Vector3f way) {
        return new Vector3f(off.x * way.z - off.z * way.x, off.y, off.x * way.x + off.z * way.z);
    }

    /** The game draws an item turned around by half a circle, so both sides change. */
    private static Vector3f place(JsonArray numbers) {
        return new Vector3f(
                -numbers.get(0).getAsFloat(),
                numbers.get(1).getAsFloat(),
                -numbers.get(2).getAsFloat());
    }
}
