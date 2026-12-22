package pl.mchosting.server.legendy;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.combat.Move;
import pl.mchosting.server.legendy.combat.WeaponSpec;
import pl.mchosting.server.legendy.vfx.Beats;
import pl.mchosting.server.legendy.vfx.Grip;
import pl.mchosting.server.legendy.vfx.Handling;
import pl.mchosting.server.legendy.vfx.Swing;

/**
 * Makes the weapon in the player's hands the one that strikes. For the time of an attack the item in the hand is not
 * drawn, and a model of the same weapon grows out of the hand, strikes and goes back into it.
 *
 * <p>There are two models. The player's own turns with their view like everything held in the hand (a billboard that
 * rides on the player: the client moves it itself, so it never lags behind). The others see one that stands on the
 * player's place and turns with their body. When the models go where is decided by {@link Handling}.
 */
final class Hands {
    /** A model that rides on a player sits on top of their head, this far above the eyes. */
    private static final float SEAT = .18f;
    /**
     * Ticks the models wait, empty, for the next attack: a model that is already there answers a click sooner. Not
     * long, because the server refuses to take a player whom something rides to another world.
     */
    private static final int LINGER = 20;

    private static final class Arm {
        final Handling handling;
        final Swing.Carry carry;
        final ItemStack item;
        final ItemDisplay own, side;
        boolean ownDrawn, sideDrawn;
        int idle;

        Arm(Swing.Carry carry, ItemStack item, ItemDisplay own, ItemDisplay side) {
            this.carry = carry;
            this.item = item;
            this.own = own;
            this.side = side;
            handling = new Handling(carry);
        }
    }

    private record Begun(Swing.Carry carry, Swing swing, int clock) {}

    private final Expedition room;
    private final Map<Member, Arm> arms = new HashMap<>();
    private final Map<Member, Begun> begun = new HashMap<>();

    Hands(Expedition room) {
        this.room = room;
    }

    /** True for a weapon whose attacks are struck by the weapon in the hand. */
    static boolean swings(WeaponSpec weapon) {
        return CombatData.swings().weapons().containsKey(weapon.id());
    }

    /**
     * An attack begins.
     *
     * @param elapsed ticks of it that will have passed at the next {@link #tick}
     */
    void begin(Member m, WeaponSpec weapon, Move move, int elapsed) {
        Swing.Book book = CombatData.swings();
        Swing.Carry carry = book.weapons().get(weapon.id());
        Swing swing = book.swings().get(move.vfx());
        if (carry != null && swing != null)
            begun.put(m, new Begun(carry, swing, elapsed - Beats.of(move).contact()));
    }

    /** Holds the weapon of a player still, in step with the hit-stop of the attack. */
    void hold(Member m, int ticks) {
        Arm arm = arms.get(m);
        if (arm != null) arm.handling.hold(ticks);
    }

    /** The attack a player began was called off: the weapon is back in the hand at once. */
    void recall(Member m) {
        begun.remove(m);
        Arm arm = arms.get(m);
        if (arm == null) return;
        arm.handling.stop();
        draw(m, arm);
    }

    void tick() {
        for (var entry : begun.entrySet()) if (!leaving(entry.getKey())) start(entry.getKey(), entry.getValue());
        begun.clear();
        for (Iterator<Map.Entry<Member, Arm>> it = arms.entrySet().iterator(); it.hasNext(); ) {
            var entry = it.next();
            Member m = entry.getKey();
            Arm arm = entry.getValue();
            boolean busy = arm.handling.busy();
            arm.idle = busy ? 0 : arm.idle + 1;
            if (!room.party.contains(m) || arm.idle > LINGER || leaving(m)) {
                remove(m, arm);
                it.remove();
                continue;
            }
            Location at = m.player.getLocation();
            Handling.Orders orders = arm.handling.tick(m.fighter.waiting(), at.getPitch(), spot(m, at));
            if (orders.own() != null)
                pose(
                        arm.own,
                        own(orders.own().grip(), at.getPitch()),
                        orders.own().ticks());
            if (arm.side != null) {
                arm.side.setRotation(at.getYaw(), 0);
                if (orders.side() != null)
                    pose(arm.side, side(orders.side().grip()), orders.side().ticks());
            }
            if (orders.strikes()) m.player.swingHand(EquipmentSlot.HAND, WeaponItems.STRIKE);
            draw(m, arm);
            // Empty again: it waits where the next attack begins.
            if (busy && !arm.handling.busy()) pose(arm.own, own(arm.carry.ready(), at.getPitch()), 0);
        }
    }

    /** True while a window is open: menus send players to other worlds, and nothing may ride on them by then. */
    private static boolean leaving(Member m) {
        return switch (m.player.getOpenInventory().getType()) {
            case CRAFTING, CREATIVE -> false;
            default -> true;
        };
    }

    /** Takes the models of a player away, for example before they leave for another world. */
    void drop(Member m) {
        begun.remove(m);
        Arm arm = arms.remove(m);
        if (arm != null) remove(m, arm);
    }

    void clear() {
        begun.clear();
        arms.forEach(this::remove);
        arms.clear();
    }

    private void start(Member m, Begun attack) {
        Arm arm = arms.get(m);
        boolean fresh = arm == null || arm.carry != attack.carry;
        if (fresh) {
            if (arm != null) remove(m, arm);
            arm = spawn(m, attack.carry);
            arms.put(m, arm);
        }
        arm.handling.begin(attack.swing, attack.clock, fresh);
        draw(m, arm);
    }

    /** Shows each viewer one weapon: the item in the hand or the model. */
    private static void draw(Member m, Arm arm) {
        boolean own = arm.handling.busy(), side = !arm.handling.sideGone();
        m.weaponAway(!arm.handling.inHand());
        if (own != arm.ownDrawn) arm.own.setItemStack(own ? arm.item : null);
        arm.ownDrawn = own;
        if (arm.side != null && side != arm.sideDrawn) arm.side.setItemStack(side ? arm.item : null);
        arm.sideDrawn = side;
    }

    private void remove(Member m, Arm arm) {
        arm.own.remove();
        if (arm.side != null) arm.side.remove();
        // A player who is already elsewhere has other things in their hands.
        if (m.player.getWorld() == room.world) m.weaponAway(false);
    }

    private Arm spawn(Member m, Swing.Carry carry) {
        LegendyPlugin plugin = JavaPlugin.getPlugin(LegendyPlugin.class);
        Player player = m.player;
        Location at = player.getLocation();
        ItemStack item = new ItemStack(org.bukkit.Material.IRON_SWORD);
        item.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "legendy/fx/" + carry.model())));
        at.setPitch(0);
        ItemDisplay own = room.world.spawn(at, ItemDisplay.class, e -> {
            plain(e);
            e.setBillboard(Display.Billboard.CENTER);
            e.setVisibleByDefault(false);
            e.setTransformation(own(carry.ready(), player.getLocation().getPitch()));
        });
        player.showEntity(plugin, own);
        player.addPassenger(own);
        ItemDisplay side = null;
        if (room.party.size() > 1 || room.battle == null) {
            side = room.world.spawn(at, ItemDisplay.class, e -> {
                plain(e);
                e.setTransformation(side(carry.side()));
            });
            player.hideEntity(plugin, side);
            player.addPassenger(side);
        }
        return new Arm(carry, item, own, side);
    }

    private static void plain(ItemDisplay e) {
        e.setPersistent(false);
        e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
        e.setTeleportDuration(1);
        e.setShadowRadius(0);
    }

    /** Where the running attack is aimed, seen from the eyes and level with the ground. */
    private static Vector3f spot(Member m, Location at) {
        if (m.spot == null || m.spot.getWorld() != at.getWorld()) return null;
        double yaw = Math.toRadians(at.getYaw()), sin = Math.sin(yaw), cos = Math.cos(yaw);
        double x = m.spot.getX() - at.getX(), z = m.spot.getZ() - at.getZ();
        double up = m.spot.getY() - at.getY() - m.player.getEyeHeight();
        return new Vector3f((float) (-x * cos - z * sin), (float) up, (float) (x * sin - z * cos));
    }

    private static void pose(ItemDisplay model, Transformation to, int ticks) {
        model.setInterpolationDelay(0);
        model.setInterpolationDuration(ticks);
        model.setTransformation(to);
    }

    /** For a model that faces the camera: its frame is the view, tipped with it around the top of the head. */
    private static Transformation own(Grip grip, float pitch) {
        Vector3f seat = new Vector3f(0, SEAT, 0).rotateX((float) Math.toRadians(pitch));
        // The client turns item models half a circle before it draws them.
        Quaternionf turn = new Quaternionf(grip.turn()).rotateY((float) Math.PI);
        return transformation(new Vector3f(grip.place()).sub(seat), turn, grip.size());
    }

    /** For a model that turns with the player's body, whose frame looks the other way than the view's. */
    private static Transformation side(Grip grip) {
        Quaternionf half = new Quaternionf().rotationY((float) Math.PI);
        Vector3f place = half.transform(new Vector3f(grip.place())).sub(0, SEAT, 0);
        return transformation(place, new Quaternionf(half).mul(grip.turn()).rotateY((float) Math.PI), grip.size());
    }

    private static Transformation transformation(Vector3f place, Quaternionf turn, float size) {
        return new Transformation(place, turn, new Vector3f(size), new Quaternionf());
    }
}
