package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.*;

import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.util.*;
import net.kyori.adventure.title.Title;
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
    private World world;
    private LobbyService lobby;

    @Override
    public void onEnable() {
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

    private boolean enter(UUID id, Expedition existing) {
        Player p = getServer().getPlayer(id);
        if (p == null) return false;
        if (!lobby.isInLobby(id) || isPlaying(id)) {
            p.sendMessage(text("<yellow>Najpierw wróć do huba."));
            return false;
        }
        if (world == null) {
            world = Objects.requireNonNull(
                    new WorldCreator("legendy").generator(new Islands()).createWorld());
            world.setDifficulty(Difficulty.NORMAL);
            world.setTime(18000);
        }
        Expedition room = existing;
        if (room == null) {
            Set<Integer> used = new HashSet<>();
            rooms.values().forEach(r -> used.add(r.x));
            int x = 0;
            while (used.contains(x)) x += 128;
            room = new Expedition(world, x);
        }
        Member m = new Member(p, new NamespacedKey(this, "roster"));
        MinigameService queues = getServer().getServicesManager().load(MinigameService.class);
        if (queues != null) queues.leave(id);
        p.closeInventory();
        if (!p.teleport(room.spawn())) return false;
        p.setGameMode(GameMode.ADVENTURE);
        p.setAllowFlight(false);
        rooms.put(id, room);
        members.put(id, m);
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
        m.menu = LegendMenu.open(m.player, m.roster, room.party.size() == 2);
    }

    private void leave(UUID id) {
        Expedition room = rooms.remove(id);
        if (room == null) return;
        Member m = members.remove(id);
        m.save();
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
        if (isPlaying(e.getPlayer().getUniqueId())) e.setCancelled(true);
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
    public void interact(PlayerInteractEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        Expedition room = rooms.get(id);
        if (room == null) return;
        e.setCancelled(true);
        if (e.getHand() != EquipmentSlot.HAND || !e.getAction().isRightClick()) return;
        if (room.battle == null) open(id);
        else room.cast(members.get(id));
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
        m.menu = null;
        getServer().getScheduler().runTask(this, () -> {
            if (members.get(id) != m || rooms.get(id).battle != null) return;
            action(m, rooms.get(id), slot, right);
        });
    }

    private void action(Member m, Expedition room, int slot, boolean right) {
        Player p = m.player;
        UUID id = p.getUniqueId();
        Roster r = m.roster;
        if (slot == 44 || slot == 25 && room.party.size() == 2) {
            p.closeInventory();
            lobby.sendToLobby(id);
            return;
        }
        if (slot == 2 || slot == 4 || slot == 6) {
            room.start(slot / 2 - 1);
            if (room.battle != null) return;
        } else if (slot == 16) {
            int heroId = r.summon(random);
            if (heroId < 0) m.tell("<red>Potrzebujesz 50 kryształów.");
            else {
                m.save();
                room.refresh();
                p.closeInventory();
                room.reveal(m, heroId);
                int rank = Roster.rank(heroId);
                if (rank == 6)
                    getServer()
                            .broadcast(net.kyori.adventure.text.minimessage.MiniMessage.miniMessage()
                                    .deserialize(
                                            "<gold>✦ LEGENDY • <nick> przywołuje sekretną postać! <light_purple>Bóg Czasu • 1 na 100 000",
                                            net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.unparsed(
                                                    "nick", p.getName())));
                p.showTitle(Title.title(
                        text("<" + Roster.COLORS[rank] + ">" + Roster.NAMES[heroId]),
                        text("<white>" + Roster.RANKS[rank] + (r.xp[heroId] > 1 ? " • +10 PD" : " • Nowy bohater!"))));
                world.spawnParticle(Particle.END_ROD, room.center().add(0, 2, -3), 100, 1, 1, 1, 0.2);
                p.playSound(p, Sound.BLOCK_BEACON_ACTIVATE, 1, 1);
                return;
            }
        } else if (slot >= 10 && slot <= 32 && slot % 9 >= 1 && slot % 9 <= 5) {
            int k = (slot / 9 - 1) * 5 + slot % 9 - 1;
            if (r.xp[k] == 0) m.tell("<gray>Najpierw przywołaj bohatera.");
            else if (right ? !r.evolve(k) : !r.toggle(k))
                m.tell(
                        right
                                ? "<yellow>Brak kryształów lub maksymalna ewolucja."
                                : "<yellow>W drużynie musi być od 1 do 4 bohaterów.");
            else {
                m.save();
                room.refresh();
            }
        }
        open(id);
    }
}
