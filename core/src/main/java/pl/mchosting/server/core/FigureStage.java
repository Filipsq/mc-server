package pl.mchosting.server.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.mchosting.server.api.Figures;

/**
 * Draws the figures: every part is an item display that is told where to go next, and the player's game moves it there. All
 * figures share one task; those with nobody near cost nothing but a look for players twice a second.
 */
final class FigureStage implements Figures {
    /** A figure appears when a player is this close, and moves when one is this close; in blocks. */
    private static final double VIEW = 72, MOVES = 28;
    /** Ticks between two looks for players, and between two steps of the head. */
    private static final int LOOKS = 10, HEAD_STEP = 4;
    /** Ticks a new display stands still, so that the player's game draws it once before it moves. */
    private static final int SETTLES = 3;

    private final JavaPlugin plugin;
    private final Map<String, Optional<FigurePlan>> plans = new HashMap<>();
    private final List<Stand> stands = new ArrayList<>();
    private int age;

    FigureStage(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    void start() {
        plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, 1, 1);
    }

    @Override
    public Optional<Figure> place(String name, Place place, Style style) {
        if (!plugin.getServer().isResourcePackRequired()) return Optional.empty();
        return plans.computeIfAbsent(name, this::plan).map(plan -> {
            Stand stand = new Stand(name, plan, place, style);
            stands.add(stand);
            return stand;
        });
    }

    /** From this plugin's own jar, in memory since the server started. */
    private Optional<FigurePlan> plan(String name) {
        try (InputStream file = plugin.getResource("postacie/" + name + ".txt")) {
            if (file == null) {
                plugin.getLogger().warning("Nie ma postaci " + name);
                return Optional.empty();
            }
            var reader = new BufferedReader(new InputStreamReader(file, StandardCharsets.UTF_8));
            return Optional.of(FigurePlan.read(reader.lines()));
        } catch (IOException | RuntimeException e) {
            plugin.getLogger().warning("Nie da się przeczytać postaci " + name + ": " + e.getMessage());
            return Optional.empty();
        }
    }

    private void tick() {
        age++;
        // A copy: a game may take its figures away while they are drawn.
        for (Stand stand : List.copyOf(stands)) stand.tick();
    }

    /** Takes all figures away, when the server stops. */
    void clear() {
        for (Stand stand : List.copyOf(stands)) stand.remove();
    }

    private final class Stand implements Figure {
        private final String name;
        private final FigurePlan plan;
        private final Place place;
        private final Style style;
        private final Map<FigurePlan.Part, ItemDisplay> parts = new LinkedHashMap<>();
        private final FigureGaze gaze = new FigureGaze();
        private List<Player> near = List.of();
        /** Ticks until it may move; 0 when it does already. */
        private int waits;

        private boolean looked;

        Stand(String name, FigurePlan plan, Place place, Style style) {
            this.name = name;
            this.plan = plan;
            this.place = place;
            this.style = style;
        }

        @Override
        public void remove() {
            stands.remove(this);
            hide();
        }

        private void hide() {
            parts.values().forEach(ItemDisplay::remove);
            parts.clear();
        }

        private void tick() {
            // Not all of them in the same tick.
            if (Math.floorMod(age + System.identityHashCode(this), LOOKS) == 0) look();
            if (parts.isEmpty()) return;
            if (near.isEmpty()) {
                waits = 1;
                return;
            }
            if (waits > 1) {
                waits--;
                return;
            }
            boolean wakes = waits == 1;
            waits = 0;
            int tick = age % plan.beat;
            boolean step = wakes || age % HEAD_STEP == 0;
            if (step) gaze.step(nearest());
            boolean back = looked && gaze.idle();
            looked = !gaze.idle();
            parts.forEach((part, shown) -> {
                boolean neck = part.head() || part.withHead();
                if (neck && looked) {
                    if (step) move(shown, plan.looking(part, tick + HEAD_STEP, gaze), HEAD_STEP);
                    return;
                }
                FigurePlan.Order order = part.begins(tick);
                if (order == null && (wakes || neck && back)) order = plan.rest(part, tick);
                if (order != null) move(shown, new FigurePlan.Pose(order.at(), order.turn()), order.ticks());
            });
            for (FigurePlan.Event event : plan.events)
                if (event.tick() == tick) FigureEffects.play(event.what(), at(event.at()), near);
        }

        /** Who is here; the figure appears for them, or goes when nobody is left. */
        private void look() {
            World world = plugin.getServer().getWorld(place.world());
            boolean seen = false;
            List<Player> close = new ArrayList<>();
            if (world != null)
                for (Player player : world.getPlayers()) {
                    Location at = player.getLocation();
                    double dx = at.getX() - place.x(), dy = at.getY() - place.y(), dz = at.getZ() - place.z();
                    double far = dx * dx + dy * dy + dz * dz;
                    seen |= far < VIEW * VIEW;
                    if (far < MOVES * MOVES) close.add(player);
                }
            near = close;
            boolean gone = parts.values().stream().anyMatch(shown -> !shown.isValid());
            if (!seen || gone) hide();
            if (seen
                    && parts.isEmpty()
                    && world.isChunkLoaded((int) Math.floor(place.x()) >> 4, (int) Math.floor(place.z()) >> 4))
                show(world);
        }

        private void show(World world) {
            Location feet = new Location(world, place.x(), place.y(), place.z(), place.yaw(), 0);
            for (FigurePlan.Part part : plan.parts) {
                if (style.without().contains(part.name())) continue;
                ItemStack item = ItemStack.of(Material.PAPER);
                item.editMeta(meta ->
                        meta.setItemModel(new NamespacedKey("mchosting", "postac/" + name + "/" + part.name())));
                FigurePlan.Pose pose = plan.pose(part, age);
                parts.put(part, world.spawn(feet, ItemDisplay.class, e -> {
                    e.setPersistent(false);
                    e.setItemStack(item);
                    e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                    e.setBrightness(new Display.Brightness(style.light(), style.light()));
                    e.setTransformation(transformation(pose));
                    if (style.outline() != Style.NO_OUTLINE) {
                        e.setGlowing(true);
                        e.setGlowColorOverride(Color.fromRGB(style.outline()));
                    }
                    if (parts.isEmpty()) {
                        e.setShadowRadius(.42f * style.scale());
                        e.setShadowStrength(.7f);
                    }
                }));
            }
            waits = SETTLES;
            looked = false;
        }

        private Transformation transformation(FigurePlan.Pose pose) {
            return new Transformation(
                    new Vector3f(pose.at()).mul(style.scale() / 16),
                    new Quaternionf(pose.turn()),
                    new Vector3f(style.scale()),
                    new Quaternionf());
        }

        private void move(ItemDisplay shown, FigurePlan.Pose pose, int ticks) {
            shown.setInterpolationDelay(0);
            shown.setInterpolationDuration(ticks);
            shown.setTransformation(transformation(pose));
        }

        /** From its eyes to those of the nearest player, as it sees it: to its left, up, forward. In blocks. */
        private Vector3f nearest() {
            Vector3f best = null;
            double yaw = Math.toRadians(place.yaw()), sin = Math.sin(yaw), cos = Math.cos(yaw);
            for (Player player : near) {
                if (!player.isValid() || !player.getWorld().getUID().equals(place.world())) continue;
                Location eyes = player.getEyeLocation();
                double dx = eyes.getX() - place.x(), dz = eyes.getZ() - place.z();
                Vector3f to = new Vector3f(
                        (float) (dx * cos + dz * sin),
                        (float) (eyes.getY() - place.y() - plan.eyes * style.scale() / 16),
                        (float) (dz * cos - dx * sin));
                if (best == null || to.lengthSquared() < best.lengthSquared()) best = to;
            }
            return best;
        }

        /** A point of the figure in the world. */
        private Location at(Vector3f point) {
            Vector3f p = new Vector3f(point).mul(style.scale() / 16).rotateY((float) -Math.toRadians(place.yaw()));
            return new Location(
                    parts.values().iterator().next().getWorld(), place.x() + p.x, place.y() + p.y, place.z() + p.z);
        }
    }
}
