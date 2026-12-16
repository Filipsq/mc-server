package pl.mchosting.server.lowy;

import io.papermc.paper.scoreboard.numbers.NumberFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

/**
 * The board on the right while playing: coins, income, range, zones and boosts from crates. The player's previous
 * board (the hub's) comes back when they leave the game.
 */
final class LowySidebar {

    private static final String OBJECTIVE = "lowy";
    private static final String TITLE = "<gold><b>ŁOWCY OKAZÓW</b>";

    private record Board(Scoreboard previous, Scoreboard scoreboard, Objective objective, List<String> shown) {}

    private final Server server;
    private final GlowTeams glow;
    private final Map<UUID, Board> boards = new HashMap<>();

    LowySidebar(Server server, GlowTeams glow) {
        this.server = server;
        this.glow = glow;
    }

    void show(Player player, Hunter hunter) {
        if (boards.containsKey(player.getUniqueId())) {
            update(player, hunter);
            return;
        }
        Scoreboard scoreboard = server.getScoreboardManager().getNewScoreboard();
        Objective objective = scoreboard.registerNewObjective(OBJECTIVE, Criteria.DUMMY, Text.text(TITLE));
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        objective.numberFormat(NumberFormat.blank());
        glow.attach(scoreboard);
        boards.put(player.getUniqueId(), new Board(player.getScoreboard(), scoreboard, objective, new ArrayList<>()));
        player.setScoreboard(scoreboard);
        update(player, hunter);
    }

    /** Takes the board away and gives back the one the player had before. */
    void hide(Player player) {
        Board board = boards.remove(player.getUniqueId());
        if (board == null) {
            return;
        }
        glow.detach(board.scoreboard());
        if (player.isOnline() && player.getScoreboard() == board.scoreboard()) {
            player.setScoreboard(board.previous());
        }
    }

    /**
     * Nobody pushes anybody in Łowcy (Fiq, 8.12): the client pushes the player away from mobs and
     * players by the collision rule of the player's own team on their own board. So every team on
     * the game's board (ranks, glow colours) never collides, and a player without a team gets one.
     * Checked with every sidebar update, because other plugins may add teams later.
     */
    private static void noCollisions(Scoreboard scoreboard, Player player) {
        if (scoreboard.getEntryTeam(player.getName()) == null) {
            GlowTeams.ghostTeam(scoreboard).addEntry(player.getName());
        }
        for (Team team : scoreboard.getTeams()) {
            if (team.getOption(Team.Option.COLLISION_RULE) != Team.OptionStatus.NEVER) {
                team.setOption(Team.Option.COLLISION_RULE, Team.OptionStatus.NEVER);
            }
        }
    }

    void forget(UUID playerId) {
        Board board = boards.remove(playerId);
        if (board != null) {
            glow.detach(board.scoreboard());
        }
    }

    void update(Player player, Hunter hunter) {
        Board board = boards.get(player.getUniqueId());
        if (board == null) {
            return;
        }
        noCollisions(board.scoreboard(), player);
        List<String> lines = lines(hunter);
        List<String> shown = board.shown();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (i < shown.size() && shown.get(i).equals(line)) {
                continue;
            }
            Score score = board.objective().getScore("line" + i);
            score.setScore(lines.size() - i);
            score.customName(Text.text(line));
            if (i < shown.size()) {
                shown.set(i, line);
            } else {
                shown.add(line);
            }
        }
        for (int i = shown.size() - 1; i >= lines.size(); i--) {
            board.scoreboard().resetScores("line" + i);
            shown.remove(i);
        }
    }

    /** The lines of the board, top first. */
    static List<String> lines(Hunter hunter) {
        List<String> lines = new ArrayList<>();
        Zone zone = hunter.farthestZone();
        Optional<Zone> next = zone.next();
        lines.add(" ");
        lines.add("<gray>Monety");
        lines.add(" <gold>⛁ " + Money.format(hunter.money()));
        lines.add(" <green>+" + Money.format(hunter.incomePerSecond()) + " ⛁/s" + boost(hunter, Boosts.Kind.PIENIADZE));
        lines.add("  ");
        lines.add("<gray>Zasięg");
        lines.add(" <aqua>" + Text.number(hunter.range()) + boost(hunter, Boosts.Kind.ZASIEG));
        lines.add(" <" + zone.color() + ">" + zone.displayName());
        next.ifPresent(zoneAfter -> lines.add(" <dark_gray>dalej: <" + zoneAfter.color() + ">" + zoneAfter.displayName()
                + " <gray>" + Text.number(zoneAfter.requiredRange())));
        lines.add("   ");
        lines.add("<gray>Złapane: <white>" + Text.number(hunter.caught()) + " <dark_gray>• <gray>Księga <aqua>"
                + hunter.book().pagesDone() + "/" + Zone.values().length);
        lines.add("<gray>Szczęście: <yellow>×" + Menus.decimal(hunter.luck()) + boost(hunter, Boosts.Kind.SZCZESCIE));
        if (hunter.rebirths() > 0) {
            lines.add(Text.paint(Rebirth.color(hunter.rebirths()), "✦ " + Rebirth.title(hunter.rebirths())));
        }
        lines.add("    ");
        lines.add("<dark_gray>/lowy wyjdz • mchosting.pl");
        return lines;
    }

    /** A working boost from a crate, " ×2 9:41", or nothing. */
    static String boost(Hunter hunter, Boosts.Kind kind) {
        int multiplier = hunter.boosts().multiplier(kind);
        if (multiplier == Boosts.NONE) {
            return "";
        }
        return " <light_purple>" + Boosts.format(multiplier) + " <gray>"
                + Boosts.clock(hunter.boosts().secondsLeft(kind));
    }
}
