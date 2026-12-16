package pl.mchosting.server.lowy;

import java.util.random.RandomGenerator;

enum SafariEvent {
    GOLD("<gold>Złota migracja • 10% na złoto lub lepiej"),
    RAINBOW("<light_purple>Tęczowa burza • dodatkowa szansa 1/5000"),
    HERD("<green>Galop stad • 8 dodatkowych okazów w pobliżu"),
    LEGEND("<yellow>Szlak legend • najrzadszy okaz przybywa do stada"),
    COSMOS("<aqua>Kosmiczna anomalia • podwójne szczęście"),
    GHOST("<white>Noc duchów • świetliste stada i srebrne futra");

    static final int CYCLE = 300;
    static final int DURATION = 60;
    final String label;

    SafariEvent(String label) {
        this.label = label;
    }

    static SafariEvent next(SafariEvent previous, RandomGenerator random) {
        SafariEvent[] events = values();
        if (previous == null) return events[random.nextInt(events.length)];
        return events[(previous.ordinal() + 1 + random.nextInt(events.length - 1)) % events.length];
    }

    Specimen reward(Specimen base, RandomGenerator random) {
        Finish minimum = switch (this) {
            case GOLD -> random.nextInt(10) == 0 ? Finish.ZLOTY : Finish.ZWYKLY;
            case RAINBOW -> random.nextInt(5000) == 0 ? Finish.TECZOWY : Finish.ZWYKLY;
            case GHOST -> Finish.SREBRNY;
            default -> Finish.ZWYKLY;
        };
        return minimum.ordinal() > base.finish().ordinal() ? new Specimen(base.species(), base.size(), minimum) : base;
    }
}
