package pl.mchosting.server.uwagi;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.CommandSender;

/** {@code /uwagi}: puts what players said since the last evening into the server's log right now. */
final class ListCommand {

    static final String ADMIN = "mchosting.uwagi.admin";

    private final Lists lists;

    ListCommand(Lists lists) {
        this.lists = lists;
    }

    LiteralCommandNode<CommandSourceStack> create() {
        return Commands.literal("uwagi")
                .requires(Commands.unrestricted(source -> source.getSender().hasPermission(ADMIN)))
                .executes(context -> {
                    CommandSender sender = context.getSource().getSender();
                    lists.logCurrent(list -> sender.sendMessage(Text.text(
                            "<green>Lista od <since> jest w konsoli serwera.</green> <gray>Pomysły i błędy: <white><ideas></white>, wiadomości z czatu: <white><chat></white>.",
                            Placeholder.unparsed("since", list.since()),
                            Placeholder.unparsed("ideas", Integer.toString(list.ideas())),
                            Placeholder.unparsed("chat", Integer.toString(list.chat())))));
                    return Command.SINGLE_SUCCESS;
                })
                .build();
    }
}
