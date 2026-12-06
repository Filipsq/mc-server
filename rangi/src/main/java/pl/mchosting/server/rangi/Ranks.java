package pl.mchosting.server.rangi;

import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachment;
import org.bukkit.plugin.Plugin;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

/**
 * Puts ranks on online players: the permissions of the rank, the Tab list name and the tag above
 * the head. The tag comes from a scoreboard team, and the hub and games give players their own
 * scoreboards for the sidebar, so the rank teams are copied onto every scoreboard someone looks at.
 */
final class Ranks {

    private static final String TEAM_PREFIX = "ranga_";

    private final Plugin plugin;
    private final Server server;
    private final RankBook book;
    private final Map<UUID, PermissionAttachment> attachments = new HashMap<>();

    Ranks(Plugin plugin, RankBook book) {
        this.plugin = plugin;
        this.server = plugin.getServer();
        this.book = book;
    }

    RankBook book() {
        return book;
    }

    Rank rank(Player player) {
        return book.rank(player.getUniqueId());
    }

    /** Changes the rank and shows it right away if the player is online. */
    void set(UUID id, String name, Rank rank) {
        book.set(id, name, rank);
        Player player = server.getPlayer(id);
        if (player != null) {
            apply(player);
        }
    }

    /** Gives an online player the permissions, Tab name and head tag of their rank. */
    void apply(Player player) {
        book.rename(player.getUniqueId(), player.getName());
        Rank rank = rank(player);

        PermissionAttachment old = attachments.remove(player.getUniqueId());
        if (old != null) {
            old.remove();
        }
        if (!rank.permissions().isEmpty() || !rank.denied().isEmpty()) {
            PermissionAttachment attachment = player.addAttachment(plugin);
            rank.permissions().forEach(permission -> attachment.setPermission(permission, true));
            // An explicit false wins over the default permissions of operators.
            rank.denied().forEach(permission -> attachment.setPermission(permission, false));
            attachments.put(player.getUniqueId(), attachment);
        }
        // Commands like /hubadmin appear or disappear in the player's command list.
        player.updateCommands();

        player.playerListName(Text.nick(rank, player.getName()));
        syncTeams();
    }

    void forget(Player player) {
        PermissionAttachment old = attachments.remove(player.getUniqueId());
        if (old != null) {
            old.remove();
        }
    }

    /**
     * Makes sure every scoreboard a player looks at has the rank teams with the right players in
     * them. Cheap when nothing changed, so it also runs every second to catch new sidebars.
     */
    void syncTeams() {
        Set<Scoreboard> boards = Collections.newSetFromMap(new IdentityHashMap<>());
        boards.add(server.getScoreboardManager().getMainScoreboard());
        for (Player player : server.getOnlinePlayers()) {
            boards.add(player.getScoreboard());
        }
        for (Scoreboard board : boards) {
            for (Player player : server.getOnlinePlayers()) {
                Team team = team(board, rank(player));
                if (!team.hasEntry(player.getName())) {
                    team.addEntry(player.getName());
                }
            }
        }
    }

    /** The team of a rank on a board. The number in the name sorts the Tab list by rank. */
    private static Team team(Scoreboard board, Rank rank) {
        String name = TEAM_PREFIX + rank.ordinal() + "_" + rank.id();
        Team team = board.getTeam(name);
        if (team == null) {
            team = board.registerNewTeam(name);
            team.prefix(Text.prefix(rank));
            team.color(Text.teamColor(rank));
        }
        return team;
    }
}
