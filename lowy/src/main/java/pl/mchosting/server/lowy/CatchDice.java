package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;
import org.joml.Matrix4f;

final class CatchDice {
    private final List<DiceRoll.Pair> rounds;
    private final double pace;

    CatchDice(List<DiceRoll.Pair> rounds, double pace) {
        this.rounds = rounds;
        this.pace = pace;
    }

    private final List<ItemDisplay> dice = new ArrayList<>(2);
    private Vector right;
    private ItemStack spinning;
    private boolean packed;
    private int locked = -1;

    void spawn(Plugin plugin, Player player, Entity target) {
        Location at = target.getLocation();
        Vector look = at.toVector().subtract(player.getLocation().toVector()).setY(0);
        right = look.lengthSquared() < 0.001
                ? new Vector(1, 0, 0)
                : new Vector(-look.getZ(), 0, look.getX()).normalize();
        ItemStack item = new ItemStack(Material.QUARTZ_BLOCK);
        if (player.hasResourcePack())
            item.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "lowy/kostka")));
        spinning = item;
        packed = player.hasResourcePack();
        for (int i = 0; i < 2; i++) {
            ItemDisplay die = at.getWorld().spawn(at, ItemDisplay.class, d -> {
                d.setPersistent(false);
                d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                d.setVisibleByDefault(false);
                d.setItemStack(item);
                d.setBrightness(new Display.Brightness(15, 15));
                d.setTeleportDuration(1);
                d.setInterpolationDuration(1);
                d.setTransformationMatrix(new Matrix4f().scale(0.05f));
            });
            dice.add(die);
            player.showEntity(plugin, die);
        }
    }

    void frame(Plugin plugin, Player player, Entity target, int age, int step, ItemDisplay camera) {
        int index = Math.min(step, rounds.size() - 1);
        int start = RevealMotion.start(index, pace);
        if (age < start || step >= rounds.size()) {
            if (locked != -2) {
                for (ItemDisplay d : dice) player.hideEntity(plugin, d);
                locked = -2;
            }
            return;
        }
        if (locked == -2) for (ItemDisplay d : dice) player.showEntity(plugin, d);
        int end = RevealMotion.cue(index, pace);
        var pair = rounds.get(index);
        double phase = Math.clamp((age - start) / (double) (end - start - 5), 0, 1);
        boolean settled = phase >= 1;
        int state = settled ? index : -1;
        boolean change = locked != state;
        locked = state;
        float size = (float) (.8
                * Math.min(1, age / 7.0)
                * (settled ? 1 + .23 * Math.sin((end - age) * Math.PI / 6) : .4 + .6 * Math.min(1, phase * 3)));
        Location center = target.getLocation().add(0, target.getHeight() * .5, 0);
        Location eye = camera != null && camera.isValid() ? camera.getLocation() : player.getEyeLocation();
        if (eye != null) {
            Vector look = center.toVector().subtract(eye.toVector()).setY(0);
            if (look.lengthSquared() > .001) right = new Vector(-look.getZ(), 0, look.getX()).normalize();
        }
        for (int i = 0; i < dice.size(); i++) {
            int side = i == 0 ? -1 : 1;
            ItemDisplay die = dice.get(i);
            Location at = center.clone()
                    .add(right.clone().multiply(side * (.85 + target.getWidth() * .55)))
                    .add(0, .25 + .45 * Math.sin(phase * Math.PI), 0);
            at.setYaw(0);
            at.setPitch(0);
            die.teleport(at);
            Matrix4f m = new Matrix4f();
            if (eye != null) {
                Vector v = eye.toVector().subtract(at.toVector());
                m.rotateY((float) Math.atan2(v.getX(), v.getZ()))
                        .rotateX((float) -Math.atan2(v.getY(), Math.hypot(v.getX(), v.getZ())));
            }
            if (change) {
                if (!settled) die.setItemStack(spinning);
                else {
                    int face = i == 0 ? pair.left() : pair.right();
                    if (packed) {
                        ItemStack result = spinning.clone();
                        result.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "lowy/face_" + face)));
                        die.setItemStack(result);
                    }
                    var tint = pair.upgrade() ? org.bukkit.Color.fromRGB(255, 208, 55) : org.bukkit.Color.WHITE;
                    die.setGlowColorOverride(tint);
                    player.spawnParticle(org.bukkit.Particle.END_ROD, at, 6, .28, .28, .28, .035);
                    if (i == 0)
                        player.playSound(
                                player,
                                pair.upgrade() ? "block.amethyst_block.chime" : "block.note_block.bell",
                                org.bukkit.SoundCategory.PLAYERS,
                                .55f,
                                pair.upgrade() ? 1.65f : 1f);
                }
                die.setGlowing(settled);
            }
            if (settled) {
                Location glint = at.clone()
                        .add(right.clone().multiply(.19 * (3 - end + age)))
                        .add(0, size * .51, 0);
                player.spawnParticle(org.bukkit.Particle.ELECTRIC_SPARK, glint, 2, .03, .03, .03, .01);
            }
            float turn = (float) (2 * Math.PI * (phase * phase - 1));
            die.setInterpolationDelay(0);
            die.setTransformationMatrix(m.rotateXYZ(turn * side, turn, 0).scale(size));
        }
    }

    void remove() {
        dice.forEach(Entity::remove);
        dice.clear();
    }
}
