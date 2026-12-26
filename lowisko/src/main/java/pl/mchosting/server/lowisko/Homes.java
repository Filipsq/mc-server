package pl.mchosting.server.lowisko;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import pl.mchosting.server.api.UnderConstruction;

/**
 * The settlements: who has which {@link Plot} right now, how one gets there and what the fish of everybody earn. Only settlements
 * with somebody in them are looked after; all others are nothing but blocks.
 */
final class Homes implements Part, Listener {

    /** Ticks a house stays after its owner left the game; longer while a guest is there. */
    private static final int STAY = 20 * 180;

    /** Places looked at in one tick for all houses that are put up quickly. */
    private static final int ROOM = 6000;

    /** How far away the glass of the own aquarium can be clicked. */
    private static final int GLASS = 14;

    /** Ticks after which a way that does not get ready is given up. */
    private static final int LATE = 20 * 20;

    /** Somebody waits until the house they go to is there. */
    private record Arrival(UUID player, Plot plot, int since, Consumer<Player> then) {}

    private final LowiskoPlugin game;
    private final PlotPool pool = new PlotPool();
    private final Map<UUID, Tenant> tenants = new HashMap<>();
    private final Map<Integer, Yard> yards = new HashMap<>();
    private final List<Arrival> arrivals = new ArrayList<>();

    /** Who clicked at glass or a post right now, so that the same click does not throw the line too. */
    private final Map<UUID, Integer> clicked = new HashMap<>();

    private World world;
    private int now;

    Homes(LowiskoPlugin game) {
        this.game = game;
    }

    @Override
    public void open(World opened) {
        world = opened;
        // Drawn now, so that the first one who comes does not wait for it.
        game.getServer().getScheduler().runTaskAsynchronously(game, () -> {
            Lagoon.plan();
            House.all();
        });
    }

    // ---------------------------------------------------------------- who lives where

    @Override
    public void join(Player player, Journal journal) {
        Tenant tenant = tenants.computeIfAbsent(
                player.getUniqueId(), id -> new Tenant(id, player.getName(), player.getPlayerProfile(), journal.home));
        tenant.home = journal.home;
        tenant.here = true;
        pool.take(player.getUniqueId());
        long shells = Aquarium.collect(journal, seconds());
        if (shells > 0) {
            game.cheers()
                    .say(
                            player,
                            "<#ffc93c><b>+" + Words.shells(shells),
                            "<white>Twoje rybki zarobiły, kiedy Cię nie było",
                            60,
                            Cheers.Size.SMALL);
            player.sendMessage(Texts.text("<#8fe9ff>Twoje rybki zarobiły <#ffc93c>" + Words.shells(shells)
                    + "</#ffc93c>, kiedy Cię nie było."));
        }
    }

    @Override
    public void leave(Player player) {
        Tenant tenant = tenants.get(player.getUniqueId());
        if (tenant != null) {
            game.journal(player).ifPresent(journal -> Aquarium.earn(journal, seconds()));
            tenant.here = false;
            tenant.left = now;
        }
        arrivals.removeIf(one -> one.player.equals(player.getUniqueId()));
        clicked.remove(player.getUniqueId());
    }

    private static long seconds() {
        return System.currentTimeMillis() / 1000;
    }

    /** The plot of a player who is in the game or was a moment ago. */
    Optional<Plot> plot(UUID player) {
        return pool.of(player);
    }

    /** Everybody with a house to look at. */
    List<Tenant> hosts() {
        return tenants.values().stream().filter(tenant -> tenant.home.stage > 0).toList();
    }

    /** Whether a player is at their own house. */
    boolean athome(Player player) {
        Location at = player.getLocation();
        return plot(player.getUniqueId())
                .filter(plot -> plot.near(at.getX(), at.getZ(), 8))
                .isPresent();
    }

    // ---------------------------------------------------------------- every tick

    @Override
    public void tick() {
        now++;
        if (world == null) {
            return;
        }
        Map<Integer, List<Player>> visitors = new HashMap<>();
        for (Player player : world.getPlayers()) {
            if (Lagoon.here(player.getX())) {
                visitors.computeIfAbsent(Lagoon.number(player.getX()), key -> new ArrayList<>())
                        .add(player);
            }
        }
        for (int settlement : visitors.keySet()) {
            for (int place = 0; place < Plot.PLACES; place++) {
                yard(new Plot(settlement * Plot.PLACES + place));
            }
        }
        look(visitors);
        arrive();
        if (now % 100 == 0) {
            moveOut(visitors);
        }
    }

    private Yard yard(Plot plot) {
        return yards.computeIfAbsent(plot.number(), key -> new Yard(game, world, plot));
    }

    private Tenant tenant(Plot plot) {
        return pool.owner(plot.number()).map(tenants::get).orElse(null);
    }

    /** What somebody waits for comes first, then what is nearest to the players. */
    private void look(Map<Integer, List<Player>> visitors) {
        Set<Integer> awaited = new HashSet<>();
        arrivals.forEach(one -> awaited.add(one.plot.number()));
        List<Yard> all = new ArrayList<>(yards.values());
        all.sort(Comparator.comparingInt(yard -> awaited.contains(yard.plot.number()) ? 0 : 1));
        int room = ROOM;
        for (Yard yard : all) {
            List<Player> near = visitors.getOrDefault(yard.plot.settlement(), List.of());
            if (near.isEmpty() && !awaited.contains(yard.plot.number()) && !yard.busy()) {
                yard.sleep(now);
                continue;
            }
            room -= yard.tick(now, tenant(yard.plot), near, Math.max(0, room));
        }
    }

    private void arrive() {
        for (Iterator<Arrival> each = arrivals.iterator(); each.hasNext(); ) {
            Arrival one = each.next();
            Player player = game.getServer().getPlayer(one.player);
            if (player == null || !game.isPlaying(one.player)) {
                each.remove();
            } else if (yard(one.plot).ready(tenant(one.plot))) {
                each.remove();
                one.then.accept(player);
            } else if (now - one.since > LATE) {
                each.remove();
                player.sendMessage(Texts.text("<yellow>Osada jeszcze nie jest gotowa. Spróbuj za chwilę."));
            }
        }
    }

    /** Plots of those who left a while ago are for others, unless somebody looks at the house right now. */
    private void moveOut(Map<Integer, List<Player>> visitors) {
        for (Tenant tenant : List.copyOf(tenants.values())) {
            Plot plot = pool.of(tenant.id).orElse(null);
            boolean watched = plot != null
                    && (arrivals.stream().anyMatch(one -> one.plot.equals(plot))
                            || visitors.getOrDefault(plot.settlement(), List.of()).stream()
                                    .anyMatch(player -> plot.near(player.getX(), player.getZ(), 12)));
            if (!tenant.here && now - tenant.left > STAY && !watched) {
                pool.release(tenant.id);
                tenants.remove(tenant.id);
            }
        }
    }

    @Override
    public void tick(Player player, Journal journal) {
        if ((now + player.getEntityId()) % 20 != 0) {
            return;
        }
        Aquarium.earn(journal, seconds());
        Tenant tenant = tenants.get(player.getUniqueId());
        if (!Set.copyOf(tenant.relics).equals(journal.hoard.relics)) {
            tenant.relics = List.copyOf(journal.hoard.relics);
        }
        if (game.angler(player).filter(Angler::busy).isPresent()) {
            return;
        }
        Aquarium.news(journal).ifPresent(stage -> {
            boolean first = stage.number() == 1;
            game.cheers()
                    .say(
                            player,
                            first ? "<#ffd36b><b>Stać Cię na własny dom!" : "<#ffd36b><b>Dom może urosnąć!",
                            first
                                    ? "<white>Rybki będą w nim zarabiać. Wpisz <yellow>/lowisko dom"
                                    : "<white>" + stage.label + ": <yellow>/lowisko dom",
                            80,
                            Cheers.Size.BIG);
        });
    }

    // ---------------------------------------------------------------- on the way

    /** In front of a house, looking at it; {@code aside} is a block to the left or right. */
    Location path(Plot plot, int aside) {
        return new Location(
                world,
                plot.worldX(0.5 + aside, -4.5),
                Harbour.DECK + 1,
                plot.worldZ(0.5 + aside, -4.5),
                plot.yaw(0),
                -8);
    }

    /** Brings a player to a house as soon as it stands. */
    void send(Player player, Plot plot, Consumer<Player> then) {
        arrivals.removeIf(one -> one.player.equals(player.getUniqueId()));
        yard(plot).expect(now);
        arrivals.add(new Arrival(player.getUniqueId(), plot, now, then));
    }

    /** The player goes to a house on foot. */
    void visit(Player player, UUID host) {
        Optional<Plot> plot = pool.of(host);
        if (plot.isEmpty()) {
            player.sendMessage(Texts.text("<yellow>Tego gracza nie ma już w osadzie."));
            return;
        }
        if (game.angler(player).filter(Angler::busy).isPresent()) {
            player.sendActionBar(Texts.text("<yellow>Najpierw wyciągnij rybę."));
            return;
        }
        player.closeInventory();
        player.sendActionBar(Texts.text("<#8fe9ff>Płyniemy do osady..."));
        boolean own = host.equals(player.getUniqueId());
        send(player, plot.get(), ready -> {
            if (game.angler(ready).filter(Angler::busy).isPresent()) {
                return;
            }
            game.angler(ready).ifPresent(Angler::reelIn);
            ready.teleport(path(plot.get(), 0));
            ready.playSound(ready, Sound.ENTITY_BOAT_PADDLE_WATER, SoundCategory.PLAYERS, 0.8f, 1);
            Tenant tenant = tenants.get(host);
            if (own) {
                Texts.title(
                        ready,
                        "",
                        tenant.home.stage == 0
                                ? "<white>Twoja działka. <yellow>Kliknij tabliczkę"
                                : "<white>Kliknij szybę: <#8fe9ff>akwarium",
                        60);
            } else {
                ready.sendActionBar(
                        Texts.text("<white>Dom gracza <#ffd36b><nick>", Placeholder.unparsed("nick", tenant.name)));
            }
        });
    }

    /** Buys the next stage; the house grows at once if its owner stands in front of it. */
    void build(Player player, Journal journal) {
        Stage next = journal.home.next().orElse(null);
        if (next == null || Aquarium.build(journal) != Shop.Answer.DONE) {
            return;
        }
        game.save(player);
        Tenant tenant = tenants.get(player.getUniqueId());
        boolean watching = athome(player);
        tenant.building = watching;
        game.cheers()
                .say(
                        player,
                        "<#ffd36b><b>" + next.label,
                        watching ? "<white>Patrz, jak rośnie!" : "<white>Twój dom już rośnie w osadzie",
                        60,
                        Cheers.Size.BIG);
    }

    /** Opens the window of the house. */
    void window(Player player) {
        if (game.angler(player).filter(Angler::busy).isEmpty()) {
            game.journal(player).ifPresent(journal -> new HomeWindow(game, player, journal).open());
        }
    }

    // ---------------------------------------------------------------- clicks

    @EventHandler
    void onSign(PlayerInteractEntityEvent event) {
        Player player = event.getPlayer();
        Optional<Yard> post = yards.values().stream()
                .filter(yard -> yard.isSign(event.getRightClicked()))
                .findFirst();
        if (post.isEmpty() || !game.isPlaying(player.getUniqueId())) {
            return;
        }
        event.setCancelled(true);
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        clicked.put(player.getUniqueId(), now);
        if (pool.owner(post.get().plot.number())
                .filter(player.getUniqueId()::equals)
                .isPresent()) {
            window(player);
        } else {
            new VisitWindow(game, player, game.journal(player).orElseThrow(), 0).open();
        }
    }

    /** A click at the glass of the own aquarium opens it instead of throwing the line at it. */
    @EventHandler(priority = EventPriority.LOW)
    void onGlass(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (event.getAction() == Action.PHYSICAL
                || !game.isPlaying(player.getUniqueId())
                || !Lagoon.here(player.getX())) {
            return;
        }
        if (now - clicked.getOrDefault(player.getUniqueId(), -100) <= 2) {
            event.setCancelled(true);
            return;
        }
        if (!event.getAction().isRightClick()
                || player.getInventory().getHeldItemSlot() != Hotbar.ROD
                || !athome(player)
                || game.angler(player).filter(Angler::busy).isPresent()) {
            return;
        }
        // Also from the path in front of the house, where the glass is out of the reach of the hand.
        Block seen = player.getTargetBlockExact(GLASS);
        if (seen == null || seen.getType() != Material.BARRIER) {
            return;
        }
        clicked.put(player.getUniqueId(), now);
        event.setCancelled(true);
        game.journal(player).ifPresent(journal -> new TankWindow(game, player, journal, 0, 0).open());
    }

    @Override
    public void close() {
        yards.values().forEach(Yard::close);
        yards.clear();
    }

    // ---------------------------------------------------------------- commands

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> commands() {
        return List.of(
                Commands.literal("dom").executes(context -> {
                    Player player =
                            (Player) Objects.requireNonNull(context.getSource().getExecutor());
                    if (!game.isPlaying(player.getUniqueId())) {
                        player.sendMessage(Texts.text("<red>Najpierw wejdź na łowisko: <yellow>/lowisko"));
                    } else if (athome(player)) {
                        window(player);
                    } else {
                        visit(player, player.getUniqueId());
                    }
                    return 1;
                }),
                Commands.literal("odwiedz").executes(context -> {
                    Player player =
                            (Player) Objects.requireNonNull(context.getSource().getExecutor());
                    game.journal(player)
                            .ifPresentOrElse(
                                    journal -> new VisitWindow(game, player, journal, 0).open(),
                                    () -> player.sendMessage(
                                            Texts.text("<red>Najpierw wejdź na łowisko: <yellow>/lowisko")));
                    return 1;
                }),
                Commands.literal("etap")
                        .requires(source -> source.getSender().hasPermission(UnderConstruction.ENTER))
                        .then(Commands.argument("etap", IntegerArgumentType.integer(0, Stage.MOST))
                                .executes(context -> {
                                    Player player = (Player) Objects.requireNonNull(
                                            context.getSource().getExecutor());
                                    int stage = IntegerArgumentType.getInteger(context, "etap");
                                    game.journal(player).ifPresent(journal -> trial(player, journal, stage));
                                    return 1;
                                })));
    }

    /** Any stage at once, to look at it; fish that no longer fit go back to the net. */
    private void trial(Player player, Journal journal, int stage) {
        journal.home.stage = stage;
        journal.home.told = stage;
        while (journal.home.fish.size() > journal.home.room()) {
            journal.net.add(journal.home.fish.removeLast());
        }
        tenants.get(player.getUniqueId()).building = athome(player);
        player.sendMessage(Texts.text("<green>Etap domu: <white>" + stage));
    }
}
