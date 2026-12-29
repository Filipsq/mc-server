package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/**
 * The own page of a fish: its five versions as large pictures, the missing ones as shadows, and below them the record
 * and where it bites. The large pictures hang from one slot and reach over its neighbours, so every slot of such a field
 * says the same.
 */
final class SpeciesWindow extends Window {

    /** The slot that holds the picture of every version: the field around it is three slots wide. */
    private static final int[] SLOTS = {10, 13, 16, 40, 43};

    private static final int BEFORE = 46;

    /** The colours of the rows of {@link #notes}. */
    private static final int[] COLOURS = {WindowArt.WHITE, WindowArt.WHITE, WindowArt.SOFT, WindowArt.GOLD};

    private final Species species;
    private final List<Species> page;
    private final Set<Version> versions;

    SpeciesWindow(LowiskoPlugin game, Player player, Journal journal, Species species) {
        super(game, player, journal);
        this.species = species;
        this.page = Species.of(species.page());
        this.versions = journal.album.versions(species);
    }

    @Override
    String name() {
        return versions.isEmpty() ? "Nieznana ryba" : species.label;
    }

    @Override
    String under() {
        return species.rarity.label + " ryba";
    }

    @Override
    Window back() {
        return new PageWindow(game, player, journal, species.page());
    }

    @Override
    void paint(WindowArt art) {
        for (Version version : Version.values()) {
            field(art, version);
        }
        art.middle(
                WindowArt.Size.S, 96, 34, "Ryba " + (page.indexOf(species) + 1) + " z " + page.size(), WindowArt.SOFT);
        art.picture("maly", 107, 25).picture("w_lewo", 109, 27.25);
        art.picture("maly", 107, 43).picture("w_prawo", 109, 45.25);
        art.middle(
                WindowArt.Size.S,
                132,
                34,
                "Wersje " + versions.size() + " z " + Version.values().length,
                WindowArt.WHITE);
        art.picture("o_rybie", 143, 7);
        List<String> notes = notes(journal, species);
        for (int i = 0; i < notes.size(); i++) {
            art.text(WindowArt.Size.S, 146 + i * 10, 13, notes.get(i), COLOURS[i]);
        }
    }

    private void field(WindowArt art, Version version) {
        boolean has = versions.contains(version);
        int slot = SLOTS[version.ordinal()];
        boolean low = slot > 27;
        double x = 7 + (slot % 9 - 1) * 18;
        art.picture(has ? "cela_" + version.id() : "cela_brak", low ? 89 : 35, x);
        double wide = 8 + WindowArt.width(WindowArt.Size.S, version.label);
        double left = x + 26.75 - wide / 2;
        art.picture(has ? "klejnot" : "klejnot_brak", low ? 123 : 69, left, has ? version.colour : WindowArt.WHITE);
        art.text(WindowArt.Size.S, low ? 123 : 69, left + 8, version.label, has ? version.colour : WindowArt.SOFT);
        art.middle(WindowArt.Size.S, low ? 132 : 78, x + 26.75, worth(version), has ? WindowArt.WHITE : 0x7F9AAC);
    }

    static String worth(Version version) {
        return version == Version.ZWYKLA ? "zwykła cena" : version.worth() + " × cena";
    }

    /** Its record, where it bites, what is still to do, and a friendly line about a fish the player knows. */
    static List<String> notes(Journal journal, Species species) {
        Set<Version> versions = journal.album.versions(species);
        String record = "Jeszcze nie trafiła na Twoją wędkę.";
        if (!versions.isEmpty()) {
            double best = journal.album.page(species.page()).get(species.id()) / 1000.0;
            record = "Rekord: " + Fish.weight(best) + ", " + Weight.of(species, best).label;
        }
        String where = species.occasion != null
                ? "Bierze tylko podczas: " + species.occasion.label
                : species.island != null ? "Żyje tu: " + species.island.label : "Może wziąć w każdych wodach.";
        String next = versions.isEmpty()
                ? "Złów ją, żeby poznać jej nazwę."
                : versions.size() == Version.values().length
                        ? "Komplet! Masz ją w każdej wersji."
                        : journal.klaser.left(species) == 1
                                ? "Następna z morza to nowa wersja!"
                                : "Na morzu najdalej " + journal.klaser.left(species) + ". to nowa wersja.";
        return List.of(record, where, next, versions.isEmpty() ? KlaserWindow.total(journal) : Quips.line(species));
    }

    @Override
    void fill() {
        for (Version version : Version.values()) {
            boolean has = versions.contains(version);
            int slot = SLOTS[version.ordinal()];
            String name = String.format("<#%06x><b>%s", has ? version.colour : 0x9AA7B0, version.label);
            List<String> lore = lore(version, has);
            for (int row = 0; row < (slot > 27 ? 2 : 3); row++) {
                for (int side = -1; side <= 1; side++) {
                    int at = slot + row * 9 + side;
                    boolean picture = at == slot;
                    if (pictures || picture) {
                        put(at, icon(picture ? model(version, has) : "gui/blank", plain(has), name, lore), null);
                    }
                }
            }
        }
        turn(BEFORE, "Poprzednia ryba", -1);
        turn(BEFORE + 1, "Następna ryba", 1);
    }

    private static Material plain(boolean has) {
        return has ? Material.COD : Material.GRAY_DYE;
    }

    private String model(Version version, boolean has) {
        return has ? version.icon(species, true) : "lowisko/duzy_cien_" + species.id();
    }

    private static List<String> lore(Version version, boolean has) {
        List<String> lore = new ArrayList<>();
        lore.add(has ? "<#6beb6b>✔ Masz ją w klaserze" : "<gray>Jeszcze jej nie masz.");
        lore.add(
                version == Version.ZWYKLA
                        ? "<gray>Cena: <white>zwykła"
                        : "<gray>Cena: <white>" + version.worth() + " razy wyższa");
        if (version.mutation != null) {
            lore.add("<gray>Trafia się <white>jedna na " + version.mutation.oneIn + "</white> ryb.");
        }
        return lore;
    }

    private void turn(int slot, String label, int by) {
        Species to = page.get(Math.floorMod(page.indexOf(species) + by, page.size()));
        put(slot, icon("gui/blank", Material.ARROW, "<white><b>" + label), () -> {
            sound(Sound.ITEM_BOOK_PAGE_TURN, 1.1f);
            new SpeciesWindow(game, player, journal, to).open();
        });
    }
}
