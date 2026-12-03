package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.TextDisplay;

/**
 * The pens behind the plaza. A player in the game gets a free pen; their placed animals stand in
 * it (without AI, a bit bigger for rarer sizes) and a sign above shows the owner and the income.
 */
final class Pens {

    static final String TAG = "lowy_zagroda";

    private final UUID[] owners = new UUID[Layout.PLOT_COUNT];
    private final Map<Integer, List<Entity>> animals = new HashMap<>();
    private final Map<Integer, TextDisplay> labels = new HashMap<>();

    /** Gives the player a free pen, or nothing if all are taken. */
    OptionalInt assign(UUID playerId) {
        OptionalInt current = plotOf(playerId);
        if (current.isPresent()) {
            return current;
        }
        for (int i = 0; i < owners.length; i++) {
            if (owners[i] == null) {
                owners[i] = playerId;
                return OptionalInt.of(i);
            }
        }
        return OptionalInt.empty();
    }

    OptionalInt plotOf(UUID playerId) {
        for (int i = 0; i < owners.length; i++) {
            if (playerId.equals(owners[i])) {
                return OptionalInt.of(i);
            }
        }
        return OptionalInt.empty();
    }

    /** Frees the player's pen and empties it. */
    void release(UUID playerId) {
        OptionalInt plot = plotOf(playerId);
        if (plot.isEmpty()) {
            return;
        }
        owners[plot.getAsInt()] = null;
        despawn(plot.getAsInt());
        label(plot.getAsInt(), Text.text("<gray>Wolna zagroda"));
    }

    /** Spawns the signs of all pens; called once the world is ready. */
    void showLabels(World world) {
        for (Plot plot : Layout.plots()) {
            TextDisplay old = labels.remove(plot.index());
            if (old != null) {
                old.remove();
            }
            Point point = plot.label();
            Consumer<TextDisplay> setup = display -> {
                display.setBillboard(Display.Billboard.CENTER);
                display.setPersistent(false);
                display.addScoreboardTag(TAG);
                display.text(Text.text("<gray>Wolna zagroda"));
            };
            labels.put(
                    plot.index(),
                    world.spawn(new Location(world, point.x(), point.y(), point.z()), TextDisplay.class, setup));
        }
    }

    void label(int plot, Component text) {
        TextDisplay display = labels.get(plot);
        if (display != null && display.isValid()) {
            display.text(text);
        }
    }

    /** The sign of an owned pen: name and coins per second. */
    void label(int plot, String ownerName, long incomePerSecond) {
        label(
                plot,
                Text.text(
                        "<yellow>Zagroda gracza <white><name></white>\n<gold>+<income> ⛁/s",
                        Placeholder.unparsed("name", ownerName),
                        Placeholder.unparsed("income", Money.format(incomePerSecond))));
    }

    /** Shows the player's placed animals in their pen. */
    void refresh(World world, UUID playerId, List<Specimen> placed) {
        OptionalInt found = plotOf(playerId);
        if (found.isEmpty()) {
            return;
        }
        int index = found.getAsInt();
        despawn(index);
        Plot plot = Layout.plot(index);
        List<Entity> spawned = new ArrayList<>();
        int slots = Math.min(placed.size(), Plot.GRID * Plot.GRID);
        for (int slot = 0; slot < slots; slot++) {
            Specimen specimen = placed.get(slot);
            Point point = plot.slot(slot);
            // Face the path the pen opens to.
            float yaw = plot.opensNorth() ? 180f : 0f;
            Location at = new Location(world, point.x(), point.y(), point.z(), yaw, 0f);
            Entity entity = world.spawnEntity(at, SpeciesLook.entity(specimen.species()));
            entity.addScoreboardTag(TAG);
            entity.setPersistent(false);
            entity.setSilent(true);
            entity.setInvulnerable(true);
            entity.customName(Text.text(
                    "<" + specimen.finish().color() + "><name></"
                            + specimen.finish().color() + ">",
                    Placeholder.unparsed("name", specimen.displayName())));
            entity.setCustomNameVisible(true);
            if (entity instanceof LivingEntity living) {
                living.setAI(false);
                AttributeInstance scale = living.getAttribute(Attribute.SCALE);
                if (scale != null) {
                    scale.setBaseValue(specimen.size().scale());
                }
            }
            spawned.add(entity);
        }
        animals.put(index, spawned);
    }

    private void despawn(int plot) {
        List<Entity> old = animals.remove(plot);
        if (old != null) {
            old.forEach(Entity::remove);
        }
    }

    void clear() {
        for (int i = 0; i < owners.length; i++) {
            despawn(i);
            owners[i] = null;
        }
        labels.values().forEach(Entity::remove);
        labels.clear();
    }
}
