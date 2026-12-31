package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** The page of the album with the big fish and, in its last row, the oldest and rarest ones. */
final class GiantsWindow extends AlbumWindow {

    /** Cards above the last row. */
    private static final int OLD = 18;

    GiantsWindow(LowiskoPlugin game, Player player, Journal journal) {
        super(game, player, journal, GIANTS);
    }

    @Override
    void page(WindowArt art) {
        Giant[] all = Giant.values();
        List<Boolean> found = new ArrayList<>(
                Arrays.stream(all).map(journal.giants::containsKey).toList());
        while (found.size() < OLD) {
            found.add(null);
        }
        List<Boolean> old = Species.of(Page.PRADAWNE).stream()
                .map(species -> !journal.album.versions(species).isEmpty())
                .toList();
        found.addAll(old);
        cards(art, found);
        int met = journal.giants.size();
        progress(art, "Spotkane " + met + " z " + all.length, met, all.length, 0x4FC4F5);
        long caught = old.stream().filter(known -> known).count();
        art.text(WindowArt.Size.S, 176, 13, ancient(caught, old.size()), Rarity.PRADAWNA.colour);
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

    static String ancient(long caught, int all) {
        return "Pradawne ryby na dole: " + caught + " z " + all + ".";
    }

    @Override
    void things() {
        int mine = Might.of(journal);
        for (Giant giant : Giant.values()) {
            Integer best = journal.giants.get(giant);
            String where = "<gray>Pływa tu: <white>" + (giant.island == null ? "otwarte morze" : giant.island.label);
            String pays = Words.shells(giant.pays(journal));
            String might = "<gray>Siła: <white>" + giant.needs + "</white>, a Ty masz "
                    + Might.odds(giant.needs, mine).coloured(mine);
            put(
                    FIRST + giant.ordinal(),
                    icon(
                            "lowisko/" + (best == null ? "cien_wielka_" : "ikona_wielka_") + giant.id(),
                            best == null ? Material.GRAY_DYE : Material.TROPICAL_FISH,
                            best == null ? "<gray><b>???" : "<#ffc93c><b>" + giant.label,
                            best == null
                                    ? List.of(where, might, "<gray>Za pierwsze zdjęcie: <#ffc93c>" + pays)
                                    : List.of(
                                            "<gray>Rekord: <white>" + Photo.weight(best),
                                            where,
                                            might,
                                            "<gray>Za następne zdjęcie: <#ffc93c>" + pays)),
                    null);
        }
        List<Species> old = Species.of(Page.PRADAWNE);
        for (int i = 0; i < old.size(); i++) {
            put(FIRST + OLD + i, old(old.get(i)), null);
        }
    }

    private ItemStack old(Species species) {
        boolean known = !journal.album.versions(species).isEmpty();
        List<String> lore = new ArrayList<>();
        lore.add(String.format("<#%06x>%s ryba", species.rarity.colour, species.rarity.label));
        lore.add("<gray>Żyje tu: <white>" + (species.island == null ? "każde wody" : species.island.label));
        if (known) {
            double best = journal.album.page(Page.PRADAWNE).get(species.id()) / 1000.0;
            lore.add("<gray>Rekord: <white>" + Fish.weight(best) + ", " + Weight.of(species, best).label);
        } else {
            lore.add("<gray>Bierze średnio raz na <white>" + Market.number(Rarity.ALL / species.rarity.chance)
                    + "<gray> ryb.");
        }
        return icon(
                known ? Version.ZWYKLA.icon(species, false) : "lowisko/cien_" + species.id(),
                known ? Material.TROPICAL_FISH : Material.GRAY_DYE,
                known ? String.format("<#%06x><b>%s", species.rarity.colour, species.label) : "<gray><b>???",
                lore);
    }
}
