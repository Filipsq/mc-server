package pl.mchosting.server.lowisko;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * What shows an {@link Animal}: its body, its head and for some of them the tail, each of them turned around its own joint. The
 * models and the joints are made by resourcepack/lowisko_animals.py.
 */
final class AnimalBody {

    private enum Limb {
        CIALO,
        GLOWA,
        OGON
    }

    /** @param joint in blocks from the ground between the paws, for an animal of the usual size */
    private record Piece(Limb limb, String model, Vector3f joint) {}

    /**
     * What an animal of the sea drifts on.
     *
     * @param model what it is
     * @param seat blocks from the water to its paws, for an animal of the usual size
     */
    record Drift(String model, float seat) {}

    private static final JsonObject TABLE = BoatLook.table("/zwierzaki.json");

    private static final Map<Animal, List<Piece>> PIECES = new EnumMap<>(Animal.class);

    static {
        for (Animal animal : Animal.values()) {
            JsonObject row = TABLE.getAsJsonObject(animal.id());
            List<Piece> pieces = new ArrayList<>();
            for (Limb limb : Limb.values()) {
                String name = limb.name().toLowerCase(Locale.ROOT);
                if (row.has(name)) {
                    JsonArray at = row.getAsJsonArray(name);
                    // As in BoatLook: the game draws items turned around by half a circle.
                    pieces.add(new Piece(
                            limb,
                            "zwierz_" + animal.id() + "_" + name,
                            new Vector3f(
                                            -at.get(0).getAsFloat(),
                                            at.get(1).getAsFloat(),
                                            -at.get(2).getAsFloat())
                                    .div(16)));
                }
            }
            PIECES.put(animal, List.copyOf(pieces));
        }
    }

    private final List<Piece> pieces;
    private final List<ItemDisplay> displays = new ArrayList<>();

    /** @param each what else has to be said about each of its displays */
    AnimalBody(Plugin plugin, Location at, Animal animal, Consumer<ItemDisplay> each) {
        pieces = PIECES.get(animal);
        for (Piece piece : pieces) {
            displays.add(at.getWorld().spawn(at, ItemDisplay.class, display -> {
                display.setPersistent(false);
                display.setItemStack(Vessel.item(plugin, piece.model));
                each.accept(display);
            }));
        }
    }

    /** What an animal of the sea was found on. */
    static Drift drift(Animal animal) {
        JsonObject row = TABLE.getAsJsonObject(animal.id());
        return new Drift(
                "plywak_" + row.get("plywa").getAsString(), row.get("siedzi").getAsFloat() / 16);
    }

    /** How high the top of its head is over the ground between its paws, in blocks for an animal of the usual size. */
    static float tall(Animal animal) {
        return TABLE.getAsJsonObject(animal.id()).get("czubek").getAsFloat() / 16;
    }

    List<ItemDisplay> displays() {
        return displays;
    }

    /**
     * @param at where the ground between its paws is, from the place of its displays
     * @param turn which way it sits: without any it looks to +z
     */
    void pose(Vector3f at, Quaternionf turn, float size, Poise.Pose pose) {
        float high = (float) (size * pose.stretch());
        float wide = (float) (size / Math.sqrt(pose.stretch()));
        // The whole animal leans around the ground between its paws.
        Quaternionf leans = new Quaternionf(turn)
                .rotateZ((float) Math.toRadians(pose.sway()))
                .rotateX((float) Math.toRadians(pose.bow()));
        for (int i = 0; i < displays.size(); i++) {
            Piece piece = pieces.get(i);
            Vector3f joint = leans.transform(
                    new Vector3f(piece.joint).mul(wide, high, wide).add(0, (float) (pose.lift() * size), 0));
            Quaternionf own = new Quaternionf(leans);
            switch (piece.limb) {
                case CIALO -> {}
                case GLOWA ->
                    own.rotateY((float) Math.toRadians(pose.yaw()))
                            .rotateX((float) -Math.toRadians(pose.pitch()))
                            .rotateZ((float) Math.toRadians(pose.tilt()));
                case OGON -> own.rotateY((float) Math.toRadians(pose.wag()));
            }
            ItemDisplay display = displays.get(i);
            display.setInterpolationDelay(0);
            display.setTransformation(
                    new Transformation(joint.add(at), own, new Vector3f(wide, high, wide), new Quaternionf()));
        }
    }

    boolean whole() {
        return displays.stream().noneMatch(Entity::isDead);
    }

    void remove() {
        displays.forEach(Entity::remove);
    }
}
