package pl.mchosting.server.kosmetyki;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.joml.Quaternionf;

/**
 * What the animal in a backpack does: it looks around while its player stands, nods in time with the steps, lies low in a
 * sprint, makes room when its player looks up, and hides in the bag for a moment after a blow. Its tail sways and its
 * wings flutter. Plain logic, like {@link PetMotion}: a part is told only now and then where to go and how long that takes.
 *
 * <p>The wearer's copies of the parts leave out what their eyes could see of them wherever they turn: nothing may move
 * further than {@code MOVES} in {@code resourcepack/gear3d_pack.py} says.
 */
final class PackFriend {

    /** Parts that move together. */
    private enum Limb {
        HEAD,
        TAIL,
        WINGS;

        /** Null for the bag itself. */
        static Limb of(GearPart.Hold hold) {
            return switch (hold) {
                case FRIEND -> HEAD;
                case WAG -> TAIL;
                case FLUTTER_P, FLUTTER_L -> WINGS;
                default -> null;
            };
        }
    }

    /** Where the head is: how it turns, in radians, and how far it is down in the bag, in pixels. */
    private record Look(double yaw, double pitch, double roll, double down) {}

    /** After a blow it stays in the bag, then only its eyes look out: to one side, to the other, and up it comes. */
    private static final Look HIDDEN = new Look(0, 0.24, 0, 2.5);

    private static final List<Look> PEEKS = List.of(new Look(0.55, 0.05, 0, 1.2), new Look(-0.55, 0.05, 0, 1));

    private static final int HIDING = 26;
    private static final int PEEKING = 14;

    /** It lies as low as this while its player looks up: their head leans back over the bag then. */
    private static final double SQUEEZED = 2.3;

    private static final double LOOKS_UP = -30;
    private static final double LOOKS_UP_STILL = -22;

    /** From these speeds on, in blocks a tick, its player walks and sprints. */
    private static final double WALK = 0.05;

    private static final double RUN = 0.25;

    /** How long a step takes, walking and sprinting, and how low it lies in a sprint. */
    private static final int STEP = 5;

    private static final int QUICK_STEP = 4;
    private static final double LOW = 0.9;

    /** How fast its player has to go up or down for it to be pressed into the bag or to float out of it. */
    private static final double LIFTED = 0.25;

    /** How often it looks somewhere else, and how long it takes to turn there. */
    private static final int GAZE = 46;

    private static final int TURN = 9;
    private static final int QUICK_TURN = 3;

    private static final double[] SIDES = {0, 0.35, -0.35, 0.6, -0.6};

    private static final int TAIL_EVERY = 7;

    /** One sway of the tail there and back, in ticks, standing and walking. */
    private static final double SWAY = 52;

    private static final double SWAY_WALKING = 30;

    /** How far wings go up and down in a beat, and how often they beat for no reason. */
    private static final double UP = 0.5;

    private static final double DOWN = -0.22;
    private static final int STRETCH = 74;

    private final Random random;
    private final Map<Limb, Integer> due = new EnumMap<>(Limb.class);

    private long age;
    /** Ticks until it is out of the bag again. */
    private int hiding;

    private Look gaze = new Look(0, 0, 0, 0);
    private Look look = gaze;
    private boolean squeezed;
    /** 1 while its player goes up, -1 while they fall. */
    private int lifted;

    private boolean walking;
    private int stepped;
    private int foot = 1;

    private double sway;
    private double wind;

    /** Wing beats that are still to come, and where the wings are. */
    private int beats;

    private int wait;
    private double raised;

    /** @param seed so that two animals do not move in step */
    PackFriend(long seed) {
        random = new Random(seed);
        age = random.nextInt(GAZE);
        sway = random.nextDouble() * 2 * Math.PI;
    }

    /**
     * One tick later.
     *
     * @param speed of the player, sideways, and {@code rising} upwards, blocks a tick
     * @param shaken whether a blow hit them
     * @param pitch how far down they look, degrees
     */
    void tick(double speed, double rising, boolean shaken, double pitch) {
        age++;
        due.clear();
        head(speed, rising, shaken, pitch);
        if (age % TAIL_EVERY == 0) {
            sway += 2 * Math.PI * TAIL_EVERY / (speed > WALK ? SWAY_WALKING : SWAY);
            wind = Math.min(1, speed / RUN);
            due.put(Limb.TAIL, TAIL_EVERY);
        }
        wings(speed, rising, shaken);
    }

    private void head(double speed, double rising, boolean shaken, double pitch) {
        if (shaken) {
            if (look != HIDDEN) {
                turn(HIDDEN, 2);
            }
            hiding = HIDING + PEEKS.size() * PEEKING;
            return;
        }
        if (hiding > 0) {
            hiding--;
            for (int i = 0; i < PEEKS.size(); i++) {
                if (hiding == (PEEKS.size() - i) * PEEKING) {
                    turn(PEEKS.get(i), QUICK_TURN + 2);
                }
            }
            if (hiding == 0) {
                gaze = new Look(0, -0.08, 0, 0);
                turn(gaze, TURN);
            }
            return;
        }
        boolean moves = speed > WALK;
        boolean runs = speed > RUN;
        boolean up = pitch < (squeezed ? LOOKS_UP_STILL : LOOKS_UP);
        int lift = rising > LIFTED ? 1 : rising < -LIFTED ? -1 : 0;
        boolean gazes = age % GAZE == 0;
        if (gazes) {
            gaze = gaze(moves);
        }
        boolean steps = moves && lift == 0 && ++stepped >= (runs ? QUICK_STEP : STEP);
        if (steps) {
            stepped = 0;
            foot = -foot;
        }
        if (!gazes && !steps && moves == walking && up == squeezed && lift == lifted) {
            return;
        }
        int ticks = up != squeezed || lift != lifted ? QUICK_TURN : steps ? (runs ? QUICK_STEP : STEP) : TURN;
        walking = moves;
        squeezed = up;
        lifted = lift;
        double low = runs ? LOW : 0;
        double nod = moves ? (runs ? 0.45 : 0.28) : 0;
        turn(
                new Look(
                        gaze.yaw() * (runs ? 0.4 : 1),
                        gaze.pitch() + (runs ? 0.08 : 0) + (lift < 0 ? -0.14 : 0),
                        gaze.roll() + (moves ? foot * 0.06 : 0),
                        up ? SQUEEZED : low + (foot + 1) * nod / 2 + lift * 0.6),
                ticks);
    }

    private void turn(Look to, int ticks) {
        look = to;
        due.put(Limb.HEAD, ticks);
    }

    /** Somewhere else than before; now and then it tilts its head at what it sees. */
    private Look gaze(boolean moves) {
        double yaw = gaze.yaw();
        while (yaw == gaze.yaw()) {
            yaw = SIDES[random.nextInt(moves ? 3 : SIDES.length)];
        }
        double roll = random.nextInt(4) == 0 ? (random.nextBoolean() ? 0.17 : -0.17) : 0;
        return new Look(yaw, random.nextDouble() * 0.24 - 0.14, roll, 0);
    }

    /** Wings are half open. They beat a few times for no reason, all the time in a fall, and quickly after a blow. */
    private void wings(double speed, double rising, boolean shaken) {
        if (shaken) {
            beats = 4;
            wait = 0;
        } else if (rising < -LIFTED) {
            beats = Math.max(beats, 1);
        } else if (beats == 0 && age % (speed > RUN ? STRETCH / 3 : STRETCH) == 0) {
            beats = 2;
        }
        if (wait > 0) {
            wait--;
            return;
        }
        if (beats == 0 && raised == 0) {
            return;
        }
        boolean ends = beats == 0;
        boolean goesUp = raised <= 0 && !ends;
        raised = ends ? 0 : goesUp ? UP : DOWN;
        int ticks = ends ? TURN : goesUp ? 3 : 2;
        if (!goesUp && beats > 0) {
            beats--;
        }
        wait = ticks - 1;
        due.put(Limb.WINGS, ticks);
    }

    /** In how many ticks a part has to be where the others say from now on; 0 for one that is on its way already. */
    int due(GearPart.Hold hold) {
        Limb limb = Limb.of(hold);
        return limb == null ? 0 : due.getOrDefault(limb, 0);
    }

    /** How a part is turned around its joint at the end of the move it is sent on. */
    Quaternionf turn(GearPart part) {
        Quaternionf turn = new Quaternionf();
        return switch (Limb.of(part.hold())) {
            case null -> turn;
            case HEAD ->
                turn.rotateY((float) look.yaw()).rotateX((float) look.pitch()).rotateZ((float) look.roll());
            // Whatever hangs or stands up from its joint, its end is blown back in a run.
            case TAIL ->
                turn.rotateY((float) (0.16 * Math.sin(sway * 0.5)))
                        .rotateX(Math.copySign(
                                (float) (0.05 + 0.3 * wind), part.middle().y()))
                        .rotateZ((float) (0.17 * Math.sin(sway)));
            case WINGS -> {
                // The animal looks behind its player, so its right wing is at their left hand.
                int side = part.joint().x() < 0 ? -1 : 1;
                yield turn.rotateY((float) (-side * 0.4 * raised)).rotateZ((float) (side * raised));
            }
        };
    }

    /** How far down in the bag a part is at the end of its move, in pixels. */
    float down(GearPart part) {
        return part.hold() == GearPart.Hold.FRIEND ? (float) look.down() : 0;
    }
}
