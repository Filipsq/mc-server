package pl.mchosting.server.lowisko;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Level;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Difficulty;
import org.bukkit.GameMode;
import org.bukkit.GameRules;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import pl.mchosting.server.api.ActivitySource;
import pl.mchosting.server.api.FishingGame;
import pl.mchosting.server.api.FollowResult;
import pl.mchosting.server.api.LobbyService;
import pl.mchosting.server.api.MinigameService;
import pl.mchosting.server.api.PlayableGame;
import pl.mchosting.server.api.PlayerActivity;
import pl.mchosting.server.api.ResetPlan;
import pl.mchosting.server.api.UnderConstruction;

/**
 * The game "Jak złowić Lewiatana" ({@link FishingGame}), a calm one about fishing on an open sea with five islands. Closed for players for now
 * ({@link UnderConstruction}). This class lets players in and out and calls the {@link Part}s, which do the rest.
 */
public final class LowiskoPlugin extends JavaPlugin implements PlayableGame, ActivitySource {

    static final String ID = FishingGame.ID;

    /** The evening, with the sun low over the sea. */
    private static final int SUNSET = 12200;

    /** Ticks in the water after which a player is put back on the nearest pier. */
    private static final int SWIM = 60;
    /** Ticks after the arrival in which the hub may still hold its screen before the eyes of a player, at the most. */
    private static final int COVERED = 140;

    /** Everything is saved this often, in ticks, besides after every purchase and when a player leaves. */
    private static final int SAVE = 20 * 120;

    private final Map<UUID, Angler> anglers = new HashMap<>();
    private final Map<UUID, Journal> journals = new HashMap<>();
    private final Set<UUID> arriving = new HashSet<>();
    private final Map<UUID, Integer> swimming = new HashMap<>();

    /**
     * Where a player is, and in which boat of their own.
     *
     * @param yaw where its bow looks
     */
    private record Lately(double x, double z, Optional<Boat> boat, double yaw) {}

    /** The same for every player a tick ago: whoever is taken to another world is there already when the game hears of it. */
    private final Map<UUID, Lately> lately = new HashMap<>();

    private final Kept kept = new Kept(this);
    private final Boats boats = new Boats(this);
    private final Giants giants = new Giants(this);
    private final Cheers cheers = new Cheers(this);
    private final Levels levels = new Levels(this);
    private final Charms charms = new Charms(this);
    private final Occasions occasions = new Occasions(this);
    private final Chart chart = new Chart(this);
    private final Treasures treasures = new Treasures(this);
    private final Crown crown = new Crown(this);
    private final Homes homes = new Homes(this);
    private final Tourists tourists = new Tourists(this);
    private final Portals portals = new Portals(this);
    private final Market market = new Market(this);
    private final Groundbaits groundbaits = new Groundbaits(this);
    private final Birds birds = new Birds(this);
    private final Races races = new Races(this);
    private final Innkeeper innkeeper = new Innkeeper(this);
    private final Cabinet cabinet = new Cabinet(this);
    private final Keepsakes keepsakes = new Keepsakes(this);
    private final Strays strays = new Strays(this);
    private final Barters barters = new Barters(this);
    private final Panel panel = new Panel(this);
    private final Gazette gazette = new Gazette(this);
    private final Crews crews = new Crews(this);
    private final Thieves thieves = new Thieves(this);
    private final Lessons lessons = new Lessons(this);

    /** Who only tries the lessons, with a journal that is thrown away: nothing of it is saved over their own one. */
    private final Set<UUID> rehearsing = new HashSet<>();

    private final List<Part> parts = List.of(
            kept,
            new Refit(this),
            new Mood(this),
            new Breath(this),
            new Tackle(this),
            // Before the boats: what the crew has bought counts for them.
            crews,
            // As well: over whom a black flag flies.
            thieves,
            // Before everything that takes a click: whoever holds the bell means nobody they look at.
            keepsakes,
            // As well: whoever points at an animal wants to feed it.
            strays,
            barters,
            // As well: whoever points at a boat beside the pier wants to step in, whatever they hold.
            boats,
            groundbaits,
            new Creel(this),
            new Lookout(this),
            races,
            giants,
            chart,
            market,
            panel,
            levels,
            charms,
            new Pet(this),
            occasions,
            birds,
            treasures,
            crown,
            homes,
            tourists,
            innkeeper,
            cabinet,
            portals,
            new Signs(this),
            new Lanes(this),
            gazette,
            new Boards(this),
            new Benches(this),
            lessons,
            cheers);
    private JournalStore store;
    private Skins skins;
    private int ticks;
    private World world;
    private LobbyService lobby;

    @Override
    public void onLoad() {
        // All that was played for goes. The ways paid with mcoins stay, and so does the sea with its islands and maps.
        ResetPlan plan = new ResetPlan(getName())
                .wipeFiles("gracze/*", "dzienniki rybaków")
                .wipeFiles("zalogi/*", "załogi")
                .wipeFiles("zalogi/rozwiazane/*", "załogi")
                .wipeFiles("korona.json", "korona")
                .wipeFiles("korona.tmp", "korona")
                .wipeFiles("wyscigi.json", "rekordy wyścigów")
                .wipeFiles("wyscigi.tmp", "rekordy wyścigów")
                .wipeFiles("kronika.json", "gazeta z tawerny")
                .wipeFiles("kronika.tmp", "gazeta z tawerny")
                .wipeFiles("polow.json", "gazeta z tawerny")
                .wipeFiles("polow.tmp", "gazeta z tawerny")
                .wipeFiles("dzialki.json", "spis działek w osadach")
                .wipeFiles("dzialki.uszkodzone.json", "spis działek w osadach")
                .wipeFiles("dzialki.tmp", "spis działek w osadach")
                .keepOnPlayers(Keepsakes.PAID.toString(), "podróże między wyspami kupione za mcoiny")
                .keepOnWorlds("lowisko:mapa", "mapy morza")
                .keepOnWorlds(Refit.KEY.toString(), "wygląd portu")
                .keepOnWorlds("lowisko:skarb_*", "mapy morza");
        getServer().getServicesManager().register(ResetPlan.class, plan, this, ServicePriority.Normal);
    }

    @Override
    public void onEnable() {
        var services = getServer().getServicesManager();
        lobby = Objects.requireNonNull(services.load(LobbyService.class));
        store = new JournalStore(this);
        skins = new Skins(this);
        services.register(PlayableGame.class, this, this, ServicePriority.Normal);
        services.register(ActivitySource.class, this, this, ServicePriority.Normal);
        getServer().getPluginManager().registerEvents(new AnglerListener(this), this);
        for (Part part : parts) {
            if (part instanceof Listener listener) {
                getServer().getPluginManager().registerEvents(listener, this);
            }
        }
        getServer().getScheduler().runTaskAsynchronously(this, Coast::prepare);
        getServer().getScheduler().runTask(this, this::openWorld);
        getServer().getScheduler().runTaskTimer(this, this::tick, 1, 1);
        getLifecycleManager()
                .registerEventHandler(
                        LifecycleEvents.COMMANDS,
                        event -> event.registrar().register(command(), FishingGame.NAME + ": łowienie ryb"));
    }

    @Override
    public void onDisable() {
        for (UUID id : List.copyOf(anglers.keySet())) {
            leave(id);
            lobby.sendToLobby(id);
        }
        parts.forEach(Part::close);
        store.flush();
    }

    private LiteralCommandNode<CommandSourceStack> command() {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal(ID)
                // Else the game of a player asks in English whether they are sure whenever they click a button in the
                // chat.
                .requires(Commands.unrestricted(source -> source.getExecutor() instanceof Player player
                        && UnderConstruction.mayEnter(ID, player::hasPermission)))
                .executes(context -> {
                    join(player(context).getUniqueId());
                    return 1;
                })
                .then(Commands.literal("wyjdz").executes(context -> {
                    exit(player(context));
                    return 1;
                }))
                .then(Commands.literal("poziom")
                        .requires(source -> source.getSender().hasPermission(UnderConstruction.ENTER))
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
                                .executes(context -> order(context, Optional.empty(), Optional.empty()))
                                .then(Commands.argument("mutacja", StringArgumentType.word())
                                        .suggests((context, list) -> {
                                            Arrays.stream(Version.values())
                                                    .map(Version::id)
                                                    .filter(id -> id.startsWith(list.getRemainingLowerCase()))
                                                    .forEach(list::suggest);
                                            return list.buildFuture();
                                        })
                                        .executes(context -> order(
                                                context,
                                                Optional.of(StringArgumentType.getString(context, "mutacja")),
                                                Optional.empty()))
                                        .then(Commands.argument("waga", StringArgumentType.word())
                                                .suggests((context, list) -> {
                                                    Arrays.stream(Weight.values())
                                                            .map(Weight::id)
                                                            .filter(id -> id.startsWith(list.getRemainingLowerCase()))
                                                            .forEach(list::suggest);
                                                    return list.buildFuture();
                                                })
                                                .executes(context -> order(
                                                        context,
                                                        Optional.of(StringArgumentType.getString(context, "mutacja")),
                                                        Optional.of(
                                                                StringArgumentType.getString(context, "waga"))))))));
        parts.forEach(part -> part.commands().forEach(root::then));
        return root.build();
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
    private int order(CommandContext<CommandSourceStack> context, Optional<String> look, Optional<String> heavy) {
        Player player = player(context);
        Angler angler = anglers.get(player.getUniqueId());
        String name = StringArgumentType.getString(context, "ryba");
        Optional<Species> species = Arrays.stream(Species.values())
                .filter(fish -> fish.id().equals(name))
                .findFirst();
        Optional<Version> version = look.flatMap(wanted -> Arrays.stream(Version.values())
                .filter(each -> each.id().equals(wanted))
                .findFirst());
        Optional<Weight> weight = heavy.flatMap(wanted -> Arrays.stream(Weight.values())
                .filter(each -> each.id().equals(wanted))
                .findFirst());
        if (angler == null) {
            player.sendMessage(Texts.text("<red>Najpierw wejdź na łowisko: <yellow>/lowisko"));
        } else if (species.isEmpty()
                || version.isPresent() != look.isPresent()
                || weight.isPresent() != heavy.isPresent()) {
            player.sendMessage(Texts.text("<red>Nie ma takiej ryby, mutacji albo wagi. Wybierz z podpowiedzi."));
        } else {
            angler.order(species.get(), version.map(kind -> kind.mutation), weight);
            player.sendMessage(Texts.text("<green>Następna weźmie: <white>" + species.get().label));
        }
        return 1;
    }

    private void openWorld() {
        if (world != null) {
            return;
        }
        world = Objects.requireNonNull(
                new WorldCreator(Sea.WORLD).generator(new SeaGenerator()).createWorld());
        world.setDifficulty(Difficulty.PEACEFUL);
        world.setGameRule(GameRules.SPAWN_MOBS, false);
        world.setGameRule(GameRules.ADVANCE_TIME, false);
        world.setGameRule(GameRules.ADVANCE_WEATHER, false);
        world.setGameRule(GameRules.RANDOM_TICK_SPEED, 0);
        world.setStorm(false);
        world.setThundering(false);
        world.setTime(SUNSET);
        world.setSpawnLocation(start());
        parts.forEach(part -> part.open(world));
    }

    Location start() {
        // A little down, so that the float is in sight above the bar of the fight.
        return new Location(world, Harbour.START_X, Harbour.DECK + 1, Harbour.START_Z, Harbour.START_YAW, 10);
    }

    /**
     * Not everybody on one spot, or the newest would look out of the head of whoever stands there. Who still learns has the sea
     * before them, for the first cast; everybody else sees the signs of the sellers.
     */
    private Location arrival(Journal journal) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Location at = start().add(
                        random.nextDouble(-Harbour.BESIDE, Harbour.BESIDE),
                        0,
                        random.nextDouble(-Harbour.BESIDE, Harbour.BESIDE));
        if (Course.next(journal).isEmpty()) {
            at.setYaw(Harbour.START_YAW + 180);
            at.setPitch(0);
        }
        return at;
    }

    boolean isHere(World other) {
        return other.equals(world);
    }

    Optional<Angler> angler(Player player) {
        return Optional.ofNullable(anglers.get(player.getUniqueId()));
    }

    /** The journal of a player in the game. */
    Optional<Journal> journal(Player player) {
        return Optional.ofNullable(journals.get(player.getUniqueId()));
    }

    /** Saves two journals together: something has gone from one to the other. */
    void save(Player one, Player other) {
        if (rehearses(one) || rehearses(other)) {
            save(one);
            save(other);
            return;
        }
        journal(one)
                .ifPresent(ofOne -> journal(other)
                        .ifPresent(ofOther -> store.save(one.getUniqueId(), ofOne, other.getUniqueId(), ofOther)));
    }

    /** Saves the journal of a player now: after a purchase and everything else that must not get lost. */
    void save(Player player) {
        if (!rehearses(player)) {
            journal(player).ifPresent(journal -> store.save(player.getUniqueId(), journal));
        }
    }

    Deck deck() {
        return boats;
    }

    Skins skins() {
        return skins;
    }

    Boats boats() {
        return boats;
    }

    Market market() {
        return market;
    }

    Portals portals() {
        return portals;
    }

    Kept kept() {
        return kept;
    }

    Giants giants() {
        return giants;
    }

    /** Whether it is night over a place in the sea, for whoever is there. */
    boolean night(double x, double z) {
        long second = Math.floorDiv(occasions.clock(), 1000L);
        return Climate.of(x, z, Almanac.next(second), second).night();
    }

    Occasions occasions() {
        return occasions;
    }

    Chart chart() {
        return chart;
    }

    Treasures treasures() {
        return treasures;
    }

    Crown crown() {
        return crown;
    }

    /** Whether a player is in the hub itself; see {@link Crown}. */
    boolean inLobby(Player player) {
        return lobby.isInLobby(player.getUniqueId());
    }

    Gazette gazette() {
        return gazette;
    }

    Homes homes() {
        return homes;
    }

    Tourists tourists() {
        return tourists;
    }

    Groundbaits groundbaits() {
        return groundbaits;
    }

    Birds birds() {
        return birds;
    }

    Races races() {
        return races;
    }

    Innkeeper innkeeper() {
        return innkeeper;
    }

    Cabinet trophies() {
        return cabinet;
    }

    Keepsakes keepsakes() {
        return keepsakes;
    }

    Strays strays() {
        return strays;
    }

    Barters barters() {
        return barters;
    }

    Crews crews() {
        return crews;
    }

    Thieves thieves() {
        return thieves;
    }

    JournalStore journals() {
        return store;
    }

    Panel panel() {
        return panel;
    }

    Lessons lessons() {
        return lessons;
    }

    /** Whether a player tries the lessons with a journal that is not their own. */
    boolean rehearses(Player player) {
        return rehearsing.contains(player.getUniqueId());
    }

    /** Goes on with another journal, only to try something. Whoever is in the hub comes in like that, too. */
    void rehearse(Player player, Journal journal) {
        leave(player.getUniqueId());
        rehearsing.add(player.getUniqueId());
        enter(player, journal);
        if (!isPlaying(player.getUniqueId())) {
            rehearsing.remove(player.getUniqueId()); // they could not come: the next journal is their own again
        }
    }

    /** The trial is over: the player goes on with their own journal. Nothing happens to anybody else. */
    void tried(Player player) {
        UUID id = player.getUniqueId();
        if (!rehearses(player)) {
            return;
        }
        leave(id);
        arriving.add(id);
        store.read(id, journal -> {
            arriving.remove(id);
            if (player.isOnline() && isHere(player.getWorld()) && !isPlaying(id)) {
                journal.ifPresentOrElse(own -> enter(player, own), () -> lobby.sendToLobby(id));
            }
        });
    }

    /** How far out a place is. An event brings good fish along, also where only small ones live. */
    Reach reach(double x, double z) {
        Reach reach = Sea.reach(x, z);
        return reach == Reach.BRZEG
                        && occasions.now().filter(event -> event.reaches(x, z)).isPresent()
                ? Reach.MORZE
                : reach;
    }

    /** Everything that a place does right now for a float there. */
    Grounds grounds(double x, double z) {
        Grounds here = Grounds.of(reach(x, z));
        Optional<Patch> patch = groundbaits.at(x, z);
        if (patch.isPresent()) {
            here = here.with(patch.get().kind());
        }
        return birds.over(x, z) ? here.flock() : here;
    }

    /** How strong somebody is against a fish that has taken the hook at a place, see {@link Might}. */
    int might(Journal journal, double x, double z) {
        boolean dizzy = occasions
                .now()
                .filter(event -> event.occasion() == Occasion.WIR && event.reaches(x, z))
                .isPresent();
        return Might.of(journal)
                + groundbaits.calm(x, z).map(patch -> patch.kind().calm).orElse(0)
                + (dizzy ? Feast.DIZZY : 0);
    }

    Shoal shoal() {
        return giants;
    }

    Cheers cheers() {
        return cheers;
    }

    /** The player has done something that teaches an angler; see {@link Practice}. Some learn more from it than others. */
    void practise(Player player, int amount) {
        journal(player).ifPresent(journal -> levels.gain(player, journal, Practice.learns(journal, amount)));
    }

    private void tick() {
        ticks++;
        for (Part part : parts) {
            guard("ruch świata", part::tick);
        }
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
                anglers.put(id, new Angler(this, player, journals.get(id)));
            }
            Journal journal = journals.get(id);
            for (Part part : parts) {
                guard("ruch gracza", () -> part.tick(player, journal));
            }
            if ((ticks + id.hashCode()) % SAVE == 0) {
                save(player);
            }
        }
    }

    /** A mistake in one part must not stop the others. */
    private void guard(String what, Runnable work) {
        try {
            work.run();
        } catch (RuntimeException error) {
            getLogger().log(Level.SEVERE, "Błąd: " + what, error);
        }
    }

    private void keepNear(Player player) {
        int wet = player.isInWater() ? swimming.merge(player.getUniqueId(), 1, Integer::sum) : 0;
        if (wet == 0) {
            swimming.remove(player.getUniqueId());
        }
        Location at = player.getLocation();
        if (isHere(player.getWorld())) {
            lately.put(player.getUniqueId(), now(player));
        }
        boolean far = !Sea.sailed(at.getX(), at.getZ()) || at.getY() < 0;
        if (!boats.aboard(player) && (wet > SWIM || far)) {
            swimming.remove(player.getUniqueId());
            player.teleport(pier(ashore(player, at.getX(), at.getZ())));
        }
    }

    /** Where somebody climbs out of the water. */
    private Isle.Dock ashore(Player player, double x, double z) {
        Isle.Dock pier = Ports.ashore(journals.get(player.getUniqueId()), x, z);
        return Optional.of(x)
                .filter(Lagoon::here)
                .flatMap(there -> homes.jetty(x, z))
                .filter(jetty -> Ports.away(jetty, x, z) < Ports.away(pier, x, z))
                .orElse(pier);
    }

    private Lately now(Player player) {
        return boats.steered(player)
                .map(own -> new Lately(own.hull.x(), own.hull.z(), Optional.of(own.boat), own.hull.yaw()))
                .orElseGet(() -> new Lately(player.getX(), player.getZ(), Optional.empty(), 0));
    }

    private Location pier(Isle.Dock dock) {
        return new Location(world, dock.x(), dock.y(), dock.z(), dock.yaw(), 10);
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
        if (player == null || isPlaying(playerId) || arriving.contains(playerId)) {
            return;
        }
        if (!UnderConstruction.mayEnter(ID, player::hasPermission)) {
            player.sendMessage(Texts.text("<yellow>⚠ Gra „" + FishingGame.NAME
                    + "” jest w budowie.</yellow> <gray>Na razie nie wpuszczamy graczy."));
            return;
        }
        if (!lobby.isInLobby(playerId)) {
            player.sendMessage(Texts.text("<red>Najpierw wróć do huba: <yellow>/spawn"));
            return;
        }
        arriving.add(playerId);
        store.read(playerId, journal -> {
            Optional<Journal.Place> left = journal.flatMap(known -> known.left);
            if (left.isEmpty()) {
                arrive(player, journal);
                return;
            }
            // The land there comes first: else nobody could see whether a boat still has room.
            openWorld();
            Location to = back(journal.get(), left.get());
            kept.around(to.getX(), to.getZ(), 32, () -> arrive(player, journal));
        });
    }

    /** Everything is there; somebody may have gone away again meanwhile. */
    private void arrive(Player player, Optional<Journal> journal) {
        UUID playerId = player.getUniqueId();
        arriving.remove(playerId);
        if (!player.isOnline() || !lobby.isInLobby(playerId)) {
            return;
        }
        if (journal.isEmpty()) {
            player.sendMessage(Texts.text("<red>Nie udało się wczytać Twojego dziennika. Spróbuj za chwilę."));
            return;
        }
        enter(player, journal.get());
        // The hub still covers the screen until the land is there, and then the player has arrived.
        angler(player).ifPresent(angler -> angler.yields(COVERED));
    }

    @Override
    public void arrived(UUID playerId) {
        Angler angler = anglers.get(playerId);
        if (angler != null) {
            angler.welcome();
        }
    }

    private void enter(Player player, Journal journal) {
        UUID playerId = player.getUniqueId();
        MinigameService queues = getServer().getServicesManager().load(MinigameService.class);
        if (queues != null) {
            queues.leave(playerId);
        }
        player.closeInventory();
        openWorld();
        // Leaving the game is no free way to the port: the voyage goes on where it ended.
        Optional<Journal.Place> left = journal.left;
        if (!player.teleport(left.map(place -> back(journal, place)).orElseGet(() -> arrival(journal)))) {
            return;
        }
        journal.left = Optional.empty();
        Mint.played(this, player);
        Angler angler = new Angler(this, player, journal);
        anglers.put(playerId, angler);
        journals.put(playerId, journal);
        player.setGameMode(GameMode.ADVENTURE);
        player.setAllowFlight(false);
        player.getInventory().clear();
        player.getInventory().setItem(Hotbar.DOOR, door());
        player.getInventory().setHeldItemSlot(Hotbar.ROD);
        for (Part part : parts) {
            guard("wejście gracza", () -> part.join(player, journal));
        }
        skins.fetch(player);
        left.ifPresent(place -> goesOn(player, journal, place));
        angler.welcome();
    }

    /** Where somebody is put who comes back to a voyage: to their boat, or to a pier they know. */
    private Location back(Journal journal, Journal.Place place) {
        return Ports.boat(journal, place).isPresent()
                ? new Location(world, place.x() + 0.5, Vessel.WATER, place.z() + 0.5, place.yaw(), 8)
                : pier(Ports.nearest(journal, place.x(), place.z()));
    }

    private void goesOn(Player player, Journal journal, Journal.Place place) {
        Optional<Boat> boat = Ports.boat(journal, place);
        boolean sails = boat.isPresent() && boats.goesOn(player, journal, boat.get(), place);
        if (boat.isPresent() && !sails) {
            player.teleport(pier(Ports.nearest(journal, place.x(), place.z())));
        }
        String words = sails
                ? "<#8fe9ff>Płyniesz dalej stąd, gdzie skończyła się wyprawa."
                : "<#8fe9ff>Jesteś w najbliższym porcie, który już znasz.";
        String fish = journal.net.isEmpty() ? "" : " <white>W plecaku czeka " + Words.fish(journal.net.size()) + ".";
        player.sendMessage(Texts.text(words + fish));
    }

    /** A fish is out of the water: gives what is due for it. */
    void caught(Player player, Catch fish) {
        Journal journal = journals.get(player.getUniqueId());
        // The card of the fish comes first.
        cheers.hush(player, 60);
        Fame.of(fish)
                .map(words -> Texts.text(words, Placeholder.unparsed("imie", player.getName())))
                .ifPresent(words -> {
                    tell(player, words);
                    cheers.note(player, words, false);
                });
        journal.klaser.news().forEach(find -> cheers.version(player, find, fish.first()));
        Tasks.settle(journal).forEach(prize -> cheers.prize(player, prize));
        if (!rehearses(player)) {
            gazette.caught(player, fish);
        }
        innkeeper.landed(player, journal, fish);
        strays.landed(player, journal, fish);
        boats.enjoy(player);
        if (Wish.comes(journal)) {
            charms.golden(player);
        }
    }

    /** Everybody else who plays reads it in the chat. */
    private void tell(Player except, Component words) {
        getServer().getOnlinePlayers().stream()
                .filter(player -> !player.equals(except) && isPlaying(player.getUniqueId()))
                .forEach(player -> cheers.news(player, () -> words));
    }

    /** A click with something else than the rod in the hand, with the right button or with the left one. */
    void click(Player player, int slot, boolean left) {
        Journal journal = journals.get(player.getUniqueId());
        if (journal == null) {
            return;
        }
        if (slot == Hotbar.DOOR) {
            exit(player);
            return;
        }
        if (races.racing(player)) {
            return;
        }
        for (Part part : parts) {
            if (left ? part.hit(player, journal, slot) : part.click(player, journal, slot)) {
                return;
            }
        }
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
        if (angler == null) {
            return;
        }
        guard("wyjście z łowienia", angler::leave);
        Player player = Objects.requireNonNull(getServer().getPlayer(playerId));
        Journal journal = journals.get(playerId);
        Lately last = Optional.ofNullable(lately.remove(playerId)).orElseGet(() -> now(player));
        journal.left = Ports.left(journal, last.x(), last.z(), last.boat(), last.yaw());
        for (Part part : parts) {
            guard("wyjście gracza", () -> part.leave(player));
        }
        journals.remove(playerId);
        if (!rehearsing.remove(playerId)) {
            store.save(playerId, journal);
        }
    }

    @Override
    public Optional<PlayerActivity> activity(UUID playerId) {
        return isPlaying(playerId)
                ? Optional.of(new PlayerActivity(ID, FishingGame.NAME, !UnderConstruction.includes(ID)))
                : Optional.empty();
    }

    @Override
    public FollowResult follow(UUID joinerId, UUID friendId) {
        join(joinerId);
        return isPlaying(joinerId) || arriving.contains(joinerId) ? FollowResult.JOINED : FollowResult.NOT_POSSIBLE;
    }
}
