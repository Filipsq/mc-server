package pl.mchosting.server.lowy;

import java.math.BigInteger;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * A {@link Hunter} as text keys and values (a properties file). Unknown animals or items, for
 * example after one was removed from the game, are skipped instead of losing the whole save.
 */
final class HunterCodec {

    static final int VERSION = 2;

    /**
     * What decorations of the pen cost. They are gone, every level of the pen has its own building (Fiq 23.12), and
     * whoever bought some has the coins back once: the save is written without them.
     */
    private static final Map<String, Long> OLD_DECOR = Map.of(
            "KWIATY", 5_000_000L,
            "LATARNIE", 100_000_000L,
            "MUR", 2_000_000_000L,
            "SCIANY", 300_000_000_000L,
            "ZLOTA_POSADZKA", 50_000_000_000_000L);

    private HunterCodec() {}

    static Map<String, String> encode(Hunter hunter) {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("version", Integer.toString(VERSION));
        values.put("money", hunter.money().toString());
        values.put("range", Long.toString(hunter.range()));
        values.put("caught", Long.toString(hunter.caught()));
        values.put("weapon", hunter.bestWeapon().name());
        // Only when the player went back to an older weapon; older versions read the best one.
        values.put(
                "weaponUsed",
                hunter.weapon() == hunter.bestWeapon() ? "" : hunter.weapon().name());
        values.put("target", hunter.target().name());
        values.put("slots", Integer.toString(hunter.slots()));
        // Only when the player went back to the building of an earlier level.
        values.put(
                "penLook",
                hunter.penLook() == hunter.penLevel() ? "" : hunter.penLook().name());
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
        values.put("bestFirst", hunter.bestFirst() ? "1" : "0");
        StringBuilder animals = new StringBuilder();
        // Pen sections apart from the animals, one per animal in the same order, so older
        // versions still read the animals.
        StringBuilder sections = new StringBuilder();
        // And which of them are in the helper team, the same way.
        StringBuilder helpers = new StringBuilder();
        for (OwnedAnimal animal : hunter.animals()) {
            if (!animals.isEmpty()) {
                animals.append(',');
                sections.append(',');
                helpers.append(',');
            }
            sections.append(animal.section());
            helpers.append(hunter.inTeam(animal.id()) ? '1' : '0');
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
        values.put("sections", sections.toString());
        values.put("team", helpers.toString());
        values.put("rebirths", Integer.toString(hunter.rebirths()));
        values.put("rebirthPoints", Integer.toString(hunter.rebirthPoints()));
        StringBuilder perks = new StringBuilder();
        for (RebirthPerk perk : RebirthPerk.values()) {
            if (hunter.level(perk) > 0) {
                if (!perks.isEmpty()) {
                    perks.append(',');
                }
                perks.append(perk.name()).append(':').append(hunter.level(perk));
            }
        }
        values.put("perks", perks.toString());
        values.put("book", hunter.book().encode());
        values.put("keys", join(hunter.keys()));
        StringBuilder boosts = new StringBuilder();
        for (Boosts.Kind kind : Boosts.Kind.values()) {
            for (Map.Entry<Integer, Long> boost : new TreeMap<>(hunter.boosts().all(kind)).entrySet()) {
                if (!boosts.isEmpty()) {
                    boosts.append(',');
                }
                boosts.append(kind.name())
                        .append('/')
                        .append(boost.getKey())
                        .append('/')
                        .append(boost.getValue());
            }
        }
        values.put("boosts", boosts.toString());
        values.put(
                "trails",
                String.join(
                        ",", hunter.trails().stream().map(Trail::name).sorted().toList()));
        values.put("trail", hunter.trail().map(Trail::name).orElse(""));
        values.put("extras", hunter.extras().encode());
        values.put("extraStyle", hunter.extras().style().name());
        values.put("classes", hunter.classes().encodeLevels());
        values.put("class", hunter.classes().worn().map(HunterClass::name).orElse(""));
        values.put("classChanged", hunter.classes().encodeChanged());
        values.put("tutorial", Integer.toString(hunter.tutorial()));
        StringBuilder nursery = new StringBuilder();
        for (Nursery.Guest guest : hunter.nursery()) {
            if (!nursery.isEmpty()) {
                nursery.append(',');
            }
            Specimen specimen = guest.specimen();
            nursery.append(specimen.species().name())
                    .append('/')
                    .append(specimen.size().name())
                    .append('/')
                    .append(specimen.finish().name())
                    .append('/')
                    .append(guest.stay().name())
                    .append('/')
                    .append(guest.readyAtMillis());
        }
        values.put("nursery", nursery.toString());
        values.putAll(encodeRace(hunter.race()));
        return values;
    }

    static Hunter decode(Map<String, String> values) {
        Hunter hunter = Hunter.of(
                money(values),
                number(values, "range"),
                number(values, "caught"),
                constant(Weapon.class, values.get("weapon"), Weapon.LUK_MYSLIWEGO),
                constant(TargetTier.class, values.get("target"), TargetTier.SLOMA),
                (int) Math.min(Integer.MAX_VALUE, number(values, "slots")));
        Weapon used = constant(Weapon.class, values.get("weaponUsed"), null);
        if (used != null) {
            hunter.useWeapon(used);
        }
        PenStyle look = constant(PenStyle.class, values.get("penLook"), null);
        if (look != null) {
            hunter.usePenLook(look);
        }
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
        hunter.restoreBestFirst(values.getOrDefault("bestFirst", "0").trim().equals("1"));
        // Before the animals: the team's size depends on the rebirths.
        hunter.restoreRebirths((int) Math.min(Rebirth.MAX, number(values, "rebirths")));
        hunter.restoreRebirthPoints((int) Math.min(Integer.MAX_VALUE, number(values, "rebirthPoints")));
        // Before the animals too: a perk can make the team bigger.
        for (String entry : values.getOrDefault("perks", "").split(",")) {
            String[] parts = entry.split(":");
            RebirthPerk perk = parts.length == 2 ? constant(RebirthPerk.class, parts[0], null) : null;
            if (perk != null) {
                try {
                    hunter.restorePerk(perk, Integer.parseInt(parts[1].trim()));
                } catch (NumberFormatException e) {
                    // A broken level is skipped.
                }
            }
        }
        hunter.book().decode(values.getOrDefault("book", ""));
        hunter.setTutorial(values.containsKey("tutorial") ? Math.clamp(number(values, "tutorial"), -1, 100) : -1);
        hunter.restoreRace(decodeRace(values));
        String[] helpers = values.getOrDefault("team", "").split(",");
        String animals = values.getOrDefault("animals", "");
        String[] sections = values.getOrDefault("sections", "").split(",");
        String[] entries = animals.split(",");
        for (int i = 0; i < entries.length; i++) {
            String entry = entries[i];
            String[] parts = entry.split("/");
            if (parts.length != 4) {
                continue;
            }
            Species species = constant(Species.class, parts[0], null);
            Size size = constant(Size.class, parts[1], null);
            Finish finish = constant(Finish.class, parts[2], null);
            if (species != null && size != null && finish != null) {
                int section = 0;
                if (i < sections.length) {
                    try {
                        section = Integer.parseInt(sections[i].trim());
                    } catch (NumberFormatException e) {
                        // No section: any.
                    }
                }
                boolean helper = i < helpers.length && helpers[i].trim().equals("1");
                hunter.restore(new Specimen(species, size, finish), parts[3].equals("1"), section, helper);
            }
        }
        for (String entry : values.getOrDefault("nursery", "").split(",")) {
            String[] parts = entry.split("/");
            if (parts.length != 5) {
                continue;
            }
            Species species = constant(Species.class, parts[0], null);
            Size size = constant(Size.class, parts[1], null);
            Finish finish = constant(Finish.class, parts[2], null);
            Nursery.Stay stay = constant(Nursery.Stay.class, parts[3], null);
            if (species != null && size != null && finish != null && stay != null) {
                try {
                    hunter.restoreNursery(new Nursery.Guest(
                            new Specimen(species, size, finish), stay, Long.parseLong(parts[4].trim())));
                } catch (NumberFormatException e) {
                    // A broken time: the guest is skipped.
                }
            }
        }
        for (String entry : values.getOrDefault("keys", "").split(",")) {
            String[] parts = entry.split(":");
            if (parts.length == 2 && !parts[0].isBlank()) {
                try {
                    hunter.addKeys(parts[0].trim(), Integer.parseInt(parts[1].trim()));
                } catch (NumberFormatException e) {
                    // A broken count is skipped.
                }
            }
        }
        for (String entry : values.getOrDefault("boosts", "").split(",")) {
            String[] parts = entry.split("/");
            Boosts.Kind kind = parts.length == 3 ? constant(Boosts.Kind.class, parts[0], null) : null;
            if (kind != null) {
                try {
                    hunter.boosts().add(kind, Integer.parseInt(parts[1].trim()), Long.parseLong(parts[2].trim()));
                } catch (NumberFormatException e) {
                    // A broken boost is skipped.
                }
            }
        }
        for (String name : values.getOrDefault("trails", "").split(",")) {
            Trail trail = constant(Trail.class, name, null);
            if (trail != null) {
                hunter.addTrail(trail);
            }
        }
        hunter.chooseTrail(Optional.ofNullable(constant(Trail.class, values.get("trail"), null)));
        hunter.extras().decode(values.getOrDefault("extras", ""));
        hunter.extras().choose(constant(ExtraStyle.class, values.get("extraStyle"), ExtraStyle.ZYWIOL));
        if (!hunter.trails().isEmpty()) {
            hunter.extras().giveRibbonForTrails();
        }
        hunter.classes()
                .restore(
                        values.getOrDefault("classes", ""),
                        constant(HunterClass.class, values.get("class"), null),
                        values.getOrDefault("classChanged", ""));
        return hunter;
    }

    /** "drewniana:2,zlota:1". */
    private static String join(Map<String, Integer> counts) {
        StringBuilder out = new StringBuilder();
        for (Map.Entry<String, Integer> entry : new TreeMap<>(counts).entrySet()) {
            if (!out.isEmpty()) {
                out.append(',');
            }
            out.append(entry.getKey()).append(':').append(entry.getValue());
        }
        return out.toString();
    }

    /** The race score; the ranking also reads it straight from the save files. */
    static Map<String, String> encodeRace(RaceScore race) {
        return Map.of(
                "raceMonth", race.month(),
                "raceEarned", race.earned().toString(),
                "racePreviousMonth", race.previousMonth(),
                "racePreviousEarned", race.previousEarned().toString());
    }

    static RaceScore decodeRace(Map<String, String> values) {
        return new RaceScore(
                values.getOrDefault("raceMonth", "").trim(),
                coins(values, "raceEarned"),
                values.getOrDefault("racePreviousMonth", "").trim(),
                coins(values, "racePreviousEarned"));
    }

    /** The balance in a save, with the coins to give back for decorations in an old one. */
    static BigInteger money(Map<String, String> values) {
        return coins(values, "money").add(oldDecor(values));
    }

    /** The coins to give back for the decorations in an old save. */
    private static BigInteger oldDecor(Map<String, String> values) {
        long coins = 0;
        for (String entry : values.getOrDefault("decor", "").split(",")) {
            coins += OLD_DECOR.getOrDefault(entry.trim(), 0L);
        }
        return BigInteger.valueOf(coins);
    }

    static BigInteger coins(Map<String, String> values, String key) {
        try {
            return new BigInteger(values.getOrDefault(key, "0").trim()).max(BigInteger.ZERO);
        } catch (NumberFormatException e) {
            return BigInteger.ZERO;
        }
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
        if (name == null || name.isBlank()) {
            return fallback;
        }
        try {
            return Enum.valueOf(type, name.trim());
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
