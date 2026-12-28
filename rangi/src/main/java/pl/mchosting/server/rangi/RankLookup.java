package pl.mchosting.server.rangi;

import java.util.UUID;
import pl.mchosting.server.api.PlayerRank;
import pl.mchosting.server.api.RankService;

/** Lets other plugins (the Tab list) read ranks without knowing this plugin's classes. */
final class RankLookup implements RankService {

    private final RankBook book;

    RankLookup(RankBook book) {
        this.book = book;
    }

    @Override
    public PlayerRank rank(UUID playerId) {
        return describe(book.rank(playerId));
    }

    static PlayerRank describe(Rank rank) {
        return new PlayerRank(rank.id(), rank.label(), rank.color(), rank.badge(), rank.ordinal(), rank.hasTag());
    }
}
