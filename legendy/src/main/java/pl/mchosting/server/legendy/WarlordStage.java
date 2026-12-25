package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.boss.BarColor;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.DuelBody.Solid;
import pl.mchosting.server.legendy.DuelFight.Part;
import pl.mchosting.server.legendy.WarlordFight.Act;
import pl.mchosting.server.legendy.WarlordFight.Drum;
import pl.mchosting.server.legendy.WarlordFight.Rush;
import pl.mchosting.server.legendy.WarlordFight.Trunk;
import pl.mchosting.server.legendy.rig.Rig;

/**
 * The goblin king's fight in his war {@link Lair#CAMP} as the party lives through it: his hooves on the ground, his horns
 * in the trunks, the horn that calls his drums and his catapults, and the smallest goblin of the valley who is left when
 * the crown is off his head. The models and the table of his bones are made by {@code resourcepack/legendy_camp.py}.
 */
final class WarlordStage extends DuelStage<Act, WarlordFight, WarlordMotion, WarlordProps> {
    static final String KEY = "warlord";
    private static final DuelBody.Look LOOK = new DuelBody.Look(
            KEY,
            "",
            List.of(),
            Map.of(
                    Part.HEAD, List.of("head", "jaw", "chest", "spine", "hips"),
                    Part.RIGHT, List.of(),
                    Part.LEFT, List.of()));

    private static final int DUST = WarlordProps.DUST, SHADOW = 0xa259ff;
    /** The hour when his camp burns, and how fast it gets dark. */
    private static final long DUSK = 12900, FALLS = 200;
    /** How far around his middle he is hit, and how tall he is. */
    private static final double REACH = 2.1, TALL = 5.6;
    /** Half the width of his hips, chest, head, fists and elbows with their spikes, and enough for a pair of eyes. */
    private static final double WIDE = 2.1, BROAD = 2.3, SKULL = 1.6, FIST = 1.2, ELBOW = 1.75;
    /** The share of his own health each of his drums has. */
    private static final double SKIN = .028;

    private final Map<Drum, Skin> skins = new IdentityHashMap<>();
    /** How many of the blows of this act have been seen to land. */
    private int landed;

    /** A war drum that can be broken. */
    private final class Skin implements Limb {
        private final Drum drum;
        private final ItemDisplay stand;

        Skin(Drum drum) {
            this.drum = drum;
            stand = props.drum(drum);
        }

        @Override
        public Entity mark() {
            return stand;
        }

        @Override
        public Entity bearer() {
            return stand;
        }

        @Override
        public boolean flesh() {
            return false;
        }

        @Override
        public Location feet() {
            return props.at(drum.x, 0, drum.z);
        }

        @Override
        public double radius() {
            return Drum.RADIUS;
        }

        @Override
        public double height() {
            return 3.4;
        }

        @Override
        public double share() {
            return drum.whole() && fight.drums.contains(drum) ? 1 : 0;
        }
    }

    /** @param first the word of the feat he shows as soon as he has come, or null (tests) */
    WarlordStage(Expedition room, String first) {
        this(room, RigBoss.load(KEY), fight(room.battle, first));
    }

    private WarlordStage(Expedition room, Rig rig, WarlordFight fight) {
        super(room, fight, rig, new WarlordMotion(rig, fight), LOOK, new WarlordProps(room.center(), fight));
        whole(REACH, TALL);
    }

    private static WarlordFight fight(Battle battle, String first) {
        WarlordFight fight = new WarlordFight(
                ThreadLocalRandom.current(),
                (double) battle.threshold() / battle.maxEnemy(),
                battle.awakened,
                battle.lesson());
        if (first != null) fight.next(first);
        return fight;
    }

    // ---------------------------------------------------------------- his body

    @Override
    Vector3f spot(Part part) {
        Vector3f hips = body.point("hips", 0, 0, 0);
        return new Vector3f(hips.x, (float) (motion.y + TALL / 2), hips.z);
    }

    @Override
    List<Solid> solids() {
        List<Solid> out = new ArrayList<>();
        for (Drum drum : fight.drums) if (drum.whole()) out.add(Solid.round(drum.x, drum.z, Drum.RADIUS));
        // Nobody stays up on a stump.
        for (Trunk trunk : fight.trunks) if (!trunk.stands()) out.add(Solid.round(trunk.x, trunk.z, Lair.TRUNK - .1));
        Vector3f hips = body.point("hips", 0, 0, 0), chest = body.point("chest", 0, 0, 4);
        out.add(new Solid(hips, WIDE, hips, WIDE));
        out.add(new Solid(chest, BROAD, chest, BROAD));
        // When he leans on his axe or is stuck in a trunk, his head and his arms hang where the eyes of the party are.
        Vector3f skull = raised("head", 2, 4, .2);
        out.add(new Solid(skull, SKULL, skull, SKULL));
        for (String arm : List.of("lower_r", "lower_l"))
            out.add(new Solid(raised(arm, -18.5, 0, 1), FIST, raised(arm, -1, 0, 1), ELBOW));
        return out;
    }

    /** A point in the middle of a limb, higher by what it is thinner than those a {@link Solid} is made for. */
    private Vector3f raised(String bone, double y, double z, double by) {
        return body.point(bone, 0, y, z).add(0, (float) by, 0);
    }

    @Override
    boolean quick() {
        int t = fight.at(), impact = fight.impact();
        return motion.hurries()
                || switch (act) {
                    case ENTER -> t > WarlordFight.JUMPS - 2 && t < WarlordFight.ALIGHTS + 3;
                    case CHOP, SWEEP, LEAP, BULL -> near(t, impact);
                    case DRUMS -> t < WarlordFight.SITS + 2 || near(t, impact);
                    case SIEGE -> t < WarlordFight.SITS + 2;
                    default -> false;
                };
    }

    @Override
    void moved() {
        props.hand = body.point("paw_l", 0, -2, 2);
        props.brow = body.point("head", 0, 3, 1).add(0, 2.5f, 0);
    }

    // ---------------------------------------------------------------- what weapons reach

    @Override
    List<Limb> things() {
        List<Limb> out = new ArrayList<>();
        if (act == Act.DRUMS && fight.at() < WarlordFight.TIME)
            for (Drum drum : fight.drums) if (drum.whole()) out.add(skins.computeIfAbsent(drum, Skin::new));
        return out;
    }

    @Override
    void struck(Limb thing, double share) {
        Drum drum = ((Skin) thing).drum;
        fight.cracks(drum, share / SKIN);
        props.sore(drum);
    }

    @Override
    void glances(Location spot) {
        world.spawnParticle(Particle.ELECTRIC_SPARK, spot, 6, .15, .15, .15, .2);
        world.playSound(spot, Sound.BLOCK_ANVIL_LAND, .5f, 1.7f);
    }

    @Override
    void frozen() {
        world.spawnParticle(Particle.SNOWFLAKE, face().add(0, 3, 0), 24, 1.4, 1.6, 1.4, .02);
    }

    @Override
    Sound hurt() {
        return Sound.ENTITY_PLAYER_HURT;
    }

    @Override
    BarColor color() {
        return act.feat() ? BarColor.GREEN : act == Act.STUN ? BarColor.YELLOW : null;
    }

    // ---------------------------------------------------------------- what is seen and heard

    /** A bull, a boar and a warlord in one voice. */
    private void bellows(double volume, double pitch) {
        head(Sound.ENTITY_RAVAGER_ROAR, volume, pitch);
        head(Sound.ENTITY_PIGLIN_BRUTE_ANGRY, volume, pitch - .1);
        head(Sound.ENTITY_HOGLIN_ANGRY, volume * .8, pitch - .1);
    }

    private void grunts(double pitch) {
        head(Sound.ENTITY_RAVAGER_ATTACK, 2, pitch);
        head(Sound.ENTITY_PIGLIN_BRUTE_AMBIENT, 2, pitch - .1);
    }

    /** Something as heavy as he is comes down in the yard. */
    private void thump(double x, double z, double size, int stays) {
        props.splash("shock", x, z, size * 1.5, 5, 11, DUST);
        props.splash("tytan_rysy", x, z, size, 2, stays, 0xffffff);
        props.rubble(x, .3, z, Material.COARSE_DIRT, (int) (12 * size), size * .22);
        Location spot = props.at(x, .3, z);
        for (int i = 0; i < 26; i++) {
            double angle = i * 2 * Math.PI / 26;
            world.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, spot, 0, Math.cos(angle), .04, Math.sin(angle), .22);
        }
        noise(x, 0, z, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 2.4, .6);
        noise(x, 0, z, Sound.BLOCK_ROOTED_DIRT_BREAK, 2, .5);
        noise(x, 0, z, Sound.ENTITY_GENERIC_EXPLODE, .7, .6);
    }

    /** The whole yard shakes. */
    private void quakes(double x, double z) {
        thump(x, z, 13, 50);
        props.splash("shock", 0, 0, 50, 9, 15, DUST);
        props.splash("tytan_fala", 0, 0, 44, 9, 14, 0xffffff);
        for (int i = 0; i < 12; i++) {
            double angle = i * 2 * Math.PI / 12 + .3 * Math.random(), far = 7 + 10 * Math.random();
            props.dust(far * Math.sin(angle), far * Math.cos(angle), 4 + 2 * Math.random());
        }
        noise(0, 1, 0, Sound.ENTITY_GENERIC_EXPLODE, 4, .5);
        noise(0, 1, 0, Sound.ENTITY_WARDEN_SONIC_BOOM, 2, .5);
    }

    /** A spot so far before him. */
    private double[] ahead(double far) {
        return new double[] {fight.x + far * Math.sin(fight.faces), fight.z + far * Math.cos(fight.faces)};
    }

    @Override
    void ends(Act before) {
        landed = 0;
        skins.clear();
    }

    @Override
    void begins() {
        switch (act) {
            case SWEEP, WHIRL, BOMBS -> grunts(.7);
            case LEAP -> grunts(.6);
            case STUN -> props.gasp();
            default -> {}
        }
    }

    @Override
    void cues() {
        acts();
        steps();
        turns(fight.awakened() ? DUSK : day, FALLS);
    }

    private void acts() {
        int t = fight.at();
        switch (act) {
            case ENTER -> enters(t);
            case CHOP -> chops(t);
            case SWEEP -> sweeps(t - fight.impact());
            case WHIRL -> whirls(t);
            case RUSH, BULL -> charges(t);
            case LEAP -> {
                if (t == WarlordFight.CROUCHES) leaps();
                if (t == fight.impact()) alights(fight.goalX(), fight.goalZ(), 2 * WarlordFight.STOMPS + 1, 40);
            }
            case BOMBS -> hurls(t);
            case DRUMS -> drums(t);
            case SIEGE -> sieges(t);
            case RAGE -> rages(t);
            case STUN -> stunned(t);
            default -> {}
        }
    }

    /** One hears where he is, and that he is heavy. */
    private void steps() {
        int foot = motion.trod();
        if (foot == 0 || motion.y > 2.5) return;
        boolean runs = motion.hurries();
        Vector3f at = body.point(foot > 0 ? "foot_r" : "foot_l", 0, 0, 2);
        props.rubble(at.x, .15, at.z, Material.COARSE_DIRT, runs ? 16 : 6, .35);
        noise(at.x, 0, at.z, Sound.ENTITY_RAVAGER_STEP, runs ? 2.4 : 1.2, runs ? .8 : .6);
        if (runs) noise(at.x, 0, at.z, Sound.ENTITY_IRON_GOLEM_STEP, 2, .5);
    }

    private void enters(int t) {
        double throne = WarlordFight.THRONE;
        if (t == 3) noise(0, 4, throne, Sound.ENTITY_HOGLIN_AMBIENT, 2.4, .5);
        if (t == 14) noise(0, 4, throne, Sound.ENTITY_PIGLIN_BRUTE_AMBIENT, 3, .5);
        if (t == 26) {
            noise(3, 3, throne + 1, Sound.BLOCK_ANVIL_LAND, 1.6, .5);
            noise(3, 3, throne + 1, Sound.ENTITY_ZOMBIE_ATTACK_WOODEN_DOOR, 3, .5);
            props.cheer(24);
        }
        if (t == WarlordFight.JUMPS) leaps();
        if (t == WarlordFight.ALIGHTS) {
            alights(fight.x, fight.z, 11, 60);
            props.cheer(60);
        }
        if (t == WarlordFight.ROAR) bellows(4, .6);
    }

    private void leaps() {
        head(Sound.ENTITY_BREEZE_JUMP, 3, .5);
        head(Sound.ENTITY_RAVAGER_ATTACK, 3, .5);
        if (fight.z > WarlordFight.FOOT - 1) props.dust(fight.x, fight.z, 5);
    }

    private void alights(double x, double z, double size, int stays) {
        thump(x, z, size, stays);
        for (int i = 0; i < 5; i++) {
            double angle = i * 2 * Math.PI / 5 + Math.random();
            props.dust(x + size * .4 * Math.sin(angle), z + size * .4 * Math.cos(angle), 3.6);
        }
        props.cheer(18);
    }

    // ---------------------------------------------------------------- the axe

    private void chops(int t) {
        if (t == fight.lifted + 2) grunts(.8);
        if (t == fight.impact() - 5) head(Sound.ENTITY_PLAYER_ATTACK_SWEEP, 3, .5);
        if (fight.chopped == landed) return;
        landed = fight.chopped;
        boolean last = landed == fight.chops;
        double[] at = ahead(4.4);
        props.streak("tytan_szczelina", at[0], at[1], 3.4, 8, fight.faces, 2, last ? fight.open() + 8 : 24, 0xffffff);
        thump(at[0], at[1], last ? 6.5 : 5, last ? fight.open() + 8 : 24);
        props.dust(at[0], at[1], 4);
        noise(at[0], 0, at[1], Sound.BLOCK_ANVIL_LAND, 1, .5);
    }

    private void sweeps(int k) {
        if (k == -12) head(Sound.ENTITY_PIGLIN_BRUTE_ANGRY, 2, .6);
        if (k == -3) {
            head(Sound.ENTITY_PLAYER_ATTACK_SWEEP, 4, .5);
            head(Sound.ITEM_TRIDENT_RIPTIDE_1, 2, .6);
        }
        // Half a circle on his right, then the other half on his left.
        if (k == -1) slashes(1.5, 2 * WarlordFight.SWEEPS, fight.faces + .2, 8);
        if (k == 1) slashes(1.2, 2 * WarlordFight.SWEEPS, fight.faces - WarlordFight.ROUND, 9);
        if (k == 3) {
            Vector3f at = body.point("axe", 0, 16, 0);
            props.dust(at.x, at.z, 3);
            noise(at.x, 0, at.z, Sound.ITEM_TRIDENT_HIT_GROUND, 2, .5);
        }
    }

    private void slashes(double y, double wide, double way, int stays) {
        props.slash(props.at(fight.x, y, fight.z), "tytan_zamach", wide, way, stays, 0xffffff);
    }

    private void whirls(int t) {
        int k = t - WarlordFight.SPINS;
        if (k == 0) {
            bellows(2.6, .9);
            props.cheer(60);
        }
        if (fight.whirling()) {
            if (k % 4 == 0) {
                slashes(1.7, 2.1 * WarlordFight.WHIRLS, motion.yaw, 6);
                head(Sound.ENTITY_PLAYER_ATTACK_SWEEP, 2, .5 + .2 * Math.random());
            }
            if (k % 10 == 0) head(Sound.ITEM_TRIDENT_RIPTIDE_2, .8, .6);
            if (k % 3 == 0) props.rubble(fight.x, .3, fight.z, Material.COARSE_DIRT, 10, 2.4);
            return;
        }
        if (t != fight.impact()) return;
        if (fight.bitten != null) rams(fight.bitten, 4.4);
        else head(Sound.ENTITY_PIGLIN_BRUTE_HURT, 3, .6);
        props.gasp();
    }

    // ---------------------------------------------------------------- the charge

    /** Something of his has gone into a trunk and does not come out of it. */
    private void rams(Trunk trunk, double y) {
        double far = Math.hypot(trunk.x - fight.x, trunk.z - fight.z);
        double x = trunk.x + (fight.x - trunk.x) / far * 2.4, z = trunk.z + (fight.z - trunk.z) / far * 2.4;
        props.rubble(x, y - .6, z, Material.OAK_WOOD, 90, .8);
        props.rubble(x, y - .6, z, Material.STRIPPED_OAK_WOOD, 50, .6);
        props.puff(props.at(x, y, z), "klasyka_wybuch", 0xffffff, 7, 7, 2, 8, false);
        props.splash("shock", fight.x, fight.z, 12, 5, 10, DUST);
        // Leaves and dust that have been up there for a hundred years.
        world.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, props.at(trunk.x, 8, trunk.z), 14, 1.6, 2, 1.6, .02);
        noise(x, 2, z, Sound.ENTITY_ZOMBIE_BREAK_WOODEN_DOOR, 3, .5);
        noise(x, 2, z, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 3, .6);
        noise(x, 2, z, Sound.ENTITY_PIGLIN_BRUTE_HURT, 3, .6);
    }

    private void charges(int t) {
        if (fight.leapt >= 0) {
            int k = t - fight.leapt;
            if (k == 0) bellows(4, .6);
            if (k == 10) leaps();
            if (k == WarlordFight.NOVA) quakes(fight.x, fight.z);
            if (k >= 0) return;
        }
        Rush rush = fight.rush;
        int k = t - fight.set, now = fight.now();
        if (rush == null) {
            if (k == 4) head(Sound.ENTITY_HOGLIN_ANGRY, 2.6, .5);
            if (k > 5 && k % 15 == 3) {
                // The hoof that scrapes the ground.
                Vector3f at = body.point("foot_r", 0, 0, 0);
                props.rubble(at.x, .3, at.z, Material.COARSE_DIRT, 24, .4);
                noise(at.x, 0, at.z, Sound.BLOCK_ROOTED_DIRT_BREAK, 2, .5);
                noise(at.x, 0, at.z, Sound.ENTITY_HOGLIN_STEP, 2, .5);
            }
            return;
        }
        if (t == fight.fixes) head(Sound.ENTITY_RAVAGER_STUNNED, 3, .8);
        if (now == rush.leaves() + 1) {
            bellows(3.4, .9);
            props.dust(rush.x(), rush.z(), 5);
            props.cheer(26);
        }
        if (now > rush.leaves() && now < rush.ends()) {
            if (now % 3 == 0) props.dust(fight.x - 1.4 * rush.wayX(), fight.z - 1.4 * rush.wayZ(), 3);
            if (now % 5 == 0) head(Sound.ENTITY_RAVAGER_ATTACK, 1.4, .6);
        }
        if (now == rush.ends()) {
            if (rush.into() != null) {
                rams(rush.into(), 3);
                props.gasp();
            } else {
                props.dust(fight.x + rush.wayX(), fight.z + rush.wayZ(), 5);
                noise(fight.x, 0, fight.z, Sound.BLOCK_GRAVEL_BREAK, 2.4, .5);
                head(Sound.ENTITY_HOGLIN_ANGRY, 2, .6);
            }
        }
        // The trunk gives way: one hears it long before it comes down.
        for (Trunk trunk : fight.trunks) {
            int fell = now - trunk.fell;
            if (trunk.stands() || fell != 1 && fell != 9) continue;
            noise(trunk.x, 3, trunk.z, Sound.ENTITY_ZOMBIE_ATTACK_WOODEN_DOOR, 3, .5);
            noise(trunk.x, 3, trunk.z, Sound.BLOCK_CHEST_OPEN, 4, .5);
        }
        // His horns come out again.
        if (rush.into() != null && now == rush.ends() + fight.open()) {
            props.rubble(fight.x, 2.4, fight.z, Material.OAK_WOOD, 30, .8);
            head(Sound.BLOCK_WOOD_BREAK, 3, .5);
            grunts(.7);
        }
    }

    private void hurls(int t) {
        int i = (t - WarlordFight.FIRST) / WarlordFight.EACH;
        if (t == 5) head(Sound.ENTITY_WITCH_CELEBRATE, 2.4, .6);
        if (t < WarlordFight.FIRST
                || (t - WarlordFight.FIRST) % WarlordFight.EACH != 0
                || i >= (fight.awakened() ? 6 : 4)) return;
        noise(props.hand.x, props.hand.y, props.hand.z, Sound.ENTITY_SNOWBALL_THROW, 2, .5);
        noise(props.hand.x, props.hand.y, props.hand.z, Sound.ENTITY_TNT_PRIMED, 2, 1.1);
    }

    // ---------------------------------------------------------------- on the throne

    /** He is up at his throne again: his horn, and everybody answers. */
    private void mounts(int t, int horn) {
        if (t == WarlordFight.SETS_OUT) leaps();
        if (t == WarlordFight.SITS) {
            noise(0, 3, WarlordFight.THRONE, Sound.ENTITY_ZOMBIE_ATTACK_WOODEN_DOOR, 4, .5);
            noise(0, 3, WarlordFight.THRONE, Sound.ITEM_MACE_SMASH_GROUND, 3, .6);
        }
        if (t != horn) return;
        noise(0, 5, WarlordFight.THRONE + 6, Sound.ITEM_GOAT_HORN_SOUND_2, 5, .7);
        bellows(5, .5);
        props.cheer(60);
    }

    private void drums(int t) {
        mounts(t, WarlordFight.HORN);
        for (int i = 0; i < WarlordFight.DRUMS.length; i++)
            if (t == WarlordFight.LANDS + i * WarlordFight.NEXT - 12)
                noise(
                        WarlordFight.DRUMS[i][0],
                        8,
                        WarlordFight.DRUMS[i][1],
                        Sound.ENTITY_FIREWORK_ROCKET_LAUNCH,
                        3,
                        .5);
        // They leap to the beat.
        if (t >= WarlordFight.BEGINS && t < WarlordFight.TIME && (t - WarlordFight.BEGINS) % WarlordFight.PULSE == 0)
            props.cheer(12);
        if (t == WarlordFight.TIME) bellows(5, .5);
        if (t == WarlordFight.TIME + 30) quakes(0, WarlordFight.FOOT);
    }

    private void sieges(int t) {
        mounts(t, WarlordFight.SITS + 4);
        int k = t - WarlordFight.OPENS, salvo = Math.floorDiv(k, WarlordFight.SALVO);
        if (k >= 0 && salvo < WarlordFight.SALVOS) {
            int left = WarlordFight.HEEDS - k % WarlordFight.SALVO;
            if (left == WarlordFight.HEEDS) head(Sound.ENTITY_PIGLIN_BRUTE_ANGRY, 4, .7);
            if (left == 11) noise(0, 12, 0, Sound.ITEM_TRIDENT_RIPTIDE_3, 2, .5);
            if (left == 0) {
                noise(0, 0, 0, Sound.ENTITY_GENERIC_EXPLODE, 2.4, .6);
                noise(0, 0, 0, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 2.4, .5);
                props.cheer(12);
            }
        }
        if (t == WarlordFight.LAST + 9) props.gasp();
        if (t == WarlordFight.LAST + WarlordFight.GREAT - 22)
            noise(0, 14, -8, Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 5, .5);
        if (t == WarlordFight.LAST + WarlordFight.GREAT - 12)
            noise(0, 6, WarlordFight.THRONE, Sound.ENTITY_PIGLIN_BRUTE_HURT, 5, .8);
    }

    // ---------------------------------------------------------------- what the crown does to him

    /** Violet smoke rises from him. */
    private void smokes(double size, double wide) {
        Vector3f at = body.point("chest", 0, 0, 0);
        double angle = 2 * Math.PI * Math.random();
        props.puff(
                props.at(at.x + wide * Math.sin(angle), at.y - 1.5 + 3 * Math.random(), at.z + wide * Math.cos(angle)),
                "cien_dym",
                0xffffff,
                size,
                size,
                4,
                12,
                false);
    }

    private void rages(int t) {
        int burst = WarlordFight.BURST;
        if (t < burst && t % 6 == 2) {
            head(Sound.ENTITY_WARDEN_HEARTBEAT, 4, .7 + .02 * t);
            smokes(3.4, 1.6);
        }
        if (t == 4) head(Sound.ENTITY_PIGLIN_BRUTE_HURT, 3, .5);
        if (t != burst) return;
        body.rage();
        room.secondPhase();
        bellows(5, .5);
        head(Sound.ENTITY_WARDEN_ROAR, 3, .7);
        head(Sound.BLOCK_BEACON_ACTIVATE, 3, .5);
        for (int i = 0; i < 6; i++) smokes(5, 2.6);
        props.splash("shock", fight.x, fight.z, 30, 8, 14, SHADOW);
        props.splash("cien_krag", fight.x, fight.z, 22, 7, 14, 0xffffff);
        world.spawnParticle(Particle.FLASH, face().add(0, 4, 0), 2, .6, 1, .6, 0, Color.fromRGB(SHADOW));
        props.cheer(70);
    }

    private void stunned(int t) {
        boolean thrown = fight.x == 0 && fight.z == WarlordFight.FOOT;
        if (t == 1) head(Sound.ENTITY_PIGLIN_BRUTE_HURT, 4, .7);
        if (t == (thrown ? WarlordMotion.TUMBLES : 8)) {
            thump(fight.x, fight.z, 9, 60);
            for (int i = 0; i < 4; i++)
                props.dust(fight.x + 5 * Math.random() - 2.5, fight.z + 5 * Math.random() - 2.5, 4);
            head(Sound.ENTITY_RAVAGER_STUNNED, 3, .7);
        }
        if (t > 20 && t % 26 == 0) head(Sound.ENTITY_PIGLIN_BRUTE_AMBIENT, 1.6, .5);
    }

    // ---------------------------------------------------------------- his end

    @Override
    void dies() {
        bellows(4, .5);
        head(Sound.ENTITY_RAVAGER_DEATH, 4, .6);
        props.gasp();
    }

    @Override
    void dying() {
        if (dead == WarlordMotion.KNEELS + 4) {
            noise(motion.x, 0, motion.z, Sound.ITEM_MACE_SMASH_GROUND, 2, .5);
            noise(motion.x, 0, motion.z, Sound.BLOCK_ANVIL_LAND, 1, .5);
            props.dust(motion.x, motion.z, 5);
        }
        if (dead == WarlordMotion.LOSES) {
            body.hide("crown");
            props.uncrown(body.point("crown", 0, 0, 0), room.battle.awakened, motion.yaw);
            head(Sound.BLOCK_BEACON_DEACTIVATE, 4, .6);
            head(Sound.ENTITY_WARDEN_DEATH, 2, 1.2);
        }
        // The Shadow leaves him, and with it all that it had made of him.
        if (dead >= WarlordMotion.LOSES && dead < WarlordMotion.SMALL && dead % 2 == 0) {
            smokes(4.4 * motion.size, 2 * motion.size);
            if (dead % 4 == 0) head(Sound.ENTITY_PIGLIN_BRUTE_AMBIENT, 2, 1.9 - 1.3 * motion.size);
        }
        if (dead == WarlordMotion.SMALL) {
            body.vanish();
            props.runs(motion.x, motion.z);
        }
        turns(day, FALLS);
        props.mourns();
    }

    /** All models of this fight, for the check of the resource pack. */
    static List<String> models() {
        List<String> out = new ArrayList<>(LOOK.models());
        for (String prop : WarlordProps.MODELS) out.add("legendy/camp_" + prop);
        return out;
    }
}
