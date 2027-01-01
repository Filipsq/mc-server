package pl.mchosting.server.core;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.io.IOException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.logging.Level;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import pl.mchosting.server.core.ResetRequest.Order;

/**
 * {@code /pelnyreset}: the owner asks for the {@link FullReset}, or takes the last one back, from
 * inside the game. Nothing happens before a code is typed back and a countdown ends. Then the server
 * saves and stops, and the reset is done while it starts the next time, because only then no plugin
 * holds anybody's progress in memory.
 */
final class ResetCommand implements Listener {

    /** Only the rank Właściciel gives it: not even operators have it. */
    static final String PERMISSION = "mchosting.core.reset";

    private static final int COUNTDOWN_SECONDS = 15;
    /** After that many ticks the rank of a player who joined has given its permissions. */
    private static final long RANK_TICKS = 40;
    /** More would push the rest of the message out of the chat. */
    private static final int MOST_REASONS = 8;

    private final JavaPlugin plugin;
    private final ResetConsent consent = new ResetConsent(new SecureRandom());
    private BukkitTask countdown;
    private boolean stopping;

    ResetCommand(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    LiteralCommandNode<CommandSourceStack> create() {
        return Commands.literal("pelnyreset")
                .requires(source -> source.getSender() instanceof Player player && player.hasPermission(PERMISSION))
                .executes(context -> ask(context, Order.RESET))
                .then(Commands.literal("cofnij").executes(context -> ask(context, Order.UNDO)))
                .then(Commands.literal("stop").executes(this::stop))
                .then(Commands.literal("tak")
                        .then(Commands.argument("kod", StringArgumentType.word())
                                .executes(this::agree)))
                .build();
    }

    private int ask(CommandContext<CommandSourceStack> context, Order order) {
        Player player = (Player) context.getSource().getSender();
        if (busy(player)) {
            return 0;
        }
        say(player, "<gray>Sprawdzam zapisy graczy, chwila…");
        UUID who = player.getUniqueId();
        Supplier<FullReset> reset = ResetStart.reset(plugin);
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            FullReset.Preview preview = reset.get().preview(order);
            if (plugin.isEnabled()) {
                plugin.getServer().getScheduler().runTask(plugin, () -> answer(who, order, preview));
            }
        });
        return Command.SINGLE_SUCCESS;
    }

    private void answer(UUID who, Order order, FullReset.Preview preview) {
        Player player = plugin.getServer().getPlayer(who);
        if (player == null || busy(player)) {
            return;
        }
        if (!preview.ok()) {
            say(player, "<red><text>", preview.headline());
            reasons(player, preview.lines());
            return;
        }
        if (order == Order.RESET) {
            say(player, "<red><bold>PEŁNY RESET WSZYSTKICH TRYBÓW</bold>");
            say(
                    player,
                    "<white>Każdy gracz, także ten, którego teraz nie ma, zacznie od zera w Łowcach, Legendach,"
                            + " Smeczu, Lewiatanie i Lesie. Znika też poziom konta i monety huba.");
            say(player, "<green>Zostają: mcoiny, rangi, kosmetyki, znajomi i rzeczy kupione za mcoiny w trybach.");
            say(player, "<gray><text>", preview.headline());
            if (!preview.lines().isEmpty()) {
                say(player, "<gold>Zgadzasz się też na to:");
                reasons(player, preview.lines());
            }
            say(player, "<gray>Przez 7 dni da się to cofnąć: /pelnyreset cofnij");
        } else {
            say(player, "<red><bold>COFNIĘCIE PEŁNEGO RESETU</bold>");
            say(
                    player,
                    "<white><text>. Zniknie to, co gracze zrobili po resecie. Zakupy za mcoiny zostaną.",
                    preview.headline());
        }
        String code = consent.ask(who, order, Instant.now());
        say(
                player,
                "<white>Serwer wyrzuci graczy i się wyłączy, a zrobi to przy następnym starcie. Jeśli sam nie wstanie,"
                        + " włącz go w panelu. Żeby potwierdzić, wpisz w ciągu 2 minut:");
        say(player, "<yellow>/pelnyreset tak <text>", code);
    }

    private int agree(CommandContext<CommandSourceStack> context) {
        Player player = (Player) context.getSource().getSender();
        if (busy(player)) {
            return 0;
        }
        Optional<Order> order =
                consent.answer(player.getUniqueId(), StringArgumentType.getString(context, "kod"), Instant.now());
        if (order.isEmpty()) {
            say(player, "<red>Zły albo stary kod. Nic się nie stało, zacznij od nowa: /pelnyreset");
            return 0;
        }
        plugin.getLogger()
                .warning("[Reset] Właściciel potwierdził w grze: " + order.get().word());
        say(player, "<gray>Żeby jeszcze przerwać: /pelnyreset stop");
        int[] left = {COUNTDOWN_SECONDS};
        countdown = plugin.getServer()
                .getScheduler()
                .runTaskTimer(
                        plugin,
                        () -> {
                            if (left[0] == 0) {
                                countdown.cancel();
                                countdown = null;
                                carryOut(player.getUniqueId(), order.get());
                                return;
                            }
                            if (left[0] == COUNTDOWN_SECONDS || left[0] <= 5) {
                                say(
                                        plugin.getServer(),
                                        "<gold>Serwer wyłączy się za <text> s. Zaraz wracamy!",
                                        String.valueOf(left[0]));
                            }
                            left[0]--;
                        },
                        0,
                        20);
        return Command.SINGLE_SUCCESS;
    }

    private int stop(CommandContext<CommandSourceStack> context) {
        Player player = (Player) context.getSource().getSender();
        if (countdown == null) {
            say(player, stopping ? "<red>Za późno, serwer już się wyłącza." : "<gray>Nic teraz nie odlicza.");
            return 0;
        }
        countdown.cancel();
        countdown = null;
        plugin.getLogger().warning("[Reset] Właściciel przerwał odliczanie, nic się nie zmienia");
        say(plugin.getServer(), "<green>Serwer jednak się nie wyłącza, gramy dalej.");
        return Command.SINGLE_SUCCESS;
    }

    private void carryOut(UUID who, Order order) {
        stopping = true;
        ResetRequest request = new ResetRequest(order, LocalDate.now(ResetStart.clock()), true);
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                FullReset.ask(plugin.getDataPath(), request);
            } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, "[Reset] Could not save the request", e);
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    stopping = false;
                    Player player = plugin.getServer().getPlayer(who);
                    if (player != null) {
                        say(player, "<red>Nie udało się zapisać prośby na dysku. Nic się nie zmieniło.");
                    }
                });
                return;
            }
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                Component bye = text("<gold>Serwer zaraz wróci.\n<gray>Dołącz ponownie za kilka minut.", "");
                List.copyOf(plugin.getServer().getOnlinePlayers()).forEach(player -> player.kick(bye));
                plugin.getServer().shutdown();
            });
        });
    }

    /** The owner hears in the game how it went, without looking into the console. */
    @EventHandler
    void onJoin(PlayerJoinEvent event) {
        Optional<FullReset.Outcome> last = ResetStart.last();
        if (last.isEmpty()) {
            return;
        }
        Player player = event.getPlayer();
        plugin.getServer()
                .getScheduler()
                .runTaskLater(
                        plugin,
                        () -> {
                            if (player.isOnline() && player.hasPermission(PERMISSION)) {
                                boolean ok = last.get().result() == FullReset.Result.OK;
                                say(
                                        player,
                                        (ok ? "<green>" : "<red>") + "<text>",
                                        last.get().headline());
                                if (!ok) {
                                    reasons(player, last.get().lines());
                                }
                            }
                        },
                        RANK_TICKS);
    }

    private boolean busy(Player player) {
        if (countdown == null && !stopping) {
            return false;
        }
        say(player, "<red>Odliczanie już trwa. Przerwiesz je przez /pelnyreset stop");
        return true;
    }

    private static void reasons(Player player, List<String> lines) {
        lines.stream().limit(MOST_REASONS).forEach(line -> say(player, "<gold>• <white><text>", line));
        if (lines.size() > MOST_REASONS) {
            say(player, "<gray>…i jeszcze <text>", String.valueOf(lines.size() - MOST_REASONS));
        }
    }

    private static void say(Audience who, String message) {
        say(who, message, "");
    }

    private static void say(Audience who, String message, String value) {
        who.sendMessage(text(message, value));
    }

    private static Component text(String message, String value) {
        return MiniMessage.miniMessage().deserialize(message, Placeholder.unparsed("text", value));
    }
}
