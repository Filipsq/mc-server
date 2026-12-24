package pl.mchosting.server.legendy;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.ItemDisplay;
import pl.mchosting.server.api.SteadyGlide;
import pl.mchosting.server.api.SteadyGlide.Pose;

/** An invisible entity to look through that moves smoothly and exactly ({@link SteadyGlide}). */
final class SteadyCamera {
    /** Added to an angle, or rounding could make it the step before. */
    private static final double SAFE = .01;

    final ItemDisplay entity;
    private final Location middle;
    private final SteadyGlide glide;
    private final int since = Bukkit.getCurrentTick();

    /** @param middle the place from which all its poses are counted */
    SteadyCamera(Location middle, Pose at) {
        this.middle = middle;
        glide = new SteadyGlide(at);
        entity = middle.getWorld().spawn(place(at), ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setVisibleByDefault(false);
            e.addScoreboardTag(Showcase.TAG);
            e.setTeleportDuration(SteadyGlide.TICKS);
        });
    }

    /** Shows the world from {@code to} in this tick. For every tick, also when it rests, or it flies on. */
    void move(Pose to) {
        // The players' games must know first how long it glides.
        if (Bukkit.getCurrentTick() != since) entity.teleport(place(glide.next(to)));
    }

    private Location place(Pose at) {
        return middle.clone().add(at.x(), at.y(), at.z()).setRotation((float) (at.yaw() + SAFE), (float)
                (at.pitch() + SAFE));
    }
}
