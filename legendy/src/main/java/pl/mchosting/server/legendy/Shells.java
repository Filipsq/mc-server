package pl.mchosting.server.legendy;

import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import pl.mchosting.server.api.PlayerProfile;
import pl.mchosting.server.api.ProfileService;
import pl.mchosting.server.legendy.Expedition.Member;

/**
 * What a player has for the rainbow egg ({@link UltimateEgg}): the shells the Masters' Trials give and the clovers. The
 * amounts are saved with the roster; what a day or a week already gave lies next to it, like the daily quest.
 */
final class Shells {
    private static final String TOWER_DAY = "shells_tower_day", TOWER_FLOOR = "shells_tower_floor";
    private static final String RAID_DAY = "shells_raid_day", CLOVER_WEEK = "clover_week";

    /** Whether the player may open the rainbow egg: the last dungeon is behind them. */
    static boolean unlocked(Member m) {
        return m.completedDungeons() >= UltimateEgg.DUNGEON;
    }

    /** The boss of a trial fell: gives the shells it is worth and, for a whole boss rush, the clover of the week. */
    static void won(Member m, Challenge mode, int level, int floor) {
        int today = Plaza.today();
        int paid = switch (mode) {
            case TOWER -> Plaza.get(m, TOWER_DAY) == today ? Plaza.get(m, TOWER_FLOOR) : 0;
            case RAID -> Plaza.get(m, RAID_DAY) == today ? 1 : 0;
            default -> 0;
        };
        int shells = UltimateEgg.shells(mode, level, floor, paid);
        boolean clover = mode == Challenge.RUSH && !mode.continues(floor) && Plaza.get(m, CLOVER_WEEK) != week(today);
        if (shells == 0 && !clover) return;
        if (mode == Challenge.TOWER) {
            Plaza.set(m, TOWER_DAY, today);
            Plaza.set(m, TOWER_FLOOR, floor);
        } else if (mode == Challenge.RAID) Plaza.set(m, RAID_DAY, today);
        if (shells > 0) {
            m.roster.shells += shells;
            m.tell("<rainbow>✦ Tęczowe skorupki +" + shells + "</rainbow> <gray>• masz <white>" + m.roster.shells
                    + (m.roster.shells >= UltimateEgg.SHELLS
                            ? "<gray>, wystarczy na " + UltimateEgg.NAME
                            : "/" + UltimateEgg.SHELLS + " <gray>na " + UltimateEgg.NAME));
        }
        if (clover) {
            Plaza.set(m, CLOVER_WEEK, week(today));
            m.roster.clover += UltimateEgg.LUCKY;
            m.tell("<#7BE26B>✦ Tęczowa koniczyna tygodnia <gray>• większa szansa na postać Ultimate w "
                    + UltimateEgg.LUCKY + " jajkach");
        }
        m.save();
        m.player.playSound(m.player, Sound.BLOCK_AMETHYST_CLUSTER_BREAK, 1, 1.4f);
    }

    /** The clover of this week is still to be won in the boss rush. */
    static boolean cloverWaits(Member m) {
        return Plaza.get(m, CLOVER_WEEK) != week(Plaza.today());
    }

    /** The player's mcoins, or -1 while the account is not loaded. */
    static long mcoins(Member m) {
        ProfileService profiles = Bukkit.getServicesManager().load(ProfileService.class);
        return profiles == null
                ? -1
                : profiles.profile(m.player.getUniqueId())
                        .map(PlayerProfile::mcoins)
                        .orElse(-1L);
    }

    /**
     * Buys a clover, the only thing in Legendy that mcoins buy (Fiq 2026-12-23: "Tak, z małym luckiem za mcoiny"); the
     * boss rush gives the same one every week. False when nothing was bought; the player is told why.
     */
    static boolean buyClover(Member m) {
        ProfileService profiles = Bukkit.getServicesManager().load(ProfileService.class);
        UUID id = m.player.getUniqueId();
        if (profiles == null || profiles.profile(id).isEmpty()) {
            m.tell("<red>Konto gracza nie jest wczytane. Spróbuj za chwilę.");
            return false;
        }
        try {
            profiles.changeMcoins(id, -UltimateEgg.CLOVER);
        } catch (IllegalStateException poor) {
            m.tell("<red>Masz za mało mcoinów. Koniczyna kosztuje " + UltimateEgg.CLOVER + ", masz " + mcoins(m) + ".");
            return false;
        }
        m.roster.clover += UltimateEgg.LUCKY;
        m.save();
        m.tell("<#7BE26B>✦ Masz tęczową koniczynę <gray>• działa na " + UltimateEgg.eggs(m.roster.clover));
        return true;
    }

    /** The number of the week a day (since 1970) lies in; weeks start on Monday. */
    static int week(int day) {
        return Math.floorDiv(day + 3, 7);
    }

    private Shells() {}
}
