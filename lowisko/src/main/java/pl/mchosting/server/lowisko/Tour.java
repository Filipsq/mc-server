package pl.mchosting.server.lowisko;

import java.util.Arrays;
import java.util.Optional;

/**
 * What {@link TourLesson} says at every moment and where its arrows lead: from the first house over everybody at the market to
 * the bell. Whatever a player does instead, there is always a sentence that leads back to the way. Pure: it knows no Bukkit.
 */
final class Tour {

    /** Where the arrows lead. */
    enum Goal {
        /** Nowhere: it is done right here. */
        HERE(null),
        /** The host, who has a place in the port too. */
        HOST(Isle.Role.GOSPODARZ),
        /** The gate on the sea that leads to the settlements. */
        GATE(null),
        /** The post in front of the own plot. */
        PLOT(null),
        /** The glass of the own aquarium. */
        GLASS(null),
        RYBAK(Isle.Role.RYBAK),
        WEDKARZ(Isle.Role.WEDKARZ),
        SZKUTNIK(Isle.Role.SZKUTNIK),
        KRONIKARZ(Isle.Role.KRONIKARZ),
        BOSMAN(Isle.Role.BOSMAN),
        KARCZMARZ(Isle.Role.KARCZMARZ),
        /** The own boat, which waits on the water. */
        BOAT(null),
        /** Out of the harbour of a settlement. */
        OUT(null),
        /** To the open sea. */
        SEA(null);

        final Isle.Role role;

        Goal(Isle.Role role) {
            this.role = role;
        }

        /** Whoever has to be met in this step. */
        static Goal of(Course.Step step) {
            return Arrays.stream(values())
                    .filter(goal -> goal.role != null
                            && Course.with(goal.role).filter(step::equals).isPresent())
                    .findFirst()
                    .orElse(HERE);
        }
    }

    /** Which of our windows is open. */
    enum Page {
        NONE,
        HOUSE,
        TANK,
        FISHERMAN,
        RODS,
        BOATS,
        ALBUM,
        CREW,
        TAVERN,
        OTHER
    }

    /** How the boat lies in which the player sits, as long as that is in the harbour of a settlement. */
    enum Lies {
        /** The captain steers it wherever they like. */
        FREE,
        /** The lights lead it to its berth. */
        LED,
        MOORED
    }

    /** What the own boat does while the player stands on land. */
    enum Own {
        /** It is not on the water, or the player sits in it. */
        AWAY,
        /** It is just coming up out of the water. */
        RISES,
        /** One click away. */
        NEAR,
        /** There was no room for it any nearer. */
        FAR
    }

    /**
     * What the game sees of the player.
     *
     * @param hand the slot of the hotbar in the hand
     * @param athome in front of the own plot
     * @param builds the own house is still growing
     * @param near right in front of the one who has to be met
     * @param waters whether the fish of the port live here
     * @param since ticks since the step began
     */
    record View(
            Course.Now now,
            Page page,
            int hand,
            Lies lies,
            Own own,
            boolean athome,
            boolean builds,
            boolean near,
            boolean waters,
            int since) {}

    /**
     * One thing to do.
     *
     * @param slot the slot of the hotbar with an arrow over it, or {@link #NO_SLOT}
     */
    record Cue(String words, Goal goal, int slot) {

        private static Cue here(String words) {
            return new Cue(words, Goal.HERE, NO_SLOT);
        }

        private static Cue to(Goal goal, String words) {
            return new Cue(words, goal, NO_SLOT);
        }

        private static Cue key(int slot, String words) {
            return new Cue(words, Goal.HERE, slot);
        }
    }

    static final int NO_SLOT = -1;

    /** What {@link ArrowLesson} says too: the boat comes, it waits, and it waits somewhere else. */
    static final String RISES = "Patrz! Wypływa Twoja łódka";

    static final String STEP_IN = "Kliknij łódkę i wsiądź";

    static final String WALK = "Idź do swojej łódki";

    /** Ticks for a sentence that only says what comes now. */
    private static final int INTRO = 70;

    private Tour() {}

    /**
     * What the player does next.
     *
     * @param step the next one of {@link Course}, at the market the one of the seller the arrows lead to
     */
    static Cue cue(Journal journal, Course.Step step, View view) {
        Optional<String> read = page(journal, view.page);
        if (read.isPresent()) {
            return Cue.here(read.get());
        }
        return switch (step) {
            case OSADA, DOM -> house(view);
            case AKWARIUM -> tank(journal, view);
            case RYBAK, WEDKARZ, SZKUTNIK, KRONIKARZ, ZALOGA, KARCZMARZ -> meet(step, view);
            case WYPRAWA -> leave(view);
            case ZANETA -> bait(view);
            case POLOW -> fish(journal, view);
            case POWROT, OBIAD -> supper(journal, view);
            case DZWON -> hold(view, Hotbar.BELL, "Dzwon do Portu: " + key(Hotbar.BELL));
            case POMOST, SPRZEDAZ, LODKA, MYSZKA ->
                throw new IllegalArgumentException(step + " belongs to ArrowLesson");
        };
    }

    /** What a window is good for, while it is open. */
    private static Optional<String> page(Journal journal, Page page) {
        return switch (page) {
            case HOUSE -> Course.gift(journal) ? Optional.of("Kliknij zielony przycisk") : Optional.empty();
            case TANK ->
                Optional.of(
                        !journal.home.fish.isEmpty()
                                ? "Ryby w wodzie zarabiają!"
                                : journal.net.isEmpty() ? "Najpierw złów rybę" : "Kliknij: Najlepsze");
            case FISHERMAN -> Optional.of("Im rzadsza ryba, tym drożej");
            case RODS ->
                Optional.of(rod(journal)
                        .map(rod -> "Następna wędka: " + Words.shells(rod.price))
                        .orElse("Lepsze wędki są na wyspach"));
            case BOATS -> Optional.of("Następna łódka: " + Words.shells(BoatWindow.first(journal).price));
            case ALBUM -> Optional.of("Odkryte ryby: " + journal.album.species(Island.PORT) + " z " + Island.SPECIES);
            case CREW -> Optional.of("Załóż załogę, zaproś znajomych");
            case TAVERN ->
                Optional.of(
                        journal.tavern.dishes() > 0
                                ? "Pycha! Karczmarz dziękuje"
                                : Tavern.ready(journal)
                                        ? "Kliknij: Oddaj ryby"
                                        : "Karczmarz chce " + Words.fish(Dish.ZUPA.want.count) + " z Portu");
            case NONE, OTHER -> Optional.empty();
        };
    }

    /** The next rod that is sold in the port. */
    static Optional<Rod> rod(Journal journal) {
        return Arrays.stream(Rod.values())
                .filter(rod -> rod.island == Island.PORT && rod.price > 0 && !journal.rods.contains(rod))
                .findFirst();
    }

    /** "klawisz 3". */
    static String key(int slot) {
        return "klawisz " + (slot + 1);
    }

    private static Cue house(View view) {
        Course.Now now = view.now;
        if (!now.settlement()) {
            if (now.aboard()) {
                return Cue.to(
                        Goal.GATE, view.since < INTRO ? "Odbierz swój dom w osadzie!" : "Płyń do bramy „Osada graczy”");
            }
            return now.port()
                    ? Cue.to(Goal.HOST, view.near ? "Kliknij Gospodarza" : "Idź do Gospodarza po dom")
                    : board(view);
        }
        return ashore(view)
                .orElseGet(() ->
                        Cue.to(Goal.PLOT, view.athome ? "Kliknij tabliczkę i odbierz dom" : "Idź do swojej działki"));
    }

    private static Cue tank(Journal journal, View view) {
        if (view.builds && view.athome) {
            return Cue.here("Patrz, jak rośnie Twój dom!");
        }
        return home(view).orElseGet(() -> {
            if (!view.athome) {
                return Cue.to(Goal.PLOT, "Idź do swojego domu");
            }
            if (view.hand != Hotbar.ROD) {
                return Cue.key(Hotbar.ROD, "Weź wędkę: " + key(Hotbar.ROD));
            }
            return journal.net.isEmpty()
                    ? Cue.here("Zarzuć wędkę: złap rybę do domu")
                    : Cue.to(Goal.GLASS, "Kliknij szybę i wpuść rybę");
        });
    }

    private static Cue meet(Course.Step step, View view) {
        Goal goal = Goal.of(step);
        return home(view).orElseGet(() -> {
            if (view.near) {
                return Cue.to(
                        goal,
                        switch (step) {
                            case RYBAK -> "Kliknij Rybaka";
                            case WEDKARZ -> "Kliknij Wędkarza";
                            case SZKUTNIK -> "Kliknij Szkutnika";
                            case KRONIKARZ -> "Kliknij Kronikarza";
                            case ZALOGA -> "Kliknij Bosmana";
                            default -> "Kliknij Karczmarza";
                        });
            }
            return Cue.to(
                    goal,
                    switch (step) {
                        case RYBAK -> "Rybak: tu sprzedasz ryby";
                        case WEDKARZ -> "Wędkarz: tu kupisz wędkę";
                        case SZKUTNIK -> "Szkutnik: tu kupisz łódkę";
                        case KRONIKARZ -> "Kronikarz: tu masz album ryb";
                        case ZALOGA -> "Bosman: tu założysz załogę";
                        default -> "Karczmarz czeka w tawernie";
                    });
        });
    }

    /** Out of the settlement. */
    private static Cue leave(View view) {
        if (!view.now.settlement()) {
            return board(view);
        }
        if (view.now.aboard()) {
            return Cue.to(Goal.OUT, "Trzymaj W i płyń za strzałkami");
        }
        // From everywhere there a click with the boat leads to the berth, and nobody has to walk.
        return view.own == Own.NEAR
                ? board(view)
                : view.hand == Hotbar.BOAT
                        ? Cue.here("Teraz kliknij prawym")
                        : Cue.key(Hotbar.BOAT, "Złów ryby na zupę: " + key(Hotbar.BOAT));
    }

    /** Into the own boat: it is put on the water with one click, and the next one leads into it. */
    private static Cue board(View view) {
        return switch (view.own) {
            case AWAY ->
                view.hand == Hotbar.BOAT
                        ? Cue.here("Teraz kliknij prawym")
                        : Cue.key(Hotbar.BOAT, "Zawołaj łódkę: " + key(Hotbar.BOAT));
            case RISES -> Cue.here(RISES);
            case NEAR -> Cue.to(Goal.BOAT, STEP_IN);
            case FAR -> Cue.to(Goal.BOAT, WALK);
        };
    }

    private static Cue bait(View view) {
        if (view.now.settlement() || !view.now.aboard()) {
            return leave(view);
        }
        if (!view.now.offshore()) {
            return Cue.to(Goal.SEA, "Płyń za strzałkami na morze");
        }
        return view.hand == Hotbar.BAIT
                ? Cue.here("Kliknij prawym i rzuć zanętę")
                : Cue.key(Hotbar.BAIT, "Zanęta zwabi ryby: " + key(Hotbar.BAIT));
    }

    private static Cue fish(Journal journal, View view) {
        if (journal.full()) {
            return home(view)
                    .orElseGet(() -> Cue.to(Goal.RYBAK, view.near ? "Kliknij Rybaka" : "Pełny plecak! Sprzedaj ryby"));
        }
        // Somebody has sailed on, or walks around on another island: other fish live there, and the cook does not want
        // them.
        if (!view.waters) {
            return view.now.aboard()
                    ? Cue.to(Goal.SEA, "Ryby na zupę żyją koło Portu")
                    : hold(view, Hotbar.HOME, "Wróć do domu: " + key(Hotbar.HOME));
        }
        if (view.hand != Hotbar.ROD) {
            return Cue.key(Hotbar.ROD, "Weź wędkę: " + key(Hotbar.ROD));
        }
        // Enough fish, but several of a kind: the first real rod waits for seven different ones.
        return Cue.here(
                Tavern.ready(journal)
                        ? "Różne ryby: " + journal.album.species(Island.PORT) + " z " + Course.SPECIES
                        : "Ryby dla Karczmarza: " + Course.fish(journal) + " z " + Dish.ZUPA.want.count);
    }

    private static Cue supper(Journal journal, View view) {
        // Whoever has sold the fish catches others, and wherever that is good.
        if (!Tavern.ready(journal)) {
            return fish(journal, view);
        }
        return home(view)
                .orElseGet(() -> Cue.to(Goal.KARCZMARZ, view.near ? "Kliknij Karczmarza" : "Zanieś ryby do tawerny"));
    }

    /** The way into the settlement for whoever has a house there, and out of the boat; empty for somebody who walks there. */
    private static Optional<Cue> home(View view) {
        return view.now.settlement()
                ? ashore(view)
                : Optional.of(hold(view, Hotbar.HOME, "Wróć do domu: " + key(Hotbar.HOME)));
    }

    /** Whoever sits in a boat has to go ashore first. */
    private static Optional<Cue> ashore(View view) {
        if (!view.now.aboard()) {
            return Optional.empty();
        }
        return Optional.of(
                switch (view.lies) {
                    case LED -> Cue.here("Płyń za zielonymi światłami");
                    case MOORED -> Cue.here("Naciśnij Shift i wysiądź");
                    case FREE ->
                        view.hand == Hotbar.BOAT
                                ? Cue.here("Teraz kliknij prawym")
                                : Cue.key(Hotbar.BOAT, "Wróć na brzeg: " + key(Hotbar.BOAT));
                });
    }

    /** One of the two {@link Keepsakes}: into the hand, and then the button is held. */
    private static Cue hold(View view, int slot, String words) {
        return view.hand == slot ? Cue.here("Przytrzymaj prawy przycisk") : Cue.key(slot, words);
    }
}
