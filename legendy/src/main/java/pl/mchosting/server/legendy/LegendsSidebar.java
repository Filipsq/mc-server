package pl.mchosting.server.legendy;

import io.papermc.paper.scoreboard.numbers.NumberFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import pl.mchosting.server.api.DailyReward;
import pl.mchosting.server.api.PlayerProfile;
import pl.mchosting.server.api.ProfileService;
import pl.mchosting.server.api.SidebarPanel;
import pl.mchosting.server.api.SidebarPanel.Banner;
import pl.mchosting.server.api.SidebarPanel.Icon;
import pl.mchosting.server.legendy.Expedition.Member;

/**
 * The board on the right in Legends: the chosen dungeon level, small pictures of the team, Legends
 * currencies, then the account part shared by every game ({@link SidebarPanel}). The board the player had
 * before (the hub's) comes back when they leave.
 */
final class LegendsSidebar {
    private record Board(Scoreboard previous, Scoreboard current, Objective previousSidebar, Objective objective) {}

    /** What the board needs to know about the player's dungeon; plain data, so the lines can be tested. */
    record Progress(int level, Battle battle) {}

    private final Map<UUID, Board> boards = new HashMap<>();
    private final Map<UUID, Boolean> packs = new HashMap<>();
    private final ProfileService profiles;
    private final Guilds guilds;
    private final Map<UUID, Expedition> rooms;

    LegendsSidebar(ProfileService profiles, Guilds guilds, Map<UUID, Expedition> rooms) {
        this.profiles = profiles;
        this.guilds = guilds;
        this.rooms = rooms;
    }

    void update(Member member) {
        Player player = member.player;
        UUID id = player.getUniqueId();
        Board board = boards.get(id);
        if (board == null || board.current() != player.getScoreboard()) {
            remove(player);
            Scoreboard previous = player.getScoreboard();
            var manager = player.getServer().getScoreboardManager();
            Scoreboard current = previous == manager.getMainScoreboard() ? manager.getNewScoreboard() : previous;
            Objective previousSidebar = current.getObjective(DisplaySlot.SIDEBAR);
            Objective objective = current.registerNewObjective(
                    "legends", Criteria.DUMMY, LegendMenu.text(SidebarPanel.title(Banner.LEGENDY, false)));
            objective.setDisplaySlot(DisplaySlot.SIDEBAR);
            objective.numberFormat(NumberFormat.blank());
            if (previous != current) player.setScoreboard(current);
            board = new Board(previous, current, previousSidebar, objective);
            boards.put(id, board);
            packs.remove(id);
        }
        boolean pack = player.hasResourcePack();
        if (!Boolean.valueOf(pack).equals(packs.put(id, pack))) {
            board.objective().displayName(LegendMenu.text(SidebarPanel.title(Banner.LEGENDY, pack)));
        }

        PlayerProfile profile = profiles == null ? null : profiles.profile(id).orElse(null);
        Expedition room = rooms.get(id);
        Battle battle = room == null ? null : room.battle;
        int level = battle != null ? battle.level : Math.min(member.roster.unlocked, Atlas.REGIONS.length * 5 - 1);
        List<String> lines = lines(
                new Progress(level, battle),
                member.roster,
                guilds.amount("points." + id),
                profile,
                player.getServer().getOnlinePlayers().size(),
                LocalDate.now(DailyReward.NETWORK_ZONE),
                pack);
        for (int i = lines.size(); i < SidebarPanel.MAX_LINES; i++) {
            var unused = board.objective().getScore("legends" + i);
            if (unused.isScoreSet()) unused.resetScore();
        }
        for (int i = 0; i < lines.size(); i++) {
            var score = board.objective().getScore("legends" + i);
            var name = LegendMenu.text(lines.get(i));
            if (!score.isScoreSet()) score.setScore(SidebarPanel.MAX_LINES - i);
            if (!name.equals(score.customName())) score.customName(name);
        }
    }

    /** Takes the board off the screen for a while and puts it back. */
    void show(Player player, boolean shown) {
        Board board = boards.get(player.getUniqueId());
        DisplaySlot slot = shown ? DisplaySlot.SIDEBAR : null;
        if (board != null && board.objective().getDisplaySlot() != slot)
            board.objective().setDisplaySlot(slot);
    }

    /** The lines of the board, top first, as MiniMessage text. */
    static List<String> lines(
            Progress progress,
            Roster roster,
            long guildPoints,
            PlayerProfile profile,
            int online,
            LocalDate today,
            boolean pack) {
        List<String> lines = new ArrayList<>();
        int level = progress.level();
        lines.add(SidebarPanel.row(
                SidebarPanel.legendyLand(level / 5, pack) + SidebarPanel.GOLD + "Poziom " + (level + 1)
                        + SidebarPanel.WHITE + " • " + Atlas.ROOMS[level % 5],
                pack));
        Battle battle = progress.battle();
        String where = battle == null
                ? Atlas.REGIONS[level / 5]
                : (battle.mode == Challenge.NORMAL ? "" : battle.mode.title + " • ")
                        + (battle.progress != null ? battle.progress : "sala " + battle.wave + "/10");
        lines.add(SidebarPanel.row(SidebarPanel.indent(pack) + SidebarPanel.LABEL + where, pack));
        if (pack) {
            List<Integer> team = roster.shownTeam(), stars = new ArrayList<>();
            for (int hero : team) stars.add(roster.stars[hero]);
            lines.add(SidebarPanel.row(SidebarPanel.team(team, stars, Roster.TEAM_MAX), pack));
            lines.add(SidebarPanel.blank(pack)); // the pictures reach into this line
        } else {
            lines.add("<gray>Drużyna: <white>" + roster.shownTeam().size() + "/" + Roster.TEAM_MAX);
        }
        lines.add(SidebarPanel.row(
                SidebarPanel.icon(Icon.CRYSTAL, pack) + SidebarPanel.LABEL + "Kryształy " + SidebarPanel.BLUE
                        + SidebarPanel.number(roster.shownGems()),
                pack));
        lines.add(SidebarPanel.labelled(
                Icon.GUILD, SidebarPanel.GREEN + SidebarPanel.number(guildPoints), pack, "Punkty gildii", "Gildia"));
        lines.add(SidebarPanel.divider(pack));
        if (profile != null) lines.addAll(SidebarPanel.footer(profile, online, today, pack));
        lines.add(SidebarPanel.bottom(pack));
        return lines;
    }

    void remove(Player player) {
        packs.remove(player.getUniqueId());
        Board board = boards.remove(player.getUniqueId());
        if (board == null) return;
        Objective displayed = board.current().getObjective(DisplaySlot.SIDEBAR);
        boolean active = displayed != null
                && displayed.getName().equals(board.objective().getName());
        board.objective().unregister();
        if (active && board.previousSidebar() != null && board.previousSidebar().getScoreboard() == board.current())
            board.previousSidebar().setDisplaySlot(DisplaySlot.SIDEBAR);
        if (board.current() != board.previous() && player.getScoreboard() == board.current())
            player.setScoreboard(board.previous());
    }
}
