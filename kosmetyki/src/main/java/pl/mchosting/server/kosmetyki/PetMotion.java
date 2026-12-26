package pl.mchosting.server.kosmetyki;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * What the legs, the wings, the tail and the head of one pet do. Plain logic: once a tick it is told how far the pet went,
 * and it says which parts are to be sent somewhere now ({@link #due}) and where ({@link #pose}).
 *
 * <p>The player's game moves a part evenly to the place it was sent to, so a part is told only once for every swing or a
 * few times for a slow one, always where it has to be at the end of it.
 */
final class PetMotion {

    /** Parts that move together. */
    private enum Limb {
        BODY,
        HEAD,
        TAIL,
        LEGS,
        WINGS,
        ORBIT,
        SWING;

        static Limb of(GearPart.Hold hold) {
            return switch (hold) {
                case HEAD -> HEAD;
                case TAIL, TAIL_P, TAIL_L, FLUKE -> TAIL;
                case FRONT_P, FRONT_L, BACK_P, BACK_L -> LEGS;
                case WING_P, WING_L -> WINGS;
                case ORBIT -> ORBIT;
                case SWING -> SWING;
                default -> BODY;
            };
        }
    }

    private static final double TURN = 2 * Math.PI;

    /** Slower than this, in blocks a tick, a pet stands; at this speed it makes its longest and quickest steps. */
    private static final double MOVING = 0.012;

    private static final double RUNNING = 0.24;

    /** How long a step takes at most and at least. */
    private static final int SLOW_STEP = 7;

    private static final int QUICK_STEP = 4;

    /** A hop: how long it is in the air, and how long on the ground after it. */
    private static final int AIR = 7;

    private static final int GROUND = 3;

    /** How far its nose goes up when it jumps off and down when it lands, in degrees. */
    private static final double HOP_TILT = 14;

    /** How far a flying pet bends forward at full speed, in degrees. */
    private static final double FLY_TILT = 16;

    /** It sits down after standing for this long, sits down and stands up in this time. */
    private static final int REST = 70;

    private static final int SIT = 8;
    private static final int STAND = 4;

    /** A sitting pet's hips are this much of their height lower. */
    private static final float SEAT = 0.6f;

    /** How often things without a beat of their own are sent on. */
    private static final int TAIL_EVERY = 6;

    private static final int ORBIT_EVERY = 10;
    private static final int SWING_EVERY = 6;
    private static final int BREATH_EVERY = 16;
    private static final int BREATH = 64;

    /** How long it looks somewhere: at its player, or around. */
    private static final int GAZE = 55;

    private static final int GAZE_TURN = 8;

    /** How far a flying pet turns its head when it glances aside, in radians. */
    private static final float GLANCE = 0.3f;

    /** How far its head goes up and down on its way, and how often. */
    private static final float NOD = 0.06f;

    private static final int NOD_EVERY = 10;

    private final PetHabit habit;
    private final Map<Limb, Integer> due = new EnumMap<>(Limb.class);

    /** Where its legs join the trunk, in front and behind; null for a pet without them. */
    private final Vector3fc shoulder;

    private final Vector3fc hip;

    private long age;
    private double speed;
    private int still;
    private boolean sitting;

    /** The step that goes on: ticks it takes, ticks that are over, how far the legs swing, and which ones are in front. */
    private int step;

    private int stepped;
    private float reach;
    private int lead = 1;
    /** Whether the legs hang down. */
    private boolean standing = true;

    private double beat;
    private double wag;
    private float look;
    private float nod;

    /** @param seed so that two pets of one kind do not move in step */
    PetMotion(PetHabit habit, List<GearPart> parts, int seed) {
        this.habit = habit;
        this.shoulder = joint(parts, GearPart.Hold.FRONT_P);
        this.hip = joint(parts, GearPart.Hold.BACK_P);
        this.age = Math.floorMod(seed, 1000);
        this.nod = gazeUp();
    }

    private static Vector3fc joint(List<GearPart> parts, GearPart.Hold hold) {
        return parts.stream()
                .filter(part -> part.hold() == hold)
                .map(part -> (Vector3fc)
                        new Vector3f(0, part.joint().y(), part.joint().z()))
                .findFirst()
                .orElse(null);
    }

    /** One tick later. @param moved how far it went, in blocks: one that walks over the ground, one that flies ahead */
    void tick(double moved) {
        age++;
        speed += (moved - speed) * 0.4;
        boolean moves = speed > MOVING;
        still = moves ? 0 : still + 1;
        due.clear();
        boolean sits = habit.legs() != null && habit.legs().sits() && still >= REST;
        if (habit.legs() != null) {
            legs(moves);
        }
        if (sits != sitting) {
            sitting = sits;
            for (Limb limb : List.of(Limb.BODY, Limb.HEAD, Limb.TAIL, Limb.LEGS, Limb.WINGS)) {
                due.put(limb, sits ? SIT : STAND);
            }
        }
        wings(moves);
        if (age % TAIL_EVERY == 0) {
            wag += TURN * TAIL_EVERY / habit.wag() * (moves && habit.legs() != null ? 1.6 : 1);
            due.putIfAbsent(Limb.TAIL, TAIL_EVERY);
        }
        if (moves && habit.legs() == null) {
            ahead();
        } else if (age % GAZE == 0 && !moves) {
            gaze();
        }
        if (age % ORBIT_EVERY == 0) {
            due.put(Limb.ORBIT, ORBIT_EVERY);
        }
        if (age % SWING_EVERY == 0) {
            due.put(Limb.SWING, SWING_EVERY);
        }
        if (age % BREATH_EVERY == 0) {
            due.putIfAbsent(Limb.BODY, BREATH_EVERY);
        }
    }

    private void legs(boolean moves) {
        boolean hops = habit.legs().step() == PetHabit.Step.HOP;
        if (step > 0 && ++stepped < step) {
            if (hops && stepped == AIR / 2 || hops && stepped == AIR) {
                due.put(Limb.LEGS, stepped == AIR ? GROUND : AIR - AIR / 2);
            }
            return;
        }
        step = 0;
        stepped = 0;
        if (moves) {
            double pace = Math.min(1, speed / RUNNING);
            step = hops ? AIR + GROUND : (int) Math.round(SLOW_STEP + (QUICK_STEP - SLOW_STEP) * pace);
            reach = (float) (habit.legs().reach() * (0.35 + 0.65 * pace));
            lead = -lead;
            look = 0;
            nod = lead * NOD;
            standing = false;
            due.put(Limb.LEGS, hops ? AIR / 2 : step);
            due.put(Limb.HEAD, step);
        } else if (!standing) {
            standing = true;
            nod = gazeUp();
            due.put(Limb.LEGS, STAND);
            due.put(Limb.HEAD, GAZE_TURN);
        }
    }

    private void wings(boolean moves) {
        PetHabit.Wings wings = habit.wings();
        if (wings == null || wings.flap() == 0) {
            return;
        }
        // A quick beat has two moves, up and down; a slow one is bent out of more of them.
        int every = wings.beat() <= 12 ? wings.beat() / 2 : wings.beat() / 6;
        if (age % every == 0) {
            boolean rests = wings.still() && !moves;
            if (rests && beat == 0) {
                return;
            }
            beat = rests ? 0 : beat == 0 ? TURN / 4 : (beat + TURN * every / wings.beat()) % TURN;
            due.put(Limb.WINGS, every);
        }
    }

    /** A pet that flies on looks ahead and nods a little. */
    private void ahead() {
        if (look != 0 || age % NOD_EVERY == 0) {
            look = 0;
            nod = nod > 0 ? -NOD : NOD;
            due.put(Limb.HEAD, NOD_EVERY);
        }
    }

    /**
     * A pet on the ground looks at its player now and then, else around. One in the air looks the way its player does and
     * only glances aside.
     */
    private void gaze() {
        int choice = (int) (age / GAZE * 7 % 10);
        int side = choice % 2 == 0 ? 1 : -1;
        if (habit.legs() == null) {
            look = choice < 8 ? 0 : side * GLANCE;
            nod = 0;
        } else {
            look = choice < 5 ? 0 : side * (0.2f + 0.08f * choice);
            nod = choice < 5 ? gazeUp() : choice == 9 ? -0.25f : 0;
        }
        due.put(Limb.HEAD, GAZE_TURN);
    }

    /** A pet on the ground looks up at its player's face. */
    private float gazeUp() {
        return habit.legs() == null ? 0 : 0.35f;
    }

    /** In how many ticks a part has to be where {@link #pose} says from now on; 0 for one that is on its way already. */
    int due(GearPart.Hold hold) {
        return due.getOrDefault(Limb.of(hold), 0);
    }

    /** How high over its place the pet is now, in blocks. */
    double lift() {
        if (step == 0) {
            return 0;
        }
        boolean hops = habit.legs().step() == PetHabit.Step.HOP;
        double way = Math.min(1, (double) stepped / (hops ? AIR : step));
        return 4
                * way
                * (1 - way)
                * habit.legs().spring()
                * reach
                / habit.legs().reach();
    }

    /** How far its nose points down now, in degrees. */
    float tilt() {
        if (habit.legs() == null) {
            return (float) (Math.min(1, speed / RUNNING) * FLY_TILT);
        }
        if (habit.legs().step() == PetHabit.Step.HOP && step > 0 && stepped < AIR) {
            return (float) (-HOP_TILT * Math.cos(Math.PI * stepped / AIR));
        }
        return 0;
    }

    /** Where a part belongs at the end of the move it is sent on. */
    Transformation pose(GearPart part) {
        GearPart.Hold hold = part.hold();
        int side = hold.side();
        Quaternionf turn = new Quaternionf();
        Vector3f middle = new Vector3f(part.middle());
        Vector3f joint = new Vector3f(part.joint());
        float size = part.size();
        switch (hold) {
            case HEAD -> turn.rotateY(look).rotateX(nod);
            case TAIL -> turn.rotateY(habit.sway() * (float) Math.sin(wag)).rotateX(0.06f * (float) Math.sin(wag * 2));
            case TAIL_P, TAIL_L ->
                turn.rotateY(habit.sway() * (float) Math.sin(wag - 0.7) + side * 0.12f * (float) Math.sin(wag * 0.5));
            case FLUKE -> turn.rotateX(habit.sway() * (float) Math.sin(wag));
            case FRONT_P, FRONT_L, BACK_P, BACK_L -> turn.rotateX(leg(hold));
            case WING_P, WING_L -> {
                PetHabit.Wings wings = habit.wings();
                boolean rests = wings.still() && beat == 0;
                turn.rotateY(side * (rests ? 0 : 0.2f * wings.flap() * (float) Math.cos(beat)))
                        .rotateZ(side * (rests ? 0 : wings.spread() + wings.flap() * (float) Math.sin(beat)));
            }
            case ORBIT -> turn.rotateY((float) (TURN * ((age + ORBIT_EVERY) % habit.round()) / habit.round()));
            case SWING ->
                turn.rotateX((float) (0.08 * Math.sin(age * 0.13) - Math.min(1, speed / RUNNING) * 0.35))
                        .rotateZ((float) (0.06 * Math.sin(age * 0.09)));
            default -> {
                size *= 1 + 0.012f * (float) Math.sin(TURN * (age + BREATH_EVERY) / BREATH);
                turn.rotateX(sitting ? seat() : 0);
            }
        }
        turn.transform(middle);
        if (sitting && hold != GearPart.Hold.ORBIT) {
            // The trunk turns around the hips, and everything on it goes with it.
            Vector3f from = hold == GearPart.Hold.PET ? new Vector3f() : joint;
            new Quaternionf().rotateX(seat()).transform(from.sub(hip)).add(hip).sub(0, drop(), 0);
            joint = from;
        }
        return GearPose.pet(turn, middle.add(joint), size);
    }

    /** How far the trunk of a sitting pet is raised in front: as far as its front legs reach with the hips down. */
    private float seat() {
        return (float) Math.asin(Math.min(0.75f, SEAT * hip.y() / (hip.z() - shoulder.z())));
    }

    /** How far the hips of a sitting pet go down, so that its front feet stay on the ground. */
    private float drop() {
        return new Quaternionf()
                        .rotateX(seat())
                        .transform(new Vector3f(shoulder).sub(hip))
                        .add(hip)
                        .y
                - shoulder.y();
    }

    private float leg(GearPart.Hold hold) {
        boolean front = hold == GearPart.Hold.FRONT_P || hold == GearPart.Hold.FRONT_L;
        if (sitting) {
            return front ? 0 : (float) Math.acos(Math.clamp(1 - drop() / hip.y(), 0, 1));
        }
        if (step == 0) {
            return 0;
        }
        if (habit.legs().step() == PetHabit.Step.HOP) {
            // Off with the hind legs stretched out behind, then they come forward to land on.
            float far = stepped < AIR / 2 ? -1 : stepped < AIR ? 0.6f : 0;
            return reach * (front ? -0.7f * far : far);
        }
        // The legs across from each other go together. Arms, which do not reach the ground, swing less.
        boolean arm = front && shoulder.y() > hip.y() * 1.3f;
        return reach * lead * hold.side() * (front ? 1 : -1) * (arm ? 0.45f : 1);
    }
}
