package pl.mchosting.server.legendy;

import io.papermc.paper.scoreboard.numbers.NumberFormat;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import pl.mchosting.server.api.PlayerProfile;
import pl.mchosting.server.api.ProfileService;
import pl.mchosting.server.legendy.Expedition.Member;

final class LegendsSidebar {
    private record Board(Scoreboard previous, Scoreboard current, Objective previousSidebar, Objective objective) {}

    private final Map<UUID, Board> boards = new HashMap<>();
    private final java.text.NumberFormat numbers =
            java.text.NumberFormat.getIntegerInstance(Locale.forLanguageTag("pl-PL"));
    private final ProfileService profiles;
    private final Guilds guilds;

    LegendsSidebar(ProfileService profiles, Guilds guilds) {
        this.profiles = profiles;
        this.guilds = guilds;
    }

    void update(Member member, Expedition room) {
        Player player = member.player;
        UUID id = player.getUniqueId();
        Board board = boards.get(id);
        if (board == null || board.current() != player.getScoreboard()) {
            remove(player);
            Scoreboard previous = player.getScoreboard();
            var manager = player.getServer().getScoreboardManager();
            Scoreboard current = previous == manager.getMainScoreboard() ? manager.getNewScoreboard() : previous;
            Objective previousSidebar = current.getObjective(DisplaySlot.SIDEBAR);
            Objective objective =
                    current.registerNewObjective("legends", Criteria.DUMMY, LegendMenu.text("<gold><bold>✦ LEGENDY"));
            objective.setDisplaySlot(DisplaySlot.SIDEBAR);
            objective.numberFormat(NumberFormat.blank());
            if (previous != current) player.setScoreboard(current);
            board = new Board(previous, current, previousSidebar, objective);
            boards.put(id, board);
        }

        PlayerProfile profile = profiles == null ? null : profiles.profile(id).orElse(null);
        var lines = new java.util.ArrayList<>(List.of(
                LegendMenu.text("<aqua><bold>WALUTY LEGEND"),
                currency(player, 0, "<aqua>◆ ", "Kryształy", numbers.format(member.roster.gems)),
                currency(player, 1, "<green>⚑ ", "Punkty gildii", numbers.format(guilds.amount("points." + id))),
                net.kyori.adventure.text.Component.empty(),
                LegendMenu.text("<gold><bold>WALUTY SERWERA"),
                currency(player, 2, "<yellow>● ", "Monety", profile == null ? "…" : numbers.format(profile.coins())),
                currency(
                        player,
                        3,
                        "<light_purple>✦ ",
                        "MCoins",
                        profile == null ? "…" : numbers.format(profile.mcoins()))));
        if (room.battle != null) LegendsHud.append(lines, member, room);
        for (int i = lines.size(); i < 15; i++) {
            var unused = board.objective().getScore("legends" + i);
            if (unused.isScoreSet()) unused.resetScore();
        }
        for (int i = 0; i < lines.size(); i++) {
            var score = board.objective().getScore("legends" + i);
            var name = lines.get(i);
            if (!score.isScoreSet()) score.setScore(15 - i);
            if (!name.equals(score.customName())) score.customName(name);
        }
    }

    private net.kyori.adventure.text.Component currency(
            Player player, int icon, String fallback, String label, String balance) {
        return LegendsUi.currency(player, icon, fallback)
                .append(LegendMenu.text("<white>" + label + "  <yellow><bold>" + balance));
    }

    void remove(Player player) {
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
