package pl.mchosting.server.smecz;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.random.RandomGenerator;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import pl.mchosting.server.api.LobbyService;
import pl.mchosting.server.api.ProfileService;
import pl.mchosting.server.api.StatKey;
import pl.mchosting.server.api.Stats;

/**
 * Everything running in Smecz!: the queues, the matches on their courts, and who is where. Players
 * wait in the hub while they queue; a match takes them to a free court and back when it ends.
 */
final class SmeczGame {

    private final JavaPlugin plugin;
    private final Arenas arenas;
    private final RandomGenerator random;
    private final MatchQueue queue = new MatchQueue();
    private final List<Match> matches = new ArrayList<>();
    private final Map<UUID, Match> byPlayer = new HashMap<>();
    private int ticks;

    SmeczGame(JavaPlugin plugin, Arenas arenas, RandomGenerator random) {
        this.plugin = plugin;
        this.arenas = arenas;
        this.random = random;
    }

    Server server() {
        return plugin.getServer();
    }

    Arenas arenas() {
        return arenas;
    }

    boolean inMatch(UUID player) {
        return byPlayer.containsKey(player);
    }

    Optional<Match> match(UUID player) {
        return Optional.ofNullable(byPlayer.get(player));
    }

    Optional<Mode> queued(UUID player) {
        return queue.modeOf(player);
    }

    /** Players in matches and in queues. */
    int playerCount() {
        return byPlayer.size() + queue.waitingTotal();
    }

    int waiting(Mode mode) {
        return queue.waiting(mode);
    }

    // ---- the menu ---------------------------------------------------------

    void openMenu(Player player) {
        if (!arenas.ready()) {
            player.sendMessage(Text.text("<red>Boiska Smecz! nie są jeszcze gotowe. Wróć niedługo!"));
            return;
        }
        if (inMatch(player.getUniqueId())) {
            player.sendMessage(
                    Text.text("<gray>Już grasz mecz. Wyjdziesz barierą na pasku albo <white>/smecz wyjdz</white>."));
            return;
        }
        Menu menu = new Menu(3, Text.text("<dark_gray>Smecz! • wybierz mecz"));
        menu.set(
                4,
                icon(
                        Material.BOOK,
                        "<gold><b>Jak grać?",
                        List.of(
                                "<gray>Nie daj piłce spaść na swoją połowę.",
                                "<gray>Kółko na ziemi pokazuje, gdzie spadnie.",
                                "",
                                "<white>LPM <gray>atak, w skoku <white>smecz",
                                "<white>PPM <gray>wystawa dla kolegi",
                                "<white>Shift <gray>szczupak do niskiej piłki",
                                "<white>Spacja 2× <gray>podwójny skok",
                                "<gray>Celujesz wzrokiem. Max 3 odbicia na stronę.",
                                "<gray>Gramy do " + MatchRules.POINTS_TO_WIN + " punktów.")));
        int[] slots = {10, 12, 14, 16};
        Material[] icons = {Material.WHITE_WOOL, Material.LIGHT_BLUE_WOOL, Material.BLUE_WOOL, Material.ARMOR_STAND};
        Mode[] modes = Mode.values();
        Optional<Mode> current = queue.modeOf(player.getUniqueId());
        for (int i = 0; i < modes.length; i++) {
            Mode mode = modes[i];
            List<String> lore = new ArrayList<>();
            if (mode == Mode.BOT) {
                lore.add("<gray>Ty kontra bot, od razu, bez czekania.");
                lore.add("<gray>Dobre na naukę smeczu.");
            } else {
                lore.add("<gray>Czeka: <white>" + queue.waiting(mode) + "/" + mode.players());
            }
            lore.add("");
            lore.add(
                    current.isPresent() && current.get() == mode
                            ? "<green>Jesteś w tej kolejce"
                            : "<yellow>Kliknij, aby zagrać");
            menu.set(slots[i], icon(icons[i], "<gold><b>" + mode.displayName(), lore), (clicked, click) -> {
                clicked.closeInventory();
                choose(clicked, mode);
            });
        }
        if (current.isPresent()) {
            menu.set(22, icon(Material.BARRIER, "<red><b>Wyjdź z kolejki", List.of()), (clicked, click) -> {
                clicked.closeInventory();
                leaveQueue(clicked);
            });
        }
        menu.open(player);
    }

    private static ItemStack icon(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        item.editMeta(meta -> {
            meta.customName(Text.item(name));
            meta.lore(lore.stream().map(Text::item).toList());
        });
        return item;
    }

    void choose(Player player, Mode mode) {
        UUID id = player.getUniqueId();
        if (inMatch(id)) {
            return;
        }
        if (mode == Mode.BOT) {
            queue.leave(id);
            if (!startMatch(new MatchQueue.Teams(Mode.BOT, List.of(id), List.of()))) {
                player.sendMessage(Text.text("<red>Wszystkie boiska są zajęte. Spróbuj za chwilę!"));
            }
            return;
        }
        queue.join(id, mode);
        player.sendMessage(Text.text("<green>Czekasz na mecz <white>" + mode.displayName()
                + "</white>. <gray>Możesz chodzić po hubie." + " Wyjście: <white>/smecz wyjdz"));
        tryStart(mode);
    }

    void leaveQueue(Player player) {
        if (queue.leave(player.getUniqueId())) {
            player.sendMessage(Text.text("<gray>Wyszedłeś z kolejki Smecz!."));
            player.sendActionBar(Text.text(""));
        }
    }

    // ---- matches ----------------------------------------------------------

    private void tryStart(Mode mode) {
        purgeQueue();
        while (arenas.anyFree()) {
            Optional<MatchQueue.Teams> teams = queue.poll(mode);
            if (teams.isEmpty() || !startMatch(teams.get())) {
                return;
            }
        }
    }

    /** Players who went offline or into another game leave the queue. */
    private void purgeQueue() {
        LobbyService lobby = server().getServicesManager().load(LobbyService.class);
        for (Mode mode : Mode.values()) {
            for (UUID id : queue.waitingIn(mode)) {
                Player player = server().getPlayer(id);
                if (player == null) {
                    queue.leave(id);
                } else if (lobby != null && !lobby.isInLobby(id)) {
                    queue.leave(id);
                    player.sendMessage(Text.text("<gray>Wyszedłeś z kolejki Smecz!, bo jesteś w innej grze."));
                }
            }
        }
    }

    private boolean startMatch(MatchQueue.Teams teams) {
        Optional<Integer> court = arenas.claim();
        if (court.isEmpty()) {
            if (teams.mode() == Mode.BOT) {
                return false;
            }
            for (UUID id : teams.blue()) {
                queue.join(id, teams.mode());
            }
            for (UUID id : teams.red()) {
                queue.join(id, teams.mode());
            }
            return false;
        }
        Match match = new Match(this, arenas, court.get(), teams, random);
        matches.add(match);
        for (UUID id : match.players()) {
            byPlayer.put(id, match);
            ProfileService profiles = profiles();
            if (profiles != null && profiles.profile(id).isPresent()) {
                // Counted at the start, so the hub lets the player rate the game right away.
                profiles.recordStat(id, Stats.gamesPlayed(Stats.SMECZ), 1);
            }
        }
        match.start();
        return true;
    }

    /** Called by a match when its end screen is over. */
    void closeMatch(Match match) {
        matches.remove(match);
        match.cleanup();
        for (UUID id : match.players()) {
            byPlayer.remove(id);
            Player player = server().getPlayer(id);
            if (player != null) {
                Match.strip(player);
                toLobby(player);
            }
        }
        arenas.release(match.court());
        for (Mode mode : Mode.values()) {
            if (mode != Mode.BOT) {
                tryStart(mode);
            }
        }
    }

    /** Leaves the match or the queue; back to the hub. */
    void leave(Player player) {
        UUID id = player.getUniqueId();
        Match match = byPlayer.remove(id);
        if (match != null) {
            match.remove(id);
            Match.strip(player);
            toLobby(player);
            player.sendMessage(Text.text("<gray>Wyszedłeś z meczu Smecz!."));
            return;
        }
        leaveQueue(player);
    }

    /** The player went offline or to another world without {@link #leave}. */
    void gone(Player player) {
        UUID id = player.getUniqueId();
        queue.leave(id);
        Match match = byPlayer.remove(id);
        if (match != null) {
            match.remove(id);
            Match.strip(player);
        }
    }

    private void toLobby(Player player) {
        LobbyService lobby = server().getServicesManager().load(LobbyService.class);
        if (lobby != null) {
            lobby.sendToLobby(player.getUniqueId());
        } else {
            player.teleport(server().getWorlds().getFirst().getSpawnLocation());
        }
    }

    void swing(Player player, boolean left) {
        Match match = byPlayer.get(player.getUniqueId());
        if (match != null) {
            match.swing(player, left);
        }
    }

    void doubleJump(Player player) {
        Match match = byPlayer.get(player.getUniqueId());
        if (match != null) {
            match.doubleJump(player);
        }
    }

    void dive(Player player) {
        Match match = byPlayer.get(player.getUniqueId());
        if (match != null) {
            match.dive(player);
        }
    }

    // ---- rewards ----------------------------------------------------------

    void reward(Match match, int winner, int totalPoints, boolean walkover) {
        ProfileService profiles = profiles();
        if (profiles == null) {
            return;
        }
        boolean bot = match.mode() == Mode.BOT;
        for (UUID id : match.players()) {
            if (profiles.profile(id).isEmpty()) {
                continue;
            }
            Player player = server().getPlayer(id);
            boolean won = match.teamOf(id) == winner;
            PlayerStats stats = match.stats(id);
            int points = stats == null ? 0 : stats.points();
            SmeczRewards.Payout payout =
                    SmeczRewards.payout(match.startedWith(), bot, won, points, walkover ? 0 : totalPoints);
            if (!bot && !walkover) {
                if (won) {
                    profiles.recordStat(id, Stats.wins(Stats.SMECZ), 1);
                }
                profiles.recordStat(id, Stats.kills(Stats.SMECZ), points);
                if (stats != null) {
                    profiles.recordStat(id, StatKey.counter(Stats.SMECZ, "spikes"), stats.spikes());
                    profiles.recordStat(id, StatKey.highest(Stats.SMECZ, "best_kmh"), stats.bestKmh());
                }
            }
            if (!payout.reward().isEmpty()) {
                profiles.grant(id, payout.reward());
            }
            if (payout.mcoins() > 0) {
                profiles.changeMcoins(id, payout.mcoins());
            }
            if (player != null && (!payout.reward().isEmpty() || payout.mcoins() > 0)) {
                player.sendMessage(Text.text(
                        "<gray>Nagroda: <aqua>+<xp> XP</aqua>, <gold>+<coins> monet</gold>"
                                + (payout.mcoins() > 0 ? ", <green>+" + payout.mcoins() + " mcoin" : ""),
                        Placeholder.unparsed("xp", Long.toString(payout.reward().xp())),
                        Placeholder.unparsed(
                                "coins", Long.toString(payout.reward().coins()))));
            }
        }
    }

    private ProfileService profiles() {
        return server().getServicesManager().load(ProfileService.class);
    }

    // ---- ticks ------------------------------------------------------------

    void tick() {
        ticks++;
        for (Match match : List.copyOf(matches)) {
            match.tick();
        }
        if (ticks % 20 == 0) {
            arenas.keepDay();
            for (Mode mode : Mode.values()) {
                if (mode != Mode.BOT) {
                    tryStart(mode);
                }
            }
            for (Player player : server().getOnlinePlayers()) {
                queue.modeOf(player.getUniqueId())
                        .ifPresent(mode -> player.sendActionBar(
                                Text.text("<gold>Smecz! <white>" + mode.displayName() + " <gray>• czeka <white>"
                                        + queue.waiting(mode) + "/" + mode.players() + " <gray>• /smecz wyjdz")));
            }
        }
    }

    void shutdown() {
        for (Match match : List.copyOf(matches)) {
            for (UUID id : match.players()) {
                Player player = server().getPlayer(id);
                if (player != null) {
                    Match.strip(player);
                    toLobby(player);
                }
            }
            match.cleanup();
        }
        matches.clear();
        byPlayer.clear();
    }
}
