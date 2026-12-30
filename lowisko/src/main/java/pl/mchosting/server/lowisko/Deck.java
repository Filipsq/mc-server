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
     * @param strength up to 1, as fast as a big fish swims; with 0 it leaps to there, and a ship only turns with it
     */
    void tow(Player player, double x, double z, double strength);

    /** Whether the boat turns its right side to a fish that tows it, see {@link Trim#view}. */
    boolean broadside(Player player);

    /**
     * How much of what a player sees somewhere is hidden by the boat they sit in, by its mast or a lantern: from 0 to 1.
     *
     * @param towards where they look, in radians: 0 is the south, and it grows to the east
     */
    double blocks(Player player, double towards);

    /** Whether a place on the water is below a boat, whoever sails it, or nearer to one than so many blocks. */
    boolean above(double x, double z, double room);
}
