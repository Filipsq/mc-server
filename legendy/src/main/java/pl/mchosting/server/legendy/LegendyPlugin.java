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
                        "<gold><nick> zaprasza do Legend. <green><click:run_command:'/legendy dolacz'>[Dołącz • 60 s]</click>",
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
        getLogger().info("Legendy • Koloseum v3 • obsługa zapisów 1–4");
        guilds = new Guilds(getDataFolder().toPath().resolve("guilds.properties"));
        var services = getServer().getServicesManager();
        lobby = Objects.requireNonNull(services.load(LobbyService.class));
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
                        },
                        5,
                        5);
    }

    @Override
    public void onDisable() {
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
            world = Objects.requireNonNull(new WorldCreator("legendy_koloseum_v3")
                    .biomeProvider(new DistrictBiomes())
                    .generator(new Islands())
                    .createWorld());
            world.setDifficulty(Difficulty.NORMAL);
            world.setTime(18000);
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
        m.tell("<aqua>Slot 7 • lochy   Slot 8 • Koloseum   Slot 9 • Legendy");
        if (m.roster.unlocked == 0) m.tell("<gold>Pierwszy krok • otwórz Mapę lochów i wybierz Bramę Zielonej Doliny.");
        room.party.add(m);
        room.refresh();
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

    @EventHandler
    public void change(PlayerChangedWorldEvent e) {
        if (e.getFrom() == world) leave(e.getPlayer().getUniqueId());
    }

    @EventHandler
    public void damage(EntityDamageEvent e) {
        if (e.getEntity().getWorld() == world) e.setCancelled(true);
    }

    @EventHandler
    public void food(FoodLevelChangeEvent e) {
        if (e.getEntity().getWorld() == world) e.setCancelled(true);
    }

    @EventHandler
    public void spawn(CreatureSpawnEvent e) {
        if (e.getLocation().getWorld() == world && e.getSpawnReason() != CreatureSpawnEvent.SpawnReason.CUSTOM)
            e.setCancelled(true);
    }

    @EventHandler
    public void swap(PlayerSwapHandItemsEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        Expedition room = rooms.get(id);
        if (room != null) {
            e.setCancelled(true);
            if (room.battle != null) room.swap(members.get(id));
        }
    }

    @EventHandler
    public void drop(PlayerDropItemEvent e) {
        if (isPlaying(e.getPlayer().getUniqueId())) e.setCancelled(true);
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
        if (room.battle == null) {
            Member m = members.get(id);
            int slot = m.player.getInventory().getHeldItemSlot();
            if (slot == 7) Plaza.open(m, 8);
            else if (slot == 6) TravelMenu.open(m, false);
            else if (slot == 8) open(id);
            else if (room.near(m) >= 0 && slot == 0) {
                int egg = room.near(m);
                m.page = egg / 10;
                TravelMenu.preview(m, egg);
            } else if (slot == 0 && m.player.isSneaking() && Plaza.near(m, room) >= 0) {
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
        if (station == 1 || station == 3) {
            open(m.player.getUniqueId());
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
                if (slot == 18) {
                    TravelMenu.open(m, true);
                    return;
                }
                if (slot == 22 && m.egg >= 0 && m.egg < 100) {
                    Expedition room = rooms.get(id);
                    if (hatch(m, room)) return;
                }
                TravelMenu.preview(m, m.egg);
                return;
            }
            if (panel == 13 || panel == 14) {
                if (m.player.getOpenInventory().getTopInventory() != menu) return;
                if (slot == 49) {
                    open(id);
                    return;
                }
                boolean eggs = panel == 13;
                if (slot >= 0 && slot < 10) m.page = slot;
                else if (slot >= 19 && slot < (eggs ? 29 : 24)) {
                    Expedition room = rooms.get(id);
                    if (eggs) {
                        TravelMenu.preview(m, m.page * 10 + slot - 19);
                        return;
                    } else room.start(m.page * 5 + slot - 19);
                    if (room.battle != null || room.reveal != null) return;
                }
                TravelMenu.open(m, eggs);
                return;
            }
            if (panel < 0 && slot == 16) {
                TravelMenu.open(m, true);
                return;
            }
            if (panel < 0 && slot == 43) {
                TravelMenu.open(m, false);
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
            if (panel < 0 && slot == 1) {
                guilds.open(m);
                return;
            }
            if (panel < 0 && slot == 35) {
                Challenge.open(m, guilds);
                return;
            }
            if (panel >= 0) {
                if (!Plaza.click(m, rooms.get(id), panel, slot)) open(id);
                return;
            }
            if (slot == 7) {
                Plaza.open(m, 8);
                return;
            }
            action(m, rooms.get(id), slot, right, shift);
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
                open(m.player.getUniqueId());
            else m.tell("<aqua>Zmiana oferty • otwórz menu Legend.");
        }
    }

    private void action(Member m, Expedition room, int slot, boolean right, boolean shift) {
        Player p = m.player;
        UUID id = p.getUniqueId();
        Roster r = m.roster;
        if (slot == 44 || slot == 25 && room.party.size() == 2) {
            p.closeInventory();
            lobby.sendToLobby(id);
            return;
        }
        if (slot == 36 || slot == 42) {
            m.collection = Math.floorMod(m.collection + (slot == 36 ? -1 : 1), 11);
        } else if (slot == 0 || slot == 8) {
            m.page = Math.floorMod(m.page + (slot == 0 ? -1 : 1), 10);
        } else if (slot == 43 || slot == 34 || slot == 16 && m.egg < 0) {
            p.closeInventory();
            boolean portal = slot == 43;
            Colosseum.Point point = portal ? Colosseum.gate(m.page * 5 + 2) : Colosseum.egg(m.page * 10 + 4);
            var offset = new org.bukkit.util.Vector(point.x(), 0, point.z());
            p.teleport(room.center()
                    .add(offset.clone().multiply(portal ? .93 : .975))
                    .setDirection(offset));
            if (portal) {
                m.tell("<aqua>Wejdź w wybrany portal, aby rozpocząć wyprawę.");
                return;
            }
            m.tell("<gold>" + Atlas.REGIONS[m.page] + " • Podejdź do jajka i kliknij PPM.");
            return;
        } else if (slot == 38 && room.party.size() == 2) {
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
        } else if (slot >= 2 && slot <= 6) {
            room.start(m.page * 5 + slot - 2);
            if (room.battle != null) invitations.values().removeIf(invite -> invite.room() == room);
            if (room.battle != null) return;
        } else if (slot == 16) {
            TravelMenu.open(m, true);
            return;
        } else if (slot >= 10 && slot <= 32 && slot % 9 >= 1 && slot % 9 <= 5) {
            int k = m.collection * Roster.GROUP + (slot / 9 - 1) * 5 + slot % 9 - 1;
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
        open(id);
    }

    private void evolved(Member m, int id) {
        int stars = m.roster.stars[id];
        m.tell("<gold>✦ " + Roster.NAMES[id] + " • " + Roster.FORMS[stars] + " • moc " + m.roster.power(id));
        m.player.playSound(m.player, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1, .75f + stars * .18f);
        m.player.spawnParticle(
                org.bukkit.Particle.END_ROD, m.player.getLocation().add(0, 1, 0), stars * 12, .65, .7, .65, .06);
    }

    private boolean hatch(Member m, Expedition room) {
        Player p = m.player;
        Roster r = m.roster;
        if (room.reveal != null) {
            m.tell("<yellow>Poczekaj na koniec wykluwania.");

            return false;
        }
        int heroId = r.hatch(m.egg, random);
        if (heroId < 0) m.tell("<red>Sprawdź wymagany poziom i cenę jajka.");
        else {
            m.save();
            room.refresh();
            p.closeInventory();
            m.collection = heroId / Roster.GROUP;
            room.reveal(m, heroId);
            int rank = Roster.rank(heroId);
            if (rank == 6)
                getServer()
                        .broadcast(net.kyori.adventure.text.minimessage.MiniMessage.miniMessage()
                                .deserialize(
                                        "<gold>✦ LEGENDY • <nick> przywołuje sekretną postać! <light_purple>"
                                                + Roster.NAMES[heroId],
                                        net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.unparsed(
                                                "nick", p.getName())));
            p.playSound(p, Sound.BLOCK_BEACON_ACTIVATE, 1, 1);
            return true;
        }
        return false;
    }
}
