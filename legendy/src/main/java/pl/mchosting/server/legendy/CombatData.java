package pl.mchosting.server.legendy;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.yaml.snakeyaml.Yaml;
import pl.mchosting.server.legendy.act.ActBook;
import pl.mchosting.server.legendy.act.GestureBook;
import pl.mchosting.server.legendy.combat.Armory;
import pl.mchosting.server.legendy.combat.Move;
import pl.mchosting.server.legendy.combat.WeaponSpec;
import pl.mchosting.server.legendy.vfx.Motifs;
import pl.mchosting.server.legendy.vfx.Swing;
import pl.mchosting.server.legendy.vfx.Timeline;

/**
 * The weapon catalogue, the effect book, the attacks of the companions and the alchemist's prices, read once from the
 * plugin's own files when it starts.
 */
final class CombatData {
    private static Armory armory;
    private static Map<String, Timeline> effects = Map.of();
    private static Motifs motifs;
    private static SfxBook sounds;
    private static Swing.Book swings;
    private static ActBook acts;
    private static GestureBook gestures;
    private static WarePrices prices;
    private static final Map<String, Timeline> attacks = new java.util.concurrent.ConcurrentHashMap<>();
    /** The files with the attacks of companions: the first fifteen, region by region, the ultimate ones and the pairs. */
    static final List<String> ACTS = List.of(
            "klasyka",
            "knieja",
            "wydmy",
            "zima",
            "glebiny",
            "grzyby",
            "bazalt",
            "jadeit",
            "geoda",
            "pioruny",
            "kres",
            "ultimate",
            "pary");

    private CombatData() {}

    /** Reads the files in {@code walka/}; a mistake in them stops the plugin early. */
    static void load() {
        armory = new Armory(read("walka/bronie.yml"));
        Map<String, Object> book = read("walka/efekty.yml");
        effects = Timeline.parseAll(book);
        motifs = Motifs.parse(book);
        sounds = SfxBook.parse(read("walka/dzwieki.yml"));
        swings = Swing.parse(read("walka/ruch.yml"));
        ActBook companions = new ActBook();
        for (String file : ACTS) companions.add(read("pomocnicy/ataki/" + file + ".yml"));
        acts = companions;
        gestures = new GestureBook(read("pomocnicy/gesty.yml"), Roster.GROUP);
        prices = new WarePrices(read("alchemik/ceny.yml"));
    }

    /** What the companions do while they stand about. */
    static GestureBook gestures() {
        if (armory == null) load();
        return gestures;
    }

    /** What the alchemist asks for his wares. */
    static WarePrices prices() {
        if (armory == null) load();
        return prices;
    }

    /** The attacks of the companions. */
    static ActBook acts() {
        if (armory == null) load();
        return acts;
    }

    /** Which weapon wears which motif. */
    static Motifs motifs() {
        if (armory == null) load();
        return motifs;
    }

    /**
     * The whole effect of one attack of a weapon: the effect the move names, dressed with the wind-up and the
     * trail of the weapon's motif. Null only when neither exists.
     */
    static Timeline attack(WeaponSpec weapon, Move move) {
        String motif = motifs().of(weapon.id());
        String slot = weapon.combo().contains(move)
                ? "basic"
                : move == weapon.heavy()
                        ? "heavy"
                        : move == weapon.ultimate()
                                ? "ultimate"
                                : move == weapon.skill1() ? "skill1" : move == weapon.skill2() ? "skill2" : "follow";
        String accent = "style_" + weapon.id() + "_" + slot;
        return attacks.computeIfAbsent(accent + "/" + move.vfx(), key -> {
            // Shields and heals have no swing to trail.
            boolean swings = move.shape() != Move.Shape.GUARD;
            Timeline joined = Timeline.join(
                    key,
                    effect(move.vfx()),
                    effect(accent),
                    motif == null ? null : effect(Motifs.prepare(motif)),
                    motif == null || !swings ? null : effect(Motifs.trail(motif)));
            return joined.layers().isEmpty() ? null : joined;
        });
    }

    /** The effect on an enemy hit by a weapon; the plain flash when its motif has none. */
    static Timeline hit(WeaponSpec weapon) {
        String motif = motifs().of(weapon.id());
        Timeline own = motif == null ? null : effect(Motifs.hit(motif));
        return own != null ? own : effect("hit");
    }

    /** The effect on the other enemies of the same attack: a smaller one, the plain flash when its motif has none. */
    static Timeline glance(WeaponSpec weapon) {
        String motif = motifs().of(weapon.id());
        Timeline own = motif == null ? null : effect(Motifs.glance(motif));
        return own != null ? own : effect("hit");
    }

    /** What an attack leaves on every enemy it strikes: chains around a stunned one, for example; null for most. */
    static Timeline onEnemy(Move move) {
        return effect(move.vfx() + Motifs.ON_ENEMY);
    }

    /** What an attack stretches from enemy to enemy as it leaps between them; null for the plain bolt. */
    static Timeline leap(Move move) {
        return effect(move.vfx() + Motifs.LEAP);
    }

    /** The explosion of a weapon's projectile: its own when its motif has one, otherwise the one weapons share. */
    static Timeline burst(WeaponSpec weapon) {
        String motif = motifs().of(weapon.id());
        Timeline own = motif == null ? null : effect(Motifs.burst(motif));
        return own != null ? own : effect("burst");
    }

    /** What is seen where a projectile bounces or turns back; null for weapons whose motif shows nothing there. */
    static Timeline turn(WeaponSpec weapon) {
        String motif = motifs().of(weapon.id());
        return motif == null ? null : effect(Motifs.turn(motif));
    }

    /**
     * What is left for a moment of a projectile that did not burst, in the wall it ran into or in the air where its
     * range was over; null for weapons whose motif shows nothing there.
     */
    static Timeline end(WeaponSpec weapon, boolean wall) {
        String motif = motifs().of(weapon.id());
        return motif == null ? null : effect(wall ? Motifs.stuck(motif) : Motifs.spent(motif));
    }

    /** The sounds of the attacks that have recordings of their own. */
    static SfxBook sounds() {
        if (armory == null) load();
        return sounds;
    }

    /** How the weapons that strike in the player's own hands move. */
    static Swing.Book swings() {
        if (armory == null) load();
        return swings;
    }

    static Armory armory() {
        if (armory == null) load();
        return armory;
    }

    /** The effect of that name, or null when the book has none (the attack then plays without it). */
    static Timeline effect(String name) {
        if (armory == null) load();
        return effects.get(name);
    }

    /** Every effect of the book, for checks that the resource pack has what the effects ask for. */
    static java.util.Collection<Timeline> effects() {
        if (armory == null) load();
        return effects.values();
    }

    private static <K> Map<K, Object> read(String path) {
        try (InputStream in = CombatData.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) throw new IllegalStateException("Missing " + path);
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                return new Yaml().load(reader);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
