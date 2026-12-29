package pl.mchosting.server.lowisko;

import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The double of an angler, seen only by themselves while they look at the fight from behind ({@link Lens}): their game does not draw
 * them then. It wears their skin, holds their rod and has a line to the fish.
 */
final class Twin {

    /** The parts are moved this often, and the game of the player takes a little longer than that: so nothing ever stops. */
    static final int BEAT = 2;

    private static final int SMOOTH = 3;

    /** The same for legs that run, or half of their steps would be lost. */
    private static final int QUICK = 2;

    private final Plugin plugin;
    private final Player player;
    private final Location feet;
    private final Stance stance;
    private final Map<Skin.Limb, ItemDisplay> limbs = new EnumMap<>(Skin.Limb.class);
    private final ItemDisplay[] rod = new ItemDisplay[Stance.PIECES];
    private final ItemDisplay line;

    /** The last pose of every part: one that is sent a second time would begin its way anew and never arrive. */
    private final Map<ItemDisplay, Matrix4f> poses = new IdentityHashMap<>();

    private int smooth = SMOOTH;

    /**
     * @param gold whether the rod shines, see {@link Mastery}
     * @param feet between the feet of the double; it looks where this looks
     */
    Twin(Plugin plugin, Player player, Skin skin, Rod held, boolean gold, Location feet) {
        this.plugin = plugin;
        this.player = player;
        this.feet = feet.clone();
        this.feet.setPitch(0);
        this.stance = new Stance(skin.slim);
        for (Skin.Limb limb : Skin.Limb.values()) {
            ItemStack item = item(limb.model(skin.slim));
            item.editMeta(meta -> {
                var colours = meta.getCustomModelDataComponent();
                colours.setColors(
                        skin.colours(limb).stream().map(Color::fromRGB).toList());
                meta.setCustomModelDataComponent(colours);
            });
            limbs.put(limb, show(item));
        }
        for (int i = 0; i < rod.length; i++) {
            rod[i] = show(item("lowisko/" + (gold ? "zlota_" : "") + "wedka_" + held.id() + "_" + i));
        }
        line = show(item("lowisko/zylka"));
    }

    static ItemStack item(String model) {
        ItemStack item = new ItemStack(Material.COD);
        item.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", model)));
        return item;
    }

    private ItemDisplay show(ItemStack item) {
        ItemDisplay display = feet.getWorld().spawn(feet, ItemDisplay.class, one -> {
            one.setPersistent(false);
            one.setVisibleByDefault(false);
            one.setItemStack(item);
            // Nothing is seen before the first pose.
            one.setTransformationMatrix(new Matrix4f().scale(0.001f));
        });
        player.showEntity(plugin, display);
        return display;
    }

    Stance stance() {
        return stance;
    }

    /** From now on it has light of its own, whatever the hour is; from 0 to 15. */
    void shines(int light) {
        Display.Brightness bright = new Display.Brightness(light, 15);
        limbs.values().forEach(one -> one.setBrightness(bright));
        for (ItemDisplay one : rod) {
            one.setBrightness(bright);
        }
        line.setBrightness(bright);
    }

    /** The place between its feet, also while it is on its way. */
    Location feet() {
        Vector3f at = stance.at();
        double yaw = Math.toRadians(feet.getYaw());
        double cos = Math.cos(yaw);
        double sin = Math.sin(yaw);
        return feet.clone().add(at.x * cos - at.z * sin, at.y, at.z * cos + at.x * sin);
    }

    /** A place of the world as the stance counts it, see {@link Stance}. */
    Vector3f local(Location place) {
        Vector way = place.toVector().subtract(feet.toVector());
        double yaw = Math.toRadians(feet.getYaw());
        double cos = Math.cos(yaw);
        double sin = Math.sin(yaw);
        return new Vector3f((float) (way.getX() * cos + way.getZ() * sin), (float) way.getY(), (float)
                        (way.getZ() * cos - way.getX() * sin))
                .div(Stance.PIXEL);
    }

    /**
     * @param fish where the line ends
     * @param sway how far the ground under it has moved since the beginning: a boat rocks
     * @param quick whether it moves as fast as somebody who runs
     */
    void tick(int ticks, Location fish, Vector sway, boolean quick) {
        Vector3f moved = local(feet.clone().add(sway));
        Vector3f end = local(fish).sub(moved);
        stance.tick(end);
        if (!quick && ticks % BEAT != 0) {
            return;
        }
        smooth = quick ? QUICK : SMOOTH;
        moved.mul(Stance.PIXEL);
        limbs.forEach((limb, display) -> move(display, stance.limb(limb).translateLocal(moved)));
        for (int i = 0; i < rod.length; i++) {
            move(rod[i], stance.rod(i).translateLocal(moved));
        }
        Vector3f from = stance.tip().mul(Stance.PIXEL).add(moved);
        Vector3f to = end.mul(Stance.PIXEL).add(moved);
        Vector3f way = new Vector3f(to).sub(from);
        float length = Math.max(0.05f, way.length());
        move(
                line,
                new Matrix4f()
                        .translation(new Vector3f(from).add(to).mul(0.5f))
                        .rotateTowards(
                                way, Math.abs(way.y) > length * 0.99f ? new Vector3f(0, 0, 1) : new Vector3f(0, 1, 0))
                        .scale(1, 1, length));
    }

    private void move(ItemDisplay display, Matrix4f pose) {
        Matrix4f last = poses.put(display, pose);
        if (last != null && last.equals(pose, 1e-4f)) {
            return;
        }
        // It does not grow out of the ground: the first pose is simply there.
        display.setInterpolationDuration(last == null ? 0 : smooth);
        display.setInterpolationDelay(0);
        display.setTransformationMatrix(pose);
    }

    /** The line is torn. */
    void tears() {
        line.setItemStack(null);
    }

    void remove() {
        limbs.values().forEach(ItemDisplay::remove);
        List.of(rod).forEach(ItemDisplay::remove);
        line.remove();
    }
}
