package pl.mchosting.server.lowisko;

import java.util.function.DoubleBinaryOperator;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;
import org.joml.Matrix4f;

/**
 * The fish on the line in a {@link Tussle}, seen by everybody: it runs, dives, leaps, pulls and shakes its head as the fight asks
 * for it, and always the other way than the angler has to pull.
 */
final class Quarry {

    /** The model is moved this often; the player's game draws what is between and takes a little longer for it. */
    private static final int BEAT = 2;

    private static final int SMOOTH = 3;

    /** Blocks that a run goes to the side, that a dive goes down and that a leap goes up. */
    private static final double RUN = 2.7;

    private static final double DIVE = 1.7;
    private static final double LEAP = 2.5;

    /** How far it turns away from the angler when it swims to and fro: so one sees its side. */
    private static final double SIDEWAYS = 1.15;

    /** Ticks of a leap from the water to the water. */
    private static final int FLIGHT = 28;

    /** Where a fish swims below the top of the water. */
    private static final double SWIMS = -0.08;

    /** Blocks away from the angler where it is fought, if there is water. */
    private static final double FAR = 6;

    private static final double NEAR = 3.5;

    /** It is seen from farther away than in the hand, and should still look like something; a monster does so anyway. */
    private static final double BIGGER = 1.6;

    /** Blocks that stay free between the angler and the mouth of a large fish. */
    private static final double APART = 1.8;

    private final World world;
    private final Fish fish;
    private final ItemDisplay body;
    private final ItemDisplay tail;
    private final float size;

    /** The place under the angler's hands, the way to the fish and the way to the right. */
    private final Vector home;

    private final Vector ahead;
    private final Vector right;
    private final double top;

    /** Blocks from the angler to where the fight is, and to where the fish can be pulled at most. */
    private final double away;

    private final double nearest;

    /** How far there is water to the left and to the right of it. */
    private final double leftRoom;

    private final double rightRoom;

    private double side;
    private double far;
    private double high = SWIMS;
    private double sideSpeed;
    private double farSpeed;
    private double highSpeed;
    private double heading;
    private double nose;
    private double roll;
    private double wild = 0.3;
    private double beat;
    private int ticks;
    private boolean wet = true;
    private int free;

    /**
     * @param angler between the feet of the angler
     * @param water where the float lies, at the top of the water
     * @param ahead the way from the angler to the float, one block long and flat
     * @param depth how deep the water is at a place
     */
    Quarry(Plugin plugin, Fish fish, Location angler, Location water, Vector ahead, DoubleBinaryOperator depth) {
        this.world = angler.getWorld();
        this.fish = fish;
        this.size = (float) (fish.size() * BIGGER / Math.sqrt(Math.max(1, fish.size())));
        this.nearest = APART + FishSize.of(fish.species().id()).ahead() * size;
        this.home = angler.toVector();
        this.ahead = ahead;
        this.right = new Vector(-ahead.getZ(), 0, ahead.getX());
        this.top = water.getY();
        double flat = Math.hypot(water.getX() - angler.getX(), water.getZ() - angler.getZ());
        this.far = Math.min(flat, FAR + 4);
        this.away = stage(depth);
        this.leftRoom = room(depth, -1);
        this.rightRoom = room(depth, 1);
        this.body = part(plugin, "cialo");
        this.tail = part(plugin, "ogon");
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

    private ItemDisplay part(Plugin plugin, String name) {
        ItemStack item = new ItemStack(Material.COD);
        if (plugin.getServer().isResourcePackRequired()) {
            item.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", fish.model(name))));
        }
        return world.spawn(place(), ItemDisplay.class, display -> {
            display.setPersistent(false);
            display.setItemStack(item);
            display.setBrightness(new Display.Brightness(15, 15));
            display.setGlowing(true);
            display.setGlowColorOverride(Color.fromRGB(fish.species().rarity.colour));
            display.setTeleportDuration(SMOOTH);
            display.setInterpolationDuration(SMOOTH);
            display.setTransformationMatrix(new Matrix4f().scale(0.05f));
        });
    }

    /** Blocks from the angler to where the fight is. */
    double away() {
        return away;
    }

    /** The middle of the fish. */
    Location place() {
        return new Location(world, x(side, far), top + high, z(side, far));
    }

    /** Where the line holds it. */
    Location mouth() {
        double reach = fish.model("cialo").isEmpty()
                ? 0
                : FishSize.of(fish.species().id()).ahead() * size * 0.8;
        double flat = Math.cos(nose) * reach;
        return place().add(-Math.sin(heading) * flat, Math.sin(nose) * reach, Math.cos(heading) * flat);
    }

    /** Whether it is in the air. */
    boolean flies() {
        return high > 0.25;
    }

    /** One tick after the one of the fight. */
    void tick(Tussle fight) {
        ticks++;
        double goalSide = Math.sin(ticks * 0.07) * 0.9;
        double goalFar = away * (0.8 + 0.2 * fight.strength()) + Math.sin(ticks * 0.11) * 0.3;
        double goalHigh = SWIMS;
        double pull = 0.05;
        double goalNose = 0;
        double goalRoll = 0;
        double goalWild = 0.35;
        // The angler holds its mouth, and it swims to and fro in front of them.
        double angler = Math.atan2(ahead.getX(), -ahead.getZ());
        double looks = angler + SIDEWAYS * way();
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
                    goalHigh = asks ? -0.12 : 0.05;
                    pull = answers && !missed ? 0.16 : 0.075;
                    goalRoll = way * (asks ? 0.5 : -0.4);
                    goalWild = 1;
                    // It looks where it runs.
                    looks = asks || missed ? Math.atan2(-right.getX() * way, right.getZ() * way) : looks;
                }
                case UP -> {
                    goalSide = side * 0.9;
                    goalHigh = asks || missed ? -DIVE : 0.1;
                    goalNose = asks ? (since < 14 ? -1.05 : -0.5) : 0.5;
                    pull = asks ? 0.06 : 0.14;
                    goalWild = 0.8;
                    looks = asks || missed ? angler + Math.PI : looks;
                }
                case DOWN -> {
                    goalSide = side * 0.95;
                    if (asks && since <= FLIGHT) {
                        double way = since / (double) FLIGHT;
                        high = SWIMS + LEAP * 4 * way * (1 - way);
                        highSpeed = 0;
                        goalHigh = high;
                        goalNose = 1.1 * Math.cos(Math.PI * way);
                        goalRoll = Math.sin(since * 0.75) * 0.7;
                        goalWild = 1.2;
                    } else if (answers) {
                        highSpeed -= high > SWIMS ? 0.03 : 0;
                    }
                    looks = angler + Math.PI / 2;
                }
                case HOLD -> {
                    double much = fight.gauge();
                    goalFar += asks ? 2 * much : missed ? 1.8 : -1.8;
                    goalSide = Math.sin(ticks * 0.9) * 0.22 * (0.4 + much);
                    goalHigh = asks ? -0.1 : missed ? SWIMS : 0.35;
                    goalRoll = Math.sin(ticks * 1.1) * 0.3 * much;
                    goalWild = 0.7 + much * 0.6;
                    pull = asks ? 0.09 : 0.15;
                    looks = asks || missed ? angler + Math.PI * 0.75 : looks;
                }
                case STRIKE -> {
                    goalSide = side * 0.9;
                    goalHigh = 0.08;
                    goalNose = 0.35;
                    goalRoll = Math.sin(ticks * 0.9) * 0.6;
                    goalWild = 1.2;
                    looks += Math.sin(ticks * 0.8) * 0.55;
                }
                case REEL -> {
                    goalSide = side * 0.9;
                    goalFar -= 1.8 * fight.turns() / Tussle.TURNS;
                    goalHigh = 0;
                    goalRoll = 1.25;
                    goalWild = 0.12;
                }
            }
            if (missed) {
                goalFar += 0.9;
            }
        }
        glide(goalSide, Math.max(goalFar, Math.min(nearest, away)), goalHigh, pull);
        heading += Lens.turn((float) Math.toDegrees(heading), (float) Math.toDegrees(looks)) * Math.PI / 180 * 0.22;
        nose += (goalNose - nose) * 0.24;
        roll += (goalRoll - roll) * 0.28;
        wild += (goalWild - wild) * 0.2;
        beat += 0.25 + wild * 0.75;
        splash();
        if (ticks % BEAT == 0) {
            show();
        }
    }

    /** One tick after a fight that the angler has lost: it swims away for good, a last time out of the water and then down. */
    void flees() {
        ticks++;
        free++;
        if (free == 1) {
            body.setGlowing(false);
            tail.setGlowing(false);
        }
        boolean leaps = free < 9;
        farSpeed = Math.min(0.42, Math.max(0, farSpeed) + 0.03);
        far += farSpeed;
        side += sideSpeed;
        sideSpeed *= 0.9;
        highSpeed = (highSpeed + ((leaps ? 0.75 : -DIVE) - high) * 0.06) * 0.8;
        high += highSpeed;
        double away = Math.toDegrees(Math.atan2(ahead.getX(), -ahead.getZ()) + Math.PI);
        heading += Lens.turn((float) Math.toDegrees(heading), (float) away) * Math.PI / 180 * 0.3;
        nose += ((leaps ? 0.6 : -0.7) - nose) * 0.24;
        roll *= 0.8;
        wild = 1;
        beat += 1;
        splash();
        if (ticks % BEAT == 0) {
            show();
        }
    }

    /** To which side it swims: 1 or -1, and what is between while it turns around. */
    private double way() {
        return Math.clamp(Math.cos(ticks * 0.07) * -3, -1, 1);
    }

    private void glide(double goalSide, double goalFar, double goalHigh, double pull) {
        sideSpeed = (sideSpeed + (goalSide - side) * pull) * 0.72;
        farSpeed = (farSpeed + (goalFar - far) * pull) * 0.72;
        highSpeed = (highSpeed + (goalHigh - high) * 0.09) * 0.72;
        side += sideSpeed;
        far += farSpeed;
        high += highSpeed;
    }

    private void splash() {
        boolean under = high < 0.15;
        Location at = place();
        at.setY(top);
        if (under != wet) {
            wet = under;
            world.spawnParticle(Particle.SPLASH, at, 60, 0.45, 0.1, 0.45, 0.2);
            world.spawnParticle(Particle.BUBBLE_POP, at, 14, 0.4, 0.05, 0.4, 0.02);
            Sounds.breaks(at, !under);
        }
        double speed = Math.hypot(sideSpeed, farSpeed);
        if (under && ticks % 2 == 0) {
            if (speed > 0.09 || wild > 0.9) {
                world.spawnParticle(Particle.SPLASH, at, 7 + (int) (speed * 40), 0.3, 0.05, 0.3, 0.1);
            }
            world.spawnParticle(Particle.FISHING, at, 2, 0.25, 0, 0.25, 0.02);
        }
        if (high < -0.8 && ticks % 3 == 0) {
            world.spawnParticle(Particle.BUBBLE_POP, at, 3, 0.25, 0.02, 0.25, 0.01);
        }
        if (!under && ticks % 2 == 0) {
            world.spawnParticle(Particle.FALLING_WATER, place(), 4, 0.35, 0.2, 0.35, 0);
        }
    }

    private void show() {
        Location at = place();
        at.setYaw(0);
        at.setPitch(0);
        body.teleport(at);
        tail.teleport(at);
        boolean flat = fish.species().flat;
        Matrix4f pose = new Matrix4f()
                .rotateY((float) -heading)
                .rotateX((float) -nose)
                .rotateZ((float) roll * (flat ? 0.5f : 1))
                .scale(size);
        body.setInterpolationDelay(0);
        body.setTransformationMatrix(pose);
        float joint = -fish.species().tail / 16f;
        float wag = fish.species().spins() ? (float) beat * 0.6f : (float) (Math.sin(beat) * (0.25 + 0.35 * wild));
        tail.setInterpolationDelay(0);
        tail.setTransformationMatrix(
                new Matrix4f(pose).translate(0, 0, joint).rotateY(wag).translate(0, 0, -joint));
    }

    void remove() {
        body.remove();
        tail.remove();
    }
}
