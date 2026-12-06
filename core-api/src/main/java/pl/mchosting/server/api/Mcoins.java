package pl.mchosting.server.api;

/** Things about mcoins shared by every plugin. */
public final class Mcoins {

    /**
     * Where players get mcoins. Every "you have N mcoins" button in the game links here. Before
     * mcoins are sold for real money, see the note on {@link PlayerProfile}.
     */
    public static final String SHOP_URL = "https://mchosting.pl";

    private Mcoins() {}
}
