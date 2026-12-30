package pl.mchosting.server.lowisko;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.random.RandomGenerator;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import pl.mchosting.server.api.UnderConstruction;

/** The big fish of the sea: how many there are, who gets one on the line and what the picture with it brings. */
final class Giants implements Part, Shoal {

    /** Of every kind so many swim in the waters of its island. */
    private static final int AT_AN_ISLAND = 2;

    /** And so many in the open sea between them: one for every five hundred blocks each way. */
    private static final int AT_SEA = 6;

    /** Ticks between two counts of the fish. */
    private static final int THIN = 20 * 30;

    /** Kinds of big fish for the rod of the titan. */
    static final int KINDS = 10;

    /** Ticks after a fight in which its last words stand on the screen, and nothing else. */
    private static final int WORDS = 90;

    /** Scales of Lewiatan for its rod. */
    static final int SCALES = 10;

    private final LowiskoPlugin game;
    private final RandomGenerator random = RandomGenerator.getDefault();
    private final List<Beast> beasts = new ArrayList<>();
    private final Map<UUID, Photo> photos = new HashMap<>();

    /** Who has the board of the game away for a big fish, and until when at the least. */
    private final Map<UUID, Integer> looks = new HashMap<>();

    /** Staff who called a fish to try it out: for them it also comes to a float thrown from a pier. */
    private final Set<UUID> trying = new HashSet<>();

    private final Tide tide = new Tide();
    private final Whirl whirl;

    /** Lewiatan is here until the clock sends it away; one that was only called to try it out swims off when it is done. */
    private boolean staying;

    private World world;
    private int ticks;

    Giants(LowiskoPlugin game) {
        this.game = game;
        this.whirl = new Whirl(game, this);
    }

    @Override
    public void open(World opened) {
        world = opened;
        for (Giant giant : Giant.values()) {
            for (int i = 0; i < many(giant); i++) {
                beasts.add(born(giant));
            }
        }
    }

    private static int many(Giant giant) {
        return giant == Giant.LEWIATAN ? 0 : giant.island == null ? AT_SEA : AT_AN_ISLAND;
    }

    private Beast born(Giant giant) {
        return new Beast(this, world, giant, Swim.anywhere(giant, random), random);
    }

    /** Whether it is so dark at a place that nobody would see a shadow there. */
    boolean night(double x, double z) {
        return game.night(x, z);
    }

    Plugin plugin() {
        return game;
    }

    Deck deck() {
        return game.deck();
    }

    /** Whether the player is under the water with a submarine. */
    boolean below(Player player) {
        return game.boats().below(player);
    }

    @Override
    public void tick() {
        if (world == null) {
            return;
        }
        for (int i = 0; i < beasts.size(); i++) {
            Beast beast = beasts.get(i);
            try {
                beast.tick();
            } catch (RuntimeException error) {
                // A mistake with one fish must not stop the others.
                game.getLogger().log(Level.SEVERE, "Błąd wielkiej ryby " + beast.giant + ", wypuszczam nową", error);
                beast.clear();
                beasts.set(i, born(beast.giant));
            }
        }
        whirl.tick(world);
        lewiatan();
        if (++ticks % THIN == 0) {
            thin();
        }
        photos.values().removeIf(photo -> !photo.tick());
    }

    @Override
    public void tick(Player player, Journal journal) {
        UUID id = player.getUniqueId();
        if (shows(player)) {
            looks.put(id, ticks + WORDS);
            game.panel().away(player, Panel.Sight.GIANT, true);
        } else if (looks.getOrDefault(id, Integer.MAX_VALUE) <= ticks) {
            looks.remove(id);
            game.panel().away(player, Panel.Sight.GIANT, false);
        }
    }

    @Override
    public void leave(Player player) {
        trying.remove(player.getUniqueId());
        looks.remove(player.getUniqueId());
        Photo photo = photos.remove(player.getUniqueId());
        if (photo != null) {
            photo.remove();
        }
    }

    @Override
    public void close() {
        beasts.forEach(Beast::clear);
        beasts.clear();
        whirl.close();
        photos.values().forEach(Photo::remove);
        photos.clear();
    }

    @Override
    public List<Shadow> near(double x, double z, double range) {
        return all().filter(beast -> Math.hypot(beast.x() - x, beast.z() - z) <= range)
                .sorted(Comparator.comparingDouble(beast -> Math.hypot(beast.x() - x, beast.z() - z)))
                .map(beast -> new Shadow(beast.giant, beast.x(), beast.z()))
                .toList();
    }

    private Stream<Beast> all() {
        return Stream.concat(beasts.stream(), whirl.beasts());
    }

    /** A float lies in the water: has a big fish seen it? Only from a boat; at the pier they never come so near. */
    Optional<Duel> tempt(Angler angler, Player player, Journal journal, FightLevel level, FishHook hook) {
        if (!deck().aboard(player) && !trying.contains(player.getUniqueId())) {
            return Optional.empty();
        }
        Location at = hook.getLocation();
        return all().filter(beast -> beast.notices(at.getX(), at.getZ()))
                .min(Comparator.comparingDouble(beast -> away(beast, at)))
                .map(beast -> {
                    Duel duel = new Duel(
                            angler, player, journal, hook, level, beast, game.might(journal, at.getX(), at.getZ()));
                    beast.lure(duel);
                    return duel;
                });
    }

    /** The fish has taken the hook: how strong is the angler now? */
    void measure(Duel duel) {
        Location at = duel.hook.getLocation();
        duel.might(game.might(duel.journal, at.getX(), at.getZ()));
    }

    private static double away(Beast beast, Location at) {
        return Math.hypot(beast.x() - at.getX(), beast.z() - at.getZ());
    }

    /** The fish is tired out: everybody on the line gets shells and their record, at once and for sure. */
    void reward(Beast beast) {
        for (Duel duel : beast.duels()) {
            if (beast.giant == Giant.LEWIATAN && !beast.helpers().contains(duel.player.getUniqueId())) {
                duel.angler.title(
                        "<#5fe0c8><b>Lewiatan zmęczony!", "<white>Wygraj choć jedną rundę, a dostaniesz łuskę", 70);
                continue;
            }
            long shells = whirl.holds(beast) ? Feast.pays(beast.giant, duel.journal) : beast.giant.pays(duel.journal);
            reward(beast.giant, duel.player, duel.journal, shells);
            duel.angler
                    .feast()
                    .ifPresent(event -> game.occasions().took(duel.player, duel.journal, event, Feast.GIANT));
        }
        if (beast.giant != Giant.LEWIATAN) {
            return;
        }
        List<String> names = new ArrayList<>();
        for (UUID id : beast.helpers()) {
            Player player = game.getServer().getPlayer(id);
            if (player == null || !game.isPlaying(id)) {
                continue;
            }
            names.add(player.getName());
            // Somebody whose line broke before the end has helped too.
            if (beast.duels().stream().noneMatch(duel -> duel.player.equals(player))) {
                game.journal(player).ifPresent(journal -> {
                    reward(beast.giant, player, journal, beast.giant.pays(journal));
                    hands(player, null);
                    flash(player);
                });
            }
        }
        tell(Texts.text(
                "<#5fe0c8>★ <b>Lewiatan zmęczony!</b> <white>Łuski dla: <names>",
                Placeholder.unparsed("names", String.join(", ", names))));
    }

    private void reward(Giant giant, Player player, Journal journal, long shells) {
        int kilograms = giant.weigh(random);
        Integer before = journal.giants.get(giant);
        boolean first = before == null;
        boolean record = !first && kilograms > before;
        journal.giants.merge(giant, kilograms, Math::max);
        journal.purse = journal.purse.plus(shells);
        int learned = giant == Giant.LEWIATAN ? Practice.LEWIATAN : first ? Practice.FIRST_GIANT : Practice.GIANT;
        int taught = Practice.learns(journal, learned);
        Mastery.tired(journal).ifPresent(step -> game.cheers().mastery(player, step));
        game.practise(player, learned);
        String more = "";
        if (giant == Giant.LEWIATAN) {
            journal.scales++;
            more = "Łuska Lewiatana: " + journal.scales + (journal.scales <= SCALES ? " z " + SCALES : "");
            if (journal.scales >= SCALES && !journal.rods.contains(Rod.LEWIATANA)) {
                Shop.give(journal, Rod.LEWIATANA);
                more = "Nagroda: " + Rod.LEWIATANA.label;
            }
        }
        if (journal.giants.size() >= KINDS && !journal.rods.contains(Rod.TYTANA)) {
            Shop.give(journal, Rod.TYTANA);
            more = "Nagroda: " + Rod.TYTANA.label;
        }
        String trophy = game.trophies().won(player, journal, giant);
        more = more.isEmpty() ? trophy : more;
        game.save(player);
        Photo old = photos.put(
                player.getUniqueId(),
                new Photo(
                        game,
                        player,
                        giant,
                        kilograms,
                        first,
                        record,
                        first && journal.giants.size() == 1,
                        shells,
                        taught,
                        more));
        if (old != null) {
            old.remove();
        }
    }

    /** Lewiatan keeps to the clock, see {@link Tide}. */
    private void lewiatan() {
        switch (tide.turn(System.currentTimeMillis() / 1000)) {
            case CALLS -> call(Tide.Turn.CALLS, () -> Tide.when(System.currentTimeMillis() / 1000));
            case SOON -> {}
            case COMES -> arrive();
            case GOES -> staying = false;
            case NOTHING -> {}
        }
        // It never leaves in the middle of a fight.
        beasts.removeIf(beast -> {
            boolean gone = beast.giant == Giant.LEWIATAN
                    && !staying
                    && beast.duels().isEmpty()
                    && beast.state() == Beast.State.ROAMS;
            if (gone) {
                beast.clear();
            }
            return gone;
        });
    }

    void arrive() {
        staying = true;
        Beast beast = born(Giant.LEWIATAN);
        beasts.add(beast);
        beast.appear();
        call(Tide.Turn.COMES, () -> "właśnie się wynurzył");
    }

    /** Tells players when it comes and which way to sail; who hears what is in {@link Calls}. */
    private void call(Tide.Turn turn, Supplier<String> when) {
        for (Player player : world.getPlayers()) {
            if (!game.isPlaying(player.getUniqueId())) {
                continue;
            }
            double away = Math.hypot(Sea.ABYSS_X - player.getX(), Sea.ABYSS_Z - player.getZ());
            Calls loud = Calls.lewiatan(turn, away, game.cheers().busy(player));
            // Whoever is still led through the game would sail after it and lose the way.
            if (loud == Calls.NOTHING || game.lessons().guides(player)) {
                continue;
            }
            game.cheers().news(player, () -> words(player, when.get()));
            if (loud == Calls.LOUD) {
                Sounds.horn(player);
            }
        }
    }

    private Component words(Player player, String when) {
        return Texts.text(Notices.lewiatan(
                when,
                Sea.ABYSS_X - player.getX(),
                Sea.ABYSS_Z - player.getZ(),
                game.journal(player).map(Might::of).orElse(0)));
    }

    private void tell(Component words) {
        world.getPlayers().stream()
                .filter(player -> game.isPlaying(player.getUniqueId()))
                .forEach(player -> game.cheers().news(player, () -> words));
    }

    /**
     * Whether a big fish bites at somebody's hook or hangs on the line, or its card is before the eyes: nothing else has to be in the way
     * then.
     */
    boolean shows(Player player) {
        return photos.containsKey(player.getUniqueId())
                || all().anyMatch(beast -> beast.duels().stream()
                        .anyMatch(duel ->
                                duel.player.equals(player) && (duel.struck || beast.state() == Beast.State.BITES)));
    }

    /** Whether a trophy waits for somebody until the fish hands it over. */
    boolean waits(Player player) {
        return game.trophies().waits(player);
    }

    /** It hands it over. Without a mouth it comes up before the eyes of the player. */
    void hands(Player player, Location mouth) {
        game.trophies().gives(player, mouth);
    }

    /** The camera clicks: now somebody sees their card. */
    void flash(Player player) {
        Photo photo = photos.get(player.getUniqueId());
        if (photo != null) {
            photo.show();
        }
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> commands() {
        return List.of(Commands.literal("wielka")
                .requires(source -> source.getSender().hasPermission(UnderConstruction.ENTER))
                .then(Commands.argument("ryba", StringArgumentType.word())
                        .suggests((context, list) -> {
                            Arrays.stream(Giant.values())
                                    .map(Giant::id)
                                    .filter(id -> id.startsWith(list.getRemainingLowerCase()))
                                    .forEach(list::suggest);
                            return list.buildFuture();
                        })
                        .executes(context -> {
                            if (context.getSource().getExecutor() instanceof Player player) {
                                call(player, StringArgumentType.getString(context, "ryba"));
                            }
                            return 1;
                        })));
    }

    /** Lets one appear in front of a player, to try it out. */
    private void call(Player player, String id) {
        Giant giant = Arrays.stream(Giant.values())
                .filter(each -> each.id().equalsIgnoreCase(id))
                .findFirst()
                .orElse(null);
        if (!game.isPlaying(player.getUniqueId())) {
            player.sendMessage(Texts.text("<red>Najpierw wejdź na łowisko: <yellow>/lowisko"));
        } else if (giant == null) {
            player.sendMessage(Texts.text("<red>Nie ma takiej wielkiej ryby. Wybierz z podpowiedzi."));
        } else {
            trying.add(player.getUniqueId());
            place(player, giant);
            player.sendMessage(Texts.text(
                    "<#8fe9ff>" + giant.label + "</#8fe9ff> <white>pływa przed Tobą. Rzuć spławik blisko cienia."));
        }
    }

    /**
     * The horn of {@link Skill#ROG}: a big fish of these waters comes to the player, one they have no picture with if there
     * is such a one.
     *
     * @return false if no big fish can swim here
     */
    boolean summon(Player player, Journal journal) {
        Island here = Sea.zone(player.getX(), player.getZ());
        List<Giant> kinds = Arrays.stream(Giant.values())
                .filter(giant -> giant != Giant.LEWIATAN && (giant.island == null || giant.island == here))
                .filter(giant -> water(player, giant).isPresent())
                .toList();
        List<Giant> fresh = kinds.stream()
                .filter(giant -> !journal.giants.containsKey(giant))
                .toList();
        List<Giant> choice = fresh.isEmpty() ? kinds : fresh;
        if (choice.isEmpty()) {
            return false;
        }
        Giant giant = choice.get(random.nextInt(choice.size()));
        double angle = water(player, giant).orElseThrow();
        Beast beast = free(giant);
        double far = 11 + giant.length * 0.5;
        beast.place(player.getX() + Math.sin(angle) * far, player.getZ() + Math.cos(angle) * far, angle + Math.PI / 2);
        return true;
    }

    /** The direction nearest to where the player looks in which this fish has its water, in radians. */
    private static Optional<Double> water(Player player, Giant giant) {
        double look = Math.toRadians(-player.getYaw());
        double far = 11 + giant.length * 0.5;
        for (int side = 0; side < 16; side++) {
            double angle = look + (side % 2 == 0 ? 1 : -1) * ((side + 1) / 2) * Math.PI / 8;
            if (Swim.free(giant, player.getX() + Math.sin(angle) * far, player.getZ() + Math.cos(angle) * far)) {
                return Optional.of(angle);
            }
        }
        return Optional.empty();
    }

    /** One of a kind that nobody fights and nobody sees; if there is none, a new one is born. */
    private Beast free(Giant giant) {
        return beasts.stream()
                .filter(each -> each.giant == giant && unseen(each))
                .findFirst()
                .orElseGet(() -> {
                    Beast fresh = born(giant);
                    beasts.add(fresh);
                    return fresh;
                });
    }

    private boolean unseen(Beast beast) {
        return beast.duels().isEmpty()
                && world.getPlayers().stream()
                        .noneMatch(player ->
                                Math.hypot(player.getX() - beast.x(), player.getZ() - beast.z()) < Beast.SEEN);
    }

    /** The horn may have called one more of a kind than there should be: it goes when nobody sees it. */
    private void thin() {
        for (Giant giant : Giant.values()) {
            long more = beasts.stream().filter(beast -> beast.giant == giant).count() - many(giant);
            if (giant == Giant.LEWIATAN || more <= 0) {
                continue;
            }
            List<Beast> gone = beasts.stream()
                    .filter(beast -> beast.giant == giant && unseen(beast))
                    .limit(more)
                    .toList();
            gone.forEach(Beast::clear);
            beasts.removeAll(gone);
        }
    }

    Beast place(Player player, Giant giant) {
        Beast beast = beasts.stream()
                .filter(each -> each.giant == giant && each.duels().isEmpty())
                .findFirst()
                .orElseGet(() -> {
                    Beast fresh = born(giant);
                    beasts.add(fresh);
                    return fresh;
                });
        staying |= giant == Giant.LEWIATAN;
        double look = Math.toRadians(-player.getYaw());
        double far = 11 + giant.length * 0.5;
        beast.place(player.getX() + Math.sin(look) * far, player.getZ() + Math.cos(look) * far, look + Math.PI / 2);
        return beast;
    }
}
