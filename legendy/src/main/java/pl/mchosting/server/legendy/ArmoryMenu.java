package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.MenuArt.Align;
import pl.mchosting.server.legendy.combat.Loadout;
import pl.mchosting.server.legendy.combat.Move;
import pl.mchosting.server.legendy.combat.Perk;
import pl.mchosting.server.legendy.combat.WeaponSpec;
import pl.mchosting.server.legendy.vfx.Quality;

/** The armoury: every weapon of the game, which ones the player owns, and the effect settings. */
final class ArmoryMenu extends MenuScreen {
    static final int[] SLOTS = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33};
    static final int[] QUALITY = {36, 37, 38, 39}, VOLUME = {41, 42, 43, 44};
    static final int HELP = 47;
    static final int[] ANVIL = {50, 51, 52}, ARMOR = {6, 7, 8};
    private static final int[] VOLUMES = {100, 75, 50, 25, 0};

    ArmoryMenu(Menus menus, Member member) {
        super(menus, member);
    }

    @Override
    Component title() {
        var title = new MenuArt.Title(MenuArt.ARMORY);
        // A frame in the colour of the rarity around every weapon the player has, a tick on the one in hand.
        List<WeaponSpec> weapons = CombatData.armory().all();
        for (int i = 0; i < Math.min(SLOTS.length, weapons.size()); i++) {
            WeaponSpec weapon = weapons.get(i);
            if (member.loadout.state(weapon.id()) == null) continue;
            title.overlay(
                    (char) (MenuArt.RARITY + SLOTS[i] / 9),
                    MenuArt.SLOT_WIDTH,
                    7 + SLOTS[i] % 9 * 18,
                    TextColor.color(weapon.rarity().color));
            if (weapon.id().equals(member.loadout.equipped())) title.tick(SLOTS[i]);
        }
        int quality = VfxStage.quality(member).tier() - 1;
        return title.overlay((char) (MenuArt.QUALITY + quality), MenuArt.QUALITY_WIDTH, 38, TextColor.color(0x20D6C7))
                .digits(member.loadout.volume + "%", MenuArt.ROW4, 164, Align.RIGHT, "#F6C453")
                .build(player, "<dark_gray>Broń");
    }

    @Override
    void fill() {
        List<WeaponSpec> weapons = CombatData.armory().all();
        for (int i = 0; i < Math.min(SLOTS.length, weapons.size()); i++) {
            WeaponSpec weapon = weapons.get(i);
            put(SLOTS[i], icon(weapon), () -> choose(weapon));
        }
        var armor = item(Material.IRON_CHESTPLATE).name(GOLD + "Zbroja");
        for (String line : ArmorItems.lines(member.wardrobe)) armor.line(SUCCESS + line);
        area(
                ARMOR,
                armor.action("LPM", "zmień albo wykuj zbroję").hidden(player).build(),
                () -> menus.armor(member));
        Quality quality = VfxStage.quality(member);
        area(
                QUALITY,
                item(Material.ENDER_EYE)
                        .name(TURQUOISE + "Jakość efektów • " + quality.label)
                        .line("NISKIE, STANDARDOWE albo WYSOKIE.")
                        .line("Niższa jakość to mniej ozdobnych warstw i cząsteczek.")
                        .line("Efekty innych graczy: "
                                + VfxStage.others(member).label.toLowerCase(java.util.Locale.ROOT) + ".")
                        .line("Trafienia, liczby obrażeń i ostrzeżenia widać zawsze.")
                        .line("Obrażenia i zasięg są zawsze takie same.")
                        .action("LPM", "zmień jakość")
                        .action("PPM", "efekty innych: pełne, uproszczone, ukryte")
                        .hidden(player)
                        .build(),
                click -> {
                    if (click.right())
                        member.loadout.others = VfxStage.others(member).next().ordinal();
                    else member.loadout.quality = quality.next().stored();
                    member.save();
                    ping();
                    open();
                });
        area(
                VOLUME,
                item(Material.NOTE_BLOCK)
                        .name(TURQUOISE + "Głośność efektów broni • " + member.loadout.volume + "%")
                        .line("100%, 75%, 50%, 25% albo wyciszone.")
                        .action("LPM", "zmień głośność")
                        .hidden(player)
                        .build(),
                () -> {
                    int at = 0;
                    for (int i = 0; i < VOLUMES.length; i++) if (VOLUMES[i] == member.loadout.volume) at = i;
                    member.loadout.volume = VOLUMES[(at + 1) % VOLUMES.length];
                    member.save();
                    ping();
                    open();
                });
        put(
                HELP,
                item(Material.TARGET)
                        .name(GOLD + "Sterowanie i trening")
                        .line("LPM • combo   Shift+LPM • mocny atak")
                        .line("PPM i Shift+PPM • umiejętności (zużywają energię)")
                        .line("F • ultimate, gdy pasek ma 100%")
                        .line("Q albo dwa szybkie A / S / D • unik")
                        .line(TEXT + "Nowa broń umie combo i unik. Kolejne ruchy")
                        .line(TEXT + "dostaje na poziomie 2, 4, 8 i 12.")
                        .line("W Koloseum możesz wypróbować wszystkie.")
                        .line("Manekin przy kuźni liczy obrażenia przez 10 s.")
                        .line("Kowadło w kuźni (PPM) ulepsza broń z ręki.")
                        .model(player, "menu", "help")
                        .build(),
                (Runnable) null);
        area(
                ANVIL,
                item(Material.ANVIL)
                        .name(GOLD + "Kowadło")
                        .line("Ulepsz broń, którą trzymasz w ręce.")
                        .action("LPM", "otwórz Kowadło")
                        .hidden(player)
                        .build(),
                () -> menus.forge(member));
        back("menu Legend", () -> menus.home(member));
        home();
        close();
    }

    private ItemStack icon(WeaponSpec weapon) {
        Loadout.Owned state = member.loadout.state(weapon.id());
        if (state == null)
            return item(Material.GRAY_DYE)
                    .name(LOCKED + "??? " + MUTED + "• " + weapon.kind().label)
                    .line(weapon.rarity().styled())
                    .line("Wypada z bossów na końcu lochu.")
                    .line("Im dalszy loch, tym większa szansa na rzadką broń.")
                    .model(player, "menu", "weapon_unknown")
                    .build();
        boolean held = weapon.id().equals(member.loadout.equipped());
        var item = item(Material.IRON_SWORD)
                .name((held ? SUCCESS + "✓ " : "") + "<" + weapon.rarity().tag + ">" + weapon.name())
                .line(weapon.title() + " • " + weapon.kind().label + " • " + weapon.element().label)
                .line(weapon.rarity().styled() + MUTED + " • poziom " + state.level() + "/" + WeaponSpec.MAX_LEVEL
                        + (state.level() < WeaponSpec.MAX_LEVEL
                                ? " (" + state.xp + "/" + Loadout.needed(state.level() + 1) + ")"
                                : ""))
                .line("Obrażenia " + weapon.damage() + " • kryt. " + Math.round(weapon.crit() * 100) + "%")
                .blank()
                .line(TEXT + "LPM i Q " + MUTED + "• combo i unik");
        for (Perk perk : Perk.values())
            item.line(perk.open(state.level()) ? learned(weapon, perk) : WeaponItems.shut(weapon, perk));
        item.blank();
        if (held) item.line(SUCCESS + "✓ W ręce");
        item.line(MUTED + "Poziom rośnie od trafień i duplikatów, a na kowadle w kuźni za ◆.")
                .line(MUTED + "Każda broń uczy się ruchów osobno.");
        if (!held) item.action("LPM", "weź do ręki");
        return item.model(new org.bukkit.NamespacedKey("mchosting", weapon.model()))
                .glow(held || Perk.GLOW.open(state.level()))
                .build();
    }

    /** A move (or another gift of a level) the weapon has already. */
    private static String learned(WeaponSpec weapon, Perk perk) {
        if (perk.slot == null) return GOLD + "★ " + MUTED + perk.line(weapon);
        Move move = weapon.move(perk.slot, 0);
        return TEXT + perk.key + " " + MUTED + "• "
                + switch (perk) {
                    case HEAVY -> move.name();
                    case ULTIMATE -> "<light_purple>" + move.name();
                    default -> move.name() + " (" + move.cooldown() / 20 + " s, " + move.cost() + " energii)";
                };
    }

    private void choose(WeaponSpec weapon) {
        Expedition room = menus.room(member);
        if (member.loadout.state(weapon.id()) == null) {
            deny(WARNING + "Tej broni jeszcze nie masz. Wypada z bossów.");
            return;
        }
        if (member.loadout.equip(weapon.id())) {
            member.practice = 0;
            player.getInventory().setHeldItemSlot(0);
            room.fray.equip(member, true);
            member.tell(SUCCESS + "Wyposażono • " + weapon.name());
        }
        member.save();
        ping();
        open();
    }
}
