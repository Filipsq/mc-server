package pl.mchosting.server.legendy;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.StringJoiner;

/** What one player has from the alchemist: potions, talismans, free eggs, and what was paid for them. Pure. */
final class Satchel {
    /** Purchases that are remembered; the sums count all of them. */
    static final int REMEMBERED = 20;

    /**
     * One purchase.
     *
     * @param minute when, in minutes since 1970
     * @param step level of the talisman or piece of that day, from 1
     */
    record Purchase(long minute, Ware ware, int step, int price, boolean crystals) {}

    /** Levels of talismans; runs or eggs that are left of anything else. */
    private final Map<Ware, Integer> amounts = new EnumMap<>(Ware.class);
    /** Pieces bought on {@link #day}. */
    private final Map<Ware, Integer> bought = new EnumMap<>(Ware.class);

    private int day;
    private final Deque<Purchase> purchases = new ArrayDeque<>();
    private long mcoins, crystals;
    /** The potions that work on the run the player is on. Not saved: a run does not outlive the visit. */
    private final Set<Ware> brewed = EnumSet.noneOf(Ware.class);

    int level(Ware talisman) {
        return amounts.getOrDefault(talisman, 0);
    }

    /** Runs or eggs that are left of a potion, or eggs that open without crystals. */
    int left(Ware ware) {
        return amounts.getOrDefault(ware, 0);
    }

    /** Which of the prices of a ware is next, from 0; {@link Ware#STEPS} when nothing more can be bought (today). */
    int step(Ware ware, int today) {
        if (ware.kind == Ware.Kind.TALISMAN) return level(ware);
        return today == day ? bought.getOrDefault(ware, 0) : 0;
    }

    /** One piece or level more, whoever pays for it. */
    void give(Ware ware) {
        int more = ware.kind == Ware.Kind.TALISMAN ? 1 : ware.uses;
        amounts.merge(ware, more, Integer::sum);
    }

    /** Free eggs that were not bought: a gift of the tutorial. */
    void gift(int eggs) {
        amounts.merge(Ware.EGGS, eggs, Integer::sum);
    }

    /** Notes down a purchase that was just paid, and gives the ware. */
    void buy(Ware ware, int price, boolean forCrystals, long minute, int today) {
        int step = step(ware, today);
        if (step >= Ware.STEPS) throw new IllegalStateException("No more of " + ware);
        if (ware.kind != Ware.Kind.TALISMAN) {
            if (day != today) bought.clear();
            day = today;
            bought.put(ware, step + 1);
        }
        give(ware);
        if (forCrystals) crystals += price;
        else mcoins += price;
        purchases.addFirst(new Purchase(minute, ware, step + 1, price, forCrystals));
        while (purchases.size() > REMEMBERED) purchases.removeLast();
    }

    /** Takes everything away and starts the prices again; the list of purchases stays. */
    void empty() {
        amounts.clear();
        bought.clear();
        brewed.clear();
    }

    /**
     * The full reset: only what was paid for with mcoins stays, so talismans lose the levels that were bought last for
     * crystals. A free potion looks like a bought one, so whoever ever paid here keeps all of them.
     *
     * @return false when nothing here was ever paid for with mcoins
     */
    boolean keepBought() {
        if (mcoins == 0) return false;
        // The newest first. A level paid with mcoins needs those below it, however they were paid.
        Set<Ware> paid = EnumSet.noneOf(Ware.class);
        for (Purchase purchase : purchases) {
            if (!purchase.crystals) paid.add(purchase.ware);
            else if (!paid.contains(purchase.ware) && level(purchase.ware) == purchase.step)
                amounts.put(purchase.ware, purchase.step - 1);
        }
        purchases.removeIf(Purchase::crystals);
        crystals = 0;
        return true;
    }

    /** The full reset is undone: adds everything that was paid for with mcoins {@code since} this was saved. */
    void addBought(Satchel since) {
        Set<Purchase> known = Set.copyOf(purchases);
        List<Purchase> later = since.purchases.stream()
                .filter(purchase -> !purchase.crystals && !known.contains(purchase))
                .toList();
        for (Purchase purchase : later) if (step(purchase.ware) < Ware.STEPS) give(purchase.ware);
        // More was bought than is remembered: then rather too much than too little.
        if (since.mcoins - mcoins > later.stream().mapToLong(Purchase::price).sum())
            since.amounts.forEach((ware, amount) -> amounts.merge(ware, amount, Math::max));
        for (Purchase purchase : later.reversed()) purchases.addFirst(purchase);
        while (purchases.size() > REMEMBERED) purchases.removeLast();
        mcoins = Math.max(mcoins, since.mcoins);
    }

    /** Talismans have a highest level, everything else can pile up. */
    private int step(Ware ware) {
        return ware.kind == Ware.Kind.TALISMAN ? level(ware) : 0;
    }

    /** The last purchases, the newest first. */
    List<Purchase> purchases() {
        return List.copyOf(purchases);
    }

    /** Everything the player ever paid here. */
    long spentMcoins() {
        return mcoins;
    }

    long spentCrystals() {
        return crystals;
    }

    // ------------------------------------------------------------------------------- what it does

    /** A run begins: every potion for runs gives one of its uses for it. Returns those that work now. */
    Set<Ware> begin() {
        brewed.clear();
        for (Ware brew : Ware.BREWS) if (use(brew)) brewed.add(brew);
        return Set.copyOf(brewed);
    }

    /** The run is over, or a trial begins, where no potion works. */
    void end() {
        brewed.clear();
    }

    private boolean use(Ware ware) {
        int left = left(ware);
        if (left == 0) return false;
        amounts.put(ware, left - 1);
        return true;
    }

    private double share(Ware talisman, Ware potion) {
        return talisman.share(level(talisman)) + (brewed.contains(potion) ? potion.share(0) : 0);
    }

    /** What is added to the damage of the player's weapon, as a fraction. */
    double weapon() {
        return share(Ware.STRENGTH_TALISMAN, Ware.STRENGTH);
    }

    /** What is added to the damage of the player's companions. */
    double companions() {
        return share(Ware.POWER_TALISMAN, Ware.POWER);
    }

    /** What is added to the bonuses of the player's armour. */
    double armor() {
        return Ware.ARMOR_TALISMAN.share(level(Ware.ARMOR_TALISMAN));
    }

    /** What is added to the chances of the epic and rarer companions of the next egg. */
    double eggs() {
        return Ware.LUCK_TALISMAN.share(level(Ware.LUCK_TALISMAN)) + (left(Ware.LUCK) > 0 ? Ware.LUCK.share(0) : 0);
    }

    /** What is added to the chance of an epic weapon or a better one. */
    double weapons() {
        return Ware.LUCK_TALISMAN.share(level(Ware.LUCK_TALISMAN));
    }

    /** Crystals the potion of wealth adds to {@code gems} earned on this run. */
    int extra(int gems) {
        return brewed.contains(Ware.WEALTH) ? (int) Math.round(gems * Ware.WEALTH.share(0)) : 0;
    }

    /** An egg was opened with the luck of {@link #eggs}. */
    void hatched() {
        use(Ware.LUCK);
    }

    /** Pays for an egg with one that was bought here; false when there is none. */
    boolean freeEgg() {
        return use(Ware.EGGS);
    }

    // -------------------------------------------------------------------------------------- saving

    private static final String FORMAT = "1", CRYSTALS = "k", MCOINS = "m";

    /** Format, day, both sums; then a field for every ware and every purchase, the newest first. */
    String save() {
        StringJoiner s = new StringJoiner(";")
                .add(FORMAT)
                .add(String.valueOf(day))
                .add(String.valueOf(mcoins))
                .add(String.valueOf(crystals));
        for (Ware ware : Ware.values()) {
            int amount = amounts.getOrDefault(ware, 0), pieces = bought.getOrDefault(ware, 0);
            if (amount > 0 || pieces > 0) s.add(ware.id + ":" + amount + ":" + pieces);
        }
        for (Purchase p : purchases)
            s.add(p.ware.id + ":" + p.minute + ":" + p.step + ":" + p.price + ":" + (p.crystals ? CRYSTALS : MCOINS));
        return s.toString();
    }

    /**
     * Reads what {@link #save} wrote. Wares that are no longer sold are dropped.
     *
     * @throws IllegalArgumentException when the save is broken: what a player paid for must not vanish silently
     */
    static Satchel load(String data) {
        Satchel satchel = new Satchel();
        if (data == null || data.isEmpty()) return satchel;
        String[] fields = data.split(";");
        if (fields.length < 4 || !fields[0].equals(FORMAT))
            throw new IllegalArgumentException("Unknown satchel format");
        satchel.day = Integer.parseInt(fields[1]);
        satchel.mcoins = Long.parseLong(fields[2]);
        satchel.crystals = Long.parseLong(fields[3]);
        List<Purchase> purchases = new ArrayList<>();
        for (int i = 4; i < fields.length; i++) {
            String[] values = fields[i].split(":");
            if (values.length != 3 && values.length != 5) throw new IllegalArgumentException("Broken satchel");
            Ware ware = Ware.byId(values[0]);
            if (ware == null) continue;
            if (values.length == 5) {
                purchases.add(new Purchase(
                        Long.parseLong(values[1]),
                        ware,
                        Integer.parseInt(values[2]),
                        Integer.parseInt(values[3]),
                        values[4].equals(CRYSTALS)));
                continue;
            }
            int most = ware.kind == Ware.Kind.TALISMAN ? Ware.STEPS : Integer.MAX_VALUE;
            satchel.amounts.put(ware, Math.clamp(Integer.parseInt(values[1]), 0, most));
            satchel.bought.put(ware, Math.clamp(Integer.parseInt(values[2]), 0, Ware.STEPS));
        }
        satchel.purchases.addAll(purchases);
        return satchel;
    }
}
