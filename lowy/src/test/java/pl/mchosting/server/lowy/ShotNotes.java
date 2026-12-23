package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Plays an attack without a server, from the pulled string to the last tick of the hit, and notes what is drawn and
 * heard. Models are counted by tick: a key may stand for one model only.
 */
final class ShotNotes {

    static final Vector3dc AHEAD = new Vector3d(.6, 0, .8);

    private static final Vector3dc HAND = new Vector3d(0, 64, 0);
    private static final int FLIGHT_TICKS = 25;

    final Set<String> models = new TreeSet<>();
    final Set<String> sounds = new TreeSet<>();
    /** Ticks of the hit in which a sound starts. */
    final Set<Integer> heardInHit = new HashSet<>();

    private final Set<String> keys = new HashSet<>();
    private final Map<ShotStage.Eyes, Integer> seen = new EnumMap<>(ShotStage.Eyes.class);
    private int most;
    private double farthest;
    private int heard;
    private Vector3dc middle = HAND;

    private ShotNotes() {}

    /** The most models that somebody sees at once. */
    int most() {
        return most;
    }

    /** The farthest place that is drawn, over the ground from the shot or the animal. */
    double farthest() {
        return farthest;
    }

    /** Notes a whole attack of a weapon on an animal of this size, shot along {@code ahead}. */
    static ShotNotes of(ShotShow show, Weapon weapon, double width, double height, Vector3dc ahead) {
        ShotNotes notes = new ShotNotes();
        ShotStage stage = notes.new Stage(EnumSet.allOf(ShotStage.Eyes.class), "");
        for (int age = 0; age < 30; age++) {
            notes.tick();
            show.draw(stage, HAND, ahead, age, ShotShows.drawn(weapon, age));
        }
        Vector3d at = new Vector3d(HAND);
        for (int age = 0; age < FLIGHT_TICKS; age++) {
            notes.tick();
            notes.middle = new Vector3d(at);
            show.fly(stage, new ShotShow.Flight(HAND, at, ahead, 2.5, age));
            at = new Vector3d(ahead).mul(2.5).add(at);
        }
        // Shots along the tunnel hit animals on the ground, the others those that hang or fly above the hunter.
        Vector3d feet = new Vector3d(at.x, ahead.y() == 0 ? 58 : at.y, at.z);
        notes.middle = feet;
        Vector3d touch = new Vector3d(feet).add(0, height * Math.clamp(.6 - .6 * ahead.y(), 0, 1), 0);
        for (int age = 0; age <= show.hitTicks(); age++) {
            notes.tick();
            int before = notes.heard;
            show.hit(stage, new ShotShow.Hit(feet, width, height, touch, ahead, 2.5, age));
            if (notes.heard > before) {
                notes.heardInHit.add(age);
            }
        }
        return notes;
    }

    private void tick() {
        keys.clear();
        seen.clear();
    }

    private void at(Vector3dc place) {
        assertTrue(place.isFinite(), "a place that is no place");
        farthest = Math.max(farthest, Math.hypot(place.x() - middle.x(), place.z() - middle.z()));
    }

    /** What some eyes see of one painter. */
    private final class Stage implements ShotStage {

        private final Set<Eyes> eyes;
        private final String painter;

        Stage(Set<Eyes> eyes, String painter) {
            this.eyes = eyes;
            this.painter = painter;
        }

        @Override
        public ShotStage only(Eyes wanted) {
            Set<Eyes> left = EnumSet.copyOf(eyes);
            left.retainAll(Set.of(wanted));
            return new Stage(left, painter);
        }

        @Override
        public ShotStage apart(String other) {
            return new Stage(eyes, other);
        }

        @Override
        public void model(String key, String model, int colour, Vector3dc at, Quaternionfc turn, Vector3dc size) {
            assertTrue(keys.add(painter + key), "two models are called " + key);
            eyes.forEach(eye -> most = Math.max(most, seen.merge(eye, 1, Integer::sum)));
            assertTrue(turn.isFinite() && size.isFinite(), "a broken turn or size of " + key);
            assertTrue(size.x() >= 0 && size.y() >= 0 && size.z() >= 0, key + " is inside out");
            at(at);
            models.add(model);
        }

        @Override
        public void flicker(String key, String model, int colour, Vector3dc at, Quaternionfc turn, Vector3dc size) {
            model(key, model, colour, at, turn, size);
        }

        @Override
        public void sign(String key, String model, int colour, Vector3dc at, double size) {
            model(key, model, colour, at, new Quaternionf(), new Vector3d(size));
        }

        @Override
        public void dust(Vector3dc at, int colour, double size) {
            at(at);
        }

        @Override
        public void spark(Vector3dc from, Vector3dc to, int colour, int ticks) {
            at(from);
            at(to);
            assertTrue(ticks > 0, "a spark that takes no time");
        }

        @Override
        public void puff(Puff puff, Vector3dc at, Vector3dc speed) {
            at(at);
            assertTrue(speed.isFinite());
        }

        @Override
        public void crumbs(Crumb crumb, Vector3dc at, int count, double wide) {
            at(at);
            assertTrue(count > 0 && wide >= 0);
        }

        @Override
        public void sound(String key, double volume, double pitch) {
            heard++;
            sounds.add(key);
            assertTrue(volume > 0 && volume <= 1, key + " is as loud as " + volume);
            assertTrue(pitch >= .5 && pitch <= 2, "Minecraft cannot play " + key + " at " + pitch);
        }
    }
}
