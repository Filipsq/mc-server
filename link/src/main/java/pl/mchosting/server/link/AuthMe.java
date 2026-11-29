package pl.mchosting.server.link;

import java.lang.reflect.Method;
import java.util.Optional;
import java.util.logging.Logger;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * The few calls of AuthMe's API ({@code fr.xephi.authme.api.v3.AuthMeApi}) the login tickets need.
 * Reached by reflection: AuthMe is not on Maven Central and owners run various 5.x builds, and most
 * servers with this plugin have no AuthMe at all. Every method here takes the same names in all 5.x.
 */
final class AuthMe {

    private final Object api;
    private final Method isAuthenticated;
    private final Method isRegistered;
    private final Method forceLogin;
    private final Method forceRegister;

    private AuthMe(Object api, Class<?> type) throws ReflectiveOperationException {
        this.api = api;
        this.isAuthenticated = type.getMethod("isAuthenticated", Player.class);
        this.isRegistered = type.getMethod("isRegistered", String.class);
        this.forceLogin = type.getMethod("forceLogin", Player.class);
        this.forceRegister = type.getMethod("forceRegister", Player.class, String.class, boolean.class);
    }

    /** AuthMe's API when the plugin is installed and enabled, otherwise empty. */
    static Optional<AuthMe> find(Plugin authMe, Logger log) {
        if (authMe == null || !authMe.isEnabled()) {
            return Optional.empty();
        }
        try {
            Class<?> type = Class.forName(
                    "fr.xephi.authme.api.v3.AuthMeApi", true, authMe.getClass().getClassLoader());
            return Optional.of(new AuthMe(type.getMethod("getInstance").invoke(null), type));
        } catch (ReflectiveOperationException | LinkageError e) {
            log.warning("AuthMe is installed, but its API is not the one we know: logins don't carry over (" + e + ")");
            return Optional.empty();
        }
    }

    /** In memory; fine on the main thread. */
    boolean isAuthenticated(Player player) {
        return (boolean) call(isAuthenticated, player);
    }

    /** May ask AuthMe's database: call off the main thread. */
    boolean isRegistered(String name) {
        return (boolean) call(isRegistered, name);
    }

    void forceLogin(Player player) {
        call(forceLogin, player);
    }

    void forceRegister(Player player, String password) {
        call(forceRegister, player, password, true);
    }

    private Object call(Method method, Object... args) {
        try {
            return method.invoke(api, args);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("AuthMe " + method.getName() + " failed", e);
        }
    }
}
