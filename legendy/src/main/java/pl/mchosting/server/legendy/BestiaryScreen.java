package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import pl.mchosting.server.legendy.Expedition.Member;

/**
 * The bestiary: a painted page for every region with its boss and its ten enemies (legendy_gui_bestiary.py). Everybody
 * is part of the picture, because the game cuts an item off at the edge of its slot; the slots over them only carry the
 * descriptions.
 */
final class BestiaryScreen extends MenuScreen {
    /** Index of this station in {@link Plaza#NAMES}. */
    static final int STATION = 2;

    static final int PAGES = Atlas.REGIONS.length;
    /** The upper slot of every enemy of a region; his picture covers this one and the one below. */
    static final int[] FOES = {4, 5, 6, 7, 8, 22, 23, 24, 25, 26};

    private static final int[] BOSS = rect(0, 30), ADVICE = rect(36, 44);

    private int page;

    BestiaryScreen(Menus menus, Member member) {
        super(menus, member);
        page = Math.clamp(member.roster.unlocked / 5, 0, PAGES - 1);
    }

    /** First character of the painted page of region {@code page}. */
    static int window(int page) {
        return LegendStyle.COMMON + 4 * page;
    }

    @Override
    Component title() {
        return new MenuArt.Title(window(page), true)
                .build(player, "<dark_gray>" + Plaza.NAMES[STATION] + " • " + Atlas.REGIONS[page]);
    }

    @Override
    void fill() {
        large(
                BOSS,
                BOSS[0],
                item(Material.DRAGON_HEAD)
                        .name(GOLD + Battle.BOSSES[page])
                        .line("Boss krainy, czeka w lochu " + (5 * page + 5) + ".")
                        .line("Po przemianie: " + TEXT + Hazard.FORMS[page])
                        .action("LPM", "pokaż ten loch na mapie")
                        .hidden(player),
                () -> menus.map(member, page));
        for (int i = 0; i < FOES.length; i++) {
            String name = Pack.name(10 * page + i), role = Pack.NAMES[i];
            var foe = item(Material.ZOMBIE_HEAD).name(SUCCESS + name).line(TEXT + Plaza.ROLES[i]);
            if (!name.equals(role)) foe.line("Rola: " + role);
            large(rect(FOES[i], FOES[i] + 9), FOES[i], foe.hidden(player), null);
        }
        String[] call = Hazard.advice(page).split(" • ", 2);
        large(
                ADVICE,
                ADVICE[0],
                item(Material.SHIELD)
                        .name(GOLD + "Najgroźniejszy atak: " + call[0])
                        .line("Jak go uniknąć: " + TEXT + call[1] + ".")
                        .hidden(player),
                null);
        if (page > 0) put(LegendStyle.PREVIOUS, LegendStyle.page(player, false, page, PAGES), () -> turn(-1));
        if (page < PAGES - 1) put(LegendStyle.NEXT, LegendStyle.page(player, true, page, PAGES), () -> turn(1));
        back("menu Legend", () -> menus.home(member));
        close();
    }

    private void turn(int step) {
        page = Math.clamp(page + step, 0, PAGES - 1);
        ping();
        open();
    }
}
