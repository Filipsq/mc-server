package pl.mchosting.server.lowisko;

import java.util.Optional;
import java.util.OptionalDouble;
import org.joml.Vector3dc;

/**
 * How a boat moves, tick by tick: it turns with some weight, glides on when nobody steers and stops at land. Only
 * numbers, so that tests can sail it anywhere. Angles are those of the game: 0 looks south, 90 west.
 */
final class Hull {

    /** Where no boat can be: ground, piers, posts. */
    interface Land {
        boolean at(int x, int z);
    }

    /** Blocks of free water below the top of the sea. */
    interface Sounding {
        int under(int x, int z);
    }

    /** Longest way between two looks at the land, less than half a block: no pier is thin enough to slip through. */
    private static final double STEP = 0.4;

    /** Distance of the places on the rim that are looked at; less than a block, so that no post fits between them. */
    private static final double RIM = 0.8;

    /** The part of a sideways slide that is left after a tick. */
    private static final double KEEL = 0.86;

    private static final double GLIDE = 0.972;
    private static final double HELD = 0.9;

    /** How much nearer to the wished speed it comes in a tick, and how much of it is left when nobody steers. */
    private static final double SPEEDS = 0.05;

    private static final double SPEEDS_AT_ONCE = 0.3;
    private static final double STOPS_AT_ONCE = 0.7;

    private final double length;
    private final double width;
    private final Land land;

    /** Places on the rim: how far ahead of the middle and how far to its right. */
    private final double[][] rim;

    private double x;
    private double z;
    private double yaw;
    private double spin;

    /** The boat's own way in blocks a tick. */
    private double vx;

    private double vz;

    /** What comes on top of it from outside, from a fish or from the current. */
    private double pullX;

    private double pullZ;

    private double bump;

    /** It starts, stops and turns at once, see {@link Trait#START}. */
    private boolean light;

    Hull(double length, double width, Land land, double x, double z, double yaw) {
        this.length = length;
        this.width = width;
        this.land = land;
        this.x = x;
        this.z = z;
        this.yaw = yaw;
        // Shorter and narrower than the picture, so that a bow touches the planks before it stops.
        double half = length / 2 - 0.15;
        double side = width / 2 - 0.1;
        int along = (int) Math.ceil(half * 2 / RIM);
        int across = (int) Math.ceil(side * 2 / RIM);
        rim = new double[(along + 1) * 2 + (across - 1) * 2 + along - 1][];
        int next = 0;
        for (int i = 0; i <= along; i++) {
            double ahead = -half + half * 2 * i / along;
            // The bow is pointed: at its end the boat is less than half as wide.
            double wide = side * Math.min(1, 0.4 + (half - ahead) / half);
            rim[next++] = new double[] {ahead, wide};
            rim[next++] = new double[] {ahead, -wide};
            if (i > 0 && i < along) {
                rim[next++] = new double[] {ahead, 0};
            }
        }
        for (int i = 1; i < across; i++) {
            double right = -side + side * 2 * i / across;
            rim[next++] = new double[] {-half, right};
            rim[next++] = new double[] {half, right * 0.4};
        }
    }

    /** The same boat at another place. */
    private Hull(Hull same, double x, double z, double yaw) {
        length = same.length;
        width = same.width;
        land = same.land;
        rim = same.rim;
        light = same.light;
        this.x = x;
        this.z = z;
        this.yaw = yaw;
    }

    /** What this boat would be at another place, where it lies still. */
    Hull elsewhere(double otherX, double otherZ, double turned) {
        return new Hull(this, otherX, otherZ, turned);
    }

    /** From now on it starts, stops and turns nearly at once. */
    void lighten() {
        light = true;
    }

    /**
     * Where the captain likes to see a fish that tows the boat.
     *
     * @param beside degrees to the right of the bow
     * @param behind blocks that he sits behind the middle of the boat
     */
    record View(double beside, double behind) {

        /** Right ahead. */
        static final View AHEAD = new View(0, 0);
    }

    /** What the captain wants in this tick. */
    record Helm(double way, double power) {

        /** Nobody steers. */
        static final Helm NONE = new Helm(Double.NaN, 0);

        /** Ahead, to where the player looks. */
        static Helm ahead(double look) {
            return new Helm(look, 1);
        }

        /** The same way, but ahead at full power whatever the captain presses. */
        Helm on() {
            return new Helm(power < 0 ? Double.NaN : way, 1);
        }

        /**
         * The keys, meant as they are for walking: ahead is where the player looks.
         *
         * @param look the yaw of the player
         * @param bow the yaw of the boat
         */
        static Helm of(boolean ahead, boolean back, boolean left, boolean right, double look, double bow) {
            int forth = (ahead ? 1 : 0) - (back ? 1 : 0);
            int side = (right ? 1 : 0) - (left ? 1 : 0);
            if (forth < 0) {
                // Backwards the stern leads, and the keys to the side turn the bow.
                return new Helm(side == 0 ? Double.NaN : bow + side * 50, -1);
            }
            if (forth == 0 && side == 0) {
                return NONE;
            }
            return new Helm(look + Math.toDegrees(Math.atan2(side, forth)), 1);
        }

        boolean steers() {
            return power != 0;
        }
    }

    /**
     * One tick.
     *
     * @param speed blocks a tick at full speed
     * @param turn degrees a tick at most
     * @param hold the line is out: the boat stops soon and stays
     */
    void sail(Helm helm, double speed, double turn, boolean hold, Optional<Edge> edge) {
        bump = 0;
        Helm wish = hold ? Helm.NONE : helm;
        double off = Double.isNaN(wish.way) ? 0 : Math.IEEEremainder(wish.way - yaw, 360);
        double wished = Math.clamp(off * 0.12, -turn, turn);
        double weight = turn / (light ? 3 : 9);
        spin += Math.clamp(wished - spin, -weight, weight);
        rotate(spin);

        double ahead = vx * aheadX() + vz * aheadZ();
        double aside = (vx * rightX() + vz * rightZ()) * KEEL;
        if (wish.power > 0) {
            // While the bow still looks elsewhere, it turns more than it sails.
            double aim = speed * (0.3 + 0.7 * Math.max(0, Math.cos(Math.toRadians(off))));
            ahead += (aim - ahead) * (light ? SPEEDS_AT_ONCE : SPEEDS);
        } else if (wish.power < 0) {
            ahead += (-speed * 0.3 - ahead) * 0.07;
        } else {
            ahead *= light ? STOPS_AT_ONCE : hold ? HELD : GLIDE;
        }
        vx = ahead * aheadX() + aside * rightX();
        vz = ahead * aheadZ() + aside * rightZ();
        pullX *= 0.9;
        pullZ *= 0.9;
        edge.ifPresent(this::turnBack);
        move(vx + pullX, vz + pullZ);
    }

    /** The soft edge: the way into it is taken away bit by bit, and at last the boat is carried back. */
    private void turnBack(Edge edge) {
        double deep = Math.min(1, edge.depth() * edge.depth());
        double into = Math.max(0, -(vx * edge.outX() + vz * edge.outZ())) * deep;
        vx += edge.outX() * into;
        vz += edge.outZ() * into;
        double drawn = Math.max(0, -(pullX * edge.outX() + pullZ * edge.outZ())) * deep;
        // Deep inside, where only a changed boat can be, it must not be thrown out like a ball.
        double carry = 0.035 * Math.pow(Math.min(1.6, edge.depth()), 2);
        pullX += edge.outX() * (drawn + carry);
        pullZ += edge.outZ() * (drawn + carry);
    }

    /**
     * A fish pulls for this tick; call it before {@link #sail}.
     *
     * @param pull blocks a tick, at the most
     */
    void tow(double toX, double toZ, double pull, View view) {
        double wayX = toX - x;
        double wayZ = toZ - z;
        double far = Math.hypot(wayX, wayZ);
        if (far < 0.5) {
            return;
        }
        // Slower on the last blocks, so that the boat does not jump over the fish.
        double fast = Math.min(pull, far * 0.08);
        // What is lost to the water in a tick comes on top.
        pullX += (wayX / far * fast - pullX) * 0.12 + pullX * 0.1;
        pullZ += (wayZ / far * fast - pullZ) * 0.12 + pullZ * 0.1;
        turn(toX, toZ, view, 4.5 * Math.min(1, pull / 0.35));
    }

    /** Only turns the boat for this tick, at most so many degrees, until the captain sees that place as he likes it. */
    void turn(double toX, double toZ, View view, double most) {
        double wayX = toX - x + aheadX() * view.behind;
        double wayZ = toZ - z + aheadZ() * view.behind;
        double off = Math.IEEEremainder(Math.toDegrees(Math.atan2(-wayX, wayZ)) - view.beside - yaw, 360);
        rotate(Math.clamp(off * 0.06, -most, most));
    }

    /** In this tick the boat is brought to a place, whatever is in the way; it still knows how fast it goes and turns. */
    void lead(double toX, double toZ, double toYaw) {
        vx = toX - x;
        vz = toZ - z;
        spin = Math.IEEEremainder(toYaw - yaw, 360);
        x = toX;
        z = toZ;
        yaw += spin;
        pullX = 0;
        pullZ = 0;
        bump = 0;
    }

    /** A push from behind, in blocks a tick. */
    void push(double by) {
        vx += aheadX() * by;
        vz += aheadZ() * by;
    }

    /** Another boat is in the way and pushes this one aside, in blocks a tick. */
    void nudge(double byX, double byZ) {
        pullX += byX;
        pullZ += byZ;
    }

    /**
     * Points the bow where the way out is free, as near to where it looks now as possible. In a bay where no way is
     * free that far, the longest one.
     */
    void faceTheSea(double far) {
        double first = yaw;
        double longest = -1;
        for (int side = 0; side < 24 && longest < far; side++) {
            double turned = first + (side % 2 == 0 ? 1 : -1) * ((side + 1) / 2) * 15;
            double way = open(turned, far);
            if (way > longest) {
                longest = way;
                yaw = turned;
            }
        }
    }

    /** How far the boat could sail straight ahead, at most {@code far}; -1 where it cannot even turn that way. */
    double open(double turned, double far) {
        double sin = Math.sin(Math.toRadians(turned));
        double cos = Math.cos(Math.toRadians(turned));
        double way = -1;
        while (way < far && stuck(x - sin * (way + 1), z + cos * (way + 1), turned) == 0) {
            way++;
        }
        return way;
    }

    private void rotate(double by) {
        if (Math.abs(by) < 1e-4) {
            return;
        }
        double turned = yaw + by;
        int now = stuck(x, z, yaw);
        int then = stuck(x, z, turned);
        if (then <= now) {
            yaw = turned;
            return;
        }
        // The stern touches the pier: turning away pushes the whole boat off it.
        double[] off = off(x, z, turned);
        for (int i = 1; i <= 4; i++) {
            double toX = x + off[0] * 0.12 * i;
            double toZ = z + off[1] * 0.12 * i;
            if (stuck(toX, toZ, turned) <= now) {
                x = toX;
                z = toZ;
                yaw = turned;
                return;
            }
        }
        spin = 0;
    }

    private void move(double wayX, double wayZ) {
        double far = Math.hypot(wayX, wayZ);
        int steps = (int) Math.ceil(far / STEP);
        int now = steps == 0 ? 0 : stuck(x, z, yaw);
        for (int i = 0; i < steps; i++) {
            double partX = wayX / steps;
            double partZ = wayZ / steps;
            if (stuck(x + partX, z + partZ, yaw) <= now) {
                x += partX;
                z += partZ;
                continue;
            }
            // Along the pier it goes on; only what went into it is lost.
            bump = Math.max(bump, far);
            if (Math.abs(partX) > 1e-6 && stuck(x + partX, z, yaw) <= now) {
                x += partX;
                wayZ = 0;
                vz = 0;
                pullZ = 0;
                vx *= 0.96;
            } else if (Math.abs(partZ) > 1e-6 && stuck(x, z + partZ, yaw) <= now) {
                z += partZ;
                wayX = 0;
                vx = 0;
                pullX = 0;
                vz *= 0.96;
            } else {
                vx = 0;
                vz = 0;
                pullX = 0;
                pullZ = 0;
                return;
            }
        }
    }

    /**
     * How many places of the rim are on land. A boat that is stuck already may do whatever does not make it worse, so
     * it always gets free.
     */
    private int stuck(double atX, double atZ, double turned) {
        double sin = Math.sin(Math.toRadians(turned));
        double cos = Math.cos(Math.toRadians(turned));
        int count = 0;
        for (double[] place : rim) {
            if (land.at((int) Math.floor(atX - sin * place[0] - cos * place[1]), (int)
                    Math.floor(atZ + cos * place[0] - sin * place[1]))) {
                count++;
            }
        }
        return count;
    }

    /** The way off the land the boat would touch there, one block long. */
    private double[] off(double atX, double atZ, double turned) {
        double sin = Math.sin(Math.toRadians(turned));
        double cos = Math.cos(Math.toRadians(turned));
        double sumX = 0;
        double sumZ = 0;
        for (double[] place : rim) {
            double dx = -sin * place[0] - cos * place[1];
            double dz = cos * place[0] - sin * place[1];
            if (land.at((int) Math.floor(atX + dx), (int) Math.floor(atZ + dz))) {
                sumX -= dx;
                sumZ -= dz;
            }
        }
        double long_ = Math.max(1e-6, Math.hypot(sumX, sumZ));
        return new double[] {sumX / long_, sumZ / long_};
    }

    /** How much free water is under the whole boat, if it were so many blocks further on its way. */
    int under(Sounding water, double further) {
        double pace = Math.max(1e-6, pace());
        double atX = x + (vx + pullX) / pace * further;
        double atZ = z + (vz + pullZ) / pace * further;
        double sin = Math.sin(Math.toRadians(yaw));
        double cos = Math.cos(Math.toRadians(yaw));
        int least = water.under((int) Math.floor(atX), (int) Math.floor(atZ));
        for (double[] place : rim) {
            least = Math.min(least, water.under((int) Math.floor(atX - sin * place[0] - cos * place[1]), (int)
                    Math.floor(atZ + cos * place[0] - sin * place[1])));
        }
        return least;
    }

    /** The middle of the front half or of the back half, whichever is nearer to a place: x and z. */
    double[] end(double placeX, double placeZ) {
        double half = (placeX - x) * aheadX() + (placeZ - z) * aheadZ() < 0 ? -length / 4 : length / 4;
        return new double[] {x + half * aheadX(), z + half * aheadZ()};
    }

    /** Whether a place on the water is below this boat, or nearer to it than so many blocks. */
    boolean over(double placeX, double placeZ, double room) {
        double wayX = placeX - x;
        double wayZ = placeZ - z;
        return Math.abs(wayX * aheadX() + wayZ * aheadZ()) < length / 2 + room
                && Math.abs(wayX * rightX() + wayZ * rightZ()) < width / 2 + room;
    }

    /** Whether there is less than so many blocks of water between this boat and another one. */
    boolean near(Hull other, double gap) {
        return !(apart(other, gap) || other.apart(this, gap));
    }

    /** Whether a line along one of the sides of this boat, so many blocks away from it, has all of the other one behind it. */
    private boolean apart(Hull other, double gap) {
        double wayX = other.x - x;
        double wayZ = other.z - z;
        double along = Math.abs(other.aheadX() * aheadX() + other.aheadZ() * aheadZ());
        double across = Math.abs(other.aheadX() * rightX() + other.aheadZ() * rightZ());
        return Math.abs(wayX * aheadX() + wayZ * aheadZ())
                        > length / 2 + gap + (other.length * along + other.width * across) / 2
                || Math.abs(wayX * rightX() + wayZ * rightZ())
                        > width / 2 + gap + (other.length * across + other.width * along) / 2;
    }

    /**
     * How far away this boat is for somebody who points at it, in blocks; nothing if they look past it.
     *
     * @param eye the place of their eyes, its height counted from the water
     * @param way where they look, one block long
     * @param top so high over the water the boat is what they point at
     */
    OptionalDouble seen(Vector3dc eye, Vector3dc way, double top) {
        double wayX = eye.x() - x;
        double wayZ = eye.z() - z;
        double[] from = {wayX * aheadX() + wayZ * aheadZ(), wayX * rightX() + wayZ * rightZ(), eye.y()};
        double[] step = {way.x() * aheadX() + way.z() * aheadZ(), way.x() * rightX() + way.z() * rightZ(), way.y()};
        double[] low = {-length / 2, -width / 2, 0};
        double[] high = {length / 2, width / 2, top};
        double in = 0;
        double out = Double.MAX_VALUE;
        for (int i = 0; i < 3; i++) {
            if (Math.abs(step[i]) < 1e-9) {
                if (from[i] < low[i] || from[i] > high[i]) {
                    return OptionalDouble.empty();
                }
                continue;
            }
            double one = (low[i] - from[i]) / step[i];
            double other = (high[i] - from[i]) / step[i];
            in = Math.max(in, Math.min(one, other));
            out = Math.min(out, Math.max(one, other));
        }
        return in <= out ? OptionalDouble.of(in) : OptionalDouble.empty();
    }

    /** Whether the whole boat is on open water. */
    boolean afloat() {
        return stuck(x, z, yaw) == 0;
    }

    double x() {
        return x;
    }

    double z() {
        return z;
    }

    double yaw() {
        return yaw;
    }

    /** Degrees it turned in this tick; to the right is more than 0. */
    double spin() {
        return spin;
    }

    /** Blocks a tick over the water, however it is moved. */
    double pace() {
        return Math.hypot(vx + pullX, vz + pullZ);
    }

    /** Blocks a tick ahead by its own; less than 0 backwards. */
    double ahead() {
        return vx * aheadX() + vz * aheadZ();
    }

    /** How hard it ran into something in this tick, in blocks a tick; 0 if it did not. */
    double bump() {
        return bump;
    }

    double aheadX() {
        return -Math.sin(Math.toRadians(yaw));
    }

    double aheadZ() {
        return Math.cos(Math.toRadians(yaw));
    }

    double rightX() {
        return -Math.cos(Math.toRadians(yaw));
    }

    double rightZ() {
        return -Math.sin(Math.toRadians(yaw));
    }
}
