package pl.mchosting.server.lowisko;

import org.bukkit.entity.Player;

/** The boats of the players: how they sail, what they look like and how one fishes from them. */
final class Boats implements Part, Deck {

    private final LowiskoPlugin game;

    Boats(LowiskoPlugin game) {
        this.game = game;
    }

    @Override
    public boolean aboard(Player player) {
        return false;
    }

    @Override
    public void hold(Player player) {}

    @Override
    public void free(Player player) {}

    @Override
    public void tow(Player player, double x, double z, double strength) {}
}
