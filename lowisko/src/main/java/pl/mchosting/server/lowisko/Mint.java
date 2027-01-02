package pl.mchosting.server.lowisko;

import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.entity.Player;
import pl.mchosting.server.api.FishingGame;
import pl.mchosting.server.api.Mcoins;
import pl.mchosting.server.api.ProfileService;
import pl.mchosting.server.api.Stats;

/** The player's account in the whole network: its money, for the one thing here that it can pay for ({@link Travel}). */
final class Mint {

    private Mint() {}

    /** How many mcoins a player has; 0 while their account is not there. */
    static long has(LowiskoPlugin game, Player player) {
        ProfileService accounts = game.getServer().getServicesManager().load(ProfileService.class);
        return accounts == null
                ? 0
                : accounts.profile(player.getUniqueId())
                        .map(account -> account.mcoins())
                        .orElse(0L);
    }

    /** Takes mcoins from a player. Nothing is taken if they do not have so many or their account is not there. */
    static boolean pays(LowiskoPlugin game, Player player, long price) {
        ProfileService accounts = game.getServer().getServicesManager().load(ProfileService.class);
        if (accounts == null || accounts.profile(player.getUniqueId()).isEmpty()) {
            player.sendMessage(Texts.text("<red>Konto gracza nie jest wczytane. Spróbuj za chwilę."));
            return false;
        }
        try {
            accounts.changeMcoins(player.getUniqueId(), -price);
            return true;
        } catch (IllegalStateException poor) {
            poor(player, price - has(game, player));
            return false;
        }
    }

    /** Counts one more visit; who has played the game can rate it in the hub. */
    static void played(LowiskoPlugin game, Player player) {
        ProfileService accounts = game.getServer().getServicesManager().load(ProfileService.class);
        if (accounts != null && accounts.profile(player.getUniqueId()).isPresent()) {
            accounts.recordStat(player.getUniqueId(), Stats.gamesPlayed(FishingGame.ID), 1);
        }
    }

    /** Says how many are missing and where they come from. */
    static void poor(Player player, long missing) {
        player.sendMessage(Texts.text("<yellow>Brakuje Ci " + words(missing) + ". <white>Kupisz je tu: ")
                .append(Texts.text("<#8df07e><u>" + Mcoins.SHOP_URL.replaceFirst("^https://", ""))
                        .clickEvent(ClickEvent.openUrl(Mcoins.SHOP_URL))));
    }

    static String words(long count) {
        return Market.number(count) + " " + Words.form(count, "mcoin", "mcoiny", "mcoinów");
    }
}
