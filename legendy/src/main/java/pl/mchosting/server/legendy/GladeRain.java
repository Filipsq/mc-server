package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.DuelMotion.mix;
import static pl.mchosting.server.legendy.DuelProps.glide;
import static pl.mchosting.server.legendy.DuelProps.sized;
import static pl.mchosting.server.legendy.LooseProps.facing;
import static pl.mchosting.server.legendy.LooseProps.some;
import static pl.mchosting.server.legendy.MatronFight.DRY;
import static pl.mchosting.server.legendy.MatronFight.HERS;
import static pl.mchosting.server.legendy.MatronFight.POURS;
import static pl.mchosting.server.legendy.MatronFight.WARNS;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.util.Transformation;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.MatronFight.Act;
import pl.mchosting.server.legendy.MatronFight.Parasol;

/**
 * The rain of spores as it is seen: the clouds over the glade, what falls out of them, the green light under whatever keeps
 * it off, and the caps of the tall toadstools, which fold like parasols when they have had enough.
 */
final class GladeRain {
    /** How high the clouds hang, how many there are, and ticks they need to get there. */
    private static final double SKY = 13;

    private static final int CLOUDS = 15, FLIES = 22;
    /** How far apart the sheets of the rain are, and how far they keep off a place that stays dry. */
    private static final double APART = 4.3, OFF = 1.35;
    /** Ticks in which the rain comes down and in which it stops. */
    private static final int FALLS = 5, STOPS = 5;

    private final MatronProps props;
    private final MatronFight fight;
    private final List<Cap> caps;

    private final List<ItemDisplay> clouds = new ArrayList<>(), signs = new ArrayList<>(), sheets = new ArrayList<>();
    /** The shower whose dry places shine now, and the one that falls; -1 for none. */
    private int announced = -1, falling = -1;

    GladeRain(MatronProps props, MatronFight fight) {
        this.props = props;
        this.fight = fight;
        caps = fight.parasols.stream().map(Cap::new).toList();
    }

    void step() {
        caps.forEach(Cap::step);
        boolean rains = fight.act() == Act.RAIN && fight.shower < fight.showers;
        clouds(rains);
        int since = rains ? fight.since() : -1;
        signs(since >= 0 && since < WARNS + POURS ? fight.shower : -1);
        sheets(since >= WARNS - FALLS + 1 && since < WARNS + POURS ? fight.shower : -1);
        if (rains && fight.pours()) wets();
    }

    // ---------------------------------------------------------------- the clouds

    private void clouds(boolean rains) {
        if (!rains) {
            if (clouds.isEmpty()) return;
            clouds.forEach(cloud -> props.vanishes(cloud, 14));
            clouds.clear();
            return;
        }
        int at = fight.at();
        // She puffs them out of her cap, one after another.
        if (clouds.size() < CLOUDS && at >= 3) {
            int i = clouds.size();
            double far = 16.5 * Math.sqrt((i + .5) / CLOUDS), angle = i * 2.4;
            ItemDisplay cloud = props.floats("grzyby_chmurka", props.spores(), props.at(0, 11, 0));
            cloud.setTransformation(sized(1, .8, 1, 0));
            cloud.setTeleportDuration(FLIES);
            clouds.add(cloud);
            double wide = 9 + some(1.6);
            props.later(() -> {
                cloud.teleport(props.at(far * Math.sin(angle), SKY + 1.6 + some(1.2), far * Math.cos(angle)));
                glide(cloud, sized(wide, wide * .62, 1, 0), FLIES);
            });
            if (i % 3 == 0) {
                props.world.playSound(props.at(0, 9, 0), Sound.ENTITY_PUFFER_FISH_BLOW_UP, 3, .5f);
                props.world.playSound(props.at(0, 9, 0), Sound.ENTITY_BREEZE_SHOOT, 1.6f, .5f);
            }
        }
        if (at % 9 == 0)
            props.world.playSound(props.at(0, 12, 0), Sound.WEATHER_RAIN_ABOVE, fight.pours() ? 3 : .8f, .6f);
    }

    // ---------------------------------------------------------------- where it stays dry

    private void signs(int shower) {
        if (announced == shower) return;
        announced = shower;
        signs.forEach(ItemDisplay::remove);
        signs.clear();
        if (shower < 0) return;
        if (fight.last()) {
            dry(0, 0, HERS);
            for (int i = 0; i < 7; i++) {
                double angle = i * 2 * Math.PI / 7;
                signs.add(props.sunbeam(4.4 * Math.sin(angle), 4.4 * Math.cos(angle), 2.6, 6, MatronProps.SAFE));
            }
            return;
        }
        for (Parasol parasol : fight.parasols) {
            if (!parasol.open()) continue;
            dry(parasol.x, parasol.z, DRY);
            signs.add(props.sunbeam(parasol.x, parasol.z, 2 * DRY, 5.2, MatronProps.SAFE));
        }
    }

    private void dry(double x, double z, double radius) {
        double wide = 2 * radius;
        signs.add(props.paint("ring", MatronProps.SAFE, x, .13, z, sized(wide, 1, wide, 0)));
        signs.add(props.paint("shock", MatronProps.SAFE, x, .11, z, sized(wide * .97, 1, wide * .97, 0)));
        props.world.playSound(props.at(x, 1, z), Sound.BLOCK_BEACON_ACTIVATE, 1.6f, 1.6f);
        props.world.playSound(props.at(x, 3, z), Sound.BLOCK_BIG_DRIPLEAF_TILT_UP, 1.6f, .7f);
    }

    // ---------------------------------------------------------------- what falls

    private void sheets(int shower) {
        if (falling == shower) return;
        falling = shower;
        for (ItemDisplay sheet : sheets) {
            sheet.setTeleportDuration(STOPS);
            sheet.teleport(sheet.getLocation().add(0, -SKY / 2, 0));
            float wide = sheet.getTransformation().getScale().x;
            glide(sheet, sized(wide, .02, 1, 0), STOPS);
            props.leaving.put(sheet, props.clock + STOPS + 1);
        }
        sheets.clear();
        if (shower < 0) return;
        int most = (int) Math.ceil(Lair.GLADE.side / APART);
        for (int i = -most; i <= most; i++)
            for (int j = -most - 1; j <= most + 1; j++) {
                double x = APART * (i + (Math.floorMod(j, 2) == 0 ? 0 : .5)) + some(.5), z = .88 * APART * j + some(.5);
                if (Lair.GLADE.edge(x, z) < -.6 && wet(x, z, OFF)) sheets.add(sheet(x, z, 4.6));
            }
        // Close round every dry place it falls like a curtain.
        if (fight.last()) curtain(0, 0, HERS, 13);
        else for (Parasol parasol : fight.parasols) if (parasol.open()) curtain(parasol.x, parasol.z, DRY, 7);
        props.world.playSound(props.at(0, 8, 0), Sound.ITEM_TRIDENT_RIPTIDE_2, 4, .5f);
        props.world.playSound(props.at(0, 8, 0), Sound.BLOCK_HONEY_BLOCK_BREAK, 4, .5f);
    }

    /** Whether it rains here and so far around. */
    private boolean wet(double x, double z, double off) {
        if (fight.last()) return Math.hypot(x, z) > HERS + off;
        return fight.parasols.stream()
                .noneMatch(parasol -> parasol.open() && Math.hypot(parasol.x - x, parasol.z - z) <= DRY + off);
    }

    private void curtain(double x, double z, double radius, int parts) {
        double far = radius + .9;
        for (int i = 0; i < parts; i++) {
            double angle = (i + .5 * Math.random()) * 2 * Math.PI / parts;
            double px = x + far * Math.sin(angle), pz = z + far * Math.cos(angle);
            if (Lair.GLADE.edge(px, pz) < -.4) sheets.add(sheet(px, pz, 2.6));
        }
    }

    /** One sheet of it: it comes down from the clouds. */
    private ItemDisplay sheet(double x, double z, double wide) {
        ItemDisplay sheet = props.stands(WeaponItems.dyed("legendy/glade_rain", props.spores()), props.at(x, SKY, z));
        sheet.setTransformation(sized(wide, .02, 1, 0));
        sheet.setTeleportDuration(FALLS);
        props.later(() -> {
            sheet.teleport(props.at(x, SKY / 2, z));
            glide(sheet, sized(wide, SKY, 1, 0), FALLS);
        });
        return sheet;
    }

    /** Where it hits the ground, and what runs off the caps that keep it off. */
    private void wets() {
        if (!fight.last())
            fight.parasols.stream().filter(parasol -> parasol.open()).forEach(this::drips);
        for (int i = 0; i < 9; i++) {
            double x = some(Lair.GLADE.side), z = some(Lair.GLADE.side);
            if (Lair.GLADE.edge(x, z) > -.6 || !wet(x, z, .5)) continue;
            if (i < 3) props.splash("ring", x, z, 1 + Math.random(), 4, 8, props.spores());
            else props.dusts(x, .2, z, 3, .3);
        }
    }

    private void drips(Parasol parasol) {
        double angle = 2 * Math.PI * Math.random();
        double x = parasol.x + 3.6 * Math.sin(angle), z = parasol.z + 3.6 * Math.cos(angle);
        props.world.spawnParticle(Particle.FALLING_SPORE_BLOSSOM, props.at(x, 4.8, z), 1);
    }

    // ---------------------------------------------------------------- the caps

    /** The cap of one of the tall toadstools: blocks as long as it is open, and a model as long as it is not. */
    private final class Cap {
        /** Ticks in which it folds and opens, and for how long blocks and model are both there. */
        private static final int FOLDS = 8, OPENS = 11, BOTH = 2;
        /** How high the middle of its model is as long as it is open, and when it is folded. */
        private static final double MIDDLE = GladeLair.CAP + 5, HANGS = GladeLair.CAP + 5.9;
        /** The model has four units to a block; it stays inside the blocks for as long as both are there. */
        private static final double SIZE = 4 * .996;

        private static final double THIN = .34, LONG = 1.3;

        final Parasol parasol;
        private final Block foot;
        private ItemDisplay body;
        /** The tick in which it began to open, or -1. */
        private int opens = -1;

        Cap(Parasol parasol) {
            this.parasol = parasol;
            foot = props.at(parasol.x, 0, parasol.z).getBlock();
            // A server that was stopped in the middle of a shower has left it without one.
            build(true);
        }

        private void build(boolean open) {
            for (int dx = -4; dx <= 4; dx++)
                for (int dz = -4; dz <= 4; dz++)
                    for (int h = 0; h < GladeLair.LAYERS; h++) {
                        String block = GladeLair.cap(dx, h, dz);
                        if (block == null) continue;
                        foot.getRelative(dx, GladeLair.CAP - 1 + h, dz)
                                .setBlockData(
                                        open
                                                ? Bukkit.createBlockData("minecraft:" + GladeLair.state(block))
                                                : Material.AIR.createBlockData(),
                                        false);
                    }
        }

        private Transformation held(double folded) {
            float wide = (float) (SIZE * mix(1, THIN, folded)), high = (float) (SIZE * mix(1, LONG, folded));
            Vector3f at = new Vector3f((float) parasol.x, (float) mix(MIDDLE, HANGS, folded), (float) parasol.z);
            return LooseProps.held(at, facing(.9 * folded), new Vector3f(wide, high, wide));
        }

        void step() {
            int now = fight.now();
            // One that opened now would have to fold again before the last shower.
            boolean stays = body != null && fight.act() == Act.RAIN && fight.shower >= fight.showers - 2;
            folds(stays || !parasol.open() && now < parasol.opens - OPENS);
        }

        void folds(boolean folded) {
            if (folded && (body == null || opens >= 0)) {
                if (body == null) body = props.model("glade_cap", held(0));
                ItemDisplay cap = body;
                if (opens < 0 || props.clock >= opens + OPENS) build(false);
                opens = -1;
                props.later(() -> glide(cap, held(1), FOLDS));
                props.world.playSound(props.at(parasol.x, 6, parasol.z), Sound.BLOCK_BIG_DRIPLEAF_TILT_DOWN, 3, .5f);
                props.world.playSound(props.at(parasol.x, 6, parasol.z), Sound.ITEM_ARMOR_EQUIP_ELYTRA, 2.4f, .6f);
                // All that has lain on it slides off.
                for (int i = 0; i < 10; i++) {
                    double angle = i * Math.PI / 5;
                    props.dusts(parasol.x + 3.4 * Math.sin(angle), 5, parasol.z + 3.4 * Math.cos(angle), 5, .3);
                }
            } else if (!folded && body != null) opens();
        }

        private void opens() {
            if (opens < 0) {
                opens = props.clock;
                glide(body, held(0), OPENS);
                props.world.playSound(props.at(parasol.x, 6, parasol.z), Sound.BLOCK_BIG_DRIPLEAF_TILT_UP, 3, .5f);
            }
            if (props.clock == opens + OPENS) {
                build(true);
                props.world.playSound(props.at(parasol.x, 6, parasol.z), Sound.BLOCK_FUNGUS_PLACE, 2, .6f);
            }
            if (props.clock < opens + OPENS + BOTH) return;
            body.remove();
            body = null;
            opens = -1;
        }

        /** Everybody goes. */
        void leaves(boolean open) {
            build(open);
            if (body != null) body.remove();
            body = null;
        }

        /** Whether it stands where in the end the ways out of the glade are. */
        boolean inTheWay() {
            return parasol.z < -9;
        }
    }

    // ---------------------------------------------------------------- the end

    void clear() {
        for (List<ItemDisplay> all : List.of(clouds, signs, sheets)) {
            all.forEach(ItemDisplay::remove);
            all.clear();
        }
        announced = falling = -1;
    }

    /** She is dead: all caps open once more, but for the two that would hide the ways out. */
    void ends() {
        for (Cap cap : caps) cap.folds(cap.inTheWay());
    }

    /** @param beaten whether the ways out of the glade are where two of the caps would be */
    void leaves(boolean beaten) {
        for (Cap cap : caps) cap.leaves(!(beaten && cap.inTheWay()));
    }

    /** A green or golden glow round a cap, for whoever looks for one. */
    static void outline(ItemDisplay display, int color) {
        display.setGlowing(color != 0);
        if (color != 0) display.setGlowColorOverride(Color.fromRGB(color));
    }
}
