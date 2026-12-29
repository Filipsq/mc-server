package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/**
 * A page of the album with fish. Every card carries the five gems of the versions, so that a look tells what is missing;
 * the last column counts them for the whole page, and a click opens the page of the fish itself.
 */
final class PageWindow extends AlbumWindow {

    /** Fish in a row; the last place of every row belongs to the panel with the versions. */
    private static final int ACROSS = 8;

    private static final int REWARDS = 46;

    /** Where the panel with the versions writes its lines, from the ordinary one down. */
    private static final int[] LINES = {41, 50, 59, 69, 78};

    /** A version nobody has on this page yet. */
    private static final int NONE = 0x6F8EA3;

    private final Page page;
    private final List<Species> all;
    private final Set<PageReward> paid;

    PageWindow(LowiskoPlugin game, Player player, Journal journal, Page page) {
        super(game, player, journal, page.ordinal());
        this.page = page;
        this.all = Species.of(page);
        this.paid = journal.paid.getOrDefault(page, Set.of());
    }

    /**
     * The place of a fish among the cards. The guests stand in groups of three, one for every {@link Occasion}: two groups
     * in the first row, two in the last, and their names in between.
     */
    static int place(Page page, int fish) {
        int group = fish / 3;
        return page.island != null ? fish : group / 2 * 2 * ACROSS + group % 2 * 4 + fish % 3;
    }

    @Override
    void page(WindowArt art) {
        if (page.island == null) {
            groups(art);
        } else {
            for (int i = all.size(); i < ACROSS * 3; i++) {
                art.picture("pusta", 35 + i / ACROSS * 18, 7.25 + i % ACROSS * 18);
            }
        }
        for (int i = 0; i < all.size(); i++) {
            Species species = all.get(i);
            Set<Version> versions = journal.album.versions(species);
            boolean known = !versions.isEmpty();
            int top = 35 + place(page, i) / ACROSS * 18;
            double x = 7.25 + place(page, i) % ACROSS * 18;
            art.picture(known ? "karta_" + species.rarity.name().toLowerCase(Locale.ROOT) : "pusta", top, x);
            if (known) {
                gems(art, versions, top + 13, x + .75);
            }
        }
        versions(art);
        rewards(art);
        int count = journal.album.species(page);
        progress(art, "Odkryte " + count + " z " + page.species, count, page.species, page.colour);
        for (PageReward reward : PageReward.values()) {
            // A mark on the bar for every reward: how far it is, one sees without counting.
            if (reward.species(page) < page.species) {
                art.bar("strona", 147, 13.5 + 148.0 * reward.species(page) / page.species, 1, 0xFFF0B0);
            }
        }
        String here = "Wersje tutaj: " + journal.album.count(page) + " z " + page.species * Version.values().length;
        art.text(WindowArt.Size.S, 176, 13, here, WindowArt.SOFT);
        art.right(WindowArt.Size.S, 176, 163, KlaserWindow.total(journal), WindowArt.SOFT);
        promise(art);
    }

    /** The names of the events around their guests. */
    private void groups(WindowArt art) {
        for (Occasion occasion : Occasion.values()) {
            boolean low = occasion.ordinal() > 1;
            double x = 7.25 + occasion.ordinal() % 2 * 72;
            art.picture("grupa", low ? 62 : 35, x, occasion.colour);
            art.text(WindowArt.Size.S, low ? 64 : 54, x + 3, occasion.label, occasion.colour);
            long found = Species.of(occasion).stream()
                    .filter(species -> !journal.album.versions(species).isEmpty())
                    .count();
            art.middle(WindowArt.Size.S, low ? 78 : 41, x + 62.5, found + " z 3", WindowArt.WHITE);
        }
    }

    private void versions(WindowArt art) {
        art.picture("licznik", 35, 151.25);
        for (Version version : Version.values()) {
            int top = LINES[version.ordinal()];
            int count = journal.album.count(page, version);
            art.picture("klejnot", top, 151.9, version.colour);
            art.middle(
                    WindowArt.Size.S,
                    top,
                    162.4,
                    String.valueOf(count),
                    count == page.species ? WindowArt.GOLD : count == 0 ? NONE : WindowArt.WHITE);
        }
    }

    private void rewards(WindowArt art) {
        Optional<PageReward> next = next();
        for (PageReward reward : PageReward.values()) {
            boolean done = paid.contains(reward);
            boolean now = next.filter(reward::equals).isPresent();
            double x = 25.25 + reward.ordinal() * 18;
            art.picture(done ? "karta_niezwykla" : now ? "wybrana" : "karta", 107, x);
            art.middle(
                    WindowArt.Size.M,
                    113,
                    x + 8.75,
                    String.valueOf(reward.species(page)),
                    done || now ? WindowArt.WHITE : WindowArt.SOFT);
            if (done) {
                art.picture("mam", 117, x + 9.5);
            }
        }
    }

    /** The reward one collects for now. */
    private Optional<PageReward> next() {
        return Arrays.stream(PageReward.values())
                .filter(reward -> !paid.contains(reward))
                .findFirst();
    }

    /** What the next step of the page brings, and how far it is. */
    private void promise(WindowArt art) {
        Optional<PageReward> next = next();
        if (next.isEmpty()) {
            art.text(WindowArt.Size.S, 156, 13, "Cała strona pełna! Tytuł: " + page.title, WindowArt.GREEN);
            art.text(
                    WindowArt.Size.S,
                    166,
                    13,
                    journal.rods.contains(Rod.TECZOWA)
                            ? "Masz Wędkę Tęczową za pięć wysp."
                            : "Za strony pięciu wysp: Wędka Tęczowa.",
                    WindowArt.GOLD);
            return;
        }
        PageReward reward = next.get();
        art.text(WindowArt.Size.S, 156, 13, "Nagroda: " + gift(reward), WindowArt.GOLD);
        int left = Math.max(1, reward.species(page) - journal.album.species(page));
        art.text(
                WindowArt.Size.S,
                166,
                13,
                "Złów tu jeszcze " + left + " " + Words.form(left, "nowy gatunek", "nowe gatunki", "nowych gatunków")
                        + ".",
                WindowArt.WHITE);
    }

    private String kinds(PageReward reward) {
        int species = reward.species(page);
        return species + " " + Words.form(species, "gatunek", "gatunki", "gatunków");
    }

    private String gift(PageReward reward) {
        return switch (reward) {
            case PIETNASCIE, DZIEWIETNASCIE -> Words.shells(reward.shells(page, journal));
            case SZCZESCIE -> "+" + reward.luck + "% szczęścia na zawsze";
            case KOMPLET -> "tytuł " + page.title;
        };
    }

    @Override
    void things() {
        for (int i = 0; i < all.size(); i++) {
            Species species = all.get(i);
            int place = place(page, i);
            boolean known = !journal.album.versions(species).isEmpty();
            put(
                    FIRST + place / ACROSS * 9 + place % ACROSS,
                    icon(
                            known ? Version.ZWYKLA.icon(species, false) : "lowisko/cien_" + species.id(),
                            known ? Material.COD : Material.GRAY_DYE,
                            known
                                    ? String.format("<#%06x><b>%s", species.rarity.colour, species.label)
                                    : "<gray><b>???",
                            lore(species)),
                    () -> {
                        sound(Sound.ITEM_BOOK_PAGE_TURN, 1.1f);
                        new SpeciesWindow(game, player, journal, species).open();
                    });
        }
        List<String> counts = new ArrayList<>();
        for (Version version : Version.values()) {
            int count = journal.album.count(page, version);
            counts.add(String.format(
                    "<#%06x>◆ %s: <white>%d z %d%s",
                    version.colour, version.label, count, page.species, count == page.species ? " <#6beb6b>✔" : ""));
        }
        for (int row = 0; row < 3; row++) {
            put(
                    FIRST + row * 9 + ACROSS,
                    icon("gui/blank", Material.AMETHYST_SHARD, "<white><b>Wersje na tej stronie", counts),
                    null);
        }
        for (PageReward reward : PageReward.values()) {
            put(
                    REWARDS + reward.ordinal(),
                    icon(
                            "gui/blank",
                            Material.SUNFLOWER,
                            "<#ffc93c><b>Nagroda za " + kinds(reward),
                            "<white>" + gift(reward),
                            paid.contains(reward) ? "<#6beb6b>✔ Odebrane" : "<gray>Przychodzi sama, gdy uzbierasz."),
                    null);
        }
    }

    private List<String> lore(Species species) {
        Set<Version> versions = journal.album.versions(species);
        List<String> lore = new ArrayList<>();
        lore.add(String.format("<#%06x>%s ryba", species.rarity.colour, species.rarity.label));
        if (versions.isEmpty()) {
            lore.add("<gray>Jeszcze nieodkryta.");
        } else {
            int best = journal.album.page(page).get(species.id());
            lore.add("<gray>Rekord: <white>" + Fish.weight(best / 1000.0));
            StringBuilder gems = new StringBuilder("<gray>Wersje: ");
            for (Version version : Version.values()) {
                gems.append(String.format("<#%06x>◆", versions.contains(version) ? version.colour : 0x3A4650));
            }
            lore.add(gems.toString());
        }
        if (species.occasion != null) {
            lore.add(String.format(
                    "<gray>Bierze tylko podczas: <#%06x>%s", species.occasion.colour, species.occasion.label));
        }
        lore.add("<yellow>Kliknij, żeby zobaczyć jej wersje.");
        return lore;
    }
}
