package pl.mchosting.server.lowy;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import pl.mchosting.server.api.SteadyGlide;

/** A display entity that moves smoothly and exactly ({@link SteadyGlide}): a camera, or a caption before it. */
final class SteadyDisplay<T extends Display> {

    /** Added to an angle, or rounding could make it the step before. */
    private static final double SAFE = .01;

    final T entity;
    private final SteadyGlide glide;
    private final int since;

    /** The display rests where it is and moves steadily from the next tick on. */
    SteadyDisplay(T entity) {
        this.entity = entity;
        since = Bukkit.getCurrentTick();
        glide = new SteadyGlide(pose(entity.getLocation()));
        entity.setTeleportDuration(SteadyGlide.TICKS);
    }

    /** Where the players see it. The entity itself is ahead of it. */
    Location at() {
        SteadyGlide.Pose seen = glide.seen();
        return new Location(entity.getWorld(), seen.x(), seen.y(), seen.z(), (float) seen.yaw(), (float) seen.pitch());
    }

    /** Shows it at {@code to} in this tick. For every tick, also when it rests, or it flies on. */
    void move(Location to) {
        // The players' games must know first how long it glides.
        if (Bukkit.getCurrentTick() == since) return;
        SteadyGlide.Pose next = glide.next(pose(to));
        entity.teleport(
                new Location(entity.getWorld(), next.x(), next.y(), next.z(), (float) (next.yaw() + SAFE), (float)
                        (next.pitch() + SAFE)));
    }

    private static SteadyGlide.Pose pose(Location at) {
        return new SteadyGlide.Pose(at.getX(), at.getY(), at.getZ(), at.getYaw(), at.getPitch());
    }
}
