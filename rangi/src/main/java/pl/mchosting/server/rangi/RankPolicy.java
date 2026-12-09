package pl.mchosting.server.rangi;

/** Who may change whose rank. Owners (and the console) may do anything, Admins only below Admin. */
final class RankPolicy {

    enum Authority {
        /** Every rank: the console, Owners and server operators. */
        ALL,
        /** Ranks below Admin, for players below Admin. */
        BELOW_ADMIN,
        NONE
    }

    enum Decision {
        OK,
        NOT_ALLOWED,
        TARGET_TOO_HIGH,
        RANK_TOO_HIGH,
        ALREADY_HAS
    }

    private RankPolicy() {}

    static Decision check(Authority authority, Rank current, Rank wanted) {
        if (authority == Authority.NONE) {
            return Decision.NOT_ALLOWED;
        }
        if (authority == Authority.BELOW_ADMIN) {
            if (current.isTop()) {
                return Decision.TARGET_TOO_HIGH;
            }
            if (wanted.isTop()) {
                return Decision.RANK_TOO_HIGH;
            }
        }
        if (current == wanted) {
            return Decision.ALREADY_HAS;
        }
        return Decision.OK;
    }
}
