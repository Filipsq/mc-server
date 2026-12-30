package pl.mchosting.server.lowisko;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * The cook in the tavern of every settlement: brings the orders of a new day, tells when a caught fish goes into one of the
 * dishes and takes what was brought. The rules are in {@link Tavern}.
 */
final class Innkeeper implements Part {

    /** Where he stands behind the bar, counted from the middle of the settlement. */
    static final Square.Seller PLACE = new Square.Seller(Isle.Role.KARCZMARZ, 55.5, -61.9);

    /** So near one has to be to hand something over. */
    private static final double NEAR = 14;

    /** Ticks between two looks at whether a new day has come. */
    private static final int DAY = 20 * 10;

    private final LowiskoPlugin game;
    private final List<Potluck> flying = new ArrayList<>();

    Innkeeper(LowiskoPlugin game) {
        this.game = game;
    }

    /** Whether a player stands in the tavern of a settlement. */
    static boolean near(Player player) {
        Location at = player.getLocation();
        return Lagoon.here(at.getX())
                && Math.hypot(at.getX() - Lagoon.middle(Lagoon.number(at.getX())) - PLACE.x(), at.getZ() - PLACE.z())
                        < NEAR;
    }

    /** At the bar between two stools, looking at the cook. */
    static Location guest(World world, int settlement) {
        return new Location(world, Lagoon.middle(settlement) + 57, Harbour.DECK + 1, -58.8, 154, 0);
    }

    @Override
    public void join(Player player, Journal journal) {
        freshen(player, journal);
    }

    @Override
    public void tick(Player player, Journal journal) {
        if ((game.getServer().getCurrentTick() + player.getEntityId()) % DAY == 0) {
            freshen(player, journal);
        }
    }

    @Override
    public void tick() {
        flying.removeIf(one -> !one.tick());
    }

    @Override
    public void close() {
        flying.forEach(Potluck::remove);
        flying.clear();
    }

    private void freshen(Player player, Journal journal) {
        boolean first = journal.tavern.orders().isEmpty();
        // Whoever still learns has the first dish to think of, and something else after it.
        if (game.lessons().guides(player) || !Tavern.refresh(journal, Races.today())) {
            return;
        }
        if (first) {
            game.cheers()
                    .say(
                            player,
                            "<#ffb35c><b>Tawerna zaprasza!",
                            "<white>Karczmarz płaci więcej za ryby na dania",
                            80,
                            Cheers.Size.BIG);
        }
        player.sendMessage(Texts.text("<#ffb35c>★ <b>Tawerna:</b> <white>karczmarz ma dziś dla Ciebie trzy zamówienia. "
                + "<click:run_command:'/lowisko tawerna'><yellow><u>Zobacz</u></yellow></click>"));
    }

    /** A fish is on board: says so if one of the dishes has waited for it. */
    void landed(Player player, Journal journal, Catch fish) {
        Tavern.closer(journal, fish).ifPresent(place -> {
            Tavern.Order order = journal.tavern.orders().get(place);
            int has = Tavern.plan(journal).get(place).size();
            boolean whole = has == order.count();
            player.sendMessage(Texts.text("<#ffb35c>◆ Dla karczmarza: <white>" + order.label() + " <gray>(" + has
                    + " z " + order.count() + ")" + (whole ? " <#6beb6b>Masz wszystko!" : "")));
            if (whole) {
                game.cheers()
                        .say(
                                player,
                                "<#ffb35c><b>Masz wszystko!",
                                "<white>" + order.label() + ". Zawieź do <yellow>tawerny",
                                64,
                                Cheers.Size.BIG);
            }
        });
    }

    /** The fish for these dishes go over the counter. */
    void serve(Player player, Journal journal, List<Integer> places) {
        List<Tavern.Served> served = new ArrayList<>();
        for (int place : places) {
            Tavern.give(journal, place, ThreadLocalRandom.current()).ifPresent(served::add);
        }
        if (served.isEmpty()) {
            return;
        }
        player.closeInventory();
        List<Catch> fish = served.stream().flatMap(one -> one.fish().stream()).toList();
        flying.add(new Potluck(game, player, fish));
        long shells = served.stream().mapToLong(one -> one.price() + one.tip()).sum();
        game.cheers()
                .say(
                        player,
                        "<#ffc93c><b>+" + Words.shells(shells),
                        served.size() == 1
                                ? "<white>" + served.getFirst().order().label() + ". Pycha!"
                                : "<white>Podane dania: " + served.size() + ". Pycha!",
                        60,
                        Cheers.Size.BIG);
        served.forEach(one -> one.map().ifPresent(spot -> map(player, spot)));
        game.practise(
                player,
                served.stream()
                        .mapToInt(one -> one.order().dish().want.practice)
                        .sum());
        Tasks.settle(journal).forEach(prize -> game.cheers().prize(player, prize));
        game.save(player);
    }

    private void map(Player player, Spot spot) {
        game.cheers()
                .say(
                        player,
                        "<#ffb35c><b>Mapa skarbu!",
                        "<white>" + spot.island().label + ". <gray>Weź mapę do ręki i kliknij",
                        80,
                        Cheers.Size.BIG);
    }

    /** The player came to the counter or asked with the command. */
    void open(Player player, Journal journal) {
        freshen(player, journal);
        // The card may have been full while there was no room for the map.
        Tavern.map(journal, ThreadLocalRandom.current()).ifPresent(spot -> {
            map(player, spot);
            game.save(player);
        });
        new TavernWindow(game, player, journal).open();
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> commands() {
        return List.of(Commands.literal("tawerna").executes(context -> {
            if (context.getSource().getExecutor() instanceof Player player) {
                game.journal(player)
                        .ifPresentOrElse(
                                journal -> {
                                    if (game.angler(player).filter(Angler::busy).isPresent()) {
                                        player.sendMessage(Texts.text("<yellow>Najpierw wyciągnij rybę."));
                                    } else {
                                        open(player, journal);
                                    }
                                },
                                () -> player.sendMessage(
                                        Texts.text("<red>Najpierw wejdź na łowisko: <yellow>/lowisko")));
            }
            return 1;
        }));
    }
}
