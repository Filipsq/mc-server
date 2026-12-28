package pl.mchosting.server.rangi;

import io.papermc.paper.chat.ChatRenderer;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/** Shows the rank when a player joins and before every chat message. */
final class RankListener implements Listener {

    private final Ranks ranks;

    RankListener(Ranks ranks) {
        this.ranks = ranks;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    void onJoin(PlayerJoinEvent event) {
        ranks.apply(event.getPlayer());
    }

    @EventHandler
    void onQuit(PlayerQuitEvent event) {
        ranks.forget(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    void onChat(AsyncChatEvent event) {
        // Read on the chat thread; a rank change shows up from the next message, which is fine.
        Rank rank = ranks.rank(event.getPlayer());
        Component nick = Text.nick(rank, event.getPlayer().getName(), ranks.pack());
        String body = rank.hasTag() ? "<white><message></white>" : "<gray><message></gray>";
        event.renderer(ChatRenderer.viewerUnaware((source, displayName, message) -> nick.append(
                Text.text("<dark_gray> » </dark_gray>" + body, Placeholder.component("message", message)))));
    }
}
