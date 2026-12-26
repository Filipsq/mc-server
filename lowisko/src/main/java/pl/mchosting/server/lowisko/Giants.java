package pl.mchosting.server.lowisko;

import java.util.List;

/** The big fish of the sea: where they swim, how they are caught and how they jump. */
final class Giants implements Part, Shoal {

    private final LowiskoPlugin game;

    Giants(LowiskoPlugin game) {
        this.game = game;
    }

    @Override
    public List<Shadow> near(double x, double z, double range) {
        return List.of();
    }
}
