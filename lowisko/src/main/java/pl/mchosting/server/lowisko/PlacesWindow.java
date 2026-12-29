package pl.mchosting.server.lowisko;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** The page of the album with the places a player can find out on the sea. */
final class PlacesWindow extends AlbumWindow {

    private static final Map<Isle.Mark, Material> MARKS = Map.of(
            Isle.Mark.WRAK, Material.OAK_BOAT,
            Isle.Mark.SKALA, Material.POINTED_DRIPSTONE,
            Isle.Mark.LATARNIA, Material.LANTERN,
            Isle.Mark.SKARB, Material.CHEST,
            Isle.Mark.RUINY, Material.CHISELED_STONE_BRICKS,
            Isle.Mark.WIR, Material.HEART_OF_THE_SEA,
            Isle.Mark.WYSPA, Material.FILLED_MAP);

    PlacesWindow(LowiskoPlugin game, Player player, Journal journal) {
        super(game, player, journal, PLACES);
    }

    private List<Boolean> found() {
        return Sea.sights().stream()
                .map(sight -> journal.sights.contains(sight.id()))
                .toList();
    }

    @Override
    void page(WindowArt art) {
        List<Boolean> found = found();
        cards(art, found);
        int percent = Voyage.percent(journal);
        progress(art, "Mapa odkryta w " + percent + "%", percent, 100, 0x5CDBD5);
        String words = "Miejsca: " + found.stream().filter(known -> known).count() + " z " + found.size()
                + (journal.boats.contains(Boat.WIDMO) ? "" : ". Za " + found.size() + ": " + Boat.WIDMO.label);
        art.text(WindowArt.Size.S, 156, 13, words, WindowArt.WHITE);
        if (journal.charted < Voyage.Quarter.values().length) {
            Voyage.Quarter next = Voyage.Quarter.values()[journal.charted];
            String gift = "Za " + next.percent + "% mapy: " + Words.shells(next.shells);
            art.text(WindowArt.Size.S, 166, 13, gift, WindowArt.GOLD);
        }
    }

    @Override
    void things() {
        List<Isle.Sight> all = Sea.sights();
        for (int i = 0; i < Math.min(27, all.size()); i++) {
            Isle.Sight sight = all.get(i);
            boolean known = journal.sights.contains(sight.id());
            String sign = known ? sight.mark().name().toLowerCase(Locale.ROOT) : "nieznany";
            put(
                    FIRST + i,
                    icon(
                            "lowisko/znak_" + sign,
                            known ? MARKS.get(sight.mark()) : Material.GRAY_DYE,
                            known ? "<#ffe04a><b>" + sight.label() : "<gray><b>???",
                            known
                                    ? "<#6beb6b>✔ Odkryte"
                                    : "<gray>Wody: <white>" + Sea.zone(sight.x(), sight.z()).label),
                    null);
        }
    }
}
