package pl.mchosting.server.lowisko;

import java.util.List;
import java.util.Locale;

/**
 * All rods side by side in three rows of nine: those of the port and of the bay, then those of the three far islands, and below
 * them the ones that nobody can buy. So everybody sees from the first day on what there is to fish for.
 */
final class RodShelf {

    /** The rods of the port; after them one place stays empty. */
    private static final int PORT = 5;

    private RodShelf() {}

    /** Which of the 27 places of the three rows a rod has. */
    static int place(Rod rod) {
        return rod.ordinal() < PORT ? rod.ordinal() : rod.ordinal() + 1;
    }

    /** Given for a deed, never sold. */
    static boolean given(Rod rod) {
        return rod.price == 0;
    }

    /** Every angler sells the rods of all islands where the player has been. */
    static boolean sold(Journal journal, Rod rod) {
        return !given(rod) && Voyage.knows(journal, rod.island);
    }

    static Shelf.Mark mark(Journal journal, Rod rod) {
        if (rod == journal.rod) {
            return Shelf.Mark.USED;
        }
        if (journal.rods.contains(rod)) {
            return Shelf.Mark.OWNED;
        }
        if (!sold(journal, rod)) {
            return Shelf.Mark.LOCKED;
        }
        return Goals.rod(journal).filter(rod::equals).isPresent() ? Shelf.Mark.NEXT : Shelf.Mark.OFFERED;
    }

    /** The name without the word that all of them share. */
    static String brief(Rod rod) {
        return rod.label.replace("Wędka ", "");
    }

    /** The numbers of a rod in four lines for the words over it. */
    static List<String> traits(Rod rod) {
        return traits(rod, rod);
    }

    /** The same beside another rod: green is what is better than there, red what is worse. */
    static List<String> traits(Rod rod, Rod other) {
        return List.of(
                trait("Siła", String.valueOf(rod.might), rod.might, other.might) + "  "
                        + trait("Kontrola", rod.control + "%", rod.control, other.control),
                trait("Szybkość", rod.speed + "%", rod.speed, other.speed) + "  "
                        + trait("Szczęście", rod.luck + "%", rod.luck, other.luck),
                trait("Udźwig", carries(rod), rod.carries, other.carries),
                trait("Łatwe ryby wyciąga", quick(rod), rod.speed, other.speed));
    }

    private static String trait(String label, String value, double here, double there) {
        return String.format("<gray>%s <#%06x>%s", label, Shelf.than(here, there), value);
    }

    /** How fast it reels in an easy fish: "2,1× szybciej". */
    static String quick(Rod rod) {
        return rod.speed == 0
                ? "powoli"
                : String.format(Locale.ROOT, "%.1f× szybciej", rod.pull()).replace('.', ',');
    }

    /** The heaviest fish it holds: "do 300 kg". */
    static String carries(Rod rod) {
        return rod.carries >= Rod.ANY ? "bez końca" : "do " + Market.number(rod.carries) + " kg";
    }

    /**
     * The two short lines about a rod beside the last row.
     *
     * @param colour of the second one
     */
    record Note(String first, String second, int colour) {}

    static Note note(Journal journal, Rod rod) {
        Mastery mastery = journal.mastery;
        if (journal.rods.contains(rod)) {
            long full = mastery.lines(rod).stream().filter(Mastery.Line::full).count();
            String trials = !Mastery.counts(rod)
                    ? "Na dobry początek"
                    : mastery.mastered(rod) ? "Mistrzowska wędka!" : "Zadania: " + full + " z 3";
            return new Note(
                    brief(rod) + (rod == journal.rod ? ": w ręce" : ": masz ją"),
                    trials,
                    mastery.mastered(rod) ? WindowArt.GOLD : WindowArt.WHITE);
        }
        if (given(rod)) {
            return new Note("Tej nie kupisz:", way(journal, rod), WindowArt.WHITE);
        }
        String price = "Cena: " + Words.shells(rod.price);
        if (!sold(journal, rod)) {
            return new Note(price, rod.island.label, WindowArt.SOFT);
        }
        return switch (Goals.reach(journal, rod.price)) {
            case NOW -> new Note(price, "Stać Cię!", WindowArt.GREEN);
            case WITH_FISH -> new Note(price, "Sprzedaj ryby i ją kup", WindowArt.GOLD);
            case LATER ->
                new Note(price, "Brakuje " + Words.lacking(rod.price - journal.purse.shells()), WindowArt.RED);
        };
    }

    /** How to get a rod that is given for a deed, and how much of it is done. */
    static String way(Journal journal, Rod rod) {
        return switch (rod) {
            case TYTANA -> "Wielkie ryby: " + Math.min(journal.giants.size(), Giants.KINDS) + " z " + Giants.KINDS;
            case LEWIATANA -> "Łuski Lewiatana: " + Math.min(journal.scales, Giants.SCALES) + " z " + Giants.SCALES;
            case TECZOWA -> {
                int all = Island.values().length * Island.SPECIES;
                int found = 0;
                for (Island island : Island.values()) {
                    found += journal.album.species(island);
                }
                yield "Ryby w albumie: " + found + " z " + all;
            }
            default ->
                "Ryby z Portu: " + Math.min(journal.album.species(Island.PORT), Course.SPECIES) + " z "
                        + Course.SPECIES;
        };
    }
}
