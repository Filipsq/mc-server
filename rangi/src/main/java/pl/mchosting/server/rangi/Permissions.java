package pl.mchosting.server.rangi;

import java.util.List;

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

    /** Vanilla commands for running the server: game mode, teleports, kicks and bans, time, weather, items. */
    static final List<String> VANILLA_ADMIN = List.of(
            "minecraft.command.gamemode",
            "minecraft.command.teleport",
            "minecraft.command.kick",
            "minecraft.command.ban",
            "minecraft.command.pardon",
            "minecraft.command.banlist",
            "minecraft.command.time",
            "minecraft.command.weather",
            "minecraft.command.give",
            "minecraft.command.clear",
            "minecraft.command.effect");

    private Permissions() {}
}
