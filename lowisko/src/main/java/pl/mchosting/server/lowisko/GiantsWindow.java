package pl.mchosting.server.lowisko;

import java.util.Arrays;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** The page of the album with the big fish. */
final class GiantsWindow extends AlbumWindow {

    GiantsWindow(LowiskoPlugin game, Player player, Journal journal) {
        super(game, player, journal, GIANTS);
    }

    @Override
    void page(WindowArt art) {
        Giant[] all = Giant.values();
        cards(art, Arrays.stream(all).map(journal.giants::containsKey).toList());
        int met = journal.giants.size();
        progress(art, "Spotkane " + met + " z " + all.length, met, all.length, 0x4FC4F5);
        if (met == 0) {
            art.text(WindowArt.Size.S, 156, 13, "Szukaj cienia pod wodą i zarzuć", WindowArt.SOFT);
            art.text(WindowArt.Size.S, 166, 13, "wędkę tuż przed wielką rybą.", WindowArt.SOFT);
            return;
        }
        String titan = journal.rods.contains(Rod.TYTANA)
                ? "Masz Wędkę Tytana!"
                : "Za " + Giants.KINDS + " rodzajów: Wędka Tytana.";
        String leviathan = journal.rods.contains(Rod.LEWIATANA)
                ? "Masz Wędkę Lewiatana!"
                : "Łuski Lewiatana: " + journal.scales + " z " + Giants.SCALES + " na jego wędkę.";
        art.text(WindowArt.Size.S, 156, 13, titan, WindowArt.GOLD);
        art.text(WindowArt.Size.S, 166, 13, leviathan, WindowArt.GOLD);
    }

    @Override
    void things() {
        for (Giant giant : Giant.values()) {
            Integer best = journal.giants.get(giant);
            String where = "<gray>Pływa tu: <white>" + (giant.island == null ? "otwarte morze" : giant.island.label);
            String pays = Words.shells(giant.pays(journal));
            put(
                    FIRST + giant.ordinal(),
                    icon(
                            "lowisko/" + (best == null ? "cien_wielka_" : "ikona_wielka_") + giant.id(),
                            best == null ? Material.GRAY_DYE : Material.TROPICAL_FISH,
                            best == null ? "<gray><b>???" : "<#ffc93c><b>" + giant.label,
                            best == null
                                    ? List.of(where, "<gray>Za pierwsze zdjęcie: <#ffc93c>" + pays)
                                    : List.of(
                                            "<gray>Rekord: <white>" + Photo.weight(best),
                                            where,
                                            "<gray>Za następne zdjęcie: <#ffc93c>" + pays)),
                    null);
        }
    }
}
