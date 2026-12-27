package pl.mchosting.server.lowisko;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.List;
import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * One of the pieces the game is put together from; {@link LowiskoPlugin} starts them and calls them. A part that is also
 * a {@link org.bukkit.event.Listener} gets its events. Everything runs on the main thread. A part keeps what belongs to
 * a player by their id and forgets it in {@link #leave}.
 */
interface Part {

    /** The world is there. Called once, before the first player. */
    default void open(World world) {}

    /** A player came in and stands in the world with an empty inventory; put your things into your {@link Hotbar} slot. */
    default void join(Player player, Journal journal) {}

    /** Every tick for every player, after {@link #tick()}. */
    default void tick(Player player, Journal journal) {}

    /** Every tick, also when nobody plays. */
    default void tick() {}

    /** A player goes: back to the hub, off the server, or the server stops. */
    default void leave(Player player) {}

    /** The server stops; take away everything you put into the world. All players have left before. */
    default void close() {}

    /**
     * A player clicked with a slot of the hotbar in the hand.
     *
     * @return true if it was the item of this part
     */
    default boolean click(Player player, Journal journal, int slot) {
        return false;
    }

    /** The same with the left button. For most things it makes no difference. */
    default boolean hit(Player player, Journal journal, int slot) {
        return click(player, journal, slot);
    }

    /** Commands below /lowisko. */
    default List<LiteralArgumentBuilder<CommandSourceStack>> commands() {
        return List.of();
    }
}
