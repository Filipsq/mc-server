package pl.mchosting.server.lowisko;

import java.util.List;

/**
 * A place on an island where an animal turns up. The table was picked from the ground a player can walk to from the pier, far
 * from the next one and with a wide view around; {@code StrayTest} walks there. Nothing is buried there and nobody works there.
 *
 * @param x the block it sits on; {@code y} is the height of its paws
 */
record Haunt(Island island, int x, int y, int z) {

    static final List<Haunt> ALL = List.of(
            new Haunt(Island.PORT, -2, 64, -1),
            new Haunt(Island.PORT, 63, 67, -15),
            new Haunt(Island.PORT, 33, 64, 41),
            new Haunt(Island.PORT, 24, 68, -34),
            new Haunt(Island.PORT, -38, 64, -9),
            new Haunt(Island.PORT, 32, 64, 7),
            new Haunt(Island.PORT, 52, 68, 26),
            new Haunt(Island.PORT, 7, 63, -22),
            new Haunt(Island.ZATOKA, -265, 69, 196),
            new Haunt(Island.ZATOKA, -300, 64, 133),
            new Haunt(Island.ZATOKA, -319, 64, 202),
            new Haunt(Island.ZATOKA, -270, 64, 162),
            new Haunt(Island.ZATOKA, -269, 64, 120),
            new Haunt(Island.ZATOKA, -237, 64, 188),
            new Haunt(Island.ZATOKA, -293, 66, 195),
            new Haunt(Island.ZATOKA, -291, 64, 151),
            new Haunt(Island.FIORD, -349, 63, -248),
            new Haunt(Island.FIORD, -381, 64, -289),
            new Haunt(Island.FIORD, -385, 63, -253),
            new Haunt(Island.FIORD, -369, 64, -241),
            new Haunt(Island.FIORD, -391, 64, -278),
            new Haunt(Island.FIORD, -340, 63, -237),
            new Haunt(Island.FIORD, -356, 64, -238),
            new Haunt(Island.FIORD, -374, 63, -252),
            new Haunt(Island.WULKAN, -616, 64, 121),
            new Haunt(Island.WULKAN, -647, 64, 154),
            new Haunt(Island.WULKAN, -652, 64, 107),
            new Haunt(Island.WULKAN, -580, 64, 121),
            new Haunt(Island.WULKAN, -632, 64, 107),
            new Haunt(Island.WULKAN, -602, 64, 125),
            new Haunt(Island.WULKAN, -591, 64, 124),
            new Haunt(Island.WULKAN, -622, 64, 113),
            new Haunt(Island.MIASTO, -699, 64, -221),
            new Haunt(Island.MIASTO, -709, 76, -258),
            new Haunt(Island.MIASTO, -683, 76, -237),
            new Haunt(Island.MIASTO, -700, 76, -237),
            new Haunt(Island.MIASTO, -690, 64, -209),
            new Haunt(Island.MIASTO, -704, 64, -207),
            new Haunt(Island.MIASTO, -709, 76, -246),
            new Haunt(Island.MIASTO, -692, 64, -231));

    static List<Haunt> of(Island island) {
        return ALL.stream().filter(haunt -> haunt.island == island).toList();
    }

    double away(double toX, double toZ) {
        return Math.hypot(toX - x - 0.5, toZ - z - 0.5);
    }
}
