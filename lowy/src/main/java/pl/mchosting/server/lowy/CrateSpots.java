package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;

/** Three crates on the wing opposite the podium. */
final class CrateSpots {
    record Spot(String crate, Point ground, float yaw) {}

    static final List<String> ORDER = List.of("drewniana", "diamentowa", "zlota");

    private CrateSpots() {}

    static List<Spot> all() {
        List<Spot> spots = new ArrayList<>();
        for (int i = 0; i < ORDER.size(); i++) {
            PlazaArc bay = PlazaArc.bay(2 - i);
            spots.add(new Spot(ORDER.get(i), bay.at(-1, 0, Layout.STAND_Y + 2.05, 0), bay.yaw(-1)));
        }
        return List.copyOf(spots);
    }
}
