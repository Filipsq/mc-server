package pl.mchosting.server.lowy;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

/**
 * Glow colours of the animals in the pens. A glow takes its colour from the entity's team, and a
 * player only sees the teams of their own scoreboard, so the same teams are kept on the main
 * scoreboard and on the game's sidebar boards of all players.
 */
final class GlowTeams {

    private final Set<Scoreboard> boards = new HashSet<>();
    private final Map<String, NamedTextColor> entries = new HashMap<>();

    GlowTeams(Scoreboard main) {
        boards.add(main);
    }

    void add(Finish finish, String entry) {
        add(color(finish), entry);
    }

    /** Glows the entry in this colour; an entry already glowing changes its colour. */
    void add(NamedTextColor color, String entry) {
        if (color.equals(entries.put(entry, color))) {
            return;
        }
        for (Scoreboard board : boards) {
            team(board, color).addEntry(entry);
        }
    }

    void remove(String entry) {
        if (entries.remove(entry) == null) {
            return;
        }
        for (Scoreboard board : boards) {
            Team team = board.getEntryTeam(entry);
            if (team != null) {
                team.removeEntry(entry);
            }
        }
    }

    /** A new board gets all teams with their current entries. */
    void attach(Scoreboard board) {
        boards.add(board);
        entries.forEach((entry, color) -> team(board, color).addEntry(entry));
    }

    void detach(Scoreboard board) {
        boards.remove(board);
    }

    private static Team team(Scoreboard board, NamedTextColor color) {
        String name = "lowy_" + color;
        Team team = board.getTeam(name);
        if (team == null) {
            team = board.registerNewTeam(name);
            team.color(color);
        }
        return team;
    }

    static NamedTextColor color(Finish finish) {
        return switch (finish) {
            case ZWYKLY -> NamedTextColor.WHITE;
            case SREBRNY -> NamedTextColor.GRAY;
            case ZLOTY -> NamedTextColor.GOLD;
            case SZMARAGDOWY -> NamedTextColor.GREEN;
            case DIAMENTOWY -> NamedTextColor.AQUA;
            case NETHERYTOWY -> NamedTextColor.DARK_PURPLE;
            case TECZOWY -> NamedTextColor.LIGHT_PURPLE;
            case GWIEZDNY -> NamedTextColor.YELLOW;
            case GALAKTYCZNY -> NamedTextColor.BLUE;
        };
    }
}
