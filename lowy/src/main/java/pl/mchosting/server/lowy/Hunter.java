package pl.mchosting.server.lowy;

import java.math.BigInteger;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.random.RandomGenerator;

/**
 * Everything a player has in the game: coins, range, weapon, training target, pen size, animals,
 * crate keys, boosts and what their shots look like. Only placed animals earn, at most
 * {@link #slots()} of them. Not thread-safe: used on the main server thread only.
 */
final class Hunter {

    /** Animals kept at once (placed or not); one chest menu page. Over it the weakest one is sold. */
    static final int MAX_ANIMALS = 45;
    /** Training hits closer together than this count once (a crossbow with Multishot, spam). */
    static final long TRAIN_COOLDOWN_MILLIS = 600;

    enum CatchOutcome {
        /** In the pen and earning. */
        PLACED,
        /** Kept, but the pen is full. */
        STORED,
        /** No room to keep it, sold at once. */
        SOLD
    }

    enum Purchase {
        BOUGHT,
        TOO_POOR,
        /** Already the best one. */
        MAXED
    }

    enum Toggle {
        PLACED,
        REMOVED,
        NO_SLOT,
        MISSING
    }

    private BigInteger money = BigInteger.ZERO;
    private long range;
    private long caught;
    /** The best weapon bought so far; every one before it is owned too. */
    private Weapon weapon = Weapon.LUK_MYSLIWEGO;
    /** An older weapon the player chose to shoot with instead, or null for the best one. */
    private Weapon chosenWeapon;

    private TargetTier target = TargetTier.SLOMA;
    private int slots = PenUpgrade.BASE_SLOTS;
    /** The building of an earlier level the player chose for their pen, or null for the one of their level. */
    private PenStyle chosenLook;

    private final List<OwnedAnimal> animals = new ArrayList<>();
    private final Map<Upgrade, Integer> upgrades = new EnumMap<>(Upgrade.class);
    private final Map<String, Integer> keys = new TreeMap<>();
    private final Boosts boosts = new Boosts();
    private final Set<Trail> trails = EnumSet.noneOf(Trail.class);
    private Trail trail;
    private final ShotWardrobe extras = new ShotWardrobe();
    private final HunterClasses classes = new HunterClasses();
    private boolean bestFirst;
    private long nextId = 1;
    private int rebirths;
    /** Rebirth points not spent yet. */
    private int rebirthPoints;
    /** Step of the tutorial ({@link TutorialStep}), or -1 for a save from before the tutorial. */
    private int tutorial = -1;

    private final Map<RebirthPerk, Integer> perks = new EnumMap<>(RebirthPerk.class);
    private final SpecimenBook book = new SpecimenBook();
    /** Ids of the animals in the helper team, in the order they joined. */
    private final List<Long> team = new ArrayList<>();
    /** Animals left in the nursery machine; they are not among {@link #animals} meanwhile. */
    private final List<Nursery.Guest> nursery = new ArrayList<>();

    private long lastTrainMillis = Long.MIN_VALUE / 2;

    private RaceScore race = RaceScore.NONE;

    static Hunter fresh() {
        return new Hunter();
    }

    /** For loading a saved player; animals are added with {@link #restore}. */
    static Hunter of(long money, long range, long caught, Weapon weapon, TargetTier target, int slots) {
        return of(BigInteger.valueOf(money), range, caught, weapon, target, slots);
    }

    static Hunter of(BigInteger money, long range, long caught, Weapon weapon, TargetTier target, int slots) {
        Hunter hunter = new Hunter();
        hunter.money = money.max(BigInteger.ZERO);
        hunter.range = Math.max(0, range);
        hunter.caught = Math.max(0, caught);
        hunter.weapon = weapon;
        hunter.target = target;
        hunter.slots = Math.clamp(slots, PenUpgrade.BASE_SLOTS, PenUpgrade.maxSlots());
        return hunter;
    }

    /** Sets a saved upgrade level, kept within the upgrade's levels. */
    void restoreUpgrade(Upgrade upgrade, int level) {
        upgrades.put(upgrade, Math.clamp(level, 0, upgrade.maxLevel()));
    }

    /** True if the player has this animal. */
    boolean owns(long id) {
        return indexOf(id) >= 0;
    }

    /** What a trade between two hunters ended with. */
    enum TradeResult {
        DONE,
        /** One of the animals is gone (sold or traded meanwhile). */
        MISSING,
        /** One side would have more than {@link #MAX_ANIMALS} animals. */
        TOO_MANY,
        EMPTY
    }

    /**
     * Swaps animals between two hunters: {@code fromA} go to {@code b} and {@code fromB} to
     * {@code a}. All or nothing; received animals arrive outside the pen.
     */
    static TradeResult trade(Hunter a, Collection<Long> fromA, Hunter b, Collection<Long> fromB) {
        if (a == b) {
            return TradeResult.EMPTY;
        }
        Set<Long> giveA = new HashSet<>(fromA);
        Set<Long> giveB = new HashSet<>(fromB);
        if (giveA.isEmpty() && giveB.isEmpty()) {
            return TradeResult.EMPTY;
        }
        if (!giveA.stream().allMatch(a::owns) || !giveB.stream().allMatch(b::owns)) {
            return TradeResult.MISSING;
        }
        if (a.animals.size() - giveA.size() + giveB.size() > MAX_ANIMALS
                || b.animals.size() - giveB.size() + giveA.size() > MAX_ANIMALS) {
            return TradeResult.TOO_MANY;
        }
        List<Specimen> toB = a.takeAll(giveA);
        List<Specimen> toA = b.takeAll(giveB);
        toB.forEach(specimen -> b.animals.add(new OwnedAnimal(b.nextId++, specimen, false)));
        toA.forEach(specimen -> a.animals.add(new OwnedAnimal(a.nextId++, specimen, false)));
        a.keepBest();
        b.keepBest();
        return TradeResult.DONE;
    }

    private List<Specimen> takeAll(Set<Long> ids) {
        List<Specimen> taken = new ArrayList<>();
        animals.removeIf(animal -> {
            if (ids.contains(animal.id())) {
                taken.add(animal.specimen());
                return true;
            }
            return false;
        });
        return taken;
    }

    /** Adds a saved animal. Placed animals over the pen's size are kept unplaced. */
    void restore(Specimen specimen, boolean placed) {
        restore(specimen, placed, 0);
    }

    /** Adds a saved animal with the pen section the owner chose for it. */
    void restore(Specimen specimen, boolean placed, int section) {
        restore(specimen, placed, section, false);
    }

    /** Adds a saved animal, also into the helper team if it was there. */
    void restore(Specimen specimen, boolean placed, int section, boolean helper) {
        if (animals.size() >= MAX_ANIMALS) {
            return;
        }
        int chosen = section >= 0 && section <= Plot.SECTIONS ? section : 0;
        boolean joins = helper && team.size() < teamSize();
        long id = nextId++;
        animals.add(new OwnedAnimal(id, specimen, !joins && placed && placedCount() < slots, chosen));
        if (joins) {
            team.add(id);
        }
        // Players from before the book have it filled from their animals.
        book.record(specimen);
    }

    // ---- rebirths, the book and the helper team ----

    void restoreRebirths(int count) {
        rebirths = Math.clamp(count, 0, Rebirth.MAX);
    }

    int rebirths() {
        return rebirths;
    }

    void restoreRebirthPoints(int points) {
        rebirthPoints = Math.max(0, points);
    }

    int rebirthPoints() {
        return rebirthPoints;
    }

    /** Step of the tutorial, or -1 when the save comes from before it existed. */
    int tutorial() {
        return tutorial;
    }

    void setTutorial(int step) {
        tutorial = step;
    }

    void restorePerk(RebirthPerk perk, int level) {
        perks.put(perk, Math.clamp(level, 0, perk.maxLevel()));
    }

    int level(RebirthPerk perk) {
        return perks.getOrDefault(perk, 0);
    }

    /** Buys the next level of a rebirth shop bonus with rebirth points. */
    Purchase buyPerk(RebirthPerk perk) {
        int next = level(perk) + 1;
        if (next > perk.maxLevel()) {
            return Purchase.MAXED;
        }
        if (rebirthPoints < perk.cost(next)) {
            return Purchase.TOO_POOR;
        }
        rebirthPoints -= perk.cost(next);
        perks.put(perk, next);
        return Purchase.BOUGHT;
    }

    SpecimenBook book() {
        return book;
    }

    boolean canRebirth() {
        return Rebirth.allowed(range, rebirths);
    }

    /**
     * Starts over for real (Fiq): coins, range, weapon, target, upgrades, every animal (and so the
     * helper team) and the pen size go back to the start. The pen's look, keys, boosts, trails, classes,
     * the book, rebirth points and their shop stay. False if not allowed yet.
     */
    boolean rebirth() {
        if (!canRebirth()) {
            return false;
        }
        rebirthPoints += Rebirth.points(range);
        rebirths++;
        money = BigInteger.ZERO;
        range = 0;
        weapon = Weapon.LUK_MYSLIWEGO;
        chosenWeapon = null;
        target = TargetTier.SLOMA;
        upgrades.clear();
        animals.clear();
        team.clear();
        nursery.clear();
        slots = PenUpgrade.BASE_SLOTS;
        chosenLook = null;
        return true;
    }

    // ---- the machines in the walls of the tunnel ----

    /** The animals with these ids, empty if one of them is gone. */
    Optional<List<Specimen>> specimens(Collection<Long> ids) {
        List<Specimen> found = new ArrayList<>();
        for (long id : new java.util.LinkedHashSet<>(ids)) {
            int index = indexOf(id);
            if (index < 0) {
                return Optional.empty();
            }
            found.add(animals.get(index).specimen());
        }
        return Optional.of(found);
    }

    enum MixState {
        READY,
        /** Too few or too many animals chosen. */
        WRONG_COUNT,
        MISSING,
        TOO_POOR
    }

    MixState canMix(Collection<Long> ids) {
        Optional<List<Specimen>> inputs = specimens(ids);
        if (inputs.isEmpty()) {
            return MixState.MISSING;
        }
        if (!Mixer.accepts(inputs.get().size())) {
            return MixState.WRONG_COUNT;
        }
        return money.compareTo(Mixer.fee(inputs.get())) < 0 ? MixState.TOO_POOR : MixState.READY;
    }

    /**
     * Puts the chosen animals into the mixer: takes them and the fee, and gives the one animal that
     * comes out (into the pen if there is room). Empty, with nothing changed, when it cannot be done.
     */
    Optional<Mixer.Result> mix(Collection<Long> ids, RandomGenerator random) {
        if (canMix(ids) != MixState.READY) {
            return Optional.empty();
        }
        List<Specimen> inputs = specimens(ids).orElseThrow();
        pay(Mixer.fee(inputs));
        Mixer.Result result = Mixer.mix(inputs, random);
        takeAll(new HashSet<>(ids));
        team.removeIf(id -> indexOf(id) < 0);
        book.record(result.specimen());
        animals.add(new OwnedAnimal(nextId++, result.specimen(), placedCount() < slots));
        keepBest();
        return Optional.of(result);
    }

    /** What the forge would make of this animal, empty if it is gone or has the best coat. */
    Optional<Specimen> forgeable(long id) {
        int index = indexOf(id);
        return index < 0 ? Optional.empty() : Forge.upgraded(animals.get(index).specimen());
    }

    /** Lifts the coat of an animal by one step, where it stands. The payment is the caller's part. */
    Optional<Specimen> forge(long id) {
        Optional<Specimen> upgraded = forgeable(id);
        upgraded.ifPresent(specimen -> {
            int index = indexOf(id);
            OwnedAnimal animal = animals.get(index);
            animals.set(index, new OwnedAnimal(animal.id(), specimen, animal.placed(), animal.section()));
            book.record(specimen);
            keepBest();
        });
        return upgraded;
    }

    enum ForgeTry {
        UPGRADED,
        /** Paid, but the coat stayed as it was. */
        FAILED,
        TOO_POOR,
        /** No such animal, or its coat is the best already. */
        NOTHING
    }

    /** One try at the forge for hunter coins: the coins go either way, the coat only with luck. */
    ForgeTry forgeWithCoins(long id, RandomGenerator random) {
        Optional<Specimen> upgraded = forgeable(id);
        if (upgraded.isEmpty()) {
            return ForgeTry.NOTHING;
        }
        if (!pay(Forge.coinPrice(upgraded.get()))) {
            return ForgeTry.TOO_POOR;
        }
        if (!Forge.coinTryWorks(random)) {
            return ForgeTry.FAILED;
        }
        forge(id);
        return ForgeTry.UPGRADED;
    }

    int nurseryPlaces() {
        return Nursery.BASE_PLACES + level(RebirthPerk.ZLOBEK) * RebirthPerk.ZLOBEK.perLevel();
    }

    List<Nursery.Guest> nursery() {
        return Collections.unmodifiableList(nursery);
    }

    /** Adds a saved guest of the nursery. */
    void restoreNursery(Nursery.Guest guest) {
        if (nursery.size() < nurseryPlaces()) {
            nursery.add(guest);
        }
    }

    enum NurseryLeave {
        LEFT,
        FULL,
        /** The biggest size: nothing to grow into. */
        TOO_BIG,
        MISSING
    }

    /** Leaves an animal in the nursery; it is out of the pen and the team until picked up. */
    NurseryLeave leaveInNursery(long id, Nursery.Stay stay, long nowMillis) {
        int index = indexOf(id);
        if (index < 0) {
            return NurseryLeave.MISSING;
        }
        Specimen specimen = animals.get(index).specimen();
        if (!Nursery.accepts(specimen)) {
            return NurseryLeave.TOO_BIG;
        }
        if (nursery.size() >= nurseryPlaces()) {
            return NurseryLeave.FULL;
        }
        animals.remove(index);
        team.remove(Long.valueOf(id));
        nursery.add(new Nursery.Guest(specimen, stay, nowMillis + stay.millis()));
        keepBest();
        return NurseryLeave.LEFT;
    }

    /**
     * Takes a guest back from the nursery (into the pen if there is room), grown if it stayed its
     * whole time and was lucky. Empty when there is no such guest or no room to keep the animal.
     */
    Optional<Specimen> pickUpFromNursery(int place, long nowMillis, RandomGenerator random) {
        if (place < 0 || place >= nursery.size() || animals.size() >= MAX_ANIMALS) {
            return Optional.empty();
        }
        Specimen specimen = Nursery.pickUp(nursery.remove(place), nowMillis, random);
        book.record(specimen);
        animals.add(new OwnedAnimal(nextId++, specimen, placedCount() < slots));
        keepBest();
        return Optional.of(specimen);
    }

    int teamSize() {
        return Rebirth.teamSize(rebirths) + level(RebirthPerk.KOMPAN) * RebirthPerk.KOMPAN.perLevel();
    }

    /** The helpers, in the order they joined. */
    List<OwnedAnimal> team() {
        team.removeIf(id -> indexOf(id) < 0);
        return team.stream().map(id -> animals.get(indexOf(id))).toList();
    }

    boolean inTeam(long id) {
        return team.contains(id) && indexOf(id) >= 0;
    }

    enum TeamChange {
        JOINED,
        LEFT,
        FULL,
        MISSING
    }

    /** Puts an animal into the team (out of the pen) or takes it out. */
    TeamChange toggleTeam(long id) {
        int index = indexOf(id);
        if (index < 0) {
            return TeamChange.MISSING;
        }
        if (team.remove(Long.valueOf(id))) {
            keepBest();
            return TeamChange.LEFT;
        }
        if (team().size() >= teamSize()) {
            return TeamChange.FULL;
        }
        animals.set(index, animals.get(index).withPlaced(false));
        team.add(id);
        keepBest();
        return TeamChange.JOINED;
    }

    /** Bonus of the helpers of one role, in percent. */
    int helperPercent(Helper role) {
        int total = 0;
        for (OwnedAnimal animal : team()) {
            if (Helper.of(animal.specimen().species()) == role) {
                total += Helper.percent(animal.specimen().rarity());
            }
        }
        return total;
    }

    /** Extra coins of the pen from rebirths, the book and the helpers, in percent. */
    int coinsPercent() {
        return rebirths * Rebirth.COINS_PERCENT
                + book.pagesDone() * SpecimenBook.PAGE_COINS_PERCENT
                + helperPercent(Helper.MONETY)
                + level(Upgrade.MONETY) * Upgrade.MULTIPLIER_PERCENT
                + level(RebirthPerk.MONETY) * RebirthPerk.MONETY.perLevel();
    }

    /** Extra luck from rebirths, the gold pages and the helpers, in percent. */
    int luckPercent() {
        return rebirths * Rebirth.LUCK_PERCENT
                + book.goldPagesDone() * SpecimenBook.GOLD_PAGE_LUCK_PERCENT
                + helperPercent(Helper.SZCZESCIE)
                + level(RebirthPerk.SZCZESCIE) * RebirthPerk.SZCZESCIE.perLevel();
    }

    /** Extra training range from rebirths and the helpers, in percent. */
    int rangePercent() {
        return rebirths * Rebirth.RANGE_PERCENT
                + helperPercent(Helper.ZASIEG)
                + level(Upgrade.ZASIEG) * Upgrade.MULTIPLIER_PERCENT
                + level(RebirthPerk.ZASIEG) * RebirthPerk.ZASIEG.perLevel();
    }

    /** Luck of a shot from {@code distance} blocks away, with all lasting bonuses. */
    double luck(double distance) {
        return CatchRoll.luck(weapon(), level(Upgrade.SZCZESCIE), distance)
                * (1.0 + luckPercent() / 100.0)
                * (1.0 + classes.percent(HunterClass.SZCZESCIARZ) / 100.0)
                * boosts.multiplier(Boosts.Kind.SZCZESCIE)
                / Boosts.NONE;
    }

    /** {@code amount} with {@code percent} more, stopping at the largest long. */
    static long withPercent(long amount, int percent) {
        if (percent <= 0) {
            return amount;
        }
        double result = amount * (1.0 + percent / 100.0);
        return result >= Long.MAX_VALUE ? Long.MAX_VALUE : (long) result;
    }

    /** Moves an animal to the next section of a divided pen (any, 1, 2, 3, 4, any...). */
    int nextSection(long id) {
        int index = indexOf(id);
        if (index < 0) {
            return 0;
        }
        OwnedAnimal animal = animals.get(index);
        int next = (animal.section() + 1) % (Plot.SECTIONS + 1);
        animals.set(index, animal.withSection(next));
        return next;
    }

    /** Animals in the pen in the order they were caught, with their chosen sections. */
    List<OwnedAnimal> placedAnimals() {
        return animals.stream().filter(OwnedAnimal::placed).toList();
    }

    /** All animals in the order they were caught (saved in this order). */
    List<OwnedAnimal> animalsInOrder() {
        return List.copyOf(animals);
    }

    BigInteger money() {
        return money;
    }

    long range() {
        return range;
    }

    long caught() {
        return caught;
    }

    /** The weapon the player shoots with: the best one, or an older one they went back to. */
    Weapon weapon() {
        return chosenWeapon == null ? weapon : chosenWeapon;
    }

    /** The best weapon bought so far; the next one in the shop comes after it. */
    Weapon bestWeapon() {
        return weapon;
    }

    boolean owns(Weapon candidate) {
        return candidate.compareTo(weapon) <= 0;
    }

    /**
     * Goes back to a weapon bought before (or to the best again), with that weapon's own luck and
     * speed. Nothing is paid twice. False for a weapon not bought yet.
     */
    boolean useWeapon(Weapon candidate) {
        if (!owns(candidate)) {
            return false;
        }
        chosenWeapon = candidate == weapon ? null : candidate;
        return true;
    }

    /** The level of the pen: the best one bought. Its places count, whatever the pen looks like. */
    PenStyle penLevel() {
        return PenStyle.forSlots(slots);
    }

    /** The building that stands on the player's base: the one of their level, or an earlier one they chose. */
    PenStyle penLook() {
        return chosenLook == null ? penLevel() : chosenLook;
    }

    boolean owns(PenStyle look) {
        return look.compareTo(penLevel()) <= 0;
    }

    /**
     * Gives the pen the building of a level bought before, or of the best one again. Only the look
     * changes: the places and the income stay. False for a level not bought yet.
     */
    boolean usePenLook(PenStyle look) {
        if (!owns(look)) {
            return false;
        }
        chosenLook = look == penLevel() ? null : look;
        return true;
    }

    TargetTier target() {
        return target;
    }

    int slots() {
        return slots;
    }

    int level(Upgrade upgrade) {
        return upgrades.getOrDefault(upgrade, 0);
    }

    /** Luck of a shot before the distance bonus. */
    double luck() {
        return luck(0);
    }

    /** Arrow speed against a plain bow. */
    double arrowSpeed() {
        return weapon().speed()
                * (1.0 + Charm.percent(weapon(), Charm.Effect.SPEED) / 100.0)
                * (1.0 + Upgrade.SPEED_PER_LEVEL * level(Upgrade.CIECIWA));
    }

    Zone farthestZone() {
        return Zone.farthestUnlocked(range);
    }

    /** Animals, best earners first. */
    List<OwnedAnimal> animals() {
        List<OwnedAnimal> sorted = new ArrayList<>(animals);
        sorted.sort(
                Comparator.comparing((OwnedAnimal animal) -> animal.specimen().income())
                        .reversed()
                        .thenComparingLong(OwnedAnimal::id));
        return sorted;
    }

    List<Specimen> placed() {
        return animals.stream()
                .filter(OwnedAnimal::placed)
                .map(OwnedAnimal::specimen)
                .toList();
    }

    int placedCount() {
        return (int) animals.stream().filter(OwnedAnimal::placed).count();
    }

    /** Coins the pen earns every second, with the class and the coin boost. */
    BigInteger incomePerSecond() {
        return incomePerSecond(classes.percent(HunterClass.BOGACZ));
    }

    private BigInteger incomePerSecond(int classPercent) {
        BigInteger total = BigInteger.ZERO;
        for (OwnedAnimal animal : animals) {
            if (animal.placed()) {
                total = total.add(animal.specimen().income());
            }
        }
        return boosts.apply(
                Boosts.Kind.PIENIADZE,
                total.multiply(BigInteger.valueOf(100L + coinsPercent()))
                        .multiply(BigInteger.valueOf(100L + classPercent))
                        .divide(BigInteger.valueOf(10_000)));
    }

    /**
     * One second of play: pen income, and boosts get a second shorter. What the class adds is bought with mcoins, so
     * it does not count in a race for earned coins.
     */
    void earnSecond() {
        addMoney(incomePerSecond());
        race = race.plus(incomePerSecond(0));
        boosts.tickSecond();
    }

    Boosts boosts() {
        return boosts;
    }

    /** Range one training hit gives now, with the weapon's range enchantments, the class and the range boost. */
    long rangePerHit() {
        int percent = rangePercent() + Charm.percent(weapon(), Charm.Effect.RANGE);
        long trained = withPercent(target.rangePerHit(), percent);
        return boosts.apply(Boosts.Kind.ZASIEG, withPercent(trained, classes.percent(HunterClass.STRZELEC)));
    }

    // ---- crate keys ----

    /** Crate keys by crate id. */
    Map<String, Integer> keys() {
        return Map.copyOf(keys);
    }

    int keys(String crateId) {
        return keys.getOrDefault(crateId, 0);
    }

    void addKeys(String crateId, int count) {
        if (count > 0) {
            keys.merge(crateId, count, (a, b) -> (int) Math.min(Integer.MAX_VALUE, (long) a + b));
        }
    }

    /** Uses one key to open a crate. False if the player has no key to it. */
    boolean takeKey(String crateId) {
        int count = keys(crateId);
        if (count <= 0) {
            return false;
        }
        if (count == 1) {
            keys.remove(crateId);
        } else {
            keys.put(crateId, count - 1);
        }
        return true;
    }

    /** Gives what a crate dropped. */
    void receive(CrateReward reward) {
        switch (reward) {
            case CrateReward.Coins coins -> addMoney(coins.amount());
            case CrateReward.Boost boost -> boosts.add(boost.kind(), boost.hundredths(), boost.seconds());
            case CrateReward.AllBoost all -> {
                for (Boosts.Kind kind : Boosts.Kind.values()) {
                    boosts.add(kind, all.hundredths(), all.seconds());
                }
            }
            case CrateReward.Purse purse -> addMoney(purse.coins(incomePerSecond()));
        }
    }

    /** The classes bought and the one worn. */
    HunterClasses classes() {
        return classes;
    }

    /** What the hunter pays for a weapon. */
    BigInteger price(Weapon wanted) {
        return HunterClass.discounted(wanted.price(), classes.percent(HunterClass.KUPIEC));
    }

    /** What the hunter pays for a level of an upgrade. */
    BigInteger price(Upgrade upgrade, int level) {
        return HunterClass.discounted(upgrade.price(level), classes.percent(HunterClass.KUPIEC));
    }

    // ---- the look of the shots ----

    /** The extras bought for the shots. */
    ShotWardrobe extras() {
        return extras;
    }

    /** Trails bought before the ribbon took their place in the shop; their owners keep them. */
    Set<Trail> trails() {
        return Set.copyOf(trails);
    }

    boolean owns(Trail trail) {
        return trails.contains(trail);
    }

    void addTrail(Trail trail) {
        trails.add(trail);
    }

    /** The chosen trail, empty for the weapon's own. */
    Optional<Trail> trail() {
        return Optional.ofNullable(trail);
    }

    /** Chooses an owned trail, or the weapon's own with empty. False if the trail is not owned. */
    boolean chooseTrail(Optional<Trail> chosen) {
        if (chosen.isPresent() && !trails.contains(chosen.get())) {
            return false;
        }
        trail = chosen.orElse(null);
        return true;
    }

    void addMoney(long amount) {
        addMoney(BigInteger.valueOf(amount));
    }

    void addMoney(BigInteger amount) {
        money = money.add(amount).max(BigInteger.ZERO);
    }

    /** Coins from playing: they count in a race for earned coins too ({@link RaceScore}). */
    void earn(long amount) {
        earn(BigInteger.valueOf(amount));
    }

    void earn(BigInteger amount) {
        addMoney(amount);
        race = race.plus(amount);
    }

    RaceScore race() {
        return race;
    }

    /** Moves the race score to the current season (a new season starts from zero). */
    void raceIn(YearMonth current) {
        race = race.in(current);
    }

    void restoreRace(RaceScore saved) {
        race = saved;
    }

    void addRange(long amount) {
        range = Math.max(0, Money.add(range, amount));
    }

    /**
     * Keeps a new catch. With no room left the weakest animal is sold for it, or the catch itself if
     * nothing the hunter has is weaker ({@link #givesWayTo}).
     */
    CatchOutcome addCatch(Specimen specimen) {
        caught++;
        book.record(specimen);
        if (animals.size() >= MAX_ANIMALS) {
            Optional<OwnedAnimal> weakest = givesWayTo(specimen);
            if (weakest.isEmpty()) {
                earn(specimen.sellValue());
                return CatchOutcome.SOLD;
            }
            sell(weakest.get().id());
        }
        OwnedAnimal animal = new OwnedAnimal(nextId++, specimen, placedCount() < slots);
        animals.add(animal);
        keepBest();
        return animals.get(indexOf(animal.id())).placed() ? CatchOutcome.PLACED : CatchOutcome.STORED;
    }

    /**
     * The animal that would be sold to make room for this one: the weakest in the storage, or in the
     * pen if the storage is empty. Never a helper. Empty while there is room, or when the new one is
     * not better.
     */
    Optional<OwnedAnimal> givesWayTo(Specimen specimen) {
        if (animals.size() < MAX_ANIMALS) {
            return Optional.empty();
        }
        return animals.stream()
                .filter(animal -> !team.contains(animal.id()))
                .min(Comparator.comparing(OwnedAnimal::placed)
                        .thenComparing(animal -> animal.specimen().income()))
                .filter(animal -> animal.specimen().income().compareTo(specimen.income()) < 0);
    }

    /**
     * A hit on the training target that counts {@code factor} times. Returns the range it gave, 0 if it
     * came too soon after the last one.
     */
    long train(long nowMillis, int factor) {
        if (nowMillis - lastTrainMillis < TRAIN_COOLDOWN_MILLIS) {
            return 0;
        }
        lastTrainMillis = nowMillis;
        long gained = Money.times(rangePerHit(), factor);
        range = Money.add(range, gained);
        return gained;
    }

    Purchase buyNextWeapon() {
        Optional<Weapon> next = weapon.next();
        if (next.isEmpty()) {
            return Purchase.MAXED;
        }
        if (!pay(price(next.get()))) {
            return Purchase.TOO_POOR;
        }
        weapon = next.get();
        // A new weapon goes straight into the hand.
        chosenWeapon = null;
        return Purchase.BOUGHT;
    }

    Purchase buyNextTarget() {
        Optional<TargetTier> next = target.next();
        if (next.isEmpty()) {
            return Purchase.MAXED;
        }
        if (!pay(next.get().price())) {
            return Purchase.TOO_POOR;
        }
        target = next.get();
        return Purchase.BOUGHT;
    }

    Purchase buySlots() {
        Optional<PenUpgrade> next = PenUpgrade.after(slots);
        if (next.isEmpty()) {
            return Purchase.MAXED;
        }
        if (!pay(next.get().price())) {
            return Purchase.TOO_POOR;
        }
        slots = next.get().slots();
        // A bigger pen shows the building that was just paid for.
        chosenLook = null;
        fillPen();
        return Purchase.BOUGHT;
    }

    Purchase buyUpgrade(Upgrade upgrade) {
        int next = level(upgrade) + 1;
        if (next > upgrade.maxLevel()) {
            return Purchase.MAXED;
        }
        if (!pay(price(upgrade, next))) {
            return Purchase.TOO_POOR;
        }
        upgrades.put(upgrade, next);
        return Purchase.BOUGHT;
    }

    /**
     * Puts an animal into the pen or takes it out. A choice made by hand ends {@link #bestFirst}:
     * it would undo the choice at once.
     */
    Toggle toggle(long id) {
        int index = indexOf(id);
        if (index < 0) {
            return Toggle.MISSING;
        }
        OwnedAnimal animal = animals.get(index);
        if (animal.placed()) {
            animals.set(index, animal.withPlaced(false));
            bestFirst = false;
            return Toggle.REMOVED;
        }
        if (placedCount() >= slots) {
            return Toggle.NO_SLOT;
        }
        // An animal goes either into the pen or with the hunter.
        team.remove(Long.valueOf(id));
        animals.set(index, animal.withPlaced(true));
        bestFirst = false;
        return Toggle.PLACED;
    }

    /** Sells one animal. Returns the coins it gave, or -1 if there is no such animal. */
    BigInteger sell(long id) {
        int index = indexOf(id);
        if (index < 0) {
            return BigInteger.valueOf(-1);
        }
        BigInteger value = animals.remove(index).specimen().sellValue();
        earn(value);
        keepBest();
        return value;
    }

    /** Sells every animal that is not in the pen. Returns the coins they gave. */
    BigInteger sellUnplaced() {
        BigInteger total = BigInteger.ZERO;
        for (OwnedAnimal animal : List.copyOf(animals)) {
            if (!animal.placed() && !team.contains(animal.id())) {
                total = total.add(animal.specimen().sellValue());
                animals.remove(animal);
            }
        }
        earn(total);
        return total;
    }

    /** True if the best earners take the places of the pen by themselves. Off until the player wants it. */
    boolean bestFirst() {
        return bestFirst;
    }

    void setBestFirst(boolean on) {
        bestFirst = on;
        keepBest();
    }

    /** From a save: the animals keep the places they are in. */
    void restoreBestFirst(boolean on) {
        bestFirst = on;
    }

    /** After the animals changed: the best earners move in, if the player left that to the game. */
    private void keepBest() {
        if (bestFirst) {
            placeBest();
        }
    }

    /** New places go to the best animals that have none; the ones the player chose stay. */
    private void fillPen() {
        keepBest();
        for (OwnedAnimal animal : animals()) {
            if (placedCount() >= slots) {
                return;
            }
            if (!animal.placed() && !team.contains(animal.id())) {
                animals.set(indexOf(animal.id()), animal.withPlaced(true));
            }
        }
    }

    /** Fills the pen with the best earners. */
    void placeBest() {
        // The helpers stay with the hunter.
        List<OwnedAnimal> best =
                animals().stream().filter(animal -> !team.contains(animal.id())).toList();
        for (int i = 0; i < best.size(); i++) {
            OwnedAnimal animal = best.get(i);
            int index = indexOf(animal.id());
            animals.set(index, animal.withPlaced(i < slots));
        }
    }

    /** Pays for a fast jump to a zone. */
    Purchase buyJump(long price) {
        return buyJump(BigInteger.valueOf(price));
    }

    Purchase buyJump(BigInteger price) {
        return pay(price) ? Purchase.BOUGHT : Purchase.TOO_POOR;
    }

    private boolean pay(BigInteger price) {
        if (price.signum() < 0 || money.compareTo(price) < 0) {
            return false;
        }
        money = money.subtract(price);
        return true;
    }

    private int indexOf(long id) {
        for (int i = 0; i < animals.size(); i++) {
            if (animals.get(i).id() == id) {
                return i;
            }
        }
        return -1;
    }
}
