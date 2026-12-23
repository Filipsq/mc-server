package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import pl.mchosting.server.legendy.Expedition.Member;

/**
 * "Wylęgarnia" of the compass: back to the egg the player looked at last, to the region of the newest unlocked eggs,
 * to any of the ten regions, or to the altar of the rainbow egg. Every jump lands in the alley in front of the display,
 * eyes on the egg or the region, and the target egg is outlined for a moment. Nothing here moves the player without a
 * click.
 */
final class HatcheryTravelScreen extends MenuScreen {
    static final int[] LAST = {10, 11, 12}, CURRENT = {14, 15, 16}, LIST = {46, 47, 48}, RAINBOW = {50, 51, 52};
    /** One slot per region, west to east as in the hatchery: five in a row, two rows. */
    static final int[] REGIONS = {29, 30, 31, 32, 33, 38, 39, 40, 41, 42};

    HatcheryTravelScreen(Menus menus, Member member) {
        super(menus, member);
    }

    @Override
    Component title() {
        return new MenuArt.Title(MenuArt.HATCH_TRAVEL).build(player, "<dark_gray>Kompas • Wylęgarnia");
    }

    @Override
    void fill() {
        Roster r = member.roster;
        int last = Hatchery.last(member);
        if (last >= 0) {
            var info = HatcheryInfo.of(last, r.gems, r.unlocked);
            var item = item(Material.TURTLE_EGG)
                    .name(GOLD + "Wróć do ostatniego jajka")
                    .line(TEXT + Atlas.egg(last));
            for (String line : HatcheryInfo.lines(info, null)
                    .subList(2, HatcheryInfo.lines(info, null).size())) item.line(line);
            item.action("LPM", "stań przed tym jajkiem");
            if (player.hasResourcePack()) item.model(new NamespacedKey("mchosting", "legendy/egg" + last));
            large(LAST, LAST[1], item, () -> menus.travel(member, HatcheryLayout.stand(last), Atlas.egg(last), last));
        } else
            large(
                    LAST,
                    LAST[1],
                    item(Material.GRAY_DYE)
                            .name(MUTED + "Wróć do ostatniego jajka")
                            .line("Nie oglądałeś jeszcze żadnego jajka.")
                            .line("Kliknij jajko w Wylęgarni, a zapamiętam je tutaj.")
                            .model(player, "menu", "egg_locked"),
                    (Runnable) null);
        int current = HatcheryInfo.currentRegion(r.unlocked), newest = HatcheryInfo.newest(r.unlocked);
        large(
                CURRENT,
                CURRENT[1],
                HatcheryScreen.sigil(player, current)
                        .name(GOLD + "Mój aktualny region")
                        .line(TEXT + Atlas.REGIONS[current])
                        .line("Tu stoją Twoje najnowsze jajka:")
                        .line(TEXT + Atlas.egg(newest) + MUTED + " i następne.")
                        .action("LPM", "przenieś się do tego regionu"),
                () -> menus.travel(
                        member,
                        HatcheryLayout.stand(HatcheryLayout.middle(current)),
                        "Wylęgarnia • " + Atlas.REGIONS[current],
                        newest));
        for (int region = 0; region < REGIONS.length && region < Atlas.REGIONS.length; region++) {
            int at = region;
            int open = 0;
            for (int egg = region * HatcheryInfo.PER_REGION; egg < (region + 1) * HatcheryInfo.PER_REGION; egg++)
                if (egg / 2 <= r.unlocked) open++;
            var item = HatcheryScreen.sigil(player, region)
                    .name(GOLD + Atlas.REGIONS[region])
                    .line("Region " + (region + 1) + " z " + Atlas.REGIONS.length)
                    .line(
                            open == 0
                                    ? ERROR + "🔒 Żadne jajko nie jest jeszcze odblokowane"
                                    : SUCCESS + "✓ Odblokowane jajka: " + TEXT + open + "/" + HatcheryInfo.PER_REGION)
                    .action("LPM", "przenieś się przed jajka tego regionu")
                    .glow(region == current);
            put(
                    REGIONS[region],
                    item.build(),
                    () -> menus.travel(
                            member,
                            HatcheryLayout.stand(HatcheryLayout.middle(at)),
                            "Wylęgarnia • " + Atlas.REGIONS[at],
                            -1));
        }
        area(
                LIST,
                item(Material.BOOK)
                        .name(GOLD + "Lista jajek")
                        .line("Wszystkie jajka regionu w jednym oknie,")
                        .line("bez chodzenia po Wylęgarni.")
                        .action("LPM", "otwórz listę jajek")
                        .hidden(player)
                        .build(),
                () -> menus.hatchery(member));
        largeArea(
                RAINBOW,
                RAINBOW[0],
                RainbowScreen.button(member)
                        .action("LPM", "stań przed tym jajkiem")
                        .action("PPM", "otwórz jego okno"),
                click -> {
                    if (click.right()) menus.rainbow(member);
                    else menus.travel(member, Colosseum.RAINBOW_LANDING, UltimateEgg.NAME, -1);
                });
        back("kompas", () -> menus.compass(member));
        close();
    }
}
