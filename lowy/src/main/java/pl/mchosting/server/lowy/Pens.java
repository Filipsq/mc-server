package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Fence;
import org.bukkit.block.data.type.Lantern;
import org.bukkit.block.data.type.Stairs;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The players' bases behind the plaza. A player in the game gets a free base: their placed animals
 * walk around its pen (bigger for bigger sizes, glowing in the colour of their coat), a
 * sign above shows the owner and the income, and the yard has the owner's training board and two
 * clickable signs for upgrades.
 */
final class Pens {

    static final String TAG = "lowy_zagroda";

    private static final String FREE_LABEL = "<green><b>Wolna zagroda</b>\n<gray>Wejdź, aby zająć";
    private static final String RANGE_SIGN = "<aqua>Strzelnica";
    private static final String SPOT_LABEL = "<gold><b>Strzelnica</b>\n<gray>Stań na <gold>złotym bloku</gold>"
            + "\n<gray>broń strzela sama: <aqua>+zasięg\n<gray>W złote pole na tarczy: <gold>×3";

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
    /** The "Strzelnica" hints over the gold blocks of the training spots. */
    private final Map<Integer, TextDisplay> spotLabels = new HashMap<>();

    /** The painted boards of the shooting ranges. */
    private final Map<Integer, ItemDisplay> boards = new HashMap<>();

    private final Map<Integer, TextDisplay> targetSigns = new HashMap<>();
    private final Map<Integer, TextDisplay> penSigns = new HashMap<>();
    /** Owners at their range now: the signs of the yard would hang before their board. */
    private final Set<UUID> training = new HashSet<>();

    private final Map<UUID, SignClick> clickBoxes = new HashMap<>();
    private final Map<Integer, PenUpgradeEffect> effects = new HashMap<>();
    private final List<Entity> fixtures = new ArrayList<>();
    private final GlowTeams glow;
    /** The look each pen has now, so it is only rebuilt when it changes. */
    private final Map<Integer, Look> looks = new HashMap<>();
    /** The spot of each shown animal, in the order of {@link #animals}. */
    private final Map<Integer, List<Integer>> spotsShown = new HashMap<>();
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
        stopEffect(index);
        owners[index] = null;
        despawn(index);
        decorate(world, index, Set.of(), PenUpgrade.BASE_SLOTS);
        label(index, Text.text(FREE_LABEL));
        board(world, index, TargetTier.SLOMA);
        sign(targetSigns, index, Text.text(RANGE_SIGN));
        sign(penSigns, index, Text.text("<gray>Zagroda"));
    }

    /**
     * The signs a player sees. Without a base: all of them. With one: the signs of their own base
     * and the names over the other owned pens, but not "Wolna zagroda" or the training spots of
     * the other bases, which are of no use to them any more.
     */
    void showSigns(Plugin plugin, Player player, OptionalInt own) {
        for (Plot plot : Layout.plots()) {
            int index = plot.index();
            boolean mine = own.isPresent() && own.getAsInt() == index;
            boolean all = own.isEmpty() || mine;
            boolean yard = all && !training.contains(player.getUniqueId());
            show(plugin, player, labels.get(index), all || owners[index] != null);
            show(plugin, player, spotLabels.get(index), yard);
            show(plugin, player, targetSigns.get(index), yard);
            show(plugin, player, penSigns.get(index), yard);
        }
    }

    /** The signs of the yard are out of the way while their owner trains. */
    void trains(Plugin plugin, Player player, boolean now) {
        if (now ? training.add(player.getUniqueId()) : training.remove(player.getUniqueId())) {
            showSigns(plugin, player, plotOf(player.getUniqueId()));
        }
    }

    private static void show(Plugin plugin, Player player, Entity entity, boolean visible) {
        if (entity == null || !entity.isValid() || player.canSee(entity) == visible) {
            return;
        }
        if (visible) {
            player.showEntity(plugin, entity);
        } else {
            player.hideEntity(plugin, entity);
        }
    }

    /** Spawns the signs of all bases; called once the world is ready. */
    void build(World world) {
        clear();
        // Pens keep what the last owners built until the world is rebuilt: back to plain ones.
        for (int i = 0; i < owners.length; i++) {
            decorate(world, i, Set.of(), PenUpgrade.BASE_SLOTS);
        }
        for (Plot plot : Layout.plots()) {
            labels.put(plot.index(), text(world, plot.label(), Text.text(FREE_LABEL), 2.5f));
            targetSigns.put(plot.index(), text(world, raise(plot.targetSign()), Text.text(RANGE_SIGN), 1f));
            // What the gold block next to the target is for.
            Point spot = plot.spot();
            spotLabels.put(
                    plot.index(),
                    text(world, new Point(spot.x(), spot.y() + 2.2, spot.z()), Text.text(SPOT_LABEL), 0.8f));
            penSigns.put(plot.index(), text(world, raise(plot.penSign()), Text.text("<gray>Zagroda"), 1f));
            boards.put(plot.index(), painted(world, plot.board()));
            board(world, plot.index(), TargetTier.SLOMA);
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

    /** The round board of a range, without its look yet: see {@link #board}. */
    private ItemDisplay painted(World world, Point point) {
        ItemDisplay display = world.spawn(
                new Location(world, point.x() + offsetX, point.y(), point.z()), ItemDisplay.class, board -> {
                    board.setPersistent(false);
                    board.addScoreboardTag(TAG);
                    board.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                });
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
        String trophy = hunter.placed().stream()
                .max(java.util.Comparator.comparing(Specimen::income))
                .map(best -> "\n<gold>★ <white>" + best.displayName())
                .orElse("");
        label(
                plot,
                Text.text(
                        (hunter.rebirths() > 0
                                        ? Text.paint(
                                                        Rebirth.color(hunter.rebirths()),
                                                        "✦ " + Rebirth.title(hunter.rebirths()))
                                                + "\n"
                                        : "")
                                + "<yellow><name></yellow>\n<gold>+<income> ⛁/s" + trophy + "\n<aqua>Album "
                                + hunter.book().pagesDone() + "/" + Zone.values().length,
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
        String current = "<gold>" + PenStyle.forSlots(hunter.slots()).label();
        String offer = PenUpgrade.after(hunter.slots())
                .map(next -> {
                    var missing = next.price().subtract(hunter.money());
                    String action =
                            missing.signum() > 0 ? "<red>Brakuje " + Text.coins(missing) : "<green>Kliknij, aby kupić";
                    return "<aqua>" + PenStyle.forSlots(next.slots()).label() + " <white>· " + hunter.slots() + " → "
                            + next.slots() + "\n" + Text.coins(next.price())
                            + " <dark_gray>· " + action;
                })
                .orElse("<green>Największa zagroda · " + hunter.slots() + " miejsca");
        sign(penSigns, plot, Text.text(current + "\n" + offer));
    }

    /**
     * Rebuilds the owner's pen for its new size and plays the wave over it: the blocks that
     * changed turn into their new look row by row, starting at the gate.
     */
    void celebrate(World world, UUID owner, Set<PenDecor> decor, int slots) {
        plotOf(owner).ifPresent(index -> {
            stopEffect(index);
            Plot plot = Layout.plot(index);
            List<Block> blocks = new ArrayList<>();
            int minZ = Math.min(plot.penMinZ(), plot.yardMinZ());
            int maxZ = Math.max(plot.penMaxZ(), plot.yardMaxZ());
            for (int x = plot.minX(); x <= plot.maxX(); x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    for (int dy = 0; dy <= Plot.UPPER_FLOOR + 4; dy++) {
                        blocks.add(world.getBlockAt(x + offsetX, Layout.STAND_Y + dy, z));
                    }
                }
            }
            List<BlockData> before = blocks.stream().map(Block::getBlockData).toList();
            decorate(world, index, decor, slots);
            effects.put(index, new PenUpgradeEffect(world, plot, offsetX, slots, blocks, before));
        });
    }

    void tickEffects() {
        if (!effects.isEmpty()) {
            effects.values().removeIf(PenUpgradeEffect::advance);
        }
    }

    private void stopEffect(int index) {
        PenUpgradeEffect old = effects.remove(index);
        if (old != null) {
            old.clear();
        }
    }

    /** How a pen is built now: what the owner bought and whether it has the second floor. */
    private record Look(Set<PenDecor> decor, int slots) {
        boolean upper() {
            return PenUpgrade.upperFloor(slots);
        }
    }

    /**
     * Builds the pen with what the owner bought (or the plain one for an empty set): wooden posts
     * and fence or hedge or plank walls, a gate with a beam, sections, lanterns, flowers, floor,
     * and the second floor with stairs. Does nothing if it already looks so.
     */
    void decorate(World world, int plot, Set<PenDecor> decor, int slots) {
        Set<PenDecor> bought = decor.isEmpty() ? EnumSet.noneOf(PenDecor.class) : EnumSet.copyOf(decor);
        Look wanted = new Look(bought, slots);
        boolean upper = wanted.upper();
        if (wanted.equals(looks.get(plot))) {
            return;
        }
        // A wave still running here would hand out blocks of the look that is being replaced.
        stopEffect(plot);
        looks.put(plot, wanted);
        PenStyle style = PenStyle.forSlots(slots);
        Plot base = Layout.plot(plot);
        int y = Layout.STAND_Y;
        int floor2 = y + Plot.UPPER_FLOOR;
        boolean hedge = bought.contains(PenDecor.MUR);
        boolean walls = bought.contains(PenDecor.SCIANY);
        boolean lanterns = bought.contains(PenDecor.LATARNIE);
        int gateZ = base.opensNorth() ? base.penMinZ() : base.penMaxZ();
        int postHeight = upper ? Plot.UPPER_FLOOR - 1 : walls ? 3 : 2;
        // Match the entire entrance and the training deck to the current upgrade.
        for (int x = base.minX(); x <= base.maxX(); x++) {
            boolean side = x == base.minX() || x == base.maxX();
            for (int z = base.yardMinZ(); z <= base.yardMaxZ(); z++) {
                boolean spot = x == base.spotX() && z == base.trainingZ();
                boolean rim = side || z == base.yardMaxZ() || z == base.yardMinZ();
                Material deck = style == PenStyle.LAKA ? Material.SPRUCE_PLANKS : style.floor;
                if (rim && style != PenStyle.LAKA) {
                    deck = (x - base.minX()) % 3 == 1 ? style.accent : style.pillar;
                }
                put(world, x, y, z, spot ? Material.GOLD_BLOCK : deck);
                if (side) {
                    put(world, x, y + 1, z, style == PenStyle.LAKA ? Material.SPRUCE_FENCE : style.fence);
                }
            }
        }
        // Start from an empty pen (this also takes away the old glass walls and roof).
        for (int x = base.minX(); x <= base.maxX(); x++) {
            for (int z = base.penMinZ(); z <= base.penMaxZ(); z++) {
                for (int dy = 1; dy <= Plot.UPPER_FLOOR + 4; dy++) {
                    put(world, x, y + dy, z, Material.AIR);
                }
            }
        }
        for (int x = base.minX(); x <= base.maxX(); x++) {
            for (int z = base.penMinZ(); z <= base.penMaxZ(); z++) {
                int dx = x - base.minX();
                int dz = z - base.penMinZ();
                if (!onEdge(base, x, z)) {
                    boolean gold = bought.contains(PenDecor.ZLOTA_POSADZKA) && (dx + dz) % 2 == 0;
                    put(world, x, y, z, gold ? Material.GOLD_BLOCK : style.tile(dx, dz));
                    boolean path = x == base.aisleX() || x == base.stairsX();
                    boolean flowerSpot = dx % 2 == 1 && dz % 2 == 1 && (dx * 7 + dz * 3) % 4 == 0;
                    if (bought.contains(PenDecor.KWIATY) && flowerSpot && !path) {
                        if (style != PenStyle.LAKA) {
                            put(world, x, y, z, Material.GRASS_BLOCK);
                        }
                        put(world, x, y + 1, z, flower(dx, dz));
                    }
                    continue;
                }
                boolean gate = z == gateZ && x == base.aisleX();
                boolean gatePost = z == gateZ && Math.abs(x - base.aisleX()) == 1;
                boolean post = gatePost
                        || (z == base.penMinZ() || z == base.penMaxZ()) && dx % 7 == 0
                        || (x == base.minX() || x == base.maxX()) && dz % 7 == 0;
                put(world, x, y, z, style.tile(dx, dz));
                if (gate) {
                    continue;
                }
                if (post) {
                    int height = gatePost ? Math.max(postHeight, 3) : postHeight;
                    Material log = hedge && style == PenStyle.LAKA ? Material.DARK_OAK_LOG : style.pillar;
                    for (int dy = 1; dy <= height; dy++) {
                        put(world, x, y + dy, z, dy == height && style != PenStyle.LAKA ? style.accent : log);
                    }
                    if (lanterns && !upper && !gatePost) {
                        put(world, x, y + height + 1, z, Material.LANTERN);
                    }
                } else if (walls) {
                    put(world, x, y + 1, z, Material.SPRUCE_PLANKS);
                    put(world, x, y + 2, z, Material.SPRUCE_PLANKS);
                    put(world, x, y + 3, z, hedge ? Material.OAK_LEAVES : Material.SPRUCE_FENCE);
                } else if (hedge) {
                    put(world, x, y + 1, z, Material.OAK_LEAVES);
                    put(world, x, y + 2, z, Material.OAK_LEAVES);
                } else {
                    put(world, x, y + 1, z, style.fence);
                }
            }
        }
        // A beam over the gate, with a lantern hanging under it.
        for (int x = base.aisleX() - 1; x <= base.aisleX() + 1; x++) {
            put(world, x, y + 4, gateZ, style.accent);
        }
        if (lanterns) {
            hangingLantern(world, base.aisleX(), y + 3, gateZ);
        }
        if (upper) {
            upperFloor(world, base, y, floor2, style);
        }
        if (style != PenStyle.LAKA) {
            cornerTowers(world, base, upper ? floor2 : y, style, lanterns);
        }
        connectFences(world, base);
    }

    /** The second floor over the whole pen, with a railing and stairs along the right wall. */
    private void upperFloor(World world, Plot base, int y, int floor2, PenStyle style) {
        int stairsTop = base.middleZ();
        for (int x = base.minX(); x <= base.maxX(); x++) {
            for (int z = base.penMinZ(); z <= base.penMaxZ(); z++) {
                boolean hole = x == base.stairsX() && z > stairsTop && z < base.penMaxZ();
                if (!hole) {
                    put(world, x, floor2, z, style.tile(x - base.minX(), z - base.penMinZ()));
                }
                boolean holeEdge = Math.abs(x - base.stairsX()) == 1 && z > stairsTop && z < base.penMaxZ();
                if (onEdge(base, x, z) || holeEdge) {
                    put(world, x, floor2 + 1, z, style.fence);
                }
            }
        }
        // Steps from the gate side up to the back, filled underneath.
        for (int step = 0; step <= Plot.UPPER_FLOOR - 1; step++) {
            int z = base.penMaxZ() - 1 - step;
            for (int dy = 1; dy <= step; dy++) {
                put(world, base.stairsX(), y + dy, z, style.pillar);
            }
            Block block = world.getBlockAt(base.stairsX() + offsetX, y + 1 + step, z);
            block.setType(Material.SPRUCE_STAIRS, false);
            if (block.getBlockData() instanceof Stairs stairs) {
                stairs.setFacing(base.opensNorth() ? BlockFace.SOUTH : BlockFace.NORTH);
                block.setBlockData(stairs, false);
            }
        }
    }

    /** Keep each tower on the outer rim, away from animals, stairs and the entrance. */
    private void cornerTowers(World world, Plot base, int floor, PenStyle style, boolean lanterns) {
        Material crown = switch (style) {
            case LAS -> Material.MOSS_BLOCK;
            case SAD -> Material.PINK_WOOL;
            case BURSZTYN -> Material.HONEYCOMB_BLOCK;
            case MORZE -> Material.PRISMARINE_BRICKS;
            case LOD -> Material.BLUE_ICE;
            case OGIEN -> Material.GILDED_BLACKSTONE;
            case KRYSZTAL -> Material.AMETHYST_BLOCK;
            case KOSMOS -> Material.CRYING_OBSIDIAN;
            case AURORA -> Material.SEA_LANTERN;
            case LAKA -> Material.SPRUCE_LOG;
        };
        for (int x : new int[] {base.minX(), base.maxX()}) {
            for (int z : new int[] {base.penMinZ(), base.penMaxZ()}) {
                int dx = x == base.minX() ? 1 : -1;
                int dz = z == base.penMinZ() ? 1 : -1;
                put(world, x, floor + 1, z, style.pillar);
                put(world, x, floor + 2, z, style.accent);
                put(world, x, floor + 3, z, crown);
                for (int dy = 1; dy <= 2; dy++) {
                    put(world, x + dx, floor + dy, z, style.pillar);
                    put(world, x, floor + dy, z + dz, style.pillar);
                }
                if (lanterns) {
                    put(world, x, floor + 4, z, Material.LANTERN);
                }
            }
        }
    }

    private void hangingLantern(World world, int x, int y, int z) {
        Block block = world.getBlockAt(x + offsetX, y, z);
        block.setType(Material.LANTERN, false);
        if (block.getBlockData() instanceof Lantern lantern) {
            lantern.setHanging(true);
            block.setBlockData(lantern, false);
        }
    }

    private void put(World world, int x, int y, int z, Material material) {
        MapBuilder.placeDecor(world.getBlockAt(x + offsetX, y, z), material);
    }

    /**
     * Joins every fence of the pen to the fences and blocks next to it. Blocks placed without
     * physics stay single posts, and small animals walked out between them.
     */
    private void connectFences(World world, Plot base) {
        for (int x = base.minX(); x <= base.maxX(); x++) {
            for (int z = base.penMinZ(); z <= base.penMaxZ(); z++) {
                for (int dy = 1; dy <= Plot.UPPER_FLOOR + 1; dy++) {
                    Block block = world.getBlockAt(x + offsetX, Layout.STAND_Y + dy, z);
                    if (!(block.getBlockData() instanceof Fence fence)) {
                        continue;
                    }
                    for (BlockFace face : List.of(BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST)) {
                        Block next = block.getRelative(face);
                        boolean join = next.getBlockData() instanceof Fence
                                || next.getType().isOccluding()
                                || Tag.LEAVES.isTagged(next.getType());
                        fence.setFace(face, join);
                    }
                    block.setBlockData(fence, false);
                }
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

    /** The owner's board in the look of their training target: painted, on two posts of its material. */
    void board(World world, int plot, TargetTier target) {
        Plot base = Layout.plot(plot);
        for (int side = -1; side <= 1; side++) {
            for (int up = 1; up <= Plot.BOARD_HEIGHT; up++) {
                // Barriers behind the painting stop players and arrows between the posts.
                boolean postHere = side != 0 && up < Plot.BOARD_HEIGHT;
                world.getBlockAt(base.boardX() + offsetX, Layout.STAND_Y + up, base.trainingZ() + side)
                        .setType(postHere ? post(target) : Material.BARRIER, false);
            }
        }
        ItemDisplay display = boards.get(plot);
        if (display == null || !display.isValid()) {
            return;
        }
        boolean packed = CrateShow.available(Bukkit.getServer());
        ItemStack look = ItemStack.of(packed ? head(target) : Material.TARGET);
        if (packed) {
            String name = target.name().toLowerCase(Locale.ROOT);
            look.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "lowy/trening/tarcza_" + name)));
        }
        display.setItemStack(look);
        // The model of the pack is three blocks wide. Item displays show the north side of a model to
        // the south; the front of the board looks west.
        float size = (float) (2 * TrainingDrill.BOARD_RADIUS);
        display.setTransformationMatrix(new Matrix4f()
                .rotateY((float) (-Math.PI / 2))
                .scale(packed ? new Vector3f(size / 3) : new Vector3f(size, size, 0.25f)));
    }

    /** The block a target is made of. */
    static Material head(TargetTier target) {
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

    /** Shows the player's placed animals in their pen, each on its spot (see {@link PenSpots}). */
    void refresh(World world, UUID playerId, List<OwnedAnimal> placed) {
        OptionalInt found = plotOf(playerId);
        if (found.isEmpty()) {
            return;
        }
        int index = found.getAsInt();
        despawn(index);
        Plot plot = Layout.plot(index);
        Look look = looks.getOrDefault(index, new Look(Set.of(), PenUpgrade.BASE_SLOTS));
        OwnedAnimal champion = placed.stream()
                .max(java.util.Comparator.comparing(animal -> animal.specimen().income()))
                .orElse(null);
        int[] spots = PenSpots.assign(placed.stream().map(OwnedAnimal::section).toList(), false, look.upper());
        List<Entity> spawned = new ArrayList<>();
        List<Specimen> specimens = new ArrayList<>();
        List<Integer> used = new ArrayList<>();
        for (int i = 0; i < placed.size(); i++) {
            if (spots[i] < 0) {
                continue;
            }
            Specimen specimen = placed.get(i).specimen();
            Point point = plot.slot(spots[i]);
            // Face the yard and the path.
            float yaw = plot.opensNorth() ? 180f : 0f;
            Location at = new Location(world, point.x() + offsetX, point.y(), point.z(), yaw, 0f);
            boolean shulker = specimen.species() == Species.SHULKER;
            Entity entity = shulker ? GemPet.penShulker(at, specimen) : SpeciesLook.spawn(at, specimen.species());
            entity.addScoreboardTag(TAG);
            entity.setPersistent(false);
            entity.setSilent(true);
            entity.setInvulnerable(true);
            if (!shulker) SpeciesLook.style(entity, specimen.species());
            GemPet.tint(entity, specimen.finish());
            entity.customName(Text.text(
                    (placed.get(i) == champion ? "<gold>★ " : "")
                            + Text.paint(specimen.finish().color(), "<name>") + "\n"
                            + Text.paint(
                                    specimen.rarity().color(), specimen.rarity().displayName()),
                    Placeholder.unparsed("name", specimen.displayName())));
            entity.setCustomNameVisible(true);
            if (entity instanceof LivingEntity living) {
                // They walk around the pen; the warden would dig into the ground, so it stands.
                // Flying ones too: the pen has no roof, so they would fly away; they hover in place.
                living.setAI(SpeciesLook.walksInPen(specimen.species()));
                living.setCollidable(false);
                AttributeInstance scale = living.getAttribute(Attribute.SCALE);
                if (scale != null) {
                    scale.setBaseValue(specimen.size().scale());
                }
            }
            // The client also predicts collisions, so even ordinary animals need a team.
            glow.add(specimen.finish(), entity.getUniqueId().toString());
            if (specimen.finish() != Finish.ZWYKLY) {
                entity.setGlowing(true);
            }
            if (specimen.species().safari()) entity.setGlowing(true);
            spawned.add(entity);
            specimens.add(specimen);
            used.add(spots[i]);
        }
        animals.put(index, spawned);
        shown.put(index, specimens);
        spotsShown.put(index, used);
    }

    /** Animals that got out of their place (jumped, flew, were pushed) go back; a few times a second. */
    void keepInside() {
        animals.forEach((plot, entities) -> {
            Plot base = Layout.plot(plot);
            List<Integer> spots = spotsShown.getOrDefault(plot, List.of());
            Look look = looks.getOrDefault(plot, new Look(Set.of(), PenUpgrade.BASE_SLOTS));
            for (int i = 0; i < entities.size() && i < spots.size(); i++) {
                Entity entity = entities.get(i);
                if (!entity.isValid()) {
                    continue;
                }
                int spot = spots.get(i);
                Location at = entity.getLocation();
                if (!inPlace(base, spot, look.upper(), at.getX() - offsetX, at.getY(), at.getZ())) {
                    Point slot = base.slot(spot);
                    entity.teleport(new Location(entity.getWorld(), slot.x() + offsetX, slot.y(), slot.z()));
                }
            }
        });
    }

    private static boolean inPlace(Plot base, int spot, boolean upper, double x, double y, double z) {
        boolean inPen = x > base.minX() + 1 && x < base.maxX() && z > base.penMinZ() + 1 && z < base.penMaxZ();
        if (spot >= Plot.GROUND_SPOTS) {
            boolean byStairs = x > base.stairsX() - 1.2 && x < base.stairsX() + 2 && z > base.middleZ() + 0.5;
            double floor = Layout.STAND_Y + Plot.UPPER_FLOOR + 1;
            return inPen && !byStairs && y > floor - 0.5 && y < floor + 5;
        }
        boolean low = y > Layout.STAND_Y && y < Layout.STAND_Y + Plot.UPPER_FLOOR - 1;
        boolean onStairs = upper && x >= base.stairsX() && x < base.stairsX() + 1;
        return low && inPen && !onStairs;
    }

    /** Sparkles around animals with a precious coat; called every second. */
    void sparkle() {
        animals.forEach((plot, entities) -> {
            List<Specimen> specimens = shown.getOrDefault(plot, List.of());
            for (int i = 0; i < entities.size() && i < specimens.size(); i++) {
                Entity entity = entities.get(i);
                Finish finish = specimens.get(i).finish();
                if (entity.isValid() && finish != Finish.ZWYKLY) GemPet.shimmer(entity, finish);
                Particle particle = sparkle(finish);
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
            case MIEDZIANY -> Particle.WAX_OFF;
            case RUBINOWY -> Particle.CRIT;
            case SZAFIROWY -> Particle.ENCHANT;
            case ZORZOWY -> Particle.GLOW;
            case ZLOTY -> Particle.WAX_ON;
            case SZMARAGDOWY -> Particle.HAPPY_VILLAGER;
            case DIAMENTOWY -> Particle.END_ROD;
            case NETHERYTOWY -> Particle.SOUL_FIRE_FLAME;
            case TECZOWY -> Particle.TOTEM_OF_UNDYING;
            case GWIEZDNY -> Particle.FIREWORK;
            case PUSTKOWY -> Particle.PORTAL;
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
        spotsShown.remove(plot);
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
        effects.values().forEach(PenUpgradeEffect::clear);
        effects.clear();
        clickBoxes.clear();
        labels.clear();
        spotLabels.clear();
        targetSigns.clear();
        penSigns.clear();
        boards.clear();
        training.clear();
        looks.clear();
        spotsShown.clear();
    }
}
