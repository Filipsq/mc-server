package pl.mchosting.server.lowy;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.sound.SoundStop;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3dc;
import org.joml.Vector3f;

/**
 * Draws an attack in the world for one hunter and nobody else: its models are item displays with models of the
 * resource pack, the rest is particles and sounds.
 */
final class ShotScreen implements ShotStage {

    private static final Display.Brightness LIT = new Display.Brightness(15, 15);
    /** Shots are seen from as far as the server sends them. */
    private static final float VIEW_RANGE = 4;

    private static final Quaternionfc STRAIGHT = new Quaternionf();
    private static final String SOUNDS = "mchosting:lowy.bron.";

    /** The items of all attacks by model and colour. There are only a few hundred, so they are kept. */
    private static final Map<String, ItemStack> ITEMS = new HashMap<>();

    private static final Map<Crumb, BlockData> CRUMBS = new EnumMap<>(Crumb.class);

    private final Plugin plugin;
    private final Player viewer;
    /** What carries the sounds to the hunter's ears. */
    private Entity ears;

    private final Map<String, Piece> pieces = new HashMap<>();
    private int tick;

    ShotScreen(Plugin plugin, Player viewer) {
        this.plugin = plugin;
        this.viewer = viewer;
        ears = viewer;
    }

    /** From now on the hunter looks through this camera, so it carries the sounds. */
    void hearAt(Entity camera) {
        ears = camera;
    }

    /** One model on the screen: what it looks like now and the last tick it was drawn in. */
    private static final class Piece {
        private final ItemDisplay display;
        private ItemStack look;
        private int drawn;

        Piece(ItemDisplay display, ItemStack look, int drawn) {
            this.display = display;
            this.look = look;
            this.drawn = drawn;
        }
    }

    @Override
    public void model(String key, String model, int colour, Vector3dc at, Quaternionfc turn, Vector3dc size) {
        show(key, item(model, colour), at, turn, size, 1, Display.Billboard.FIXED);
    }

    @Override
    public void flicker(String key, String model, int colour, Vector3dc at, Quaternionfc turn, Vector3dc size) {
        show(key, item(model, colour), at, turn, size, 0, Display.Billboard.FIXED);
    }

    @Override
    public void sign(String key, String model, int colour, Vector3dc at, double size) {
        show(key, item(model, colour), at, STRAIGHT, ShotKit.cube(size), 1, Display.Billboard.CENTER);
    }

    private void show(
            String key,
            ItemStack look,
            Vector3dc at,
            Quaternionfc turn,
            Vector3dc size,
            int glide,
            Display.Billboard billboard) {
        Transformation shape = new Transformation(
                new Vector3f(),
                new Quaternionf(turn),
                new Vector3f((float) size.x(), (float) size.y(), (float) size.z()),
                new Quaternionf());
        Location spot = place(at);
        Piece piece = pieces.get(key);
        if (piece == null) {
            ItemDisplay display = viewer.getWorld().spawn(spot, ItemDisplay.class, d -> {
                d.setPersistent(false);
                d.setVisibleByDefault(false);
                d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                d.setBrightness(LIT);
                d.setViewRange(VIEW_RANGE);
                d.setBillboard(billboard);
                d.setItemStack(look);
                d.setTeleportDuration(glide);
                d.setInterpolationDuration(glide);
                d.setTransformation(shape);
            });
            viewer.showEntity(plugin, display);
            pieces.put(key, new Piece(display, look, tick));
            return;
        }
        piece.drawn = tick;
        if (piece.look != look) {
            piece.look = look;
            piece.display.setItemStack(look);
        }
        piece.display.teleport(spot);
        piece.display.setInterpolationDelay(0);
        piece.display.setTransformation(shape);
    }

    /** The end of a tick of the attack: models that were not drawn in it are gone. */
    void sweep() {
        pieces.values().removeIf(piece -> {
            if (piece.drawn == tick) {
                return false;
            }
            piece.display.remove();
            return true;
        });
        tick++;
    }

    Logger logger() {
        return plugin.getLogger();
    }

    /** Takes all models away. */
    void clear() {
        pieces.values().forEach(piece -> piece.display.remove());
        pieces.clear();
    }

    @Override
    public void dust(Vector3dc at, int colour, double size) {
        particle(Particle.DUST, at, new Particle.DustOptions(Color.fromRGB(colour), (float) size));
    }

    @Override
    public void spark(Vector3dc from, Vector3dc to, int colour, int ticks) {
        particle(Particle.TRAIL, from, new Particle.Trail(place(to), Color.fromRGB(colour), Math.max(1, ticks)));
    }

    private <T> void particle(Particle particle, Vector3dc at, T data) {
        viewer.spawnParticle(particle, at.x(), at.y(), at.z(), 1, 0, 0, 0, 0, data, true);
    }

    @Override
    public void puff(Puff puff, Vector3dc at, Vector3dc speed) {
        Particle particle = particle(puff);
        // The breath of a dragon takes how strong it is as its data.
        Object data = particle == Particle.DRAGON_BREATH ? 1f : null;
        viewer.spawnParticle(particle, at.x(), at.y(), at.z(), 0, speed.x(), speed.y(), speed.z(), 1, data, true);
    }

    private static Particle particle(Puff puff) {
        return switch (puff) {
            case DRAGON_BREATH -> Particle.DRAGON_BREATH;
            case ELECTRIC_SPARK -> Particle.ELECTRIC_SPARK;
            case SMOKE -> Particle.SMOKE;
            case CLOUD -> Particle.CLOUD;
            case FLAME -> Particle.FLAME;
            case SOUL_FLAME -> Particle.SOUL_FIRE_FLAME;
            case SOUL -> Particle.SOUL;
            case LAVA -> Particle.LAVA;
            case SNOWFLAKE -> Particle.SNOWFLAKE;
            case CRIT -> Particle.CRIT;
            case PORTAL -> Particle.REVERSE_PORTAL;
            case SPLASH -> Particle.SPLASH;
            case ASH -> Particle.WHITE_ASH;
        };
    }

    @Override
    public void crumbs(Crumb crumb, Vector3dc at, int count, double wide) {
        BlockData block = CRUMBS.computeIfAbsent(crumb, made -> material(made).createBlockData());
        viewer.spawnParticle(
                Particle.BLOCK, at.x(), at.y(), at.z(), count, wide / 2, wide / 3, wide / 2, .15, block, true);
    }

    private static Material material(Crumb crumb) {
        return switch (crumb) {
            case EARTH -> Material.COARSE_DIRT;
            case WOOD -> Material.OAK_WOOD;
            case STRAW -> Material.HAY_BLOCK;
            case ICE -> Material.PACKED_ICE;
            case SNOW -> Material.SNOW_BLOCK;
            case IRON -> Material.IRON_BLOCK;
            case GOLD -> Material.GOLD_BLOCK;
            case STONE -> Material.STONE;
            case COAL -> Material.COAL_BLOCK;
        };
    }

    @Override
    public void sound(String key, double volume, double pitch) {
        viewer.playSound(ofPack(key, volume, pitch), ears.isValid() ? ears : viewer);
    }

    /** A sound of a weapon from the resource pack. */
    static Sound ofPack(String key, double volume, double pitch) {
        return Sound.sound(Key.key(SOUNDS + key), Sound.Source.PLAYER, (float) volume, (float) pitch);
    }

    /** Stops a sound that has no reason any more, like the string of a bow that was let down. */
    void hush(String key) {
        viewer.stopSound(SoundStop.named(Key.key(SOUNDS + key)));
    }

    private Location place(Vector3dc at) {
        World world = viewer.getWorld();
        return new Location(world, at.x(), at.y(), at.z());
    }

    /** The item that shows a model of the pack in a colour. */
    private static ItemStack item(String model, int colour) {
        return ITEMS.computeIfAbsent(model + '#' + colour, name -> {
            ItemStack stack = new ItemStack(Material.LEATHER_HORSE_ARMOR);
            stack.editMeta(LeatherArmorMeta.class, meta -> {
                meta.setColor(Color.fromRGB(colour));
                meta.setItemModel(new NamespacedKey("mchosting", model));
            });
            return stack;
        });
    }
}
