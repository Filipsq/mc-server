package pl.mchosting.server.lowisko;

/** Whether somebody who clicks at a house means its aquarium. Places are those of the {@link Plot}. Pure: it knows no Bukkit. */
final class Knock {

    /** So far away one can click it: also from the path in front of the house. */
    static final int SIGHT = 14;

    private Knock() {}

    /**
     * The glass, what holds it and the wall right around it, from every side.
     *
     * @param at the block somebody looks at
     */
    static boolean aquarium(House house, Harbour.Spot at) {
        return house.tank().filter(tank -> tank.frame(at.x(), at.y(), at.z())).isPresent();
    }

    /**
     * Whoever stands in front of their own house may click at any wall of it. Inside there are benches to sit on, and doors are for
     * walking.
     *
     * @param z where they stand
     */
    static boolean front(House house, Harbour.Spot at, double z) {
        String block = house.at(at.x(), at.y(), at.z());
        return at.y() > Harbour.DECK
                && !block.equals("air")
                && !block.equals("water")
                && !block.contains("_door[")
                && house.tank().filter(tank -> z < tank.front()).isPresent();
    }
}
