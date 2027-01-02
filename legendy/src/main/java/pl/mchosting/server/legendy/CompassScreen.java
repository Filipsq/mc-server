package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import pl.mchosting.server.legendy.Colosseum.Stand;
import pl.mchosting.server.legendy.Expedition.Member;

/**
 * The compass: a painted plan of the Colosseum; a click on a station sends the player there. The hatchery is long,
 * so it first asks where to go: the last egg, the current region or any region ({@link HatcheryTravelScreen}).
 */
final class CompassScreen extends MenuScreen {
    // Slots of the stations on the painted plan (legendy_gui_menu.py: COMPASS_STATIONS): every sign is three slots
    // wide.
    static final int[] HATCHERY = rect(11, 15), ARMORY = rect(18, 20), COMPANIONS = rect(24, 26), CENTER = {22, 31};
    static final int[] GUILD = rect(27, 29), CHALLENGES = rect(33, 35), SPAWN = rect(39, 41), ARMOR = rect(42, 44);
    static final int[] ALCHEMIST = rect(36, 38), RANKING = rect(46, 48), MAP = rect(50, 52);

    CompassScreen(Menus menus, Member member) {
        super(menus, member);
    }

    static String name(Stand stand) {
        return switch (stand) {
            case SPAWN -> "Wejście";
            case CENTER -> "Plac z kompasem";
            case HATCHERY -> "Wylęgarnia";
            case ARMORY -> "Broń";
            case ARMOR -> "Zbroja";
            case ALCHEMIST -> "Alchemik";
            case COMPANIONS -> "Pomocnicy";
            case GUILD -> "Gildia";
            case CHALLENGES -> "Próby Mistrzów";
            case RANKING -> "Ranking";
        };
    }

    private static String about(Stand stand) {
        return switch (stand) {
            case SPAWN -> "Brama Koloseum, miejsce startu.";
            case CENTER -> "Środek placu, miejsce spotkań.";
            case HATCHERY -> "Pięćdziesiąt jajek w dziesięciu regionach.";
            case ARMORY -> "Kuźnia: broń, ulepszanie i trening.";
            case ARMOR -> "Zbrojmistrz: zbroje, a także zdejmowanie rzeczy ze sklepu.";
            case ALCHEMIST -> "Mikstury, talizmany i jajka bez kryształów.";
            case COMPANIONS -> "Druid: kolekcja i drużyna pomocników.";
            case GUILD -> "Sala gildii: skarbiec i drzewko.";
            case CHALLENGES -> "Próby Mistrzów po 50. lochu.";
            case RANKING -> "Sala rekordów i trofea.";
        };
    }

    private static Material icon(Stand stand) {
        return switch (stand) {
            case SPAWN -> Material.OAK_DOOR;
            case CENTER -> Material.COMPASS;
            case HATCHERY -> Material.TURTLE_EGG;
            case ARMORY -> Material.ANVIL;
            case ARMOR -> Material.IRON_CHESTPLATE;
            case ALCHEMIST -> Material.BREWING_STAND;
            case COMPANIONS -> Material.BOOK;
            case GUILD -> Material.WHITE_BANNER;
            case CHALLENGES -> Material.NETHER_STAR;
            case RANKING -> Material.GOLDEN_HELMET;
        };
    }

    @Override
    Component title() {
        return new MenuArt.Title(MenuArt.COMPASS).build(player, "<dark_gray>Kompas Koloseum");
    }

    @Override
    void fill() {
        var hatchery =
                item(icon(Stand.HATCHERY)).name(GOLD + name(Stand.HATCHERY)).line(about(Stand.HATCHERY));
        int last = Hatchery.last(member);
        if (last >= 0) hatchery.line("Ostatnie jajko: " + TEXT + Atlas.egg(last));
        hatchery.action("LPM", "wybierz: ostatnie jajko, Twój region albo inny region");
        area(HATCHERY, hatchery.hidden(player).build(), () -> new HatcheryTravelScreen(menus, member).open());
        station(ARMORY, Stand.ARMORY);
        station(ARMOR, Stand.ARMOR);
        station(ALCHEMIST, Stand.ALCHEMIST);
        station(COMPANIONS, Stand.COMPANIONS);
        station(CENTER, Stand.CENTER);
        station(GUILD, Stand.GUILD);
        station(CHALLENGES, Stand.CHALLENGES);
        station(SPAWN, Stand.SPAWN);
        station(RANKING, Stand.RANKING);
        area(
                MAP,
                item(Material.FILLED_MAP)
                        .name(GOLD + "Mapa lochów")
                        .line("Lochy wybierasz na mapie, bez chodzenia.")
                        .action("LPM", "otwórz mapę lochów")
                        .hidden(player)
                        .build(),
                () -> menus.map(member));
        back("menu Legend", () -> menus.home(member));
        close();
    }

    /**
     * A station on the plan. Where the station is a menu (weapons, companions, eggs, guild, trials), a left click opens
     * that menu right here and a right click travels there (Fiq 2026-12-20: manage the gear without running to the
     * NPC, and keep managing apart from teleporting).
     */
    private void station(int[] slots, Stand stand) {
        Runnable manage = switch (stand) {
            case ARMORY -> () -> menus.weapons(member);
            case ARMOR -> () -> menus.armor(member);
            case ALCHEMIST -> () -> menus.alchemist(member);
            case COMPANIONS -> () -> menus.companions(member);
            case HATCHERY -> () -> menus.hatchery(member);
            case GUILD -> () -> menus.guild(member);
            case CHALLENGES -> () -> menus.trials(member);
            default -> null;
        };
        var item = item(icon(stand)).name(GOLD + name(stand)).line(about(stand));
        if (manage != null) item.action("LPM", "otwórz tutaj, bez chodzenia").action("PPM", "przenieś się tam");
        else item.action("LPM", "przenieś się tutaj");
        area(slots, item.hidden(player).build(), click -> {
            if (manage != null && !click.right()) manage.run();
            else menus.travel(member, stand);
        });
    }
}
