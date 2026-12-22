package pl.mchosting.server.lowy;

import org.joml.Vector3d;
import org.joml.Vector3dc;

/** The attack of one weapon: what flies out of it and what happens where it hits. One show is one shot. */
interface ShotShow {

    /**
     * Draws the hunter getting ready: {@code hand} is where the shot will leave from and {@code drawn} grows from 0
     * to 1. Weapons that shoot at a click have nothing to draw here.
     */
    default void draw(ShotStage stage, Vector3dc hand, Vector3dc ahead, int age, double drawn) {}

    /** Draws the shot in the air. */
    void fly(ShotStage stage, Flight flight);

    /** Draws the hit, from age 0 to {@link #hitTicks()}. */
    void hit(ShotStage stage, Hit hit);

    /** Ticks the hit is drawn for. */
    int hitTicks();

    /** The tick of the hit when it strikes hardest: the animal is thrown up and the hunter's view shakes. */
    int blow();

    /** The shot in the air: where it is, which way it flies (length 1) and how far it gets in a tick. */
    record Flight(Vector3dc at, Vector3dc ahead, double speed, int age) {}

    /** The hit animal, and how the shot came: from where the hunter stands along {@code ahead}. */
    record Hit(Vector3dc feet, double width, double height, Vector3dc touch, Vector3dc ahead, double speed, int age) {

        Vector3d middle() {
            return new Vector3d(feet).add(0, height / 2, 0);
        }
    }
}
