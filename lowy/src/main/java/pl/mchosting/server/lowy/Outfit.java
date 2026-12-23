package pl.mchosting.server.lowy;

import java.util.Set;

/** What a hunter's shots wear now: the extras that are switched on, all in one pattern. */
record Outfit(Set<ShotExtra> worn, ExtraStyle style) {

    static final Outfit PLAIN = new Outfit(Set.of(), ExtraStyle.ZYWIOL);

    boolean wears(ShotExtra extra) {
        return worn.contains(extra);
    }
}
