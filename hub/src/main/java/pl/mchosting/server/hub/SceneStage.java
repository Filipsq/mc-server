package pl.mchosting.server.hub;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Vector3f;
import pl.mchosting.server.api.Figures;
import pl.mchosting.server.api.ParkourCourses;

/**
 * Puts the {@link Scene} of the hub into the world: signs, floating models and the people of the
 * plaza with a box around each that takes the clicks. Nothing of it is saved with the world, so
 * nothing old is ever left behind.
 */
final class SceneStage {

    static final long STEP_TICKS = 20L;

    /** Signs with numbers change every second step. */
    private static final int COUNT_STEPS = 2;

    private static final int PLATE = 0x60101418;
    /** Texts of this size and bigger are meant to be read from the other end of the island. */
    private static final float BIG_TEXT = 3f;

    private static final float FAR = 4f;
    private static final float HOST_WIDTH = 2.3f;

    private final Plugin plugin;
    private final World world;
    private final Scene scene;
    private final HubGames games;

    private final List<Entity> entities = new ArrayList<>();
    private final List<Figures.Figure> figures = new ArrayList<>();
    private final Map<TextDisplay, String> counters = new HashMap<>();
    private final Map<ItemDisplay, Float> turning = new HashMap<>();
    private final Map<UUID, Scene.Host> hosts = new HashMap<>();
    private int step;

    SceneStage(Plugin plugin, World world, Scene scene, HubGames games) {
        this.plugin = plugin;
        this.world = world;
        this.scene = scene;
        this.games = games;
    }

    /** The person whose box or body was clicked, if any. */
    Optional<Scene.Host> host(Entity clicked) {
        return Optional.ofNullable(hosts.get(clicked.getUniqueId()));
    }

    /** Puts everything up; call when every other plugin is enabled. Main thread only. */
    void open() {
        scene.labels().forEach(this::spawn);
        if (HubPack.active(plugin.getServer())) {
            scene.models().forEach(this::spawn);
        }
        scene.hosts().forEach(this::spawn);
        refreshCounters();
    }

    /** Takes everything down. */
    void close() {
        entities.forEach(Entity::remove);
        figures.forEach(Figures.Figure::remove);
        entities.clear();
        figures.clear();
        counters.clear();
        turning.clear();
        hosts.clear();
    }

    /** Turns the models, renews the numbers and puts up again what somebody removed. */
    void tick() {
        if (world.getPlayers().isEmpty()) {
            return;
        }
        if (!entities.stream().allMatch(Entity::isValid)) {
            close();
            open();
            return;
        }
        turning.forEach((model, degrees) -> model.setRotation(model.getYaw() + degrees, 0));
        if (++step % COUNT_STEPS == 0) {
            refreshCounters();
        }
    }

    private void refreshCounters() {
        counters.forEach((label, topic) -> label.text(numbers(topic)));
    }

    private Component numbers(String topic) {
        if (topic.equals(Scene.RECORDS)) {
            ParkourCourses courses = plugin.getServer().getServicesManager().load(ParkourCourses.class);
            return RecordBoard.text(courses == null ? List.of() : courses.best(Climb.ID));
        }
        String gameId = topic.substring(Scene.PLAYERS.length());
        return HubText.text(Scene.playersText(games.isRunning(gameId), games.players(gameId)));
    }

    private Location at(double x, double y, double z, float yaw) {
        Location at = new Location(world, x, y, z, yaw, 0);
        // The chunks of the plaza stay loaded, or its people would vanish whenever nobody is near.
        world.addPluginChunkTicket(at.getBlockX() >> 4, at.getBlockZ() >> 4, plugin);
        return at;
    }

    private void spawn(Scene.Label label) {
        boolean turns = label.yaw() == null;
        Location at = at(label.x(), label.y(), label.z(), turns ? 0 : label.yaw());
        TextDisplay display = world.spawn(at, TextDisplay.class, text -> {
            prepare(text, label.scale(), label.scale() >= BIG_TEXT ? FAR : 1);
            text.setBillboard(turns ? Display.Billboard.CENTER : Display.Billboard.FIXED);
            text.setLineWidth(1000);
            text.setAlignment(TextDisplay.TextAlignment.CENTER);
            text.setShadowed(true);
            text.setDefaultBackground(false);
            text.setBackgroundColor(Color.fromARGB(label.plate() ? PLATE : 0));
            text.text(HubText.text(label.text()));
        });
        entities.add(display);
        if (!label.topic().isEmpty()) {
            counters.put(display, label.topic());
        }
    }

    private void spawn(Scene.Model model) {
        // An item in a display shows its back to where the display looks.
        Location at = at(model.x(), model.y(), model.z(), model.yaw() + 180);
        ItemDisplay display = world.spawn(at, ItemDisplay.class, item -> {
            prepare(item, model.scale(), FAR);
            ItemStack stack = ItemStack.of(Material.PAPER);
            stack.editMeta(meta -> meta.setItemModel(new NamespacedKey(HubPack.NAMESPACE, model.item())));
            item.setItemStack(stack);
            item.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            item.setTeleportDuration((int) STEP_TICKS);
        });
        entities.add(display);
        if (model.turnTicks() > 0) {
            turning.put(display, 360f * STEP_TICKS / model.turnTicks());
        }
    }

    private static void prepare(Display display, float scale, float viewRange) {
        display.setPersistent(false);
        display.setBrightness(new Display.Brightness(15, 15));
        display.setViewRange(viewRange);
        Transformation base = display.getTransformation();
        display.setTransformation(new Transformation(
                base.getTranslation(), base.getLeftRotation(), new Vector3f(scale), base.getRightRotation()));
    }

    private void spawn(Scene.Host host) {
        Location at = at(host.x(), host.y(), host.z(), host.yaw());
        Entity body = figure(host, at).orElseGet(() -> villager(at));
        entities.add(body);
        hosts.put(body.getUniqueId(), host);
    }

    /** Our own figure and the box around it, if players see the resource pack. */
    private Optional<Entity> figure(Scene.Host host, Location at) {
        Figures service = plugin.getServer().getServicesManager().load(Figures.class);
        if (service == null) {
            return Optional.empty();
        }
        Figures.Style style =
                Figures.Style.of(Scene.HOST_SCALE).leaving(host.without().toArray(String[]::new));
        return service.place(
                        host.figure(),
                        new Figures.Place(world.getUID(), at.getX(), at.getY(), at.getZ(), at.getYaw()),
                        style)
                .map(figure -> {
                    figures.add(figure);
                    return world.spawn(at, Interaction.class, box -> {
                        box.setPersistent(false);
                        box.setInteractionWidth(HOST_WIDTH);
                        box.setInteractionHeight((float) host.height() + .3f);
                        box.setResponsive(true);
                    });
                });
    }

    private Villager villager(Location at) {
        return world.spawn(at, Villager.class, villager -> {
            villager.setPersistent(false);
            villager.setAI(false);
            villager.setInvulnerable(true);
            villager.setSilent(true);
            villager.setCollidable(false);
        });
    }
}
