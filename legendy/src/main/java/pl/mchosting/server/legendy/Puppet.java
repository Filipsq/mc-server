package pl.mchosting.server.legendy;

/**
 * Brings a one-piece enemy model to life, so that it no longer slides over the floor like a figurine. It grows out of
 * the floor, bobs and sways while it walks, leans into a run, hops when it picks a target, winds up before a blow and
 * lunges into it, flinches when hit, reels while stunned and dies in a way that suits its creature.
 *
 * <p>Pure logic: {@link Pack.Unit} turns the {@link Pose} into the model's transformation and the client blends one
 * frame into the next. A frame is one step of an expedition (five game ticks).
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

    /**
     * How a region's creature carries itself: the lift of each step, the roll from side to side, the forward lean
     * at full speed, the blocks one full step cycle covers (for a creature of normal size), the height it floats
     * at and how much it squashes when a foot lands.
     */
    private record Gait(float bob, float sway, float lean, float stride, float hover, float squash) {}

    // One for each creature of legendy_creatures.CREATURES: goblin, mummy, yeti, fish-man, mushroom, imp, frog,
    // golem, harpy and wraith.
    private static final Gait[] GAITS = {
        new Gait(.05f, .09f, .20f, 1f, 0, .04f),
        new Gait(.015f, .13f, .06f, .8f, 0, 0),
        new Gait(.06f, .10f, .12f, 1.4f, 0, .07f),
        new Gait(.04f, .07f, .12f, 1.1f, 0, .03f),
        new Gait(.03f, .20f, .03f, .7f, 0, .05f),
        new Gait(.05f, .08f, .22f, 1f, 0, .04f),
        new Gait(.28f, .03f, .15f, 1.6f, 0, .12f),
        new Gait(.05f, .08f, .10f, 1.4f, 0, .08f),
        new Gait(.09f, .05f, .30f, 1.3f, .35f, 0),
        new Gait(.05f, .06f, .15f, 1.2f, .25f, 0)
    };

    /** Largest swing of the legs and of the arms while walking, in radians; the harpy's arms are wings. */
    private static final float[] LEG_SWING = {.70f, .35f, .55f, .60f, .50f, .70f, .60f, .55f, .30f, 0};

    private static final float[] ARM_SWING = {.60f, .08f, .50f, .50f, .30f, .60f, .35f, .50f, .70f, .25f};
    private static final int HARPY = 8;

    /** Game ticks in one frame: the client blends each pose in over this long. */
    static final int FRAME = 5;
    /** Frames a death takes; after that the model can go. */
    static final int DEATH_FRAMES = 5;

    private static final int SPAWN_FRAMES = 2, ALERT_FRAMES = 2, STRIKE_FRAMES = 1, RECOVERY_FRAMES = 2;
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

    private final int role;
    private final int region;
    private final Gait gait;
    private final float seed;

    private State state = State.SPAWN;
    private boolean started;
    private int frame, since, alertAt = Integer.MIN_VALUE / 2, windupFrom = -1, windupTo, held;
    private double phase;
    private Pose attack = Pose.REST;
    /** The limbs of the last pose, and how far into the windup and how fast the last walk was. */
    private Limbs limbs = Limbs.REST;

    private float windupProgress, walkAmount;

    /**
     * @param region the region the creature comes from (enemy id / 10)
     * @param role the kind of enemy (enemy id % 10, see {@code Pack.NAMES})
     * @param seed any number; enemies with different seeds do not breathe and glance around in step
     */
    Puppet(int region, int role, float seed) {
        this.region = Math.floorMod(region, GAITS.length);
        this.role = role;
        gait = GAITS[this.region];
        this.seed = seed;
    }

    State state() {
        return state;
    }

    /** The head, arms and legs that go with the pose last returned. */
    Limbs limbs() {
        return limbs;
    }

    /** The pose the model is created in: tiny and sunk into the floor, so it grows out of it. */
    Pose start() {
        return new Pose(0, -.15f, 0, 0, 0, 0, .05f, .05f, .05f);
    }

    /** The enemy turns to a new target: it hops up in surprise once it has fully appeared. */
    void alert(int now) {
        if (now - alertAt < REALERT_FRAMES) return;
        int appeared = started ? since : now;
        alertAt = Math.max(now, state == State.SPAWN ? appeared + SPAWN_FRAMES : now);
    }

    /** The enemy starts a telegraphed attack that lands in frame {@code hit}. */
    void windup(int now, int hit) {
        windupFrom = now;
        windupTo = Math.max(now + 1, hit);
    }

    /** The prepared blow lands now. */
    void strike(int now) {
        windupFrom = -1;
        attack = blow();
        enter(State.ATTACK, now);
    }

    /** The enemy was hit: returns the flinch to show at once, before the next frame. */
    Pose hurt() {
        if (state == State.DEATH) return death(frame - since);
        // A blow or an entrance plays on; otherwise the flinch is what the enemy is doing until the next frame.
        if (state != State.SPAWN && state != State.ATTACK && state != State.ATTACK_RECOVERY) enter(State.HURT, frame);
        // Head snaps back, arms fly up and out.
        limbs = new Limbs(-.35f, 0, .35f, .35f, .45f, .45f, .15f, -.15f);
        float lift = hover();
        return new Pose(0, lift, -.12f, -.26f, 0, .05f * side(), 1.07f, .9f, 1.07f);
    }

    /** The enemy dies: returns the first pose of its death, to show at once. */
    Pose die() {
        if (state != State.DEATH) enter(State.DEATH, frame);
        limbs = deathLimbs(0);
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
        if (state == State.SPAWN && now - since < SPAWN_FRAMES) return grow(now - since);
        if (state == State.ATTACK && now - since < STRIKE_FRAMES) return attack;
        if (state == State.ATTACK && now - since < STRIKE_FRAMES + RECOVERY_FRAMES) {
            state = State.ATTACK_RECOVERY;
        }
        if (state == State.ATTACK_RECOVERY) {
            int k = now - since - STRIKE_FRAMES;
            if (k < RECOVERY_FRAMES) return attack.towards(rest(now), (k + 1f) / (RECOVERY_FRAMES + 1));
        }
        // A slowed enemy is held every other frame; only one held for longer reels.
        if (held >= 2) return settle(State.STUNNED, now, stunned(now));
        if (windupFrom >= 0) {
            float progress = Math.min(1, (now - windupFrom + 1f) / (windupTo - windupFrom));
            windupProgress = ease(progress);
            return settle(State.ATTACK_WINDUP, now, windup(now, windupProgress));
        }
        if (now >= alertAt && now - alertAt < ALERT_FRAMES)
            return settle(State.TARGET_ACQUIRED, now, hop(now - alertAt));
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
        return gait.hover;
    }

    /** +1 or -1, fixed for each enemy, so a crowd does not flinch and reel in step. */
    private float side() {
        return ((int) Math.floor(seed * 7)) % 2 == 0 ? 1 : -1;
    }

    private Pose grow(int k) {
        float scale = k == 0 ? 1.12f : 1;
        return new Pose(0, hover() + (k == 0 ? .04f : 0), 0, 0, 0, 0, scale, scale, scale);
    }

    /** Standing: breathing, a slow glance around and, for flying creatures, a gentle drift up and down. */
    private Pose rest(int now) {
        float t = now * .55f + seed;
        float breath = (float) Math.sin(t);
        float drift = hover() > 0 ? .05f * (float) Math.sin(t * .8f) : 0;
        float glance = .14f * (float) Math.sin(now * .21f + seed * 3);
        return new Pose(
                0, hover() + drift, 0, 0, glance, 0, 1 - .012f * breath, 1 + .025f * breath, 1 - .012f * breath);
    }

    private Pose walk(double moved, double forward, double size) {
        double cycle = gait.stride * Math.max(.6, size / 1.6);
        phase += Math.clamp(2 * Math.PI * moved / cycle, LEAST, MOST);
        float amount = (float) Math.min(1, moved / WALK);
        walkAmount = amount * (moved > RUN ? 1.25f : 1);
        boolean run = moved > RUN;
        float s = (float) Math.sin(phase);
        float lift = Math.abs(s);
        float y = hover() + gait.bob * amount * lift * (run ? 1.3f : 1);
        float roll = gait.sway * amount * s;
        float lean = forward >= -.05 ? gait.lean * amount * (run ? 1.4f : 1) : -gait.lean * .6f * amount;
        float squash = gait.squash * amount * (1 - lift);
        return new Pose(0, y, 0, lean, 0, roll, 1 + squash / 2, 1 - squash, 1 + squash / 2);
    }

    /** Picking a target: a hop with a stretch, then a squashed landing. */
    private Pose hop(int k) {
        return k == 0
                ? new Pose(0, hover() + .18f, 0, -.12f, 0, 0, .95f, 1.1f, .95f)
                : new Pose(0, hover(), 0, .05f, 0, 0, 1.06f, .9f, 1.06f);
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

    /** The windup of each kind of enemy, {@code p} of the way to the blow. */
    private Pose windup(int now, float p) {
        float h = hover();
        Pose full = switch (role) {
            // Archer turns side-on to draw.
            case 1 -> new Pose(0, h, -.05f, -.06f, .45f, 0, 1, 1, 1);
            // Shaman lifts the staff high.
            case 2 -> new Pose(0, h + .1f, 0, -.18f, 0, 0, .97f, 1.08f, .97f);
            // Assassin crouches low.
            case 3 -> new Pose(0, h, -.1f, .18f, 0, 0, 1.06f, .86f, 1.06f);
            // Bomber swells up and shakes.
            case 4 -> new Pose(0, h, 0, 0, 0, .07f * (float) Math.sin(now * 2.7f), 1.3f, 1.18f, 1.3f);
            // Berserker rises on its toes with both axes overhead.
            case 5 -> new Pose(0, h + .12f, 0, -.32f, 0, 0, .97f, 1.08f, .97f);
            // Treasurer never attacks.
            case 6 -> rest(now);
            // Enchanter points the wand.
            case 7 -> new Pose(0, h + .05f, 0, -.12f, -.25f, 0, 1, 1, 1);
            // Tracker pulls the spear back.
            case 8 -> new Pose(0, h, -.18f, -.1f, .2f, 0, 1, 1, 1);
            // Guard twists for a wide sweep.
            case 9 -> new Pose(0, h, 0, -.08f, -.6f, 0, 1, 1, 1);
            // Shield bearer rears back with the sword up.
            default -> new Pose(0, h, -.08f, -.22f, 0, 0, .98f, 1.05f, .98f);
        };
        return rest(now).towards(full, p);
    }

    /** The moment the blow lands, for each kind of enemy. */
    private Pose blow() {
        float h = hover();
        return switch (role) {
            case 1 -> new Pose(0, h, -.1f, -.04f, .35f, 0, 1, 1, 1);
            case 2 -> new Pose(0, h, 0, .25f, 0, 0, 1.06f, .9f, 1.06f);
            case 3 -> new Pose(0, h, .5f, .3f, 0, 0, 1, .95f, 1);
            case 4 -> new Pose(0, h, 0, 0, 0, 0, 1.45f, 1.3f, 1.45f);
            case 5 -> new Pose(0, h, .3f, .5f, 0, 0, 1.08f, .85f, 1.08f);
            case 7 -> new Pose(0, h, .08f, .12f, .1f, 0, 1, 1, 1);
            case 8 -> new Pose(0, h, .45f, .2f, 0, 0, 1, 1, 1);
            case 9 -> new Pose(0, h, .1f, .1f, .7f, 0, 1, 1, 1);
            case 6 -> Pose.REST;
            default -> new Pose(0, h, .22f, .35f, 0, 0, 1.03f, .94f, 1.03f);
        };
    }

    /**
     * Frame {@code k} of the death: three frames of falling in the creature's own way, a frame lying there and a
     * last one shrinking away, so removing the model afterwards is not seen.
     */
    Pose death(int k) {
        float f = Math.min(1, (k + 1) / 3f);
        float h = hover() * (1 - f);
        Pose pose = role == 4
                // A bomber bursts.
                ? k == 0 ? new Pose(0, 0, 0, 0, 0, 0, 1.6f, 1.5f, 1.6f) : new Pose(0, 0, 0, 0, 0, 0, .01f, .01f, .01f)
                : switch (region) {
                    // Mummy: spins and sinks into a heap.
                    case 1 ->
                        new Pose(0, 0, 0, 0, 1.2f * (Math.min(k, 2) + 1), 0, 1 + .15f * f, 1 - .6f * f, 1 + .15f * f);
                    // Yeti: crashes forward.
                    case 2 -> new Pose(0, 0, .15f * f, 1.5f * f, 0, 0, 1, 1, 1);
                    // Fish-man: flops on its side and twitches.
                    case 3 -> new Pose(0, k == 1 ? .12f : 0, 0, 0, 0, 1.5f * f, 1, 1, 1);
                    // Mushroom: goes flat.
                    case 4 -> new Pose(0, 0, 0, 0, 0, 0, 1 + .5f * f, 1 - .85f * f, 1 + .5f * f);
                    // Imp: burns down to an ember that rises.
                    case 5 ->
                        new Pose(
                                0,
                                .9f * f,
                                0,
                                0,
                                .9f * (Math.min(k, 2) + 1),
                                0,
                                1 - .75f * f,
                                1 - .75f * f,
                                1 - .75f * f);
                    // Frog: a backflip that lands on its back.
                    case 6 ->
                        k == 0
                                ? new Pose(0, .7f, 0, -1.4f, 0, 0, 1, 1, 1)
                                : new Pose(0, k == 1 ? .2f : 0, 0, -2.8f, 0, 0, 1.05f, .9f, 1.05f);
                    // Golem: swells and breaks apart.
                    case 7 -> {
                        float s = k == 0 ? 1.12f : k == 1 ? .7f : .35f;
                        yield new Pose(0, 0, 0, 0, 0, k == 0 ? 0 : .3f, s, s, s);
                    }
                    // Harpy: spirals down.
                    case 8 -> new Pose(0, h, 0, .4f * f, 1.3f * (Math.min(k, 2) + 1), .7f * f, 1, 1, 1);
                    // Wraith: stretches upwards and thins out.
                    case 9 -> new Pose(0, hover() + .6f * f, 0, 0, 0, 0, 1 - .7f * f, 1 + .7f * f, 1 - .7f * f);
                    // Goblin: falls on its back.
                    default -> new Pose(0, h, -.1f * f, -1.45f * f, 0, 0, 1, 1, 1);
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

    // ---------------------------------------------------------------- limbs

    /** The limbs for the state the last step left the enemy in. */
    private Limbs pickLimbs(int now) {
        return switch (state) {
            case SPAWN -> now - since == 0 ? Limbs.of(-.2f, -.4f, .6f, 0) : idleLimbs(now);
            case IDLE, HURT -> idleLimbs(now);
            case WALK, RUN -> walkLimbs();
            case TARGET_ACQUIRED -> now - alertAt == 0 ? Limbs.of(-.25f, -.9f, .5f, .2f) : Limbs.of(.1f, -.4f, .2f, 0);
            case ATTACK_WINDUP -> idleLimbs(now).towards(windupLimbs(), windupProgress);
            case ATTACK -> blowLimbs();
            case ATTACK_RECOVERY -> {
                int k = now - since - STRIKE_FRAMES;
                yield blowLimbs().towards(idleLimbs(now), (k + 1f) / (RECOVERY_FRAMES + 1));
            }
            case STUNNED -> stunnedLimbs(now);
            case DEATH -> deathLimbs(now - since);
        };
    }

    /** Arms hang and drift with the breath, the head looks about. */
    private Limbs idleLimbs(int now) {
        float t = now * .55f + seed;
        float breath = (float) Math.sin(t);
        float spread = region == HARPY ? .35f + .1f * breath : .06f + .03f * breath;
        return new Limbs(
                .05f * breath,
                .25f * (float) Math.sin(now * .17f + seed * 5),
                .05f * breath,
                -.05f * breath,
                spread,
                spread,
                0,
                0);
    }

    /** Legs swing in turn and each arm swings against its own side's leg; a harpy beats its wings. */
    private Limbs walkLimbs() {
        float s = (float) Math.sin(phase);
        float leg = LEG_SWING[region] * walkAmount * s;
        float arm = ARM_SWING[region] * walkAmount * s;
        if (region == HARPY) {
            float beat = .3f + 1.1f * Math.abs((float) Math.sin(phase * 2));
            return new Limbs(.1f, 0, -.2f, -.2f, beat, beat, .3f, .3f);
        }
        return new Limbs(.08f * walkAmount, 0, arm, -arm, .08f, .08f, -leg, leg);
    }

    /** Fully wound up, for each kind of enemy (see {@code Pack.NAMES}). */
    private Limbs windupLimbs() {
        return switch (role) {
            // Archer: bow arm out in front, the other draws back to the face.
            case 1 -> new Limbs(0, .3f, -1.3f, -1.57f, -.4f, .1f, 0, 0);
            // Shaman: staff high in both hands.
            case 2 -> Limbs.of(-.3f, -2.7f, .15f, 0);
            // Assassin: crouched, both daggers drawn back.
            case 3 -> Limbs.of(.25f, .8f, .35f, -.45f);
            // Bomber: bomb lifted overhead.
            case 4 -> Limbs.of(-.2f, -2.8f, .2f, 0);
            // Berserker: both axes high.
            case 5 -> Limbs.of(-.35f, -2.9f, .3f, .1f);
            // Treasurer never attacks.
            case 6 -> Limbs.REST;
            // Enchanter: wand pointed, book held up.
            case 7 -> new Limbs(0, -.25f, -1.65f, -.9f, 0, .1f, 0, 0);
            // Tracker: spear pulled back.
            case 8 -> new Limbs(0, .2f, .8f, -.6f, .2f, .1f, .25f, -.2f);
            // Guard: halberd swung out wide to one side.
            case 9 -> new Limbs(0, -.3f, -1f, -.6f, 1.1f, .2f, 0, 0);
            // Shield bearer: sword up behind the head, shield forward.
            default -> new Limbs(-.15f, 0, -2.6f, -1.2f, .2f, .1f, .1f, -.1f);
        };
    }

    /** The moment the blow lands. */
    private Limbs blowLimbs() {
        return switch (role) {
            case 1 -> new Limbs(0, .3f, -1.57f, -1.57f, -.1f, .1f, 0, 0);
            case 2 -> Limbs.of(.3f, -1.1f, .1f, 0);
            case 3 -> new Limbs(.2f, 0, -1.6f, -1.6f, -.15f, -.15f, -.6f, .4f);
            case 4 -> Limbs.of(-.4f, -.5f, 1.4f, 0);
            case 5 -> Limbs.of(.35f, -.6f, .1f, -.3f);
            case 6 -> Limbs.REST;
            case 7 -> new Limbs(0, 0, -1.8f, -.8f, 0, .1f, 0, 0);
            case 8 -> new Limbs(.1f, 0, -1.75f, -.4f, 0, .1f, -.5f, .4f);
            case 9 -> new Limbs(0, .3f, -1.2f, -.7f, -.7f, .2f, 0, 0);
            default -> new Limbs(.2f, 0, -.6f, -1.3f, .05f, .1f, -.3f, .2f);
        };
    }

    private Limbs stunnedLimbs(int now) {
        float t = now * 1.6f + seed;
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

    /** Arms fly up as the creature goes down, then go limp. */
    private Limbs deathLimbs(int k) {
        float f = Math.min(1, (k + 1) / 3f);
        return k == 0 ? Limbs.of(-.5f, -1.4f, .9f, .3f) : Limbs.of(-.3f * f, -.6f, 1.1f * f, .4f * f);
    }

    private static float ease(float t) {
        return t * t * (3 - 2 * t);
    }
}
