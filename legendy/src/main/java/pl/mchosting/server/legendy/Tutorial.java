package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.Location;
import org.bukkit.Sound;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.TutorialStep.Door;

/**
 * The tutorial of one player (Fiq 2026-12-23: seven steps from the gate to the anvil, nobody skips it): a bar at the top
 * that says in one sentence what to do now, golden arrows that lead there ({@link Guide}), and the parts of the game
 * that wait until their step. Every step is saved, so a player who leaves goes on where they stopped. The rules are in
 * {@link TutorialStep}; this class connects them with the player.
 */
final class Tutorial {
    private static final String SAVED = "tutorial", HERO = "tutorial_hero";
    /** Blows the dummy has to take. */
    static final int HITS = 5;
    /** So close to the dummy the arrows on the ground are no longer needed. */
    private static final double YARD = 7;
    /** Frames of a fight before the player is told about the companions, and how long the bar says it. */
    private static final int HELP_AFTER = 20, HELP_FOR = 48;
    /** Frames the last words stay. */
    private static final int FAREWELL = 36;
    /** Slots of the hotbar with the first companion and with the menu. */
    private static final int HELPER_SLOT = 1;

    /** The places the arrows of the plaza lead to. */
    private enum Goal {
        HATCHERY,
        EGG,
        BOOK,
        DUMMY,
        ANVIL;

        /** The middle of it on the plaza, x and z. */
        double[] at() {
            return switch (this) {
                case HATCHERY -> new double[] {0, -Colosseum.HATCHERY_LANDING};
                case EGG -> {
                    var stand = HatcheryLayout.stand(0);
                    yield new double[] {stand.x(), stand.z()};
                }
                case BOOK -> station(Colosseum.BOOK_STATION);
                case ANVIL -> station(Colosseum.FORGE_STATION);
                case DUMMY -> new double[] {Colosseum.DUMMY.x(), Colosseum.DUMMY.z()};
            };
        }

        private static double[] station(int station) {
            return new double[] {Colosseum.STATIONS[station].x(), Colosseum.STATIONS[station].z()};
        }
    }

    /** Worked out once, away from the game: that takes about half a second. */
    private static CompletableFuture<Map<Goal, Trail>> ways;

    /** Call when the plugin starts. */
    static void prepare() {
        ways = CompletableFuture.supplyAsync(() -> {
            Trail.Ground ground = Trail.Ground.of(Lobby.blocks());
            Map<Goal, Trail> all = new EnumMap<>(Goal.class);
            for (Goal goal : Goal.values()) all.put(goal, new Trail(ground, goal.at()[0], goal.at()[1]));
            return all;
        });
    }

    private final Member member;
    private final Expedition room;
    private final Guide guide;
    private final BossBar bar = BossBar.bossBar(
            net.kyori.adventure.text.Component.empty(), 0, BossBar.Color.YELLOW, BossBar.Overlay.PROGRESS);
    private final boolean pack;

    /** The step the player is in; null once the tutorial is over and only its last words are left. */
    private TutorialStep step;

    private String shown = "";
    private TutorialCue cue;
    private int hits, over;
    private boolean dodged, called;
    /** Frames of the running fight, and frames the player has been told about the companions. */
    private int fight, helping;
    /** Where the player stood when the arrows were laid, and to what place. */
    private Location laidFrom;

    private Object laidTo;

    private Tutorial(Member member, Expedition room, TutorialStep step) {
        this.member = member;
        this.room = room;
        this.step = step;
        pack = member.player.hasResourcePack();
        guide = new Guide(pack);
        begin();
    }

    /** The tutorial of a player who has just come, or null when they do not need it. */
    static Tutorial of(Member m, Expedition room) {
        TutorialStep step = needed(m);
        return step == null ? null : new Tutorial(m, room, step);
    }

    /** The step a player is to go on with, or null. */
    static TutorialStep needed(Member m) {
        return TutorialStep.of(Plaza.get(m, SAVED), m.completedDungeons());
    }

    /** From the beginning, for the owner who wants to see it again. */
    static Tutorial restart(Member m, Expedition room) {
        if (m.tutorial != null) m.tutorial.leave();
        Plaza.set(m, SAVED, TutorialStep.WALK.number());
        return new Tutorial(m, room, TutorialStep.WALK);
    }

    /** Ends it without its reward, for the owner. */
    static void stop(Member m) {
        if (m.tutorial != null) m.tutorial.leave();
        m.tutorial = null;
        Plaza.set(m, SAVED, TutorialStep.DONE);
        m.sight(true);
    }

    // --------------------------------------------------------------------- what the rest of the game asks

    /** Whether the player still has steps to do. */
    static boolean active(Member m) {
        return m.tutorial != null && m.tutorial.step != null;
    }

    /** Whether the player is in this step. */
    static boolean at(Member m, TutorialStep step) {
        return m.tutorial != null && m.tutorial.step == step;
    }

    static boolean open(Member m, Door door) {
        return !active(m) || m.tutorial.step.open(door);
    }

    /** Whether a part of the game still waits for its step; the player is told so. */
    static boolean shut(Member m, Door door) {
        if (open(m, door)) return false;
        m.tell(LegendStyle.WARNING + "Najpierw dokończ samouczek. " + LegendStyle.TEXT + m.tutorial.cue().words);
        if (!m.tutorial.window()) LegendsHud.whisper(m.player, "<gold>Najpierw dokończ samouczek", 40);
        m.player.playSound(m.player, Sound.BLOCK_CHEST_LOCKED, .6f, 1.3f);
        return true;
    }

    /** The companion that hatched in the tutorial, or -1. */
    static int hero(Member m) {
        return Plaza.get(m, HERO) - 1;
    }

    /** Whether the anvil works for nothing now. */
    static boolean free(Member m) {
        return at(m, TutorialStep.FORGE);
    }

    // --------------------------------------------------------------------- what the player has done

    /** An attack has reached the dummy. */
    void hit() {
        if (step == TutorialStep.FIGHT && hits < HITS && ++hits == HITS)
            member.player.playSound(member.player, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, .7f, 1.4f);
    }

    void dodged() {
        if (step == TutorialStep.FIGHT && hits == HITS) dodged = true;
    }

    /** A companion was called into the fight. */
    void called() {
        called = true;
    }

    /** An egg was opened: whoever was in it waits in the collection for the next step. */
    void hatched(int hero) {
        if (step != TutorialStep.HATCH) return;
        Plaza.set(member, HERO, hero + 1);
        if (member.roster.team.contains(hero) && member.roster.team.size() > 1) member.roster.unequip(hero);
        done();
    }

    /** The first room of the dungeon is won. */
    void cleared() {
        if (step == TutorialStep.ROOM) done();
    }

    /** The boss is beaten. */
    void won() {
        if (step == TutorialStep.ROOM || step == TutorialStep.BOSS) {
            step = TutorialStep.BOSS;
            done();
        }
    }

    /** The weapon was upgraded. */
    void forged() {
        if (step == TutorialStep.FORGE) done();
    }

    private void done() {
        TutorialStep next = step.next();
        // Only the newest is worth showing when a window was open for a while.
        member.news.removeIf(Fanfare.News::lesson);
        member.news.add(Fanfare.News.step(next));
        step = next;
        if (next == null) {
            finish();
            return;
        }
        Plaza.set(member, SAVED, next.number());
        begin();
    }

    /** What a step needs: also when the player comes back in the middle of it. */
    private void begin() {
        hits = 0;
        dodged = false;
        if (step == TutorialStep.HATCH && member.satchel.left(Ware.EGGS) == 0) member.satchel.gift(1);
        member.save();
    }

    private void finish() {
        Plaza.set(member, SAVED, TutorialStep.DONE);
        member.roster.gems += TutorialStep.REWARD;
        member.satchel.gift(1);
        member.save();
        member.sight(true);
        over = FAREWELL;
        member.tell("<gold>✦ Samouczek ukończony! <aqua>+" + TutorialStep.REWARD
                + " ◆ <white>i jedno jajko za darmo w Wylęgarni.");
        member.tell("<white>Co dalej: <gray>otwórz jajko, dodaj kogoś do drużyny i wejdź do lochu 2: gwiazda"
                + " (klawisz 7), Mapa lochów. Kompas (klawisz 9) przenosi po całym Koloseum.");
    }

    /** The first words, once the player sees the plaza. */
    void welcome() {
        // The eye on the hotbar (Sight) comes when all this is learnt.
        member.sight(true);
        member.tell("<gold>✦ Witaj w Legendach! <white>Samouczek pokaże Ci wszystko po kolei: " + TutorialStep.COUNT
                + " kroków, około 5 minut. <gray>Na końcu czeka nagroda. Możesz wyjść i wrócić, postęp się zapisuje.");
        greet();
    }

    /** The words in the middle of the screen; again once the loading screen of the hub is gone. */
    void greet() {
        if (step == null) return;
        boolean first = step == TutorialStep.WALK;
        LegendsHud.plain(
                member.player,
                LegendStyle.text(first ? "<gold>Witaj w Legendach!" : "<gold>Samouczek"),
                LegendStyle.text("<white>" + (first ? "Idź złotą ścieżką" : step.number() + "/7 • " + step.title)),
                70,
                10);
    }

    // --------------------------------------------------------------------- every frame

    void step() {
        if (room.arriving() || room.watching(member)) {
            hideBar();
            guide.hide();
            laidTo = null;
            return;
        }
        if (step == null) {
            guide.hide();
            cue = TutorialCue.WON;
            bar();
            if (--over <= 0) {
                hideBar();
                member.tutorial = null;
            }
            return;
        }
        fight = room.engaged() ? fight + 1 : 0;
        if (room.battle == null) check();
        if (step == null) return;
        cue = cue();
        bar();
        lead();
        guide.step(room.frame, member.player.getEyeLocation());
        if (pointing() && room.frame % 2 == 0)
            member.player.sendActionBar(
                    pack
                            ? TutorialArt.hotbar(Menus.MENU_SLOT, room.frame * 5)
                            : LegendStyle.text("<gold>▼ <white>klawisz 7, potem prawy przycisk myszy <gold>▼"));
    }

    /** The steps that are over as soon as the player is somewhere or has something. */
    private void check() {
        switch (step) {
            case WALK -> {
                Location at = local();
                if (at.getZ() < 8 - Colosseum.HATCHERY_LANDING && Math.abs(at.getX()) < 40) done();
            }
            case TEAM -> {
                int hero = hero(member);
                // Without the companion of the tutorial (it cannot be lost, but who knows) any second one will do.
                boolean known = hero >= 0 && member.roster.owns(hero);
                if (known ? member.roster.team.contains(hero) : member.roster.team.size() > 1) {
                    done();
                    // On to the dummy: the window would only be in the way.
                    member.player.closeInventory();
                }
            }
            case FIGHT -> {
                if (dodged) done();
            }
            default -> {
                // The others end with something the player does.
            }
        }
    }

    /** Where the player is, counted from the middle of the plaza. */
    private Location local() {
        return member.player.getLocation().subtract(room.center());
    }

    private boolean window() {
        var type = member.player.getOpenInventory().getType();
        return type != org.bukkit.event.inventory.InventoryType.CRAFTING
                && type != org.bukkit.event.inventory.InventoryType.CREATIVE;
    }

    /** What the player should do right now. */
    private TutorialCue cue() {
        if (room.battle != null) return inside();
        Screen screen = Screens.open(member);
        return switch (step) {
            case WALK -> TutorialCue.WALK;
            case HATCH -> {
                if (room.plaza.hatchery.busy(member)) yield TutorialCue.EGG_BUSY;
                yield screen instanceof EggScreen
                        ? TutorialCue.EGG_OPEN
                        : screen instanceof HatcheryScreen ? TutorialCue.EGG_LIST : TutorialCue.EGG;
            }
            case TEAM -> {
                if (room.plaza.hatchery.busy(member)) yield TutorialCue.EGG_BUSY;
                yield switch (screen) {
                    case CompanionCard card -> TutorialCue.EQUIP;
                    case CollectionScreen collection -> TutorialCue.PICK;
                    case SquadScreen other -> TutorialCue.ADD;
                    case HatcheryResultScreen result -> TutorialCue.HELPERS;
                    case HomeScreen home -> TutorialCue.HELPERS;
                    case null, default -> TutorialCue.BOOK;
                };
            }
            case FIGHT -> {
                if (hits == HITS) yield TutorialCue.DODGE;
                if (far(Goal.DUMMY) > YARD) yield TutorialCue.DUMMY;
                yield member.player.getInventory().getHeldItemSlot() == 0 ? TutorialCue.HIT : TutorialCue.WEAPON;
            }
            case ROOM, BOSS ->
                screen instanceof MapScreen
                        ? TutorialCue.ENTER
                        : screen instanceof HomeScreen ? TutorialCue.MAP : TutorialCue.MENU;
            case FORGE -> screen instanceof WeaponScreen ? TutorialCue.FORGE : TutorialCue.ANVIL;
        };
    }

    private TutorialCue inside() {
        if (step == TutorialStep.FORGE) return TutorialCue.VICTORY;
        TutorialCue now = room.delve == null ? TutorialCue.WAVES : room.delve.cue();
        boolean fighting = now == TutorialCue.WAVES || now == TutorialCue.BOSS;
        // The first companion waits on key 2. The player is told once things are under way, and not for ever.
        if (fighting
                && !called
                && fight > HELP_AFTER
                && helping < HELP_FOR
                && !member.roster.team.isEmpty()
                && room.frame >= member.ready[0]) {
            helping++;
            return TutorialCue.HELPER;
        }
        return now;
    }

    private double far(Goal goal) {
        Location at = local();
        return Math.hypot(at.getX() - goal.at()[0], at.getZ() - goal.at()[1]);
    }

    // --------------------------------------------------------------------- what the player sees

    private void bar() {
        String words = cue.words + (cue == TutorialCue.HIT ? " • " + hits + "/" + HITS : "");
        int number = step == null ? TutorialStep.COUNT + 1 : step.number();
        String now = number + words;
        if (!now.equals(shown)) {
            if (pack) bar.name(TutorialArt.bar(words, number));
            else {
                bar.name(LegendStyle.text("<gold><bold>Samouczek" + (step == null ? "" : " " + number + "/7")
                        + "</bold> <white>• " + words));
                bar.progress((number - 1) / (float) TutorialStep.COUNT);
            }
            if (shown.isEmpty()) member.player.showBossBar(bar);
            shown = now;
        }
    }

    private void hideBar() {
        if (!shown.isEmpty()) member.player.hideBossBar(bar);
        shown = "";
    }

    /** Whether the line over the hotbar belongs to the tutorial now: an arrow over the star of the menu. */
    boolean pointing() {
        return cue == TutorialCue.MENU && step != null && !window();
    }

    /** What is laid over the hotbar of a fight: the arrow over the first companion, or nothing. */
    net.kyori.adventure.text.Component beside(int now) {
        return cue == TutorialCue.HELPER && step != null
                ? TutorialArt.hotbar(HELPER_SLOT, now)
                : net.kyori.adventure.text.Component.empty();
    }

    /** Lays the arrows on the ground and hangs one over the goal. */
    private void lead() {
        Location here = member.player.getLocation();
        if (room.battle != null) {
            List<Location> goals = room.delve == null ? List.of() : room.delve.goals();
            guide.over(
                    cue == TutorialCue.TREASURE
                            ? List.of(goals.getFirst().clone().add(0, 1.6, 0))
                            : List.of());
            if (still(here, goals)) return;
            List<Guide.Mark> marks = new ArrayList<>();
            for (int i = 0; i < goals.size(); i++) {
                Location goal = goals.get(i).clone();
                goal.setY(65);
                marks.addAll(Guide.straight(i, here, goal));
            }
            if (!guide.lay(marks)) laidTo = null;
            return;
        }
        Goal goal = switch (cue) {
            case WALK -> Goal.HATCHERY;
            case EGG -> Goal.EGG;
            case BOOK -> Goal.BOOK;
            case DUMMY, HIT, WEAPON -> Goal.DUMMY;
            case ANVIL -> Goal.ANVIL;
            default -> null;
        };
        guide.over(goal == null ? List.of() : List.of(top(goal)));
        boolean near = goal == Goal.DUMMY && cue != TutorialCue.DUMMY;
        if (still(here, near ? null : goal)) return;
        Map<Goal, Trail> all = ways == null ? null : ways.getNow(null);
        if (goal == null || near || all == null) {
            if (all == null) laidTo = null;
            guide.lay(List.of());
            return;
        }
        Location at = local();
        List<Trail.Step> steps = all.get(goal).from(at.getX(), at.getZ(), Guide.SPACING, Guide.MOST);
        if (!guide.lay(Guide.marks(steps, room.center()))) laidTo = null;
    }

    /** Whether the arrows already lie where they should; otherwise they are about to be laid from {@code here}. */
    private boolean still(Location here, Object to) {
        if (laidFrom != null
                && to != null
                && to.equals(laidTo)
                && laidFrom.getWorld() == here.getWorld()
                && laidFrom.distanceSquared(here) < .06) return true;
        laidFrom = here;
        laidTo = to;
        return false;
    }

    /** The point the arrow over a goal hangs above. */
    private Location top(Goal goal) {
        double[] at = goal.at();
        return switch (goal) {
            case EGG -> Plaza.eggAt(room, 0).add(0, 3.2, 0);
            case HATCHERY -> room.center().add(at[0], 3.2, at[1]);
            case DUMMY -> room.center().add(at[0], 4.4, at[1]);
            default -> room.center().add(at[0], 2.5, at[1]);
        };
    }

    /** The player leaves Legends: nothing of the tutorial stays behind. */
    void leave() {
        hideBar();
        guide.hide();
    }
}
