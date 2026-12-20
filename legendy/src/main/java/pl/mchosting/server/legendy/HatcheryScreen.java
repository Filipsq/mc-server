package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.MenuArt.Align;

/** Wylęgarnia: the ten eggs of one region on two painted shelves; a click opens the egg window. */
final class HatcheryScreen extends MenuScreen {
    static final int[] EGGS = {11, 12, 13, 14, 15, 29, 30, 31, 32, 33};
    static final int[] GO = {48, 49, 50};

    private int region;

    HatcheryScreen(Menus menus, Member member) {
        this(menus, member, (member.roster.unlocked * 2 + 1) / 10);
    }

    HatcheryScreen(Menus menus, Member member, int region) {
        super(menus, member);
        this.region = Math.clamp(region, 0, 9);
    }

    @Override
    Component title() {
        var title = new MenuArt.Title(MenuArt.HATCHERY);
        for (int i = 0; i < EGGS.length; i++) {
            int egg = region * 10 + i;
            boolean open = egg / 2 <= member.roster.unlocked;
            title.small(
                    String.valueOf(egg + 1),
                    i < 5 ? MenuArt.SMALL_SHELF_TOP : MenuArt.SMALL_SHELF_BOTTOM,
                    16 + EGGS[i] % 9 * 18,
                    Align.CENTER,
                    open ? "#F6C453" : "#9AA8C4");
        }
        title.label(LegendStyle.text("<#F1F5FF>Wylęgarnia • " + Atlas.REGIONS[region]), 40);
        return title.build(player, "<dark_gray>Wylęgarnia • " + Atlas.REGIONS[region]);
    }

    @Override
    void fill() {
        Roster r = member.roster;
        for (int i = 0; i < EGGS.length; i++) {
            int egg = region * 10 + i;
            boolean open = egg / 2 <= r.unlocked;
            int[] pool = Atlas.pool(egg);
            int owned = 0;
            for (int id : pool) if (r.xp[id] > 0) owned++;
            var item = item(open ? Material.TURTLE_EGG : Material.GRAY_DYE)
                    .name((open ? GOLD : MUTED) + Atlas.egg(egg))
                    .line("Cena: " + TURQUOISE + "◆ " + Atlas.cost(egg))
                    .line("Odkryte postacie: " + TEXT + owned + "/5");
            if (open) item.action("LPM", "szanse i wyklucie");
            else item.line(ERROR + "🔒 Odblokuj loch " + (egg / 2 + 1)).action("LPM", "zobacz szanse");
            if (open) item.model(new NamespacedKey("mchosting", "legendy/egg" + egg));
            else item.model(player, "menu", "egg_locked");
            put(EGGS[i], item.build(), () -> menus.egg(member, egg, false));
        }
        area(
                GO,
                item(Material.RECOVERY_COMPASS)
                        .name(GOLD + "Idź do jajek")
                        .line("Przenosi Cię na tarasy wylęgarni.")
                        .action("LPM", "przenieś się")
                        .hidden(player)
                        .build(),
                () -> menus.travel(member, Colosseum.Stand.HATCHERY));
        if (region > 0) put(LegendStyle.PREVIOUS, LegendStyle.page(player, false, region, 10), () -> turn(-1));
        if (region < 9) put(LegendStyle.NEXT, LegendStyle.page(player, true, region, 10), () -> turn(1));
        back("menu Legend", () -> menus.home(member));
        close();
    }

    private void turn(int step) {
        region = Math.clamp(region + step, 0, 9);
        ping();
        open();
    }
}
