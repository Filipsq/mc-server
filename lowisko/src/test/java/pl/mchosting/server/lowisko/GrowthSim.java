package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.ToLongFunction;

/**
 * A player made of numbers: sails out to where the good fish are, comes back to the fisherman when there is no more room, saves
 * for the next boat, buys the rod of every new island and small things on the way, sails on as soon as the boat can and
 * learns whatever the tree of skills offers. The rolls are those of the game ({@link Journal#bite}, {@link Mutation#roll},
 * {@link Fish#of}); the waits are those of {@code Angler}. A fight with a common fish is one of {@link Reel}, fought by a careful
 * hand and made longer for a child, and one with a better fish is a {@link Tussle}, fought by {@link TussleSim}.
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
     * @param moves how they answer the orders of a better fish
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
            int curious,
            TussleSim.Hands moves) {}

    static final Hands USUAL = new Hands("zwykły gracz", 1.5, 80, 25, 25, 5, 5, 15, 120, TussleSim.USUAL);
    static final Hands CLUMSY =
            new Hands("gra słabo (traci 30% ryb)", 2.0, 40, 5, 5, 30, 15, 30, 120, TussleSim.CLUMSY);
    static final Hands SKILLED = new Hands("gra świetnie", 1.1, 95, 70, 60, 1, 1, 0, 60, TussleSim.SKILLED);

    /**
     * What came of a fight.
     *
     * @param ticks with everything that is seen afterwards, but without the card of the fish
     * @param pays what the price is multiplied with, in percent
     */
    record Fought(double ticks, boolean lost, int pays, boolean perfect) {}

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

    /** The eyes fly around the angler and look at a better fish for longer; or they see the line tear. */
    private static final int ENJOYS = 50;

    private static final int TEARS = 18;

    /** Walking to the fisherman and back, one thing bought, getting into a boat and out again. */
    private static final int TRIP = 400;

    private static final int BUY = 100;
    private static final int BOARD = 240;

    /** Walking around on an island seen for the first time. */
    private static final int LOOK = 2 * MINUTE;

    /** Fish after which the first task is done and the player goes to sell them; until then they fish from the pier. */
    private static final int LESSON = 3;

    /** With so much room the longer way to the deep sea is worth it. */
    static final int ROOMY = 20;

    /** Throwing groundbait: into the hand, a look, a throw and the rod again; and how long the little boat is on its way. */
    static final int THROW = 60;

    static final int LITTLE_BOAT = 160;

    /** Percent of casts that fall into the circle, by {@link Thrower}. */
    static final int[] HITS = {75, 85, 95, 100};

    /** Percent of trips on which there are birds near enough to see, and how much longer the way to them is. */
    private static final int BIRDS = 30;

    private static final int FLIGHT = 50;

    /** For a pack of groundbait a player gives at most one part in so many of what the last fish brought. */
    private static final int TREAT = 2;

    /** Rods that a player buys on every island. */
    private static final int RODS = 2;

    /** The way from a big fish met to the next one, and how long it takes besides the fight: until it comes, its leaps and the end. */
    private static final int GIANT_EVERY = 25 * MINUTE;

    private static final int GIANT_SCENES = 3 * MINUTE / 2;

    /** With the horn one comes sooner; nobody looks at the clock all the time. */
    private static final int HORN_EVERY = 15 * MINUTE;

    /** Shells for the places to find on an island and on the way to it, as in the lists of sights. */
    private static final Map<Island, Integer> SIGHTS = new EnumMap<>(Map.of(
            Island.PORT, 170, Island.ZATOKA, 400, Island.FIORD, 1190, Island.WULKAN, 4600, Island.MIASTO, 13000));

    /** How many places those are. */
    private static final Map<Island, Integer> PLACES = new EnumMap<>(
            Map.of(Island.PORT, 3, Island.ZATOKA, 4, Island.FIORD, 5, Island.WULKAN, 5, Island.MIASTO, 6));

    /** Blocks from the pier of an island to the first good fish and to the deep sea, around whatever is in the way. */
    private static final Map<Island, Integer> WAY = new EnumMap<>(
            Map.of(Island.PORT, 64, Island.ZATOKA, 58, Island.FIORD, 146, Island.WULKAN, 135, Island.MIASTO, 50));

    private static final Map<Island, Integer> WAY_DEEP = new EnumMap<>(
            Map.of(Island.PORT, 191, Island.ZATOKA, 187, Island.FIORD, 226, Island.WULKAN, 210, Island.MIASTO, 182));

    /** How much of the sea a player has uncovered after coming to an island, in the order of the enum. */
    private static final int[] QUARTERS = {0, 0, 1, 2, 3};

    /** What a player hangs up first: whatever brings the most shells. */
    private static final List<Trophy> LIKED = List.of(
            Trophy.LEWIATAN,
            Trophy.KALAMARNICA,
            Trophy.REKIN_ZAR,
            Trophy.CZASZKA_KRYSZTALOWA,
            Trophy.MURENA,
            Trophy.SUM_OLBRZYM,
            Trophy.NARWAL,
            Trophy.CZASZKA_KORALOWA,
            Trophy.MEGALODON,
            Trophy.TUNCZYK,
            Trophy.CZASZKA_PIRATA,
            Trophy.CZASZKA_PLONACA,
            Trophy.PLETWAL,
            Trophy.CZASZKA_WIKINGA,
            Trophy.REKIN_MLOT,
            Trophy.ORKA,
            Trophy.MANTA);

    /** Ticks until the hand answers what is on the screen, and how well it aims. */
    private static final int LATE = 9;

    private static final double AIM = 0.03;

    private GrowthSim() {}

    /** Blocks a second with the boat of a player. */
    static double speed(Journal journal) {
        return journal.boat.speed
                * journal.speed(journal.boat)
                / 100
                * (1 + (Sprint.FAST - 1) * journal.value(Skill.ZRYW) * 20 / Sprint.REST);
    }

    /** Blocks from the pier of an island to the good fish. */
    static int way(Island island, Reach reach) {
        return (reach == Reach.GLEBIA ? WAY_DEEP : WAY).get(island);
    }

    /** Ticks for selling the fish on an island so many blocks away and coming back. */
    static double sale(Journal journal, double way) {
        return TRIP + 2 * 20 * way / speed(journal);
    }

    /**
     * One fight with a fish.
     *
     * @param waters the island in whose waters it lives
     * @param lesson it cannot be lost
     */
    static Fought fight(Hands hands, Rarity rarity, Journal journal, Island waters, boolean lesson, Random random) {
        Grip grip = journal.grip(FightLevel.SREDNI);
        boolean quick = random.nextInt(100) < hands.quick;
        if (Tussle.fights(rarity)) {
            Temper temper = Temper.values()[random.nextInt(Temper.values().length)];
            Tussle tussle = new Tussle(
                    Tussle.tough(rarity),
                    temper,
                    FightLevel.SREDNI,
                    grip,
                    Power.BRAK,
                    Might.lacks(Might.needs(rarity, waters), Might.of(journal)),
                    quick,
                    lesson,
                    false,
                    lesson ? Set.of() : EnumSet.allOf(Order.class),
                    random);
            TussleSim sim = new TussleSim(hands.moves, random);
            boolean lost = sim.fight(tussle) != Tussle.State.CAUGHT;
            return new Fought(sim.ticks + (lost ? TEARS : ENJOYS), lost, tussle.pays(), tussle.perfect());
        }
        double pull = Might.pull(journal.rod, waters);
        double ticks = fight(rarity, grip.pulls(pull), quick, random) * hands.fight;
        // The shorter it is, the less can go wrong.
        boolean lost = !lesson && random.nextDouble() * 100 < hands.lost * grip.loss() / pull;
        return new Fought(lost ? ticks * 0.7 + 30 : ticks, lost, Catch.PLAIN, random.nextInt(100) < hands.perfect);
    }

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

        /** Whether the player buys groundbait after the first one, which is a gift. */
        private final boolean feeder;

        /** A boat that is not on the way through the game, but the player likes it and buys it; null for none. */
        private final Boat fun;

        /** Where the player fishes now. */
        private Grounds place = Grounds.of(Reach.BRZEG);

        /** The groundbait in the water and until when it works. */
        private Groundbait thrown;

        private long works;

        /** Shells given for groundbait. */
        long fed;

        /** What the last load of fish brought. */
        private long load;

        /** Trips to the fisherman, and the ticks they took. */
        int trips;

        long sailing;

        Run(long seed, Hands hands, boolean gourmet) {
            this(seed, hands, gourmet, true);
        }

        Run(long seed, Hands hands, boolean gourmet, boolean feeder) {
            this(seed, hands, gourmet, feeder, null);
        }

        Run(long seed, Hands hands, boolean gourmet, boolean feeder, Boat fun) {
            this.random = new Random(seed);
            this.hands = hands;
            this.gourmet = gourmet;
            this.feeder = feeder;
            this.fun = fun;
            places();
        }

        /** The places around an island, found one after the other. */
        private void places() {
            earn(SIGHTS.get(at));
            learn(PLACES.get(at) * Practice.SIGHT);
        }

        /** Whatever comes next in the tree is learned at once, in no order: every player likes something else. */
        private void learn(int practice) {
            Practice.gain(journal, Practice.learns(journal, practice)).ifPresent(rise -> {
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

        /** Out to where the good fish are; groundbait that still works lies there. */
        private void out() {
            place = Grounds.of(journal.room() >= ROOMY ? Reach.GLEBIA : Reach.MORZE);
            boolean birds = random.nextInt(100) < BIRDS;
            spend(20 * (way(at, place.reach()) + (birds ? FLIGHT : 0)) / speed(journal));
            if (birds) {
                place = place.flock();
            }
        }

        /** What the place gives with the groundbait that is in the water. */
        private Grounds grounds() {
            if (tick > works && journal.pantry.ready()) {
                Thrower tool = journal.pantry.thrower;
                spend(THROW + (tool == Thrower.LODKA ? LITTLE_BOAT : 0));
                thrown = journal.pantry.chosen;
                works = tick + tool.seconds * 20L;
                journal.pantry.take();
                settle();
            }
            return tick <= works && random.nextInt(100) < HITS[journal.pantry.thrower.ordinal()]
                    ? place.with(thrown)
                    : place;
        }

        private void cast() {
            Grounds here = place.small() ? place : grounds();
            spend(CAST);
            boolean again = false;
            boolean swarm = knack.swarm() > 0;
            while (true) {
                int wait = here.wait(journal.wait(random.nextInt(WAIT_MIN, WAIT_MAX + 1)) + (again ? AGAIN : 0));
                spend(swarm && !again ? SWARM : wait);
                if (random.nextInt(100) >= hands.missed) {
                    break;
                }
                spend(BITE);
                again = true;
            }
            spend(REACT);
            Rarity rarity = journal.bite(at, here, random);
            boolean snap = journal.can(Skill.ZACIECIE) && !Tussle.fights(rarity) && random.nextInt(100) < hands.snap;
            // The first fight of both kinds is a lesson that hardly anybody loses.
            boolean better = Tussle.fights(rarity);
            boolean lesson = better ? journal.tussles == 0 : journal.caught == 0;
            Fought fought =
                    snap ? new Fought(0, false, Catch.PLAIN, true) : fight(hands, rarity, journal, at, lesson, random);
            spend(fought.ticks);
            if (fought.lost) {
                return;
            }
            journal.tussles += better ? 1 : 0;
            spend(SHOW);
            if (!here.small()) {
                boolean skull = journal.trophies.bites(at, random).isPresent();
                journal.trophies.landed(skull);
                if (skull) {
                    trophy(Trophy.of(at));
                    first("czaszka");
                    learn(Practice.CHEST);
                    return;
                }
            }
            int sunken = journal.value(Skill.SKARBY);
            boolean lucky = random.nextInt(1000) < journal.value(Stat.SKRZYNIE);
            if (!here.small() && (lucky || sunken > 0 && random.nextInt(sunken) == 0)) {
                earn(random.nextLong(60, 201) * at.worth / 100);
                learn(Practice.CHEST);
                return;
            }
            boolean perfect = fought.perfect;
            Catch caught = land(rarity, here);
            journal.net.replaceAll(one -> one == caught ? one.paid(fought.pays) : one);
            journal.offshore += here.small() ? 0 : 1;
            if (caught.first()) {
                spend(NEW);
            }
            learn(Practice.fish(rarity, caught.first(), perfect));
            if (!here.small() && random.nextInt(100) < journal.value(Stat.PARY)) {
                learn(Practice.fish(rarity, land(rarity, here).first(), false));
            }
            knack.gathers(journal, perfect, random);
            wish();
            settle();
            if (journal.album.species(at) >= PageReward.SZCZESCIE.species) {
                first("album " + at.id());
            }
            giant();
            int most = journal.caught <= LESSON ? LESSON : journal.room();
            if (journal.net.size() >= most || journal.net.size() * 2 >= most && affordable()) {
                trip();
            }
        }

        private Catch land(Rarity rarity, Grounds here) {
            // Every island has as many fish of a rarity as the port; their weights are close enough for prices.
            List<Species> alike = Species.of(Island.PORT, rarity);
            int slot = random.nextInt(alike.size());
            Fish fish = here.small()
                    ? Fish.small(Island.PORT, rarity, random)
                    : Fish.of(
                            alike.get(slot),
                            Mutation.roll(Power.BRAK, journal.value(Stat.ODMIANY), random),
                            Knack.heft(here, journal),
                            random);
            if (fish.species().alone()) {
                return journal.land(at, fish).fish();
            }
            Fish landed = journal.rod.land(fish);
            return journal.land(
                            at,
                            at.id() + "-" + rarity.ordinal() + "-" + slot,
                            rarity,
                            landed.kilograms(),
                            Prices.share(landed),
                            landed.mutation())
                    .fish();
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

        /** One more trophy; with every new one the best of them go up. */
        private void trophy(Trophy won) {
            Trophies.Rise rise = journal.trophies.add(won);
            if (rise.better()) {
                List<Trophy> best = Arrays.stream(Trophy.values())
                        .filter(trophy -> journal.trophies.times(trophy) > 0)
                        .sorted(Comparator.comparingInt(LIKED::indexOf))
                        .toList();
                for (int place = 0; place < best.size(); place++) {
                    journal.trophies.order.put(best.get(place), place);
                }
            }
        }

        /** Now and then a big fish swims by; it pays like those of the best waters the player fishes in. */
        private void giant() {
            int every = journal.can(Skill.ROG) ? HORN_EVERY : GIANT_EVERY;
            if (tick - giant < every || journal.boat == Boat.TRATWA || place.small()) {
                return;
            }
            giant = tick;
            List<Giant> here = Arrays.stream(Giant.values())
                    .filter(kind -> kind.island == at)
                    .toList();
            Giant met = here.get(random.nextInt(here.size()));
            int might = Might.of(journal);
            if (Might.odds(met.needs, might) == Might.Odds.NONE) {
                // Whoever can read pulls the line out before it bites.
                return;
            }
            GiantSim.Fought fought = GiantSim.fight(met, journal, might, hands.moves, random);
            spend(GIANT_SCENES + fought.ticks());
            if (fought.won()) {
                earn(met.pays(journal));
                learn(journal.giants.containsKey(met) ? Practice.GIANT : Practice.FIRST_GIANT);
                journal.giants.put(met, met.lightest);
                first("wielka ryba");
                trophy(Trophy.of(met));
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
            boolean dreams = fun != null && !journal.boats.contains(fun) && fun.sails(at.water);
            // A big boat is paid part by part, but not while the player still saves for a cheaper one they like.
            if (goal != null && !(dreams && fun.price < goal.price)) {
                things.put(Keel.price(journal, goal), goal);
            }
            if (dreams) {
                things.putIfAbsent(fun.price, fun);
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
            journal.bag
                    .next()
                    .filter(bag -> bag.price <= most / 2)
                    .ifPresent(bag -> things.putIfAbsent(bag.price, bag));
            Arrays.stream(Thrower.values())
                    .filter(tool -> feeder && !journal.pantry.throwers.contains(tool) && tool.price <= most / 2)
                    .findFirst()
                    .ifPresent(tool -> things.putIfAbsent(tool.price, tool));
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
            long before = tick;
            spend(TRIP + (place.small() ? 0 : 20 * way(at, place.reach()) / speed(journal)));
            long pays = 0;
            for (Catch fish : journal.net) {
                pays += Shop.pays(journal, fish);
            }
            journal.sold += journal.net.size();
            journal.net.clear();
            load = pays;
            earn(pays);
            settle();
            for (Map.Entry<Long, Enum<?>> thing = wanted(); thing != null; thing = wanted()) {
                Optional<Purse> left = journal.purse.minus(thing.getKey());
                if (left.isEmpty()) {
                    break;
                }
                spend(BUY);
                if (thing.getValue() instanceof Boat boat) {
                    Shop.buy(journal, boat);
                    bought.add(tick);
                    if (journal.boats.contains(boat)) {
                        first(boat.name());
                    }
                    continue;
                }
                journal.purse = left.get();
                switch (thing.getValue()) {
                    case Rod rod -> Shop.give(journal, rod);
                    case Lure lure -> journal.lure = lure;
                    case Upgrade upgrade -> journal.upgrades.merge(upgrade, 1, Integer::sum);
                    case Bag bag -> journal.bag = bag;
                    case Thrower tool -> {
                        journal.pantry.throwers.add(tool);
                        journal.pantry.thrower = tool;
                    }
                    default -> throw new IllegalStateException();
                }
                bought.add(tick);
                first(thing.getValue().name());
            }
            if (feeder) {
                groundbait();
            }
            sail();
            out();
            trips++;
            sailing += tick - before;
        }

        /** Enough groundbait for the next trip: the kind made for these waters, or a cheaper one after a poor catch. */
        private void groundbait() {
            for (int place = at.ordinal(); place >= 0; place--) {
                Groundbait kind = Groundbait.values()[place];
                long pack = Shop.pack(kind);
                if (pack > load / TREAT) {
                    continue;
                }
                while (journal.pantry.left(kind) < 2 * journal.pantry.thrower.portions
                        && Shop.buy(journal, kind) == Shop.Answer.DONE) {
                    spend(BUY / 4.0);
                    fed += pack;
                }
                if (journal.pantry.left(kind) >= journal.pantry.thrower.portions) {
                    journal.pantry.chosen = kind;
                }
                return;
            }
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
            spend(BOARD + (at.away(best.x, best.z) + hands.curious) / speed(journal) * 20);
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
        return runs(count, hands, hours, gourmet, true);
    }

    static List<Run> runs(int count, Hands hands, int hours, boolean gourmet, boolean feeder) {
        List<Run> runs = new ArrayList<>();
        for (int seed = 0; seed < count; seed++) {
            runs.add(new Run(seed, hands, gourmet, feeder).play(60L * MINUTE * hours));
        }
        return runs;
    }

    /** Players who also buy a boat that is not on the way, and sail it until the next one that is. */
    static List<Run> runs(int count, Hands hands, int hours, Boat fun) {
        List<Run> runs = new ArrayList<>();
        for (int seed = 0; seed < count; seed++) {
            runs.add(new Run(seed, hands, true, true, fun).play(60L * MINUTE * hours));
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
                "WIADRO",
                "KOSZ",
                "SIATKA",
                "SKRZYNKA",
                "SKRZYNIA",
                "PROCA",
                "RAKIETA",
                "LODKA",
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
        out.append(String.format(
                "%nkursy do rybaka w 12 godzin (środek) %.0f, w drodze i u rybaka %.0f%% czasu, na zanętę %.0f%% muszelek",
                minutes(runs, run -> (long) run.trips * MINUTE, 0.5),
                minutes(runs, run -> 100 * MINUTE * run.sailing / run.tick, 0.5),
                minutes(runs, run -> 100 * MINUTE * run.fed / run.earned, 0.5)));
        out.append(String.format("%nmuszelki po 30, 60 ... 480 minutach: "));
        for (int half = 0; half < 16; half++) {
            int place = half;
            out.append((long) minutes(runs, run -> run.halves.get(place) * MINUTE, 0.5))
                    .append(' ');
        }
        return out.append(String.format("%n%n")).toString();
    }
}
