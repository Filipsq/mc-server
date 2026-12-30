package pl.mchosting.server.lowisko;

import java.util.List;
import java.util.Locale;
import org.bukkit.Material;
import org.bukkit.Sound;

/**
 * A painted button in a window of a {@link Crew}. What one sees and what a click does come from one place, so they cannot
 * differ.
 *
 * @param words what stands on it
 * @param cost shells that stand behind the words, or null
 * @param about what it does or, if it is grey, why it does nothing; a line each, our own words only
 * @param action what a click does; null for a grey one
 */
record Button(Place place, Look look, String words, Cost cost, List<String> about, Runnable action) {

    /** Colours have the names of the pictures. */
    enum Look {
        ZIELONY("<#8df07e><b>", Material.LIME_DYE),
        NIEBIESKI("<#8fe9ff><b>", Material.LIGHT_BLUE_DYE),
        ZLOTY("<#ffc93c><b>", Material.YELLOW_DYE),
        CZERWONY("<#ff9a8a><b>", Material.RED_DYE),
        SZARY("<gray><b>", Material.GRAY_DYE);

        private final String tag;
        private final Material plain;

        Look(String tag, Material plain) {
            this.tag = tag;
            this.plain = plain;
        }
    }

    /** Where it lies: in the last row of the window beside the way out, or in the one above. */
    enum Place {
        ABOVE_LEFT("cztery_", 36, 4, 89, 7),
        ABOVE_RIGHT("guzik_", 40, 5, 89, 79),
        LEFT("pol_", 46, 3, 107, 25),
        RIGHT("guzik_", 49, 5, 107, 79),
        ALL("szeroki_", 46, 8, 107, 25),
        HALF_LEFT("cztery_", 46, 4, 107, 25),
        HALF_RIGHT("cztery_", 50, 4, 107, 97),
        FIRST("dwa_", 46, 2, 107, 25.25),
        SECOND("dwa_", 48, 2, 107, 61.25),
        THIRD("dwa_", 50, 2, 107, 97.25),
        FOURTH("dwa_", 52, 2, 107, 133.25);

        private final String picture;
        private final int slot;
        private final int wide;
        private final int top;
        private final double x;

        Place(String picture, int slot, int wide, int top, double x) {
            this.picture = picture;
            this.slot = slot;
            this.wide = wide;
            this.top = top;
            this.x = x;
        }

        /** Pixels for the words on it. */
        double room() {
            return wide * 18 - 6;
        }

        private double middle() {
            return x + wide * 9 - 0.5;
        }
    }

    /** @param enough whether whoever pays has so many shells */
    record Cost(long shells, boolean enough) {}

    Button(Place place, Look look, String words, List<String> about, Runnable action) {
        this(place, look, words, null, about, action);
    }

    /** One that does nothing. */
    static Button closed(Place place, String words, List<String> why) {
        return new Button(place, Look.SZARY, words, why, null);
    }

    void paint(WindowArt art) {
        art.picture(place.picture + look.name().toLowerCase(Locale.ROOT), place.top, place.x);
        if (cost != null) {
            Shelf.price(art, place.middle(), words, cost.shells, cost.enough);
            return;
        }
        boolean fits = WindowArt.width(WindowArt.Size.M, words) <= place.room();
        art.middle(
                fits ? WindowArt.Size.M : WindowArt.Size.S,
                place.top + 6,
                place.middle(),
                words,
                action == null ? WindowArt.SOFT : WindowArt.WHITE);
    }

    void put(Window window) {
        window.button(
                place.slot,
                place.slot + place.wide - 1,
                look.plain,
                look.tag + words + (cost == null ? "" : ": " + Words.shells(cost.shells)),
                about.stream().map(line -> "<gray>" + line).toList(),
                action == null ? () -> window.sound(Sound.ENTITY_VILLAGER_NO, 1) : action);
    }
}
