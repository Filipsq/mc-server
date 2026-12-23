package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Expedition.Walk.place;
import static pl.mchosting.server.legendy.Expedition.part;
import static pl.mchosting.server.legendy.LegendMenu.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.UltimateEgg.Drop;
import pl.mchosting.server.legendy.UltimateEgg.Prize;

/**
 * The rainbow egg of one lobby on its altar ({@link Colosseum#RAINBOW}): it floats and turns there for everybody, tells
 * each player how many shells they have, and it is this very egg that opens ({@link RainbowTimeline}), so one player at
 * a time opens it and the others in the lobby watch. The prize is in the player's save before the opening starts;
 * nothing here can lose it.
 */
final class RainbowStand {
    /** Colour of the light for every {@link Prize}. */
    static final int[] LIGHT = {0x20D6C7, 0xFFAA00, 0xFF5555, 0xFF67C9, 0xA98BFF};
    /** The ten lights round the altar as colours of sparks. */
    private static final int[] RAINBOW = {
        0xFF4A4A, 0xFF9A2E, 0xFFE23D, 0x8DF04A, 0x35C25A, 0x2FD6D0, 0x6FC4FF, 0x4A6BFF, 0x9A5BFF, 0xFF6AD5
    };
    /** Ticks between two poses of the egg at rest, and while it opens; how long the flash of its burst lasts. */
    private static final int REST = 4, SHOW = 2, FLASH = 10;
    /** Ticks in which the sparks round the prize climb from its feet over its head. */
    private static final int HELIX = 46;
    /** The size of a thing that is not there yet: small enough to be nothing, and it still knows its direction. */
    private static final float SPECK = .001f;
    /** A player this close to the altar reads the label; within this reach of the eye the egg can be clicked. */
    private static final double READ = 22, REACH = 5.5;
    /** A player who opens the egg from further away is brought to it; one who looks past it is turned to it. */
    private static final double NEAR = 9, SEEN = Math.toRadians(45);

    private static final Bones BONES = Bones.read("/pomocnicy/jajko.txt").getFirst();
    private static final int TOP = BONES.part("top"), JEWEL = BONES.part("jewel");
    /** Remembers that a player was told about the egg after the last dungeon. */
    private static final String WELCOMED = "rainbow_welcome";

    /** What one player reads at the altar. */
    private static final class Label {
        TextDisplay shown;
        String text = "";
    }

    private final Map<UUID, Label> labels = new HashMap<>();
    /** The egg's body and its parts, the light that carries it and the sign on the altar; empty while nobody is there. */
    private final List<ItemDisplay> egg = new ArrayList<>();

    private ItemDisplay beam, sign;
    private Show show;
    private int age;
    /** Seconds the egg has lived; it lives faster while it opens. */
    private double clock;

    /** One opening. */
    private static final class Show {
        final Member opener;
        final Drop drop;
        final RainbowTimeline line;
        final Consumer<Boolean> done;
        /** Where the opener holds the shells, seen from the altar, and the turn that makes the prize face them. */
        final Vector3f hand;

        final float turn;
        final List<ItemDisplay> shells = new ArrayList<>(), prize = new ArrayList<>();
        /** The light on the altar, the star in it, the ring behind the prize and the wave over the paving. */
        ItemDisplay light, star, halo, wave;

        Expedition.Walk walk;
        TextDisplay name;
        int t, colour = -1;

        Show(Member opener, Drop drop, Location altar, Consumer<Boolean> done) {
            this.opener = opener;
            this.drop = drop;
            this.done = done;
            line = new RainbowTimeline(drop.prize());
            Location at = opener.player.getLocation();
            double x = at.getX() - altar.getX(), z = at.getZ() - altar.getZ();
            hand = new Vector3f((float) x, (float) (at.getY() + 1.1 - altar.getY()), (float) z);
            turn = (float) Math.atan2(-x, -z);
        }

        void remove() {
            for (ItemDisplay e : shells) e.remove();
            for (ItemDisplay e : prize) e.remove();
            for (Entity e : new Entity[] {light, star, halo, wave, name}) if (e != null) e.remove();
        }
    }

    /** The middle of the altar's top. */
    static Location altar(Expedition room) {
        return room.center().add(Colosseum.RAINBOW.x(), Colosseum.RAINBOW_TOP, Colosseum.RAINBOW.z());
    }

    /** The middle of the egg that floats over the altar. */
    Location middle(Expedition room) {
        return altar(room).add(0, RainbowTimeline.FLOAT + 1.2, 0);
    }

    /** Whether somebody's egg is opening now. */
    boolean opening() {
        return show != null;
    }

    boolean busy(Member m) {
        return show != null && show.opener == m;
    }

    /** Whether the player's eyes are on the egg or its altar from up close. */
    boolean aimed(Expedition room, Member m) {
        if (room.battle != null) return false;
        Location eye = m.player.getEyeLocation(), altar = altar(room);
        return eye.getWorld() == altar.getWorld()
                && aimed(
                        eye.getX() - altar.getX(),
                        eye.getY() - altar.getY(),
                        eye.getZ() - altar.getZ(),
                        eye.getDirection().getX(),
                        eye.getDirection().getY(),
                        eye.getDirection().getZ());
    }

    /** Whether a sight line meets the upright cylinder round the altar and the egg within reach. */
    static boolean aimed(double ex, double ey, double ez, double dx, double dy, double dz) {
        for (double t = 0; t <= REACH; t += .1) {
            double y = ey + dy * t;
            if (Math.hypot(ex + dx * t, ez + dz * t) < 1.3
                    && y > -Colosseum.RAINBOW_TOP
                    && y < RainbowTimeline.FLOAT + 3) return true;
        }
        return false;
    }

    /**
     * Opens the egg for {@code m}, whose prize is already saved. {@code done} runs once: when the show is over (true
     * when the player still stands there without another window) or when it was cut short.
     */
    void open(Expedition room, Member m, Drop drop, Consumer<Boolean> done) {
        Location altar = altar(room);
        show = new Show(m, drop, altar, done);
        for (int k = 0; k < UltimateEgg.SHELLS; k++)
            show.shells.add(spawn(altar, part("legendy/skorupka"), new Matrix4f().scale(0)));
        for (Member other : room.party) HatcherySfx.activate(other, altar);
        m.player.sendActionBar(text(hint()));
    }

    /** What the opener reads over the hotbar meanwhile: how to skip, for as long as there is something to skip. */
    String hint() {
        return show != null && RainbowTimeline.skip(show.t) > show.t ? "<gray>Shift • pomiń animację" : "";
    }

    // ------------------------------------------------------------------------------------------ loop

    /**
     * One lobby frame (5 ticks): the egg stands there while its piece of the world does, and the labels are true.
     *
     * @param away who does not look at the lobby now
     */
    void step(Expedition room, Predicate<Member> away) {
        Location altar = altar(room);
        if (egg.isEmpty() || !egg.getFirst().isValid()) {
            remove();
            if (!altar.isChunkLoaded()) return;
            egg.add(spawn(altar, part("legendy/split/egg100_body"), new Matrix4f()));
            for (int part = 0; part < BONES.rig().size(); part++)
                egg.add(spawn(altar, part("legendy/split/egg100_p" + part), new Matrix4f()));
            beam = spawn(altar, WeaponItems.shape("pillar", 0x8F7BE8), new Matrix4f().scale(0));
            sign = spawn(altar, WeaponItems.shape("pryzmat_krag_2", 0xFFFFFF), new Matrix4f().scale(0));
            draw(1);
        }
        labels.entrySet().removeIf(entry -> {
            for (Member m : room.party) if (m.player.getUniqueId().equals(entry.getKey())) return false;
            discard(entry.getValue().shown);
            return true;
        });
        for (Member m : room.party) label(m, altar, !away.test(m));
    }

    private void label(Member m, Location altar, boolean here) {
        Label label = labels.computeIfAbsent(m.player.getUniqueId(), id -> {
            if (Shells.unlocked(m) && Plaza.get(m, WELCOMED) == 0) {
                Plaza.set(m, WELCOMED, 1);
                m.tell("<rainbow>✦ Tęczowe jajko</rainbow> <gray>czeka na Ciebie przed Wylęgarnią. Skorupki, które je"
                        + " otwierają, dają Próby Mistrzów.");
            }
            return new Label();
        });
        boolean read = here && show == null && m.player.getLocation().distanceSquared(altar) < READ * READ;
        if (label.shown != null && (!read || !label.shown.isValid())) {
            label.shown.remove();
            label.shown = null;
        }
        if (!read) return;
        if (label.shown == null) {
            label.text = "";
            label.shown = words(altar.clone().add(0, -.15, 0), .62f, 1.9f, false);
            m.player.showEntity(JavaPlugin.getProvidingPlugin(RainbowStand.class), label.shown);
        }
        String text = String.join("<newline>", lines(m.roster.shells, m.completedDungeons(), Shells.unlocked(m)));
        if (text.equals(label.text)) return;
        label.text = text;
        label.shown.text(text(text));
    }

    /** What the label at the altar says. */
    static List<String> lines(int shells, int dungeons, boolean unlocked) {
        List<String> lines = new ArrayList<>();
        lines.add("<#C8B6FF><bold>✦ TĘCZOWE JAJKO ✦</bold>");
        if (!unlocked) {
            lines.add("<#F1F5FF>" + Ultimate.COUNT + " postaci Ultimate");
            lines.add("<#FFB454>🔒 Ukończ loch " + UltimateEgg.DUNGEON + " • masz " + dungeons);
        } else {
            boolean enough = shells >= UltimateEgg.SHELLS;
            lines.add("<#F1F5FF>Skorupki: " + (enough ? "<#64E99B>" : "<#FFB454>") + shells + "<#9AA8C4>/"
                    + UltimateEgg.SHELLS);
        }
        lines.add("<#F6C453>PPM: <#F1F5FF>otwórz okno jajka");
        return lines;
    }

    /** Every tick: the egg breathes; while it opens, everything of the show moves. */
    void animate(Expedition room) {
        if (egg.isEmpty() || !egg.getFirst().isValid()) return;
        age++;
        if (show == null) {
            clock += .05;
            if (age % REST == 0) draw(REST + 1);
            return;
        }
        Show s = show;
        if (!room.party.contains(s.opener) || !s.opener.player.isOnline()) {
            finish(false);
            return;
        }
        s.t++;
        if (s.t > 5 && s.opener.player.isSneaking() && RainbowTimeline.skip(s.t) > s.t) {
            s.t = RainbowTimeline.skip(s.t);
            for (Member m : room.party) HatcherySfx.cut(m);
            for (ItemDisplay shell : s.shells) shell.remove();
            s.shells.clear();
        }
        if (s.t >= s.line.end()) {
            finish(s.opener.player.getOpenInventory().getType() == InventoryType.CRAFTING);
            return;
        }
        clock += .05 * s.line.egg(s.t).pace();
        events(room, s);
        if (s.t % SHOW == 0) {
            draw(SHOW + 1);
            shells(s);
            prize(s);
        }
    }

    private void finish(boolean free) {
        Show over = show;
        show = null;
        over.remove();
        over.done.accept(free);
    }

    /** The egg, the light under it and the sign on the altar as they are now, reached in {@code ticks}. */
    private void draw(int ticks) {
        RainbowTimeline.Egg now = show == null ? null : show.line.egg(show.t);
        float lift = (now == null ? RainbowTimeline.FLOAT : now.lift()) + .09f * (float) Math.sin(clock * 1.3);
        if (now != null && now.lift() < .3f) lift = now.lift();
        Matrix4f base = new Matrix4f()
                .translate(0, lift, 0)
                .rotateZ(now == null ? 0 : now.lean())
                .rotateY((float) (clock * .2))
                .scale(now == null ? 1 : now.size());
        place(egg.getFirst(), base, ticks);
        Matrix4f[] parts = BONES.pose(clock, 0, 0);
        for (int i = 0; i < parts.length; i++) {
            Matrix4f part = new Matrix4f(base);
            if (now != null && (i == TOP || i == JEWEL)) part.translate(0, now.open(), 0);
            place(egg.get(i + 1), part.mul(parts[i]), ticks);
        }
        // The light carries the egg; it goes while a prize stands in its place.
        float wide = Math.max(SPECK, show == null ? RainbowTimeline.BEAM : show.line.beam(show.t));
        place(beam, new Matrix4f().translate(0, .02f, 0).scale(wide, Math.max(.05f, lift + .1f), wide), ticks);
        place(
                sign,
                new Matrix4f()
                        .translate(0, .04f, 0)
                        .rotateY((float) (-clock * .15))
                        .scale(2.9f),
                ticks);
    }

    private void shells(Show s) {
        for (int k = 0; k < s.shells.size(); k++) {
            var shell = s.line.shell(k, s.t, s.hand);
            place(
                    s.shells.get(k),
                    new Matrix4f()
                            .translate(shell.x(), shell.y(), shell.z())
                            .rotateY(shell.turn())
                            .rotateX(.4f)
                            .scale(.5f * Math.max(SPECK, shell.size())),
                    SHOW + 1);
        }
    }

    private void prize(Show s) {
        if (s.light != null) light(s);
        float grow = Math.max(SPECK, s.line.grow(s.t));
        if (s.prize.isEmpty()) return;
        if (s.drop.prize() == Prize.GEMS) {
            // A cloud of crystals that turns round itself.
            for (int k = 0; k < s.prize.size(); k++) {
                double angle = 2 * Math.PI * k / (s.prize.size() - 1) + s.t * .05;
                boolean middle = k == s.prize.size() - 1;
                float radius = middle ? 0 : .75f * grow;
                place(
                        s.prize.get(k),
                        new Matrix4f()
                                .translate(
                                        (float) Math.cos(angle) * radius,
                                        1.15f + (middle ? 0 : .18f * (float) Math.sin(3 * angle)),
                                        (float) Math.sin(angle) * radius)
                                .scale((middle ? 1.5f : .7f) * grow),
                        SHOW + 1);
            }
            return;
        }
        // Half turned to its new owner: from the very front a long body hides behind its head. A broad one shows its
        // face.
        boolean broad = s.walk != null && s.walk.rig.bones().wide >= s.walk.rig.bones().ahead;
        float sway = (float) ((broad ? .12 : .5) + .25 * Math.sin((s.t - s.line.reveal()) * .06));
        Matrix4f base = new Matrix4f().rotateY(s.turn + sway);
        if (s.walk != null) {
            // The model hangs a block over the ground, a flyer a little higher (CompanionOrbit).
            s.walk.base = base.translate(0, (s.walk.rig.bones().flies ? 1.45f : 1) * grow, 0)
                    .scale(s.walk.size * grow);
            s.walk.show(s.prize.getFirst(), SHOW + 1);
        } else place(s.prize.getFirst(), base.translate(0, 1.66f * grow, 0).scale(2.3f * grow), SHOW + 1);
    }

    /** The light with its star: before the prize comes in front of the column, afterwards behind the prize. */
    private void light(Show s) {
        boolean behind = s.t >= s.line.reveal();
        float size = Math.max(SPECK, s.line.light(s.t));
        place(
                s.light,
                new Matrix4f().translate(0, 1.25f, behind ? -1.3f : .6f).scale((behind ? 3.6f : 3.8f) * size),
                SHOW + 1);
        // The star of the burst stays in the light, small, and turns.
        int since = s.t - RainbowTimeline.burst() - FLASH;
        if (s.star != null && since > 0)
            place(
                    s.star,
                    new Matrix4f().translate(0, 1.25f, 1).rotateZ(since * .05f).scale(2.6f * size),
                    SHOW + 1);
        if (s.halo != null)
            place(
                    s.halo,
                    new Matrix4f()
                            .translate(0, 1.25f, -1.5f)
                            .rotateZ(s.t * .025f)
                            .rotateX((float) Math.PI / 2)
                            .scale(3.5f * Math.max(SPECK, s.line.halo(s.t))),
                    SHOW + 1);
    }

    // ---------------------------------------------------------------------------------------- moments

    /** What happens at single moments of the opening: sounds, sparks, the flight of the halves, the prize. */
    private void events(Expedition room, Show s) {
        Location altar = altar(room);
        if (s.walk != null) s.walk.live();
        int swallowed = RainbowTimeline.swallowed(s.t), shaking = s.t - RainbowTimeline.GATHER - RainbowTimeline.FEED;
        if (s.t <= 2 * UltimateEgg.SHELLS && s.t % 2 == 1)
            note(room, altar, Sound.ENTITY_ITEM_PICKUP, .35f, .8f + s.t * .02f);
        if (swallowed >= 0) {
            note(room, altar, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1, (float) Math.pow(2, (swallowed * 1.8 - 9) / 12));
            Location middle = altar.clone().add(0, RainbowTimeline.MIDDLE, 0);
            Color colour = Color.fromRGB(RAINBOW[swallowed]);
            room.world.spawnParticle(
                    Particle.DUST, middle, 14, .55, .7, .55, 0, new Particle.DustOptions(colour, 1.3f));
            // Its light in the ring wakes up.
            ring(room, swallowed, 1);
        }
        if (shaking == 0) for (Member m : room.party) HatcherySfx.tension(m, altar);
        if (shaking > 0 && shaking < RainbowTimeline.TENSION && shaking % 5 == 0) {
            for (Member m : room.party) HatcherySfx.wobble(m, altar, shaking / (double) RainbowTimeline.TENSION);
            for (int k = 0; k < RAINBOW.length; k++) ring(room, k, 1 + shaking / 9);
        }
        if (s.t == RainbowTimeline.burst() - HatcherySfx.CRACK_LEAD)
            for (Member m : room.party) HatcherySfx.crack(m, altar);
        if (s.t == RainbowTimeline.burst()) burst(room, s, altar);
        if (s.t == RainbowTimeline.burst() + 3) {
            place(s.wave, new Matrix4f().translate(0, -.9f, 0).scale(9.5f), 11);
            place(s.star, new Matrix4f().translate(0, 1.25f, 1).scale(6.5f), 6);
        }
        if (s.t == RainbowTimeline.burst() + FLASH) {
            s.wave.setItemStack(WeaponItems.shape("pryzmat_tecza_2", 0xFFFFFF));
        }
        if (s.t == RainbowTimeline.burst() + 15) s.wave.remove();
        if (s.t >= RainbowTimeline.burst() && s.t < s.line.reveal()) {
            int colour = s.line.colour(s.t);
            if (colour != s.colour) {
                s.colour = colour;
                s.light.setItemStack(WeaponItems.shape("glow", LIGHT[colour]));
                beam.setItemStack(WeaponItems.shape("pillar", LIGHT[colour]));
                note(room, altar, Sound.BLOCK_NOTE_BLOCK_BELL, .9f, (float) Math.pow(2, (colour * 3 - 6) / 12.0));
            }
        }
        if (s.t == s.line.reveal()) reveal(room, s, altar);
        if (s.t > s.line.reveal() && s.t < s.line.leave()) {
            boolean ultimate = s.drop.prize() == Prize.ULTIMATE;
            int since = s.t - s.line.reveal();
            if (since % 2 == 0)
                helix(room, altar, since, ultimate ? -1 : LIGHT[s.drop.prize().ordinal()]);
            if (ultimate && since % 6 == 0) ring(room, since / 6 % 10, 2);
        }
        if (s.t == s.line.leave()) {
            if (s.name != null) s.name.remove();
            beam.setItemStack(WeaponItems.shape("pillar", 0x8F7BE8));
        }
    }

    /** Two sparks climb round the prize, one opposite the other; they never cover it. {@code rgb} -1: every colour. */
    private static void helix(Expedition room, Location altar, int since, int rgb) {
        for (int k = 0; k < 2; k++) {
            double angle = since * .17 + Math.PI * k, height = .15 + 2.6 * (since % HELIX) / HELIX;
            Color colour = Color.fromRGB(rgb < 0 ? RAINBOW[(since / 4 + 5 * k) % RAINBOW.length] : rgb);
            room.world.spawnParticle(
                    Particle.DUST,
                    altar.clone().add(1.75 * Math.cos(angle), height, 1.75 * Math.sin(angle)),
                    1,
                    0,
                    0,
                    0,
                    0,
                    new Particle.DustOptions(colour, .9f));
        }
    }

    /** Sparks rise from light {@code k} of the ring in the paving. */
    private static void ring(Expedition room, int k, int count) {
        double a = 2 * Math.PI * k / RAINBOW.length;
        Location at = altar(room).add(3 * Math.sin(a), .25 - Colosseum.RAINBOW_TOP, -3 * Math.cos(a));
        room.world.spawnParticle(
                Particle.DUST,
                at,
                3 * count,
                .12,
                .35,
                .12,
                0,
                new Particle.DustOptions(Color.fromRGB(RAINBOW[k]), 1.2f));
    }

    private static void burst(Expedition room, Show s, Location altar) {
        for (ItemDisplay shell : s.shells) shell.remove();
        s.shells.clear();
        s.wave = spawn(
                altar,
                WeaponItems.shape("pryzmat_tecza", 0xFFFFFF),
                new Matrix4f().translate(0, -.9f, 0).scale(1));
        s.star = spawn(
                altar,
                WeaponItems.shape("pryzmat_blysk", 0xFFFFFF),
                new Matrix4f().translate(0, 1.25f, 1).scale(1));
        s.star.setBillboard(Display.Billboard.CENTER);
        s.light = spawn(altar, WeaponItems.shape("glow", 0xFFFFFF), new Matrix4f().scale(0));
        s.light.setBillboard(Display.Billboard.CENTER);
        Location middle = altar.clone().add(0, 1.4, 0);
        room.world.spawnParticle(Particle.FLASH, middle, 1, 0, 0, 0, 0, Color.WHITE);
        room.world.spawnParticle(Particle.FIREWORK, middle, 30, .2, .3, .2, .18);
        note(room, altar, Sound.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, .8f, .8f);
    }

    private static void reveal(Expedition room, Show s, Location altar) {
        Prize prize = s.drop.prize();
        int hero = s.drop.hero();
        Roster roster = s.opener.roster;
        s.star.remove();
        s.star = null;
        s.halo = spawn(
                altar,
                prize == Prize.ULTIMATE
                        ? WeaponItems.shape("pryzmat_tecza", 0xFFFFFF)
                        : WeaponItems.shape("circle", LIGHT[prize.ordinal()]),
                new Matrix4f().scale(0));
        s.halo.setBillboard(Display.Billboard.CENTER);
        if (prize == Prize.GEMS)
            for (int k = 0; k < 7; k++) {
                ItemDisplay gem = spawn(altar, WeaponItems.shape("gem", 0xA6FFF4), new Matrix4f().scale(0));
                gem.setBillboard(Display.Billboard.VERTICAL);
                s.prize.add(gem);
            }
        else {
            CompanionGait.Rig rig = CompanionGait.of(hero, Ultimate.STARS);
            if (rig != null && rig.bones() != null) {
                s.prize.add(spawn(altar, part(CompanionGait.model(hero, Ultimate.STARS, -1)), new Matrix4f().scale(0)));
                ItemDisplay[] parts = new ItemDisplay[rig.size()];
                for (int part = 0; part < parts.length; part++) {
                    parts[part] = spawn(
                            altar, part(CompanionGait.model(hero, Ultimate.STARS, part)), new Matrix4f().scale(0));
                    s.prize.add(parts[part]);
                }
                s.walk = new Expedition.Walk(rig, parts, CompanionGait.size(hero, Ultimate.STARS));
            } else s.prize.add(spawn(altar, hero(roster, hero), new Matrix4f().scale(0)));
        }
        int rank = prize == Prize.GEMS ? 2 : Math.min(6, prize.rank);
        for (Member m : room.party) HatcherySfx.reveal(m, altar, rank);
        Location middle = altar.clone().add(0, 1.2, 0);
        Color colour = Color.fromRGB(LIGHT[prize.ordinal()]);
        room.world.spawnParticle(Particle.FLASH, middle, 1, 0, 0, 0, 0, colour);
        // Fast sparks: in a moment they are past the prize and hide nothing of it.
        room.world.spawnParticle(Particle.END_ROD, middle, 12 + 6 * prize.ordinal(), .2, .3, .2, .3);
        if (prize.ordinal() >= Prize.SECRET.ordinal()) {
            room.world.spawnParticle(Particle.TOTEM_OF_UNDYING, middle, 60, .4, .5, .4, .5);
            note(room, altar, Sound.UI_TOAST_CHALLENGE_COMPLETE, .8f, 1);
        }
        s.name = words(altar.clone().add(0, prize == Prize.GEMS ? 2.4 : 2.95, 0), .75f, .5f, true);
        s.name.text(text(String.join("<newline>", name(roster, s.drop))));
    }

    /** What stands over the prize. */
    static List<String> name(Roster roster, Drop drop) {
        if (drop.prize() == Prize.GEMS) return List.of("<#20D6C7><bold>◆ " + drop.prize().label + "</bold>");
        int hero = drop.hero(), rank = Roster.rank(hero);
        String colour = "<" + Roster.COLORS[rank] + ">";
        return List.of(
                colour + "<bold>" + Roster.NAMES[hero] + "</bold>",
                colour + Roster.RANKS[rank] + " <gray>• " + CompanionScreen.element(hero),
                drop.fresh() ? "<#64E99B>✦ NOWY POMOCNIK" : "<#9AA8C4>Kopia • masz " + roster.copies[hero]);
    }

    // --------------------------------------------------------------------------------------- entities

    private static void note(Expedition room, Location at, Sound sound, float volume, float pitch) {
        for (Member m : room.party)
            if (m.loadout.volume > 0 && m.player.isOnline()) m.player.playSound(at, sound, volume, pitch);
    }

    private static ItemDisplay spawn(Location at, ItemStack item, Matrix4f pose) {
        return at.getWorld().spawn(at, ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.addScoreboardTag(Showcase.TAG);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            e.setItemStack(item);
            e.setViewRange(1.5f);
            e.setTransformationMatrix(pose);
        });
    }

    /** Words that turn to the eyes of every reader and stand {@code front} blocks nearer to them than {@code at}. */
    private static TextDisplay words(Location at, float size, float front, boolean everybody) {
        return at.getWorld().spawn(at, TextDisplay.class, e -> {
            e.setPersistent(false);
            e.setVisibleByDefault(everybody);
            e.addScoreboardTag(Showcase.TAG);
            e.setBillboard(Display.Billboard.CENTER);
            e.setAlignment(TextDisplay.TextAlignment.CENTER);
            e.setLineWidth(300);
            e.setShadowed(true);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setBackgroundColor(Color.fromARGB(0xB4, 0x10, 0x18, 0x2C));
            e.setTransformationMatrix(new Matrix4f().translate(0, 0, front).scale(size));
        });
    }

    private static void discard(Entity entity) {
        if (entity != null) entity.remove();
    }

    private void remove() {
        egg.forEach(Entity::remove);
        egg.clear();
        discard(beam);
        discard(sign);
        beam = sign = null;
    }

    /** Removes everything (a battle starts, the lobby empties, the plugin stops); an opening ends without its window. */
    void clear() {
        remove();
        labels.values().forEach(label -> discard(label.shown));
        labels.clear();
        if (show != null) finish(false);
    }

    /** Where the player has to be to watch an opening, or null when they already stand well. */
    static Location view(Expedition room, Player player) {
        Location altar = altar(room), at = player.getLocation();
        if (at.getWorld() != altar.getWorld() || at.distanceSquared(altar) > NEAR * NEAR)
            return room.at(Colosseum.RAINBOW_LANDING);
        Vector way = altar.add(0, RainbowTimeline.MIDDLE, 0)
                .subtract(player.getEyeLocation())
                .toVector();
        return at.getDirection().angle(way) < SEEN ? null : at.setDirection(way);
    }
}
