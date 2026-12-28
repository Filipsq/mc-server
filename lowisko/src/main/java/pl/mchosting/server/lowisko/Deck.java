package pl.mchosting.server.lowisko;

import org.bukkit.entity.Player;

/** What the fishing asks of the boat under a player and tells it. For players who sit in one, unless it says otherwise. */
interface Deck {

    /** Whether the player sits in a boat, at the helm or as a guest; any player may be asked. */
    boolean aboard(Player player);

    /** The line is out: the boat stays where it is until {@link #free}. */
    void hold(Player player);

    /** The line is in again. */
    void free(Player player);

    /**
     * A fish pulls the boat, for this tick. The boat keeps off land and stays in its waters.
     *
     * @param x where the fish pulls to
     * @param strength from 0, not at all, to 1, as fast as a big fish swims
     */
    void tow(Player player, double x, double z, double strength);

    /** Whether a place on the water is below a boat, whoever sails it, or nearer to one than so many blocks. */
    boolean above(double x, double z, double room);
}
