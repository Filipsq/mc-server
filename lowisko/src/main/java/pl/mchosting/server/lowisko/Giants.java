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
import java.util.logging.Level;
import java.util.random.RandomGenerator;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import pl.mchosting.server.api.UnderConstruction;

/** The big fish of the sea: how many there are, who gets one on the line and what the picture with it brings. */
final class Giants implements Part, Shoal {

    /** Of every kind so many swim in the waters of its island, and in the open sea between them. */
    private static final int AT_AN_ISLAND = 2;

    private static final int AT_SEA = 3;

    /** Every picture of a kind after the first brings this part of its shells. */
    static final int AGAIN = 5;

    /** Kinds of big fish for the rod of the titan. */
    static final int KINDS = 10;

    private final LowiskoPlugin game;
    private final RandomGenerator random = RandomGenerator.getDefault();
    private final List<Beast> beasts = new ArrayList<>();
    private final Map<UUID, Photo> photos = new HashMap<>();

    /** Staff who called a fish to try it out: for them it also comes to a float thrown from a pier. */
    private final Set<UUID> trying = new HashSet<>();

    private World world;

    Giants(LowiskoPlugin game) {
        this.game = game;
    }

    @Override
    public void open(World opened) {
        world = opened;
        for (Giant giant : Giant.values()) {
            int many = giant == Giant.LEWIATAN ? 0 : giant.island == null ? AT_SEA : AT_AN_ISLAND;
            for (int i = 0; i < many; i++) {
                beasts.add(born(giant));
            }
        }
    }

    private Beast born(Giant giant) {
        return new Beast(this, world, giant, Swim.anywhere(giant, random), random);
    }

    Plugin plugin() {
        return game;
    }

    Deck deck() {
        return game.deck();
    }

    @Override
    public void tick() {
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
        photos.values().removeIf(photo -> !photo.tick());
    }

    @Override
    public void leave(Player player) {
        trying.remove(player.getUniqueId());
        Photo photo = photos.remove(player.getUniqueId());
        if (photo != null) {
            photo.remove();
        }
    }

    @Override
    public void close() {
        beasts.forEach(Beast::clear);
        beasts.clear();
        photos.values().forEach(Photo::remove);
        photos.clear();
    }

    @Override
    public List<Shadow> near(double x, double z, double range) {
        return beasts.stream()
                .filter(beast -> Math.hypot(beast.x() - x, beast.z() - z) <= range)
                .sorted(Comparator.comparingDouble(beast -> Math.hypot(beast.x() - x, beast.z() - z)))
                .map(beast -> new Shadow(beast.giant, beast.x(), beast.z()))
                .toList();
    }

    /** A float lies in the water: has a big fish seen it? Only from a boat; at the pier they never come so near. */
    Optional<Duel> tempt(Angler angler, Player player, Journal journal, FightLevel level, FishHook hook) {
        if (!deck().aboard(player) && !trying.contains(player.getUniqueId())) {
            return Optional.empty();
        }
        Location at = hook.getLocation();
        Beast nearest = null;
        for (Beast beast : beasts) {
            if (beast.notices(at.getX(), at.getZ()) && (nearest == null || away(beast, at) < away(nearest, at))) {
                nearest = beast;
            }
        }
        if (nearest == null) {
            return Optional.empty();
        }
        Duel duel = new Duel(angler, player, journal, hook, level, nearest);
        nearest.lure(duel);
        return Optional.of(duel);
    }

    private static double away(Beast beast, Location at) {
        return Math.hypot(beast.x() - at.getX(), beast.z() - at.getZ());
    }

    /** The fish is tired out: everybody on the line gets shells and their record, at once and for sure. */
    void reward(Beast beast) {
        for (Duel duel : beast.duels()) {
            Journal journal = duel.journal;
            int kilograms = beast.giant.weigh(random);
            Integer before = journal.giants.get(beast.giant);
            boolean first = before == null;
            boolean record = !first && kilograms > before;
            long shells = first ? beast.giant.shells : beast.giant.shells / AGAIN;
            journal.giants.merge(beast.giant, kilograms, Math::max);
            journal.purse = journal.purse.plus(shells);
            Optional<Rod> rod = Optional.empty();
            if (journal.giants.size() >= KINDS && !journal.rods.contains(Rod.TYTANA)) {
                Shop.give(journal, Rod.TYTANA);
                rod = Optional.of(Rod.TYTANA);
            }
            game.save(duel.player);
            Photo old = photos.put(
                    duel.player.getUniqueId(),
                    new Photo(game, duel.player, beast.giant, kilograms, first, record, shells, rod));
            if (old != null) {
                old.remove();
            }
        }
    }

    /** The camera clicks: now everybody sees their card. */
    void flash(Beast beast) {
        for (Duel duel : beast.duels()) {
            Photo photo = photos.get(duel.player.getUniqueId());
            if (photo != null) {
                photo.show(beast.middle());
            }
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
                .filter(each -> each.id().equals(id))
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

    Beast place(Player player, Giant giant) {
        Beast beast = beasts.stream()
                .filter(each -> each.giant == giant && each.duels().isEmpty())
                .findFirst()
                .orElseGet(() -> {
                    Beast fresh = born(giant);
                    beasts.add(fresh);
                    return fresh;
                });
        double look = Math.toRadians(-player.getYaw());
        double far = 11 + giant.length * 0.5;
        beast.place(player.getX() + Math.sin(look) * far, player.getZ() + Math.cos(look) * far, look + Math.PI / 2);
        return beast;
    }
}
