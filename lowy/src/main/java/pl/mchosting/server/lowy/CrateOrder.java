package pl.mchosting.server.lowy;

/**
 * What it takes to open some crates of one kind at once: the keys the hunter has go first, and the missing ones are
 * bought for mcoins. Pure.
 *
 * @param count crates that are opened
 * @param used keys of the hunter that go into them
 * @param missing keys that are bought
 * @param price mcoins for the missing keys
 */
record CrateOrder(int count, int used, int missing, long price) {

    static CrateOrder of(int count, int keys, long keyPrice) {
        if (count < 1) {
            throw new IllegalArgumentException("Nothing to open");
        }
        int used = Math.clamp(keys, 0, count);
        int missing = count - used;
        return new CrateOrder(count, used, missing, Money.times(keyPrice, missing));
    }

    /** Whether to ask before mcoins are paid: one crate is a small thing, five or ten are not. */
    boolean asks() {
        return count > 1 && price > 0;
    }
}
