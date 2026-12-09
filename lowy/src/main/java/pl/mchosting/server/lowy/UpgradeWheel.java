package pl.mchosting.server.lowy;

import java.util.List;

/**
 * The banker's wheel of upgrades: a spin for hunter coins (never mcoins) that wins a boost for a
 * few minutes or, rarely, a free level of the coin multiplier. It is shown with the crate wheel.
 */
final class UpgradeWheel {

    /** A spin costs what the pen earns in this many seconds. */
    static final long PRICE_SECONDS = 300;
    /** The cheapest spin, for players whose pen earns almost nothing yet. */
    static final long MIN_PRICE = 100;

    static final Crate CRATE = new Crate(
            "kolo-ulepszen",
            "<gold><b>Koło ulepszeń",
            "SUNFLOWER",
            0,
            0,
            List.of(
                    new Crate.Entry(new CrateReward.Boost(Boosts.Kind.PIENIADZE, 200, 300), 30),
                    new Crate.Entry(new CrateReward.Boost(Boosts.Kind.PIENIADZE, 200, 600), 15),
                    new Crate.Entry(new CrateReward.Boost(Boosts.Kind.ZASIEG, 200, 300), 30),
                    new Crate.Entry(new CrateReward.Boost(Boosts.Kind.ZASIEG, 200, 600), 15),
                    new Crate.Entry(new CrateReward.Boost(Boosts.Kind.PIENIADZE, 300, 180), 8),
                    new Crate.Entry(new CrateReward.Level(Upgrade.MONETY), 2)));

    private UpgradeWheel() {}

    /** Price of one spin for a pen earning {@code incomePerSecond}. */
    static long price(long incomePerSecond) {
        return Math.max(MIN_PRICE, Money.times(incomePerSecond, PRICE_SECONDS));
    }
}
