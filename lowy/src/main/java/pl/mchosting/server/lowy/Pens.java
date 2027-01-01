package pl.mchosting.server.lowy;

import java.util.ArrayList;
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
import org.bukkit.entity.BlockDisplay;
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
import org.bukkit.util.Vector;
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
    private static final String RANGE_SIGN = "<aqua>Tarcza\n<gray>Tu ją ulepszysz";
    private static final String PEN_SIGN = "<gold>Zagroda\n<gray>Tu ją powiększysz";
    private static final String SPOT_LABEL = "<gold><b>Strzelnica</b>\n<gray>Stań na <gold>złotym bloku</gold>"
            + "\n<gray>broń strzela sama: <aqua>+zasięg\n<gray>W złote pole na tarczy: <gold>×3";

    private static final float LABEL_SCALE = 2f;
    /** The words over the gate stay between the corner towers of the biggest pens. */
    private static final int LABEL_LINE_WIDTH = 200;

    /** Upward speed of an animal when the wave of an upgrade runs under it. */
    private static final double HOP = 0.36;

    /** Block names of {@link PenBuild} read once. */
    private static final Map<String, BlockData> BLOCKS = new HashMap<>();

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
    /** The wood of the two signs of each yard. */
    private final Map<Integer, List<Entity>> signWood = new HashMap<>();
    /** Owners at their range now: the signs of the yard would hang before their board. */
    private final Set<UUID> training = new HashSet<>();

    private final Map<UUID, SignClick> clickBoxes = new HashMap<>();
    private final Map<Integer, PenUpgradeEffect> effects = new HashMap<>();
    private final List<Entity> fixtures = new ArrayList<>();
    private final GlowTeams glow;
    /** The building that stands on each base now, so it is only rebuilt when it changes. */
    private final Map<Integer, PenStyle> looks = new HashMap<>();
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

    /** Gives the player this base if it is free, else another free one, or nothing if all are taken. */
    OptionalInt assign(UUID playerId, int liked) {
        claim(playerId, liked);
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
        rebuild(world, index, PenStyle.LAKA);
        label(index, Text.text(FREE_LABEL));
        board(world, index, TargetTier.SLOMA);
        sign(targetSigns, index, RANGE_SIGN);
        sign(penSigns, index, PEN_SIGN);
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
            for (Entity wood : signWood.getOrDefault(index, List.of())) {
                show(plugin, player, wood, yard);
            }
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
            rebuild(world, i, PenStyle.LAKA);
        }
        for (Plot plot : Layout.plots()) {
            labels.put(plot.index(), text(world, plot.label(PenStyle.LAKA.labelY), Text.text(FREE_LABEL), LABEL_SCALE));
            // What the gold block next to the target is for.
            spotLabels.put(plot.index(), text(world, plot.spotLabel(), Text.text(SPOT_LABEL), 0.8f));
            List<Entity> wood = new ArrayList<>();
            targetSigns.put(plot.index(), yardSign(world, plot.targetSign(), RANGE_SIGN, wood));
            penSigns.put(plot.index(), yardSign(world, plot.penSign(), PEN_SIGN, wood));
            signWood.put(plot.index(), wood);
            boards.put(plot.index(), painted(world, plot.board()));
            board(world, plot.index(), TargetTier.SLOMA);
            clickBox(world, plot.targetSign(), new SignClick(plot.index(), SignKind.TARGET));
            clickBox(world, plot.penSign(), new SignClick(plot.index(), SignKind.PEN));
        }
    }

    /** A wooden sign on two legs that faces the plaza. Gives its words; the wood is added to {@code wood}. */
    private TextDisplay yardSign(World world, Point foot, String words, List<Entity> wood) {
        float half = YardSign.WIDTH / 2;
        float frame = YardSign.FRAME;
        for (float x : new float[] {-half + 0.3f, half - 0.5f}) {
            wood.add(wood(world, foot, Material.STRIPPED_SPRUCE_LOG, x, 0, -0.14f, 0.2f, YardSign.BOTTOM, 0.1f));
        }
        wood.add(wood(
                world,
                foot,
                Material.STRIPPED_SPRUCE_WOOD,
                -half,
                YardSign.BOTTOM,
                -0.14f,
                YardSign.WIDTH,
                YardSign.HEIGHT,
                0.1f));
        wood.add(wood(
                world,
                foot,
                Material.DARK_OAK_PLANKS,
                -half + frame,
                YardSign.BOTTOM + frame,
                -0.1f,
                YardSign.WIDTH - 2 * frame,
                YardSign.HEIGHT - 2 * frame,
                0.1f));
        TextDisplay text =
                text(world, new Point(foot.x(), foot.y() + YardSign.MIDDLE, foot.z() + 0.02), Component.empty(), 1f);
        text.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
        text.setLineWidth(YardSign.LINE_WIDTH);
        write(text, words);
        return text;
    }

    /** One piece of a wooden sign, from its left lower back corner. */
    private BlockDisplay wood(
            World world,
            Point foot,
            Material block,
            float x,
            float y,
            float z,
            float width,
            float height,
            float depth) {
        BlockDisplay piece = world.spawn(
                new Location(world, foot.x() + offsetX, foot.y(), foot.z()), BlockDisplay.class, display -> {
                    display.setPersistent(false);
                    display.addScoreboardTag(TAG);
                    display.setBlock(block.createBlockData());
                    display.setTransformation(new Transformation(
                            new Vector3f(x, y, z),
                            new AxisAngle4f(),
                            new Vector3f(width, height, depth),
                            new AxisAngle4f()));
                });
        fixtures.add(piece);
        return piece;
    }

    /** Words in the middle of a wooden sign, however many lines they have. */
    private static void write(TextDisplay sign, String words) {
        sign.text(Text.text(words));
        float scale = YardSign.SCALE;
        sign.setTransformation(new Transformation(
                new Vector3f(0, -YardSign.textHeight(words) / 2, 0),
                new AxisAngle4f(),
                new Vector3f(scale, scale, scale),
                new AxisAngle4f()));
    }

    /** Words that always face the plaza and never turn after the player, so they stay off their neighbours. */
    private TextDisplay text(World world, Point point, Component text, float scale) {
        Consumer<TextDisplay> setup = display -> {
            display.setBillboard(Display.Billboard.FIXED);
            display.setRotation(0f, 0f);
            display.setLineWidth(LABEL_LINE_WIDTH);
            display.setPersistent(false);
            display.addScoreboardTag(TAG);
            display.text(text);
            display.setShadowed(true);
            // Nearly solid: the goods spinning over the stalls far behind do not mix with the words.
            display.setBackgroundColor(Color.fromARGB(225, 38, 25, 16));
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

    /** Small boxes side by side: one as wide as the sign would also reach that far out before it. */
    private void clickBox(World world, Point foot, SignClick click) {
        for (int i = 0; i < YardSign.BOXES; i++) {
            double x = foot.x() + (i - (YardSign.BOXES - 1) / 2.0) * YardSign.BOX_WIDTH;
            clickBoxPart(world, new Point(x, foot.y(), foot.z()), click);
        }
    }

    private void clickBoxPart(World world, Point point, SignClick click) {
        Consumer<Interaction> setup = box -> {
            box.setPersistent(false);
            box.addScoreboardTag(TAG);
            box.setInteractionWidth(YardSign.BOX_WIDTH);
            box.setInteractionHeight(YardSign.BOTTOM + YardSign.HEIGHT);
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

    private static void sign(Map<Integer, TextDisplay> signs, int plot, String words) {
        TextDisplay display = signs.get(plot);
        if (display != null && display.isValid()) {
            write(display, words);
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
        sign(targetSigns, plot, YardSign.target(hunter.target(), hunter.money()));
        sign(penSigns, plot, YardSign.pen(hunter.penLevel(), hunter.slots(), hunter.money()));
    }

    /**
     * Rebuilds the owner's pen in this look and plays the wave over it: the blocks that
     * changed turn into their new look row by row, starting at the gate.
     *
     * @param wait steps of two ticks before the wave starts, so a camera can get there first
     * @param viewer the owner when a camera shows them the wave, or null
     */
    void celebrate(World world, UUID owner, PenStyle look, int wait, PenUpgradeEffect.Viewer viewer) {
        plotOf(owner).ifPresent(index -> {
            stopEffect(index);
            Plot plot = Layout.plot(index);
            List<Block> blocks = new ArrayList<>();
            for (int x = 0; x < PenBuild.WIDTH; x++) {
                for (int z = 0; z < PenBuild.DEPTH; z++) {
                    for (int y = 0; y <= PenBuild.TOP; y++) {
                        blocks.add(block(world, plot, x, y, z));
                    }
                }
            }
            List<BlockData> before = blocks.stream().map(Block::getBlockData).toList();
            rebuild(world, index, look);
            effects.put(index, new PenUpgradeEffect(world, plot, offsetX, look, blocks, before, wait, viewer));
        });
    }

    /** True while a wave still runs over this player's pen. */
    boolean changing(UUID owner) {
        OptionalInt plot = plotOf(owner);
        return plot.isPresent() && effects.containsKey(plot.getAsInt());
    }

    /** Height of a building, for the camera that shows it. */
    static int height(PenStyle look) {
        return PenBuild.of(look).keySet().stream()
                .mapToInt(PenBuild.Cell::y)
                .max()
                .orElse(0);
    }

    /** Every two ticks: moves the waves on. The animals hop when one runs under them. */
    void tickEffects() {
        effects.entrySet().removeIf(entry -> {
            PenUpgradeEffect effect = entry.getValue();
            boolean done = effect.advance();
            for (Entity animal : animals.getOrDefault(entry.getKey(), List.of())) {
                if (animal.isValid() && effect.runsUnder(animal.getLocation().getBlockZ())) {
                    animal.setVelocity(new Vector(0, HOP, 0));
                }
            }
            return done;
        });
    }

    private void stopEffect(int index) {
        PenUpgradeEffect old = effects.remove(index);
        if (old != null) {
            old.clear();
        }
    }

    /** True when the pen that stands on this base now has the second floor. */
    private boolean upper(int plot) {
        return looks.getOrDefault(plot, PenStyle.LAKA).upperFloor();
    }

    /** Builds the base in this look, see {@link PenBuild}. Does nothing if it already stands. */
    void rebuild(World world, int plot, PenStyle style) {
        if (looks.get(plot) == style) {
            return;
        }
        // A wave still running here would hand out blocks of the look that is being replaced.
        stopEffect(plot);
        looks.put(plot, style);
        Plot base = Layout.plot(plot);
        Map<PenBuild.Cell, String> plan = PenBuild.of(style);
        BlockData air = Material.AIR.createBlockData();
        for (int x = 0; x < PenBuild.WIDTH; x++) {
            for (int z = 0; z < PenBuild.DEPTH; z++) {
                for (int y = 0; y <= PenBuild.TOP; y++) {
                    // The board of the range stands here too; it changes with the target, not the pen.
                    if (base.isBoard(base.minX() + x, Layout.STAND_Y + y, base.penMinZ() + z)) {
                        continue;
                    }
                    String wantedBlock = plan.get(new PenBuild.Cell(x, y, z));
                    BlockData data = wantedBlock == null ? air : BLOCKS.computeIfAbsent(wantedBlock, Pens::parse);
                    block(world, base, x, y, z).setBlockData(data, false);
                }
            }
        }
        connectFences(world, base);
        TextDisplay label = labels.get(plot);
        if (label != null && label.isValid()) {
            label.teleport(labelSpot(world, base, style));
        }
    }

    private static BlockData parse(String block) {
        String name = "minecraft:" + block;
        try {
            return Bukkit.createBlockData(name);
        } catch (IllegalArgumentException e) {
            // A state this version of the game does not know: the plain block is better than no pen.
            int states = name.indexOf('[');
            return Bukkit.createBlockData(states < 0 ? name : name.substring(0, states));
        }
    }

    /** A block of a base, counted from its north-west corner as in {@link PenBuild}. */
    private Block block(World world, Plot base, int x, int y, int z) {
        return world.getBlockAt(base.minX() + x + offsetX, Layout.STAND_Y + y, base.penMinZ() + z);
    }

    /** The owner's name hangs over the gate, above whatever stands there. */
    private Location labelSpot(World world, Plot base, PenStyle style) {
        Point at = base.label(style.labelY);
        return new Location(world, at.x() + offsetX, at.y(), at.z());
    }

    /**
     * Joins every fence of the base to the fences and blocks next to it. Blocks placed without
     * physics stay single posts, and small animals walked out between them.
     */
    private void connectFences(World world, Plot base) {
        for (int x = 0; x < PenBuild.WIDTH; x++) {
            for (int z = 0; z < PenBuild.DEPTH; z++) {
                for (int y = 1; y <= PenBuild.TOP; y++) {
                    Block block = block(world, base, x, y, z);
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
        OwnedAnimal champion = placed.stream()
                .max(java.util.Comparator.comparing(animal -> animal.specimen().income()))
                .orElse(null);
        boolean upper = upper(index);
        // The look may be of an earlier level: every animal is still here, see Plot.slot.
        boolean many = upper || placed.size() > Plot.GROUND_SPOTS;
        int[] spots = PenSpots.assign(placed.stream().map(OwnedAnimal::section).toList(), false, many);
        List<Entity> spawned = new ArrayList<>();
        List<Specimen> specimens = new ArrayList<>();
        List<Integer> used = new ArrayList<>();
        for (int i = 0; i < placed.size(); i++) {
            if (spots[i] < 0) {
                continue;
            }
            Specimen specimen = placed.get(i).specimen();
            Point point = plot.slot(spots[i], upper);
            // Face the yard and the path.
            float yaw = plot.opensNorth() ? 180f : 0f;
            double height = point.y() + SpeciesLook.hover(specimen.species());
            Location at = new Location(world, point.x() + offsetX, height, point.z(), yaw, 0f);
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
                            + Text.paint(specimen.finish().color(), "<name>") + " <dark_gray>•</dark_gray> "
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
            List<Specimen> specimens = shown.getOrDefault(plot, List.of());
            boolean upper = upper(plot);
            for (int i = 0; i < entities.size() && i < spots.size(); i++) {
                Entity entity = entities.get(i);
                if (!entity.isValid()) {
                    continue;
                }
                int spot = spots.get(i);
                Location at = entity.getLocation();
                Point slot = base.slot(spot, upper);
                double hover = SpeciesLook.hover(specimens.get(i).species());
                // A big bat grows from its middle, also down to the floor, and flies up from there.
                boolean low = hover > 0 && at.getY() < slot.y() + hover - 0.05;
                if (low || !inPlace(base, spot, upper, at.getX() - offsetX, at.getY(), at.getZ())) {
                    OwnMoves.teleport(
                            entity,
                            new Location(
                                    entity.getWorld(),
                                    slot.x() + offsetX,
                                    slot.y() + hover,
                                    slot.z(),
                                    at.getYaw(),
                                    at.getPitch()));
                }
            }
        });
    }

    private static boolean inPlace(Plot base, int spot, boolean upper, double x, double y, double z) {
        boolean inPen = x > base.minX() + 1 && x < base.maxX() && z > base.penMinZ() + 1 && z < base.penMaxZ();
        if (upper && spot >= Plot.GROUND_SPOTS) {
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
        signWood.clear();
        boards.clear();
        training.clear();
        looks.clear();
        spotsShown.clear();
    }
}
