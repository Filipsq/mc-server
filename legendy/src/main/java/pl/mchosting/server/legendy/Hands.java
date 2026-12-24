package pl.mchosting.server.legendy;

import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.combat.Move;
import pl.mchosting.server.legendy.combat.Perk;
import pl.mchosting.server.legendy.combat.WeaponSpec;
import pl.mchosting.server.legendy.vfx.Beats;
import pl.mchosting.server.legendy.vfx.Grip;
import pl.mchosting.server.legendy.vfx.Handling;
import pl.mchosting.server.legendy.vfx.Swing;

/**
 * Makes the weapon in the player's hands the one that strikes. For the time of an attack the item in the hand is not
 * drawn, and a model of the same weapon grows out of the hand, strikes and goes back into it. Weapons that come in
 * pairs have a model for each hand, and an attack may use either or both.
 *
 * <p>There are two models for a hand. The player's own turns with their view like everything held in the hand (a
 * billboard that rides on the player: the client moves it itself, so it never lags behind). The others see one that
 * stands on the player's place and turns with their body. When the models go where is decided by {@link Handling}.
 *
 * <p>A client needs a tick to draw a new model before it can move it, too long for a dagger that strikes two ticks
 * after the click. So the models of a player in a fight are always there, only empty between the attacks.
 */
final class Hands {
    /** A model that rides on a player sits on top of their head, this far above the eyes. */
    private static final float SEAT = .18f;
    /**
     * Ticks the models stay, empty, once their player is out of the fight. Not long, because the server refuses to
     * take a player whom something rides to another world.
     */
    private static final int LINGER = 20;
    /** Ticks after which a weapon that was thrown is back in the hand whatever happened to it on the way. */
    private static final int LOST = 40;
    /** Degrees a player may look up or down before an empty model is put back to where the next attack begins. */
    private static final double STRAY = 6;

    /** One hand of one player. */
    private record Fist(Member m, EquipmentSlot hand) {}

    private static final class Arm {
        final Handling handling;
        final Swing.Carry carry;
        final ItemDisplay own, side;
        /** The model each display shows, or null while it is empty. */
        String ownLook, sideLook;
        /** The model of the weapon at this point of the attack. */
        String look;
        /** Ticks the weapon has been out of the hand because it was thrown, or 0 while it is held. */
        int away;
        /** How the hand catches the weapon this attack throws, or null when it throws none. */
        Swing.Track back;
        /** False on the tick the displays appear. */
        boolean drawn;

        float pitch;
        int idle;

        Arm(Handling handling, Swing.Carry carry, ItemDisplay own, ItemDisplay side, float pitch) {
            this.handling = handling;
            this.carry = carry;
            this.own = own;
            this.side = side;
            this.pitch = pitch;
            look = carry.model();
        }
    }

    /** @param back how the weapon this attack throws is caught, or null when it stays in the hand */
    private record Begun(Swing swing, int clock, Swing.Track back) {}

    private final Expedition room;
    private final Map<Fist, Arm> arms = new LinkedHashMap<>();
    private final Map<Member, Begun> begun = new HashMap<>();
    private final Map<String, ItemStack> items = new HashMap<>();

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
        Map<String, Swing> swings = CombatData.swings().swings();
        Swing swing = swings.get(move.vfx()), back = swings.get(move.vfx() + Swing.CATCH);
        if (swings(weapon) && swing != null)
            begun.put(m, new Begun(swing, elapsed - Beats.of(move).contact(), back == null ? null : back.right()));
    }

    /** The weapon a player threw is back: the hand catches it. */
    void caught(Member m) {
        Fist fist = new Fist(m, EquipmentSlot.HAND);
        Arm arm = arms.get(fist);
        if (arm == null || arm.away == 0) return;
        arm.away = 0;
        arm.handling.begin(arm.back, -1, false);
        draw(fist, arm);
    }

    /**
     * Where a projectile of an attack leaves the weapon, counted from the eyes of the player, or null when it comes
     * out of the middle of their view.
     *
     * @param lane which of the projectiles that fly at once
     */
    static Vector muzzle(Member m, Move move, int lane) {
        Swing swing = CombatData.swings().swings().get(move.vfx());
        Swing.Carry carry = carry(m);
        if (swing == null || carry == null) return null;
        Vector3fc place = swing.muzzle(carry, !m.weapon().kind().melee, lane);
        if (place == null) return null;
        Location eye = m.player.getEyeLocation();
        double yaw = Math.toRadians(eye.getYaw());
        Vector ahead = eye.getDirection(), right = new Vector(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vector up = right.clone().crossProduct(ahead);
        return right.multiply(place.x()).add(up.multiply(place.y())).add(ahead.multiply(-place.z()));
    }

    /** Holds the weapon of a player still, in step with the hit-stop of the attack. */
    void hold(Member m, int ticks) {
        for (Arm arm : both(m)) arm.handling.hold(ticks);
    }

    /** The attack a player began was called off: the weapon is back in the hand at once. */
    void recall(Member m) {
        begun.remove(m);
        arms.forEach((fist, arm) -> {
            if (fist.m != m) return;
            arm.handling.stop();
            arm.away = 0;
            draw(fist, arm);
        });
    }

    private List<Arm> both(Member m) {
        return arms.entrySet().stream()
                .filter(e -> e.getKey().m == m)
                .map(Map.Entry::getValue)
                .toList();
    }

    void tick() {
        for (Member m : room.party) if (fights(m)) raise(m);
        for (var entry : begun.entrySet()) {
            Member m = entry.getKey();
            if (leaving(m)) continue;
            raise(m);
            Begun attack = entry.getValue();
            start(new Fist(m, EquipmentSlot.HAND), attack.swing.right(), attack);
            start(new Fist(m, EquipmentSlot.OFF_HAND), attack.swing.left(), attack);
        }
        begun.clear();
        for (Iterator<Map.Entry<Fist, Arm>> it = arms.entrySet().iterator(); it.hasNext(); ) {
            var entry = it.next();
            Fist fist = entry.getKey();
            Member m = fist.m;
            Arm arm = entry.getValue();
            boolean busy = arm.handling.busy();
            arm.idle = busy || fights(m) ? 0 : arm.idle + 1;
            if (!room.party.contains(m) || arm.idle > LINGER || leaving(m) || carry(m) != arm.carry) {
                remove(fist, arm);
                it.remove();
                continue;
            }
            reveal(m.player, arm);
            if (arm.side != null) Sight.follow(room, m, arm.side);
            Location at = m.player.getLocation();
            Handling.Orders orders = arm.handling.tick(m.fighter.waiting(), at.getPitch(), spot(m, at));
            if (orders.own() != null) {
                String look = orders.own().look();
                if (Swing.THROWN.equals(look)) arm.away = Math.max(1, arm.away);
                else {
                    arm.look = look == null ? arm.carry.model() : look;
                    // Nobody catches this one: the next pose has a new weapon in it already.
                    if (arm.back == null) arm.away = 0;
                }
                pose(
                        arm.own,
                        own(orders.own().grip(), at.getPitch()),
                        orders.own().ticks());
            }
            if (arm.side != null) {
                if (busy) arm.side.setRotation(at.getYaw(), 0);
                if (orders.side() != null)
                    pose(arm.side, side(orders.side().grip()), orders.side().ticks());
            }
            // A swing that brings the next weapon itself knows how long the hand stays empty.
            boolean ownPlan = arm.back == null && arm.handling.busy();
            if (arm.away > 0 && !ownPlan && ++arm.away > LOST) arm.away = 0;
            if (orders.strikes() && m.weapon().kind().melee) m.player.swingHand(fist.hand, WeaponItems.STRIKE);
            draw(fist, arm);
            arm.drawn = true;
            // Empty again: it waits where the next attack begins, or where a weapon that was thrown will be caught.
            if (!arm.handling.busy() && (busy || Math.abs(at.getPitch() - arm.pitch) > STRAY)) {
                arm.pitch = at.getPitch();
                arm.look = arm.carry.model();
                Grip next = arm.away > 0 && arm.back != null
                        ? arm.back.keys().getFirst().grip()
                        : arm.handling.ready();
                pose(arm.own, own(next, arm.pitch), 0);
            }
        }
    }

    /** True while the next click of a player is likely to be a blow. */
    private boolean fights(Member m) {
        return room.battle != null && m.fallen == null && !leaving(m);
    }

    /** True while a window is open: menus send players to other worlds, and nothing may ride on them by then. */
    private static boolean leaving(Member m) {
        return switch (m.player.getOpenInventory().getType()) {
            case CRAFTING, CREATIVE -> false;
            default -> true;
        };
    }

    /** Name of the model a member's weapon strikes with, or null when their hand does not swing one. */
    static String model(Member m) {
        Swing.Carry carry = carry(m);
        return carry == null ? null : carry.model();
    }

    private static Swing.Carry carry(Member m) {
        return CombatData.swings().weapons().get(m.weapon().id());
    }

    /** Takes the models of a player away, for example before they leave for another world. */
    void drop(Member m) {
        begun.remove(m);
        arms.entrySet().removeIf(e -> {
            if (e.getKey().m != m) return false;
            remove(e.getKey(), e.getValue());
            return true;
        });
    }

    void clear() {
        begun.clear();
        arms.forEach(this::remove);
        arms.clear();
    }

    /** Has the models of the player's weapon at hand. */
    private void raise(Member m) {
        Swing.Carry carry = carry(m);
        if (carry == null) return;
        raise(new Fist(m, EquipmentSlot.HAND), carry);
        if (m.weapon().kind().dual) raise(new Fist(m, EquipmentSlot.OFF_HAND), carry);
    }

    private void raise(Fist fist, Swing.Carry carry) {
        Arm old = arms.get(fist);
        if (old != null && old.carry == carry) return;
        if (old != null) remove(fist, old);
        arms.put(fist, spawn(fist, carry));
    }

    private void start(Fist fist, Swing.Track way, Begun attack) {
        Arm arm = arms.get(fist);
        if (arm == null || way == null) return;
        arm.away = 0;
        arm.back = attack.back;
        arm.handling.begin(way, attack.clock, !arm.drawn);
        draw(fist, arm);
    }

    /** Shows each viewer one weapon: the item in the hand or the model. */
    private void draw(Fist fist, Arm arm) {
        boolean thrown = arm.away > 0;
        fist.m.weaponAway(fist.hand, thrown || !arm.handling.inHand());
        boolean shines = Perk.GLOW.open(fist.m.weaponLevel());
        String own = arm.handling.busy() && !thrown ? arm.look : null,
                side = arm.handling.sideGone() || thrown ? null : arm.look;
        if (!java.util.Objects.equals(own, arm.ownLook)) arm.own.setItemStack(item(own, shines));
        arm.ownLook = own;
        if (arm.side != null && !java.util.Objects.equals(side, arm.sideLook))
            arm.side.setItemStack(item(side, shines));
        arm.sideLook = side;
    }

    /** @param shines whether the player has mastered the weapon ({@link Perk#GLOW}) */
    private ItemStack item(String look, boolean shines) {
        if (look == null) return null;
        return items.computeIfAbsent(shines ? look + " lśni" : look, name -> {
            ItemStack item = new ItemStack(Material.IRON_SWORD);
            item.editMeta(meta -> {
                meta.setItemModel(new NamespacedKey("mchosting", "legendy/fx/" + look));
                if (shines) meta.setEnchantmentGlintOverride(true);
            });
            return item;
        });
    }

    private void remove(Fist fist, Arm arm) {
        arm.own.remove();
        if (arm.side != null) arm.side.remove();
        // A player who is already elsewhere has other things in their hands.
        if (fist.m.player.getWorld() == room.world) fist.m.weaponAway(fist.hand, false);
    }

    private Arm spawn(Fist fist, Swing.Carry carry) {
        Player player = fist.m.player;
        Handling handling = new Handling(carry, fist.hand == EquipmentSlot.OFF_HAND);
        Location at = player.getLocation();
        float pitch = at.getPitch();
        at.setPitch(0);
        ItemDisplay own = room.world.spawn(at, ItemDisplay.class, e -> {
            plain(e);
            e.setBillboard(Display.Billboard.CENTER);
            e.setVisibleByDefault(false);
            e.setTransformation(own(handling.ready(), pitch));
        });
        player.addPassenger(own);
        ItemDisplay side = null;
        if (room.party.size() > 1 || room.battle == null) {
            side = room.world.spawn(at, ItemDisplay.class, e -> {
                plain(e);
                e.setTransformation(side(handling.atRest()));
            });
            player.addPassenger(side);
        }
        Arm arm = new Arm(handling, carry, own, side, pitch);
        reveal(player, arm);
        return arm;
    }

    /**
     * The player sees one of the two models, everybody else the other one. The server forgets that as soon as the
     * chunk around the player is away for a moment, which happens right after every teleport into a dungeon.
     */
    private static void reveal(Player player, Arm arm) {
        LegendyPlugin plugin = JavaPlugin.getPlugin(LegendyPlugin.class);
        if (!player.canSee(arm.own)) player.showEntity(plugin, arm.own);
        if (arm.side != null && player.canSee(arm.side)) player.hideEntity(plugin, arm.side);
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
