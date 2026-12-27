package pl.mchosting.server.lowisko;

import java.util.List;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** The ten fastest players of a track. */
final class RaceTableWindow extends Window {

    /** The heights of the lines: the first ones on the board, the last ones on the plate below. */
    private static final int[] LINES = {41, 50, 59, 69, 78, 87, 96, 146, 156, 166};

    private final Track track;

    RaceTableWindow(LowiskoPlugin game, Player player, Journal journal, Track track) {
        super(game, player, journal);
        this.track = track;
    }

    @Override
    String name() {
        return "Najszybsi";
    }

    @Override
    String under() {
        return track.label;
    }

    @Override
    Window back() {
        return new RaceWindow(game, player, journal, track);
    }

    @Override
    void paint(WindowArt art) {
        art.picture("tablica", 35, 7).picture("notatka", 128, 7);
        art.text(WindowArt.Size.M, 133, 13, "Pierwsza dziesiątka", WindowArt.GOLD);
        List<RaceRecords.Entry> table = game.races().records().of(track);
        for (int i = 0; i < table.size(); i++) {
            RaceWindow.line(art, LINES[i], i + 1, table.get(i), player);
        }
        if (table.isEmpty()) {
            art.text(WindowArt.Size.S, LINES[0], 13, "Pusto! Pierwsze miejsce czeka na Ciebie.", WindowArt.WHITE);
        }
        art.text(
                WindowArt.Size.S,
                176,
                13,
                journal.races
                        .best(track)
                        .map(best -> "Twój rekord: " + RaceRun.clock(best.time()))
                        .orElse("Nie masz tu jeszcze swojego czasu."),
                WindowArt.SOFT);
    }

    /** Without the pictures the names are things in the slots. */
    @Override
    void fill() {
        if (pictures) {
            return;
        }
        List<RaceRecords.Entry> table = game.races().records().of(track);
        for (int i = 0; i < table.size(); i++) {
            RaceRecords.Entry entry = table.get(i);
            int place = i + 1;
            ItemStack line = icon("gui/blank", Material.PAPER, "", "<#ffc93c>" + RaceRun.clock(entry.time()));
            line.editMeta(meta -> meta.customName(
                    Texts.text("<white>" + place + ". <imie>", Placeholder.unparsed("imie", entry.name()))));
            put(8 + place, line, null);
        }
    }
}
