package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * What makes the rooms of the {@link Machine}s alive in one copy of the map: a big sign over each
 * opening, an item floating over the machine and a click box filling the room, so a click from
 * the aiming camera anywhere into the opening opens the machine. Main thread only.
 */
final class MachineStands {

    private static final Display.Brightness FULL = new Display.Brightness(15, 15);
    /** Size of the floating item. */
    private static final float ITEM_SIZE = 1.8f;
    /** Seconds of one way of the item's bob. */
    private static final int BOB_SECONDS = 2;

    private static final float BOB = 0.35f;

    /** By the id of the click box. */
    private final Map<UUID, Machine.Place> boxes = new HashMap<>();

    private final Map<Machine.Place, Location> centers = new HashMap<>();
    private final List<ItemDisplay> items = new ArrayList<>();

    /**
     * Places the signs, items and click boxes of one copy of the map, {@code offset} blocks east
     * of map 0. Gives every entity it made, for the arena to remove; all are tagged {@code tag}.
     */
    List<Entity> spawn(World world, int offset, String tag) {
        List<Entity> all = new ArrayList<>();
        for (Machine.Place place : Machine.allPlaces()) {
            Machine machine = place.machine();
            double roomY = Machine.FLOOR_Y + 1;
            Location center = at(world, offset, place.spot(Machine.MACHINE_DEPTH, roomY, 0));
            centers.put(place, center);
            // Before the wall, over the opening: seen from far down the tunnel, and clear of the wall
            // when the sign turns to face the player.
            Location signAt = at(world, offset, place.spot(-3.5, Machine.CEILING_Y + 1.6, 0));
            all.add(world.spawn(signAt, TextDisplay.class, text -> {
                text.setPersistent(false);
                text.addScoreboardTag(tag);
                text.setBillboard(Display.Billboard.CENTER);
                text.text(Text.text(Text.paint(machine.color(), "<b>" + machine.displayName() + "</b>")
                        + "\n<gray>" + machine.hint()
                        + "\n<yellow>Podleć i kliknij PPM"));
                text.setShadowed(true);
                text.setBrightness(FULL);
                text.setBackgroundColor(Color.fromARGB(120, 0, 0, 0));
                text.setTransformation(new Transformation(
                        new Vector3f(), new AxisAngle4f(), new Vector3f(2.6f, 2.6f, 2.6f), new AxisAngle4f()));
            }));
            ItemDisplay item = world.spawn(center.clone().add(0, 5.6, 0), ItemDisplay.class, display -> {
                display.setPersistent(false);
                display.addScoreboardTag(tag);
                display.setItemStack(new ItemStack(icon(machine)));
                display.setBillboard(Display.Billboard.VERTICAL);
                display.setBrightness(FULL);
                display.setInterpolationDuration(BOB_SECONDS * 20);
                display.setTransformationMatrix(pose(0));
            });
            items.add(item);
            all.add(item);
            // A square box from the wall's inner face to the back of the room.
            float width = Machine.HALF_WIDTH * 2 + 1;
            Location boxAt = at(world, offset, place.spot(width / 2.0 - 0.5, roomY, 0));
            Interaction box = world.spawn(boxAt, Interaction.class, interaction -> {
                interaction.setPersistent(false);
                interaction.addScoreboardTag(tag);
                interaction.setInteractionWidth(width);
                interaction.setInteractionHeight(Machine.CEILING_Y - Machine.FLOOR_Y - 1);
                interaction.setResponsive(true);
            });
            boxes.put(box.getUniqueId(), place);
            all.add(box);
        }
        return all;
    }

    /** The machine's room of a click box. */
    Optional<Machine.Place> place(Entity clicked) {
        return Optional.ofNullable(boxes.get(clicked.getUniqueId()));
    }

    /** Middle of the machine's room nearest to {@code from} in this copy of the map, on its floor. */
    Optional<Location> center(Machine machine, Location from) {
        Location best = null;
        for (Map.Entry<Machine.Place, Location> entry : centers.entrySet()) {
            Location center = entry.getValue();
            if (entry.getKey().machine() == machine
                    && center.getWorld().equals(from.getWorld())
                    && (best == null || center.distanceSquared(from) < best.distanceSquared(from))) {
                best = center;
            }
        }
        return Optional.ofNullable(best).map(Location::clone);
    }

    /** Every second: the items glide up or down and the machines sparkle in their colour. */
    void tickSecond(long second) {
        items.removeIf(item -> !item.isValid());
        if (second % BOB_SECONDS == 0) {
            float lift = (second / BOB_SECONDS) % 2 == 0 ? BOB : 0f;
            for (ItemDisplay item : items) {
                item.setInterpolationDelay(0);
                item.setTransformationMatrix(pose(lift));
            }
        }
        centers.forEach((place, center) -> center.getWorld()
                .spawnParticle(
                        Particle.DUST,
                        center.clone().add(0, 3.2, 0),
                        6,
                        1.2,
                        1.4,
                        1.2,
                        new Particle.DustOptions(sparks(place.machine()), 1.2f)));
    }

    /** Forgets everything (the arenas remove the entities). */
    void clear() {
        boxes.clear();
        centers.clear();
        items.clear();
    }

    private static Location at(World world, int offset, Point point) {
        return new Location(world, point.x() + offset, point.y(), point.z());
    }

    private static Matrix4f pose(float lift) {
        return new Matrix4f().translate(0, lift, 0).scale(ITEM_SIZE);
    }

    private static Material icon(Machine machine) {
        return switch (machine) {
            case MIESZALNIK -> Material.DRAGON_BREATH;
            case KUZNIA -> Material.NETHER_STAR;
            case ZLOBEK -> Material.EGG;
        };
    }

    private static Color sparks(Machine machine) {
        return switch (machine) {
            case MIESZALNIK -> Color.fromRGB(0xC070FF);
            case KUZNIA -> Color.fromRGB(0xFFAA00);
            case ZLOBEK -> Color.fromRGB(0x6BFF8F);
        };
    }
}
