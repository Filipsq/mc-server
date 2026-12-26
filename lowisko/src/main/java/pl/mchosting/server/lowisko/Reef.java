package pl.mchosting.server.lowisko;

import java.util.List;

/** Koralowa Zatoka, warm and shallow: corals, palms and a village on stilts. */
final class Reef implements Isle {

    private static final int X = Island.ZATOKA.x;
    private static final int Z = Island.ZATOKA.z;

    @Override
    public int height(int x, int z) {
        double away = Math.hypot(x - X, z - Z);
        return away > 60 ? NONE : Sea.LEVEL + (int) Math.floor(4 - away * 0.2);
    }

    @Override
    public void build(Plan plan) {}

    @Override
    public List<Dock> docks() {
        return List.of(new Dock(Island.ZATOKA, X + 16.5, Sea.LEVEL + 1, Z + 0.5, -90, X + 32.5, Z + 0.5, -90));
    }

    @Override
    public List<Stand> stands() {
        return List.of(
                new Stand(Role.RYBAK, Island.ZATOKA, X + 0.5, Sea.LEVEL + 4, Z - 2.5, -90),
                new Stand(Role.WEDKARZ, Island.ZATOKA, X + 0.5, Sea.LEVEL + 4, Z + 3.5, -90));
    }

    @Override
    public List<Sight> sights() {
        return List.of(new Sight(Island.ZATOKA.id(), Island.ZATOKA.label, Mark.WYSPA, X, Z, 105, 150));
    }
}
