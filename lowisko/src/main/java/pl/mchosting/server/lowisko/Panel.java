package pl.mchosting.server.lowisko;

import io.papermc.paper.scoreboard.numbers.NumberFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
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
 * The board on the right: shells and the fish on board, where the player is, the album of these waters and what bites here,
 * what the next rod and the next boat cost, the map and the task of a new player or later the tavern, then the part shared by every
 * game. The board the player had before comes back when they leave.
 */
final class Panel implements Part {

    /** Ticks between two looks at what changed. */
    private static final int PACE = 10;

    private static final String FREE = "lowisko_wolni";

    /** What somebody looks at while the board is away: with a big interface it hides nearly half of the screen. */
    enum Sight {
        /** A fight with the camera beside them, see {@link TussleShow}. */
        FIGHT,
        /** A big fish on the line, its picture and the last words about it, see {@link Giants}. */
        GIANT,
        /** The boat goes down, see {@link Drowning}. */
        WAVES,
        /** Words across the middle of the screen, see {@link Cheers}. */
        WORDS
    }

    /** So many pixels has a small screen for words in its middle, if the board stays beside them. */
    private static final int BESIDE = 140;

    /** Ticks in which whoever comes in reads the name of the game, see {@link Angler#welcome}. */
    private static final int WELCOME = 118;

    private static final class Board {
        /** What the player gets back; the hub may bring a newer one while they already play. */
        Scoreboard before;

        final Scoreboard own;
        final Objective lines;
        final List<String> shown = new ArrayList<>();
        final Set<Sight> sights = EnumSet.noneOf(Sight.class);
        Boolean pack;

        /** The tick from which there are no words in front of the board any more. */
        int free;

        Board(Scoreboard before, Scoreboard own, Objective lines) {
            this.before = before;
            this.own = own;
            this.lines = lines;
        }
    }

    private final LowiskoPlugin game;
    private final Map<UUID, Board> boards = new HashMap<>();
    private int now;

    Panel(LowiskoPlugin game) {
        this.game = game;
    }

    /** The board goes away for something to look at, and comes back when nothing of that is left. */
    void away(Player player, Sight sight, boolean on) {
        Board board = boards.get(player.getUniqueId());
        if (board != null && (on ? board.sights.add(sight) : board.sights.remove(sight))) {
            turn(player);
        }
    }

    /** Words that would lie over the board send it away as long as they are there. */
    void gives(Player player, String above, String below, int ticks) {
        Board board = boards.get(player.getUniqueId());
        if (board != null && Texts.across(above, below) > BESIDE) {
            board.free = now + ticks;
            away(player, Sight.WORDS, true);
        }
    }

    /** Puts the board up or takes it down, as it has to be now. */
    void turn(Player player) {
        Board board = boards.get(player.getUniqueId());
        if (board == null) {
            return;
        }
        DisplaySlot slot = board.sights.isEmpty() && !game.lessons().hidesBoard(player) ? DisplaySlot.SIDEBAR : null;
        // Every line is sent again whenever the slot is set, also when it is the same one.
        if (board.lines.getDisplaySlot() != slot) {
            board.lines.setDisplaySlot(slot);
        }
    }

    @Override
    public void join(Player player, Journal journal) {
        Scoreboard own = game.getServer().getScoreboardManager().getNewScoreboard();
        Objective lines = own.registerNewObjective(
                "lowisko", Criteria.DUMMY, Texts.text(SidebarPanel.title(Banner.LOWISKO, false)));
        lines.numberFormat(NumberFormat.blank());
        // Nobody pushes anybody off a pier or out of a boat: a player's own client asks the board it was given.
        Team free = own.registerNewTeam(FREE);
        free.setOption(Team.Option.COLLISION_RULE, Team.OptionStatus.NEVER);
        free.addEntry(player.getName());
        Board board = new Board(player.getScoreboard(), own, lines);
        board.sights.add(Sight.WORDS);
        board.free = now + WELCOME;
        boards.put(player.getUniqueId(), board);
        player.setScoreboard(own);
        update(player, journal);
    }

    @Override
    public void tick() {
        now++;
    }

    @Override
    public void tick(Player player, Journal journal) {
        Board board = boards.get(player.getUniqueId());
        if (board != null && now >= board.free) {
            away(player, Sight.WORDS, false);
        }
        // Everybody has their own tick, so a full sea does not write all boards at once.
        if ((now + player.getEntityId()) % PACE == 0) {
            update(player, journal);
        }
    }

    @Override
    public void leave(Player player) {
        Board board = boards.remove(player.getUniqueId());
        if (board != null && player.isOnline() && player.getScoreboard() == board.own) {
            player.setScoreboard(board.before);
        }
    }

    private void update(Player player, Journal journal) {
        Board board = boards.get(player.getUniqueId());
        if (board == null) {
            return;
        }
        if (player.getScoreboard() != board.own) {
            // The hub shows its board when the account has loaded, also to somebody who was quicker than that.
            board.before = player.getScoreboard();
            player.setScoreboard(board.own);
        }
        boolean pack = player.hasResourcePack();
        if (board.pack == null || board.pack != pack) {
            board.pack = pack; // the pack loads a moment after joining: then the frame comes in
            board.lines.displayName(Texts.text(SidebarPanel.title(Banner.LOWISKO, pack)));
        }
        ProfileService profiles = game.getServer().getServicesManager().load(ProfileService.class);
        PlayerProfile profile =
                profiles == null ? null : profiles.profile(player.getUniqueId()).orElse(null);
        Location at = player.getLocation();
        Optional<Patch> patch = game.groundbaits()
                .at(at.getX(), at.getZ())
                .or(() -> game.groundbaits().calm(at.getX(), at.getZ()));
        List<String> lines = lines(
                journal,
                at.getX(),
                at.getZ(),
                bites(
                        game.reach(at.getX(), at.getZ()),
                        patch,
                        patch.map(game.groundbaits()::left).orElse(0),
                        game.birds().over(at.getX(), at.getZ())),
                game.strays().errand(player, journal).map(errand -> errand.row(pack)),
                profile,
                game.getServer().getOnlinePlayers().size(),
                LocalDate.now(DailyReward.NETWORK_ZONE),
                pack);
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (i < board.shown.size() && board.shown.get(i).equals(line)) {
                continue;
            }
            Score score = board.lines.getScore("line" + i);
            score.setScore(100 - i); // by place only, so a line that comes or goes keeps the order
            score.customName(Texts.text(line));
            if (i < board.shown.size()) {
                board.shown.set(i, line);
            } else {
                board.shown.add(line);
            }
        }
        for (int i = board.shown.size() - 1; i >= lines.size(); i--) {
            board.own.resetScores("line" + i);
            board.shown.remove(i);
        }
    }

    /** The island whose waters these are, and how much of its album is full. */
    private static void waters(List<String> lines, Journal journal, double x, double z, boolean pack) {
        Island island = Sea.zone(x, z);
        boolean there = !Sea.open(x, z);
        // Out on the sea an island that nobody has seen yet keeps its name for itself.
        boolean known = there || Voyage.knows(journal, island);
        String colour = SidebarPanel.bright(String.format("#%06x", island.colour));
        lines.add(SidebarPanel.row(
                SidebarPanel.lowiskoLand(there ? island.ordinal() : Island.values().length, pack)
                        + (there ? colour + island.label : SidebarPanel.BLUE + Sea.reach(x, z).label),
                pack));
        lines.add(SidebarPanel.row(
                SidebarPanel.indent(pack)
                        + (!there && journal.hoard.complete()
                                ? SidebarPanel.GOLD + "★ " + Loot.TITLE
                                : journal.album.species(island) >= Island.SPECIES
                                        ? SidebarPanel.GOLD + "★ " + island.title
                                        : SidebarPanel.LABEL
                                                + (known
                                                        ? "Album " + SidebarPanel.WHITE + journal.album.species(island)
                                                                + SidebarPanel.LABEL + "/" + Island.SPECIES
                                                        : "nieznane wody")),
                pack));
    }

    /** In a settlement the album has nothing to say; the house has. */
    private static void settlement(List<String> lines, Home home, boolean pack) {
        lines.add(SidebarPanel.row(
                SidebarPanel.lowiskoLand(Island.PORT.ordinal(), pack) + SidebarPanel.GOLD + "Osada graczy", pack));
        lines.add(SidebarPanel.row(
                SidebarPanel.indent(pack)
                        + (home.stage == 0
                                ? SidebarPanel.LABEL + "Działka bez domu"
                                : SidebarPanel.LABEL + "Rybki " + SidebarPanel.WHITE
                                        + Aquarium.shown(Aquarium.rate(home)) + SidebarPanel.LABEL + " na s"),
                pack));
    }

    /**
     * What a player can expect of the water they are on.
     *
     * @param seconds how long the groundbait works
     */
    static String bites(Reach reach, Optional<Patch> patch, int seconds, boolean birds) {
        if (reach == Reach.BRZEG) {
            return SidebarPanel.LABEL + "Tu małe ryby";
        }
        if (patch.isPresent()) {
            return SidebarPanel.bright(String.format("#%06x", patch.get().kind().colour)) + "Zanęta "
                    + SidebarPanel.WHITE + Groundbaits.clock(seconds);
        }
        if (birds) {
            return SidebarPanel.GOLD + "Ptaki! Łów tutaj";
        }
        return reach == Reach.GLEBIA ? SidebarPanel.GOLD + "Tu wielkie ryby" : SidebarPanel.GREEN + "Tu dobre ryby";
    }

    /** The next rod to fish for, see {@link Goals}; without one, and for whoever still learns, the rod in the hand. */
    private static String rod(Journal journal, boolean pack) {
        Rod next = journal.schooling.course().over() ? Goals.rod(journal).orElse(null) : null;
        if (next == null) {
            return SidebarPanel.row(
                    SidebarPanel.icon(Icon.ROD, pack) + SidebarPanel.WHITE + journal.rod.label.replace("Wędka ", ""),
                    pack);
        }
        if (Goals.reach(journal, next.price) != Goals.Reach.LATER && !RodShelf.sold(journal, next)) {
            // There is enough for it, but the way to where it is sold is still to be found.
            return SidebarPanel.labelled(
                    Icon.ROD, SidebarPanel.GOLD + Travel.Stop.of(next.island).label, pack, "Wędka czeka:", "Wędka:");
        }
        return goal(journal, Icon.ROD, next.price, "Wędka", "na wędkę", "po wędkę", pack);
    }

    /** The next boat, or the part of it that comes next. */
    private static String boat(Journal journal, boolean pack) {
        Boat next = journal.schooling.course().over() ? Goals.boat(journal).orElse(null) : null;
        if (next == null) {
            return SidebarPanel.row(SidebarPanel.icon(Icon.BOAT, pack) + SidebarPanel.WHITE + journal.boat.label, pack);
        }
        long price = Keel.price(journal, next);
        return Keel.next(journal, next)
                .map(part -> goal(journal, Icon.BOAT, price, part, "na część", "po część", pack))
                .orElseGet(() -> goal(journal, Icon.BOAT, price, "Łódka", "na łódkę", "po łódkę", pack));
    }

    /**
     * What something costs, or that it is time to go back for it.
     *
     * @param enough what there are shells for: "na wędkę"
     * @param back what the player goes back for as soon as the fish are sold: "po wędkę"
     */
    private static String goal(
            Journal journal, Icon icon, long price, String what, String enough, String back, boolean pack) {
        return switch (Goals.reach(journal, price)) {
            case LATER ->
                SidebarPanel.labelled(icon, SidebarPanel.GOLD + SidebarPanel.number(price), pack, what + " za", what);
            case NOW ->
                SidebarPanel.row(SidebarPanel.icon(icon, pack) + SidebarPanel.GREEN + "Stać Cię " + enough + "!", pack);
            case WITH_FISH ->
                SidebarPanel.row(SidebarPanel.icon(icon, pack) + SidebarPanel.GREEN + "Wracaj " + back + "!", pack);
        };
    }

    /** What waits in the tree of skills, or how much of the sea is found when nothing does. */
    private static String found(Journal journal, boolean pack) {
        int points = Skills.points(journal);
        return points > 0 && journal.schooling.course().over()
                ? SidebarPanel.labelled(
                        Icon.CLOVER,
                        SidebarPanel.GREEN + points + " " + Words.form(points, "punkt", "punkty", "punktów"),
                        pack,
                        "Drzewko:",
                        "")
                : SidebarPanel.labelled(
                        Icon.MAP, SidebarPanel.GREEN + Voyage.percent(journal) + "%", pack, "Odkryte morze", "Odkryte");
    }

    /** The one thing to think of. Whoever still learns reads at the top of the screen what to do, and one thing at a time is enough. */
    private static Optional<String> todo(Journal journal) {
        if (!journal.schooling.course().over()) {
            return Optional.empty();
        }
        Tavern tavern = journal.tavern;
        return Tasks.next(journal)
                .map(task -> SidebarPanel.GOLD + task.brief)
                .or(() -> tavern.open() == 0
                        ? Optional.empty()
                        : Optional.of(
                                Tavern.ready(journal)
                                        ? SidebarPanel.GOLD + "Do tawerny!"
                                        : SidebarPanel.LABEL + "Tawerna " + SidebarPanel.WHITE
                                                + (tavern.orders().size() - tavern.open()) + SidebarPanel.LABEL + "/"
                                                + tavern.orders().size()));
    }

    /**
     * The lines of the board, top first, in the frame shared by every game.
     *
     * @param bites see {@link #bites}
     * @param errand the animal that waits for the player, see {@link Errand}; it takes the place of the map and the tree
     */
    static List<String> lines(
            Journal journal,
            double x,
            double z,
            String bites,
            Optional<String> errand,
            PlayerProfile profile,
            int online,
            LocalDate today,
            boolean pack) {
        List<String> lines = new ArrayList<>();
        lines.add(SidebarPanel.row(
                SidebarPanel.picture(Picture.SHELL, pack)
                        + SidebarPanel.GOLD
                        + SidebarPanel.number(journal.purse.shells()),
                pack));
        int fish = journal.net.size();
        lines.add(SidebarPanel.row(
                SidebarPanel.indent(pack)
                        + (journal.full()
                                ? "<#ff8f7a>Pełno! Do rybaka"
                                : SidebarPanel.LABEL + "Ryby " + SidebarPanel.WHITE + fish + SidebarPanel.LABEL + "/"
                                        + journal.room()),
                pack));
        if (Lagoon.here(x)) {
            settlement(lines, journal.home, pack);
        } else {
            waters(lines, journal, x, z, pack);
            lines.add(SidebarPanel.row(SidebarPanel.icon(Icon.NET, pack) + bites, pack));
        }
        lines.add(rod(journal, pack));
        lines.add(boat(journal, pack));
        lines.add(errand.orElseGet(() -> found(journal, pack)));
        todo(journal).ifPresent(task -> lines.add(SidebarPanel.row(SidebarPanel.icon(Icon.STAR, pack) + task, pack)));
        lines.add(SidebarPanel.divider(pack));
        if (profile != null) {
            lines.addAll(SidebarPanel.footer(profile, online, today, pack));
        }
        lines.add(SidebarPanel.bottom(pack));
        return lines;
    }
}
