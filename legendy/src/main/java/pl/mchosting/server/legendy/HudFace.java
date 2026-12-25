package pl.mchosting.server.legendy;

import java.util.List;
import pl.mchosting.server.legendy.combat.Perk;

/** What the combat HUD shows for a number of the fight; no Bukkit here, so it can be tested. */
final class HudFace {
    /** How a weapon skill slot is drawn; the order is the order of the pictures in the resource pack. */
    enum Mark {
        READY,
        /** Off cooldown, but there is not enough energy to pay for it. */
        DRY,
        COOLING
    }

    static final int MAX_SECONDS = 60;

    /** Steps of the ring around a picture; as many as {@code legends_hud.STEPS} in the resource pack. */
    static final int RING_STEPS = 24;

    /** Weapons in the order of their pictures; the same order as {@code legends_hud.WEAPONS}. */
    static final List<String> WEAPONS = List.of(
            "kazen", "ignar", "hyora", "raigen", "noctis", "terron", "umbra", "solaris", "astra", "arcanum", "draven",
            "hanami", "nereus", "feral", "grimor", "vortex", "crimson", "chronos", "nebula", "eternum");

    /** Characters of the font {@code mchosting:legendy_hud}, the same numbers as in {@code legends_hud.py}. */
    private static final int SKILL = 0xE000, RING = 0xE200, RING_BIG = 0xE220, SECONDS = 0xE240;

    private static final int RIBBON = 0xE280, FLASH = 0xE284, HALO = 0xE286;
    /** Left button: two pictures a weapon (LPM, Shift+LPM) and their ribbons. */
    private static final int SWING = 0xE100, SWING_RIBBON = 0xE128;
    /** Shift+LPM before the weapon has learned it, and the padlocks of all four moves with the levels that open them. */
    private static final int SWING_LOCKED = 0xE130, LOCK = 0xE288;
    /** The show of something new: the moves of every weapon, the other medals, the words over them and the light. */
    private static final int LEARN = 0xE300, LEARN_OTHER = 0xE350, LEARN_RIBBON = 0xE354, LEARN_HALO = 0xE358;
    /** Their widths in the letters of a title, which are four times as big. */
    private static final int LEARN_WIDTH = 14, LEARN_HALO_WIDTH = 20;

    private static final int[] LEARN_RIBBON_WIDTH = {19, 22, 21, 13};

    /** What the show can be about besides the moves of a weapon. */
    enum Medal {
        MASTERY(1),
        SHINE(2),
        /** A step of the tutorial is done. */
        DONE(3);

        private final int ribbon;

        Medal(int ribbon) {
            this.ribbon = ribbon;
        }
    }
    /** GUI widths of the pictures, and the middle of each skill counted from the left edge of the HUD. */
    private static final int SMALL = 32, BIG = 40, GLOW = 48;

    private static final int[] CENTER = {17, 56, 100}, RIBBON_WIDTH = {23, 48, 12};
    /** The same for the left button, on the other side of the hotbar and of the off-hand slot, which ends at -120. */
    private static final int[] SWING_CENTER = {-236, -275}, SWING_RIBBON_WIDTH = {22, 48};
    /** Distance of the HUD from the middle of the screen; the hotbar ends at 91. */
    private static final int LEFT = 97;
    /** How long a skill shines when it is ready again, in ticks. */
    static final int SHINE = 5;

    /** Cooldown of one weapon skill as the HUD follows it: how long it was in full and when it ended. */
    static final class Clock {
        private int left, total, endedAt = -100;

        void update(int cooldown, int now) {
            if (cooldown > left) total = cooldown;
            if (cooldown == 0 && left > 0) endedAt = now;
            left = cooldown;
        }

        /** Another weapon: its skills did not just become ready. */
        void restart() {
            left = 0;
            total = 0;
            endedAt = -100;
        }

        int step() {
            return total == 0 ? RING_STEPS : Math.clamp((long) (total - left) * RING_STEPS / total, 0, RING_STEPS);
        }

        boolean shines(int now) {
            return left == 0 && now - endedAt < SHINE;
        }
    }

    /** The party's shield: its picture for every number of points (0 is the broken one), then its flash. */
    private static final int GUARD = 0xE290, GUARD_FLASH = 0xE2B4;

    /** Its middle and width: right over the row of hearts, which goes from -91 to -10. */
    private static final int GUARD_CENTER = -51, GUARD_WIDTH = 81;
    /** The most points the pictures show; {@link Battle} never gives more. */
    static final int GUARD_MAX = 35;
    /** How long the broken shield stays, in ticks. */
    static final int BREAK = 16;

    /** The party's shield as one player's HUD follows it: when it last changed. */
    static final class Guard {
        private int points, changedAt = -100;

        void update(int shield, int now) {
            if (shield != points) changedAt = now;
            points = shield;
        }

        /** Another fight: a shield left over from the last one did not break. */
        void restart() {
            points = 0;
            changedAt = -100;
        }
    }

    /** The shield over the hearts as text of the font {@code mchosting:legendy_hud}; empty without a shield. */
    static String guard(Guard guard, int now) {
        int since = now - guard.changedAt;
        if (guard.points <= 0 && since >= BREAK) return "";
        Pen pen = new Pen(0);
        pen.put(GUARD + Math.clamp(guard.points, 0, GUARD_MAX), GUARD_CENTER, GUARD_WIDTH);
        if (since < SHINE) pen.put(GUARD_FLASH, GUARD_CENTER, GUARD_WIDTH);
        return pen.end();
    }

    /** Puts characters at fixed places of a line: the text goes back and forth, and ends where it began. */
    private static final class Pen {
        private final StringBuilder line = new StringBuilder();
        private final int left;
        private int at;

        Pen(int left) {
            this.left = left;
        }

        /** Draws a picture of the given width with its middle at {@code center}. */
        void put(int glyph, int center, int width) {
            int x = left + center - width / 2;
            line.append(LegendsUi.move(x - at)).append((char) glyph);
            at = x + width + 1; // the game leaves one pixel after a picture
        }

        String end() {
            return line.append(LegendsUi.move(-at)).toString();
        }
    }

    private HudFace() {}

    /**
     * The pictures of the weapon's attacks as text of the font {@code mchosting:legendy_hud}.
     *
     * @param level of the weapon: moves it has not learned yet are dark, with a padlock
     * @param affordable whether there is energy for PPM and for Shift+PPM
     * @param charge the ultimate's charge, 0..100
     */
    static String skills(String weapon, int level, Clock[] clocks, boolean[] affordable, int charge, int now) {
        int index = Math.max(0, WEAPONS.indexOf(weapon));
        int pictures = SKILL + index * 8;
        Pen pen = new Pen(LEFT);
        boolean heavy = Perk.HEAVY.open(level), ultimate = Perk.ULTIMATE.open(level);
        for (int i = 0; i < 2; i++) {
            boolean shut = i == 1 && !heavy;
            pen.put(shut ? SWING_LOCKED + index : SWING + index * 2 + i, SWING_CENTER[i], SMALL);
            if (shut) pen.put(LOCK, SWING_CENTER[i], SMALL);
            pen.put(SWING_RIBBON + i, SWING_CENTER[i], SWING_RIBBON_WIDTH[i]);
        }
        boolean charged = ultimate && charge >= 100;
        if (charged) pen.put(HALO + now / 8 % 2, CENTER[2], GLOW);
        for (int i = 0; i < 2; i++) {
            if (!(i == 0 ? Perk.SKILL1 : Perk.SKILL2).open(level)) {
                pen.put(pictures + i * 3 + Mark.COOLING.ordinal(), CENTER[i], SMALL);
                pen.put(LOCK + 1 + i, CENTER[i], SMALL);
                continue;
            }
            Mark mark = mark(clocks[i].left, affordable[i]);
            pen.put(pictures + i * 3 + mark.ordinal(), CENTER[i], SMALL);
            if (mark == Mark.COOLING) {
                pen.put(RING + clocks[i].step(), CENTER[i], SMALL);
                pen.put(SECONDS + seconds(clocks[i].left) - 1, CENTER[i], SMALL);
            } else if (clocks[i].shines(now)) pen.put(FLASH, CENTER[i], SMALL);
        }
        pen.put(pictures + (charged ? 7 : 6), CENTER[2], BIG);
        if (!ultimate) pen.put(LOCK + 3, CENTER[2], BIG);
        else if (!charged) pen.put(RING_BIG + Math.max(0, charge) * RING_STEPS / 100, CENTER[2], BIG);
        for (int i = 0; i < 3; i++) pen.put(RIBBON + i, CENTER[i], RIBBON_WIDTH[i]);
        return pen.end();
    }

    /**
     * What a weapon has just learned, as the text of a title in the middle of the screen: the picture of the move from
     * the HUD in a turning light, and what it is over it.
     */
    static String learned(String weapon, Perk perk, int now) {
        return switch (perk) {
            case SWIFT -> medal(Medal.MASTERY, now);
            case GLOW -> medal(Medal.SHINE, now);
            default -> show(LEARN + Math.max(0, WEAPONS.indexOf(weapon)) * 4 + perk.ordinal(), 0, now);
        };
    }

    static String medal(Medal medal, int now) {
        return show(LEARN_OTHER + medal.ordinal(), medal.ribbon, now);
    }

    private static String show(int picture, int ribbon, int now) {
        Pen pen = new Pen(0);
        pen.put(LEARN_HALO + now / 6 % 2, 0, LEARN_HALO_WIDTH);
        pen.put(picture, 0, LEARN_WIDTH);
        pen.put(LEARN_RIBBON + ribbon, 0, LEARN_RIBBON_WIDTH[ribbon]);
        return pen.end();
    }

    /** The team's health out of {@code full} in half hearts; never zero, the client would show the death screen. */
    static int halfHearts(int health, int full) {
        return Math.clamp((health * 20L + full - 1) / full, 1, 20);
    }

    /** Whole seconds left of a cooldown given in ticks, rounded up so "1" stays until it is really over. */
    static int seconds(int ticks) {
        return Math.clamp((ticks + 19) / 20, 0, MAX_SECONDS);
    }

    static Mark mark(int cooldownTicks, boolean affordable) {
        return cooldownTicks > 0 ? Mark.COOLING : affordable ? Mark.READY : Mark.DRY;
    }

    /** The combo shown as the experience level: a single hit is not a combo yet. */
    static int combo(int streak) {
        return streak > 1 ? streak : 0;
    }
}
