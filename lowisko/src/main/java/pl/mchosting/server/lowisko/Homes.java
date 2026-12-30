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
import java.util.function.IntFunction;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import pl.mchosting.server.api.FriendService;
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

    /** Houses farther away than this from everybody are left as they are. */
    private static final double SIGHT = 112;

    /** What has to change is worked out for so many plots at once: a whole plot takes a few megabytes. */
    private static final int PLANS = 3;

    /** How much faster one walks in a settlement: it is large, and nobody can fall behind there. */
    private static final double STEP = 0.3;

    /** Ticks a light stands above the house of somebody who came by boat, and how near they have to come. */
    private static final int GUIDE = 20 * 45;

    private static final double FOUND = 12;

    /** How far away the glass of the own aquarium can be clicked. */
    private static final int GLASS = 14;

    /** Ticks after which a way that does not get ready is given up. */
    private static final int LATE = 20 * 20;

    /** Somebody waits until the house they go to is there. */
    private record Arrival(UUID player, Plot plot, int since, Consumer<Player> then) {}

    /** The light above a house that shows its owner the way. */
    private record Guide(Plot plot, int until, Entity light) {}

    /** A plot and who is around; {@code away} is less than 0 if somebody waits to come there. */
    private record Look(Yard yard, double away, List<Player> near) {}

    private final LowiskoPlugin game;
    private final PlotPool pool = new PlotPool();
    private final Map<UUID, Tenant> tenants = new HashMap<>();
    private final Map<Integer, Yard> yards = new HashMap<>();
    private final List<Arrival> arrivals = new ArrayList<>();
    private final Map<UUID, Guide> guides = new HashMap<>();
    private final NamespacedKey step;

    /** Who clicked at glass or a post right now, so that the same click does not throw the line too. */
    private final Map<UUID, Integer> clicked = new HashMap<>();

    /** Who has read how to get back to the port. */
    private final Set<UUID> told = new HashSet<>();

    private World world;
    private int now;

    Homes(LowiskoPlugin game) {
        this.game = game;
        this.step = new NamespacedKey(game, "osada_krok");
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
        tenant.gift = Course.gift(journal);
        tenant.here = true;
        FriendService friends = game.getServer().getServicesManager().load(FriendService.class);
        pool.take(player.getUniqueId(), friends == null ? Set.of() : friends.friends(player.getUniqueId()));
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
            game.journal(player).ifPresent(journal -> Aquarium.earn(journal, seconds(), idle(player)));
            tenant.here = false;
            tenant.left = now;
        }
        arrivals.removeIf(one -> one.player.equals(player.getUniqueId()));
        clicked.remove(player.getUniqueId());
        told.remove(player.getUniqueId());
        found(player.getUniqueId());
        quicker(player, false);
    }

    private static long seconds() {
        return System.currentTimeMillis() / 1000;
    }

    /** Seconds since a player has touched the mouse or a key. */
    private static long idle(Player player) {
        return player.getIdleDuration().toSeconds();
    }

    /** The plot of a player who is in the game or was a moment ago. */
    Optional<Plot> plot(UUID player) {
        return pool.of(player);
    }

    /** Whether a plot belongs to somebody who is in the game or was a moment ago. */
    boolean taken(Plot plot) {
        return pool.owner(plot.number()).isPresent();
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

    /** Whether the house of a player is being built right now. */
    boolean grows(Player player) {
        Tenant tenant = tenants.get(player.getUniqueId());
        return plot(player.getUniqueId())
                .map(plot -> yards.get(plot.number()))
                .filter(yard -> !yard.stands(tenant))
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
        guides.keySet().removeIf(id -> game.getServer().getPlayer(id) == null);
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
        List<Look> looks = new ArrayList<>();
        int plans = PLANS;
        for (Yard yard : yards.values()) {
            List<Player> near = new ArrayList<>();
            double least = Double.MAX_VALUE;
            for (Player player : visitors.getOrDefault(yard.plot.settlement(), List.of())) {
                double away = yard.away(player);
                least = Math.min(least, away);
                if (away < SIGHT) {
                    near.add(player);
                }
            }
            looks.add(new Look(yard, awaited.contains(yard.plot.number()) ? -1 : least, near));
            plans -= yard.planning() ? 1 : 0;
        }
        looks.sort(Comparator.comparingDouble(Look::away));
        int room = ROOM;
        for (Look look : looks) {
            if (look.near.isEmpty() && look.away >= 0 && !look.yard.busy()) {
                look.yard.sleep(now);
                continue;
            }
            boolean planned = look.yard.planning();
            room -= look.yard.tick(now, tenant(look.yard.plot), look.near, Math.max(0, room), plans > 0);
            plans -= !planned && look.yard.planning() ? 1 : 0;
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
        lead(player);
        if ((now + player.getEntityId()) % 20 != 0) {
            return;
        }
        quicker(player, Lagoon.here(player.getX()));
        Aquarium.earn(journal, seconds(), idle(player));
        Tenant tenant = tenants.get(player.getUniqueId());
        if (!Set.copyOf(tenant.relics).equals(journal.hoard.relics)) {
            tenant.relics = List.copyOf(journal.hoard.relics);
        }
        tenant.gift = Course.gift(journal);
        // Whoever still learns hears of the house when its turn comes.
        if (game.lessons().guides(player)
                || game.angler(player).filter(Angler::busy).isPresent()) {
            return;
        }
        Aquarium.news(journal).ifPresent(stage -> {
            boolean first = stage.number() == 1;
            game.cheers()
                    .say(
                            player,
                            first ? "<#ffd36b><b>Kup własny dom!" : "<#ffd36b><b>Dom może urosnąć!",
                            first
                                    ? "<white>Rybki w nim zarabiają: <yellow>/lowisko dom"
                                    : "<white>" + stage.label + ": <yellow>/lowisko dom",
                            80,
                            Cheers.Size.BIG);
        });
    }

    private void quicker(Player player, boolean there) {
        AttributeInstance speed = player.getAttribute(Attribute.MOVEMENT_SPEED);
        if (speed == null || there == (speed.getModifier(step) != null)) {
            return;
        }
        if (there) {
            speed.addTransientModifier(
                    new AttributeModifier(step, STEP, AttributeModifier.Operation.MULTIPLY_SCALAR_1));
        } else {
            speed.removeModifier(step);
        }
    }

    // ---------------------------------------------------------------- on the way

    /** A light above their own house that only this player sees, for who has just come by boat. */
    void guide(Player player) {
        found(player.getUniqueId());
        Plot plot = pool.of(player.getUniqueId()).orElse(null);
        // A lesson leads the way itself, and not always home.
        if (plot == null
                || Lagoon.number(player.getX()) != plot.settlement()
                || game.lessons().guides(player)) {
            return;
        }
        Location at = new Location(world, plot.worldX(0.5, 4.5), Harbour.DECK + 1, plot.worldZ(0.5, 4.5));
        if (world.isChunkLoaded(at.getBlockX() >> 4, at.getBlockZ() >> 4)) {
            Entity light = Marks.column(at, Material.YELLOW_STAINED_GLASS);
            player.showEntity(game, light);
            guides.put(player.getUniqueId(), new Guide(plot, now + GUIDE, light));
        }
    }

    /** Says how far it is, until the player is there or sails away again. */
    private void lead(Player player) {
        Guide guide = guides.get(player.getUniqueId());
        if (guide == null) {
            return;
        }
        double away = guide.plot.away(player.getX(), player.getZ());
        if (away < FOUND
                || now > guide.until
                || guide.light.isDead()
                || !Lagoon.here(player.getX())
                || game.boats().aboard(player)) {
            found(player.getUniqueId());
        } else if (now % 5 == 0 && !game.keepsakes().holds(player)) {
            char arrow = Instruments.arrow(
                    player.getX(),
                    player.getZ(),
                    player.getYaw(),
                    guide.plot.worldX(0.5, 0),
                    guide.plot.worldZ(0.5, 0));
            player.sendActionBar(Texts.text("<#ffd36b>" + arrow + " Twój dom, nr " + guide.plot.label() + " <white>"
                    + Math.round(away) + " m"));
        }
    }

    private void found(UUID player) {
        Guide guide = guides.remove(player);
        if (guide != null) {
            guide.light.remove();
        }
    }

    /** The market of a settlement, with the fountain ahead. */
    private Location market(int settlement) {
        return new Location(world, Lagoon.middle(settlement) + 0.5, Harbour.DECK + 1, Marina.NORTH - 1.5, 180, -6);
    }

    /**
     * Whether a player is out on the sea with fish: those are brought to a fisherman in a boat and in no other way. From an
     * island, where one is too, everybody may go wherever they want.
     */
    boolean laden(Player player) {
        Location at = player.getLocation();
        boolean ashore = Lagoon.here(at.getX())
                || !Sea.open(at.getX(), at.getZ()) && !game.boats().aboard(player);
        return !ashore
                && game.journal(player)
                        .filter(journal -> !journal.net.isEmpty())
                        .isPresent();
    }

    /** Whether a player has to bring their fish to land first; says so. */
    private boolean carries(Player player) {
        if (!laden(player)) {
            return false;
        }
        player.closeInventory();
        player.sendMessage(Texts.text(
                "<yellow>Masz ryby na pokładzie. <white>Najpierw dopłyń na wyspę, potem ta komenda znowu działa."));
        return true;
    }

    /** Brings a player to where everybody meets. */
    void meet(Player player) {
        walk(player, this::market, "Idziemy na rynek...", "Rynek osady");
    }

    /** Brings a player to the cook of the tavern. */
    void dine(Player player) {
        walk(player, settlement -> Innkeeper.guest(world, settlement), "Idziemy do tawerny...", "Tawerna");
    }

    /** Out of the settlement and back to the port, without the boat. */
    void away(Player player) {
        if (Lagoon.here(player.getX()) && !fishes(player)) {
            game.boats().home(player);
        }
    }

    /**
     * Whoever has come on foot does not see the gate they could sail out through, so once they read how to get back. The lessons lead
     * out by themselves.
     */
    private void wayOut(Player player) {
        if (!game.lessons().guides(player) && told.add(player.getUniqueId())) {
            player.sendMessage(Texts.text(
                            "<#8fe9ff>Jesteś w osadzie graczy. <white>Do portu wracasz przez Gospodarza na rynku albo tu: ")
                    .append(Texts.text("<yellow><b>[Wróć do portu]")
                            .clickEvent(ClickEvent.runCommand("/lowisko port"))));
        }
    }

    /** Whether a player has to finish something at sea first; says what it is. */
    private boolean fishes(Player player) {
        if (game.angler(player).filter(Angler::busy).isPresent()) {
            player.sendActionBar(Texts.text("<yellow>Najpierw wyciągnij rybę."));
            return true;
        }
        if (carries(player)) {
            return true;
        }
        if (game.angler(player).filter(Angler::away).isPresent()) {
            // The end of a fight brings them back to where they stood, whatever happens until then.
            player.sendActionBar(Texts.text("<yellow>Chwilka, zaraz odłożysz wędkę."));
            return true;
        }
        return false;
    }

    /** To a place in the settlement where the player is, or else where they live. */
    private void walk(Player player, IntFunction<Location> place, String way, String name) {
        if (game.lessons().stays(player) || fishes(player)) {
            return;
        }
        player.closeInventory();
        int settlement = Lagoon.here(player.getX())
                ? Lagoon.number(player.getX())
                : pool.of(player.getUniqueId()).map(Plot::settlement).orElse(0);
        game.angler(player).ifPresent(Angler::reelIn);
        player.sendActionBar(Texts.text("<#8fe9ff>" + way));
        player.teleportAsync(place.apply(settlement)).thenAccept(there -> {
            if (there) {
                game.cheers().word(player, "", "<#ffd36b>" + name, 40);
                wayOut(player);
            }
        });
    }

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
        if (!game.lessons().stays(player) && !fishes(player)) {
            go(player, host, plot.get(), () -> {});
        }
    }

    /**
     * Brings a player home from wherever they are, also from the sea with their fish, see {@link Keepsakes}.
     *
     * @param leaves is run when they really go: until the house stands much can happen
     */
    void back(Player player, Runnable leaves) {
        pool.of(player.getUniqueId()).ifPresent(plot -> go(player, player.getUniqueId(), plot, leaves));
    }

    /** Puts a player in front of their house at once, for whoever only wants to try something there. */
    void start(Player player) {
        pool.of(player.getUniqueId()).ifPresent(plot -> player.teleport(path(plot, 0)));
    }

    private void go(Player player, UUID host, Plot plot, Runnable leaves) {
        player.closeInventory();
        player.sendActionBar(Texts.text("<#8fe9ff>Płyniemy do osady..."));
        boolean own = host.equals(player.getUniqueId());
        send(player, plot, ready -> {
            if (game.angler(ready)
                            .filter(angler -> angler.busy() || angler.away())
                            .isPresent()
                    || game.boats().fights(ready)) {
                game.boats().tell(ready, "<yellow>Ryba na haczyku! <white>Do osady spróbuj jeszcze raz za chwilę.");
                return;
            }
            leaves.run();
            game.angler(ready).ifPresent(Angler::reelIn);
            game.boats().quit(ready);
            ready.teleport(path(plot, 0));
            ready.playSound(ready, Sound.ENTITY_BOAT_PADDLE_WATER, SoundCategory.PLAYERS, 0.8f, 1);
            Tenant tenant = tenants.get(host);
            if (own && game.lessons().guides(ready)) {
                // The lesson says what comes now.
                ready.sendActionBar(Texts.text(""));
            } else if (own) {
                game.cheers()
                        .word(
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
            wayOut(ready);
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

    @EventHandler(ignoreCancelled = true)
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
        List.copyOf(guides.keySet()).forEach(this::found);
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
                Commands.literal("rynek").executes(context -> {
                    Player player =
                            (Player) Objects.requireNonNull(context.getSource().getExecutor());
                    if (game.isPlaying(player.getUniqueId())) {
                        meet(player);
                    } else {
                        player.sendMessage(Texts.text("<red>Najpierw wejdź na łowisko: <yellow>/lowisko"));
                    }
                    return 1;
                }),
                Commands.literal("port").executes(context -> {
                    Player player =
                            (Player) Objects.requireNonNull(context.getSource().getExecutor());
                    if (!game.isPlaying(player.getUniqueId())) {
                        player.sendMessage(Texts.text("<red>Najpierw wejdź na łowisko: <yellow>/lowisko"));
                    } else if (Lagoon.here(player.getX())) {
                        away(player);
                    } else {
                        player.sendMessage(
                                Texts.text("<yellow>Stąd wracasz łódką. <white>Na wodzie kliknij nią, a po chwili "
                                        + "jeszcze raz: holownik zabierze Cię do portu."));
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
