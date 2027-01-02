package pl.mchosting.server.rangi;

import java.util.List;
import java.util.stream.Stream;
import pl.mchosting.server.api.UnderConstruction;

/** Permission names of this and the other plugins that ranks hand out. */
final class Permissions {

    /** Give ranks below Admin. */
    static final String GIVE_RANKS = "mchosting.rangi.nadaj";
    /** Give and take every rank, Admin and Owner too. */
    static final String ALL_RANKS = "mchosting.rangi.wszystkie";
    /** {@code /fly}. */
    static final String FLY = "mchosting.rangi.fly";
    /** {@code /czat}, writing when the chat is closed and no limits on own messages. */
    static final String CHAT_STAFF = "mchosting.rangi.czat";

    static final String CORE_ADMIN = "mchosting.core.admin";
    /** {@code /pelnyreset}: takes everybody's progress away, so nobody but Owners has it, not even operators. */
    static final String FULL_RESET = "mchosting.core.reset";

    static final String HUB_ADMIN = "mchosting.hub.admin";
    static final String HUB_BUILD = "mchosting.hub.build";
    static final String LEGENDY_GALLERY = "mchosting.legendy.galeria";
    /** {@code /legendyadmin}: test tools of Legendy. */
    static final String LEGENDY_ADMIN = "mchosting.legendy.admin";

    /** Going into games that are still being built, see {@link UnderConstruction}. */
    static final String CLOSED_GAMES = UnderConstruction.ENTER;

    static final String LOWY_ADMIN = "mchosting.lowy.admin";
    static final String MINIGRY_ADMIN = "mchosting.minigry.admin";
    /** {@code /uwagi}: what players said, listed in the console. */
    static final String UWAGI_ADMIN = "mchosting.uwagi.admin";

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

    /**
     * WorldEdit and WorldGuard, installed on the server by hand. Both check wildcards themselves, so
     * one permission per plugin gives all of its commands.
     */
    static final List<String> BUILD_TOOLS = List.of("worldedit.*", "worldguard.*");

    /** Everything Owners and Admins get from other plugins: vanilla commands and build tools. */
    static final List<String> ADMIN_TOOLS =
            Stream.concat(VANILLA_ADMIN.stream(), BUILD_TOOLS.stream()).toList();

    private Permissions() {}
}
