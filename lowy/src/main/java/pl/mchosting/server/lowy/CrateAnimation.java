package pl.mchosting.server.lowy;

/**
 * The timeline of a crate opened in the world ({@link CrateShow}), in ticks from the start. The
 * chest drops in, wobbles faster and faster, crouches, springs up, slams its lid open (with a
 * short freeze), light rays rise out of it, a shockwave ring runs over the ground, stars fly out
 * and pop, and the reward rises out of the chest. No Bukkit here: only numbers for the displays.
 *
 * <p>Sizes are in blocks of an unscaled chest; angles in degrees.
 */
final class CrateAnimation {

    /** The chest lands. */
    static final int LAND = 8;
    /** Wobbling starts after the landing bounce. */
    static final int SHAKE = 14;
    /** Wobbling ends, the chest crouches. */
    static final int CROUCH = 40;
    /** The chest springs up. */
    static final int JUMP = 46;
    /** Highest point of the jump. */
    static final int PEAK = 50;
    /** The lid slams open. */
    static final int SLAM = 54;
    /** End of the freeze after the slam. */
    static final int UNFREEZE = 57;
    /** Stars fly out. */
    static final int STARS = 56;
    /** Stars pop (each a tick or two apart). */
    static final int POP = 70;
    /** The reward rises out of the chest and is given. */
    static final int REVEAL = 60;
    /** Everything starts to shrink away. */
    static final int FADE = 110;
    /** Everything is gone. */
    static final int END = 116;

    private static final int SHAKE_TICKS = CROUCH - SHAKE;
    private static final int RING_TICKS = 12;
    private static final float DROP_HEIGHT = 3f;
    private static final float JUMP_HEIGHT = 0.6f;
    private static final float LID_OPEN = 100f;
    private static final float LID_OVERSHOOT = 118f;

    private CrateAnimation() {}

    /** How rare the reward is: colour of the light and how many stars. */
    enum Tier {
        ZWYKLA(6),
        RZADKA(8),
        EPICKA(12);

        private final int stars;

        Tier(int stars) {
            this.stars = stars;
        }

        int stars() {
            return stars;
        }

        /** Below 1% epic, below 10% rare. */
        static Tier of(double chance) {
            if (chance < 0.01) {
                return EPICKA;
            }
            return chance < 0.1 ? RZADKA : ZWYKLA;
        }
    }

    /**
     * The chest at one moment: squash ({@code scaleY}, the sides keep the volume), height above the
     * ground, sideways tilt, lid angle (0 shut) and overall size (shrinks to 0 at the end).
     */
    record Body(float scaleX, float scaleY, float lift, float tilt, float lid, float size) {}

    static Body body(int tick) {
        float scaleY = 1f;
        float lift = 0f;
        float tilt = 0f;
        float lid = 0f;
        if (tick < LAND) {
            float u = tick / (float) LAND;
            lift = DROP_HEIGHT * (1 - u * u);
            scaleY = 1.15f;
        } else if (tick < SHAKE) {
            float u = (tick - LAND) / (float) (SHAKE - LAND);
            scaleY = 1 - 0.3f * (1 - u) * (float) Math.cos(u * Math.PI * 1.5);
        } else if (tick < CROUCH) {
            float u = (tick - SHAKE) / (float) SHAKE_TICKS;
            double phase = 2 * Math.PI * shakeCycles(tick);
            tilt = (4 + 10 * u) * (float) Math.sin(phase);
            scaleY = 1 - 0.06f * u * (float) Math.abs(Math.sin(phase));
            // The lid rattles in the second half, as if something pushes from inside.
            lid = u > 0.5f ? 8 * (u - 0.5f) * 2 * (float) Math.max(0, Math.sin(phase * 2)) : 0;
        } else if (tick < JUMP) {
            float u = (tick - CROUCH) / (float) (JUMP - CROUCH);
            scaleY = 1 - 0.3f * easeOut(u);
        } else if (tick < PEAK) {
            float u = (tick - JUMP) / (float) (PEAK - JUMP);
            scaleY = 0.7f + 0.65f * easeOut(u);
            lift = JUMP_HEIGHT * easeOut(u);
        } else if (tick < SLAM) {
            float u = (tick - PEAK) / (float) (SLAM - PEAK);
            scaleY = 1.35f - 0.35f * u;
            lift = JUMP_HEIGHT * (1 - u * u);
        } else {
            lid = lid(tick);
            if (tick < UNFREEZE) {
                scaleY = 0.82f;
            } else {
                float u = Math.min(1, (tick - UNFREEZE) / 8f);
                scaleY = 1 - 0.18f * (1 - u) * (float) Math.cos(u * Math.PI * 2);
            }
        }
        float scaleX = (float) (1 / Math.sqrt(scaleY));
        return new Body(scaleX, scaleY, lift, tilt, lid, fade(tick));
    }

    private static float lid(int tick) {
        if (tick < UNFREEZE) {
            return LID_OVERSHOOT;
        }
        float u = Math.min(1, (tick - UNFREEZE) / 5f);
        return LID_OVERSHOOT + (LID_OPEN - LID_OVERSHOOT) * easeOut(u);
    }

    /** Wobble cycles done by {@code tick}: they come faster and faster. */
    static double shakeCycles(int tick) {
        double u = Math.clamp((tick - SHAKE) / (double) SHAKE_TICKS, 0, 1);
        return 2 * u + 4 * u * u;
    }

    /** Whether the wobble swings to the other side at this tick (a knock sound). */
    static boolean knock(int tick) {
        if (tick <= SHAKE || tick >= CROUCH) {
            return false;
        }
        return Math.floor(2 * shakeCycles(tick)) > Math.floor(2 * shakeCycles(tick - 1));
    }

    /** Pitch of the knock: higher as the wobble speeds up. */
    static float knockPitch(int tick) {
        return 0.6f + 1.2f * Math.clamp((tick - SHAKE) / (float) SHAKE_TICKS, 0, 1);
    }

    /** Size of the light rays (0 = hidden): they burst out after the freeze. */
    static float rays(int tick) {
        if (tick < UNFREEZE) {
            return 0;
        }
        return easeOutBack(Math.min(1, (tick - UNFREEZE) / 6f)) * fade(tick);
    }

    /** Turn of the light rays: slow and steady. */
    static float raysSpin(int tick) {
        return Math.max(0, tick - SLAM) * 2.5f;
    }

    /** Radius scale of the shockwave ring; 0 when it is not there. */
    static float ring(int tick) {
        if (tick < SLAM || tick >= SLAM + RING_TICKS) {
            return 0;
        }
        float u = (tick - SLAM) / (float) RING_TICKS;
        return 0.5f + 6f * easeOut(u);
    }

    /** Thickness of the ring: it thins out as it runs. */
    static float ringThickness(int tick) {
        float u = Math.clamp((tick - SLAM) / (float) RING_TICKS, 0, 1);
        return 1.5f * (1 - u);
    }

    /** A star from the middle of the chest's top: offset in blocks and size (0 = gone). */
    record Star(float x, float y, float z, float size) {}

    /** The tick star {@code index} pops; a little apart so they pop like bubbles one by one. */
    static int popTick(int index) {
        return POP + (index * 7) % 5;
    }

    static Star star(int index, int count, int tick) {
        int pop = popTick(index);
        if (tick < STARS || tick >= pop + 3) {
            return new Star(0, 0, 0, 0);
        }
        double angle = 2 * Math.PI * index / count + 0.4;
        float u = Math.min(1, (tick - STARS) / (float) (pop - STARS));
        float reach = (1.1f + 0.3f * (index % 3)) * easeOut(u);
        float height = 0.3f + (1.6f + 0.25f * (index % 2)) * u - 0.6f * u * u;
        float size;
        if (tick < pop) {
            size = 0.35f + 0.15f * easeOut(u);
        } else {
            // Pop: swells, then vanishes.
            size = tick == pop ? 0.7f : tick == pop + 1 ? 0.8f : 0.3f;
        }
        return new Star((float) Math.cos(angle) * reach, height, (float) Math.sin(angle) * reach, size);
    }

    /** The reward above the chest's top: height, size and turn. */
    record Reward(float lift, float size, float spin) {}

    static Reward reward(int tick) {
        if (tick < REVEAL) {
            return new Reward(0, 0, 0);
        }
        float u = Math.min(1, (tick - REVEAL) / 12f);
        float bob = u < 1 ? 0 : 0.08f * (float) Math.sin((tick - REVEAL - 12) * 0.2);
        float lift = 0.2f + 1.3f * easeOutBack(u) + bob;
        float spin = (tick - REVEAL) * (u < 1 ? 18f : 6f);
        return new Reward(lift, easeOutBack(u) * fade(tick), spin);
    }

    /** Whether magic dust rises at this tick. */
    static boolean dust(int tick) {
        return tick >= UNFREEZE && tick < FADE && tick % 2 == 0;
    }

    /** 1 until the end, then down to 0. */
    static float fade(int tick) {
        if (tick < FADE) {
            return 1;
        }
        return Math.max(0, 1 - easeOut(Math.min(1, (tick - FADE) / (float) (END - FADE))));
    }

    static float easeOut(float u) {
        float v = 1 - u;
        return 1 - v * v * v;
    }

    /** Goes a little past 1 and comes back: a springy pop. */
    static float easeOutBack(float u) {
        float c = 1.9f;
        float v = u - 1;
        return 1 + (c + 1) * v * v * v + c * v * v;
    }
}
