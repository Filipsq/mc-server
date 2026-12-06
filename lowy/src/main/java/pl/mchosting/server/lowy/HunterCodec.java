package pl.mchosting.server.lowy;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A {@link Hunter} as text keys and values (a properties file). Unknown animals or items, for
 * example after one was removed from the game, are skipped instead of losing the whole save.
 */
final class HunterCodec {

    static final int VERSION = 2;

    private HunterCodec() {}

    static Map<String, String> encode(Hunter hunter) {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("version", Integer.toString(VERSION));
        values.put("money", Long.toString(hunter.money()));
        values.put("range", Long.toString(hunter.range()));
        values.put("caught", Long.toString(hunter.caught()));
        values.put("weapon", hunter.weapon().name());
        values.put("target", hunter.target().name());
        values.put("slots", Integer.toString(hunter.slots()));
        StringBuilder upgrades = new StringBuilder();
        for (Upgrade upgrade : Upgrade.values()) {
            if (hunter.level(upgrade) > 0) {
                if (!upgrades.isEmpty()) {
                    upgrades.append(',');
                }
                upgrades.append(upgrade.name()).append(':').append(hunter.level(upgrade));
            }
        }
        values.put("upgrades", upgrades.toString());
        StringBuilder decor = new StringBuilder();
        for (PenDecor item : hunter.decor()) {
            if (!decor.isEmpty()) {
                decor.append(',');
            }
            decor.append(item.name());
        }
        values.put("decor", decor.toString());
        StringBuilder animals = new StringBuilder();
        for (OwnedAnimal animal : hunter.animals()) {
            if (!animals.isEmpty()) {
                animals.append(',');
            }
            Specimen specimen = animal.specimen();
            animals.append(specimen.species().name())
                    .append('/')
                    .append(specimen.size().name())
                    .append('/')
                    .append(specimen.finish().name())
                    .append('/')
                    .append(animal.placed() ? '1' : '0');
        }
        values.put("animals", animals.toString());
        return values;
    }

    static Hunter decode(Map<String, String> values) {
        Hunter hunter = Hunter.of(
                number(values, "money"),
                number(values, "range"),
                number(values, "caught"),
                constant(Weapon.class, values.get("weapon"), Weapon.LUK_MYSLIWEGO),
                constant(TargetTier.class, values.get("target"), TargetTier.SLOMA),
                (int) Math.min(Integer.MAX_VALUE, number(values, "slots")));
        for (String entry : values.getOrDefault("upgrades", "").split(",")) {
            String[] parts = entry.split(":");
            Upgrade upgrade = parts.length == 2 ? constant(Upgrade.class, parts[0], null) : null;
            if (upgrade != null) {
                try {
                    hunter.restoreUpgrade(upgrade, Integer.parseInt(parts[1].trim()));
                } catch (NumberFormatException e) {
                    // A broken level counts as not bought.
                }
            }
        }
        for (String entry : values.getOrDefault("decor", "").split(",")) {
            PenDecor item = constant(PenDecor.class, entry, null);
            if (item != null) {
                hunter.restoreDecor(item);
            }
        }
        String animals = values.getOrDefault("animals", "");
        for (String entry : animals.split(",")) {
            String[] parts = entry.split("/");
            if (parts.length != 4) {
                continue;
            }
            Species species = constant(Species.class, parts[0], null);
            Size size = constant(Size.class, parts[1], null);
            Finish finish = constant(Finish.class, parts[2], null);
            if (species != null && size != null && finish != null) {
                hunter.restore(new Specimen(species, size, finish), parts[3].equals("1"));
            }
        }
        return hunter;
    }

    private static long number(Map<String, String> values, String key) {
        String value = values.get(key);
        if (value == null) {
            return 0;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static <E extends Enum<E>> E constant(Class<E> type, String name, E fallback) {
        if (name == null) {
            return fallback;
        }
        try {
            return Enum.valueOf(type, name.trim());
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
