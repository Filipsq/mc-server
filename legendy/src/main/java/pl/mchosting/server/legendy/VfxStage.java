package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;
import org.joml.Matrix4f;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.combat.StrikePath;
import pl.mchosting.server.legendy.combat.Vec;
import pl.mchosting.server.legendy.vfx.Beats;
import pl.mchosting.server.legendy.vfx.Budget;
import pl.mchosting.server.legendy.vfx.Layer;
import pl.mchosting.server.legendy.vfx.Ledger;
import pl.mchosting.server.legendy.vfx.Others;
import pl.mchosting.server.legendy.vfx.Pose;
import pl.mchosting.server.legendy.vfx.Quality;
import pl.mchosting.server.legendy.vfx.Timeline;

/**
 * Plays the effects of one room. Every effect model in the room is spawned, animated and removed here, once per
 * server tick, so nothing is left behind and one player cannot flood the room with models.
 *
 * <p>This class is only the glue to the game: when things happen is decided by {@link Beats} and
 * {@link Timeline#planned}, who sees what by {@link Others} and {@link Quality}, and how much may exist at once by
 * {@link Ledger} and {@link Budget}.
 */
final class VfxStage {
    /** The colours an effect is tinted with. */
    record Palette(int main, int second, int rarity, Particle particle) {
        private static final int GOLD = 0xFFD76A;

        int color(Layer.Tint tint) {
            return switch (tint) {
                case CORE -> blend(main, 0xFFFFFF, 0.78);
                case MAIN -> main;
                case SECOND -> second;
                case RARITY -> rarity;
                case GOLD -> GOLD;
                case NONE -> 0xFFFFFF;
            };
        }

        private static int blend(int a, int b, double t) {
            int out = 0;
            for (int shift = 16; shift >= 0; shift -= 8) {
                int x = a >> shift & 255, y = b >> shift & 255;
                out |= (int) Math.round(x + (y - x) * t) << shift;
            }
            return out;
        }
    }

    /** Something an effect can ride on: a projectile. */
    interface Rider {
        /** Current position; its yaw and pitch give the flight direction. */
        Location at();

        /** Where it left the weapon, as that is held now, looking the way its player looks: the end of its rope. */
        Location hand();

        boolean alive();

        /** True when it was the weapon itself, and its owner already has that back in the hand for another attack. */
        boolean recalled();
    }

    private static final double SKY = 10;
    /** Height of the hand anchor above the feet. */
    private static final double CHEST = 1.25;
    /** Height above the feet of a player where what they take from an enemy arrives: below their own view. */
    private static final double BELT = .85;
    /** No effect lives longer than this, whatever its projectile does. */
    private static final int LONGEST = 400;
    /** Ticks an attacker without a projectile leaves a trail for: the length of a dash. */
    private static final int TRAIL = 8;
    /** How far below a projectile the ground is looked for. */
    private static final int DEEP = 8;
    /** Effect models are not sent to players further away than this share of the normal entity distance. */
    private static final float VIEW_RANGE = 0.8f;

    private static final class Shown {
        final long id;
        final Running running;
        final Layer layer;
        final List<Display> copies = new ArrayList<>();
        /** Tick it appeared on. */
        final int born;
        /** The last pose of its motion the clients were sent, or -1 while it still stands as it appeared. */
        int sent = -1;

        int fade;

        Shown(long id, Running running, Layer layer, int born) {
            this.id = id;
            this.running = running;
            this.layer = layer;
            this.born = born;
        }
    }

    private final class Running {
        final Timeline timeline;
        Location base, target;
        double size;
        final Palette palette;
        final Member owner;
        final Rider rider;
        /** True when the projectile hangs on a rope. */
        final boolean roped;

        final List<Shown> shown = new ArrayList<>();
        /** Layers that had their chance to appear, shown or refused, so none appears twice. */
        final java.util.Set<Layer> begun = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        /** True for the picture of an attack itself, not of what it does to an enemy or leaves behind. */
        boolean attack;
        /** True while the effect is a wind-up that still moves with its owner. */
        boolean follows;
        /** Where the owner stood and looked at each later hit of the attack so far. */
        final Map<Integer, Location> struck = new HashMap<>();
        /** True for what lies along its way also when that leads up or down: a piece of a line, a spear in a wall. */
        boolean tilted;
        /** Where the last piece of each line of this effect ends. */
        final Map<Layer, Location> ends = new java.util.IdentityHashMap<>();
        /** The tick the projectile of this effect hit something or ran out, or -1 while it flies. */
        int landed = -1;

        int age, hold, particles;

        Running(
                Timeline timeline,
                Location base,
                Location target,
                double size,
                Palette palette,
                Member owner,
                Rider r) {
            this.timeline = timeline;
            this.base = base;
            this.target = target;
            this.size = size;
            this.palette = palette;
            this.owner = owner;
            this.rider = r;
            roped = timeline.layers().stream().anyMatch(l -> l.anchor() == Layer.Anchor.CORD);
        }
    }

    private final Expedition room;
    private final List<Running> running = new ArrayList<>();
    private final Map<String, ItemStack> items = new HashMap<>();
    private final Map<Member, Budget> budgets = new HashMap<>();
    private final Budget shared = new Budget(Budget.ROOM_PER_SECOND);
    private final Ledger ledger = new Ledger();
    private final Map<Long, Shown> byId = new HashMap<>();
    private final Map<Member, Running> casts = new HashMap<>();
    private final Map<List<Object>, Timeline> planned = new HashMap<>();
    private final Map<ItemDisplay, Integer> links = new HashMap<>();
    /** Pieces left behind this tick (see {@link Layer#isLeft}); they join the stage when the tick is over. */
    private final List<Running> dropped = new ArrayList<>();
    /** The effect of a single piece, for every layer that leaves pieces behind. */
    private final Map<Layer, Timeline> pieces = new java.util.IdentityHashMap<>();

    private long nextId;
    private int now;

    VfxStage(Expedition room) {
        this.room = room;
    }

    static Quality quality(Member member) {
        return Quality.stored(member.loadout.quality);
    }

    static Others others(Member member) {
        return Others.stored(member.loadout.others);
    }

    private Quality best() {
        Quality best = Quality.LOW;
        for (Member m : room.party) if (quality(m).ordinal() > best.ordinal()) best = quality(m);
        return best;
    }

    /**
     * Starts an effect.
     *
     * @param base the attacker's feet; its yaw and pitch are the view direction
     * @param target the aimed spot on the ground, or null to use {@code base}
     * @param size size of the attack in blocks; layers marked as sized scale with it
     * @param owner the player who caused it (their quality setting and budget apply), or null for room effects
     */
    void play(Timeline timeline, Location base, Location target, double size, Palette palette, Member owner) {
        if (timeline != null)
            running.add(new Running(
                    timeline, base.clone(), (target == null ? base : target).clone(), size, palette, owner, null));
    }

    /** Starts an effect that lies along the way {@code base} looks, also when that leads up or down. */
    void playAlong(Timeline timeline, Location base, double size, Palette palette, Member owner) {
        if (timeline == null) return;
        Running r = new Running(timeline, base.clone(), base.clone(), size, palette, owner, null);
        r.tilted = true;
        running.add(r);
    }

    /** Starts an effect on the clock of an attack: its layers are moved to the beats of {@code plan}. */
    void play(
            Timeline timeline, Beats plan, Location base, Location target, double size, Palette palette, Member owner) {
        play(planned(timeline, plan), base, target, size, palette, owner);
    }

    /**
     * Starts the effect of a whole attack on the tick the attack starts. Until {@link #aim} is called (when the
     * attack is released) the effect stays on its owner, so the wind-up moves with the player.
     *
     * @param target where the attack is expected to land, so that things falling from the sky during the wind-up
     *     have a place to fall to; {@link #aim} corrects it
     * @param elapsed ticks of the attack that will have passed when this stage ticks next: 0 when the attack
     *     starts inside the room's tick, 1 when a button press started it between two ticks
     */
    void cast(Timeline timeline, Beats plan, int elapsed, Location target, double size, Palette palette, Member owner) {
        if (timeline == null) return;
        Location here = owner.player.getLocation();
        Running r = new Running(
                planned(timeline, plan), here, (target == null ? here : target).clone(), size, palette, owner, null);
        r.attack = true;
        r.follows = true;
        r.age = elapsed;
        running.add(r);
        casts.put(owner, r);
    }

    /** Fixes where the attack a player is casting points: called on the tick the attack is released. */
    void aim(Member owner, Location base, Location target) {
        Running r = casts.get(owner);
        if (r == null) return;
        r.follows = false;
        r.base = base.clone();
        r.target = (target == null ? base : target).clone();
        // What already hangs over the expected spot slides to the real one.
        for (Shown shown : r.shown)
            if (shown.layer.anchor() == Layer.Anchor.TARGET || shown.layer.anchor() == Layer.Anchor.SKY)
                settle(r, shown, 0);
    }

    /**
     * Fixes where a later hit of the attack a player is casting strikes: from the place they walked to since the attack
     * was released, the way they look by now. Called on the tick of hit number {@code hit}, counted from 0.
     */
    void strike(Member owner, int hit, Location base) {
        Running r = casts.get(owner);
        if (r == null || r.struck.putIfAbsent(hit, base.clone()) != null) return;
        for (Shown shown : r.shown)
            if (shown.layer.hit() == hit)
                settle(r, shown, Math.min(1, (now - shown.born) / (double) shown.layer.life()));
    }

    /** Holds the effect of the attack a player is casting still, in step with the hit-stop of the attack. */
    void hold(Member owner, int ticks) {
        Running r = casts.get(owner);
        if (r != null) r.hold = Math.max(r.hold, ticks);
    }

    /** The attack a player began was called off before it landed: nothing of it is shown any more. */
    void recall(Member owner) {
        Running r = casts.remove(owner);
        if (r == null) return;
        for (Shown s : List.copyOf(r.shown)) remove(s);
        running.remove(r);
    }

    /** Starts the flying layers of an effect for projectile number {@code lane}; they follow {@code rider} until it dies. */
    void ride(Timeline timeline, int lane, Rider rider, double size, Palette palette, Member owner) {
        if (timeline == null) return;
        Running r = new Running(timeline.flight(lane), rider.at(), rider.at(), size, palette, owner, rider);
        r.attack = true;
        running.add(r);
    }

    /**
     * One leap of an attack that goes from enemy to enemy: the {@link Layer.Anchor#LINE} layers of its effect, each
     * stretched between the two points.
     *
     * @param index number of the leap, counted from 0. A layer with an {@code nth} belongs to one leap only; any other
     *     is there on every leap, {@code every} ticks later on each further one
     */
    void leap(Timeline timeline, int index, Location from, Location to, Palette palette, Member owner) {
        Vector way = to.toVector().subtract(from.toVector());
        double length = way.length();
        if (length < .05) return;
        Location at = from.clone().setDirection(way);
        for (Layer layer : timeline.flight(index).layers()) {
            Running laid = stretched(layer, at.clone(), length, 1, palette, owner);
            laid.attack = true;
            laid.age = -layer.start() - (layer.nth() == 0 ? index * layer.every() : 0);
            running.add(laid);
        }
    }

    /**
     * A shape stretched between two points for a few ticks: the lightning between chained enemies. It is removed
     * by this stage like every other effect model.
     */
    void link(String shape, Location from, Location to, int color, int ticks) {
        org.joml.Vector3f way = to.toVector().subtract(from.toVector()).toVector3f();
        float length = way.length();
        if (length < 0.2f || links.size() >= 24) return;
        Location at = from.clone();
        at.setYaw(0);
        at.setPitch(0);
        org.joml.Quaternionf turn =
                new org.joml.Quaternionf().rotationTo(new org.joml.Vector3f(0, 1, 0), way.normalize());
        ItemStack item = item(shape, 0, color);
        ItemDisplay bolt = room.world.spawn(at, ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setItemStack(item);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTransformationMatrix(new Matrix4f().rotate(turn).scale(1.1f, length, 1.1f));
            e.setViewRange(VIEW_RANGE);
        });
        links.put(bolt, now + ticks);
    }

    private Timeline planned(Timeline timeline, Beats plan) {
        return timeline == null
                ? null
                : planned.computeIfAbsent(List.of(timeline.name(), plan), k -> timeline.planned(plan));
    }

    void tick() {
        now++;
        shared.tick();
        budgets.values().forEach(Budget::tick);
        budgets.keySet().removeIf(m -> !room.party.contains(m));
        casts.keySet().removeIf(m -> !room.party.contains(m));
        links.entrySet().removeIf(e -> {
            if (e.getValue() > now) return false;
            e.getKey().remove();
            return true;
        });
        Iterator<Running> it = running.iterator();
        while (it.hasNext()) {
            Running r = it.next();
            // Effects of a player who left the room, and effects that outlived every sane length, go at once.
            boolean orphan = r.owner != null && !room.party.contains(r.owner) || r.age > LONGEST;
            if (r.follows) r.base = r.owner.player.getLocation();
            if (orphan || !advance(r)) {
                for (Shown s : List.copyOf(r.shown)) remove(s);
                it.remove();
                if (casts.get(r.owner) == r) casts.remove(r.owner);
                continue;
            }
            if (r.hold > 0) r.hold--;
            else r.age++;
        }
        // A piece that was left behind is one tick late already, so it appears on the tick it was dropped.
        for (Running r : dropped) if (advance(r)) running.add(r);
        dropped.clear();
    }

    /** Removes every effect model of the room at once. */
    void clear() {
        for (Running r : running) for (Shown s : List.copyOf(r.shown)) remove(s);
        running.clear();
        links.keySet().forEach(ItemDisplay::remove);
        links.clear();
        casts.clear();
        ledger.clear();
        byId.clear();
    }

    /** Removes everything a player caused: called when they leave the room or the server. */
    void forget(Member member) {
        Iterator<Running> it = running.iterator();
        while (it.hasNext()) {
            Running r = it.next();
            if (r.owner != member) continue;
            for (Shown s : List.copyOf(r.shown)) remove(s);
            it.remove();
        }
        casts.remove(member);
        budgets.remove(member);
    }

    int live() {
        return ledger.live() + links.size();
    }

    private Budget budget(Running r) {
        return r.owner == null ? shared : budgets.computeIfAbsent(r.owner, m -> new Budget(Budget.PER_SECOND));
    }

    private void remove(Shown s) {
        s.copies.forEach(Display::remove);
        s.copies.clear();
        ledger.release(s.id);
        byId.remove(s.id);
        s.running.shown.remove(s);
    }

    /** Whether a party member gets a layer of this effect. */
    private boolean sees(Member viewer, Running r, Layer layer) {
        return others(viewer).shows(quality(viewer), r.owner == null || viewer == r.owner, layer);
    }

    private boolean advance(Running r) {
        boolean flying = r.rider != null && r.rider.alive();
        if (r.rider != null && !flying && r.landed < 0) r.landed = now;
        // The client is still moving the projectile's model to its last place when the flight is over.
        boolean arriving = r.landed == now;
        boolean busy = false;
        for (Layer layer : r.timeline.layers()) {
            boolean path = layer.rides();
            if (path && r.rider == null) continue;
            int age = r.age - layer.start();
            if (layer.isLeft()) {
                // Dropped for as long as the projectile flies, or while the attacker is still in the attack's rush.
                boolean dropping = r.rider != null ? flying : age < TRAIL;
                if (dropping && age >= 0 && r.hold == 0 && age % layer.every() == 0) drop(r, layer);
                // A line reaches all the way to where its projectile ended, even when that was on its first tick.
                else if (arriving && layer.anchor() == Layer.Anchor.LINE) drop(r, layer);
                busy |= dropping;
                continue;
            }
            boolean alive = path ? flying && !(r.rider.recalled() && held(r, layer)) : age < layer.life();
            if (age < 0) {
                busy = true;
                continue;
            }
            if (layer.isParticle()) {
                if (alive) {
                    busy = true;
                    if (r.hold == 0 && (path || age % 2 == 0)) puff(r, layer, age);
                }
                continue;
            }
            Shown shown = find(r, layer);
            if (shown == null && alive && r.begun.add(layer)) shown = spawn(r, layer);
            if (shown == null) continue;
            // One extra tick lets the client finish the last interpolation before the model disappears.
            if (path ? !alive && !arriving : age > layer.life()) {
                remove(shown);
                continue;
            }
            busy = true;
            if (path && arriving) {
                if (layer.anchor() == Layer.Anchor.CORD) stretch(r, shown);
                else
                    for (Display copy : shown.copies) {
                        copy.setTeleportDuration(1);
                        copy.teleport(level(r.rider.at()));
                    }
                continue;
            }
            // Clients need the pose a model appears in on its own tick, or it would skip to the next one. The first
            // move goes out even while the attack stands still after a hit: a blow bursts at once and then freezes.
            if (shown.born < now && (r.hold == 0 ? age > 0 : shown.sent < 0)) animate(r, shown, Math.max(0, age - 1));
        }
        return busy;
    }

    /** True for the rope of a projectile, and for the weapon itself, however it is drawn, where that is what flies. */
    private static boolean held(Running r, Layer layer) {
        return layer.anchor() == Layer.Anchor.CORD
                || r.owner != null && layer.model().startsWith(Hands.model(r.owner));
    }

    /** Leaves one piece of a trail where the projectile or the attacker is now, or on the ground below. */
    private void drop(Running r, Layer layer) {
        Location at = r.rider != null ? r.rider.at() : r.owner == null ? r.base.clone() : r.owner.player.getLocation();
        if (layer.anchor() == Layer.Anchor.LINE) {
            join(r, layer, r.rider == null ? at.add(0, BELT, 0) : at);
            return;
        }
        if (layer.anchor() == Layer.Anchor.TRACE) at = floor(at);
        at.setPitch(0);
        Timeline piece = pieces.computeIfAbsent(layer, l -> new Timeline("trail", List.of(l.dropped())));
        dropped.add(new Running(piece, at, at, r.size, r.palette, r.owner, null));
    }

    /** Adds the next piece to a line: from where the last one ended (at first the layer's own place) to {@code to}. */
    private void join(Running r, Layer layer, Location to) {
        Location from = r.ends.get(layer);
        if (from == null) from = spot(r, layer, 0);
        Vector way = to.toVector().subtract(from.toVector());
        double length = way.length();
        if (length < .05) return;
        r.ends.put(layer, to.clone());
        from.setDirection(way);
        dropped.add(stretched(layer, from, length, r.size, r.palette, r.owner));
    }

    /** One layer stretched over the {@code length} blocks ahead of {@code from}, whichever way that looks. */
    private Running stretched(Layer layer, Location from, double length, double size, Palette palette, Member owner) {
        Timeline piece = new Timeline("line", List.of(layer.joined(length)));
        Running laid = new Running(piece, from, from, size, palette, owner, null);
        laid.tilted = true;
        return laid;
    }

    /** The same place, looking the same way but level. */
    private static Location level(Location at) {
        at.setPitch(0);
        return at;
    }

    /** The top of the ground under a spot, or the spot itself when there is none close below. */
    private Location floor(Location at) {
        for (int y = at.getBlockY(); y >= at.getBlockY() - DEEP; y--) {
            if (room.world.getBlockAt(at.getBlockX(), y, at.getBlockZ()).isPassable()) continue;
            Location ground = at.clone();
            ground.setY(y + 1);
            return ground.getY() > at.getY() ? at.clone() : ground;
        }
        return at.clone();
    }

    private static Shown find(Running r, Layer layer) {
        for (Shown s : r.shown) if (s.layer == layer) return s;
        return null;
    }

    /** True while the place of a layer is still open: until the hit it belongs to it goes with the attacker. */
    private static boolean loose(Running r, Layer layer) {
        return r.follows || layer.hit() > 0 && r.owner != null && !r.struck.containsKey(layer.hit());
    }

    /** Where the attacker of an effect stands and looks, as far as a layer is concerned (see {@link Layer#hit}). */
    private static Location base(Running r, Layer layer) {
        if (layer.hit() == 0 || r.owner == null) return r.base;
        Location struck = r.struck.get(layer.hit());
        return struck == null ? r.owner.player.getLocation() : struck;
    }

    private Location anchor(Running r, Layer layer) {
        return switch (layer.anchor()) {
            case ORIGIN, TRACE, WAKE, LINE -> base(r, layer).clone();
            case SELF -> r.owner == null ? r.base.clone() : r.owner.player.getLocation();
            case HAND -> base(r, layer).clone().add(0, CHEST, 0);
            case TARGET -> {
                Location at = r.target.clone();
                at.setYaw(r.base.getYaw());
                yield at;
            }
            case SKY -> {
                Location at = r.target.clone().add(0, SKY, 0);
                at.setYaw(r.base.getYaw());
                yield at;
            }
            case PATH -> r.rider.at();
            case CORD -> r.rider.hand();
        };
    }

    /** Where the entity of a layer stands: its anchor, or for pictures that face the viewer the spot itself. */
    private Location seat(Running r, Layer layer, int copy, double t) {
        if (layer.face()) {
            Location at = spot(r, layer, t);
            if (layer.around()) {
                double apart = 360.0 / layer.copies() * .4 * layer.quirk(copy, 0);
                double away = layer.ringAt(t) * (1 + .35 * layer.quirk(copy, 1)) * (layer.sized() ? r.size : 1);
                double turned = layer.yaw() + layer.spin() * layer.ease().at(t);
                Vec way = Vec.ofYaw((float) (at.getYaw() + layer.copyAngle(copy) + apart + turned));
                at.add(way.x() * away, 0, way.z() * away);
            }
            if (layer.home() && r.owner != null)
                at.add(r.owner
                        .player
                        .getLocation()
                        .add(0, BELT, 0)
                        .subtract(at)
                        .toVector()
                        .multiply(layer.homeward(t)));
            return at;
        }
        if (layer.anchor() == Layer.Anchor.CORD) return knot(r, layer);
        Location at = anchor(r, layer);
        at.setPitch(0);
        return at;
    }

    /** The point in the world a layer's offsets lead to at {@code t} in 0..1 of its life. */
    private Location spot(Running r, Layer layer, double t) {
        Location at = anchor(r, layer);
        boolean tilted = switch (layer.anchor()) {
            case HAND, PATH -> true;
            default -> r.tilted;
        };
        if (!tilted) at.setPitch(0);
        return beside(at, layer, t, layer.sized() ? r.size : 1);
    }

    /** The place of a layer that counts from {@code at}, moved to the side, up and ahead as the layer says. */
    private static Location beside(Location at, Layer layer, double t, double s) {
        Vector forward = at.getDirection();
        Vector right = new Vector(-forward.getZ(), 0, forward.getX());
        if (right.lengthSquared() > 1e-6) right.normalize();
        at.add(right.multiply(layer.sideAt(t) * s))
                .add(0, layer.up() + layer.lift(t), 0)
                .add(forward.multiply(layer.forwardAt(t) * s));
        at.setPitch(0);
        return at;
    }

    private Shown spawn(Running r, Layer layer) {
        List<Player> hidden = new ArrayList<>();
        for (Member viewer : room.party) if (!sees(viewer, r, layer)) hidden.add(viewer.player);
        // A layer nobody in the room would be shown is not worth an entity.
        if (!room.party.isEmpty() && hidden.size() == room.party.size()) return null;
        long id = nextId++;
        Quality cap = r.owner == null ? best() : quality(r.owner);
        List<Long> dropped = ledger.admit(
                id, r.owner == null ? this : r.owner, layer.copies(), Ledger.rank(layer, r.attack), now, cap.displays);
        // No room even after dropping weaker layers: skip the layer rather than show half a ring.
        if (dropped == null) return null;
        for (long gone : dropped) {
            Shown old = byId.get(gone);
            if (old != null) remove(old);
        }
        Shown shown = new Shown(id, r, layer, now);
        ItemStack item = layer.isGround() ? null : item(layer.model(), 0, r.palette.color(layer.tint()));
        for (int k = 0; k < layer.copies(); k++) {
            Location at = seat(r, layer, k, 0);
            Matrix4f first = pose(r, layer, k, 0, 0);
            Display display = item == null ? slab(at, first, layer) : shape(at, first, layer, item);
            // What hangs on a rope has to move in step with it, and the rope is drawn anew every tick.
            if (r.roped) display.setTeleportDuration(1);
            if (!hidden.isEmpty()) {
                LegendyPlugin plugin = JavaPlugin.getPlugin(LegendyPlugin.class);
                for (Player viewer : hidden) viewer.hideEntity(plugin, display);
            }
            shown.copies.add(display);
        }
        r.shown.add(shown);
        byId.put(id, shown);
        return shown;
    }

    private ItemDisplay shape(Location at, Matrix4f pose, Layer layer, ItemStack item) {
        return room.world.spawn(at, ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setItemStack(item);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTransformationMatrix(Pose.shown(pose));
            e.setTeleportDuration(2);
            e.setShadowRadius(0);
            e.setViewRange(VIEW_RANGE);
            // Flat pictures that shine keep the trick for it in this slot of their model (see `standing` in
            // legendy_attacks.py); the other shapes have nothing there.
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            if (layer.face()) e.setBillboard(layer.upright() ? Display.Billboard.VERTICAL : Display.Billboard.CENTER);
        });
    }

    /** A piece of the very floor the attack broke: grass in a meadow, bricks in a hall. The map itself is untouched. */
    private BlockDisplay slab(Location at, Matrix4f pose, Layer layer) {
        Vec place = Pose.at(pose, at.getYaw());
        BlockData block = ground(at.clone().add(place.x(), 0, place.z()), at);
        return room.world.spawn(at, BlockDisplay.class, e -> {
            e.setPersistent(false);
            e.setBlock(block);
            e.setTransformationMatrix(Pose.block(pose));
            e.setTeleportDuration(2);
            e.setShadowRadius(0);
            e.setViewRange(VIEW_RANGE);
        });
    }

    /** The block the floor is made of under a spot; where there is no floor, what lies under the attack's middle. */
    private BlockData ground(Location spot, Location middle) {
        for (Location at : List.of(spot, middle))
            for (int down = 1; down <= 2; down++) {
                Block block = room.world.getBlockAt(
                        at.getBlockX(), (int) Math.floor(middle.getY() + .01) - down, at.getBlockZ());
                if (block.getType().isOccluding()) return block.getBlockData();
            }
        return Material.STONE.createBlockData();
    }

    /** Moves the entities of a layer to where they belong now. */
    private void settle(Running r, Shown shown, double t) {
        for (int k = 0; k < shown.copies.size(); k++) shown.copies.get(k).teleport(seat(r, shown.layer, k, t));
    }

    /** Sends the next target pose and fade step; {@code tick} counts from the tick after the spawn. */
    private void animate(Running r, Shown shown, int tick) {
        Layer layer = shown.layer;
        if (layer.anchor() == Layer.Anchor.CORD) {
            shown.sent = 0;
            stretch(r, shown);
            return;
        }
        if (layer.anchor() == Layer.Anchor.PATH) {
            shown.sent = 0;
            Location at = r.rider.at();
            float pitch = at.getPitch();
            at.setPitch(0);
            for (Display copy : shown.copies) copy.teleport(at);
            // Beating wings need more poses than a spinning star.
            int every = layer.flap() != 0 ? 2 : 3;
            if (tick % every == 0 && (layer.spin() != 0 || layer.tumble() != 0 || layer.flap() != 0 || tick == 0)) {
                double t = (tick + every) / (double) layer.life();
                for (int k = 0; k < shown.copies.size(); k++)
                    move(shown.copies.get(k), Pose.shown(posePath(r, layer, t, tick + every, pitch)), every);
            }
            return;
        }
        boolean drifts = layer.face()
                && (layer.home()
                        || layer.rise() != 0
                        || layer.travel() != 0
                        || layer.hop() != 0
                        || layer.around() && (layer.ringTo() != layer.ring() || layer.spin() != 0));
        boolean carried = layer.anchor() == Layer.Anchor.SELF
                || loose(r, layer) && (layer.anchor() == Layer.Anchor.ORIGIN || layer.anchor() == Layer.Anchor.HAND);
        if (carried || drifts) settle(r, shown, (tick + 1) / (double) layer.life());
        List<Integer> frames = layer.keyframes();
        int index = frames.indexOf(tick);
        // A layer that appeared late (a button press falls between two ticks) joins its motion where it is by now.
        if (index < 0 && shown.sent < 0) while (index + 1 < frames.size() && frames.get(index + 1) <= tick) index++;
        if (index > shown.sent) {
            shown.sent = index;
            int end = layer.segmentEnd(index);
            for (int k = 0; k < shown.copies.size(); k++) {
                Matrix4f next = pose(r, layer, k, end / (double) layer.life(), end);
                move(
                        shown.copies.get(k),
                        layer.isGround() ? Pose.block(next) : Pose.shown(next),
                        Math.max(1, end - tick));
            }
        }
        if (layer.isGround()) return;
        int fade = layer.fadeStep(tick);
        if (fade != shown.fade) {
            shown.fade = fade;
            ItemStack item = item(layer.model(), fade, r.palette.color(layer.tint()));
            for (Display copy : shown.copies) ((ItemDisplay) copy).setItemStack(item);
        }
    }

    /** Draws a rope anew between the hand and the projectile, both of which may have moved. */
    private void stretch(Running r, Shown shown) {
        for (int k = 0; k < shown.copies.size(); k++) {
            shown.copies.get(k).teleport(knot(r, shown.layer));
            move(shown.copies.get(k), Pose.shown(cord(r, shown.layer, k)), 1);
        }
    }

    /** The end of a rope in the hand. All of it is drawn from there, by models that look south. */
    private static Location knot(Running r, Layer layer) {
        Location at = beside(r.rider.hand(), layer, 0, 1);
        at.setYaw(0);
        return at;
    }

    /** One piece of a rope. In the frame of a model that looks south, right is west and ahead is south. */
    private static Matrix4f cord(Running r, Layer layer, int copy) {
        Vector way = beside(r.rider.at(), layer, 0, 1)
                .toVector()
                .subtract(knot(r, layer).toVector());
        return Pose.along(
                layer, copy, new org.joml.Vector3f((float) -way.getX(), (float) way.getY(), (float) -way.getZ()));
    }

    private static void move(Display display, Matrix4f pose, int ticks) {
        display.setInterpolationDelay(0);
        display.setInterpolationDuration(ticks);
        display.setTransformationMatrix(pose);
    }

    /** Pose of a layer copy at {@code t} of its life, {@code age} ticks after it began (see {@link Pose}). */
    private Matrix4f pose(Running r, Layer layer, int copy, double t, double age) {
        if (layer.anchor() == Layer.Anchor.CORD) return cord(r, layer, copy);
        float pitch = layer.anchor() == Layer.Anchor.HAND || r.tilted
                ? -base(r, layer).getPitch()
                : 0;
        return Pose.of(layer, copy, t, age, r.size, pitch, layer.ease().at(t));
    }

    /** Flying layers keep turning for as long as the projectile lives, so that is not eased or capped. */
    private Matrix4f posePath(Running r, Layer layer, double t, double age, float pitch) {
        return Pose.of(layer, 0, Math.min(1, t), age, r.size, -pitch, t);
    }

    /** Outline only the active strokes of this hit, within the same limits as other player effects. */
    void trace(Member owner, List<StrikePath.Zone> zones, Palette palette, int hit) {
        for (var zone : zones) {
            var start = zone.start();
            var dir = zone.facing();
            var base = new Location(room.world, start.x(), start.y(), start.z(), Facing.yaw(dir.x(), dir.z()), 0);
            String effect = switch (zone.kind()) {
                case LINE -> "contact_line";
                case DISC -> "contact_disc";
                case CONE -> "contact_cone";
            };
            play(CombatData.effect(effect), base, null, zone.reach(), palette, owner);
        }
        Budget budget = budgets.computeIfAbsent(owner, m -> new Budget(Budget.PER_SECOND));
        int wanted = hit == 0 ? 12 : 8;
        int count = Math.min(budget.allow(wanted, 0), shared.allow(wanted, 0));
        if (count < 1) return;
        budget.spend(count);
        shared.spend(count);
        var dust = new Particle.DustOptions(Color.fromRGB(hit % 2 == 0 ? palette.main() : palette.second()), 1.15f);
        for (Member viewer : room.party) {
            int sent = (int) Math.round(count * others(viewer).particles(quality(viewer), owner == viewer));
            for (int i = 0; i < sent; i++) {
                int lane = i % zones.size();
                var zone = zones.get(lane);
                int perLane = (sent - 1 - lane) / zones.size() + 1;
                double t = (i / zones.size() + .5) / perLane;
                var point = zone.point(t);
                double height = zone.kind() == StrikePath.Kind.DISC ? .16 : .8;
                viewer.player.spawnParticle(
                        Particle.DUST, point.x(), point.y() + height, point.z(), 1, 0, 0, 0, 0, dust);
            }
        }
    }

    /** Particles are a sparse accent: every puff must fit the limits of its effect, its player and the room. */
    private void puff(Running r, Layer layer, int age) {
        Particle particle = layer.particle().equals("element") ? r.palette.particle() : named(layer.particle());
        if (particle == null) return;
        Budget budget = budget(r);
        int count = Math.min(budget.allow(layer.count(), r.particles), shared.allow(layer.count(), r.particles));
        if (count <= 0) return;
        budget.spend(count);
        if (budget != shared) shared.spend(count);
        r.particles += count;
        Location at = spot(r, layer, Math.min(1, age / (double) layer.life()));
        double s = layer.sized() ? r.size : 1;
        double spread = layer.spread() * (layer.sized() ? Math.max(1, s / 3) : 1);
        Object data = particle.getDataType() == Particle.DustOptions.class
                ? new Particle.DustOptions(Color.fromRGB(r.palette.main()), 1.3f)
                : null;
        // Sent to each player on their own, so everyone gets the amount their settings ask for.
        for (Member viewer : room.party) {
            double share = others(viewer).particles(quality(viewer), r.owner == null || viewer == r.owner);
            int sent = (int) Math.round(count * share);
            if (sent > 0)
                viewer.player.spawnParticle(particle, at, sent, spread, spread * 0.6, spread, layer.speed(), data);
        }
    }

    /** A vanilla particle by name; particles that need extra data (other than dust) are not supported. */
    private static Particle named(String name) {
        try {
            Particle particle = Particle.valueOf(name.toUpperCase(java.util.Locale.ROOT));
            Class<?> data = particle.getDataType();
            return data == Void.class || data == Particle.DustOptions.class ? particle : null;
        } catch (IllegalArgumentException unknown) {
            return null;
        }
    }

    /** The item that shows an effect shape in one fade step and colour. */
    private ItemStack item(String model, int fade, int color) {
        return items.computeIfAbsent(model + ":" + fade + ":" + color, k -> {
            ItemStack stack = new ItemStack(Material.LEATHER_HORSE_ARMOR);
            stack.editMeta(LeatherArmorMeta.class, meta -> {
                meta.setColor(Color.fromRGB(color));
                meta.setItemModel(
                        new NamespacedKey("mchosting", "legendy/fx/" + model + (fade == 0 ? "" : "_" + fade)));
            });
            return stack;
        });
    }
}
