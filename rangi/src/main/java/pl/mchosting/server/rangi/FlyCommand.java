package pl.mchosting.server.rangi;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;

/**
 * {@code /fly} for staff: turns flying on or off. Games turn it off themselves when a player joins
 * them, so it only helps staff move around the hub and maps.
 */
final class FlyCommand {

    private FlyCommand() {}

    static LiteralCommandNode<CommandSourceStack> create() {
        return Commands.literal("fly")
                .requires(source ->
                        source.getSender().hasPermission(Permissions.FLY) && source.getExecutor() instanceof Player)
                .executes(context -> {
                    Player player = (Player) context.getSource().getExecutor();
                    if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) {
                        player.sendMessage(Text.text("<gray>W tym trybie gry już latasz."));
                        return 0;
                    }
                    boolean fly = !player.getAllowFlight();
                    player.setAllowFlight(fly);
                    if (!fly) {
                        player.setFlying(false);
                    }
                    player.sendMessage(Text.text(fly ? "<green>Latanie włączone." : "<gray>Latanie wyłączone."));
                    return Command.SINGLE_SUCCESS;
                })
                .build();
    }
}
