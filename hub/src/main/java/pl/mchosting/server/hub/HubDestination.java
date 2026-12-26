package pl.mchosting.server.hub;

import java.util.List;
import java.util.Optional;
import pl.mchosting.server.api.FishingGame;
import pl.mchosting.server.api.Stats;

/**
 * What the game menu offers, in the order of its "Wszystkie" tab. A game that is running joins it
 * (or its queue); everything else (and games that are not running yet) takes the player to its
 * place in the valley.
 */
enum HubDestination {
    LOWY(
            Stats.LOWY,
            "Łowcy Okazów",
            "BOW",
            HubPoint.MINIGRY,
            List.of("Strzelaj do zwierząt, zbieraj okazy", "i ulepszaj swoją zagrodę.")),
    SMECZ(
            Stats.SMECZ,
            "Smecz!",
            "SNOWBALL",
            HubPoint.MINIGRY,
            List.of("Siatkówka 1 na 1 do 3 na 3.", "Wystawiaj, smeczuj, wygrywaj!")),
    LEGENDY(
            "legendy",
            "Legendy",
            "NETHER_STAR",
            HubPoint.MINIGRY,
            List.of("Przywołaj bohaterów i pokonaj", "bossów solo lub w duecie!")),
    LOWISKO(
            FishingGame.ID,
            FishingGame.NAME,
            "FISHING_ROD",
            HubPoint.MINIGRY,
            List.of("Łów ryby, pływaj łódką po wyspach", "i spróbuj złowić potwora.")),
    SPLEEF(
            Stats.SPLEEF,
            "Spleef",
            "DIAMOND_SHOVEL",
            HubPoint.MINIGRY,
            List.of("Niszcz śnieg pod przeciwnikami.", "Ostatni na planszy wygrywa.")),
    TNT_RUN(
            Stats.TNT_RUN,
            "TNT Run",
            "TNT",
            HubPoint.MINIGRY,
            List.of("Bloki znikają pod nogami.", "Ostatni wygrywa.")),
    PARKOUR(
            Stats.PARKOUR,
            "Parkour",
            "FEATHER",
            HubPoint.MINIGRY,
            List.of("Trasy na czas i rekordy,", "także na szczyt drzewa w hubie.")),
    DUELS(
            Stats.DUELS,
            "Duels",
            "IRON_SWORD",
            HubPoint.MINIGRY,
            List.of("Walka 1 na 1 z gotowym zestawem.", "Mecze rankingowe.")),
    ALEJA(null, "Aleja serwerów", "OAK_SIGN", HubPoint.ALEJA, List.of("Portale na serwery graczy", "z mchosting.pl.")),
    AMFITEATR(
            null,
            "Amfiteatr",
            "JUKEBOX",
            HubPoint.AMFITEATR,
            List.of("Eventy na żywo, turnieje", "i ogłoszenia wyników.")),
    SPAWN(null, "Spawn", "BEACON", HubPoint.SPAWN, List.of("Powrót na spawn huba."));

    private final String gameId;
    private final String displayName;
    private final String icon;
    private final HubPoint point;
    private final List<String> description;

    HubDestination(String gameId, String displayName, String icon, HubPoint point, List<String> description) {
        this.gameId = gameId;
        this.displayName = displayName;
        this.icon = icon;
        this.point = point;
        this.description = description;
    }

    /** Minigame id for the queue (like {@link Stats#SPLEEF}), empty for modes and places. */
    Optional<String> gameId() {
        return Optional.ofNullable(gameId);
    }

    /** Destination of a minigame by its id. */
    static Optional<HubDestination> byGameId(String id) {
        for (HubDestination destination : values()) {
            if (id.equals(destination.gameId)) {
                return Optional.of(destination);
            }
        }
        return Optional.empty();
    }

    String displayName() {
        return displayName;
    }

    /** Bukkit material name, kept as text so this enum stays testable without a server. */
    String icon() {
        return icon;
    }

    HubPoint point() {
        return point;
    }

    List<String> description() {
        return description;
    }

    /** True for games, false for places in the valley. */
    boolean isMode() {
        return point == HubPoint.MINIGRY;
    }
}
