package pl.mchosting.server.legendy;

import pl.mchosting.server.legendy.Breed.Act;
import pl.mchosting.server.legendy.Breed.Gait;
import pl.mchosting.server.legendy.Breed.Strike;
import pl.mchosting.server.legendy.rig.Build;

/**
 * Brings an enemy model to life, so that it no longer slides over the floor like a figurine. It grows out of the
 * floor, bobs and sways while it walks, leans into a run, hops or roars when it picks a target, winds up before a blow
 * and lunges into it, flinches when hit, reels while stunned and dies in a way that suits its creature. Head, arms and
 * legs move around their joints; what they stand for depends on the {@link Build} (a wolf's arms are its front legs,
 * a scorpion's head is its tail).
 *
 * <p>Everything that differs between families (gait, attack, cry, death) comes from {@link Breed}, so a new family
 * is a new row of data, not new code. Pure logic: {@link Pack.Unit} turns the {@link Pose} and {@link Limbs} into the
 * displays' transformations ({@link Posture}) and the client blends one frame into the next. A frame is one step of an
 * expedition (five game ticks).
 */
final class Puppet {
    /** What the enemy is doing, as far as its animation is concerned. */
    enum State {
        SPAWN,
        IDLE,
        WALK,
        RUN,
        TARGET_ACQUIRED,
        ATTACK_WINDUP,
        ATTACK,
        ATTACK_RECOVERY,
        HURT,
        STUNNED,
        /** A healer's spell or a leap at the prey (see {@link Act}). */
        SPECIAL,
        DEATH
    }

    /**
     * The whole model at one moment. Shifts are in model heights. Turns are in radians around the feet: a positive
     * pitch leans towards the front of the model (+z), a positive roll tips it towards -x and a positive yaw turns
     * the face towards +x. The last three numbers stretch the model.
     */
    record Pose(float x, float y, float z, float pitch, float yaw, float roll, float sx, float sy, float sz) {
        static final Pose REST = new Pose(0, 0, 0, 0, 0, 0, 1, 1, 1);

        /** The pose {@code t} of the way from this one to {@code to}. */
        Pose towards(Pose to, float t) {
            return new Pose(
                    lerp(x, to.x, t),
                    lerp(y, to.y, t),
                    lerp(z, to.z, t),
                    lerp(pitch, to.pitch, t),
                    lerp(yaw, to.yaw, t),
                    lerp(roll, to.roll, t),
                    lerp(sx, to.sx, t),
                    lerp(sy, to.sy, t),
                    lerp(sz, to.sz, t));
        }

        static float lerp(float a, float b, float t) {
            return a + (b - a) * t;
        }
    }

    /**
     * Turns of the head, arms and legs around their joints, in radians, as the model looks towards +z: a positive
     * {@code headPitch} nods forward, a negative arm or leg turn swings it forward, a positive arm spread lifts it away
     * from the body to its own side.
     */
    record Limbs(
            float headPitch,
            float headYaw,
            float armR,
            float armL,
            float spreadR,
            float spreadL,
            float legR,
            float legL) {
        static final Limbs REST = new Limbs(0, 0, 0, 0, 0, 0, 0, 0);

        /** Both arms the same way, both legs the same way; the spread is mirrored to each side. */
        static Limbs of(float head, float arms, float spread, float legs) {
            return new Limbs(head, 0, arms, arms, spread, spread, legs, legs);
        }

        Limbs towards(Limbs to, float t) {
            return new Limbs(
                    Pose.lerp(headPitch, to.headPitch, t),
                    Pose.lerp(headYaw, to.headYaw, t),
                    Pose.lerp(armR, to.armR, t),
                    Pose.lerp(armL, to.armL, t),
                    Pose.lerp(spreadR, to.spreadR, t),
                    Pose.lerp(spreadL, to.spreadL, t),
                    Pose.lerp(legR, to.legR, t),
                    Pose.lerp(legL, to.legL, t));
        }
    }

    /** How far the elbows and knees are bent, in radians: 0 is a straight limb, more folds it the natural way. */
    record Bends(float elbowR, float elbowL, float kneeR, float kneeL) {
        static final Bends REST = new Bends(.45f, .45f, .12f, .12f);

        Bends towards(Bends to, float t) {
            return new Bends(
                    Pose.lerp(elbowR, to.elbowR, t),
                    Pose.lerp(elbowL, to.elbowL, t),
                    Pose.lerp(kneeR, to.kneeR, t),
                    Pose.lerp(kneeL, to.kneeL, t));
        }
    }

    /** Game ticks in one frame: the client blends each pose in over this long. */
    static final int FRAME = 5;
    /**
     * Game ticks the blow is blended in over. The damage is dealt at the start of the frame of the blow, so the model
     * has to reach the blow almost at once, not a whole frame later.
     */
    static final int SNAP = 2;
    /** Frames a death takes; after that the model can go. */
    static final int DEATH_FRAMES = 5;

    private static final int SPAWN_FRAMES = 2, ALERT_FRAMES = 2, STRIKE_FRAMES = 1;
    /** Frames before another hop of surprise, so an enemy between two players does not hop all the time. */
    private static final int REALERT_FRAMES = 12;
    /** Blocks per frame of an ordinary walk; anything faster than {@link #RUN} counts as running. */
    private static final double WALK = .6, RUN = .85;
    /**
     * The largest part of a step cycle one frame may cover: a quarter, so every step shows its lift and its roll to
     * one side. Frames are five ticks apart, so a bigger part would skip whole steps and at half a cycle the
     * creature would look like it stands still while moving.
     */
    private static final double MOST = .5 * Math.PI, LEAST = .25 * Math.PI;

    private final Breed breed;
    private final Gait gait;
    private final Strike strike;
    private final float seed;

    private State state = State.SPAWN;
    /** Digs itself out of the ground instead of growing on it; the climb starts in frame {@code since}. */
    private boolean burrowed;

    private int spawnFrames = SPAWN_FRAMES;
    private boolean started;
    private int frame, since, alertAt = Integer.MIN_VALUE / 2, windupFrom = -1, windupTo, held;
    private double phase;
    private boolean running;
    private Pose attack = Pose.REST;
    private Act act;
    private int actUntil;
    /** The limbs of the last pose, and how far into the windup and how fast the last walk was. */
    private Limbs limbs = Limbs.REST;

    private Bends bends = Bends.REST;

    private float windupProgress, walkAmount;
    /** Game ticks the client should blend the last pose in over. */
    private int blend = FRAME;

    /**
     * @param region the region the creature comes from (enemy id / 10)
     * @param role the kind of enemy (enemy id % 10, see {@code Pack.NAMES})
     * @param seed any number; enemies with different seeds do not breathe and glance around in step
     */
    Puppet(int region, int role, float seed) {
        breed = Breed.of(Math.floorMod(region, 10) * 10 + role);
        gait = breed.gait;
        strike = breed.strike(role);
        this.seed = seed;
    }

    State state() {
        return state;
    }

    Breed breed() {
        return breed;
    }

    Strike attackKind() {
        return strike;
    }

    /** The head, arms and legs that go with the pose last returned. */
    Limbs limbs() {
        return limbs;
    }

    /** The elbows and knees that go with the pose last returned. */
    Bends bends() {
        return bends;
    }

    /** Game ticks the client should take to blend in the pose last returned: short for a blow, a frame otherwise. */
    int blend() {
        return blend;
    }

    /** The pose the model is created in: tiny and sunk into the floor, so it grows out of it. */
    Pose start() {
        if (burrowed) return UNDERGROUND;
        return new Pose(0, -.15f, 0, 0, 0, 0, .05f, .05f, .05f);
    }

    /** The model waits under the floor until this frame and then climbs out (see {@link Entrance}). */
    void burrow(int start) {
        burrowed = started = true;
        since = start;
        spawnFrames = Entrance.CLIMB;
    }

    private static final Pose UNDERGROUND = new Pose(0, -1.35f, 0, 0, 0, 0, .9f, .9f, .9f);

    /**
     * Frame {@code k} of climbing out: the head and hands break through, the enemy heaves itself up from side to side,
     * jumps clear of the hole and lands.
     */
    private Pose climb(int k) {
        float h = hover(), side = side();
        return switch (k) {
            case 0 -> new Pose(0, -.72f, 0, -.1f, .25f * side, .06f * side, .97f, 1.05f, .97f);
            case 1 -> new Pose(0, -.5f, .04f, .22f, 0, -.16f * side, 1, .98f, 1);
            case 2 -> new Pose(0, -.24f, .02f, .26f, 0, .16f * side, 1, 1, 1);
            case 3 -> new Pose(0, h + .24f, .04f, -.08f, 0, 0, .92f, 1.14f, .92f);
            case 4 -> new Pose(0, h, .02f, .1f, 0, 0, 1.12f, .84f, 1.12f);
            default -> UNDERGROUND;
        };
    }

    private Limbs climbLimbs(int k) {
        float reach = breed.build == Build.BIPED || breed.build == Build.FLOATER ? -2.6f : -1f;
        return switch (k) {
            case 1 -> new Limbs(-.2f, 0, reach, .4f * reach, .3f, .3f, .3f, -.4f);
            case 2 -> new Limbs(-.1f, 0, .4f * reach, reach, .3f, .3f, -.5f, .4f);
            case 3 -> Limbs.of(-.3f, .5f * reach, .7f, .3f);
            case 4 -> Limbs.of(.25f, -.2f, .5f, -.2f);
            default -> Limbs.of(-.35f, reach, .25f, 0);
        };
    }

    /** The enemy turns to a new target: it hops up in surprise (or roars) once it has fully appeared. */
    void alert(int now) {
        if (now - alertAt < REALERT_FRAMES) return;
        int appeared = started ? since : now;
        alertAt = Math.max(now, state == State.SPAWN ? appeared + spawnFrames : now);
    }

    /** The enemy starts a telegraphed attack that lands in frame {@code hit}. */
    void windup(int now, int hit) {
        windupFrom = now;
        windupTo = Math.max(now + 1, hit);
        act = null;
    }

    /** The prepared blow lands now. */
    void strike(int now) {
        strike(now, 0);
    }

    /**
     * The prepared blow lands now; a melee blow lunges {@code reach} model heights towards where its prey stood (see
     * {@link Strike#blow}).
     */
    void strike(int now, float reach) {
        windupFrom = -1;
        attack = strike.blow(hover(), reach);
        act = null;
        enter(State.ATTACK, now);
    }

    /** Something special the creature does for a moment: heals, leaps (see {@link Act}). */
    void act(Act what, int now) {
        if (state == State.DEATH) return;
        act = what;
        windupFrom = -1;
        actUntil = now + (what == Act.LEAP ? 1 : 2);
        enter(State.SPECIAL, now);
    }

    /** The enemy was hit: returns the flinch to show at once, before the next frame. */
    Pose hurt() {
        if (state == State.DEATH) return death(frame - since);
        // Half out of the ground: it goes on climbing.
        if (state == State.SPAWN && burrowed) return climb(frame - since);
        // A blow or an entrance plays on; otherwise the flinch is what the enemy is doing until the next frame.
        if (state != State.SPAWN && state != State.ATTACK && state != State.ATTACK_RECOVERY) enter(State.HURT, frame);
        limbs = switch (breed.build) {
            // Head jerks up, every leg braces.
            case QUADRUPED -> new Limbs(-.4f, 0, -.35f, -.35f, 0, 0, .3f, .3f);
            // Tail whips back, claws fly open.
            case SCORPION -> new Limbs(-.4f, 0, -.3f, -.3f, .5f, .5f, .2f, -.2f);
            // Head snaps back, arms fly up and out.
            default -> new Limbs(-.35f, 0, .35f, .35f, .45f, .45f, .15f, -.15f);
        };
        bends = new Bends(1.1f, 1.1f, .4f, .4f);
        float lift = hover();
        return new Pose(0, lift, -.12f, -.26f, 0, .05f * side(), 1.07f, .9f, 1.07f);
    }

    /** The enemy dies: returns the first pose of its death, to show at once. */
    Pose die() {
        if (state != State.DEATH) enter(State.DEATH, frame);
        limbs = deathLimbs(0);
        bends = pickBends(frame);
        return death(0);
    }

    /** Whether the death is over and the model can be removed. */
    boolean gone(int now) {
        return state == State.DEATH && now - since >= DEATH_FRAMES;
    }

    /**
     * Moves the animation on to frame {@code now} and returns the pose to show.
     *
     * @param moved how far the enemy went since the previous frame, in blocks
     * @param forward the part of that move towards the front of the model (negative: it backed off)
     * @param size the model's scale, so that bigger creatures take longer steps
     * @param stopped whether something keeps the enemy in place this frame (a freeze, a stun or a slow)
     */
    Pose step(int now, double moved, double forward, double size, boolean stopped) {
        Pose pose = move(now, moved, forward, size, stopped);
        limbs = pickLimbs(now);
        bends = pickBends(now);
        blend = state == State.ATTACK && now == since ? SNAP : FRAME;
        return pose;
    }

    private Pose move(int now, double moved, double forward, double size, boolean stopped) {
        if (!started) {
            started = true;
            since = now;
        }
        frame = now;
        if (state == State.DEATH) return death(now - since);
        held = stopped ? held + 1 : 0;
        if (state == State.SPAWN && now - since < spawnFrames) return burrowed ? climb(now - since) : grow(now - since);
        if (state == State.ATTACK && now - since < STRIKE_FRAMES) return attack;
        if (state == State.ATTACK && now - since < STRIKE_FRAMES + strike.recovery) {
            state = State.ATTACK_RECOVERY;
        }
        if (state == State.ATTACK_RECOVERY) {
            int k = now - since - STRIKE_FRAMES;
            if (k < strike.recovery) return attack.towards(rest(now), (k + 1f) / (strike.recovery + 1));
        }
        if (state == State.SPECIAL && now < actUntil) return special(now);
        // A slowed enemy is held every other frame; only one held for longer reels.
        if (held >= 2) return settle(State.STUNNED, now, stunned(now));
        if (windupFrom >= 0) {
            float progress = Math.min(1, (now - windupFrom + 1f) / (windupTo - windupFrom));
            windupProgress = ease(progress);
            return settle(State.ATTACK_WINDUP, now, rest(now).towards(strike.windup(hover(), now), windupProgress));
        }
        if (now >= alertAt && now - alertAt < ALERT_FRAMES)
            return settle(State.TARGET_ACQUIRED, now, breed.cry == null ? hop(now - alertAt) : cry(now - alertAt));
        if (moved < .05) return settle(State.IDLE, now, rest(now));
        return settle(moved > RUN ? State.RUN : State.WALK, now, walk(moved, forward, size));
    }

    private Pose settle(State next, int now, Pose pose) {
        if (state != next) enter(next, now);
        return pose;
    }

    private void enter(State next, int now) {
        state = next;
        since = now;
    }

    private float hover() {
        return gait.hover();
    }

    /** +1 or -1, fixed for each enemy, so a crowd does not flinch and reel in step. */
    private float side() {
        return ((int) Math.floor(seed * 7)) % 2 == 0 ? 1 : -1;
    }

    private Pose grow(int k) {
        float scale = k == 0 ? 1.12f : 1;
        return new Pose(0, hover() + (k == 0 ? .04f : 0), 0, 0, 0, 0, scale, scale, scale);
    }

    /** Standing: breathing, a slow glance around and, for floating creatures, a gentle drift up and down. */
    private Pose rest(int now) {
        float t = now * .55f + seed;
        float breath = (float) Math.sin(t);
        float drift = hover() > 0 ? .05f * (float) Math.sin(t * .8f) : 0;
        float glance = .14f * (float) Math.sin(now * .21f + seed * 3);
        return new Pose(
                0, hover() + drift, 0, 0, glance, 0, 1 - .012f * breath, 1 + .025f * breath, 1 - .012f * breath);
    }

    private Pose walk(double moved, double forward, double size) {
        double cycle = gait.stride() * Math.max(.6, size / 1.6);
        phase += Math.clamp(2 * Math.PI * moved / cycle, LEAST, MOST);
        float amount = (float) Math.min(1, moved / WALK);
        running = moved > RUN;
        walkAmount = amount * (running ? 1.25f : 1);
        float s = (float) Math.sin(phase);
        float lift = Math.abs(s);
        float y = hover() + gait.bob() * amount * lift * (running ? 1.3f : 1);
        float roll = gait.sway() * amount * s;
        float lean = forward >= -.05 ? gait.lean() * amount * (running ? 1.4f : 1) : -gait.lean() * .6f * amount;
        float squash = gait.squash() * amount * (1 - lift);
        // A galloping beast rocks back and forth instead of from side to side.
        if (breed.build == Build.QUADRUPED && running) {
            lean += .12f * (float) Math.sin(phase);
            roll *= .3f;
        }
        return new Pose(0, y, 0, lean, 0, roll, 1 + squash / 2, 1 - squash, 1 + squash / 2);
    }

    /** Picking a target: a hop with a stretch, then a squashed landing. */
    private Pose hop(int k) {
        return k == 0
                ? new Pose(0, hover() + .18f, 0, -.12f, 0, 0, .95f, 1.1f, .95f)
                : new Pose(0, hover(), 0, .05f, 0, 0, 1.06f, .9f, 1.06f);
    }

    /** Picking a target the way of big creatures: a roar with the chest out, or a howl with the muzzle up. */
    private Pose cry(int k) {
        float h = hover();
        if (breed.cry == Act.HOWL)
            return k == 0
                    ? new Pose(0, h + .04f, -.04f, -.22f, 0, 0, 1, 1.04f, 1)
                    : new Pose(0, h + .02f, 0, -.12f, 0, 0, 1, 1.02f, 1);
        return k == 0
                ? new Pose(0, h + .05f, -.05f, -.2f, 0, 0, 1.08f, 1.04f, 1.08f)
                : new Pose(0, h, 0, -.1f, 0, 0, 1.04f, 1.01f, 1.04f);
    }

    /** Healing or leaping (see {@link #act}). */
    private Pose special(int now) {
        float h = hover();
        if (act == Act.LEAP)
            return breed.build == Build.SCORPION
                    // A scorpion darts low over the sand instead of flying.
                    ? new Pose(0, h + .08f, .3f, .05f, 0, 0, .96f, .94f, 1.1f)
                    : new Pose(0, h + .2f, .3f, .3f, 0, 0, .94f, .98f, 1.14f);
        if (act == Act.HEAL) {
            float glow = (float) Math.sin(now * 1.7f) * .02f;
            return new Pose(0, h + .1f + glow, 0, -.16f, 0, 0, .98f, 1.07f, .98f);
        }
        return rest(now);
    }

    private Pose stunned(int now) {
        float t = now * 2.2f + seed;
        return new Pose(
                0,
                hover() * .5f,
                0,
                -.1f,
                .35f * (float) Math.sin(now * 1.3f + seed),
                .16f * (float) Math.sin(t),
                1.02f,
                .95f,
                1.02f);
    }

    /**
     * Frame {@code k} of the death: three frames of falling in the creature's own way, a frame lying there and a
     * last one shrinking away, so removing the model afterwards is not seen. Whatever happens to it, a creature keeps
     * its proportions: stretched by one side it looks like cardboard, and its turned limbs come out skewed.
     */
    Pose death(int k) {
        float f = Math.min(1, (k + 1) / 3f);
        float h = hover() * (1 - f);
        int turns = Math.min(k, 2) + 1;
        Pose pose = strike == Strike.FUSE
                // A bomber bursts.
                ? k == 0 ? even(0, 0, 0, 0, 1.55f) : even(0, 0, 0, 0, .01f)
                : switch (breed.death) {
                    case SPIN_SINK -> even(-.6f * f, .25f * f, 1.2f * turns, 0, 1 - .1f * f);
                    case FORWARD -> new Pose(0, 0, .15f * f, 1.5f * f, 0, 0, 1, 1, 1);
                    case SIDE -> new Pose(0, k == 1 ? .12f : 0, 0, 0, 0, 1.5f * f, 1, 1, 1);
                    // Sways to one side, then tips over to the other.
                    case TOPPLE -> even(h, 0, 0, k == 0 ? .35f : k == 1 ? -.75f : -1.5f, 1);
                    case BURN_UP -> even(.9f * f, 0, .9f * turns, 0, 1 - .75f * f);
                    case BACKFLIP ->
                        k == 0 ? new Pose(0, .7f, 0, -1.4f, 0, 0, 1, 1, 1) : even(k == 1 ? .2f : 0, -2.8f, 0, 0, 1);
                    case CRUMBLE -> {
                        float s = k == 0 ? 1.12f : k == 1 ? .7f : .35f;
                        yield new Pose(0, 0, 0, 0, 0, k == 0 ? 0 : .3f, s, s, s);
                    }
                    case SPIRAL -> new Pose(0, h, 0, .4f * f, 1.3f * turns, .7f * f, 1, 1, 1);
                    case ASCEND -> even(hover() + .7f * f, -.3f * f, .8f * turns, 0, 1 - .65f * f);
                    // Rolls onto its back in two half turns, so no frame turns half a circle at once.
                    case FLIP -> new Pose(0, k == 0 ? .15f : 0, 0, 0, 0, k == 0 ? 1.4f : 2.8f, 1, 1, 1);
                    case FLARE -> {
                        float s = k == 0 ? 1.35f : k == 1 ? .8f : .25f;
                        yield even(h + .25f * f, 0, .8f * turns, 0, s);
                    }
                    case BACKWARD -> new Pose(0, h, -.1f * f, -1.45f * f, 0, 0, 1, 1, 1);
                };
        if (k < DEATH_FRAMES - 1) return pose;
        return new Pose(
                pose.x(),
                pose.y() - .1f,
                pose.z(),
                pose.pitch(),
                pose.yaw(),
                pose.roll(),
                pose.sx() * .05f,
                pose.sy() * .05f,
                pose.sz() * .05f);
    }

    /** A pose of the same size every way. */
    private static Pose even(float y, float pitch, float yaw, float roll, float size) {
        return new Pose(0, y, 0, pitch, yaw, roll, size, size, size);
    }

    // ---------------------------------------------------------------- limbs

    /** The limbs for the state the last step left the enemy in. */
    private Limbs pickLimbs(int now) {
        return switch (state) {
            case SPAWN ->
                burrowed ? climbLimbs(now - since) : now - since == 0 ? Limbs.of(-.2f, -.4f, .6f, 0) : idleLimbs(now);
            case IDLE, HURT -> idleLimbs(now);
            case WALK, RUN -> walkLimbs();
            case TARGET_ACQUIRED -> alertLimbs(now - alertAt);
            case ATTACK_WINDUP -> idleLimbs(now).towards(strike.windupLimbs(), windupProgress);
            case ATTACK -> strike.blowLimbs();
            case ATTACK_RECOVERY -> {
                int k = now - since - STRIKE_FRAMES;
                yield strike.blowLimbs().towards(idleLimbs(now), (k + 1f) / (strike.recovery + 1));
            }
            case SPECIAL -> specialLimbs(now);
            case STUNNED -> stunnedLimbs(now);
            case DEATH -> deathLimbs(now - since);
        };
    }

    /** Arms hang and drift with the breath, the head looks about; a scorpion's tail sways and its claws snap. */
    private Limbs idleLimbs(int now) {
        float t = now * .55f + seed;
        float breath = (float) Math.sin(t);
        float look = .25f * (float) Math.sin(now * .17f + seed * 5);
        return switch (breed.build) {
            case QUADRUPED -> new Limbs(.05f * breath, look, 0, 0, 0, 0, 0, 0);
            case SCORPION -> {
                float snap = (float) Math.max(0, Math.sin(now * .9f + seed)) * .25f;
                yield new Limbs(
                        .08f * breath, .3f * (float) Math.sin(now * .3f + seed), -.15f, -.15f, snap, snap, 0, 0);
            }
            default -> {
                float spread = breed == Breed.HARPY ? .35f + .1f * breath : .06f + .03f * breath;
                yield new Limbs(.05f * breath, look, .05f * breath, -.05f * breath, spread, spread, 0, 0);
            }
        };
    }

    /**
     * The step cycle. A biped swings each arm against its own side's leg; a beast walks with diagonal pairs and
     * gallops with the front legs together; a scorpion scuttles its leg rows fast and keeps its claws up; a harpy
     * beats its wings.
     */
    private Limbs walkLimbs() {
        float s = (float) Math.sin(phase);
        float leg = gait.legs() * walkAmount * s;
        // Hands that hold a shield, a spear, a book or a bomb out in front do not swing about.
        float arm = gait.arms() * walkAmount * s * (strike.steady() ? .4f : 1);
        if (breed == Breed.HARPY) {
            float beat = .3f + 1.1f * Math.abs((float) Math.sin(phase * 2));
            return new Limbs(.1f, 0, -.2f, -.2f, beat, beat, .3f, .3f);
        }
        return switch (breed.build) {
            case QUADRUPED -> {
                float nod = .1f * (float) Math.sin(phase * 2) * walkAmount;
                yield running
                        ? new Limbs(nod, 0, -arm, -arm, 0, 0, leg, leg)
                        : new Limbs(nod, 0, -arm, arm, 0, 0, leg, -leg);
            }
            case SCORPION -> {
                float scuttle = gait.legs() * walkAmount * (float) Math.sin(phase * 2);
                yield new Limbs(.1f, .15f * s, -.3f - arm, -.3f + arm, .15f, .15f, scuttle, -scuttle);
            }
            // Arms trail behind a floating body.
            case FLOATER ->
                new Limbs(.08f * walkAmount, 0, .3f * walkAmount + arm, .3f * walkAmount - arm, .12f, .12f, 0, 0);
            case BIPED -> new Limbs(.08f * walkAmount, 0, arm, -arm, .08f, .08f, -leg, leg);
        };
    }

    /** The first frames after spotting a target: arms flung up in surprise, a roar or a howl. */
    private Limbs alertLimbs(int k) {
        if (breed.cry == Act.HOWL) return new Limbs(k == 0 ? -.85f : -.5f, 0, -.15f, -.15f, 0, 0, .15f, .15f);
        if (breed.cry == Act.ROAR) {
            if (breed.build == Build.SCORPION) return new Limbs(-.5f, 0, -.7f, -.7f, .7f, .7f, 0, 0);
            return k == 0
                    ? new Limbs(-.45f, 0, -.6f, -.6f, 1.05f, 1.05f, .1f, -.1f)
                    : new Limbs(-.2f, 0, -.3f, -.3f, .6f, .6f, 0, 0);
        }
        return k == 0 ? Limbs.of(-.25f, -.9f, .5f, .2f) : Limbs.of(.1f, -.4f, .2f, 0);
    }

    private Limbs specialLimbs(int now) {
        if (act == Act.LEAP && breed.build == Build.SCORPION)
            return new Limbs(.2f, 0, -.5f, -.5f, -.1f, -.1f, .4f, -.4f);
        if (act == Act.LEAP)
            return breed.build == Build.QUADRUPED
                    ? new Limbs(-.2f, 0, -1.1f, -1.1f, 0, 0, .9f, .9f)
                    : new Limbs(.2f, 0, .9f, .9f, .3f, .3f, .7f, .5f);
        if (act == Act.HEAL) {
            float sway = .15f * (float) Math.sin(now * 1.3f);
            return new Limbs(-.35f, 0, -2.9f, -1.2f + sway, .1f, .5f, 0, 0);
        }
        return idleLimbs(now);
    }

    private Limbs stunnedLimbs(int now) {
        float t = now * 1.6f + seed;
        if (breed.build != Build.BIPED && breed.build != Build.FLOATER)
            return new Limbs(.3f, .4f * (float) Math.sin(t), .2f, .2f, 0, 0, -.1f, -.1f);
        return new Limbs(
                .35f,
                .4f * (float) Math.sin(t),
                .3f * (float) Math.sin(t),
                .3f * (float) Math.cos(t),
                .35f,
                .35f,
                0,
                0);
    }

    /** Arms fly up as the creature goes down, then go limp; a beast's legs stiffen, a scorpion's curl up. */
    private Limbs deathLimbs(int k) {
        float f = Math.min(1, (k + 1) / 3f);
        return switch (breed.build) {
            case QUADRUPED -> new Limbs(.5f * f, 0, -.5f * f, -.3f * f, 0, 0, .5f * f, .3f * f);
            case SCORPION -> new Limbs(-.5f * f, 0, -.9f * f, -.9f * f, -.3f * f, -.3f * f, -1.1f * f, 1.1f * f);
            default -> k == 0 ? Limbs.of(-.5f, -1.4f, .9f, .3f) : Limbs.of(-.3f * f, -.6f, 1.1f * f, .4f * f);
        };
    }

    /** Elbows and knees: they carry the weapon ready, fold in the windup and stretch into the blow. */
    private Bends pickBends(int now) {
        Bends carry = strike.carry();
        return switch (state) {
            case IDLE, TARGET_ACQUIRED, SPAWN, HURT -> carry;
            case WALK, RUN -> {
                // The knee folds while its leg swings to the front and is straight while it carries the weight.
                float swing = walkAmount * (running ? 1.35f : .95f) * (float) Math.cos(phase);
                float pump = .25f * walkAmount * (float) Math.sin(phase);
                yield new Bends(
                        carry.elbowR + .1f - pump,
                        carry.elbowL + .1f + pump,
                        .1f + Math.max(0, swing),
                        .1f + Math.max(0, -swing));
            }
            case ATTACK_WINDUP -> carry.towards(strike.windupBends(), windupProgress);
            case ATTACK -> strike.blowBends();
            case ATTACK_RECOVERY ->
                strike.blowBends().towards(carry, (now - since - STRIKE_FRAMES + 1f) / (strike.recovery + 1));
            case SPECIAL -> act == Act.LEAP ? new Bends(.5f, .5f, .9f, .5f) : new Bends(.3f, .8f, .1f, .1f);
            case STUNNED -> new Bends(.3f, .3f, .35f, .2f);
            case DEATH -> new Bends(.7f, .5f, .8f, .4f);
        };
    }

    private static float ease(float t) {
        return t * t * (3 - 2 * t);
    }
}
