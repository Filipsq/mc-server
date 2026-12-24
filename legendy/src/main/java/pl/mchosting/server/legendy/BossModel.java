package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.ItemDisplay;

/**
 * The boss or the mini boss of a hall as the fight sees it: the fight says in frames what happens to him, {@link
 * RigBoss} moves his skeleton, and this class adds what belongs to his region.
 */
final class BossModel {
    private final RigBoss rig;
    private final Location base;
    private final int zone, mini;
    private int gesture;
    private boolean awakened;
    private final List<ItemDisplay> shadows = new ArrayList<>();

    /** @param mini 0 for the boss of the region, 1 to 3 for a mini boss (see {@link MiniMotion}) */
    BossModel(Location base, int zone, int mini) {
        this(base, zone, mini, false);
    }

    /** @param still a figure for the gallery */
    BossModel(Location base, int zone, int mini, boolean still) {
        this.base = base;
        this.zone = zone;
        this.mini = mini;
        rig = new RigBoss(base, zone, mini, still);
        if (!still) base.getWorld().playSound(base, Sound.ENTITY_WARDEN_ROAR, 1, zone == 1 ? 1.5f : .85f);
    }

    void awaken() {
        awaken(true);
    }

    void awaken(boolean playSound) {
        if (awakened || mini != 0) return;
        awakened = true;
        rig.awaken();
        if (playSound) base.getWorld().playSound(base, Sound.ENTITY_WITHER_SPAWN, .55f, 1.3f);
    }

    /** The three shadows of Nox. */
    void echoes(Location origin) {
        clearEchoes();
        if (zone != 9) return;
        for (int i = 0; i < 3; i++) {
            Location at = origin.clone().add(Hazard.orbitX(i, 3), 0, Hazard.orbitZ(i, 3));
            at.setDirection(origin.toVector().subtract(at.toVector()));
            shadows.addAll(rig.shadow(at));
        }
    }

    void clearEchoes() {
        shadows.forEach(ItemDisplay::remove);
        shadows.clear();
    }

    void transform(int elapsed, float aim) {
        if (elapsed == 0) rig.rage();
        if (elapsed >= 4) awaken();
        pose(aim, 0, 0);
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI / 12 + elapsed * .45;
            double r = elapsed < 4 ? 4 - elapsed * .8 : 1 + (elapsed - 4) * 1.3;
            base.getWorld()
                    .spawnParticle(
                            element(),
                            base.clone().add(r * Math.cos(a), .25 + elapsed * .58, r * Math.sin(a)),
                            2,
                            .1,
                            .15,
                            .1,
                            .02);
        }
    }

    void prepare(int move) {
        gesture = move;
    }

    /** The attack last prepared lands in {@code frames} frames. */
    void announce(int frames) {
        rig.attack(gesture, frames * 5);
    }

    /** The attack under way was broken off. */
    void calm() {
        clearEchoes();
        rig.calm();
    }

    /** Runs every tick, unlike everything else here: a skeleton moves smoothly between the frames. */
    void tick() {
        rig.tick();
    }

    void hit() {
        rig.hit();
    }

    /** A golden glow while the boss is open after a dodged blow: hits count for more then. */
    void expose(boolean open) {
        rig.expose(open);
    }

    /** After the blow the boss is out of breath for {@code frames} frames: the moment to strike back. */
    void recover(int frames) {
        rig.tire(frames * 5);
        base.getWorld().playSound(base, Sound.ENTITY_RAVAGER_STUNNED, .7f, zone == 1 ? 1.3f : .8f);
    }

    void remove() {
        clearEchoes();
        rig.remove();
    }

    Particle element() {
        return switch (zone) {
            case 0 -> Particle.FLAME;
            case 1 -> Particle.END_ROD;
            case 3 -> Particle.SPLASH;
            case 4 -> Particle.SPORE_BLOSSOM_AIR;
            case 5 -> Particle.FLAME;
            case 6 -> Particle.HAPPY_VILLAGER;
            case 7 -> Particle.WITCH;
            case 8 -> Particle.ELECTRIC_SPARK;
            case 9 -> Particle.REVERSE_PORTAL;
            default -> Particle.SNOWFLAKE;
        };
    }

    void walk(Location point, double distance) {
        base.setX(point.getX());
        base.setY(point.getY());
        base.setZ(point.getZ());
        rig.moveTo(base, distance);
    }

    void warp(Location point) {
        walk(point, 0);
    }

    void pose(float aim, float windup, float death) {
        rig.frame(aim, death > 0);
        if (death > 0 || windup > 0)
            base.getWorld().spawnParticle(element(), base.clone().add(0, 2, 0), death > 0 ? 30 : 6, 1.4, 1.4, 1, .05);
    }
}
