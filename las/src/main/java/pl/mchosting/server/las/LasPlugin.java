package pl.mchosting.server.las;

import static net.kyori.adventure.text.minimessage.MiniMessage.miniMessage;

import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.util.*;
import net.kyori.adventure.title.Title;
import org.bukkit.*;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import pl.mchosting.server.api.*;

public final class LasPlugin extends JavaPlugin implements PlayableGame, ActivitySource, Listener {

    private World world;
    private LobbyService lobby;
    private ForestShop shop;
    private final Map<UUID, Room> active = new HashMap<>();
    private final Set<UUID> waiting = new HashSet<>();
    private final Map<Integer, Party> parties = new LinkedHashMap<>();
    private final Map<UUID, Camp.Role> selections = new HashMap<>();
    private final Map<UUID, Set<ForestShop.Offer>> extras = new HashMap<>();
    private final Set<Integer> occupied = new HashSet<>();
    private final Random random = new Random();

    private static final class Party {
        final Set<UUID> players = new LinkedHashSet<>();
        int seconds = 15;
        boolean invited;
    }

    @Override
    public void onLoad() {
        // The flashlights and classes from the shop are cosmetics of the account.
        ResetPlan plan = new ResetPlan(getName())
                .wipeOnPlayers("mchosting:las_progress", "postęp w Przeklętym Lesie")
                .wipeOnWorlds("mchosting:las_top", "tablice wyników Lasu")
                .wipeOnWorlds("mchosting:las_plus", "tablice wyników Lasu");
        getServer().getServicesManager().register(ResetPlan.class, plan, this, ServicePriority.Normal);
    }

    @Override
    public void onEnable() {
        for (int size : new int[] {1, 2, 4, 6}) parties.put(size, new Party());
        var services = getServer().getServicesManager();
        lobby = Objects.requireNonNull(services.load(LobbyService.class));
        shop = new ForestShop(this, Objects.requireNonNull(services.load(ProfileService.class)));
        services.register(ShopSection.class, shop, this, ServicePriority.Normal);
        getServer().getPluginManager().registerEvents(shop, this);
        services.register(PlayableGame.class, this, this, ServicePriority.Normal);
        services.register(ActivitySource.class, this, this, ServicePriority.Normal);
        // First tick after the server started: the world loads before anyone asks for it.
        getServer().getScheduler().runTask(this, this::openWorld);
        getServer().getPluginManager().registerEvents(this, this);
        getLifecycleManager()
                .registerEventHandler(
                        LifecycleEvents.COMMANDS,
                        event -> event.registrar()
                                .register(
                                        Commands.literal("las")
                                                .requires(s -> s.getExecutor() instanceof Player)
                                                .executes(c -> {
                                                    join(((Player) c.getSource().getExecutor()).getUniqueId());
                                                    return 1;
                                                })
                                                .then(Commands.literal("zapros").executes(c -> {
                                                    invite((Player)
                                                            c.getSource().getExecutor());
                                                    return 1;
                                                }))
                                                .then(Commands.literal("sklep").executes(c -> {
                                                    Player p = (Player)
                                                            c.getSource().getExecutor();
                                                    if (isPlaying(p.getUniqueId())) shop.open(p.getUniqueId());
                                                    else p.sendMessage("Najpierw wejdź do gry przez /las.");
                                                    return 1;
                                                }))
                                                .then(Commands.literal("ranking")
                                                        .executes(c -> {
                                                            Player p = (Player) c.getSource()
                                                                    .getExecutor();
                                                            if (world == null)
                                                                p.sendMessage("Najpierw otwórz las przez /las.");
                                                            else
                                                                for (boolean plus : new boolean[] {false, true})
                                                                    p.sendMessage((plus ? "Plus" : "Klasyczny")
                                                                            + " • TOP 10 drużyn (noce)\n"
                                                                            + Journal.ranking(world, plus, "", 0));
                                                            return 1;
                                                        }))
                                                .then(Commands.literal("wyjdz").executes(c -> {
                                                    UUID id = ((Player) c.getSource()
                                                                    .getExecutor())
                                                            .getUniqueId();
                                                    if (isPlaying(id)) lobby.sendToLobby(id);
                                                    return 1;
                                                }))
                                                .build(),
                                        "Przeklęty Las • 99 nocy"));
        getServer().getScheduler().runTaskTimer(this, this::tick, 20, 20);
        getServer()
                .getScheduler()
                .runTaskTimer(
                        this,
                        () -> {
                            for (Room room : new HashSet<>(active.values())) {
                                if (room.rescue.flying()) room.rescue.spin();
                            }
                        },
                        2,
                        2);
    }

    @Override
    public String id() {
        return "las";
    }

    /**
     * Loads (the first time: generates) the forest world. Done right after the server starts, so
     * the first /las after a restart does not freeze the whole server while it loads.
     */
    private void openWorld() {
        if (world != null) return;
        world = Objects.requireNonNull(
                new WorldCreator("przeklety_las_v6").generator(new Forest()).createWorld());
        world.setDifficulty(Difficulty.NORMAL);
        world.setTime(13000);
    }

    @Override
    public int players() {
        return waiting.size() + active.size();
    }

    @Override
    public boolean isPlaying(UUID id) {
        return waiting.contains(id) || active.containsKey(id);
    }

    private int queue(UUID id) {
        for (var entry : parties.entrySet()) if (entry.getValue().players.contains(id)) return entry.getKey();
        return 0;
    }

    @Override
    public Optional<PlayerActivity> activity(UUID id) {
        int size = queue(id);
        // Friends of staff are not offered to join a game that is closed for them.
        boolean open = !UnderConstruction.includes(id())
                && waiting.contains(id)
                && (size == 0 || parties.get(size).players.size() < size);
        return isPlaying(id) ? Optional.of(new PlayerActivity(id(), "Przeklęty Las", open)) : Optional.empty();
    }

    @Override
    public FollowResult follow(UUID id, UUID friend) {
        if (!waiting.contains(friend) || isPlaying(id)) return FollowResult.NOT_POSSIBLE;
        int size = queue(friend);
        if (size > 0 && parties.get(size).players.size() >= size) return FollowResult.FULL;
        join(id);
        if (!waiting.contains(id)) return FollowResult.NOT_POSSIBLE;
        if (size > 0) enqueue(id, size);
        return FollowResult.JOINED;
    }

    private void invite(Player player) {
        UUID id = player.getUniqueId();
        int size = queue(id);
        FriendService friends = getServer().getServicesManager().load(FriendService.class);
        if (size < 2 || friends == null) {
            player.sendMessage("Wybierz obóz dla 2, 4 lub 6 osób. Zaproszenia wymagają pluginu Znajomi.");
            return;
        }
        Party party = parties.get(size);
        if (!party.players.iterator().next().equals(id)) {
            player.sendMessage("Zaprasza pierwsza osoba w kolejce.");
            return;
        }
        if (party.players.size() == size || party.invited) {
            player.sendMessage("Kolejka jest pełna lub zaproszenia już wysłano.");
            return;
        }
        party.invited = true;
        party.seconds = 30;
        for (UUID friend : friends.friends(id)) {
            Player target = Bukkit.getPlayer(friend);
            if (target != null && lobby.isInLobby(friend) && UnderConstruction.mayEnter(id(), target::hasPermission))
                target.sendMessage(
                        player.getName() + " zaprasza do Lasu! W menu znajomych wybierz dołączenie do gracza.");
        }
        player.sendMessage("Zaproszono znajomych z hubu. Start za 30 s lub po zebraniu kompletu.");
    }

    @Override
    public void join(UUID id) {
        Player player = Bukkit.getPlayer(id);
        if (player == null || isPlaying(id)) return;
        if (!UnderConstruction.mayEnter(id(), player::hasPermission)) {
            player.sendMessage(miniMessage()
                    .deserialize(
                            "<yellow>⚠ Przeklęty Las jest w budowie.</yellow> <gray>Na razie nie wpuszczamy graczy."));
            return;
        }
        if (!lobby.isInLobby(id)) {
            player.sendMessage("Najpierw wróć do hubu.");
            return;
        }
        openWorld();
        MinigameService queues = getServer().getServicesManager().load(MinigameService.class);
        if (queues != null) queues.leave(id);
        player.closeInventory();
        if (!player.teleport(new Location(world, 0.5, 65, 6.5, 180, 0))) return;
        if (waiting.isEmpty()) decorate();
        waiting.add(id);
        player.setGameMode(GameMode.ADVENTURE);
        player.setAllowFlight(false);
        player.getInventory().clear();
        player.sendMessage(
                "PPM na wełnie • zielona 1, niebieska 2, żółta 4, czerwona 6. Ponowne kliknięcie opuszcza kolejkę. /las zapros");
        player.sendMessage(
                "Kupiec • sklep, pulpit • ranking. Klasę wybierasz, klikając Drwala, Budowniczego albo Strażnika.");
    }

    private final List<org.bukkit.entity.Entity> decorations = new ArrayList<>();
    private final Map<UUID, String> hosts = new HashMap<>();
    private final List<Figures.Figure> figures = new ArrayList<>();

    private void clearDecorations() {
        decorations.forEach(org.bukkit.entity.Entity::remove);
        decorations.clear();
        hosts.clear();
        figures.forEach(Figures.Figure::remove);
        figures.clear();
    }

    /** How big the hosts are drawn, and how bright: it is night here. */
    private static final float HOST_SCALE = 1.35f;

    private static final int HOST_LIGHT = 12;

    /**
     * Puts a host of the lodge: a figure of the resource pack with a box for the clicks and its name.
     *
     * @param figure its name in resourcepack/npc/las.py
     * @return false when there are no figures without the resource pack
     */
    private boolean host(int x, int z, float yaw, String figure, String name) {
        Figures service = getServer().getServicesManager().load(Figures.class);
        if (service == null) return false;
        Location feet = new Location(world, x + 0.5, 65, z + 0.5, yaw, 0);
        var placed = service.place(
                "las/" + figure,
                new Figures.Place(world.getUID(), feet.getX(), feet.getY(), feet.getZ(), yaw),
                Figures.Style.of(HOST_SCALE).lit(HOST_LIGHT));
        if (placed.isEmpty()) return false;
        figures.add(placed.get());
        float top = placed.get().top();
        var box = world.spawn(feet, org.bukkit.entity.Interaction.class, e -> {
            e.setPersistent(false);
            e.setInteractionWidth(2);
            e.setInteractionHeight(top);
            e.setResponsive(true);
        });
        hosts.put(box.getUniqueId(), name);
        decorations.add(box);
        decorations.add(world.spawn(feet.clone().add(0, top + 0.25, 0), org.bukkit.entity.TextDisplay.class, e -> {
            e.setPersistent(false);
            e.setBillboard(org.bukkit.entity.Display.Billboard.CENTER);
            e.text(net.kyori.adventure.text.Component.text(name));
        }));
        return true;
    }

    /** Without the resource pack a villager stands there. */
    private void villager(int x, int z, String name) {
        var npc = world.spawn(new Location(world, x + 0.5, 65, z + 0.5), org.bukkit.entity.Villager.class, e -> {
            e.setAI(false);
            e.setPersistent(false);
            e.setInvulnerable(true);
            e.setCustomNameVisible(true);
            e.customName(net.kyori.adventure.text.Component.text(name));
        });
        hosts.put(npc.getUniqueId(), name);
        decorations.add(npc);
    }

    private void decorate() {
        clearDecorations();
        // They look at the players: the merchant next to his chest at the middle, the three classes at the arrival.
        if (host(-7, 0, -90, "kupiec", "Sklep")
                && host(-4, 10, 180, "drwal", "Drwal")
                && host(0, 10, 180, "budowniczy", "Budowniczy")
                && host(4, 10, 180, "straznik", "Strażnik")) {
            // The blocks for the classes stood before the villagers; here they would only be in the way.
            for (int x = -2; x <= 2; x += 2) world.getBlockAt(x, 65, 8).setType(Material.AIR);
        } else {
            villager(-7, 1, "Sklep");
            villager(-2, 9, "Drwal");
            villager(0, 9, "Budowniczy");
            villager(2, 9, "Strażnik");
        }
        for (int i = 0; i < 4; i++) {
            int size = Forest.SIZES[i];
            decorations.add(
                    world.spawn(new Location(world, 4 * i - 5.5, 67, -5.5), org.bukkit.entity.TextDisplay.class, e -> {
                        e.setPersistent(false);
                        e.setBillboard(org.bukkit.entity.Display.Billboard.CENTER);
                        e.text(net.kyori.adventure.text.Component.text("Obóz • " + size + " • PPM"));
                    }));
        }
        int x = -4;
        for (String model : List.of("widmo", "mgla", "rogaty")) {
            ItemStack icon = new ItemStack(Material.SKELETON_SKULL);
            if (getServer().isResourcePackRequired())
                icon.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "las/" + model)));
            decorations.add(world.spawn(new Location(world, x + 0.5, 67, -10), ItemDisplay.class, e -> {
                e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                e.setItemStack(icon);
                e.setPersistent(false);
                e.setBillboard(org.bukkit.entity.Display.Billboard.VERTICAL);
            }));
            x += 4;
        }
    }

    @EventHandler
    public void hostClick(PlayerInteractEntityEvent event) {
        Room room = active.get(event.getPlayer().getUniqueId());
        if (room != null) {
            room.rescue.interact(
                    event, room.camp, room.down.containsKey(event.getPlayer().getUniqueId()));
            return;
        }
        String name = hosts.get(event.getRightClicked().getUniqueId());
        if (name == null) return;
        event.setCancelled(true);
        UUID id = event.getPlayer().getUniqueId();
        if (!waiting.contains(id) || event.getHand() != EquipmentSlot.HAND) return;
        if (name.equals("Sklep")) shop.open(id);
        else
            for (Camp.Role role : Camp.Role.values())
                if (role.label.equals(name)) {
                    selections.put(id, role);
                    event.getPlayer().sendMessage("Wybrano: " + name);
                }
    }

    private void dequeue(UUID id) {
        for (Party party : parties.values())
            if (party.players.remove(id) && party.players.isEmpty()) {
                party.seconds = 15;
                party.invited = false;
            }
    }

    private void enqueue(UUID id, int size) {
        boolean cancel = queue(id) == size;
        Party party = parties.get(size);
        if (!cancel && party.players.size() >= size) {
            Bukkit.getPlayer(id).sendMessage("Obóz pełny.");
            return;
        }
        dequeue(id);
        if (!cancel) party.players.add(id);
    }

    private void tick() {
        for (Room room : new HashSet<>(active.values())) room.tick();
        for (var entry : parties.entrySet()) {
            Party party = entry.getValue();
            if (party.players.isEmpty()) continue;
            if (party.players.size() == entry.getKey()) party.seconds = Math.min(party.seconds, 5);
            for (UUID id : party.players) {
                Player p = Bukkit.getPlayer(id);
                if (p != null)
                    p.sendActionBar(miniMessage()
                            .deserialize("<gold>Obóz " + party.players.size() + "/" + entry.getKey() + " • Start za "
                                    + party.seconds + " s"));
            }
            if (--party.seconds > 0) continue;
            int slot = random.nextInt(Math.max(32, occupied.size() + 1)) + 1;
            while (occupied.contains(slot)) slot++;
            Room room = new Room(slot * Forest.SPACING);
            occupied.add(slot);
            for (UUID id : List.copyOf(party.players)) {
                Player p = Bukkit.getPlayer(id);
                if (p != null && waiting.contains(id)) room.enter(p);
            }
            if (room.members.isEmpty()) occupied.remove(slot);
            party.players.clear();
            party.invited = false;
            party.seconds = 15;
        }
    }

    @EventHandler
    public void interact(PlayerInteractEvent event) {
        Player p = event.getPlayer();
        UUID id = p.getUniqueId();
        Room room = active.get(id);
        if (room != null) {
            if (room.down.containsKey(id)) event.setCancelled(true);
            else room.interact(event);
            return;
        }
        if (!waiting.contains(id)) return;
        event.setCancelled(true);
        var block = event.getClickedBlock();
        if (block == null
                || event.getHand() != EquipmentSlot.HAND
                || event.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) return;
        Material type = block.getType();
        int pad = Arrays.asList(Forest.PADS).indexOf(type);
        if (pad >= 0) enqueue(id, Forest.SIZES[pad]);
        else if (type == Material.CHEST) shop.open(id);
        else if (type == Material.LECTERN) p.performCommand("las ranking");
        else if (type == Material.OAK_LOG || type == Material.BRICKS || type == Material.AMETHYST_BLOCK) {
            Camp.Role role = type == Material.OAK_LOG
                    ? Camp.Role.WOODCUTTER
                    : type == Material.BRICKS ? Camp.Role.BUILDER : Camp.Role.KEEPER;
            selections.put(id, role);
            p.sendMessage("Wybrano: " + role.label);
        }
    }

    void activate(Player p, ForestShop.Offer offer) {
        UUID id = p.getUniqueId();
        Room room = active.get(id);
        if (room != null) {
            room.activate(p, offer);
            return;
        }
        if (!waiting.contains(id)) return;
        var chosen = extras.computeIfAbsent(id, k -> EnumSet.noneOf(ForestShop.Offer.class));
        if (offer == null) {
            chosen.clear();
            selections.remove(id);
        } else if (offer == ForestShop.Offer.RANGER || offer == ForestShop.Offer.HERBS)
            selections.put(id, offer == ForestShop.Offer.RANGER ? Camp.Role.RANGER : Camp.Role.HERBALIST);
        else {
            if (offer == ForestShop.Offer.SOUL || offer == ForestShop.Offer.BLOOM) {
                chosen.remove(ForestShop.Offer.SOUL);
                chosen.remove(ForestShop.Offer.BLOOM);
            }
            chosen.add(offer);
        }
        p.sendMessage("Zapisano wybór na wyprawę.");
    }

    @EventHandler
    public void flashlight(PlayerSwapHandItemsEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        Room room = active.get(id);
        if (room != null && !room.down.containsKey(id)) room.flashlight(event);
    }

    private void leave(UUID id) {
        dequeue(id);
        if (waiting.remove(id) && waiting.isEmpty()) clearDecorations();
        selections.remove(id);
        extras.remove(id);
        shop.dismiss(id);
        Room room = active.remove(id);
        if (room != null) room.leave(id);
        Player p = Bukkit.getPlayer(id);
        if (p != null && room != null) {
            p.resetPlayerTime();
            p.resetPlayerWeather();
        }
    }

    @EventHandler
    public void damage(EntityDamageEvent event) {
        if (isPlaying(event.getEntity().getUniqueId())) event.setCancelled(true);
    }

    @EventHandler
    public void hunger(FoodLevelChangeEvent event) {
        if (isPlaying(event.getEntity().getUniqueId())) event.setCancelled(true);
    }

    @EventHandler
    public void spawnMob(CreatureSpawnEvent event) {
        if (event.getLocation().getWorld() == world && event.getSpawnReason() != CreatureSpawnEvent.SpawnReason.CUSTOM)
            event.setCancelled(true);
    }

    @EventHandler
    public void quit(PlayerQuitEvent event) {
        leave(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void change(PlayerChangedWorldEvent event) {
        if (event.getFrom() == world) leave(event.getPlayer().getUniqueId());
    }

    @Override
    public void onDisable() {
        Set<UUID> all = new HashSet<>(waiting);
        all.addAll(active.keySet());
        for (UUID id : all) {
            leave(id);
            lobby.sendToLobby(id);
        }
    }

    @EventHandler
    public void move(PlayerMoveEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        Room room = active.get(id);
        if (room != null
                && room.down.containsKey(id)
                && event.hasChangedPosition()
                && !(event instanceof PlayerTeleportEvent)) event.setCancelled(true);
    }

    private final class Room {
        final int origin;
        final Rescue rescue;
        final Map<UUID, Integer> down = new HashMap<>();

        Room(int origin) {
            this.origin = origin;
            rescue = new Rescue(world, origin, members);
        }

        private final Set<UUID> members = new HashSet<>();
        private final Map<Camp.Spirit, ItemDisplay> ghosts = new HashMap<>();
        private final Map<UUID, Camp.Role> roles = new HashMap<>();
        private final boolean[] visibleFences = new boolean[3];

        private final Timber timber = new Timber();
        private final Map<UUID, Supplies> packs = new HashMap<>();
        private final Hunt hunt = new Hunt();

        private final Map<UUID, Particle> beams = new HashMap<>();
        private final Map<UUID, Integer> streaks = new HashMap<>();
        private final Set<UUID> eligible = new HashSet<>();
        private boolean boosted;
        private boolean stableTeam;
        private int teamNights;
        private Camp camp = new Camp();

        void enter(Player player) {
            UUID id = player.getUniqueId();
            player.closeInventory();
            if (!player.teleport(spawn())) return;
            if (waiting.remove(id) && waiting.isEmpty()) clearDecorations();
            active.put(id, this);
            // Counts as a game played, like in the other modes, so the player can rate the Las in the menu.
            ProfileService profiles = getServer().getServicesManager().load(ProfileService.class);
            if (profiles != null && profiles.profile(id).isPresent())
                profiles.recordStat(id, Stats.gamesPlayed(id()), 1);
            if (members.isEmpty()) {
                syncFences(true);
                world.getBlockAt(origin - 3, 65, 3).setType(Material.JUKEBOX, false);
            }
            player.sendMessage("Z radia dobiega szept: Znajdźcie nas przed zmrokiem… " + rescue.status());
            player.sendMessage("Na drogach czekają lis i wilk. Za dnia kliknij PPM z zapasem grzybów w obozie.");
            members.add(id);
            teamNights = 0;
            stableTeam = false;
            if (boosted) player.sendMessage("Ten obóz gra w rankingu Plus.");
            player.sendMessage("/las sklep • klasy, zadania i dodatki. /las ranking • rekordy drużyn.");
            packs.computeIfAbsent(id, ignored -> new Supplies());
            player.sendMessage(
                    "Podejdź do ogniska, by oddać zbiory. PPM na kotle gotuje zupę, a na krośnie powiększa plecak.");
            Camp.Role chosen = selections.remove(id);
            roles.put(id, chosen == null ? Camp.Role.WOODCUTTER : chosen);
            if (chosen == Camp.Role.RANGER) activate(player, ForestShop.Offer.RANGER);
            for (var offer : extras.getOrDefault(id, Set.of())) activate(player, offer);
            extras.remove(id);
            player.sendMessage("Ratunek • kucaj przez 3 s obok powalonego gracza.");
            player.sendMessage(
                    "F • błysk latarki. Nocą celuj w Rogatego Strażnika z odległości do 18 bloków. Stół przy obozie: PPM • bateria za 2 drewna, Shift + PPM • ulepszenie obozu za 4. Drogi prowadzą do kopalni, tartaku, cmentarza i wieży.");
            player.sendMessage(
                    "Za sobą masz wybór klasy. PPM na dębie • Drwal, cegłach • Budowniczy, ametyście • Strażnik. Za dnia kliknij runę za 2 drewna, aby postawić zaporę. W chatkach za obozem są beczki i wejścia do krypty.");
            player.setGameMode(GameMode.ADVENTURE);
            player.setAllowFlight(false);
            player.getInventory().clear();
            player.sendMessage(
                    miniMessage()
                            .deserialize(
                                    "<gold>Przeklęty Las • 99 nocy</gold>\nZa dnia klikaj PPM pnie i czerwone grzyby. PPM na ognisku dodaje 15 żaru. Kucnij i kliknij za 4 drewna, aby wzmocnić obóz.\nNocą klikaj PPM kolorowe bloki na ścieżkach, by odpędzać duchy. Wyjście /las wyjdz"));
        }

        private Location spawn() {
            return new Location(world, origin + 0.5, 65, 3.5, 180, 0);
        }

        public void interact(PlayerInteractEvent event) {
            Player player = event.getPlayer();
            if (!isPlaying(player.getUniqueId())) return;
            event.setCancelled(true);
            var block = event.getClickedBlock();
            if (event.getHand() != EquipmentSlot.HAND
                    || block == null
                    || event.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) return;
            Material type = block.getType();
            UUID id = player.getUniqueId();
            if (type == Material.JUKEBOX) {
                rescue.radio(player, camp);
                return;
            }
            Camp.Role role = roles.get(id);
            Supplies pack = packs.get(id);
            if (type == Material.CAULDRON || type == Material.LOOM) {
                pack.unload(camp);
                player.sendMessage(type == Material.CAULDRON ? pack.cook(camp) : pack.sew(camp));
                return;
            }
            if (type == Material.CRAFTING_TABLE) {
                hunt.craft(player, camp);
                return;
            }
            if (type == Material.OAK_LOG || type == Material.BRICKS || type == Material.AMETHYST_BLOCK) {
                if (camp.night) {
                    player.sendMessage("Wybierz klasę za dnia.");
                    return;
                }
                Camp.Role chosen = switch (type) {
                    case OAK_LOG -> Camp.Role.WOODCUTTER;
                    case BRICKS -> Camp.Role.BUILDER;
                    default -> Camp.Role.KEEPER;
                };
                roles.put(id, chosen);
                player.sendMessage(
                        switch (chosen) {
                            case HERBALIST, RANGER -> chosen.label;
                            case WOODCUTTER -> "Drwal • 2 drewna z drzewa";
                            case BUILDER -> "Budowniczy • zapora za 1 drewno";
                            case KEEPER -> "Strażnik • podwójna moc run";
                        });
            } else if (type == Material.LODESTONE) {
                if (block.getY() < 60) player.teleport(spawn());
                else if (!camp.night) {
                    player.teleport(new Location(world, origin + 0.5, 51, 8.5, 180, 0));
                    player.sendMessage("Znajdź płaczący obsydian. Magnetyt prowadzi do obozu.");
                } else player.sendMessage("Krypta otwiera się o świcie.");
                return;
            } else if (type == Material.BARREL || type == Material.CRYING_OBSIDIAN) {
                boolean crypt = type == Material.CRYING_OBSIDIAN;
                if (!camp.loot(block.getX() + "," + block.getZ(), crypt)) {
                    player.sendMessage("Wróć o świcie.");
                    return;
                }
                player.sendMessage(crypt ? "Zapas z krypty • +4 grzyby" : "Zapasy chatki • +2 drewna");
            } else if (type == Material.SPRUCE_LOG || type == Material.RED_MUSHROOM_BLOCK) {
                long key = ((long) block.getX() << 32) | (block.getZ() & 0xffffffffL);
                boolean mushroom = type == Material.RED_MUSHROOM_BLOCK;
                if (!pack.gather(camp, key, mushroom, role)) {
                    player.sendMessage("Wróć o świcie lub opróżnij plecak przy ognisku.");
                    return;
                }
                new Journal(player).harvest();
                if (!mushroom) timber.fell(LasPlugin.this, block);
                player.sendMessage("W plecaku • drewno " + pack.logs + " • grzyby " + pack.mushrooms);
            } else if (type == Material.SOUL_CAMPFIRE) {
                pack.unload(camp);
                if (!camp.tend(player.isSneaking())) {
                    player.sendMessage("Brakuje drewna lub osiągnięto maksimum.");
                    return;
                }
            } else {
                int lane = Arrays.asList(Forest.RUNES).indexOf(type);
                if (lane < 0) return;
                if (!camp.night) {
                    if (camp.build(lane, role)) {
                        syncFences(false);
                        player.sendMessage("Zapora gotowa! Zatrzyma jedno uderzenie.");
                    } else player.sendMessage("Zapora już stoi lub brakuje drewna.");
                    return;
                }
                if (!camp.repel(lane, role)) return;
                for (int d = 2; d <= 18; d++)
                    world.spawnParticle(
                            Particle.END_ROD,
                            origin + 0.5 + Forest.DX[lane] * d,
                            66.4,
                            0.5 + Forest.DZ[lane] * d,
                            2,
                            0.1,
                            0.1,
                            0.1,
                            0);
                updateGhosts();
            }
            world.playSound(block.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1, 1);
        }

        private void syncFences(boolean force) {
            for (int lane = 0; lane < 3; lane++) {
                if (!force && visibleFences[lane] == camp.fences[lane]) continue;
                visibleFences[lane] = camp.fences[lane];
                for (int side = -1; side <= 1; side++) {
                    int x = Forest.DX[lane] * 6 + Forest.DZ[lane] * side;
                    int z = Forest.DZ[lane] * 6 + Forest.DX[lane] * side;
                    world.getBlockAt(origin + x, 65, z)
                            .setType(camp.fences[lane] ? Material.SPRUCE_FENCE : Material.AIR);
                }
            }
        }

        private void updateGhosts() {
            ghosts.entrySet().removeIf(entry -> {
                if (camp.spirits.contains(entry.getKey()) && entry.getValue().isValid()) return false;
                entry.getValue().remove();
                return true;
            });
            for (Camp.Spirit spirit : camp.spirits) {
                int lane = spirit.lane;
                Location at = new Location(
                        world,
                        origin + 0.5 + Forest.DX[lane] * spirit.distance,
                        66.5,
                        0.5 + Forest.DZ[lane] * spirit.distance);
                at.setDirection(new org.bukkit.util.Vector(-Forest.DX[lane], 0, -Forest.DZ[lane]));
                at.setYaw(at.getYaw() + 180);
                ItemDisplay ghost = ghosts.computeIfAbsent(
                        spirit,
                        ignored -> world.spawn(at, ItemDisplay.class, e -> {
                            ItemStack icon = new ItemStack(
                                    spirit.boss ? Material.WITHER_SKELETON_SKULL : Material.SKELETON_SKULL);
                            if (getServer().isResourcePackRequired()) {
                                icon.editMeta(meta -> meta.setItemModel(
                                        new NamespacedKey("mchosting", spirit.boss ? "las/mgla" : "las/widmo")));
                            }
                            e.setItemStack(icon);
                            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                            e.setPersistent(false);
                            e.setTeleportDuration(18);
                            e.setGlowing(true);
                            e.setCustomNameVisible(true);
                            var transform = e.getTransformation();
                            transform.getScale().set(spirit.boss ? 2.4f : 1.6f);
                            e.setTransformation(transform);
                        }));
                boolean hidden = camp.event() == Camp.Event.PHANTOMS
                        && !spirit.boss
                        && spirit.distance > 6
                        && camp.seconds % 4 < 2;
                ghost.setVisibleByDefault(!hidden);
                ghost.teleport(at);
                ghost.customName(
                        miniMessage().deserialize(spirit.boss ? "<red>Pan Mgły • " + spirit.health : "<aqua>Widmo"));
            }
        }

        public void flashlight(PlayerSwapHandItemsEvent event) {
            if (!isPlaying(event.getPlayer().getUniqueId())) return;
            event.setCancelled(true);
            hunt.flash(event.getPlayer(), beams.getOrDefault(event.getPlayer().getUniqueId(), Particle.END_ROD));
        }

        void activate(Player player, ForestShop.Offer offer) {
            UUID id = player.getUniqueId();
            Supplies pack = packs.get(id);
            if (camp.night) {
                player.sendMessage("Zmień wyposażenie za dnia.");
                return;
            }
            if (offer == null) {
                if (pack.load() > pack.capacity) {
                    player.sendMessage("Najpierw opróżnij plecak przy ognisku.");
                    return;
                }
                pack.fast = false;
                pack.pockets = false;
                beams.remove(id);
                roles.put(id, Camp.Role.WOODCUTTER);
                player.sendMessage("Przywrócono wyposażenie Drwala.");
                return;
            }
            switch (offer) {
                case HERBS -> roles.put(id, Camp.Role.HERBALIST);
                case RANGER -> roles.put(id, Camp.Role.RANGER);
                case PACK -> pack.pockets = true;
                case SPEED -> pack.fast = true;
                case SOUL -> beams.put(id, Particle.SOUL_FIRE_FLAME);
                case BLOOM -> beams.put(id, Particle.CHERRY_LEAVES);
            }
            if (offer.premiumBonus() && !boosted) {
                boosted = true;
                teamNights = 0;
                world.getPlayers().stream()
                        .filter(p -> members.contains(p.getUniqueId()))
                        .forEach(p -> p.sendMessage("Włączono premię • do końca wyprawy obowiązuje ranking Plus."));
            }
            player.sendMessage("Aktywowano: " + offer.name);
        }

        private void rewardNight() {
            List<String> names = new ArrayList<>();
            for (UUID id : eligible) {
                Player player = getServer().getPlayer(id);
                if (player == null) continue;
                new Journal(player).survived(streaks.merge(id, 1, Integer::sum));
                names.add(player.getName());
            }
            if (stableTeam && !names.isEmpty() && names.size() == members.size() && eligible.equals(members)) {
                Collections.sort(names);
                Journal.ranking(world, boosted, String.join(", ", names), ++teamNights);
            }
            eligible.clear();
        }

        private void tick() {
            if (members.isEmpty()) return;
            if (rescue.tick(camp)) {
                finish(
                        "Ewakuacja udana! Gdy helikopter wzbił się ponad mgłę, Strażnik po raz ostatni rozświetlił drogę do domu.");
                return;
            }
            if (rescue.flying()) return;
            for (UUID id : members) {
                Player player = getServer().getPlayer(id);
                if (player == null) continue;
                Supplies pack = packs.get(id);
                boolean near = player.getLocation().distanceSquared(new Location(world, origin + 0.5, 65, 0.5)) <= 25;
                if (near) pack.unload(camp);
                pack.tick(camp, !near && camp.night && camp.event() == Camp.Event.FROST);
            }
            if (camp.fire <= 0) {
                finish("Ogień zgasł • noc " + camp.round);
                return;
            }
            Camp.Result result = camp.tick(members.size());
            if (result == Camp.Result.DUSK) {
                eligible.addAll(members);
                stableTeam = true;
            }
            if (result == Camp.Result.DAWN || result == Camp.Result.WON) rewardNight();
            if (result == Camp.Result.DAWN) timber.restore();

            syncFences(false);
            updateGhosts();
            if (result == Camp.Result.LOST || result == Camp.Result.WON) {
                finish(result == Camp.Result.WON ? "Przetrwaliście 99 nocy!" : "Ogień zgasł • noc " + camp.round);
                return;
            }
            Set<UUID> targets = new HashSet<>(members);
            targets.removeAll(down.keySet());
            hunt.tick(world, targets, camp, origin, victim -> {
                if (members.size() == 1) {
                    victim.teleport(spawn());
                    camp.fire -= 10;
                    victim.sendMessage("Strażnik dopadł Cię! −10 żaru.");
                    return;
                }
                down.put(victim.getUniqueId(), 21);
                for (UUID id : members) {
                    Player p = Bukkit.getPlayer(id);
                    if (p != null)
                        p.sendMessage(victim.getName() + " potrzebuje pomocy! X "
                                + (victim.getLocation().getBlockX() - origin) + " Z "
                                + victim.getLocation().getBlockZ() + " względem ogniska. Kucaj obok przez 3 s.");
                }
            });
            rescue();
            if (camp.fire <= 0) {
                finish("Ogień zgasł • noc " + camp.round);
                return;
            }

            for (UUID id : List.copyOf(members)) {
                Player p = getServer().getPlayer(id);
                if (p == null) continue;
                if (result == Camp.Result.DUSK || result == Camp.Result.DAWN || camp.seconds == Camp.DAY - 1) {
                    p.setPlayerTime(camp.night ? 18000 : 1000, false);
                    p.setPlayerWeather(
                            camp.night && camp.event() == Camp.Event.STORM ? WeatherType.DOWNFALL : WeatherType.CLEAR);
                }
                if (down.containsKey(id)) {
                    p.sendActionBar(miniMessage().deserialize("<red>Czekaj na pomoc • " + down.get(id) + " s"));
                    continue;
                }
                if (Math.abs(p.getLocation().getBlockX() - origin) > 72
                        || Math.abs(p.getLocation().getBlockZ()) > 72
                        || p.getLocation().getY() < 50
                        || (camp.night && p.getLocation().getY() < 60)) p.teleport(spawn());
                if (camp.night && camp.event() == Camp.Event.FROST)
                    world.spawnParticle(Particle.SNOWFLAKE, p.getLocation().add(0, 2, 0), 30, 4, 2, 4, 0.05);
                if (camp.night && camp.event() == Camp.Event.ECLIPSE && camp.seconds % 5 == 0) {
                    p.addPotionEffect(new org.bukkit.potion.PotionEffect(
                            org.bukkit.potion.PotionEffectType.DARKNESS, 100, 0, false, false));
                }
                if (result == Camp.Result.DUSK) p.sendMessage(camp.event().title);
                if (!camp.night && camp.seconds == 15) p.sendMessage("Za 15 s • " + camp.event().title);
                if (result == Camp.Result.DUSK || result == Camp.Result.DAWN) {
                    p.showTitle(Title.title(
                            miniMessage().deserialize(camp.night ? "<red>Noc " + camp.round : "<gold>Świt"),
                            miniMessage()
                                    .deserialize(
                                            camp.night ? "PPM na runie przed duchem!" : "Zbieraj drewno i grzyby")));
                    p.playSound(p, camp.night ? Sound.ENTITY_ENDERMAN_STARE : Sound.BLOCK_NOTE_BLOCK_CHIME, 1, 1);
                }
                Supplies pack = packs.get(id);
                p.sendActionBar(miniMessage()
                        .deserialize(
                                (camp.night ? "<aqua>Noc " : "<yellow>Dzień ") + camp.round + "/99 • " + camp.seconds
                                        + " s <gold>Żar " + camp.fire + "% <green>Drewno " + camp.wood + " • Grzyby "
                                        + camp.food
                                        + " • Obóz " + camp.level + "/3 • " + "F " + hunt.remaining(id) + " • Plecak "
                                        + pack.load()
                                        + "/" + pack.space() + " • Sytość " + pack.satiety + "%"));
            }
        }

        private final Map<UUID, Integer> aid = new HashMap<>();

        private void rescue() {
            for (UUID id : List.copyOf(down.keySet())) {
                Player victim = Bukkit.getPlayer(id);
                if (victim == null) continue;
                boolean helping = world.getPlayers().stream()
                        .anyMatch(p -> members.contains(p.getUniqueId())
                                && !down.containsKey(p.getUniqueId())
                                && p.isSneaking()
                                && p.getLocation().distanceSquared(victim.getLocation()) <= 9);
                if (!helping) aid.remove(id);
                boolean saved = helping && aid.merge(id, 1, Integer::sum) >= 3;
                if (!saved && down.merge(id, -1, Integer::sum) > 0) continue;
                down.remove(id);
                aid.remove(id);
                if (!saved) {
                    camp.fire -= 10;
                    victim.teleport(spawn());
                }
                victim.sendMessage(saved ? "Drużyna Cię uratowała!" : "Powrót do obozu • −10 żaru");
            }
        }

        private void leave(UUID id) {
            rescue.leave(id);
            down.remove(id);
            aid.remove(id);
            roles.remove(id);
            beams.remove(id);
            streaks.remove(id);
            eligible.remove(id);
            if (members.contains(id)) {
                teamNights = 0;
                stableTeam = false;
                shop.dismiss(id);
            }
            if (members.remove(id) && members.isEmpty()) {
                timber.restore();
                packs.clear();
                rescue.clear();
                occupied.remove(origin / Forest.SPACING);
                boosted = false;
                hunt.clear();
                camp = new Camp();
                syncFences(false);
                updateGhosts();
            }
        }

        private void finish(String message) {
            for (UUID id : List.copyOf(members)) {
                Player player = getServer().getPlayer(id);
                if (player != null) player.sendMessage(message);
                LasPlugin.this.leave(id);
                lobby.sendToLobby(id);
            }
        }
    }
}
