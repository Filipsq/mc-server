package pl.mchosting.server.legendy.act;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import pl.mchosting.server.legendy.act.Track.Channel;
import pl.mchosting.server.legendy.vfx.Layer;
import pl.mchosting.server.legendy.vfx.Quality;
import pl.mchosting.server.legendy.vfx.Timeline;

/** What every attack of a companion has to keep to ({@code docs/legendy-ataki-kompanow.md}), in words when it does not. */
public final class ActRules {
    /** Latest tick of the first blow, and the longest attack of a level without upgrades and with all of them. */
    private static final int FIRST = 16, SHORT = 34, LONG = 76;
    /** Most models at a time: main shapes (lod: low), and all of them. */
    private static final int MAIN = 26, ALL = 44;
    /** Enemies counted for what is seen on everyone a blow reaches. */
    private static final int STRUCK = 3;

    private ActRules() {}

    /**
     * Everything that is wrong with the six attacks of a companion.
     *
     * @param shape tells whether the resource pack has a shape
     */
    public static List<String> broken(ActBook book, int hero, Predicate<String> shape) {
        Set<String> wrong = new LinkedHashSet<>();
        for (int outcome = 0; outcome < book.outcomes(hero); outcome++)
            for (int stars = 0; stars < ActBook.LEVELS; stars++) {
                Act act = book.of(hero, stars, outcome);
                String who = hero + " " + act.name() + ", level " + (stars + 1) + ", outcome " + outcome + ": ";
                for (String fault : broken(act, stars, shape)) wrong.add(who + fault);
                if (stars > 0 && same(act, book.of(hero, stars - 1, outcome)))
                    wrong.add(who + "nothing new compared to the level before");
            }
        return List.copyOf(wrong);
    }

    private static List<String> broken(Act act, int stars, Predicate<String> shape) {
        List<String> wrong = new ArrayList<>();
        int first = act.hits().getFirst().tick();
        if (first > FIRST) wrong.add("the first blow lands on tick " + first + ", at most " + FIRST);
        if (stars == 0 && act.end() > SHORT) wrong.add("takes " + act.end() + " ticks, at most " + SHORT);
        if (act.end() > LONG) wrong.add("takes " + act.end() + " ticks, at most " + LONG);
        if (act.hits().size() > 8) wrong.add(act.hits().size() + " blows, at most 8");
        if (act.name().length() > 26) wrong.add("its name is longer than 26 letters");
        if (act.look().length() > 62) wrong.add("its look is longer than 62 letters: " + act.look());
        if (act.radius() < 1.2 || act.radius() > 4.4)
            wrong.add("strikes " + act.radius() + " blocks around, 1.2 to 4.4");
        if (act.struck().layers().isEmpty()) wrong.add("nothing is seen on an enemy it strikes (struck)");
        if (act.basic().layers().isEmpty()) wrong.add("its own shots cannot be seen (basic, at: path)");
        if (act.tap().layers().isEmpty()) wrong.add("nothing is seen where its own shots land (basic, at: origin)");
        if (act.notes().size() < 2) wrong.add("needs at least two sounds");
        for (Act.Hit hit : act.hits()) {
            if (!seen(act, hit.tick())) wrong.add("nothing appears at the enemy with the blow of tick " + hit.tick());
            if (act.notes().stream().noneMatch(n -> Math.abs(n.tick() - hit.tick()) <= 3))
                wrong.add("no sound within 3 ticks of the blow of tick " + hit.tick());
        }
        boolean two = !act.pair().isEmpty();
        if (!moves(act.body()) && !(two && moves(act.pair().getFirst()))) wrong.add("its body does not move");
        if (two && !moves(act.pair().getLast())) wrong.add("the second of the two only stands there (two)");
        for (Timeline part : List.of(act.show(), act.flights(), act.struck(), act.basic(), act.tap()))
            for (Layer layer : part.layers()) check(layer, shape, wrong);
        for (Act.Beam beam : act.beams()) check(beam.layer(), shape, wrong);
        for (Layer layer : act.show().layers())
            if (layer.start() > act.end()) wrong.add(layer.model() + " begins after the attack is over");
        for (Quality quality : List.of(Quality.LOW, Quality.ULTRA)) {
            int most = 0, when = 0;
            for (int tick = 0; tick <= act.end() + 20; tick++) {
                int now = models(act, tick, quality);
                if (now > most) {
                    most = now;
                    when = tick;
                }
            }
            int limit = quality == Quality.LOW ? MAIN : ALL;
            if (most > limit)
                wrong.add(most + " models at once on tick " + when + " on " + quality + ", at most " + limit);
        }
        return wrong;
    }

    private static boolean moves(Track track) {
        for (Channel channel : Channel.values()) if (track.moves(channel)) return true;
        return false;
    }

    /** Something begins at the enemy just before a blow lands, or arrives there with it. */
    private static boolean seen(Act act, int tick) {
        for (Layer layer : act.show().layers())
            if ((layer.anchor() == Layer.Anchor.TARGET
                            || layer.anchor() == Layer.Anchor.SKY
                            || layer.anchor() == Layer.Anchor.SELF)
                    && layer.start() >= tick - 4
                    && layer.start() <= tick + 1) return true;
        for (Shot shot : act.shots()) if (Math.abs(shot.end() - tick) <= 2) return true;
        for (Act.Beam beam : act.beams())
            if (beam.layer().start() <= tick && beam.layer().end() >= tick) return true;
        return false;
    }

    private static void check(Layer layer, Predicate<String> shape, List<String> wrong) {
        if (layer.isParticle()) {
            if (layer.particle().equals("element")) return;
            try {
                Class<?> data = org.bukkit.Particle.valueOf(layer.particle().toUpperCase(java.util.Locale.ROOT))
                        .getDataType();
                if (data != Void.class && data != org.bukkit.Particle.DustOptions.class)
                    wrong.add("the particle " + layer.particle() + " needs data");
            } catch (IllegalArgumentException unknown) {
                wrong.add("no such particle: " + layer.particle());
            }
        } else if (!layer.isGround()) {
            if (!shape.test(layer.model())) wrong.add("the pack has no shape " + layer.model());
            // A name such as star_1 may be the first fade step of a shape instead of a shape.
            else if (layer.fade() > 0 && !shape.test(layer.model() + "_" + (Layer.FADE_STEPS - 1)))
                wrong.add("the shape " + layer.model() + " cannot fade");
        }
    }

    /** Models of an attack that are there on a tick. */
    private static int models(Act act, int tick, Quality quality) {
        int now = 0;
        for (Layer layer : act.show().layers()) {
            if (!quality.shows(layer.lod()) || layer.isParticle()) continue;
            if (layer.isLeft()) {
                // Dropped for eight ticks, each for its own life.
                for (int at = layer.start(); at < layer.start() + 8; at += layer.every())
                    if (tick >= at && tick <= at + layer.life()) now += layer.copies();
            } else if (tick >= layer.start() && tick <= layer.end()) now += layer.copies();
        }
        for (Shot shot : act.shots())
            for (Layer layer : act.flights().flight(shot.lane()).layers()) {
                if (!quality.shows(layer.lod()) || layer.isParticle()) continue;
                if (layer.isLeft()) {
                    for (int at = shot.start(); at <= shot.end(); at += layer.every())
                        if (tick >= at && tick <= at + layer.life()) now += layer.copies();
                } else if (tick >= shot.start() && tick <= shot.end()) now += layer.copies();
            }
        for (Act.Beam beam : act.beams())
            if (quality.shows(beam.layer().lod())
                    && tick >= beam.layer().start()
                    && tick <= beam.layer().end()) now += beam.layer().copies();
        for (Act.Hit hit : act.hits())
            for (Layer layer : act.struck().layers())
                if (quality.shows(layer.lod())
                        && !layer.isParticle()
                        && tick >= hit.tick() + layer.start()
                        && tick <= hit.tick() + layer.end()) now += layer.copies() * STRUCK;
        return now;
    }

    /** True when an upgrade changes nothing but the numbers. */
    private static boolean same(Act act, Act before) {
        return act.hits().equals(before.hits())
                && act.shots().size() == before.shots().size()
                && act.beams().size() == before.beams().size()
                && act.notes().size() == before.notes().size()
                && act.show().layers().size() == before.show().layers().size()
                && act.flights().layers().size() == before.flights().layers().size()
                && act.struck().layers().size() == before.struck().layers().size();
    }
}
