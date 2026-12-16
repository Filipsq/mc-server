package pl.mchosting.server.smecz;

import pl.mchosting.server.api.MatchResult;
import pl.mchosting.server.api.MatchRewards;
import pl.mchosting.server.api.Reward;

/**
 * What a player gets after a match. Matches between players pay like every minigame ({@link
 * MatchRewards}), winners also get mcoins. Training with the bot only pays the small reward for
 * playing, and only once the match is finished, so nobody farms the bot.
 */
final class SmeczRewards {

    /** mcoins for winning a match against other players. */
    static final long WIN_MCOINS = 2;
    /** A match must have this many points in total to pay at all (no instant walkovers). */
    static final int MIN_POINTS = 5;

    record Payout(Reward reward, long mcoins) {

        static final Payout NONE = new Payout(Reward.NONE, 0);
    }

    static final int COMBO_XP = 5;

    private SmeczRewards() {}

    /**
     * @param players humans who started the match
     * @param againstBot true for a training match
     * @param won true if the player's team won
     * @param kills points the player scored with a hit (kills and aces)
     * @param combos scoring combinations the player took part in
     * @param totalPoints points of both teams together
     */
    static Payout payout(int players, boolean againstBot, boolean won, int kills, int totalPoints, int combos) {
        if (totalPoints < MIN_POINTS) {
            return Payout.NONE;
        }
        if (againstBot) {
            return new Payout(MatchRewards.rewardFor(new MatchResult(2, 2, 0)), 0);
        }
        Reward reward = MatchRewards.rewardFor(new MatchResult(Math.max(2, players), won ? 1 : 2, kills));
        return new Payout(reward.plus(new Reward((long) COMBO_XP * Math.min(10, combos), 0)), won ? WIN_MCOINS : 0);
    }
}
