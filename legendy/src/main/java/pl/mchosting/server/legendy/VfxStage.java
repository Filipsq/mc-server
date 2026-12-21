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
import pl.mchosting.server.legendy.vfx.Beats;
import pl.mchosting.server.legendy.vfx.Budget;
import pl.mchosting.server.legendy.vfx.Layer;
import pl.mchosting.server.legendy.vfx.Ledger;
import pl.mchosting.server.legendy.vfx.Others;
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

        boolean alive();
    }

    private static final double SKY = 10;
    /** Height of the hand anchor above the feet. */
    private static final double CHEST = 1.25;
    /** No effect lives longer than this, whatever its projectile does. */
    private static final int LONGEST = 400;
    /** Effect models are not sent to players further away than this share of the normal entity distance. */
    private static final float VIEW_RANGE = 0.8f;

    private static final class Shown {
        final long id;
        final Running running;
        final Layer layer;
        final List<ItemDisplay> copies = new ArrayList<>();
        /** Ticks after its planned start the layer really appeared; its own clock runs from there. */
        int late;

        int fade;

        Shown(long id, Running running, Layer layer) {
            this.id = id;
            this.running = running;
            this.layer = layer;
        }
    }

    private final class Running {
        final Timeline timeline;
        Location base, target;
        double size;
        final Palette palette;
        final Member owner;
        final Rider rider;
        final List<Shown> shown = new ArrayList<>();
        /** Layers that had their chance to appear, shown or refused, so none appears twice. */
        final java.util.Set<Layer> begun = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        /** True while the effect is a wind-up that still moves with its owner. */
        boolean follows;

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

    /** Holds the effect of the attack a player is casting still, in step with the hit-stop of the attack. */
    void hold(Member owner, int ticks) {
        Running r = casts.get(owner);
        if (r != null) r.hold = Math.max(r.hold, ticks);
    }

    /** Starts the flying layers of an effect; they follow {@code rider} until it dies. */
    void ride(Timeline timeline, Rider rider, double size, Palette palette, Member owner) {
        if (timeline != null)
            running.add(new Running(timeline.flight(), rider.at(), rider.at(), size, palette, owner, rider));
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
        s.copies.forEach(ItemDisplay::remove);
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
        boolean busy = false;
        for (Layer layer : r.timeline.layers()) {
            boolean path = layer.anchor() == Layer.Anchor.PATH;
            if (path && r.rider == null) continue;
            int age = r.age - layer.start();
            boolean alive = path ? flying : age < layer.life();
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
            if (shown == null && alive && r.begun.add(layer)) {
                shown = spawn(r, layer);
                if (shown != null) shown.late = age;
            }
            if (shown == null) continue;
            int local = age - shown.late;
            // One extra tick lets the client finish the last interpolation before the model disappears.
            if (path ? !flying : local > layer.life()) {
                remove(shown);
                continue;
            }
            busy = true;
            if (local > 0 && r.hold == 0) animate(r, shown, local - 1);
        }
        return busy;
    }

    private static Shown find(Running r, Layer layer) {
        for (Shown s : r.shown) if (s.layer == layer) return s;
        return null;
    }

    private Location anchor(Running r, Layer layer) {
        return switch (layer.anchor()) {
            case ORIGIN -> r.base.clone();
            case HAND -> r.base.clone().add(0, CHEST, 0);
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
        };
    }

    /** Where the entity of a layer stands: its anchor, or for pictures that face the viewer the spot itself. */
    private Location seat(Running r, Layer layer, double t) {
        if (layer.face()) return spot(r, layer, t);
        Location at = anchor(r, layer);
        at.setPitch(0);
        return at;
    }

    /** The point in the world a layer's offsets lead to at {@code t} in 0..1 of its life. */
    private Location spot(Running r, Layer layer, double t) {
        Location at = anchor(r, layer);
        boolean tilted = layer.anchor() == Layer.Anchor.HAND || layer.anchor() == Layer.Anchor.PATH;
        if (!tilted) at.setPitch(0);
        double s = layer.sized() ? r.size : 1;
        double e = layer.ease().at(t);
        Vector forward = at.getDirection();
        Vector right = new Vector(-forward.getZ(), 0, forward.getX());
        if (right.lengthSquared() > 1e-6) right.normalize();
        at.add(right.multiply(layer.side() * s))
                .add(0, layer.up() + layer.rise() * e, 0)
                .add(forward.multiply((layer.forward() + layer.travel() * e) * s));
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
                id, r.owner == null ? this : r.owner, layer.copies(), Ledger.rank(layer), now, cap.displays);
        // No room even after dropping weaker layers: skip the layer rather than show half a ring.
        if (dropped == null) return null;
        for (long gone : dropped) {
            Shown old = byId.get(gone);
            if (old != null) remove(old);
        }
        Shown shown = new Shown(id, r, layer);
        Location at = seat(r, layer, 0);
        ItemStack item = item(layer.model(), 0, r.palette.color(layer.tint()));
        LegendyPlugin plugin = JavaPlugin.getPlugin(LegendyPlugin.class);
        for (int k = 0; k < layer.copies(); k++) {
            Matrix4f first = pose(r, layer, k, 0);
            ItemDisplay display = room.world.spawn(at, ItemDisplay.class, e -> {
                e.setPersistent(false);
                e.setItemStack(item);
                e.setBrightness(new Display.Brightness(15, 15));
                e.setTransformationMatrix(first);
                e.setTeleportDuration(2);
                e.setShadowRadius(0);
                e.setViewRange(VIEW_RANGE);
                if (layer.face()) e.setBillboard(Display.Billboard.CENTER);
            });
            for (Player viewer : hidden) viewer.hideEntity(plugin, display);
            shown.copies.add(display);
        }
        r.shown.add(shown);
        byId.put(id, shown);
        return shown;
    }

    /** Moves the entities of a layer to where they belong now. */
    private void settle(Running r, Shown shown, double t) {
        Location at = seat(r, shown.layer, t);
        for (ItemDisplay copy : shown.copies) copy.teleport(at);
    }

    /** Sends the next target pose and fade step; {@code tick} counts from the tick after the spawn. */
    private void animate(Running r, Shown shown, int tick) {
        Layer layer = shown.layer;
        boolean path = layer.anchor() == Layer.Anchor.PATH;
        if (path) {
            Location at = r.rider.at();
            float pitch = at.getPitch();
            at.setPitch(0);
            for (ItemDisplay copy : shown.copies) copy.teleport(at);
            if (tick % 3 == 0 && (layer.spin() != 0 || tick == 0)) {
                double t = (tick + 3) / (double) layer.life();
                for (int k = 0; k < shown.copies.size(); k++)
                    move(shown.copies.get(k), posePath(r, layer, t, pitch), 3);
            }
            return;
        }
        boolean drifts = layer.face() && (layer.rise() != 0 || layer.travel() != 0);
        boolean carried = r.follows && (layer.anchor() == Layer.Anchor.ORIGIN || layer.anchor() == Layer.Anchor.HAND);
        if (carried || drifts) settle(r, shown, (tick + 1) / (double) layer.life());
        List<Integer> frames = layer.keyframes();
        int index = frames.indexOf(tick);
        if (index >= 0) {
            int end = layer.segmentEnd(index);
            for (int k = 0; k < shown.copies.size(); k++)
                move(shown.copies.get(k), pose(r, layer, k, end / (double) layer.life()), Math.max(1, end - tick));
        }
        int fade = layer.fadeStep(tick);
        if (fade != shown.fade) {
            shown.fade = fade;
            ItemStack item = item(layer.model(), fade, r.palette.color(layer.tint()));
            for (ItemDisplay copy : shown.copies) copy.setItemStack(item);
        }
    }

    private static void move(ItemDisplay display, Matrix4f pose, int ticks) {
        display.setInterpolationDelay(0);
        display.setInterpolationDuration(ticks);
        display.setTransformationMatrix(pose);
    }

    /**
     * Pose of a layer copy in the frame of its display entity. The entity looks along the effect's yaw; in its
     * frame the model's -z is forward, +x right and +y up.
     */
    private Matrix4f pose(Running r, Layer layer, int copy, double t) {
        float pitch = layer.anchor() == Layer.Anchor.HAND ? -r.base.getPitch() : 0;
        return pose(layer, copy, t, r.size, pitch, layer.spin() * layer.ease().at(t));
    }

    /** Flying layers keep spinning for as long as the projectile lives, so their spin is not eased or capped. */
    private Matrix4f posePath(Running r, Layer layer, double t, float pitch) {
        return pose(layer, 0, Math.min(1, t), r.size, -pitch, layer.spin() * t);
    }

    private static Matrix4f pose(Layer layer, int copy, double t, double size, float pitchUp, double spin) {
        double e = layer.ease().at(t);
        float s = (float) (layer.sized() ? size : 1);
        Matrix4f m = new Matrix4f();
        if (layer.face()) {
            // A picture that turns to the viewer: its entity already stands on the spot, and what is left happens
            // in the plane of the screen (copies fly apart like the rays of a star).
            if (layer.copies() > 1) {
                m.rotateZ(rad(layer.copyAngle(copy) + spin));
                m.translate(0, (float) layer.ringAt(t) * s, 0);
            } else if (spin != 0) m.rotateZ(rad(spin));
            m.rotateZ(-rad(layer.roll() + layer.tumble() * e));
            // Shapes drawn lying down are stood up with their pitch so that they can face the viewer too.
            if (layer.pitch() != 0) m.rotateX(rad(layer.pitch()));
        } else {
            if (pitchUp != 0) m.rotateX(rad(pitchUp));
            m.translate(
                    (float) layer.side() * s,
                    (float) (layer.up() + layer.rise() * e),
                    (float) -(layer.forward() + layer.travel() * e) * s);
            if (layer.copies() > 1) {
                m.rotateY(-rad(layer.copyAngle(copy) + spin));
                m.translate(0, 0, (float) -layer.ringAt(t) * s);
            }
            m.rotateY(-rad(layer.yaw())).rotateX(rad(layer.pitch())).rotateZ(-rad(layer.roll()));
            if (layer.copies() == 1 && spin != 0) m.rotateY(-rad(spin));
            // Pieces that fly apart turn over themselves, every copy from its own starting angle.
            if (layer.tumble() != 0) m.rotateX(rad(layer.tumble() * e + 47.0 * copy));
        }
        m.scale((float) layer.scale(0, t) * s, (float) layer.scale(1, t) * s, (float) layer.scale(2, t) * s);
        // The client turns item models half a circle before drawing them; wrapping the pose in the same turn
        // lets everything above be written in the model's own frame.
        return new Matrix4f().rotateY((float) Math.PI).mul(m).rotateY((float) Math.PI);
    }

    private static float rad(double degrees) {
        return (float) Math.toRadians(degrees);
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
