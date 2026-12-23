package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.MenuArt.Align;
import pl.mchosting.server.legendy.combat.Loadout;
import pl.mchosting.server.legendy.combat.Perk;
import pl.mchosting.server.legendy.combat.WeaponSpec;

/**
 * The anvil in the forge (Fiq 2026-12-20): the weapon in hand, how far it is to the next level, how weapons grow, and
 * forging one level up for crystals. The armour is a click away.
 */
final class ForgeScreen extends MenuScreen {
    static final int WEAPON = 19, HELP = 47;
    static final int[] GEMS = {6, 7, 8}, FORGE = {36, 37, 38, 39, 40, 41, 42, 43, 44}, ARMORY = {49, 50, 51};
    /** The way to the armour window. */
    static final int[] ARMOR = {30, 31, 32, 33, 34, 35};
    /** Segments of the painted progress bar. */
    static final int BAR = 10;

    ForgeScreen(Menus menus, Member member) {
        super(menus, member);
    }

    @Override
    Component title() {
        WeaponSpec weapon = CombatData.armory().get(member.loadout.equipped());
        Loadout.Owned state = member.loadout.state(weapon.id());
        int level = state.level(), price = price(level), gems = member.roster.gems;
        boolean top = level >= WeaponSpec.MAX_LEVEL;
        var title = new MenuArt.Title(MenuArt.FORGE)
                .digits(String.valueOf(gems), MenuArt.HEADER_PILL, MenuArt.RIGHT, Align.RIGHT, "#F6C453")
                .small(level + "/" + WeaponSpec.MAX_LEVEL, MenuArt.SMALL_ROW + 3, 58, Align.RIGHT, "#F1F5FF");
        for (int k = 0; k < filled(state.xp, level, BAR); k++)
            title.overlay(MenuArt.FORGE_PIP, MenuArt.PIP_WIDTH, 66 + k * 10);
        if (top) title.small(bonus(level), MenuArt.SMALL_ROW + 2, 164, Align.RIGHT, "#64E99B");
        else
            title.small(
                            state.xp - Loadout.needed(level) + "/"
                                    + (Loadout.needed(level + 1) - Loadout.needed(level)),
                            MenuArt.SMALL_ROW + 1,
                            164,
                            Align.RIGHT,
                            "#F6C453")
                    .small(bonus(level), MenuArt.SMALL_ROW + 2, 133, Align.RIGHT, "#F1F5FF")
                    .overlay(MenuArt.GROWS, MenuArt.GROWS_WIDTH, 135)
                    .small(bonus(level + 1), MenuArt.SMALL_ROW + 2, 164, Align.RIGHT, "#64E99B");
        if (top) title.overlay(MenuArt.FORGE_MAX, MenuArt.WIDE_WIDTH, 8);
        else {
            if (gems >= price) title.overlay(MenuArt.FORGE_ON, MenuArt.WIDE_WIDTH, 8);
            title.digits("◆" + price, MenuArt.ROW4, 162, Align.RIGHT, gems >= price ? "#F1F5FF" : "#FF6464");
        }
        if (Tutorial.free(member)) TutorialArt.over(title, TutorialArt.Spot.LIT_FORGE, FORGE[0]);
        String name = "<" + weapon.rarity().tag + ">" + weapon.name();
        return title.label(LegendStyle.text(name), 40).build(player, "<dark_gray>Kowadło • " + weapon.name());
    }

    /** What the next level costs: the first one, in the tutorial, nothing. */
    private int price(int level) {
        return Tutorial.free(member) ? 0 : Loadout.forgePrice(level);
    }

    /** The weapon drawn over the whole pedestal (legendy_gui_stations.py, big_weapons). */
    static String portrait(WeaponSpec weapon) {
        return "legendy/big/bron/" + weapon.id();
    }

    /** What a level adds to the damage of level 1, for example "+12%". */
    static String bonus(int level) {
        return "+" + Math.round((WeaponSpec.levelPower(level) - 1) * 100) + "%";
    }

    /** Segments (of {@code segments}) filled on the way from this level to the next. */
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
        area(
                GEMS,
                item(Material.DIAMOND)
                        .name(GOLD + "Twoje kryształy")
                        .line(TURQUOISE + "◆ " + member.roster.gems)
                        .line("Zdobywasz je w lochach i za zlecenie dnia.")
                        .hidden(player)
                        .build(),
                (Runnable) null);
        var icon = item(Material.IRON_SWORD)
                .name("<" + weapon.rarity().tag + ">" + weapon.name())
                .line(weapon.rarity().styled() + MUTED + " • poziom " + TEXT + level + "/" + WeaponSpec.MAX_LEVEL)
                .line("Obrażenia: " + SUCCESS + bonus(level) + MUTED + " względem poziomu 1")
                .line("Ulepszasz broń, którą trzymasz w ręce.");
        icon.model(new NamespacedKey("mchosting", player.hasResourcePack() ? portrait(weapon) : weapon.model()));
        large(rect(9, 29), WEAPON, icon, null);
        int from = Loadout.needed(level), to = Loadout.needed(level + 1);
        var progress = item(Material.EXPERIENCE_BOTTLE)
                .name(top ? GOLD + "Najwyższy poziom" : TEXT + "Postęp do poziomu " + (level + 1));
        if (top) progress.line("Ta broń jest w pełni ulepszona.");
        else
            progress.line(TEXT + (state.xp - from) + "/" + (to - from) + MUTED + " punktów doświadczenia")
                    .line("Trafienie w lochu: " + TEXT + "+1")
                    .line("Ta sama broń z bossa: " + TEXT + "+" + Loadout.DUPLICATE_XP)
                    .line("Albo od razu, za kryształy, przyciskiem niżej.");
        Perk.next(level)
                .ifPresent(perk -> progress.blank()
                        .line(GOLD + "Na poziomie " + perk.level + ":")
                        .line(TEXT + perk.line(weapon)));
        area(rect(12, 26), progress.hidden(player).build(), (Runnable) null);
        var armor = item(Material.IRON_CHESTPLATE).name(GOLD + "Zbroja");
        for (String line : ArmorItems.lines(member.wardrobe)) armor.line(SUCCESS + line);
        area(
                ARMOR,
                armor.action("LPM", "zmień albo wykuj zbroję").hidden(player).build(),
                () -> menus.armor(member));
        int price = price(level);
        int gems = member.roster.gems;
        var forge = item(top ? Material.NETHER_STAR : Material.ANVIL);
        if (top) forge.name(GOLD + "★ Broń w pełni ulepszona");
        else {
            forge.name(GOLD + "Przekuj: poziom " + level + " → " + (level + 1))
                    .line(
                            price == 0
                                    ? SUCCESS + "Pierwszy raz za darmo"
                                    : "Koszt: " + (gems >= price ? GOLD : ERROR) + price + " ◆" + MUTED + " (masz "
                                            + gems + ")")
                    .line("Obrażenia: " + TEXT + bonus(level) + MUTED + " → " + SUCCESS + bonus(level + 1));
            for (Perk perk : Perk.between(level, level + 1))
                forge.line(GOLD + "✦ " + (perk.slot == null ? "" : "Nowy ruch: ") + TEXT + perk.line(weapon));
            if (gems >= price) forge.action("LPM", price == 0 ? "przekuj" : "przekuj za " + price + " ◆");
            else forge.line(ERROR + "✗ Brakuje " + (price - gems) + " ◆");
        }
        area(FORGE, forge.hidden(player).build(), () -> forge(weapon));
        if (Tutorial.free(member)) point(FORGE[4]);
        put(
                HELP,
                item(Material.BOOK)
                        .name(GOLD + "Jak ulepszać broń?")
                        .line("Każdy poziom daje " + SUCCESS + "+4% obrażeń" + MUTED + ".")
                        .line("Nowe ruchy: poziom " + TEXT + "2, 4, 8 i 12" + MUTED + ".")
                        .line("Poziom " + TEXT + "16" + MUTED + ": umiejętności 15% szybciej, " + TEXT + "20" + MUTED
                                + ": poświata.")
                        .line(TEXT + "1. " + MUTED + "Trafiaj w lochach: " + TEXT + "+1 PD" + MUTED + " za trafienie.")
                        .line(TEXT + "2. " + MUTED + "Zdobądź tę samą broń: " + TEXT + "+" + Loadout.DUPLICATE_XP
                                + " PD" + MUTED + ".")
                        .line(TEXT + "3. " + MUTED + "Przekuj ją tutaj: " + TEXT + "+1 poziom" + MUTED + ".")
                        .model(player, "menu", "help")
                        .build(),
                (Runnable) null);
        area(
                ARMORY,
                item(Material.CHEST)
                        .name(GOLD + "Broń")
                        .line("Weź do ręki inną broń, aby ją ulepszyć.")
                        .action("LPM", "wybierz broń")
                        .hidden(player)
                        .build(),
                () -> menus.armory(member));
        back("menu Legend", () -> menus.home(member));
        close();
    }

    private void forge(WeaponSpec weapon) {
        Loadout.Owned state = member.loadout.state(weapon.id());
        int level = state.level();
        int price = price(level);
        if (level >= WeaponSpec.MAX_LEVEL) {
            // Nothing to learn for a weapon that can do everything.
            if (Tutorial.free(member)) learned();
            return;
        }
        if (member.roster.gems < price) {
            deny(WARNING + "Brakuje " + (price - member.roster.gems) + " ◆ na przekucie.");
            return;
        }
        if (!member.loadout.forge(weapon.id())) return;
        member.roster.gems -= price;
        Expedition room = menus.room(member);
        if (room != null) {
            room.fray.equip(member, false);
            room.fray.grown(member, weapon, level);
        }
        member.save();
        player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_USE, .8f, 1.1f);
        member.tell(SUCCESS + "Przekuto • " + weapon.name() + " • poziom " + state.level());
        if (Tutorial.free(member)) learned();
        else open();
    }

    /** The last step of the tutorial; without the window the player sees what the weapon has learned. */
    private void learned() {
        member.tutorial.forged();
        player.closeInventory();
    }
}
