package pl.mchosting.server.rangi;

/** Permission names of this and the other plugins that ranks hand out. */
final class Permissions {

    /** Give ranks below Admin. */
    static final String GIVE_RANKS = "mchosting.rangi.nadaj";
    /** Give and take every rank, Admin and Owner too. */
    static final String ALL_RANKS = "mchosting.rangi.wszystkie";

    static final String CORE_ADMIN = "mchosting.core.admin";
    static final String HUB_ADMIN = "mchosting.hub.admin";
    static final String HUB_BUILD = "mchosting.hub.build";
    static final String LOWY_ADMIN = "mchosting.lowy.admin";
    static final String MINIGRY_ADMIN = "mchosting.minigry.admin";

    /** Vanilla /gamemode. */
    static final String GAMEMODE = "minecraft.command.gamemode";

    private Permissions() {}
}
