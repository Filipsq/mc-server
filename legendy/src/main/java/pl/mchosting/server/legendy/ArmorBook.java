package pl.mchosting.server.legendy;

import java.util.stream.Stream;
import pl.mchosting.server.legendy.combat.ArmorPart;
import pl.mchosting.server.legendy.combat.ArmorSet;
import pl.mchosting.server.legendy.combat.Wardrobe;

/**
 * The armour of a player without Bukkit: how far they are with a set and what can be done about each of its parts.
 *
 * @param gems the crystals of the player
 * @param unlocked the last dungeon they may enter, from 0
 */
record ArmorBook(Wardrobe wardrobe, int gems, int unlocked) {
    /** What the end of a part's row says. */
    enum State {
        /** The player wears it, for everybody to see. */
        WORN,
        /** The player has it. */
        OWNED,
        /** It can be forged now. */
        FORGE,
        /** Fragments or crystals are missing. */
        SHUT,
        /** It comes with a won dungeon, not from the forge. */
        GIFT
    }

    /** What is next for a set: the large button under its parts. */
    enum Step {
        /** There are parts that the player has and does not wear. */
        WEAR,
        /** All four are worn. */
        COMPLETE,
        /** There are fragments for every part that is missing. */
        FORGE,
        /** More of it is found in dungeons that are open. */
        SEARCH,
        /** More of it is found in dungeons that are not open yet. */
        LOCKED
    }

    int owned(ArmorSet set) {
        return (int) Stream.of(ArmorPart.values())
                .filter(part -> wardrobe.has(set, part))
                .count();
    }

    /** Parts of a set that everybody sees on the player. */
    int worn(ArmorSet set) {
        return wardrobe.hidden() ? 0 : wardrobe.worn(set);
    }

    /** Parts of a set that the player has and does not wear. */
    int spare(ArmorSet set) {
        return owned(set) - worn(set);
    }

    /** Whether a part of a set can be forged now. */
    boolean forge(ArmorSet set) {
        return Stream.of(ArmorPart.values()).anyMatch(part -> state(set, part) == State.FORGE);
    }

    /** Whether the player may enter the dungeons a set comes from. */
    boolean open(ArmorSet set) {
        return unlocked >= set.firstDungeon() - 1;
    }

    State state(ArmorSet set, ArmorPart part) {
        if (wardrobe.seen(part) == set) return State.WORN;
        if (wardrobe.has(set, part)) return State.OWNED;
        if (set == ArmorSet.GOBLIN) return State.GIFT;
        return wardrobe.ready(set, part) && gems >= set.price() ? State.FORGE : State.SHUT;
    }

    Step step(ArmorSet set) {
        if (spare(set) > 0) return Step.WEAR;
        if (wardrobe.complete(set)) return Step.COMPLETE;
        if (set != ArmorSet.GOBLIN && wardrobe.fragments(set) >= wardrobe.needed(set)) return Step.FORGE;
        return open(set) ? Step.SEARCH : Step.LOCKED;
    }
}
