package pl.mchosting.server.legendy;

import pl.mchosting.server.legendy.act.Size;

/**
 * How large the companions around a player are shown (Fiq 2026-12-23: they are not to cover the screen). Small ones
 * stay as they are; only what goes beyond a limit is drawn in, and not quite back to it, so that a higher form still
 * looks bigger than the one before. There is one size on the plaza and one in a fight, so nothing pulses while a player
 * walks; an attack far from every camera may show its full size. The gallery, the hatchery and the menus do not ask
 * here. Pure, no Bukkit.
 */
final class CompanionScale {
    /** Blocks from side to side and from nose to tail, and from the feet to the top, that need no drawing in. */
    static final double PLAZA = 3.5, PLAZA_HIGH = 2.8, FIGHT = 3, FIGHT_HIGH = 2.4;

    /** How much of what goes beyond the limit is taken away: 1 would make all the big ones equal. */
    private static final double FIRM = .8;

    /** In an attack: how far from the nearest camera it begins to grow and where it has its full size. */
    static final double GROWS = 6, FULL = 10;

    /** The most its size may change in a tick, as a share of the full one. */
    private static final double PACE = .03;

    /** The share of its full size a companion of this size is shown in. */
    static double of(Size size, boolean fight) {
        double wide = fight ? FIGHT : PLAZA, high = fight ? FIGHT_HIGH : PLAZA_HIGH;
        double over = Math.max(Math.max(size.width(), size.length()) / wide, size.height() / high);
        return over <= 1 ? 1 : Math.pow(over, -FIRM);
    }

    static double of(int hero, int stars, boolean fight) {
        return of(Size.of(hero, stars), fight);
    }

    /** How big a companion is as it is shown on the plaza or in a fight. */
    static Size size(int hero, int stars, boolean fight) {
        Size size = Size.of(hero, stars);
        return size.times(of(size, fight));
    }

    /**
     * The share of its size in an attack, a tick later.
     *
     * @param now the share by now
     * @param usual the one it has beside its player
     * @param away blocks from the nearest camera of the party
     */
    static double attacking(double now, double usual, double away) {
        double goal = usual + (1 - usual) * Math.clamp((away - GROWS) / (FULL - GROWS), 0, 1);
        return now + Math.clamp(goal - now, -PACE, PACE);
    }

    private CompanionScale() {}
}
