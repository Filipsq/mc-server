package pl.mchosting.server.legendy;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.joml.Matrix4f;

final class BossModel {
    private static final String[] SUFFIX = {"", "_head", "_left", "_right"};
    /** The boss's skeleton, for those who have one; the four stiff parts stay unused then. */
    private final RigBoss rig;

    private final ItemDisplay[] parts;
    private final Location base;
    private final int zone, mini;
    private final int born;
    private int recoil, slam, gesture;
    /** Frames the boss stays sagging after a blow (the recovery of Tempo), out of {@link #fatigue}. */
    private int tired, fatigue = 1;
    /** Whether the parts glow red from a hit; the next pose puts the glow out. */
    private boolean flash;

    private boolean exposed;

    private boolean awakened;
    private final java.util.List<ItemDisplay> shadows = new java.util.ArrayList<>();

    void awaken() {
        awaken(true);
    }

    void awaken(boolean playSound) {
        if (awakened || mini != 0) return;
        awakened = true;
        if (rig != null) rig.awaken();
        for (int i = 0; i < parts.length; i++) {
            ItemStack item = parts[i].getItemStack();
            String path = "legendy/phase" + zone + SUFFIX[i];
            item.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", path)));
            parts[i].setItemStack(item);
        }
        if (playSound) base.getWorld().playSound(base, Sound.ENTITY_WITHER_SPAWN, .55f, 1.3f);
    }

    void echoes(Location origin) {
        clearEchoes();
        if (zone != 9) return;
        for (int i = 0; i < 3; i++) {
            Location at = origin.clone().add(Hazard.orbitX(i, 3), 0, Hazard.orbitZ(i, 3));
            at.setDirection(origin.toVector().subtract(at.toVector()));
            if (rig != null) shadows.addAll(rig.shadow(at));
            for (ItemDisplay part : parts)
                shadows.add(base.getWorld().spawn(at, ItemDisplay.class, e -> {
                    e.setPersistent(false);
                    e.setItemStack(part.getItemStack());
                    e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                    e.setTransformationMatrix(
                            new Matrix4f().translate(0, 1.8f, 0).scale(1.8f));
                    e.setGlowing(true);
                }));
        }
    }

    void clearEchoes() {
        shadows.forEach(ItemDisplay::remove);
        shadows.clear();
    }

    void transform(int frame, int elapsed, float aim) {
        if (rig != null && elapsed == 0) rig.rage();
        if (elapsed >= 4) awaken();
        pose(frame, aim, 0, 0);
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI / 12 + elapsed * .45;
            double r = elapsed < 4 ? 4 - elapsed * .8 : 1 + (elapsed - 4) * 1.3;
            base.getWorld()
                    .spawnParticle(
                            element(),
                            base.clone().add(r * Math.cos(a), .25 + elapsed * .58, r * Math.sin(a)),
                            2,
                            .1,
                            .15,
                            .1,
                            .02);
        }
    }

    void prepare(int move) {
        gesture = move;
    }

    /** The attack last prepared lands in {@code frames} frames. */
    void announce(int frames) {
        if (rig != null) rig.attack(gesture, frames * 5);
    }

    /** The attack under way was broken off. */
    void calm() {
        clearEchoes();
        if (rig != null) rig.calm();
    }

    /** Whether the boss strikes with a weapon he holds, so no spectral one has to fly over the floor. */
    boolean armed() {
        return rig != null;
    }

    /** Runs every tick, unlike everything else here: a skeleton moves smoothly between the frames. */
    void tick() {
        if (rig != null) rig.tick();
    }

    BossModel(Location base, int zone, int frame, int mini) {
        this(base, zone, frame, mini, false);
    }

    BossModel(Location base, int zone, int frame, int mini, boolean flying) {
        this.mini = mini;
        this.base = base;
        this.zone = zone;
        born = frame;
        rig = mini == 0 && RigBoss.has(zone) ? new RigBoss(base, zone, flying) : null;
        parts = new ItemDisplay[rig == null ? 4 : 0];
        for (int i = 0; i < parts.length; i++) {
            String path = "legendy/" + (mini == 0 ? "boss" + zone : "mini" + mini + "_" + zone) + SUFFIX[i];
            ItemStack icon = new ItemStack(Material.CARVED_PUMPKIN);
            icon.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", path)));
            parts[i] = base.getWorld().spawn(base, ItemDisplay.class, part -> {
                part.setPersistent(false);
                part.setItemStack(icon);
                part.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                part.setBrightness(new Display.Brightness(15, 15));
                part.setInterpolationDuration(5);
                part.setTeleportDuration(5);
                part.setTransformationMatrix(new Matrix4f().scale(.01f));
            });
        }
        if (!flying) base.getWorld().playSound(base, Sound.ENTITY_WARDEN_ROAR, 1, zone == 1 ? 1.5f : .85f);
    }

    void hit() {
        if (rig != null) rig.hit();
        recoil = 2;
        for (ItemDisplay part : parts) {
            part.setGlowColorOverride(org.bukkit.Color.RED);
            part.setGlowing(true);
        }
        flash = true;
    }

    /** A golden glow while the boss is open after a dodged blow: hits count for more then. */
    void expose(boolean open) {
        if (rig != null) rig.expose(open);
        if (exposed == open) return;
        exposed = open;
        if (!flash) glow();
    }

    private void glow() {
        for (ItemDisplay part : parts) {
            part.setGlowColorOverride(org.bukkit.Color.fromRGB(RigBoss.OPEN));
            part.setGlowing(exposed);
        }
    }

    void strike() {
        slam = 2;
    }

    /**
     * After the blow the boss sags for {@code frames} frames: it leans forward, lowers its head and pants. That is the
     * moment to strike back, and it shows the attack is over.
     */
    void recover(int frames) {
        tired = fatigue = Math.max(1, frames);
        if (rig != null) rig.tire(frames * 5);
        base.getWorld().playSound(base, Sound.ENTITY_RAVAGER_STUNNED, .7f, zone == 1 ? 1.3f : .8f);
    }

    void remove() {
        clearEchoes();
        for (ItemDisplay part : parts) part.remove();
        if (rig != null) rig.remove();
    }

    Particle element() {
        return switch (zone) {
            case 0 -> Particle.FLAME;
            case 1 -> Particle.END_ROD;
            case 3 -> Particle.SPLASH;
            case 4 -> Particle.SPORE_BLOSSOM_AIR;
            case 5 -> Particle.FLAME;
            case 6 -> Particle.HAPPY_VILLAGER;
            case 7 -> Particle.WITCH;
            case 8 -> Particle.ELECTRIC_SPARK;
            case 9 -> Particle.REVERSE_PORTAL;
            default -> Particle.SNOWFLAKE;
        };
    }

    private float stride;

    void walk(Location point, double distance) {
        stride = (float) Math.min(1, distance * 2.5);
        warp(point, distance);
    }

    void warp(Location point) {
        warp(point, 0);
    }

    private void warp(Location point, double distance) {
        base.setX(point.getX());
        base.setY(point.getY());
        base.setZ(point.getZ());
        for (ItemDisplay part : parts) part.teleport(base);
        if (rig != null) rig.moveTo(base, distance);
    }

    void pose(int frame, float aim, float windup, float death) {
        if (rig != null) {
            rig.frame(aim, death > 0);
            if (death > 0 || windup > 0)
                base.getWorld()
                        .spawnParticle(element(), base.clone().add(0, 2, 0), death > 0 ? 30 : 6, 1.4, 1.4, 1, .05);
            return;
        }
        if (flash) {
            flash = false;
            glow();
        }
        float idle = (float) Math.sin((frame - born) * .43);
        float growth = Math.min(1, (frame - born + 1) / 4f);
        float scale = (mini > 0 ? 1.35f + .1f * mini : zone == 5 ? 3.25f : zone == 2 || zone == 8 ? 2.85f : 2.2f)
                * growth
                * (1 - death * .85f);
        float hover = (mini == 3 || mini == 0 && (zone == 2 || zone == 8 || zone == 9)) ? .55f + .19f * idle : 0;
        if (awakened) {
            scale *= 1.14f;
            if (zone == 2 || zone == 8 || zone == 1) hover += .5f + windup * 1.35f;
        }
        float walkCycle = (float) Math.sin((frame - born) * 1.25);
        // The slam plays first; then the boss sags while it is tired.
        float sag = slam > 0 ? 0 : tired / (float) fatigue;
        float swing = slam > 0 ? -.75f * slam : windup;
        for (int i = 0; i < parts.length; i++) {
            float side = i == 2 ? -1 : 1;
            Matrix4f matrix = new Matrix4f()
                    .translate(0, scale + hover + Math.abs(walkCycle) * stride * .23f - .22f * sag, 0)
                    .rotateY(aim + (float) Math.PI)
                    .translate(0, 0, recoil * .09f + (slam > 0 ? -.38f * slam : 0))
                    .scale(scale)
                    .rotateX(-recoil * .045f + death * .8f - windup * .09f + stride * walkCycle * .07f + .14f * sag);
            if (gesture == Hazard.SIGNATURE)
                matrix.rotateY(.28f * idle * windup).translate(0, .15f * windup, 0);
            if (gesture == 1) matrix.rotateY(.55f * swing);
            if (gesture == 2) matrix.translate(0, .15f * windup, 0);
            if (mini == 1) matrix.translate(0, .24f * windup, 0);
            if (i == 1)
                matrix.translate(0, .35f, 0)
                        .rotateY(idle * .13f)
                        .rotateX(.1f * windup + .25f * sag)
                        .translate(0, -.35f, 0);
            if (i >= 2) {
                float pivot = side * .57f;
                matrix.translate(pivot, .18f, 0);
                if (gesture == 2) matrix.rotateZ(side * .85f * swing);
                if (mini == 1) matrix.rotateX(-swing * 1.3f);
                else if (mini == 2) matrix.rotateZ(side * swing * .9f).rotateX(-swing * .6f);
                else if (mini == 3) matrix.rotateZ(side * (idle * .25f + swing * .65f));
                else if (zone == 0)
                    matrix.rotateZ(side * (i == 3 ? .88f : .25f) * swing).rotateX(i == 3 ? -swing * .75f : idle * .12f);
                else if (zone == 1)
                    matrix.translate(0, idle * .04f, i == 3 ? -.55f * swing : 0)
                            .rotateX(i == 3 ? -.14f * swing : idle * .12f);
                else if (zone == 3) matrix.rotateY(side * swing * .95f).rotateZ(side * idle * .18f);
                else if (zone == 2 || zone == 8)
                    matrix.rotateZ(side * (idle * .37f + swing * .38f)).rotateY(side * swing * .32f);
                else if (zone == 9) matrix.rotateZ(side * (idle * .32f + swing * .75f));
                else matrix.rotateX(-swing * 1.25f).rotateZ(side * (.06f + idle * .05f));
                if (mini > 0 || zone != 2 && zone != 8) matrix.rotateX(walkCycle * side * stride * .25f);
                matrix.translate(-pivot, -.18f, 0);
            }
            if (death > 0)
                matrix.translate(i >= 2 ? death * side : 0, death * i * .35f, 0).rotateZ(death * side);
            parts[i].setInterpolationDelay(0);
            parts[i].setTransformationMatrix(matrix);
        }
        stride *= .65f;
        if (recoil > 0) recoil--;
        if (sag > 0) {
            base.getWorld().spawnParticle(Particle.CLOUD, base.clone().add(0, scale * 1.6, 0), 3, .4, .2, .4, .01);
            tired--;
        }
        if (slam > 0) slam--;
        if (death > 0 || growth < 1 || windup > 0)
            base.getWorld().spawnParticle(element(), base.clone().add(0, 2, 0), death > 0 ? 65 : 12, 1.4, 1.4, 1, .08);
    }
}
