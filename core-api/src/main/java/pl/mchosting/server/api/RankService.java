package pl.mchosting.server.api;

import java.util.UUID;

/** Players' ranks, from the ranks plugin through Bukkit's services manager. Main thread only. */
public interface RankService {

    /** The rank of a player, the plain player rank for someone without one. */
    PlayerRank rank(UUID playerId);
}
