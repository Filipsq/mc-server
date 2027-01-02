package pl.mchosting.server.hub;

import java.util.List;

/**
 * What a player reads whose game did not take the resource pack. The game throws out only those who refuse it: when
 * the download breaks off or the game cannot load the pack, it lets them in without a word, and they see plain bows
 * and empty windows. MiniMessage only, no Bukkit.
 */
final class PackNotice {

    enum Problem {
        /** The file did not arrive whole. */
        DOWNLOAD,
        /** The file arrived, but the game could not use it: too little memory or a weak graphics card. */
        LOAD
    }

    private PackNotice() {}

    static List<String> lines(Problem problem) {
        return switch (problem) {
            case DOWNLOAD ->
                List.of(
                        " <red><b>Nie pobrały Ci się tekstury serwera.</b>",
                        " <gray>Wyjdź, wejdź jeszcze raz i poczekaj, aż pasek pobierania dojdzie do końca.",
                        " <gray>Na wolnym internecie trwa to kilka minut, ale tylko za pierwszym razem.");
            case LOAD ->
                List.of(
                        " <red><b>Twoja gra nie wczytała tekstur serwera.</b>",
                        " <gray>Włącz grę od nowa, bez własnych paczek zasobów i shaderów, i wejdź jeszcze raz.",
                        " <gray>Dalej nic? W launcherze daj grze <white>4 GB</white> pamięci.");
        };
    }
}
