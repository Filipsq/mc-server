package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

/**
 * Every window can be painted, whatever a player has: the pack holds all its pictures, and its letters at every height. What is
 * missing would show only in the game, as a button that does nothing.
 */
final class WindowTest {

    private static final int PLAYERS = 40;

    private static final Player PLAYER = player(new UUID(1, 1));

    /** Somebody who has loaded the pack and stands in the port. */
    static Player player(UUID id) {
        return (Player) Proxy.newProxyInstance(
                WindowTest.class.getClassLoader(),
                new Class<?>[] {Player.class},
                (self, method, args) -> switch (method.getName()) {
                    case "hasResourcePack" -> true;
                    case "getUniqueId" -> id;
                    case "getX", "getZ" -> 0.0;
                    case "getLocation" -> new Location(null, 0, 64, 0);
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    /** A trade that stands still. */
    private record Still(Barter barter, int now) implements BarterWindow.Table {

        @Override
        public void paint(BarterWindow clicked) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void changed(BarterWindow clicked, Sound sound, float pitch) {
            throw new UnsupportedOperationException();
        }
    }

    static Journal somebody(Random random) {
        Journal journal = GainsTest.somebody(random);
        journal.purse = new Purse((long) Math.pow(10, random.nextDouble(9)));
        for (int i = random.nextInt(60); i > 0; i--) {
            Island island = Island.values()[random.nextInt(Island.values().length)];
            Rarity rarity = Rarity.values()[random.nextInt(Rarity.values().length)];
            List<Species> species = Species.of(island, rarity);
            journal.net.add(new Catch(
                    species.get(random.nextInt(species.size())).id(),
                    island,
                    rarity,
                    random.nextInt(1, 90_000),
                    100,
                    random.nextInt(4) > 0
                            ? Optional.empty()
                            : Optional.of(Mutation.values()[random.nextInt(Mutation.values().length)]),
                    random.nextBoolean(),
                    random.nextBoolean()));
        }
        return journal;
    }

    /** A new player at every step of the lessons, and many who have more or less of everything. */
    private static List<Journal> players() {
        List<Journal> all = new ArrayList<>();
        for (Course.Step step : Course.Step.values()) {
            Journal learner = new Journal();
            Course.skip(learner, step);
            all.add(learner);
        }
        for (int i = 0; i < PLAYERS; i++) {
            all.add(somebody(new Random(i)));
        }
        return all;
    }

    static void paint(Window window) {
        WindowArt art = new WindowArt();
        assertDoesNotThrow(
                () -> {
                    window.name();
                    art.text(WindowArt.Size.S, 23, 10, window.under(), WindowArt.WHITE);
                    window.corner(art);
                    window.paint(art);
                    art.title();
                },
                () -> window.getClass().getSimpleName());
    }

    @Test
    void theBoatOfEveryPlayer() {
        for (Journal journal : players()) {
            for (Trophy trophy : Trophy.values()) {
                paint(TrophyWindow.of(null, PLAYER, journal, trophy));
            }
            for (Animal animal : Animal.values()) {
                paint(AnimalWindow.of(null, PLAYER, journal, animal));
            }
            paint(new StatWindow(null, PLAYER, journal));
        }
    }

    @Test
    void everyStepOfATrade() {
        for (int seed = 0; seed < PLAYERS; seed++) {
            Random random = new Random(seed);
            Journal one = somebody(random);
            Journal two = somebody(random);
            Barter barter = new Barter(one, two, 20_000);
            for (int now = 0; now < 1_200; now += random.nextInt(1, 30)) {
                Barter.Side side = random.nextBoolean() ? barter.one : barter.two;
                List<Barter.Thing> rest = side.rest();
                switch (random.nextInt(6)) {
                    case 0, 1 -> {
                        if (!rest.isEmpty()) {
                            barter.lay(side, rest.get(random.nextInt(rest.size())), now);
                        }
                    }
                    case 2 -> barter.pay(side, random.nextInt(-2_000, 5_000), now);
                    case 3 -> barter.take(side, random.nextInt(6), now);
                    default -> barter.agree(side, random.nextInt(5) > 0, now);
                }
                Still table = new Still(barter, now);
                paint(new BarterWindow(null, PLAYER, one, table, barter.one, "WWWWWWWWWWWWWWWW"));
                paint(new BarterWindow(null, PLAYER, two, table, barter.two, "Ala"));
            }
        }
    }

    @Test
    void theAlbum() {
        for (Journal journal : players()) {
            for (Page page : Page.values()) {
                paint(new PageWindow(null, PLAYER, journal, page));
                Species.of(page).forEach(species -> paint(new SpeciesWindow(null, PLAYER, journal, species)));
            }
            paint(new GiantsWindow(null, PLAYER, journal));
            paint(new PlacesWindow(null, PLAYER, journal));
            paint(new KlaserWindow(null, PLAYER, journal, null));
            paint(new RelicWindow(null, PLAYER, journal, null));
        }
    }

    @Test
    void theShops() {
        for (Journal journal : players()) {
            for (Boat boat : Boat.values()) {
                paint(BoatWindow.boats(null, PLAYER, journal, Counter.SHOP, boat));
                paint(BoatWindow.boats(null, PLAYER, journal, Counter.BAG, boat));
            }
            for (Bag bag : Bag.values()) {
                paint(new BagWindow(null, PLAYER, journal, bag, null));
            }
            for (Counter counter : List.of(Counter.SHOP, Counter.BAG)) {
                for (Rod rod : Rod.values()) {
                    paint(new RodWindow(null, PLAYER, journal, counter, rod, false));
                    paint(new RodWindow(null, PLAYER, journal, counter, rod, true));
                }
                for (Lure lure : Lure.values()) {
                    paint(new LureWindow(null, PLAYER, journal, counter, lure));
                }
                for (Groundbait kind : Groundbait.values()) {
                    paint(new GroundbaitWindow(null, PLAYER, journal, counter, kind, null));
                }
                for (Thrower tool : Thrower.values()) {
                    paint(new GroundbaitWindow(null, PLAYER, journal, counter, null, tool));
                }
                paint(new RodWindow(null, PLAYER, journal, counter, null, false));
                paint(new LureWindow(null, PLAYER, journal, counter, null));
                paint(new GroundbaitWindow(null, PLAYER, journal, counter, null, null));
            }
            for (int page = 0; page < 3; page++) {
                paint(new NetWindow(null, PLAYER, journal, Counter.SHOP, page));
                paint(new NetWindow(null, PLAYER, journal, Counter.BAG, page));
            }
            for (Boat boat : journal.boats) {
                Paintwork.canvas(journal, boat)
                        .ifPresent(canvas ->
                                paint(new PaintWindow(null, PLAYER, journal, PaintTrial.of(journal, canvas), null)));
            }
        }
    }

    @Test
    void theRest() {
        for (Journal journal : players()) {
            for (Skill skill : Skill.values()) {
                paint(new SkillWindow(null, PLAYER, journal, skill, null));
            }
            for (Wish wish : Wish.values()) {
                paint(new WishWindow(null, PLAYER, journal, wish));
            }
            paint(new TavernWindow(null, PLAYER, journal));
            paint(new HomeWindow(null, PLAYER, journal, false));
            paint(new HomeWindow(null, PLAYER, journal, true));
            paint(new TankWindow(null, PLAYER, journal, 0, 0));
            Home home = new Home();
            home.stage = Stage.MOST;
            home.fish.addAll(journal.net.subList(0, Math.min(home.room(), journal.net.size())));
            Tenant host = new Tenant(new UUID(2, 2), "WWWWWWWWWWWWWWWW", null, home);
            host.relics = List.copyOf(journal.hoard.relics);
            paint(new GuestWindow(null, PLAYER, journal, host));
        }
    }

    @Test
    void theWaysOfTheBell() {
        for (Journal journal : players()) {
            for (Travel.Stop stop : Travel.Stop.values()) {
                paint(new TravelWindow(null, PLAYER, journal, Optional.of(stop), 12_345, false));
            }
            paint(new TravelWindow(null, PLAYER, journal, Optional.empty(), 0, true));
            journal.travels = Optional.of(Travel.Paid.MUSZELKI);
            paint(new TravelWindow(null, PLAYER, journal, Optional.empty(), 0, false));
        }
    }
}
