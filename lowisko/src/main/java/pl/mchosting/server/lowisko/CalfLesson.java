package pl.mchosting.server.lowisko;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.util.Vector;

/**
 * A little Lewiatan leaps out of the sea, wants a fish, becomes a friend and leads the way: under the planks and over the pier
 * to the fisherman, before the bow out to the sea, and in the end its mother comes to take it home. It shows where to go, so
 * there are hardly any arrows.
 */
final class CalfLesson extends Lesson {

    private enum Act {
        /** It leaps, comes near and asks to play. */
        HELLO,
        /** The first fish and the second one. */
        FIRST,
        SECOND,
        /** It wants a fish and gives one. */
        FRIEND,
        /** To the fisherman. */
        RUN,
        SALE,
        RAFT,
        RACE,
        /** Out at sea. */
        BIG,
        GOODBYE,
        OVER
    }

    /** The name is a proposal; Fiq has the last word. */
    private static final String NAME = "Chlapek";

    /** Where it looks at whoever stands at the end of the pier, where it comes to be fed, and where a float usually falls. */
    private static final double LOOKS = -44.9;

    private static final double BEGS = -44.4;
    private static final double PLAYS = -49.5;
    private static final double MIDDLE = 0.5;

    private static final double WEST = -Math.PI / 2;

    /** Its way beside the pier, and where that ends near the fisherman. */
    private static final double LANE = -6.9;

    private static final double QUAY = 4.5;
    private static final double BERTH = -6.2;
    private static final double FISHERMAN_X = 15.5;
    private static final double FISHERMAN_Z = -6.5;

    /** The way along the pier, for somebody who has stood there for so long. */
    private static final List<Vector> PIER =
            List.of(new Vector(-36, 64.08, 0.5), new Vector(8.5, 64.08, 0.5), new Vector(14.5, 64.08, -4.5));

    private static final int LOST = 160;

    /** Ticks in which nothing happens until the plate at the top helps. */
    private static final int HELPS = 100;

    /** How far under the planks it swims. */
    private static final double UNDER = 1.75;

    /** Where the player is when it takes a run-up to leap over the pier, and where it leaps. */
    private static final double RUNS_UP = -21;

    private static final double LEAPS = 0;

    /** Ticks from the cast to the bite, and how long it lets itself be asked before it helps itself. */
    private static final int BITES = 60;

    private static final int PATIENCE = 20 * 15;

    /** From the berth around the end of the pier and the rocks out to the open sea. */
    private static final CalfWay OUT = new CalfWay(
            new double[] {-14.5, -9.5},
            new double[] {-26, -14},
            new double[] {-38, -15.5},
            new double[] {-48, -13},
            new double[] {-62, -11},
            new double[] {-138, -11});

    /** So many blocks after its beginning it is behind the ship of the tavern, and there is water on both sides. */
    private static final double ROOM = 52;

    /** Whoever rests on the raft has the little one here: where neither the mast nor the ropes are before it. */
    static final Hull.View CLEAR = new Hull.View(36, 0);

    /** The end of the race. */
    private static final double SEA = -138;

    /** How many times as fast the raft is behind it, and how near it has to be for that. */
    private static final double WAKE = 1.8;

    private static final double NEAR = 15;

    private final CalfFriend calf;
    private Act act = Act.HELLO;

    /** Ticks in this act, and in a part of it. */
    private int clock;

    private int part;
    private int since;

    /** Ticks since the line went out or a bite was missed, 0 while the rod rests. */
    private int line;

    private boolean bitten;
    private boolean met;
    private int cheers;
    private int hops;
    private boolean weaves;

    /** What the plate at the top would say, and for how long nothing has happened. */
    private int helpStep;

    private String help = "";
    private int rests;
    private double wasX;
    private double wasZ;
    private CalfTreat treat;
    private CalfMother mother;

    CalfLesson(LowiskoPlugin game, Player player, Journal journal) {
        super(game, player, journal);
        calf = new CalfFriend(game, player);
    }

    @Override
    boolean tick() {
        clock++;
        since++;
        switch (act) {
            case HELLO -> hello();
            case FIRST -> fish(1, Act.SECOND);
            case SECOND -> second();
            case FRIEND -> friend();
            case RUN -> run();
            case SALE -> sale();
            case RAFT -> raft();
            case RACE -> race();
            case BIG -> big();
            case GOODBYE -> goodbye();
            case OVER -> {
                bar.say(8, "Chlapek niedługo wróci!");
                return clock < 110;
            }
        }
        calf.tick();
        helps();
        return true;
    }

    /** What to do now, for whoever does nothing: the plate at the top never speaks at the same time as the little one. */
    private void hint(int step, String words) {
        if (!words.equals(help)) {
            help = words;
            helpStep = step;
            rests = 0;
        }
    }

    private void helps() {
        boolean goes = Math.hypot(player.getX() - wasX, player.getZ() - wasZ) > 0.05;
        wasX = player.getX();
        wasZ = player.getZ();
        rests = goes && (act == Act.RUN || act == Act.RACE) ? 0 : rests + 1;
        Angler angler = angler();
        if (help.isEmpty() || rests < HELPS || calf.talks() || angler.busy() || angler.shows() || angler.away()) {
            bar.hide();
        } else {
            bar.say(helpStep, help);
        }
        if (act == Act.RUN) {
            arrows.lay(rests < LOST ? List.of() : PIER, 1);
        }
    }

    @Override
    Optional<Species> wants() {
        return switch (act) {
            case HELLO, FIRST -> Optional.of(Species.SLEDZ);
            case SECOND -> Optional.of(Species.OKON);
            case BIG -> Optional.of(Species.NAJEZKA);
            default -> Optional.empty();
        };
    }

    private void go(Act next) {
        act = next;
        clock = 0;
        next(0);
        line = 0;
        bitten = false;
        hint(0, "");
    }

    private void next(int now) {
        part = now;
        since = 0;
    }

    private void looksAtMe() {
        calf.swim.watch(player.getX(), player.getZ());
    }

    // ---------------------------------------------------------------- the end of the pier

    private void hello() {
        CalfSwim swim = calf.swim;
        looksAtMe();
        if (clock == 8 || clock == 14 || clock == 20) {
            Location at = new Location(player.getWorld(), -51, Vessel.WATER + 0.1, -2.5);
            player.spawnParticle(Particle.BUBBLE_POP, at, 14, 0.7, 0.03, 0.7, 0.03);
            player.spawnParticle(Particle.FISHING, at, 8, 0.3, 0, 0.3, 0.08);
            player.playSound(player, Sound.ENTITY_FISH_SWIM, SoundCategory.NEUTRAL, 0.9f, 1.1f);
        }
        if (clock == 22) {
            calf.appear(-52.4, -7.4, 0.5, 2);
            swim.swim(-50.5, -4, 0.4);
            swim.leap(-46.4, 3.4, 4.1, 32, 0);
            calf.enjoys(46);
        }
        if (clock == 34) {
            calf.chirps(1.7f);
        }
        if (clock == 62) {
            swim.dive(0);
            swim.stand(LOOKS, MIDDLE, 0.36);
            hint(1, "Zarzuć wędkę: prawy przycisk");
        }
        if (clock > 62 && part == 0 && swim.looks()) {
            next(met ? 2 : 1);
            met = true;
        }
        if (part == 1 && since == 8) {
            swim.feels(CalfSwim.Mood.GLAD);
            calf.introduce(NAME, CalfFriend.Picture.SELF, 54, "Hej, hej!", "Bawimy się?");
        }
        if (part == 1 && since == 66) {
            next(2);
        }
        if (part == 2 && since == 2) {
            swim.feels(CalfSwim.Mood.ASKS);
            calf.say(CalfFriend.Picture.ROD, 70, "Zarzuć wędkę!", "prawy przycisk");
        }
        if (part == 2 && since == 76) {
            swim.feels(CalfSwim.Mood.CALM);
            swim.circle(PLAYS, MIDDLE, 1.9, 0.26);
        }
        if (part == 2 && since == 190) {
            swim.stand(LOOKS, MIDDLE, 0.36);
            next(0);
        }
        if (!angler().idle()) {
            go(Act.FIRST);
        }
    }

    /** From the cast to the end of the card, so often until there are so many fish. */
    private void fish(int many, Act then) {
        Angler angler = angler();
        CalfSwim swim = calf.swim;
        looksAtMe();
        if (angler.shows()) {
            line = 0;
            if (part != 9) {
                next(9);
            }
            if (since == 6) {
                calf.appear(-49.5, -3.4, 0.2, 2.2);
                swim.feels(CalfSwim.Mood.GLAD);
                swim.leap(-48.6, -1.6, 3.1, 28, 1);
                calf.enjoys(40);
            }
            if (since == 46) {
                swim.stand(LOOKS, MIDDLE - 1.2, 0.3);
            }
            return;
        }
        if (journal.caught >= many) {
            go(then);
            return;
        }
        if (angler.idle()) {
            if (line > 0) {
                // It got away, or the line came in again.
                line = 0;
                calf.appear(PLAYS, MIDDLE, 1.5, 2.5);
                swim.stand(LOOKS, MIDDLE, 0.3);
                swim.feels(CalfSwim.Mood.ASKS);
                calf.say(CalfFriend.Picture.ROD, 60, "Zarzuć wędkę!", "Jeszcze raz!");
                hint(act == Act.FIRST ? 1 : 2, "Zarzuć wędkę: prawy przycisk");
            }
            return;
        }
        chase();
    }

    /** The line is out: it hunts a fish to the float and is gone before that bites. */
    private void chase() {
        Angler angler = angler();
        CalfSwim swim = calf.swim;
        line++;
        hint(0, "");
        if (line == 1) {
            calf.hush();
        }
        angler.hasten(BITES);
        if (angler.busy()) {
            // The sign in the middle of the screen says what to do now.
            bitten = angler.bites();
            calf.hush();
            calf.hide();
            return;
        }
        FishHook hook = player.getFishHook();
        if (hook == null) {
            return;
        }
        if (bitten) {
            // Too late: it goes and hunts the next one.
            bitten = false;
            line = 1;
        }
        if (!calf.there() && line < 10) {
            calf.appear(hook.getX() - 2, hook.getZ() - 2, 0.6, 1.2);
        }
        if (line == 10) {
            swim.dive(0);
            swim.feels(CalfSwim.Mood.CALM);
            calf.say(
                    act == Act.BIG
                            ? CalfFriend.Picture.URCHIN
                            : act == Act.SECOND ? CalfFriend.Picture.PERCH : CalfFriend.Picture.HERRING,
                    34,
                    "Gonię rybkę!");
        }
        if (line >= 10 && line < 46) {
            swim.circle(hook.getX(), hook.getZ(), 2.4, 0.4);
        }
        if (line == 40) {
            swim.dive(3.4);
        }
        if (line == 62) {
            calf.hide();
        }
    }

    private void second() {
        CalfSwim swim = calf.swim;
        if (clock == 1) {
            if (!calf.there()) {
                calf.appear(PLAYS, MIDDLE, 1.5, 2);
            }
            swim.dive(0);
            swim.stand(LOOKS, MIDDLE, 0.36);
            swim.feels(CalfSwim.Mood.GLAD);
            hint(2, "Zarzuć wędkę: prawy przycisk");
        }
        if (clock == 8 && line == 0) {
            if (met) {
                calf.say(CalfFriend.Picture.HERRING, 60, "Brawo!", "Jeszcze jedną!");
            } else {
                met = true;
                calf.introduce(NAME, CalfFriend.Picture.HERRING, 60, "Brawo!", "Jeszcze jedną!");
            }
        }
        if (clock == 70 && line == 0 && angler().idle()) {
            swim.feels(CalfSwim.Mood.CALM);
            swim.circle(PLAYS, MIDDLE, 1.9, 0.26);
        }
        fish(2, Act.FRIEND);
    }

    // ---------------------------------------------------------------- a friend

    private void friend() {
        CalfSwim swim = calf.swim;
        looksAtMe();
        switch (part) {
            case 0 -> {
                if (since == 1) {
                    if (!calf.there()) {
                        calf.appear(PLAYS, MIDDLE, 1.5, 2);
                    }
                    swim.dive(0);
                    swim.stand(BEGS, MIDDLE, 0.36);
                    swim.feels(CalfSwim.Mood.ASKS);
                    hint(3, "Kliknij Chlapka i daj mu rybę");
                }
                if (since >= 12) {
                    boolean perch = cheapest().species().equals(Species.OKON.id());
                    calf.say(
                            perch ? CalfFriend.Picture.PERCH : CalfFriend.Picture.HERRING,
                            20,
                            "Dasz mi rybkę?",
                            "Kliknij mnie!");
                }
                if (since > PATIENCE) {
                    feed();
                }
            }
            case 1 -> {
                if (!treat.tick()) {
                    treat = null;
                    next(2);
                    swim.feels(CalfSwim.Mood.GLAD);
                    calf.say(CalfFriend.Picture.SELF, 50, "Mniam, mniam!", "Lubię Cię!");
                }
            }
            case 2 -> {
                if (since == 34) {
                    swim.leap(BEGS - 1.4, MIDDLE - 0.4, 2.7, 26, 1);
                    calf.enjoys(40);
                }
                if (since == 68) {
                    swim.feels(CalfSwim.Mood.CALM);
                    swim.stand(BEGS - 0.4, MIDDLE, 0.3);
                    calf.say(CalfFriend.Picture.TROUT, 44, "Teraz ja!", "To dla Ciebie!");
                }
                if (since == 104) {
                    swim.dive(2.6);
                    swim.swim(BEGS - 3, MIDDLE, 0.3);
                }
                if (since == 128) {
                    swim.leap(BEGS - 4.6, MIDDLE - 2, 2.6, 26, 0);
                }
                if (since == 137) {
                    Location water = new Location(
                            player.getWorld(), swim.x(), Vessel.WATER + 0.06, swim.z(), player.getYaw(), 0);
                    angler().gift(Species.PSTRAG, water);
                    keeps();
                }
                if (since == 166) {
                    swim.dive(0);
                    swim.stand(LOOKS, MIDDLE - 1.4, 0.3);
                }
                if (since > 140 && !angler().shows()) {
                    go(Act.RUN);
                }
            }
            default -> {}
        }
    }

    /** A present is not for sale. */
    private void keeps() {
        List<Catch> net = journal.net;
        for (int i = net.size() - 1; i >= 0; i--) {
            if (net.get(i).species().equals(Species.PSTRAG.id())) {
                net.set(i, net.get(i).star(true));
                return;
            }
        }
    }

    private Catch cheapest() {
        return journal.net.stream()
                .filter(fish -> !fish.star())
                .min(Comparator.comparingLong(Catch::value))
                .orElseThrow();
    }

    /** The cheapest fish flies into its mouth. */
    private void feed() {
        hint(0, "");
        Catch given = cheapest();
        journal.net.remove(given);
        calf.hush();
        calf.enjoys(CalfTreat.FLIES + 40);
        treat = new CalfTreat(game, player, calf, given);
        next(1);
    }

    @Override
    boolean uses() {
        if (act != Act.FRIEND) {
            return act == Act.RUN && part == 0;
        }
        if (part != 0) {
            return true;
        }
        Location eye = player.getEyeLocation();
        Vector way = new Vector(calf.swim.headX(), calf.swim.headY(), calf.swim.headZ()).subtract(eye.toVector());
        if (calf.swim.looks() && way.angle(eye.getDirection()) < 0.6) {
            feed();
        }
        return true;
    }

    // ---------------------------------------------------------------- to the fisherman

    private void run() {
        CalfSwim swim = calf.swim;
        double x = player.getX();
        if (away(FISHERMAN_X, FISHERMAN_Z) < 4.5) {
            if (part < 5) {
                // By some other way.
                calf.appear(QUAY - 1, LANE - 0.5, 1.5, 1.5);
                swim.stand(QUAY, BERTH, 0.3);
            }
            go(Act.SALE);
            return;
        }
        switch (part) {
            // "Follow me", and under the planks.
            case 0 -> {
                looksAtMe();
                if (since == 1) {
                    swim.dive(0);
                    swim.stand(BEGS, MIDDLE, 0.36);
                    hint(4, "Obróć się i biegnij za Chlapkiem");
                }
                if (since == 8) {
                    swim.feels(CalfSwim.Mood.GLAD);
                    calf.say(CalfFriend.Picture.SELF, 40, "Chodź za mną!");
                }
                if (since == 30) {
                    calf.hush();
                    swim.feels(CalfSwim.Mood.CALM);
                    swim.dive(UNDER);
                    swim.swim(-20, MIDDLE, 0.8);
                    next(1);
                }
            }
            case 1 -> {
                knocks();
                if (swim.x() > -23.6) {
                    // Between two piles.
                    swim.swim(-20.3, -8, 0.6);
                    next(2);
                }
            }
            case 2 -> {
                knocks();
                if (swim.z() < -5) {
                    swim.dive(0);
                    swim.leap(-14, LANE, 3, 22, 0);
                    calf.chirps(1.8f);
                    calf.enjoys(26);
                    next(3);
                }
            }
            // Beside the pier, always a little ahead.
            case 3 -> lead(x);
            case 4 -> over(x);
            case 5, 6, 7 -> dives();
            default -> looksAtFisherman();
        }
    }

    /** Drops spring up between the planks over it, and it knocks at them. */
    private void knocks() {
        CalfSwim swim = calf.swim;
        Location over = new Location(player.getWorld(), swim.headX(), 64.06, swim.headZ());
        if (over.getX() < -41) {
            return;
        }
        player.spawnParticle(Particle.SPLASH, over, 9, 0.35, 0.02, 0.35, 0.05);
        if (since % 2 == 0) {
            player.spawnParticle(Particle.FISHING, over, 3, 0.2, 0, 0.2, 0.05);
        }
        if (clock % 4 == 0) {
            player.playSound(over, Sound.BLOCK_WOOD_STEP, SoundCategory.NEUTRAL, 1, 0.7f);
            player.playSound(over, Sound.ENTITY_FISH_SWIM, SoundCategory.NEUTRAL, 0.8f, 1.2f);
        }
    }

    private void lead(double x) {
        CalfSwim swim = calf.swim;
        looksAtMe();
        if (x > RUNS_UP) {
            next(4);
            return;
        }
        if (swim.leaps()) {
            return;
        }
        if (x < -34 || swim.x() - x > 19) {
            // Nobody comes: it waits and calls.
            double at = Math.max(-27, Math.min(swim.x(), x + 13));
            swim.stand(at, LANE, 0.36);
            swim.feels(CalfSwim.Mood.ASKS);
            if (swim.looks() && !calf.talks() && cheers-- <= 0) {
                cheers = 50;
                calf.say(CalfFriend.Picture.SELF, 50, x < -34 ? "Tu jestem!" : "Czekam!");
            }
            return;
        }
        swim.feels(CalfSwim.Mood.CALM);
        swim.swim(Math.min(-12.5, x + 14), LANE, 0.5);
        if (swim.x() < -17 && --hops <= 0) {
            // Over the edge of the pier, where it can be seen.
            hops = 34;
            swim.leap(swim.x() + 6.5, LANE, 2.6, 18, 0);
        }
    }

    /** It takes a run-up and leaps over the pier and whoever runs there. */
    private void over(double x) {
        CalfSwim swim = calf.swim;
        looksAtMe();
        if (since == 1) {
            calf.hush();
            hint(4, "Biegnij za Chlapkiem");
            if (swim.x() < x - 6 || swim.x() > LEAPS) {
                calf.appear(-12, LANE - 1, Math.PI / 2, 1.2);
                swim.dive(0);
            }
        }
        if (swim.leaps()) {
            return;
        }
        if (swim.x() < LEAPS - 4.4) {
            // Behind the buoy of the regatta.
            swim.swim(LEAPS - 2.8, -11.2, 0.6);
            return;
        }
        swim.swim(LEAPS, -4, 0.5);
        if (swim.x() > LEAPS - 2.6 && swim.z() > -9) {
            calf.chirps(1.8f);
            calf.enjoys(40);
            swim.leap(LEAPS + 1, 7.2, 4.6, 32, 0);
            next(5);
        }
    }

    private void dives() {
        CalfSwim swim = calf.swim;
        looksAtMe();
        if (swim.flies()) {
            // It drips on the planks.
            if (Math.abs(swim.z()) < 3.2) {
                Location planks = new Location(player.getWorld(), swim.x(), 64.06, swim.z());
                player.spawnParticle(Particle.SPLASH, planks, 8, 0.5, 0, 0.5, 0);
            }
            return;
        }
        if (swim.leaps()) {
            return;
        }
        // Back between two piles, not straight through one.
        switch (part) {
            case 5 -> {
                swim.dive(UNDER);
                swim.swim(4.6, 7.2, 0.4);
                if (swim.x() > 2.8) {
                    next(6);
                }
            }
            case 6 -> {
                swim.swim(3.4, -10, 0.45);
                if (Math.abs(swim.z()) < 3.2) {
                    knocks();
                }
                if (swim.z() < -5.5) {
                    next(7);
                }
            }
            default -> {
                swim.dive(0);
                swim.stand(QUAY, BERTH, 0.36);
                shows();
                hint(4, "Biegnij do Rybaka");
                next(8);
            }
        }
    }

    /** The only arrow: over the fisherman. */
    private void shows() {
        arrows.over(new Location(player.getWorld(), FISHERMAN_X, 68.6, FISHERMAN_Z + 1.9));
    }

    private void looksAtFisherman() {
        CalfSwim swim = calf.swim;
        if (!swim.looks()) {
            return;
        }
        if (since % 90 < 40) {
            looksAtMe();
        } else {
            swim.watch(FISHERMAN_X, FISHERMAN_Z);
        }
        if (since % 90 == 20) {
            swim.feels(CalfSwim.Mood.GLAD);
            calf.say(CalfFriend.Picture.SHELL, 70, "Tam stoi Rybak");
        }
        if (since % 90 == 80) {
            swim.feels(CalfSwim.Mood.CALM);
        }
    }

    // ---------------------------------------------------------------- shells, and the raft

    private void sale() {
        CalfSwim swim = calf.swim;
        looksAtMe();
        boolean open = player.getOpenInventory().getType() != InventoryType.CRAFTING;
        if (clock == 1) {
            hint(5, "Kliknij Rybaka i sprzedaj ryby");
            shows();
            swim.dive(0);
            swim.stand(QUAY, BERTH, 0.36);
        }
        if (journal.sold == 0 || open && part == 0) {
            return;
        }
        if (part == 0) {
            next(1);
            hint(0, "");
            arrows.over(null);
            swim.feels(CalfSwim.Mood.GLAD);
        }
        if (since == 8) {
            swim.leap(QUAY - 1.6, LANE - 1, 2.8, 26, 1);
            calf.enjoys(40);
        }
        if (since == 44) {
            swim.stand(QUAY, BERTH, 0.3);
            calf.say(CalfFriend.Picture.SHELL, 46, "Ile muszelek!");
        }
        if (since == 96) {
            go(Act.RAFT);
        }
    }

    private void raft() {
        CalfSwim swim = calf.swim;
        looksAtMe();
        if (aboard()) {
            go(Act.RACE);
            return;
        }
        if (clock == 1) {
            swim.feels(CalfSwim.Mood.ASKS);
            swim.stand(QUAY, BERTH, 0.3);
            hint(6, "Naciśnij 3 i kliknij prawym");
            calf.say(CalfFriend.Picture.RAFT, 80, "Masz tratwę!", "Naciśnij 3!");
        }
        if (clock % 200 == 199) {
            calf.say(CalfFriend.Picture.RAFT, 80, "Masz tratwę!", "Naciśnij 3!");
        }
        if (clock % 3 == 1) {
            player.sendActionBar(LessonBar.slot(Hotbar.BOAT, ticks));
        }
    }

    // ---------------------------------------------------------------- the sea

    private void race() {
        CalfSwim swim = calf.swim;
        Vessel vessel = game.boats().steered(player).orElse(null);
        if (vessel == null) {
            go(Act.RAFT);
            return;
        }
        looksAtMe();
        double on = OUT.along(vessel.hull.x(), vessel.hull.z());
        double me = OUT.along(swim.x(), swim.z());
        if (clock == 1) {
            player.sendActionBar(Component.empty());
            hint(7, "Trzymaj W i goń Chlapka");
            CalfWay.Spot from = beside(on + 5, 0);
            calf.appear(from.x(), from.z(), WEST, 2.4);
            swim.feels(CalfSwim.Mood.GLAD);
            CalfWay.Spot to = beside(on + 9, 0);
            swim.leap(to.x(), to.z(), 2.6, 24, 0);
            // On this way there are rocks close under the water.
            swim.dive(0);
            cheers = 70;
        }
        double gap = me - on;
        vessel.boost = Math.hypot(swim.x() - vessel.hull.x(), swim.z() - vessel.hull.z()) < NEAR ? WAKE : 1;
        if (swim.leaps()) {
            return;
        }
        if (part == 0 && clock > 70) {
            next(1);
            calf.say(CalfFriend.Picture.SELF, 60, "Goń mnie!");
        }
        boolean lies = vessel.hull.pace() < 0.06;
        if (lies || gap > 14) {
            CalfWay.Spot wait = beside(lies ? on + 7 : me, 1.5);
            swim.feels(CalfSwim.Mood.ASKS);
            swim.stand(wait.x(), wait.z(), 0.4);
            if (clock % 160 == 159) {
                calf.say(CalfFriend.Picture.SELF, 50, "Goń mnie!");
            }
        } else {
            swim.feels(CalfSwim.Mood.CALM);
            // From one side to the other: so its friend sees it from its side too, and not only its tail.
            CalfWay.Spot to = beside(on + 12.5, weaves ? 1 : 0);
            swim.swim(to.x(), to.z(), 0.62);
            if (--cheers <= 0 && gap > 5) {
                cheers = 46;
                weaves = !weaves;
                CalfWay.Spot over = beside(me + 8, weaves ? 1 : 0);
                swim.leap(over.x(), over.z(), 2.6, 20, 0);
                calf.chirps(1.5f + 0.3f * (float) Math.random());
            }
        }
        if (vessel.hull.x() < SEA) {
            vessel.boost = 1;
            go(Act.BIG);
        }
    }

    /** A place on the way, or to the right of it where there is room: the mast is on the left. */
    private static CalfWay.Spot beside(double blocks, double aside) {
        CalfWay.Spot on = OUT.at(blocks);
        double room = Math.clamp((blocks - ROOM) / 8, 0, 1);
        return new CalfWay.Spot(on.x(), on.z() - room * (1.6 + aside * 4.4));
    }

    private void big() {
        CalfSwim swim = calf.swim;
        Angler angler = angler();
        if (part == 9) {
            if (!angler.shows() && !angler.away() && since > 12) {
                go(Act.GOODBYE);
            }
            return;
        }
        looksAtMe();
        if (journal.offshore > 0) {
            hint(0, "");
            next(9);
            return;
        }
        if (clock == 1 || line > 0 && angler.idle()) {
            line = 0;
            next(0);
            player.getInventory().setHeldItemSlot(Hotbar.ROD);
            swim.dive(0);
            swim.feels(CalfSwim.Mood.ASKS);
            hint(7, "Stań i zarzuć wędkę");
        }
        if (angler.idle()) {
            comesNear();
            if (since % 160 == 20) {
                calf.say(CalfFriend.Picture.URCHIN, 90, "Tu biorą duże!", "Zarzuć wędkę!");
            }
        }
        if (!angler.idle()) {
            chase();
        }
    }

    /** To where the player looks, also while the raft still glides on. */
    private void comesNear() {
        CalfSwim swim = calf.swim;
        Vector look = player.getLocation().getDirection().setY(0).normalize();
        double x = player.getX() + look.getX() * 8.4 - look.getZ() * 1.2;
        double z = player.getZ() + look.getZ() * 8.4 + look.getX() * 1.2;
        if (!calf.there()) {
            calf.appear(x + look.getX() * 3, z + look.getZ() * 3, 0, 1.5);
            swim.dive(0);
            swim.stand(x, z, 0.5);
        } else if (since % 8 == 1 && (since == 1 || Math.hypot(swim.x() - x, swim.z() - z) > 3.5)) {
            swim.stand(x, z, 0.6);
        }
        game.boats()
                .steered(player)
                .filter(vessel -> vessel.hull.pace() < 0.1)
                .ifPresent(vessel -> vessel.hull.turn(x, z, CLEAR, 2));
    }

    private void goodbye() {
        if (clock == 1) {
            // What was won meanwhile is told when she is gone.
            game.cheers().hush(player, 480);
            Vector look = player.getLocation().getDirection().setY(0).normalize();
            if (!calf.there()) {
                calf.appear(player.getX() + look.getX() * 10, player.getZ() + look.getZ() * 10, 0, 2.5);
            }
            mother = new CalfMother(game, player, calf);
        }
        if (!mother.tick()) {
            mother.remove();
            mother = null;
            calf.remove();
            journal.purse = journal.purse.plus(50);
            Texts.title(player, "<#ffc93c><b>Umiesz łowić!", "<white>Nagroda: <#ffc93c>50 muszelek", 80);
            Sounds.photo(player, true);
            go(Act.OVER);
        }
    }

    // ----------------------------------------------------------------

    @Override
    void skip(int step) {
        clock = 0;
        switch (step) {
            case 2 -> {
                journal.caught = 1;
                go(Act.SECOND);
            }
            case 3 -> {
                land(Species.SLEDZ, Species.OKON);
                go(Act.FRIEND);
            }
            case 4 -> {
                land(Species.SLEDZ, Species.PSTRAG);
                keeps();
                calf.appear(PLAYS, MIDDLE, 1.5, 2);
                go(Act.RUN);
            }
            case 5 -> {
                land(Species.SLEDZ, Species.PSTRAG);
                keeps();
                calf.appear(QUAY - 1, LANE - 1, 1.5, 1.5);
                player.teleport(new Location(player.getWorld(), 12.5, 64, -3.5, -141, 4));
                go(Act.SALE);
            }
            case 6 -> {
                land(Species.SLEDZ, Species.PSTRAG);
                keeps();
                journal.caught = 3;
                journal.sold = 1;
                calf.appear(QUAY - 1, LANE - 1, 1.5, 1.5);
                player.teleport(new Location(player.getWorld(), 9.5, 64, -3.5, 118, 10));
                go(Act.RAFT);
            }
            default -> {}
        }
    }

    private void land(Species... kinds) {
        for (Species kind : kinds) {
            // Not as caught: then the game would tell something about each of them.
            Fish fish = Fish.of(kind, Optional.empty(), RandomGenerator.getDefault());
            journal.welcome(new Journal().land(Island.PORT, fish).fish());
            journal.caught++;
        }
    }

    @Override
    void end() {
        super.end();
        calf.remove();
        if (treat != null) {
            treat.remove();
        }
        if (mother != null) {
            mother.remove();
        }
        game.boats().steered(player).ifPresent(vessel -> vessel.boost = 1);
    }
}
