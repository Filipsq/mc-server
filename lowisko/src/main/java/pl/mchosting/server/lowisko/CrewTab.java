package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** The crew of a player: its people in the rows below, and above them what the page is about. */
abstract class CrewTab extends TabWindow {

    /** People on one page, and those side by side. */
    private static final int SHOWN = 6;

    private static final int COLUMNS = 2;

    /** Slots of one of them, and from one to the next. */
    private static final int WIDE = 4;

    private static final int BESIDE = 5;

    private static final int[] TOPS = {138, 156, 174};

    /** The slot between them that turns the page. */
    private static final int TURN = BELOW + 13;

    final Crew crew;

    /** Those of the crew who play right now. */
    final Set<UUID> playing;

    final int page;
    private final int pages;
    private final List<Map.Entry<UUID, Crew.Member>> people;

    CrewTab(LowiskoPlugin game, Player player, Journal journal, Crew crew, Set<UUID> playing, int page) {
        super(game, player, journal, Tab.ZALOGA);
        this.crew = crew;
        this.playing = playing;
        List<Map.Entry<UUID, Crew.Member>> all = Roster.shown(crew, playing);
        this.pages = Math.ceilDiv(all.size(), SHOWN);
        this.page = page % pages;
        this.people = all.subList(this.page * SHOWN, Math.min(all.size(), (this.page + 1) * SHOWN));
    }

    /** What is written on the plate beside the niche. */
    abstract void plate(WindowArt art);

    /** The line above the people. */
    abstract void note(WindowArt art);

    /** What lies in the niche. */
    abstract void niche();

    abstract List<Button> buttons();

    /** Whether this is the one the page is about. */
    abstract boolean chosen(UUID one);

    /** The same page with other people below. */
    abstract CrewTab turn(int to);

    /** Somebody was clicked. */
    private void choose(UUID one) {
        sound(Sound.UI_BUTTON_CLICK, 1.2f);
        if (chosen(one)) {
            new CrewWindow(game, player, journal, crew, playing, page, false).follow(this);
        } else {
            MateWindow.of(game, player, journal, one, page).follow(this);
        }
    }

    @Override
    final void page(WindowArt art) {
        art.picture("nisza", 35, 7).picture("opis", 35, 63);
        plate(art);
        buttons().forEach(button -> button.paint(art));
        art.picture("notatka", 128, 7);
        note(art);
        for (int i = 0; i < people.size(); i++) {
            UUID id = people.get(i).getKey();
            Crew.Member one = people.get(i).getValue();
            boolean here = playing.contains(id);
            int top = TOPS[i / COLUMNS];
            double x = 7.25 + i % COLUMNS * BESIDE * 18;
            art.picture("czlowiek_" + (chosen(id) ? "wybrana" : here ? "tak" : "nie"), top, x);
            art.text(
                    WindowArt.Size.S,
                    top + 2,
                    x + 18.5,
                    WindowArt.cut(WindowArt.Size.S, one.nick(), 50),
                    here || chosen(id) ? WindowArt.WHITE : WindowArt.SOFT);
            art.picture(here ? "stan_tak" : "stan_nie", top + 11, x + 18.5);
            art.picture("rola_" + one.rank().id(), top + 11, x + 25);
        }
        if (pages > 1) {
            art.picture("w_prawo", 158, 81.5);
        }
    }

    @Override
    final void things() {
        niche();
        buttons().forEach(button -> button.put(this));
        for (int i = 0; i < people.size(); i++) {
            UUID id = people.get(i).getKey();
            Crew.Member one = people.get(i).getValue();
            ItemStack head = head(game.crews().face(id, one.nick()), one.nick(), lore(id, one));
            int first = BELOW + i / COLUMNS * 9 + i % COLUMNS * BESIDE;
            put(first, head, () -> choose(id));
            for (int slot = first + 1; slot < first + WIDE && pictures; slot++) {
                put(slot, blank(head), () -> choose(id));
            }
        }
        if (pages > 1) {
            put(
                    TURN,
                    icon(
                            "gui/blank",
                            Material.ARROW,
                            "<#8fe9ff><b>Następne osoby",
                            "<gray>" + (page + 1) + " z " + pages),
                    () -> {
                        sound(Sound.UI_BUTTON_CLICK, 1.2f);
                        turn(page + 1).follow(this);
                    });
        }
    }

    private List<Component> lore(UUID id, Crew.Member one) {
        List<String> lore = new ArrayList<>();
        lore.add("<white>" + one.rank().label + (playing.contains(id) ? ", <#8df07e>teraz w grze" : ""));
        if (!playing.contains(id)) {
            lore.add("<gray>Ostatnio w grze: <white>" + ago(Crews.seconds() - one.seen()));
        }
        lore.add("<gray>Punkty dla załogi: <white>" + Market.number(one.points()));
        lore.add("<gray>Do Skarbca: <#ffc93c>" + Words.shells(one.given()));
        lore.add("<#6beb6b>" + (chosen(id) ? "Kliknij, żeby wrócić" : "Kliknij, żeby wybrać"));
        return lore.stream().map(Texts::item).toList();
    }

    /** "5 godz. temu", "3 dni temu". */
    static String ago(long seconds) {
        long hours = seconds / 3600;
        if (hours < 1) {
            return "przed chwilą";
        }
        long days = hours / 24;
        return days < 1 ? hours + " godz. temu" : days + " " + Words.form(days, "dzień", "dni", "dni") + " temu";
    }
}
