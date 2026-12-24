package pl.mchosting.server.legendy;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/**
 * One guild window: a 6 row chest with items and the action of every clickable slot. Only plain
 * mouse clicks in the chest run actions; a screen runs at most one action that changes data
 * ({@link #once}), so a double click cannot pay twice.
 */
final class GuildScreen implements Screen {
    /** The second click of a double click comes sooner than this and does not count as an answer. */
    private static final long DOUBLE_CLICK = 500;

    private final Inventory inventory;
    private final Map<Integer, Consumer<Click>> actions = new HashMap<>();
    private final long opened = System.currentTimeMillis();
    private boolean spent;

    GuildScreen(Component title) {
        inventory = Bukkit.createInventory(null, 54, title);
    }

    @Override
    public Inventory inventory() {
        return inventory;
    }

    void set(int slot, ItemStack item) {
        inventory.setItem(slot, item);
    }

    void button(int slot, ItemStack item, Runnable action) {
        button(slot, item, click -> action.run());
    }

    void button(int slot, ItemStack item, Consumer<Click> action) {
        inventory.setItem(slot, item);
        actions.put(slot, action);
    }

    /** The same item and action on several slots (a painted button wider than one slot). */
    void buttons(int[] slots, ItemStack item, Runnable action) {
        for (int slot : slots) button(slot, item.clone(), action);
    }

    /** Wraps an action that changes data: it runs at most once for this screen. */
    Runnable once(Runnable action) {
        return () -> {
            if (spent) return;
            spent = true;
            action.run();
        };
    }

    /** Like {@link #once}, for a button that lies where the one that opened this window was. */
    Runnable sure(Runnable action) {
        Runnable once = once(action);
        return () -> {
            if (System.currentTimeMillis() - opened >= DOUBLE_CLICK) once.run();
        };
    }

    @Override
    public void click(Click click) {
        if (!click.top() || !click.mouse()) return;
        Consumer<Click> action = actions.get(click.slot());
        if (action != null) action.accept(click);
    }

    /** Slots of the rectangle from {@code first} (top-left) to {@code last} (bottom-right). */
    static int[] rect(int first, int last) {
        int c0 = first % 9, r0 = first / 9, c1 = last % 9, r1 = last / 9;
        int[] out = new int[(c1 - c0 + 1) * (r1 - r0 + 1)];
        int i = 0;
        for (int r = r0; r <= r1; r++) for (int c = c0; c <= c1; c++) out[i++] = r * 9 + c;
        return out;
    }
}
