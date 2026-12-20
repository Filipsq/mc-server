package pl.mchosting.server.legendy;

/**
 * The open quick-access stands of {@link Colosseum#QUICK}: a 3x3 plate in the paving, a small anvil on one side and an
 * enchanting table (the magic book) on the other, and only air above. Built after the hatchery so the plates sit on the
 * flat ring in front of the eggs; a right click on the anvil opens the forge, on the book the companions menu.
 */
final class LobbyStands {
    static final String PLATE = "polished_tuff",
            HEART = "chiseled_tuff_bricks",
            ANVIL = "anvil",
            BOOK = "enchanting_table";

    static void build(LobbyCanvas c) {
        for (int i = 0; i < Colosseum.QUICK.length; i++) {
            Colosseum.Point p = Colosseum.QUICK[i];
            // A free path of one block all round the plate (the hatchery leaves this ring flat; this keeps it so).
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++) {
                    boolean plate = Math.abs(dx) < 2 && Math.abs(dz) < 2;
                    if (plate) c.set(p.x() + dx, 0, p.z() + dz, dx == 0 && dz == 0 ? HEART : PLATE);
                    for (int h = 1; h <= 4; h++) c.set(p.x() + dx, h, p.z() + dz, LobbyCanvas.AIR);
                }
            int[] a = Colosseum.quickAnvil(i);
            // The anvil's long side runs along the ring, so both of its faces can be reached from the paths around it.
            String along = LobbyPalette.facing(-a[1], a[0]);
            c.set(p.x() + a[0], 1, p.z() + a[1], ANVIL + "[facing=" + along + "]");
            c.set(p.x() - a[0], 1, p.z() - a[1], BOOK);
        }
    }

    private LobbyStands() {}
}
