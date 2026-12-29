package pl.mchosting.server.legendy;

import java.util.Optional;
import pl.mchosting.server.api.ResetPlan;
import pl.mchosting.server.legendy.combat.Loadout;
import pl.mchosting.server.legendy.combat.Wardrobe;

/**
 * What the full reset does with Legendy: everybody starts with the tutorial again. All of a player's progress is saved
 * on the player, in the game's own files, and only guilds have a file here.
 */
final class LegendyReset {
    private LegendyReset() {}

    static ResetPlan plan() {
        return new ResetPlan("MchostingLegendy")
                .wipeFiles("guilds.properties", "gildie, ich skarbce i ulepszenia")
                .wipeFiles("guilds.tmp", "gildie, ich skarbce i ulepszenia")
                .editOnPlayers(
                        "mchostinglegendy:roster",
                        "kompani, kryształy i lochy (kupione koniczyny zostają)",
                        LegendyReset::roster,
                        LegendyReset::rosterBack)
                .editOnPlayers(
                        "mchostinglegendy:bronie", "bronie (ustawienia efektów i głośności zostają)", Loadout::settings)
                .editOnPlayers("mchostinglegendy:zbroja", "zbroje", LegendyReset::wardrobe)
                .editOnPlayers(
                        "mchostinglegendy:alchemik",
                        "torba od Alchemika (kupione za mcoiny zostaje, za kryształy znika)",
                        LegendyReset::satchel,
                        LegendyReset::satchelBack)
                .keepOnPlayers("mchostinglegendy:duet", "ustawienia Duetu i kompanów")
                .keepOnPlayers("mchostinglegendy:plaza_companions", "ustawienia Duetu i kompanów")
                .keepOnPlayers("mchostinglegendy:plaza_portrait_still", "ustawienia Duetu i kompanów")
                .wipeOnPlayers("mchostinglegendy:plaza_*", "rekordy, samouczek, Próby Mistrzów i zlecenia dnia");
    }

    /** A clover for the rainbow egg is bought with mcoins, but saved among the companions. */
    static Optional<String> roster(String data) {
        int clover = Roster.load(data).clover;
        // Without the key the player is new; an empty text would lock them out.
        if (clover == 0) return Optional.empty();
        Roster fresh = new Roster();
        fresh.clover = clover;
        return Optional.of(fresh.save());
    }

    /** The companions of before the reset, with the clovers bought since. */
    static String rosterBack(String saved, String now) {
        Roster roster = Roster.load(saved);
        roster.clover = Math.max(roster.clover, Roster.load(now).clover);
        return roster.save();
    }

    static Optional<String> satchel(String data) {
        Satchel satchel = Satchel.load(data);
        return satchel.keepBought() ? Optional.of(satchel.save()) : Optional.empty();
    }

    static String satchelBack(String saved, String now) {
        Satchel satchel = Satchel.load(saved);
        satchel.addBought(Satchel.load(now));
        return satchel.save();
    }

    /** All that stays is the wish to be seen without the things from the shop. */
    static Optional<String> wardrobe(String data) {
        if (!Wardrobe.load(data).bare()) return Optional.empty();
        Wardrobe fresh = new Wardrobe();
        fresh.strip(true);
        return Optional.of(fresh.save());
    }
}
