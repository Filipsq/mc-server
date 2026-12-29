package pl.mchosting.server.lowisko;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.random.RandomGenerator;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.joml.Vector3f;
import pl.mchosting.server.api.UnderConstruction;

/**
 * Brings {@link Theft} into the game: a float that hooks on to somebody, the fish that falls out of them and swims there for
 * whoever comes first, see {@link Booty}, and the black flags over those who have pulled.
 */
final class Thieves implements Part {

    /** Ticks for which somebody hangs on a line. */
    static final int HOLDS = 5 * 20;

    /** Blocks beside its owner at which a fish comes out. */
    private static final double OUT = 0.9;

    /** Ticks between two lines above the hotbar about a fish in the water. */
    private static final int LOOK = 5;

    /** Ticks for which the middle of the screen says what to do; then nothing is before the ring any more. */
    private static final int TITLE = 40;

    /** Blocks around a fish in which everybody reads about it. */
    private static final double NEAR = 45;

    /** The owner of a fish that is only there to try it out. */
    private static final UUID NOBODY = new UUID(0, 0);

    /** Whom a float hits, and why it does not hook on, if it does not. */
    record Touch(Player other, Optional<Theft.Shield> shield) {}

    /** A fish in the water with all that is seen of it. */
    private static final class Race {
        private final Booty booty;
        private final Fish fish;
        private final Scenery scenery;

        /** Who has read that they cannot have it. */
        private final Set<UUID> refused = new HashSet<>();

        /** Nobody was fast enough, and only its last splash is still to be seen. */
        private boolean over;

        Race(Booty booty, Fish fish, Scenery scenery) {
            this.booty = booty;
            this.fish = fish;
            this.scenery = scenery;
        }
    }

    private final LowiskoPlugin game;
    private final RandomGenerator random = RandomGenerator.getDefault();
    private final Outlaws outlaws = new Outlaws();
    private final List<Race> races = new ArrayList<>();
    private final Map<UUID, FlagSign> signs = new HashMap<>();

    /** Who has read what can happen far out, and who what a pull brings, since they came. */
    private final Set<UUID> warned = new HashSet<>();

    private final Set<UUID> taught = new HashSet<>();
    private World world;
    private int now;

    /** Now, in seconds. */
    private long second;

    Thieves(LowiskoPlugin game) {
        this.game = game;
    }

    @Override
    public void open(World opened) {
        world = opened;
    }

    private static TagResolver nick(Player player) {
        return Placeholder.unparsed("nick", player.getName());
    }

    /** Seconds that the black flag of a player still flies; 0 without one. */
    long flag(Player player) {
        return outlaws.flag(player.getUniqueId(), second);
    }

    // ---------------------------------------------------------------- a float hits somebody

    /** Whom a float hits on its way from one place to another. */
    Optional<Touch> struck(Player thief, Journal journal, Location from, Location to) {
        // Whoever throws for a fish in a ring does not mean the people in the boats behind it.
        if (!wild(to) || races(thief)) {
            return Optional.empty();
        }
        Theft.Point start = point(from);
        Theft.Point end = point(to);
        List<Touch> hit = world.getPlayers().stream()
                .filter(other -> Theft.hits(start, end, point(other.getLocation())))
                .filter(other -> within(thief, other))
                .map(other -> new Touch(other, shield(thief, journal, other)))
                .toList();
        // Of several in one boat it takes one that has something to lose.
        return hit.stream()
                .filter(touch -> touch.shield.isEmpty())
                .findFirst()
                .or(() -> hit.stream().findFirst());
    }

    private static Theft.Point point(Location at) {
        return new Theft.Point(at.getX(), at.getY(), at.getZ());
    }

    private boolean wild(Location at) {
        return Theft.wild(at.getX(), at.getZ(), second, game.occasions().told());
    }

    /** Whether there is anything between two players at all: both sail far out, in two boats, and do not know each other well. */
    private boolean within(Player thief, Player other) {
        Boats boats = game.boats();
        return !other.equals(thief)
                && game.isPlaying(other.getUniqueId())
                && !boats.mates(thief).contains(other)
                && boats.aboard(thief)
                && boats.aboard(other)
                && !boats.below(other)
                && !game.races().racing(thief)
                && !game.barters().busy(other)
                && wild(other.getLocation())
                && !game.crews().close(thief.getUniqueId(), other.getUniqueId());
    }

    private Optional<Theft.Shield> shield(Player thief, Journal journal, Player other) {
        return game.journal(other)
                .flatMap(owners -> outlaws.shield(
                        thief.getUniqueId(), journal, other.getUniqueId(), owners, second, Races.today()));
    }

    /** Why nothing can be taken from somebody right now. */
    private String why(Theft.Shield shield, Player thief, Player other) {
        return switch (shield) {
            case EARLY ->
                "<yellow>Ryby innych da się zaczepić dopiero, gdy znasz <white>" + Theft.FROM.label + "<yellow>.";
            case ENOUGH -> "<yellow>Na dziś masz już dość ryb i muszelek od innych.";
            case NEW -> "<#ffd36b><nick> <white>dopiero poznaje morze i ma spokój.";
            case PEACE ->
                "<#ffd36b><nick> <white>ma teraz spokój, jeszcze "
                        + Errand.minutes((int) outlaws.peace(other.getUniqueId(), second)) + ".";
            case AGAIN ->
                "<white>Tę samą osobę zaczepisz dopiero za "
                        + Errand.minutes((int) outlaws.again(thief.getUniqueId(), other.getUniqueId(), second)) + ".";
            case EMPTY -> "<#ffd36b><nick> <white>nie ma teraz nic, co mogłoby wypaść.";
        };
    }

    /** The float does not hook on, and its angler reads why. */
    void refuse(Player thief, Touch touch) {
        touch.shield.ifPresent(shield -> game.boats().tell(thief, why(shield, thief, touch.other), nick(touch.other)));
    }

    /** Somebody hangs on a line. */
    void hooked(Player thief, Player other) {
        Sounds.snags(thief);
        Sounds.alarm(other);
        game.angler(thief)
                .ifPresent(angler -> angler.title(
                        "<#ffd36b><b>Zahaczone!", "<yellow>Prawy<white>: szarpnij, <yellow>lewy<white>: puść", HOLDS));
        game.boats().tell(other, "<#ff9a8a><b><nick></b> <white>zaczepia Cię wędką!", nick(thief));
        if (taught.add(thief.getUniqueId())) {
            thief.sendMessage(
                    Texts.text(
                            "<#ff8a8a>⚑ <white>Szarpnij, a wypadnie jedna ryba. Ma ją ten, kto pierwszy zarzuci w złoty krąg, "
                                    + "właściciel też. <#ffd36b>Kradziona ryba jest warta połowę ceny, a nad Tobą przez 10 minut wisi czarna flaga."));
        }
    }

    /** Whether somebody can still hang on the line of another. */
    boolean holds(Player thief, Player other) {
        return other.isOnline() && within(thief, other);
    }

    /** Whether the middle of the screen belongs to it: one hangs on the line of the other, or both are racing for a fish. */
    boolean busy(Player player) {
        return races(player)
                || world.getPlayers().stream()
                        .anyMatch(other -> game.angler(other)
                                .flatMap(Angler::snagged)
                                .filter(held -> held.equals(player) || other.equals(player))
                                .isPresent());
    }

    /** Whether a player races for a fish: their own, or one that they have pulled out. */
    private boolean races(Player player) {
        return races.stream().anyMatch(race -> !race.over && race.booty.about(player.getUniqueId()));
    }

    // ---------------------------------------------------------------- the pull

    /** The one who hangs on a line loses a fish. */
    void pull(Player thief, Journal journal, Player owner) {
        Optional<Theft.Shield> shield = shield(thief, journal, owner);
        if (!holds(thief, owner) || shield.isPresent()) {
            refuse(thief, new Touch(owner, shield));
            return;
        }
        Location bag = owner.getLocation().add(0, 1, 0);
        Optional<Booty> place = falls(thief, owner, bag);
        if (place.isEmpty()) {
            game.boats().tell(thief, "<yellow>Tu nie ma wolnej wody, do której ryba mogłaby wpaść.");
            return;
        }
        Booty booty = place.get();
        boolean black = outlaws.pulled(thief.getUniqueId(), owner.getUniqueId(), second);
        Fish fish = booty.fish().seen().orElseThrow();
        begins(booty, fish, out(bag, booty));
        game.getLogger()
                .info("Kradzież: " + thief.getName() + " wyrywa graczowi " + owner.getName() + " rybę "
                        + fish.species().label + " za " + booty.fish().value() + " muszelek");
        Sounds.yank(thief);
        Sounds.spills(bag);
        game.angler(thief)
                .ifPresent(angler ->
                        angler.title(name(fish), "<white>Zarzuć w <#ffe14a>złoty krąg<white>: kto pierwszy?", TITLE));
        ready(owner);
        game.angler(owner)
                .ifPresent(angler -> angler.title(
                        "<#ff9a8a><b>Twoja ryba!", "<white>Zarzuć w <#ffe14a>złoty krąg<white>, a wróci!", TITLE));
        if (black) {
            Sounds.flag(thief);
            thief.sendMessage(
                    Texts.text("<#ff8a8a>⚑ <b>Czarna flaga!</b> <white>Przez 10 minut widzi ją każdy, także na mapie. "
                            + "Tobie też można teraz wyrwać rybę, i to bez czarnej flagi."));
        }
    }

    /** The owner of a fish has the rod in the hand, no line in the water and nothing before the eyes. */
    private void ready(Player owner) {
        if (owner.getOpenInventory().getTopInventory().getHolder(false) instanceof Window) {
            owner.closeInventory();
        }
        game.angler(owner).ifPresent(Angler::reelIn);
        owner.getInventory().setHeldItemSlot(Hotbar.ROD);
    }

    /** The name of a fish in the colour of how rare it is, for the middle of the screen. */
    static String name(Fish fish) {
        String label = fish.species().label;
        return String.format("<#%06x>", fish.species().rarity.colour) + (Texts.fits(label, true) ? "<b>" : "") + label;
    }

    /** Takes one fish from its owner and says where it falls; nothing happens if there is no free water around. */
    private Optional<Booty> falls(Player thief, Player owner, Location bag) {
        Location from = thief.getLocation();
        return Booty.falls(from.getX(), from.getZ(), bag.getX(), bag.getZ(), (x, z, room) -> free(x, z, room, owner))
                .flatMap(spot -> game.journal(owner)
                        .flatMap(journal -> Theft.falls(journal, random))
                        .map(fish ->
                                new Booty(thief.getUniqueId(), owner.getUniqueId(), fish, spot.x(), spot.z(), now)));
    }

    /** Whether a ring has room at a place: no boat, no other ring and no float of anybody but the owner lies there. */
    private boolean free(double x, double z, double room, Player owner) {
        return !game.boats().land().at((int) Math.floor(x), (int) Math.floor(z))
                && !game.boats().above(x, z, room)
                && races.stream().noneMatch(race -> Math.hypot(race.booty.x() - x, race.booty.z() - z) < 2 * Booty.RING)
                && world.getPlayers().stream()
                        .filter(player -> !player.equals(owner))
                        .flatMap(player -> game.angler(player).flatMap(Angler::floats).stream())
                        .noneMatch(at -> Math.hypot(at.getX() - x, at.getZ() - z) < Booty.RING);
    }

    /** Where a fish comes out of a bag: on the side of its ring, so that it is not right before the eyes of its owner. */
    private static Location out(Location bag, Booty booty) {
        Vector way = new Vector(booty.x() - bag.getX(), 0, booty.z() - bag.getZ());
        return bag.clone().add(way.normalize().multiply(OUT)).subtract(0, 0.4, 0);
    }

    private void begins(Booty booty, Fish fish, Location bag) {
        Vector3f from = Act.place(bag.getX() - booty.x(), bag.getY() - Vessel.WATER, bag.getZ() - booty.z());
        Scenery scenery = Scenery.of(game, world, booty.x(), booty.z(), new BootyAct(booty, fish, from));
        races.add(new Race(booty, fish, scenery));
    }

    /** Whether somebody still sorts out their line, and reads so. */
    boolean tangled(Player player) {
        boolean tangled = races.stream().anyMatch(race -> !race.over && race.booty.tangled(player.getUniqueId(), now));
        if (tangled) {
            game.boats().tell(player, "<yellow>Żyłka się poplątała. <white>Jeszcze chwila...");
        }
        return tangled;
    }

    // ---------------------------------------------------------------- who is first

    @Override
    public void tick() {
        now++;
        second = System.currentTimeMillis() / 1000;
        if (now % (60 * 20) == 0) {
            outlaws.tidy(second);
        }
        races.removeIf(race -> !goes(race));
    }

    /** False when nothing of it is left. */
    private boolean goes(Race race) {
        Booty booty = race.booty;
        if (booty.swims(now)) {
            Optional<Player> first = floats(race).filter(player -> takes(race, player));
            if (first.isPresent()) {
                race.scenery.remove();
                return false;
            }
        } else if (booty.gone(now) && !race.over) {
            race.over = true;
            both(
                    race,
                    (player, owns) -> player.sendMessage(Texts.text("<#8fe9ff>" + race.fish.species().label
                            + " <white>odpływa i nikt jej nie ma." + (owns ? PEACE : ""))));
        }
        if (now >= booty.begins() + BootyAct.ENDS) {
            race.scenery.remove();
            return false;
        }
        race.scenery.tick(now - booty.begins());
        if (!race.over && (now - booty.begins()) % LOOK == 0) {
            points(race);
        }
        return true;
    }

    /** What the owner of a fish reads at the end, whoever has it. */
    private static final String PEACE = " <#8df07e>Przez 15 minut nikt Cię nie zaczepi.";

    /** Tells the two it is about something. */
    private void both(Race race, BiConsumer<Player, Boolean> tells) {
        for (UUID id : List.of(race.booty.thief(), race.booty.owner())) {
            Player player = game.getServer().getPlayer(id);
            if (player != null && game.isPlaying(id)) {
                tells.accept(player, id.equals(race.booty.owner()));
            }
        }
    }

    /** Whose float lies nearest to the middle of the ring. */
    private Optional<Player> floats(Race race) {
        Booty booty = race.booty;
        Comparator<Player> nearest = Comparator.comparingDouble(player -> {
            Location at = game.angler(player).flatMap(Angler::floats).orElseThrow();
            return Math.hypot(at.getX() - booty.x(), at.getZ() - booty.z());
        });
        return world.getPlayers().stream()
                .filter(player -> game.angler(player)
                        .flatMap(Angler::floats)
                        .filter(at -> booty.near(at.getX(), at.getZ()))
                        .isPresent())
                .min(nearest);
    }

    /** The way to the fish, for everybody around who has the hands free. */
    private void points(Race race) {
        Booty booty = race.booty;
        String colour = String.format("<#%06x>", race.fish.species().rarity.colour);
        for (Player player : world.getPlayers()) {
            Location at = player.getLocation();
            double away = Math.hypot(at.getX() - booty.x(), at.getZ() - booty.z());
            if (away <= NEAR
                    && game.isPlaying(player.getUniqueId())
                    && !booty.tangled(player.getUniqueId(), now)
                    && !race.refused.contains(player.getUniqueId())
                    && !game.barters().busy(player)) {
                game.boats()
                        .tell(
                                player,
                                "<#ffe14a>" + Instruments.arrow(at.getX(), at.getZ(), at.getYaw(), booty.x(), booty.z())
                                        + " " + colour + race.fish.species().label + " <white>" + Math.round(away)
                                        + " m   <#ffe14a>" + booty.seconds(now) + " s");
            }
        }
    }

    /** Somebody was the first at a fish. False if it is not for them. */
    private boolean takes(Race race, Player player) {
        Booty booty = race.booty;
        Journal journal = game.journal(player).orElseThrow();
        Angler angler = game.angler(player).orElseThrow();
        Optional<Player> owner = Optional.ofNullable(game.getServer().getPlayer(booty.owner()))
                .filter(one -> game.isPlaying(one.getUniqueId()));
        if (owner.filter(one -> helps(race, player, one)).isPresent()) {
            returns(race, player, owner.get());
            return true;
        }
        long today = Races.today();
        Island farthest = journal.farthest();
        if (journal.allowance.left(today, farthest) <= 0) {
            if (race.refused.add(player.getUniqueId())) {
                game.boats().tell(player, "<yellow>Na dziś masz już dość ryb i muszelek od innych.");
            }
            return false;
        }
        boolean room = !journal.full();
        Journal.Haul haul = journal.plunder(Theft.stolen(booty.fish()));
        if (!haul.lost()) {
            journal.allowance.add(today, haul.fish().value(), farthest);
        }
        angler.lifts(race.fish, FishCard.stolen(race.fish, haul.fish()), Optional.of(haul), room);
        game.strays().landed(player, journal, haul.fish());
        owner.ifPresentOrElse(one -> game.save(one, player), () -> game.save(player));
        both(race, (one, owns) -> {
            if (!one.equals(player)) {
                one.sendMessage(Texts.text(
                        "<#ffd36b><nick> <white>ma teraz tę rybę: <#8fe9ff>" + race.fish.species().label + "<white>."
                                + (owns ? PEACE : ""),
                        nick(player)));
            }
        });
        return true;
    }

    /** Whether somebody pulls a fish out for its owner: they do it themselves, or one of their own does. */
    private boolean helps(Race race, Player player, Player owner) {
        return player.equals(owner)
                || !player.getUniqueId().equals(race.booty.thief())
                        && (game.boats().mates(owner).contains(player)
                                || game.crews().close(player.getUniqueId(), owner.getUniqueId()));
    }

    /** A fish is with its owner again. */
    private void returns(Race race, Player player, Player owner) {
        Catch fish = race.booty.fish();
        game.journal(owner).orElseThrow().back(fish);
        game.angler(player)
                .orElseThrow()
                .lifts(
                        race.fish,
                        FishCard.back(race.fish, fish, player.equals(owner) ? "Ciebie" : owner.getName()),
                        Optional.empty(),
                        true);
        game.save(owner);
        owner.sendMessage(Texts.text(
                (player.equals(owner)
                                ? "<#8df07e>Ryba wraca do Ciebie: "
                                : "<#ffd36b><nick> <white>wyciąga Twoją rybę: ")
                        + "<#8fe9ff>" + race.fish.species().label + "<white>." + PEACE,
                nick(player)));
        if (!player.equals(owner)) {
            game.cheers()
                    .say(
                            owner,
                            "<#8df07e><b>Ryba wraca!",
                            "<white>" + race.fish.species().label + " jest znowu u Ciebie",
                            60,
                            Cheers.Size.SMALL);
        }
        both(race, (one, owns) -> {
            if (!owns) {
                one.sendMessage(Texts.text(
                        "<#ffd36b><nick> <white>ma z powrotem swoją rybę: <#8fe9ff>" + race.fish.species().label
                                + "<white>.",
                        nick(owner)));
            }
        });
    }

    // ---------------------------------------------------------------- black flags

    @Override
    public void tick(Player player, Journal journal) {
        long left = flag(player);
        if (journal.black && left == 0) {
            player.sendMessage(
                    Texts.text("<#8df07e>Czarna flaga schodzi z masztu. <white>Znowu masz spokój jak wszyscy."));
        }
        journal.black = left > 0;
        if (left > 0) {
            signs.computeIfAbsent(player.getUniqueId(), id -> new FlagSign(game, player))
                    .tick(left);
        } else {
            lower(player);
        }
        if ((now + player.getEntityId()) % 20 == 0) {
            warn(player, journal);
        }
    }

    private void lower(Player player) {
        FlagSign sign = signs.remove(player.getUniqueId());
        if (sign != null) {
            sign.remove();
        }
    }

    /** Whoever comes far out for the first time reads what can happen there, if anybody is there who could do it. */
    private void warn(Player player, Journal journal) {
        UUID id = player.getUniqueId();
        if (warned.contains(id)
                || !Voyage.knows(journal, Theft.FROM)
                || !game.boats().aboard(player)
                || !wild(player.getLocation())
                || world.getPlayers().stream()
                        .noneMatch(other -> !other.equals(player)
                                && game.journal(other)
                                        .filter(theirs -> Voyage.knows(theirs, Theft.FROM))
                                        .isPresent()
                                && !game.crews().close(id, other.getUniqueId()))) {
            return;
        }
        warned.add(id);
        player.sendMessage(Texts.text(
                "<#6fc6ff><b>Głębina!</b> <white>Tak daleko od brzegu ktoś może zaczepić Cię wędką i wyrwać jedną rybę, "
                        + "a Ty możesz zaczepić kogoś. <#ffd36b>Ryby z gwiazdką są bezpieczne. <white>Przy wyspach i przystaniach, "
                        + "na eventach i wśród znajomych nikt nic nie traci."));
    }

    @Override
    public void leave(Player player) {
        UUID id = player.getUniqueId();
        lower(player);
        warned.remove(id);
        taught.remove(id);
        if (!game.isEnabled()) {
            // The server stops: nobody can be the first any more.
            for (Race race : List.copyOf(races)) {
                if (race.booty.owner().equals(id) && !race.over) {
                    game.journal(player).ifPresent(journal -> journal.back(race.booty.fish()));
                    race.scenery.remove();
                    races.remove(race);
                }
            }
        }
    }

    @Override
    public void close() {
        races.forEach(race -> race.scenery.remove());
        races.clear();
        signs.values().forEach(FlagSign::remove);
        signs.clear();
    }

    // ---------------------------------------------------------------- to try it out alone

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> commands() {
        return List.of(Commands.literal("kradziez")
                .requires(source -> source.getSender().hasPermission(UnderConstruction.ENTER))
                .then(Commands.literal("flaga")
                        .executes(context -> tries(context.getSource(), player -> raise(player, Theft.FLAG)))
                        .then(Commands.argument("minuty", IntegerArgumentType.integer(0, 60))
                                .executes(context -> {
                                    int minutes = IntegerArgumentType.getInteger(context, "minuty");
                                    return tries(context.getSource(), player -> raise(player, minutes * 60));
                                })))
                .then(Commands.literal("ryba").executes(context -> tries(context.getSource(), this::drops))));
    }

    private int tries(CommandSourceStack source, Consumer<Player> what) {
        if (source.getExecutor() instanceof Player player && game.isPlaying(player.getUniqueId())) {
            what.accept(player);
        } else {
            source.getSender().sendMessage(Texts.text("<red>Najpierw wejdź na łowisko: <yellow>/lowisko"));
        }
        return 1;
    }

    private void raise(Player player, int seconds) {
        outlaws.flag(player.getUniqueId(), seconds, second);
        player.sendMessage(Texts.text(
                seconds == 0
                        ? "<green>Czarna flaga schodzi z masztu."
                        : "<green>Masz czarną flagę na " + Errand.minutes(seconds) + "."));
    }

    /** A fish of nobody falls into the water in front of a player. */
    private void drops(Player player) {
        Location eye = player.getEyeLocation();
        double yaw = Math.toRadians(eye.getYaw());
        for (int far = 8; far <= Booty.FAR; far++) {
            double x = eye.getX() - Math.sin(yaw) * far;
            double z = eye.getZ() + Math.cos(yaw) * far;
            if (free(x, z, Booty.RING, player)) {
                Island island = game.journal(player).map(Journal::farthest).orElse(Island.PORT);
                Fish fish = Fish.roll(island, Rarity.RZADKA, random);
                Catch note = new Catch(
                        fish.species().id(),
                        island,
                        fish.species().rarity,
                        (int) Math.round(fish.kilograms() * 1000),
                        Prices.share(fish),
                        fish.mutation(),
                        false,
                        false);
                begins(new Booty(NOBODY, NOBODY, note, x, z, now), fish, eye);
                return;
            }
        }
        player.sendMessage(Texts.text("<yellow>Popatrz na wolną wodę i spróbuj jeszcze raz."));
    }
}
