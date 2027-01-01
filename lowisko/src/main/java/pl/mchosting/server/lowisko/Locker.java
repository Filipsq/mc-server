package pl.mchosting.server.lowisko;

import java.util.Arrays;
import java.util.Optional;

/**
 * What lies where when a player opens the inventory, see {@link Creel}: in the first row the bag and the best fish, in the last one
 * on the left what helps to catch fish and on the right what comes next, the statistics and the album. What is in the {@link Hotbar} is
 * not here a second time: a click there opens its window. What a thing looks like and says is in {@link Tag}.
 */
enum Locker {
    BAG(9),
    /** The shop of the whole network with the wardrobe in it, right above the statistics. */
    SHOP(25),
    LURE(27),
    TROPHY(28),
    ANIMAL(29),
    TREE(30),
    NEXT_ROD(32),
    NEXT_BOAT(33),
    STATS(34),
    /** In the corner, right above the door in the hotbar. */
    ALBUM(35);

    /** The slots of an inventory above the hotbar. */
    static final int FIRST = 9;

    static final int LAST = 35;

    /** The slots for fish, all beside the bag; how many there are. */
    static final int FISH = 8;

    final int slot;

    Locker(int slot) {
        this.slot = slot;
    }

    static Optional<Locker> at(int slot) {
        return Arrays.stream(values()).filter(one -> one.slot == slot).findFirst();
    }

    /** Which of the fish lies in a slot, from 0; or -1. */
    static int fish(int slot) {
        int place = slot - BAG.slot - 1;
        return place >= 0 && place < FISH ? place : -1;
    }

    static int slot(int fish) {
        return BAG.slot + 1 + fish;
    }
}
