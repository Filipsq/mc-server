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

/**
 * Everything a player has in the game: coins, range, weapon, training target, pen size and
 * animals. Only placed animals earn, at most {@link #slots()} of them. Not thread-safe: used on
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
    private final Set<PenDecor> decor = EnumSet.noneOf(PenDecor.class);
    private long nextId = 1;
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
        if (decor.contains(item)) {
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
        if (animals.size() >= MAX_ANIMALS) {
            return;
        }
        animals.add(new OwnedAnimal(nextId++, specimen, placed && placedCount() < slots));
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
        return CatchRoll.luck(weapon, level(Upgrade.SZCZESCIE));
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

    long incomePerSecond() {
        long total = 0;
        for (OwnedAnimal animal : animals) {
            if (animal.placed()) {
                total = Money.add(total, animal.specimen().income());
            }
        }
        return total;
    }

    /** One second of pen income. */
    void earnSecond() {
        money = Money.add(money, incomePerSecond());
    }

    void addMoney(long amount) {
        money = Math.max(0, Money.add(money, amount));
    }

    void addRange(long amount) {
        range = Math.max(0, Money.add(range, amount));
    }

    CatchOutcome addCatch(Specimen specimen) {
        caught++;
        if (animals.size() >= MAX_ANIMALS) {
            money = Money.add(money, specimen.sellValue());
            return CatchOutcome.SOLD;
        }
        boolean place = placedCount() < slots;
        animals.add(new OwnedAnimal(nextId++, specimen, place));
        return place ? CatchOutcome.PLACED : CatchOutcome.STORED;
    }

    /** A hit on the training target. False if it came too soon after the last one. */
    boolean train(long nowMillis) {
        if (nowMillis - lastTrainMillis < TRAIN_COOLDOWN_MILLIS) {
            return false;
        }
        lastTrainMillis = nowMillis;
        range = Money.add(range, target.rangePerHit());
        return true;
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
            if (!animal.placed()) {
                total = Money.add(total, animal.specimen().sellValue());
                animals.remove(animal);
            }
        }
        money = Money.add(money, total);
        return total;
    }

    /** Fills the pen with the best earners. */
    void placeBest() {
        List<OwnedAnimal> best = animals();
        for (int i = 0; i < best.size(); i++) {
            OwnedAnimal animal = best.get(i);
            int index = indexOf(animal.id());
            animals.set(index, animal.withPlaced(i < slots));
        }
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
