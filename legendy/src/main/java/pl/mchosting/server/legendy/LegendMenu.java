package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;

final class LegendMenu {
    static Component text(String s) {
        return MiniMessage.miniMessage().deserialize(s);
    }

    static ItemStack item(Material type, String name, String... details) {
        ItemStack item = new ItemStack(type);
        item.editMeta(meta -> {
            meta.displayName(text("<!italic>" + name));
            meta.lore(Tooltip.lines(Arrays.stream(details)
                    .map(line -> text("<!italic><gray>" + line))
                    .toList()));
        });
        return item;
    }

    static ItemStack shell(int egg) {
        ItemStack shell = new ItemStack(Material.DRAGON_EGG);
        shell.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "legendy/egg" + Atlas.look(egg))));
        return shell;
    }

    /** An egg of the hatchery as it is drawn from afar: the same to the eye, with a fifth of the work for the game. */
    static ItemStack plainShell(int egg) {
        ItemStack shell = new ItemStack(Material.DRAGON_EGG);
        shell.editMeta(
                meta -> meta.setItemModel(new NamespacedKey("mchosting", "legendy/daleko/egg" + Atlas.look(egg))));
        return shell;
    }

    private static final String[] FINISH = {
        "<white> ", "<gold> ", "<aqua> ", "<light_purple> ", "<yellow> ", "<dark_purple> "
    };

    /**
     * A companion as an item: the hotbar (slots 2-4), the companions that follow the player and the hatching show.
     * The model shows the companion's form.
     */
    static ItemStack hero(Roster r, int id) {
        int rank = Roster.rank(id);
        int place = r.team.indexOf(id);
        List<String> lines = new ArrayList<>(List.of(
                CompanionItems.element(id) + "<gray> • " + Roster.RANKS[rank] + " • siła " + r.power(id) + " • "
                        + Affinity.cooldown(r, id) / 4 + " s",
                "<aqua>" + Technique.of(id).name(),
                "<gray>" + Technique.of(id).description(r.stars[id])));
        lines.addAll(Roster.skills(id));
        lines.add(place >= 0 ? "<green>✓ W drużynie • miejsce " + (place + 1) : "<gray>Poza drużyną");
        lines.add("<#F6C453>» PPM: <white>moc w walce, pokaz w lobby");
        lines.add("<#F6C453>» W menu Pomocników: <white>lewy klik otwiera kartę, prawy zdejmuje");
        ItemStack icon = item(
                Material.AMETHYST_SHARD,
                "<" + Roster.COLORS[rank] + ">" + Roster.NAMES[id] + FINISH[r.stars[id]] + Roster.upgrade(r.stars[id]),
                lines.toArray(String[]::new));
        icon.editMeta(meta -> {
            meta.setItemModel(
                    new NamespacedKey("mchosting", "legendy/h" + id + (r.stars[id] > 0 ? "_s" + r.stars[id] : "")));
            // Its own cooldown group and room for a count: the combat HUD shows the skill's cooldown on the item.
            var cooldown = meta.getUseCooldown();
            cooldown.setCooldownSeconds(1);
            cooldown.setCooldownGroup(new NamespacedKey("mchosting", "legendy_hero_" + id));
            meta.setUseCooldown(cooldown);
            meta.setMaxStackSize(64);
        });
        return icon;
    }
}
