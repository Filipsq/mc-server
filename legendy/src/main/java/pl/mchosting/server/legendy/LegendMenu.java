package pl.mchosting.server.legendy;

import java.util.Arrays;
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
            meta.lore(Arrays.stream(details)
                    .map(line -> text("<!italic><gray>" + line))
                    .toList());
        });
        return item;
    }

    static ItemStack shell(int egg) {
        ItemStack shell = new ItemStack(Material.DRAGON_EGG);
        shell.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "legendy/egg" + egg)));
        return shell;
    }

    private static final String[] FINISH = {
        "<white> ", "<gold> ", "<aqua> ", "<light_purple> ", "<yellow> ", "<dark_purple> "
    };

    /**
     * A companion as an item: the hotbar (slots 2-5), the companions that follow the player and the hatching show.
     * The model shows the companion's form.
     */
    static ItemStack hero(Roster r, int id) {
        int rank = Roster.rank(id);
        int place = r.team.indexOf(id);
        ItemStack icon = item(
                Material.AMETHYST_SHARD,
                "<" + Roster.COLORS[rank] + ">" + Roster.NAMES[id] + FINISH[r.stars[id]] + Roster.upgrade(r.stars[id]),
                CompanionScreen.element(id) + "<gray> • " + Roster.RANKS[rank] + " • moc " + r.power(id) + " • "
                        + Affinity.cooldown(r, id) / 4 + " s",
                "<aqua>" + Technique.of(id).name(),
                "<gray>" + Technique.of(id).description(r.stars[id]),
                "<white>" + Roster.SKILLS[id],
                place >= 0 ? "<green>✓ W drużynie • miejsce " + (place + 1) : "<gray>Poza drużyną",
                "<#F6C453>» PPM: <white>moc w walce, pokaz w lobby",
                "<#F6C453>» W menu Pomocników: <white>lewy klik otwiera kartę, prawy zdejmuje");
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
