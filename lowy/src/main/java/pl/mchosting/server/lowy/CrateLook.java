package pl.mchosting.server.lowy;

import java.util.List;
import java.util.Locale;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/** Icons of crates and their rewards in the menus and on the wheel. */
final class CrateLook {

    private CrateLook() {}

    static Material crateIcon(Crate crate) {
        Material material = Material.matchMaterial(crate.icon());
        return material != null && material.isItem() && !material.isAir() ? material : Material.CHEST;
    }

    static Material rewardIcon(CrateReward reward) {
        return switch (reward) {
            case CrateReward.Coins coins -> {
                var amount = coins.amount();
                if (amount.compareTo(java.math.BigInteger.valueOf(1_000_000)) < 0) {
                    yield Material.GOLD_NUGGET;
                }
                if (amount.compareTo(java.math.BigInteger.valueOf(100_000_000)) < 0) {
                    yield Material.GOLD_INGOT;
                }
                if (amount.compareTo(java.math.BigInteger.valueOf(10_000_000_000L)) < 0) {
                    yield Material.GOLD_BLOCK;
                }
                if (amount.compareTo(java.math.BigInteger.valueOf(1_000_000_000_000L)) < 0) {
                    yield Material.DIAMOND_BLOCK;
                }
                yield Material.NETHER_STAR;
            }
            case CrateReward.Boost boost ->
                switch (boost.kind()) {
                    case PIENIADZE -> Material.SUNFLOWER;
                    case ZASIEG -> Material.SPECTRAL_ARROW;
                    case SZCZESCIE -> Material.RABBIT_FOOT;
                };
            case CrateReward.AllBoost all -> Material.NETHER_STAR;
            case CrateReward.Purse purse -> Material.BUNDLE;
        };
    }

    static Material cardIcon(CrateCard.Kind kind) {
        return switch (kind) {
            case MONETY -> Material.SUNFLOWER;
            case ZASIEG -> Material.SPECTRAL_ARROW;
            case SZCZESCIE -> Material.RABBIT_FOOT;
            case WSZYSTKO -> Material.NETHER_STAR;
            case WOREK -> Material.BUNDLE;
        };
    }

    /** "12,5%", "0,05%" or "poniżej 0,01%". */
    static String percent(double chance) {
        double percent = chance * 100;
        if (percent > 0 && percent < 0.01) {
            return "poniżej 0,01%";
        }
        String format = percent >= 10 ? "%.0f" : percent >= 1 ? "%.1f" : "%.2f";
        return String.format(Locale.ROOT, format, percent).replace('.', ',') + "%";
    }

    /** A reward of {@code crate} with its chance, for the preview and the wheel. */
    static ItemStack rewardItem(Crate crate, CrateReward reward) {
        double chance = 0;
        for (Crate.Entry entry : crate.rewards()) {
            if (entry.reward().equals(reward)) {
                chance += crate.chance(entry);
            }
        }
        return Menus.icon(rewardIcon(reward), reward.displayName(), List.of("<gray>Szansa: <white>" + percent(chance)));
    }
}
