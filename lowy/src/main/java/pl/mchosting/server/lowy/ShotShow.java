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

    /** Told before the flight: the hunter's camera flies behind this shot. */
    default void followed() {}

    /** Told right before the hit: its hunter looks at the animal for so many ticks from now on. */
    default void watched(int ticks) {}

    /** The tick of the hit when it strikes hardest: the animal is thrown up and the hunter's view shakes. */
    int blow();

    /** How high the attack holds or throws the animal, {@code age} ticks into the hit. */
    default double lift(int age) {
        return ShotKit.hop(age - blow(), 1.1, THROWN);
    }

    /** Degrees the attack turns the animal in this tick of the hit. */
    default double spin(int age) {
        return age >= blow() && age < blow() + THROWN ? 360.0 / THROWN : 0;
    }

    /** Where the hunter's camera is while it follows the shot. */
    default View view() {
        return new View(4, .9, 4.4);
    }

    /** Ticks an animal thrown up by the blow is in the air. */
    int THROWN = 9;

    /**
     * The camera flies {@code behind} the shot and {@code above} it. From the hit animal it stands {@code room} blocks
     * and as many more as the animal is high.
     */
    record View(double behind, double above, double room) {}

    /** The shot in the air: where it left the hand, where it is, which way it flies (length 1) and how far in a tick. */
    record Flight(Vector3dc from, Vector3dc at, Vector3dc ahead, double speed, int age) {}

    /** The hit animal, and how the shot came: from where the hunter stands along {@code ahead}. */
    record Hit(Vector3dc feet, double width, double height, Vector3dc touch, Vector3dc ahead, double speed, int age) {

        Vector3d middle() {
            return new Vector3d(feet).add(0, height / 2, 0);
        }

        /** Just above the ground under the animal. */
        Vector3d floor() {
            return new Vector3d(feet).add(0, .12, 0);
        }

        /** A place {@code out} blocks from the animal: at angle 0 behind it as the hunter sees it. */
        Vector3d around(double angle, double out, double high) {
            double back = Math.atan2(ahead.z(), ahead.x()) + angle;
            return new Vector3d(feet).add(Math.cos(back) * out, high, Math.sin(back) * out);
        }

        /** The least radius of a ring around the animal that leaves {@code room} blocks to its body. */
        double reach(double room) {
            return width * .7 + room;
        }

        Hit at(int tick) {
            return new Hit(feet, width, height, touch, ahead, speed, tick);
        }
    }
}
