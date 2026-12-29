package pl.mchosting.server.lowisko;

import java.util.List;
import java.util.Locale;

/**
 * What a {@link Crew} buys together. The level of the crew opens every step, the shells of the crew pay for it. Four of them
 * always work, the others only when at least two of the crew sail together. Players read these words.
 */
enum Perk {
    KOJE(
            "Więcej koi",
            "Więcej koi",
            null,
            false,
            List.of("Działa zawsze.", "Zaproś więcej znajomych."),
            new Step(6, 3_000, 2),
            new Step(8, 25_000, 4),
            new Step(10, 150_000, 6),
            new Step(12, 400_000, 8)),
    SZANTY(
            "Szanty",
            "Szanty",
            Stat.ZALOGA,
            true,
            List.of("Gdy płyną razem co najmniej 2 osoby", "z załogi. Działa na wszystkich na łódce."),
            new Step(3, 5_000, 2),
            new Step(5, 80_000, 5),
            new Step(7, 600_000, 9)),
    WIOSLA(
            "Zgrane wiosła",
            "Zgrane wiosła",
            Stat.PREDKOSC,
            true,
            List.of("Działa, gdy na łódce są co najmniej", "2 osoby z załogi."),
            new Step(6, 10_000, 3),
            new Step(12, 150_000, 6),
            new Step(20, 400_000, 8)),
    LADOWNIA(
            "Wspólna ładownia",
            "Ładownia",
            Stat.MIEJSCE,
            false,
            List.of("Działa zawsze, także gdy", "płyniesz bez załogi."),
            new Step(10, 2_000, 1),
            new Step(20, 30_000, 4),
            new Step(30, 250_000, 7),
            new Step(40, 700_000, 10)),
    NAUKA(
            "Nauka od starszych",
            "Nauka",
            Stat.DOSWIADCZENIE,
            true,
            List.of("Działa, gdy na łódce są co najmniej", "2 osoby z załogi."),
            new Step(8, 10_000, 3),
            new Step(16, 80_000, 5),
            new Step(25, 400_000, 8)),
    LINA(
            "Wszyscy za linę",
            "Wszyscy za linę",
            Stat.SILA,
            true,
            List.of("W walce z wielką rybą, gdy na łódce", "są co najmniej 2 osoby z załogi."),
            new Step(10, 25_000, 4),
            new Step(20, 250_000, 7),
            new Step(30, 500_000, 9)),
    SZALUPA(
            "Szalupa",
            "Szalupa",
            null,
            false,
            List.of("Kliknij osobę z załogi i już jesteś", "na jej łódce. Najpierw sprzedaj ryby."),
            new Step(20, 40_000, 4),
            new Step(12, 250_000, 7),
            new Step(6, 700_000, 10)),
    BANDERA(
            "Bandera",
            "Bandera",
            null,
            false,
            List.of("Działa zawsze. Kliknij flagę", "w zakładce Załoga i wybierz znak."),
            new Step(12, 3_000, 2),
            new Step(18, 50_000, 5),
            new Step(24, 400_000, 9));

    /**
     * @param amount what it gives then: percent, people, minutes or signs
     * @param price shells of the crew
     * @param level the crew has to have
     */
    record Step(int amount, long price, int level) {}

    final String label;

    /** Its name where there is little room. */
    final String brief;

    /** What it makes better; null if that is nothing one could count so. */
    final Stat stat;

    /** Whether it works only when at least two of the crew sail together. */
    final boolean together;

    /** Two lines about when it works. */
    final List<String> when;

    private final List<Step> steps;

    Perk(String label, String brief, Stat stat, boolean together, List<String> when, Step... steps) {
        this.label = label;
        this.brief = brief;
        this.stat = stat;
        this.together = together;
        this.when = when;
        this.steps = List.of(steps);
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    int most() {
        return steps.size();
    }

    /** The step up to this level, from 1 to {@link #most()}. */
    Step step(int level) {
        return steps.get(level - 1);
    }

    /** What a level gives; 0 before the first one. */
    int amount(int level) {
        return level == 0 ? 0 : step(level).amount;
    }

    /** What a level does, in a few words behind "Teraz:". */
    String words(int level) {
        if (level == 0) {
            return "jeszcze nic";
        }
        int amount = amount(level);
        return switch (this) {
            case KOJE -> amount + " osób w załodze";
            case SZANTY -> "szczęście +" + amount + "% za osobę";
            case WIOSLA -> "prędkość łódki +" + amount + "%";
            case LADOWNIA -> "miejsce w łódce +" + amount + "%";
            case NAUKA -> "doświadczenie +" + amount + "%";
            case LINA -> "siła +" + amount + "%";
            case SZALUPA -> "skok na łódkę co " + amount + " min";
            case BANDERA -> level == most() ? "wszystkie znaki i złoty brzeg" : amount + " " + "znaków do wyboru";
        };
    }
}
