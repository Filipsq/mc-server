package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.TextDisplay;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

/**
 * The players' bases behind the plaza. A player in the game gets a free base: their placed animals
 * walk around its pen (bigger for bigger sizes, glowing in the colour of their coat), a
 * sign above shows the owner and the income, and the yard has the owner's training dummy and two
 * clickable signs for upgrades.
 */
final class Pens {

    static final String TAG = "lowy_zagroda";

    /** What a clickable sign in a yard buys. */
    enum SignKind {
        TARGET,
        PEN
    }

    record SignClick(int plot, SignKind kind) {}

    private final UUID[] owners = new UUID[Layout.PLOT_COUNT];
    private final Map<Integer, List<Entity>> animals = new HashMap<>();
    private final Map<Integer, List<Specimen>> shown = new HashMap<>();
    private final Map<Integer, TextDisplay> labels = new HashMap<>();
    private final Map<Integer, TextDisplay> targetSigns = new HashMap<>();
    private final Map<Integer, TextDisplay> penSigns = new HashMap<>();
    private final Map<UUID, SignClick> clickBoxes = new HashMap<>();
    private final List<Entity> fixtures = new ArrayList<>();
    private final Scoreboard scoreboard;
    /** East offset of this map copy. */
    private final int offsetX;

    Pens(Scoreboard scoreboard, int offsetX) {
        this.scoreboard = scoreboard;
        this.offsetX = offsetX;
    }

    /** True if a base of this map copy is free. */
    boolean hasFreePlot() {
        for (UUID owner : owners) {
            if (owner == null) {
                return true;
            }
        }
        return false;
    }

    /** Players with a base here. */
    int ownerCount() {
        int count = 0;
        for (UUID owner : owners) {
            if (owner != null) {
                count++;
            }
        }
        return count;
    }

    /** Gives the player a free base, or nothing if all are taken. */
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

    Optional<UUID> owner(int plot) {
        return plot < 0 || plot >= owners.length ? Optional.empty() : Optional.ofNullable(owners[plot]);
    }

    /** Frees the player's base and empties it. */
    void release(World world, UUID playerId) {
        OptionalInt plot = plotOf(playerId);
        if (plot.isEmpty()) {
            return;
        }
        int index = plot.getAsInt();
        owners[index] = null;
        despawn(index);
        label(index, Text.text("<gray>Wolna zagroda"));
        dummy(world, index, TargetTier.SLOMA);
        sign(targetSigns, index, Text.text("<gray>Strzelnica"));
        sign(penSigns, index, Text.text("<gray>Zagroda"));
    }

    /** Spawns the signs of all bases; called once the world is ready. */
    void build(World world) {
        clear();
        for (Plot plot : Layout.plots()) {
            labels.put(plot.index(), text(world, plot.label(), Text.text("<gray>Wolna zagroda"), 2.5f));
            targetSigns.put(plot.index(), text(world, raise(plot.targetSign()), Text.text("<gray>Strzelnica"), 1f));
            penSigns.put(plot.index(), text(world, raise(plot.penSign()), Text.text("<gray>Zagroda"), 1f));
            clickBox(world, plot.targetSign(), new SignClick(plot.index(), SignKind.TARGET));
            clickBox(world, plot.penSign(), new SignClick(plot.index(), SignKind.PEN));
        }
    }

    private static Point raise(Point point) {
        return new Point(point.x(), point.y() + 1.6, point.z());
    }

    private TextDisplay text(World world, Point point, Component text, float scale) {
        Consumer<TextDisplay> setup = display -> {
            display.setBillboard(Display.Billboard.CENTER);
            display.setPersistent(false);
            display.addScoreboardTag(TAG);
            display.text(text);
            display.setShadowed(true);
            display.setBackgroundColor(Color.fromARGB(110, 0, 0, 0));
            display.setTransformation(new Transformation(
                    new Vector3f(), new AxisAngle4f(), new Vector3f(scale, scale, scale), new AxisAngle4f()));
        };
        TextDisplay display =
                world.spawn(new Location(world, point.x() + offsetX, point.y(), point.z()), TextDisplay.class, setup);
        fixtures.add(display);
        return display;
    }

    private void clickBox(World world, Point point, SignClick click) {
        Consumer<Interaction> setup = box -> {
            box.setPersistent(false);
            box.addScoreboardTag(TAG);
            box.setInteractionWidth(1.6f);
            box.setInteractionHeight(2.4f);
            box.setResponsive(true);
        };
        Interaction box =
                world.spawn(new Location(world, point.x() + offsetX, point.y(), point.z()), Interaction.class, setup);
        clickBoxes.put(box.getUniqueId(), click);
        fixtures.add(box);
    }

    /** The upgrade a clicked entity stands for, if it is one of the yard signs. */
    Optional<SignClick> signClick(Entity entity) {
        return Optional.ofNullable(clickBoxes.get(entity.getUniqueId()));
    }

    private void label(int plot, Component text) {
        TextDisplay display = labels.get(plot);
        if (display != null && display.isValid()) {
            display.text(text);
        }
    }

    private void sign(Map<Integer, TextDisplay> signs, int plot, Component text) {
        TextDisplay display = signs.get(plot);
        if (display != null && display.isValid()) {
            display.text(text);
        }
    }

    /** Signs of an owned base: name and income above the pen, prices on the yard signs. */
    void update(int plot, String ownerName, Hunter hunter) {
        label(
                plot,
                Text.text(
                        "<yellow><name></yellow>\n<gold>+<income> ⛁/s",
                        Placeholder.unparsed("name", ownerName),
                        Placeholder.unparsed("income", Money.format(hunter.incomePerSecond()))));
        TargetTier target = hunter.target();
        sign(
                targetSigns,
                plot,
                Text.text(target.next()
                        .map(next -> "<aqua>" + target.displayName() + " <white>→</white> " + next.displayName() + "\n"
                                + Text.coins(next.price()) + "\n<yellow>Kliknij, aby kupić")
                        .orElse("<aqua>" + target.displayName() + "\n<green>Najlepsza tarcza!")));
        sign(
                penSigns,
                plot,
                Text.text(PenUpgrade.after(hunter.slots())
                        .map(next -> "<green>Zagroda " + hunter.slots() + " <white>→</white> " + next.slots() + "\n"
                                + Text.coins(next.price()) + "\n<yellow>Kliknij, aby kupić")
                        .orElse("<green>Zagroda " + hunter.slots() + "\n<green>Największa!")));
    }

    /** Rebuilds the owner's dummy in the material of their training target. */
    void dummy(World world, int plot, TargetTier target) {
        Plot base = Layout.plot(plot);
        int y = Layout.STAND_Y;
        world.getBlockAt(base.dummyX() + offsetX, y + 1, base.trainingZ()).setType(post(target), false);
        world.getBlockAt(base.dummyX() + offsetX, y + 4, base.trainingZ()).setType(head(target), false);
    }

    private static Material head(TargetTier target) {
        return switch (target) {
            case SLOMA -> Material.HAY_BLOCK;
            case DREWNO -> Material.OAK_LOG;
            case KAMIEN -> Material.STONE;
            case MIEDZ -> Material.COPPER_BLOCK;
            case ZELAZO -> Material.IRON_BLOCK;
            case ZLOTO -> Material.GOLD_BLOCK;
            case LAPIS -> Material.LAPIS_BLOCK;
            case SZMARAGD -> Material.EMERALD_BLOCK;
            case DIAMENT -> Material.DIAMOND_BLOCK;
            case AMETYST -> Material.AMETHYST_BLOCK;
            case NETHERYT -> Material.NETHERITE_BLOCK;
            case OBSYDIAN -> Material.CRYING_OBSIDIAN;
            case PURPUR -> Material.PURPUR_BLOCK;
            case GWIEZDNA -> Material.BEACON;
        };
    }

    private static Material post(TargetTier target) {
        return switch (target) {
            case SLOMA, DREWNO -> Material.OAK_FENCE;
            case KAMIEN, MIEDZ -> Material.COBBLESTONE_WALL;
            case ZELAZO, ZLOTO, LAPIS -> Material.IRON_BARS;
            case SZMARAGD, DIAMENT, AMETYST -> Material.END_ROD;
            case NETHERYT, OBSYDIAN -> Material.NETHER_BRICK_FENCE;
            case PURPUR, GWIEZDNA -> Material.END_ROD;
        };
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
        List<Specimen> specimens = new ArrayList<>();
        int slots = Math.min(placed.size(), Plot.GRID * Plot.GRID);
        for (int slot = 0; slot < slots; slot++) {
            Specimen specimen = placed.get(slot);
            Point point = plot.slot(slot);
            // Face the yard and the path.
            float yaw = plot.opensNorth() ? 180f : 0f;
            Location at = new Location(world, point.x() + offsetX, point.y(), point.z(), yaw, 0f);
            Entity entity = world.spawnEntity(at, SpeciesLook.entity(specimen.species()));
            entity.addScoreboardTag(TAG);
            entity.setPersistent(false);
            entity.setSilent(true);
            entity.setInvulnerable(true);
            SpeciesLook.style(entity, specimen.species());
            entity.customName(Text.text(
                    Text.paint(specimen.finish().color(), "<name>") + "\n"
                            + Text.paint(
                                    specimen.rarity().color(), specimen.rarity().displayName()),
                    Placeholder.unparsed("name", specimen.displayName())));
            entity.setCustomNameVisible(true);
            if (entity instanceof LivingEntity living) {
                // They walk around the pen; the warden would dig into the ground, so it stands.
                living.setAI(specimen.species() != Species.WARDEN);
                AttributeInstance scale = living.getAttribute(Attribute.SCALE);
                if (scale != null) {
                    scale.setBaseValue(specimen.size().scale());
                }
            }
            if (specimen.finish() != Finish.ZWYKLY) {
                team(specimen.finish()).addEntry(entity.getUniqueId().toString());
                entity.setGlowing(true);
            }
            spawned.add(entity);
            specimens.add(specimen);
        }
        animals.put(index, spawned);
        shown.put(index, specimens);
    }

    private Team team(Finish finish) {
        String name = "lowy_" + finish.name().toLowerCase(java.util.Locale.ROOT);
        Team team = scoreboard.getTeam(name);
        if (team == null) {
            team = scoreboard.registerNewTeam(name);
        }
        team.color(
                switch (finish) {
                    case ZWYKLY -> NamedTextColor.WHITE;
                    case SREBRNY -> NamedTextColor.GRAY;
                    case ZLOTY -> NamedTextColor.GOLD;
                    case SZMARAGDOWY -> NamedTextColor.GREEN;
                    case DIAMENTOWY -> NamedTextColor.AQUA;
                    case NETHERYTOWY -> NamedTextColor.DARK_PURPLE;
                    case TECZOWY -> NamedTextColor.LIGHT_PURPLE;
                    case GWIEZDNY -> NamedTextColor.YELLOW;
                    case GALAKTYCZNY -> NamedTextColor.BLUE;
                });
        return team;
    }

    /** Animals that got out of their pen (jumped, flew, were pushed) go back in; every second. */
    void keepInside() {
        animals.forEach((plot, entities) -> {
            Plot base = Layout.plot(plot);
            for (int i = 0; i < entities.size(); i++) {
                Entity entity = entities.get(i);
                if (!entity.isValid()) {
                    continue;
                }
                Location at = entity.getLocation();
                double x = at.getX() - offsetX;
                boolean inside = x > base.minX() + 1
                        && x < base.maxX()
                        && at.getZ() > base.penMinZ() + 1
                        && at.getZ() < base.penMaxZ()
                        && at.getY() > Layout.STAND_Y
                        && at.getY() < Layout.STAND_Y + 5;
                if (!inside) {
                    Point slot = base.slot(i);
                    entity.teleport(new Location(entity.getWorld(), slot.x() + offsetX, slot.y(), slot.z()));
                }
            }
        });
    }

    /** Sparkles around animals with a precious coat; called every second. */
    void sparkle() {
        animals.forEach((plot, entities) -> {
            List<Specimen> specimens = shown.getOrDefault(plot, List.of());
            for (int i = 0; i < entities.size() && i < specimens.size(); i++) {
                Entity entity = entities.get(i);
                Particle particle = sparkle(specimens.get(i).finish());
                if (particle != null && entity.isValid()) {
                    double size = specimens.get(i).size().scale();
                    entity.getWorld()
                            .spawnParticle(
                                    particle,
                                    entity.getLocation().add(0, 0.6 * size, 0),
                                    3,
                                    0.3 * size,
                                    0.4 * size,
                                    0.3 * size,
                                    0.01);
                }
            }
        });
    }

    private static Particle sparkle(Finish finish) {
        return switch (finish) {
            case ZWYKLY, SREBRNY -> null;
            case ZLOTY -> Particle.WAX_ON;
            case SZMARAGDOWY -> Particle.HAPPY_VILLAGER;
            case DIAMENTOWY -> Particle.END_ROD;
            case NETHERYTOWY -> Particle.SOUL_FIRE_FLAME;
            case TECZOWY -> Particle.TOTEM_OF_UNDYING;
            case GWIEZDNY -> Particle.FIREWORK;
            case GALAKTYCZNY -> Particle.REVERSE_PORTAL;
        };
    }

    /** True for entities this class made. */
    boolean owns(Entity entity) {
        if (clickBoxes.containsKey(entity.getUniqueId()) || fixtures.contains(entity)) {
            return true;
        }
        for (List<Entity> list : animals.values()) {
            if (list.contains(entity)) {
                return true;
            }
        }
        return false;
    }

    private void despawn(int plot) {
        List<Entity> old = animals.remove(plot);
        shown.remove(plot);
        if (old != null) {
            for (Entity entity : old) {
                Team team = scoreboard.getEntryTeam(entity.getUniqueId().toString());
                if (team != null) {
                    team.removeEntry(entity.getUniqueId().toString());
                }
                entity.remove();
            }
        }
    }

    void clear() {
        for (int i = 0; i < owners.length; i++) {
            despawn(i);
            owners[i] = null;
        }
        fixtures.forEach(Entity::remove);
        fixtures.clear();
        clickBoxes.clear();
        labels.clear();
        targetSigns.clear();
        penSigns.clear();
    }
}
