package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.MenuArt.Align;

/** Wylęgarnia: the ten eggs of one region on two painted shelves; a click opens the egg window. */
final class HatcheryScreen extends MenuScreen {
    static final int[] EGGS = {11, 12, 13, 14, 15, 29, 30, 31, 32, 33};
    /** The number and the price under an egg belong to it as well: a row below its slot. */
    private static final int LABEL = 9;

    static final int[] GO = {48, 49, 50};
    static final int RAINBOW = 7, SIGIL = 8;
    /** Shown instead of a region's symbol to a player without the resource pack. */
    private static final Material[] FALLBACK = {
        Material.OAK_SAPLING,
        Material.SAND,
        Material.ICE,
        Material.BRAIN_CORAL,
        Material.RED_MUSHROOM,
        Material.MAGMA_BLOCK,
        Material.BAMBOO,
        Material.AMETHYST_SHARD,
        Material.LIGHTNING_ROD,
        Material.NETHER_STAR
    };

    private int region;

    HatcheryScreen(Menus menus, Member member) {
        this(menus, member, HatcheryInfo.currentRegion(member.roster.unlocked));
    }

    HatcheryScreen(Menus menus, Member member, int region) {
        super(menus, member);
        this.region = Math.clamp(region, 0, Atlas.REGIONS.length - 1);
    }

    /**
     * The symbol of a region as a menu item: the same {@code mchosting:legendy/region/sigil<r>} as on the banners of
     * the hatchery, a plain item without the resource pack.
     */
    static LegendStyle.Builder sigil(Player player, int region) {
        var item = item(FALLBACK[Math.floorMod(region, FALLBACK.length)]);
        if (player.hasResourcePack()) item.model(new NamespacedKey("mchosting", "legendy/region/sigil" + region));
        return item;
    }

    @Override
    Component title() {
        var title = new MenuArt.Title(MenuArt.HATCHERY);
        for (int i = 0; i < EGGS.length; i++) {
            int egg = region * 10 + i;
            var info = HatcheryInfo.of(egg, member.roster, member.satchel);
            int x = 16 + EGGS[i] % 9 * 18;
            title.small(
                    String.valueOf(egg + 1),
                    i < 5 ? MenuArt.SMALL_SHELF_TOP : MenuArt.SMALL_SHELF_BOTTOM,
                    x,
                    Align.CENTER,
                    info.unlocked() ? "#F1F5FF" : "#9AA8C4");
            // The price: green when one egg can be opened now, red when crystals are missing, grey while locked.
            title.small(
                    String.valueOf(info.cost()),
                    i < 5 ? MenuArt.SMALL_PRICE_TOP : MenuArt.SMALL_PRICE_BOTTOM,
                    x,
                    Align.CENTER,
                    !info.unlocked() ? "#9AA8C4" : info.missing() > 0 ? "#FF6464" : "#64E99B");
            if (found(egg) == Atlas.pool(egg).length) title.tick(EGGS[i]);
        }
        // The region alone: with "Wylęgarnia • " before it, most of them ran past the frame.
        title.label(LegendStyle.text("<#F1F5FF>" + Atlas.REGIONS[region]), 40);
        return title.build(player, "<dark_gray>Wylęgarnia • " + Atlas.REGIONS[region]);
    }

    @Override
    void fill() {
        Roster r = member.roster;
        for (int i = 0; i < EGGS.length; i++) {
            int egg = region * 10 + i;
            var info = HatcheryInfo.of(egg, member.roster, member.satchel);
            int owned = found(egg), all = Atlas.pool(egg).length;
            var item = item(info.unlocked() ? Material.TURTLE_EGG : Material.GRAY_DYE)
                    .name((info.unlocked() ? GOLD : MUTED) + Atlas.egg(egg))
                    .line("Cena: " + TURQUOISE + "◆ " + info.cost())
                    .line("Odkryte postacie: " + TEXT + owned + "/" + all + (owned == all ? SUCCESS + " ✓" : ""));
            if (info.unlocked()) {
                if (info.free() > 0) item.line(SUCCESS + "Masz za darmo: " + UltimateEgg.eggs(info.free()));
                if (info.missing() > 0) item.line(WARNING + HatcheryInfo.missing(info.missing()));
                item.action("LPM", "szanse i wyklucie");
            } else item.line(ERROR + "🔒 " + info.requirement()).action("LPM", "zobacz szanse");
            if (info.unlocked()) item.model(new NamespacedKey("mchosting", "legendy/egg" + egg));
            else item.model(player, "menu", "egg_locked");
            large(new int[] {EGGS[i], EGGS[i] + LABEL}, EGGS[i], item, () -> menus.egg(member, egg, false));
        }
        put(
                RAINBOW,
                RainbowScreen.button(member)
                        .action("LPM", "otwórz okno tego jajka")
                        .build(),
                () -> menus.rainbow(member));
        put(
                SIGIL,
                sigil(player, region)
                        .name(GOLD + Atlas.REGIONS[region])
                        .line("Region " + (region + 1) + " z " + Atlas.REGIONS.length)
                        .line("Jajka " + (region * 10 + 1) + "–" + (region * 10 + 10))
                        .build(),
                (Runnable) null);
        area(
                GO,
                item(Material.RECOVERY_COMPASS)
                        .name(GOLD + "Idź do jajek")
                        .line("Przenosi Cię przed jajka tego regionu.")
                        .action("LPM", "przenieś się")
                        .hidden(player)
                        .build(),
                () -> menus.travel(
                        member,
                        HatcheryLayout.stand(HatcheryLayout.middle(region)),
                        "Wylęgarnia • " + Atlas.REGIONS[region],
                        -1));
        if (region > 0) put(LegendStyle.PREVIOUS, LegendStyle.page(player, false, region, 10), () -> turn(-1));
        if (region < 9) put(LegendStyle.NEXT, LegendStyle.page(player, true, region, 10), () -> turn(1));
        back("menu Legend", () -> menus.home(member));
        close();
    }

    /** How many of the companions of {@code egg} the player has. */
    private int found(int egg) {
        int owned = 0;
        for (int id : Atlas.pool(egg)) if (member.roster.owns(id)) owned++;
        return owned;
    }

    private void turn(int step) {
        region = Math.clamp(region + step, 0, 9);
        ping();
        open();
    }
}
