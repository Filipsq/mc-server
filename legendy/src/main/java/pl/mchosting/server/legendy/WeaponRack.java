package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import java.util.List;
import org.bukkit.Material;
import org.bukkit.Sound;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.MenuArt.Align;
import pl.mchosting.server.legendy.SquadArt.Canvas;
import pl.mchosting.server.legendy.SquadArt.Digits;
import pl.mchosting.server.legendy.WeaponArt.Sheet;
import pl.mchosting.server.legendy.combat.Loadout;
import pl.mchosting.server.legendy.combat.WeaponSpec;

/**
 * All weapons of the game, twelve on a page: those the player has with their strength and how much that is more or less
 * than in hand, then the dark shapes of those still to be found.
 */
final class WeaponRack extends WeaponScreen {
    private static final int COLUMNS = 3;

    private List<WeaponSpec> weapons;
    private int page;

    WeaponRack(Menus menus, Member member, Way out) {
        super(menus, member, out);
    }

    @Override
    String name() {
        return "Twoje bronie";
    }

    @Override
    int window() {
        return WeaponArt.RACK;
    }

    @Override
    void read() {
        weapons = WeaponBook.order(loadout, CombatData.armory().all());
    }

    private int pages() {
        return CompanionBook.pages(weapons.size(), WeaponBook.PAGE);
    }

    private List<WeaponSpec> shown() {
        return CompanionBook.page(weapons, page, WeaponBook.PAGE);
    }

    @Override
    void draw(Canvas canvas) {
        int have = loadout.owned().size();
        canvas.number(Digits.TITLE, have + " / " + weapons.size(), SquadArt.TITLE_END, Align.RIGHT, SquadArt.GOLD);
        List<WeaponSpec> shown = shown();
        for (int k = 0; k < shown.size(); k++) draw(canvas.tile(k / COLUMNS, k % COLUMNS), shown.get(k));
        canvas.draw(Sheet.WORDS, have < weapons.size() ? 0 : 1);
        pages(canvas, page, pages());
    }

    private void draw(Canvas tile, WeaponSpec weapon) {
        int row = WeaponArt.row(weapon);
        if (!loadout.has(weapon.id())) {
            tile.draw(SquadArt.Sheet.PLATE, 2)
                    .draw(Sheet.TILE_ICON, WeaponArt.WEAPONS + row)
                    .draw(Sheet.TILE_KIND, weapon.kind(), SquadArt.LABEL)
                    .draw(Sheet.TILE_RARITY, weapon.rarity(), WeaponArt.color(weapon.rarity()));
            return;
        }
        int strength = WeaponBook.strength(loadout, weapon);
        tile.draw(SquadArt.Sheet.PLATE, inHand(weapon) ? 1 : 0)
                .draw(Sheet.TILE_ICON, row)
                .draw(Sheet.TILE_NAME, row, WeaponArt.color(weapon.rarity()))
                .number(Digits.TILE, String.valueOf(strength), 26, Align.LEFT, SquadArt.GOLD);
        int change = strength - WeaponBook.strength(loadout, held());
        if (change != 0)
            tile.number(Digits.TILE_CHANGE, SquadArt.signed(change), 59, Align.RIGHT, SquadArt.sign(change));
    }

    @Override
    void fill() {
        List<WeaponSpec> shown = shown();
        for (int k = 0; k < shown.size(); k++) {
            WeaponSpec weapon = shown.get(k);
            boolean mine = loadout.has(weapon.id());
            Builder about = mine ? WeaponItems.owned(loadout, weapon) : WeaponItems.unknown(weapon);
            if (mine) about.action("LPM", "otwórz kartę");
            if (mine && !inHand(weapon)) about.action("PPM", "weź do ręki");
            area(
                    tile(k / COLUMNS, k % COLUMNS),
                    about.hidden(player).build(),
                    mine ? click -> click(weapon, click) : click -> missing());
        }
        pages(page, pages(), to -> {
            page = to;
            turned();
        });
        area(
                STRIP,
                item(Material.ZOMBIE_HEAD)
                        .name(GOLD + "Skąd wziąć nową broń?")
                        .line("Wypada z bossów na końcu lochu.")
                        .line("Im dalszy loch, tym większa szansa na rzadką broń.")
                        .line("Gdy wypadnie ta, którą już masz, dostaje " + TEXT + Loadout.DUPLICATE_XP + MUTED
                                + " punktów do następnego poziomu.")
                        .hidden(player)
                        .build(),
                (Runnable) null);
        doors();
    }

    private void click(WeaponSpec weapon, Click click) {
        if (inHand(weapon)) card();
        else if (click.right()) take(weapon);
        else {
            ping();
            new WeaponCard(menus, member, here(), weapon).open();
        }
    }

    private void missing() {
        player.playSound(player, Sound.ENTITY_VILLAGER_NO, .6f, 1);
        member.tell(WARNING + "Tej broni jeszcze nie masz. Wypada z bossów.");
    }
}
