package pl.mchosting.server.kosmetyki;

import org.bukkit.NamespacedKey;
import org.bukkit.Server;
import org.bukkit.inventory.ItemStack;

/**
 * The server resource pack ({@code resourcepack/} in the repository). Its pictures are used only
 * when every player must have the pack, otherwise they would show missing textures.
 */
final class Pack {

    static final String NAMESPACE = "mchosting";

    private Pack() {}

    static boolean active(Server server) {
        String url = server.getResourcePack();
        return url != null && !url.isBlank() && server.isResourcePackRequired();
    }

    static ItemStack withModel(ItemStack stack, String path) {
        stack.editMeta(meta -> meta.setItemModel(new NamespacedKey(NAMESPACE, path)));
        return stack;
    }
}
