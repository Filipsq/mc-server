package pl.mchosting.server.api;

/** Things about mcoins shared by every plugin. */
public final class Mcoins {

    /**
     * Where players buy mcoins (MchostingCore's McoinDelivery adds them in game). Every "you have N
     * mcoins" button in the game links here.
     */
    public static final String SHOP_URL = "https://mchosting.pl/mcoiny";

    private Mcoins() {}
}
