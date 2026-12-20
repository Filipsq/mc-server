package pl.mchosting.server.legendy.rig;

/** What an enemy is doing, as far as its animation is concerned. */
public enum Motion {
    IDLE(4),
    WALK(3),
    RUN(2),
    TARGET_ACQUIRED(2),
    ATTACK_WINDUP(3),
    ATTACK(2),
    ATTACK_RECOVERY(3),
    HURT(2),
    STUNNED(4),
    DEATH(2);

    /** Ticks between two poses sent to the players; the client blends the frames in between. */
    public final int interval;

    Motion(int interval) {
        this.interval = interval;
    }
}
