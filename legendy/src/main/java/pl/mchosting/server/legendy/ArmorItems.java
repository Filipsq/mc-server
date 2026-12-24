package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import pl.mchosting.server.legendy.combat.ArmorPart;
import pl.mchosting.server.legendy.combat.ArmorSet;
import pl.mchosting.server.legendy.combat.Wardrobe;

/** The words and pictures of armour that its window, the inventory and the chat share. */
final class ArmorItems {
    /** What stands under the bonuses while the armour is hidden. */
    static final String UNSEEN = "Jest zdjęta: nikt jej nie widzi, a bonusy działają.";

    private ArmorItems() {}

    /** The colour of a set as a MiniMessage tag. */
    static String tag(ArmorSet set) {
        return String.format("<#%06X>", set.color);
    }

    /** Where a set comes from: "Kraina Lodu, lochy 11–15". */
    static String source(ArmorSet set) {
        int first = set.firstDungeon();
        return Atlas.REGIONS[set.zone] + ", lochy " + first + "–" + (first + 4);
    }

    /** The picture of a part (legendy_armor_icons.py). */
    static NamespacedKey icon(ArmorSet set, ArmorPart part) {
        return new NamespacedKey(
                "mchosting",
                "legendy/zbroja/ikona/" + set.id() + "_" + part.name().toLowerCase(Locale.ROOT));
    }

    /** The breastplate of a set as a shadow: the player wears none, or hides it. */
    static NamespacedKey shadow(ArmorSet set) {
        return new NamespacedKey("mchosting", "legendy/zbroja/ikona/" + set.id() + "_chest_ciemna");
    }

    /** What the worn armour gives together, a line for each bonus. */
    static List<String> lines(Wardrobe wardrobe) {
        List<String> lines = wardrobe.bonus().lines();
        return lines.isEmpty() ? List.of("Nie masz na sobie zbroi.") : lines;
    }

    /** What a worn part of a set says about itself: its bonus, and how far the player is from the bonus of the whole set. */
    static List<String> worn(Wardrobe wardrobe, ArmorSet set) {
        int count = wardrobe.worn(set), all = ArmorPart.values().length;
        List<String> lines = new ArrayList<>();
        lines.add(MUTED + set.title);
        for (String line : set.part.lines()) lines.add(SUCCESS + line);
        for (String line : set.full.lines())
            lines.add((count == all ? SUCCESS : MUTED) + "Komplet " + count + "/" + all + ": " + line);
        return lines;
    }

    /**
     * The button over the hotbar that opens the armour window. It only looks like a breastplate: the game would let the
     * player put a real one on with a right click, and announce "Suit Up" to the whole server.
     */
    static ItemStack button(Player player, Wardrobe wardrobe) {
        ArmorSet chest = wardrobe.worn(ArmorPart.CHEST);
        boolean hidden = wardrobe.hidden();
        var button = item(Material.PAPER).name(GOLD + "Zbroja" + (hidden ? WARNING + " • zdjęta" : ""));
        for (String line : lines(wardrobe)) button.line(chest == null ? line : SUCCESS + line);
        if (hidden) button.line(UNSEEN);
        button.action("Kliknij w Koloseum", hidden ? "załóż zbroję z powrotem" : "zmień, wykuj albo zdejmij zbroję");
        NamespacedKey model;
        if (!player.hasResourcePack()) model = NamespacedKey.minecraft("iron_chestplate");
        else if (chest == null) model = shadow(ArmorSet.GOBLIN);
        else model = hidden ? shadow(chest) : icon(chest, ArmorPart.CHEST);
        return button.model(model).build();
    }
}
