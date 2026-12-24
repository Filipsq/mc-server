package pl.mchosting.server.legendy;

import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.combat.Loadout;
import pl.mchosting.server.legendy.combat.WeaponSpec;

/**
 * Base of the windows of the player's weapons (Fiq 2026-12-24): one weapon with its upgrade ({@link WeaponCard}), all of
 * them ({@link WeaponRack}) and how their effects look and sound ({@link EffectsScreen}). As with companions a left
 * click opens a card, a right one takes the weapon into the hand, and after that the window shows the card of it.
 */
abstract class WeaponScreen extends PaintedScreen {
    final Loadout loadout;

    WeaponScreen(Menus menus, Member member, Way out) {
        super(menus, member, out);
        this.loadout = member.loadout;
    }

    /** The weapon in hand. */
    final WeaponSpec held() {
        return CombatData.armory().get(loadout.equipped());
    }

    final boolean inHand(WeaponSpec weapon) {
        return weapon.id().equals(loadout.equipped());
    }

    /** The hotbar: the weapon in hand is on the first slot. */
    @Override
    final void below(Click click) {
        if (click.slot() == 0) card();
    }

    /** The card of the weapon in hand. */
    final void card() {
        ping();
        menus.weapons(member);
    }

    /** Takes a weapon into the hand and shows its card. */
    final void take(WeaponSpec weapon) {
        menus.smith.take(member, weapon);
        card();
    }
}
