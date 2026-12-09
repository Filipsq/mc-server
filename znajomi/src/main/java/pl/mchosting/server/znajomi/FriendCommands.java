package pl.mchosting.server.znajomi;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.Locale;
import java.util.UUID;
import java.util.function.BiConsumer;
import org.bukkit.entity.Player;

/**
 * {@code /znajomi}: the menu, and {@code dodaj | akceptuj | odrzuc | usun | dolacz <nick>} plus
 * {@code lista} for players who prefer typing.
 */
final class FriendCommands {

    private static final String NICK = "nick";

    private final Friends friends;

    FriendCommands(Friends friends) {
        this.friends = friends;
    }

    LiteralCommandNode<CommandSourceStack> create() {
        return Commands.literal("znajomi")
                .requires(source -> source.getExecutor() instanceof Player)
                .executes(context -> {
                    friends.openMenu(player(context).getUniqueId());
                    return Command.SINGLE_SUCCESS;
                })
                .then(withNick("dodaj", Suggest.ONLINE, friends::invite))
                .then(withNick("akceptuj", Suggest.REQUESTS, friends::accept))
                .then(withNick("odrzuc", Suggest.REQUESTS, friends::decline))
                .then(withNick("usun", Suggest.FRIENDS, friends::remove))
                .then(withNick("dolacz", Suggest.FRIENDS, friends::follow))
                .then(Commands.literal("lista").executes(context -> {
                    friends.showList(player(context));
                    return Command.SINGLE_SUCCESS;
                }))
                .build();
    }

    private enum Suggest {
        ONLINE,
        REQUESTS,
        FRIENDS
    }

    private LiteralArgumentBuilder<CommandSourceStack> withNick(
            String name, Suggest suggest, BiConsumer<Player, String> action) {
        return Commands.literal(name)
                .executes(context -> {
                    player(context)
                            .sendMessage(Text.text("<yellow>Podaj nick: <white>/znajomi " + name
                                    + " nick</white>. <gray>Albo" + " otwórz menu: <white>/znajomi"));
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.argument(NICK, StringArgumentType.word())
                        .suggests((context, builder) -> {
                            if (context.getSource().getExecutor() instanceof Player player) {
                                String typed = builder.getRemainingLowerCase();
                                for (String nick : suggestions(player, suggest)) {
                                    if (nick.toLowerCase(Locale.ROOT).startsWith(typed)) {
                                        builder.suggest(nick);
                                    }
                                }
                            }
                            return builder.buildFuture();
                        })
                        .executes(context -> {
                            action.accept(player(context), StringArgumentType.getString(context, NICK));
                            return Command.SINGLE_SUCCESS;
                        }));
    }

    private Iterable<String> suggestions(Player player, Suggest suggest) {
        UUID id = player.getUniqueId();
        return switch (suggest) {
            case ONLINE ->
                friends.invitable(player).stream().map(Player::getName).toList();
            case REQUESTS ->
                friends.book().requestsFor(id, friends.now()).stream()
                        .map(friends.book()::nameOf)
                        .toList();
            case FRIENDS ->
                friends.sortedFriends(id).stream().map(friends.book()::nameOf).toList();
        };
    }

    private static Player player(CommandContext<CommandSourceStack> context) {
        return (Player) context.getSource().getExecutor();
    }
}
