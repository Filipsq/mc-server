package pl.mchosting.server.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.joml.Vector3f;
import pl.mchosting.server.api.Figures;

/**
 * Draws the figures: every part is an item display that is told where to go next, and the player's game moves it there. All
 * figures share one task; those with nobody near cost nothing but a look for players twice a second.
 */
final class FigureStage implements Figures {
    /** A figure appears when a player is this close, and moves when one is this close; in blocks. */
    private static final double VIEW = 72, MOVES = 28;
    /** How far a figure that stands somewhere ever reaches from its feet, to any side and up, in its pixels. */
    static final float AROUND = 36, TALL = 54;
    /** Ticks between two looks for players, and between two steps of the head. */
    private static final int LOOKS = 10, HEAD_STEP = 4;
    /** Ticks a new display stands still, so that the player's game draws it once before it moves. */
    private static final int SETTLES = 3;

    private final JavaPlugin plugin;
    private final Map<String, Optional<FigurePlan>> plans = new HashMap<>();
    private final List<Stand> stands = new ArrayList<>();
    private final List<FigureActor> actors = new ArrayList<>();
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

    @Override
    public Optional<Actor> act(String name, Place place, Style style, Supplier<Set<UUID>> audience) {
        World world = plugin.getServer().getWorld(place.world());
        if (world == null || !plugin.getServer().isResourcePackRequired()) return Optional.empty();
        return plans.computeIfAbsent(name, this::plan).map(plan -> {
            var body = new FigureBody(name, plan, place, style);
            FigureActor actor = new FigureActor(plugin, plan, body, world, audience, actors::remove);
            actors.add(actor);
            return actor;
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
        for (FigureActor actor : List.copyOf(actors)) actor.tick();
    }

    /** Takes all figures away, when the server stops. */
    void clear() {
        for (Stand stand : List.copyOf(stands)) stand.remove();
        for (FigureActor actor : List.copyOf(actors)) actor.remove();
    }

    private final class Stand implements Figure {
        private final FigurePlan plan;
        private final Place place;
        private final Style style;
        private final FigureBody body;
        private final FigureGaze gaze = new FigureGaze();
        private List<Player> near = List.of();
        /** Ticks until it may move; 0 when it does already. */
        private int waits;

        private boolean looked;

        Stand(String name, FigurePlan plan, Place place, Style style) {
            this.plan = plan;
            this.place = place;
            this.style = style;
            body = new FigureBody(name, plan, place, style);
        }

        @Override
        public float top() {
            return body.top();
        }

        @Override
        public void remove() {
            stands.remove(this);
            body.hide();
        }

        private void tick() {
            // Not all of them in the same tick.
            if (Math.floorMod(age + System.identityHashCode(this), LOOKS) == 0) look();
            if (!body.shown()) return;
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
            body.each((part, shown) -> {
                boolean neck = part.head() || part.withHead();
                if (neck && looked) {
                    if (step) body.move(shown, plan.looking(part, tick + HEAD_STEP, gaze), HEAD_STEP);
                    return;
                }
                FigurePlan.Order order = part.begins(tick);
                if (order == null && (wakes || neck && back)) order = plan.rest(part, tick);
                if (order != null) body.move(shown, new FigurePlan.Pose(order.at(), order.turn()), order.ticks());
            });
            for (FigurePlan.Event event : plan.events)
                if (event.tick() == tick) FigureEffects.play(event.what(), body.at(event.at()), near);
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
            if (!seen || body.broken()) body.hide();
            if (seen
                    && !body.shown()
                    && world.isChunkLoaded((int) Math.floor(place.x()) >> 4, (int) Math.floor(place.z()) >> 4)) {
                float pixel = style.scale() / 16;
                // Without its room the player's game draws a figure also when they look the other way.
                body.show(world, age, part -> {
                    part.setDisplayWidth(2 * AROUND * pixel);
                    part.setDisplayHeight(TALL * pixel);
                });
                waits = SETTLES;
                looked = false;
            }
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
    }
}
