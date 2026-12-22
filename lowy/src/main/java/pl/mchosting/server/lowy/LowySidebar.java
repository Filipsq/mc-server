package pl.mchosting.server.lowy;

import io.papermc.paper.scoreboard.numbers.NumberFormat;
import java.time.LocalDate;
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
import pl.mchosting.server.api.DailyReward;
import pl.mchosting.server.api.PlayerProfile;
import pl.mchosting.server.api.ProfileService;
import pl.mchosting.server.api.SidebarPanel;
import pl.mchosting.server.api.SidebarPanel.Banner;
import pl.mchosting.server.api.SidebarPanel.Icon;
import pl.mchosting.server.api.SidebarPanel.Picture;

/**
 * The board on the right while playing: coins, income, range, zones and boosts from crates, then the account
 * part shared by every game (level, mcoins, online). The player's previous board (the hub's) comes back when
 * they leave the game.
 */
final class LowySidebar {

    private static final String OBJECTIVE = "lowy";

    private static final class Board {
        final Scoreboard previous;
        final Scoreboard scoreboard;
        final Objective objective;
        final List<String> shown = new ArrayList<>();
        Boolean pack;

        Board(Scoreboard previous, Scoreboard scoreboard, Objective objective) {
            this.previous = previous;
            this.scoreboard = scoreboard;
            this.objective = objective;
        }
    }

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
        Objective objective = scoreboard.registerNewObjective(
                OBJECTIVE, Criteria.DUMMY, Text.text(SidebarPanel.title(Banner.LOWY, false)));
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        objective.numberFormat(NumberFormat.blank());
        glow.attach(scoreboard);
        boards.put(player.getUniqueId(), new Board(player.getScoreboard(), scoreboard, objective));
        player.setScoreboard(scoreboard);
        update(player, hunter);
    }

    /** Takes the board away and gives back the one the player had before. */
    void hide(Player player) {
        Board board = boards.remove(player.getUniqueId());
        if (board == null) {
            return;
        }
        glow.detach(board.scoreboard);
        if (player.isOnline() && player.getScoreboard() == board.scoreboard) {
            player.setScoreboard(board.previous);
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
            glow.detach(board.scoreboard);
        }
    }

    void update(Player player, Hunter hunter) {
        Board board = boards.get(player.getUniqueId());
        if (board == null) {
            return;
        }
        noCollisions(board.scoreboard, player);
        boolean pack = player.hasResourcePack();
        if (board.pack == null || board.pack != pack) {
            board.pack = pack; // the pack loads a moment after joining: then the frame comes in
            board.objective.displayName(Text.text(SidebarPanel.title(Banner.LOWY, pack)));
        }
        ProfileService profiles = server.getServicesManager().load(ProfileService.class);
        PlayerProfile profile =
                profiles == null ? null : profiles.profile(player.getUniqueId()).orElse(null);
        List<String> lines =
                lines(hunter, profile, server.getOnlinePlayers().size(), LocalDate.now(DailyReward.NETWORK_ZONE), pack);
        List<String> shown = board.shown;
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (i < shown.size() && shown.get(i).equals(line)) {
                continue;
            }
            Score score = board.objective.getScore("line" + i);
            score.setScore(100 - i); // by place only, so a line that comes or goes keeps the order
            score.customName(Text.text(line));
            if (i < shown.size()) {
                shown.set(i, line);
            } else {
                shown.add(line);
            }
        }
        for (int i = shown.size() - 1; i >= lines.size(); i--) {
            board.scoreboard.resetScores("line" + i);
            shown.remove(i);
        }
    }

    /** The lines of the board, top first, in the frame shared by every game ({@link SidebarPanel}). */
    static List<String> lines(Hunter hunter, PlayerProfile profile, int online, LocalDate today, boolean pack) {
        List<String> lines = new ArrayList<>();
        Zone zone = hunter.farthestZone();
        Optional<Zone> next = zone.next();
        lines.add(row(
                SidebarPanel.picture(Picture.COINS, pack) + SidebarPanel.GOLD + Money.format(hunter.money()), pack));
        lines.add(row(
                SidebarPanel.indent(pack) + SidebarPanel.GREEN + "+" + Money.format(hunter.incomePerSecond()) + "/s"
                        + boost(hunter, Boosts.Kind.PIENIADZE),
                pack));
        // The zone's own landscape beside its name and the next zone.
        lines.add(row(
                SidebarPanel.lowyLand(zone.ordinal(), pack) + SidebarPanel.bright(zone.color()) + zone.displayName(),
                pack));
        lines.add(row(
                SidebarPanel.indent(pack)
                        + next.map(after -> SidebarPanel.LABEL + "dalej: " + SidebarPanel.bright(after.color())
                                        + after.displayName())
                                .orElse(SidebarPanel.LABEL + "ostatnia kraina"),
                pack));
        // The range the next zone needs, unless a crate boost takes that place (both do not fit the frame).
        String rangeBoost = boost(hunter, Boosts.Kind.ZASIEG);
        String target = rangeBoost.isEmpty()
                ? next.map(after -> SidebarPanel.LABEL + "/" + Money.format(after.requiredRange()))
                        .orElse("")
                : rangeBoost;
        String icon = SidebarPanel.icon(Icon.RANGE, pack);
        String range = SidebarPanel.BLUE + Money.format(hunter.range()) + target;
        String named = row(icon + SidebarPanel.LABEL + "Zasięg " + range, pack);
        lines.add(SidebarPanel.fits(named) ? named : row(icon + range, pack));
        lines.add(row(
                SidebarPanel.icon(Icon.PAW, pack) + SidebarPanel.LABEL + "Złapane " + SidebarPanel.WHITE
                        + Money.format(hunter.caught()) + SidebarPanel.DIM + " • " + SidebarPanel.BLUE
                        + hunter.book().pagesDone() + "/" + Zone.values().length,
                pack));
        lines.add(row(
                SidebarPanel.icon(Icon.CLOVER, pack) + SidebarPanel.LABEL + "Szczęście " + SidebarPanel.GOLD + "×"
                        + Menus.decimal(hunter.luck()) + boost(hunter, Boosts.Kind.SZCZESCIE),
                pack));
        if (hunter.rebirths() > 0) {
            lines.add(row(
                    SidebarPanel.icon(Icon.REBIRTH, pack)
                            + Text.paint(Rebirth.color(hunter.rebirths()), Rebirth.title(hunter.rebirths())),
                    pack));
        }
        lines.add(SidebarPanel.divider(pack));
        if (profile != null) {
            lines.addAll(SidebarPanel.footer(profile, online, today, pack));
        }
        lines.add(SidebarPanel.bottom(pack));
        return lines;
    }

    private static String row(String content, boolean pack) {
        return SidebarPanel.row(content, pack);
    }

    /** A working boost from a crate, " ×2 9:41", or nothing. */
    static String boost(Hunter hunter, Boosts.Kind kind) {
        int multiplier = hunter.boosts().multiplier(kind);
        if (multiplier == Boosts.NONE) {
            return "";
        }
        return SidebarPanel.PINK + " " + Boosts.format(multiplier) + SidebarPanel.LABEL + " "
                + Boosts.clock(hunter.boosts().secondsLeft(kind));
    }
}
