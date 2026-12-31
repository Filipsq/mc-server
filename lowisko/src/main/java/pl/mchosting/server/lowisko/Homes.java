package pl.mchosting.server.lowisko;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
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
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.Block;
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
 * The settlements: who has which {@link Plot}, how one gets there and what the fish of everybody earn. A house stands also while its
 * owner is away; one without a house has a plot only while they play. Only settlements with somebody in them are looked after; all
 * others are nothing but blocks.
 */
final class Homes implements Part, Listener {

    /** Ticks a plot without a house waits after its player left the game. */
    private static final int STAY = 20 * 180;

    /** Ticks between two moves of the same house: every one means twenty thousand blocks at two places. */
    private static final int REST = 20 * 60 * 10;

    /** Ticks between two looks at whose houses make room for others. */
    private static final int LAPSE = 20 * 3600;

    /** Journals of owners who are away that are read at once after the start. */
    private static final int READS = 3;

    /** What the game calls the picture of a head. */
    private static final String FACE = "textures";

    /** Places looked at in one tick for all houses that are put up quickly. */
    private static final int ROOM = 6000;

    /** Seconds after which nobody comes any more for what the fish have earned: the tickets are for those who are there. */
    private static final long TILL = 45;

    /** Houses farther away than this from everybody are left as they are. */
    private static final double SIGHT = 112;

    /** What has to change is worked out for so many plots at once: a whole plot takes a few megabytes. */
    private static final int PLANS = 3;

    /** So far from the edge of a plot its visitors arrive, on the street. */
    private static final double BEFORE = -6.5;

    /** How much faster one walks in a settlement: it is large, and nobody can fall behind there. */
    private static final double STEP = 0.3;

    /** Ticks after which a way that does not get ready is given up. */
    private static final int LATE = 20 * 20;

    /** Somebody waits until the house they go to is there. */
    private record Arrival(UUID player, Plot plot, int since, Consumer<Player> then) {}

    /** A plot and who is around; {@code away} is less than 0 if somebody waits to come there. */
    private record Look(Yard yard, double away, List<Player> near) {}

    private final LowiskoPlugin game;
    private final PlotPool pool = new PlotPool();
    private final PlotBook book;
    private final Map<UUID, Tenant> tenants = new HashMap<>();

    /** Owners who are away and whose houses nobody knows yet: what stands on their plots is left alone until then. */
    private final Deque<UUID> unread = new ArrayDeque<>();

    private int reading;

    /** When somebody has moved the last time. */
    private final Map<UUID, Integer> moved = new HashMap<>();

    private final Map<Integer, Yard> yards = new HashMap<>();
    private final List<Arrival> arrivals = new ArrayList<>();
    private final NamespacedKey step;

    /** Who clicked at glass or a post right now, so that the same click does not throw the line too. */
    private final Map<UUID, Integer> clicked = new HashMap<>();

    /** Who has read how to get back to the port. */
    private final Set<UUID> told = new HashSet<>();

    /** From which island somebody has come to a settlement: that is where they go back to. */
    private final Map<UUID, Island> came = new HashMap<>();

    private World world;
    private int now;

    Homes(LowiskoPlugin game) {
        this.game = game;
        this.book = new PlotBook(game, pool);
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
        book.open(this::known);
    }

    /** From now on it is known which plots belong to whom. */
    private void known() {
        lapse();
        for (Player player : game.getServer().getOnlinePlayers()) {
            game.journal(player).ifPresent(journal -> settle(player, journal));
        }
        pool.deeds().stream()
                .map(PlotPool.Deed::owner)
                .filter(id -> !tenants.containsKey(id))
                .forEach(unread::add);
    }

    /** Reads what the houses look like whose owners are away, a few at a time. */
    private void read() {
        while (reading < READS && !unread.isEmpty()) {
            UUID owner = unread.removeFirst();
            reading++;
            game.journals().read(owner, journal -> {
                reading--;
                journal.ifPresent(own -> absent(owner, own));
            });
        }
    }

    /** The house of somebody who is away, as it is in their journal. */
    private void absent(UUID owner, Journal journal) {
        Tenant tenant = tenants.get(owner);
        if (tenant != null && tenant.here) {
            return;
        }
        PlotPool.Deed deed = pool.deed(owner).orElse(null);
        if (deed == null) {
            return;
        }
        if (journal.home.stage == 0) {
            // Whatever happened to it: a plot without a house belongs to nobody who is away.
            pool.lend(owner);
            pool.release(owner);
            tenants.remove(owner);
            book.save();
            return;
        }
        if (tenant == null) {
            PlayerProfile face = game.getServer().createProfile(owner, deed.name());
            if (!deed.face().isEmpty()) {
                face.setProperty(new ProfileProperty(FACE, deed.face()));
            }
            tenant = new Tenant(owner, deed.name(), face, journal.home);
            tenants.put(owner, tenant);
        }
        tenant.home = journal.home;
        tenant.relics = List.copyOf(journal.hoard.relics);
    }

    /** Houses nobody has come back to for a month make room for others. */
    private void lapse() {
        pool.lapse(seconds(), id -> game.isPlaying(id)).forEach(tenants::remove);
        book.save();
    }

    // ---------------------------------------------------------------- who lives where

    @Override
    public void join(Player player, Journal journal) {
        Tenant tenant = tenants.computeIfAbsent(
                player.getUniqueId(), id -> new Tenant(id, player.getName(), player.getPlayerProfile(), journal.home));
        tenant.home = journal.home;
        tenant.face = player.getPlayerProfile();
        tenant.gift = Course.gift(journal);
        tenant.here = true;
        settle(player, journal);
        long shells = Aquarium.collect(journal, seconds());
        if (shells > 0) {
            game.cheers()
                    .say(
                            player,
                            "<#ffc93c><b>+" + Words.shells(shells),
                            "<white>Za bilety do Twojego akwarium",
                            60,
                            Cheers.Size.SMALL);
            player.sendMessage(Texts.text("<#8fe9ff>Goście zapłacili <#ffc93c>" + Words.shells(shells)
                    + "</#ffc93c> za bilety do Twojego akwarium, kiedy Cię nie było."));
        }
    }

    /** Finds a plot for a player who has none, and writes down whose it is: one with a house stays theirs when they leave. */
    private void settle(Player player, Journal journal) {
        UUID id = player.getUniqueId();
        Home home = journal.home;
        if (book.ready() && home.stage > 0 && home.plot >= 0 && !pool.owns(id) && !game.rehearses(player)) {
            // The house stood somewhere before; only after a long time there may be another one.
            if (!pool.move(id, home.plot)) {
                Plot plot = take(id);
                player.sendMessage(Texts.text("<yellow>Długo Cię nie było i na dawnej działce stoi już inny dom. "
                        + "<white>Twój stoi teraz na działce nr <#ffd36b>" + plot.label() + "</#ffd36b>."));
            }
        }
        take(id);
        if (!book.ready() || game.rehearses(player)) {
            // Whoever only tries the lessons keeps what they have.
            return;
        }
        if (home.stage > 0) {
            pool.keep(id, player.getName(), seconds(), face(player));
            home.plot = pool.of(id).orElseThrow().number();
        } else {
            pool.lend(id);
        }
        book.save();
    }

    private Plot take(UUID player) {
        return pool.take(player, friends(player));
    }

    private Set<UUID> friends(UUID player) {
        FriendService service = game.getServer().getServicesManager().load(FriendService.class);
        return service == null ? Set.of() : service.friends(player);
    }

    Set<UUID> friends(Player player) {
        return friends(player.getUniqueId());
    }

    /** The picture of a head as the game writes it. */
    private static String face(Player player) {
        return player.getPlayerProfile().getProperties().stream()
                .filter(property -> property.getName().equals(FACE))
                .map(ProfileProperty::getValue)
                .findFirst()
                .orElse("");
    }

    @Override
    public void leave(Player player) {
        Tenant tenant = tenants.get(player.getUniqueId());
        if (tenant != null) {
            tenant.here = false;
            tenant.left = now;
            game.journal(player).ifPresent(journal -> {
                Aquarium.earn(journal, seconds(), idle(player));
                settle(player, journal);
            });
            if (game.rehearses(player) && pool.owns(tenant.id)) {
                // Their own house comes back, and not the one of the lessons.
                unread.add(tenant.id);
            }
        }
        arrivals.removeIf(one -> one.player.equals(player.getUniqueId()));
        clicked.remove(player.getUniqueId());
        told.remove(player.getUniqueId());
        came.remove(player.getUniqueId());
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

    /** The plot of a player whose house stands there; nothing for one who has not built any yet. */
    Optional<Plot> house(UUID player) {
        return Optional.ofNullable(tenants.get(player))
                .filter(tenant -> tenant.home.stage > 0)
                .flatMap(tenant -> pool.of(player));
    }

    /** The jetty behind the nearest house for whoever has fallen off it: only from there a way leads on to the street. */
    Optional<Isle.Dock> jetty(double x, double z) {
        int settlement = Lagoon.number(x);
        return Marina.BERTHS.stream()
                .filter(Marina::behind)
                .filter(berth -> Optional.ofNullable(tenant(new Plot(settlement * Plot.PLACES + berth.number())))
                        .filter(tenant -> tenant.home.stage > 0)
                        .isPresent())
                .map(berth -> Marina.dock(settlement, berth))
                .min(Comparator.comparingDouble(jetty -> Ports.away(jetty, x, z)));
    }

    /** Whether the boat of a player waits behind their house: they are in the settlement where they live. */
    boolean waits(Player player) {
        return house(player.getUniqueId())
                .filter(plot -> plot.settlement() == Lagoon.number(player.getX()))
                .isPresent();
    }

    /** Whether a plot belongs to somebody who is in the game or was a moment ago. */
    boolean taken(Plot plot) {
        return Optional.ofNullable(tenant(plot))
                .filter(tenant -> tenant.here || now - tenant.left < STAY)
                .isPresent();
    }

    /** Everybody with a house to look at, also those who are away. */
    List<Tenant> hosts() {
        return tenants.values().stream().filter(tenant -> tenant.home.stage > 0).toList();
    }

    /** The plots of a settlement nobody has. */
    List<Plot> free(int settlement) {
        return pool.free(settlement).toList();
    }

    /** Who has a plot; nothing for a free one. */
    Optional<Tenant> on(Plot plot) {
        return Optional.ofNullable(tenant(plot));
    }

    /** The aquariums of a settlement that have fish in them and can be looked at. */
    List<Sightseers.Sight> sights(int settlement) {
        List<Sightseers.Sight> sights = new ArrayList<>();
        for (int place = 0; place < Plot.PLACES; place++) {
            Plot plot = new Plot(settlement * Plot.PLACES + place);
            Tenant host = tenant(plot);
            if (host != null
                    && host.home.stage > 0
                    && !host.home.fish.isEmpty()
                    && yard(plot).open(host)) {
                sights.add(new Sightseers.Sight(plot, host.home.stage, Aquarium.rate(host.home)));
            }
        }
        return sights;
    }

    /** What the fish of a house have earned since the last time somebody asked. */
    long ticket(Plot plot) {
        Tenant host = tenant(plot);
        if (host == null || !host.here) {
            return 0;
        }
        long shells = host.till;
        host.till = 0;
        return shells;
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
        read();
        look(visitors);
        arrive();
        if (now % 100 == 0) {
            moveOut(visitors);
        }
        if (now % LAPSE == 0) {
            lapse();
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
            if (tenant(look.yard.plot) == null
                    && pool.owner(look.yard.plot.number()).isPresent()) {
                continue; // a house stands there, but its journal is not read yet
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
                game.portals().lift(player);
                player.sendMessage(Texts.text("<yellow>Osada jeszcze nie jest gotowa. Spróbuj za chwilę."));
            }
        }
    }

    /** Plots without a house are for others a while after their player left, unless somebody stands there right now. */
    private void moveOut(Map<Integer, List<Player>> visitors) {
        for (Tenant tenant : List.copyOf(tenants.values())) {
            if (pool.owns(tenant.id)) {
                continue;
            }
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
        quicker(player, Lagoon.here(player.getX()));
        long earned = Aquarium.earn(journal, seconds(), idle(player));
        Tenant tenant = tenants.get(player.getUniqueId());
        tenant.till = Math.min(tenant.till + earned, 1 + Aquarium.rate(journal.home) * TILL / 1000);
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

    /**
     * Out of the settlement and back to the island the player has come from, without the boat.
     *
     * @return whether they go
     */
    boolean away(Player player) {
        if (!Lagoon.here(player.getX()) || fishes(player)) {
            return false;
        }
        game.boats().back(player, from(player));
        return true;
    }

    /** The island a player goes back to from a settlement. */
    Island from(Player player) {
        return came.getOrDefault(player.getUniqueId(), Island.PORT);
    }

    /**
     * Through a portal home; whoever has no house yet comes to the plot that waits for them.
     *
     * @return whether they go
     */
    boolean enter(Player player) {
        UUID id = player.getUniqueId();
        Optional<Plot> plot = pool.of(id);
        if (plot.isEmpty() || game.lessons().stays(player) || fishes(player)) {
            return false;
        }
        go(player, id, plot.get(), () -> {});
        return true;
    }

    /** Remembers where somebody comes from who goes to a settlement now. */
    private void remember(Player player) {
        Location at = player.getLocation();
        if (!Lagoon.here(at.getX())) {
            came.put(player.getUniqueId(), Ports.beside(at.getX(), at.getZ()).orElse(Island.PORT));
        }
    }

    /** Once everybody reads how to get back. The lessons lead out by themselves. */
    private void wayOut(Player player) {
        if (!game.lessons().guides(player) && told.add(player.getUniqueId())) {
            player.sendMessage(
                    Texts.text("<#8fe9ff>Jesteś w osadzie graczy. <white>Na morze wypływasz łódką spod domu, "
                                    + "a do portu prowadzi portal na rynku. Możesz też kliknąć tu: ")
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
        remember(player);
        player.teleportAsync(place.apply(settlement)).thenAccept(there -> {
            if (there) {
                rod(player);
                game.portals().through(player, "<#ffd36b>" + name, 40);
                wayOut(player);
            }
        });
    }

    /** Whether the click of a player is for the way home or the bell they hold: those do what is written on them wherever one looks. */
    private boolean keepsake(Player player) {
        return game.journal(player)
                .flatMap(journal -> Keepsake.in(journal, player.getInventory().getHeldItemSlot()))
                .isPresent();
    }

    /** Whoever chose the way in the window of the house still holds the house, and it would take the click for a sign or a seller there. */
    private void rod(Player player) {
        if (keepsake(player)) {
            player.getInventory().setHeldItemSlot(Hotbar.ROD);
        }
    }

    /**
     * On the street in front of a house, looking at it; {@code aside} is a block to the left or right. From here the whole sign of the
     * house can be read, and it can already be clicked.
     */
    Location path(Plot plot, int aside) {
        return new Location(
                world,
                plot.worldX(0.5 + aside, BEFORE),
                Harbour.DECK + 1,
                plot.worldZ(0.5 + aside, BEFORE),
                plot.yaw(0),
                -5);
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
            go(player, host, plot.get(), () -> rod(player));
        }
    }

    /** The player goes to look at a free plot. */
    void view(Player player, Plot plot) {
        if (!game.lessons().stays(player) && !fishes(player)) {
            go(player, null, plot, () -> rod(player));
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

    /** @param host whose house it is, or null for a plot nobody has */
    private void go(Player player, UUID host, Plot plot, Runnable leaves) {
        player.closeInventory();
        player.sendActionBar(Texts.text("<#8fe9ff>Idziemy do osady..."));
        boolean own = player.getUniqueId().equals(host);
        send(player, plot, ready -> {
            if (game.angler(ready)
                            .filter(angler -> angler.busy() || angler.away())
                            .isPresent()
                    || game.boats().fights(ready)) {
                game.portals().lift(ready);
                game.boats().tell(ready, "<yellow>Ryba na haczyku! <white>Do osady spróbuj jeszcze raz za chwilę.");
                return;
            }
            leaves.run();
            remember(ready);
            game.angler(ready).ifPresent(Angler::reelIn);
            game.boats().quit(ready);
            ready.teleport(path(plot, 0));
            ready.playSound(ready, Sound.ENTITY_BOAT_PADDLE_WATER, SoundCategory.PLAYERS, 0.8f, 1);
            Tenant tenant = tenants.get(host);
            // The lesson says what comes now.
            boolean led = own && game.lessons().guides(ready);
            ready.sendActionBar(Texts.text(""));
            if (tenant != null && !own) {
                game.portals().through(ready, "", 0);
                ready.sendActionBar(
                        Texts.text("<white>Dom gracza <#ffd36b><nick>", Placeholder.unparsed("nick", tenant.name)));
            } else if (led) {
                game.portals().through(ready, "", 0);
            } else if (tenant == null) {
                game.portals().through(ready, "<white>Działka nr " + plot.label() + ". <yellow>Kliknij tabliczkę", 60);
            } else {
                game.portals()
                        .through(
                                ready,
                                tenant.home.stage == 0
                                        ? "<white>Twoja działka. <yellow>Kliknij tabliczkę"
                                        : "<white>Kliknij szybę: <#8fe9ff>akwarium",
                                60);
            }
            wayOut(ready);
        });
    }

    /** Seconds until a house can move again. */
    int rests(Player player) {
        Integer last = moved.get(player.getUniqueId());
        return last == null ? 0 : Math.max(0, (last + REST - now + 19) / 20);
    }

    /**
     * A player stands in front of a free plot and wants to live there. A house they have comes along and grows here before their eyes;
     * the first one is bought right here.
     */
    void choose(Player player, Journal journal, Plot plot) {
        UUID id = player.getUniqueId();
        if (game.rehearses(player) && pool.owns(id)) {
            player.sendMessage(
                    Texts.text("<yellow>To tylko próba samouczka. <white>Twój prawdziwy dom zostaje tam, gdzie stoi."));
            return;
        }
        if (!pool.move(id, plot.number())) {
            player.sendMessage(
                    Texts.text("<yellow>Ktoś był szybszy i ta działka jest już zajęta. <white>Wybierz inną."));
            return;
        }
        if (journal.home.stage == 0) {
            build(player, journal);
            return;
        }
        game.boats().moved(player);
        moved.put(id, now);
        settle(player, journal);
        game.save(player);
        tenants.get(id).building = true;
        game.cheers()
                .say(player, "<#ffd36b><b>Nowe miejsce!", "<white>Patrz, jak rośnie tu Twój dom", 60, Cheers.Size.BIG);
    }

    /** Buys the next stage; the house grows at once if its owner stands in front of it. */
    void build(Player player, Journal journal) {
        Stage next = journal.home.next().orElse(null);
        if (next == null || Aquarium.build(journal) != Shop.Answer.DONE) {
            return;
        }
        settle(player, journal);
        game.save(player);
        if (next.number() == 1) {
            game.boats().moved(player);
        }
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
        Journal journal = game.journal(player).orElseThrow();
        Plot plot = post.get().plot;
        Optional<UUID> owner = pool.owner(plot.number());
        if (owner.isEmpty()) {
            if (game.angler(player).filter(Angler::busy).isEmpty()) {
                new PlotWindow(game, player, journal, plot).open();
            }
        } else if (owner.get().equals(player.getUniqueId())) {
            window(player);
        } else {
            new VisitWindow(game, player, journal, 0).open();
        }
    }

    /** A click at an aquarium opens it instead of throwing the line at it; whoever lives elsewhere may only look. */
    @EventHandler(priority = EventPriority.LOW)
    void onGlass(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (event.getAction() == Action.PHYSICAL
                || !game.isPlaying(player.getUniqueId())
                || !Lagoon.here(player.getX())) {
            return;
        }
        if (clicked(player)) {
            event.setCancelled(true);
            return;
        }
        int slot = player.getInventory().getHeldItemSlot();
        if (!event.getAction().isRightClick()
                || keepsake(player)
                || Hotbar.leaves(slot)
                || player.isInsideVehicle()
                || game.angler(player).filter(Angler::busy).isPresent()) {
            return;
        }
        // Also from the path in front of the house, where the glass is out of the reach of the hand.
        Block seen = player.getTargetBlockExact(Knock.SIGHT);
        Plot plot = seen == null ? null : Plot.at(seen.getX(), seen.getZ()).orElse(null);
        Tenant host = plot == null ? null : tenant(plot);
        int stage = plot == null || !yards.containsKey(plot.number())
                ? 0
                : yards.get(plot.number()).standing();
        if (host == null || stage < 1 || stage > Stage.MOST) {
            return;
        }
        House house = House.of(stage);
        Harbour.Spot at = plot.spot(seen.getX(), seen.getY(), seen.getZ());
        Location from = player.getLocation();
        boolean own = host.id.equals(player.getUniqueId());
        // A map or a boat in the hand does something by itself wherever nobody looks at fish.
        boolean idle = slot == Hotbar.ROD
                || slot == Hotbar.BAIT
                || player.getInventory().getItemInMainHand().isEmpty();
        double z = plot.spot(from.getBlockX(), 0, from.getBlockZ()).z() + 0.5;
        if (!Knock.aquarium(house, at) && !(own && idle && Knock.front(house, at, z))) {
            return;
        }
        clicked.put(player.getUniqueId(), now);
        event.setCancelled(true);
        game.journal(player)
                .ifPresent(journal -> (own
                                ? new TankWindow(game, player, journal, 0, 0)
                                : new GuestWindow(game, player, journal, host))
                        .open());
    }

    /** The click of this moment is for somebody else and not for what the player holds. */
    void meant(Player player) {
        clicked.put(player.getUniqueId(), now);
    }

    /** Whether the click of this moment was for a house or somebody there and not for what the player holds. */
    boolean clicked(Player player) {
        return now - clicked.getOrDefault(player.getUniqueId(), -100) <= 2;
    }

    @Override
    public void close() {
        book.close();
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
        settle(player, journal);
        tenants.get(player.getUniqueId()).building = athome(player);
        player.sendMessage(Texts.text("<green>Etap domu: <white>" + stage));
    }
}
