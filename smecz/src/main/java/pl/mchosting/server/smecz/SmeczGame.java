package pl.mchosting.server.smecz;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Level;
import java.util.random.RandomGenerator;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.title.Title;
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
 * wait on lobby pads while they queue; a match takes them to a free court and back when it ends.
 */
final class SmeczGame {

    private final JavaPlugin plugin;
    private final Arenas arenas;
    private final RandomGenerator random;
    private final MatchQueue queue = new MatchQueue();
    private final List<Match> matches = new ArrayList<>();
    private final Map<UUID, Match> byPlayer = new HashMap<>();
    /** Since when (game tick) each player waits in a queue, for the hint after a long wait. */
    private final Map<UUID, Integer> waitingSince = new HashMap<>();
    /** After this long alone in a queue the bar suggests a match with the bot. */
    private static final int LONG_WAIT_TICKS = 30 * 20;

    /** The last kind of match each player played, for „Zagraj ponownie” in the lobby. */
    private final Map<UUID, Mode> lastMode = new HashMap<>();

    private final Lobby lobby;
    private final SmeczShop shop;
    private final SmeczRanking ranking = new SmeczRanking();
    private final RankingStore rankingStore;
    private int ticks;

    SmeczGame(JavaPlugin plugin, Arenas arenas, RandomGenerator random) {
        this.plugin = plugin;
        this.arenas = arenas;
        this.random = random;
        this.lobby = new Lobby(this, arenas);
        this.shop = new SmeczShop(plugin.getServer());
        this.rankingStore = new RankingStore(plugin);
    }

    SmeczRanking ranking() {
        return ranking;
    }

    /** Reads the saved leaderboards in the background; the boards fill when it is done. */
    void loadRanking() {
        rankingStore.load(lines -> {
            ranking.merge(lines);
            lobby.showBoards();
        });
    }

    /** {@code /smecz ranking}: the player's own numbers and the best three of both boards. */
    void showRanking(Player player) {
        player.sendMessage(Text.text("<gold><b>Ranking Smecz!</b>"));
        Optional<SmeczRanking.Entry> own = ranking.of(player.getUniqueId());
        if (own.isEmpty()) {
            player.sendMessage(Text.text("<gray>Nie masz jeszcze wyników. Zagraj mecz z innymi graczami!"));
        } else {
            SmeczRanking.Entry entry = own.get();
            String place = ranking.placeByWins(player.getUniqueId())
                    .map(p -> " <gray>(miejsce <white>" + p + "</white>)")
                    .orElse("");
            player.sendMessage(Text.text("<gray>Wygrane: <white>" + entry.wins() + "/" + entry.games() + place
                    + " <gray>• najszybszy smecz: <white>" + entry.bestSpike() + " km/h"));
            player.sendMessage(Text.text("<gray>Punkty rankingowe: <white>" + entry.rating() + " <gray>• liga <color:"
                    + entry.league().color() + ">" + entry.league().displayName()
                    + "</color> <gray>• mecze rankingowe: <white>"
                    + entry.rankedGames()));
        }
        List<SmeczRanking.Entry> wins = ranking.topWins(3);
        for (int i = 0; i < wins.size(); i++) {
            player.sendMessage(Text.text(
                    "<yellow>" + (i + 1) + ". <white><name> <gray>"
                            + wins.get(i).wins() + " wygranych",
                    Placeholder.unparsed("name", wins.get(i).name())));
        }
        List<SmeczRanking.Entry> spikes = ranking.topSpikes(1);
        if (!spikes.isEmpty()) {
            player.sendMessage(Text.text(
                    "<aqua>Najszybszy smecz: <white><name> <gray>"
                            + spikes.getFirst().bestSpike() + " km/h",
                    Placeholder.unparsed("name", spikes.getFirst().name())));
        }
        player.sendMessage(Text.text("<gray>Tablice TOP 10 stoją w lobby Smecz!."));
    }

    Lobby lobby() {
        return lobby;
    }

    SmeczShop shop() {
        return shop;
    }

    boolean inLobby(UUID player) {
        return lobby.contains(player);
    }

    /** In a match or in the lobby: the game's rules and items apply. */
    boolean inGame(UUID player) {
        return inMatch(player) || lobby.contains(player);
    }

    /**
     * {@code /smecz} works only from the hub or inside Smecz!: from another mode it would empty the
     * inventory of a player in the middle of that mode.
     */
    boolean canJoinFrom(Player player) {
        UUID id = player.getUniqueId();
        if (inGame(id) || queue.modeOf(id).isPresent()) {
            return true;
        }
        LobbyService hub = server().getServicesManager().load(LobbyService.class);
        return hub == null || hub.isInLobby(id);
    }

    /** From the hub portal or menu: to the lobby, or the match menu for players already here. */
    void enter(Player player) {
        if (!arenas.ready()) {
            player.sendMessage(Text.text("<red>Boiska Smecz! nie są jeszcze gotowe. Wróć niedługo!"));
            return;
        }
        if (inMatch(player.getUniqueId())) {
            return;
        }
        if (lobby.contains(player.getUniqueId())) {
            openMenu(player);
            return;
        }
        lobby.enter(player);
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

    /** Players in matches and in the lobby. */
    int playerCount() {
        return byPlayer.size() + lobby.size();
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
        Menu menu = new Menu(3, ShopWindow.matchTitle(player.getServer()));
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
                                "<white>PPM <gray>wystaw od razu • celuj wzrokiem i WASD",
                                "<aqua>Turkusowy znak <gray>pokazuje cel wystawy",
                                "<gold>Perfect Smash <gray>uderz blisko piłki w szczycie skoku",
                                "<green>Combo <gray>przyjęcie → wystawa → punkt ze smeczu",
                                "<gray>+" + SmeczRewards.COMBO_XP + " XP za combo • maks. 10 na mecz",
                                "<white>Shift <gray>szczupak do niskiej piłki",
                                "<white>Spacja 2× <gray>podwójny skok",
                                "<gray>Celujesz wzrokiem. Max 3 odbicia na stronę.",
                                "<gray>Do " + MatchRules.SETS_TO_WIN + " wygranych setów, set do "
                                        + MatchRules.POINTS_TO_WIN + " pkt.")));
        // In the order of Mode: 1v1, 2v2, 3v3, bot, ranked, practice.
        int[] slots = {10, 11, 12, 16, 14, 15};
        Material[] icons = {
            Material.WHITE_WOOL,
            Material.LIGHT_BLUE_WOOL,
            Material.BLUE_WOOL,
            Material.ARMOR_STAND,
            Material.GOLDEN_HELMET,
            Material.TARGET
        };
        Mode[] modes = Mode.values();
        Optional<Mode> current = queue.modeOf(player.getUniqueId());
        for (int i = 0; i < modes.length; i++) {
            Mode mode = modes[i];
            List<String> lore = new ArrayList<>();
            if (mode == Mode.BOT) {
                lore.add("<gray>Ty kontra bot, od razu, bez czekania.");
                lore.add("<gray>Dobre na naukę smeczu.");
            } else if (mode == Mode.PRACTICE) {
                lore.add("<gray>Sam na boisku, bez punktów.");
                lore.add("<gray>Wyrzutnia na zmianę zagrywa");
                lore.add("<gray>i wystawia Ci piłki pod siatkę.");
            } else if (mode.ranked()) {
                SmeczRanking.Entry own = ranking.of(player.getUniqueId())
                        .orElse(new SmeczRanking.Entry(player.getUniqueId(), player.getName()));
                lore.add("<gray>Wygrana daje punkty rankingowe,");
                lore.add("<gray>przegrana i wyjście z meczu je zabierają.");
                lore.add("<gray>Twoje punkty: <white>" + own.rating() + " <gray>• liga <color:"
                        + own.league().color() + ">" + own.league().displayName());
                lore.add("<gray>Czeka: <white>" + queue.waiting(mode) + "/" + mode.players());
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

    Optional<Mode> lastMode(UUID player) {
        return Optional.ofNullable(lastMode.get(player));
    }

    /** „Zagraj ponownie”: the same kind of match again, straight from the lobby. */
    void playAgain(Player player) {
        Mode mode = lastMode.get(player.getUniqueId());
        if (mode == null || queue.modeOf(player.getUniqueId()).isPresent()) {
            return;
        }
        choose(player, mode);
    }

    /** Queues for {@code mode} (or starts the bot match); the player is taken to the lobby first. */
    boolean choose(Player player, Mode mode) {
        UUID id = player.getUniqueId();
        if (inMatch(id) || !arenas.ready()) {
            return false;
        }
        if (!lobby.contains(id)) {
            lobby.enter(player);
        }
        if (mode.instant()) {
            if (queue.leave(id)) lobby.enter(player);
            if (!startMatch(new MatchQueue.Teams(mode, List.of(id), List.of()))) {
                player.sendMessage(Text.text("<red>Wszystkie boiska są zajęte. Spróbuj za chwilę!"));
                return false;
            }
            return true;
        }
        queue.join(id, mode);
        lobby.waitForMatch(player, mode);
        player.sendMessage(Text.text("<green>Czekasz na mecz <white>" + mode.displayName()
                + "</white>. <gray>PPM na barierze w slocie 9, aby opuścić kolejkę."));
        tryStart(mode);
        return true;
    }

    void leaveQueue(Player player) {
        if (queue.leave(player.getUniqueId())) {
            player.sendMessage(Text.text("<gray>Wyszedłeś z kolejki Smecz!."));
            lobby.enter(player);
        }
    }

    // ---- matches ----------------------------------------------------------

    private void tryStart(Mode mode) {
        purgeQueue();
        if (!arenas.anyFree() && queue.waiting(mode) >= mode.players()) {
            freeCourtFromPractice();
        }
        while (arenas.anyFree()) {
            Optional<MatchQueue.Teams> teams = queue.poll(mode);
            if (teams.isEmpty() || !startMatch(teams.get())) {
                return;
            }
        }
    }

    /**
     * All courts are taken and a full match waits: the practice session played least recently
     * ends, so a real match never waits for someone training alone (or away from the keyboard).
     */
    private void freeCourtFromPractice() {
        matches.stream()
                .filter(match -> match.mode() == Mode.PRACTICE && match.phase() != Match.Phase.ENDED)
                .max(java.util.Comparator.comparingInt(Match::idleTicks))
                .ifPresent(match -> match.endPractice("<yellow>Boisko jest potrzebne do meczu, więc trening się kończy."
                        + " <gray>Zagraj znowu, gdy zwolni się boisko."));
    }

    /** Players who went offline or left the lobby leave the queue. */
    private void purgeQueue() {
        for (Mode mode : Mode.values()) {
            for (UUID id : queue.waitingIn(mode)) {
                if (server().getPlayer(id) == null || !lobby.contains(id)) {
                    queue.leave(id);
                }
            }
        }
    }

    private boolean startMatch(MatchQueue.Teams teams) {
        Optional<Integer> court = arenas.claim();
        if (court.isEmpty()) {
            if (teams.mode().instant()) {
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
            lastMode.put(id, teams.mode());
            lobby.remove(id);
            ProfileService profiles = profiles();
            if (profiles != null && profiles.profile(id).isPresent() && teams.mode() != Mode.PRACTICE) {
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
                lobby.enter(player);
            }
        }
        arenas.release(match.court());
        for (Mode mode : Mode.values()) {
            if (!mode.instant()) {
                tryStart(mode);
            }
        }
    }

    /** Ends a match that threw an error: no result, everybody back in the lobby. */
    private void abort(Match match) {
        if (!matches.contains(match)) {
            return;
        }
        for (UUID id : match.players()) {
            Player player = server().getPlayer(id);
            if (player != null) {
                player.sendMessage(Text.text("<red>Mecz został przerwany przez błąd. <gray>Wracasz do lobby."));
            }
        }
        try {
            closeMatch(match);
        } catch (RuntimeException e) {
            plugin.getLogger().log(Level.SEVERE, "Smecz!: nie udało się posprzątać po meczu", e);
            matches.remove(match);
            byPlayer.values().removeIf(match::equals);
            arenas.release(match.court());
        }
    }

    /** Leaves the match (back to the lobby) or the lobby (back to the hub). */
    void leave(Player player) {
        UUID id = player.getUniqueId();
        Match match = byPlayer.remove(id);
        if (match != null) {
            match.remove(id);
            lobby.enter(player);
            player.sendMessage(Text.text("<gray>Wyszedłeś z meczu Smecz!."));
            return;
        }
        queue.leave(id);
        lobby.remove(id);
        Match.strip(player);
        toLobby(player);
    }

    /** The player went offline or to another world without {@link #leave}. */
    void gone(Player player) {
        UUID id = player.getUniqueId();
        lastMode.remove(id);
        queue.leave(id);
        lobby.remove(id);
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
        boolean bot = match.mode() == Mode.BOT;
        updateRanking(match, winner, bot || walkover);
        if (match.mode().ranked()) {
            // A walkover before a real match was played gives the winner no points (two accounts
            // could farm them); the player who left still loses.
            rankedResult(match, winner, !walkover || totalPoints >= SmeczRewards.MIN_POINTS);
        }
        ProfileService profiles = profiles();
        if (profiles == null) {
            return;
        }
        for (UUID id : match.players()) {
            if (profiles.profile(id).isEmpty()) {
                continue;
            }
            Player player = server().getPlayer(id);
            boolean won = match.teamOf(id) == winner;
            PlayerStats stats = match.stats(id);
            int points = stats == null ? 0 : stats.points();
            SmeczRewards.Payout payout = SmeczRewards.payout(
                    match.startedWith(),
                    bot,
                    won,
                    points,
                    walkover ? 0 : totalPoints,
                    stats == null ? 0 : stats.combos());
            if (!bot && !walkover) {
                if (won) {
                    profiles.recordStat(id, Stats.wins(Stats.SMECZ), 1);
                }
                profiles.recordStat(id, Stats.kills(Stats.SMECZ), points);
                if (stats != null) {
                    profiles.recordStat(id, StatKey.counter(Stats.SMECZ, "spikes"), stats.spikes());
                    profiles.recordStat(id, StatKey.counter(Stats.SMECZ, "assists"), stats.assists());
                    profiles.recordStat(id, StatKey.counter(Stats.SMECZ, "combos"), stats.combos());
                    profiles.recordStat(id, StatKey.counter(Stats.SMECZ, "perfect_smashes"), stats.perfects());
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

    /** Wins count only in full matches against players; the fastest spike counts in every match. */
    private void updateRanking(Match match, int winner, boolean onlySpikes) {
        for (UUID id : match.players()) {
            Player player = server().getPlayer(id);
            PlayerStats stats = match.stats(id);
            int spike = stats == null ? 0 : stats.bestSpike();
            int oldSpike = ranking.of(id).map(SmeczRanking.Entry::bestSpike).orElse(0);
            String name = player != null
                    ? player.getName()
                    : ranking.of(id).map(SmeczRanking.Entry::name).orElse("?");
            ranking.played(id, name, !onlySpikes, match.teamOf(id) == winner, spike);
            if (player != null && spike > oldSpike && oldSpike > 0) {
                player.sendMessage(
                        Text.text("<aqua><b>Nowy rekord!</b> <gray>Twój najszybszy smecz: <white>" + spike + " km/h"));
            }
        }
        rankingStore.save(ranking.lines());
        lobby.showBoards();
    }

    /** Ranking points move from the loser to the winner; leaving a ranked match loses it. */
    private void rankedResult(Match match, int winner, boolean winnerGains) {
        UUID winnerId = null;
        UUID loserId = null;
        for (Map.Entry<UUID, Integer> entry : match.lineup().entrySet()) {
            if (entry.getValue() == winner) {
                winnerId = entry.getKey();
            } else {
                loserId = entry.getKey();
            }
        }
        if (winnerId == null || loserId == null) {
            return;
        }
        SmeczRanking.League winnerBefore =
                ranking.of(winnerId).map(SmeczRanking.Entry::league).orElse(SmeczRanking.League.BRAZ);
        SmeczRanking.RankedResult result =
                ranking.ranked(winnerId, match.nameOf(winnerId), loserId, match.nameOf(loserId), winnerGains);
        if (winnerGains) {
            tellRating(winnerId, result.winner(), result.winnerChange());
        } else {
            Player player = server().getPlayer(winnerId);
            if (player != null) {
                player.sendMessage(Text.text("<gray>Ranking bez zmian: rywal wyszedł przed " + SmeczRewards.MIN_POINTS
                        + ". punktem meczu."));
            }
        }
        tellRating(loserId, result.loser(), result.loserChange());
        if (result.winner().league() != winnerBefore) {
            Player player = server().getPlayer(winnerId);
            if (player != null) {
                SmeczRanking.League league = result.winner().league();
                player.showTitle(Title.title(
                        Text.text("<color:" + league.color() + "><b>" + league.displayName()),
                        Text.text("<gray>Awans do nowej ligi!")));
            }
        }
        rankingStore.save(ranking.lines());
        lobby.showBoards();
    }

    private void tellRating(UUID id, SmeczRanking.Entry entry, int change) {
        Player player = server().getPlayer(id);
        if (player == null) {
            return;
        }
        SmeczRanking.League league = entry.league();
        player.sendMessage(Text.text("<gray>Ranking: " + (change >= 0 ? "<green>+" : "<red>") + change
                + " <gray>pkt → <white>" + entry.rating() + " <gray>(liga <color:" + league.color() + ">"
                + league.displayName() + "</color>)"));
    }

    private ProfileService profiles() {
        return server().getServicesManager().load(ProfileService.class);
    }

    // ---- ticks ------------------------------------------------------------

    void tick() {
        ticks++;
        shop.tick(this);
        for (Match match : List.copyOf(matches)) {
            try {
                match.tick();
            } catch (RuntimeException e) {
                // One broken match must not freeze the others: it ends and its players go back.
                plugin.getLogger().log(Level.SEVERE, "Smecz!: mecz na boisku " + match.court() + " przerwany", e);
                abort(match);
            }
        }
        if (ticks % 2 == 0) {
            lobby.animateCourt();
        }
        if (ticks % 10 == 0) {
            lobby.tick();
        }
        if (ticks % 20 == 0) {
            arenas.keepDay();
            for (Mode mode : Mode.values()) {
                if (!mode.instant()) {
                    tryStart(mode);
                }
            }
            waitingSince.keySet().removeIf(id -> queue.modeOf(id).isEmpty());
            for (Player player : server().getOnlinePlayers()) {
                UUID id = player.getUniqueId();
                queue.modeOf(id).ifPresent(mode -> {
                    int since = waitingSince.computeIfAbsent(id, ignored -> ticks);
                    // Waiting long for a match that is still short of players: the bot plays at once.
                    boolean longWait = ticks - since >= LONG_WAIT_TICKS && queue.waiting(mode) < mode.players();
                    player.sendActionBar(Text.text("<gold>Smecz! <white>" + mode.displayName()
                            + " <gray>• czeka <white>" + queue.waiting(mode) + "/" + mode.players()
                            + (arenas.anyFree() ? "" : " <yellow>• wszystkie boiska zajęte")
                            + (longWait
                                    ? " <gray>• długo? <white>/smecz bot</white> od razu"
                                    : " <gray>• PPM na barierze (9)")));
                });
            }
        }
    }

    void shutdown() {
        for (Match match : List.copyOf(matches)) {
            // Clean up first: ending a replay puts its watchers back on the court, which must not
            // happen after they were sent to the hub.
            match.cleanup();
            for (UUID id : match.players()) {
                Player player = server().getPlayer(id);
                if (player != null) {
                    Match.strip(player);
                    toLobby(player);
                }
            }
        }
        matches.clear();
        byPlayer.clear();
        for (Player player : server().getOnlinePlayers()) {
            if (lobby.contains(player.getUniqueId())) {
                Match.strip(player);
                toLobby(player);
            }
        }
        lobby.removeDecor();
        rankingStore.close();
    }
}
