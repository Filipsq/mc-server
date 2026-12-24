package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import java.util.List;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import pl.mchosting.server.legendy.SynergyView.Bond;

/** Companions as items of the windows: their pictures and a short description, the same everywhere. */
final class CompanionItems {
    static final String[] ELEMENT_COLORS = {"<#FF7A1A>", "<#7DF2D0>", "<#4AC8F0>", "<#FFE64A>", "<#8FD8FF>", "<#A66AFF>"
    };

    private CompanionItems() {}

    static String element(Affinity element) {
        return ELEMENT_COLORS[element.ordinal()] + "◆ " + element.label;
    }

    /** All elements of a companion. */
    static String element(int hero) {
        return String.join(
                " ", Affinity.all(hero).stream().map(CompanionItems::element).toList());
    }

    static String rank(int hero) {
        int rank = Roster.rank(hero);
        return "<" + Roster.COLORS[rank] + ">" + Roster.RANKS[rank];
    }

    /** The name in the colour of its rank. */
    static String name(int hero) {
        return "<" + Roster.COLORS[Roster.rank(hero)] + ">" + Roster.NAMES[hero];
    }

    /** A companion the player has. The caller adds the picture and what a click does. */
    static Builder owned(Roster r, int hero) {
        Ultimate ultimate = Ultimate.of(hero);
        Builder b = item(Material.AMETHYST_SHARD)
                .name(name(hero) + " " + GOLD + Roster.upgrade(r.stars[hero]))
                .line((ultimate == null ? "" : TEXT + ultimate.title + MUTED + " • ") + element(hero) + MUTED + " • "
                        + rank(hero))
                .line(TEXT + "Siła " + GOLD + r.power(hero) + MUTED + " • poziom " + r.level(hero))
                .skills(hero);
        int place = r.team.indexOf(hero);
        if (place >= 0) b.line(SUCCESS + "✓ W drużynie • klawisz " + (place + 2));
        return b.model(small(r, hero));
    }

    /** A companion the player has not found yet, and where it hatches. */
    static Builder unknown(int hero) {
        Ultimate ultimate = Ultimate.of(hero);
        Builder b = item(Material.GRAY_DYE)
                .name(MUTED + "? " + Roster.NAMES[hero])
                .line((ultimate == null ? "" : TEXT + ultimate.title + MUTED + " • ") + element(hero) + MUTED + " • "
                        + rank(hero))
                .model(new NamespacedKey("mchosting", "legendy/shadow_h" + hero));
        CompanionBook.Source source = CompanionBook.source(hero);
        if (source == null)
            return b.line(WARNING + "○ Wykluwa się z tęczowego jajka.")
                    .line("Skorupki do niego dają Próby Mistrzów po lochu 50.");
        return b.line(WARNING + "○ Wykluwa się z jajka " + (source.egg() + 1) + ".")
                .line("Szansa " + CompanionBook.percent(source.chance()) + " • " + Atlas.REGIONS[source.egg() / 10]);
    }

    /** The picture that fits into a slot. */
    static NamespacedKey small(Roster r, int hero) {
        return new NamespacedKey("mchosting", "legendy/h" + hero + (r.stars[hero] > 0 ? "_s" + r.stars[hero] : ""));
    }

    /**
     * A large portrait (resourcepack/legendy_portraits.py): "big" stands on a card, "spin" turns on the companion's own.
     *
     * @param stars its upgrades: it changes its look twice
     */
    static NamespacedKey portrait(String kind, int hero, int stars) {
        int form = CompanionGait.stage(stars);
        return new NamespacedKey("mchosting", "legendy/" + kind + "/h" + hero + (form > 0 ? "_s" + 2 * form : ""));
    }

    /** What a bonus is called: "Fala", "Łańcuch burzy". */
    static String title(Bond bond) {
        return bond.pair() != null ? bond.pair().name : bond.element().trio;
    }

    /** Whom a bonus needs. */
    static String needs(Bond bond) {
        return bond.pair() != null
                ? element(bond.pair().a) + MUTED + " i " + element(bond.pair().b) + MUTED + " razem w drużynie"
                : MUTED + "Trzech kompanów z żywiołem " + element(bond.element());
    }

    /** What a bonus does with these companions in the team: it grows with the strongest of those who bring it. */
    static String effect(Roster r, List<Integer> team, Bond bond) {
        int power = team.stream().filter(bond::uses).mapToInt(r::power).max().orElse(0);
        return bond.pair() != null
                ? SynergyView.pairEffect(bond.pair(), power)
                : SynergyView.trioEffect(bond.element(), power);
    }

    /** A line for every bonus a team has, with what it is worth. */
    static Builder bonuses(Builder b, Roster r, List<Integer> team) {
        for (Bond bond : SynergyView.active(team))
            b.line(SUCCESS + "✓ Bonus " + title(bond) + GOLD + " +" + r.worth(team, bond))
                    .line(effect(r, team, bond));
        return b;
    }

    /** {@code item} with the step its turning portrait has come to (custom model data). */
    static ItemStack turned(ItemStack item, int step) {
        ItemStack turned = item.clone();
        turned.editMeta(meta -> {
            var data = meta.getCustomModelDataComponent();
            data.setFloats(List.of((float) step));
            meta.setCustomModelDataComponent(data);
        });
        return turned;
    }
}
