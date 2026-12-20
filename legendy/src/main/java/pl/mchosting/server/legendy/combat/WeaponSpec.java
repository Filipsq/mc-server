package pl.mchosting.server.legendy.combat;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Everything about one weapon: its family, element, rarity, numbers and moves. */
public record WeaponSpec(
        String id,
        String name,
        String title,
        WeaponKind kind,
        Element element,
        Rarity rarity,
        int damage,
        double crit,
        double critMult,
        double pitch,
        List<Move> combo,
        Move heavy,
        Move skill1,
        Move skill2,
        Move ultimate) {

    /** The buttons of a weapon. */
    public enum Slot {
        BASIC,
        HEAVY,
        SKILL1,
        SKILL2,
        ULTIMATE
    }

    public Move move(Slot slot, int comboStep) {
        return switch (slot) {
            case BASIC -> combo.get(comboStep % combo.size());
            case HEAVY -> heavy;
            case SKILL1 -> skill1;
            case SKILL2 -> skill2;
            case ULTIMATE -> ultimate;
        };
    }

    /** Key of the item model: {@code mchosting:legendy/bron/<id>}. */
    public String model() {
        return "legendy/bron/" + id;
    }

    /** Damage multiplier of a weapon level; level 1 is the base, every level adds 4%. */
    public static double levelPower(int level) {
        return 1 + 0.04 * (Math.clamp(level, 1, MAX_LEVEL) - 1);
    }

    public static final int MAX_LEVEL = 20;

    @SuppressWarnings("unchecked")
    static WeaponSpec parse(String id, Map<String, Object> raw) {
        List<Move> combo = new ArrayList<>();
        Object steps = raw.get("combo");
        if (!(steps instanceof List<?> list) || list.size() < 3)
            throw new IllegalArgumentException(id + ": combo needs at least three attacks");
        for (Object step : list) combo.add(Move.parse((Map<String, Object>) step));
        WeaponSpec spec = new WeaponSpec(
                id,
                Move.text(raw, "name", id),
                Move.text(raw, "title", id),
                WeaponKind.valueOf(Move.text(raw, "kind", "sword").toUpperCase(Locale.ROOT)),
                Element.valueOf(Move.text(raw, "element", "energy").toUpperCase(Locale.ROOT)),
                Rarity.valueOf(Move.text(raw, "rarity", "common").toUpperCase(Locale.ROOT)),
                (int) Move.number(raw, "damage", 10),
                Move.number(raw, "crit", 0.15),
                Move.number(raw, "critMult", 1.6),
                Move.number(raw, "pitch", 1),
                List.copyOf(combo),
                part(id, raw, "heavy"),
                part(id, raw, "skill1"),
                part(id, raw, "skill2"),
                part(id, raw, "ultimate"));
        if (spec.skill1.cooldown() <= 0 || spec.skill2.cooldown() <= 0)
            throw new IllegalArgumentException(id + ": skills need a cooldown");
        return spec;
    }

    @SuppressWarnings("unchecked")
    private static Move part(String id, Map<String, Object> raw, String key) {
        if (!(raw.get(key) instanceof Map<?, ?> map)) throw new IllegalArgumentException(id + ": missing " + key);
        return Move.parse((Map<String, Object>) map);
    }
}
