package pl.mchosting.server.lowisko;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.function.Supplier;
import java.util.logging.Level;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

/**
 * Takes the eyes of one player out of their head, for a look from behind, and brings them back.
 *
 * <p>The game of a player can look through another being without changing anything else: the buttons, the mouse and the messages on
 * the screen go on as before. The being is an unseen armour stand as big as the player, so that nothing jumps when it takes over.
 * It rides on a display, because only displays glide smoothly over many ticks.
 *
 * <p>Paper has no call for this outside of the spectator mode, which would take the rod away; so the packet is made with
 * reflection. If that ever fails, {@link #open} gives nothing and the fight is seen as always.
 */
final class Lens {

    /** The game of the player has to know the armour stand before it can look through it. */
    private static final int LOADS = 4;

    /** The way is given in pieces this long, each a little longer than the time to the next one: so nothing ever stops. */
    private static final int PIECE = 2;

    private static final int SMOOTH = 4;

    /** The eyes of a player and those of an armour stand above their feet. */
    private static final double EYES = 1.62;

    private static final double STAND = 1.7775;

    private static Constructor<?> packet;
    private static boolean broken;

    private enum Step {
        LOADS,
        LOOKS,
        BACK,
        GONE
    }

    private final Plugin plugin;
    private final Player player;
    private final ItemDisplay rail;
    private final ArmorStand eye;

    private Step step = Step.LOADS;
    private int ticks;

    /** Where the eyes are now, where they set out from and where they go; the place is that of the feet below them. */
    private Location now;

    private Location from;
    private Location to;
    private Supplier<Location> head;
    private int begun;
    private int cuts = -PIECE;
    private int lasts = 1;

    private Lens(Plugin plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
        this.now = player.getLocation();
        this.from = now;
        this.to = now;
        this.rail = now.getWorld().spawn(now, ItemDisplay.class, display -> {
            unseen(display);
            display.setTeleportDuration(SMOOTH);
        });
        this.eye = now.getWorld().spawn(now, ArmorStand.class, stand -> {
            unseen(stand);
            stand.setInvisible(true);
            stand.setInvulnerable(true);
            stand.setGravity(false);
            stand.setSilent(true);
            stand.setCollidable(false);
            var scale = stand.getAttribute(Attribute.SCALE);
            if (scale != null) {
                scale.setBaseValue(EYES / STAND);
            }
        });
        rail.addPassenger(eye);
        player.showEntity(plugin, rail);
        player.showEntity(plugin, eye);
    }

    private static void unseen(Entity entity) {
        entity.setPersistent(false);
        entity.setVisibleByDefault(false);
    }

    /** Null if the server does not let us. */
    static Lens open(Plugin plugin, Player player) {
        if (broken) {
            return null;
        }
        try {
            if (packet == null) {
                ClassLoader loader = plugin.getServer().getClass().getClassLoader();
                Class<?> being = Class.forName("net.minecraft.world.entity.Entity", true, loader);
                packet = Class.forName("net.minecraft.network.protocol.game.ClientboundSetCameraPacket", true, loader)
                        .getConstructor(being);
            }
            return new Lens(plugin, player);
        } catch (ReflectiveOperationException | LinkageError e) {
            broken = true;
            plugin.getLogger().log(Level.WARNING, "Kamera zza pleców nie działa, hol widać z oczu gracza", e);
            return null;
        }
    }

    /** Whether the player looks through it by now. */
    boolean looks() {
        return step == Step.LOOKS || step == Step.BACK;
    }

    boolean gone() {
        return step == Step.GONE;
    }

    /** How far the eyes are from the head, in blocks. */
    double out() {
        return looks() ? now.distance(player.getLocation()) : 0;
    }

    /**
     * Glides to a place and looks where that place looks.
     *
     * @param eyes the place of the eyes themselves
     */
    void look(Location eyes, int length) {
        if (step != Step.BACK && step != Step.GONE) {
            glide(eyes.clone().subtract(0, EYES, 0), length);
        }
    }

    /** A cut: the eyes are at another place at once and do not fly there. */
    void cut(Location eyes) {
        if (step == Step.BACK || step == Step.GONE) {
            return;
        }
        rail.setTeleportDuration(0);
        glide(eyes.clone().subtract(0, EYES, 0), 1);
        if (step == Step.LOOKS) {
            move(1);
        }
        cuts = ticks;
    }

    /**
     * Back into the head of the player.
     *
     * @param head where they will stand or sit and look then; it may move
     */
    void back(int length, Supplier<Location> head) {
        if (step == Step.LOADS) {
            remove();
        } else if (step == Step.LOOKS) {
            step = Step.BACK;
            this.head = head;
            glide(head.get(), length);
        }
    }

    private void glide(Location goal, int length) {
        from = now.clone();
        to = goal.clone();
        begun = ticks;
        lasts = Math.max(1, length);
    }

    void tick() {
        ticks++;
        if (ticks - cuts == PIECE) {
            rail.setTeleportDuration(SMOOTH);
        }
        if (step == Step.GONE) {
            return;
        }
        if (step == Step.LOADS) {
            if (ticks < LOADS) {
                return;
            }
            step = Step.LOOKS;
            begun = ticks;
            through(eye);
        }
        if (step == Step.BACK) {
            // The player may stand on something that moves.
            to = head.get();
        }
        double way = Math.min(1, (ticks - begun + PIECE) / (double) lasts);
        if (ticks % PIECE == 0 && (way < 1 || !arrived())) {
            double eased = way * way * (3 - 2 * way);
            move(eased);
        }
        // A little later, because the display is still on its way there.
        if (step == Step.BACK && ticks - begun >= lasts + SMOOTH) {
            remove();
        }
    }

    private boolean arrived() {
        return now.distanceSquared(to) < 1e-6
                && Math.abs(now.getYaw() - to.getYaw()) < 0.01
                && Math.abs(now.getPitch() - to.getPitch()) < 0.01;
    }

    private void move(double way) {
        Vector step = to.toVector().subtract(from.toVector()).multiply(way);
        Location next = from.clone().add(step);
        next.setYaw(from.getYaw() + turn(from.getYaw(), to.getYaw()) * (float) way);
        next.setPitch(from.getPitch() + (to.getPitch() - from.getPitch()) * (float) way);
        now = next;
        rail.teleport(next);
        eye.setRotation(next.getYaw(), next.getPitch());
    }

    /** The shorter way around from one direction to another, in degrees. */
    static float turn(float from, float to) {
        float way = (to - from) % 360;
        return way > 180 ? way - 360 : way < -180 ? way + 360 : way;
    }

    private void through(Entity being) {
        try {
            Method handle = being.getClass().getMethod("getHandle");
            Object sent = packet.newInstance(handle.invoke(being));
            Object own = player.getClass().getMethod("getHandle").invoke(player);
            Object connection = own.getClass().getField("connection").get(own);
            Class<?> any = Class.forName(
                    "net.minecraft.network.protocol.Packet",
                    true,
                    plugin.getServer().getClass().getClassLoader());
            connection.getClass().getMethod("send", any).invoke(connection, sent);
        } catch (ReflectiveOperationException | LinkageError e) {
            broken = true;
            plugin.getLogger().log(Level.WARNING, "Kamera zza pleców nie działa, hol widać z oczu gracza", e);
        }
    }

    /** At once back in the head, wherever the eyes were. */
    void remove() {
        if (step == Step.GONE) {
            return;
        }
        boolean out = looks();
        step = Step.GONE;
        if (out && player.isOnline()) {
            through(player);
        }
        if (plugin.isEnabled()) {
            // Only when the game of the player looks through their own eyes again: it does not come back by itself.
            plugin.getServer().getScheduler().runTaskLater(plugin, this::clear, 5);
        } else {
            clear();
        }
    }

    private void clear() {
        eye.remove();
        rail.remove();
    }
}
