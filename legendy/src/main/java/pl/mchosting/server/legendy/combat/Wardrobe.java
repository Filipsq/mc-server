package pl.mchosting.server.legendy.combat;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.StringJoiner;

/** The armour of one player: the parts they have, the one worn in each place, and fragments for new ones. */
public final class Wardrobe {
    /** Fragments the forge asks for one part. */
    public static final int FRAGMENTS = 4;

    private static final int PARTS = ArmorPart.values().length;
    /** These stand among the sets of a save when the armour is hidden, and when what was bought in the shop is. */
    private static final String HIDDEN = "ukryta", BARE = "bez_sklepu";

    /**
     * What a won dungeon gave.
     *
     * @param set the set of the dungeon's region, or null when nothing was found
     * @param fragments how many fragments of it, or 0 when the whole set was given at once
     */
    public record Find(ArmorSet set, int fragments) {
        static final Find NOTHING = new Find(null, 0);

        public boolean gift() {
            return set != null && fragments == 0;
        }
    }

    private final Map<ArmorSet, Set<ArmorPart>> owned = new EnumMap<>(ArmorSet.class);
    private final Map<ArmorPart, ArmorSet> worn = new EnumMap<>(ArmorPart.class);
    private final int[] fragments = new int[ArmorSet.values().length];
    private boolean hidden, bare;
    /** What a talisman adds to every bonus. It is saved with the talisman, not here. */
    private double better;

    public Wardrobe() {
        for (ArmorSet set : ArmorSet.values()) owned.put(set, EnumSet.noneOf(ArmorPart.class));
    }

    public boolean has(ArmorSet set, ArmorPart part) {
        return owned.get(set).contains(part);
    }

    public boolean complete(ArmorSet set) {
        return owned.get(set).size() == PARTS;
    }

    /** The set whose part is worn in this place, or null. */
    public ArmorSet worn(ArmorPart part) {
        return worn.get(part);
    }

    /** How many parts of a set are worn. */
    public int worn(ArmorSet set) {
        return (int) worn.values().stream().filter(other -> other == set).count();
    }

    /** Whether the player wants to be seen without armour, for example in bought cosmetics. It counts all the same. */
    public boolean hidden() {
        return hidden;
    }

    public void hide(boolean hide) {
        hidden = hide;
    }

    /** Whether the player wants to be seen here without the things they bought in the shop. */
    public boolean bare() {
        return bare;
    }

    public void strip(boolean strip) {
        bare = strip;
    }

    /** The set whose part everybody sees in this place, or null. */
    public ArmorSet seen(ArmorPart part) {
        return hidden ? null : worn(part);
    }

    public int fragments(ArmorSet set) {
        return fragments[set.ordinal()];
    }

    /** Fragments still useful to a player: for the parts they do not have yet. */
    public int needed(ArmorSet set) {
        return set == ArmorSet.GOBLIN ? 0 : (PARTS - owned.get(set).size()) * FRAGMENTS;
    }

    /** Puts on a part the player has. Whoever does it wants to see it, so hidden armour comes back. */
    public boolean wear(ArmorSet set, ArmorPart part) {
        if (!has(set, part)) return false;
        worn.put(part, set);
        hidden = false;
        return true;
    }

    /** Puts on every part of a set the player has; false when there is none. */
    public boolean wearAll(ArmorSet set) {
        for (ArmorPart part : owned.get(set)) wear(set, part);
        return !owned.get(set).isEmpty();
    }

    public void takeOff(ArmorPart part) {
        worn.remove(part);
    }

    /** From now on the armour gives this share more: .1 is a tenth. */
    public void improve(double share) {
        better = share;
    }

    /** Everything the worn parts give together. */
    public ArmorBonus bonus() {
        ArmorBonus sum = ArmorBonus.NONE;
        for (ArmorSet set : worn.values()) sum = sum.and(set.part);
        for (ArmorSet set : ArmorSet.values()) if (worn(set) == PARTS) sum = sum.and(set.full);
        return better == 0 ? sum : sum.better(better);
    }

    /**
     * A dungeon was won: one fragment of the armour of its region, two for its last dungeon. The first set is given whole.
     *
     * @param level number of the dungeon, from 0
     */
    public Find win(int level) {
        ArmorSet set = ArmorSet.of(level / 5);
        if (set == null || complete(set)) return Find.NOTHING;
        if (set == ArmorSet.GOBLIN) {
            give(set);
            return new Find(set, 0);
        }
        int before = fragments(set);
        fragments[set.ordinal()] = Math.min(needed(set), before + (level % 5 == 4 ? 2 : 1));
        int found = fragments(set) - before;
        return found == 0 ? Find.NOTHING : new Find(set, found);
    }

    /** Gives a whole set and puts it on wherever nothing is worn. */
    public void give(ArmorSet set) {
        for (ArmorPart part : ArmorPart.values()) {
            owned.get(set).add(part);
            worn.putIfAbsent(part, set);
        }
        fragments[set.ordinal()] = Math.min(fragments(set), needed(set));
    }

    /** True when there are fragments enough for a part the player does not have; crystals are the caller's business. */
    public boolean ready(ArmorSet set, ArmorPart part) {
        return set != ArmorSet.GOBLIN && !has(set, part) && fragments(set) >= FRAGMENTS;
    }

    /** Forges a part out of fragments and puts it on; false when it cannot be forged. */
    public boolean forge(ArmorSet set, ArmorPart part) {
        if (!ready(set, part)) return false;
        fragments[set.ordinal()] -= FRAGMENTS;
        owned.get(set).add(part);
        return wear(set, part);
    }

    public String save() {
        StringJoiner places = new StringJoiner(",");
        for (ArmorPart part : ArmorPart.values()) {
            ArmorSet set = worn.get(part);
            places.add(set == null ? "" : set.id());
        }
        StringJoiner s = new StringJoiner(";").add("1").add(places.toString());
        for (ArmorSet set : ArmorSet.values()) {
            int parts = 0;
            for (ArmorPart part : owned.get(set)) parts |= 1 << part.ordinal();
            if (parts != 0 || fragments(set) != 0) s.add(set.id() + ":" + parts + ":" + fragments(set));
        }
        if (hidden) s.add(HIDDEN);
        if (bare) s.add(BARE);
        return s.toString();
    }

    /** Reads a saved wardrobe. Sets that no longer exist are dropped; a broken save gives an empty one. */
    public static Wardrobe load(String data) {
        Wardrobe wardrobe = new Wardrobe();
        if (data == null || data.isEmpty()) return wardrobe;
        try {
            String[] fields = data.split(";", -1);
            if (!fields[0].equals("1")) return wardrobe;
            for (String field : Arrays.copyOfRange(fields, 2, fields.length)) {
                String[] values = field.split(":", -1);
                ArmorSet set = ArmorSet.byId(values[0]);
                if (set == null) continue;
                int parts = Integer.parseInt(values[1]);
                for (ArmorPart part : ArmorPart.values())
                    if ((parts >> part.ordinal() & 1) != 0)
                        wardrobe.owned.get(set).add(part);
                wardrobe.fragments[set.ordinal()] = Math.clamp(Integer.parseInt(values[2]), 0, wardrobe.needed(set));
            }
            String[] places = fields[1].split(",", -1);
            for (ArmorPart part : ArmorPart.values()) {
                ArmorSet set = ArmorSet.byId(places[part.ordinal()]);
                if (set != null) wardrobe.wear(set, part);
            }
            wardrobe.hidden = Arrays.asList(fields).contains(HIDDEN);
            wardrobe.bare = Arrays.asList(fields).contains(BARE);
            return wardrobe;
        } catch (RuntimeException broken) {
            return new Wardrobe();
        }
    }
}
