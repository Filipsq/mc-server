package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;

/** Three crates on the wing opposite the podium. */
final class CrateSpots {
    record Spot(String crate, Point ground) {}

    static final List<String> ORDER = List.of("drewniana", "diamentowa", "zlota");

    private CrateSpots() {}

    static List<Spot> all() {
        List<Spot> spots = new ArrayList<>();
        for (int i = 0; i < ORDER.size(); i++) {
            spots.add(new Spot(ORDER.get(i), new Point(-56.5 + 12 * i, Layout.STAND_Y + 2.05, PlazaDecor.stepZ())));
        }
        return List.copyOf(spots);
    }
}
