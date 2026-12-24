package pl.mchosting.server.legendy;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import pl.mchosting.server.api.Outfit;
import pl.mchosting.server.api.Outfits;
import pl.mchosting.server.legendy.ArmorMotion.Mount;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.combat.ArmorPart;
import pl.mchosting.server.legendy.combat.ArmorSet;
import pl.mchosting.server.legendy.combat.ArmorStat;
import pl.mchosting.server.legendy.combat.Wardrobe;

/**
 * The armour of a member as everybody sees it. The plugin that draws cosmetics puts it on the body ({@link Outfits}),
 * here it is told what to put on and how the loose parts move. Shoulders and gauntlets go another way: the only model
 * the game moves together with an arm is the item in the hand, so whatever a member holds has them as its second part
 * ({@link #sleeved}, {@code sleeve()} in legendy_armor.py).
 */
final class ArmorLook {
    /** Ends the name of sleeves without the gauntlet, for members who wear bought gloves. */
    private static final String SHORT = "_krotki";
    /** Ticks between two looks at whether the member changed their gloves. */
    private static final int GLOVES = 10;

    /** For whom a model hangs on the body: with a copy for the wearer's eyes, and one for all. */
    private static final List<Outfit.Seen> OWN = List.of(Outfit.Seen.OTHERS, Outfit.Seen.WEARER),
            SHARED = List.of(Outfit.Seen.EVERYBODY);

    /** Where the models on the body belong; read once. */
    private static Map<ArmorSet, List<Mount>> mounts;

    /**
     * What is on both arms.
     *
     * @param sleeves the name of the armour's part on everything the member may hold, or an empty text for none
     * @param gloves the model of bought gloves, or an empty text for the gauntlets of the armour
     */
    private record Arms(String sleeves, String gloves) {}

    private static final class Hung {
        final Mount mount;
        final int copy;
        final Outfit.Seen seen;
        Outfit.Pose pose;
        /** The tick of the next move, or -1 when it will not move again. */
        int next;

        Hung(Mount mount, int copy, Outfit.Seen seen) {
            this.mount = mount;
            this.copy = copy;
            this.seen = seen;
        }

        boolean own() {
            return seen == Outfit.Seen.WEARER;
        }

        Outfit.Part part() {
            return new Outfit.Part(mount.model() + (own() ? "_own" : ""), seen, mount.behind(), mount.facing());
        }
    }

    private final Member m;
    private final ArmorMotion motion = new ArmorMotion(new Random());
    private final List<Hung> hung = new ArrayList<>();
    /** What is drawn now, by the order of {@link ArmorPart}. */
    private List<ArmorSet> drawn = List.of();
    /** The set worn as a whole, or null. */
    private ArmorSet whole;
    /** Null for bare arms. */
    private Arms arms;
    /** Whether armour the member bought hides that of the set. */
    private boolean covered;

    /** Whether the things the member bought are hidden now. */
    private boolean bare;

    private Location before;
    private boolean busy;
    private int now;

    ArmorLook(Member m) {
        this.m = m;
    }

    /** Reads where the models belong. */
    static Map<ArmorSet, List<Mount>> load() {
        try (var in = new BufferedReader(new InputStreamReader(
                Objects.requireNonNull(ArmorLook.class.getResourceAsStream("/zbroja/modele.txt")),
                StandardCharsets.UTF_8))) {
            return mounts = ArmorMotion.parse(in.lines().toList());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Called on every tick.
     *
     * @param lobby whether the member is in the Colosseum, not in a dungeon
     */
    void tick(Outfits outfits, boolean lobby) {
        now++;
        List<ArmorSet> seen = new ArrayList<>();
        for (ArmorPart part : ArmorPart.values()) seen.add(m.wardrobe.seen(part));
        boolean changed = strip(outfits);
        if (!seen.equals(drawn)) {
            changed = true;
            drawn = seen;
            dress(outfits);
        }
        move(outfits);
        if (whole == ArmorSet.KRAGOR && !covered) smoulder();
        if (changed || now % GLOVES == 0) {
            covered = outfits.armour(m.player.getUniqueId());
            Arms wanted = wanted(outfits);
            if (Objects.equals(wanted, arms)) return;
            arms = wanted;
            m.bar(lobby);
        }
    }

    /**
     * Hides or shows what the member bought in the shop, as they chose. True when that changed something.
     *
     * <p>Whoever puts on something new in the shop sees everything again, and so the choice is over.
     */
    private boolean strip(Outfits outfits) {
        UUID id = m.player.getUniqueId();
        if (bare && m.wardrobe.bare() && !outfits.boughtHidden(id)) {
            m.wardrobe.strip(false);
            m.save();
        }
        if (bare == m.wardrobe.bare()) return false;
        bare = m.wardrobe.bare();
        outfits.hideBought(id, bare);
        return true;
    }

    /** Takes the armour off a member who leaves Legendy, and puts on what they bought. */
    void clear(Outfits outfits) {
        outfits.wear(m.player.getUniqueId(), Outfit.NONE);
        outfits.hideBought(m.player.getUniqueId(), false);
        bare = false;
        hung.clear();
        drawn = List.of();
        arms = null;
    }

    /** The member did something that a bonus makes stronger; a complete set that gives this bonus shows it. */
    void stir(ArmorStat stat) {
        if (whole == null || whole.whole().get(stat) == 0) return;
        motion.flare();
        if (whole == ArmorSet.KRAGOR && !covered) sparks(6);
    }

    private void dress(Outfits outfits) {
        Wardrobe wardrobe = m.wardrobe;
        hung.clear();
        whole = null;
        Map<Outfit.Place, Outfit.Piece> pieces = new EnumMap<>(Outfit.Place.class);
        for (ArmorPart part : ArmorPart.values()) {
            ArmorSet set = wardrobe.seen(part);
            if (set == null) continue;
            if (wardrobe.worn(set) == ArmorPart.values().length) whole = set;
            boolean head = part == ArmorPart.HEAD;
            pieces.put(
                    Outfit.Place.valueOf(part.name()),
                    new Outfit.Piece(
                            head
                                    ? "legendy/zbroja/" + set.id() + "_head"
                                    : ArmorItems.icon(set, part, false).getKey(),
                            head ? null : "legendy_" + set.id(),
                            ArmorItems.tag(set) + set.name(part),
                            ArmorItems.worn(wardrobe, set)));
        }
        ArmorSet chest = wardrobe.seen(ArmorPart.CHEST);
        if (chest != null)
            for (Mount mount : mounts.getOrDefault(chest, List.of()))
                if (!mount.aura() || whole != null)
                    for (int copy = 0; copy < mount.copies(); copy++)
                        for (Outfit.Seen seen : mount.own() ? OWN : SHARED) hung.add(new Hung(mount, copy, seen));
        outfits.wear(
                m.player.getUniqueId(),
                new Outfit(pieces, hung.stream().map(Hung::part).toList()));
    }

    private void move(Outfits outfits) {
        Location at = m.player.getLocation();
        boolean near = before != null && before.getWorld() == at.getWorld();
        motion.tick(
                near ? Math.hypot(at.getX() - before.getX(), at.getZ() - before.getZ()) : 0,
                near ? before.getY() - at.getY() : 0);
        before = at;
        // What moves slowly at rest does not wait for its turn when the player sets off.
        boolean woken = motion.busy() && !busy;
        busy = motion.busy();
        for (int i = 0; i < hung.size(); i++) {
            Hung one = hung.get(i);
            if (one.pose != null && (one.next < 0 || now < one.next && !woken)) continue;
            ArmorMotion.Step step = motion.next(one.mount, one.copy, one.own());
            one.next = step.rest() == ArmorMotion.STILL ? -1 : now + step.rest();
            if (step.pose().equals(one.pose)) continue;
            // A part that was just hung up has nowhere to come from.
            Outfit.Pose pose = step.pose();
            if (one.pose == null)
                pose = new Outfit.Pose(
                        pose.x(), pose.y(), pose.z(), pose.turnX(), pose.turnY(), pose.turnZ(), pose.size(), 0);
            one.pose = step.pose();
            outfits.move(m.player.getUniqueId(), i, pose);
        }
    }

    /** Smoke out of the shoulders of a walking volcano, and an ember now and then. */
    private void smoulder() {
        if (now % 5 == 0) {
            Location at = shoulder(now % 10 == 0 ? 1 : -1);
            Sight.sparks(m, Particle.SMOKE, at, 1, new Vector(.06, .04, .06), .005, null);
        }
        if (now % 45 == 0) sparks(1);
    }

    private void sparks(int count) {
        for (int side = -1; side <= 1; side += 2) {
            Sight.sparks(m, Particle.LAVA, shoulder(side), (count + 1) / 2, new Vector(.1, .05, .1), 0, null);
        }
    }

    /** Behind a shoulder, so that what rises from it stays out of the member's own view. */
    private Location shoulder(int side) {
        Location at = m.player.getLocation();
        double yaw = Math.toRadians(m.player.getBodyYaw());
        Vector back = new Vector(Math.sin(yaw), 0, -Math.cos(yaw)),
                right = new Vector(-Math.cos(yaw), 0, -Math.sin(yaw));
        return at.add(back.multiply(.35)).add(right.multiply(.4 * side)).add(0, m.player.isSneaking() ? 1.25 : 1.55, 0);
    }

    // ------------------------------------------------------------------ hands

    private Arms wanted(Outfits outfits) {
        ArmorSet chest = m.wardrobe.seen(ArmorPart.CHEST);
        if (chest == null || !m.player.hasResourcePack()) return null;
        String gloves = outfits.gloves(m.player.getUniqueId()).orElse("");
        // Without the sleeves the member still sees their own hand in the gloves they bought.
        if (covered) return gloves.isEmpty() ? null : new Arms("", gloves);
        return new Arms(chest.id() + (gloves.isEmpty() ? "" : SHORT), gloves);
    }

    /** Puts the sleeves on a weapon. */
    ItemStack weapon(ItemStack weapon) {
        if (arms != null) LegendStyle.looks(weapon, List.of(arms.sleeves()));
        return weapon;
    }

    /**
     * Something else on the hotbar, with the sleeves.
     *
     * @param item what is there, or null for an empty slot. It still looks empty, but others see the arm dressed, and
     *     the member sees their hand in the gauntlet or in bought gloves ({@code own_hand.py}): the game draws a player's
     *     own hand only when it holds nothing at all
     * @param picture the name it has in {@code legendy/pasek}
     */
    ItemStack sleeved(ItemStack item, String picture) {
        if (arms == null) return item;
        ItemStack held = item != null ? item : new ItemStack(Material.PAPER);
        held.editMeta(meta -> {
            meta.setItemModel(new NamespacedKey("mchosting", "legendy/pasek"));
            // The shine of a nether star would spread to the sleeves.
            meta.setEnchantmentGlintOverride(false);
            if (item != null) return;
            meta.customName(Component.empty());
            meta.setHideTooltip(true);
        });
        LegendStyle.looks(held, List.of(arms.sleeves(), picture, arms.gloves()));
        return held;
    }

    /** What the other hand holds when no weapon belongs there, so that both arms are dressed; null without sleeves. */
    ItemStack spare() {
        if (arms == null || arms.sleeves().isEmpty()) return null;
        ItemStack held = ArmorItems.button(m.player, m.wardrobe);
        held.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "legendy/zbroja/rekaw")));
        LegendStyle.looks(held, List.of(arms.sleeves()));
        return held;
    }
}
