package pl.mchosting.server.link;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.time.Clock;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.NamespacedKey;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import pl.mchosting.server.link.ticket.LoginTicket;

/**
 * {@code /serwer <name>} and {@code /lobby}: send a player to another of the owner's linked servers
 * with Minecraft's transfer. When this server may vouch for them (see {@link LoginRules#mayVouch}), a
 * signed login ticket goes along in a cookie, so they don't type their password again over there.
 */
final class ServerCommand {

    static final NamespacedKey COOKIE = Objects.requireNonNull(
            NamespacedKey.fromString(LoginTicket.COOKIE_NAMESPACE + ":" + LoginTicket.COOKIE_KEY));

    private static final MiniMessage MINI = MiniMessage.miniMessage();

    private final Server server;
    private final NetworkConfig network;
    private final LinkConfig.Signing signing;
    private final Optional<AuthMe> authMe;
    private final Cooldown cooldown;
    private final Clock clock;

    ServerCommand(
            Server server,
            NetworkConfig network,
            LinkConfig.Signing signing,
            Optional<AuthMe> authMe,
            Cooldown cooldown,
            Clock clock) {
        this.server = server;
        this.network = network;
        this.signing = signing;
        this.authMe = authMe;
        this.cooldown = cooldown;
        this.clock = clock;
    }

    LiteralCommandNode<CommandSourceStack> serverNode() {
        return Commands.literal("serwer")
                .requires(source -> source.getExecutor() instanceof Player)
                .executes(context -> {
                    list((Player) context.getSource().getExecutor());
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.argument("nazwa", StringArgumentType.word())
                        .suggests((context, builder) -> {
                            network.servers().stream()
                                    .map(NetworkConfig.Sibling::name)
                                    .filter(n -> n.startsWith(builder.getRemainingLowerCase()))
                                    .forEach(builder::suggest);
                            return builder.buildFuture();
                        })
                        .executes(context -> {
                            Player player = (Player) context.getSource().getExecutor();
                            String name = StringArgumentType.getString(context, "nazwa");
                            network.byName(name).ifPresentOrElse(target -> send(player, target), () -> {
                                player.sendMessage(MINI.deserialize(
                                        "<red>Nie ma serwera <name>.", Placeholder.unparsed("name", name)));
                                list(player);
                            });
                            return Command.SINGLE_SUCCESS;
                        }))
                .build();
    }

    /** Only registered when the owner picked a lobby other than this server. */
    LiteralCommandNode<CommandSourceStack> lobbyNode(NetworkConfig.Sibling lobby) {
        return Commands.literal("lobby")
                .requires(source -> source.getExecutor() instanceof Player)
                .executes(context -> {
                    send((Player) context.getSource().getExecutor(), lobby);
                    return Command.SINGLE_SUCCESS;
                })
                .build();
    }

    private void list(Player player) {
        String names =
                network.servers().stream().map(NetworkConfig.Sibling::name).collect(Collectors.joining(", "));
        player.sendMessage(MINI.deserialize(
                "<gray>Połączone serwery: <white><names></white>. Wpisz <white>/serwer nazwa</white>.",
                Placeholder.unparsed("names", names)));
    }

    private void send(Player player, NetworkConfig.Sibling target) {
        // Logging in first: a refused hop must not start the waiting time.
        boolean loggedIn = authMe.map(a -> a.isAuthenticated(player)).orElse(false);
        if (authMe.isPresent() && !loggedIn) {
            player.sendMessage(MINI.deserialize("<red>Najpierw się zaloguj."));
            return;
        }
        if (!cooldown.tryUse(player.getUniqueId())) {
            player.sendMessage(MINI.deserialize(
                    "<red>Poczekaj <seconds> s.",
                    Placeholder.unparsed("seconds", Long.toString(cooldown.secondsLeft(player.getUniqueId())))));
            return;
        }
        // Always overwrite: an old ticket must never ride along to a later hop.
        player.storeCookie(COOKIE, ticket(player, target, loggedIn).orElse(new byte[0]));
        player.sendMessage(MINI.deserialize(
                "<green>Przenoszę Cię na serwer <white><name></white>...",
                Placeholder.unparsed("name", target.name())));
        player.transfer(target.host(), target.port());
    }

    private Optional<byte[]> ticket(Player player, NetworkConfig.Sibling target, boolean loggedIn) {
        if (!LoginRules.mayVouch(authMe.isPresent(), loggedIn, server.getOnlineMode())) {
            return Optional.empty();
        }
        try {
            return Optional.of(new LoginTicket(signing.serverId(), target.id(), player.getName(), clock.instant())
                    .sign(signing.key()));
        } catch (IllegalArgumentException e) {
            return Optional.empty(); // a name a ticket can't hold: they log in over there as usual
        }
    }
}
