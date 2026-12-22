package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Bat;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;
import org.joml.Matrix4f;

/**
 * What gathers around a rolled catch: blocks of its zone jump out of the ground and little animals from
 * the same zone come to watch. Every new rarity brings another animal and a block of that rarity, and
 * the whole ring jumps. Only the hunter sees them; nobody can shoot or bump into them.
 */
final class RollCrowd {
    static final String TAG = "lowy_widownia";

    /** Height or width of the little animals, whichever is more, whatever their kind. */
    private static final double ANIMAL_SIZE = .8;

    private static final float BLOCK_SIZE = .5f;
    /** Where there is no ground, every little animal has a block to stand on. */
    private static final float PERCH_SIZE = .85f;

    /** How far up and down the ground is looked for next to the catch. */
    private static final int GROUND_REACH = 3;

    private record Piece(Entity entity, Location base, double angle, int index, int born) {}

    private final Plugin plugin;
    private final Player player;
    private final Species caught;
    private final List<Piece> blocks = new ArrayList<>();
    private final List<Piece> animals = new ArrayList<>();
    private final List<Piece> perches = new ArrayList<>();
    private Location middle;
    private double radius;
    private double facing;
    private int jumpAt = -100;

    RollCrowd(Plugin plugin, Player player, Species caught) {
        this.plugin = plugin;
        this.player = player;
        this.caught = caught;
    }

    /** Opens the ring around the catch; {@code eye} is where the hunter watches from. */
    void open(Location feet, double width, double height, Location eye) {
        middle = feet.clone();
        radius = radius(width, height);
        Vector look = eye.toVector().subtract(feet.toVector());
        facing = Math.atan2(look.getZ(), look.getX());
        fill(0, 0, Rarity.POSPOLITY);
    }

    /** How far from the middle of a catch the little animals stand; the blocks are up to 1.5 farther. */
    static double radius(double width, double height) {
        return Math.max(1.3, Math.max(width, height) * .7) + 1.35;
    }

    /** A lucky throw: everyone jumps, and a new animal and a block of the new rarity join. */
    void step(int step, int age, Rarity rarity) {
        if (middle == null) return;
        jumpAt = age;
        fill(step, age, rarity);
    }

    private void fill(int step, int age, Rarity rarity) {
        while (blocks.size() < RollRing.blocks(step)) addBlock(rarity, age);
        while (animals.size() < RollRing.animals(step)) addAnimal(age);
    }

    private void addBlock(Rarity rarity, int age) {
        int index = blocks.size();
        double angle = RollRing.angle(index, RollRing.BLOCKS);
        Location base = spot(angle, radius + .95 + .25 * (index % 3));
        List<Material> land = land(caught.zone());
        Material material = rarity == Rarity.POSPOLITY ? land.get(index % land.size()) : treasure(rarity);
        blocks.add(new Piece(block(base, material), base, angle, index, age + index % 6));
    }

    private BlockDisplay block(Location at, Material material) {
        BlockDisplay block = at.getWorld().spawn(at, BlockDisplay.class, d -> {
            d.setPersistent(false);
            d.setVisibleByDefault(false);
            d.addScoreboardTag(TAG);
            d.setBlock(material.createBlockData());
            d.setBrightness(new org.bukkit.entity.Display.Brightness(14, 14));
            d.setTeleportDuration(1);
            d.setInterpolationDuration(1);
            d.setTransformationMatrix(new Matrix4f().scale(.001f));
        });
        player.showEntity(plugin, block);
        return block;
    }

    private void addAnimal(int age) {
        List<Species> kinds = Species.in(caught.zone()).stream()
                .filter(species -> !species.safari() && species != caught)
                .toList();
        if (kinds.isEmpty()) return;
        int index = animals.size();
        double angle = RollRing.angle(index, RollRing.ANIMALS);
        Location base = spot(angle, radius);
        Species species = kinds.get(index % kinds.size());
        Entity animal = SpeciesLook.spawn(base, species);
        animal.setVisibleByDefault(false);
        animal.addScoreboardTag(TAG);
        animal.setPersistent(false);
        animal.setSilent(true);
        animal.setInvulnerable(true);
        animal.setGravity(false);
        SpeciesLook.style(animal, species);
        if (animal instanceof Ageable young) young.setBaby();
        if (animal instanceof Bat bat) bat.setAwake(true);
        if (animal instanceof LivingEntity living) {
            living.setAI(false);
            living.setCollidable(false);
            AttributeInstance scale = living.getAttribute(Attribute.SCALE);
            if (scale != null) {
                double size = Math.max(.1, Math.max(living.getHeight(), living.getWidth()));
                scale.setBaseValue(Math.clamp(ANIMAL_SIZE / size, .12, 1.6));
            }
        }
        player.showEntity(plugin, animal);
        player.spawnParticle(Particle.POOF, base.clone().add(0, .3, 0), 6, .15, .15, .15, .02, null, true);
        if (age > 0) player.playSound(player, "entity.chicken.egg", SoundCategory.PLAYERS, .5f, 1.4f);
        animals.add(new Piece(animal, base, angle, index, age));
        if (inAir(base)) {
            Material ground = land(caught.zone()).getFirst();
            perches.add(new Piece(block(base, ground), base, angle, index, age));
        }
    }

    private static boolean inAir(Location feet) {
        return feet.clone().subtract(0, .2, 0).getBlock().isPassable();
    }

    /** The place {@code angle} radians from the hunter's side, on the ground there. */
    private Location spot(double angle, double distance) {
        double direction = facing + angle;
        Location at = middle.clone().add(Math.cos(direction) * distance, 0, Math.sin(direction) * distance);
        at.setY(ground(at, middle.getY()));
        return at;
    }

    /** The top of the ground or water near this height; the height itself over a drop or in a wall. */
    static double ground(Location at, double height) {
        World world = at.getWorld();
        int x = at.getBlockX();
        int z = at.getBlockZ();
        int from = (int) Math.floor(height) + 1;
        for (int y = from; y >= from - GROUND_REACH - 1; y--) {
            Block block = world.getBlockAt(x, y, z);
            boolean solid = !block.isPassable() || block.isLiquid();
            if (solid && y < from) {
                return block.isLiquid() ? y + .9 : block.getBoundingBox().getMaxY();
            }
            if (solid) return height;
        }
        return height;
    }

    /**
     * Every tick. {@code tension} from 0 to 1 while one six lies: the animals stand still and the blocks
     * shiver. {@code sinceEnd} counts from the final result, negative before it.
     */
    void frame(int age, double tension, int sinceEnd, Rarity rarity, int left) {
        boolean happy = sinceEnd >= 0 && rarity != Rarity.POSPOLITY;
        for (Piece piece : blocks) {
            int since = age - piece.born();
            double rise = RollRing.rise(since) * Math.clamp(left / 6.0, 0, 1);
            double up = .12 * Math.sin(age * .16 + piece.index() * 1.3)
                    + RollRing.wave(age - jumpAt, piece.angle(), 1.1)
                    + (happy ? .5 * RollRing.cheer(sinceEnd, piece.index()) : 0);
            double shiver = tension * .05 * Math.sin(age * 2.7 + piece.index());
            Location at = piece.base().clone().add(shiver, -.55 + .95 * rise + Math.max(-.1, up), 0);
            piece.entity().teleport(at);
            if (since == 1) dust(piece);
            float size = (float) Math.max(.001, BLOCK_SIZE * rise * (1 + .12 * tension));
            float turn = (float) (piece.index() + age * .05 + (happy ? sinceEnd * .12 : 0));
            BlockDisplay display = (BlockDisplay) piece.entity();
            display.setInterpolationDelay(0);
            display.setTransformationMatrix(
                    new Matrix4f().rotateY(turn).scale(size).translate(-.5f, -.5f, -.5f));
        }
        for (Piece piece : perches) {
            float size = (float)
                    Math.max(.001, PERCH_SIZE * RollRing.rise(age - piece.born() + 1) * Math.clamp(left / 6.0, 0, 1));
            BlockDisplay display = (BlockDisplay) piece.entity();
            display.setInterpolationDelay(0);
            display.setTransformationMatrix(new Matrix4f().scale(size).translate(-.5f, -1, -.5f));
        }
        for (Piece piece : animals) {
            double up = RollRing.wave(age - jumpAt, piece.angle(), .9);
            if (sinceEnd < 0) up = Math.max(up, tension > 0 ? 0 : RollRing.idle(age, piece.index()));
            if (happy) up = RollRing.cheer(sinceEnd, piece.index());
            Location at = piece.base().clone().add(0, up, 0);
            Vector look = middle.toVector().subtract(at.toVector()).setY(0);
            if (look.lengthSquared() > .001) at.setDirection(look);
            // Rare catches make them spin with joy.
            if (happy && rarity.compareTo(Rarity.EPICKI) >= 0) at.setYaw(at.getYaw() + sinceEnd * 24f);
            piece.entity().teleport(at);
            if (piece.entity() instanceof LivingEntity living) living.setBodyYaw(at.getYaw());
        }
    }

    private void dust(Piece piece) {
        BlockDisplay block = (BlockDisplay) piece.entity();
        player.spawnParticle(
                Particle.BLOCK, piece.base().clone().add(0, .1, 0), 7, .2, .05, .2, 0, block.getBlock(), true);
        if (piece.index() % 2 == 0) {
            player.playSound(
                    piece.base(),
                    block.getBlock().getSoundGroup().getPlaceSound(),
                    SoundCategory.PLAYERS,
                    .5f,
                    1.2f + .05f * piece.index());
        }
    }

    /** The little animals go up in puffs, the blocks are gone already. */
    void close() {
        for (Piece piece : animals) {
            if (player.isOnline()) {
                player.spawnParticle(
                        Particle.POOF, piece.entity().getLocation().add(0, .3, 0), 5, .15, .15, .15, .02, null, true);
            }
        }
        for (List<Piece> pieces : List.of(blocks, animals, perches)) {
            pieces.forEach(piece -> piece.entity().remove());
            pieces.clear();
        }
    }

    /** Blocks everyone knows from this zone. */
    static List<Material> land(Zone zone) {
        return switch (zone) {
            case LAKA ->
                List.of(Material.GRASS_BLOCK, Material.HAY_BLOCK, Material.PUMPKIN, Material.OAK_LOG, Material.MELON);
            case LAS ->
                List.of(Material.MOSS_BLOCK, Material.OAK_LOG, Material.BEE_NEST, Material.PODZOL, Material.BIRCH_LOG);
            case SAWANNA ->
                List.of(
                        Material.ACACIA_LOG,
                        Material.COARSE_DIRT,
                        Material.HAY_BLOCK,
                        Material.ORANGE_TERRACOTTA,
                        Material.ACACIA_PLANKS);
            case PUSTYNIA ->
                List.of(
                        Material.SAND,
                        Material.CHISELED_SANDSTONE,
                        Material.CACTUS,
                        Material.RED_SANDSTONE,
                        Material.TERRACOTTA);
            case DZUNGLA ->
                List.of(
                        Material.JUNGLE_LOG,
                        Material.MELON,
                        Material.BAMBOO_BLOCK,
                        Material.MOSSY_COBBLESTONE,
                        Material.MOSS_BLOCK);
            case BAGNO ->
                List.of(
                        Material.MUD,
                        Material.SLIME_BLOCK,
                        Material.MUDDY_MANGROVE_ROOTS,
                        Material.CLAY,
                        Material.MOSSY_COBBLESTONE);
            case GRZYBY ->
                List.of(
                        Material.MYCELIUM,
                        Material.RED_MUSHROOM_BLOCK,
                        Material.MUSHROOM_STEM,
                        Material.BROWN_MUSHROOM_BLOCK,
                        Material.SHROOMLIGHT);
            case TAJGA ->
                List.of(
                        Material.SPRUCE_LOG,
                        Material.SNOW_BLOCK,
                        Material.PODZOL,
                        Material.PUMPKIN,
                        Material.SPRUCE_PLANKS);
            case SZCZYTY ->
                List.of(
                        Material.STONE,
                        Material.SNOW_BLOCK,
                        Material.CALCITE,
                        Material.EMERALD_ORE,
                        Material.PACKED_ICE);
            case TUNDRA ->
                List.of(
                        Material.SNOW_BLOCK,
                        Material.BLUE_ICE,
                        Material.CARVED_PUMPKIN,
                        Material.PACKED_ICE,
                        Material.SPRUCE_PLANKS);
            case JASKINIE ->
                List.of(
                        Material.COAL_ORE,
                        Material.STONE,
                        Material.GOLD_ORE,
                        Material.DRIPSTONE_BLOCK,
                        Material.DIAMOND_ORE);
            case GLEBINY ->
                List.of(
                        Material.DEEPSLATE,
                        Material.SCULK,
                        Material.DEEPSLATE_DIAMOND_ORE,
                        Material.POLISHED_DEEPSLATE,
                        Material.SCULK_CATALYST);
            case KARMAZYNOWY ->
                List.of(
                        Material.CRIMSON_NYLIUM,
                        Material.CRIMSON_STEM,
                        Material.NETHER_WART_BLOCK,
                        Material.SHROOMLIGHT,
                        Material.NETHER_GOLD_ORE);
            case WYPACZONY ->
                List.of(
                        Material.WARPED_NYLIUM,
                        Material.WARPED_STEM,
                        Material.WARPED_WART_BLOCK,
                        Material.SHROOMLIGHT,
                        Material.CRYING_OBSIDIAN);
            case DOLINA_DUSZ ->
                List.of(
                        Material.SOUL_SAND,
                        Material.BONE_BLOCK,
                        Material.BASALT,
                        Material.MAGMA_BLOCK,
                        Material.BLACKSTONE);
            case END ->
                List.of(
                        Material.END_STONE,
                        Material.PURPUR_BLOCK,
                        Material.OBSIDIAN,
                        Material.CHORUS_FLOWER,
                        Material.END_STONE_BRICKS);
        };
    }

    /** The block a new rarity adds to the ring, in its colour. */
    static Material treasure(Rarity rarity) {
        return switch (rarity) {
            case POSPOLITY -> Material.IRON_BLOCK;
            case RZADKI -> Material.LAPIS_BLOCK;
            case SUPER_RZADKI -> Material.AMETHYST_BLOCK;
            case UNIKATOWY -> Material.EMERALD_BLOCK;
            case EPICKI -> Material.PURPLE_GLAZED_TERRACOTTA;
            case MAGICZNY -> Material.PINK_GLAZED_TERRACOTTA;
            case LEGENDARNY -> Material.GOLD_BLOCK;
            case RELIKTOWY -> Material.COPPER_BLOCK;
            case MITYCZNY -> Material.REDSTONE_BLOCK;
            default -> Material.DIAMOND_BLOCK;
        };
    }
}
