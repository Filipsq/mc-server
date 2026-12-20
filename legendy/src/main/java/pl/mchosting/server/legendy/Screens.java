package pl.mchosting.server.legendy;

import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;

/** Opening {@link Screen}s and turning inventory clicks into {@link Screen.Click}s. */
final class Screens {
    private Screens() {}

    /** Opens {@code screen} for {@code member}; the old menu (if any) stops receiving clicks. */
    static void show(Expedition.Member member, Screen screen) {
        member.menu = null;
        member.panel = PANEL;
        member.screen = screen;
        member.player.openInventory(screen.inventory());
    }

    /** {@code panel} value of a member who has a {@link Screen} open (old menus use -1..16). */
    static final int PANEL = 100;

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
                type.isLeftClick() && hotbar < 0,
                type.isRightClick() && hotbar < 0,
                type.isShiftClick(),
                hotbar);
    }
}
