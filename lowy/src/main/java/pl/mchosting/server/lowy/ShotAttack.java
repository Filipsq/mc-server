package pl.mchosting.server.lowy;

import java.util.logging.Level;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * One shot of a weapon as the hunters see it, drawn every tick: the string is pulled, the shot flies, and it strikes
 * an animal or is gone. The hunter's whole volley is one attack.
 */
final class ShotAttack {

    /** In its first tick a shot is still in the hunter's eye. They see it at the weapon: so far ahead and down. */
    private static final double HAND_AHEAD = 2.2;

    private static final double HAND_DOWN = .3;

    private final ShotShow show;
    private final ShotScreen screen;
    /** A picture that cannot be drawn must never stop the game. */
    private boolean broken;

    private int pulled;
    private int flown;
    private Vector3dc from;
    private ShotShow.Hit hit;

    ShotAttack(ShotShow show, ShotScreen screen) {
        this.show = show;
        this.screen = screen;
    }

    /** The hunter follows the shot through this camera and hears its sounds there. */
    void followed(Entity camera) {
        screen.hearAt(camera);
        show.followed();
    }

    /** A tick of pulling the string: {@code drawn} goes from 0 to 1. */
    void pull(Location hand, Vector ahead, double drawn) {
        int age = pulled++;
        Vector3d at = point(hand);
        draw(at, () -> show.draw(screen.stage(), at, way(ahead), age, drawn));
    }

    /** Draws one tick of the attack, which is around {@code at} now. */
    private void draw(Vector3dc at, Runnable frame) {
        if (broken) {
            return;
        }
        try {
            screen.look(at);
            frame.run();
            screen.sweep();
        } catch (RuntimeException failure) {
            broken = true;
            screen.clear();
            screen.logger().log(Level.SEVERE, show.getClass().getSimpleName() + " cannot be drawn", failure);
        }
    }

    /** A tick of the flight. */
    void fly(Location at, Vector velocity) {
        if (hit != null) {
            return;
        }
        Vector3d spot = point(at);
        Vector3d ahead = way(velocity);
        if (flown == 0) {
            spot.fma(HAND_AHEAD, ahead).sub(0, HAND_DOWN, 0);
            from = new Vector3d(spot);
        }
        ShotShow.Flight flight = new ShotShow.Flight(from, spot, ahead, velocity.length(), flown++);
        draw(spot, () -> show.fly(screen.stage(), flight));
    }

    /** The shot hit the animal: draws the first tick of the hit, which its hunter watches for {@code ticks}. */
    void strike(Entity animal, Location at, Vector velocity, int ticks) {
        Location feet = animal.getLocation();
        BoundingBox box = animal.getBoundingBox();
        Vector3d touch = new Vector3d(
                Math.clamp(at.getX(), box.getMinX(), box.getMaxX()),
                Math.clamp(at.getY(), box.getMinY(), box.getMaxY()),
                Math.clamp(at.getZ(), box.getMinZ(), box.getMaxZ()));
        strike(
                new ShotShow.Hit(
                        point(feet), animal.getWidth(), animal.getHeight(), touch, way(velocity), velocity.length(), 0),
                ticks);
    }

    /** The same for something that is no animal. */
    void strike(ShotShow.Hit there, int ticks) {
        hit = there;
        show.watched(ticks);
        frame(0);
    }

    /** Tick {@code age} of the hit; nothing is left after the last one. */
    void frame(int age) {
        draw(hit.middle(), () -> {
            if (age <= show.hitTicks()) {
                show.hit(screen.stage(), hit.at(age));
            }
        });
    }

    ShotShow show() {
        return show;
    }

    /** Takes away what is left of the shot, like after a miss. */
    void clear() {
        screen.clear();
    }

    private static Vector3d point(Location at) {
        return new Vector3d(at.getX(), at.getY(), at.getZ());
    }

    private static Vector3d way(Vector velocity) {
        return ShotKit.way(velocity.getX(), velocity.getY(), velocity.getZ());
    }
}
