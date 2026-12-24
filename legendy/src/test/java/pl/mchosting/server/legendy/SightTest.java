package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.bukkit.util.Transformation;
import org.joml.Matrix4f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.ArmourerMotion.Look;
import pl.mchosting.server.legendy.combat.ArmorSet;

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
        for (int egg = 0; egg < HatcheryInfo.EGGS; egg++) all.add("egg" + egg, still);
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
}
