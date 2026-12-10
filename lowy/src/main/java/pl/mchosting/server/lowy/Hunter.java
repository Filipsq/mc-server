package pl.mchosting.server.lowy;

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

/**
 * Everything a player has in the game: coins, range, weapon, training target, pen size, animals,
 * crate keys, boosts and shot trails. Only placed animals earn, at most {@link #slots()} of them. Not thread-safe: used on
 * the main server thread only.
 */
final class Hunter {

    /** Animals kept at once (placed or not); one chest menu page. A new catch over it is sold. */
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

    private long money;
    private long range;
    private long caught;
    private Weapon weapon = Weapon.LUK_MYSLIWEGO;
    private TargetTier target = TargetTier.SLOMA;
    private int slots = PenUpgrade.BASE_SLOTS;
    private final List<OwnedAnimal> animals = new ArrayList<>();
    private final Map<Upgrade, Integer> upgrades = new EnumMap<>(Upgrade.class);
    private final Map<String, Integer> keys = new TreeMap<>();
    private final Boosts boosts = new Boosts();
    private final Set<Trail> trails = EnumSet.noneOf(Trail.class);
    private Trail trail;
    private final Set<PenDecor> decor = EnumSet.noneOf(PenDecor.class);
    private long nextId = 1;
    private int rebirths;
    /** Rebirth points not spent yet. */
    private int rebirthPoints;
    /** Step of the tutorial ({@link TutorialStep}), or -1 for a save from before the tutorial. */
    private int tutorial = -1;

    private final Map<RebirthPerk, Integer> perks = new EnumMap<>(RebirthPerk.class);
    private final Set<McoinBonus> mcoinBonuses = EnumSet.noneOf(McoinBonus.class);
    private final SpecimenBook book = new SpecimenBook();
    /** Ids of the animals in the helper team, in the order they joined. */
    private final List<Long> team = new ArrayList<>();

    private long lastTrainMillis = Long.MIN_VALUE / 2;

    static Hunter fresh() {
        return new Hunter();
    }

    /** For loading a saved player; animals are added with {@link #restore}. */
    static Hunter of(long money, long range, long caught, Weapon weapon, TargetTier target, int slots) {
        Hunter hunter = new Hunter();
        hunter.money = Math.max(0, money);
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

    void restoreDecor(PenDecor item) {
        decor.add(item);
    }

    boolean has(PenDecor item) {
        return decor.contains(item);
    }

    Set<PenDecor> decor() {
        return Collections.unmodifiableSet(decor);
    }

    Purchase buyDecor(PenDecor item) {
        if (decor.contains(item) || !item.forSale()) {
            return Purchase.MAXED;
        }
        if (!pay(item.price())) {
            return Purchase.TOO_POOR;
        }
        decor.add(item);
        return Purchase.BOUGHT;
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

    /** Pays for one spin of the banker's wheel. False if the coins are too few. */
    boolean payForWheel() {
        return pay(UpgradeWheel.price(incomePerSecond()));
    }

    boolean has(McoinBonus bonus) {
        return mcoinBonuses.contains(bonus);
    }

    Set<McoinBonus> mcoinBonuses() {
        return Collections.unmodifiableSet(mcoinBonuses);
    }

    /** Adds a bonus bought for mcoins (paid by the caller). False if the player has it already. */
    boolean addMcoinBonus(McoinBonus bonus) {
        return mcoinBonuses.add(bonus);
    }

    SpecimenBook book() {
        return book;
    }

    boolean canRebirth() {
        return Rebirth.allowed(range, rebirths);
    }

    /**
     * Starts over: coins, range, weapon, target and upgrades go back to the start; animals, the
     * pen, its look, keys, boosts, trails and the book stay. False if not allowed yet.
     */
    boolean rebirth() {
        if (!canRebirth()) {
            return false;
        }
        rebirthPoints += Rebirth.points(range);
        rebirths++;
        money = 0;
        range = 0;
        weapon = Weapon.LUK_MYSLIWEGO;
        target = TargetTier.SLOMA;
        upgrades.clear();
        return true;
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
            return TeamChange.LEFT;
        }
        if (team().size() >= teamSize()) {
            return TeamChange.FULL;
        }
        animals.set(index, animals.get(index).withPlaced(false));
        team.add(id);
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
        return CatchRoll.luck(weapon, level(Upgrade.SZCZESCIE), distance)
                * (1.0 + luckPercent() / 100.0)
                * mcoinFactor(McoinBonus.SZCZESCIE_X15);
    }

    private double mcoinFactor(McoinBonus bonus) {
        return has(bonus) ? bonus.hundredths() / 100.0 : 1.0;
    }

    private long withMcoinBonus(long amount, McoinBonus bonus) {
        return has(bonus) ? Money.times(amount, bonus.hundredths()) / 100 : amount;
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

    long money() {
        return money;
    }

    long range() {
        return range;
    }

    long caught() {
        return caught;
    }

    Weapon weapon() {
        return weapon;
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
        return weapon.speed() * (1.0 + Upgrade.SPEED_PER_LEVEL * level(Upgrade.CIECIWA));
    }

    Zone farthestZone() {
        return Zone.farthestUnlocked(range);
    }

    /** Animals, best earners first. */
    List<OwnedAnimal> animals() {
        List<OwnedAnimal> sorted = new ArrayList<>(animals);
        sorted.sort(Comparator.comparingLong(
                        (OwnedAnimal animal) -> animal.specimen().income())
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

    /** Coins the pen earns every second, with the coin boost. */
    long incomePerSecond() {
        long total = 0;
        for (OwnedAnimal animal : animals) {
            if (animal.placed()) {
                total = Money.add(total, animal.specimen().income());
            }
        }
        return boosts.apply(
                Boosts.Kind.PIENIADZE, withMcoinBonus(withPercent(total, coinsPercent()), McoinBonus.MONETY_X2));
    }

    /** One second of play: pen income, and boosts get a second shorter. */
    void earnSecond() {
        money = Money.add(money, incomePerSecond());
        boosts.tickSecond();
    }

    Boosts boosts() {
        return boosts;
    }

    /** Range one training hit gives now, with the range boost. */
    long rangePerHit() {
        return boosts.apply(
                Boosts.Kind.ZASIEG,
                withMcoinBonus(withPercent(target.rangePerHit(), rangePercent()), McoinBonus.ZASIEG_X2));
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
            case CrateReward.Level level -> {
                if (level(level.upgrade()) < level.upgrade().maxLevel()) {
                    upgrades.put(level.upgrade(), level(level.upgrade()) + 1);
                } else {
                    // Already the top level: a strong boost instead, so the win is never lost.
                    boosts.add(Boosts.Kind.PIENIADZE, 300, 600);
                }
            }
        }
    }

    // ---- shot trails ----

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
        money = Math.max(0, Money.add(money, amount));
    }

    void addRange(long amount) {
        range = Math.max(0, Money.add(range, amount));
    }

    CatchOutcome addCatch(Specimen specimen) {
        caught++;
        book.record(specimen);
        if (animals.size() >= MAX_ANIMALS) {
            money = Money.add(money, specimen.sellValue());
            return CatchOutcome.SOLD;
        }
        boolean place = placedCount() < slots;
        animals.add(new OwnedAnimal(nextId++, specimen, place));
        return place ? CatchOutcome.PLACED : CatchOutcome.STORED;
    }

    /**
     * A hit on the training target. Returns the range it gave, 0 if it came too soon after the
     * last one.
     */
    long train(long nowMillis) {
        if (nowMillis - lastTrainMillis < TRAIN_COOLDOWN_MILLIS) {
            return 0;
        }
        lastTrainMillis = nowMillis;
        long gained = rangePerHit();
        range = Money.add(range, gained);
        return gained;
    }

    Purchase buyNextWeapon() {
        Optional<Weapon> next = weapon.next();
        if (next.isEmpty()) {
            return Purchase.MAXED;
        }
        if (!pay(next.get().price())) {
            return Purchase.TOO_POOR;
        }
        weapon = next.get();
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
        return Purchase.BOUGHT;
    }

    Purchase buyUpgrade(Upgrade upgrade) {
        int next = level(upgrade) + 1;
        if (next > upgrade.maxLevel()) {
            return Purchase.MAXED;
        }
        if (!pay(upgrade.price(next))) {
            return Purchase.TOO_POOR;
        }
        upgrades.put(upgrade, next);
        return Purchase.BOUGHT;
    }

    /** Puts an animal into the pen or takes it out. */
    Toggle toggle(long id) {
        int index = indexOf(id);
        if (index < 0) {
            return Toggle.MISSING;
        }
        OwnedAnimal animal = animals.get(index);
        if (animal.placed()) {
            animals.set(index, animal.withPlaced(false));
            return Toggle.REMOVED;
        }
        if (placedCount() >= slots) {
            return Toggle.NO_SLOT;
        }
        // An animal goes either into the pen or with the hunter.
        team.remove(Long.valueOf(id));
        animals.set(index, animal.withPlaced(true));
        return Toggle.PLACED;
    }

    /** Sells one animal. Returns the coins it gave, or -1 if there is no such animal. */
    long sell(long id) {
        int index = indexOf(id);
        if (index < 0) {
            return -1;
        }
        long value = animals.remove(index).specimen().sellValue();
        money = Money.add(money, value);
        return value;
    }

    /** Sells every animal that is not in the pen. Returns the coins they gave. */
    long sellUnplaced() {
        long total = 0;
        for (OwnedAnimal animal : List.copyOf(animals)) {
            if (!animal.placed() && !team.contains(animal.id())) {
                total = Money.add(total, animal.specimen().sellValue());
                animals.remove(animal);
            }
        }
        money = Money.add(money, total);
        return total;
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
        return pay(price) ? Purchase.BOUGHT : Purchase.TOO_POOR;
    }

    private boolean pay(long price) {
        if (money < price) {
            return false;
        }
        money -= price;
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
