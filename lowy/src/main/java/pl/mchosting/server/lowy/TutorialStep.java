package pl.mchosting.server.lowy;

import java.util.Optional;

/**
 * The steps of the tutorial for new hunters, in order. The hunter's save keeps the number of the
 * step; {@link #DONE} once finished or skipped. A replay counts from {@link #REPLAY} so it gives no
 * second reward.
 */
enum TutorialStep {
    ZAGRODA("Wybierz zagrodę", "Idź za świecącą ścieżką i wejdź do wolnej zagrody.", Guide.PEN),
    CELOWNIK("Wejdź na deskę", "Stań na desce na krawędzi podestu, nad tunelem.", Guide.BOARD),
    ZLAP(
            "Złap pierwsze zwierzę",
            "Celuj w zwierzę w tunelu i strzel. W/A/S/D przesuwa celownik, Shift wychodzi.",
            Guide.NONE),
    SMYCZ(
            "Zobacz swoje zwierzęta",
            "Kliknij smycz na pasku (4. miejsce). Zwierzęta w zagrodzie zarabiają ⛁.",
            Guide.NONE),
    DRUZYNA("Weź kompana", "Naciśnij E i kliknij zwierzę w dolnych rzędach: będzie chodzić za Tobą.", Guide.NONE),
    STRZELNICA(
            "Zdobądź zasięg",
            "Stań na złotym bloku przy swojej zagrodzie: broń strzela sama. Traf w złote pole na tarczy, daje ×3."
                    + " Zasięg otwiera dalsze krainy.",
            Guide.TRAINING),
    HANDLARZE(
            "Odwiedź Rusznikarza",
            "Kliknij handlarza broni na placu: lepsza broń to więcej szczęścia.",
            Guide.GUNSMITH),
    BANKIER(
            "Odwiedź Bankiera",
            "Kliknij Bankiera: za punkty odrodzenia kupisz u niego bonusy na zawsze.",
            Guide.BANKER),
    KSIEGA("Otwórz Księgę okazów", "Kliknij książkę na pasku (7. miejsce): pełne strony dają bonusy.", Guide.NONE);

    /** Saved when the tutorial is finished or skipped. */
    static final int DONE = 9;
    /** Saved steps of a replay start here. */
    static final int REPLAY = 20;
    /** Hunter coins for finishing the tutorial the first time. */
    static final long REWARD = 1000;

    /** Where the glowing path leads during a step. */
    enum Guide {
        NONE,
        PEN,
        BOARD,
        TRAINING,
        GUNSMITH,
        BANKER
    }

    private final String title;
    private final String hint;
    private final Guide guide;

    TutorialStep(String title, String hint, Guide guide) {
        this.title = title;
        this.hint = hint;
        this.guide = guide;
    }

    String title() {
        return title;
    }

    String hint() {
        return hint;
    }

    Guide guide() {
        return guide;
    }

    /** "3/9". */
    String counter() {
        return (ordinal() + 1) + "/" + values().length;
    }

    /** The step a saved value stands for, empty when there is none (finished, skipped or unknown). */
    static Optional<TutorialStep> of(int saved) {
        int index = saved >= REPLAY ? saved - REPLAY : saved;
        if (saved == DONE || index < 0 || index >= values().length) {
            return Optional.empty();
        }
        return Optional.of(values()[index]);
    }

    /** True if the saved value belongs to a replay, which gives no reward. */
    static boolean replay(int saved) {
        return saved >= REPLAY;
    }

    /** Value to save for the step after this one: the next step, or {@link #DONE} after the last. */
    int next(boolean replay) {
        int next = ordinal() + 1;
        if (next >= values().length) {
            return DONE;
        }
        return replay ? REPLAY + next : next;
    }
}
