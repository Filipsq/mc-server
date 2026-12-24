package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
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
 * The crates floating on the square ({@link CrateSpots}): a 3D chest from the resource pack bobbing up and down, its
 * name above it, and a click box. Any click opens the window of the crates ({@link CratesScreen}). Who looks at a crate
 * sees a board with its rewards instead of the name ({@link CrateBoards}). Main thread only.
 */
final class CrateStands {

    /** One floating crate: its crate id, where it floats and its parts (hidden from who sees more of it). */
    record Stand(String crate, Location ground, List<Entity> parts) {

        boolean valid() {
            return parts.stream().allMatch(Entity::isValid);
        }
    }

    /** Size of the floating chest. */
    static final float SIZE = 4.2f;
    /** How high the chest bobs. */
    private static final float BOB = 0.18f;
    /** Seconds of one way of the bob. */
    private static final int BOB_SECONDS = 2;

    private static final Display.Brightness FULL = new Display.Brightness(15, 15);

    /** What to do with a crate, for hunters without the board. */
    private static final String HINT = "\n<yellow>Kliknij</yellow><gray>, aby zobaczyć nagrody i otworzyć";

    private static final Map<String, String> NAMES = Map.of(
            "drewniana", "<#c08040><b>Drewniana skrzynia",
            "zlota", "<gold><b>Złota skrzynia",
            "diamentowa", "<aqua><b>Diamentowa skrzynia");
    private static final Map<String, Material> BLOCKS =
            Map.of("drewniana", Material.CHEST, "zlota", Material.GOLD_BLOCK, "diamentowa", Material.DIAMOND_BLOCK);
    private static final Map<String, Color> SPARKS = Map.of(
            "drewniana",
            Color.fromRGB(0xC08040),
            "zlota",
            Color.fromRGB(0xFFD23C),
            "diamentowa",
            Color.fromRGB(0x50E6E6));

    /** By the id of the click box. */
    private final Map<UUID, Stand> stands = new HashMap<>();
    /** The chests that bob. */
    private final List<ItemDisplay> chests = new ArrayList<>();
    /** Where the chests bob to, and the server's tick when they set off. */
    private float goal;

    private int since;

    /**
     * Places the crates of one copy of the map, {@code offset} blocks east of map 0. Gives every
     * entity it made, for the arena to remove; all are tagged {@code tag}.
     */
    List<Entity> spawn(World world, int offset, String tag, boolean pack) {
        List<Entity> all = new ArrayList<>();
        for (CrateSpots.Spot spot : CrateSpots.all()) {
            Location ground = new Location(
                    world,
                    spot.ground().x() + offset,
                    spot.ground().y(),
                    spot.ground().z(),
                    spot.yaw(),
                    0f);
            List<Entity> parts = new ArrayList<>();
            if (pack) {
                parts.add(chestPart(world, ground, model(spot.crate() + "_korpus"), tag));
                parts.add(chestPart(world, ground, model(spot.crate() + "_wieko"), tag));
            } else {
                parts.add(chestPart(world, ground, new ItemStack(BLOCKS.get(spot.crate())), tag));
            }
            parts.forEach(part -> chests.add((ItemDisplay) part));
            TextDisplay label = world.spawn(ground.clone().add(0, SIZE + 0.55, 0), TextDisplay.class, text -> {
                text.setPersistent(false);
                text.addScoreboardTag(tag);
                text.setBillboard(Display.Billboard.CENTER);
                text.text(Text.text(NAMES.getOrDefault(spot.crate(), spot.crate()) + (pack ? "" : HINT)));
                text.setShadowed(true);
                text.setBackgroundColor(Color.fromARGB(110, 0, 0, 0));
                text.setTransformation(new Transformation(
                        new Vector3f(), new AxisAngle4f(), new Vector3f(1.1f, 1.1f, 1.1f), new AxisAngle4f()));
            });
            Interaction box = world.spawn(ground.clone().add(0, -0.3, 0), Interaction.class, interaction -> {
                interaction.setPersistent(false);
                interaction.addScoreboardTag(tag);
                interaction.setInteractionWidth(SIZE);
                interaction.setInteractionHeight(SIZE);
                interaction.setResponsive(true);
            });
            parts.add(label);
            stands.put(box.getUniqueId(), new Stand(spot.crate(), ground, List.copyOf(parts)));
            all.addAll(parts);
            all.add(box);
        }
        return all;
    }

    /** The crate of a click box. */
    Optional<Stand> stand(Entity clicked) {
        return Optional.ofNullable(stands.get(clicked.getUniqueId()));
    }

    /** The place of a crate by its id; crates without one are opened where the first one is. */
    Optional<Stand> of(String crate) {
        return stands.values().stream()
                .filter(stand -> stand.crate().equals(crate))
                .findFirst()
                .or(() -> stands.values().stream().findFirst());
    }

    /** The nearest crate within {@code distance} of {@code at}. */
    Optional<Stand> near(Location at, double distance) {
        Stand best = null;
        double bestSquared = distance * distance;
        for (Stand stand : stands.values()) {
            if (stand.ground().getWorld().equals(at.getWorld())) {
                double squared = stand.ground().distanceSquared(at);
                if (squared <= bestSquared) {
                    bestSquared = squared;
                    best = stand;
                }
            }
        }
        return Optional.ofNullable(best);
    }

    /** Every second: the chests glide up or down and sparkle in their colour. */
    void tickSecond(long second) {
        chests.removeIf(chest -> !chest.isValid());
        stands.values().removeIf(stand -> stand.parts().stream().noneMatch(Entity::isValid));
        if (second % BOB_SECONDS == 0) {
            goal = (second / BOB_SECONDS) % 2 == 0 ? BOB : 0f;
            since = Bukkit.getCurrentTick();
            for (ItemDisplay chest : chests) {
                chest.setInterpolationDelay(0);
                chest.setTransformationMatrix(pose(goal));
            }
        }
        for (Stand stand : stands.values()) {
            Color color = SPARKS.getOrDefault(stand.crate(), Color.WHITE);
            stand.ground()
                    .getWorld()
                    .spawnParticle(
                            Particle.DUST,
                            stand.ground().clone().add(0, SIZE / 2, 0),
                            3,
                            0.45,
                            0.4,
                            0.45,
                            new Particle.DustOptions(color, 0.9f));
        }
    }

    /** How high the chests are now. */
    float lift() {
        float way = Math.clamp((Bukkit.getCurrentTick() - since) / (BOB_SECONDS * 20f), 0f, 1f);
        return goal * way + (BOB - goal) * (1 - way);
    }

    /** Where the chests bob to: there a player sees them who was not shown them until now. */
    float goal() {
        return goal;
    }

    /** Forgets every crate (the arenas remove the entities). */
    void clear() {
        stands.clear();
        chests.clear();
    }

    private static ItemDisplay chestPart(World world, Location ground, ItemStack item, String tag) {
        return world.spawn(ground, ItemDisplay.class, display -> {
            display.setPersistent(false);
            display.addScoreboardTag(tag);
            display.setItemStack(item);
            display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            display.setBrightness(FULL);
            display.setInterpolationDuration(BOB_SECONDS * 20);
            display.setTransformationMatrix(pose(0));
        });
    }

    /** The closed chest standing on its spot, {@code lift} blocks up. */
    private static Matrix4f pose(float lift) {
        return new Matrix4f().translate(0, lift, 0).scale(SIZE).translate(0, 0.5f, 0);
    }

    private static ItemStack model(String name) {
        ItemStack stack = new ItemStack(Material.PAPER);
        stack.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "lowy/skrzynia/" + name)));
        return stack;
    }
}
