package pl.mchosting.server.legendy;

import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;

/** Opening {@link Screen}s and turning inventory clicks into {@link Screen.Click}s. */
final class Screens {
    private Screens() {}

    /** Opens {@code screen} for {@code member}; only this screen receives the member's clicks from now on. */
    static void show(Expedition.Member member, Screen screen) {
        member.screen = screen;
        member.player.openInventory(screen.inventory());
    }

    /** The screen {@code member} looks at now, or null. */
    static Screen open(Expedition.Member member) {
        Screen screen = member.screen;
        return screen != null && member.player.getOpenInventory().getTopInventory() == screen.inventory()
                ? screen
                : null;
    }

    /** The screen of {@code member} if the click happened in it, else null. */
    static Screen target(Expedition.Member member, InventoryClickEvent event) {
        Screen screen = member.screen;
        return screen != null && event.getView().getTopInventory() == screen.inventory() ? screen : null;
    }

    static Screen.Click of(InventoryClickEvent event) {
        boolean top = event.getRawSlot() < event.getView().getTopInventory().getSize();
        int slot = top ? event.getRawSlot() : event.getSlot();
        ClickType type = event.getClick();
        int hotbar = type == ClickType.NUMBER_KEY ? event.getHotbarButton() : -1;
        return new Screen.Click(
                slot,
                top,
                // Only plain and shift clicks count: a double click (collect to cursor) also arrives as a
                // left click first, and creative middle clicks or window-border clicks must not act.
                type == ClickType.LEFT || type == ClickType.SHIFT_LEFT,
                type == ClickType.RIGHT || type == ClickType.SHIFT_RIGHT,
                type.isShiftClick(),
                hotbar);
    }
}
