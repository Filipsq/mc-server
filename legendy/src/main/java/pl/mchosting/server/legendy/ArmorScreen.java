package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import org.bukkit.Bukkit;
import org.bukkit.Sound;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.combat.ArmorPart;
import pl.mchosting.server.legendy.combat.ArmorSet;
import pl.mchosting.server.legendy.combat.Wardrobe;

/**
 * Base of the windows of the player's armour (Fiq 2026-12-23, laid out anew 2026-12-24): all sets beside a dummy in what
 * the player wears ({@link ArmorSets}), and the four parts of one set ({@link ArmorCard}). As with companions and weapons
 * a left click opens a card and a right one puts the thing on.
 */
abstract class ArmorScreen extends PaintedScreen {
    /** Ticks in which a double click is over: on the Armourer, on the armour in the main menu, on a button here. */
    private static final int CALM = 8;

    final Wardrobe wardrobe;
    /** How things stand; {@link #read} looks it up. */
    ArmorBook book;

    private final int since = Bukkit.getCurrentTick();
    /** Whether the armour was hidden when things were looked up. */
    private boolean hidden;
    /** The button clicked last, and when. */
    private Object clicked;

    private int when;

    ArmorScreen(Menus menus, Member member, Way out) {
        super(menus, member, out);
        this.wardrobe = member.wardrobe;
    }

    @Override
    final void read() {
        book = new ArmorBook(wardrobe, member.roster.gems, member.roster.unlocked);
        hidden = wardrobe.hidden();
    }

    @Override
    final boolean early() {
        return Bukkit.getCurrentTick() - since < CALM;
    }

    /** Whether this is the second half of a double click on a button, which must not undo what the first one did. */
    final boolean again(Object button) {
        int now = Bukkit.getCurrentTick();
        boolean again = button.equals(clicked) && now - when < CALM;
        clicked = button;
        when = now;
        return again;
    }

    /** Puts on everything the player has of a set. */
    final void wearAll(ArmorSet set) {
        if (book.spare(set) > 0 && wardrobe.wearAll(set)) changed(Sound.ITEM_ARMOR_EQUIP_NETHERITE, 1);
        else
            deny(
                    book.owned(set) == 0
                            ? WARNING + "Nie masz jeszcze żadnej części tego zestawu."
                            : MUTED + "Masz już na sobie wszystko, co masz z tego zestawu.");
    }

    /** Opens the map with the dungeons a set comes from, or says when they open. */
    final void search(ArmorSet set) {
        if (!book.open(set)) {
            deny(WARNING + "Te lochy są jeszcze zamknięte. Teraz czeka na Ciebie loch " + (book.unlocked() + 1) + ".");
            return;
        }
        ping();
        menus.map(member, set.zone);
    }

    /** How far the player is with a set, and where the rest of it comes from. */
    final void progress(Builder about, ArmorSet set) {
        if (wardrobe.complete(set)) about.line(SUCCESS + "✓ Masz cały zestaw.");
        else if (set == ArmorSet.GOBLIN) about.line("Wygraj pierwszy loch, a dostaniesz go w całości.");
        else
            about.line("Masz części: " + TEXT + book.owned(set) + " z " + ArmorPart.values().length)
                    .line("Masz fragmentów: " + TEXT + wardrobe.fragments(set) + MUTED + " • jedna część kosztuje "
                            + Wardrobe.FRAGMENTS)
                    .line("Fragmenty dają: " + TEXT + ArmorItems.source(set));
    }

    /** The armour is different: it counts, shows on the player and is saved at once. */
    final void changed(Sound sound, float pitch) {
        if (wardrobe.hidden() != hidden)
            member.tell(
                    hidden
                            ? SUCCESS + "Zbroja założona" + MUTED + " • znowu ją widać."
                            : WARNING + "Zbroja zdjęta" + MUTED
                                    + " • nikt jej nie widzi, a bonusy działają. Założysz ją tym samym przyciskiem.");
        member.armorChanged();
        member.save();
        player.playSound(player.getLocation(), sound, .8f, pitch);
        open();
    }
}
