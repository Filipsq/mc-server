package pl.mchosting.server.lowisko;

import java.util.Optional;

/**
 * Selling fish to the fisherman and buying rods, boats, bags and all the rest. Shells come only from fish that were caught and
 * from rewards that are given once; every sale takes the fish off the boat in the same step.
 */
final class Shop {

    /**
     * What a sale brought.
     *
     * @param kept fish that stayed on board because they have a star or go to the tavern
     */
    record Receipt(int sold, long shells, int kept) {}

    enum Answer {
        DONE,
        /** The player has it already. */
        OWNED,
        /** Not enough shells. */
        POOR,
        /** It is given for a deed, not sold, or there is nothing better. */
        NOT_SOLD
    }

    /** With ice in the hold fish stay fresh: the fisherman pays so many percent more for every level. */
    static final int ICE = 3;

    private Shop() {}

    /** What the fisherman pays this player for a fish. */
    static long pays(Journal journal, Catch fish) {
        return fish.value() * (100 + extra(journal)) / 100;
    }

    /** What this player gets on top of every price, in percent: for ice in the hold, a clever tongue and a famous boat. */
    static int extra(Journal journal) {
        return ICE * journal.level(Upgrade.LADOWNIA) + journal.value(Skill.TARGOWANIE) + journal.value(Stat.CENA);
    }

    /** "Sell all": every fish that nobody wants to keep. */
    static Receipt sellAll(Journal journal) {
        int sold = 0;
        long shells = 0;
        for (int place = journal.net.size() - 1; place >= 0; place--) {
            if (!journal.net.get(place).stays()) {
                shells += sell(journal, place);
                sold++;
            }
        }
        return new Receipt(sold, shells, journal.net.size());
    }

    /**
     * Puts a star on a fish, so that it stays on board when all others are sold, or takes the star away. One that was kept
     * for the cook is only set free.
     */
    static void star(Journal journal, Catch fish) {
        int place = journal.net.indexOf(fish);
        if (place >= 0) {
            journal.net.set(place, fish.ordered() ? fish.ordered(false) : fish.star(!fish.star()));
        }
    }

    /** One fish the player picked, whatever it is. */
    static long sell(Journal journal, int place) {
        long shells = pays(journal, journal.net.remove(place));
        journal.purse = journal.purse.plus(shells);
        journal.sold++;
        journal.earned = Math.min(Purse.MOST, journal.earned + shells);
        return shells;
    }

    /** What "sell all" would bring now. */
    static long worth(Journal journal) {
        return journal.net.stream()
                .filter(fish -> !fish.stays())
                .mapToLong(fish -> pays(journal, fish))
                .sum();
    }

    static Answer buy(Journal journal, Rod rod) {
        if (journal.rods.contains(rod)) {
            return Answer.OWNED;
        }
        if (rod.price <= 0) {
            return Answer.NOT_SOLD;
        }
        if (journal.purse.minus(rod.price).isEmpty()) {
            return Answer.POOR;
        }
        journal.purse = journal.purse.minus(rod.price).get();
        give(journal, rod);
        return Answer.DONE;
    }

    /** A new rod goes into the hand if it is better than the one there. */
    static void give(Journal journal, Rod rod) {
        journal.rods.add(rod);
        if (rod.compareTo(journal.rod) > 0) {
            journal.rod = rod;
        }
    }

    /** Every bait is bought after the one before it. */
    static Answer buy(Journal journal, Lure lure) {
        if (lure.compareTo(journal.lure) <= 0) {
            return Answer.OWNED;
        }
        if (journal.lure.next().filter(lure::equals).isEmpty()) {
            return Answer.NOT_SOLD;
        }
        if (journal.purse.minus(lure.price).isEmpty()) {
            return Answer.POOR;
        }
        journal.purse = journal.purse.minus(lure.price).get();
        journal.lure = lure;
        return Answer.DONE;
    }

    /** Every bag is bought after the one before it. */
    static Answer buy(Journal journal, Bag bag) {
        if (bag.compareTo(journal.bag) <= 0) {
            return Answer.OWNED;
        }
        if (journal.bag.next().filter(bag::equals).isEmpty()) {
            return Answer.NOT_SOLD;
        }
        if (journal.purse.minus(bag.price).isEmpty()) {
            return Answer.POOR;
        }
        journal.purse = journal.purse.minus(bag.price).get();
        journal.bag = bag;
        return Answer.DONE;
    }

    /** What a pack of groundbait costs. */
    static long pack(Groundbait kind) {
        return kind.price * Pantry.PACK;
    }

    /** A pack of groundbait; it is the kind that is thrown next. */
    static Answer buy(Journal journal, Groundbait kind) {
        if (journal.pantry.left(kind) + Pantry.PACK > Pantry.MOST) {
            return Answer.OWNED;
        }
        long price = pack(kind);
        if (journal.purse.minus(price).isEmpty()) {
            return Answer.POOR;
        }
        journal.purse = journal.purse.minus(price).get();
        journal.pantry.add(kind, Pantry.PACK);
        journal.pantry.chosen = kind;
        return Answer.DONE;
    }

    /** What groundbait is thrown with; every one is bought after the one before it. */
    static Answer buy(Journal journal, Thrower thrower) {
        if (journal.pantry.throwers.contains(thrower)) {
            return Answer.OWNED;
        }
        if (thrower.price <= 0 || !journal.pantry.throwers.contains(Thrower.values()[thrower.ordinal() - 1])) {
            return Answer.NOT_SOLD;
        }
        if (journal.purse.minus(thrower.price).isEmpty()) {
            return Answer.POOR;
        }
        journal.purse = journal.purse.minus(thrower.price).get();
        journal.pantry.throwers.add(thrower);
        journal.pantry.thrower = thrower;
        return Answer.DONE;
    }

    /** A boat, or the next part of one that is built part by part, see {@link Keel}. */
    static Answer buy(Journal journal, Boat boat) {
        if (journal.boats.contains(boat)) {
            return Answer.OWNED;
        }
        if (boat.price <= 0) {
            return Answer.NOT_SOLD;
        }
        Optional<Boolean> ready = Keel.build(journal, boat);
        if (ready.isEmpty()) {
            return Answer.POOR;
        }
        if (ready.get()) {
            journal.boats.add(boat);
            journal.boat = boat;
        }
        return Answer.DONE;
    }

    /** A paint is bought once, for all boats. */
    static Answer buy(Journal journal, Paint paint) {
        if (Paintwork.has(journal, paint)) {
            return Answer.OWNED;
        }
        if (paint.deed.isPresent()) {
            return Answer.NOT_SOLD;
        }
        if (journal.purse.minus(paint.price).isEmpty()) {
            return Answer.POOR;
        }
        journal.purse = journal.purse.minus(paint.price).get();
        journal.paintwork.bought.add(paint);
        return Answer.DONE;
    }

    /** The next level of an upgrade. */
    static Answer buy(Journal journal, Upgrade upgrade) {
        int level = journal.level(upgrade) + 1;
        if (level > upgrade.most()) {
            return Answer.NOT_SOLD;
        }
        if (journal.purse.minus(upgrade.price(level)).isEmpty()) {
            return Answer.POOR;
        }
        journal.purse = journal.purse.minus(upgrade.price(level)).get();
        journal.upgrades.put(upgrade, level);
        return Answer.DONE;
    }
}
