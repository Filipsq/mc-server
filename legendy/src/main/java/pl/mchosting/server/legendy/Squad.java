package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import java.util.List;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.Roster.TeamChange;

/**
 * What a player can do with their companions: change the team, upgrade, and trade copies with the partner of a duo. Every
 * change is saved, the player hears it, and the hotbar and the companions around the player show it. The windows of the
 * companions ({@link SquadScreen}) only call this.
 */
final class Squad {
    private final Menus menus;

    Squad(Menus menus) {
        this.menus = menus;
    }

    // ------------------------------------------------------------------------------------------ the team

    /** Puts a companion on a free place of the team. */
    boolean add(Member m, int hero) {
        return changed(m, m.roster.equip(hero), "✓ " + Roster.NAMES[hero] + " w drużynie", 1.3f);
    }

    boolean remove(Member m, int hero) {
        return changed(m, m.roster.unequip(hero), "Zdjęto z drużyny: " + Roster.NAMES[hero], .8f);
    }

    boolean replace(Member m, int out, int in) {
        return changed(m, m.roster.replace(out, in), "✓ " + Roster.NAMES[in] + " w drużynie", 1.3f);
    }

    /** Sets the whole team. */
    boolean assign(Member m, List<Integer> team) {
        return m.roster.assign(team) && changed(m, TeamChange.DONE, "✓ Nowa drużyna ustawiona", 1.2f);
    }

    private boolean changed(Member m, TeamChange result, String words, float pitch) {
        if (result != TeamChange.DONE) {
            deny(
                    m,
                    switch (result) {
                        case LAST -> "To Twój jedyny kompan w drużynie. Najpierw dodaj innego.";
                        case FULL -> "Drużyna jest pełna. Wybierz, za kogo wchodzi.";
                        case NOT_OWNED -> "Nie masz jeszcze tego kompana.";
                        case IN_TEAM -> "Ten kompan już jest w drużynie.";
                        default -> "Tego kompana nie ma już w drużynie.";
                    });
            return false;
        }
        m.save();
        menus.room(m).companionsChanged(m);
        sound(m, Sound.BLOCK_AMETHYST_BLOCK_CHIME, pitch);
        m.player.sendActionBar(text(SUCCESS + words));
        return true;
    }

    // ------------------------------------------------------------------------------------------ upgrades

    /** The next upgrade for crystals. */
    void evolve(Member m, int hero) {
        Roster r = m.roster;
        if (r.stars[hero] >= Roster.MAX_STARS) deny(m, "Ten kompan ma już najwyższe ulepszenie.");
        else if (!r.evolve(hero)) deny(m, "Brakuje " + (r.price(hero) - r.gems) + " ◆ do ulepszenia.");
        else grown(m, hero);
    }

    /** The next upgrade for two copies. */
    void merge(Member m, int hero) {
        Roster r = m.roster;
        if (r.stars[hero] >= Roster.MAX_STARS) deny(m, "Ten kompan ma już najwyższe ulepszenie.");
        else if (!r.merge(hero))
            deny(m, "Potrzebujesz 2 kopii, masz " + r.copies[hero] + ". Kopie wykluwają się z jajek.");
        else {
            // The copy offered to the partner may be gone with these two.
            if (m.offer == hero && r.copies[hero] == 0) withdraw(m);
            grown(m, hero);
        }
    }

    private void grown(Member m, int hero) {
        int stars = m.roster.stars[hero];
        Player player = m.player;
        m.save();
        menus.room(m).companionsChanged(m);
        m.tell(GOLD + "✦ " + Roster.NAMES[hero] + " • ulepszenie " + (stars + 1) + " • siła " + m.roster.power(hero));
        player.playSound(player, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1, .75f + stars * .18f);
        player.spawnParticle(Particle.END_ROD, player.getLocation().add(0, 1, 0), stars * 12, .65, .7, .65, .06);
    }

    // ------------------------------------------------------------------------------------------ copies for the partner

    /** The other player of a duo, or null. */
    Member partner(Member m) {
        Expedition room = menus.room(m);
        if (room == null || room.party.size() != 2) return null;
        return room.party.get(room.party.getFirst() == m ? 1 : 0);
    }

    /** Puts a copy on the table; both have to agree again. */
    void offer(Member m, int hero) {
        Member partner = partner(m);
        if (partner == null) deny(m, "Nie grasz teraz w duecie.");
        else if (m.roster.copies[hero] == 0) deny(m, "Nie masz zapasowej kopii tego kompana.");
        else {
            m.offer = hero;
            m.accepted = partner.accepted = false;
            news(partner, "<nick> daje na wymianę kopię: " + Roster.NAMES[hero] + ".", m);
        }
    }

    /** Takes the copy back from the table. */
    void withdraw(Member m) {
        m.offer = -1;
        m.accepted = false;
        Member partner = partner(m);
        if (partner == null) return;
        partner.accepted = false;
        news(partner, "<nick> zabiera swoją kopię z wymiany.", m);
    }

    /** Says yes to the trade, or takes that back. With both of them saying yes the copies change hands. */
    void agree(Member m, boolean yes) {
        Member partner = partner(m);
        if (partner == null || !Roster.tradable(m.offer, partner.offer)) return;
        m.accepted = yes;
        if (!yes || !partner.accepted) {
            news(partner, yes ? "<nick> zgadza się na wymianę." : "<nick> cofa zgodę na wymianę.", m);
            return;
        }
        int mine = m.offer, theirs = partner.offer;
        boolean done = m.roster.trade(mine, partner.roster, theirs);
        Expedition room = menus.room(m);
        room.resetOffers();
        for (Member each : List.of(m, partner)) {
            if (!done) {
                deny(each, "Wymiana się nie udała. Wybierzcie kopie jeszcze raz.");
                continue;
            }
            each.save();
            room.companionsChanged(each);
            sound(each, Sound.ENTITY_PLAYER_LEVELUP, 1.4f);
            each.tell(SUCCESS + "✓ Wymiana udana! " + TEXT + "Dostajesz: "
                    + CompanionItems.name(each == m ? theirs : mine));
        }
        look(partner);
    }

    /** Tells the partner what happened: in the window of the trade, else in the chat. */
    private void news(Member partner, String words, Member from) {
        if (look(partner)) return;
        partner.player.sendMessage(text(
                TURQUOISE + "⇄ " + TEXT + words + MUTED + " Zobacz: menu Legend, Duet, Wymiana.",
                Placeholder.unparsed("nick", from.player.getName())));
    }

    /** Shows the state of now to a player who has the window of the trade open. */
    private static boolean look(Member m) {
        if (!(Screens.open(m) instanceof TradeScreen trade)) return false;
        trade.open();
        return true;
    }

    private static void deny(Member m, String words) {
        sound(m, Sound.BLOCK_NOTE_BLOCK_BASS, .7f);
        m.tell(WARNING + words);
    }

    private static void sound(Member m, Sound sound, float pitch) {
        m.player.playSound(m.player, sound, .7f, pitch);
    }
}
