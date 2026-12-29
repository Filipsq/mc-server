package pl.mchosting.server.lowisko;

import java.util.List;
import java.util.Optional;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * An old captain whose boat has been taken by the beast: he waits at every place and says one short sentence there. He tells his story
 * while the first fish is on its way ({@link CaptainScene}), takes the player along through his bucket ({@link CaptainDive}), and says
 * farewell out at sea ({@link CaptainFarewell}).
 */
final class CaptainLesson extends Lesson {

    private static final int FISH = 2;

    private static final double PLANKS = 64;
    private static final double FISHERMAN_X = 15.5;
    private static final double FISHERMAN_Z = -6.5;

    /** Beside the counter, looking at whoever comes. */
    private static final double HARBOUR_X = 18.2;

    private static final double HARBOUR_Z = -3.6;
    private static final float HARBOUR_YAW = 74;

    /** Where the player lands who has come through the bucket, with the fisherman and the captain before their eyes. */
    private static final double LANDS_X = 13.1;

    private static final double LANDS_Z = -1;
    private static final float LANDS_YAW = -139;

    /** How much faster the raft of a new player sails until it is out at sea. */
    private static final double FAST = 1.8;

    /** Where the fin overtakes the raft: before that there are rocks in its way. */
    private static final double FIN_X = -72;

    /** Around the end of the pier and the rocks, see {@link CalfLesson}: nothing is in the way there. */
    private static final List<Vector> OUT = List.of(
            new Vector(-26, 63.1, -14),
            new Vector(-38, 63.1, -15.5),
            new Vector(-48, 63.1, -13),
            new Vector(-62, 63.1, -11),
            new Vector(-138, 63.1, -11));

    /** Ticks without anything done until the plate at the top says it too, and until he says it again. */
    private static final int IDLE = 100;

    private static final int AGAIN = 300;

    private enum Step {
        CAST,
        CATCH,
        BUCKET,
        SELL,
        RAFT,
        SAIL,
        SEA,
        END
    }

    private final Captain captain;
    private CaptainScene scene;
    private CaptainDive dive;
    private CaptainTouch touch;
    private CaptainGift gift;
    private CaptainFin fin;
    private CaptainFarewell farewell;
    private Step step;

    /** Ticks since the step began, and those in which nothing has happened. */
    private int since;

    private int quiet;
    private int caught;
    private boolean told;
    private boolean fought;
    private boolean finned;
    private boolean praises;

    /** Ticks since the farewell. */
    private int ended;

    CaptainLesson(LowiskoPlugin game, Player player, Journal journal) {
        super(game, player, journal);
        this.captain = new Captain(game, player);
    }

    @Override
    void begin() {
        player.teleport(new Location(
                player.getWorld(), CaptainScene.PLAYER_X, PLANKS, CaptainScene.PLAYER_Z, CaptainScene.PLAYER_YAW, -4));
        captain.appear(at(CaptainScene.CAPTAIN_X, PLANKS, CaptainScene.CAPTAIN_Z, CaptainScene.CAPTAIN_YAW), false);
    }

    @Override
    Optional<Species> wants() {
        return Optional.of(
                step == Step.SEA ? Species.OSMIORNICA : journal.caught == 0 ? Species.SLEDZ : Species.MAKRELA);
    }

    @Override
    boolean tick() {
        captain.tick(
                scene != null
                        ? scene.eyes()
                        : dive != null ? dive.eyes() : farewell != null ? farewell.eyes() : player.getEyeLocation());
        if ((step == null || step.ordinal() < Step.RAFT.ordinal())
                && player.getInventory().getItem(Hotbar.BOAT) != null) {
            game.boats().hold(player, true);
        }
        if (scene != null) {
            if (!scene.tick()) {
                scene = null;
            }
            return true;
        }
        if (dive != null) {
            if (!dive.tick()) {
                dive = null;
            }
            return true;
        }
        if (fin != null && !fin.tick()) {
            fin = null;
        }
        if (step == Step.SEA) {
            // What the chat has to say about the catch comes after the farewell.
            game.cheers().hush(player, 40);
        }
        if (angler().away()) {
            // The fight has the whole screen.
            bar.hide();
            arrows.clear();
            fought = true;
            return true;
        }
        Step now = step();
        since++;
        quiet++;
        if (now != step) {
            if (step != null && now.ordinal() > step.ordinal() && now != Step.CATCH) {
                Sounds.good(player);
            }
            step = now;
            since = 0;
            quiet = 0;
            arrows.clear();
            bar.hide();
        }
        return guide();
    }

    private Step step() {
        if (step == Step.END || journal.offshore > 0) {
            // First the fish is looked at.
            return angler().shows() ? step : Step.END;
        }
        if (journal.sold == 0) {
            if (journal.caught < FISH || angler().shows()) {
                return journal.caught == 0 && angler().idle() ? Step.CAST : Step.CATCH;
            }
            return away(FISHERMAN_X, FISHERMAN_Z) < 7.5 ? Step.SELL : Step.BUCKET;
        }
        if (player.getOpenInventory().getTopInventory().getHolder(false) instanceof Window) {
            return step;
        }
        return aboard() ? offshore() || step == Step.SEA ? Step.SEA : Step.SAIL : Step.RAFT;
    }

    /** One tick of a step; false when everything is over. */
    private boolean guide() {
        switch (step) {
            case CAST -> cast();
            case CATCH -> fish();
            case BUCKET -> bucket();
            case SELL -> sell();
            case RAFT -> raft();
            case SAIL -> sail();
            case SEA -> sea();
            case END -> {
                return end(since);
            }
        }
        return true;
    }

    /** The plate at the top is only for somebody who does not know what to do. */
    private void remind(int number, String words) {
        if (quiet >= IDLE) {
            bar.say(number, words);
        } else {
            bar.hide();
        }
    }

    // ---------------------------------------------------------------- the pier

    private void cast() {
        if (since == 6 || since % AGAIN == AGAIN - 1) {
            captain.speak(
                    eyes(),
                    List.of(
                            new CaptainBubble.Row("Kapitan Kalosz", false),
                            CaptainBubble.Row.of("Zarzuć wędkę!"),
                            new CaptainBubble.Row("Kliknij prawym", false)));
        }
        remind(1, "Zarzuć wędkę prawym przyciskiem");
        if (quiet == IDLE) {
            arrows.over(at(-46, 64.6, 0.5, 0));
        }
        if (quiet >= IDLE || player.getInventory().getHeldItemSlot() != Hotbar.ROD) {
            slot(Hotbar.ROD);
        }
    }

    private void fish() {
        if (!told && angler().floats().isPresent()) {
            told = true;
            captain.hush();
            bar.hide();
            scene = new CaptainScene(game, player, captain);
            return;
        }
        if (told) {
            angler().hasten(50);
        }
        if (journal.caught > caught) {
            caught = journal.caught;
            praises = caught < FISH;
        }
        if (praises && !angler().shows()) {
            // The card of the fish is where his words would be.
            praises = false;
            captain.cheers();
            captain.say(eyes(), "Masz ją!", "Jeszcze jedna!");
        }
        if (angler().busy()) {
            // Now the middle of the screen speaks.
            captain.hush();
            quiet = 0;
        }
        if (angler().idle() && !angler().shows()) {
            remind(2, "Złów jeszcze jedną rybę");
        } else {
            quiet = 0;
            bar.hide();
        }
    }

    // ---------------------------------------------------------------- through the bucket

    private void bucket() {
        if (since == 1 && journal.tasks == 0) {
            // The first task wants one fish more; whoever is taught has done it with these.
            journal.tasks = 1;
            journal.purse = journal.purse.plus(Tasks.First.POLOW.shells);
        }
        boolean waits = captain.away(CaptainScene.CAPTAIN_X, CaptainScene.CAPTAIN_Z) < 1;
        if (!waits && captain.away(HARBOUR_X, HARBOUR_Z) > 1) {
            harbour();
        }
        if (waits && since == 6) {
            captain.say(eyes(), "Znam skrót:", "przez wiadro!");
        } else if (waits && since == 50) {
            captain.leave();
        } else if (waits && since == 66) {
            captain.say(eyes(), "Skacz za mną!");
            Location water = captain.bucket();
            touch(water.clone().subtract(0, 0.55, 0), 1.3f, 1.5f, this::dive);
            quiet = 0;
        }
        if (since < 66) {
            quiet = 0;
        }
        remind(3, "Kliknij wiadro!");
        if (quiet == IDLE) {
            // First his words are over the bucket, then the arrow.
            captain.hush();
            arrows.over(captain.bucket().add(0, 0.55, 0));
        }
        if (quiet == IDLE + 40) {
            // Or on foot, over the planks.
            arrows.lay(
                    List.of(new Vector(-36, PLANKS, 0.5), new Vector(8, PLANKS, 0.5), new Vector(13.5, PLANKS, -2.6)),
                    1);
        }
    }

    private void dive() {
        if (dive != null || step != Step.BUCKET || !angler().idle()) {
            return;
        }
        Location water = captain.bucket();
        untouch();
        captain.hush();
        arrows.clear();
        bar.hide();
        Location home = at(HARBOUR_X, PLANKS, HARBOUR_Z, HARBOUR_YAW);
        dive = new CaptainDive(
                game,
                player,
                water,
                Captain.bucket(home),
                new Location(player.getWorld(), LANDS_X, PLANKS, LANDS_Z, LANDS_YAW, -4),
                () -> captain.appear(home, false));
    }

    private void harbour() {
        captain.appear(at(HARBOUR_X, PLANKS, HARBOUR_Z, HARBOUR_YAW), false);
    }

    // ---------------------------------------------------------------- the fisherman and the raft

    private void sell() {
        boolean shops = player.getOpenInventory().getTopInventory().getHolder(false) instanceof NetWindow;
        if (since == 0) {
            untouch();
            if (captain.away(HARBOUR_X, HARBOUR_Z) > 1) {
                harbour();
            }
            // He looks like a fisherman himself: a click on him opens the same window.
            touch(
                    at(HARBOUR_X, PLANKS, HARBOUR_Z, 0),
                    1.3f,
                    2.6f,
                    () -> new NetWindow(game, player, journal, 0).open());
        }
        switch (since) {
            case 4 -> captain.say(eyes(), "Mokro, co?");
            case 40 -> {
                captain.say(eyes(), "Sprzedaj mu", "ryby!");
                arrows.over(at(FISHERMAN_X, 67.8, FISHERMAN_Z + 1.6, 0));
                quiet = 0;
            }
            default -> {}
        }
        if (shops) {
            captain.hush();
            quiet = 0;
        }
        remind(4, "Kliknij Rybaka i sprzedaj ryby");
    }

    /** The raft is a present: it leaps out of the bucket into the third slot. */
    private void raft() {
        if (since == 0) {
            untouch();
        }
        if (captain.here()) {
            switch (since) {
                case 50 -> {
                    captain.cheers();
                    captain.say(eyes(), "Mam coś", "w wiadrze!");
                }
                case 82 -> gift = new CaptainGift(game, player, captain.bucket());
                default -> {}
            }
        } else if (since == 1) {
            given();
        }
        if (gift != null && !gift.tick()) {
            gift = null;
            given();
            captain.say(eyes(), "Naciśnij 3", "i kliknij!");
            quiet = 0;
        }
        boolean has = player.getInventory().getItem(Hotbar.BOAT) != null;
        if (!has) {
            quiet = 0;
            return;
        }
        remind(5, "Naciśnij 3 i kliknij prawym");
        slot(Hotbar.BOAT);
    }

    private void given() {
        game.boats().hold(player, false);
        player.playSound(eyes(), Sound.ENTITY_PLAYER_LEVELUP, SoundCategory.VOICE, 0.45f, 1.2f);
        player.playSound(eyes(), Sound.ENTITY_ITEM_PICKUP, SoundCategory.VOICE, 0.8f, 0.8f);
    }

    // ---------------------------------------------------------------- the sea

    private void sail() {
        Vessel raft = game.boats().steered(player).orElse(null);
        if (raft == null) {
            return;
        }
        raft.boost = FAST;
        if (since == 0) {
            ahead(raft.hull, 8.5, -3.3);
            arrows.lay(OUT, 2.4f);
            player.sendActionBar(net.kyori.adventure.text.Component.empty());
        }
        if (since == 14) {
            captain.say(eyes(), "Płyń za", "strzałkami!");
        }
        if (since > 90 || since > 30 && captain.away(player.getX(), player.getZ()) < 4.2) {
            captain.leave();
        }
        if (raft.hull.pace() > 0.08) {
            quiet = 0;
        }
        remind(6, "Trzymaj W i płyń za strzałkami");
        if (!finned && player.getX() < FIN_X) {
            finned = true;
            fin = new CaptainFin(game, player);
        }
    }

    /** He looks out of the water before the raft, so far ahead and to the left; there the mast would hide him. */
    private void ahead(Hull hull, double far, double left) {
        double yaw = Math.toRadians(hull.yaw());
        double x = hull.x() - Math.sin(yaw) * far + Math.cos(yaw) * left;
        double z = hull.z() + Math.cos(yaw) * far + Math.sin(yaw) * left;
        float turned = (float) Math.toDegrees(Math.atan2(x - hull.x(), hull.z() - z));
        captain.appear(at(x, CaptainFarewell.STANDS, z, turned), true);
    }

    private void sea() {
        Vessel raft = game.boats().steered(player).orElse(null);
        if (since == 0) {
            captain.leave();
            if (raft != null) {
                raft.boost = 1;
            }
        }
        if (since == 26 && raft != null && angler().idle()) {
            ahead(raft.hull, 14, -3.6);
        }
        if (since == 40 && captain.here()) {
            captain.say(eyes(), "Tu są duże!", "Zarzuć wędkę!");
        }
        angler().hasten(50);
        boolean free = angler().idle();
        if (!free) {
            captain.leave();
            quiet = 0;
        }
        if (fought && free && journal.offshore == 0) {
            bar.say(7, "Uciekła! Spróbuj jeszcze raz");
        } else {
            remind(7, "Zarzuć wędkę z tratwy");
        }
        if (free && since > 40 && player.getInventory().getHeldItemSlot() != Hotbar.ROD) {
            slot(Hotbar.ROD);
        }
    }

    private boolean end(int at) {
        if (at == 0) {
            captain.remove();
            Vessel raft = game.boats().steered(player).orElse(null);
            if (raft != null) {
                // The raft stays where it is.
                raft.boost = 0;
            }
            farewell = new CaptainFarewell(
                    game, player, captain, raft == null ? player.getYaw() : (float) raft.hull.yaw());
            // What the sea has paid for the fish is told after him.
            game.cheers().hush(player, CaptainFarewell.LASTS + 70);
        }
        if (farewell.tick()) {
            return true;
        }
        if (ended == 0) {
            game.boats().steered(player).ifPresent(raft -> raft.boost = 1);
        }
        ended++;
        if (ended == 2) {
            bar.say(8, "Brawo! Umiesz już łowić!");
            journal.purse = journal.purse.plus(CaptainFarewell.PRESENT);
            Texts.title(
                    player,
                    "",
                    "<#ffc93c><b>+" + Texts.shells(CaptainFarewell.PRESENT) + "</b> <white>od kapitana",
                    50);
            player.playSound(eyes(), Sound.ENTITY_PLAYER_LEVELUP, SoundCategory.VOICE, 0.6f, 1);
        }
        return ended < 80;
    }

    // ---------------------------------------------------------------- small things

    private void touch(Location where, float wide, float high, Runnable clicked) {
        untouch();
        touch = new CaptainTouch(game, player, where, wide, high, clicked);
    }

    private void untouch() {
        if (touch != null) {
            touch.remove();
            touch = null;
        }
    }

    private void slot(int slot) {
        player.sendActionBar(LessonBar.slot(slot, ticks));
    }

    private Location eyes() {
        return player.getEyeLocation();
    }

    private Location at(double x, double y, double z, float yaw) {
        return new Location(player.getWorld(), x, y, z, yaw, 0);
    }

    /** 2: the story is told, 3: the bucket, 5: the raft, 8: the farewell, all from the pier. */
    @Override
    void skip(int number) {
        told = number >= 2;
        if (number >= 3) {
            journal.caught = FISH;
            caught = FISH;
            for (int i = 0; i < FISH; i++) {
                journal.net.add(new Catch(
                        Species.SLEDZ.id(),
                        Island.PORT,
                        Rarity.ZWYKLA,
                        400,
                        30,
                        Optional.empty(),
                        false,
                        false,
                        false,
                        false,
                        100));
            }
        }
        if (number >= 5) {
            journal.sold = FISH;
            harbour();
            player.teleport(new Location(player.getWorld(), LANDS_X, PLANKS, LANDS_Z, LANDS_YAW, -4));
        }
        if (number >= 8) {
            journal.offshore = 1;
            player.teleport(new Location(player.getWorld(), -39.4, PLANKS, 0.5, 90, 0));
        }
    }

    @Override
    void end() {
        super.end();
        untouch();
        if (scene != null) {
            scene.remove();
        }
        if (dive != null) {
            dive.remove();
        }
        if (gift != null) {
            gift.remove();
        }
        if (farewell != null) {
            farewell.remove();
        }
        if (fin != null) {
            fin.remove();
        }
        captain.remove();
        game.boats().steered(player).ifPresent(raft -> raft.boost = 1);
        game.boats().hold(player, false);
    }
}
