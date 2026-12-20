package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.combat.Loadout;
import pl.mchosting.server.legendy.combat.WeaponSpec;

/**
 * The anvil in the forge (Fiq 2026-12-20): the weapon in hand, how far it is to the next level, how weapons grow, the
 * choice of path, and forging one level up for crystals.
 */
final class ForgeScreen extends MenuScreen {
    static final int HELP = 4, WEAPON = 13, STRENGTH = 29, FORGE = 31, FOCUS = 33;
    static final int[] BAR = {20, 21, 22, 23, 24};

    ForgeScreen(Menus menus, Member member) {
        super(menus, member);
    }

    @Override
    Component title() {
        return new MenuArt.Title(MenuArt.BOARD)
                .label(LegendStyle.text("<#F1F5FF>Kowadło • ulepszanie broni"), 10)
                .build(player, "<dark_gray>Kowadło • ulepszanie broni");
    }

    /** Segments (of {@code BAR.length}) filled on the way from this level to the next. */
    static int filled(int xp, int level, int segments) {
        if (level >= WeaponSpec.MAX_LEVEL) return segments;
        int from = Loadout.needed(level), to = Loadout.needed(level + 1);
        return Math.clamp((long) (xp - from) * segments / Math.max(1, to - from), 0, segments);
    }

    @Override
    void fill() {
        WeaponSpec weapon = CombatData.armory().get(member.loadout.equipped());
        Loadout.Owned state = member.loadout.state(weapon.id());
        int level = state.level();
        boolean top = level >= WeaponSpec.MAX_LEVEL;
        put(
                HELP,
                item(Material.BOOK)
                        .name(GOLD + "Jak ulepszać broń?")
                        .line("Broń ma poziomy 1-" + WeaponSpec.MAX_LEVEL + ". Każdy poziom: " + SUCCESS + "+4% obrażeń"
                                + MUTED + ".")
                        .line(TEXT + "1. " + MUTED + "Każde trafienie w lochu: " + TEXT + "+1 PD")
                        .line(TEXT + "2. " + MUTED + "Ta sama broń z bossa (duplikat): " + TEXT + "+"
                                + Loadout.DUPLICATE_XP + " PD")
                        .line(TEXT + "3. " + MUTED + "Tu, na kowadle: " + TEXT + "+1 poziom za kryształy")
                        .blank()
                        .line("Ulepszasz broń, którą trzymasz w ręce.")
                        .line("Inną wybierzesz w Zbrojowni (NPC obok).")
                        .model(player, "menu", "help")
                        .build(),
                (Runnable) null);
        var icon = item(Material.IRON_SWORD)
                .name("<" + weapon.rarity().tag + ">" + weapon.name())
                .line(weapon.rarity().styled() + MUTED + " • poziom " + TEXT + level + "/" + WeaponSpec.MAX_LEVEL)
                .line("Obrażenia: " + SUCCESS + "+" + Math.round((WeaponSpec.levelPower(level) - 1) * 100) + "%" + MUTED
                        + " względem poziomu 1");
        if (!top) icon.line("Do poziomu " + (level + 1) + ": " + TEXT + (Loadout.needed(level + 1) - state.xp) + " PD");
        put(
                WEAPON,
                icon.model(new NamespacedKey("mchosting", weapon.model()))
                        .glow(true)
                        .build(),
                (Runnable) null);
        int filled = filled(state.xp, level, BAR.length);
        for (int i = 0; i < BAR.length; i++) {
            boolean lit = i < filled;
            put(
                    BAR[i],
                    item(lit ? Material.LIME_STAINED_GLASS_PANE : Material.GRAY_STAINED_GLASS_PANE)
                            .name(top ? GOLD + "Najwyższy poziom" : TEXT + "Postęp do poziomu " + (level + 1))
                            .line(
                                    top
                                            ? "Ta broń jest w pełni ulepszona."
                                            : state.xp - Loadout.needed(level) + "/"
                                                    + (Loadout.needed(level + 1) - Loadout.needed(level)) + " PD")
                            .build(),
                    (Runnable) null);
        }
        path(STRENGTH, 0, "Siła", "więcej obrażeń", Material.RED_DYE, state);
        path(FOCUS, 1, "Skupienie", "krótsze odnowienia", Material.LIGHT_BLUE_DYE, state);
        int price = Loadout.forgePrice(level);
        int gems = member.roster.gems;
        var forge = item(top ? Material.NETHER_STAR : Material.ANVIL);
        if (top) forge.name(GOLD + "★ Broń w pełni ulepszona");
        else {
            forge.name(GOLD + "Przekuj: poziom " + level + " → " + (level + 1))
                    .line("Koszt: " + (gems >= price ? GOLD : ERROR) + price + " ◆" + MUTED + " (masz " + gems + ")")
                    .line("Obrażenia +4%.");
            if (gems >= price) forge.action("LPM", "przekuj za " + price + " ◆");
            else forge.line(ERROR + "✗ Brakuje " + (price - gems) + " ◆");
        }
        put(FORGE, forge.build(), () -> forge(weapon));
        back("menu Legend", () -> menus.home(member));
        close();
    }

    private void path(int slot, int path, String name, String effect, Material icon, Loadout.Owned state) {
        boolean on = state.path == path;
        var item = item(icon)
                .name((on ? SUCCESS + "✓ " : TEXT) + "Ścieżka: " + name)
                .line("Ścieżka broni: " + effect + ".")
                .line("Możesz ją zmieniać za darmo.");
        if (!on) item.action("LPM", "wybierz");
        put(slot, item.glow(on).build(), () -> {
            if (on) return;
            state.path = path;
            Expedition room = menus.room(member);
            if (room != null) room.fray.equip(member, false);
            member.save();
            ping();
            open();
        });
    }

    private void forge(WeaponSpec weapon) {
        Loadout.Owned state = member.loadout.state(weapon.id());
        int level = state.level();
        int price = Loadout.forgePrice(level);
        if (level >= WeaponSpec.MAX_LEVEL) return;
        if (member.roster.gems < price) {
            deny(WARNING + "Brakuje " + (price - member.roster.gems) + " ◆ na przekucie.");
            return;
        }
        if (!member.loadout.forge(weapon.id())) return;
        member.roster.gems -= price;
        Expedition room = menus.room(member);
        if (room != null) room.fray.equip(member, false);
        member.save();
        player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_USE, .8f, 1.1f);
        member.tell(SUCCESS + "Przekuto • " + weapon.name() + " • poziom " + state.level());
        open();
    }
}
