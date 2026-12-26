package pl.mchosting.server.kosmetyki;

import java.util.ArrayList;
import java.util.List;

/**
 * Where cosmetics go at a moment: aura particles (a ring around the feet, sparks rising no higher
 * than the waist so they never cover the view, a trail behind the back), floating ornaments, the
 * swing of capes. Offsets from the player's feet, in blocks. Plain maths, no Bukkit.
 */
final class AuraPattern {

    /** A point next to the player: x and z sideways, y up from the feet. */
    record Offset(double x, double y, double z) {}

    /** Aura particles never go higher than this over the feet: above it they cover the view. */
    static final double WAIST = 0.85;

    private AuraPattern() {}

    /**
     * Points of a ring of {@code points} particles with {@code radius}, turned by {@code tick},
     * at {@code height}; {@code rising} of them climb up to the waist over 40 ticks.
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
            out.add(new Offset(Math.cos(angle) * r, height + climb * WAIST, Math.sin(angle) * r));
        }
        return out;
    }

    /**
     * Where a small flying pet floats: beside the player's right shoulder, a bit behind, bobbing.
     * {@code yawDegrees} is the way the player looks (Minecraft yaw: 0 = south, 90 = west).
     */
    static Offset pet(double yawDegrees, long tick) {
        double yaw = Math.toRadians(yawDegrees);
        // Facing direction and its right side in Minecraft coordinates.
        double forwardX = -Math.sin(yaw);
        double forwardZ = Math.cos(yaw);
        double rightX = -forwardZ;
        double rightZ = forwardX;
        double side = 1.15;
        double back = 0.6;
        double bob = Math.sin(tick * 0.12) * 0.12;
        return new Offset(rightX * side - forwardX * back, 1.25 + bob, rightZ * side - forwardZ * back);
    }

    /**
     * Where a big flying pet (a dragon, the whale) floats: further out than a small one, so it
     * never covers the view and its wings do not reach the player. Same idea as {@link #pet}.
     */
    static Offset bigPet(double yawDegrees, long tick) {
        double yaw = Math.toRadians(yawDegrees);
        double forwardX = -Math.sin(yaw);
        double forwardZ = Math.cos(yaw);
        double side = 1.8;
        double back = 1.0;
        double bob = Math.sin(tick * 0.08) * 0.15;
        return new Offset(-forwardZ * side - forwardX * back, 1.5 + bob, forwardX * side - forwardZ * back);
    }

    /** How much of the way to where its player looks a flying pet turns in a tick. */
    private static final double PET_FOLLOW = 0.4;

    /** Which way a flying pet looks a tick later: it turns after its player until it looks the very same way. */
    static float petYaw(float yaw, float playerYaw) {
        return BodyYaw.wrap((float) (yaw + turnBetween(yaw, playerYaw) * PET_FOLLOW));
    }

    /** How far the way {@code from} one place {@code to} another goes ahead for somebody who looks along this yaw. */
    static double ahead(Offset from, Offset to, double yawDegrees) {
        double yaw = Math.toRadians(yawDegrees);
        return (to.z() - from.z()) * Math.cos(yaw) - (to.x() - from.x()) * Math.sin(yaw);
    }

    /**
     * Where a walking pet wants to be: on the ground, at the player's left and a bit behind (flying
     * pets keep to the right, so the two never meet). {@code yawDegrees} is the way the player's body faces
     * ({@link BodyYaw}).
     */
    static Offset walkTarget(double yawDegrees) {
        double yaw = Math.toRadians(yawDegrees);
        double forwardX = -Math.sin(yaw);
        double forwardZ = Math.cos(yaw);
        // Left of the way the player looks is (forwardZ, -forwardX) in Minecraft coordinates.
        return new Offset(forwardZ * 1.0 - forwardX * 0.9, 0, -forwardX * 1.0 - forwardZ * 0.9);
    }

    /** A walking pet does not move while it is this close to where it wants to be. */
    static final double PET_STOP = 0.6;

    /** Fastest a walking pet moves, in blocks per tick (a sprinting player does about 0.28). */
    static final double PET_TOP_SPEED = 0.45;

    /**
     * One tick of walking (x and z only) from {@code from} towards {@code to}: nothing while close,
     * faster the further behind it is, like a pet catching up.
     */
    static Offset walk(Offset from, Offset to) {
        double dx = to.x() - from.x();
        double dz = to.z() - from.z();
        double distance = Math.hypot(dx, dz);
        if (distance <= PET_STOP) {
            return from;
        }
        double speed = Math.min(PET_TOP_SPEED, 0.08 + (distance - PET_STOP) * 0.15);
        double step = Math.min(speed, distance - PET_STOP * 0.5);
        return new Offset(from.x() + dx / distance * step, from.y(), from.z() + dz / distance * step);
    }

    /** Minecraft yaw of looking along (dx, dz). */
    static float yaw(double dx, double dz) {
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    /**
     * Particles drifting behind the back, between the knees and the waist: {@code points} of them,
     * swirling. {@code yawDegrees} is the way the player looks.
     */
    static List<Offset> trail(double yawDegrees, long tick, int points) {
        double yaw = Math.toRadians(yawDegrees);
        double backX = Math.sin(yaw);
        double backZ = -Math.cos(yaw);
        List<Offset> out = new ArrayList<>(points);
        for (int i = 0; i < points; i++) {
            double phase = tick * 0.15 + i * 2.1;
            double distance = 0.45 + 0.25 * ((tick + i * 7) % 20) / 20.0;
            double side = Math.sin(phase) * 0.3;
            double y = 0.3 + (Math.sin(phase * 0.7) * 0.5 + 0.5) * (WAIST - 0.3);
            out.add(new Offset(backX * distance - backZ * side, y, backZ * distance + backX * side));
        }
        return out;
    }

    /** Where an ornament hovers over the head (the halo): a little bobbing. */
    static Offset hover(long tick, boolean sneaking) {
        return new Offset(0, (sneaking ? 1.96 : 2.26) + Math.sin(tick * 0.1) * 0.06, 0);
    }

    /**
     * Where a floating ornament circles around the head. Its way is tilted like that of a moon: low behind the head, high
     * and close before the eyes, so that it stays out of the view of a player who looks ahead.
     *
     * @param yaw which way the player faces, degrees
     */
    static Offset orbit(long tick, boolean sneaking, double yaw) {
        double angle = tick * 0.05;
        double before = Math.cos(angle);
        double y = (sneaking ? 2.2 : 2.5) + before * 0.25 + Math.sin(tick * 0.13) * 0.06;
        double away = 0.6 - before * 0.15;
        double way = angle + Math.toRadians(yaw);
        return new Offset(-Math.sin(way) * away, y, Math.cos(way) * away);
    }

    /**
     * One step of following: {@code factor} of the way from {@code from} to {@code to}, so a thing
     * flies after its player with a delay instead of being glued to them.
     */
    static Offset towards(Offset from, Offset to, double factor) {
        return new Offset(
                from.x() + (to.x() - from.x()) * factor,
                from.y() + (to.y() - from.y()) * factor,
                from.z() + (to.z() - from.z()) * factor);
    }

    /**
     * How far a cape swings backwards, in radians: hanging almost straight at rest, flying back
     * the faster the player moves ({@code speed} in blocks per tick), with a soft flutter, and
     * further back when sneaking (the player leans forward). {@code rising} is the player's
     * speed upwards in blocks per tick (negative while falling).
     */
    static double capeSwing(double speed, long tick, boolean sneaking, double rising) {
        double fast = Math.min(1.0, speed / 0.4);
        double flutter = Math.sin(tick * (0.15 + 0.12 * fast)) * (0.03 + 0.12 * fast);
        // Falling lifts the cape, jumping up presses it to the back.
        double lift = Math.max(-0.06, Math.min(0.8, -rising * 1.4));
        return Math.max(0.02, 0.08 + 1.0 * fast + flutter + lift + (sneaking ? 0.45 : 0));
    }

    /** Little sideways sway of a cape, in radians. */
    static double capeSway(double speed, long tick) {
        return Math.sin(tick * 0.09) * (0.02 + Math.min(0.08, speed * 0.25));
    }

    /** How many ticks ahead a turning player's cape is turned, to make up for the delay. */
    static final double CAPE_YAW_LEAD = 1.5;

    /** The furthest it is turned ahead, in degrees: a player who stops would see it swing past their back and return. */
    static final double CAPE_YAW_AHEAD = 8;

    /** Angle from {@code from} to {@code to} in degrees, between -180 and 180. */
    static double turnBetween(double from, double to) {
        double d = (to - from) % 360;
        if (d > 180) {
            d -= 360;
        } else if (d < -180) {
            d += 360;
        }
        return d;
    }

    /**
     * Which way a riding cape faces: like the body ({@link BodyYaw}), turned a little ahead by
     * how fast the body turns, because the cape's turn reaches the game a moment late.
     */
    static float capeYaw(double body, double bodySpeed) {
        return (float) (body + Math.clamp(bodySpeed * CAPE_YAW_LEAD, -CAPE_YAW_AHEAD, CAPE_YAW_AHEAD));
    }

    /**
     * Hide only for the wearer when looking well down (the cape would cross their view) or far
     * across the shoulder. Hysteresis avoids flicker. The body is kept within 50 degrees of the
     * head ({@link BodyYaw}), so just looking around while standing must not reach the turn limit:
     * it did when the limit was 50, and the cape blinked.
     */
    static boolean hideCape(boolean hidden, double pitch, double turn) {
        return pitch >= (hidden ? 32 : 40) || Math.abs(turn) >= (hidden ? 60 : 75);
    }

    /**
     * Whether the wearer looks down so far that something of their backpack could come into view, sooner when the head is
     * turned away from the body. They see a copy then that leaves out whatever faces their eyes.
     */
    static boolean nearPack(boolean near, double pitch, double turn) {
        return pitch >= (near ? 42 : 47) - 0.4 * Math.abs(turn);
    }

    /**
     * Like {@link #hideCape}, but for a backpack in one piece: it is short and sits high on the back, so in
     * first person it only comes into view when looking almost straight down.
     */
    static boolean hidePack(boolean hidden, double pitch, double turn) {
        return pitch >= (hidden ? 68 : 75) || Math.abs(turn) >= (hidden ? 60 : 75);
    }

    /**
     * Whether the wearer's 3D boots are hidden from them: they come into view when looking down, sooner when the head is
     * turned away from the body. The painted ones stay.
     */
    static boolean hideBoots(boolean hidden, double pitch, double turn) {
        return pitch >= (hidden ? 23 : 28) - 0.2 * Math.abs(turn);
    }

    /** Extra distance behind the back while turning fast, so the cape's sides stay out of view. */
    static double capeTurnGap(double turnSpeed) {
        return Math.min(0.045, Math.abs(turnSpeed) * 0.002);
    }
}
