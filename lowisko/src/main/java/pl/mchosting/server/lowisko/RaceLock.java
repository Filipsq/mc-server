package pl.mchosting.server.lowisko;

import java.util.Optional;

/** Why a player cannot race on a {@link Track} yet. The tracks open one after the other, on the way through the game. */
enum RaceLock {
    /** None of their boats gets to the waters it lies in. */
    BOAT {
        @Override
        String line(Track track) {
            return "Potrzebna łódka: " + Edge.helps(track.island.water).label;
        }

        @Override
        String words(Track track) {
            return "Tu da radę " + Edge.helps(track.island.water).label + " albo mocniejsza łódka.";
        }
    },

    /** They have not been to its island. */
    PLACE {
        @Override
        String line(Track track) {
            return "Najpierw odkryj wyspę!";
        }

        @Override
        String words(Track track) {
            return "Najpierw odkryj wyspę " + track.island.label + ". Dopłyń tam swoją łódką.";
        }
    },

    /** They have never got to the finish of the track before it. A medal is not needed. */
    BEFORE {
        @Override
        String line(Track track) {
            return "Najpierw: " + before(track).label;
        }

        @Override
        String words(Track track) {
            return "Najpierw dopłyń do mety: " + before(track).label + ".";
        }
    };

    /** Short, for one line in the window. */
    abstract String line(Track track);

    abstract String words(Track track);

    /** What is still in the way; nothing if the track is open. Whoever has raced on one can always do it again. */
    static Optional<RaceLock> of(Journal journal, Track track) {
        if (sailed(journal, track)) {
            return Optional.empty();
        }
        if (journal.boats.stream().noneMatch(boat -> boat.sails(track.island.water))) {
            return Optional.of(BOAT);
        }
        if (!Voyage.knows(journal, track.island)) {
            return Optional.of(PLACE);
        }
        return track.ordinal() == 0 || sailed(journal, before(track)) ? Optional.empty() : Optional.of(BEFORE);
    }

    private static boolean sailed(Journal journal, Track track) {
        return journal.races.best(track).isPresent()
                || journal.races.medal(track).isPresent();
    }

    private static Track before(Track track) {
        return Track.values()[track.ordinal() - 1];
    }
}
