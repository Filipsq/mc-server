package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Fence;
import org.bukkit.block.data.type.Wall;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.TextDisplay;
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

    /** The roof is this high above the floor, so big animals fit under it. */
    private static final int ROOF_HEIGHT = 8;

    private static final String FREE_LABEL = "<green><b>Wolna zagroda</b>\n<gray>Wejdź, aby zająć";
    private static final String RANGE_SIGN = "<aqua>Strzelnica";
    private static final String SPOT_LABEL = "<gold><b>Strzelnica</b>\n<gray>Stań na <gold>złotym bloku</gold>"
            + "\n<gray>i strzelaj w tarczę obok:\n<aqua>każde trafienie = +zasięg";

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
    private final GlowTeams glow;
    /** The look each pen has now, so it is only rebuilt when it changes. */
    private final Map<Integer, Set<PenDecor>> decorated = new HashMap<>();
    /** East offset of this map copy. */
    private final int offsetX;

    Pens(GlowTeams glow, int offsetX) {
        this.glow = glow;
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

    /** Gives the player this base if it is free and they have none yet. */
    boolean claim(UUID playerId, int plot) {
        if (plot < 0
                || plot >= owners.length
                || owners[plot] != null
                || plotOf(playerId).isPresent()) {
            return false;
        }
        owners[plot] = playerId;
        return true;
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
        decorate(world, index, Set.of());
        label(index, Text.text(FREE_LABEL));
        dummy(world, index, TargetTier.SLOMA);
        sign(targetSigns, index, Text.text(RANGE_SIGN));
        sign(penSigns, index, Text.text("<gray>Zagroda"));
    }

    /** Spawns the signs of all bases; called once the world is ready. */
    void build(World world) {
        clear();
        // Pens keep what the last owners built until the world is rebuilt: back to plain ones.
        for (int i = 0; i < owners.length; i++) {
            decorated.put(i, EnumSet.allOf(PenDecor.class));
            decorate(world, i, Set.of());
        }
        for (Plot plot : Layout.plots()) {
            labels.put(plot.index(), text(world, plot.label(), Text.text(FREE_LABEL), 2.5f));
            targetSigns.put(plot.index(), text(world, raise(plot.targetSign()), Text.text(RANGE_SIGN), 1f));
            // What the gold block next to the target is for.
            Point spot = plot.spot();
            text(world, new Point(spot.x(), spot.y() + 2.2, spot.z()), Text.text(SPOT_LABEL), 0.8f);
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

    /**
     * Builds the look the owner bought for the pen (or the plain one for an empty set): fence or
     * wall, glass walls, roof, lanterns, flowers and floor. Does nothing if it already looks so.
     */
    void decorate(World world, int plot, Set<PenDecor> decor) {
        Set<PenDecor> wanted = decor.isEmpty() ? EnumSet.noneOf(PenDecor.class) : EnumSet.copyOf(decor);
        if (wanted.equals(decorated.getOrDefault(plot, EnumSet.noneOf(PenDecor.class)))) {
            return;
        }
        decorated.put(plot, wanted);
        Plot base = Layout.plot(plot);
        int y = Layout.STAND_Y;
        boolean glass = wanted.contains(PenDecor.SCIANY);
        int lanternY = glass ? y + 4 : y + 2;
        for (int x = base.minX(); x <= base.maxX(); x++) {
            for (int z = base.penMinZ(); z <= base.penMaxZ(); z++) {
                int dx = x - base.minX();
                int dz = z - base.penMinZ();
                boolean edge = x == base.minX() || x == base.maxX() || z == base.penMinZ() || z == base.penMaxZ();
                if (edge) {
                    put(
                            world,
                            x,
                            y + 1,
                            z,
                            wanted.contains(PenDecor.MUR) ? Material.STONE_BRICK_WALL : Material.OAK_FENCE);
                    put(world, x, y + 2, z, glass ? Material.GLASS : Material.AIR);
                    put(world, x, y + 3, z, glass ? Material.GLASS : Material.AIR);
                    boolean lanternSpot = (dx % 7 == 0) && (dz % 7 == 0);
                    put(
                            world,
                            x,
                            lanternY,
                            z,
                            wanted.contains(PenDecor.LATARNIE) && lanternSpot ? Material.LANTERN : Material.AIR);
                    if (glass) {
                        put(
                                world,
                                x,
                                y + 4,
                                z,
                                wanted.contains(PenDecor.LATARNIE) && lanternSpot ? Material.LANTERN : Material.AIR);
                    }
                } else {
                    boolean gold = wanted.contains(PenDecor.ZLOTA_POSADZKA) && (dx + dz) % 2 == 0;
                    put(world, x, y, z, gold ? Material.GOLD_BLOCK : Material.GRASS_BLOCK);
                    boolean flowerSpot = dx % 2 == 1 && dz % 2 == 1 && (dx * 7 + dz * 3) % 4 == 0;
                    put(
                            world,
                            x,
                            y + 1,
                            z,
                            wanted.contains(PenDecor.KWIATY) && flowerSpot ? flower(dx, dz) : Material.AIR);
                }
                boolean skylight = dx % 4 == 2 && dz % 4 == 2;
                put(
                        world,
                        x,
                        y + ROOF_HEIGHT,
                        z,
                        wanted.contains(PenDecor.DACH)
                                ? (skylight ? Material.GLOWSTONE : Material.DARK_OAK_SLAB)
                                : Material.AIR);
            }
        }
        connectEdge(world, base);
    }

    private void put(World world, int x, int y, int z, Material material) {
        world.getBlockAt(x + offsetX, y, z).setType(material, false);
    }

    /**
     * Joins the fence or wall posts around the pen into one solid line. Blocks placed without
     * physics stay single posts, and small animals walked out between them.
     */
    private void connectEdge(World world, Plot base) {
        int y = Layout.STAND_Y + 1;
        for (int x = base.minX(); x <= base.maxX(); x++) {
            for (int z = base.penMinZ(); z <= base.penMaxZ(); z++) {
                if (!onEdge(base, x, z)) {
                    continue;
                }
                Block block = world.getBlockAt(x + offsetX, y, z);
                BlockData data = block.getBlockData();
                for (BlockFace face : List.of(BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST)) {
                    boolean joined = onEdge(base, x + face.getModX(), z + face.getModZ());
                    if (data instanceof Fence fence) {
                        fence.setFace(face, joined);
                    } else if (data instanceof Wall wall) {
                        wall.setHeight(face, joined ? Wall.Height.LOW : Wall.Height.NONE);
                    }
                }
                block.setBlockData(data, false);
            }
        }
    }

    private static boolean onEdge(Plot base, int x, int z) {
        boolean inside = x >= base.minX() && x <= base.maxX() && z >= base.penMinZ() && z <= base.penMaxZ();
        return inside && (x == base.minX() || x == base.maxX() || z == base.penMinZ() || z == base.penMaxZ());
    }

    private static Material flower(int dx, int dz) {
        Material[] flowers = {
            Material.POPPY, Material.DANDELION, Material.CORNFLOWER, Material.AZURE_BLUET, Material.ALLIUM
        };
        return flowers[Math.floorMod(dx * 3 + dz, flowers.length)];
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
            case KRYSZTAL -> Material.PRISMARINE_BRICKS;
            case ZORZA -> Material.PEARLESCENT_FROGLIGHT;
            case PUSTKA -> Material.BLACK_CONCRETE;
            case KOSMICZNA -> Material.END_STONE_BRICKS;
        };
    }

    private static Material post(TargetTier target) {
        return switch (target) {
            case SLOMA, DREWNO -> Material.OAK_FENCE;
            case KAMIEN, MIEDZ -> Material.COBBLESTONE_WALL;
            case ZELAZO, ZLOTO, LAPIS -> Material.IRON_BARS;
            case SZMARAGD, DIAMENT, AMETYST -> Material.END_ROD;
            case NETHERYT, OBSYDIAN -> Material.NETHER_BRICK_FENCE;
            case PURPUR, GWIEZDNA, KRYSZTAL, ZORZA, PUSTKA, KOSMICZNA -> Material.END_ROD;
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
                glow.add(specimen.finish(), entity.getUniqueId().toString());
                entity.setGlowing(true);
            }
            spawned.add(entity);
            specimens.add(specimen);
        }
        animals.put(index, spawned);
        shown.put(index, specimens);
    }

    /** Animals that got out of their pen (jumped, flew, were pushed) go back in; a few times a second. */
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
                glow.remove(entity.getUniqueId().toString());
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
        decorated.clear();
    }
}
