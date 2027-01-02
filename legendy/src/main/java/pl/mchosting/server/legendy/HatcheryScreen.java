package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.MenuArt.Align;

/** Wylęgarnia: the five eggs of one region and the rainbow egg, each on a painted card; a click opens the egg window. */
final class HatcheryScreen extends MenuScreen {
    /** First slot of the upper row of every card; a card is three slots wide and two rows high. */
    static final int[] CARDS = {9, 12, 15, 27, 30};
    /** From a card's first slot to the one whose item is drawn large over the card's left two thirds. */
    static final int ART = 10;

    static final int[] GO = {48, 49, 50};
    static final int RAINBOW = 33, SIGIL = 8;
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
        for (int i = 0; i < CARDS.length; i++) {
            int egg = region * HatcheryInfo.PER_REGION + i;
            var info = HatcheryInfo.of(egg, member.roster, member.satchel);
            int right = 7 + (CARDS[i] % 9 + 3) * 18 - 4;
            int[] lines = i < 3 ? MenuArt.SMALL_CARD_TOP : MenuArt.SMALL_CARD_BOTTOM;
            title.small(String.valueOf(egg + 1), lines[0], right, Align.RIGHT, info.unlocked() ? "#F1F5FF" : "#9AA8C4");
            int found = member.roster.found(egg);
            title.small(
                    found + "/" + Atlas.RESULTS,
                    lines[1],
                    right,
                    Align.RIGHT,
                    found == Atlas.RESULTS ? "#64E99B" : info.unlocked() ? "#F6C453" : "#9AA8C4");
            // The price: green when one egg can be opened now, red when crystals are missing, grey while locked.
            title.small(
                    String.valueOf(info.cost()),
                    lines[2],
                    right,
                    Align.RIGHT,
                    !info.unlocked() ? "#9AA8C4" : info.missing() > 0 ? "#FF6464" : "#64E99B");
        }
        // The region alone: with "Wylęgarnia • " before it, most of them ran past the frame.
        title.label(LegendStyle.text("<#F1F5FF>" + Atlas.REGIONS[region]), 40);
        return title.build(player, "<dark_gray>Wylęgarnia • " + Atlas.REGIONS[region]);
    }

    @Override
    void fill() {
        Roster r = member.roster;
        for (int i = 0; i < CARDS.length; i++) {
            int egg = region * HatcheryInfo.PER_REGION + i;
            var info = HatcheryInfo.of(egg, member.roster, member.satchel);
            int owned = r.found(egg), all = Atlas.RESULTS, star = Atlas.star(egg);
            var item = item(info.unlocked() ? Material.TURTLE_EGG : Material.GRAY_DYE)
                    .name((info.unlocked() ? GOLD : MUTED) + Atlas.egg(egg))
                    .line("Cena: " + TURQUOISE + "◆ " + info.cost())
                    .line("Odkryte postacie: " + TEXT + owned + "/" + all + (owned == all ? SUCCESS + " ✓" : ""))
                    .line(GOLD + "★ " + Roster.NAMES[star] + MUTED + " • tylko tutaj");
            if (info.unlocked()) {
                if (info.free() > 0) item.line(SUCCESS + "Masz za darmo: " + UltimateEgg.eggs(info.free()));
                if (info.missing() > 0) item.line(WARNING + HatcheryInfo.missing(info.missing()));
                item.action("LPM", "szanse i wyklucie");
            } else item.line(ERROR + "🔒 " + info.requirement()).action("LPM", "zobacz szanse");
            // A locked egg is shown as well, so that everybody sees what the next dungeons open; its numbers are grey.
            item.model(new NamespacedKey(
                    "mchosting",
                    player.hasResourcePack() ? "legendy/big/egg" + Atlas.look(egg) : "legendy/egg" + Atlas.look(egg)));
            large(rect(CARDS[i], CARDS[i] + 11), CARDS[i] + ART, item, () -> menus.egg(member, egg, false));
        }
        large(
                rect(RAINBOW, RAINBOW + 11),
                RAINBOW + ART,
                RainbowScreen.button(member)
                        .model(player.hasResourcePack() ? RainbowScreen.LARGE_EGG : RainbowScreen.EGG_MODEL)
                        .action("LPM", "otwórz okno tego jajka"),
                () -> menus.rainbow(member));
        put(
                SIGIL,
                sigil(player, region)
                        .name(GOLD + Atlas.REGIONS[region])
                        .line("Region " + (region + 1) + " z " + Atlas.REGIONS.length)
                        .line("Jajka " + (region * HatcheryInfo.PER_REGION + 1) + "–"
                                + (region + 1) * HatcheryInfo.PER_REGION)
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

    private void turn(int step) {
        region = Math.clamp(region + step, 0, 9);
        ping();
        open();
    }
}
