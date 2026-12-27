package pl.mchosting.server.lowisko;

import java.util.List;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A fish in the water as everybody above it sees it: only its shadow. Our sea is so dark that nothing in it can be seen through its
 * top, not even a whale. So the shadow is the model of the fish pressed flat, it lies on the water, and the deeper the fish swims
 * the smaller and paler it is. Where it is night nobody would see a shadow; there the water glows around the fish, less in the deep.
 */
final class Shade {

    /** How high the water stands, and how far above it a shadow lies: any nearer, and the water would flicker through it. */
    static final double WATER = Harbour.SEA + 8 / 9.0;

    private static final double LIES = 0.02;

    /** The entity itself is in the air above: there it has the same light as the water, by day and by night. */
    private static final double HANGS = Harbour.SEA + 1.05;

    /** How thick a pressed model is, in its own height. */
    private static final float THIN = 0.004f;

    /** Blocks below the water from which on the shadow stays as it is. */
    private static final double DEEP = 3;

    /** How large and how bright it is right below the water, and how much of that is gone in the deep. */
    private static final double LARGE = 1.12;

    private static final double SMALLER = 0.4;
    private static final double DARK = 0.42;
    private static final double PALER = 0.4;

    /** The same for the glow at night. */
    private static final double GLOW = 0.9;

    private static final double DIMMER = 0.45;

    /** The water above it is never still: a part of its size by which it is wider and then longer, and how fast that changes. */
    private static final double RIPPLE = 0.045;

    private static final double RIPPLES = 0.5;

    /** Tones between the darkest and the palest: every change is sent to the players. */
    private static final int TONES = 8;

    /** A fish is seen from its side and not only its narrow back: so far it is turned over, in radians. */
    private static final double LEAN = 1.05;

    /** Seen from a pier a fish as large as in the hand would hardly be a shadow; a monster is large enough. */
    private static final double BIGGER = 1.6;

    private final Species species;
    private final ItemDisplay body;
    private final ItemDisplay tail;
    private final double size;
    private final Vector ahead;
    private final boolean pictures;
    private final boolean glows;
    private int tone;
    private int poses;

    /**
     * @param ahead the way from the angler to the fish, one block long and flat: from there it is seen best
     * @param smooth ticks from one {@link #pose} to where it is seen
     */
    Shade(LowiskoPlugin game, World world, Fish fish, double x, double z, Vector ahead, int smooth) {
        this.species = fish.species();
        this.size = size(fish);
        this.ahead = ahead;
        this.pictures = game.getServer().isResourcePackRequired();
        this.glows = game.night(x, z);
        this.tone = TONES;
        Location at = new Location(world, x, HANGS, z);
        this.body = part(at, "cialo", smooth);
        this.tail = part(at, "ogon", smooth);
    }

    /** How many times larger than its model the shadow of a fish is. */
    static double size(Fish fish) {
        return fish.size() * BIGGER / Math.sqrt(Math.max(1, fish.size()));
    }

    /** Blocks from the middle of its shadow to its mouth. */
    static double reach(Fish fish) {
        return FishSize.of(fish.species().id()).ahead() * size(fish) * 0.8;
    }

    /**
     * How a part of a model lies when it is pressed flat onto the water, for an entity at {@link #above}.
     *
     * @param at where its middle is, counted from the entity
     * @param turn how it is turned in the water
     * @param size how many times larger it is than the model, and how thick
     */
    static Transformation flat(Vector3f at, Quaternionf turn, Vector3f size) {
        // As turns and not as a matrix: the game would have to guess them, and turns the wrong way in between.
        return new Transformation(
                new Vector3f(at.x, (float) (WATER + LIES - HANGS), at.z), new Quaternionf(), size, turn);
    }

    /** Where the entity of a shadow has to be. */
    static Location above(World world, double x, double z) {
        return new Location(world, x, HANGS, z);
    }

    /** From 1 right below the water to 0 in the deep. */
    private static double near(double deep) {
        return 1 - Math.clamp(deep / DEEP, 0, 1);
    }

    private ItemDisplay part(Location at, String name, int smooth) {
        return at.getWorld().spawn(at, ItemDisplay.class, display -> {
            display.setPersistent(false);
            display.setItemStack(look(name));
            if (glows) {
                display.setBrightness(new Display.Brightness(15, 15));
            }
            display.setTeleportDuration(smooth);
            display.setInterpolationDuration(smooth);
            // Nothing is seen before the first pose.
            display.setTransformation(flat(new Vector3f(), new Quaternionf(), new Vector3f(0.01f, THIN, 0.01f)));
        });
    }

    private ItemStack look(String part) {
        ItemStack item = new ItemStack(Material.COD);
        if (pictures) {
            double deep = (double) tone / TONES;
            int light = (int) Math.round(255 * (glows ? GLOW - DIMMER * deep : DARK + PALER * deep));
            item.editMeta(meta -> {
                meta.setItemModel(new NamespacedKey("mchosting", "lowisko/cien_" + species.id() + "_" + part));
                var colours = meta.getCustomModelDataComponent();
                colours.setColors(List.of(Color.fromRGB(light, light, light)));
                meta.setCustomModelDataComponent(colours);
            });
        }
        return item;
    }

    /** From now on only this player sees it. */
    void onlyFor(Plugin plugin, Player player) {
        for (ItemDisplay part : List.of(body, tail)) {
            part.setVisibleByDefault(false);
            player.showEntity(plugin, part);
        }
    }

    /**
     * @param deep how many blocks it is below the top of the water
     * @param heading where it swims in radians, counted like the yaw of a player
     * @param nose radians that it looks up
     * @param roll radians that it is turned over, beside what shows its side
     * @param wag radians that its tail is bent
     */
    void pose(double x, double z, double deep, double heading, double nose, double roll, double wag) {
        double near = near(deep);
        int now = (int) Math.round(TONES * (1 - near));
        if (now != tone) {
            tone = now;
            body.setItemStack(look("cialo"));
            tail.setItemStack(look("ogon"));
        }
        Location at = above(body.getWorld(), x, z);
        body.teleport(at);
        tail.teleport(at);
        // Its back points away from the angler, so that they see it upright; when it turns around, it is narrow for a
        // moment.
        double side = ahead.getX() * Math.cos(heading) + ahead.getZ() * Math.sin(heading);
        Quaternionf turn = new Quaternionf()
                .rotateY((float) -heading)
                .rotateX((float) -nose)
                .rotateZ((float) (species.flat ? roll * 0.5 : roll - LEAN * side));
        float grown = (float) (size * (LARGE - SMALLER * (1 - near)));
        float wide = (float) (RIPPLE * Math.sin(poses++ * RIPPLES));
        Vector3f sizes = new Vector3f(grown * (1 + wide), THIN, grown * (1 - wide));
        body.setInterpolationDelay(0);
        body.setTransformation(flat(new Vector3f(), turn, sizes));
        // The game turns item models around, so what is behind the middle in the file is in front of it here.
        Vector3f joint = new Vector3f(0, 0, -species.tail / 16f);
        Quaternionf bent = new Quaternionf(turn).rotateY((float) wag);
        Vector3f moved = turn.transform(new Vector3f(joint)).sub(bent.transform(new Vector3f(joint)));
        tail.setInterpolationDelay(0);
        tail.setTransformation(flat(moved.mul(sizes), bent, sizes));
    }

    void remove() {
        body.remove();
        tail.remove();
    }
}
