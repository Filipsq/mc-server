package pl.mchosting.server.hub;

import org.bukkit.Server;

/**
 * The server resource pack ({@code resourcepack/} in the repository): menus and items use its
 * pictures only when every player must have it, otherwise they would show missing textures.
 */
final class HubPack {

    /** Namespace of everything in the pack. */
    static final String NAMESPACE = "mchosting";

    private HubPack() {}

    /** True if server.properties sends a resource pack that players must accept. */
    static boolean active(Server server) {
        String url = server.getResourcePack();
        return url != null && !url.isBlank() && server.isResourcePackRequired();
    }
}
