package pl.mchosting.server.rangi;

import io.papermc.paper.event.player.AsyncChatEvent;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Server;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;

/** Asks {@link ChatGuard} about every message and stars swear words in the ones that go through. */
final class ChatGuardListener implements Listener {

    private static final long TICK_MS = 50;

    /** The game's own commands that put a text in front of other players. */
    private static final Set<String> WHISPERS = Set.of("msg", "tell", "w", "teammsg", "tm");

    private final Plugin plugin;
    private final Server server;
    private final ChatGuard guard;

    /** When each online player would have joined, had they played all their time in one go. */
    private final Map<UUID, Long> playingSince = new ConcurrentHashMap<>();

    ChatGuardListener(Plugin plugin, ChatGuard guard) {
        this.plugin = plugin;
        this.server = plugin.getServer();
        this.guard = guard;
    }

    static long now() {
        return System.nanoTime() / 1_000_000;
    }

    /** Statistics may be read only on the main thread, so the time played is noted when a player joins. */
    void note(Player player) {
        playingSince.put(player.getUniqueId(), now() - player.getStatistic(Statistic.PLAY_ONE_MINUTE) * TICK_MS);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        note(player);
        long now = now();
        guard.joined(player.getUniqueId(), player.getName(), now - playingSince.get(player.getUniqueId()), now);
    }

    @EventHandler
    void onQuit(PlayerQuitEvent event) {
        playingSince.remove(event.getPlayer().getUniqueId());
    }

    // Before the rank is put in front (HIGH), after AuthMe has stopped those who aren't logged in.
    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    void onChat(AsyncChatEvent event) {
        String text = PlainTextComponentSerializer.plainText().serialize(event.message());
        if (stops(event.getPlayer(), text)) {
            event.setCancelled(true);
            return;
        }
        String clean = SwearFilter.clean(text);
        if (!clean.equals(text)) {
            event.message(Component.text(clean));
        }
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    void onCommand(PlayerCommandPreprocessEvent event) {
        String[] parts = event.getMessage().substring(1).split(" ", 3);
        String name = parts[0].toLowerCase(Locale.ROOT);
        if (name.startsWith("minecraft:")) {
            name = name.substring("minecraft:".length());
        }
        Player player = event.getPlayer();
        if (name.equals("me") && !isStaff(player)) {
            event.setCancelled(true);
            player.sendMessage(Text.text("<gray>Napisz to po prostu na czacie."));
            return;
        }
        if (!WHISPERS.contains(name)) {
            return;
        }
        boolean team = name.startsWith("t") && !name.equals("tell");
        String text = team ? String.join(" ", parts).substring(parts[0].length()) : parts.length == 3 ? parts[2] : "";
        if (!text.isBlank() && stops(player, text)) {
            event.setCancelled(true);
        }
    }

    /** Whether the message may not go out. Tells the player why, and the staff when it looks like an attack. */
    private boolean stops(Player player, String text) {
        if (isStaff(player)) {
            return false;
        }
        long now = now();
        long played = now - playingSince.getOrDefault(player.getUniqueId(), now);
        ChatGuard.Verdict verdict = guard.message(player.getUniqueId(), played, text, now);
        if (verdict.attackers() > 0 && plugin.isEnabled()) {
            server.getScheduler().runTask(plugin, () -> alarm(verdict.attackers()));
        }
        String why = switch (verdict.answer()) {
            case OK -> null;
            case CLOSED -> "<gray>Czat jest na chwilę wyłączony.";
            case NEWCOMER -> "<gray>Witaj! Na czacie napiszesz za <white><seconds> s</white>.";
            case SERIES -> "<gray>Na czacie napiszesz po 10 minutach gry.";
            case LINK -> "<gray>Linki można wysyłać po 10 minutach gry.";
            case TOO_FAST -> "<gray>Piszesz za szybko, poczekaj chwilę.";
            case REPEATED -> "<gray>To już było. Napisz coś innego.";
            case CROWD -> "<gray>Ktoś właśnie napisał to samo.";
        };
        if (why == null) {
            return false;
        }
        player.sendMessage(Text.text(
                why, Placeholder.unparsed("seconds", Long.toString((verdict.waitMs() + 999) / 1000))));
        return true;
    }

    private void alarm(int attackers) {
        Component message = Text.text(
                "<red>⚠ To samo napisało naraz <count> graczy. <gray>Świeże konta z tej grupy wyrzuca <white>/czat boty</white>, a <white>/czat wylacz</white> wyłącza czat.",
                Placeholder.unparsed("count", Integer.toString(attackers)));
        server.getConsoleSender().sendMessage(message);
        for (Player player : server.getOnlinePlayers()) {
            if (isStaff(player)) {
                player.sendMessage(message);
            }
        }
    }

    private static boolean isStaff(Player player) {
        return player.hasPermission(Permissions.CHAT_STAFF);
    }
}
