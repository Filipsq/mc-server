package pl.mchosting.server.smecz;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/** {@code /smecz} for players and {@code /smeczadmin} for staff. */
final class SmeczCommands {

    static final String ADMIN_PERMISSION = "mchosting.smecz.admin";

    private final SmeczGame game;

    SmeczCommands(SmeczGame game) {
        this.game = game;
    }

    LiteralCommandNode<CommandSourceStack> play() {
        return Commands.literal("smecz")
                .requires(source -> source.getExecutor() instanceof Player)
                .executes(context -> {
                    Player player = (Player) context.getSource().getExecutor();
                    if (!fromHub(player)) {
                        return 0;
                    }
                    game.enter(player);
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.literal("wyjdz").executes(context -> {
                    Player player = (Player) context.getSource().getExecutor();
                    if (game.queued(player.getUniqueId()).isPresent()) {
                        game.leaveQueue(player);
                    } else if (game.inGame(player.getUniqueId())) {
                        game.leave(player);
                    } else {
                        player.sendMessage(Text.text("<gray>Nie jesteś teraz w Smecz!."));
                    }
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("ranking").executes(context -> {
                    game.showRanking((Player) context.getSource().getExecutor());
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("bot").executes(context -> {
                    Player player = (Player) context.getSource().getExecutor();
                    if (!fromHub(player)) {
                        return 0;
                    }
                    if (!game.arenas().ready()) {
                        player.sendMessage(Text.text("<red>Boiska Smecz! nie są jeszcze gotowe."));
                        return 0;
                    }
                    game.choose(player, Mode.BOT);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("trening").executes(context -> {
                    Player player = (Player) context.getSource().getExecutor();
                    if (!fromHub(player)) {
                        return 0;
                    }
                    if (!game.arenas().ready()) {
                        player.sendMessage(Text.text("<red>Boiska Smecz! nie są jeszcze gotowe."));
                        return 0;
                    }
                    game.choose(player, Mode.PRACTICE);
                    return Command.SINGLE_SUCCESS;
                }))
                .build();
    }

    private boolean fromHub(Player player) {
        if (game.canJoinFrom(player)) {
            return true;
        }
        player.sendMessage(
                Text.text("<red>Do Smecz! wejdziesz z huba: <gray>wróć do huba i wybierz portal albo menu gier."));
        return false;
    }

    LiteralCommandNode<CommandSourceStack> admin() {
        return Commands.literal("smeczadmin")
                .requires(source -> source.getSender().hasPermission(ADMIN_PERMISSION))
                .then(Commands.literal("zbuduj").executes(context -> {
                    var sender = context.getSource().getSender();
                    if (game.arenas().building()) {
                        sender.sendMessage(Text.text("<yellow>Boiska już się budują."));
                        return 0;
                    }
                    sender.sendMessage(Text.text("<gray>Buduję " + Arenas.COURTS + " boisk Smecz!..."));
                    game.arenas().build(() -> {
                        game.lobby().decorate();
                        sender.sendMessage(Text.text("<green>Boiska Smecz! gotowe. Gracze mogą grać: /smecz"));
                    });
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("tp")
                        .requires(source -> source.getExecutor() instanceof Player)
                        .executes(context -> {
                            Player player = (Player) context.getSource().getExecutor();
                            if (!game.arenas().ready()) {
                                player.sendMessage(Text.text("<red>Najpierw /smeczadmin zbuduj."));
                                return 0;
                            }
                            Location at = game.arenas().at(0, new Vec3(0, 6, -CourtPlan.WALL_Z + 2));
                            player.teleport(at);
                            return Command.SINGLE_SUCCESS;
                        }))
                .build();
    }
}
