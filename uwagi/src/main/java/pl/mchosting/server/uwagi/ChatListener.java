package pl.mchosting.server.uwagi;

import io.papermc.paper.event.player.AsyncChatEvent;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;

/**
 * Keeps ordinary chat messages. Commands never come here, so private messages and logins don't
 * either; a message another plugin stopped (AuthMe before the login) is left out too.
 */
final class ChatListener implements Listener {

    /** Polish spellings of the commands. Not aliases: Bedrock players' game may not take such names. */
    private static final Map<String, String> SPELLINGS = Map.of("/pomysł", "/pomysl", "/błąd", "/blad");

    private final Plugin plugin;
    private final NoteStore store;
    private final Whereabouts whereabouts;
    private final IdeaCommand ideas;
    private final Clock clock;

    ChatListener(Plugin plugin, NoteStore store, Whereabouts whereabouts, IdeaCommand ideas, Clock clock) {
        this.plugin = plugin;
        this.store = store;
        this.whereabouts = whereabouts;
        this.ideas = ideas;
        this.clock = clock;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        Instant now = clock.instant();
        Cleaner.clean(PlainTextComponentSerializer.plainText().serialize(event.message()))
                .ifPresent(text -> {
                    if (!plugin.isEnabled()) {
                        return;
                    }
                    // The chat has its own thread; games say where a player is only on the main one.
                    plugin.getServer()
                            .getScheduler()
                            .runTask(
                                    plugin,
                                    () -> store.add(new Note(
                                            now, Kind.CHAT, player.getName(), whereabouts.game(player), text)));
                });
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    void onCommand(PlayerCommandPreprocessEvent event) {
        String message = event.getMessage();
        int end = message.indexOf(' ');
        String name = end < 0 ? message : message.substring(0, end);
        String ours = SPELLINGS.get(name.toLowerCase(Locale.ROOT));
        if (ours != null) {
            event.setMessage(ours + message.substring(name.length()));
        }
    }

    @EventHandler
    void onQuit(PlayerQuitEvent event) {
        ideas.forgetIfRested(event.getPlayer().getUniqueId());
    }
}
