package pl.mchosting.server.lowisko;

/**
 * Where a window about gear or boats was opened.
 *
 * @param sells whether somebody is there who sells; everywhere else one can look and take another thing that one has
 * @param before the window to go back to, or null
 */
record Counter(boolean sells, Window before) {

    static final Counter SHOP = new Counter(true, null);

    /** Somewhere on the way, from the inventory. */
    static final Counter BAG = new Counter(false, null);
}
