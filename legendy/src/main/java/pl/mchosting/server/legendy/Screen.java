package pl.mchosting.server.legendy;

import org.bukkit.inventory.Inventory;

/**
 * A Legends menu of the 2026-12 look (see {@code resourcepack/legendy_gui.py}) that handles its own
 * clicks. Open it with {@link Screens#show}; the plugin then cancels every click and drag while it is
 * the open top inventory (nothing can be moved, shift-clicked, swapped with a number key or the
 * off-hand, or dragged) and passes the click to {@link #click} one tick later, only if this screen
 * is still open for the same member. Clicks in the player's own inventory (for example the hotbar)
 * arrive with {@link Click#top()} false and the player inventory slot in {@link Click#slot()}.
 */
interface Screen {
    /** The chest this screen shows. */
    Inventory inventory();

    /** Handles one click (already cancelled). Runs on the main thread, a tick after the click. */
    void click(Click click);

    /**
     * One click. {@code slot} is the raw top slot when {@code top}, else the player inventory slot
     * (0..8 hotbar, 9..35 storage). {@code hotbar} is the number key pressed (0..8) or -1.
     */
    record Click(int slot, boolean top, boolean left, boolean right, boolean shift, int hotbar) {
        /** A plain left or right click with the mouse (no number key, no double click, no drop). */
        boolean mouse() {
            return hotbar < 0 && (left || right);
        }
    }
}
