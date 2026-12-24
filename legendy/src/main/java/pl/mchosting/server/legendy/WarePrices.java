package pl.mchosting.server.legendy;

import java.util.List;
import java.util.Map;

/** The prices of the alchemist, read from {@code alchemik/ceny.yml}. Pure. */
final class WarePrices {
    /** The windows have room for this many digits. */
    static final int MOST_MCOINS = 9999, MOST_CRYSTALS = 99999;

    private final int[] potions, eggs, revivals, talismans, crystals;

    /** @param raw the parsed YAML document */
    WarePrices(Map<String, Object> raw) {
        potions = prices(raw.get("mikstury"), MOST_MCOINS);
        eggs = prices(raw.get("jajka"), MOST_MCOINS);
        revivals = prices(raw.get("odrodzenie"), MOST_MCOINS);
        if (!(raw.get("talizmany") instanceof Map<?, ?> both)) throw new IllegalArgumentException("No talisman prices");
        talismans = prices(both.get("mcoiny"), MOST_MCOINS);
        crystals = prices(both.get("krysztaly"), MOST_CRYSTALS);
    }

    private static int[] prices(Object raw, int most) {
        if (!(raw instanceof List<?> list) || list.size() != Ware.STEPS)
            throw new IllegalArgumentException("Expected " + Ware.STEPS + " prices, not " + raw);
        int[] prices = new int[Ware.STEPS];
        for (int step = 0; step < prices.length; step++) {
            if (!(list.get(step) instanceof Integer price) || price < 1 || price > most)
                throw new IllegalArgumentException("A price has to be 1 to " + most + ", not " + list.get(step));
            if (step > 0 && price < prices[step - 1]) throw new IllegalArgumentException("Prices have to rise: " + raw);
            prices[step] = price;
        }
        return prices;
    }

    /** Price in mcoins of piece or level {@code step} (from 0). */
    int mcoins(Ware ware, int step) {
        return (switch (ware.kind) {
                    case POTION -> potions;
                    case TALISMAN -> talismans;
                    case EGGS -> eggs;
                    case REVIVAL -> revivals;
                })
                [step];
    }

    /** Only talismans can be paid with crystals: a potion bought with crystals would pay for itself. */
    static boolean forCrystals(Ware ware) {
        return ware.kind == Ware.Kind.TALISMAN;
    }

    /** Price in crystals of level {@code step} (from 0) of a talisman. */
    int crystals(int step) {
        return crystals[step];
    }
}
