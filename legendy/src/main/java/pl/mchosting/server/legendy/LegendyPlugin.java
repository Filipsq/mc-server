package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.*;

import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.util.*;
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

    private int guild(Player p, String args) {
        Member m = members.get(p.getUniqueId());
        if (m == null || rooms.get(p.getUniqueId()).battle != null) {
            p.sendMessage(text("<yellow>Otwórz gildię w Koloseum Legend."));
            return 0;
        }
        guilds.command(m, args);
        return 1;
    }

    private World world;
    private LobbyService lobby;

    private record Invite(Expedition room, UUID host, long until) {}

    private final Map<UUID, Invite> invitations = new HashMap<>();

    private int invite(Player host, String name) {
        UUID id = host.getUniqueId();
        Expedition room = rooms.get(id);
        Player friend = getServer().getPlayerExact(name);
        FriendService friends = getServer().getServicesManager().load(FriendService.class);
        if (room == null || room.battle != null || room.party.size() != 1) {
            host.sendMessage(text("<yellow>Zaproś znajomego z pustego lobby Legend."));
            return 0;
        }
        if (friend == null
                || friends == null
                || !friends.areFriends(id, friend.getUniqueId())
                || !lobby.isInLobby(friend.getUniqueId())) {
            host.sendMessage(text("<yellow>Wybierz znajomego, który jest w hubie."));
            return 0;
        }
        invitations.put(friend.getUniqueId(), new Invite(room, id, System.currentTimeMillis() + 60000));
        friend.sendMessage(net.kyori.adventure.text.minimessage.MiniMessage.miniMessage()
                .deserialize(
                        "<gold><nick> zaprasza do Legend. <green><click:run_command:'/legendy dolacz'>[Dołącz • 60"
                                + " s]</click>",
                        net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.unparsed(
                                "nick", host.getName())));
        host.sendMessage(text("<green>Zaproszenie wysłane na 60 sekund."));
        return 1;
    }

    private int accept(Player player) {
        UUID id = player.getUniqueId();
        Invite invite = invitations.remove(id);
        FriendService friends = getServer().getServicesManager().load(FriendService.class);
        if (invite != null
                && invite.until() > System.currentTimeMillis()
                && rooms.get(invite.host()) == invite.room()
                && friends != null
                && friends.areFriends(id, invite.host())
                && follow(id, invite.host()) == FollowResult.JOINED) return 1;
        player.sendMessage(text("<yellow>Zaproszenie wygasło lub grupa jest już zajęta."));
        return 0;
    }

    @Override
    public void onEnable() {
        getLogger().info("Legendy • Koloseum v5 • podróże i kolekcja • obsługa zapisów 1–4");
        CombatData.load();
        Pack.loadRigs();
        gallery = new ModelGallery();
        guilds = new Guilds(getDataFolder().toPath().resolve("guilds.properties"));
        var services = getServer().getServicesManager();
        lobby = Objects.requireNonNull(services.load(LobbyService.class));
        sidebar = new LegendsSidebar(services.load(ProfileService.class), guilds);
        services.register(PlayableGame.class, this, this, ServicePriority.Normal);
        services.register(ActivitySource.class, this, this, ServicePriority.Normal);
        getServer().getPluginManager().registerEvents(this, this);
        getLifecycleManager()
                .registerEventHandler(
                        LifecycleEvents.COMMANDS,
                        event -> event.registrar()
                                .register(
                                        Commands.literal("legendy")
                                                .requires(s -> s.getExecutor() instanceof Player)
                                                .executes(c -> {
                                                    join(((Player) c.getSource().getExecutor()).getUniqueId());
                                                    return 1;
                                                })
                                                .then(Commands.literal("galeria")
                                                        .requires(source -> source.getSender()
                                                                .hasPermission(ModelGallery.PERMISSION))
                                                        .executes(c -> visitGallery(
                                                                (Player) c.getSource()
                                                                        .getExecutor(),
                                                                0,
                                                                1))
                                                        .then(Commands.argument(
                                                                        "pomocnik",
                                                                        com.mojang.brigadier.arguments
                                                                                .IntegerArgumentType.integer(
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
                                                        .then(Commands.literal("powrot")
                                                                .executes(c -> {
                                                                    Player player = (Player) c.getSource()
                                                                            .getExecutor();
                                                                    if (gallery.contains(player.getWorld()))
                                                                        lobby.sendToLobby(player.getUniqueId());
                                                                    return 1;
                                                                })))
                                                .then(Commands.literal("bron")
                                                        .requires(source -> source.getSender()
                                                                .hasPermission(ModelGallery.PERMISSION))
                                                        .then(Commands.argument(
                                                                        "nazwa",
                                                                        com.mojang.brigadier.arguments
                                                                                .StringArgumentType.word())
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
                                                        .executes(c -> guild(
                                                                (Player) c.getSource()
                                                                        .getExecutor(),
                                                                ""))
                                                        .then(Commands.argument(
                                                                        "akcja",
                                                                        com.mojang.brigadier.arguments
                                                                                .StringArgumentType.greedyString())
                                                                .executes(c -> guild(
                                                                        (Player) c.getSource()
                                                                                .getExecutor(),
                                                                        c.getArgument("akcja", String.class)))))
                                                .then(Commands.literal("zapros")
                                                        .then(Commands.argument(
                                                                        "nick",
                                                                        com.mojang.brigadier.arguments
                                                                                .StringArgumentType.word())
                                                                .executes(c -> invite(
                                                                        (Player) c.getSource()
                                                                                .getExecutor(),
                                                                        c.getArgument("nick", String.class)))))
                                                .then(Commands.literal("dolacz")
                                                        .executes(c -> accept((Player)
                                                                c.getSource().getExecutor())))
                                                .then(Commands.literal("wyjdz").executes(c -> {
                                                    UUID id = ((Player) c.getSource()
                                                                    .getExecutor())
                                                            .getUniqueId();
                                                    if (isPlaying(id)) lobby.sendToLobby(id);
                                                    return 1;
                                                }))
                                                .build(),
                                        "Legendy • drużyna i wyprawy"));
        getServer()
                .getScheduler()
                .runTaskTimer(
                        this,
                        () -> {
                            for (Expedition room : new HashSet<>(rooms.values())) room.step();
                            members.values().forEach(sidebar::update);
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
                            for (Expedition room : new HashSet<>(rooms.values())) room.fray.tick();
                        },
                        1,
                        1);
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
        return room == null
                ? Optional.empty()
                : Optional.of(new PlayerActivity(id(), "Legendy", room.battle == null && room.party.size() == 1));
    }

    @Override
    public FollowResult follow(UUID id, UUID friend) {
        Expedition room = rooms.get(friend);
        if (room == null || room.battle != null) return FollowResult.NOT_POSSIBLE;
        if (room.party.size() > 1) return FollowResult.FULL;
        return enter(id, room) ? FollowResult.JOINED : FollowResult.NOT_POSSIBLE;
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

    private boolean enter(UUID id, Expedition existing) {
        Player p = getServer().getPlayer(id);
        if (p == null) return false;
        if (!lobby.isInLobby(id) || isPlaying(id)) {
            p.sendMessage(text("<yellow>Najpierw wróć do huba."));
            return false;
        }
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
                world = Objects.requireNonNull(new WorldCreator("legendy_koloseum_v5")
                        .biomeProvider(new DistrictBiomes())
                        .generator(new Islands())
                        .createWorld());
                world.setDifficulty(Difficulty.NORMAL);
                world.setTime(18000);
            } catch (RuntimeException error) {
                getLogger().log(java.util.logging.Level.SEVERE, "Błąd ładowania Koloseum Legend", error);
                entryError(p, "Koloseum nie jest dostępne. Spróbuj ponownie za chwilę.");
                return false;
            }
        }
        Expedition room = existing;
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
        m.tell("<aqua>Slot 7 • podróże   Slot 9 • Legendy");
        if (m.roster.unlocked == 0) m.tell("<gold>Pierwszy krok • otwórz Mapę lochów i wybierz Bramę Zielonej Doliny.");
        room.party.add(m);
        room.refresh();
        sidebar.update(m);
        m.save();
        if (existing != null) {
            for (Member a : room.party) {
                a.tell("<green>Duet gotowy! Wybierzcie wspólną krainę.");
                if (a != m
                        && a.menu != null
                        && a.menu == a.player.getOpenInventory().getTopInventory()) open(a.player.getUniqueId());
            }
        }
        getServer().getScheduler().runTask(this, () -> open(id));
        return true;
    }

    private void open(UUID id) {
        Expedition room = rooms.get(id);
        if (room == null || room.battle != null) return;
        Member m = members.get(id);
        m.panel = -1;
        m.egg = room.near(m);
        m.menu = LegendMenu.open(m, room);
    }

    private void leave(UUID id) {
        invitations.remove(id);
        invitations.values().removeIf(invite -> invite.host().equals(id));
        Expedition room = rooms.remove(id);
        if (room == null) return;
        Member m = members.remove(id);
        room.fray.forget(m);
        sidebar.remove(m.player);
        m.save();
        room.resetOffers();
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
        if (event.getNewSlot() == Member.SPARE_SLOT && !member.loadout.spare().isEmpty()) {
            // Selecting the spare weapon swaps it into the hand; the player stays on the weapon slot.
            getServer().getScheduler().runTask(this, () -> {
                if (members.get(id) != member) return;
                rooms.get(id).fray.swapWeapon(member);
                member.player.getInventory().setHeldItemSlot(0);
            });
            return;
        }
        member.updateOffhand(event.getNewSlot());
    }

    /** Two quick presses of A, S or D are a dodge in that direction. */
    @EventHandler
    public void input(org.bukkit.event.player.PlayerInputEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        Expedition room = rooms.get(id);
        if (room == null) return;
        var input = event.getInput();
        room.fray.input(members.get(id), input.isLeft(), input.isRight(), input.isBackward());
    }

    @EventHandler
    public void swap(PlayerSwapHandItemsEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        Expedition room = rooms.get(id);
        if (room != null) {
            e.setCancelled(true);
            room.swap(members.get(id));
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
        if (e.getPlayer().getOpenInventory().getType() != InventoryType.CRAFTING) return;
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
        if (room != null && e.getAnimationType() == PlayerAnimationType.ARM_SWING) room.strike(members.get(id));
    }

    @EventHandler
    public void interact(PlayerInteractEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        Expedition room = rooms.get(id);
        if (room == null) return;
        e.setCancelled(true);
        if (e.getHand() != EquipmentSlot.HAND || !e.getAction().isRightClick()) return;
        members.get(id).muteSwing = room.fray.now;
        if (room.battle == null) {
            Member m = members.get(id);
            int slot = m.player.getInventory().getHeldItemSlot();
            int egg = room.near(m);
            if (egg >= 0 && slot < 6) {
                m.page = egg / 10;
                TravelMenu.preview(m, egg);
            } else if (slot == 6) TravelMenu.open(m, false);
            else if (slot == 8) open(id);
            else if (slot == 0 && m.player.isSneaking() && Plaza.near(m, room) >= 0 && Plaza.near(m, room) != 4) {
                openStation(m, Plaza.near(m, room));
            } else room.preview(m);
        } else room.cast(members.get(id));
    }

    @EventHandler
    public void host(PlayerInteractEntityEvent event) {
        var player = event.getPlayer();
        var room = rooms.get(player.getUniqueId());
        if (room == null || room.battle != null) return;
        int station = room.plaza.hostStation(event.getRightClicked());
        if (station < 0) return;
        event.setCancelled(true);
        if (event.getHand() == EquipmentSlot.HAND) openStation(members.get(player.getUniqueId()), station);
    }

    private void openStation(Member m, int station) {
        if (station == 1) {
            openCompanions(m, rooms.get(m.player.getUniqueId()));
            return;
        }
        m.guide = m.page + (station == 7 ? 1 : 0);
        Plaza.open(m, station);
    }

    @EventHandler
    public void click(InventoryClickEvent e) {
        UUID id = e.getWhoClicked().getUniqueId();
        Member m = members.get(id);
        if (m == null) return;
        e.setCancelled(true);
        if (e.getView().getType() == InventoryType.CRAFTING
                && e.getRawSlot() >= e.getView().getTopInventory().getSize()
                && (e.getSlot() == Member.STRENGTH_SLOT || e.getSlot() == Member.FOCUS_SLOT)
                && (e.isLeftClick() || e.isRightClick())) {
            int path = e.getSlot() - Member.STRENGTH_SLOT;
            getServer().getScheduler().runTask(this, () -> {
                if (members.get(id) == m) m.selectPath(path);
            });
            return;
        }
        if (m.menu != e.getView().getTopInventory() || (!e.isLeftClick() && !e.isRightClick())) return;
        int slot = e.getRawSlot();
        boolean right = e.isRightClick();
        boolean shift = e.isShiftClick();
        int panel = m.panel;
        var menu = m.menu;
        int revision = roomRevision(id);
        m.menu = null;
        getServer().getScheduler().runTask(this, () -> {
            if (members.get(id) != m || rooms.get(id).battle != null) return;
            if (revision != roomRevision(id)) {
                open(id);
                return;
            }
            if (panel == 15) {
                if (m.player.getOpenInventory().getTopInventory() != menu) return;
                if (slot == 49) {
                    TravelMenu.open(m, true);
                    return;
                }
                int count = LegendsUi.hatchCount(slot);
                if (count > 0 && m.egg >= 0 && m.egg < 100) {
                    Expedition room = rooms.get(id);
                    if (hatch(m, room, count)) return;
                }
                TravelMenu.preview(m, m.egg);
                return;
            }
            if (m.player.getOpenInventory().getTopInventory() != menu) return;
            if (panel == 13) {
                if (slot == 49) {
                    open(id);
                    return;
                }
                if (slot >= 0 && slot < 10) m.page = slot;
                else if (slot >= 19 && slot < 29) {
                    TravelMenu.preview(m, m.page * 10 + slot - 19);
                    return;
                }
                TravelMenu.open(m, true);
                return;
            }
            if (panel == 14) {
                if (slot == 53) open(id);
                else if (slot == 51) Plaza.open(m, 8);
                else if (slot >= 0 && slot < 50) {
                    Expedition room = rooms.get(id);
                    room.start(slot);
                    if (room.battle != null) invitations.values().removeIf(invite -> invite.room() == room);
                    else TravelMenu.open(m, false);
                } else TravelMenu.open(m, false);
                return;
            }
            if (panel == 3 && slot == 22) {
                openCompanions(m, rooms.get(id));
                return;
            }
            if (panel == 16) {
                companionAction(m, rooms.get(id), slot, right, shift);
                return;
            }
            if (panel == -1) {
                switch (slot) {
                    case 1 -> guilds.open(m);
                    case 10 -> TravelMenu.open(m, false);
                    case 12 -> openCompanions(m, rooms.get(id));
                    case 14 -> Plaza.open(m, 0);
                    case 16 -> TravelMenu.open(m, true);
                    case 21 -> {
                        if (rooms.get(id).party.size() == 2) lobby.sendToLobby(id);
                        else {
                            m.tell("<aqua>Zaproś znajomego • /legendy zapros NICK");
                            open(id);
                        }
                    }
                    case 23 -> Challenge.open(m, guilds);
                    case 26 -> lobby.sendToLobby(id);
                    default -> open(id);
                }
                return;
            }
            if (panel == 12 || panel == 9) {
                if (m.player.getOpenInventory().getTopInventory() != menu) return;
                if (panel == 12) {
                    if (slot == 49) open(id);
                    else m.guildMenu.click(slot);
                    return;
                }
                if (slot == 49) guilds.open(m);
                else if (slot == 51) Challenge.open(m, guilds);
                else if (right) guilds.open(m);
                else guilds.click(m, slot, shift);
                return;
            }
            if (panel == 10 || panel == 11) {
                Expedition room = rooms.get(id);
                if (panel == 11) {
                    if (slot >= 0 && slot < 50) room.challenge(Challenge.NIGHTMARE, slot);
                    else Challenge.open(m, guilds);
                } else
                    switch (slot) {
                        case 10 -> Challenge.choose(m);
                        case 12 -> room.challenge(Challenge.RUSH, 4);
                        case 14 -> room.challenge(Challenge.TOWER, 4);
                        case 16 -> {
                            if (guilds.raidReady(m)) room.challenge(Challenge.RAID, 49);
                            else Challenge.open(m, guilds);
                        }
                        default -> open(id);
                    }
                return;
            }
            if (!Plaza.click(m, rooms.get(id), panel, slot, right, shift)) open(id);
        });
    }

    private int roomRevision(UUID id) {
        return rooms.get(id).revision;
    }

    private void updateOffers(Expedition room, Member actor) {
        room.revision++;
        for (Member m : room.party) {
            if (m == actor
                    || m.menu != null && m.menu == m.player.getOpenInventory().getTopInventory())
                openCompanions(m, room);
            else m.tell("<aqua>Zmiana oferty • otwórz menu Legend.");
        }
    }

    private void openCompanions(Member m, Expedition room) {
        m.panel = 16;
        m.menu = LegendMenu.companions(m, room);
    }

    private void companionAction(Member m, Expedition room, int slot, boolean right, boolean shift) {
        Roster r = m.roster;
        if (slot == RETURN_FROM_COMPANIONS) {
            open(m.player.getUniqueId());
            return;
        }
        if (slot == PREVIOUS_COMPANIONS || slot == NEXT_COMPANIONS) {
            m.collection = Math.clamp(m.collection + (slot == PREVIOUS_COMPANIONS ? -1 : 1), 0, COMPANION_PAGES - 1);
        } else if (slot == TRADE_COMPANION && room.party.size() == 2) {
            Member partner = room.party.get(room.party.get(0) == m ? 1 : 0);
            if (right) room.resetOffers();
            else if (m.offer < 0 || partner.offer < 0) m.tell("<yellow>Oboje wybierzcie kopię przez Shift+PPM.");
            else if (!partner.accepted) m.accepted = true;
            else {
                boolean ok = r.trade(m.offer, partner.roster, partner.offer);
                room.resetOffers();
                for (Member a : room.party) {
                    a.save();
                    a.tell(ok ? "<green>Wymiana zakończona!" : "<red>Wymiana anulowana.");
                }
                room.refresh();
            }
            updateOffers(room, m);
            return;
        } else {
            int k = companionId(m.collection, slot);
            if (k < 0) {
                openCompanions(m, room);
                return;
            }
            if (r.xp[k] == 0) m.tell("<gray>Najpierw przywołaj bohatera.");
            else if (shift && right) {
                if (room.party.size() != 2 || r.copies[k] == 0) m.tell("<yellow>Potrzebujesz partnera i duplikatu.");
                else {
                    for (Member a : room.party) a.accepted = false;
                    m.offer = k;
                    updateOffers(room, m);
                    return;
                }
            } else if (shift) {
                if (!r.merge(k)) m.tell("<yellow>Potrzebujesz 2 duplikatów i miejsca na gwiazdkę.");
                else {
                    evolved(m, k);
                    m.save();
                    room.refresh();
                    room.resetOffers();
                    updateOffers(room, m);
                    return;
                }
            } else if (right ? !r.evolve(k) : !r.toggle(k))
                m.tell(
                        right
                                ? "<yellow>Brak kryształów lub maksymalna ewolucja."
                                : "<yellow>W drużynie musi być od 1 do 4 bohaterów.");
            else {
                if (right) evolved(m, k);
                m.save();
                room.refresh();
            }
        }
        openCompanions(m, room);
    }

    private void evolved(Member m, int id) {
        int stars = m.roster.stars[id];
        m.tell("<gold>✦ " + Roster.NAMES[id] + " • " + Roster.FORMS[stars] + " • moc " + m.roster.power(id));
        m.player.playSound(m.player, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1, .75f + stars * .18f);
        m.player.spawnParticle(
                org.bukkit.Particle.END_ROD, m.player.getLocation().add(0, 1, 0), stars * 12, .65, .7, .65, .06);
    }

    private boolean hatch(Member m, Expedition room, int count) {
        Player player = m.player;
        Roster roster = m.roster;
        if (room.reveal != null) {
            m.tell("<yellow>Poczekaj na koniec wykluwania.");
            return false;
        }
        if (m.egg / 2 > roster.unlocked) {
            m.tell("<red>Odblokuj loch " + (m.egg / 2 + 1) + ", aby otworzyć to jajko.");
            return false;
        }
        int cost = Atlas.cost(m.egg) * count;
        if (roster.gems < cost) {
            m.tell("<red>Brakuje " + (cost - roster.gems) + " kryształów.");
            return false;
        }

        Map<Integer, Integer> results = new LinkedHashMap<>();
        List<Integer> pulls = new ArrayList<>(count);
        int featured = -1;
        for (int i = 0; i < count; i++) {
            int hero = roster.hatch(m.egg, random);
            pulls.add(hero);
            results.merge(hero, 1, Integer::sum);
            if (featured < 0 || Roster.rank(hero) > Roster.rank(featured)) featured = hero;
        }
        m.save();
        room.refresh();
        player.closeInventory();
        m.collection = featured / COMPANIONS_PER_PAGE;
        room.reveal = new HatchAnimation(room, m, pulls);
        if (count > 1) {
            m.tell("<gold>Wykluto ×" + count + " • <aqua>−" + cost + " kryształów");
            results.forEach((hero, amount) ->
                    m.tell("<" + Roster.COLORS[Roster.rank(hero)] + ">  ×" + amount + " " + Roster.NAMES[hero]));
        }
        if (Roster.rank(featured) == 6)
            getServer()
                    .broadcast(net.kyori.adventure.text.minimessage.MiniMessage.miniMessage()
                            .deserialize(
                                    "<gold>✦ LEGENDY • <nick> przywołuje sekretną postać! <light_purple>"
                                            + Roster.NAMES[featured],
                                    net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.unparsed(
                                            "nick", player.getName())));
        player.playSound(player, Sound.BLOCK_BEACON_ACTIVATE, 1, 1);
        return true;
    }
}
