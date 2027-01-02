package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.List;

/**
 * What the hatchery says about an egg: name, region, number, price, whether it is unlocked and what is still missing.
 * Everything comes from {@link Atlas} and {@link HatcheryLayout}; the hologram over an egg, the egg window and the
 * shelves window all show these same lines. Pure, no Bukkit.
 */
final class HatcheryInfo {
    static final int EGGS = HatcheryLayout.EGGS, PER_REGION = HatcheryLayout.PER_REGION;
    /** Opens without the rarest result before the next one is sure (see {@link Roster#hatch}). */
    static final int PITY = 30;

    /** Colour of every region (light of the hatch animation, shards without their own colours, GUI accents). */
    static final int[] REGION_COLOR = HatcheryDecor.COLOR;

    /**
     * One egg as a player with {@code gems} crystals and {@code unlocked} dungeons sees it. {@code dungeon} is the
     * level (from 0) whose completion unlocks the egg, -1 for the eggs that are open from the start; {@code missing}
     * is how many crystals the player lacks for one egg (0 when there are enough); {@code free} eggs cost none.
     */
    record Egg(int id, int region, int number, int cost, boolean unlocked, int dungeon, int missing, int free) {
        String name() {
            return "Jajo " + Atlas.SIGILS[id % Atlas.SIGILS.length];
        }

        String regionName() {
            return Atlas.REGIONS[region];
        }

        /** For a locked egg: exactly what to do, for example "Ukończ loch 12 • Krypta • Kraina Lodu". */
        String requirement() {
            return dungeon < 0 ? "" : "Ukończ loch " + Atlas.dungeon(dungeon);
        }

        /** Crystals for {@code count} eggs at once, the free ones first. */
        int price(int count) {
            return cost * Math.max(0, count - free);
        }

        /** True when one click on "hatch" would work now. */
        boolean ready() {
            return unlocked && missing == 0;
        }
    }

    static Egg of(int egg, int gems, int unlocked) {
        return of(egg, gems, unlocked, 0);
    }

    /** The egg as this player sees it, who may have free ones from the alchemist. */
    static Egg of(int egg, Roster roster, Satchel satchel) {
        return of(egg, roster.gems, roster.unlocked, satchel.left(Ware.EGGS));
    }

    private static Egg of(int egg, int gems, int unlocked, int free) {
        int cost = Atlas.cost(egg);
        return new Egg(
                egg,
                HatcheryLayout.region(egg),
                HatcheryLayout.number(egg),
                cost,
                egg <= unlocked,
                egg - 1,
                free > 0 ? 0 : Math.max(0, cost - gems),
                free);
    }

    /** "Brakuje Ci 450 kryształów" with the right ending of the noun. */
    static String missing(int crystals) {
        return "Brakuje Ci " + crystals + (crystals == 1 ? " kryształu" : " kryształów");
    }

    /**
     * The description of an egg as MiniMessage lines: name, region and number, price, lock state with the exact
     * requirement, missing crystals and, when {@code hint} is not null, what a click does.
     */
    static List<String> lines(Egg egg, String hint) {
        List<String> lines = new ArrayList<>();
        lines.add("<#F6C453><bold>" + egg.name() + "</bold>");
        lines.add("<#9AA8C4>" + egg.regionName() + " • Jajko " + egg.number() + " z " + PER_REGION);
        int star = Atlas.star(egg.id());
        lines.add("<#F6C453>★ " + Roster.NAMES[star] + " <#9AA8C4>• tylko z tego jajka");
        lines.add("<#F1F5FF>Cena: <#20D6C7>◆ " + egg.cost() + " <#9AA8C4>kryształów");
        if (egg.free() > 0) lines.add("<#64E99B>Masz za darmo: " + UltimateEgg.eggs(egg.free()));
        if (egg.unlocked()) lines.add("<#64E99B>✓ Odblokowane");
        else {
            lines.add("<#FF6464>🔒 Zablokowane");
            lines.add("<#FFB454>" + egg.requirement());
        }
        if (egg.unlocked() && egg.missing() > 0) lines.add("<#FFB454>" + missing(egg.missing()));
        if (hint != null) lines.add("<#F6C453>" + hint);
        return lines;
    }

    static final String HINT = "PPM: <#F1F5FF>otwórz okno jajka";

    // ------------------------------------------------------------------------------------------ odds

    /**
     * Chance of result {@code index} in percent, as the hatch rolls it ({@code pity} 29: the guaranteed result
     * {@code target} is sure, see {@link Roster#target}).
     */
    static double chance(int egg, int index, int pity, int target) {
        return chance(egg, index, pity, target, 0);
    }

    /** As above for a player with {@code luck} (see {@link Satchel#eggs}). */
    static double chance(int egg, int index, int pity, int target, double luck) {
        if (pity >= PITY - 1) return index == target ? 100 : 0;
        return Atlas.odds(egg, luck)[index] / (Atlas.ROLLS / 100.0);
    }

    /** A chance for the small digits: whole percents from 10 %, one decimal below ("0.1%" at least). */
    static String percent(double value) {
        if (value >= 10) return Math.round(value) + "%";
        if (value <= 0) return "0%";
        double rounded = Math.max(0.1, Math.round(value * 10) / 10.0);
        return (rounded == Math.rint(rounded) ? String.valueOf((long) rounded) : String.valueOf(rounded)) + "%";
    }

    /** The exact chance for a tooltip: "53.23%", "0.001%". */
    static String exact(double value) {
        value = Math.round(value * 1000) / 1000.0;
        return (value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value)) + "%";
    }

    // ------------------------------------------------------------------------------------ navigation

    /** The egg after {@code egg}; the last one leads back to the first, regions follow each other. */
    static int next(int egg) {
        return Math.floorMod(egg + 1, EGGS);
    }

    static int previous(int egg) {
        return Math.floorMod(egg - 1, EGGS);
    }

    /** Region of the highest dungeon the player may enter. */
    static int currentRegion(int unlocked) {
        return HatcheryLayout.region(newest(unlocked));
    }

    /** The egg that the player unlocked last. */
    static int newest(int unlocked) {
        return Math.clamp(unlocked, 0, EGGS - 1);
    }

    /** The eggs that open when the number of unlocked dungeons grows from {@code before} to {@code after}. */
    static List<Integer> fresh(int before, int after) {
        List<Integer> eggs = new ArrayList<>();
        for (int egg = 0; egg < EGGS; egg++) if (egg > before && egg <= after) eggs.add(egg);
        return eggs;
    }

    // ------------------------------------------------------------------------------------- last egg

    /** Until 2027-01-02 there were two eggs for every dungeon: a stored 1..100 is one of those. */
    static final int OLD_EGGS = 100;

    /** The remembered egg as it is stored for a player: 0 means "none yet", so an absent value needs no care. */
    static int encode(int egg) {
        return egg >= 0 && egg < EGGS ? OLD_EGGS + egg + 1 : 0;
    }

    /** The egg of a stored value, -1 when nothing (or nothing valid) was stored. */
    static int decode(int stored) {
        if (stored >= 1 && stored <= OLD_EGGS) return (stored - 1) / 2;
        return stored > OLD_EGGS && stored <= OLD_EGGS + EGGS ? stored - OLD_EGGS - 1 : -1;
    }

    // ----------------------------------------------------------------------------------------- aim

    /** The eggs of display column {@code column} (0 = westernmost); every egg has a column of its own. */
    static int[] column(int column) {
        int region = column / HatcheryLayout.COLUMNS, first = column % HatcheryLayout.COLUMNS * HatcheryLayout.TIERS;
        int count = Math.min(HatcheryLayout.TIERS, PER_REGION - first);
        int[] eggs = new int[count];
        for (int t = 0; t < count; t++) eggs[t] = region * PER_REGION + first + t;
        return eggs;
    }

    static final int COLUMN_COUNT = HatcheryLayout.REGIONS * HatcheryLayout.COLUMNS;

    /**
     * The egg a click on the click box of {@code column} means: the one under the crosshair, else the egg of that
     * column whose middle lies closest to the sight line (a click between the two eggs still opens one of them).
     */
    static int aimed(int column, double ex, double ey, double ez, double dx, double dy, double dz, double reach) {
        int looked = HatcheryLayout.lookedAt(ex, ey, ez, dx, dy, dz, reach);
        if (looked >= 0) return looked;
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (length < 1e-9 || column < 0 || column >= COLUMN_COUNT) return -1;
        int best = -1;
        double least = Double.MAX_VALUE;
        for (int egg : column(column)) {
            var s = HatcheryLayout.slot(egg);
            double px = s.x() - ex, py = s.y() + HatcheryLayout.EGG_HEIGHT / 2 - ey, pz = s.z() - ez;
            double along = (px * dx + py * dy + pz * dz) / length;
            double off = Math.sqrt(Math.max(0, px * px + py * py + pz * pz - along * along));
            if (off < least) {
                least = off;
                best = egg;
            }
        }
        return best;
    }

    private HatcheryInfo() {}
}
