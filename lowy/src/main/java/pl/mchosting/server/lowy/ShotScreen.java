package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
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
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.joml.Vector3f;

/**
 * Draws an attack in the world: its models are item displays with models of the resource pack, the rest is particles
 * and sounds. The hunter whose shot it is sees all of it, and so do the other hunters near by, unless a part of it is
 * drawn {@link ShotStage#only only} for some of them.
 */
final class ShotScreen {

    private static final Display.Brightness LIT = new Display.Brightness(15, 15);
    /** Shots are seen from as far as the server sends them. */
    private static final float VIEW_RANGE = 4;
    /** Other hunters see the parts of a shot that are this near to them. */
    private static final double OTHERS_SEE = 96;
    /** And they hear it from where it is, but not as loud as their own shots. */
    private static final double OTHERS_HEAR = .35;

    private static final Quaternionfc STRAIGHT = new Quaternionf();
    private static final String SOUNDS = "mchosting:lowy.bron.";
    private static final Color LEAVES = Color.fromRGB(0x7ddc5a);

    /** The items of all attacks by model and colour. There are only a few hundred, so they are kept. */
    private static final Map<String, ItemStack> ITEMS = new HashMap<>();

    private static final Map<ShotStage.Crumb, BlockData> CRUMBS = new EnumMap<>(ShotStage.Crumb.class);

    private final Plugin plugin;
    private final Player hunter;
    private final World world;
    private final ShotShows.Crowd crowd;
    private final ShotStage stage;
    /** What carries the sounds to the hunter's ears. */
    private Entity ears;

    private final Map<String, Piece> pieces = new HashMap<>();
    /** The other hunters who see this attack now, and where they are. */
    private List<Seer> others = List.of();
    /** Everybody who was shown a piece of it. */
    private final Set<Player> shown = new HashSet<>();
    /** Where the attack is in this tick, for the ears of the others. */
    private Vector3dc middle = new Vector3d();

    private int tick;

    private ShotScreen(Plugin plugin, Player hunter, ShotShows.Crowd crowd, boolean own, boolean rest) {
        this.plugin = plugin;
        this.hunter = hunter;
        this.world = hunter.getWorld();
        this.crowd = crowd;
        this.stage = new Stage(own, rest, "");
        this.ears = hunter;
    }

    /** For the hunter and all the others. */
    static ShotScreen forAll(Plugin plugin, Player hunter, ShotShows.Crowd crowd) {
        return new ShotScreen(plugin, hunter, crowd, true, true);
    }

    /** For the hunter alone. */
    static ShotScreen forHunter(Plugin plugin, Player hunter) {
        return new ShotScreen(plugin, hunter, nobody -> List.of(), true, false);
    }

    /** For the others, when the hunter sees something else. */
    static ShotScreen forOthers(Plugin plugin, Player hunter, ShotShows.Crowd crowd) {
        return new ShotScreen(plugin, hunter, crowd, false, true);
    }

    private record Seer(Player player, Vector3dc at) {

        boolean near(Vector3dc place) {
            return at.distanceSquared(place) <= OTHERS_SEE * OTHERS_SEE;
        }
    }

    ShotStage stage() {
        return stage;
    }

    /** From now on the hunter looks through this camera, so it carries the sounds. */
    void hearAt(Entity camera) {
        ears = camera;
    }

    /** One model on the screen: what it looks like now and the last tick it was drawn in. */
    private static final class Piece {
        private final ItemDisplay display;
        private ItemStack look;
        private Location spot;
        private Transformation shape;
        private int drawn;

        Piece(ItemDisplay display, ItemStack look, Location spot, Transformation shape) {
            this.display = display;
            this.look = look;
            this.spot = spot;
            this.shape = shape;
        }
    }

    /** The start of a tick of the attack, which is around {@code at} now: who sees it? */
    void look(Vector3dc at) {
        middle = at;
        List<Seer> now = new ArrayList<>();
        Set<Player> gone = new HashSet<>(shown);
        for (Player other : crowd.of(hunter)) {
            Location spot = other.getLocation();
            now.add(new Seer(other, new Vector3d(spot.getX(), spot.getY(), spot.getZ())));
            gone.remove(other);
        }
        others = now;
        for (Player player : gone) {
            pieces.values().forEach(piece -> reveal(piece.display, player, false));
            shown.remove(player);
        }
    }

    private void reveal(Entity display, Player player, boolean wanted) {
        // After a far teleport the server forgets what it was told to show, so this is asked every tick.
        if (player.canSee(display) == wanted) {
            return;
        }
        if (wanted) {
            player.showEntity(plugin, display);
        } else {
            player.hideEntity(plugin, display);
        }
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

    /** Stops a sound that has no reason any more, like the string of a bow that was let down. */
    void hush(String key) {
        SoundStop stop = SoundStop.named(Key.key(SOUNDS + key));
        hunter.stopSound(stop);
        others.forEach(other -> other.player().stopSound(stop));
    }

    /** A sound of a weapon from the resource pack. */
    static Sound ofPack(String key, double volume, double pitch) {
        return Sound.sound(Key.key(SOUNDS + key), Sound.Source.PLAYER, (float) volume, (float) pitch);
    }

    /** The stage for some eyes; the names of all models on it begin with {@code painter}. */
    private final class Stage implements ShotStage {

        private final boolean own;
        private final boolean rest;
        private final String painter;

        Stage(boolean own, boolean rest, String painter) {
            this.own = own;
            this.rest = rest;
            this.painter = painter;
        }

        @Override
        public ShotStage only(Eyes eyes) {
            return new Stage(own && eyes == Eyes.HUNTER, rest && eyes == Eyes.OTHERS, painter);
        }

        @Override
        public ShotStage apart(String other) {
            return new Stage(own, rest, other);
        }

        /** The hunter may be gone from here, back in the hub. */
        private boolean hunterThere() {
            return own && hunter.getWorld().equals(world);
        }

        /** Everybody of these eyes who sees something at this place. */
        private void each(Vector3dc at, Consumer<Player> action) {
            if (hunterThere()) {
                action.accept(hunter);
            }
            if (rest) {
                for (Seer other : others) {
                    if (other.near(at)) {
                        action.accept(other.player());
                    }
                }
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
                String name,
                ItemStack look,
                Vector3dc at,
                Quaternionfc turn,
                Vector3dc size,
                int glide,
                Display.Billboard billboard) {
            String key = painter + name;
            Piece piece = pieces.get(key);
            if (piece == null && !own && others.stream().noneMatch(other -> other.near(at))) {
                return;
            }
            Transformation shape = new Transformation(
                    new Vector3f(),
                    new Quaternionf(turn),
                    new Vector3f((float) size.x(), (float) size.y(), (float) size.z()),
                    new Quaternionf());
            Location spot = new Location(world, at.x(), at.y(), at.z());
            if (piece == null) {
                ItemDisplay display = world.spawn(spot, ItemDisplay.class, d -> {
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
                piece = new Piece(display, look, spot, shape);
                pieces.put(key, piece);
            } else {
                change(piece, look, spot, shape);
            }
            piece.drawn = tick;
            reveal(piece.display, hunter, own);
            for (Seer other : others) {
                boolean sees = rest && other.near(at);
                reveal(piece.display, other.player(), sees);
                if (sees) {
                    shown.add(other.player());
                }
            }
        }

        /** Tells the players only what is new: many pieces stand still. */
        private static void change(Piece piece, ItemStack look, Location spot, Transformation shape) {
            if (piece.look != look) {
                piece.look = look;
                piece.display.setItemStack(look);
            }
            if (!piece.spot.equals(spot)) {
                piece.spot = spot;
                piece.display.teleport(spot);
            }
            if (!piece.shape.equals(shape)) {
                piece.shape = shape;
                piece.display.setInterpolationDelay(0);
                piece.display.setTransformation(shape);
            }
        }

        @Override
        public void dust(Vector3dc at, int colour, double size) {
            particle(Particle.DUST, at, new Particle.DustOptions(Color.fromRGB(colour), (float) size));
        }

        @Override
        public void spark(Vector3dc from, Vector3dc to, int colour, int ticks) {
            Location goal = new Location(world, to.x(), to.y(), to.z());
            particle(Particle.TRAIL, from, new Particle.Trail(goal, Color.fromRGB(colour), Math.max(1, ticks)));
        }

        private <T> void particle(Particle particle, Vector3dc at, T data) {
            each(at, seer -> seer.spawnParticle(particle, at.x(), at.y(), at.z(), 1, 0, 0, 0, 0, data, true));
        }

        @Override
        public void puff(Puff puff, Vector3dc at, Vector3dc speed) {
            Particle particle = kind(puff);
            Object data = data(puff);
            each(
                    at,
                    seer -> seer.spawnParticle(
                            particle, at.x(), at.y(), at.z(), 0, speed.x(), speed.y(), speed.z(), 1, data, true));
        }

        @Override
        public void crumbs(Crumb crumb, Vector3dc at, int count, double wide) {
            BlockData block =
                    CRUMBS.computeIfAbsent(crumb, made -> material(made).createBlockData());
            each(
                    at,
                    seer -> seer.spawnParticle(
                            Particle.BLOCK,
                            at.x(),
                            at.y(),
                            at.z(),
                            count,
                            wide / 2,
                            wide / 3,
                            wide / 2,
                            .15,
                            block,
                            true));
        }

        @Override
        public void sound(String key, double volume, double pitch) {
            if (hunterThere()) {
                hunter.playSound(ofPack(key, volume, pitch), ears.isValid() ? ears : hunter);
            }
            if (rest) {
                Sound quiet = ofPack(key, volume * OTHERS_HEAR, pitch);
                others.forEach(other -> other.player().playSound(quiet, middle.x(), middle.y(), middle.z()));
            }
        }
    }

    private static Particle kind(ShotStage.Puff puff) {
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
            case PETAL -> Particle.CHERRY_LEAVES;
            case LEAF -> Particle.TINTED_LEAVES;
            case STAR -> Particle.END_ROD;
        };
    }

    /** What a particle takes with it: the breath of a dragon how strong it is, a leaf its colour. */
    private static Object data(ShotStage.Puff puff) {
        return switch (puff) {
            case DRAGON_BREATH -> 1f;
            case LEAF -> LEAVES;
            default -> null;
        };
    }

    private static Material material(ShotStage.Crumb crumb) {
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

    /** The item that shows a model of the pack in a colour. */
    static ItemStack item(String model, int colour) {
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
