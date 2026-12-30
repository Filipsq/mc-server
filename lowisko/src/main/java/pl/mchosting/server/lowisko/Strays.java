package pl.mchosting.server.lowisko;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.random.RandomGenerator;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.util.Vector;
import pl.mchosting.server.api.UnderConstruction;

/**
 * The animals that wait for a fish, see {@link Stray}: when and where they turn up, who hears of them, who looks at them, and
 * how they come along.
 */
final class Strays implements Part, Listener {

    /** Seconds from one animal of an island to the next. */
    private static final int EARLIEST = 4 * 60;

    private static final int LATEST = 12 * 60;

    /** Seconds until one comes at the earliest and at the latest when an island was empty for a while. */
    private static final int SOON = 40;

    private static final int LATER = 150;

    /** An animal does not turn up so near to somebody, in blocks. */
    private static final double BESIDE = 14;

    /** From so far away one is shown. */
    private static final double SEEN = 72;

    private static final double SEEN_AT_SEA = 170;

    /** From so far away a player can point at one. */
    private static final double POINTS = 26;

    private static final double POINTS_AT_SEA = 38;

    /** From so far away they can throw it a fish. */
    private static final double FEEDS = 8;

    private static final double FEEDS_AT_SEA = 16;

    /** Ticks that its cloud stays open when nobody points at it any more. */
    private static final int LINGERS = 14;

    /** Seconds before the end when those who fish for it are warned. */
    private static final int[] WARNS = {120};

    /** After one that nobody has found the next one of the sea comes after so many seconds at the latest. */
    private static final int AGAIN = 10 * 60;

    /** One that is here now. */
    private static final class One {
        private final Stray stray;

        /** Where it sits; null for one that drifts. */
        private final Island island;

        /** The captain it has come for; null on an island. */
        private final UUID captain;

        private final Set<UUID> told = new HashSet<>();
        private final Map<UUID, Integer> warned = new HashMap<>();

        /** Null while nobody is near. */
        private StrayShow show;

        private One(Stray stray, Island island, UUID captain) {
            this.stray = stray;
            this.island = island;
            this.captain = captain;
        }

        private double away(Player player) {
            return Math.hypot(player.getX() - stray.x, player.getZ() - stray.z);
        }
    }

    /** What is known about an island without an animal. */
    private static final class Nest {
        private Haunt last;
        private int next;
        private boolean visited;
    }

    /** What a player looks at. */
    private static final class Gaze {
        private One one;
        private Bubble bubble;
        private Location head;
        private int last;
    }

    private final LowiskoPlugin game;
    private final RandomGenerator random = RandomGenerator.getDefault();
    private final List<One> all = new ArrayList<>();
    private final Map<Island, Nest> nests = new EnumMap<>(Island.class);
    private final Map<UUID, Gaze> gazes = new HashMap<>();
    private final List<Treat> treats = new ArrayList<>();

    /** What is left of those who have gone along with somebody: a float that sinks. */
    private final List<StrayShow> empty = new ArrayList<>();

    private World world;
    private int ticks;

    Strays(LowiskoPlugin game) {
        this.game = game;
        for (Island island : Island.values()) {
            nests.put(island, new Nest());
        }
    }

    @Override
    public void open(World opened) {
        world = opened;
    }

    private int now() {
        return ticks / 20;
    }

    // ---------------------------------------------------------------- they come and go

    @Override
    public void tick() {
        ticks++;
        if (world == null) {
            return;
        }
        treats.removeIf(treat -> !treat.tick());
        empty.removeIf(show -> !show.tick(List.of(), player -> false));
        List<Player> players = world.getPlayers();
        if (ticks % 20 == 0) {
            for (One one : List.copyOf(all)) {
                if (one.stray.over(now())) {
                    goes(one);
                } else {
                    show(one, players);
                }
            }
            nests.forEach((island, nest) -> visit(island, nest, players));
        }
        for (One one : all) {
            if (one.show != null) {
                one.show.tick(
                        players.stream()
                                .filter(player -> !one.stray.fed(player.getUniqueId()))
                                .toList(),
                        player -> reads(player, one));
            }
        }
    }

    /** Whether a player sees its cloud just now. */
    private boolean reads(Player player, One one) {
        Gaze gaze = gazes.get(player.getUniqueId());
        return gaze != null && gaze.one == one && gaze.bubble != null;
    }

    /** Shows it while somebody is near; the game forgets it together with the land around. */
    private void show(One one, List<Player> players) {
        double seen = one.stray.animal.rare() ? SEEN_AT_SEA : SEEN;
        List<Player> near = players.stream()
                .filter(player -> one.away(player) < (one.show == null ? seen : seen + 10))
                .toList();
        if (one.show != null && (near.isEmpty() || !one.show.whole())) {
            one.show.remove();
            one.show = null;
        }
        if (one.show == null
                && !near.isEmpty()
                && world.isChunkLoaded((int) Math.floor(one.stray.x) >> 4, (int) Math.floor(one.stray.z) >> 4)) {
            one.show = new StrayShow(game, world, one.stray);
            players.stream()
                    .filter(player -> one.stray.fed(player.getUniqueId()))
                    .forEach(one.show::hide);
        }
    }

    /** Whether a player is on an island or in its waters. */
    private static boolean at(Player player, Island island) {
        return !Lagoon.here(player.getX())
                && !Sea.open(player.getX(), player.getZ())
                && Sea.zone(player.getX(), player.getZ()) == island;
    }

    private void visit(Island island, Nest nest, List<Player> players) {
        List<Player> guests =
                players.stream().filter(player -> at(player, island)).toList();
        if (guests.isEmpty()) {
            nest.visited = false;
            return;
        }
        if (!nest.visited) {
            nest.visited = true;
            nest.next = Math.max(nest.next, now() + random.nextInt(SOON, LATER));
        }
        Optional<One> there = all.stream().filter(one -> one.island == island).findFirst();
        if (there.isPresent()) {
            // Everybody here has fed it: it does not wait for nobody.
            if (guests.stream().allMatch(player -> there.get().stray.fed(player.getUniqueId())) && treats.isEmpty()) {
                goes(there.get());
            }
        } else if (now() >= nest.next) {
            List<Haunt> free = Haunt.of(island).stream()
                    .filter(haunt -> haunt != nest.last
                            && guests.stream().allMatch(player -> haunt.away(player.getX(), player.getZ()) > BESIDE))
                    .toList();
            if (!free.isEmpty()) {
                comes(Animal.of(island), free.get(random.nextInt(free.size())));
            }
        }
    }

    private void comes(Animal animal, Haunt haunt) {
        nests.get(haunt.island()).last = haunt;
        all.add(new One(
                new Stray(animal, haunt.x() + 0.5, haunt.y(), haunt.z() + 0.5, now(), random.nextLong()),
                haunt.island(),
                null));
    }

    /** It has waited long enough, or everybody has fed it. */
    private void goes(One one) {
        all.remove(one);
        if (one.island != null) {
            nests.get(one.island).next = now() + random.nextInt(EARLIEST, LATEST);
        }
        for (UUID asker : one.stray.askers()) {
            Player player = game.getServer().getPlayer(asker);
            Journal journal = player == null ? null : game.journal(player).orElse(null);
            if (journal != null) {
                one.stray.forget(asker, journal);
                player.sendMessage(Texts.text(coloured(one.stray.animal) + " <gray>nie czeka już na rybę. "
                        + (one.stray.animal.rare()
                                ? "Kiedyś na falach znów coś się pojawi."
                                : "Za jakiś czas znów ktoś się tu pojawi.")));
            }
        }
        if (!one.stray.found() && one.captain != null) {
            Optional.ofNullable(game.getServer().getPlayer(one.captain))
                    .flatMap(game::journal)
                    .ifPresent(journal ->
                            journal.companions.since = Math.min(journal.companions.since, Stray.SURE - AGAIN));
        }
        if (one.show != null) {
            Location middle = one.show.middle();
            world.spawnParticle(Particle.CLOUD, middle, 14, 0.4, 0.3, 0.4, 0.03);
            one.show.remove();
            one.show = null;
        }
    }

    private static String coloured(Animal animal) {
        return String.format("<#%06x><b>%s</b></#%06x>", animal.colour(), animal.label, animal.colour());
    }

    // ---------------------------------------------------------------- what a player hears of them

    @Override
    public void join(Player player, Journal journal) {
        gazes.put(player.getUniqueId(), new Gaze());
    }

    @Override
    public void tick(Player player, Journal journal) {
        Gaze gaze = gazes.get(player.getUniqueId());
        if (gaze == null) {
            return;
        }
        int own = ticks + player.getEntityId();
        if (own % 2 == 0) {
            look(player, gaze);
        }
        if (gaze.bubble != null) {
            show(player, journal, gaze);
        }
        if (own % 10 == 0) {
            guide(player, journal);
        }
        if (own % 20 == 0) {
            sail(player, journal);
            for (One one : all) {
                hear(player, journal, one);
                warn(player, one);
            }
        }
    }

    /** Whoever is at sea may come across one of those that hardly anybody ever meets. */
    private void sail(Player player, Journal journal) {
        Vessel vessel = game.boats().steered(player).orElse(null);
        if (vessel == null
                || game.lessons().guides(player)
                || !Sea.open(vessel.hull.x(), vessel.hull.z())
                || vessel.hull.pace() < 0.02
                        && game.angler(player).filter(Angler::idle).isPresent()) {
            return;
        }
        journal.companions.since++;
        boolean waits = all.stream().anyMatch(one -> player.getUniqueId().equals(one.captain));
        if (!waits && !vessel.dive.down() && Stray.comes(journal.companions.since, random)) {
            Stray.ahead(vessel.hull.x(), vessel.hull.z(), vessel.hull.yaw(), vessel.boat, random)
                    .ifPresent(place -> drifts(
                            Animal.drifting(Sea.zone(place.x(), place.z()), random), place, player, vessel.crew()));
        }
    }

    private void drifts(Animal animal, Stray.Place place, Player captain, List<Player> crew) {
        One one = new One(
                new Stray(animal, place.x() + 0.5, Vessel.WATER, place.z() + 0.5, now(), random.nextLong()),
                null,
                captain.getUniqueId());
        all.add(one);
        for (Player player : crew) {
            one.told.add(player.getUniqueId());
            Sounds.hears(player, new Location(world, one.stray.x, one.stray.y, one.stray.z), animal);
            game.cheers()
                    .say(
                            player,
                            "<#ffc93c><b>Coś dryfuje!",
                            "<white>Płyń za strzałką i sprawdź, co to",
                            90,
                            Cheers.Size.HUGE);
        }
    }

    /** Everybody on an island hears that an animal is there. */
    private void hear(Player player, Journal journal, One one) {
        // Somebody new sells the first fish before anything else calls.
        if (one.island == null
                || journal.sold == 0
                || game.lessons().guides(player)
                || !at(player, one.island)
                || !one.told.add(player.getUniqueId())) {
            return;
        }
        Sounds.hears(player, new Location(world, one.stray.x, one.stray.y + 0.5, one.stray.z), one.stray.animal);
        game.cheers()
                .note(
                        player,
                        Texts.text(String.format(
                                "<#%06x><b>%s</b></#%06x> <white>gdzieś na tej wyspie. "
                                        + "Znajdź zwierzaka i spójrz na niego, a pokaże, jaką rybę chce zjeść.",
                                one.stray.animal.colour(), one.stray.animal.call, one.stray.animal.colour())),
                        true);
    }

    private void warn(Player player, One one) {
        UUID id = player.getUniqueId();
        if (one.stray.wish(id).isEmpty()) {
            return;
        }
        int left = one.stray.left(now());
        for (int at : WARNS) {
            if (left <= at && one.warned.getOrDefault(id, Integer.MAX_VALUE) > at) {
                one.warned.put(id, at);
                game.cheers()
                        .note(
                                player,
                                Texts.text(coloured(one.stray.animal) + " <white>czeka jeszcze tylko <#ff8f7a>"
                                        + Errand.minutes(at) + "</#ff8f7a>!"),
                                true);
                return;
            }
        }
    }

    /** The most urgent thing a player has to do for an animal. */
    Optional<Errand> errand(Player player, Journal journal) {
        UUID id = player.getUniqueId();
        return all.stream()
                .filter(one -> one.told.contains(id)
                        && (one.island == null || one.stray.wish(id).isPresent() || at(player, one.island)))
                .flatMap(one -> Errand.of(one.stray, id, journal, now()).stream())
                .min(Errand.URGENT);
    }

    /** Everything a player has heard of and has not fed yet, for the map. */
    List<Stray> known(Player player) {
        UUID id = player.getUniqueId();
        return all.stream()
                .filter(one -> one.told.contains(id) && one.stray.waits(id))
                .map(one -> one.stray)
                .toList();
    }

    /** Whoever has the fish finds the way back also on foot, and a new player the way to the fisherman and the sea. */
    private void guide(Player player, Journal journal) {
        if (game.lessons().guides(player)
                || game.boats().aboard(player)
                || game.boats().reads(player)
                || game.keepsakes().holds(player)
                || player.getInventory().getHeldItemSlot() == Hotbar.MAP
                || game.angler(player)
                        .filter(angler -> angler.idle() && !angler.away() && !angler.shows())
                        .isEmpty()) {
            return;
        }
        errand(player, journal)
                .filter(errand -> errand.state() == Errand.State.BRINGS
                        && at(player, Sea.zone(errand.stray().x, errand.stray().z)))
                .map(errand -> errand.way(player.getX(), player.getZ(), player.getYaw()))
                .or(() ->
                        Signpost.way(journal, game.boats().own(player), player.getX(), player.getZ(), player.getYaw()))
                .ifPresent(way -> player.sendActionBar(Texts.text(way)));
    }

    /** A fish is on board: perhaps it is the one. */
    void landed(Player player, Journal journal, Catch fish) {
        UUID id = player.getUniqueId();
        for (One one : all) {
            Optional<Species> wish = one.stray.wish(id);
            if (wish.isPresent() && wish.get().id().equals(fish.species())) {
                game.cheers()
                        .say(
                                player,
                                "<#8df07e><b>Masz ją!",
                                "<white>" + one.stray.animal.label + " czeka jeszcze <yellow>"
                                        + Errand.minutes(one.stray.left(now())) + "</yellow>. Wracaj!",
                                70,
                                Cheers.Size.BIG);
                return;
            }
        }
    }

    // ---------------------------------------------------------------- what they look at

    /** The animal in the crosshair of a player; a little beside it is good enough, the more the farther it is. */
    private Optional<One> pointed(Player player) {
        if (game.races().racing(player)
                || game.angler(player)
                        .filter(angler -> !angler.away() && !angler.busy())
                        .isEmpty()) {
            return Optional.empty();
        }
        Location eye = player.getEyeLocation();
        Vector look = eye.getDirection();
        One best = null;
        double least = Double.MAX_VALUE;
        for (One one : all) {
            if (one.show == null || one.stray.fed(player.getUniqueId())) {
                continue;
            }
            Vector way = one.show.middle().subtract(eye).toVector();
            double ahead = way.dot(look);
            double aside = way.subtract(look.clone().multiply(ahead)).length();
            Animal animal = one.stray.animal;
            if (ahead > 0
                    && ahead < (animal.rare() ? POINTS_AT_SEA : POINTS)
                    && aside < 0.75 * StrayShow.size(animal) + 0.03 * ahead
                    && aside < least
                    && (animal.rare() || player.hasLineOfSight(one.show.middle()))) {
                least = aside;
                best = one;
            }
        }
        return Optional.ofNullable(best);
    }

    private void look(Player player, Gaze gaze) {
        One one = pointed(player).orElse(null);
        if (one == null) {
            return;
        }
        gaze.last = ticks;
        if (one.stray.waits(player.getUniqueId())
                && one.stray.wish(player.getUniqueId()).isEmpty()) {
            ask(player, one);
        }
        if (gaze.bubble == null || gaze.one != one || gaze.bubble.closes()) {
            close(gaze);
            gaze.one = one;
            gaze.head = one.show.head();
            Species wish = one.stray
                    .wish(player.getUniqueId())
                    .or(() -> one.stray.askers().stream().findFirst().flatMap(one.stray::wish))
                    .orElseThrow();
            gaze.bubble = new Bubble(game, player, gaze.head, wish);
            Sounds.bubble(player);
        }
    }

    /** The cloud over the animal a player looks at, or has looked at a moment ago. */
    private void show(Player player, Journal journal, Gaze gaze) {
        boolean there = all.contains(gaze.one) && gaze.one.show != null;
        if (!there
                || ticks - gaze.last > LINGERS
                || gaze.one.stray.fed(player.getUniqueId())
                || game.angler(player).filter(Angler::away).isPresent()) {
            gaze.bubble.close();
        } else {
            gaze.head = gaze.one.show.head();
            gaze.bubble.say(Errand.of(gaze.one.stray, player.getUniqueId(), journal, now())
                    .map(errand -> errand.lines(near(player, gaze.one)))
                    .orElseGet(() -> taken(gaze.one)));
        }
        if (!gaze.bubble.tick(gaze.head)) {
            gaze.bubble = null;
            gaze.one = null;
        }
    }

    private static void close(Gaze gaze) {
        if (gaze.bubble != null) {
            gaze.bubble.remove();
            gaze.bubble = null;
        }
    }

    /** One of the sea goes with one player only. */
    private List<Bubble.Line> taken(One one) {
        String name = one.stray.askers().stream()
                .map(game.getServer()::getPlayer)
                .filter(Objects::nonNull)
                .findFirst()
                .map(player -> WindowArt.cut(WindowArt.Size.S, player.getName(), Bubble.WIDE))
                .orElse("kogoś innego");
        return List.of(
                new Bubble.Line(WindowArt.Size.M, "Czeka już na:", Bubble.SOFT, false),
                new Bubble.Line(Bubble.fits(name), name, Bubble.INK, false));
    }

    private static boolean near(Player player, One one) {
        double away = player.getEyeLocation().distance(one.show.middle());
        return away <= (one.stray.animal.rare() ? FEEDS_AT_SEA : FEEDS);
    }

    /** They see what it wants, and from now on it waits; at sea everybody aboard hears it. */
    private void ask(Player player, One one) {
        List<Player> askers = one.stray.animal.rare() ? game.boats().mates(player) : List.of(player);
        for (Player asker : askers) {
            Journal journal = game.journal(asker).orElse(null);
            if (journal == null || one.stray.wish(asker.getUniqueId()).isPresent()) {
                continue;
            }
            one.stray.ask(asker.getUniqueId(), journal, now());
            one.told.add(asker.getUniqueId());
            if (asker.getUniqueId().equals(one.captain)) {
                journal.companions.since = 0;
            }
            Errand.of(one.stray, asker.getUniqueId(), journal, now())
                    .ifPresent(errand -> asker.sendMessage(Texts.text(errand.told())));
        }
        player.clearTitle(); // "Coś dryfuje!" would lie on the words of the cloud
        one.show.cheer(1);
        Sounds.calls(one.show.middle(), one.stray.animal, 1);
    }

    // ---------------------------------------------------------------- the fish

    /** A click while a player points at an animal whose fish they have: true if it got it. */
    boolean feeds(Player player) {
        Journal journal = game.journal(player).orElse(null);
        return journal != null
                && pointed(player)
                        .filter(one -> near(player, one) && feed(player, journal, one))
                        .isPresent();
    }

    @Override
    public boolean click(Player player, Journal journal, int slot) {
        return feeds(player);
    }

    @EventHandler(ignoreCancelled = true)
    void onUse(PlayerInteractEntityEvent event) {
        box(event.getRightClicked()).ifPresent(one -> {
            event.setCancelled(true);
            if (event.getHand() == EquipmentSlot.HAND) {
                touch(event.getPlayer(), one);
            }
        });
    }

    @EventHandler
    void onHit(PrePlayerAttackEntityEvent event) {
        box(event.getAttacked()).ifPresent(one -> {
            event.setCancelled(true);
            touch(event.getPlayer(), one);
        });
    }

    private Optional<One> box(Entity clicked) {
        return all.stream()
                .filter(one -> one.show != null && one.show.isBox(clicked))
                .findFirst();
    }

    private void touch(Player player, One one) {
        Journal journal = game.journal(player).orElse(null);
        if (journal == null
                || game.races().racing(player)
                || game.angler(player).filter(Angler::busy).isPresent()) {
            return;
        }
        if (one.stray.waits(player.getUniqueId())
                && one.stray.wish(player.getUniqueId()).isEmpty()) {
            ask(player, one);
        } else if (!feed(player, journal, one)) {
            one.show.cheer(1);
            Sounds.calls(one.show.middle(), one.stray.animal, 1);
        }
    }

    /** The player gives an animal its fish, if they have it. */
    private boolean feed(Player player, Journal journal, One one) {
        UUID id = player.getUniqueId();
        Animal animal = one.stray.animal;
        if (one.stray.fish(id, journal).isPresent() && !journal.companions.room(animal)) {
            game.boats()
                    .tell(
                            player,
                            "<yellow>Masz już " + Companions.MOST + " takich zwierzaków. Więcej się nie zmieści.");
            return true;
        }
        Stray.Meal meal = one.stray.feed(id, journal).orElse(null);
        if (meal == null) {
            if (one.stray.precious(id, journal)) {
                game.boats().tell(player, "<yellow>Ta ma gwiazdkę. <white>Złów zwykłą albo zdejmij gwiazdkę u rybaka.");
            }
            return false;
        }
        journal.companions.coming = meal.first() && meal.aboard() ? animal : null;
        StrayShow show = one.show;
        if (animal.rare()) {
            // It goes with this player, and nobody else has to look for its fish any more.
            all.remove(one);
            for (UUID other : one.stray.askers()) {
                Optional.ofNullable(game.getServer().getPlayer(other))
                        .ifPresent(mate -> game.journal(mate).ifPresent(own -> {
                            one.stray.forget(other, own);
                            mate.sendMessage(Texts.text(
                                    coloured(animal) + " <gray>popłynie z kimś innym: <white><imie>",
                                    Placeholder.unparsed("imie", player.getName())));
                        }));
            }
        }
        game.save(player);
        treats.add(new Treat(
                game,
                player,
                animal,
                meal.fish(),
                show,
                () -> goal(player, journal, animal),
                () -> {
                    if (animal.rare()) {
                        show.leaves();
                        empty.add(show);
                    } else {
                        show.hide(player);
                    }
                },
                () -> lands(player, journal, animal, meal)));
        return true;
    }

    /** Its place on the boat, or the arms of the player. */
    private Treat.Goal goal(Player player, Journal journal, Animal animal) {
        if (journal.companions.coming == animal) {
            Vessel vessel = game.boats().steered(player).orElse(null);
            int place =
                    vessel == null ? -1 : journal.companions.aboard(vessel.boat).indexOf(animal);
            if (place >= 0) {
                return vessel.berth(animal, place);
            }
        }
        return new Treat.Goal(player.getLocation().add(0, 1.05, 0), 0.2f);
    }

    private void lands(Player player, Journal journal, Animal animal, Stray.Meal meal) {
        journal.companions.coming = null;
        if (meal.first()) {
            game.cheers()
                    .say(
                            player,
                            "<#ffc93c><b>" + (animal.rare() ? "MEGA RZADKI!" : "NOWY ZWIERZAK!"),
                            "<#8df07e>" + animal.brief(),
                            100,
                            Cheers.Size.HUGE);
            player.sendMessage(Texts.text(coloured(animal) + " <white>"
                    + (meal.aboard()
                            ? "płynie z Tobą. "
                            : "czeka w oknie „Moja łódka”, bo na tej łódce nie ma już miejsca. ")
                    + "<gray>Swoje zwierzaki zobaczysz tak: łódka w ręce i lewy przycisk."));
        } else {
            game.cheers()
                    .say(
                            player,
                            "<#ffc93c><b>" + animal.label + " ×" + journal.companions.count(animal),
                            "<white>Zapasowe zwierzaki możesz wymieniać z innymi",
                            70,
                            Cheers.Size.BIG);
        }
        game.boats().enjoy(player);
    }

    @Override
    public void leave(Player player) {
        UUID id = player.getUniqueId();
        treats.removeIf(treat -> {
            boolean own = treat.of(player);
            if (own) {
                treat.remove();
            }
            return own;
        });
        Gaze gaze = gazes.remove(id);
        if (gaze != null) {
            close(gaze);
        }
        game.journal(player).ifPresent(journal -> {
            all.forEach(one -> one.stray.forget(id, journal));
            journal.companions.coming = null;
        });
        all.forEach(one -> {
            one.told.remove(id);
            one.warned.remove(id);
        });
    }

    @Override
    public void close() {
        List.copyOf(treats).forEach(Treat::remove);
        treats.clear();
        gazes.values().forEach(Strays::close);
        gazes.clear();
        all.stream().map(one -> one.show).filter(Objects::nonNull).forEach(StrayShow::remove);
        all.clear();
        empty.forEach(StrayShow::remove);
        empty.clear();
    }

    // ---------------------------------------------------------------- to try them out

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> commands() {
        return List.of(Commands.literal("zwierzak")
                .requires(source -> source.getSender().hasPermission(UnderConstruction.ENTER))
                .then(named().executes(context -> {
                            if (context.getSource().getExecutor() instanceof Player player) {
                                call(player, StringArgumentType.getString(context, "zwierzak"), false);
                            }
                            return 1;
                        })
                        .then(Commands.literal("dodaj").executes(context -> {
                            if (context.getSource().getExecutor() instanceof Player player) {
                                call(player, StringArgumentType.getString(context, "zwierzak"), true);
                            }
                            return 1;
                        }))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> named() {
        return Commands.argument("zwierzak", StringArgumentType.word()).suggests((context, list) -> {
            Arrays.stream(Animal.values())
                    .map(Animal::id)
                    .filter(id -> id.startsWith(list.getRemainingLowerCase()))
                    .forEach(list::suggest);
            return list.buildFuture();
        });
    }

    /** Lets one turn up near the player, or gives it to them at once. */
    private void call(Player player, String id, boolean give) {
        Journal journal = game.journal(player).orElse(null);
        Animal animal = Animal.named(id).orElse(null);
        if (journal == null) {
            player.sendMessage(Texts.text("<red>Najpierw wejdź na łowisko: <yellow>/lowisko"));
        } else if (animal == null) {
            player.sendMessage(Texts.text("<red>Nie ma takiego zwierzaka. Wybierz z podpowiedzi."));
        } else if (give) {
            journal.companions.add(animal);
            game.save(player);
            player.sendMessage(Texts.text("<white>Masz: " + coloured(animal) + " <white>×"
                    + journal.companions.count(animal) + ". <gray>" + String.join(", ", animal.lines())));
        } else if (animal.rare()) {
            Vessel vessel = game.boats().steered(player).orElse(null);
            if (vessel == null) {
                player.sendMessage(Texts.text("<yellow>Ten zwierzak dryfuje na morzu. Najpierw wsiądź do łódki."));
                return;
            }
            ahead(vessel, player.getYaw())
                    .or(() -> Stray.ahead(vessel.hull.x(), vessel.hull.z(), vessel.hull.yaw(), vessel.boat, random))
                    .ifPresentOrElse(
                            place -> drifts(animal, place, player, vessel.crew()),
                            () -> player.sendMessage(Texts.text("<yellow>Tu nie ma wolnej wody. Odpłyń od brzegu.")));
        } else {
            Island here = Sea.zone(player.getX(), player.getZ());
            Haunt.of(here).stream()
                    .filter(haunt -> haunt.away(player.getX(), player.getZ()) > 4)
                    .min(Comparator.comparingDouble(haunt -> haunt.away(player.getX(), player.getZ())))
                    .ifPresent(haunt -> comes(animal, haunt));
        }
    }

    /** Free water in sight, so that nobody who tries it out has to sail far. */
    private Optional<Stray.Place> ahead(Vessel vessel, double yaw) {
        for (int turn = 0; turn < 24; turn++) {
            double way = Math.toRadians(yaw + (turn % 2 == 0 ? 1 : -1) * (turn + 1) / 2 * 15);
            int x = (int) Math.floor(vessel.hull.x() - Math.sin(way) * 26);
            int z = (int) Math.floor(vessel.hull.z() + Math.cos(way) * 26);
            boolean free = true;
            for (int dx = -4; dx <= 4; dx += 2) {
                for (int dz = -4; dz <= 4; dz += 2) {
                    free &= !game.boats().land().at(x + dx, z + dz);
                }
            }
            if (free) {
                return Optional.of(new Stray.Place(x, z));
            }
        }
        return Optional.empty();
    }
}
