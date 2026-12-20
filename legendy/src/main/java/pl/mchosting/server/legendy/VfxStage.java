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
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;
import org.joml.Matrix4f;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.vfx.Budget;
import pl.mchosting.server.legendy.vfx.Layer;
import pl.mchosting.server.legendy.vfx.Quality;
import pl.mchosting.server.legendy.vfx.Timeline;

/**
 * Plays the effects of one room. Every effect model in the room is spawned, animated and removed here, once per
 * server tick, so nothing is left behind and one player cannot flood the room with models.
 */
final class VfxStage {
    /** The colours an effect is tinted with. */
    record Palette(int main, int second, int rarity, Particle particle) {
        int color(Layer.Tint tint) {
            return switch (tint) {
                case CORE -> blend(main, 0xFFFFFF, 0.78);
                case MAIN -> main;
                case SECOND -> second;
                case RARITY -> rarity;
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

    private static final class Shown {
        final Layer layer;
        final List<ItemDisplay> copies = new ArrayList<>();
        int fade;

        Shown(Layer layer) {
            this.layer = layer;
        }
    }

    private final class Running {
        final Timeline timeline;
        final Location base, target;
        final double size;
        final Palette palette;
        final Member owner;
        final Rider rider;
        final Quality quality;
        final List<Shown> shown = new ArrayList<>();
        int age;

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
            quality = owner != null ? quality(owner) : best();
        }
    }

    private final Expedition room;
    private final List<Running> running = new ArrayList<>();
    private final Map<String, ItemStack> items = new HashMap<>();
    private final Map<Member, Budget> budgets = new HashMap<>();
    private final Budget shared = new Budget();

    VfxStage(Expedition room) {
        this.room = room;
    }

    static Quality quality(Member member) {
        return Quality.values()[Math.clamp(member.loadout.quality, 0, 3)];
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

    /** Starts an effect whose flying layers follow {@code rider} until it dies. */
    void ride(Timeline timeline, Rider rider, double size, Palette palette, Member owner) {
        if (timeline != null) running.add(new Running(timeline, rider.at(), rider.at(), size, palette, owner, rider));
    }

    void tick() {
        shared.tick();
        budgets.values().forEach(Budget::tick);
        budgets.keySet().removeIf(m -> !room.party.contains(m));
        Iterator<Running> it = running.iterator();
        while (it.hasNext()) {
            Running r = it.next();
            if (!advance(r)) it.remove();
            r.age++;
        }
    }

    /** Removes every effect model of the room at once. */
    void clear() {
        for (Running r : running) for (Shown s : r.shown) remove(r, s);
        running.clear();
    }

    int live() {
        int count = 0;
        for (Running r : running) for (Shown s : r.shown) count += s.copies.size();
        return count;
    }

    private Budget budget(Running r) {
        return r.owner == null ? shared : budgets.computeIfAbsent(r.owner, m -> new Budget());
    }

    private void remove(Running r, Shown s) {
        s.copies.forEach(ItemDisplay::remove);
        budget(r).releaseDisplays(s.copies.size());
        s.copies.clear();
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
            if (!r.quality.shows(layer.lod())) continue;
            if (layer.isParticle()) {
                if (alive) {
                    busy = true;
                    if (path || age % 2 == 0) puff(r, layer, age);
                }
                continue;
            }
            Shown shown = find(r, layer);
            if (age == 0 && shown == null && alive) shown = spawn(r, layer);
            if (shown == null) continue;
            // One extra tick lets the client finish the last interpolation before the model disappears.
            if (path ? !flying : age > layer.life()) {
                remove(r, shown);
                r.shown.remove(shown);
                continue;
            }
            busy = true;
            if (age > 0) animate(r, shown, age - 1);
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

    private Shown spawn(Running r, Layer layer) {
        Budget budget = budget(r);
        int granted = budget.takeDisplays(layer.copies(), r.quality);
        if (granted < layer.copies()) {
            // Not enough room for the whole layer: skip it rather than show half a ring.
            budget.releaseDisplays(granted);
            return null;
        }
        Shown shown = new Shown(layer);
        Location at = anchor(r, layer);
        at.setPitch(0);
        ItemStack item = item(layer.model(), 0, r.palette.color(layer.tint()));
        for (int k = 0; k < layer.copies(); k++) {
            Matrix4f first = pose(r, layer, k, 0);
            ItemDisplay display = room.world.spawn(at, ItemDisplay.class, e -> {
                e.setPersistent(false);
                e.setItemStack(item);
                e.setBrightness(new Display.Brightness(15, 15));
                e.setTransformationMatrix(first);
                e.setTeleportDuration(2);
                e.setShadowRadius(0);
            });
            // Players on a lower setting do not get the decorative layers of others.
            for (Member viewer : room.party)
                if (viewer != r.owner && !quality(viewer).forOthers().shows(layer.lod()) && layer.lod() != Quality.LOW)
                    viewer.player.hideEntity(JavaPlugin.getPlugin(LegendyPlugin.class), display);
            shown.copies.add(display);
        }
        r.shown.add(shown);
        return shown;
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
        if (pitchUp != 0) m.rotateX(rad(pitchUp));
        m.translate(
                (float) layer.side() * s,
                (float) (layer.up() + layer.rise() * e),
                (float) -(layer.forward() + layer.travel() * e) * s);
        if (layer.copies() > 1) {
            m.rotateY(-rad(layer.copyAngle(copy) + spin));
            m.translate(0, 0, (float) -layer.ring() * s);
        }
        m.rotateY(-rad(layer.yaw())).rotateX(rad(layer.pitch())).rotateZ(-rad(layer.roll()));
        if (layer.copies() == 1 && spin != 0) m.rotateY(-rad(spin));
        m.scale((float) layer.scale(0, t) * s, (float) layer.scale(1, t) * s, (float) layer.scale(2, t) * s);
        // The client turns item models half a circle before drawing them; wrapping the pose in the same turn
        // lets everything above be written in the model's own frame.
        return new Matrix4f().rotateY((float) Math.PI).mul(m).rotateY((float) Math.PI);
    }

    private static float rad(double degrees) {
        return (float) Math.toRadians(degrees);
    }

    private void puff(Running r, Layer layer, int age) {
        Particle particle = layer.particle().equals("element") ? r.palette.particle() : named(layer.particle());
        if (particle == null) return;
        int count = budget(r).takeParticles(layer.count(), r.quality);
        if (count <= 0) return;
        Location at = anchor(r, layer);
        boolean tilted = layer.anchor() == Layer.Anchor.HAND || layer.anchor() == Layer.Anchor.PATH;
        if (!tilted) at.setPitch(0);
        double s = layer.sized() ? r.size : 1;
        double e = layer.ease().at(Math.min(1, age / (double) layer.life()));
        Vector forward = at.getDirection();
        Vector right = new Vector(-forward.getZ(), 0, forward.getX());
        if (right.lengthSquared() > 1e-6) right.normalize();
        at.add(right.multiply(layer.side() * s))
                .add(0, layer.up() + layer.rise() * e, 0)
                .add(forward.multiply((layer.forward() + layer.travel() * e) * s));
        double spread = layer.spread() * (layer.sized() ? Math.max(1, s / 3) : 1);
        Object data = particle.getDataType() == Particle.DustOptions.class
                ? new Particle.DustOptions(Color.fromRGB(r.palette.main()), 1.3f)
                : null;
        room.world.spawnParticle(particle, at, count, spread, spread * 0.6, spread, layer.speed(), data);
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
