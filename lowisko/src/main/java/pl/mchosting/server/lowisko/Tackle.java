package pl.mchosting.server.lowisko;

import java.util.List;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** The rod in the hand of every player: how it looks and what its {@link Power} does. */
final class Tackle implements Part {

    private final LowiskoPlugin game;

    Tackle(LowiskoPlugin game) {
        this.game = game;
    }

    @Override
    public void join(Player player, Journal journal) {
        player.getInventory().setItem(Hotbar.ROD, item(journal.rod));
    }

    private static ItemStack item(Rod rod) {
        ItemStack item = new ItemStack(Material.FISHING_ROD);
        item.editMeta(meta -> {
            meta.customName(Texts.item("<#8fe9ff><b>" + rod.label));
            meta.lore(List.of(
                    Texts.item("<gray>PPM: zarzuć, a gdy spławik zniknie, zatnij."),
                    Texts.item("<gray>W czasie holu trzymaj <yellow>spację</yellow>.")));
            meta.setUnbreakable(true);
        });
        return item;
    }
}
