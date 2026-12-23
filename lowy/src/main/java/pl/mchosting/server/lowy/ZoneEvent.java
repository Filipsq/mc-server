package pl.mchosting.server.lowy;

import java.util.List;

/**
 * What happens in one zone of the tunnel every few minutes, while somebody hunts there: its animals come in a way of
 * their own ({@link EventPath}). The first of them is the leader, bigger than the others and with golden sparks.
 * Named like the zones.
 */
enum ZoneEvent {
    LAKA("Deszcz kurczaków", "Lecą na spadochronach, łap je w locie", Move.DROP, 12, 1.6, 2.8, Species.KURCZAK),
    LAS("Wataha", "Wilki biegną za swoim wodzem", Move.HERD, 9, 1.3, 2.4, Species.WILK),
    SAWANNA(
            "Wielka galopada",
            "Stado pędzi przez całą sawannę",
            Move.HERD,
            12,
            1.1,
            1.8,
            Species.KON,
            Species.OSIOL,
            Species.LAMA),
    PUSTYNIA("Karawana", "Pierwszy wielbłąd wiezie złoto", Move.CARAVAN, 7, 1.1, 1.6, Species.WIELBLAD),
    DZUNGLA("Klucz papug", "Wielkie papugi krążą nad rzeką", Move.FLOCK, 9, 2.4, 4, Species.PAPUGA),
    BAGNO("Żabie skoki", "Olbrzymie żaby skaczą przez rzekę", Move.LEAP, 9, 2.8, 4, Species.ZABA),
    GRZYBY("Skoczna rodzina", "Muuchomory odbijają się jak piłki", Move.BOUNCE, 6, 1.2, 2.2, Species.MUUCHOMOR),
    TAJGA("Króliki z nor", "Wyglądają tylko na chwilę", Move.PEEK, 9, 2.4, 4, Species.KROLIK_SNIEZNY),
    SZCZYTY("Kozy na graniach", "Przeskakują nad przełęczą", Move.LEAP, 9, 1.7, 2.8, Species.KOZA),
    TUNDRA("Król śniegu", "Wielki niedźwiedź biegnie przez tundrę", Move.RUN, 4, .9, 2.8, Species.NIEDZWIEDZ),
    JASKINIE("Pajęcze nici", "Pająki zjeżdżają ze stropu", Move.THREAD, 9, 1.5, 2.6, Species.PAJAK),
    GLEBINY("Przebudzenie", "Wardeny wychodzą z ziemi i zaraz wrócą", Move.RISE, 3, 1.1, 1.6, Species.WARDEN),
    KARMAZYNOWY("Szarża hoglinów", "Pędzą prosto na ciebie", Move.CHARGE, 12, 1.3, 2.3, Species.HOGLIN),
    WYPACZONY(
            "Otwarte portale",
            "Co chwilę coś z nich wychodzi",
            Move.PORTAL,
            8,
            1.2,
            2,
            Species.ZOMBIE_PIGLIN,
            Species.STRIDER,
            Species.ZOGLIN),
    DOLINA_DUSZ(
            "Wędrówka dusz",
            "Duchy wznoszą się z ziemi",
            Move.SOULS,
            12,
            1.3,
            2.2,
            Species.SZKIELET_WITHERA,
            Species.PLOMYK),
    END("Znikające olbrzymy", "Endermany przenoszą się co chwilę", Move.BLINK, 4, 1.3, 1.9, Species.ENDERMAN);

    /** How the animals of an event move. */
    enum Move {
        /** Fall slowly under parachutes. */
        DROP,
        /** Gallop in a pack from one end of the zone to the other. */
        HERD,
        /** The same in small groups, straight at the hunters. */
        CHARGE,
        /** Walk one after another. */
        CARAVAN,
        /** Run there and back, the small ones after the leader. */
        RUN,
        /** The same in high bounces. */
        BOUNCE,
        /** Fly round and round in a wedge. */
        FLOCK,
        /** Jump over the valley in high arcs. */
        LEAP,
        /** Look out of holes in the ground. */
        PEEK,
        /** Step out of portals and go back. */
        PORTAL,
        /** Come down from the roof on threads. */
        THREAD,
        /** Climb out of the ground, stand and dig themselves in again. */
        RISE,
        /** Rise in the air in slow spirals. */
        SOULS,
        /** Appear now here, now there. */
        BLINK
    }

    /** What an animal of an event brings: how many times more luck, and the least it turns out to be. */
    record Prize(double luck, Size size, Finish finish) {}

    /** Of any other wild animal. */
    static final Prize NOTHING = new Prize(1, Size.ZWYKLY, Finish.ZWYKLY);

    static final Prize LEADER = new Prize(5, Size.WIELKI, Finish.ZWYKLY);
    static final Prize FOLLOWER = new Prize(2, Size.ZWYKLY, Finish.SREBRNY);

    /** Seconds of the {@link SafariEvent#CYCLE} at which the zones have their events, between two safaris. */
    private static final List<Integer> STARTS = List.of(120, 210);

    private final String title;
    private final String hint;
    private final Move move;
    private final int animals;
    private final double scale;
    private final double leaderScale;
    private final List<Species> species;

    ZoneEvent(String title, String hint, Move move, int animals, double scale, double leaderScale, Species... species) {
        this.title = title;
        this.hint = hint;
        this.move = move;
        this.animals = animals;
        this.scale = scale;
        this.leaderScale = leaderScale;
        this.species = List.of(species);
    }

    static ZoneEvent of(Zone zone) {
        return valueOf(zone.name());
    }

    /** True in the seconds of a safari cycle when the events of the zones begin. */
    static boolean startsAt(long phase) {
        return STARTS.contains((int) phase);
    }

    /** Seconds from this second of a safari cycle until the zones have their next events. */
    static int startsIn(long phase) {
        return STARTS.stream()
                .mapToInt(start -> Math.floorMod(start - (int) phase, SafariEvent.CYCLE))
                .min()
                .orElseThrow();
    }

    Zone zone() {
        return Zone.valueOf(name());
    }

    String title() {
        return title;
    }

    /** What to look out for, in a few words. */
    String hint() {
        return hint;
    }

    Move move() {
        return move;
    }

    int animals() {
        return animals;
    }

    static boolean leads(int animal) {
        return animal == 0;
    }

    static Prize prize(int animal) {
        return leads(animal) ? LEADER : FOLLOWER;
    }

    /** Size of an animal against a usual one of its species. */
    double scale(int animal) {
        return leads(animal) ? leaderScale : scale;
    }

    Species species(int animal) {
        return species.get(animal % species.size());
    }
}
