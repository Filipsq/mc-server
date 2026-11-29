package pl.mchosting.server.link;

/**
 * What to do with a player who arrived from a linked server with a valid login ticket. Pure, so the
 * safety rule is tested on its own.
 *
 * <p>The rule: on a non-premium server anyone can join with any name, so "Bob was logged in over
 * there" proves only that the player owns Bob's account over there, not Bob's account here. A name
 * with no account here gets one made and is logged in. A name that already has an account here is
 * logged in without a password only once its owner has typed this server's password one time after
 * coming over (that links the two accounts); until then they're asked for it.
 */
final class LoginRules {

    enum Action {
        /** This server has no AuthMe, or the player is already logged in (an AuthMe session). */
        NOTHING,
        /** Make an account with a password we tell the player, and log them in. */
        REGISTER,
        LOG_IN,
        /** Ask for this server's password once; after it, the accounts are linked. */
        ASK_ONCE
    }

    private LoginRules() {}

    static Action decide(boolean authMeHere, boolean loggedIn, boolean registeredHere, boolean linked) {
        if (!authMeHere || loggedIn) {
            return Action.NOTHING;
        }
        if (!registeredHere) {
            return Action.REGISTER;
        }
        return linked ? Action.LOG_IN : Action.ASK_ONCE;
    }

    /**
     * Whether this server may vouch for a player leaving it: they logged in with AuthMe, or, without
     * AuthMe, the server checks accounts with Mojang (premium).
     */
    static boolean mayVouch(boolean authMeHere, boolean loggedIn, boolean onlineMode) {
        return authMeHere ? loggedIn : onlineMode;
    }
}
