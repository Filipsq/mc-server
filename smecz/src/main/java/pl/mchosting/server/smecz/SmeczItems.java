package pl.mchosting.server.smecz;

import java.util.List;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/** The two items players hold in a match. */
final class SmeczItems {

    private static final NamespacedKey KIND = new NamespacedKey("mchosting", "smecz_item");
    private static final String LEAVE = "leave";

    private SmeczItems() {}

    /** In the hand all the time: right clicks only reach the server when something is held. */
    static ItemStack gloves() {
        ItemStack item = new ItemStack(Material.LEATHER);
        item.editMeta(meta -> {
            meta.customName(Text.item("<gold><b>Rękawice siatkarza"));
            meta.lore(List.of(
                    Text.item("<gray>LPM: <white>atak, w skoku smecz"),
                    Text.item("<gray>PPM: <white>wystawa (wysoko, dla kolegi)"),
                    Text.item("<gray>Shift: <white>szczupak do niskiej piłki"),
                    Text.item("<gray>Spacja 2×: <white>podwójny skok"),
                    Text.item("<gray>Piłka leci tam, gdzie patrzysz.")));
            meta.getPersistentDataContainer().set(KIND, PersistentDataType.STRING, "gloves");
        });
        return item;
    }

    /** Wool in the team colour, so everyone knows their side at a glance. */
    static ItemStack teamWool(int team) {
        boolean blue = team == Court.BLUE;
        ItemStack item = new ItemStack(blue ? Material.BLUE_WOOL : Material.RED_WOOL);
        item.editMeta(meta -> {
            meta.customName(Text.item("<b>Drużyna: " + Text.teamName(team)));
            meta.lore(List.of(
                    Text.item("<gray>Twoja połowa: " + (blue ? "niebieski koniec boiska" : "czerwony koniec boiska")),
                    Text.item("<gray>Piłka nie może spaść na Twoją stronę.")));
            meta.getPersistentDataContainer().set(KIND, PersistentDataType.STRING, "team");
        });
        return item;
    }

    static ItemStack leave() {
        ItemStack item = new ItemStack(Material.BARRIER);
        item.editMeta(meta -> {
            meta.customName(Text.item("<red><b>Wyjdź z meczu"));
            meta.lore(List.of(Text.item("<gray>Kliknij PPM, aby wrócić do huba.")));
            meta.getPersistentDataContainer().set(KIND, PersistentDataType.STRING, LEAVE);
        });
        return item;
    }

    static boolean isLeave(ItemStack item) {
        return item != null
                && item.hasItemMeta()
                && LEAVE.equals(item.getItemMeta().getPersistentDataContainer().get(KIND, PersistentDataType.STRING));
    }
}
