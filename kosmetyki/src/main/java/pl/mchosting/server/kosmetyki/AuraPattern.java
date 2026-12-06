package pl.mchosting.server.kosmetyki;

import java.util.ArrayList;
import java.util.List;

/**
 * Where the particles of an aura go at a moment: a ring around the feet that slowly turns, and a
 * few sparks rising along it. Offsets from the player's feet, in blocks. Plain maths, no Bukkit.
 */
final class AuraPattern {

    /** A point next to the player: x and z sideways, y up from the feet. */
    record Offset(double x, double y, double z) {}

    private AuraPattern() {}

    /**
     * Points of a ring of {@code points} particles with {@code radius}, turned by {@code tick},
     * at {@code height}; {@code rising} of them climb up to two blocks over 40 ticks.
     */
    static List<Offset> ring(long tick, int points, double radius, double height, int rising) {
        List<Offset> out = new ArrayList<>(points + rising);
        double turn = tick * 0.08;
        for (int i = 0; i < points; i++) {
            double angle = turn + 2 * Math.PI * i / points;
            out.add(new Offset(Math.cos(angle) * radius, height, Math.sin(angle) * radius));
        }
        for (int i = 0; i < rising; i++) {
            double angle = -turn * 1.5 + 2 * Math.PI * i / rising;
            double climb = ((tick + i * (40.0 / rising)) % 40) / 40.0;
            double r = radius * (1 - climb * 0.4);
            out.add(new Offset(Math.cos(angle) * r, height + climb * 2.0, Math.sin(angle) * r));
        }
        return out;
    }

    /**
     * Where a pet floats: beside the player's shoulder, a bit behind, bobbing up and down.
     * {@code yawDegrees} is the way the player looks (Minecraft yaw: 0 = south, 90 = west).
     */
    static Offset pet(double yawDegrees, long tick) {
        double yaw = Math.toRadians(yawDegrees);
        // Facing direction and its right side in Minecraft coordinates.
        double forwardX = -Math.sin(yaw);
        double forwardZ = Math.cos(yaw);
        double rightX = -forwardZ;
        double rightZ = forwardX;
        double side = 0.9;
        double back = 0.6;
        double bob = Math.sin(tick * 0.12) * 0.12;
        return new Offset(rightX * side - forwardX * back, 1.1 + bob, rightZ * side - forwardZ * back);
    }
}
