package pl.mchosting.server.legendy;

/**
 * What comes out of one egg on the hatching stage.
 *
 * @param hero the companion, or -1 for crystals
 * @param rank its rank ({@link Roster#RANKS}), or for crystals the one whose colours suit them
 * @param name what the plate says
 * @param about the line under it when the egg opens alone
 * @param fresh whether the player has it for the first time
 */
record Hatchling(int hero, int rank, String name, String about, boolean fresh) {
    static Hatchling of(int hero, boolean fresh, int copies) {
        String name = Roster.NAMES[hero];
        int rank = Roster.rank(hero);
        String about = hero >= Roster.ULTIMATE
                ? Ultimate.values()[hero - Roster.ULTIMATE].title
                : fresh ? "NOWOŚĆ W KOLEKCJI" : copies > 0 ? "MASZ JUŻ KOPII: " + copies : "KOPIA";
        about = rank(rank, she(name)) + "  /  " + about.toUpperCase(java.util.Locale.ROOT);
        return new Hatchling(hero, rank, name, about, fresh);
    }

    /** Crystals, the commonest thing in the rainbow egg. */
    static Hatchling crystals(int count) {
        return new Hatchling(-1, 2, thousands(count), "KRYSZTAŁÓW", false);
    }

    /** The short name for a small plate: "Pszczoła" of "Pszczoła Dzikiej Kniei". */
    String call() {
        return hero < 0 || hero < Roster.GROUP || hero >= Roster.ULTIMATE ? name : name.split(" ")[0];
    }

    /** The second line of a small plate. */
    String title() {
        return hero < 0 ? about : rank(rank, she(name));
    }

    static String rank(int rank, boolean she) {
        String title = Roster.RANKS[rank].toUpperCase(java.util.Locale.ROOT);
        if (!she) return title;
        return title.endsWith("KI")
                ? title.substring(0, title.length() - 1) + "A"
                : title.endsWith("Y") ? title.substring(0, title.length() - 1) + "A" : title;
    }

    /** Whether the first word of a name is of the female gender: Pszczoła, Łowczyni, but not Łowca or Władca. */
    static boolean she(String name) {
        String word = name.split(" ")[0];
        return word.endsWith("a") && !word.endsWith("ca") || word.endsWith("ni");
    }

    private static String thousands(int count) {
        return count < 1000 ? String.valueOf(count) : count / 1000 + " " + String.format("%03d", count % 1000);
    }
}
