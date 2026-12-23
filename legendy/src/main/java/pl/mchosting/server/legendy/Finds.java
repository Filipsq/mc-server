package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * What waits in the caves of a room once it is won: a reason to walk into the holes the enemies came out of. Which
 * caves hold something is drawn for every room of every run and never shown, only how many there are. No Bukkit here.
 */
final class Finds {
    enum Kind {
        CACHE("Skrytka potworów", "Kryształy, które tu schowały"),
        SPRING("Źródełko", "Przywraca zdrowie drużyny"),
        ALTAR("Zapomniany ołtarz", "Oddaj trochę życia za moc"),
        LAIR("Legowisko", "Ktoś tu jeszcze śpi… i pilnuje skarbu");
        final String label, hint;

        Kind(String label, String hint) {
            this.label = label;
            this.hint = hint;
        }
    }

    record Find(int cave, Kind kind) {}

    /** Health an altar takes, the double hits it gives, and health a spring brings back. */
    static final int PRICE = 12, MARKS = 3, HEAL = 15;

    private Finds() {}

    /** Draws the finds of a hall: two after a fight, three after an elite guard, one in a quiet room. */
    static List<Find> draw(Chart.Site site, int caves, Random random) {
        int count = Math.min(caves, site == Chart.Site.ELITE ? 3 : site == Chart.Site.FIGHT ? 2 : 1);
        List<Integer> free = new ArrayList<>();
        for (int i = 0; i < caves; i++) free.add(i);
        List<Find> finds = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            int cave = free.remove(random.nextInt(free.size()));
            // One cache for certain, so looking around always pays.
            Kind kind = i == 0 ? Kind.CACHE : roll(random.nextInt(100), site.combat());
            finds.add(new Find(cave, kind));
        }
        return finds;
    }

    private static Kind roll(int roll, boolean fight) {
        if (roll < 40) return Kind.SPRING;
        if (roll < 75 || !fight) return Kind.ALTAR;
        return Kind.LAIR;
    }

    /** Crystals in a cache, from the prize an ordinary room of the dungeon pays. */
    static int cache(int prize) {
        return Math.max(1, prize / 2);
    }

    /** Crystals for finding everything a room hides. */
    static int explorer(int prize) {
        return Math.max(1, prize / 4);
    }
}
