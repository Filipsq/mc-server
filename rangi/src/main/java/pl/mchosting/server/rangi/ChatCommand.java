package pl.mchosting.server.rangi;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.OfflinePlayer;
import org.bukkit.Server;
import org.bukkit.command.CommandSender;

/** {@code /czat} for staff and the console: closes, opens and clears the chat and removes bots. */
final class ChatCommand {

    /** Bots come back under new nicks anyway, and a viewer taken for one by mistake is soon back. */
    private static final Duration BAN = Duration.ofHours(1);

    /** Scrolls everything out of the chat window; the game keeps 100 lines. */
    private static final int BLANK_LINES = 100;

    private final Server server;
    private final ChatGuard guard;

    ChatCommand(Server server, ChatGuard guard) {
        this.server = server;
        this.guard = guard;
    }

    LiteralCommandNode<CommandSourceStack> create() {
        return Commands.literal("czat")
                .requires(source -> source.getSender().hasPermission(Permissions.CHAT_STAFF))
                .executes(this::help)
                .then(Commands.literal("wylacz").executes(context -> close(context, true)))
                .then(Commands.literal("wlacz").executes(context -> close(context, false)))
                .then(Commands.literal("wyczysc").executes(this::clear))
                .then(Commands.literal("boty").executes(this::bots))
                .build();
    }

    private int help(CommandContext<CommandSourceStack> context) {
        context.getSource()
                .getSender()
                .sendMessage(
                        Text.text(
                                "<gray>Czat jest teraz <state>.<newline>"
                                                .replace(
                                                        "<state>",
                                                        guard.closed()
                                                                ? "<red>wyłączony</red>"
                                                                : "<green>włączony</green>")
                                        + "<white>/czat wylacz</white> i <white>/czat wlacz</white>: kto nie jest z obsługi, nie pisze<newline>"
                                        + "<white>/czat wyczysc</white>: usuwa wszystkim to, co widać na czacie<newline>"
                                        + "<white>/czat boty</white>: wyrzuca na godzinę świeże konta, które pisały naraz to samo albo mają nicki z serii (bot1, bot2...)"));
        return Command.SINGLE_SUCCESS;
    }

    private int close(CommandContext<CommandSourceStack> context, boolean closed) {
        if (guard.closed() == closed) {
            context.getSource()
                    .getSender()
                    .sendMessage(
                            Text.text(closed ? "<gray>Czat już jest wyłączony." : "<gray>Czat już jest włączony."));
            return 0;
        }
        guard.setClosed(closed);
        server.broadcast(Text.text(
                closed ? "<yellow>Obsługa wyłączyła czat na chwilę." : "<green>Czat znowu działa, można pisać."));
        return Command.SINGLE_SUCCESS;
    }

    private int clear(CommandContext<CommandSourceStack> context) {
        Component blank = Component.text("\n".repeat(BLANK_LINES));
        server.getOnlinePlayers().forEach(player -> player.sendMessage(blank));
        server.broadcast(Text.text("<gray>Obsługa wyczyściła czat."));
        return Command.SINGLE_SUCCESS;
    }

    private int bots(CommandContext<CommandSourceStack> context) {
        CommandSender sender = context.getSource().getSender();
        List<String> names = new ArrayList<>();
        for (UUID id : guard.takeSuspects(ChatGuardListener.now())) {
            OfflinePlayer player = server.getOfflinePlayer(id);
            player.ban("Spam na czacie", BAN, sender.getName());
            if (player.getPlayer() != null) {
                player.getPlayer().kick(Text.text("<red>Spam na czacie.<newline><gray>Wróć za godzinę."));
            }
            names.add(player.getName() == null ? id.toString() : player.getName());
        }
        if (names.isEmpty()) {
            sender.sendMessage(
                    Text.text("<gray>W ostatnich 10 minutach nie było świeżych kont, które wyglądają na boty."));
            return 0;
        }
        sender.sendMessage(Text.text(
                "<green>Wyrzucone na godzinę (<count>): <white><names>",
                Placeholder.unparsed("count", Integer.toString(names.size())),
                Placeholder.unparsed("names", String.join(", ", names))));
        return Command.SINGLE_SUCCESS;
    }
}
