package pl.mchosting.server.lowisko;

/**
 * Selling fish to the fisherman and buying rods, boats and upgrades. Shells come only from fish that were caught and from
 * rewards that are given once; every sale takes the fish out of the net in the same step.
 */
final class Shop {

    /**
     * What a sale brought.
     *
     * @param kept fish that stayed in the net: first catches, records and mutations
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

    /** What this player gets on top of every price, in percent: for ice in the hold and for a clever tongue. */
    static int extra(Journal journal) {
        return ICE * journal.level(Upgrade.LADOWNIA) + journal.value(Skill.TARGOWANIE);
    }

    /** "Sell all": every ordinary fish. First catches, records and mutations stay in the net. */
    static Receipt sellAll(Journal journal) {
        return sell(journal, false);
    }

    /** Everything in the net, after the player said yes to selling the special fish too. */
    static Receipt sellSpecialToo(Journal journal) {
        return sell(journal, true);
    }

    private static Receipt sell(Journal journal, boolean special) {
        int sold = 0;
        long shells = 0;
        for (int place = journal.net.size() - 1; place >= 0; place--) {
            if (special || !journal.net.get(place).kept()) {
                shells += sell(journal, place);
                sold++;
            }
        }
        return new Receipt(sold, shells, journal.net.size());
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
    static long ordinary(Journal journal) {
        return journal.net.stream()
                .filter(fish -> !fish.kept())
                .mapToLong(fish -> pays(journal, fish))
                .sum();
    }

    /** What the special fish in the net would bring, to ask the player before they are sold. */
    static long special(Journal journal) {
        return journal.net.stream()
                .filter(Catch::kept)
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

    static Answer buy(Journal journal, Boat boat) {
        if (journal.boats.contains(boat)) {
            return Answer.OWNED;
        }
        if (boat.price <= 0) {
            return Answer.NOT_SOLD;
        }
        if (journal.purse.minus(boat.price).isEmpty()) {
            return Answer.POOR;
        }
        journal.purse = journal.purse.minus(boat.price).get();
        journal.boats.add(boat);
        journal.boat = boat;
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
