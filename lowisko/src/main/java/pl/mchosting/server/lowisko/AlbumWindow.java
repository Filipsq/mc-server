package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** The album: a page for the fish of every island, one for the big fish and one for the places that were found. */
final class AlbumWindow extends Window {

    private static final int FIRST = 9;

    /** Fish in a row; the last place of every row shows a reward. */
    private static final int ACROSS = 8;

    private static final int TABS = 36;
    private static final int GIANTS = Island.values().length;
    private static final int PLACES = GIANTS + 1;

    private static final String[] SIGNS = {"latarnia", "koral", "snieg", "ogien", "burza", "wielka", "miejsca"};

    private static final Map<Isle.Mark, Material> MARKS = Map.of(
            Isle.Mark.WRAK, Material.OAK_BOAT,
            Isle.Mark.SKALA, Material.POINTED_DRIPSTONE,
            Isle.Mark.LATARNIA, Material.LANTERN,
            Isle.Mark.SKARB, Material.CHEST,
            Isle.Mark.RUINY, Material.CHISELED_STONE_BRICKS,
            Isle.Mark.WIR, Material.HEART_OF_THE_SEA,
            Isle.Mark.WYSPA, Material.FILLED_MAP);

    private final int page;

    AlbumWindow(LowiskoPlugin game, Player player, Journal journal, int page) {
        super(game, player, journal);
        this.page = page;
    }

    /** The page of the waters the player is in. */
    static AlbumWindow here(LowiskoPlugin game, Player player, Journal journal) {
        Island island = Sea.zone(player.getX(), player.getZ());
        return new AlbumWindow(game, player, journal, island.ordinal());
    }

    @Override
    String name() {
        return "Album";
    }

    @Override
    String under() {
        return page == GIANTS ? "Wielkie ryby" : page == PLACES ? "Odkryte miejsca" : island().label;
    }

    private Island island() {
        return Island.values()[page];
    }

    @Override
    void paint(WindowArt art) {
        if (page == GIANTS) {
            giants(art);
        } else if (page == PLACES) {
            places(art);
        } else {
            fish(art);
        }
        for (int i = 0; i < SIGNS.length; i++) {
            boolean known = i >= GIANTS || Voyage.knows(journal, Island.values()[i]);
            art.picture(i == page ? "wybrana" : "karta", 89, 7.25 + i * 18);
            art.picture((known ? "znak_" : "szary_") + SIGNS[i], 91, 9 + i * 18);
        }
        art.picture("pol_niebieski", 107, 115);
        art.middle(WindowArt.Size.M, 113, 141.5, "Wędki", WindowArt.WHITE);
        art.picture("maly", 107, 43).picture("w_lewo", 109, 45.25);
        art.picture("maly", 107, 79).picture("w_prawo", 109, 81.25);
        art.middle(WindowArt.Size.M, 113, 70, (page + 1) + "/" + SIGNS.length, WindowArt.WHITE);
    }

    private void fish(WindowArt art) {
        List<Species> all = Species.of(island());
        Map<String, Integer> caught = journal.album.page(island());
        for (int i = 0; i < ACROSS * 3; i++) {
            boolean known = i < all.size() && caught.containsKey(all.get(i).id());
            String card = known ? "karta_" + all.get(i).rarity.name().toLowerCase(java.util.Locale.ROOT) : "pusta";
            art.picture(card, 35 + i / ACROSS * 18, 7.25 + i % ACROSS * 18);
        }
        Set<PageReward> paid = journal.paid.getOrDefault(Page.of(island()), Set.of());
        for (PageReward reward : PageReward.values()) {
            int top = 35 + reward.ordinal() * 18;
            boolean done = paid.contains(reward);
            art.picture(done ? "karta_legendarna" : "karta", top, 151.25);
            art.middle(
                    WindowArt.Size.S,
                    top + (top < 70 ? 6 : 7),
                    160,
                    String.valueOf(reward.species),
                    done ? WindowArt.GOLD : WindowArt.SOFT);
        }
        int count = caught.size();
        progress(art, "Odkryte " + count + " z " + Island.SPECIES, count, Island.SPECIES, island().colour);
        PageReward next = null;
        for (PageReward reward : PageReward.values()) {
            next = next == null && !paid.contains(reward) ? reward : next;
        }
        if (all.isEmpty()) {
            art.text(WindowArt.Size.S, 166, 13, "Te ryby dopiero tu płyną.", WindowArt.SOFT);
        } else if (next == null) {
            art.text(WindowArt.Size.S, 166, 13, "Cała strona pełna! Tytuł: " + island().title, WindowArt.GREEN);
            boolean rainbow = journal.rods.contains(Rod.TECZOWA);
            art.text(
                    WindowArt.Size.S,
                    176,
                    13,
                    rainbow ? "Cały album: masz Wędkę Tęczową." : "Za cały album: Wędka Tęczowa.",
                    WindowArt.GOLD);
        } else {
            art.text(WindowArt.Size.S, 166, 13, "Za " + next.species + " gatunków:", WindowArt.SOFT);
            art.text(WindowArt.Size.S, 176, 13, gift(next), WindowArt.GOLD);
        }
    }

    private String gift(PageReward reward) {
        return switch (reward) {
            case PIETNASCIE, DZIEWIETNASCIE -> Words.shells(reward.shells(island()));
            case SZCZESCIE -> "+" + reward.luck + "% szczęścia na zawsze";
            case KOMPLET -> "Tytuł: " + island().title;
        };
    }

    private void giants(WindowArt art) {
        Giant[] all = Giant.values();
        for (int i = 0; i < 27; i++) {
            boolean known = i < all.length && journal.giants.containsKey(all[i]);
            art.picture(
                    known ? "karta_legendarna" : i < all.length ? "karta" : "pusta",
                    35 + i / 9 * 18,
                    7.25 + i % 9 * 18);
        }
        progress(
                art,
                "Spotkane " + journal.giants.size() + " z " + all.length,
                journal.giants.size(),
                all.length,
                0x4FC4F5);
        if (journal.giants.isEmpty()) {
            art.text(WindowArt.Size.S, 166, 13, "Szukaj cienia pod wodą i zarzuć", WindowArt.SOFT);
            art.text(WindowArt.Size.S, 176, 13, "wędkę tuż przed wielką rybą.", WindowArt.SOFT);
            return;
        }
        art.text(
                WindowArt.Size.S,
                166,
                13,
                journal.rods.contains(Rod.TYTANA)
                        ? "Masz Wędkę Tytana!"
                        : "Za " + Giants.KINDS + " rodzajów: Wędka Tytana.",
                WindowArt.GOLD);
        art.text(
                WindowArt.Size.S,
                176,
                13,
                journal.rods.contains(Rod.LEWIATANA)
                        ? "Masz Wędkę Lewiatana!"
                        : "Łuski Lewiatana: " + journal.scales + " z " + Giants.SCALES + " na jego wędkę.",
                WindowArt.GOLD);
    }

    private void places(WindowArt art) {
        List<Isle.Sight> all = Sea.sights();
        int found = 0;
        for (int i = 0; i < 27; i++) {
            boolean known = i < all.size() && journal.sights.contains(all.get(i).id());
            found += known ? 1 : 0;
            art.picture(
                    known ? "karta_legendarna" : i < all.size() ? "karta" : "pusta",
                    35 + i / 9 * 18,
                    7.25 + i % 9 * 18);
        }
        progress(art, "Mapa odkryta w " + Voyage.percent(journal) + "%", Voyage.percent(journal), 100, 0x5CDBD5);
        art.text(
                WindowArt.Size.S,
                166,
                13,
                found + " z " + all.size()
                        + (journal.boats.contains(Boat.WIDMO) ? "" : ". Za wszystkie: " + Boat.WIDMO.label),
                WindowArt.WHITE);
        if (journal.charted < Voyage.Quarter.values().length) {
            Voyage.Quarter next = Voyage.Quarter.values()[journal.charted];
            art.text(
                    WindowArt.Size.S,
                    176,
                    13,
                    "Za " + next.percent + "% mapy: " + Words.shells(next.shells),
                    WindowArt.GOLD);
        }
    }

    private static void progress(WindowArt art, String words, int done, int all, int colour) {
        art.picture("notatka", 128, 7);
        art.text(WindowArt.Size.M, 133, 13, words, WindowArt.WHITE);
        art.picture("tor_strony", 146, 13);
        art.bar("strona", 147, 14, Math.min(148, 148 * done / Math.max(1, all)), colour);
    }

    @Override
    void fill() {
        if (page == GIANTS) {
            giants();
        } else if (page == PLACES) {
            places();
        } else {
            fish();
        }
        for (int i = 0; i < SIGNS.length; i++) {
            int to = i;
            String label = i == GIANTS ? "Wielkie ryby" : i == PLACES ? "Odkryte miejsca" : Island.values()[i].label;
            put(TABS + i, icon("gui/blank", Material.PAPER, "<white><b>" + label), () -> turn(to));
        }
        int pages = SIGNS.length;
        button(
                47,
                47,
                Material.ARROW,
                "<white><b>Poprzednia strona",
                List.of(),
                () -> turn((page + pages - 1) % pages));
        button(49, 49, Material.ARROW, "<white><b>Następna strona", List.of(), () -> turn((page + 1) % pages));
        button(51, 53, Material.FISHING_ROD, "<#8fe9ff><b>Moje wędki", List.of("<gray>Wybierz wędkę do ręki."), () -> {
            sound(Sound.UI_BUTTON_CLICK, 1);
            new RodWindow(game, player, journal, null, null, this).open();
        });
    }

    private void turn(int to) {
        sound(Sound.ITEM_BOOK_PAGE_TURN, 1.1f);
        new AlbumWindow(game, player, journal, to).open();
    }

    private void fish() {
        List<Species> all = Species.of(island());
        Map<String, Integer> caught = journal.album.page(island());
        for (int i = 0; i < Math.min(all.size(), ACROSS * 3); i++) {
            Species species = all.get(i);
            Integer best = caught.get(species.id());
            String colour = String.format("<#%06x>", species.rarity.colour);
            List<String> lore = best == null
                    ? List.of(colour + species.rarity.label + " ryba", "<gray>Jeszcze nieodkryta.")
                    : List.of(
                            colour + species.rarity.label + " ryba",
                            "<gray>Rekord: <white>" + Fish.weight(best / 1000.0),
                            "<gray>Waży do <white>" + Fish.weight(species.heaviest));
            put(
                    FIRST + i / ACROSS * 9 + i % ACROSS,
                    icon(
                            "lowisko/" + (best == null ? "cien_" : "ikona_") + species.id(),
                            best == null ? Material.GRAY_DYE : Material.COD,
                            best == null ? "<gray><b>???" : colour + "<b>" + species.label,
                            lore),
                    null);
        }
        Set<PageReward> paid = journal.paid.getOrDefault(Page.of(island()), Set.of());
        for (PageReward reward : PageReward.values()) {
            List<String> lore = new ArrayList<>();
            lore.add("<white>" + gift(reward));
            lore.add(paid.contains(reward) ? "<#6beb6b>✔ Odebrane" : "<gray>Przychodzi sama, gdy uzbierasz.");
            put(
                    FIRST + reward.ordinal() * 9 + ACROSS,
                    icon(
                            "gui/blank",
                            Material.SUNFLOWER,
                            "<#ffc93c><b>Nagroda za " + reward.species + " gatunków",
                            lore),
                    null);
        }
    }

    private void giants() {
        for (Giant giant : Giant.values()) {
            Integer best = journal.giants.get(giant);
            String where = giant.island == null ? "otwarte morze" : giant.island.label;
            put(
                    FIRST + giant.ordinal(),
                    icon(
                            "lowisko/" + (best == null ? "cien_wielka_" : "ikona_wielka_") + giant.id(),
                            best == null ? Material.GRAY_DYE : Material.TROPICAL_FISH,
                            best == null ? "<gray><b>???" : "<#ffc93c><b>" + giant.label,
                            best == null
                                    ? List.of(
                                            "<gray>Pływa tu: <white>" + where,
                                            "<gray>Za pierwsze zdjęcie: <#ffc93c>" + Words.shells(giant.pays(journal)))
                                    : List.of(
                                            "<gray>Rekord: <white>" + Photo.weight(best),
                                            "<gray>Pływa tu: <white>" + where,
                                            "<gray>Za następne zdjęcie: <#ffc93c>"
                                                    + Words.shells(giant.pays(journal)))),
                    null);
        }
    }

    private void places() {
        List<Isle.Sight> all = Sea.sights();
        for (int i = 0; i < Math.min(27, all.size()); i++) {
            Isle.Sight sight = all.get(i);
            boolean known = journal.sights.contains(sight.id());
            put(
                    FIRST + i,
                    icon(
                            known
                                    ? "lowisko/znak_" + sight.mark().name().toLowerCase(java.util.Locale.ROOT)
                                    : "lowisko/znak_nieznany",
                            known ? MARKS.get(sight.mark()) : Material.GRAY_DYE,
                            known ? "<#ffe04a><b>" + sight.label() : "<gray><b>???",
                            known
                                    ? List.of("<#6beb6b>✔ Odkryte")
                                    : List.of("<gray>Wody: <white>" + Sea.zone(sight.x(), sight.z()).label)),
                    null);
        }
    }
}
