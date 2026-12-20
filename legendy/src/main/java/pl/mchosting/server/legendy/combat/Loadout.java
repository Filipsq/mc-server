package pl.mchosting.server.legendy.combat;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.StringJoiner;

/** The weapons a player owns, which one is in hand, and the player's effect settings. Saved as one string. */
public final class Loadout {
    /** Experience a duplicate drop adds to the weapon. */
    public static final int DUPLICATE_XP = 150;

    /** State of one owned weapon. */
    public static final class Owned {
        public int xp;
        /** 0 = strength (more damage), 1 = focus (shorter cooldowns). */
        public int path;
        /** Chosen cosmetic look, or empty for the weapon's own. */
        public String skin = "";

        public int level() {
            return levelOf(xp);
        }
    }

    public record Grant(WeaponSpec weapon, boolean fresh, int levelBefore, int levelAfter) {}

    private final Map<String, Owned> owned = new LinkedHashMap<>();
    private String equipped;
    private String spare = "";
    /** Effects quality as saved: 0 low, 2 standard, 3 high (1 is the old medium, read as standard). */
    public int quality = 2;
    /** Effects of other players: 0 full, 1 simplified, 2 hidden. */
    public int others;
    /** Effect volume in percent, 0..100. */
    public int volume = 100;

    public Loadout(WeaponSpec starter) {
        owned.put(starter.id(), new Owned());
        equipped = starter.id();
    }

    /** Level reached with this much experience: each level needs 60 more than the one before. */
    public static int levelOf(int xp) {
        int level = 1;
        while (level < WeaponSpec.MAX_LEVEL && xp >= needed(level + 1)) level++;
        return level;
    }

    /** Total experience needed to reach {@code level}. */
    public static int needed(int level) {
        return 30 * level * (level - 1);
    }

    public Map<String, Owned> owned() {
        return owned;
    }

    public boolean has(String id) {
        return owned.containsKey(id);
    }

    public String equipped() {
        return equipped;
    }

    public String spare() {
        return spare;
    }

    public Owned state(String id) {
        return owned.get(id);
    }

    public boolean equip(String id) {
        if (!owned.containsKey(id)) return false;
        if (id.equals(spare)) spare = equipped;
        equipped = id;
        return true;
    }

    /** Puts a weapon in the quick-swap slot; picking the equipped weapon or an unknown one clears the slot. */
    public void spare(String id) {
        spare = id != null && owned.containsKey(id) && !id.equals(equipped) ? id : "";
    }

    /** Swaps the weapon in hand with the spare one. */
    public boolean swap() {
        if (spare.isEmpty()) return false;
        String next = spare;
        spare = equipped;
        equipped = next;
        return true;
    }

    /** Adds a dropped weapon: a new one joins the collection, a duplicate turns into experience. */
    public Grant grant(WeaponSpec weapon) {
        Owned state = owned.get(weapon.id());
        if (state == null) {
            owned.put(weapon.id(), new Owned());
            return new Grant(weapon, true, 1, 1);
        }
        int before = state.level();
        state.xp += DUPLICATE_XP;
        return new Grant(weapon, false, before, state.level());
    }

    /**
     * Crystals the anvil asks to forge a weapon from {@code level} to the next one (Fiq 2026-12-20: upgrade the weapon
     * at the anvil). Expensive on purpose: hits in dungeons and duplicates stay the usual way.
     */
    public static int forgePrice(int level) {
        return 150 * (level + 1);
    }

    /** Forges the weapon one level up (experience set to the start of the next level); false at the top level. */
    public boolean forge(String id) {
        Owned state = owned.get(id);
        if (state == null || state.level() >= WeaponSpec.MAX_LEVEL) return false;
        state.xp = Math.max(state.xp, needed(state.level() + 1));
        return true;
    }

    /** Adds experience for hits; returns true when the weapon gained a level. */
    public boolean train(String id, int xp) {
        Owned state = owned.get(id);
        if (state == null) return false;
        int before = state.level();
        state.xp += xp;
        return state.level() > before;
    }

    private static final String OTHERS = "@inni";

    public String save() {
        StringJoiner s = new StringJoiner(";");
        s.add("1").add(equipped).add(spare).add("" + quality).add("" + volume);
        // Extra settings are saved like a weapon whose name starts with "@": older versions skip unknown weapons,
        // so the save stays readable both ways.
        if (others != 0) s.add(OTHERS + ":" + others);
        for (var e : owned.entrySet()) {
            Owned o = e.getValue();
            s.add(e.getKey() + ":" + o.xp + ":" + o.path + ":" + o.skin);
        }
        return s.toString();
    }

    /** Reads a saved loadout. Weapons that no longer exist are dropped; a broken save gives a fresh loadout. */
    public static Loadout load(String data, Armory armory) {
        Loadout fresh = new Loadout(armory.starter());
        if (data == null || data.isEmpty()) return fresh;
        try {
            String[] fields = data.split(";", -1);
            if (!fields[0].equals("1")) return fresh;
            Loadout l = new Loadout(armory.starter());
            l.quality = Math.clamp(Integer.parseInt(fields[3]), 0, 3);
            l.volume = Math.clamp(Integer.parseInt(fields[4]), 0, 100);
            for (int i = 5; i < fields.length; i++) {
                String[] parts = fields[i].split(":", -1);
                if (parts[0].equals(OTHERS)) l.others = Math.clamp(Integer.parseInt(parts[1]), 0, 2);
                if (armory.get(parts[0]) == null) continue;
                Owned o = l.owned.computeIfAbsent(parts[0], k -> new Owned());
                o.xp = Math.max(0, Integer.parseInt(parts[1]));
                o.path = Integer.parseInt(parts[2]) == 1 ? 1 : 0;
                o.skin = parts.length > 3 ? parts[3] : "";
            }
            if (l.owned.containsKey(fields[1])) l.equipped = fields[1];
            l.spare(fields[2]);
            return l;
        } catch (RuntimeException broken) {
            return fresh;
        }
    }
}
