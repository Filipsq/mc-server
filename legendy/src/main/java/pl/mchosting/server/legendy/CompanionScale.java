package pl.mchosting.server.legendy;

import pl.mchosting.server.legendy.act.Size;

/**
 * How large the companions around a player are shown. On the plaza they have their full size; in a fight the big ones
 * are a little smaller (Fiq 2026-12-23: "Na placu bez zmian. W walce moga byc trochę mniejsze"), so that they hide less
 * of it. Small ones stay as they are, and a higher form still looks bigger than the one before. An attack far from every
 * camera may show its full size. Pure, no Bukkit.
 */
final class CompanionScale {
    /** In a fight: blocks from side to side and from nose to tail, and from the feet to the top, that stay as they are. */
    static final double WIDE = 3, HIGH = 2.4;

    /** How much of what goes beyond the limit is taken away: 1 would make all the big ones equal. */
    private static final double FIRM = .4;

    /** In an attack: how far from the nearest camera it begins to grow and where it has its full size. */
    static final double GROWS = 6, FULL = 10;

    /** The most its size may change in a tick, as a share of the full one. */
    private static final double PACE = .03;

    /** The share of its full size a companion of this size is shown in. */
    static double of(Size size, boolean fight) {
        if (!fight) return 1;
        double over = Math.max(Math.max(size.width(), size.length()) / WIDE, size.height() / HIGH);
        return over <= 1 ? 1 : Math.pow(over, -FIRM);
    }

    static double of(int hero, int stars, boolean fight) {
        return of(hero, stars, fight, 1);
    }

    /** @param wish the share of its usual size its player wants to see it in ({@link CompanionSettings.Bulk}) */
    static double of(int hero, int stars, boolean fight, double wish) {
        return wish * of(Size.of(hero, stars).times(wish), fight);
    }

    /** How big a companion is as it is shown on the plaza or in a fight. */
    static Size size(int hero, int stars, boolean fight) {
        return size(hero, stars, fight, 1);
    }

    static Size size(int hero, int stars, boolean fight, double wish) {
        return Size.of(hero, stars).times(of(hero, stars, fight, wish));
    }

    /**
     * The share of its size in an attack, a tick later.
     *
     * @param now the share by now
     * @param usual the one it has beside its player
     * @param most the largest it may have
     * @param away blocks from the nearest camera of the party
     */
    static double attacking(double now, double usual, double most, double away) {
        double goal = usual + (most - usual) * Math.clamp((away - GROWS) / (FULL - GROWS), 0, 1);
        return now + Math.clamp(goal - now, -PACE, PACE);
    }

    private CompanionScale() {}
}
