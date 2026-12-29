package pl.mchosting.server.smecz;

import java.util.List;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Server;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/** The two items players hold in a match. */
final class SmeczItems {

    private static final NamespacedKey KIND = new NamespacedKey("mchosting", "smecz_item");
    private static final String LEAVE = "leave";
    /** Kind of the gloves in either hand. */
    static final String GLOVES = "gloves";

    private SmeczItems() {}

    /** The gloves in a hand, with what the mouse and the keys do in a match. */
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
            meta.getPersistentDataContainer().set(KIND, PersistentDataType.STRING, GLOVES);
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

    static ItemStack leave(Server server) {
        ItemStack item = new ItemStack(Material.OAK_DOOR);
        item.editMeta(meta -> {
            meta.customName(Text.item("<red><b>Wyjdź z meczu"));
            meta.lore(List.of(Text.item("<gray>Kliknij PPM, aby wrócić do lobby.")));
            meta.getPersistentDataContainer().set(KIND, PersistentDataType.STRING, LEAVE);
        });
        return ShopWindow.door(server, item);
    }

    static ItemStack leaveQueue(Server server) {
        return ShopWindow.door(
                server,
                tagged(
                        Material.OAK_DOOR,
                        "<red><b>Wyjdź z kolejki",
                        "leave_queue",
                        "<gray>Kliknij PPM, aby wrócić do lobby."));
    }

    static ItemStack shop() {
        return tagged(
                Material.EMERALD,
                "<green><b>Sklep • efekty piłki",
                "shop",
                "<gray>Ślady, efekty punktu i animacje za Mcoiny.");
    }

    static ItemStack modes() {
        return tagged(Material.SNOWBALL, "<gold><b>Wybierz mecz", "modes", "<gray>Albo stań na kolorowym polu.");
    }

    /** „Zagraj ponownie”: the same kind of match as the last one. */
    static ItemStack again(Mode mode) {
        return tagged(
                Material.SLIME_BALL,
                "<green><b>Zagraj ponownie • " + mode.displayName(),
                "again",
                "<gray>Kliknij PPM, aby od razu wrócić do tej samej gry.");
    }

    static ItemStack hub(Server server) {
        return ShopWindow.door(server, tagged(Material.OAK_DOOR, "<red><b>Wróć do huba", "hub", "<gray>Kliknij PPM."));
    }

    private static ItemStack tagged(Material material, String name, String kind, String lore) {
        ItemStack item = new ItemStack(material);
        item.editMeta(meta -> {
            meta.customName(Text.item(name));
            meta.lore(List.of(Text.item(lore)));
            meta.getPersistentDataContainer().set(KIND, PersistentDataType.STRING, kind);
        });
        return item;
    }

    static boolean isLeave(ItemStack item) {
        return is(item, LEAVE);
    }

    /** {@code shop}, {@code modes}, {@code hub}, {@code leave} or {@code gloves}. */
    static boolean is(ItemStack item, String kind) {
        return item != null
                && item.hasItemMeta()
                && kind.equals(item.getItemMeta().getPersistentDataContainer().get(KIND, PersistentDataType.STRING));
    }
}
