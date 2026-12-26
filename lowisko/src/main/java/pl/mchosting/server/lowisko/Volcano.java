package pl.mchosting.server.lowisko;

import java.util.List;

/** Wulkaniczna Grota: a smoking mountain with a cave that opens to the sea. */
final class Volcano implements Isle {

    private static final int X = Island.WULKAN.x;
    private static final int Z = Island.WULKAN.z;

    @Override
    public int height(int x, int z) {
        double away = Math.hypot(x - X, z - Z);
        return away > 60 ? NONE : Sea.LEVEL + (int) Math.floor(away < 20 ? 4 - away * 0.2 : (20 - away) * 0.6);
    }

    @Override
    public void build(Plan plan) {}

    @Override
    public List<Dock> docks() {
        return List.of(new Dock(Island.WULKAN, X + 16.5, Sea.LEVEL + 1, Z + 0.5, -90, X + 32.5, Z + 0.5, -90));
    }

    @Override
    public List<Stand> stands() {
        return List.of(
                new Stand(Role.RYBAK, Island.WULKAN, X + 0.5, Sea.LEVEL + 4, Z - 2.5, -90),
                new Stand(Role.WEDKARZ, Island.WULKAN, X + 0.5, Sea.LEVEL + 4, Z + 3.5, -90));
    }

    @Override
    public List<Sight> sights() {
        return List.of(new Sight(Island.WULKAN.id(), Island.WULKAN.label, Mark.WYSPA, X, Z, 105, 2000));
    }
}
