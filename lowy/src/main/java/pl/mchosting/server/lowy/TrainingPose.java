package pl.mchosting.server.lowy;

/**
 * How the weapon in the hand looks while it shoots by itself at the range. The resource pack has a
 * model of every weapon for each pose ({@code resourcepack/lowy_trening.py}): a bow is drawn, a
 * crossbow loaded, a gun kicks and is reloaded, a thrown trident comes back.
 */
enum TrainingPose {
    KICK(0),
    REST(2),
    PULL_1(5),
    PULL_2(9),
    PULL_3(13),
    LOADED(17);

    /** The pose starts this many ticks after a shot. */
    private final int from;

    TrainingPose(int from) {
        this.from = from;
    }

    /** The pose {@code load} ticks after a shot, see {@link TrainingDrill#load()}. */
    static TrainingPose at(int load) {
        TrainingPose now = KICK;
        for (TrainingPose pose : values()) {
            if (load >= pose.from) {
                now = pose;
            }
        }
        return now;
    }
}
