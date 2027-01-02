package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.util.Transformation;
import org.joml.Matrix4f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.ArmourerMotion.Look;
import pl.mchosting.server.legendy.act.Size;
import pl.mchosting.server.legendy.combat.ArmorSet;
import pl.mchosting.server.legendy.rig.Limb;
import pl.mchosting.server.legendy.rig.Skeleton;

/**
 * The player's game leaves out what it takes for out of sight ({@link Plaza#inSight}), so nothing on the square may reach
 * out of the room it was given: it would vanish at the edge of the screen.
 */
final class SightTest {
    @BeforeAll
    static void pack() {
        assumeTrue(ModelRoom.pack(), "resource pack not found next to the module");
    }

    private static void within(ModelRoom room, String what, float around, float down, float up) {
        assertTrue(
                room.around <= around && room.down <= down && room.up <= up,
                what + " reaches " + room + ", has " + around + ", " + down + ", " + up);
        assertTrue(around <= room.around * 1.8f, what + " has far more room than it needs: " + room);
    }

    private static Matrix4f matrix(Transformation t) {
        return new Matrix4f()
                .translate(t.getTranslation())
                .rotate(t.getLeftRotation())
                .scale(t.getScale())
                .rotate(t.getRightRotation());
    }

    @Test
    void floatingModelsStayInTheirRoom() {
        ModelRoom all = new ModelRoom(), banners = new ModelRoom();
        Matrix4f still = new Matrix4f();
        all.add("foe0", still).add("plaza/crystal", still).add("plaza/book_turn", still);
        for (var piece : Colosseum.SHOWPIECES) all.add("plaza/" + piece.model(), still);
        for (var prop : Colosseum.PROPS) all.add("plaza/" + prop.model(), still);
        for (int egg = 0; egg < HatcheryInfo.EGGS; egg++) all.add("egg" + Atlas.look(egg), still);
        for (var banner : HatcheryDecor.banners()) banners.add("region/banner" + banner.region(), still);
        within(all, "a floating model", Plaza.AROUND, Plaza.REACH, Plaza.REACH);
        within(banners, "a banner", Plaza.AROUND, Plaza.BANNER, 0);
    }

    @Test
    void theKeepersByTheRoadStayInTheirRoom() {
        ModelRoom smith = new ModelRoom(), dummy = new ModelRoom(), alchemist = new ModelRoom();
        List<Look> looks = new ArrayList<>();
        for (int aside = -90; aside <= 90; aside += 30)
            for (int down = -45; down <= 45; down += 15) looks.add(new Look(aside, down));
        for (var part : Armourer.Part.values()) {
            String model = "zbrojmistrz/" + part.name().toLowerCase(Locale.ROOT);
            for (Look look : looks) smith.add(model, matrix(Armourer.pose(part, ArmourerMotion.DOWN, look)));
            for (int frame = 0; frame < ArmourerMotion.ROUND; frame++) {
                var swing = ArmourerMotion.swing(frame);
                if (swing != null) smith.add(model, matrix(Armourer.pose(part, swing.lift(), ArmourerMotion.WORK)));
            }
        }
        for (ArmorSet set : ArmorSet.values())
            dummy.add("zbrojmistrz/stojak_" + set.id(), new Matrix4f().scale(Armourer.DUMMY_SCALE));
        for (var part : Alchemist.Part.values())
            for (int frame = 0; frame < 4 * AlchemistMotion.ROUND; frame++)
                for (Look look : part == Alchemist.Part.GLOWA && frame == 0 ? looks : List.of(AlchemistMotion.WORK))
                    alchemist.add(part.model(frame), matrix(Alchemist.pose(part, Alchemist.arm(part, frame), look)));
        // What is under their feet is in the paving.
        within(smith, "the armourer", Armourer.AROUND, .5f, Armourer.TALL);
        within(dummy, "his dummy", Armourer.DUMMY_AROUND, .5f, Armourer.DUMMY_TALL);
        within(alchemist, "the alchemist", Alchemist.AROUND, .5f, Alchemist.TALL);
    }

    @Test
    void theGuardiansStayInTheirRoom() {
        Skyline sky = Skyline.lobby();
        for (var kind : GuardianIdle.Kind.values()) {
            ModelRoom room = new ModelRoom();
            Skyline.Bastion base = sky.bastions().get(kind.ordinal());
            for (int tick = 0; tick < 6000; tick += 7)
                for (ShowPart part : GuardianIdle.pose(kind, base, tick, tick % 3 - 1))
                    room.add(
                            part.model(),
                            new Matrix4f()
                                    .translate(
                                            (float) (part.position().x - base.x()),
                                            (float) (part.position().y - base.y()),
                                            (float) (part.position().z - base.z()))
                                    .rotate(part.rotation())
                                    .scale(part.scale()));
            within(room, kind.name(), Guardians.AROUND, Guardians.UNDER, Guardians.TALL);
        }
    }

    /** What the player's game draws around the room it was given, in blocks. */
    private static final float SPARE = .5f;

    @Test
    void companionsStayInTheirRoomWhereverTheyWalk() {
        List<String> outside = new ArrayList<>();
        // The form changes with every second star; without any it does not shine.
        for (int id = 0; id < Roster.NAMES.length; id++)
            for (int stars : new int[] {0, 1, 2, 4}) walks(id, stars, outside);
        assertEquals(List.of(), outside);
    }

    private static void walks(int id, int stars, List<String> outside) {
        CompanionGait.Rig rig = CompanionGait.of(id, stars);
        // The larger one is shown, the less room it has to spare.
        double share = CompanionSettings.Bulk.LARGE.share;
        Size size = CompanionScale.size(id, stars, false, share);
        float scale = CompanionGait.size(id, stars) * (float) CompanionScale.of(id, stars, false, share);
        CompanionRoom room = CompanionRoom.of(size, stars > 0);
        ModelRoom all = new ModelRoom();
        for (int side = -1; side <= 1; side++) {
            var walk = new Expedition.Walk(rig, new ItemDisplay[rig.size()], scale);
            walk.built(id, size, room);
            // It stands and looks round, walks on into a bend and stands again.
            for (int tick = 0; tick < 120; tick++) {
                walk.goal = tick < 20 || tick > 100 ? 0 : 1;
                walk.pace = walk.goal * .4;
                walk.leaning = tick > 40 ? .16f * side : 0;
                walk.glancing = 38 * side;
                walk.live();
                if (tick % 3 != 0) continue;
                Matrix4f[] parts = walk.walking();
                for (int i = 0; i < parts.length; i++)
                    all.add(
                            CompanionGait.model(id, stars, i - 1).substring("legendy/".length()),
                            walk.raised(parts[i]));
            }
        }
        // One that does not shine has its displays over the ground; what is this deep under its feet is in the ground.
        double down = stars > 0 ? all.down : Math.min(all.down, .35 - size.foot() - room.low());
        if (all.around > room.around() || all.up > room.up() || down > SPARE)
            outside.add("companion " + id + " with " + stars + " stars reaches " + all + ", has " + room);
    }

    @Test
    void enemiesStayInTheirRoomWhateverTheyDo() {
        for (int id = 0; id < 100; id++) {
            ModelRoom room = new ModelRoom();
            for (int seed = 0; seed < 50; seed += 7) lives(room, id, seed);
            // What is under their feet is in the floor.
            assertTrue(
                    room.around <= Pack.Unit.ROOM && room.up <= Pack.Unit.ROOM,
                    "enemy " + id + " reaches " + room + " in model heights");
        }
    }

    /** One enemy, a model height high, from its first moment to its last. */
    private static void lives(ModelRoom room, int id, int seed) {
        Puppet puppet = new Puppet(id / 10, id % 10, seed);
        pose(room, id, puppet, puppet.start());
        for (int now = 0; now < 90; now++) {
            if (now == 8) puppet.alert(now);
            if (now == 42) puppet.windup(now, 47);
            // The farthest lunge there is.
            if (now == 47) puppet.strike(now, 9);
            if (now == 58) puppet.act(Breed.Act.LEAP, now);
            if (now == 62) puppet.act(Breed.Act.HEAL, now);
            if (now == 84) puppet.die();
            // It walks, runs and stands, and some of them back off.
            double moved = now < 16 ? 0 : now < 28 ? .57 : now < 40 ? 1.2 : 0;
            Puppet.Pose pose = puppet.step(now, moved, seed > 30 ? -moved : moved, 1.6, now >= 70 && now < 78);
            pose(room, id, puppet, pose);
            if (now % 10 == 5) pose(room, id, puppet, puppet.hurt());
        }
    }

    private static void pose(ModelRoom room, int id, Puppet puppet, Puppet.Pose pose) {
        Skeleton skeleton = Pack.rig(id);
        Matrix4f whole = Posture.whole(pose, 1, .5f);
        for (Limb limb : Limb.values())
            if (skeleton.has(limb))
                room.add(
                        "foe" + id + "_" + limb.key(),
                        limb == Limb.BODY
                                ? whole
                                : Posture.limb(whole, skeleton, limb, puppet.limbs(), puppet.bends()));
    }
}
