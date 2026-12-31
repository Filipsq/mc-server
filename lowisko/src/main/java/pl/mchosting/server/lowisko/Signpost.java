package pl.mchosting.server.lowisko;

import java.util.Comparator;
import java.util.Optional;

/** The way on foot to whoever a player needs next, above the hotbar. Pure: it knows no Bukkit. */
final class Signpost {

    /** Whoever stands this near sees the seller himself. */
    static final double THERE = 4;

    private Signpost() {}

    /**
     * One line for somebody who stands on an island with an empty line.
     *
     * @param own what their own boat does
     * @param look where they look
     */
    static Optional<String> way(Journal journal, Tour.Own own, double x, double z, double look) {
        if (Lagoon.here(x)) {
            return market(journal, x, z, look);
        }
        if (journal.caught == 0) {
            return Optional.of("<white>Zarzuć wędkę <yellow><b>prawym przyciskiem</b></yellow> w wodę");
        }
        Optional<Tasks.First> task = Tasks.next(journal);
        boolean goods = journal.net.stream().anyMatch(fish -> !fish.star() && !fish.ordered());
        if (goods && (journal.full() || task.filter(Tasks.First.HANDEL::equals).isPresent())) {
            return Sea.stands().stream()
                    .filter(stand -> stand.role() == Isle.Role.RYBAK && stand.island() == Sea.zone(x, z))
                    .min(Comparator.comparingDouble(stand -> Math.hypot(stand.x() - x, stand.z() - z)))
                    .flatMap(stand -> line("Rybak", "kupi ryby", stand, x, z, look));
        }
        if (task.filter(Tasks.First.MORZE::equals).isPresent()) {
            return switch (own) {
                case RISES -> Optional.empty();
                case NEAR -> Optional.of("<#8df07e><b>Kliknij łódkę prawym</b> <white>i wsiądź");
                case AWAY, FAR ->
                    Optional.of("<#8df07e><b>Weź łódkę z miejsca 3</b> <white>i kliknij nią wodę przy pomoście");
            };
        }
        if (cooks(journal)) {
            return line("Gospodarz osady", "zabierze do tawerny", Market.host(Sea.zone(x, z)), x, z, look);
        }
        return Optional.empty();
    }

    /** In a settlement: the cook who waits for fish, or the fisherman of the market for somebody who can carry no more. */
    private static Optional<String> market(Journal journal, double x, double z, double look) {
        if (cooks(journal)) {
            return line("Tawerna", "zamówienie gotowe", there(Isle.Role.KARCZMARZ, x), x, z, look);
        }
        return journal.full() ? line("Rybak", "kupi ryby", there(Isle.Role.RYBAK, x), x, z, look) : Optional.empty();
    }

    private static Isle.Stand there(Isle.Role role, double x) {
        return Lagoon.stands(Lagoon.number(x)).stream()
                .filter(stand -> stand.role() == role)
                .findFirst()
                .orElseThrow();
    }

    /** Whether everything for a dish is there. */
    private static boolean cooks(Journal journal) {
        return journal.tavern.open() > 0 && Tavern.ready(journal);
    }

    private static Optional<String> line(String who, String why, Isle.Stand stand, double x, double z, double look) {
        double far = Math.hypot(stand.x() - x, stand.z() - z);
        return far < THERE
                ? Optional.empty()
                : Optional.of("<#8df07e><b>" + Instruments.arrow(x, z, look, stand.x(), stand.z()) + " " + who + "</b> "
                        + Math.round(far) + " m   <white>" + why);
    }
}
