package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.TreeMap;
import java.util.function.ToLongFunction;

/**
 * A player made of numbers: fishes, sells, saves for the next boat, buys the rod of every new island and small things on
 * the way, sails on as soon as the boat can. The rolls are those of the game ({@link Journal#bite}, {@link
 * Mutation#roll}, {@link Fish#of}); the times are those of {@code Angler} and of the careful hand of {@code ReelTest},
 * made longer for a child. {@link Prices2} holds the prices, so other tables can be tried without touching the game.
 */
final class GrowthSim {

    /**
     * How somebody plays.
     *
     * @param fight how many times longer a fight takes than for the hand of {@code ReelTest}
     * @param quick percent of bites answered fast enough for the better start
     * @param lost percent of fights that are lost
     * @param missed percent of bites that are not answered at all
     * @param idle percent of extra time for talking, looking around and playing about
     * @param curious how many blocks away from the shortest way every trip goes, for things seen on the horizon
     */
    record Hands(String label, double fight, int quick, int lost, int missed, int idle, int curious) {}

    static final Hands USUAL = new Hands("zwykły gracz", 1.5, 80, 5, 5, 15, 120);
    static final Hands CLUMSY = new Hands("gra słabo (traci 30% ryb)", 2.0, 40, 30, 15, 30, 120);
    static final Hands SKILLED = new Hands("gra świetnie", 1.1, 95, 1, 1, 0, 60);

    /** The prices and the worth of fish that are tried. */
    record Prices2(String label, Map<Enum<?>, Long> changed, Map<Island, Integer> worth) {

        static final Prices2 GAME = new Prices2("jak w grze", Map.of(), Map.of());

        /** What the notes recommend. */
        static final Prices2 BETTER = new Prices2(
                "propozycja",
                Map.ofEntries(
                        Map.entry(Boat.ZAGLOWKA, 3_200L),
                        Map.entry(Boat.KUTER, 5_500L),
                        Map.entry(Boat.PAROWIEC, 30_000L),
                        Map.entry(Boat.FREGATA, 125_000L),
                        Map.entry(Rod.KORALOWA, 3_000L),
                        Map.entry(Rod.PODWOJNA, 3_600L),
                        Map.entry(Rod.PERLOWA, 4_500L),
                        Map.entry(Rod.LODOWA, 11_000L),
                        Map.entry(Rod.WIELORYBNIKA, 14_000L),
                        Map.entry(Rod.MAGNETYCZNA, 17_000L),
                        Map.entry(Rod.MAGMOWA, 40_000L),
                        Map.entry(Rod.OBSYDIANOWA, 48_000L),
                        Map.entry(Rod.BURZOWA, 58_000L),
                        Map.entry(Rod.WIDMOWA, 140_000L),
                        Map.entry(Rod.SYRENIA, 165_000L),
                        Map.entry(Rod.TROJZAB, 200_000L),
                        Map.entry(Giant.MANTA, 1_000L),
                        Map.entry(Giant.REKIN_MLOT, 1_300L),
                        Map.entry(Giant.NARWAL, 4_500L),
                        Map.entry(Giant.ORKA, 5_500L),
                        Map.entry(Giant.MURENA, 16_000L),
                        Map.entry(Giant.REKIN_ZAR, 20_000L),
                        Map.entry(Giant.KALAMARNICA, 55_000L),
                        Map.entry(Giant.MEGALODON, 70_000L),
                        Map.entry(Giant.PLETWAL, 30_000L),
                        Map.entry(Giant.LEWIATAN, 150_000L)),
                Map.of(Island.ZATOKA, 350, Island.FIORD, 800, Island.WULKAN, 1_800, Island.MIASTO, 4_000));

        long rod(Rod rod) {
            return changed.getOrDefault(rod, rod.price);
        }

        long boat(Boat boat) {
            return changed.getOrDefault(boat, boat.price);
        }

        long upgrade(Upgrade upgrade, int level) {
            // A changed first level moves the later ones by as much.
            long first = changed.getOrDefault(upgrade, upgrade.price(1));
            return upgrade.price(level) * first / upgrade.price(1);
        }

        long giant(Giant giant) {
            return changed.getOrDefault(giant, giant.shells);
        }

        long value(Island island, long value) {
            return value * worth.getOrDefault(island, island.worth) / island.worth;
        }
    }

    static final int MINUTE = 1200;
    static final long NEVER = Long.MAX_VALUE;

    /** Reading the welcome and walking to the pier. */
    private static final int ARRIVE = 300;

    /** The throw until the float lies in the water. */
    private static final int CAST = 24;

    /** As in {@code Angler}: the wait for a bite, the time to answer it and the longer wait after a missed one. */
    private static final int WAIT_MIN = 60;

    private static final int WAIT_MAX = 160;
    private static final int BITE = 32;
    private static final int AGAIN = 20;
    private static final int REACT = 8;

    /** Looking at the card of a fish, and longer at a new one. */
    private static final int SHOW = 50;

    private static final int NEW = 60;

    /** Walking to the fisherman and back, one thing bought, getting into a boat and out again. */
    private static final int TRIP = 400;

    private static final int BUY = 100;
    private static final int BOARD = 240;

    /** Walking around on an island seen for the first time. */
    private static final int LOOK = 2 * MINUTE;

    /** Fish after which the player goes to sell. */
    private static final int BAG = 15;

    /** Rods that a player buys on every island. */
    private static final int RODS = 2;

    /** The way from a big fish met to the next one, and how long the fight takes. */
    private static final int GIANT_EVERY = 25 * MINUTE;

    private static final int GIANT_FIGHT = 3 * MINUTE;

    /** Shells for the places to find on an island and on the way to it, as in the lists of sights. */
    private static final Map<Island, Integer> SIGHTS = new EnumMap<>(Map.of(
            Island.PORT, 170, Island.ZATOKA, 400, Island.FIORD, 1190, Island.WULKAN, 4600, Island.MIASTO, 13000));

    /** How much of the sea a player has uncovered after coming to an island, in the order of the enum. */
    private static final int[] QUARTERS = {0, 0, 1, 2, 3};

    /** Field widths for which the fights were measured, and what a quick start saves. */
    private static final double[] WIDTHS = {0.32, 0.34, 0.36, 0.38, 0.40};

    static final double QUICK = 0.8;

    /** Ticks of a won fight for the hand of {@code ReelTest}, by rarity and width, without the quick start. */
    private static final int[][] FIGHT = {
        {109, 106, 103, 100, 98},
        {126, 121, 117, 114, 111},
        {144, 137, 131, 126, 122},
        {178, 164, 153, 144, 137},
        {229, 205, 187, 172, 160},
        {318, 269, 237, 212, 192}
    };

    private GrowthSim() {}

    static double fight(Rarity rarity, double width) {
        int[] ticks = FIGHT[rarity.ordinal()];
        double place = Math.clamp((width - WIDTHS[0]) / (WIDTHS[1] - WIDTHS[0]), 0, WIDTHS.length - 1);
        int left = (int) Math.min(place, WIDTHS.length - 2);
        return ticks[left] + (ticks[left + 1] - ticks[left]) * (place - left);
    }

    /** One player from the first cast on. */
    static final class Run {
        final Journal journal = new Journal();

        /** When something happened for the first time, by its name. */
        final Map<String, Long> when = new HashMap<>();

        /** The moments at which something was bought. */
        final List<Long> bought = new ArrayList<>();

        /** Shells earned at the end of every half hour. */
        final List<Long> halves = new ArrayList<>();

        private final Random random;
        private final Hands hands;
        private final Prices2 prices;
        private Island at = Island.PORT;
        private long tick = ARRIVE;
        private long giant = 0;
        private long earned;
        private int quarter;

        Run(long seed, Hands hands, Prices2 prices) {
            this.random = new Random(seed);
            this.hands = hands;
            this.prices = prices;
            earn(SIGHTS.get(Island.PORT));
        }

        Run play(long until) {
            while (tick < until) {
                cast();
                while (tick >= 30L * MINUTE * (halves.size() + 1)) {
                    halves.add(earned);
                }
            }
            return this;
        }

        long when(String what) {
            return when.getOrDefault(what, NEVER);
        }

        /** The longest time without buying anything between two moments. */
        long gap(long from, long to) {
            long last = from;
            long gap = 0;
            for (long moment : bought) {
                if (moment >= from && moment <= to) {
                    gap = Math.max(gap, moment - last);
                    last = moment;
                }
            }
            return Math.max(gap, to - last);
        }

        private void spend(double ticks) {
            tick += Math.round(ticks * (100 + hands.idle) / 100);
        }

        private void earn(long shells) {
            earned += shells;
            journal.purse = journal.purse.plus(shells);
        }

        private void first(String what) {
            when.putIfAbsent(what, tick);
        }

        private void cast() {
            spend(CAST);
            boolean again = false;
            while (true) {
                spend(journal.rod.wait(random.nextInt(WAIT_MIN, WAIT_MAX + 1) + (again ? AGAIN : 0)));
                if (random.nextInt(100) >= hands.missed) {
                    break;
                }
                spend(BITE);
                again = true;
            }
            spend(REACT);
            Rarity rarity = journal.bite(at, random);
            double fight = fight(rarity, journal.rod.field(FightLevel.SREDNI.field))
                    * (random.nextInt(100) < hands.quick ? QUICK : 1)
                    * hands.fight;
            // The first fight is a lesson that cannot be lost.
            if (journal.caught > 0 && random.nextInt(100) < hands.lost) {
                spend(fight * 0.7 + 30);
                return;
            }
            spend(fight + SHOW);
            // Every island has as many fish of a rarity as the port; their weights are close enough for prices.
            int slot = random.nextInt(Island.slots(rarity));
            List<Species> alike = Species.of(Island.PORT, rarity);
            Fish fish = journal.rod.land(Fish.of(alike.get(slot % alike.size()), Mutation.roll(random), random));
            Catch caught = journal.land(
                    at,
                    at.id() + "-" + rarity.ordinal() + "-" + slot,
                    rarity,
                    fish.kilograms(),
                    Prices.share(fish),
                    fish.mutation());
            if (caught.first()) {
                spend(NEW);
            }
            settle();
            if (journal.album.species(at) >= PageReward.SZCZESCIE.species) {
                first("album " + at.id());
            }
            giant();
            if (journal.net.size() >= BAG || affordable()) {
                trip();
            }
        }

        /** Now and then a big fish swims by; it pays like those of the best waters the player fishes in. */
        private void giant() {
            if (tick - giant < GIANT_EVERY || journal.boat == Boat.TRATWA) {
                return;
            }
            giant = tick;
            spend(GIANT_FIGHT);
            if (random.nextInt(100) < 75) {
                long pays = Arrays.stream(Giant.values())
                        .filter(kind -> kind.island == at)
                        .mapToLong(prices::giant)
                        .min()
                        .orElse(0);
                earn(pays);
                first("wielka ryba");
            }
        }

        private void settle() {
            long before = journal.purse.shells();
            for (Tasks.Prize prize : Tasks.settle(journal)) {
                if (prize.rod().isPresent()) {
                    first("BAMBUSOWA");
                    bought.add(tick);
                }
            }
            earned += journal.purse.shells() - before;
        }

        private boolean reaches(Island island) {
            return journal.boat.sails(island.water) && (island == Island.PORT || journal.boat != Boat.TRATWA);
        }

        /** The boat the player saves for: the next one that opens new waters. */
        private Boat goal() {
            for (Boat boat : List.of(Boat.LODZ, Boat.KUTER, Boat.PAROWIEC, Boat.FREGATA)) {
                if (!journal.boats.contains(boat)) {
                    return boat;
                }
            }
            return null;
        }

        /** The next thing to buy with its price, the cheapest first; null when there is nothing left. */
        private Map.Entry<Long, Enum<?>> wanted() {
            TreeMap<Long, Enum<?>> things = new TreeMap<>();
            Boat goal = goal();
            long most = goal == null ? NEVER : prices.boat(goal);
            if (goal != null) {
                things.put(most, goal);
            }
            // Two rods of every island, each with another power, never dearer than the boat.
            for (Island island : Island.values()) {
                Arrays.stream(Rod.values())
                        .filter(rod -> rod.island == island && rod.price > 0 && reaches(island))
                        .limit(RODS)
                        .filter(rod -> !journal.rods.contains(rod) && prices.rod(rod) <= most)
                        .forEach(rod -> things.putIfAbsent(prices.rod(rod), rod));
            }
            if (journal.boat != Boat.TRATWA) {
                for (Upgrade upgrade : Upgrade.values()) {
                    int next = journal.level(upgrade) + 1;
                    // Small things on the way, not instead of the boat.
                    if (next <= upgrade.most() && prices.upgrade(upgrade, next) <= most / 2) {
                        things.putIfAbsent(prices.upgrade(upgrade, next), upgrade);
                    }
                }
            }
            return things.firstEntry();
        }

        private boolean affordable() {
            Map.Entry<Long, Enum<?>> thing = wanted();
            long net = journal.net.stream()
                    .mapToLong(fish -> prices.value(fish.island(), Shop.pays(journal, fish)))
                    .sum();
            return thing != null && journal.purse.shells() + net >= thing.getKey();
        }

        private void trip() {
            spend(TRIP);
            long pays = 0;
            for (Catch fish : journal.net) {
                pays += prices.value(fish.island(), Shop.pays(journal, fish));
            }
            journal.sold += journal.net.size();
            journal.net.clear();
            earn(pays);
            settle();
            for (Map.Entry<Long, Enum<?>> thing = wanted(); thing != null; thing = wanted()) {
                Optional<Purse> left = journal.purse.minus(thing.getKey());
                if (left.isEmpty()) {
                    break;
                }
                journal.purse = left.get();
                spend(BUY);
                switch (thing.getValue()) {
                    case Rod rod -> Shop.give(journal, rod);
                    case Boat boat -> {
                        journal.boats.add(boat);
                        journal.boat = boat;
                    }
                    case Upgrade upgrade -> journal.upgrades.merge(upgrade, 1, Integer::sum);
                    default -> throw new IllegalStateException();
                }
                bought.add(tick);
                first(thing.getValue().name());
            }
            sail();
        }

        /** Sails on to the farthest island the boat reaches; pages are finished later, by those who want them. */
        private void sail() {
            Island best = at;
            for (Island island : Island.values()) {
                if (reaches(island) && island.ordinal() > best.ordinal()) {
                    best = island;
                }
            }
            if (best == at) {
                return;
            }
            double speed = journal.boat.speed * (1 + 0.08 * journal.level(Upgrade.NAPED));
            spend(BOARD + (at.away(best.x, best.z) + hands.curious) / speed * 20);
            at = best;
            first(at.name());
            spend(LOOK);
            earn(SIGHTS.get(at));
            while (quarter < QUARTERS[at.ordinal()]) {
                earn(Voyage.Quarter.values()[quarter++].shells);
            }
        }
    }

    static List<Run> runs(int count, Hands hands, Prices2 prices, int hours) {
        List<Run> runs = new ArrayList<>();
        for (int seed = 0; seed < count; seed++) {
            runs.add(new Run(seed, hands, prices).play(60L * MINUTE * hours));
        }
        return runs;
    }

    /** Minutes by which the given part of the players got somewhere; infinite if that part never did. */
    static double minutes(List<Run> runs, ToLongFunction<Run> what, double part) {
        long[] sorted = runs.stream().mapToLong(what).sorted().toArray();
        long ticks = sorted[(int) Math.round((sorted.length - 1) * part)];
        return ticks == NEVER ? Double.POSITIVE_INFINITY : ticks / (double) MINUTE;
    }

    static double middle(List<Run> runs, String what) {
        return minutes(runs, run -> run.when(what), 0.5);
    }

    static String table(Hands hands, Prices2 prices, int count) {
        List<Run> runs = runs(count, hands, prices, 12);
        StringBuilder out = new StringBuilder();
        out.append(String.format(
                "== %s, ceny: %s, %d prób; minuty: najszybsza 1/10 | środek | najwolniejsza 1/10%n",
                hands.label, prices.label, count));
        for (String what : List.of(
                "BAMBUSOWA",
                "LODZ",
                "ZATOKA",
                "PORTOWA",
                "KORALOWA",
                "KUTER",
                "FIORD",
                "LODOWA",
                "PAROWIEC",
                "WULKAN",
                "MAGMOWA",
                "FREGATA",
                "MIASTO",
                "WIDMOWA")) {
            out.append(String.format(
                    "%-12s | %7.1f | %7.1f | %7.1f%n",
                    what,
                    minutes(runs, run -> run.when(what), 0.1),
                    middle(runs, what),
                    minutes(runs, run -> run.when(what), 0.9)));
        }
        out.append("najdłużej bez zakupu (środek), minuty: ");
        String[] steps = {"BAMBUSOWA", "LODZ", "KUTER", "PAROWIEC", "FREGATA"};
        for (int i = 1; i < steps.length; i++) {
            String from = steps[i - 1];
            String to = steps[i];
            out.append(String.format(
                    "do %s %.0f, ",
                    to,
                    minutes(runs, run -> run.when(to) == NEVER ? NEVER : run.gap(run.when(from), run.when(to)), 0.5)));
        }
        out.append(String.format("%nmuszelki po 30, 60 ... 480 minutach: "));
        for (int half = 0; half < 16; half++) {
            int place = half;
            out.append((long) minutes(runs, run -> run.halves.get(place) * MINUTE, 0.5))
                    .append(' ');
        }
        return out.append(String.format("%n%n")).toString();
    }
}
