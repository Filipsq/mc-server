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

    private static final String GHOSTS = "lowy_kompani";

    private final Set<Scoreboard> boards = new HashSet<>();
    private final Map<String, NamedTextColor> entries = new HashMap<>();
    /** Entities nobody bumps into (the helper team): a team that never collides, on every board. */
    private final Set<String> ghosts = new HashSet<>();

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

    /**
     * The entry never pushes or is pushed by players. Players push themselves away from mobs on
     * their own screen, so {@code setCollidable(false)} alone is not enough: the client reads the
     * collision rule of the mob's team.
     */
    void ghost(String entry) {
        if (ghosts.add(entry)) {
            for (Scoreboard board : boards) {
                ghostTeam(board).addEntry(entry);
            }
        }
    }

    void unghost(String entry) {
        if (ghosts.remove(entry)) {
            for (Scoreboard board : boards) {
                Team team = board.getTeam(GHOSTS);
                if (team != null) {
                    team.removeEntry(entry);
                }
            }
        }
    }

    /** A new board gets all teams with their current entries. */
    void attach(Scoreboard board) {
        boards.add(board);
        entries.forEach((entry, color) -> team(board, color).addEntry(entry));
        ghosts.forEach(entry -> ghostTeam(board).addEntry(entry));
    }

    /** The team that never collides, on this board (made the first time). */
    static Team ghostTeam(Scoreboard board) {
        Team team = board.getTeam(GHOSTS);
        if (team == null) {
            team = board.registerNewTeam(GHOSTS);
            team.setOption(Team.Option.COLLISION_RULE, Team.OptionStatus.NEVER);
        }
        return team;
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
        if (team.getOption(Team.Option.COLLISION_RULE) != Team.OptionStatus.NEVER) {
            team.setOption(Team.Option.COLLISION_RULE, Team.OptionStatus.NEVER);
        }
        return team;
    }

    static NamedTextColor color(Finish finish) {
        return switch (finish) {
            case ZWYKLY -> NamedTextColor.WHITE;
            case SREBRNY -> NamedTextColor.GRAY;
            case MIEDZIANY -> NamedTextColor.GOLD;
            case ZLOTY -> NamedTextColor.GOLD;
            case RUBINOWY -> NamedTextColor.RED;
            case SZMARAGDOWY -> NamedTextColor.GREEN;
            case DIAMENTOWY -> NamedTextColor.AQUA;
            case SZAFIROWY -> NamedTextColor.BLUE;
            case NETHERYTOWY -> NamedTextColor.DARK_PURPLE;
            case TECZOWY -> NamedTextColor.LIGHT_PURPLE;
            case GWIEZDNY -> NamedTextColor.YELLOW;
            case ZORZOWY -> NamedTextColor.DARK_AQUA;
            case PUSTKOWY -> NamedTextColor.LIGHT_PURPLE;
            case GALAKTYCZNY -> NamedTextColor.BLUE;
        };
    }
}
