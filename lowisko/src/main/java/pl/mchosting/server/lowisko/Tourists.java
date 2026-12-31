package pl.mchosting.server.lowisko;

import io.papermc.paper.datacomponent.item.ResolvableProfile;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.profile.PlayerTextures;
import org.joml.Matrix4f;

/**
 * The people who look at the fish of the players, see {@link Sightseers}. They are bodies only where somebody can see them, and nobody
 * sees more than a few at once, so that a settlement with fifty houses costs a computer no more than one with five. What the fish of a
 * house earn is what these people pay for their tickets: it stands above whoever has just come to the glass.
 */
final class Tourists implements Part, Listener {

    /** From so near somebody is seen, and from so far away not any more. */
    private static final double SIGHT = 44;

    private static final double LOST = 50;

    /** Whoever is farther away from everybody hurries. */
    private static final double FAR = 60;

    /** At most so many are seen by one player. */
    private static final int MOST = 16;

    /** So near to a player somebody says something by themselves, once in so many ticks. */
    private static final double HEARD = 13;

    private static final int TALKS = 170;

    /** Ticks for which words stay, and from one remark of somebody to the next. */
    private static final int WORDS = 70;

    private static final int QUIET = 500;

    /** Ticks in which the shells of a ticket rise. */
    private static final int RISES = 34;

    private static final int HOPS = 9;

    /** How large the shells of a ticket are written. */
    private static final float LARGE = 1.35f;

    /** The body of somebody, and who sees it. */
    private static final class Figure {
        private final Mannequin body;
        private final Set<UUID> seers = new HashSet<>();
        private TextDisplay words;
        private int until;
        private int spoke = -QUIET;
        private int hop;

        private Figure(Mannequin body) {
            this.body = body;
        }

        private void quiet() {
            if (words != null) {
                words.remove();
                words = null;
            }
        }

        private void remove() {
            quiet();
            body.remove();
        }
    }

    private record Way(Paths.Point from, Paths.Point to) {}

    /** The shells above somebody who has paid. */
    private record Ticket(TextDisplay sign, int until) {}

    private final LowiskoPlugin game;
    private final Random dice = new Random();

    /** The people of every settlement with a player in it. */
    private final Map<Integer, Sightseers> towns = new HashMap<>();

    private final Map<Sightseers.Guest, Figure> figures = new HashMap<>();
    private final List<Ticket> tickets = new ArrayList<>();

    /** All settlements have the same streets, so a way that was found once is good for all of them. */
    private final Map<Way, CompletableFuture<List<Paths.Point>>> ways = new HashMap<>();

    private World world;
    private int now;

    Tourists(LowiskoPlugin game) {
        this.game = game;
    }

    @Override
    public void open(World opened) {
        world = opened;
        // Looked at now, so that the first one who comes to a settlement does not wait for it.
        game.getServer().getScheduler().runTaskAsynchronously(game, () -> {
            for (int stage = 1; stage <= Stage.MOST; stage++) {
                Terrace.of(stage);
            }
            Walkway.cost(0, 0);
        });
    }

    private Optional<List<Paths.Point>> way(Paths.Point from, Paths.Point to) {
        CompletableFuture<List<Paths.Point>> way = ways.computeIfAbsent(
                new Way(from, to), key -> CompletableFuture.supplyAsync(() -> Walkway.way(from, to)));
        return Optional.ofNullable(way.getNow(null));
    }

    /** How many stand before an aquarium right now. */
    int before(Plot plot) {
        Sightseers people = towns.get(plot.settlement());
        return people == null
                ? 0
                : (int) people.guests().stream()
                        .filter(guest -> guest.sees()
                                .filter(sight -> sight.plot().equals(plot))
                                .isPresent())
                        .count();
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
        for (Iterator<Map.Entry<Integer, Sightseers>> each = towns.entrySet().iterator(); each.hasNext(); ) {
            Map.Entry<Integer, Sightseers> town = each.next();
            if (!visitors.containsKey(town.getKey())) {
                town.getValue().guests().forEach(this::forget);
                each.remove();
            }
        }
        visitors.forEach(this::live);
        for (Iterator<Ticket> each = tickets.iterator(); each.hasNext(); ) {
            Ticket ticket = each.next();
            if (now >= ticket.until) {
                ticket.sign.remove();
                each.remove();
            }
        }
    }

    /** One tick in a settlement. */
    private void live(int number, List<Player> players) {
        Sightseers people = towns.get(number);
        if (people == null) {
            people = new Sightseers(dice, this::way);
            people.look(game.homes().sights(number));
            people.fill();
            towns.put(number, people);
        } else if (now % 20 == 0) {
            people.look(game.homes().sights(number));
        }
        List<Sightseers.Guest> before = List.copyOf(people.guests());
        people.tick();
        people.chased().forEach(this::puff);
        people.came().forEach(guest -> pay(number, guest));
        for (Sightseers.Guest guest : before) {
            if (!people.guests().contains(guest)) {
                forget(guest);
            }
        }
        if (now % 5 == 0) {
            see(number, people.guests(), players);
        }
        for (Sightseers.Guest guest : people.guests()) {
            Figure figure = figures.get(guest);
            if (figure != null) {
                move(number, guest, figure);
            }
        }
        if (dice.nextInt(TALKS) == 0) {
            chat(number, people.guests(), players);
        }
    }

    private Location place(int number, Sightseers.Guest guest) {
        return new Location(
                world, Lagoon.middle(number) + guest.x, Harbour.DECK + 1, guest.z, (float) guest.yaw, (float)
                        guest.pitch);
    }

    /** Works out who sees whom: everybody only the nearest. */
    private void see(int number, List<Sightseers.Guest> guests, List<Player> players) {
        Map<Sightseers.Guest, Set<Player>> seers = new HashMap<>();
        guests.forEach(guest -> guest.far = true);
        for (Player player : players) {
            double x = player.getX() - Lagoon.middle(number);
            double z = player.getZ();
            guests.stream()
                    .filter(guest -> {
                        double away = Math.hypot(guest.x - x, guest.z - z);
                        guest.far &= away > FAR;
                        Figure figure = figures.get(guest);
                        return away < (figure != null && figure.seers.contains(player.getUniqueId()) ? LOST : SIGHT);
                    })
                    .sorted(Comparator.comparingDouble(guest -> Math.hypot(guest.x - x, guest.z - z)))
                    .limit(MOST)
                    .forEach(guest ->
                            seers.computeIfAbsent(guest, key -> new HashSet<>()).add(player));
        }
        for (Sightseers.Guest guest : guests) {
            Set<Player> near = seers.getOrDefault(guest, Set.of());
            Figure figure = figures.get(guest);
            Location at = place(number, guest);
            boolean land = world.isChunkLoaded(at.getBlockX() >> 4, at.getBlockZ() >> 4);
            if (near.isEmpty() || !land || figure != null && !figure.body.isValid()) {
                forget(guest);
                figure = null;
            }
            if (near.isEmpty() || !land) {
                continue;
            }
            if (figure == null) {
                figure = new Figure(body(guest, at));
                figures.put(guest, figure);
            }
            Figure shown = figure;
            Set<UUID> ids = new HashSet<>();
            near.forEach(player -> {
                ids.add(player.getUniqueId());
                player.showEntity(game, shown.body);
            });
            shown.seers.stream()
                    .filter(id -> !ids.contains(id))
                    .map(id -> game.getServer().getPlayer(id))
                    .filter(Objects::nonNull)
                    .forEach(player -> player.hideEntity(game, shown.body));
            shown.seers.clear();
            shown.seers.addAll(ids);
        }
    }

    private Mannequin body(Sightseers.Guest guest, Location at) {
        return world.spawn(at, Mannequin.class, body -> {
            Tourist who = guest.who;
            body.setPersistent(false);
            body.setVisibleByDefault(false);
            body.setInvulnerable(true);
            body.setImmovable(true);
            body.setGravity(false);
            body.setCollidable(false);
            body.setSilent(true);
            body.setDescription(null);
            body.setProfile(ResolvableProfile.resolvableProfile()
                    .skinPatch(
                            skin -> skin.body(Key.key("mchosting", who.skin())).model(PlayerTextures.SkinModel.CLASSIC))
                    .build());
            Objects.requireNonNull(body.getAttribute(Attribute.SCALE)).setBaseValue(who.size());
            if (!who.hat.isEmpty()) {
                body.getEquipment().setHelmet(Vessel.item(game, who.hat));
            }
            if (!who.hand.isEmpty()) {
                body.getEquipment().setItemInMainHand(Vessel.item(game, who.hand));
            }
            body.setBodyYaw((float) guest.body);
        });
    }

    private void move(int number, Sightseers.Guest guest, Figure figure) {
        Location at = place(number, guest);
        boolean looks = guest.sees().isPresent();
        if (figure.hop > 0) {
            figure.hop--;
            at.add(0, 0.42 * Math.sin(Math.PI * figure.hop / HOPS), 0);
        } else if (looks && guest.who.child() && dice.nextInt(90) == 0) {
            figure.hop = HOPS;
        } else if (looks && guest.who == Tourist.TATA && dice.nextInt(200) == 0) {
            snap(figure, at);
        }
        if (!at.equals(figure.body.getLocation())) {
            figure.body.teleport(at);
            figure.body.setBodyYaw((float) guest.body);
        }
        if (figure.words != null && (now >= figure.until || !guest.waits())) {
            figure.quiet();
        }
    }

    /** A picture of the fish. */
    private void snap(Figure figure, Location at) {
        figure.body.swingMainHand();
        Location lens = at.clone().add(at.getDirection().multiply(0.8)).add(0, 1.1, 0);
        world.spawnParticle(Particle.END_ROD, lens, 3, 0.04, 0.04, 0.04, 0.01);
        world.playSound(lens, Sound.BLOCK_COMPARATOR_CLICK, SoundCategory.NEUTRAL, 0.35f, 1.9f);
    }

    private void forget(Sightseers.Guest guest) {
        Figure figure = figures.remove(guest);
        if (figure != null) {
            figure.remove();
        }
    }

    /** The house is built anew right where they stood. */
    private void puff(Sightseers.Guest guest) {
        Figure figure = figures.get(guest);
        if (figure != null) {
            world.spawnParticle(
                    Particle.POOF, figure.body.getLocation().add(0, guest.who.size(), 0), 14, 0.2, 0.5, 0.2, 0.02);
        }
        forget(guest);
    }

    // ---------------------------------------------------------------- what they pay

    /** Somebody has come to the glass: what the fish have earned since the last ticket stands above them. */
    private void pay(int number, Sightseers.Guest guest) {
        Figure figure = figures.get(guest);
        Plot plot = guest.sees().map(Sightseers.Sight::plot).orElse(null);
        if (figure == null || plot == null) {
            return;
        }
        long shells = game.homes().ticket(plot);
        if (shells <= 0) {
            return;
        }
        Location above = place(number, guest).add(0, guest.who.top() + 0.35, 0);
        above.setPitch(0);
        TextDisplay sign = world.spawn(above, TextDisplay.class, one -> {
            one.setPersistent(false);
            one.text(Texts.text("<#ffd34d><b>+" + Words.shells(shells)));
            one.setBillboard(Display.Billboard.CENTER);
            one.setBrightness(new Display.Brightness(15, 15));
            one.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            one.setShadowed(true);
            one.setViewRange(0.5f);
            one.setTransformationMatrix(new Matrix4f().scale(LARGE));
        });
        tickets.add(new Ticket(sign, now + RISES + 6));
        game.getServer()
                .getScheduler()
                .runTaskLater(
                        game,
                        () -> {
                            sign.setInterpolationDelay(0);
                            sign.setInterpolationDuration(RISES);
                            sign.setTransformationMatrix(
                                    new Matrix4f().translation(0, 1, 0).scale(LARGE));
                        },
                        2);
        game.homes()
                .on(plot)
                .map(host -> game.getServer().getPlayer(host.id))
                .filter(host -> figure.seers.contains(host.getUniqueId()))
                .ifPresent(host -> thank(host, above));
    }

    /** The owner of the fish hears the shells, and reads once what these people do there. */
    private void thank(Player host, Location above) {
        host.playSound(above, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.NEUTRAL, 0.25f, 1.5f);
        if (!game.lessons().guides(host)
                && game.journal(host)
                        .filter(journal -> journal.told.add(Hint.GOSCIE))
                        .isPresent()) {
            game.cheers()
                    .say(host, "<#ffd36b><b>Masz gości!", "<white>Płacą za bilety do akwarium", 90, Cheers.Size.BIG);
            game.cheers()
                    .note(
                            host,
                            Texts.text("<#8fe9ff>Goście płacą za oglądanie Twoich ryb. <white>Im lepsze ryby wpuścisz"
                                    + " do akwarium, tym więcej gości przyjdzie."),
                            false);
        }
    }

    // ---------------------------------------------------------------- what they say

    /** Somebody near a player says something by themselves. */
    private void chat(int number, List<Sightseers.Guest> guests, List<Player> players) {
        List<Sightseers.Guest> near = guests.stream()
                .filter(Sightseers.Guest::stands)
                .filter(guest -> figures.containsKey(guest) && now - figures.get(guest).spoke > QUIET)
                .filter(guest -> players.stream()
                        .anyMatch(player ->
                                Math.hypot(player.getX() - Lagoon.middle(number) - guest.x, player.getZ() - guest.z)
                                        < HEARD))
                .toList();
        if (!near.isEmpty()) {
            say(near.get(dice.nextInt(near.size())));
        }
    }

    private void say(Sightseers.Guest guest) {
        Figure figure = figures.get(guest);
        Catch best = guest.sees()
                .flatMap(sight -> game.homes().on(sight.plot()))
                .flatMap(host -> host.home.fish.stream().min(Aquarium.DEAREST))
                .orElse(null);
        List<String> lines = best == null ? guest.who.chats : guest.who.wonders;
        String line = lines.get(dice.nextInt(lines.size()));
        figure.quiet();
        figure.spoke = now;
        figure.until = now + WORDS;
        if (guest.who.child()) {
            figure.hop = HOPS;
        }
        Location above = figure.body.getLocation().add(0, guest.who.top() + 0.3, 0);
        figure.words = world.spawn(above, TextDisplay.class, one -> {
            one.setPersistent(false);
            one.text(Texts.text(
                    "<#22303f> " + line + " ",
                    Placeholder.unparsed("ryba", best == null ? "" : Species.label(best.species()))));
            one.setBillboard(Display.Billboard.CENTER);
            one.setBrightness(new Display.Brightness(15, 15));
            one.setBackgroundColor(Color.fromARGB(235, 255, 255, 255));
            one.setLineWidth(130);
            one.setViewRange(0.3f);
            one.setTransformationMatrix(new Matrix4f().scale(1.1f));
        });
    }

    @EventHandler(ignoreCancelled = true)
    void onClick(PlayerInteractEntityEvent event) {
        Entity clicked = event.getRightClicked();
        if (!(clicked instanceof Mannequin)) {
            return;
        }
        Player player = event.getPlayer();
        figures.entrySet().stream()
                .filter(entry -> entry.getValue().body.equals(clicked))
                .findFirst()
                .ifPresent(entry -> {
                    event.setCancelled(true);
                    if (event.getHand() != EquipmentSlot.HAND || !game.isPlaying(player.getUniqueId())) {
                        return;
                    }
                    game.homes().meant(player);
                    Sightseers.Guest guest = entry.getKey();
                    guest.turn(player.getX() - Lagoon.middle(Lagoon.number(player.getX())), player.getZ(), WORDS);
                    say(guest);
                });
    }

    @Override
    public void close() {
        figures.values().forEach(Figure::remove);
        figures.clear();
        tickets.forEach(ticket -> ticket.sign.remove());
        tickets.clear();
        towns.clear();
    }
}
