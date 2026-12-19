package pl.mchosting.server.kosmetyki;

/** The ways a thing for the back is put on a player. */
enum BackMount {
    /** A 3D item kept behind the shoulders by the plugin; it swings like cloth. */
    CAPE,
    /** A 3D item kept on the back by the plugin; stiff. */
    PACK,
    /**
     * Drawn by the game itself where an elytra would be (the "wings" layer of the shown chest
     * item): it sits on the body exactly, folds when standing and spreads when sneaking.
     */
    WINGS,
    /** Two 3D items, a left and a right wing, held at the shoulder blades and moved by the plugin. */
    WINGS3D
}
