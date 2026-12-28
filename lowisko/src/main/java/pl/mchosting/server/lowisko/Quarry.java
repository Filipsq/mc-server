package pl.mchosting.server.lowisko;

import java.util.function.DoubleBinaryOperator;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.util.Vector;

/**
 * The fish on the line in a {@link Tussle}, seen by everybody, but only as a {@link Shade} until it is out of the water: it runs,
 * dives, rushes up, pulls and shakes its head as the fight asks for it, and always the other way than the angler has to pull.
 */
final class Quarry {

    /** The shadow is moved this often; the player's game draws what is between and takes a little longer for it. */
    private static final int BEAT = 2;

    private static final int SMOOTH = 3;

    /** Blocks that a run goes to the side. */
    private static final double RUN = 2.7;

    /** How deep a fish swims with all its strength and with none, how deep it dives, and where it turns when it rushes up. */
    private static final double FRESH = 1.7;

    private static final double TIRED = 0.8;
    private static final double DIVE = 3.4;
    private static final double TOP = 0.05;

    /** Everything that is nearer to the top than this whirls up the water. */
    private static final double STIRS = 0.55;

    /** How far it turns away from the angler when it swims to and fro: so one sees its side. */
    private static final double SIDEWAYS = 1.15;

    /** Ticks from the deep to the top and back. */
    private static final int RUSH = 28;

    /** Blocks away from the angler where it is fought, if there is water. */
    private static final double FAR = 6;

    private static final double NEAR = 3.5;

    /** Blocks that stay free between the angler and the mouth of a large fish. */
    private static final double APART = 1.8;

    private final World world;
    private final Shade shade;

    /** Blocks from its middle to its mouth. */
    private final double reach;

    private final boolean spins;

    /** The place under the angler's hands, the way to the fish and the way to the right. */
    private final Vector home;

    private final Vector ahead;
    private final Vector right;

    /** Blocks from the angler to where the fight is, and to where the fish can be pulled at most. */
    private final double away;

    private final double nearest;

    /** How far there is water to the left and to the right of it. */
    private final double leftRoom;

    private final double rightRoom;

    private double side;
    private double far;
    private double deep = TIRED;
    private double sideSpeed;
    private double farSpeed;
    private double deepSpeed;
    private double heading;
    private double nose;
    private double roll;
    private double wild = 0.3;
    private double beat;
    private int ticks;
    private boolean under = true;

    /**
     * @param angler between the feet of the angler
     * @param water where the float lies
     * @param ahead the way from the angler to the float, one block long and flat
     * @param depth how deep the water is at a place
     */
    Quarry(LowiskoPlugin game, Fish fish, Location angler, Location water, Vector ahead, DoubleBinaryOperator depth) {
        this.world = angler.getWorld();
        this.reach = Shade.reach(fish);
        this.spins = fish.species().spins();
        this.nearest = APART + reach / 0.8;
        this.home = angler.toVector();
        this.ahead = ahead;
        this.right = new Vector(-ahead.getZ(), 0, ahead.getX());
        double flat = Math.hypot(water.getX() - angler.getX(), water.getZ() - angler.getZ());
        this.far = Math.min(flat, FAR + 4);
        this.away = stage(depth);
        this.leftRoom = room(depth, -1);
        this.rightRoom = room(depth, 1);
        this.heading = angler() + SIDEWAYS;
        this.shade = new Shade(game, world, fish, x(0, far), z(0, far), ahead, SMOOTH);
    }

    /** The farthest good place for the fight: near enough to be seen well, and with water under it. */
    private double stage(DoubleBinaryOperator depth) {
        for (double way = FAR; way >= NEAR; way -= 0.5) {
            if (depth.applyAsDouble(x(0, way), z(0, way)) >= 1
                    && depth.applyAsDouble(x(0, way + 1.5), z(0, way + 1.5)) >= 1) {
                return way;
            }
        }
        return Math.clamp(far, NEAR, FAR);
    }

    private double room(DoubleBinaryOperator depth, int way) {
        double free = 0;
        while (free < RUN && depth.applyAsDouble(x(way * (free + 0.6), away), z(way * (free + 0.6), away)) >= 1) {
            free += 0.3;
        }
        return Math.min(RUN, free);
    }

    private double x(double side, double far) {
        return home.getX() + ahead.getX() * far + right.getX() * side;
    }

    private double z(double side, double far) {
        return home.getZ() + ahead.getZ() * far + right.getZ() * side;
    }

    /** The way that somebody at its place would have to look to see the angler. */
    private double angler() {
        return Math.atan2(ahead.getX(), -ahead.getZ());
    }

    /** Blocks from the angler to where the fight is. */
    double away() {
        return away;
    }

    /** The middle of its shadow on the water. */
    Location place() {
        return new Location(world, x(side, far), Shade.WATER, z(side, far));
    }

    /** Where the line holds it, deep in the water. */
    Location mouth() {
        double flat = Math.cos(nose) * reach;
        return place().add(-Math.sin(heading) * flat, Math.sin(nose) * reach - deep, Math.cos(heading) * flat);
    }

    /** One tick after the one of the fight. */
    void tick(Tussle fight) {
        ticks++;
        double calm = TIRED + (FRESH - TIRED) * fight.strength();
        double goalSide = Math.sin(ticks * 0.07) * 0.9;
        double goalFar = away * (0.8 + 0.2 * fight.strength()) + Math.sin(ticks * 0.11) * 0.3;
        double goalDeep = calm + Math.sin(ticks * 0.09) * 0.15;
        double pull = 0.05;
        double goalNose = 0;
        double goalRoll = 0;
        double goalWild = 0.35;
        // The angler holds its mouth, and it swims to and fro in front of them.
        double looks = angler() + SIDEWAYS * way();
        boolean asks = fight.phase() == Tussle.Phase.ASKS;
        boolean answers = fight.phase() == Tussle.Phase.ANSWERS;
        boolean missed = answers && fight.grade() == Tussle.Grade.MISSED;
        int since = fight.since();
        if (asks || answers) {
            Order order = fight.order();
            switch (order) {
                case LEFT, RIGHT -> {
                    int way = -order.x;
                    double room = way > 0 ? rightRoom : leftRoom;
                    goalSide = asks || missed ? way * room : -way * 0.8;
                    goalDeep = asks ? calm : calm * 0.75;
                    pull = answers && !missed ? 0.16 : 0.075;
                    goalRoll = way * (asks ? 0.3 : -0.25);
                    goalWild = 1;
                    // It looks where it runs.
                    looks = asks || missed ? Math.atan2(-right.getX() * way, right.getZ() * way) : looks;
                }
                case UP -> {
                    goalSide = side * 0.9;
                    goalDeep = asks || missed ? DIVE : calm * 0.6;
                    goalNose = asks ? (since < 14 ? -0.8 : -0.4) : 0.4;
                    pull = asks ? 0.06 : 0.14;
                    goalWild = 0.8;
                    looks = asks || missed ? angler() + Math.PI * 0.75 : looks;
                }
                case DOWN -> {
                    goalSide = side * 0.95;
                    if (asks && since <= RUSH) {
                        // Up like an arrow, and right below the top it turns.
                        double way = Math.sin(Math.PI * since / RUSH);
                        deep += (calm + (TOP - calm) * way - deep) * 0.5;
                        deepSpeed = 0;
                        goalDeep = deep;
                        goalNose = 0.7 * Math.cos(Math.PI * since / RUSH);
                        goalRoll = Math.sin(since * 0.75) * 0.5;
                        goalWild = 1.2;
                    }
                    looks = angler() + Math.PI / 2;
                }
                case HOLD -> {
                    double much = fight.gauge();
                    goalFar += asks ? 2 * much : missed ? 1.8 : -1.8;
                    goalSide = Math.sin(ticks * 0.9) * 0.22 * (0.4 + much);
                    goalDeep = asks ? calm + 0.5 * much : missed ? calm : calm * 0.55;
                    goalRoll = Math.sin(ticks * 1.1) * 0.3 * much;
                    goalWild = 0.7 + much * 0.6;
                    pull = asks ? 0.09 : 0.15;
                    looks = asks || missed ? angler() + Math.PI * 0.75 : looks;
                }
                case STRIKE -> {
                    goalSide = side * 0.9;
                    goalDeep = 0.4;
                    goalRoll = Math.sin(ticks * 0.9) * 0.5;
                    goalWild = 1.2;
                    looks += Math.sin(ticks * 0.8) * 0.55;
                }
                case REEL -> {
                    goalSide = side * 0.9;
                    goalFar -= 1.8 * fight.turns() / Tussle.TURNS;
                    goalDeep = calm - 0.45 * fight.turns() / Tussle.TURNS;
                    goalWild = 0.12;
                }
            }
            if (missed) {
                goalFar += 0.9;
            }
        }
        glide(goalSide, Math.max(goalFar, Math.min(nearest, away)), goalDeep, pull);
        heading += Lens.turn((float) Math.toDegrees(heading), (float) Math.toDegrees(looks)) * Math.PI / 180 * 0.22;
        nose += (goalNose - nose) * 0.24;
        roll += (goalRoll - roll) * 0.28;
        wild += (goalWild - wild) * 0.2;
        swims();
    }

    /** One tick after a fight that the angler has lost: it swims away for good, down into the deep. */
    void flees() {
        ticks++;
        farSpeed = Math.min(0.42, Math.max(0, farSpeed) + 0.03);
        far += farSpeed;
        side += sideSpeed;
        sideSpeed *= 0.9;
        deepSpeed = (deepSpeed + (DIVE - deep) * 0.04) * 0.8;
        deep += deepSpeed;
        double away = Math.toDegrees(angler() + Math.PI);
        heading += Lens.turn((float) Math.toDegrees(heading), (float) away) * Math.PI / 180 * 0.3;
        nose += (-0.5 - nose) * 0.24;
        roll *= 0.8;
        wild = 1;
        swims();
    }

    private void swims() {
        beat += 0.25 + wild * 0.75;
        stirs();
        if (ticks % BEAT == 0) {
            double wag = spins ? beat * 0.6 : Math.sin(beat) * (0.25 + 0.35 * wild);
            shade.pose(x(side, far), z(side, far), deep, heading, nose, roll, wag);
        }
    }

    /** To which side it swims: 1 or -1, and what is between while it turns around. */
    private double way() {
        return Math.clamp(Math.cos(ticks * 0.07) * -3, -1, 1);
    }

    private void glide(double goalSide, double goalFar, double goalDeep, double pull) {
        sideSpeed = (sideSpeed + (goalSide - side) * pull) * 0.72;
        farSpeed = (farSpeed + (goalFar - far) * pull) * 0.72;
        deepSpeed = (deepSpeed + (goalDeep - deep) * 0.09) * 0.72;
        side += sideSpeed;
        far += farSpeed;
        deep = Math.max(TOP, deep + deepSpeed);
    }

    /** What it does to the water above it. */
    private void stirs() {
        Location at = place();
        at.setY(Shade.WATER + 0.06);
        boolean deeper = deep > STIRS;
        if (deeper != under) {
            under = deeper;
            if (!deeper) {
                world.spawnParticle(Particle.SPLASH, at, 60, 0.45, 0.1, 0.45, 0.2);
                world.spawnParticle(Particle.BUBBLE_POP, at, 14, 0.4, 0.05, 0.4, 0.02);
                Sounds.rushes(at);
            }
        }
        double speed = Math.hypot(sideSpeed, farSpeed);
        if (!deeper && ticks % 2 == 0) {
            world.spawnParticle(Particle.SPLASH, at, 10 + (int) (speed * 40), 0.4, 0.05, 0.4, 0.1);
        }
        if (ticks % 2 == 0 && (speed > 0.09 || wild > 0.9)) {
            world.spawnParticle(Particle.FISHING, at, 3, 0.35, 0, 0.35, 0.02);
        }
        if (ticks % 3 == 0) {
            world.spawnParticle(Particle.BUBBLE_POP, at, 2, 0.35, 0.02, 0.35, 0.01);
        }
    }

    void remove() {
        shade.remove();
    }
}
