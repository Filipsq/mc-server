package pl.mchosting.server.legendy;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import pl.mchosting.server.legendy.Expedition.Member;

/**
 * Base of the menus of the area "menu": a 6 row window whose slots map to actions. Only plain mouse
 * clicks run an action; everything else (number keys, drops) is ignored. A menu re-opens itself to
 * show changes, so its title (live numbers) is always current.
 */
abstract class MenuScreen implements Screen {
    final Menus menus;
    final Member member;
    final Player player;
    private Inventory inventory;
    private final Map<Integer, Consumer<Click>> actions = new HashMap<>();

    MenuScreen(Menus menus, Member member) {
        this.menus = menus;
        this.member = member;
        this.player = member.player;
    }

    /** The window title (painted window and live parts). */
    abstract Component title();

    /** Puts the items of the window. */
    abstract void fill();

    @Override
    public final Inventory inventory() {
        return inventory;
    }

    /** Whether the member may look at this menu now: in the Colosseum, unless a menu is made for another place. */
    boolean allowed() {
        return menus.idle(member);
    }

    /** Whether a click comes too soon to be meant for this menu, as the second half of a double click that opened it. */
    boolean early() {
        return false;
    }

    /** Opens (or re-opens, showing the current state) this menu. */
    final void open() {
        if (!allowed()) return;
        inventory = Bukkit.createInventory(null, 54, title());
        actions.clear();
        fill();
        Screens.show(member, this);
    }

    @Override
    public final void click(Click click) {
        if (!click.mouse() || early()) return;
        if (!allowed()) {
            player.closeInventory();
            return;
        }
        if (!click.top()) {
            below(click);
            return;
        }
        Consumer<Click> action = actions.get(click.slot());
        if (action != null) action.accept(click);
    }

    /** A click on the player's own things under the window; most menus have no use for it. */
    void below(Click click) {}

    final void put(int slot, ItemStack item, Consumer<Click> action) {
        inventory.setItem(slot, item);
        if (action != null) actions.put(slot, action);
        else actions.remove(slot);
    }

    final void put(int slot, ItemStack item, Runnable action) {
        put(slot, item, action == null ? null : click -> action.run());
    }

    /** The same item and action on several slots (a painted button wider than one slot). */
    final void area(int[] slots, ItemStack item, Consumer<Click> action) {
        for (int slot : slots) put(slot, item.clone(), action);
    }

    final void area(int[] slots, ItemStack item, Runnable action) {
        area(slots, item, action == null ? null : click -> action.run());
    }

    /**
     * A picture larger than one slot: the item stands in {@code centre}, the other {@code slots} carry the same
     * description and click with nothing drawn (without the resource pack they stay empty).
     */
    final void large(int[] slots, int centre, LegendStyle.Builder item, Runnable action) {
        largeArea(slots, centre, item, action == null ? null : click -> action.run());
    }

    /** As {@link #large}, for a picture whose two mouse buttons do different things. */
    final void largeArea(int[] slots, int centre, LegendStyle.Builder item, Consumer<Click> action) {
        put(centre, item.build(), action);
        if (!player.hasResourcePack()) return;
        ItemStack side = item.hidden(player).build();
        for (int slot : slots) if (slot != centre) put(slot, side.clone(), action);
    }

    /** Slots of the rectangle from {@code first} (top-left) to {@code last} (bottom-right). */
    static int[] rect(int first, int last) {
        int width = last % 9 - first % 9 + 1, height = last / 9 - first / 9 + 1;
        int[] slots = new int[width * height];
        for (int i = 0; i < slots.length; i++) slots[i] = first + i / width * 9 + i % width;
        return slots;
    }

    /** Hangs the arrow of the tutorial over a slot that has an item already; it does what it did. */
    final void point(int slot) {
        ItemStack item = inventory.getItem(slot);
        if (item != null) inventory.setItem(slot, pointed(player, item));
    }

    /** {@code item} as the arrow of the tutorial, or shining for a player without the resource pack. */
    static ItemStack pointed(Player player, ItemStack item) {
        ItemStack all = item.clone();
        all.editMeta(meta -> {
            if (player.hasResourcePack()) meta.setItemModel(TutorialArt.POINTER);
            else meta.setEnchantmentGlintOverride(true);
        });
        return all;
    }

    final void back(String where, Runnable action) {
        put(LegendStyle.BACK, LegendStyle.back(player, where), action);
    }

    final void home() {
        put(LegendStyle.HOME, LegendStyle.home(player), () -> menus.home(member));
    }

    final void close() {
        put(LegendStyle.CLOSE, LegendStyle.close(player), () -> player.closeInventory());
    }

    final void ping() {
        player.playSound(player, Sound.UI_BUTTON_CLICK, .5f, 1.2f);
    }

    final void deny(String message) {
        member.tell(message);
        player.playSound(player, Sound.ENTITY_VILLAGER_NO, .6f, 1f);
    }
}
