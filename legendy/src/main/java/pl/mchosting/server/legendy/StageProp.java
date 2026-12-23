package pl.mchosting.server.legendy;

import java.util.regex.Pattern;

/**
 * One display of the hatching stage: from when to when it is there (ticks of the show), what it shows and where it is
 * at any moment. Pure.
 */
record StageProp(int from, int to, Looks looks, Motion motion) {
    /** What a display shows. */
    sealed interface Look permits Model, Words {}

    /** An item model of the resource pack, dyed in a colour (-1: as it is drawn). */
    record Model(String name, int color) implements Look {
        private static final Pattern EGG = Pattern.compile("legendy/egg\\d+");

        Model(String name) {
            this(name, -1);
        }

        /**
         * Whether the model looks at the eyes with its front, as it was drawn. The parts of companions and of the
         * rainbow egg are made for displays already, which show everything from behind.
         */
        boolean front() {
            return name.startsWith(StageScript.PATH) || EGG.matcher(name).matches();
        }
    }

    /** Letters of a font of the stage; {@code text} is ready for the display (see {@link StageText}). */
    record Words(String font, String text, int color) implements Look {}

    @FunctionalInterface
    interface Looks {
        Look at(int tick);
    }

    @FunctionalInterface
    interface Motion {
        StagePose at(int tick);
    }

    static StageProp of(int from, int to, Look look, Motion motion) {
        return new StageProp(from, to, tick -> look, motion);
    }
}
