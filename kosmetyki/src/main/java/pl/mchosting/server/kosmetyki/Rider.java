package pl.mchosting.server.kosmetyki;

import java.util.Objects;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;

/**
 * An item display that rides a player in the players' games ({@link Riders}) and is drawn somewhere on their body. The
 * player's own game moves it with them: the server only has to keep it near and turned like the body ({@link #follow}).
 */
final class Rider {

    /** Who sees a rider. */
    enum Eyes {
        ALL,
        /** Everybody but the wearer, who has a rider of their own. */
        OTHERS,
        WEARER
    }

    /**
     * Further than this from its player, or this long after the last time, a rider's own place is brought up to date. One
     * that shows nothing now only must not be left behind.
     */
    private static final double STRAY = 2;

    private static final double STRAY_EMPTY = 8;
    private static final int REFRESH = 20;

    /** Degrees the body has to turn before a rider is turned after it. */
    private static final float TURN = 0.4f;

    private final Eyes eyes;
    private ItemDisplay display;
    /** What it shows, null for nothing. */
    private String shown;

    Rider(Eyes eyes) {
        this.eyes = eyes;
    }

    Eyes eyes() {
        return eyes;
    }

    boolean there() {
        return display != null;
    }

    ItemDisplay display() {
        return display;
    }

    /** Whether it has to be put on the player again: it is not there, or it died or stayed in another world. */
    boolean lost(Location seat) {
        return display == null || !Wearers.fits(display, seat);
    }

    /** @param model of the resource pack, or null for a rider that shows nothing yet */
    void spawn(Location seat, String model) {
        remove();
        display = Wearers.display(seat, item(model), 1, eyes != Eyes.WEARER);
        display.setTeleportDuration(1);
        shown = model;
    }

    /** Always turned to whoever looks at it. */
    void faceEverybody() {
        display.setBillboard(Display.Billboard.VERTICAL);
    }

    /** How far it is drawn, as a part of how far the player's game draws displays. */
    void range(float range) {
        display.setViewRange(range);
    }

    /** Shows this model from now on, or nothing for null. */
    void show(String model) {
        if (!Objects.equals(model, shown)) {
            display.setItemStack(item(model));
            shown = model;
        }
    }

    private static ItemStack item(String model) {
        return model == null ? ItemStack.empty() : Pack.withModel(ItemStack.of(Material.PAPER), model);
    }

    /** Holds the model there, on its way for this many ticks. */
    void pose(Transformation pose, int ticks) {
        Glide.to(display, pose, ticks);
    }

    /**
     * Shows it to the wearer, or hides it. Asked on every tick, because the server forgets the answer once the chunk
     * around the player was away for a moment.
     *
     * @param aside whether the wearer must not see it now
     * @return true when the wearer sees something else than before
     */
    boolean seenByWearer(Plugin plugin, Player wearer, boolean aside) {
        boolean seen = eyes != Eyes.OTHERS && !aside;
        if (seen == wearer.canSee(display)) {
            return false;
        }
        if (seen) wearer.showEntity(plugin, display);
        else wearer.hideEntity(plugin, display);
        return true;
    }

    /** Keeps it near the player and turned like {@code seat}. */
    void follow(Location seat, long tick) {
        Location at = display.getLocation();
        double far = at.distanceSquared(seat);
        double stray = shown == null ? STRAY_EMPTY : STRAY;
        if (far > stray * stray || shown != null && tick % REFRESH == 0 && far > 0) {
            display.teleport(seat);
        } else if (shown != null && Math.abs(AuraPattern.turnBetween(at.getYaw(), seat.getYaw())) > TURN) {
            display.setRotation(seat.getYaw(), 0);
        }
    }

    /** True when it was there. */
    boolean remove() {
        if (display == null) {
            return false;
        }
        display.remove();
        display = null;
        return true;
    }
}
