package pl.mchosting.server.legendy.combat;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Decides which enemies an attack reaches. Enemies are upright cylinders: a foot position, a radius and a height.
 * Melee shapes ignore height differences (looking up or down still hits what stands in front of the player).
 */
public final class Targeting {
    /** How close a pull brings an enemy: to the middle of the attack, and to the eyes of the one who pulls. */
    static final double HUDDLE = 0.8, ELBOW_ROOM = 2.2;
    /** How far what an enemy wears and holds sticks out of its body. */
    private static final double SKIN = .1;

    private Targeting() {}

    /** An enemy as the rules see it. */
    public record Body(Vec feet, double radius, double height) {
        Vec middle() {
            return feet.add(new Vec(0, height / 2, 0));
        }

        /** Whether a point is inside it, where nobody would see what is there. */
        public boolean holds(Vec at) {
            Vec from = at.sub(feet);
            return from.flat().length() < radius + SKIN && from.y() > -SKIN && from.y() < height;
        }

        /** How far something inside it has to go the level way {@code way} to be clearly out of it. */
        public double out(Vec at, Vec way) {
            Vec from = at.sub(feet).flat();
            double along = from.dot(way.unit()), reach = radius + 2 * SKIN;
            return Math.sqrt(Math.max(0, reach * reach - from.dot(from) + along * along)) - along;
        }
    }

    /**
     * Who weapons can hit at all: in a fight the wave, or the boss when there is no wave; outside of fights the dummy.
     *
     * @param wave the enemies of the wave that have come out already, or null when the room has no wave
     * @param boss the boss of the room, or null when there is none
     */
    public static <E> List<E> targets(boolean fight, List<E> wave, E boss, E dummy) {
        if (!fight) return List.of(dummy);
        if (wave != null) return wave;
        return boss == null ? List.of() : List.of(boss);
    }

    /** Nudge a near miss toward the cylinder. Never redirect a shot already on target. */
    public static Vec assist(Vec start, Vec look, double range, double radius, List<Body> bodies) {
        Vec dir = look.unit();
        if (!sweep(start, start.add(dir.mul(range)), radius, bodies).isEmpty()) return dir;
        Vec result = dir;
        double best = Math.cos(Math.toRadians(7));
        for (Body body : bodies) {
            Vec delta = body.middle().sub(start);
            double distance = delta.length();
            if (distance > range + body.radius()) continue;
            Vec toward = delta.unit();
            double score = toward.dot(dir);
            if (score > best) {
                best = score;
                result = dir.add(toward).unit();
            }
        }
        return result;
    }

    /** Indexes of enemies inside a cone of {@code angle} degrees in front of {@code origin}, nearest first. */
    public static List<Integer> cone(Vec origin, Vec facing, double range, double angle, List<Body> bodies) {
        Vec forward = facing.flat().unit();
        double half = Math.toRadians(angle / 2);
        List<Integer> found = new ArrayList<>();
        for (int i = 0; i < bodies.size(); i++) {
            Body body = bodies.get(i);
            Vec to = body.feet().sub(origin).flat();
            double distance = to.length();
            if (distance > range + body.radius()) continue;
            // An enemy standing on top of the player is always in reach.
            if (distance <= body.radius() + 0.4) {
                found.add(i);
                continue;
            }
            // Count a shoulder crossing the edge, but never extend the reach behind the player.
            double margin = Math.asin(Math.min(1, body.radius() / distance));
            if (to.unit().dot(forward) >= Math.cos(Math.min(Math.PI, half + margin))) found.add(i);
        }
        found.sort(Comparator.comparingDouble(
                i -> bodies.get(i).feet().sub(origin).flat().length()));
        return found;
    }

    /** Indexes of enemies within {@code width / 2} of the ground line from {@code origin}, nearest first. */
    public static List<Integer> line(Vec origin, Vec facing, double range, double width, List<Body> bodies) {
        Vec forward = facing.flat().unit();
        List<Integer> found = new ArrayList<>();
        for (int i = 0; i < bodies.size(); i++) {
            Body body = bodies.get(i);
            Vec to = body.feet().sub(origin).flat();
            double along = to.dot(forward);
            if (along < -body.radius() || along > range + body.radius()) continue;
            double side = to.sub(forward.mul(along)).length();
            if (side <= width / 2 + body.radius()) found.add(i);
        }
        found.sort(Comparator.comparingDouble(
                i -> bodies.get(i).feet().sub(origin).flat().dot(forward)));
        return found;
    }

    /** Indexes of enemies whose body touches a ground circle, nearest to its centre first. */
    public static List<Integer> circle(Vec center, double radius, List<Body> bodies) {
        List<Integer> found = new ArrayList<>();
        for (int i = 0; i < bodies.size(); i++) {
            Body body = bodies.get(i);
            if (body.feet().sub(center).flat().length() <= radius + body.radius()) found.add(i);
        }
        found.sort(Comparator.comparingDouble(
                i -> bodies.get(i).feet().sub(center).flat().length()));
        return found;
    }

    /**
     * Indexes of enemies a projectile of {@code radius} touches while flying from {@code from} to {@code to},
     * in the order it meets them.
     */
    public static List<Integer> sweep(Vec from, Vec to, double radius, List<Body> bodies) {
        Vec path = to.sub(from);
        double length = path.length();
        Vec dir = path.unit();
        List<Integer> found = new ArrayList<>();
        List<Double> order = new ArrayList<>();
        for (int i = 0; i < bodies.size(); i++) {
            Body body = bodies.get(i);
            Vec rel = body.middle().sub(from);
            double along = Math.clamp(rel.dot(dir), 0, length);
            Vec gap = rel.sub(dir.mul(along));
            double flat = Math.hypot(gap.x(), gap.z());
            double vertical = Math.max(0, Math.abs(gap.y()) - body.height() / 2);
            if (Math.hypot(Math.max(0, flat - body.radius()), vertical) <= radius) {
                found.add(i);
                order.add(along);
            }
        }
        List<Integer> sorted = new ArrayList<>(found);
        sorted.sort(Comparator.comparingDouble(i -> order.get(found.indexOf(i))));
        return sorted;
    }

    /**
     * The enemy the player is aiming at: the one closest to the crosshair inside {@code range}, or -1. An enemy
     * only counts when it is within {@code tolerance} degrees of the view direction.
     */
    public static int aimed(Vec eye, Vec look, double range, double tolerance, List<Body> bodies) {
        Vec dir = look.unit();
        double best = Math.cos(Math.toRadians(tolerance));
        int found = -1;
        for (int i = 0; i < bodies.size(); i++) {
            Body body = bodies.get(i);
            Vec to = body.middle().sub(eye);
            double distance = to.length();
            if (distance > range + body.radius()) continue;
            double score = distance < 0.5 ? 1 : to.unit().dot(dir) + body.radius() / Math.max(1, distance) * 0.3;
            if (score > best) {
                best = score;
                found = i;
            }
        }
        return found;
    }

    /**
     * Lightning chain: starting from enemy {@code first}, jumps up to {@code jumps} times to the nearest enemy
     * within {@code reach} that was not hit yet. Returns the enemies in the order they are struck.
     */
    public static List<Integer> chain(int first, int jumps, double reach, List<Body> bodies) {
        List<Integer> hit = new ArrayList<>();
        if (first < 0 || first >= bodies.size()) return hit;
        hit.add(first);
        int at = first;
        for (int j = 0; j < jumps; j++) {
            int next = -1;
            double best = reach;
            for (int i = 0; i < bodies.size(); i++) {
                if (hit.contains(i)) continue;
                double d = bodies.get(i).feet().sub(bodies.get(at).feet()).length();
                if (d <= best) {
                    best = d;
                    next = i;
                }
            }
            if (next < 0) break;
            hit.add(next);
            at = next;
        }
        return hit;
    }

    /**
     * How far a pull moves an enemy towards the middle of the attack. It stops at arm's length from the player, about
     * where enemies stop on their own: any closer it would stand in the player's eyes and hide the whole attack.
     */
    public static double drawn(Vec at, Vec middle, Vec player, double pull) {
        Vec way = middle.sub(at).flat();
        double distance = Math.min(pull, Math.max(0, way.length() - HUDDLE));
        Vec from = at.sub(player).flat();
        double closing = -from.dot(way.unit()), room = Math.min(ELBOW_ROOM, from.length());
        if (closing <= 0) return distance;
        double past = closing * closing - from.dot(from) + room * room;
        return past <= 0 ? distance : Math.min(distance, Math.max(0, closing - Math.sqrt(past)));
    }
}
