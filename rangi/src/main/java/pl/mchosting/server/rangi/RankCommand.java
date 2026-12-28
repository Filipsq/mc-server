package pl.mchosting.server.rangi;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.OfflinePlayer;
import org.bukkit.Server;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;

/**
 * {@code /ranga}: everyone sees their rank and the list of ranks; staff see others' ranks with
 * {@code /ranga <gracz>} and give them with {@code /ranga <gracz> <ranga>}. {@code /ranga lista}
 * shows everyone who has a rank.
 */
final class RankCommand {

    private final Server server;
    private final Ranks ranks;

    RankCommand(Server server, Ranks ranks) {
        this.server = server;
        this.ranks = ranks;
    }

    LiteralCommandNode<CommandSourceStack> create() {
        return Commands.literal("ranga")
                .executes(this::showOwn)
                .then(Commands.literal("lista")
                        .requires(source -> source.getSender().hasPermission(Permissions.GIVE_RANKS))
                        .executes(this::list))
                .then(Commands.argument("gracz", StringArgumentType.word())
                        .requires(source -> source.getSender().hasPermission(Permissions.GIVE_RANKS))
                        .suggests((context, builder) -> {
                            server.getOnlinePlayers().forEach(player -> builder.suggest(player.getName()));
                            return builder.buildFuture();
                        })
                        .executes(this::showOther)
                        .then(Commands.argument("ranga", StringArgumentType.word())
                                .suggests((context, builder) -> {
                                    for (Rank rank : Rank.values()) {
                                        if (rank.id().startsWith(builder.getRemainingLowerCase())) {
                                            builder.suggest(rank.id());
                                        }
                                    }
                                    return builder.buildFuture();
                                })
                                .executes(this::give)))
                .build();
    }

    private int showOwn(CommandContext<CommandSourceStack> context) {
        CommandSender sender = context.getSource().getSender();
        if (sender instanceof Player player) {
            sender.sendMessage(
                    Text.text("<gray>Twoja ranga: <rank>", Placeholder.component("rank", shown(ranks.rank(player)))));
        }
        sender.sendMessage(Text.text("<gold>Rangi na serwerze:"));
        for (Rank rank : Rank.values()) {
            sender.sendMessage(Text.text(
                    "<dark_gray>• <rank> <gray><description>",
                    Placeholder.component("rank", shown(rank)),
                    Placeholder.unparsed("description", rank.description())));
        }
        return Command.SINGLE_SUCCESS;
    }

    /** The badge of the rank, or just the name for a plain player. */
    private Component shown(Rank rank) {
        return rank.hasTag() ? Text.tag(rank, ranks.pack()) : Text.name(rank);
    }

    private int list(CommandContext<CommandSourceStack> context) {
        CommandSender sender = context.getSource().getSender();
        List<RankBook.Entry> entries = ranks.book().all();
        if (entries.isEmpty()) {
            sender.sendMessage(Text.text("<gray>Nikt jeszcze nie ma rangi. Nadaj ją: <white>/ranga <gracz> <ranga>"));
            return Command.SINGLE_SUCCESS;
        }
        sender.sendMessage(Text.text("<gold>Gracze z rangami:"));
        for (RankBook.Entry entry : entries) {
            sender.sendMessage(Text.text(
                    "<dark_gray>• <nick>",
                    Placeholder.component("nick", Text.nick(entry.rank(), entry.name(), ranks.pack()))));
        }
        return Command.SINGLE_SUCCESS;
    }

    private int showOther(CommandContext<CommandSourceStack> context) {
        CommandSender sender = context.getSource().getSender();
        Optional<OfflinePlayer> target = target(context);
        if (target.isEmpty()) {
            return 0;
        }
        OfflinePlayer player = target.get();
        sender.sendMessage(Text.text(
                "<gray>Ranga gracza <white><nick></white>: <rank>",
                Placeholder.unparsed("nick", name(player)),
                Placeholder.component("rank", shown(ranks.book().rank(player.getUniqueId())))));
        return Command.SINGLE_SUCCESS;
    }

    private int give(CommandContext<CommandSourceStack> context) {
        CommandSender sender = context.getSource().getSender();
        String rankId = StringArgumentType.getString(context, "ranga");
        Optional<Rank> wanted = Rank.byId(rankId);
        if (wanted.isEmpty()) {
            sender.sendMessage(Text.text(
                    "<red>Nie ma rangi <white><rank></white>. Wpisz <white>/ranga</white>, żeby zobaczyć listę.",
                    Placeholder.unparsed("rank", rankId)));
            return 0;
        }
        Optional<OfflinePlayer> target = target(context);
        if (target.isEmpty()) {
            return 0;
        }
        OfflinePlayer player = target.get();
        String nick = name(player);
        Rank current = ranks.book().rank(player.getUniqueId());
        Rank rank = wanted.get();
        switch (RankPolicy.check(authority(sender), current, rank)) {
            case OK -> {}
            case NOT_ALLOWED -> {
                sender.sendMessage(Text.text("<red>Nie możesz nadawać rang."));
                return 0;
            }
            case TARGET_TOO_HIGH -> {
                sender.sendMessage(Text.text(
                        "<red>Rangę gracza <rank> może zmienić tylko Właściciel.",
                        Placeholder.component("rank", Text.name(current))));
                return 0;
            }
            case RANK_TOO_HIGH -> {
                sender.sendMessage(Text.text(
                        "<red>Rangę <rank> może nadać tylko Właściciel.",
                        Placeholder.component("rank", Text.name(rank))));
                return 0;
            }
            case ALREADY_HAS -> {
                sender.sendMessage(Text.text(
                        "<gray><white><nick></white> już ma rangę <rank>.",
                        Placeholder.unparsed("nick", nick),
                        Placeholder.component("rank", Text.name(rank))));
                return 0;
            }
        }
        ranks.set(player.getUniqueId(), nick, rank);
        sender.sendMessage(Text.text(
                "<green>Gracz <white><nick></white> ma teraz rangę <rank><green>.",
                Placeholder.unparsed("nick", nick),
                Placeholder.component("rank", Text.name(rank))));
        Player online = player.getPlayer();
        if (online != null && online != sender) {
            online.sendMessage(
                    rank.hasTag()
                            ? Text.text(
                                    "<green>Masz nową rangę: <rank> <gray><description>",
                                    Placeholder.component("rank", shown(rank)),
                                    Placeholder.unparsed("description", rank.description()))
                            : Text.text("<gray>Twoja ranga została zdjęta."));
        }
        return Command.SINGLE_SUCCESS;
    }

    /** A player who has ever been on this server, online or not. Tells the sender if not found. */
    private Optional<OfflinePlayer> target(CommandContext<CommandSourceStack> context) {
        String nick = StringArgumentType.getString(context, "gracz");
        Player online = server.getPlayerExact(nick);
        OfflinePlayer player = online != null ? online : server.getOfflinePlayerIfCached(nick);
        if (player == null) {
            context.getSource()
                    .getSender()
                    .sendMessage(Text.text(
                            "<red>Gracz <white><nick></white> jeszcze nie był na serwerze.",
                            Placeholder.unparsed("nick", nick)));
            return Optional.empty();
        }
        return Optional.of(player);
    }

    private static String name(OfflinePlayer player) {
        String name = player.getName();
        return name == null ? player.getUniqueId().toString().substring(0, 8) : name;
    }

    private static RankPolicy.Authority authority(CommandSender sender) {
        if (sender instanceof ConsoleCommandSender || sender.hasPermission(Permissions.ALL_RANKS)) {
            return RankPolicy.Authority.ALL;
        }
        if (sender.hasPermission(Permissions.GIVE_RANKS)) {
            return RankPolicy.Authority.BELOW_ADMIN;
        }
        return RankPolicy.Authority.NONE;
    }
}
