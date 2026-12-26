package pl.mchosting.server.lowisko;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Level;
import org.bukkit.Difficulty;
import org.bukkit.GameMode;
import org.bukkit.GameRules;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import pl.mchosting.server.api.ActivitySource;
import pl.mchosting.server.api.FollowResult;
import pl.mchosting.server.api.LobbyService;
import pl.mchosting.server.api.MinigameService;
import pl.mchosting.server.api.PlayableGame;
import pl.mchosting.server.api.PlayerActivity;
import pl.mchosting.server.api.UnderConstruction;

/**
 * Wielkie Łowisko, a calm game about fishing. For now only its first stage: one harbour, the fishing itself and eight
 * fish, closed for players ({@link UnderConstruction}).
 */
public final class LowiskoPlugin extends JavaPlugin implements PlayableGame, ActivitySource {

    static final String ID = "lowisko";
    static final int DOOR_SLOT = 8;

    private static final String WORLD = "lowisko_port_v1";
    /** The evening, with the sun low over the sea. */
    private static final int SUNSET = 12200;

    /** Ticks in the water after which a player is put back on the pier. */
    private static final int SWIM = 60;

    /** How far from the pier the players can go, in blocks. */
    private static final int REACH = 90;

    private final Map<UUID, Angler> anglers = new HashMap<>();
    private final Map<UUID, Integer> swimming = new HashMap<>();
    private World world;
    private LobbyService lobby;

    @Override
    public void onEnable() {
        var services = getServer().getServicesManager();
        lobby = Objects.requireNonNull(services.load(LobbyService.class));
        services.register(PlayableGame.class, this, this, ServicePriority.Normal);
        services.register(ActivitySource.class, this, this, ServicePriority.Normal);
        getServer().getPluginManager().registerEvents(new AnglerListener(this), this);
        getServer().getScheduler().runTask(this, this::openWorld);
        getServer().getScheduler().runTaskTimer(this, this::tick, 1, 1);
        getLifecycleManager()
                .registerEventHandler(
                        LifecycleEvents.COMMANDS,
                        event -> event.registrar().register(command(), "Wielkie Łowisko: łowienie ryb"));
    }

    @Override
    public void onDisable() {
        for (UUID id : List.copyOf(anglers.keySet())) {
            leave(id);
            lobby.sendToLobby(id);
        }
    }

    private LiteralCommandNode<CommandSourceStack> command() {
        return Commands.literal(ID)
                .requires(source -> source.getExecutor() instanceof Player player
                        && UnderConstruction.mayEnter(ID, player::hasPermission))
                .executes(context -> {
                    join(player(context).getUniqueId());
                    return 1;
                })
                .then(Commands.literal("wyjdz").executes(context -> {
                    exit(player(context));
                    return 1;
                }))
                .then(Commands.literal("poziom")
                        .then(Commands.argument("poziom", StringArgumentType.word())
                                .suggests((context, list) -> {
                                    Arrays.stream(FightLevel.values())
                                            .map(FightLevel::id)
                                            .filter(id -> id.startsWith(list.getRemainingLowerCase()))
                                            .forEach(list::suggest);
                                    return list.buildFuture();
                                })
                                .executes(this::level)))
                .then(Commands.literal("ryba")
                        .requires(source -> source.getSender().hasPermission(UnderConstruction.ENTER))
                        .then(Commands.argument("ryba", StringArgumentType.word())
                                .suggests((context, list) -> {
                                    Arrays.stream(Species.values())
                                            .map(Species::id)
                                            .filter(id -> id.startsWith(list.getRemainingLowerCase()))
                                            .forEach(list::suggest);
                                    return list.buildFuture();
                                })
                                .executes(context -> order(context, Optional.empty()))
                                .then(Commands.argument("mutacja", StringArgumentType.word())
                                        .suggests((context, list) -> {
                                            Arrays.stream(Mutation.values())
                                                    .map(Mutation::id)
                                                    .filter(id -> id.startsWith(list.getRemainingLowerCase()))
                                                    .forEach(list::suggest);
                                            return list.buildFuture();
                                        })
                                        .executes(context -> order(
                                                context,
                                                Optional.of(StringArgumentType.getString(context, "mutacja")))))))
                .build();
    }

    private static Player player(CommandContext<CommandSourceStack> context) {
        return (Player) Objects.requireNonNull(context.getSource().getExecutor());
    }

    /** How hard the fights are, to compare them in the trial. */
    private int level(CommandContext<CommandSourceStack> context) {
        Player player = player(context);
        Angler angler = anglers.get(player.getUniqueId());
        String name = StringArgumentType.getString(context, "poziom");
        Optional<FightLevel> level = Arrays.stream(FightLevel.values())
                .filter(each -> each.id().equals(name))
                .findFirst();
        if (angler == null) {
            player.sendMessage(Texts.text("<red>Najpierw wejdź na łowisko: <yellow>/lowisko"));
        } else if (level.isEmpty()) {
            player.sendMessage(Texts.text("<red>Wybierz poziom: <yellow>latwy, sredni albo trudny"));
        } else {
            angler.level(level.get());
            player.sendMessage(Texts.text(
                    "<green>Poziom holu: <white>" + level.get().label + "</white>. Działa od następnej ryby."));
        }
        return 1;
    }

    /** The next bite is the chosen fish, so that every one can be looked at without waiting for luck. */
    private int order(CommandContext<CommandSourceStack> context, Optional<String> mutation) {
        Player player = player(context);
        Angler angler = anglers.get(player.getUniqueId());
        String name = StringArgumentType.getString(context, "ryba");
        Optional<Species> species = Arrays.stream(Species.values())
                .filter(fish -> fish.id().equals(name))
                .findFirst();
        Optional<Mutation> kind = mutation.flatMap(wanted -> Arrays.stream(Mutation.values())
                .filter(each -> each.id().equals(wanted))
                .findFirst());
        if (angler == null) {
            player.sendMessage(Texts.text("<red>Najpierw wejdź na łowisko: <yellow>/lowisko"));
        } else if (species.isEmpty() || kind.isPresent() != mutation.isPresent()) {
            player.sendMessage(Texts.text("<red>Nie ma takiej ryby albo mutacji. Wybierz z podpowiedzi."));
        } else {
            angler.order(species.get(), kind);
            player.sendMessage(Texts.text("<green>Następna weźmie: <white>" + species.get().label));
        }
        return 1;
    }

    private void openWorld() {
        if (world != null) {
            return;
        }
        world = Objects.requireNonNull(
                new WorldCreator(WORLD).generator(new SeaGenerator()).createWorld());
        world.setDifficulty(Difficulty.PEACEFUL);
        world.setGameRule(GameRules.SPAWN_MOBS, false);
        world.setGameRule(GameRules.ADVANCE_TIME, false);
        world.setGameRule(GameRules.ADVANCE_WEATHER, false);
        world.setGameRule(GameRules.RANDOM_TICK_SPEED, 0);
        world.setStorm(false);
        world.setThundering(false);
        world.setTime(SUNSET);
        world.setSpawnLocation(start());
    }

    private Location start() {
        // A little down, so that the float is in sight above the bar of the fight.
        return new Location(world, Harbour.START_X, Harbour.DECK + 1, Harbour.START_Z, Harbour.START_YAW, 10);
    }

    boolean isHere(World other) {
        return other.equals(world);
    }

    Optional<Angler> angler(Player player) {
        return Optional.ofNullable(anglers.get(player.getUniqueId()));
    }

    private void tick() {
        for (UUID id : List.copyOf(anglers.keySet())) {
            Player player = getServer().getPlayer(id);
            if (player == null) {
                continue;
            }
            try {
                anglers.get(id).tick();
                keepNear(player);
            } catch (RuntimeException error) {
                // A mistake with one player must not stop the others.
                getLogger().log(Level.SEVERE, "Błąd łowienia, zaczynam od nowa", error);
                anglers.remove(id).leave();
                anglers.put(id, new Angler(this, player));
            }
        }
    }

    private void keepNear(Player player) {
        int wet = player.isInWater() ? swimming.merge(player.getUniqueId(), 1, Integer::sum) : 0;
        if (wet == 0) {
            swimming.remove(player.getUniqueId());
        }
        Location at = player.getLocation();
        boolean far = Math.hypot(at.getX(), at.getZ()) > REACH || at.getY() < Harbour.SEA - 20;
        if (wet > SWIM || far) {
            swimming.remove(player.getUniqueId());
            player.teleport(start());
        }
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public int players() {
        return anglers.size();
    }

    @Override
    public boolean isPlaying(UUID playerId) {
        return anglers.containsKey(playerId);
    }

    @Override
    public void join(UUID playerId) {
        Player player = getServer().getPlayer(playerId);
        if (player == null || isPlaying(playerId)) {
            return;
        }
        if (!UnderConstruction.mayEnter(ID, player::hasPermission)) {
            player.sendMessage(Texts.text(
                    "<yellow>⚠ Wielkie Łowisko jest w budowie.</yellow> <gray>Na razie nie wpuszczamy graczy."));
            return;
        }
        if (!lobby.isInLobby(playerId)) {
            player.sendMessage(Texts.text("<red>Najpierw wróć do huba: <yellow>/spawn"));
            return;
        }
        MinigameService queues = getServer().getServicesManager().load(MinigameService.class);
        if (queues != null) {
            queues.leave(playerId);
        }
        player.closeInventory();
        openWorld();
        if (!player.teleport(start())) {
            return;
        }
        Angler angler = new Angler(this, player);
        anglers.put(playerId, angler);
        player.setGameMode(GameMode.ADVENTURE);
        player.setAllowFlight(false);
        player.getInventory().clear();
        player.getInventory().setItem(0, rod());
        player.getInventory().setItem(DOOR_SLOT, door());
        player.getInventory().setHeldItemSlot(0);
        angler.welcome();
    }

    private static ItemStack rod() {
        ItemStack rod = new ItemStack(Material.FISHING_ROD);
        rod.editMeta(meta -> {
            meta.customName(Texts.item("<#8fe9ff><b>Wędka ucznia"));
            meta.lore(List.of(
                    Texts.item("<gray>PPM: zarzuć, a gdy spławik zniknie, zatnij."),
                    Texts.item("<gray>W czasie holu trzymaj <yellow>spację</yellow>.")));
            meta.setUnbreakable(true);
        });
        return rod;
    }

    private ItemStack door() {
        ItemStack door = new ItemStack(Material.OAK_DOOR);
        door.editMeta(meta -> {
            meta.customName(Texts.item("<red><b>Wróć do huba"));
            if (getServer().isResourcePackRequired()) {
                meta.setItemModel(new NamespacedKey("mchosting", "gui/back"));
            }
        });
        return door;
    }

    void exit(Player player) {
        if (isPlaying(player.getUniqueId())) {
            leave(player.getUniqueId());
            lobby.sendToLobby(player.getUniqueId());
        }
    }

    /** Takes a player out of the game; where they go is up to the caller. */
    void leave(UUID playerId) {
        swimming.remove(playerId);
        Angler angler = anglers.remove(playerId);
        if (angler != null) {
            angler.leave();
        }
    }

    @Override
    public Optional<PlayerActivity> activity(UUID playerId) {
        return isPlaying(playerId)
                ? Optional.of(new PlayerActivity(ID, "Wielkie Łowisko", !UnderConstruction.includes(ID)))
                : Optional.empty();
    }

    @Override
    public FollowResult follow(UUID joinerId, UUID friendId) {
        join(joinerId);
        return isPlaying(joinerId) ? FollowResult.JOINED : FollowResult.NOT_POSSIBLE;
    }
}
