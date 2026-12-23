package pl.mchosting.server.legendy;

/**
 * Who may ask a player to play in two. Everything is allowed until the player turns it off, so only what is off is
 * saved.
 *
 * @param friends friends may send invitations
 * @param others everybody else may send invitations
 * @param walkIn friends may come to the player's Colosseum without asking (the friends menu, "join")
 */
record DuoPrivacy(boolean friends, boolean others, boolean walkIn) {
    static final DuoPrivacy OPEN = new DuoPrivacy(true, true, true);

    private static final int NO_FRIENDS = 1, NO_OTHERS = 2, NO_WALK_IN = 4;

    /** The settings saved as {@code off}: one bit for everything that is turned off. */
    static DuoPrivacy of(int off) {
        return new DuoPrivacy((off & NO_FRIENDS) == 0, (off & NO_OTHERS) == 0, (off & NO_WALK_IN) == 0);
    }

    int off() {
        return (friends ? 0 : NO_FRIENDS) | (others ? 0 : NO_OTHERS) | (walkIn ? 0 : NO_WALK_IN);
    }

    /** Whether a player who is (or is not) a friend may send an invitation. */
    boolean allows(boolean friend) {
        return friend ? friends : others;
    }

    DuoPrivacy toggleFriends() {
        return new DuoPrivacy(!friends, others, walkIn);
    }

    DuoPrivacy toggleOthers() {
        return new DuoPrivacy(friends, !others, walkIn);
    }

    DuoPrivacy toggleWalkIn() {
        return new DuoPrivacy(friends, others, !walkIn);
    }
}
