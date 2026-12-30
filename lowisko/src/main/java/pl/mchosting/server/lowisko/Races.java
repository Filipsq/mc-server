package pl.mchosting.server.lowisko;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Level;
import java.util.stream.IntStream;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.mchosting.server.api.DailyReward;

/**
 * The races against the clock: from the start buoy or the window to the start line in a borrowed boat, along the gates of a
 * {@link Track} and back to where the player was. Everybody races alone against the times, and as many as like at once: gates and
 * ghosts are only for the one who races, and borrowed boats do not push each other.
 */
final class Races implements Part, Listener {

    /** The hour in Poland at which a new day of the game begins. */
    static final int MORNING = 5;

    /** Everybody races in the same boat, without anything fitted to it. */
    static final Boat BOAT = Boat.MOTOROWKA;

    /** Ticks from one word of the countdown to the next, and until its first one. */
    private static final int COUNT = 20;

    private static final int FIRST = 14;

    /** Ticks after which a boat has left the start line behind. */
    private static final int CLEAR = 30;

    /** Ticks the boat glides on behind the finish. */
    private static final int GLIDE = 70;

    /** A race that takes longer than this many ticks has been forgotten. */
    private static final int LONGEST = 20 * 60 * 5;

    /** Ticks a word about a missed gate stays. */
    private static final int WORD = 50;

    /** Players this near see the start buoys. */
    private static final double SEEN = 150;

    private static final int LOOK = 20;
    private static final int SAVE = 20 * 30;
    private static final float FLAG = 2.6f;

    private enum State {
        LINE_UP,
        SAILS,
        FINISHED,
        /** The land where the player came from is being loaded. */
        GOES_HOME
    }

    /** Where a player was before the race: ashore, or in their own boat. */
    private record Home(Location at, Optional<Boat> boat, Glide.Pose pose) {}

    private static final class Racer {
        private final Track track;
        private final int lane;
        private final Vessel vessel;
        private final Home home;
        private final RaceShow show;
        private final RaceRun run;
        private final RaceGhost ghost;
        private final Optional<RaceLog.Best> best;
        private final Optional<RaceGhost> rival;
        private State state = State.LINE_UP;
        private int ticks;

        Racer(Track track, int lane, Vessel vessel, Home home, RaceShow show, RaceLog log) {
            this.track = track;
            this.lane = lane;
            this.vessel = vessel;
            this.home = home;
            this.show = show;
            run = new RaceRun(track);
            ghost = new RaceGhost(track);
            best = log.best(track);
            rival = best.filter(one -> log.ghosts).flatMap(one -> RaceGhost.read(track, one.ghost()));
        }

        /** Whether this boat is still in the way of the next one that comes to its place at the start line. */
        private boolean fills(Track other, int number) {
            return track == other
                    && lane == number
                    && (state == State.LINE_UP || state == State.SAILS && ticks < CLEAR);
        }
    }

    private final LowiskoPlugin game;
    private final Path file;
    private final Object disk = new Object();
    private final RaceRecords records = new RaceRecords();
    private final Map<UUID, Racer> racers = new HashMap<>();

    /** Who is on the way to a start line: the water there is being loaded. */
    private final Map<UUID, Track> called = new HashMap<>();

    private final Map<Track, List<Entity>> buoys = new EnumMap<>(Track.class);

    /** False until the file with the best times is read. */
    private boolean ready;

    private World world;
    private int now;

    Races(LowiskoPlugin game) {
        this.game = game;
        this.file = game.getDataFolder().toPath().resolve("wyscigi.json");
    }

    /** Whether a player is in a race, or already sits in the boat before it or still after it. */
    boolean racing(Player player) {
        return racers.containsKey(player.getUniqueId());
    }

    /** The best times of the server. */
    RaceRecords records() {
        return records;
    }

    /** The day of everything that comes once a day. It begins at {@link #MORNING}, so nothing ends while people play at night. */
    static long today() {
        return day(ZonedDateTime.now(DailyReward.NETWORK_ZONE));
    }

    static long day(ZonedDateTime now) {
        return now.toLocalDateTime().minusHours(MORNING).toLocalDate().toEpochDay();
    }

    // ---------------------------------------------------------------- to the start and back

    /** The player wants to race: takes them to the start line, or tells them why not. */
    void enter(Player player, Track track) {
        UUID id = player.getUniqueId();
        Journal journal = game.journal(player).orElse(null);
        if (journal == null || racing(player) || called.containsKey(id)) {
            return;
        }
        Optional<String> why = hindered(player, journal, track);
        if (why.isPresent()) {
            player.sendMessage(Texts.text(why.get()));
            player.playSound(player, Sound.ENTITY_VILLAGER_NO, SoundCategory.PLAYERS, 0.5f, 1);
            return;
        }
        called.put(id, track);
        game.kept().around(track.startX(), track.startZ(), 24, () -> {
            called.remove(id);
            Player here = game.getServer().getPlayer(id);
            Journal book = here == null ? null : game.journal(here).orElse(null);
            // A moment has passed, and much can happen in a moment.
            if (book != null && !racing(here) && hindered(here, book, track).isEmpty()) {
                lineUp(here, book, track);
            }
        });
    }

    private Optional<String> hindered(Player player, Journal journal, Track track) {
        Optional<RaceLock> lock = RaceLock.of(journal, track);
        if (lock.isPresent()) {
            return Optional.of("<yellow>Ten wyścig jest jeszcze zamknięty. <white>"
                    + lock.get().words(track));
        }
        if (game.angler(player).filter(Angler::busy).isPresent()) {
            return Optional.of("<yellow>Najpierw dokończ hol.");
        }
        if (game.lessons().teaches(player)) {
            return Optional.of("<yellow>Najpierw naucz się łowić. <white>Wyścig poczeka!");
        }
        boolean aboard = game.boats().aboard(player);
        if (aboard && game.boats().steered(player).isEmpty()) {
            return Optional.of("<yellow>Najpierw wysiądź z łódki kolegi.");
        }
        return aboard && Lagoon.here(player.getX())
                ? Optional.of("<yellow>Najpierw zacumuj i zejdź na ląd.")
                : Optional.empty();
    }

    private void lineUp(Player player, Journal journal, Track track) {
        player.closeInventory();
        Optional<Vessel> own = game.boats().steered(player);
        Home home = new Home(
                player.getLocation(),
                own.map(vessel -> vessel.boat),
                own.map(vessel -> new Glide.Pose(vessel.hull.x(), vessel.hull.z(), vessel.hull.yaw()))
                        .orElse(null));
        // Friends who start together see each other side by side and not one inside the other.
        int lane = IntStream.range(0, Track.LANES)
                .filter(number -> racers.values().stream().noneMatch(racer -> racer.fills(track, number)))
                .findFirst()
                .orElse(0);
        Vessel vessel = game.boats().lend(player, BOAT, track.lane(lane));
        racers.put(
                player.getUniqueId(),
                new Racer(
                        track,
                        lane,
                        vessel,
                        home,
                        new RaceShow(game, world, player, vessel.hull, track),
                        journal.races));
    }

    /** The player has had enough and presses Shift. */
    void quit(Player player) {
        Racer racer = racers.get(player.getUniqueId());
        if (racer == null || racer.state == State.GOES_HOME) {
            return;
        }
        if (racer.state != State.FINISHED) {
            player.sendMessage(Texts.text("<#8fe9ff>Koniec wyścigu. <gray>Nic nie tracisz, spróbuj, kiedy chcesz."));
        }
        goHome(player, racer, racer.state == State.FINISHED);
    }

    /** @param window whether the window of the races opens there, with the button for one more */
    private void goHome(Player player, Racer racer, boolean window) {
        racer.state = State.GOES_HOME;
        racer.vessel.held = true;
        racer.show.remove();
        UUID id = player.getUniqueId();
        game.kept().around(racer.home.at.getX(), racer.home.at.getZ(), 24, () -> {
            Player here = game.getServer().getPlayer(id);
            if (here == null || racers.get(id) != racer) {
                return;
            }
            racers.remove(id);
            game.boats().takeBack(here);
            here.teleport(racer.home.at);
            game.journal(here).ifPresent(journal -> {
                racer.home.boat.ifPresent(boat -> game.boats().aboardAgain(here, journal, boat, racer.home.pose));
                if (window) {
                    new RaceWindow(game, here, journal, racer.track).open();
                }
            });
        });
    }

    /** The race is over wherever the player is now. */
    private void drop(Player player) {
        Racer racer = racers.remove(player.getUniqueId());
        if (racer != null) {
            racer.show.remove();
            game.boats().takeBack(player);
        }
    }

    // ---------------------------------------------------------------- the race

    @Override
    public void tick(Player player, Journal journal) {
        Racer racer = racers.get(player.getUniqueId());
        if (racer == null || racer.state == State.GOES_HOME) {
            return;
        }
        if (player.isDead() || !game.boats().aboard(player)) {
            drop(player); // somebody else has taken them away, for example a command
            return;
        }
        if (!game.boats().races(player, racer.vessel)) {
            goHome(player, racer, false);
            return;
        }
        racer.ticks++;
        // News about anything else waits until the race is over.
        game.cheers().hush(player, 30);
        switch (racer.state) {
            case LINE_UP -> count(player, racer);
            case SAILS -> sail(player, journal, racer);
            case FINISHED -> {
                racer.show.tick(Optional.empty());
                if (racer.ticks >= GLIDE) {
                    goHome(player, racer, true);
                }
            }
            case GOES_HOME -> {}
        }
    }

    private void count(Player player, Racer racer) {
        racer.show.tick(Optional.empty());
        int since = racer.ticks - FIRST;
        if (since < 0 || since % COUNT != 0) {
            return;
        }
        int left = 3 - since / COUNT;
        if (left > 0) {
            String below = left == 3
                    ? "<white>" + racer.track.label
                    : left == 2 ? "<white>Płyń <#ff6a58>między</#ff6a58> <#7df09a>boje" : "<white>Trzymaj <yellow><b>W";
            Texts.title(player, "<#ffc93c><b>" + left, below, COUNT);
            sound(player, Sound.BLOCK_NOTE_BLOCK_BIT, 0.8f, 0.8f);
            return;
        }
        Texts.title(player, "<#6beb6b><b>START!", "", 14);
        sound(player, Sound.BLOCK_NOTE_BLOCK_BIT, 1, 1.6f);
        sound(player, Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 0.7f, 1);
        racer.vessel.held = false;
        racer.state = State.SAILS;
        racer.ticks = 0;
        racer.show.next(0);
    }

    private void sail(Player player, Journal journal, Racer racer) {
        Hull hull = racer.vessel.hull;
        RaceRun run = racer.run;
        RaceRun.Event event = run.step(hull.x(), hull.z());
        racer.ghost.tick(hull.x(), hull.z(), hull.yaw());
        switch (event) {
            case GATE -> {
                racer.show.next(run.passed());
                gate(player, racer);
            }
            case MISSED -> {
                racer.show.missed();
                Texts.title(player, "<#ff6a58><b>Obok bramki!", "<white>Zawróć i przepłyń między bojami", WORD);
                sound(player, Sound.BLOCK_NOTE_BLOCK_BASS, 1, 0.6f);
            }
            case FINISH -> {
                finish(player, journal, racer);
                return;
            }
            case NONE -> {}
        }
        racer.show.tick(racer.rival.flatMap(ghost -> ghost.at(run.ticks())));
        if (racer.ticks % 2 == 0) {
            Dial dial = Boats.dial(player, racer.vessel);
            String words = reading(player, racer);
            player.sendActionBar(
                    dial != null
                            ? Texts.clock(Texts.text(words), dial)
                            : Texts.text(
                                    player.hasResourcePack()
                                            ? words
                                            : words + "   "
                                                    + Instruments.written(
                                                            Instruments.speed(20 * racer.vessel.hull.pace()))));
        }
        if (racer.ticks > LONGEST) {
            quit(player);
        }
    }

    private void gate(Player player, Racer racer) {
        int passed = racer.run.passed();
        // Every gate sounds a little higher than the one before.
        sound(player, Sound.BLOCK_NOTE_BLOCK_CHIME, 0.9f, 0.7f + 1.1f * passed / racer.track.gates.size());
        String split = racer.best
                .map(best -> racer.run.splits().getLast() - best.splits().get(passed - 1))
                .map(late -> (late <= 0 ? "<#6beb6b><b>" : "<#ff9a8a><b>") + RaceRun.difference(late))
                .orElse("<white>" + RaceRun.clock(racer.run.splits().getLast()));
        Texts.title(player, "", split, 16);
    }

    /** The way to the next gate and the time, above the hotbar. */
    private static String reading(Player player, Racer racer) {
        Hull hull = racer.vessel.hull;
        Track.Gate gate = racer.run.next();
        int number = racer.run.passed() + 1;
        int all = racer.track.gates.size();
        return (racer.run.missed() ? "<#ff6a58><b>" : "<#ffc93c><b>")
                + Instruments.arrow(hull.x(), hull.z(), player.getYaw(), gate.x(), gate.z())
                + "</b> " + Math.round(Math.hypot(gate.x() - hull.x(), gate.z() - hull.z())) + " m   <white>"
                + (number == all ? "Meta!" : "Bramka " + number + " z " + all) + "   <#8fe9ff>"
                + RaceRun.clock(racer.run.time()) + "   <gray>Shift: koniec";
    }

    private void finish(Player player, Journal journal, Racer racer) {
        racer.state = State.FINISHED;
        racer.ticks = 0;
        RaceLog.Result result = RaceLog.finish(journal, racer.track, racer.run.splits(), racer.ghost, today());
        game.save(player);
        Optional<Integer> place = game.rehearses(player)
                ? Optional.empty()
                : records.put(racer.track, player.getUniqueId(), player.getName(), result.time());
        String medal = result.medal()
                .map(one -> String.format("<#%06x><b>%s!", one.colour, one.label))
                .orElse("<white><b>Meta!");
        Texts.title(player, medal, under(result), GLIDE);
        game.cheers().hush(player, GLIDE + 8);
        Sound sound = result.medal().filter(one -> one == RaceMedal.ZLOTO).isPresent()
                ? Sound.UI_TOAST_CHALLENGE_COMPLETE
                : Sound.ENTITY_PLAYER_LEVELUP;
        sound(player, sound, 0.8f, 1);
        player.spawnParticle(Particle.FIREWORK, player.getLocation().add(0, 3, 0), 60, 2.5, 1.5, 2.5, 0.12);
        tell(player, result, place);
        if (result.boat()) {
            game.cheers()
                    .say(
                            player,
                            "<#ffc93c><b>" + Boat.SCIGACZ.label + " jest Twój!",
                            "<white>Łódka czeka u szkutnika",
                            110,
                            Cheers.Size.HUGE);
        }
    }

    /**
     * The time, whether it is the best one, and what is missing to the next medal or, after the last one, to the best time. It
     * has to fit on a small screen, and nothing breaks it into lines.
     */
    static String under(RaceLog.Result result) {
        boolean better = result.record() && result.before().isPresent();
        String missing = better ? " <gray>Do %s %s s" : " <gray>Do %s brakuje %s s";
        String next = RaceMedal.after(result.medal())
                .map(medal -> missing.formatted(
                        String.format("<#%06x>%s</#%06x>", medal.colour, medal.to, medal.colour),
                        seconds(result.time() - medal.limit(result.track()))))
                .or(() -> result.before()
                        .filter(best -> !result.record())
                        .map(best -> missing.formatted("rekordu", seconds(result.time() - best))))
                .orElse("");
        return "<white><b>" + RaceRun.clock(result.time()) + "</b>" + (better ? " <#6beb6b>Nowy rekord!" : "") + next;
    }

    /** "1,25" for so many milliseconds too much. */
    private static String seconds(int late) {
        return RaceRun.difference(late).substring(1);
    }

    private void tell(Player player, RaceLog.Result result, Optional<Integer> place) {
        for (RaceMedal medal : result.fresh()) {
            player.sendMessage(Texts.text(String.format(
                    "<#%06x>● %s</#%06x> <white>%s <#ffc93c>+%s",
                    medal.colour,
                    medal.label,
                    medal.colour,
                    result.track().label,
                    Words.shells(medal.shells(result.track())))));
        }
        if (result.daily() > 0) {
            player.sendMessage(Texts.text("<#8fe9ff>Pierwszy wyścig dnia! <#ffc93c>+" + Words.shells(result.daily())));
        }
        place.ifPresent(number -> {
            player.sendMessage(Texts.text("<#6beb6b>Jesteś na " + number + ". miejscu najlepszych na serwerze!"));
            if (number == 1) {
                var words = Texts.text(
                        "<#ffc93c>★ <white><imie> ma najlepszy czas na trasie <#ffc93c>" + result.track().label
                                + "</#ffc93c>: " + RaceRun.clock(result.time()),
                        Placeholder.unparsed("imie", player.getName()));
                for (Player other : world.getPlayers()) {
                    if (other != player && game.isPlaying(other.getUniqueId())) {
                        other.sendMessage(words);
                    }
                }
            }
        });
    }

    private static void sound(Player player, Sound sound, float volume, float pitch) {
        player.playSound(player, sound, SoundCategory.PLAYERS, volume, pitch);
    }

    @Override
    public void leave(Player player) {
        called.remove(player.getUniqueId());
        Racer racer = racers.get(player.getUniqueId());
        if (racer == null) {
            return;
        }
        // The voyage goes on where the player came from, not where the race was.
        Home home = racer.home;
        game.journal(player)
                .ifPresent(journal -> journal.left = Ports.left(
                        journal,
                        home.at.getX(),
                        home.at.getZ(),
                        home.boat,
                        home.boat.isPresent() ? home.pose.yaw() : 0));
        drop(player);
    }

    /** The rod rests during a race. */
    @EventHandler(priority = EventPriority.LOWEST)
    void onRod(PlayerInteractEvent event) {
        if (racing(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    // ---------------------------------------------------------------- the start buoys

    @Override
    public void tick() {
        now++;
        if (world == null) {
            return;
        }
        if (now % LOOK == 0) {
            for (Track track : Track.values()) {
                look(track);
            }
        }
        if (ready && now % SAVE == 0) {
            records.write()
                    .ifPresent(text -> game.getServer().getScheduler().runTaskAsynchronously(game, () -> write(text)));
        }
    }

    private void look(Track track) {
        List<Entity> things = buoys.computeIfAbsent(track, key -> new ArrayList<>());
        boolean near = world.getPlayers().stream()
                .anyMatch(player -> Math.hypot(player.getX() - track.buoyX, player.getZ() - track.buoyZ) < SEEN);
        if (!near || things.stream().anyMatch(Entity::isDead)) {
            things.forEach(Entity::remove);
            things.clear();
        }
        if (!near || !world.isChunkLoaded((int) Math.floor(track.buoyX) >> 4, (int) Math.floor(track.buoyZ) >> 4)) {
            return;
        }
        if (things.isEmpty()) {
            put(track, things);
        } else if (things.getFirst() instanceof ItemDisplay flag) {
            flag.setInterpolationDelay(0);
            flag.setTransformation(flag(now));
        }
    }

    private static Transformation flag(int age) {
        Transformation rocks = RaceShow.rocks(age, 1);
        return new Transformation(
                new Vector3f(0, 0.68f * FLAG + rocks.getTranslation().y, 0),
                rocks.getLeftRotation(),
                new Vector3f(FLAG),
                new Quaternionf());
    }

    private void put(Track track, List<Entity> things) {
        Location at = new Location(world, track.buoyX, Vessel.WATER, track.buoyZ);
        things.add(world.spawn(at, ItemDisplay.class, flag -> {
            flag.setPersistent(false);
            flag.setItemStack(Vessel.item(game, RaceShow.START));
            flag.setBrightness(new Display.Brightness(12, 15));
            flag.setViewRange(3);
            flag.setInterpolationDuration(LOOK);
            flag.setTransformation(flag(now));
        }));
        things.add(world.spawn(at.clone().add(0, 6.6, 0), TextDisplay.class, sign -> {
            sign.setPersistent(false);
            sign.text(Texts.text("<#ffc93c><b>Wyścig</b>\n<white>" + track.label + "\n<yellow>Kliknij"));
            sign.setBillboard(Display.Billboard.VERTICAL);
            sign.setBrightness(new Display.Brightness(15, 15));
            sign.setBackgroundColor(Color.fromARGB(110, 7, 20, 34));
            sign.setViewRange(0.8f);
        }));
        things.add(world.spawn(at.clone().add(0, -0.4, 0), Interaction.class, box -> {
            box.setPersistent(false);
            box.setInteractionWidth(2.6f);
            box.setInteractionHeight(5.4f);
            box.setResponsive(true);
        }));
    }

    private Optional<Track> buoy(Entity clicked) {
        return buoys.entrySet().stream()
                .filter(entry -> entry.getValue().contains(clicked))
                .map(Map.Entry::getKey)
                .findFirst();
    }

    @EventHandler(ignoreCancelled = true)
    void onUse(PlayerInteractEntityEvent event) {
        buoy(event.getRightClicked()).ifPresent(track -> {
            event.setCancelled(true);
            if (event.getHand() == EquipmentSlot.HAND) {
                show(event.getPlayer(), track);
            }
        });
    }

    @EventHandler
    void onHit(PrePlayerAttackEntityEvent event) {
        buoy(event.getAttacked()).ifPresent(track -> {
            event.setCancelled(true);
            show(event.getPlayer(), track);
        });
    }

    private void show(Player player, Track track) {
        if (racing(player) || game.angler(player).filter(Angler::busy).isPresent()) {
            return;
        }
        game.journal(player).ifPresent(journal -> new RaceWindow(game, player, journal, track).open());
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> commands() {
        return List.of(Commands.literal("wyscig").executes(context -> {
            if (context.getSource().getExecutor() instanceof Player player) {
                show(player, Track.of(Sea.zone(player.getX(), player.getZ())));
            }
            return 1;
        }));
    }

    // ---------------------------------------------------------------- the file

    @Override
    public void open(World opened) {
        world = opened;
        game.getServer().getScheduler().runTaskAsynchronously(game, () -> {
            String text = read();
            if (game.isEnabled()) {
                game.getServer().getScheduler().runTask(game, () -> restore(text));
            }
        });
    }

    private String read() {
        synchronized (disk) {
            try {
                return Files.exists(file) ? Files.readString(file) : null;
            } catch (IOException e) {
                game.getLogger().log(Level.WARNING, "Nie udało się przeczytać " + file, e);
                return null;
            }
        }
    }

    private void restore(String text) {
        if (text != null) {
            try {
                records.restore(text);
            } catch (RuntimeException e) {
                game.getLogger().log(Level.WARNING, "Lista najlepszych czasów była uszkodzona", e);
            }
        }
        ready = true;
    }

    private void write(String text) {
        synchronized (disk) {
            try {
                Files.createDirectories(file.getParent());
                Path temp = file.resolveSibling("wyscigi.tmp");
                Files.writeString(temp, text);
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException e) {
                game.getLogger().log(Level.WARNING, "Nie udało się zapisać " + file, e);
            }
        }
    }

    @Override
    public void close() {
        racers.values().forEach(racer -> racer.show.remove());
        racers.clear();
        buoys.values().forEach(things -> things.forEach(Entity::remove));
        buoys.clear();
        // The server stops: nobody waits for this thread any more.
        if (ready) {
            records.write().ifPresent(this::write);
        }
    }
}
