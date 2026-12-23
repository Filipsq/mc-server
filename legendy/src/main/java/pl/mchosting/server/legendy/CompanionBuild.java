package pl.mchosting.server.legendy;

import pl.mchosting.server.legendy.act.Size;

/**
 * How a companion carries its weight (Fiq 2026-12-23): a small one is off at once and spins round, a big one takes its
 * time. Pure.
 *
 * @param turn degrees it turns in a 5-tick frame at most
 * @param haste how much faster it can go from one frame to the next, in blocks
 * @param delay frames it takes to notice that its player walks away, a little different for everybody
 */
record CompanionBuild(float turn, double haste, int delay) {
    static CompanionBuild of(int hero, Size size) {
        double most = Math.max(size.height(), Math.max(size.width(), size.length()));
        double heavy = Math.clamp((most - 1) / 3.5, 0, 1);
        return new CompanionBuild((float) (55 - 23 * heavy), .7 - .35 * heavy, (hero * 7 + 1) % 3);
    }
}
