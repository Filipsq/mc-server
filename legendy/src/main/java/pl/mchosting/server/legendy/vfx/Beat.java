package pl.mchosting.server.legendy.vfx;

/** The moment of an attack a layer belongs to; its {@code start} counts from the tick that moment begins. */
public enum Beat {
    /** Wind-up: energy gathers. The layer is stretched over the real wind-up of the move. */
    PREPARE,
    /** The swing or shot leaves: the tick the move is released. */
    MOVE,
    /** The tick the first hit is applied. */
    CONTACT,
    /** Leftover energy after the last hit. The layer is stretched to the weapon's recovery. */
    FADE
}
