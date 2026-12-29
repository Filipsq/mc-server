package pl.mchosting.server.lowisko;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.random.RandomGenerator;
import java.util.stream.IntStream;

/**
 * The tavern of the settlements: a part of the {@link Journal}. Every day the cook asks for fish for three dishes. The first
 * two are made of fish of one island, and not of the farthest one, so that the old waters stay worth a visit; the third can be
 * caught anywhere. A dish brings the price of its fish, a tip and a stamp, and a card full of stamps is a treasure map. Who
 * stays away loses nothing: early in the morning there are other orders, the stamps stay.
 */
final class Tavern {

    /** Stamps on a full card. */
    static final int CARD = 9;

    /** One in so many fish of the right island and rarity is the one the cook waits for: he knows where it feeds. */
    static final int HELP = 3;

    /** The hard ones, one of them for the third dish of a day. */
    private static final List<Dish.Want> HARD =
            List.of(Dish.Want.RZADKIE, Dish.Want.EPICKA, Dish.Want.WIELKA, Dish.Want.MUTACJA);

    /**
     * One dish of today.
     *
     * @param island whose fish it takes, or null for those of all waters
     * @param species the fish of a {@link Dish.Want#GATUNEK}, or null
     */
    record Order(Dish dish, Island island, Species species, boolean done) {

        /** So many fish have to be brought. */
        int count() {
            return species != null && species.rarity != Rarity.ZWYKLA ? 1 : dish.want.count;
        }

        /** "Zupa rybna", "Stary But w koperku". */
        String label() {
            return species == null ? dish.label : species.label + " " + dish.label;
        }

        /** Whether a fish can go into this dish, whoever wants to keep it. */
        boolean fits(Catch fish) {
            return switch (dish.want) {
                case WYSPA ->
                    Species.of(fish.species())
                            .filter(kind -> kind.page() == Page.of(island))
                            .isPresent();
                case GATUNEK -> fish.species().equals(species.id());
                case RZADKIE ->
                    fish.rarity().compareTo(Rarity.RZADKA) >= 0 && fish.rarity().compareTo(Rarity.EPICKA) <= 0;
                case EPICKA ->
                    fish.rarity().compareTo(Rarity.BARDZO_RZADKA) >= 0
                            && fish.rarity().compareTo(Rarity.EPICKA) <= 0;
                case WIELKA -> fish.weight().compareTo(Weight.WIELKA) >= 0;
                case MUTACJA -> fish.mutation().isPresent();
            };
        }

        /** The cook takes no fish with a star; only one with a mutation always has one. */
        private boolean takes(Catch fish) {
            return fits(fish) && (!fish.star() || dish.want == Dish.Want.MUTACJA);
        }

        private Order served() {
            return new Order(dish, island, species, true);
        }
    }

    /**
     * A dish is on the table; everything in it was given already but the experience.
     *
     * @param price for the fish, the same as from the fisherman
     * @param map the card was full, and this is where the map leads
     */
    record Served(Order order, List<Catch> fish, long price, long tip, Optional<Spot> map) {}

    /** The day of these orders, counted as for {@link Bait#refresh}. */
    private long day = -1;

    private final List<Order> orders = new ArrayList<>();

    /** More than {@link #CARD} only while there is no room for another map. */
    private int stamps;

    /** Dishes served, ever. */
    private int dishes;

    /** The orders of today, from the easiest to the hardest; none before the first tasks of a new player are done. */
    List<Order> orders() {
        return List.copyOf(orders);
    }

    int stamps() {
        return stamps;
    }

    int dishes() {
        return dishes;
    }

    /** Orders of today that are not served yet. */
    int open() {
        return (int) orders.stream().filter(order -> !order.done).count();
    }

    /**
     * Call it when a player comes in and while they play.
     *
     * @return true if there are new orders
     */
    static boolean refresh(Journal journal, long day) {
        Tavern tavern = journal.tavern;
        // The day never goes back, so a clock that is set back gives nothing. Whoever still learns has one dish first.
        boolean learns = !journal.schooling.course().over() && tavern.dishes == 0;
        if (day <= tavern.day || learns || Tasks.next(journal).isPresent()) {
            return false;
        }
        tavern.day = day;
        tavern.orders.clear();
        tavern.orders.addAll(menu(journal, day));
        release(journal);
        keep(journal);
        return true;
    }

    /** Before the dishes of a day there is one easy one for somebody who still learns, see {@link Course}. */
    static void first(Journal journal) {
        Tavern tavern = journal.tavern;
        if (tavern.orders.isEmpty()) {
            tavern.orders.add(new Order(Dish.ZUPA, Island.PORT, null, false));
            keep(journal);
        }
    }

    /** The same for everybody who knows the same islands: they can talk about it and help each other. */
    private static List<Order> menu(Journal journal, long day) {
        RandomGenerator random = new SplittableRandom(day);
        List<Island> known = Arrays.stream(Island.values())
                .filter(island -> Voyage.knows(journal, island))
                .toList();
        List<Island> old = known.stream()
                .filter(island -> known.size() == 1 || island != journal.farthest())
                .toList();
        Island island = any(old, random);
        Dish easy = any(Dish.Want.WYSPA.dishes(), random);
        Dish middle = any(Dish.Want.GATUNEK.dishes(), random);
        Species species = any(
                Species.of(island).stream()
                        .filter(kind -> kind.rarity.compareTo(Rarity.NIEZWYKLA) <= 0)
                        .toList(),
                random);
        Dish hard = any(any(HARD, random).dishes(), random);
        return List.of(
                new Order(easy, island, null, false),
                new Order(middle, island, species, false),
                new Order(hard, null, null, false));
    }

    private static <T> T any(List<T> list, RandomGenerator random) {
        return list.get(random.nextInt(list.size()));
    }

    /**
     * Which fish on board go into which dish: a list for every order, never longer than what it needs, and empty for one
     * that is served. No fish is in two of them; the hard ones choose first. Those kept for the cook go first and then
     * the cheapest.
     */
    static List<List<Catch>> plan(Journal journal) {
        return plan(journal.tavern.orders, journal.net);
    }

    private static List<List<Catch>> plan(List<Order> orders, List<Catch> net) {
        Set<Integer> taken = new HashSet<>();
        List<List<Catch>> plan = new ArrayList<>();
        for (int i = orders.size() - 1; i >= 0; i--) {
            Order order = orders.get(i);
            List<Integer> places = order.done
                    ? List.of()
                    : IntStream.range(0, net.size())
                            .boxed()
                            .filter(place -> !taken.contains(place) && order.takes(net.get(place)))
                            .sorted(Comparator.comparing(
                                            (Integer place) -> !net.get(place).ordered())
                                    .thenComparingLong(place -> net.get(place).value()))
                            .limit(order.count())
                            .toList();
            taken.addAll(places);
            plan.addFirst(places.stream().map(net::get).toList());
        }
        return plan;
    }

    /** The place of the order that has come one fish closer with the one that has just been landed. */
    static OptionalInt closer(Journal journal, Catch landed) {
        List<List<Catch>> now = plan(journal);
        List<List<Catch>> before = plan(
                journal.tavern.orders,
                journal.net.stream().filter(fish -> fish != landed).toList());
        return IntStream.range(0, now.size())
                .filter(i -> now.get(i).size() > before.get(i).size())
                .findFirst();
    }

    /** Whether everything for one of the open dishes is on board. */
    static boolean ready(Journal journal) {
        List<List<Catch>> plan = plan(journal);
        return IntStream.range(0, plan.size())
                .anyMatch(i -> !plan.get(i).isEmpty()
                        && plan.get(i).size() == journal.tavern.orders.get(i).count());
    }

    /** Whether one of the open dishes still lacks this fish; ask before it is with the others. */
    static boolean lacks(Journal journal, Catch fish) {
        List<Order> orders = journal.tavern.orders;
        List<List<Catch>> plan = plan(journal);
        return IntStream.range(0, orders.size())
                .anyMatch(i -> !orders.get(i).done
                        && orders.get(i).takes(fish)
                        && plan.get(i).size() < orders.get(i).count());
    }

    /** The fish the cook waits for bites more often than others of its kind, as long as there are not enough on board. */
    static Fish lures(Journal journal, Fish fish, RandomGenerator random) {
        List<Order> orders = journal.tavern.orders;
        for (int i = 0; i < orders.size(); i++) {
            Species wanted = orders.get(i).species;
            if (wanted != null
                    && !orders.get(i).done
                    && wanted.island == fish.species().island
                    && wanted.rarity == fish.species().rarity
                    && plan(journal).get(i).size() < orders.get(i).count()
                    && random.nextInt(HELP) == 0) {
                return Fish.of(wanted, fish.mutation(), fish.share());
            }
        }
        return fish;
    }

    /** What the cook gives this player for a dish besides the price of the fish: more for who has been farther. */
    static long tip(Journal journal, Order order) {
        return Track.of(journal.farthest()).prize * order.dish.want.tip / 100;
    }

    /** What the player gets for these fish and the dish together. */
    static long pays(Journal journal, Order order, List<Catch> fish) {
        return tip(journal, order)
                + fish.stream().mapToLong(one -> Shop.pays(journal, one)).sum();
    }

    /** The player hands over the fish for one dish; empty if some are missing. */
    static Optional<Served> give(Journal journal, int place, RandomGenerator random) {
        Tavern tavern = journal.tavern;
        Order order = tavern.orders.get(place);
        List<Catch> fish = plan(journal).get(place);
        if (order.done || fish.size() < order.count()) {
            return Optional.empty();
        }
        long price = 0;
        for (Catch one : fish) {
            price += Shop.sell(journal, journal.net.indexOf(one));
        }
        long tip = tip(journal, order);
        journal.purse = journal.purse.plus(tip);
        tavern.orders.set(place, order.served());
        tavern.stamps++;
        tavern.dishes++;
        release(journal);
        return Optional.of(new Served(order, fish, price, tip, map(journal, random)));
    }

    /** A full card is a treasure map; without room for one it waits. */
    static Optional<Spot> map(Journal journal, RandomGenerator random) {
        Optional<Spot> map = journal.tavern.stamps >= CARD ? Loot.map(journal, random) : Optional.empty();
        map.ifPresent(spot -> journal.tavern.stamps -= CARD);
        return map;
    }

    /** Fish that were kept for a dish nobody waits for any more are sold with the others again. */
    static void release(Journal journal) {
        journal.net.replaceAll(fish ->
                fish.ordered() && journal.tavern.orders.stream().noneMatch(order -> !order.done && order.takes(fish))
                        ? fish.ordered(false)
                        : fish);
    }

    /** Fish that were on board before the dishes were known wait for the cook, too, or "sell all" would take them. */
    private static void keep(Journal journal) {
        plan(journal).stream()
                .flatMap(List::stream)
                .filter(fish -> !fish.star())
                .forEach(fish -> {
                    int place = journal.net.indexOf(fish);
                    if (place >= 0) {
                        journal.net.set(place, fish.ordered(true));
                    }
                });
    }

    JsonObject write() {
        JsonObject out = new JsonObject();
        out.addProperty("day", day);
        JsonArray list = new JsonArray();
        for (Order order : orders) {
            JsonObject one = new JsonObject();
            one.addProperty("dish", order.dish.name().toLowerCase(Locale.ROOT));
            if (order.species != null) {
                one.addProperty("species", order.species.id());
            } else if (order.island != null) {
                one.addProperty("island", order.island.id());
            }
            one.addProperty("done", order.done);
            list.add(one);
        }
        out.add("orders", list);
        out.addProperty("stamps", stamps);
        out.addProperty("dishes", dishes);
        return out;
    }

    /** Never throws; what cannot be read is counted in {@code in} and left out. */
    static Tavern read(Journal.Parts in) {
        Tavern tavern = new Tavern();
        tavern.day = in.whole("day", -1, Long.MAX_VALUE, -1);
        for (JsonElement one : in.list("orders")) {
            Optional<Order> order =
                    one.isJsonObject() ? order(new Journal.Parts(one.getAsJsonObject())) : Optional.empty();
            order.ifPresent(tavern.orders::add);
            if (order.isEmpty()) {
                in.repaired++;
            }
        }
        tavern.stamps = (int) in.whole("stamps", 0, Integer.MAX_VALUE, 0);
        tavern.dishes = (int) in.whole("dishes", 0, Integer.MAX_VALUE, 0);
        return tavern;
    }

    private static Optional<Order> order(Journal.Parts one) {
        Optional<Dish> dish = one.one("dish", Dish.class);
        Optional<Species> species = one.one("species", Species.class);
        Optional<Island> island = species.map(kind -> kind.island).or(() -> one.one("island", Island.class));
        boolean done = one.flag("done");
        boolean whole = dish.isPresent()
                && species.isPresent() == (dish.get().want == Dish.Want.GATUNEK)
                && island.isPresent() == !HARD.contains(dish.get().want);
        return one.repaired == 0 && whole
                ? Optional.of(new Order(dish.get(), island.orElse(null), species.orElse(null), done))
                : Optional.empty();
    }
}
