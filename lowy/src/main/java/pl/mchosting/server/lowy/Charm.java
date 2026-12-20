package pl.mchosting.server.lowy;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Enchantments on the weapons, and what each one does in the game. Quick charge and multishot work as
 * in Minecraft; the others give the weapon a little more luck, arrow speed or training range per level
 * (Fiq 20.12: every enchantment in the description must do something). Shown on the item as the
 * Minecraft enchantment of the same name ({@link WeaponLook#enchantments}).
 */
enum Charm {
    MOC("Moc", Effect.LUCK, 4),
    ODRZUT("Odrzut", Effect.RANGE, 10),
    PLOMIEN("Płomień", Effect.SPEED, 10),
    PRZEBICIE("Przebicie", Effect.SPEED, 5),
    NIESKONCZONOSC("Nieskończoność", Effect.RANGE, 10),
    PRZESZYCIE("Przeszycie", Effect.LUCK, 4),
    PRZYWOLANIE_BURZY("Przywołanie burzy", Effect.LUCK, 10),
    NIEZNISZCZALNOSC("Niezniszczalność", Effect.RANGE, 3),
    NAPRAWA("Naprawa", Effect.RANGE, 5),
    SZYBKIE_LADOWANIE("Szybkie ładowanie", Effect.MINECRAFT, 0),
    WIELOSTRZAL("Wielostrzał", Effect.MINECRAFT, 0);

    /** What a level of the enchantment adds. */
    enum Effect {
        /** Percent more luck on every shot. */
        LUCK,
        /** Percent faster arrows. */
        SPEED,
        /** Percent more range from a training hit. */
        RANGE,
        /** Works as in Minecraft (faster loading, three arrows). */
        MINECRAFT
    }

    private final String displayName;
    private final Effect effect;
    private final int percentPerLevel;

    Charm(String displayName, Effect effect, int percentPerLevel) {
        this.displayName = displayName;
        this.effect = effect;
        this.percentPerLevel = percentPerLevel;
    }

    String displayName() {
        return displayName;
    }

    Effect effect() {
        return effect;
    }

    int percentPerLevel() {
        return percentPerLevel;
    }

    /** What the enchantment does at this level, for the description of the weapon. */
    String describe(int level) {
        int percent = percentPerLevel * level;
        return switch (effect) {
            case LUCK -> "+" + percent + "% szczęścia";
            case SPEED -> "+" + percent + "% szybkości strzał";
            case RANGE -> "+" + percent + "% zasięgu z treningu";
            case MINECRAFT -> this == WIELOSTRZAL ? "3 strzały naraz" : "szybsze ładowanie";
        };
    }

    /** Percent the weapon's enchantments add together to one effect. */
    static int percent(Weapon weapon, Effect effect) {
        int total = 0;
        for (Map.Entry<Charm, Integer> entry : of(weapon).entrySet()) {
            if (entry.getKey().effect == effect) {
                total += entry.getKey().percentPerLevel * entry.getValue();
            }
        }
        return total;
    }

    /** The weapon's enchantments with their levels, in the order shown. */
    static Map<Charm, Integer> of(Weapon weapon) {
        Map<Charm, Integer> map = new LinkedHashMap<>();
        switch (weapon) {
            case LUK_MYSLIWEGO -> {}
            case LUK_CISOWY -> map.put(MOC, 1);
            case KUSZA_TRAPERSKA -> map.put(SZYBKIE_LADOWANIE, 1);
            case LUK_ELFI -> {
                map.put(MOC, 2);
                map.put(ODRZUT, 1);
            }
            case KUSZA_STRAZNIKA -> {
                map.put(SZYBKIE_LADOWANIE, 2);
                map.put(PRZEBICIE, 1);
            }
            case LUK_PLOMIENI -> {
                map.put(MOC, 3);
                map.put(PLOMIEN, 1);
            }
            case KUSZA_BURZY -> {
                map.put(SZYBKIE_LADOWANIE, 3);
                map.put(WIELOSTRZAL, 1);
            }
            case LUK_MROZU -> {
                map.put(MOC, 4);
                map.put(ODRZUT, 2);
            }
            case LUK_DUSZ -> {
                map.put(MOC, 5);
                map.put(PLOMIEN, 1);
                map.put(NIEZNISZCZALNOSC, 3);
            }
            case KUSZA_ENDU -> {
                map.put(SZYBKIE_LADOWANIE, 3);
                map.put(WIELOSTRZAL, 1);
                map.put(PRZEBICIE, 4);
            }
            case LUK_SMOKA -> {
                map.put(MOC, 5);
                map.put(PLOMIEN, 1);
                map.put(ODRZUT, 2);
                map.put(NAPRAWA, 1);
            }
            case LUK_GWIAZD, LUK_FENIKSA -> {
                map.put(MOC, 5);
                map.put(PLOMIEN, 1);
                map.put(ODRZUT, 2);
                map.put(NIESKONCZONOSC, 1);
                map.put(NIEZNISZCZALNOSC, 3);
                map.put(NAPRAWA, 1);
            }
            case KUSZA_OTCHLANI -> {
                map.put(SZYBKIE_LADOWANIE, 3);
                map.put(WIELOSTRZAL, 1);
                map.put(PRZEBICIE, 4);
                map.put(NIEZNISZCZALNOSC, 3);
                map.put(NAPRAWA, 1);
            }
            case PISTOLET, REWOLWER, KARABIN, SNAJPERKA, STRZELBA_BURZY, DZIALO_GWIEZDNE -> {
                map.put(NIEZNISZCZALNOSC, 3);
                map.put(NAPRAWA, 1);
            }
            // No loyalty: the thrown trident is removed and a new one given at once.
            case TROJZAB_GLEBIN -> {
                map.put(PRZESZYCIE, 5);
                map.put(NIEZNISZCZALNOSC, 3);
                map.put(NAPRAWA, 1);
            }
            case TROJZAB_SZTORMU -> {
                map.put(PRZESZYCIE, 5);
                map.put(PRZYWOLANIE_BURZY, 1);
                map.put(NIEZNISZCZALNOSC, 3);
                map.put(NAPRAWA, 1);
            }
        }
        return Collections.unmodifiableMap(map);
    }
}
