package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.*;

import com.destroystokyo.paper.event.player.PlayerStopSpectatingEntityEvent;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.util.*;
import java.util.function.Consumer;
import java.util.logging.Level;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import pl.mchosting.server.api.*;
import pl.mchosting.server.legendy.Expedition.Member;

public final class LegendyPlugin extends JavaPlugin implements PlayableGame, ActivitySource, Listener {
    private final Map<UUID, Expedition> rooms = new HashMap<>();
    private final Map<UUID, Member> members = new HashMap<>();
    private final Random random = new Random();
    private Guilds guilds;
    private LegendsSidebar sidebar;
    private ModelGallery gallery;
    private Menus menus;

    /** The menus of this plugin (for code that has no plugin reference, e.g. {@link Challenge#open}). */
    static Menus menus() {
        return getPlugin(LegendyPlugin.class).menus;
    }

    /** The one who plays Legends as {@code player}, in whatever party, or null. */
    static Member member(Player player) {
        return getPlugin(LegendyPlugin.class).members.get(player.getUniqueId());
    }

    private int guild(Player p, String args) {
        Member m = members.get(p.getUniqueId());
        if (m == null || rooms.get(p.getUniqueId()).battle != null) {
            p.sendMessage(text("<yellow>Otwórz gildię w Koloseum Legend."));
            return 0;
        }
        guilds.command(m, args);
        return 1;
    }

    /**
     * The Colosseum world. v13 is the small town in the old ruin with the altar of the rainbow egg and the plates of the
     * armourer and the alchemist: chunks generated earlier keep their old blocks, so a new layout needs a new world. Older worlds stay on
     * disk untouched; no player data lives in them.
     */
    static final String COLOSSEUM_WORLD = Weather.PREFIX + "koloseum_v13";

    private World world;
    private LobbyService lobby;
    private Duos duos;
    private int failures;

    /** Runs a part of the command {@code /legendy} for the player who typed it. */
    private static int run(CommandContext<CommandSourceStack> context, Consumer<Player> action) {
        action.accept((Player) context.getSource().getExecutor());
        return 1;
    }

    /** The window for playing in two, or what to do to see it. */
    private void duo(Player player) {
        Member member = members.get(player.getUniqueId());
        if (member == null)
            player.sendMessage(text("<yellow>Okno Duet otworzysz w Koloseum. Wejdź do Legend: /legendy"));
        else if (!menus.idle(member)) member.tell("<yellow>Okno Duet otworzysz po powrocie z wyprawy.");
        else menus.duo(member);
    }

    @Override
    public void onEnable() {
        getLogger().info("Legendy • Koloseum v5 • podróże i kolekcja • obsługa zapisów 1–4");
        CombatData.load();
        Pack.loadRigs();
        ArmorLook.load();
        HatcheryColors.load();
        Tutorial.prepare();
        gallery = new ModelGallery();
        guilds = new Guilds(
                getDataFolder().toPath().resolve("guilds.properties"),
                java.util.concurrent.Executors.newSingleThreadExecutor(task -> {
                    Thread thread = new Thread(task, "Legendy guild save");
                    thread.setDaemon(true);
                    return thread;
                }));
        guilds.legends = m -> open(m.player.getUniqueId());
        guilds.playing = members::containsKey;
        var services = getServer().getServicesManager();
        lobby = Objects.requireNonNull(services.load(LobbyService.class));
        duos = new Duos(this, lobby, new Duos.Rooms() {
            @Override
            public Expedition of(UUID id) {
                return rooms.get(id);
            }

            @Override
            public boolean enter(UUID id, Expedition room) {
                return LegendyPlugin.this.enter(id, room);
            }

            @Override
            public boolean move(UUID id, Expedition room) {
                return LegendyPlugin.this.move(id, room);
            }
        });
        menus = new Menus(
                this,
                guilds,
                duos,
                new Menus.Hooks(
                        rooms::get,
                        m -> lobby.sendToLobby(m.player.getUniqueId()),
                        m -> openCompanions(m, rooms.get(m.player.getUniqueId())),
                        (m, count) -> hatch(m, rooms.get(m.player.getUniqueId()), count),
                        (m, count) -> openRainbow(m, rooms.get(m.player.getUniqueId()), count),
                        duos::closed));
        sidebar = new LegendsSidebar(services.load(ProfileService.class), guilds, rooms);
        services.register(PlayableGame.class, this, this, ServicePriority.Normal);
        services.register(ActivitySource.class, this, this, ServicePriority.Normal);
        getServer().getPluginManager().registerEvents(this, this);
        getServer().getPluginManager().registerEvents(new Weather(), this);
        for (World loaded : getServer().getWorlds()) if (Weather.legends(loaded.getName())) Weather.calm(loaded);
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            event.registrar()
                    .register(
                            new AdminCommand(rooms, members, guilds, sidebar::update).node(),
                            "Legendy • narzędzia testowe admina");
            event.registrar()
                    .register(
                            Commands.literal("legendy")
                                    .requires(s -> s.getExecutor() instanceof Player)
                                    .executes(c -> {
                                        join(((Player) c.getSource().getExecutor()).getUniqueId());
                                        return 1;
                                    })
                                    .then(Commands.literal("galeria")
                                            .requires(
                                                    source -> source.getSender().hasPermission(ModelGallery.PERMISSION))
                                            .executes(c -> visitGallery(
                                                    (Player) c.getSource().getExecutor(), 0, 1))
                                            .then(Commands.argument(
                                                            "pomocnik",
                                                            com.mojang.brigadier.arguments.IntegerArgumentType.integer(
                                                                    1, Roster.NAMES.length))
                                                    .executes(c -> visitGallery(
                                                            (Player) c.getSource()
                                                                    .getExecutor(),
                                                            0,
                                                            c.getArgument("pomocnik", Integer.class))))
                                            .then(Commands.literal("wrogowie")
                                                    .executes(c -> visitGallery(
                                                            (Player) c.getSource()
                                                                    .getExecutor(),
                                                            1,
                                                            0)))
                                            .then(Commands.literal("bossowie")
                                                    .executes(c -> visitGallery(
                                                            (Player) c.getSource()
                                                                    .getExecutor(),
                                                            2,
                                                            0)))
                                            .then(Commands.literal("powrot").executes(c -> {
                                                Player player =
                                                        (Player) c.getSource().getExecutor();
                                                if (gallery.contains(player.getWorld()))
                                                    lobby.sendToLobby(player.getUniqueId());
                                                return 1;
                                            })))
                                    .then(Commands.literal("bron")
                                            .requires(
                                                    source -> source.getSender().hasPermission(ModelGallery.PERMISSION))
                                            .then(Commands.argument("nazwa", StringArgumentType.word())
                                                    .suggests((c, builder) -> {
                                                        CombatData.armory()
                                                                .all()
                                                                .forEach(w -> builder.suggest(w.id()));
                                                        return builder.buildFuture();
                                                    })
                                                    .executes(c -> giveWeapon(
                                                            (Player) c.getSource()
                                                                    .getExecutor(),
                                                            c.getArgument("nazwa", String.class)))))
                                    .then(Commands.literal("gildia")
                                            .executes(c ->
                                                    guild((Player) c.getSource().getExecutor(), ""))
                                            .then(Commands.argument("akcja", StringArgumentType.greedyString())
                                                    .executes(c -> guild(
                                                            (Player) c.getSource()
                                                                    .getExecutor(),
                                                            c.getArgument("akcja", String.class)))))
                                    .then(Commands.literal("duet").executes(c -> run(c, this::duo)))
                                    .then(Commands.literal("zapros")
                                            .then(Commands.argument("nick", StringArgumentType.word())
                                                    .suggests((c, builder) -> {
                                                        for (Player one :
                                                                getServer().getOnlinePlayers())
                                                            if (one
                                                                    != c.getSource()
                                                                            .getExecutor())
                                                                builder.suggest(one.getName());
                                                        return builder.buildFuture();
                                                    })
                                                    .executes(c -> run(
                                                            c,
                                                            player -> duos.invite(
                                                                    player, c.getArgument("nick", String.class))))))
                                    .then(Commands.literal("dolacz")
                                            .executes(c -> run(c, player -> duos.accept(player, null, false)))
                                            .then(Commands.argument("nick", StringArgumentType.word())
                                                    .executes(c -> run(
                                                            c,
                                                            player -> duos.accept(
                                                                    player,
                                                                    c.getArgument("nick", String.class),
                                                                    false)))
                                                    .then(Commands.literal("teraz")
                                                            .executes(c -> run(
                                                                    c,
                                                                    player -> duos.accept(
                                                                            player,
                                                                            c.getArgument("nick", String.class),
                                                                            true))))))
                                    .then(Commands.literal("odrzuc")
                                            .executes(c -> run(c, player -> duos.refuse(player, (String) null)))
                                            .then(Commands.argument("nick", StringArgumentType.word())
                                                    .executes(c -> run(
                                                            c,
                                                            player -> duos.refuse(
                                                                    player, c.getArgument("nick", String.class))))))
                                    .then(Commands.literal("zaproszenia")
                                            .then(Commands.literal("wszyscy")
                                                    .executes(c -> run(c, player -> duos.allow(player, true, true))))
                                            .then(Commands.literal("znajomi")
                                                    .executes(c -> run(c, player -> duos.allow(player, true, false))))
                                            .then(Commands.literal("nikt")
                                                    .executes(c -> run(c, player -> duos.allow(player, false, false)))))
                                    .then(Commands.literal("wyjdz").executes(c -> {
                                        UUID id = ((Player) c.getSource().getExecutor()).getUniqueId();
                                        if (isPlaying(id)) lobby.sendToLobby(id);
                                        return 1;
                                    }))
                                    .build(),
                            "Legendy • drużyna i wyprawy");
        });
        getServer()
                .getScheduler()
                .runTaskTimer(
                        this,
                        () -> {
                            for (Expedition room : new HashSet<>(rooms.values())) alone(room::step);
                            members.values().forEach(sidebar::update);
                            for (Member member : members.values()) {
                                sidebar.show(member.player, !staged(member.player.getUniqueId()));
                                if (CompanionScreen.isOpen(member)) ((CompanionScreen) member.screen).spin();
                                if (member.screen instanceof DuoScreen screen) screen.tick();
                            }
                            gallery.update();
                        },
                        5,
                        5);
        // Weapon combat needs every tick: windups and hits are only a few ticks apart.
        getServer()
                .getScheduler()
                .runTaskTimer(
                        this,
                        () -> {
                            // The plugin that draws the armour starts after this one.
                            Outfits outfits = getServer().getServicesManager().load(Outfits.class);
                            for (Expedition room : new HashSet<>(rooms.values()))
                                alone(() -> {
                                    room.fray.tick();
                                    room.animate();
                                    if (room.bossModel != null) room.bossModel.tick();
                                    if (outfits != null)
                                        for (Member member : room.party) member.look.tick(outfits, room.battle == null);
                                });
                        },
                        1,
                        1);
    }

    /** Moves one room: when something breaks there, everybody else plays on. The console is told now and then. */
    private void alone(Runnable step) {
        try {
            step.run();
        } catch (RuntimeException failure) {
            if (failures++ % 200 == 0) getLogger().log(Level.SEVERE, "A room failed (" + failures + ")", failure);
        }
    }

    /** Test command: gives a weapon with its full reveal, exactly as a boss drop would. */
    private int giveWeapon(Player player, String name) {
        UUID id = player.getUniqueId();
        Expedition room = rooms.get(id);
        var weapon = CombatData.armory().get(name);
        if (room == null || room.battle != null || weapon == null) {
            player.sendMessage(text("<yellow>Użyj na placu Legend: /legendy bron <nazwa broni>."));
            return 0;
        }
        room.fray.grant(members.get(id), weapon, 10);
        return 1;
    }

    private int visitGallery(Player player, int section, int number) {
        if (isPlaying(player.getUniqueId())) lobby.sendToLobby(player.getUniqueId());
        return switch (section) {
            case 1 -> gallery.visitEnemies(player);
            case 2 -> gallery.visitBosses(player);
            default -> gallery.visit(player, ModelGallery.companionRow(number));
        };
    }

    @Override
    public void onDisable() {
        if (gallery != null) gallery.clear();
        for (UUID id : List.copyOf(rooms.keySet())) {
            leave(id);
            lobby.sendToLobby(id);
        }
        if (guilds != null) guilds.close();
    }

    @Override
    public String id() {
        return "legendy";
    }

    @Override
    public int players() {
        return rooms.size();
    }

    @Override
    public boolean isPlaying(UUID id) {
        return rooms.containsKey(id);
    }

    @Override
    public Optional<PlayerActivity> activity(UUID id) {
        Expedition room = rooms.get(id);
        return room == null ? Optional.empty() : Optional.of(new PlayerActivity(id(), "Legendy", duos.walkIn(id)));
    }

    @Override
    public FollowResult follow(UUID id, UUID friend) {
        Expedition room = rooms.get(friend);
        if (room == null || room.battle != null) return FollowResult.NOT_POSSIBLE;
        if (room.party.size() > 1) return FollowResult.FULL;
        if (!duos.walkIn(friend)) return FollowResult.NOT_POSSIBLE;
        // Who does not know the game yet comes to their own Colosseum first, for the tutorial.
        return enter(id, room) && rooms.get(id) == room ? FollowResult.JOINED : FollowResult.NOT_POSSIBLE;
    }

    @Override
    public void join(UUID id) {
        if (isPlaying(id)) {
            open(id);
            return;
        }
        enter(id, null);
    }

    private void entryError(Player player, String reason) {
        player.sendActionBar(text("<red>Nie udało się wejść do Legend"));
        player.sendMessage(text("<red>" + reason));
    }

    /** Takes a player from the hub to {@code existing}, or (null) to a Colosseum of their own. */
    private boolean enter(UUID id, Expedition existing) {
        Player p = getServer().getPlayer(id);
        if (p == null) return false;
        if (!lobby.isInLobby(id) || isPlaying(id)) {
            p.sendMessage(text("<yellow>Najpierw wróć do huba."));
            return false;
        }
        return arrive(p, existing);
    }

    /** Takes a player who is already in the Colosseum to another one: {@code existing}, or (null) one of their own. */
    private boolean move(UUID id, Expedition existing) {
        Player p = getServer().getPlayer(id);
        if (p == null || !isPlaying(id)) return false;
        leave(id);
        if (arrive(p, existing)) return true;
        lobby.sendToLobby(id);
        return false;
    }

    private boolean arrive(Player p, Expedition existing) {
        UUID id = p.getUniqueId();
        Member m;
        try {
            m = new Member(p, new NamespacedKey(this, "roster"));
        } catch (IllegalArgumentException | IndexOutOfBoundsException error) {
            getLogger()
                    .warning("Nie można odczytać drużyny Legend ("
                            + error.getClass().getSimpleName() + ")");
            entryError(p, "Nie udało się odczytać drużyny. Zapis pozostał bez zmian. Zgłoś błąd administracji.");
            return false;
        }
        if (world == null) {
            try {
                world = Objects.requireNonNull(new WorldCreator(COLOSSEUM_WORLD)
                        .biomeProvider(new DistrictBiomes())
                        .generator(new Islands())
                        .createWorld());
                world.setDifficulty(Difficulty.NORMAL);
                // Only what the game itself puts here lives here (see spawn below). The search for places for wild
                // animals and monsters took most of every tick, for nothing.
                world.setGameRule(GameRules.SPAWN_MOBS, false);
                Weather.calm(world);
                world.setTime(18000);
            } catch (RuntimeException error) {
                getLogger().log(java.util.logging.Level.SEVERE, "Błąd ładowania Koloseum Legend", error);
                entryError(p, "Koloseum nie jest dostępne. Spróbuj ponownie za chwilę.");
                return false;
            }
        }
        // Who does not know the game yet learns it alone, whoever they came for.
        boolean learner = Tutorial.needed(m) != null;
        if (learner && existing != null)
            m.tell("<gold>Najpierw krótki samouczek, około 5 minut. <gray>Potem zagracie razem.");
        Expedition room = learner ? null : existing;
        if (room == null) {
            Set<Integer> used = new HashSet<>();
            rooms.values().forEach(r -> used.add(r.x));
            int x = 0;
            while (used.contains(x)) x += Colosseum.SPACING;
            room = new Expedition(world, x, guilds);
        }
        MinigameService queues = getServer().getServicesManager().load(MinigameService.class);
        if (queues != null) queues.leave(id);
        p.closeInventory();
        if (!p.teleport(room.spawn())) {
            entryError(p, "Teleport do Koloseum został anulowany. Spróbuj ponownie przez /legendy.");
            return false;
        }
        p.setGameMode(GameMode.ADVENTURE);
        p.setAllowFlight(false);
        rooms.put(id, room);
        members.put(id, m);
        guilds.remember(m);
        m.page = m.roster.unlocked / 5;
        if (!learner) m.tell("<aqua>Slot 7 • menu Legend   Slot 8 • sklep   Slot 9 • kompas Koloseum");
        if (m.armorNews)
            m.tell("<gold>Nowość • zbroje zamiast Siły i Skupienia! <gray>Za wygrane wcześniej lochy masz już pierwsze"
                    + " części. Zmienisz je u Zbrojmistrza, po prawej stronie drogi od wejścia.");
        if (m.wardrobe.bare()) m.tell("<gray>Rzeczy ze sklepu masz tu zdjęte. Założysz je z powrotem u Zbrojmistrza.");
        for (int hero : m.roster.benched)
            m.tell("<gold>Nowość • w walce są teraz 3 miejsca dla pomocników, a każdy z nich jest silniejszy. <gray>"
                    + Roster.NAMES[hero] + " wraca do kolekcji ze wszystkimi ulepszeniami. Skład zmienisz u druida.");
        p.getInventory().clear();
        room.party.add(m);
        room.refresh();
        sidebar.update(m);
        m.save();
        if (learner) {
            m.tutorial = Tutorial.of(m, room);
            m.tutorial.welcome();
            return true;
        }
        if (existing == null) {
            p.sendMessage(Duos.hint());
            getServer().getScheduler().runTask(this, () -> open(id));
            return true;
        }
        duos.closed(room);
        for (Member a : room.party) {
            a.tell("<green>Duet gotowy! Wybierzcie wspólną krainę.");
            var top = a.player.getOpenInventory().getTopInventory();
            if (a != m && a.screen != null && a.screen.inventory() == top) menus.duo(a);
        }
        getServer().getScheduler().runTask(this, () -> {
            if (rooms.get(id) == existing) menus.duo(members.get(id));
        });
        return true;
    }

    private void open(UUID id) {
        Expedition room = rooms.get(id);
        if (room == null || room.battle != null || staged(id)) return;
        menus.home(members.get(id));
    }

    private void leave(UUID id) {
        duos.left(id);
        menus.forget(id);
        Expedition room = rooms.remove(id);
        if (room == null) return;
        Member m = members.remove(id);
        room.plaza.hatchery.leave(m);
        room.theatre.leave(m);
        if (m.tutorial != null) m.tutorial.leave();
        room.fray.forget(m);
        sidebar.remove(m.player);
        m.save();
        room.resetOffers();
        Expedition.stride(m.player, false);
        Expedition.hurry(m.player, 0);
        Outfits outfits = getServer().getServicesManager().load(Outfits.class);
        if (outfits != null) m.look.clear(outfits);
        m.player.resetPlayerTime();
        m.stand();
        room.party.remove(m);
        room.clear();
        if (!room.party.isEmpty()) {
            if (room.battle != null) room.finish("<yellow>Partner opuścił wyprawę");
            else room.refresh();
        }
    }

    @EventHandler
    public void quit(PlayerQuitEvent e) {
        leave(e.getPlayer().getUniqueId());
        duos.quit(e.getPlayer().getUniqueId());
    }

    @EventHandler(ignoreCancelled = true)
    public void galleryTeleport(PlayerTeleportEvent event) {
        if (gallery.contains(event.getTo().getWorld()) && !event.getPlayer().hasPermission(ModelGallery.PERMISSION))
            event.setCancelled(true);
    }

    @EventHandler
    public void galleryJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (gallery.contains(player.getWorld()) && !player.hasPermission(ModelGallery.PERMISSION))
            getServer().getScheduler().runTask(this, () -> lobby.sendToLobby(player.getUniqueId()));
    }

    /** A command may take the player to another world, which the server refuses while a weapon model rides on them. */
    @EventHandler(priority = org.bukkit.event.EventPriority.LOWEST)
    public void command(PlayerCommandPreprocessEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        Expedition room = rooms.get(id);
        if (room != null) room.fray.hands.drop(members.get(id));
    }

    @EventHandler
    public void change(PlayerChangedWorldEvent e) {
        if (e.getFrom() == world) leave(e.getPlayer().getUniqueId());
    }

    @EventHandler
    public void damage(EntityDamageEvent e) {
        if ((e.getEntity().getWorld() == world || gallery.contains(e.getEntity().getWorld()))) e.setCancelled(true);
    }

    @EventHandler
    public void food(FoodLevelChangeEvent e) {
        if ((e.getEntity().getWorld() == world || gallery.contains(e.getEntity().getWorld()))) e.setCancelled(true);
    }

    @EventHandler
    public void spawn(CreatureSpawnEvent e) {
        if (gallery.contains(e.getLocation().getWorld())
                || e.getLocation().getWorld() == world && e.getSpawnReason() != CreatureSpawnEvent.SpawnReason.CUSTOM)
            e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true, priority = org.bukkit.event.EventPriority.MONITOR)
    public void held(PlayerItemHeldEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        Member member = members.get(id);
        if (member == null) return;
        member.updateOffhand(event.getNewSlot());
    }

    /** Whether the player opens eggs on the stage or watches a tale: then nothing they press reaches the game. */
    private boolean staged(UUID id) {
        Expedition room = rooms.get(id);
        return room != null && room.watching(members.get(id));
    }

    /** Shift would let go of the camera of the hatching stage or of a tale; there it skips. */
    @EventHandler(ignoreCancelled = true)
    public void keepCamera(PlayerStopSpectatingEntityEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        if (!staged(id)) return;
        Expedition room = rooms.get(id);
        Member member = members.get(id);
        HatchStage eggs = room.plaza.hatchery.stage(member);
        if (eggs != null ? eggs.holds() : room.theatre.holds(member)) event.setCancelled(true);
    }

    /** The keys of a spectator would take the player to others from the hatching stage or from a tale. */
    @EventHandler(ignoreCancelled = true)
    public void stay(PlayerTeleportEvent event) {
        if (event.getCause() == PlayerTeleportEvent.TeleportCause.SPECTATE
                && staged(event.getPlayer().getUniqueId())) event.setCancelled(true);
    }

    /** Two quick presses of A, S or D are a dodge in that direction. */
    @EventHandler
    public void input(org.bukkit.event.player.PlayerInputEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        Expedition room = rooms.get(id);
        if (room == null || staged(id)) return;
        var input = event.getInput();
        room.fray.input(members.get(id), input.isLeft(), input.isRight(), input.isBackward());
    }

    @EventHandler
    public void swap(PlayerSwapHandItemsEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        Expedition room = rooms.get(id);
        if (room != null) {
            e.setCancelled(true);
            if (!staged(id)) room.swap(members.get(id));
        }
    }

    @EventHandler
    public void drop(PlayerDropItemEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        Expedition room = rooms.get(id);
        if (room == null) return;
        e.setCancelled(true);
        // The drop key is the dodge. Dropping also swings the arm, which must not count as an attack.
        Member m = members.get(id);
        if (e.getPlayer().getOpenInventory().getType() != InventoryType.CRAFTING || staged(id)) return;
        m.muteSwing = room.fray.now + 1;
        room.fray.dodge(m, 0);
    }

    @EventHandler
    public void drag(InventoryDragEvent e) {
        if (isPlaying(e.getWhoClicked().getUniqueId())) e.setCancelled(true);
    }

    @EventHandler
    @SuppressWarnings("deprecation") // Captures weapon swings in air, including shots from the custom bow.
    public void swing(PlayerAnimationEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        Expedition room = rooms.get(id);
        if (room == null || e.getAnimationType() != PlayerAnimationType.ARM_SWING || staged(id)) return;
        // A left click while the crosshair is on an egg of the hatchery opens its window, like a right click.
        if (room.battle == null && room.fray.now > members.get(id).muteSwing && openEgg(room, members.get(id), -1))
            return;
        room.strike(members.get(id));
    }

    @EventHandler
    public void interact(PlayerInteractEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        Expedition room = rooms.get(id);
        if (room == null) return;
        e.setCancelled(true);
        if (e.getHand() != EquipmentSlot.HAND || !e.getAction().isRightClick() || staged(id)) return;
        members.get(id).muteSwing = room.fray.now;
        if (room.battle == null) {
            Member m = members.get(id);
            int slot = m.player.getInventory().getHeldItemSlot();
            if (e.getClickedBlock() != null
                    && e.getClickedBlock().getType().name().endsWith("ANVIL")) {
                menus.forge(m);
                return;
            }
            // The magic book of the companions' station (Colosseum.STATIONS) opens the companions without the druid.
            if (e.getClickedBlock() != null && e.getClickedBlock().getType() == Material.ENCHANTING_TABLE) {
                menus.companions(m);
                return;
            }
            // The table on the armourer's plate and the one in the forge.
            if (e.getClickedBlock() != null && e.getClickedBlock().getType() == Material.SMITHING_TABLE) {
                menus.armor(m);
                return;
            }
            // The brewing stand on the alchemist's plate.
            if (e.getClickedBlock() != null && e.getClickedBlock().getType() == Material.BREWING_STAND) {
                menus.alchemist(m);
                return;
            }
            if (openEgg(room, m, -1)) return;
            if (slot == Menus.COMPASS_SLOT) menus.compass(m);
            else if (slot == Menus.MENU_SLOT) open(id);
            else if (slot == Menus.SHOP_SLOT) menus.shop(m);
            else if (slot == 0 && m.player.isSneaking() && Plaza.near(m, room) >= 0 && Plaza.near(m, room) != 4) {
                openStation(m, Plaza.near(m, room));
            } else room.preview(m);
        } else if (members.get(id).player.getInventory().getHeldItemSlot() == Menus.MENU_SLOT)
            room.retreat(members.get(id));
        else room.cast(members.get(id));
    }

    @EventHandler
    public void host(PlayerInteractEntityEvent event) {
        var player = event.getPlayer();
        var room = rooms.get(player.getUniqueId());
        if (room == null || room.battle != null) return;
        if (staged(player.getUniqueId())) {
            event.setCancelled(true);
            return;
        }
        if (Plaza.rainbow(event.getRightClicked())) {
            event.setCancelled(true);
            Member m = members.get(player.getUniqueId());
            if (event.getHand() == EquipmentSlot.HAND && m != null) rainbowWindow(room, m);
            return;
        }
        int column = Plaza.eggOf(event.getRightClicked());
        if (column >= 0) {
            event.setCancelled(true);
            Member m = members.get(player.getUniqueId());
            if (event.getHand() == EquipmentSlot.HAND && m != null) openEgg(room, m, column);
            return;
        }
        int keeper = Plaza.keeperOf(event.getRightClicked());
        if (keeper >= 0) {
            event.setCancelled(true);
            Member m = members.get(player.getUniqueId());
            if (event.getHand() == EquipmentSlot.HAND && m != null) {
                switch (keeper) {
                    case Colosseum.FORGE_STATION -> menus.forge(m);
                    case Colosseum.ARMOR_STATION -> menus.armor(m);
                    case Colosseum.ALCHEMIST_STATION -> menus.alchemist(m);
                    default -> menus.companions(m);
                }
            }
            return;
        }
        int station = room.plaza.hostStation(event.getRightClicked());
        if (station < 0) return;
        event.setCancelled(true);
        if (event.getHand() == EquipmentSlot.HAND) openStation(members.get(player.getUniqueId()), station);
    }

    /**
     * Opens the window of the egg under the crosshair ({@code column} >= 0: a click on that column's click box).
     * False when the player holds the compass, the shop or the menu, or looks at no egg. A click never buys anything.
     */
    private boolean openEgg(Expedition room, Member m, int column) {
        if (m.player.getInventory().getHeldItemSlot() >= Menus.MENU_SLOT) return false;
        if (column < 0 && room.plaza.hatchery.rainbow.aimed(room, m)) {
            rainbowWindow(room, m);
            return true;
        }
        int egg = room.plaza.hatchery.aimed(room, m, column);
        if (egg < 0 || room.plaza.hatchery.busy(m)) return false;
        var top = m.player.getOpenInventory().getTopInventory();
        if (m.screen instanceof EggScreen && m.screen.inventory() == top) return true;
        m.page = egg / 10;
        menus.egg(m, egg, true);
        return true;
    }

    /** The window of the rainbow egg; not while an egg opens on the altar, it would hide the show. */
    private void rainbowWindow(Expedition room, Member m) {
        if (room.plaza.hatchery.rainbow.opening() || room.plaza.hatchery.busy(m)) return;
        var top = m.player.getOpenInventory().getTopInventory();
        if (!(m.screen instanceof RainbowScreen) || m.screen.inventory() != top) menus.rainbow(m);
    }

    private void openStation(Member m, int station) {
        menus.station(m, station);
    }

    @EventHandler
    public void click(InventoryClickEvent e) {
        UUID id = e.getWhoClicked().getUniqueId();
        Member m = members.get(id);
        if (m == null) return;
        e.setCancelled(true);
        if (staged(id)) return;
        if (e.getView().getType() == InventoryType.CRAFTING && (e.isLeftClick() || e.isRightClick())) {
            // The button over the hotbar and everything that is worn open the armour window.
            boolean own = e.getRawSlot() >= e.getView().getTopInventory().getSize();
            boolean spare = e.getSlot() == Member.OTHER_HAND && !WeaponItems.isWeapon(e.getCurrentItem());
            if (own && (spare || e.getSlot() == Member.ARMOR_SLOT || e.getSlotType() == InventoryType.SlotType.ARMOR))
                getServer().getScheduler().runTask(this, () -> {
                    if (members.get(id) == m) openArmor(m);
                });
            return;
        }
        Screen screen = Screens.target(m, e);
        if (screen != null) {
            Screen.Click click = Screens.of(e);
            // The window the click was made in: a click queued before the screen re-opened is dropped.
            var clicked = screen.inventory();
            getServer().getScheduler().runTask(this, () -> {
                if (members.get(id) == m
                        && m.screen == screen
                        && screen.inventory() == clicked
                        && m.player.getOpenInventory().getTopInventory() == clicked) screen.click(click);
            });
            return;
        }
    }

    private void openArmor(Member m) {
        if (menus.idle(m)) menus.armor(m);
        else m.tell("<yellow>Zbroję zmienisz w Koloseum, po wyprawie.");
    }

    private void updateOffers(Expedition room, Member actor) {
        for (Member m : room.party) {
            if (m == actor || CompanionScreen.isOpen(m)) openCompanions(m, room);
            else m.tell("<aqua>Zmiana oferty • otwórz menu Legend.");
        }
    }

    private final CompanionScreen.Host companionHost = new CompanionScreen.Host() {
        @Override
        public void home(Member member) {
            open(member.player.getUniqueId());
        }

        @Override
        public void offersChanged(Expedition room, Member actor) {
            updateOffers(room, actor);
        }

        @Override
        public void evolved(Member member, int hero) {
            LegendyPlugin.this.evolved(member, hero);
        }

        @Override
        public void settings(Member member) {
            menus.companionSettings(member);
        }

        @Override
        public org.bukkit.plugin.Plugin plugin() {
            return LegendyPlugin.this;
        }
    };

    private void openCompanions(Member m, Expedition room) {
        if (room == null || room.battle != null) return;
        CompanionScreen.open(m, room, companionHost);
    }

    private void evolved(Member m, int id) {
        int stars = m.roster.stars[id];
        m.tell("<gold>✦ " + Roster.NAMES[id] + " • ulepszenie " + (stars + 1) + " • siła " + m.roster.power(id));
        m.player.playSound(m.player, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1, .75f + stars * .18f);
        m.player.spawnParticle(
                org.bukkit.Particle.END_ROD, m.player.getLocation().add(0, 1, 0), stars * 12, .65, .7, .65, .06);
    }

    private boolean hatch(Member m, Expedition room, int count) {
        Player player = m.player;
        Roster roster = m.roster;
        // Eggs open in the lobby only: in a fight the animation and the result window have nowhere to show.
        if (room == null || room.battle != null) return false;
        if (room.plaza.hatchery.busy(m)) {
            m.tell("<yellow>Poczekaj na koniec wykluwania.");
            return false;
        }
        if (m.egg / 2 > roster.unlocked) {
            m.tell("<red>Odblokuj loch " + (m.egg / 2 + 1) + ", aby otworzyć to jajko.");
            return false;
        }
        int cost = HatcheryInfo.of(m.egg, roster, m.satchel).price(count);
        if (roster.gems < cost) {
            m.tell("<red>Brakuje " + (cost - roster.gems) + " kryształów.");
            return false;
        }

        Map<Integer, Integer> results = new LinkedHashMap<>();
        List<Integer> pulls = new ArrayList<>(count);
        List<Boolean> fresh = new ArrayList<>(count);
        int featured = -1;
        for (int i = 0; i < count; i++) {
            int hero = roster.hatch(m.egg, random, m.satchel);
            fresh.add(roster.xp[hero] == 1 && roster.copies[hero] == 0 && !pulls.contains(hero));
            pulls.add(hero);
            results.merge(hero, 1, Integer::sum);
            if (featured < 0 || Roster.rank(hero) > Roster.rank(featured)) featured = hero;
        }
        if (Tutorial.active(m)) m.tutorial.hatched(featured);
        m.save();
        room.refresh();
        player.closeInventory();
        m.companions.focus = featured;
        int hatched = m.egg, best = featured;
        Runnable news = () -> {
            if (count > 1) {
                m.tell("<gold>Wykluto ×" + count + (cost > 0 ? " • <aqua>−" + cost + " kryształów" : ""));
                results.forEach((hero, amount) ->
                        m.tell("<" + Roster.COLORS[Roster.rank(hero)] + ">  ×" + amount + " " + Roster.NAMES[hero]));
            }
            if (Roster.rank(best) == 6) announce(player, "sekretną postać! <light_purple>" + Roster.NAMES[best]);
        };
        Runnable result =
                () -> HatcheryResultScreen.of(menus, m, hatched, pulls, fresh).open();
        if (!Hatchery.seesStage(m)) {
            room.plaza.hatchery.hatch(room, m, pulls, fresh, result);
            news.run();
            return true;
        }
        Hatchery.remember(m, hatched);
        List<Hatchling> cast = new ArrayList<>(count);
        for (int i = 0; i < count; i++) cast.add(Hatchling.of(pulls.get(i), fresh.get(i), roster.copies[pulls.get(i)]));
        // Nothing beside the eggs tells what is in them before they burst.
        stage(
                m,
                room,
                new StageScript(hatched, Atlas.egg(hatched), HatcheryColors.of(hatched), cast, quality(m)),
                free -> {
                    news.run();
                    if (free) result.run();
                });
        return true;
    }

    private static int quality(Member m) {
        return Math.clamp(m.loadout.quality, 0, 3);
    }

    /** Opens eggs in front of the player's eyes; {@code then} runs once with whether the way is free for a window. */
    private void stage(Member m, Expedition room, StageScript script, Consumer<Boolean> then) {
        room.fray.hands.drop(m);
        sidebar.show(m.player, false);
        room.plaza.hatchery.stage(room, m, script, free -> {
            sidebar.show(m.player, true);
            boolean here = free && members.get(m.player.getUniqueId()) == m && room.battle == null;
            then.accept(here);
            if (here) HatcherySfx.result(m);
        });
    }

    /** Tells the whole server whom a player got from an egg. */
    private void announce(Player player, String whom) {
        getServer()
                .broadcast(net.kyori.adventure.text.minimessage.MiniMessage.miniMessage()
                        .deserialize(
                                "<gold>✦ LEGENDY • <nick> przywołuje " + whom,
                                net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.unparsed(
                                        "nick", player.getName())));
    }

    /**
     * Opens rainbow eggs for the player's shells: the prizes are saved first, then the eggs hatch in front of the
     * player's eyes, and only then the prizes are told, shown in the team and announced. A player without the resource
     * pack sees an egg hatch on the altar, with the greatest of the prizes.
     */
    private boolean openRainbow(Member m, Expedition room, int count) {
        if (room == null || room.battle != null) return false;
        RainbowStand stand = room.plaza.hatchery.rainbow;
        if (room.plaza.hatchery.busy(m)) {
            m.tell("<yellow>Poczekaj na koniec wykluwania.");
            return false;
        }
        boolean staged = Hatchery.seesStage(m);
        if (!staged && stand.opening()) {
            m.tell("<yellow>Ktoś właśnie otwiera to jajko. Poczekaj chwilę.");
            return false;
        }
        if (!Shells.unlocked(m)) {
            m.tell("<red>Najpierw ukończ loch " + UltimateEgg.DUNGEON + ".");
            return false;
        }
        List<UltimateEgg.Drop> drops = UltimateEgg.open(m.roster, count, random);
        if (drops == null) {
            m.tell("<red>" + UltimateEgg.missing(m.roster.shells, count) + " <gray>• dają je Próby Mistrzów");
            return false;
        }
        m.save();
        // Whatever ends the show calls hatched, and only then the lobby may tell what was inside.
        m.roster.secret = drops;
        m.player.closeInventory();
        if (staged) {
            List<Hatchling> cast = drops.stream()
                    .map(drop -> drop.hero() < 0
                            ? Hatchling.crystals(UltimateEgg.GEMS)
                            : Hatchling.of(drop.hero(), drop.fresh(), m.roster.copies[drop.hero()]))
                    .toList();
            var script = new StageScript(UltimateEgg.ID, UltimateEgg.NAME, UltimateEgg.COLOURS, cast, quality(m));
            stage(m, room, script, free -> hatched(m, room, drops, free));
            return true;
        }
        Location view = RainbowStand.view(room, m.player);
        if (view != null) m.player.teleport(view);
        UltimateEgg.Drop best = Collections.max(drops, Comparator.comparingInt(drop -> drop.prize().rank));
        stand.open(room, m, best, free -> hatched(m, room, drops, free));
        return true;
    }

    /** The show of rainbow eggs is over, or something cut it short. */
    private void hatched(Member m, Expedition room, List<UltimateEgg.Drop> drops, boolean free) {
        m.roster.secret = List.of();
        UUID id = m.player.getUniqueId();
        long gems = drops.stream().filter(drop -> drop.hero() < 0).count();
        if (gems > 0)
            m.tell("<aqua>◆ +" + (gems > 1 ? gems + " × " : "") + UltimateEgg.Prize.GEMS.label + " z tęczowego jajka");
        List<UltimateEgg.Drop> heroes =
                drops.stream().filter(drop -> drop.hero() >= 0).toList();
        for (UltimateEgg.Drop drop : heroes) {
            int rank = Roster.rank(drop.hero());
            m.tell("<gold>Tęczowe jajko • <" + Roster.COLORS[rank] + ">" + Roster.NAMES[drop.hero()]);
            if (rank == 6) announce(m.player, "sekretną postać! <light_purple>" + Roster.NAMES[drop.hero()]);
            if (rank > 6) announce(m.player, "postać Ultimate! <rainbow>" + Roster.NAMES[drop.hero()] + "</rainbow>");
        }
        // Gone or in a fight by now: the companions there are not those of the lobby.
        if (members.get(id) != m || rooms.get(id) != room || room.battle != null) return;
        room.companionsChanged(m);
        if (!free) return;
        if (heroes.isEmpty()) menus.rainbow(m);
        else {
            m.companions.focus = heroes.stream()
                    .map(UltimateEgg.Drop::hero)
                    .max(Comparator.comparingInt(Roster::rank))
                    .orElseThrow();
            HatcheryResultScreen.rainbow(menus, m, heroes).open();
        }
    }
}
