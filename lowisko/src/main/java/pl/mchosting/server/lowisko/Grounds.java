package pl.mchosting.server.lowisko;

/**
 * What a place does for whoever fishes there, on top of their rod and their skills: how far out it is, the groundbait in the
 * water and the birds over it. Near an island none of that helps.
 *
 * @param luck on top of the luck of the player, also over {@link Luck#MOST}, in percent
 * @param speed by how many percent a fish comes sooner
 * @param heft how much likelier heavy fish are, see {@link Fish#of}
 */
record Grounds(Reach reach, int luck, int speed, int heft) {

    /** The birds know where the fish are. */
    static final int FLOCK_LUCK = 50;

    static final int FLOCK_SPEED = 30;

    static Grounds of(Reach reach) {
        return new Grounds(reach, reach.luck, 0, reach.heft);
    }

    /** With groundbait in the water. */
    Grounds with(Groundbait thrown) {
        return plus(thrown.luck, thrown.speed, thrown.heft);
    }

    /** Under a flock of birds. */
    Grounds flock() {
        return plus(FLOCK_LUCK, FLOCK_SPEED, 0);
    }

    /** For somebody who sails with others, see {@link Stat#ZALOGA}. */
    Grounds crew(int more) {
        return plus(more, 0, 0);
    }

    /** With something else that calls heavy fish. */
    Grounds heavier(int more) {
        return plus(0, 0, more);
    }

    private Grounds plus(int moreLuck, int moreSpeed, int moreHeft) {
        return small() ? this : new Grounds(reach, luck + moreLuck, faster(moreSpeed), heft + moreHeft);
    }

    /** Two things that hurry a fish: each takes its part of the wait that is left. */
    private int faster(int more) {
        return 100 - (100 - speed) * (100 - more) / 100;
    }

    /** Only small fish live here. */
    boolean small() {
        return reach == Reach.BRZEG;
    }

    /** Ticks until the bite, from those it would take without this place. */
    int wait(int ticks) {
        return Math.max(1, ticks * (100 - speed) / 100);
    }
}
