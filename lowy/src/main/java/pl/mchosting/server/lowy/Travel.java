package pl.mchosting.server.lowy;

import java.math.BigInteger;
import java.util.Optional;

/**
 * Travelling between the zones with the compass of the hotbar. For free the camera of aiming mode
 * lands one zone before the chosen one, so the player still flies the last stretch; the fast jump
 * lands right in the chosen zone and costs hunter coins (never mcoins: it is a help in the game).
 */
final class Travel {

    /** The fast jump costs this many seconds of the player's income... */
    static final long INCOME_SECONDS = 30;
    /** ...but at least this much. */
    static final long MIN_PRICE = 500;
    /** Blocks past the start of a zone where the camera lands. */
    static final double LANDING_DEPTH = 4;

    private Travel() {}

    static BigInteger jumpPrice(BigInteger incomePerSecond) {
        return incomePerSecond.multiply(BigInteger.valueOf(INCOME_SECONDS)).max(BigInteger.valueOf(MIN_PRICE));
    }

    /** The zone a free trip to {@code zone} lands in: the one before it, if there is one. */
    static Optional<Zone> freeLanding(Zone zone) {
        return zone.ordinal() == 0 ? Optional.empty() : Optional.of(Zone.values()[zone.ordinal() - 1]);
    }

    /** The z where the camera lands in a zone, or at the stand for {@code empty}. */
    static double landingZ(Optional<Zone> zone) {
        return zone.map(found -> Layout.zoneStartZ(found) + LANDING_DEPTH).orElse(Layout.AIM_START_Z);
    }
}
