package pl.mchosting.server.hub;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import pl.mchosting.server.api.PlayerActivity;
import pl.mchosting.server.api.ProfileService;
import pl.mchosting.server.api.Stats;
import pl.mchosting.server.api.UnderConstruction;

/**
 * The game menu ("Graj", opened with the compass or {@code /graj}): friends on top, then the games
 * ordered for the player with their rating and how many play now, places in the valley below and
 * tabs at the bottom.
 */
final class ModeMenu {

    private static final int SIZE = 54;
    private static final int ADD_FRIEND_SLOT = 0;
    private static final int[] FRIEND_SLOTS = {1, 2, 3, 4, 5, 6, 7};
    private static final int MORE_FRIENDS_SLOT = 8;
    private static final int HEADER_SLOT = 13;
    private static final int[] GAME_SLOTS = {19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34};
    private static final int[] PLACE_SLOTS = {38, 40, 42};
    private static final Map<GameRanking.Tab, Integer> TAB_SLOTS =
            Map.of(GameRanking.Tab.POLECANE, 45, GameRanking.Tab.POPULARNE, 46, GameRanking.Tab.WSZYSTKIE, 47);
    private static final int CLOSE_SLOT = 53;
    private static final Key MENU_FONT = Key.key(HubPack.NAMESPACE, "menu");
    private static final Sound CLICK = Sound.sound(Key.key("ui.button.click"), Sound.Source.MASTER, 0.6f, 1.2f);
    private static final Sound VOTED =
            Sound.sound(Key.key("entity.experience_orb.pickup"), Sound.Source.MASTER, 0.6f, 1.4f);

    private final Server server;
    private final HubSettings settings;
    private final HubGames games;
    private final Departures departures;
    private final ProfileService profiles;
    private final RatingStore ratings;
    private final HubFriends friends;

    ModeMenu(
            Server server,
            HubSettings settings,
            HubGames games,
            Departures departures,
            ProfileService profiles,
            RatingStore ratings) {
        this.server = server;
        this.friends = new HubFriends(server);
        this.settings = settings;
        this.games = games;
        this.departures = departures;
        this.profiles = profiles;
        this.ratings = ratings;
    }

    void open(Player player) {
        open(player, GameRanking.Tab.POLECANE);
    }

    void open(Player player, GameRanking.Tab tab) {
        if (!settings.login.ready(player)) return;
        if (HubPack.active(server)) {
            openWithPack(player, tab);
            return;
        }
        Menu menu = new Menu(SIZE, HubText.text("<dark_gray>Graj • " + tab.title()));
        ItemStack filler = pane(Material.GRAY_STAINED_GLASS_PANE);
        for (int slot = 9; slot < 18; slot++) {
            menu.set(slot, filler);
        }
        for (int slot = 45; slot < SIZE; slot++) {
            menu.set(slot, filler);
        }

        menu.set(ADD_FRIEND_SLOT, addFriendIcon(), this::addFriend);
        List<HubFriends.Friend> friendList = friends.friends(player.getUniqueId());
        friendRow(menu, friendList);
        menu.set(HEADER_SLOT, named(Material.NETHER_STAR, "<gold><b>" + tab.title(), List.of()));

        Map<String, HubDestination> byKey = new HashMap<>();
        List<GameRanking.Candidate> candidates = new ArrayList<>();
        List<HubDestination> places = new ArrayList<>();
        for (HubDestination destination : HubDestination.values()) {
            if (destination.isMode()) {
                byKey.put(destination.name(), destination);
                candidates.add(candidate(player, destination, friendList));
            } else {
                places.add(destination);
            }
        }
        List<GameRanking.Candidate> ordered = GameRanking.order(candidates, tab);
        for (int i = 0; i < ordered.size() && i < GAME_SLOTS.length; i++) {
            GameRanking.Candidate candidate = ordered.get(i);
            HubDestination destination = byKey.get(candidate.key());
            menu.set(GAME_SLOTS[i], gameIcon(destination, candidate), gameAction(destination, tab));
        }
        for (int i = 0; i < places.size() && i < PLACE_SLOTS.length; i++) {
            HubDestination place = places.get(i);
            menu.set(PLACE_SLOTS[i], placeIcon(place), clicked -> travel(clicked, place));
        }

        for (Map.Entry<GameRanking.Tab, Integer> entry : TAB_SLOTS.entrySet()) {
            GameRanking.Tab other = entry.getKey();
            menu.set(entry.getValue(), tabIcon(other, other == tab), clicked -> {
                clicked.playSound(CLICK);
                open(clicked, other);
            });
        }
        menu.set(CLOSE_SLOT, named(Material.BARRIER, "<red>Zamknij", List.of()), clicked -> clicked.closeInventory());
        menu.open(player);
    }

    /**
     * The same menu drawn by the server resource pack: big game pictures (3 by 2 slots) over the
     * chest and the player's own inventory, games not on the server yet as a question mark, tab
     * buttons at the bottom and a dark background (see {@link MenuGlyphs}).
     */
    private void openWithPack(Player player, GameRanking.Tab tab) {
        Map<String, HubDestination> byKey = new HashMap<>();
        List<GameRanking.Candidate> candidates = new ArrayList<>();
        List<HubFriends.Friend> friendList = friends.friends(player.getUniqueId());
        for (HubDestination destination : HubDestination.values()) {
            if (destination.isMode()) {
                byKey.put(destination.name(), destination);
                candidates.add(candidate(player, destination, friendList));
            }
        }
        List<GameRanking.Candidate> ordered = GameRanking.order(candidates, tab);
        List<String> pictures = new ArrayList<>();
        for (int i = 0; i < MenuGlyphs.MAX_TILES; i++) {
            pictures.add(
                    i < ordered.size()
                            ? picture(ordered.get(i), byKey.get(ordered.get(i).key()))
                            : MenuGlyphs.UNKNOWN);
        }

        String glyphs = MenuGlyphs.title(tab.ordinal(), pictures);
        Menu menu = new Menu(SIZE, Component.text(glyphs, NamedTextColor.WHITE).font(MENU_FONT));
        menu.set(ADD_FRIEND_SLOT, withModel(addFriendIcon(), "gui/blank"), this::addFriend);
        friendRow(menu, friendList);
        for (int i = 0; i < MenuGlyphs.MAX_TILES; i++) {
            ItemStack icon;
            BiConsumer<Player, ClickType> action;
            if (MenuGlyphs.UNKNOWN.equals(pictures.get(i))) {
                icon = withModel(
                        named(Material.PAPER, "<light_purple><b>???", List.of("Nowa gra już wkrótce!")), "gui/blank");
                action =
                        (clicked, click) -> clicked.sendActionBar(HubText.text("<light_purple>Ta gra będzie wkrótce!"));
            } else {
                GameRanking.Candidate candidate = ordered.get(i);
                HubDestination destination = byKey.get(candidate.key());
                icon = withModel(gameIcon(destination, candidate), "gui/blank");
                action = gameAction(destination, tab);
            }
            List<MenuGlyphs.Slot> slots = MenuGlyphs.slots(i);
            for (int part = 0; part < slots.size(); part++) {
                ItemStack piece = icon.clone();
                // Only the bottom-right corner shows how many play, like a counter on the picture.
                if (part != slots.size() - 1) {
                    piece.setAmount(1);
                }
                MenuGlyphs.Slot slot = slots.get(part);
                if (slot.top()) {
                    menu.set(slot.index(), piece, action);
                } else {
                    menu.setBottom(slot.index(), piece, action);
                }
            }
        }
        int slot = 5 * 9;
        for (GameRanking.Tab other : GameRanking.Tab.values()) {
            String model = "gui/tab_" + other.name().toLowerCase(Locale.ROOT) + (other == tab ? "" : "_off");
            menu.set(slot, withModel(tabIcon(other, other == tab), model), clicked -> {
                clicked.playSound(CLICK);
                open(clicked, other);
            });
            slot++;
        }
        menu.set(
                CLOSE_SLOT,
                withModel(named(Material.BARRIER, "<red>Zamknij", List.of()), "gui/close"),
                clicked -> clicked.closeInventory());
        menu.open(player);
    }

    /** The picture of a game's tile: its own, the one of a building site, or the question mark. */
    private static String picture(GameRanking.Candidate candidate, HubDestination destination) {
        if (destination.gameId().filter(UnderConstruction::includes).isPresent()) {
            return candidate.key() + MenuGlyphs.UNDER_CONSTRUCTION;
        }
        return candidate.open() ? candidate.key() : MenuGlyphs.UNKNOWN;
    }

    private BiConsumer<Player, ClickType> gameAction(HubDestination destination, GameRanking.Tab tab) {
        return (clicked, click) -> {
            if (click.isShiftClick()) {
                rate(clicked, destination, click, tab);
            } else {
                travel(clicked, destination);
            }
        };
    }

    /** Heads of the first friends in the top row, and the arrow to all of them. */
    private void friendRow(Menu menu, List<HubFriends.Friend> friendList) {
        for (int i = 0; i < friendList.size() && i < FRIEND_SLOTS.length; i++) {
            HubFriends.Friend friend = friendList.get(i);
            menu.set(FRIEND_SLOTS[i], friendHead(friend), clicked -> follow(clicked, friend));
        }
        if (friendList.size() > FRIEND_SLOTS.length) {
            menu.set(
                    MORE_FRIENDS_SLOT,
                    named(
                            Material.ARROW,
                            "<yellow>Wszyscy znajomi <gray>(" + friendList.size() + ")",
                            List.of("Kliknij, aby zobaczyć całą listę.")),
                    clicked -> friends.service().ifPresent(service -> service.openMenu(clicked.getUniqueId())));
        }
    }

    /** Draws {@code stack} with an item model of the hub pack (only when the pack is active). */
    static ItemStack withModel(ItemStack stack, String path) {
        stack.editMeta(meta -> meta.setItemModel(new NamespacedKey(HubPack.NAMESPACE, path)));
        return stack;
    }

    private GameRanking.Candidate candidate(
            Player player, HubDestination destination, List<HubFriends.Friend> friendList) {
        String gameId = destination.gameId().orElse(null);
        if (gameId == null) {
            return new GameRanking.Candidate(
                    destination.name(), false, 0, new GameRatings.Summary(0, 0), 0, Optional.empty(), 0);
        }
        UUID playerId = player.getUniqueId();
        long played = profiles.profile(playerId)
                .map(profile -> profile.stat(Stats.gamesPlayed(gameId)))
                .orElse(0L);
        GameRatings all = ratings.ratings();
        int friendsPlaying = (int) friendList.stream()
                .filter(friend -> friend.online() && games.isPlaying(friend.id(), gameId))
                .count();
        return new GameRanking.Candidate(
                destination.name(),
                games.isOpen(gameId, player),
                games.players(gameId),
                all.summary(gameId),
                played,
                all.voteOf(gameId, playerId),
                friendsPlaying);
    }

    private ItemStack gameIcon(HubDestination destination, GameRanking.Candidate candidate) {
        ItemStack stack = ItemStack.of(material(destination));
        // The stack size shows how many play now, like the counters on game tiles.
        stack.setAmount(Math.clamp(candidate.players(), 1, stack.getMaxStackSize()));
        stack.editMeta(meta -> {
            boolean closed =
                    destination.gameId().filter(UnderConstruction::includes).isPresent();
            meta.customName(HubText.item("<gold><b>" + destination.displayName()));
            List<Component> lore = new ArrayList<>();
            if (closed) {
                lore.add(HubText.item("<yellow>⚠ W budowie"));
            } else if (candidate.open()) {
                lore.add(ratingLine(candidate.rating()));
                lore.add(HubText.item(
                        "<gray>Grają teraz: <white><players></white><queue>",
                        Placeholder.unparsed("players", String.valueOf(candidate.players())),
                        Placeholder.parsed("queue", queueText(destination))));
                if (candidate.friendsPlaying() > 0) {
                    lore.add(HubText.item(
                            "<aqua>Znajomi w tej grze: <count>",
                            Placeholder.unparsed("count", String.valueOf(candidate.friendsPlaying()))));
                }
            } else {
                lore.add(HubText.item("<yellow>Wkrótce!"));
            }
            lore.add(Component.empty());
            lore.addAll(HubText.lore(destination.description()));
            lore.add(Component.empty());
            if (closed) {
                lore.add(HubText.item(
                        candidate.open()
                                ? "<green>Kliknij, aby wejść <dark_gray>(tylko ekipa)"
                                : "<gray>Na razie nie wpuszczamy graczy."));
            } else if (candidate.open()) {
                lore.add(HubText.item("<green>Kliknij, aby zagrać"));
                candidate
                        .myVote()
                        .ifPresentOrElse(
                                vote -> lore.add(HubText.item(
                                        vote == GameRatings.Vote.LIKE
                                                ? "<dark_gray>Twoja ocena: <green>lubię"
                                                : "<dark_gray>Twoja ocena: <red>nie lubię")),
                                () -> {});
                lore.add(HubText.item("<dark_gray>Shift + lewy: lubię • Shift + prawy: nie lubię"));
            } else {
                lore.add(HubText.item(
                        settings.destination(destination.point()).isPresent()
                                ? "<green>Kliknij, aby pójść do bramy"
                                : "<red>Ten punkt nie jest jeszcze ustawiony"));
            }
            meta.lore(lore);
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        });
        return stack;
    }

    private String queueText(HubDestination destination) {
        int queued = destination.gameId().map(games::queued).orElse(0);
        return queued > 0 ? " <dark_gray>(" + queued + " w kolejce)" : "";
    }

    private static Component ratingLine(GameRatings.Summary rating) {
        OptionalInt percent = rating.likePercent();
        if (percent.isEmpty()) {
            return HubText.item("<gray>★ Brak ocen, bądź pierwszy!");
        }
        int value = percent.getAsInt();
        String color = value >= 80 ? "<green>" : value >= 50 ? "<yellow>" : "<red>";
        return HubText.item(
                color + "★ <percent>% lubi <dark_gray>(oceny: <votes>)",
                Placeholder.unparsed("percent", String.valueOf(value)),
                Placeholder.unparsed("votes", String.valueOf(rating.votes())));
    }

    private ItemStack placeIcon(HubDestination place) {
        boolean set = settings.destination(place.point()).isPresent();
        List<String> lore = new ArrayList<>(place.description());
        ItemStack stack = named(material(place), "<aqua>" + place.displayName(), lore);
        stack.editMeta(meta -> {
            List<Component> lines = new ArrayList<>(meta.lore() == null ? List.of() : meta.lore());
            lines.add(Component.empty());
            lines.add(HubText.item(
                    set ? "<green>Kliknij, aby się przenieść" : "<red>Ten punkt nie jest jeszcze ustawiony"));
            meta.lore(lines);
        });
        return stack;
    }

    private static ItemStack tabIcon(GameRanking.Tab tab, boolean selected) {
        Material material = switch (tab) {
            case POLECANE -> Material.NETHER_STAR;
            case POPULARNE -> Material.BLAZE_POWDER;
            case WSZYSTKIE -> Material.BOOK;
        };
        ItemStack stack = named(
                material,
                (selected ? "<green><b>" : "<yellow>") + tab.title(),
                List.of(selected ? "Ta zakładka jest otwarta." : "Kliknij, aby przełączyć."));
        if (selected) {
            stack.editMeta(meta -> meta.setEnchantmentGlintOverride(true));
        }
        return stack;
    }

    private ItemStack friendHead(HubFriends.Friend friend) {
        ItemStack stack = ItemStack.of(Material.PLAYER_HEAD);
        stack.editMeta(SkullMeta.class, meta -> {
            meta.setOwningPlayer(server.getOfflinePlayer(friend.id()));
            meta.customName(HubText.item(
                    (friend.online() ? "<green>● " : "<dark_gray>● ") + "<white><name>",
                    Placeholder.unparsed("name", friend.name())));
            List<Component> lore = new ArrayList<>();
            if (!friend.online()) {
                lore.add(HubText.item("<gray>Offline"));
            } else {
                friend.activity()
                        .ifPresentOrElse(
                                activity -> lore.add(
                                        HubText.item("<gray><where>", Placeholder.unparsed("where", activity.label()))),
                                () -> lore.add(HubText.item("<gray>Online")));
                if (friend.activity().map(PlayerActivity::joinable).orElse(false)) {
                    lore.add(Component.empty());
                    lore.add(HubText.item("<green>Kliknij, aby dołączyć"));
                }
            }
            meta.lore(lore);
        });
        return stack;
    }

    private void follow(Player player, HubFriends.Friend friend) {
        if (!friend.online()) {
            player.sendMessage(
                    HubText.text("<gray><name> jest teraz offline.", Placeholder.unparsed("name", friend.name())));
            return;
        }
        if (!friend.activity().map(PlayerActivity::joinable).orElse(false)) {
            player.sendMessage(HubText.text(
                    "<gray>Do <name> nie da się teraz dołączyć.", Placeholder.unparsed("name", friend.name())));
            return;
        }
        player.closeInventory();
        // The friends plugin checks everything (lobby, queue rules) and moves the player.
        player.performCommand("znajomi dolacz " + friend.name());
    }

    private ItemStack addFriendIcon() {
        return named(
                Material.EMERALD,
                "<green><b>Dodaj znajomego",
                friends.service().isPresent()
                        ? List.of("Zaproś kogoś do znajomych,", "żeby widzieć, w co gra.")
                        : List.of("Znajomi pojawią się w tym rzędzie.", "System znajomych już wkrótce!"));
    }

    private void addFriend(Player player) {
        friends.service()
                .ifPresentOrElse(
                        service -> service.openAddFriend(player.getUniqueId()),
                        () -> player.sendMessage(HubText.text("<yellow>System znajomych będzie wkrótce!")));
    }

    private void rate(Player player, HubDestination destination, ClickType click, GameRanking.Tab tab) {
        Optional<String> gameId = destination.gameId();
        if (gameId.isEmpty() || !games.isOpen(gameId.get(), player)) {
            player.sendMessage(HubText.text("<yellow>Tę grę ocenisz, gdy będzie dostępna."));
            return;
        }
        long played = profiles.profile(player.getUniqueId())
                .map(profile -> profile.stat(Stats.gamesPlayed(gameId.get())))
                .orElse(0L);
        if (played == 0) {
            player.sendMessage(HubText.text(
                    "<yellow>Najpierw zagraj w <game>, potem ją oceń.",
                    Placeholder.unparsed("game", destination.displayName())));
            return;
        }
        GameRatings.Vote vote = click.isRightClick() ? GameRatings.Vote.DISLIKE : GameRatings.Vote.LIKE;
        if (ratings.ratings().vote(gameId.get(), player.getUniqueId(), vote)) {
            ratings.save();
        }
        player.playSound(VOTED);
        player.sendActionBar(HubText.text(
                vote == GameRatings.Vote.LIKE
                        ? "<green>Dzięki za ocenę! Lubisz <game>."
                        : "<red>Dzięki za ocenę. Postaramy się, żeby ta gra była lepsza.",
                Placeholder.unparsed("game", destination.displayName())));
        open(player, tab);
    }

    private void travel(Player player, HubDestination destination) {
        Optional<String> closed = destination.gameId().filter(id -> ClosedGames.closedFor(player, id));
        if (closed.isPresent()) {
            ClosedGames.refuse(player, closed.get());
            return;
        }
        player.closeInventory();
        Optional<String> openGame = destination.gameId().filter(id -> games.isOpen(id, player));
        if (openGame.isPresent()) {
            departures.go(player, openGame.get());
            return;
        }
        settings.destination(destination.point())
                .ifPresentOrElse(
                        player::teleport,
                        () -> player.sendMessage(HubText.text("<red>Ten punkt nie jest jeszcze ustawiony.")));
    }

    private static Material material(HubDestination destination) {
        Material material = Material.matchMaterial(destination.icon());
        return material == null ? Material.PAPER : material;
    }

    private static ItemStack pane(Material material) {
        ItemStack stack = ItemStack.of(material);
        stack.editMeta(meta -> meta.setHideTooltip(true));
        return stack;
    }

    private static ItemStack named(Material material, String name, List<String> lore) {
        ItemStack stack = ItemStack.of(material);
        stack.editMeta(meta -> {
            meta.customName(HubText.item(name));
            meta.lore(HubText.lore(lore));
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        });
        return stack;
    }
}
