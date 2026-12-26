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
 * the way, sails on as soon as the boat can and learns whatever the tree of skills offers. The rolls are those of the
 * game ({@link Journal#bite}, {@link Mutation#roll}, {@link Fish#of}); the waits are those of {@code Angler}, and every
 * fight is one of {@link Reel}, fought by a careful hand and made longer for a child.
 */
final class GrowthSim {

    /**
     * How somebody plays.
     *
     * @param fight how many times longer a fight takes than for the careful hand
     * @param quick percent of bites answered fast enough for the better start
     * @param snap percent of bites answered so fast that {@link Skill#ZACIECIE} works
     * @param perfect percent of fights without a slip
     * @param lost percent of fights that are lost
     * @param missed percent of bites that are not answered at all
     * @param idle percent of extra time for talking, looking around and playing about
     * @param curious how many blocks away from the shortest way every trip goes, for things seen on the horizon
     */
    record Hands(
            String label,
            double fight,
            int quick,
            int snap,
            int perfect,
            int lost,
            int missed,
            int idle,
            int curious) {}

    static final Hands USUAL = new Hands("zwykły gracz", 1.5, 80, 25, 25, 5, 5, 15, 120);
    static final Hands CLUMSY = new Hands("gra słabo (traci 30% ryb)", 2.0, 40, 5, 5, 30, 15, 30, 120);
    static final Hands SKILLED = new Hands("gra świetnie", 1.1, 95, 70, 60, 1, 1, 0, 60);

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

    /** The wait for a fish of a shoal. */
    private static final int SWARM = 10;

    /** Looking at the card of a fish, and longer at a new one. */
    private static final int SHOW = 50;

    private static final int NEW = 60;

    /** Walking to the fisherman and back, one thing bought, getting into a boat and out again. */
    private static final int TRIP = 400;

    /** The same with the gull, wherever one is. */
    private static final int GULL = 80;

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

    /** With the horn one comes sooner; nobody looks at the clock all the time. */
    private static final int HORN_EVERY = 15 * MINUTE;

    /** Shells for the places to find on an island and on the way to it, as in the lists of sights. */
    private static final Map<Island, Integer> SIGHTS = new EnumMap<>(Map.of(
            Island.PORT, 170, Island.ZATOKA, 400, Island.FIORD, 1190, Island.WULKAN, 4600, Island.MIASTO, 13000));

    /** How many places those are. */
    private static final Map<Island, Integer> PLACES = new EnumMap<>(
            Map.of(Island.PORT, 3, Island.ZATOKA, 4, Island.FIORD, 5, Island.WULKAN, 5, Island.MIASTO, 6));

    /** How much of the sea a player has uncovered after coming to an island, in the order of the enum. */
    private static final int[] QUARTERS = {0, 0, 1, 2, 3};

    /** Ticks until the hand answers what is on the screen, and how well it aims. */
    private static final int LATE = 9;

    private static final double AIM = 0.03;

    private GrowthSim() {}

    /** Ticks of one fight for a hand that follows the fish and slows the field down before it gets there. */
    static int fight(Rarity rarity, Grip grip, boolean quick, Random random) {
        return fight(new Reel(rarity.fight, FightLevel.SREDNI, grip, quick, false, Power.BRAK, random), random);
    }

    static int fight(Reel reel, Random random) {
        boolean[] hand = new boolean[LATE];
        double before = reel.field();
        int ticks = 0;
        for (Reel.State state = Reel.State.FIGHTING; state == Reel.State.FIGHTING && ticks < 2000; ticks++) {
            double moving = reel.field() - before;
            before = reel.field();
            boolean held = hand[ticks % LATE];
            hand[ticks % LATE] =
                    reel.fish() > reel.field() + reel.width() / 2 + moving * 6 + random.nextGaussian() * AIM;
            state = reel.tick(held);
            // The hard pull comes when there is a moment for it.
            if (ticks > 40) {
                reel.yank();
            }
        }
        return ticks;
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
        private Island at = Island.PORT;
        private long tick = ARRIVE;
        private long giant = 0;
        private long earned;
        private int quarter;
        private final Knack knack = new Knack();

        /** Whether the player buys better bait. */
        private final boolean gourmet;

        Run(long seed, Hands hands, boolean gourmet) {
            this.random = new Random(seed);
            this.hands = hands;
            this.gourmet = gourmet;
            places();
        }

        /** The places around an island, found one after the other. */
        private void places() {
            earn(SIGHTS.get(at));
            learn(PLACES.get(at) * Practice.SIGHT);
        }

        /** Whatever comes next in the tree is learned at once, in no order: every player likes something else. */
        private void learn(int practice) {
            Practice.gain(journal, practice).ifPresent(rise -> {
                earned += rise.shells();
                for (int level = 5; level <= rise.level(); level += 5) {
                    first("poziom " + level);
                }
            });
            while (Skills.points(journal) > 0) {
                List<Skill> open = Arrays.stream(Skill.values())
                        .filter(skill -> Skills.open(journal, skill) && !Skills.full(journal, skill))
                        .toList();
                Skill next = open.get(random.nextInt(open.size()));
                Skills.learn(journal, next);
                if (Skills.full(journal, next) && next.top()) {
                    first(next == Skill.KORONA ? "całe drzewko" : "pierwszy szczyt");
                }
            }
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
            boolean swarm = knack.swarm() > 0;
            while (true) {
                int wait = journal.wait(random.nextInt(WAIT_MIN, WAIT_MAX + 1)) + (again ? AGAIN : 0);
                spend(swarm && !again ? SWARM : wait);
                if (random.nextInt(100) >= hands.missed) {
                    break;
                }
                spend(BITE);
                again = true;
            }
            spend(REACT);
            Rarity rarity = journal.bite(at, random);
            Grip grip = journal.grip(FightLevel.SREDNI);
            boolean snap = journal.can(Skill.ZACIECIE)
                    && rarity.compareTo(Rarity.RZADKA) <= 0
                    && random.nextInt(100) < hands.snap;
            if (!snap) {
                double fight = fight(rarity, grip, random.nextInt(100) < hands.quick, random) * hands.fight;
                // The first fight is a lesson that cannot be lost.
                if (journal.caught > 0 && random.nextDouble() * 100 < hands.lost * grip.loss()) {
                    spend(fight * 0.7 + 30);
                    return;
                }
                spend(fight);
            }
            spend(SHOW);
            int sunken = journal.value(Skill.SKARBY);
            if (sunken > 0 && random.nextInt(sunken) == 0) {
                earn(random.nextLong(60, 201) * at.worth / 100);
                learn(Practice.CHEST);
                return;
            }
            boolean perfect = snap || random.nextInt(100) < hands.perfect;
            // Every island has as many fish of a rarity as the port; their weights are close enough for prices.
            int slot = random.nextInt(Island.slots(rarity));
            List<Species> alike = Species.of(Island.PORT, rarity);
            Fish fish = journal.rod.land(
                    Fish.of(alike.get(slot % alike.size()), Mutation.roll(random), journal.lure.heft, random));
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
            learn(Practice.fish(rarity, caught.first(), perfect));
            knack.gathers(journal, perfect, random);
            wish();
            settle();
            if (journal.album.species(at) >= PageReward.SZCZESCIE.species) {
                first("album " + at.id());
            }
            giant();
            if (journal.net.size() >= BAG || affordable()) {
                trip();
            }
        }

        /** The golden fish; what players wish for is as different as they are. */
        private void wish() {
            if (!Wish.comes(journal)) {
                return;
            }
            journal.wishes--;
            switch (Wish.values()[random.nextInt(Wish.values().length)]) {
                case MUSZELKI -> earn(Wish.shells(journal));
                case WIEDZA -> learn(Wish.practice(journal));
                case RYBA -> learn(Practice.fish(Rarity.ZWYKLA, true, false));
            }
        }

        /** Now and then a big fish swims by; it pays like those of the best waters the player fishes in. */
        private void giant() {
            int every = journal.can(Skill.ROG) ? HORN_EVERY : GIANT_EVERY;
            if (tick - giant < every || journal.boat == Boat.TRATWA) {
                return;
            }
            giant = tick;
            spend(GIANT_FIGHT);
            if (random.nextInt(100) < 75) {
                List<Giant> here = Arrays.stream(Giant.values())
                        .filter(kind -> kind.island == at)
                        .toList();
                Giant met = here.get(random.nextInt(here.size()));
                earn(met.pays(journal));
                learn(journal.giants.containsKey(met) ? Practice.GIANT : Practice.FIRST_GIANT);
                journal.giants.put(met, met.lightest);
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
            long most = goal == null ? NEVER : goal.price;
            if (goal != null) {
                things.put(most, goal);
            }
            // Two rods of every island, each with another power, never dearer than the boat.
            for (Island island : Island.values()) {
                Arrays.stream(Rod.values())
                        .filter(rod -> rod.island == island && rod.price > 0 && reaches(island))
                        .limit(RODS)
                        .filter(rod -> !journal.rods.contains(rod) && rod.price <= most)
                        .forEach(rod -> things.putIfAbsent(rod.price, rod));
            }
            // Small things on the way, not instead of the boat.
            journal.lure
                    .next()
                    .filter(lure -> gourmet && lure.price <= most / 2)
                    .ifPresent(lure -> things.putIfAbsent(lure.price, lure));
            if (journal.boat != Boat.TRATWA) {
                for (Upgrade upgrade : Upgrade.values()) {
                    int next = journal.level(upgrade) + 1;
                    if (next <= upgrade.most() && upgrade.price(next) <= most / 2) {
                        things.putIfAbsent(upgrade.price(next), upgrade);
                    }
                }
            }
            return things.firstEntry();
        }

        private boolean affordable() {
            Map.Entry<Long, Enum<?>> thing = wanted();
            long net = journal.net.stream()
                    .mapToLong(fish -> Shop.pays(journal, fish))
                    .sum();
            return thing != null && journal.purse.shells() + net >= thing.getKey();
        }

        private void trip() {
            // For things to buy one has to go to the sellers all the same.
            spend(journal.can(Skill.MEWA) && !affordable() ? GULL : TRIP);
            long pays = 0;
            for (Catch fish : journal.net) {
                pays += Shop.pays(journal, fish);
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
                    case Lure lure -> journal.lure = lure;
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
            double speed = journal.boat.speed
                    * (1 + 0.08 * journal.level(Upgrade.NAPED))
                    * (1 + journal.value(Skill.WIATR) / 100.0)
                    * (1 + (Sprint.FAST - 1) * journal.value(Skill.ZRYW) * 20 / Sprint.REST);
            spend(BOARD + (at.away(best.x, best.z) + hands.curious) / speed * 20);
            at = best;
            journal.sights.add(at.id());
            first(at.name());
            spend(LOOK);
            learn(Practice.ISLAND);
            places();
            while (quarter < QUARTERS[at.ordinal()]) {
                earn(Voyage.Quarter.values()[quarter++].shells);
                learn(Practice.QUARTER);
            }
        }
    }

    static List<Run> runs(int count, Hands hands, int hours) {
        return runs(count, hands, hours, true);
    }

    static List<Run> runs(int count, Hands hands, int hours, boolean gourmet) {
        List<Run> runs = new ArrayList<>();
        for (int seed = 0; seed < count; seed++) {
            runs.add(new Run(seed, hands, gourmet).play(60L * MINUTE * hours));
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

    static String table(Hands hands, int count) {
        List<Run> runs = runs(count, hands, 12);
        StringBuilder out = new StringBuilder();
        out.append(String.format(
                "== %s, %d prób; minuty: najszybsza 1/10 | środek | najwolniejsza 1/10%n", hands.label, count));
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
                "WIDMOWA",
                "ROBAK",
                "SER",
                "KREWETKA",
                "KIELBASA",
                "PACZEK",
                "poziom 5",
                "poziom 10",
                "pierwszy szczyt",
                "poziom 15",
                "poziom 20",
                "poziom 25",
                "poziom 30",
                "całe drzewko")) {
            out.append(String.format(
                    "%-15s | %7.1f | %7.1f | %7.1f%n",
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
