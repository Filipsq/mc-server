package pl.mchosting.server.hub;

import java.lang.reflect.Method;
import java.util.function.Predicate;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/** Wait for AuthMe to finish restoring the player's inventory, including automatic sessions. */
final class HubLogin {
    private final Predicate<Player> authenticated;
    private final LoginState state = new LoginState();

    HubLogin(Plugin hub) {
        Plugin auth = hub.getServer().getPluginManager().getPlugin("AuthMe");
        authenticated = auth == null ? null : lookup(hub, auth);
    }

    boolean enabled() {
        return authenticated != null;
    }

    boolean ready(Player player) {
        return !enabled() || (state.ready(player.getUniqueId()) && authenticated.test(player));
    }

    boolean justReady(Player player) {
        return state.sample(player.getUniqueId(), authenticated.test(player));
    }

    void forget(Player player) {
        state.sample(player.getUniqueId(), false);
    }

    private static Predicate<Player> lookup(Plugin hub, Plugin auth) {
        try {
            Class<?> type = Class.forName(
                    "fr.xephi.authme.api.v3.AuthMeApi", true, auth.getClass().getClassLoader());
            Object api = type.getMethod("getInstance").invoke(null);
            Method check = type.getMethod("isAuthenticated", Player.class);
            return player -> {
                if (!auth.isEnabled()) return false;
                try {
                    return Boolean.TRUE.equals(check.invoke(api, player));
                } catch (ReflectiveOperationException | LinkageError e) {
                    return false;
                }
            };
        } catch (ReflectiveOperationException | LinkageError e) {
            hub.getLogger().severe("Cannot check AuthMe login, hub menus locked: " + e);
            return player -> false;
        }
    }
}
