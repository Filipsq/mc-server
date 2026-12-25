package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.*;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.EntityEffect;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.*;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import pl.mchosting.server.api.AccountXp;
import pl.mchosting.server.api.ProfileService;
import pl.mchosting.server.api.Stats;
import pl.mchosting.server.legendy.Alchemy.Money;
import pl.mchosting.server.legendy.act.Gesture;
import pl.mchosting.server.legendy.act.Size;
import pl.mchosting.server.legendy.act.Strikes;
import pl.mchosting.server.legendy.combat.ArmorBonus;
import pl.mchosting.server.legendy.combat.ArmorSet;
import pl.mchosting.server.legendy.combat.ArmorStat;
import pl.mchosting.server.legendy.combat.Fighter;
import pl.mchosting.server.legendy.combat.Loadout;
import pl.mchosting.server.legendy.combat.Perk;
import pl.mchosting.server.legendy.combat.Vec;
import pl.mchosting.server.legendy.combat.Wardrobe;
import pl.mchosting.server.legendy.combat.WeaponSpec;
import pl.mchosting.server.legendy.combat.WeaponSpec.Slot;

final class Expedition {
    static final class Member {
        /** The first slot over the hotbar opens the armour window. */
        static final int ARMOR_SLOT = 9;

        static final int OTHER_HAND = 40;

        final Player player;
        final Roster roster;
        final NamespacedKey key;
        /** The abilities this player has called for and that wait for the one before them to be over. */
        final CastQueue casts = new CastQueue();

        final int[] ready = new int[Roster.TEAM_MAX];
        int collection, page, egg = -1, offer = -1;
        boolean accepted;
        Affinity.Link link = new Affinity.Link();
        int guide, practice, score, practiceReady;
        Arsenal.Chain training = new Arsenal.Chain();
        int previewReady;
        /** Until this tick of the combat clock the player is not told again about breaking the fight off. */
        int askedUntil;
        /** The frame from which the window about the end of the game may open by itself, or 0. */
        int lessonAt;
        /** Attacks it has shown in the lobby: one that does something else each time shows the next of them. */
        int shows;
        /** Where the player stood a frame ago and how much they walk (0..1, smoothed), for flying companions. */
        final CompanionFollow follow = new CompanionFollow();
        /** So that its companions do not all stretch or sit down at the same moment. */
        final CompanionMood.Company company = new CompanionMood.Company();

        int weaponReady, downUntil, rescue, fury, bond, armor;
        boolean momentum, aegis, resonance;
        Location fallen;

        void damage(Battle battle, int amount, int now, int count) {
            if (fallen != null || battle.health <= 0) return;
            battle.hurt(amount);
            if (battle.rescue(count)) {
                fallen = player.getLocation();
                downUntil = now + 60;
                rescue = 0;
                player.setGlowing(true);
                tell("<red>Powalenie • partner ma 15 s na ratunek!");
            }
        }

        void stand() {
            if (fallen != null) player.setGlowing(false);
            fallen = null;
            rescue = 0;
        }

        Arsenal.Chain chain = new Arsenal.Chain();
        /** The weapons the player owns and their settings; saved next to the roster. */
        final Loadout loadout;
        /** The armour the player has and wears; saved next to the weapons. */
        final Wardrobe wardrobe;
        /** What the player has from the alchemist; saved next to the armour. */
        final Satchel satchel;
        /** What the talismans and potions add to the blows of the weapon and of the companions. */
        final Carry blows = new Carry(), bites = new Carry();
        /** True when this visit is the first with armour and the dungeons won before gave some. */
        final boolean armorNews;
        /** How that armour looks on the player. */
        final ArmorLook look = new ArmorLook(this);
        /** Attack state of the weapon in hand. */
        final Fighter fighter;
        /** The spot the running attack was aimed at. */
        Location spot;
        /** Where a dash attack started. */
        Location dashFrom;

        /** The hands whose weapon is not in them but in the middle of a blow. */
        private final Set<EquipmentSlot> weaponAway = EnumSet.noneOf(EquipmentSlot.class);

        int dodgeReady, muteSwing;
        /** The tick the player was last told that a move is still locked. */
        int refused = -100;
        /** Movement keys held (left, right, back) and the tick each was last pressed, for the double-tap dodge. */
        final boolean[] keys = new boolean[3];

        final int[] tapped = new int[3];
        /** A weapon that was just won and still waits for its reveal. */
        WeaponSpec reveal;

        boolean revealFresh;
        int revealAt;
        net.kyori.adventure.bossbar.BossBar hud;
        /** What the combat HUD told the client last. */
        final LegendsHud.Shown shown = new LegendsHud.Shown();

        WeaponSpec weapon() {
            return fighter.weapon();
        }

        /** The level of the weapon in hand. */
        int weaponLevel() {
            return loadout.state(weapon().id()).level();
        }

        /** How fast the skills are ready again: the armour and the mastery of the weapon in hand count. */
        void hurry() {
            fighter.haste(Perk.haste(wardrobe.bonus().get(ArmorStat.HASTE), weaponLevel()));
        }

        /** What weapons have learned and the player has not been shown yet. */
        final java.util.ArrayDeque<Fanfare.News> news = new java.util.ArrayDeque<>();

        /** Puts the weapon on the hotbar. There is one weapon only (Fiq 2026-12-21). */
        void equip() {
            player.getInventory().setItem(0, held(EquipmentSlot.HAND));
            updateOffhand(player.getInventory().getHeldItemSlot());
        }

        /** The weapon as one of the hands shows it now. */
        private ItemStack held(EquipmentSlot hand) {
            WeaponSpec weapon = weapon();
            ItemStack held = look.weapon(WeaponItems.held(weapon, loadout.state(weapon.id())));
            return weaponAway.contains(hand) ? WeaponItems.away(weapon, held) : held;
        }

        /** While the weapon strikes on its own (see {@link Hands}) the hand that threw it into the blow is empty. */
        void weaponAway(EquipmentSlot hand, boolean away) {
            if (away ? weaponAway.add(hand) : weaponAway.remove(hand)) equip();
        }

        /**
         * Paired weapons (daggers, gauntlets) show in both hands while the weapon slot is selected. Otherwise the other
         * hand has only the armour on its arm.
         */
        void updateOffhand(int slot) {
            var inventory = player.getInventory();
            boolean paired = weapon().kind().dual && slot == 0 && inventory.getItem(0) != null;
            ItemStack wanted = paired ? held(EquipmentSlot.OFF_HAND) : look.spare();
            if (wanted == null) wanted = ItemStack.empty();
            if (!wanted.equals(inventory.getItemInOffHand())) inventory.setItemInOffHand(wanted);
        }

        /** The tutorial the player is in, or null: they have finished it or never needed it. */
        Tutorial tutorial;

        /** The last opened menu (see {@link Screen}); stale once the player closed it. */
        Screen screen;
        /** How the player wants to see companions and others; saved on the player. */
        CompanionSettings settings;
        /** Whether somebody plays with them. */
        boolean duo;
        /** The tick of the last click with the eye ({@link Sight}). */
        int looked = -100;

        Member(Player player, NamespacedKey key) {
            this.player = player;
            this.key = key;
            roster = Roster.load(player.getPersistentDataContainer().get(key, PersistentDataType.STRING));
            String saved = player.getPersistentDataContainer().get(loadoutKey(), PersistentDataType.STRING);
            loadout = Loadout.load(saved, CombatData.armory());
            if (saved == null) inherit();
            String armor = player.getPersistentDataContainer().get(wardrobeKey(), PersistentDataType.STRING);
            wardrobe = Wardrobe.load(armor);
            boolean news = false;
            // Dungeons won before there was armour count too.
            if (armor == null)
                for (int level = 0; level < completedDungeons(); level++)
                    news |= wardrobe.win(level).set() != null;
            armorNews = news;
            satchel = Satchel.load(player.getPersistentDataContainer().get(satchelKey(), PersistentDataType.STRING));
            wardrobe.improve(satchel.armor());
            fighter = new Fighter(CombatData.armory().get(loadout.equipped()));
            hurry();
            settings = CompanionSettings.read(Plaza.get(this, SETTINGS));
        }

        private static final String SETTINGS = "companions";

        void settings(CompanionSettings next) {
            settings = next;
            Plaza.set(this, SETTINGS, next.save());
        }

        /** Puts the eye on the hotbar as it is now. */
        void sight(boolean lobby) {
            ItemStack eye = Sight.item(this, lobby);
            player.getInventory()
                    .setItem(Sight.SLOT, look.sleeved(eye, eye == null ? "" : Sight.picture(settings.around())));
        }

        /** How big a companion of the player is shown. */
        Size size(int hero, boolean fight) {
            return CompanionScale.size(hero, roster.stars[hero], fight, settings.bulk().share);
        }

        /** The place it needs then. */
        CompanionOrbit.Room room(int hero, boolean fight) {
            return CompanionOrbit.room(hero, roster.stars[hero], fight, settings.bulk().share);
        }

        private NamespacedKey wardrobeKey() {
            return new NamespacedKey(key.getNamespace(), "zbroja");
        }

        private NamespacedKey satchelKey() {
            return new NamespacedKey(key.getNamespace(), "alchemik");
        }

        private NamespacedKey loadoutKey() {
            return new NamespacedKey(key.getNamespace(), "bronie");
        }

        /** Players who unlocked weapons of the old arsenal keep their counterparts in the new one. */
        private void inherit() {
            String[] heirs = {"ignar", "terron", "arcanum", "umbra", "draven", "astra", "noctis", "solaris"};
            for (Arsenal old : Arsenal.values()) {
                WeaponSpec heir = CombatData.armory().get(heirs[old.ordinal()]);
                if (heir != null && roster.mastery[old.ordinal()] > 0) loadout.grant(heir);
            }
        }

        int completedDungeons() {
            return Plaza.get(this, "time_49") > 0 ? 50 : roster.unlocked;
        }

        void save() {
            player.getPersistentDataContainer().set(key, PersistentDataType.STRING, roster.save());
            player.getPersistentDataContainer().set(loadoutKey(), PersistentDataType.STRING, loadout.save());
            player.getPersistentDataContainer().set(wardrobeKey(), PersistentDataType.STRING, wardrobe.save());
            player.getPersistentDataContainer().set(satchelKey(), PersistentDataType.STRING, satchel.save());
        }

        /** Crystals earned on a run, with those the potion of wealth adds. Returns all of them. */
        int earn(int gems) {
            int all = gems + satchel.extra(gems);
            roster.gems += all;
            return all;
        }

        void tell(String message) {
            player.sendMessage(text(message));
        }

        /** The armour was changed: everything it gives counts from now on. */
        void armorChanged() {
            hurry();
            player.getInventory().setItem(ARMOR_SLOT, ArmorItems.button(player, wardrobe));
        }

        /**
         * Fills the hotbar. What is worn stays on: it would blink when taken off and put on again.
         *
         * @param lobby whether the player is in the Colosseum, where the compass and the shop work
         */
        void bar(boolean lobby) {
            var inventory = player.getInventory();
            inventory.setStorageContents(new ItemStack[36]);
            equip();
            armorChanged();
            helpers();
            for (int free = Roster.TEAM_MAX + 1; free < Sight.SLOT; free++)
                inventory.setItem(free, look.sleeved(null, ""));
            sight(lobby);
            inventory.setItem(
                    Menus.COMPASS_SLOT,
                    lobby ? look.sleeved(Menus.compassItem(player), "kompas") : look.sleeved(null, ""));
            inventory.setItem(
                    Menus.SHOP_SLOT, lobby ? look.sleeved(Menus.shopItem(), "szmaragd") : look.sleeved(null, ""));
            inventory.setItem(
                    Menus.MENU_SLOT,
                    look.sleeved(
                            item(
                                    org.bukkit.Material.NETHER_STAR,
                                    lobby ? "<light_purple>Legendy • PPM" : "<light_purple>Przerwij wyprawę • PPM"),
                            "gwiazda"));
        }

        /** Puts the team on the hotbar, behind the weapon. */
        void helpers() {
            List<Integer> team = roster.shownTeam();
            for (int i = 0; i < Roster.TEAM_MAX; i++) {
                ItemStack hero = null;
                String picture = "";
                if (i < team.size()) {
                    hero = hero(roster, team.get(i));
                    // "legendy/h12_s3" is called h12_s3 there.
                    picture = Objects.requireNonNull(hero.getItemMeta().getItemModel())
                            .getKey()
                            .substring("legendy/".length());
                }
                player.getInventory().setItem(i + 1, look.sleeved(hero, picture));
            }
        }
    }

    final Plaza plaza = new Plaza();
    final Theatre theatre = new Theatre(this);
    /** Weapon combat of this room; ticks 20 times a second, the room itself 4 times. */
    final Fray fray = new Fray(this);

    final List<Member> party = new ArrayList<>();
    final List<ItemDisplay> models = new ArrayList<>();
    /** The previous room's enemies that are still playing their death. */
    private Pack graveyard;
    /** Heroes caught mid-cast: puffed up and leaning at their target until the next frame settles them. */
    private final java.util.Set<ItemDisplay> casting = new java.util.HashSet<>();

    /** How a companion moves: its parts (separate models), where it is in its walk and how fast it goes. */
    static final class Walk {
        final CompanionGait.Rig rig;
        final ItemDisplay[] legs;
        final float size;
        /** Whom it follows; null for one that is only shown. */
        Member owner;
        /** Whether its stars give it an outline, and whether it is half see-through right now. */
        boolean outlined, veiled;

        long veiledUntil;

        /** How it carries its weight, how long its legs are, where its feet are and how high it is, in blocks. */
        CompanionBuild build = new CompanionBuild(CompanionWalk.TURN, 1, 0);

        private float reach, foot, height = 1;

        /** How far it went in the last frame, and for how many frames it has not noticed yet that it has to go. */
        double speed;

        int waited;
        /** Whether it stopped since its player stands: from then on it only moves when its place is free or somebody comes. */
        boolean settled;
        /** Whether it waits beside a boss instead of beside its player. */
        boolean beside;
        /** Frames a wall has held it up far from its player; then it goes through ({@code ghost}) until it is there. */
        int stuck;

        boolean ghost;

        /** How much it walks (0..1), how fast, how it leans and looks round: they go gently to what is {@code goal}. */
        float motion, goal, run, lean, leaning, glance, glancing;
        /** The blocks it makes in a tick, and its size (or the cast pose). */
        double pace;

        org.joml.Matrix4f base;
        /** What the client was sent last, the body first; null when it has to be sent anew. */
        private org.joml.Matrix4f[] sent;

        /** Whether it stands with nothing to do, what it does then, and the body in the middle of that. */
        boolean still;

        private final CompanionMood mood;
        private CompanionPose pose;
        private Size shown;
        /** The colour of its magic. */
        int color = 0xFFFFFF;

        /** Ticks until all of it is surely back from whatever it did. */
        private static final int CALM = 10;

        private CompanionRoom room = CompanionRoom.ANY;
        /** For how many ticks it is still drawn wherever it reaches; 0 while it keeps to its room. */
        private int roams = CALM;

        /** Its life in ticks and the strides its legs have made. */
        private int age;

        private double strides;

        /** One that is only shown, and never does anything of its own. */
        Walk(CompanionGait.Rig rig, ItemDisplay[] legs, float size) {
            this(rig, legs, size, new CompanionMood(List.of(), new CompanionMood.Company(), new java.util.Random()));
        }

        Walk(CompanionGait.Rig rig, ItemDisplay[] legs, float size, CompanionMood mood) {
            this.mood = mood;
            this.rig = rig;
            this.legs = legs;
            this.size = size;
            base = new org.joml.Matrix4f().scale(size);
        }

        /** The companion it belongs to, as big as it is shown; everybody has a rhythm of their own. */
        void built(int hero, Size shown, CompanionRoom room) {
            this.shown = shown;
            this.room = room;
            build = CompanionBuild.of(hero, shown);
            foot = (float) shown.foot();
            height = (float) shown.height();
            reach = CompanionGait.legs(rig, size, foot);
            age = hero * 7 % 40;
        }

        /** Whether it is an ultimate companion, that moves every bone and never stands quite still. */
        boolean whole() {
            return rig.bones() != null;
        }

        /** One tick of its life; the legs carry it as far as it goes, at most three strides a second. */
        void live() {
            age++;
            motion += Math.clamp(goal - motion, -.08f, .08f);
            run += Math.clamp((float) Math.min(1, pace / .33) - run, -.06f, .06f);
            lean += Math.clamp(leaning - lean, -.02f, .02f);
            glance += Math.clamp(glancing - glance, -3, 3);
            strides += whole()
                    ? Math.min(.125, pace / rig.bones().stride)
                    : Math.min(.15, pace / CompanionGait.stride(rig, reach, height, run));
            if (mood.tick(still && goal == 0)) pose = new CompanionPose(rig, shown, size, mood.gesture());
        }

        /** Begins a gesture right now. */
        void gesture(Gesture gesture) {
            mood.begin(gesture);
            pose = new CompanionPose(rig, shown, size, gesture);
        }

        /** The gesture it is in the middle of, or null when it only stands, or comes back to rest. */
        Gesture gesture() {
            return mood.busy() ? mood.gesture() : null;
        }

        /** Where its middle is. */
        Location middle(ItemDisplay model) {
            return room.middle(model);
        }

        /** Puts all of it where its middle is to be. */
        void stand(ItemDisplay model, Location middle) {
            Location at = room.below(middle);
            model.teleport(at);
            for (ItemDisplay leg : legs) leg.teleport(at);
        }

        /** It does more than walk and stand, so for now it is drawn wherever it reaches. */
        void roam(ItemDisplay model) {
            if (roams == 0) {
                CompanionRoom.leave(model);
                for (ItemDisplay leg : legs) CompanionRoom.leave(leg);
            }
            roams = CALM;
        }

        /** A tick after that: soon it is back in its own room. */
        private void calm(ItemDisplay model) {
            if (roams == 0 || --roams > 0 || room == CompanionRoom.ANY) return;
            room.keep(model);
            for (ItemDisplay leg : legs) room.keep(leg);
        }

        /** How big it is as it is shown. */
        Size shown() {
            return shown;
        }

        /** The tick of that gesture. */
        int gestured() {
            return mood.age();
        }

        /** Something else moves it from now on. */
        void taken() {
            if (mood.gesture() != null) mood.stop();
        }

        /** Every how many ticks it is shown anew: often while its legs go, birds with every beat of their wings. */
        private int every() {
            if (mood.gesture() != null) return 2;
            if (!whole() && rig.kind() == CompanionGait.Kind.FLY) return 5;
            return motion > 0 ? 2 : 4;
        }

        /** Shows it when it is time to. */
        void step(ItemDisplay model) {
            if (mood.gesture() != null) roam(model);
            else calm(model);
            if (age % every() == 0) show(model, whole() ? every() + 1 : every());
        }

        double seconds() {
            return age / 20.0;
        }

        double strides() {
            return strides;
        }

        /** Its bones went on moving in an attack: from here it lives on by itself. */
        void resume(double seconds, double strides, float motion) {
            sent = null;
            if (!whole()) return;
            age = (int) Math.round(seconds * 20);
            this.strides = strides;
            this.motion = motion;
        }

        /** Every part in its place at this moment, reached in {@code ticks}. */
        void show(ItemDisplay model, int ticks) {
            org.joml.Matrix4f[] all = walking();
            if (mood.gesture() != null) gesture(all);
            if (sent == null) sent = new org.joml.Matrix4f[all.length];
            for (int i = 0; i < all.length; i++) send(i, i == 0 ? model : legs[i - 1], all[i], ticks);
        }

        /** The body and then every part as it walks or stands. */
        org.joml.Matrix4f[] walking() {
            var all = new org.joml.Matrix4f[legs.length + 1];
            if (whole()) {
                all[0] = lean == 0
                        ? base
                        : new org.joml.Matrix4f()
                                .translate(0, foot, 0)
                                .rotateZ(-lean)
                                .translate(0, -foot, 0)
                                .mul(base);
                org.joml.Matrix4f[] bones = rig.bones().pose(age / 20.0, strides, motion, glance);
                for (int i = 0; i < bones.length; i++) all[i + 1] = new org.joml.Matrix4f(all[0]).mul(bones[i]);
                return all;
            }
            // Sampled every five ticks a bird has its wings right up and right down.
            double beat = rig.kind() == CompanionGait.Kind.FLY ? age / 10.0 + .25 : age / 16.0;
            var now = new CompanionGait.Moment(strides, beat, motion, run, lean, glance);
            all[0] = CompanionGait.body(rig, base, now, reach, foot);
            for (int i = 0; i < legs.length; i++) all[i + 1] = CompanionGait.part(rig, all[0], i, now);
            return all;
        }

        /** Brings the gesture into where its parts are. */
        private void gesture(org.joml.Matrix4f[] all) {
            pose.alive(seconds(), strides, motion);
            org.joml.Matrix4f body = pose.body(mood.age(), 0);
            var away = pose.away();
            float share = (float) mood.share();
            for (int i = 0; i < all.length; i++) {
                org.joml.Matrix4f to = i == 0 ? body : pose.part(i - 1);
                all[i] = CompanionPose.between(
                        all[i],
                        new org.joml.Matrix4f()
                                .translation(away.x, away.y, -away.z)
                                .mul(to),
                        share);
            }
        }

        /** Nothing is sent for a part that stays as it is. */
        private void send(int index, ItemDisplay display, org.joml.Matrix4f at, int ticks) {
            if (sent[index] != null && sent[index].equals(at, 5e-4f)) return;
            sent[index] = at;
            place(display, raised(at), ticks);
        }

        /** The displays stand below the companion ({@link CompanionRoom}), so they draw it that much higher. */
        org.joml.Matrix4f raised(org.joml.Matrix4f at) {
            return at.translateLocal(0, room.low(), 0, new org.joml.Matrix4f());
        }

        static void place(ItemDisplay display, org.joml.Matrix4f at, int ticks) {
            display.setInterpolationDelay(0);
            display.setInterpolationDuration(ticks);
            display.setTransformation(pose(at));
        }

        /** What the client gets for a matrix; one shrunk to nothing has no direction left to read, only NaN. */
        static org.bukkit.util.Transformation pose(org.joml.Matrix4f at) {
            org.joml.Vector3f size = at.getScale(new org.joml.Vector3f());
            org.joml.Quaternionf turn = new org.joml.Quaternionf();
            if (size.get(size.minComponent()) > 1e-4f) at.getUnnormalizedRotation(turn);
            return new org.bukkit.util.Transformation(
                    at.getTranslation(new org.joml.Vector3f()), turn, size, new org.joml.Quaternionf());
        }
    }

    /** Every tick: companions and the rainbow egg go on moving; the rest changes once a frame. */
    void animate() {
        for (Member m : party) m.company.tick();
        walks.forEach((model, walk) -> {
            if (attacks.containsKey(model)) {
                walk.taken();
                return;
            }
            walk.live();
            walk.step(model);
            if (walk.gesture() != null) CompanionAir.breathe(model, walk);
        });
        if (battle == null) plaza.hatchery.animate(this);
        theatre.tick();
    }

    private final java.util.Map<ItemDisplay, Walk> walks = new java.util.HashMap<>();

    private final java.util.Map<ItemDisplay, CompanionAttack> attacks = new java.util.HashMap<>();

    /** The middle of a companion; its displays may stand lower ({@link CompanionRoom}). */
    Location middle(ItemDisplay model) {
        Walk walk = walks.get(model);
        return walk == null ? model.getLocation() : walk.middle(model);
    }

    private ItemDisplay companion(Member owner, int slot) {
        int offset = 0;
        for (Member m : party) {
            if (m == owner) return models.get(offset + slot);
            offset += heroes(m).size();
        }
        throw new IllegalStateException("Companion outside party");
    }

    void tickAttacks() {
        attacks.values().removeIf(attack -> !attack.tick());
        // They move every tick, those that only follow do not.
        attacks.forEach((model, attack) -> {
            Walk walk = walks.get(model);
            if (walk != null) conceal(attack.owner(), model, walk, attack);
        });
        for (Member m : party) {
            if (m.fallen != null || !open()) m.casts.clear();
            // A boss that changes its form only makes them wait.
            else if (!shifting()) {
                int hero = m.casts.next(fray.now, pace(m), held -> held(m, held) || strikes(m, held));
                if (hero >= 0) launch(m, hero);
            }
        }
    }

    /** Whether a boss winds up its blow right now: then the floor and the view are its own (Fiq 2026-12-23). */
    boolean threatened() {
        if (duel != null) return open() && duel.blow() >= 0;
        // The one of a boss that has fallen meanwhile threatens nobody.
        return open() && warning != null && battle.freeze <= 0;
    }

    /** Whether the party fights one big enemy, and not a crowd. */
    boolean bossFight() {
        return open() && pack == null;
    }

    /** Ticks before the blow of a boss lands at which an attack that waited for it may begin at the earliest. */
    private static final int EARLY = 15;

    /**
     * Whether the attack of a companion waits for the blow of the boss: it would run into view and guards nobody. It
     * sets out a little before that, so that its own first hit lands right after the blow and next to no time is lost.
     */
    private boolean held(Member m, int hero) {
        // Nothing hurts the boss now, or nobody may tell the party what does: the blow would be wasted.
        if (duel != null
                && !Battle.guards(hero)
                && open()
                && duel.limbs().stream().allMatch(Duel.Limb::riddle)) return true;
        if (!threatened() || Battle.guards(hero)) return false;
        var act = CombatData.acts().of(hero, m.roster.stars[hero], 0);
        return act.charges()
                && untilBlow() > Math.min(EARLY, act.hits().getFirst().tick());
    }

    /** Whether a companion is still at a plain blow; it hurries when its ability is called for. */
    private boolean strikes(Member m, int hero) {
        int slot = heroes(m).indexOf(hero);
        CompanionAttack attack = slot < 0 ? null : attacks.get(companion(m, slot));
        if (attack == null || !attack.plain() || attack.fresh()) return false;
        attack.hurry();
        return true;
    }

    /** Ticks until the blow the boss winds up lands. */
    private int untilBlow() {
        return duel != null ? duel.blow() : 5 * (impactFrame - frame);
    }

    /** Whether there is a fight in which companions can use their abilities, also while the boss changes its form. */
    private boolean open() {
        return battle != null
                && revival == null
                && gate <= 0
                && victoryFrames <= 0
                && target != null
                && battle.enemy > 0;
    }

    /**
     * Whether a companion can begin an attack: it is not at one already, and it stands with its player. Right after the
     * party has come to another room it may still be in the last one, and then it follows at once.
     */
    private boolean free(Member owner, ItemDisplay model) {
        CompanionAttack attack = attacks.get(model);
        if (attack != null) return attack.plain();
        Location at = owner.player.getLocation();
        if (middle(model).distanceSquared(at) > 16 * 16) escort();
        return middle(model).distanceSquared(at) <= 16 * 16;
    }

    private void startAttack(Member owner, ItemDisplay model, int hero, int outcome, int damage) {
        casting.remove(model);
        CompanionAttack last = attacks.get(model);
        if (last != null) last.cancel();
        attacks.put(model, new CompanionAttack(this, owner, model, walks.get(model), hero, outcome, damage));
    }

    private void removeCompanions() {
        party.forEach(m -> m.casts.clear());
        attacks.values().forEach(CompanionAttack::cancel);
        attacks.clear();
        models.forEach(Entity::remove);
        models.clear();
        walks.values().forEach(walk -> {
            for (ItemDisplay leg : walk.legs) leg.remove();
        });
        walks.clear();
        casting.clear();
    }

    final World world;
    final int x;
    Battle battle;
    Entity target;
    Pack pack;
    int started, gate;
    /** One more with every hall the party enters and every fight that begins: an attack does not go on in the next. */
    int scene;

    /** The choice between going on and leaving in a trial, or null. */
    private Crossroads crossroads;
    /** The loading screen while the party gets the blocks of the place it has just come to, or null. */
    private Arrival arrival;
    /** The next floor of a trial, loaded during the fight before it. */
    private final Preload ahead = new Preload();
    /** The mapped dungeon the party is walking through, or null in the lobby and in ten-room dungeons. */
    Delve delve;

    /** The party has fallen and decides whether to rise for mcoins, or null; until then the whole fight stands still. */
    private Revival revival;

    /** The dirt a boss breaks out of; enemies of ordinary rooms have their own in {@link Pack}. */
    private Breach breach;

    private void resetRoom() {
        if (breach != null) breach.clear();
        breach = null;
        if (pack != null) {
            // The enemies that fell last, often the final blow of the room, finish their death before they go.
            if (graveyard != null) graveyard.remove();
            graveyard = pack.retire();
        }
        pack = null;
        if (crossroads != null) crossroads.remove();
        crossroads = null;
        gate = 0;
    }

    /** Ends the fight of this room: only the party is left in it. */
    private void quiet() {
        if (gauge != null) {
            gauge.removeAll();
            gauge = null;
        }
        show.clear();
        dismiss();
        resetRoom();
    }

    /** Takes the boss out of the world, and the enemy the others look at. */
    private void dismiss() {
        if (bossModel != null) bossModel.remove();
        bossModel = null;
        if (duel != null) duel.remove();
        duel = null;
        if (target != null) target.remove();
        target = null;
    }

    /** The room is won and it was not the last one: the way on opens. */
    private void openGate() {
        quiet();
        if (delve != null) {
            gate = Integer.MAX_VALUE / 2;
            delve.cleared();
            return;
        }
        crossroads(
                new Portal.Face(
                        next().tint(),
                        Portal.icon(next()),
                        next().color + "<bold>Dalej</bold><newline><gray>Sala " + battle.wave + "/10 • " + next().label
                                + "<newline><yellow>wejdź w portal"),
                List.of(
                        "<gold><bold>Sala " + (battle.wave - 1) + "/10 ukończona</bold>",
                        "<white>Życie drużyny " + battle.health + "/" + battle.vigor,
                        "<aqua>Dalej: sala " + battle.wave + "/10 • "
                                + battle.name().split(" • ")[0],
                        "<gray>Kryształy za tę salę są już Twoje. Nagrodę za loch daje boss."));
    }

    /** What kind of room comes next in a trial of ten rooms. */
    private Chart.Site next() {
        return battle.boss() ? Chart.Site.BOSS : battle.mini() ? Chart.Site.GUARDIAN : Chart.Site.FIGHT;
    }

    private void crossroads(Portal.Face next, List<String> lines) {
        gate = Integer.MAX_VALUE / 2;
        crossroads = new Crossroads(center(), battle.zone, next, lines, frame);
    }

    /** A floor of a trial is won: go on to the next one or leave with what was won. */
    private void floorWon() {
        quiet();
        party.forEach(Member::stand);
        int next = floor + 1, level = battle.mode.level(next);
        String word = battle.mode == Challenge.TOWER ? "Piętro" : "Boss", number = next + of(battle.mode);
        List<String> lines = new ArrayList<>();
        lines.add("<gold><bold>" + word + " " + floor + of(battle.mode)
                + (battle.mode == Challenge.TOWER ? " ukończone" : " pokonany") + "</bold>");
        lines.add("<white>Życie drużyny " + battle.health + "/" + battle.vigor + " • dalej +"
                + (FLOOR_HEAL + battle.mend) + " ❤");
        lines.add("<aqua>Dalej: " + word.toLowerCase(java.util.Locale.ROOT) + " " + number + " • "
                + Battle.BOSSES[level / 5] + " • zdrowie " + battle.mode.multiplier(next) + "%");
        lines.add("<gray>Zdobyte nagrody są już Twoje, nawet jeśli dalej przegrasz.");
        if (floor == 1)
            lines.add(
                    battle.mode == Challenge.TOWER
                            ? "<yellow>Wieża nie ma końca, liczy się najwyższe piętro.<newline>Porażka kończy podejście."
                            : "<yellow>Pokonaj wszystkich 10 bossów. Porażka kończy serię.");
        crossroads(
                new Portal.Face(
                        Chart.Site.BOSS.tint(),
                        Portal.icon(Chart.Site.BOSS),
                        "<red><bold>Dalej</bold><newline><gray>" + word + " " + number
                                + "<newline><yellow>wejdź w portal"),
                lines);
    }

    /** How the number of a floor ends: the Boss Rush has ten, the Tower has no end. */
    private static String of(Challenge mode) {
        return mode == Challenge.RUSH ? "/10" : "";
    }

    /** Health the party gets back between two floors of a trial. */
    private static final int FLOOR_HEAL = 10;

    /** Starts the fight of the room the party has just walked into (mapped dungeons). */
    void engage() {
        resetRoom();
        enemy();
    }

    private void transition() {
        if (delve != null) {
            // Entering the next room is checked first: a fast player must not be pulled back by the leash.
            delve.roam();
            escort();
            return;
        }
        escort();
        if (crossroads == null) return;
        switch (crossroads.step(party, frame)) {
            case ON -> {
                if (battle.enemy <= 0) {
                    nextFloor();
                    return;
                }
                resetRoom();
                if (!arrive(next().color + "Sala " + battle.wave + "/10", spawn(), this::enemy))
                    finish("<red>Nie udało się przejść przez bramę.");
            }
            case OUT -> {
                party.forEach(Member::save);
                finish(
                        battle.enemy > 0
                                ? "<yellow>Wyprawa zakończona"
                                : "<gold>" + battle.mode.title + " • "
                                        + (battle.mode == Challenge.TOWER ? "piętro " + floor : "bossowie " + floor)
                                        + of(battle.mode));
            }
            case STAY -> {}
        }
    }

    /** How much of the plaza, in blocks around the player, has to be there: all of it would take twice as long. */
    private static final int PLAZA_REACH = 64;

    /**
     * Takes the party to another place, behind a loading screen while anybody still waits for its blocks.
     *
     * @param then what happens there, once everybody sees it
     * @return false when somebody could not be moved
     */
    boolean arrive(String label, Location to, Runnable then) {
        return arrive(label, to, false, then);
    }

    /** @param dark whether it is still dark when {@code then} runs, because a {@link Tale} begins there */
    private boolean arrive(String label, Location to, boolean dark, Runnable then) {
        boolean lobby = battle == null;
        arrival = new Arrival(
                List.copyOf(party),
                label,
                to,
                lobby ? PLAZA_REACH : WildCanvas.HALF_X,
                lobby ? PLAZA_REACH : WildCanvas.HALF_Z,
                dark,
                then);
        if (dark || !arrival.seamless()) arrival.cover();
        for (Member m : party)
            if (!m.player.teleport(to)) {
                arrival.drop();
                arrival = null;
                return false;
            }
        return true;
    }

    BossModel bossModel;
    /** The boss who fights in a way of his own, or null; then there is no {@link #bossModel}. */
    Duel duel;

    private final AttackShow show = new AttackShow();
    private int victoryFrames;
    private float aim;
    int frame;

    final Guilds guilds;
    int floor, raidDay;

    Expedition(World world, int x, Guilds guilds) {
        this.guilds = guilds;
        this.world = world;
        this.x = x;
    }

    Location center() {
        if (arena != null && battle != null) return arena.clone();
        if (delve != null && battle != null) return delve.center();
        return new Location(
                world,
                x + 0.5,
                65,
                battle == null
                        ? 0.5
                        : Route.z(battle.level, battle.wave - (gate > 0 && battle.enemy > 0 ? 1 : 0)) + 0.5);
    }

    Location spawn() {
        if (delve != null && battle != null) return delve.spawn();
        if (battle == null) return at(Colosseum.spot(Colosseum.Stand.SPAWN));
        Location at = center().add(0, 0, hall == null ? 6 : hall.lair != null ? hall.lair.entry : 13);
        at.setYaw(180);
        return at;
    }

    /** A place in the lobby given relative to its centre, with the direction to look in. */
    Location at(Colosseum.Spot spot) {
        Location at = center().add(spot.x(), spot.y(), spot.z());
        at.setYaw(spot.yaw());
        at.setPitch(spot.pitch());
        return at;
    }

    private final java.util.Map<Display, Integer> transientDisplays = new java.util.HashMap<>();

    private void leaveDelve() {
        if (delve != null) delve.close();
        delve = null;
    }

    void clear() {
        forgetRevival();
        if (party.isEmpty()) {
            leaveDelve();
            ahead.release();
            arrival = null;
        }
        // The lobby's hosts, signs and eggs stay while the party is in the lobby: a refresh (a hatch, a new
        // member) must not make a hundred eggs blink. They go when a battle starts or the room empties.
        if (battle != null || party.isEmpty()) plaza.clear();
        show.clear();
        fray.clear();
        if (gauge != null) gauge.removeAll();
        gauge = null;
        if (crowdBar != null) crowdBar.removeAll();
        crowdBar = null;
        crowdPeak = 0;
        transformStart = -1;
        resetRoom();
        if (graveyard != null) graveyard.remove();
        graveyard = null;
        transientDisplays.keySet().forEach(Entity::remove);
        transientDisplays.clear();
        removeCompanions();
        dismiss();
    }

    void refresh() {
        // A hatching in the lobby survives a refresh (a partner evolves, trades or joins): it lives in the plaza's
        // hatchery and only ends early when its player leaves or a battle starts.
        clear();
        if (battle == null) {
            plaza.build(this);
        }
        for (Member m : party) {
            m.duo = party.size() > 1;
            m.bar(battle == null);
            m.practice = 0;
        }
        spawnHeroes();
    }

    /** Part of a companion, {@code veiled} half see-through (resourcepack/legendy_companion_ghosts.py). */
    static ItemStack part(String model, boolean veiled) {
        ItemStack item = part(model);
        if (veiled)
            item.editMeta(meta -> {
                var data = meta.getCustomModelDataComponent();
                data.setFlags(List.of(true));
                meta.setCustomModelDataComponent(data);
            });
        return item;
    }

    static ItemStack part(String model) {
        ItemStack item = new ItemStack(org.bukkit.Material.AMETHYST_SHARD);
        item.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", model)));
        return item;
    }

    /** Spawns the companion models that walk beside every player. */
    private void spawnHeroes() {
        for (Member m : party) {
            m.follow.reset();
            for (int id : heroes(m)) {
                ItemStack icon = hero(m.roster, id);
                Location pos = m.player.getLocation().add(0, 1.15, 0);
                int stars = m.roster.stars[id];
                CompanionGait.Rig rig = CompanionGait.of(id, stars);
                boolean cut = rig != null && rig.size() > 0;
                float size = (cut ? CompanionGait.size(id, stars) : 1.3f + 0.18f * stars)
                        * (float) CompanionScale.of(id, stars, battle != null, m.settings.bulk().share);
                // An ultimate companion shines by itself: an outline would hide its shape.
                boolean outline = stars > 0 && Ultimate.of(id) == null && m.settings.outline();
                CompanionRoom room =
                        rig == null ? CompanionRoom.ANY : CompanionRoom.of(m.size(id, battle != null), stars > 0);
                java.util.function.Function<ItemStack, ItemDisplay> spawn =
                        item -> world.spawn(room.below(pos), ItemDisplay.class, e -> {
                            e.setPersistent(false);
                            e.setItemStack(item);
                            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                            e.setTeleportDuration(5);
                            if (stars > 0) e.setBrightness(new Display.Brightness(15, 15));
                            if (outline) {
                                e.setGlowing(true);
                                e.setGlowColorOverride(org.bukkit.Color.fromRGB(
                                        switch (stars) {
                                            case 1 -> 0xffc33c;
                                            case 2 -> 0x55efff;
                                            case 4 -> 0xfff3a5;
                                            case 5 -> 0x9725ff;
                                            default -> 0xf094ff;
                                        }));
                            }
                            e.setTransformationMatrix(new org.joml.Matrix4f()
                                    .translate(0, room.low(), 0)
                                    .scale(size));
                        });
                // A companion is its body and every moving part of its skeleton as a model of its own (CompanionGait).
                ItemDisplay model = spawn.apply(cut ? part(CompanionGait.model(id, stars, -1)) : icon);
                if (rig != null) {
                    ItemDisplay[] legs = new ItemDisplay[rig.size()];
                    for (int leg = 0; leg < legs.length; leg++)
                        legs[leg] = spawn.apply(part(CompanionGait.model(id, stars, leg)));
                    Walk walk = new Walk(
                            rig,
                            legs,
                            size,
                            new CompanionMood(
                                    CombatData.gestures().of(id),
                                    m.company,
                                    java.util.concurrent.ThreadLocalRandom.current()));
                    walk.owner = m;
                    walk.outlined = outline;
                    walk.color = CombatData.acts().of(id, stars).color();
                    walk.built(id, m.size(id, battle != null), room);
                    walks.put(model, walk);
                    // Nobody is to see for a moment what they do not want to see.
                    conceal(m, model, walk, null);
                }
                models.add(model);
            }
        }
    }

    /**
     * After a team change in the lobby: the team's hotbar slots (1..3) and the companions that follow the players,
     * without rebuilding the whole Colosseum.
     */
    void companionsChanged(Member m) {
        m.helpers();
        removeCompanions();
        spawnHeroes();
    }

    void resetOffers() {
        for (Member m : party) {
            m.accepted = false;
            m.offer = -1;
        }
    }

    void start(int zone) {
        challenge(Challenge.NORMAL, zone);
    }

    // ------------------------------------------------------------------ admin test arena

    /** Middle of the admin's test arena while it runs, otherwise null. */
    private Location arena;
    /** Test arena only: which room of a mapped dungeon it is, or null for a round room of old. */
    private Wilds.Shape hall;

    /** The test of the crystal is played as hard as on this floor, the third room of a dungeon. */
    private static final int SIEGE_FLOOR = 2;
    /** Test arena only: the party fights without its companions. */
    boolean solo;

    boolean practising() {
        return arena != null && battle != null;
    }

    /** The companions that fight beside a player: none while the test arena runs without them. */
    List<Integer> heroes(Member m) {
        return solo ? List.of() : m.roster.shownTeam();
    }

    /**
     * Opens the admin's test arena: the first hall of the old ten-room layout of that dungeon, empty until enemies
     * are summoned. Nothing is won there and a knockout only refills the health.
     */
    void practice(int level) {
        if (!practice(level, new Location(world, x + .5, 65, Route.z(level, 1) + .5), null, null, null)) return;
        for (Member m : party) {
            m.player.showTitle(Title.title(text("<gold>Arena testowa"), text("<aqua>" + Atlas.dungeon(level))));
            m.tell("<gold>Arena testowa • <gray>/legendy admin moby <rodzaj> [ile] [kraina], /legendy admin boss,"
                    + " /legendy admin kompani, /legendy admin wyczysc, /legendy admin koniec");
        }
    }

    /**
     * Test of the room with the crystal: a hall as on the third floor of that dungeon, and the whole fight for it. In
     * the test already, the fight starts over.
     */
    void practiceSiege(int level) {
        if (practising() && hall == Wilds.Shape.HALL && battle.level == level) {
            // On its way there it begins by itself.
            if (arrival == null) besiege();
            return;
        }
        Location middle = new Location(world, x + .5, 65, Vault.originZ(level) - Vault.middle(SIEGE_FLOOR) + .5);
        CrystalHeart.sweep(middle);
        // Enemies that appear before the hall is loaded would never move.
        practice(level, middle, Wilds.Shape.HALL, "<aqua>Kryształ", this::besiege);
    }

    /** The word of what the boss of a {@link Lair} shows first in a test, or null. */
    private String feat;

    /**
     * Test of a boss with a fight of his own, in his lair. In the test already, the fight starts over.
     *
     * @param first the word of the feat he begins with, or null
     */
    void practiceDuel(int level, String first) {
        feat = first;
        Wilds.Shape lair = Vault.shape(level, Chart.BOSS_FLOOR);
        if (practising() && hall == lair && battle.level == level) {
            if (arrival == null) duel();
            return;
        }
        Location middle = new Location(world, x + .5, 65, Vault.originZ(level) - Vault.middle(Chart.BOSS_FLOOR) + .5);
        practice(level, middle, lair, "<aqua>" + Battle.BOSSES[level / 5], this::duel);
    }

    private void duel() {
        battle.health = battle.vigor;
        summonBoss(false);
        for (Member m : party)
            m.tell("<gold>Test bossa • <gray>/legendyadmin " + hall.lair.word
                    + " zaczyna od nowa, /legendyadmin koniec wraca na plac");
    }

    /** The test of the crystal begins, or begins again. */
    private void besiege() {
        restArena();
        // The old crystal does not take its leave where the new one stands.
        if (graveyard != null) graveyard.remove();
        graveyard = null;
        battle.health = battle.vigor;
        pack.remove();
        battle.wave = 5;
        pack = Delve.siege(center(), battle, SIEGE_FLOOR, party.size(), frame);
        target = pack.units.getFirst().model;
        for (Member m : party) {
            m.player.showTitle(Title.title(text("<aqua>Kryształ"), text("<white>" + Siege.HINT)));
            m.tell("<gold>Test kryształu • <gray>/legendyadmin krysztal zaczyna od nowa, /legendyadmin koniec wraca"
                    + " na plac");
        }
    }

    /** The test of the crystal is over: says how it went and leaves the hall empty. */
    private void siegeOver() {
        int left = pack.crystal();
        restArena();
        for (Member m : party)
            m.tell((left > 0 ? "<green>Kryształ obroniony • zostało " + left + "%" : "<red>Kryształ rozbity")
                    + " <gray>• jeszcze raz: /legendyadmin krysztal");
    }

    /**
     * Moves the party to an empty test arena. False if it could not get there.
     *
     * @param shape the room of a mapped dungeon it is, or null for one of the round rooms of old
     * @param label what the loading screen says, for a room of a mapped dungeon
     * @param then what happens there once everybody sees it
     */
    private boolean practice(int level, Location middle, Wilds.Shape shape, String label, Runnable then) {
        plaza.hatchery.close();
        theatre.close();
        clear();
        resetOffers();
        leaveDelve();
        battle = new Battle(level, party.size());
        battle.wear(armor());
        battle.practice = true;
        battle.progress = "trening";
        arena = middle;
        hall = shape;
        started = frame;
        for (Member m : party) {
            m.player.closeInventory();
            m.player.setPlayerTime(Wilds.time(level / 5), false);
            java.util.Arrays.fill(m.ready, 0);
            m.stand();
            m.chain = new Arsenal.Chain();
            if (shape == null && !m.player.teleport(spawn())) {
                finish("<red>Nie udało się wejść na arenę testową.");
                return false;
            }
        }
        if (shape != null && !arrive(label, spawn(), then)) {
            finish("<red>Nie udało się wejść na arenę testową.");
            return false;
        }
        refresh();
        restArena();
        return true;
    }

    /** Removes the enemies and any boss of the test arena and leaves it empty, ready for the next summon. */
    void restArena() {
        if (gauge != null) gauge.removeAll();
        gauge = null;
        show.clear();
        warning = null;
        transformStart = -1;
        counterUntil = 0;
        dismiss();
        resetRoom();
        battle.wave = 1;
        battle.awakened = false;
        battle.freeze = 0;
        battle.fire = 0;
        pack = Pack.empty(center(), battle, frame);
    }

    /** Summons enemies in front of the player who asked (test arena). */
    void summon(Member m, int id, int count) {
        if (pack == null) restArena();
        var ahead = m.player.getLocation().getDirection().setY(0);
        if (ahead.lengthSquared() < .01) ahead = new org.bukkit.util.Vector(0, 0, -1);
        Location at = m.player.getLocation().add(ahead.normalize().multiply(5));
        at.setY(65);
        // Summons never land outside the hall, where nobody could reach them.
        if (at.distanceSquared(center()) > 12 * 12)
            at = center().add(at.toVector()
                    .subtract(center().toVector())
                    .setY(0)
                    .normalize()
                    .multiply(12));
        pack.summon(at, id, count, frame);
        target = pack.resolve(null, 0);
    }

    /** Calls the boss or a mini-boss of this dungeon into the test arena. */
    void summonBoss(boolean mini) {
        restArena();
        battle.wave = mini ? 3 + 3 * (battle.level % 3) : Battle.FINAL;
        battle.enemy = battle.maxEnemy();
        enemy();
    }

    /** Shows or hides the companions in the test arena; with them hidden only the weapon deals damage. */
    void toggleSolo() {
        solo = !solo;
        removeCompanions();
        spawnHeroes();
    }

    /** A started expedition counts as a game played, like in the other modes: then the menu lets the player rate Legendy. */
    private static void countGame(java.util.UUID id) {
        ProfileService profiles = Bukkit.getServicesManager().load(ProfileService.class);
        if (profiles != null && profiles.profile(id).isPresent()) {
            profiles.recordStat(id, Stats.gamesPlayed("legendy"), 1);
        }
    }

    /** Account XP (the level on the board on the right), shared by every game. */
    private static void accountXp(Member m, long xp) {
        ProfileService profiles = Bukkit.getServicesManager().load(ProfileService.class);
        java.util.UUID id = m.player.getUniqueId();
        if (profiles != null && profiles.profile(id).isPresent()) {
            profiles.addXp(id, xp);
            m.tell("<aqua>+" + xp + " XP <gray>do poziomu konta");
        }
    }

    void challenge(Challenge mode, int zone) {
        if (mode != Challenge.NORMAL && party.stream().anyMatch(m -> Plaza.get(m, "time_49") == 0)) {
            party.forEach(m -> m.tell("<yellow>Każdy gracz musi ukończyć 50. loch. Sprawdź Salę rekordów."));
            return;
        }
        floor = 1;
        raidDay = Plaza.today();
        if (party.stream().anyMatch(m -> m.roster.unlocked < zone)) {
            party.forEach(m -> m.tell("<red>Każdy gracz musi odblokować tę krainę."));
            return;
        }
        plaza.hatchery.close();
        theatre.close();
        clear();
        resetOffers();
        battle = new Battle(zone, party.size(), mode, floor);
        boolean lesson = mode == Challenge.NORMAL && party.stream().anyMatch(Tutorial::active);
        if (lesson) battle.teach();
        battle.wear(armor());
        started = frame;
        leaveDelve();
        if (mode == Challenge.NORMAL) delve = new Delve(this, zone);

        for (Member m : party) {
            m.player.closeInventory();
            m.player.setPlayerTime(Wilds.time(zone / 5), false);
            java.util.Arrays.fill(m.ready, 0);
            m.weaponReady = 0;
            m.stand();
            var id = m.player.getUniqueId();
            m.momentum = guilds.crown(id, 0);
            m.aegis = guilds.crown(id, 1);
            m.resonance = guilds.crown(id, 2);
            m.fury = guilds.rank(id, 0);
            m.armor = guilds.rank(id, 1);
            m.bond = guilds.rank(id, 2);
            m.chain = new Arsenal.Chain();
            countGame(id);
        }
        String place = mode == Challenge.NORMAL || mode == Challenge.NIGHTMARE ? Atlas.dungeon(zone) : mode.title;
        // The bar of the tutorial names one button at a time.
        Runnable rules = () -> {
            for (Member m : party) {
                m.tell("<gold>" + mode.title + " • Furia " + m.fury + " • Bastion " + m.armor + " • Więź " + m.bond);
                m.tell(controls(m));
            }
        };
        Runnable begin = delve != null ? delve::begin : this::enemy;
        Runnable start = () -> {
            if (!lesson) brew();
            begin.run();
        };
        boolean tale = mode == Challenge.NORMAL && !lesson && theatre.due(zone / 5);
        if (!tale && !lesson) rules.run();
        boolean there = arrive(
                "<gold>" + place,
                spawn(),
                tale,
                !tale
                        ? start
                        : () -> theatre.tell(zone / 5, () -> {
                            // The time of the dungeon runs from its first fight on.
                            started = frame;
                            rules.run();
                            start.run();
                        }));
        if (!there) {
            finish("<red>Nie udało się wejść na arenę.");
            return;
        }
        refresh();
        if (delve != null) gate = Integer.MAX_VALUE / 2;
        loadNext();
    }

    /** The buttons that do something now: only the moves the weapon in hand has already. */
    private static String controls(Member m) {
        StringBuilder line = new StringBuilder("<yellow>LPM • combo");
        for (Perk perk : Perk.values())
            if (perk.slot != null && perk.open(m.weaponLevel()))
                line.append("   ").append(perk.key).append(" • ").append(perk.title(m.weapon()));
        line.append("   Q lub 2× A/S/D • unik   2–4 • pomocnicy");
        Perk.next(m.weaponLevel())
                .filter(perk -> perk.slot != null)
                .ifPresent(perk -> line.append("<newline><gray>Poziom ")
                        .append(perk.level)
                        .append(" broni odblokuje: ")
                        .append(perk.line(m.weapon())));
        return line.toString();
    }

    /** The party stands on the arena: the potions for runs begin to work, but not in a trial. */
    private void brew() {
        for (Member m : party) {
            if (battle.mode != Challenge.NORMAL) {
                if (Ware.BREWS.stream().anyMatch(brew -> m.satchel.left(brew) > 0))
                    m.tell("<gray>W Próbach Mistrzów mikstury nie działają. Czekają na zwykłą wyprawę.");
                continue;
            }
            for (Ware brew : m.satchel.begin()) {
                int left = m.satchel.left(brew);
                m.tell("<green>✦ " + brew.title + " działa <gray>• "
                        + (left == 0 ? "to jej ostatnia wyprawa" : "potem zostaje na " + brew.amount(left)));
            }
            m.save();
        }
    }

    /** Loads the arena after this one, so that going on does not make anybody wait. */
    private void loadNext() {
        ahead.release();
        if (battle.mode.continues(floor))
            ahead.add(new Location(world, x + .5, 65, Route.z(battle.mode.level(floor + 1), Battle.FINAL) + .5));
    }

    void enemy() {
        scene++;
        battle.shield = Math.max(
                battle.shield, party.stream().mapToInt(m -> 3 * m.armor).max().orElse(0));
        dismiss();
        show.clear();
        warning = null;
        nextWarning = frame + 8;
        sequence = 0;
        for (Member m : party) m.link = new Affinity.Link();
        counterUntil = 0;
        boolean boss = battle.boss();
        // Enemies of the previous room, and the deaths they still play, never stay behind in the world.
        if (pack != null) pack.remove();
        pack = null;
        if (!boss && !battle.mini()) {
            if (delve != null) {
                pack = delve.muster();
                target = pack.units.getFirst().model;
                return;
            }
            pack = Pack.round(center(), battle, party.size(), frame);
            target = pack.units.getFirst().model;
            String name = (battle.zone == 0 ? Route.FOREST : Route.SITES)[battle.wave - 1];
            for (Member m : party)
                m.player.showTitle(
                        Title.title(text("<gold>" + name), text("<aqua>Sala " + battle.wave + "/10 • " + pack.hint())));
            return;
        }
        Wilds.Shape here = delve != null ? delve.shape() : hall;
        if (boss && here != null && here.lair != null) {
            duel = Duel.in(here.lair, this, feat);
            feat = null;
            target = duel.mark();
            gauge(org.bukkit.boss.BarColor.RED);
            return;
        }
        Class<? extends Mob> type = switch (battle.zone) {
            case 0 -> boss ? Ravager.class : Vindicator.class;
            case 1 -> boss ? Evoker.class : Husk.class;
            case 3 -> boss ? IronGolem.class : Drowned.class;
            case 4 -> boss ? IronGolem.class : Spider.class;
            case 5 -> boss ? IronGolem.class : Blaze.class;
            case 6 -> boss ? IronGolem.class : Pillager.class;
            case 7 -> boss ? IronGolem.class : Silverfish.class;
            case 8 -> boss ? IronGolem.class : Vex.class;
            case 9 -> boss ? IronGolem.class : Endermite.class;
            default -> boss ? IronGolem.class : Stray.class;
        };
        if (battle.mini()) {
            type = switch (battle.wave) {
                case 3 -> Vindicator.class;
                case 6 -> WitherSkeleton.class;
                default -> Ravager.class;
            };
            nextWarning = frame + 7;
            party.forEach(
                    m -> m.player.showTitle(Title.title(text("<gold>MINIBOSS"), text("<yellow>" + battle.name()))));
        }
        target = world.spawn(center().add(0, 0, -4), type, e -> {
            e.setAI(false);
            e.setGravity(false);
            e.setCollidable(false);
            e.setPersistent(false);
            e.setInvulnerable(true);
            e.setInvisible(boss || battle.mini());
            if (battle.mini()) {

                var scale = e.getAttribute(org.bukkit.attribute.Attribute.SCALE);
                if (scale != null) scale.setBaseValue(1.45);
            }
            e.setCustomNameVisible(!boss && !battle.mini());
        });
        target.customName(text("<gold>" + battle.name()));
        if (boss || battle.mini()) {
            bossModel = new BossModel(target.getLocation(), battle.zone, battle.mini() ? battle.wave / 3 : 0);
            // The ground gives way under the lord of the region.
            if (breach != null) breach.clear();
            breach = new Breach(world, battle.zone);
            breach.burst(target.getLocation(), boss ? 3 : 2, frame);
            aim = 0;
            gauge(boss ? org.bukkit.boss.BarColor.RED : org.bukkit.boss.BarColor.YELLOW);
            if (boss && battle.awakened) bossModel.awaken();
        }
    }

    /** Puts the bar of a boss over the fight; the lord of the region is announced as well. */
    private void gauge(org.bukkit.boss.BarColor color) {
        if (gauge != null) gauge.removeAll();
        gauge = org.bukkit.Bukkit.createBossBar(battle.name(), color, org.bukkit.boss.BarStyle.SEGMENTED_10);
        for (Member m : party) gauge.addPlayer(m.player);
        if (battle.boss())
            party.forEach(m -> m.player.showTitle(Title.title(text("<red>BOSS"), text("<gold>" + battle.name()))));
    }

    private org.bukkit.boss.BossBar gauge;
    /** The bar of an ordinary room: how many enemies are left. Bosses and minibosses have {@link #gauge}. */
    private org.bukkit.boss.BossBar crowdBar;

    private int crowdPeak;

    private void crowd() {
        int left = battle == null || pack == null || gauge != null || gate > 0 ? 0 : pack.units.size();
        if (left == 0) {
            if (crowdBar != null) crowdBar.removeAll();
            crowdBar = null;
            crowdPeak = 0;
            return;
        }
        if (crowdBar == null)
            crowdBar =
                    org.bukkit.Bukkit.createBossBar("", org.bukkit.boss.BarColor.RED, org.bukkit.boss.BarStyle.SOLID);
        for (Member m : party) crowdBar.addPlayer(m.player);
        crowdPeak = Math.max(crowdPeak, left);
        crowdBar.setProgress((double) left / crowdPeak);
        crowdBar.setTitle(
                (delve != null || pack.guarded() ? "Fala" + pack.progress().substring(4) : "Sala " + battle.wave)
                        + " • wrogowie: " + left);
    }

    private int transformStart = -1;

    private boolean shifting() {
        return battle != null && gate == 0 && bossModel != null && battle.atThreshold();
    }

    private boolean phaseStep() {
        if (duel != null && gauge != null) duel.tell(gauge);
        if (battle == null || gate > 0 || bossModel == null) return false;
        boolean changing = battle.boss() && shifting();
        if (gauge != null) {
            gauge.setProgress(Math.clamp((double) battle.enemy / battle.maxEnemy(), 0, 1));
            gauge.setTitle(
                    (changing ? "PRZEMIANA" : battle.awakened ? "II • " + Hazard.FORMS[battle.zone] : battle.name())
                            + "  HP " + Math.max(0, battle.enemy) + " / " + battle.maxEnemy());
        }
        if (!changing) return false;
        if (transformStart < 0) {
            transformStart = frame;
            show.cancel();
            warning = null;
            counterUntil = 0;
            bossModel.expose(false);
            sequence = 0;
            bossModel.prepare(0);
            if (gauge != null) gauge.setColor(org.bukkit.boss.BarColor.PURPLE);
            secondPhase();
        }
        int elapsed = frame - transformStart;
        if (elapsed < 8) {
            bossModel.transform(elapsed, aim);
            if (elapsed == 4) {
                world.spawnParticle(Particle.EXPLOSION, target.getLocation().add(0, 2, 0), 6, 1, 1, 1, .03);
                for (int i = 0; i < 12; i++) {
                    double angle = i * Math.PI / 6;
                    Location point = center().add(5 * Math.cos(angle), .1, 5 * Math.sin(angle));
                    BlockDisplay fragment = world.spawn(point, BlockDisplay.class, e -> {
                        e.setPersistent(false);
                        e.setBlock(Islands.FLOOR[battle.zone].createBlockData());
                        e.setTeleportDuration(5);
                        e.setTransformationMatrix(new org.joml.Matrix4f()
                                .rotateY((float) angle)
                                .rotateX(.6f)
                                .scale(.65f));
                    });
                    transientDisplays.put(fragment, frame + 4);
                }
            }
            return true;
        }
        battle.awakened = true;
        nextWarning = frame;
        transformStart = -1;
        return false;
    }

    /** Everybody hears and reads that the boss changes his form. */
    void secondPhase() {
        for (Member m : party) {
            m.chain.perfect = 0;
            m.player.showTitle(Title.title(
                    text("<light_purple><bold>FAZA II"),
                    text("<gold>" + Hazard.FORMS[battle.zone]),
                    Title.Times.times(
                            java.time.Duration.ofMillis(150),
                            java.time.Duration.ofMillis(1200),
                            java.time.Duration.ofMillis(350))));
        }
        world.playSound(center(), Sound.BLOCK_BEACON_ACTIVATE, 1, .65f);
    }

    private Hazard warning;
    /** The ground that attack will hit, as it is drawn on the floor. */
    private DangerShape struck;
    /** The rhythm of the boss attack under way: warning, hit, recovery (see Tempo); and the frame it was announced. */
    private Tempo tempo;

    private int warnedAt;
    private int sequence, counterUntil;
    private int impactFrame;
    private int nextWarning;

    void preview(Member m) {
        int slot = m.player.getInventory().getHeldItemSlot();
        if (slot == 0) {
            fray.press(m, m.player.isSneaking() ? Slot.SKILL2 : Slot.SKILL1);
            return;
        }
        if (frame < m.previewReady) return;
        if (slot >= 1 && slot <= heroes(m).size()) {
            int hero = heroes(m).get(slot - 1);
            ItemDisplay model = companion(m, slot - 1);
            if (!free(m, model)) return;
            m.previewReady = frame + 8;
            startAttack(m, model, hero, m.shows++, 0);
            m.player.sendActionBar(text("<aqua>Próba • " + Technique.of(hero).name() + " • " + Roster.SKILLS[hero]));
        }
    }

    /** Left click: the next attack of the combo, or the heavy attack while sneaking. */
    void strike(Member m) {
        if (fray.now <= m.muteSwing) return;
        fray.press(m, m.player.isSneaking() ? Slot.HEAVY : Slot.BASIC);
    }

    /** The swap-hands key: the ultimate. */
    void swap(Member m) {
        fray.press(m, Slot.ULTIMATE);
    }

    /** True while weapons can hit something: a fight is on and nothing (gate, boss change, victory) pauses it. */
    boolean engaged() {
        return battle != null
                && revival == null
                && arrival == null
                && gate == 0
                && victoryFrames == 0
                && !shifting()
                && battle.enemy > 0;
    }

    /** True between two fights, while a portal waits: weapons swing, but there is nothing to hit or to win. */
    boolean resting() {
        return battle != null && revival == null && arrival == null && gate > 0 && victoryFrames == 0;
    }

    /** True in the short window after the whole party dodged a boss attack; hits count for more. */
    boolean countering() {
        return frame < counterUntil;
    }

    /** Cuts down a shadow servant in front of {@code eye}, if one is in reach. */
    boolean cutShade(Location eye, double reach) {
        return show.strike(eye, reach);
    }

    /** What the armour of everybody in the party gives. */
    private List<ArmorBonus> armor() {
        return party.stream().map(m -> m.wardrobe.bonus()).toList();
    }

    /** A won dungeon gives armour of its region, or fragments to forge it from. */
    private void armor(Member m, int level) {
        Wardrobe.Find find = m.wardrobe.win(level);
        ArmorSet set = find.set();
        if (set == null) return;
        m.save();
        if (find.gift()) {
            m.armorChanged();
            m.tell(ArmorItems.tag(set) + "Nowa zbroja • " + set.title + " <gray>• "
                    + String.join(", ", set.whole().lines()));
            m.tell("<gray>Masz ją na sobie. Zmienisz ją u Zbrojmistrza, przy wejściu na plac, albo klikając zbroję w"
                    + " ekwipunku. Możesz ją też zdjąć, a bonusy zostaną.");
            return;
        }
        int has = m.wardrobe.fragments(set);
        m.tell(ArmorItems.tag(set) + "Zbroja • +" + find.fragments() + " "
                + (find.fragments() == 1 ? "fragment" : "fragmenty") + " • " + set.title + " <gray>• masz " + has
                + (has >= Wardrobe.FRAGMENTS
                        ? ", <gold>możesz wykuć część u Zbrojmistrza"
                        : " z " + Wardrobe.FRAGMENTS + " na część"));
    }

    /**
     * Starts the short window in which a dodging player cannot be hit; a dodge at the last moment is perfect.
     *
     * @param rest ticks until the player can dodge again
     */
    void evade(Member m, int rest) {
        m.chain.dash = frame + rest / 5 + 1;
        m.chain.evade = frame + 2;
        Location here = m.player.getLocation();
        if (warning != null
                && impactFrame - frame <= 2
                && warning.hits(here.getX() - center().getX(), here.getZ() - center().getZ()))
            m.chain.perfect = impactFrame;
    }

    private void pursue(Location origin, Location goal) {
        Location at = target.getLocation();
        var direction = goal.toVector().subtract(at.toVector()).setY(0);
        double distance = direction.length();
        if (distance < .01) return;
        aim = (float) Math.atan2(direction.getX(), direction.getZ());
        if (distance < 2.6) return;
        double speed = battle.mini() ? .4 : battle.awakened ? .46 : .32;
        var forward = direction.normalize().multiply(Math.min(speed, distance - 2.6));
        for (var offset : List.of(
                forward,
                forward.clone().rotateAroundY(Math.PI / 3),
                forward.clone().rotateAroundY(-Math.PI / 3))) {
            Location next = at.clone().add(offset);
            if (next.distanceSquared(origin) > 88
                    || !next.getBlock().isPassable()
                    || !next.clone().add(0, 1, 0).getBlock().isPassable()
                    || !next.clone().subtract(0, 1, 0).getBlock().getType().isSolid()) continue;
            if (target.teleport(next)) bossModel.walk(next, offset.length());
            break;
        }
    }

    private Entity companionTarget(Location owner, int index) {
        if (battle == null || gate > 0 || battle.enemy <= 0) return null;
        if (duel != null)
            return duel.limbs().stream()
                    .filter(limb -> !limb.riddle() && limb.feet().distanceSquared(owner) <= 24 * 24)
                    .min(java.util.Comparator.comparingDouble(
                            limb -> limb.feet().distanceSquared(owner)))
                    .map(Duel.Limb::mark)
                    .orElse(null);
        if (pack == null) return target != null && target.isValid() ? target : null;
        var nearby = pack.units.stream()
                .filter(u -> u.hp > 0 && pack.shows(u) && u.model.getLocation().distanceSquared(owner) <= 18 * 18)
                .sorted(java.util.Comparator.comparingDouble(
                        u -> u.model.getLocation().distanceSquared(owner)))
                .limit(3)
                .toList();
        return nearby.isEmpty() ? null : nearby.get(index % nearby.size()).model;
    }

    /**
     * What a companion does about being in front of a player's eyes ({@link CompanionVeil}): it turns half see-through
     * for everybody, and whoever has their camera in its model does not see it at all.
     */
    private void veil(Member owner, ItemDisplay model, int hero) {
        Walk walk = walks.get(model);
        if (walk == null) return;
        CompanionAttack attack = attacks.get(model);
        int stars = owner.roster.stars[hero];
        conceal(owner, model, walk, attack);
        boolean veiled = inTheWay(owner, model, attack != null ? attack.size() : walk.shown(), attack, walk.veiled);
        if (veiled) walk.veiledUntil = frame + CompanionVeil.HOLD;
        else if (frame < walk.veiledUntil) return;
        if (veiled == walk.veiled) return;
        walk.veiled = veiled;
        model.setItemStack(part(CompanionGait.model(hero, stars, -1), veiled));
        model.setGlowing(walk.outlined && !veiled);
        for (int leg = 0; leg < walk.legs.length; leg++) {
            walk.legs[leg].setItemStack(part(CompanionGait.model(hero, stars, leg), veiled));
            walk.legs[leg].setGlowing(walk.outlined && !veiled);
        }
    }

    /** The body of a companion as {@code player} sees it from their eyes. */
    private CompanionVeil.Body seen(ItemDisplay model, Size size, Player player) {
        Location at = middle(model);
        return new CompanionVeil.Body(
                at.getX() - player.getX(),
                at.getY() + size.foot() + size.height() / 2 - player.getY() - player.getEyeHeight(),
                at.getZ() - player.getZ(),
                CompanionVeil.Body.radius(size.width(), size.length()));
    }

    /**
     * Takes the whole companion out of the picture of those whose camera is in it, who do not want to see it ({@link
     * CompanionSettings}) or who are far away, all its parts in the same tick, and gives it back later. It goes on with
     * whatever it does. The server may forget what it hid when a chunk is loaded again, so it is asked every time.
     *
     * @param attack what it is in the middle of, or null
     */
    private void conceal(Member owner, ItemDisplay model, Walk walk, CompanionAttack attack) {
        Size size = attack != null ? attack.size() : walk.shown();
        boolean casts = attack != null && !attack.plain();
        for (Player player : world.getPlayers()) {
            double away = player.getLocation().distance(walk.middle(model));
            // The Colosseum of another party.
            if (away > CompanionSettings.GONE) continue;
            // Whoever watches a tale sees nothing but the tale.
            if (party.stream().anyMatch(m -> m.player == player && theatre.staged(m))) continue;
            boolean was = !player.canSee(model);
            CompanionSettings settings = settings(player);
            boolean hidden = !settings.shows(player == owner.player, casts, away, was)
                    || settings.camera()
                            && away < 6
                            && CompanionVeil.inside(seen(model, size, player), size.height() / 2, was);
            if (hidden == was) continue;
            var plugin = org.bukkit.plugin.java.JavaPlugin.getPlugin(LegendyPlugin.class);
            if (hidden) player.hideEntity(plugin, model);
            else player.showEntity(plugin, model);
            for (ItemDisplay leg : walk.legs)
                if (hidden) player.hideEntity(plugin, leg);
                else player.showEntity(plugin, leg);
        }
    }

    /** How somebody in this world wants to see companions. */
    private CompanionSettings settings(Player player) {
        for (Member m : party) if (m.player == player) return m.settings;
        Member other = LegendyPlugin.member(player);
        return other == null ? CompanionSettings.USUAL : other.settings;
    }

    private boolean inTheWay(Member owner, ItemDisplay model, Size size, CompanionAttack attack, boolean was) {
        Location at = middle(model);
        boolean threat = threatened();
        double east = at.getX() - center().getX(), south = at.getZ() - center().getZ();
        // The marks on the floor are to be seen through whoever still stands on them.
        if (threat
                && (duel != null ? duel.threatens(east, south) : warning.hits(east, south))
                && party.stream().anyMatch(m -> m.settings.yields(m == owner))) return true;
        // Everybody around: in the Colosseum also those of other parties run into it.
        for (Player player : world.getPlayers()) {
            if (player.getLocation().distanceSquared(at) > 20 * 20 || !player.canSee(model)) continue;
            if (!settings(player).yields(player == owner.player)) continue;
            var body = seen(model, size, player);
            double away = Math.hypot(body.x(), body.z());
            if (away > 15) continue;
            boolean near = CompanionVeil.near(body, was);
            if (battle == null) {
                if (near) return true;
                continue;
            }
            var look = player.getLocation().getDirection();
            boolean before = CompanionVeil.before(body, look.getX(), look.getZ(), was);
            if (near && before) return true;
            // A plain blow comes from the flank and is over in a moment: it is there to be seen.
            if (!open() || !target.isValid() || attack != null && attack.plain()) continue;
            double enemy = Math.hypot(target.getX() - player.getX(), target.getZ() - player.getZ());
            if (threat && attack == null && before && away < enemy) return true;
            if (CompanionVeil.hides(body, look.getX(), look.getY(), look.getZ(), enemy, was || threat)) return true;
        }
        return false;
    }

    /**
     * The places of a player's walkers in the lobby, beside and behind the middle of them ({@link
     * CompanionOrbit#triangle}); null for those that fly.
     */
    private double[][] formation(Member m, List<Integer> team) {
        double[][] places = new double[team.size()][];
        int[] walkers = java.util.stream.IntStream.range(0, team.size())
                .filter(i -> !CompanionOrbit.flies(team.get(i)))
                .toArray();
        var rooms = new CompanionOrbit.Room[walkers.length];
        double wide = 0;
        for (int i = 0; i < walkers.length; i++) {
            int hero = team.get(walkers[i]);
            rooms[i] = m.room(hero, false);
            wide = Math.max(wide, rooms[i].wide());
        }
        CompanionFollow follow = m.follow;
        // Whether the place is narrow is asked while they walk only: nobody changes places in a team that stands.
        if (walkers.length > 1 && Math.hypot(follow.paceX(), follow.paceZ()) > .05) {
            double beside = Math.min(2.5, 1.6 + wide), y = m.player.getY();
            boolean tight = false;
            for (int side = -1; side <= 1; side += 2)
                tight |= Double.isNaN(CompanionGround.at(
                        world,
                        follow.tailX() - follow.headZ() * beside * side,
                        y,
                        follow.tailZ() + follow.headX() * beside * side));
            follow.narrow(tight);
        }
        double[][] walking = CompanionOrbit.triangle(rooms, follow.file());
        for (int i = 0; i < walkers.length; i++) places[walkers[i]] = walking[i];
        return places;
    }

    /** Half of the width of a boss as it is seen, in blocks. */
    private static final double BREADTH = 2;

    /** In a fight a companion further than this from its place runs there front first, before it faces the enemy again. */
    private static final double RUNS = 2.5;

    /**
     * The place of a companion that is not beside its player in the triangle: in a fight the one its way of fighting asks
     * for ({@link CompanionStyle}), a bird's also in the lobby.
     *
     * @param enemy the one it looks at, or null
     */
    private Vec place(Member member, int index, Entity enemy, Walk walk) {
        List<Integer> team = heroes(member);
        int hero = team.get(index);
        var post = CompanionStyle.posts(team)[index];
        boolean fight = battle != null, flying = post.style() == CompanionStyle.FLYING;
        CompanionFollow follow = member.follow;
        CompanionOrbit.Room room = member.room(hero, fight);
        Location owner = member.player.getLocation();
        Vec eyes = new Vec(owner.getX(), owner.getY(), owner.getZ());
        // The ground formation keeps still when its owner stops. Birds keep their own hover clock.
        double[] offset = CompanionOrbit.offset(
                post,
                flying ? frame : follow.movingFrames(),
                fight ? follow.stanceX() : follow.forwardX(),
                fight ? follow.stanceZ() : follow.forwardZ(),
                follow.motion(),
                room,
                threatened());
        Vec place = new Vec(follow.x() + offset[0], eyes.y() + offset[1], follow.z() + offset[2]);
        if (!fight) return place;
        if (enemy != null) {
            Vec foe = new Vec(enemy.getX(), eyes.y(), enemy.getZ());
            double off = foe.sub(eyes).flat().length();
            walk.beside = pack == null
                    && post.style() == CompanionStyle.TANK
                    && off > (walk.beside ? CompanionFlank.STAYS : CompanionFlank.NEAR);
            if (walk.beside) {
                double half = member.size(hero, true).width() / 2;
                place = CompanionFlank.beside(eyes, foe, BREADTH, half, post.side(), threatened());
            } else if (post.style().shy()) place = CompanionFlank.clear(place, foe);
        }
        double reach = delve != null ? delve.reach() : hall == null ? 12 : hall.lair != null ? 24 : 20;
        Vec middle = new Vec(center().getX(), place.y(), center().getZ()), radial = place.sub(middle);
        return radial.length() > reach ? middle.add(radial.unit().mul(reach)) : place;
    }

    /** The feet of a companion in its place in the fight by now, or null in the lobby: an attack ends there. */
    Vec post(Member member, int hero) {
        int index = heroes(member).indexOf(hero);
        if (battle == null || index < 0) return null;
        Walk walk = walks.get(companion(member, index));
        if (walk == null) return null;
        Vec place = place(member, index, companionTarget(member.player.getLocation(), index), walk);
        if (CompanionOrbit.flies(hero)) {
            Size size = member.size(hero, true);
            return place.add(new Vec(0, size.foot(), 0));
        }
        double ground = CompanionGround.at(world, place.x(), place.y(), place.z());
        return Double.isNaN(ground) ? place : new Vec(place.x(), afloat(place.x(), ground, place.z()), place.z());
    }

    /**
     * One frame of a companion that is not in an attack.
     *
     * @param place its place in the lobby ({@link #formation}), or null for one that flies
     * @param others {x, z, radius} of the other walkers of its player
     */
    private Location moveCompanion(
            Member member, ItemDisplay model, int index, int hero, double[] place, List<double[]> others) {
        Location owner = member.player.getLocation(), before = middle(model);
        Walk walk = walks.get(model);
        if (walk == null) return before;
        Entity enemy = member.fallen == null ? companionTarget(owner, index) : null;
        Location focus = enemy == null ? null : enemy.getLocation();
        CompanionFollow follow = member.follow;
        var forward = battle == null
                ? new org.bukkit.util.Vector(follow.forwardX(), 0, follow.forwardZ())
                : new org.bukkit.util.Vector(follow.stanceX(), 0, follow.stanceZ());
        boolean flying = CompanionOrbit.flies(hero);
        Size size = member.size(hero, battle != null);
        CompanionOrbit.Room room = member.room(hero, battle != null);
        Location destination = owner.clone();
        double high = 0;
        // Its player stands and it is nearly there, or stands already: it looks for a spot of its own and nobody
        // pushes it about.
        boolean settles = false;
        if (battle == null && !flying) {
            double beside = place[0] * follow.side();
            destination.setX(follow.tailX() - follow.headZ() * beside - follow.headX() * place[1]);
            destination.setZ(follow.tailZ() + follow.headX() * beside - follow.headZ() * place[1]);
            // They never stand in front of a keeper.
            double[] free = Colosseum.beside(
                    destination.getX() - x - .5, destination.getZ() - .5, CompanionWalk.CLEAR + room.wide());
            if (free != null) {
                destination.setX(free[0] + x + .5);
                destination.setZ(free[1] + .5);
            }
            double off = Math.hypot(destination.getX() - before.getX(), destination.getZ() - before.getZ());
            settles = follow.rests() && off < (walk.settled || walk.speed == 0 ? 7 : 3);
            walk.settled = settles && (walk.settled || walk.speed == 0);
            if (settles) {
                double wide = CompanionWalk.radius(size.width());
                var taken = new ArrayList<>(others);
                taken.add(new double[] {owner.getX(), owner.getZ(), CompanionWalk.CLEAR + room.wide() - wide});
                double[] spot = walk.settled
                        ? CompanionWalk.settle(
                                before.getX(), before.getZ(), destination.getX(), destination.getZ(), wide, taken)
                        : CompanionWalk.free(destination.getX(), destination.getZ(), wide, taken);
                destination.setX(spot[0]);
                destination.setZ(spot[1]);
            }
        } else {
            var spot = place(member, index, enemy, walk);
            destination.setX(spot.x());
            destination.setZ(spot.z());
            high = spot.y() - owner.getY();
        }
        // The models of walkers have their feet some way below their entity: that far it stands over the ground.
        double foot = size.foot();
        destination.add(0, flying ? high : -foot, 0);
        if (flying && !destination.getBlock().isPassable()) destination.setY(owner.getY() + 2.6);
        var heading = destination.toVector().subtract(before.toVector()).setY(0);
        double distance = heading.length(), step = CompanionFollow.step(distance, flying), legs = -1;
        float facing = Facing.wrap(before.getYaw() - 180);
        boolean marching = battle == null && !flying;
        Location here = before.clone();
        if (distance > 16
                || Math.abs(destination.getY() - before.getY()) > 5
                || flying && !before.getBlock().isPassable()) {
            here = destination;
            step = 0;
            walk.ghost = false;
        } else {
            int side = index % 2 == 0 ? 1 : -1;
            double clear = CompanionWalk.CLEAR + room.wide();
            if (marching) {
                boolean dreams = walk.speed == 0 && CompanionWalk.waits(distance) && walk.waited < walk.build.delay();
                walk.waited = dreams ? walk.waited + 1 : walk.speed == 0 && distance < .23 ? 0 : walk.waited;
                Location goal = dreams ? before : destination;
                var walked = CompanionWalk.step(
                        before.getX(),
                        before.getZ(),
                        facing,
                        goal.getX(),
                        goal.getZ(),
                        owner.getX(),
                        owner.getZ(),
                        follow.paceX(),
                        follow.paceZ(),
                        clear,
                        side,
                        walk.build,
                        walk.speed);
                step = walked.moved();
                legs = walked.legs();
                facing = walked.yaw();
                here.setX(walked.x());
                here.setZ(walked.z());
            } else if (step > 0) {
                // A bird in the lobby turns first as well, it does not fly backwards round its owner.
                if (focus == null && distance > .6)
                    step *= CompanionWalk.straight(facing, Facing.yaw(heading.getX(), heading.getZ()));
                // Walkers go round their owner; birds fly over their shoulders anyway.
                double[] way = flying
                        ? new double[] {heading.getX() / distance, heading.getZ() / distance}
                        : CompanionWalk.around(
                                before.getX(),
                                before.getZ(),
                                destination.getX(),
                                destination.getZ(),
                                owner.getX(),
                                owner.getZ(),
                                clear,
                                side);
                here.add(way[0] * step, 0, way[1] * step);
            }
            double[] push = step > 0 && !flying && !settles
                    ? CompanionWalk.apart(here.getX(), here.getZ(), CompanionWalk.radius(size.width()), others)
                    : null;
            if (push != null) here.add(push[0], 0, push[1]);
            if (push != null
                    && marching
                    && follow.rests()
                    && CompanionWalk.stuck(
                            before.getX(),
                            before.getZ(),
                            here.getX(),
                            here.getZ(),
                            destination.getX(),
                            destination.getZ(),
                            CompanionWalk.radius(size.width()),
                            others)) {
                here = before.clone();
                step = 0;
                legs = -1;
            }
            if (flying) {
                double dy = destination.getY() - before.getY();
                if (Math.abs(dy) > .01) here.setY(before.getY() + (Math.abs(dy) < .08 ? dy : dy * .55));
            } else if (tread(walk, before, here, destination, foot, owner.getY(), distance)) {
                // A wall stopped it.
                step = 0;
                legs = -1;
            }
        }
        walk.speed = step;
        // Face the target in combat. Do not swivel to face a tiny correction or a bird's idle drift.
        if (!marching) {
            boolean runs = !flying && step > 0 && distance > RUNS;
            var looking = focus != null && !runs
                    ? focus.toVector().subtract(here.toVector()).setY(0)
                    : distance > .6 ? heading : forward;
            if (looking.lengthSquared() > .01) {
                float desired = Facing.yaw(looking.getX(), looking.getZ());
                if (Math.abs(Facing.delta(facing, desired)) > 3)
                    facing = Facing.turn(facing, desired, focus == null ? CompanionWalk.TURN : Facing.COMPANION);
            }
        }
        here.setYaw(Facing.wrap(facing + 180));
        here.setPitch(0);
        if (!here.equals(before)) walk.stand(model, here);
        float turned = Facing.delta(before.getYaw(), here.getYaw());
        // A bird never hangs quite still.
        walk.still = member.settings.idle()
                && !open()
                && member.fallen == null
                && step < (flying ? .15 : 1e-6)
                && Math.abs(turned) < 2
                && follow.rests();
        gait(walk, here, legs < 0 ? step : legs, turned, battle == null ? owner.getYaw() : Float.NaN);
        return here;
    }

    /**
     * Puts the feet of a walker on the ground it steps on, and lets it slide along a wall instead of into it. One that a
     * wall holds up far from its player goes through it after two seconds, or one when it is left behind.
     *
     * @param here where it wants to go; changed to where it gets
     * @param goal its place
     * @return whether it has to stay where it is
     */
    private boolean tread(
            Walk walk, Location before, Location here, Location goal, double foot, double level, double distance) {
        double feet = before.getY() + foot, x = here.getX(), z = here.getZ();
        double ground = CompanionGround.along(world, before.getX(), before.getZ(), feet, x, z);
        if (Double.isNaN(CompanionGround.at(world, before.getX(), feet, before.getZ()))) walk.ghost = true;
        if (walk.ghost) {
            if (Double.isNaN(ground) || distance > 1.5) ground = level;
            else walk.ghost = false;
        }
        boolean held = false;
        if (Double.isNaN(ground)) {
            // Along the wall it goes as fast as it would have gone through it, up to where its place is.
            double pace = Math.hypot(x - before.getX(), z - before.getZ());
            double alongX = before.getX() + Math.clamp(goal.getX() - before.getX(), -pace, pace),
                    alongZ = before.getZ() + Math.clamp(goal.getZ() - before.getZ(), -pace, pace);
            double
                    openX =
                            Math.abs(alongX - before.getX()) > .05
                                    ? CompanionGround.along(
                                            world, before.getX(), before.getZ(), feet, alongX, before.getZ())
                                    : Double.NaN,
                    openZ =
                            Math.abs(alongZ - before.getZ()) > .05
                                    ? CompanionGround.along(
                                            world, before.getX(), before.getZ(), feet, before.getX(), alongZ)
                                    : Double.NaN;
            boolean first = Double.isNaN(openZ) || Math.abs(alongX - before.getX()) >= Math.abs(alongZ - before.getZ());
            if (!Double.isNaN(openX) && first) {
                here.setX(alongX);
                here.setZ(before.getZ());
                ground = openX;
            } else if (!Double.isNaN(openZ)) {
                here.setX(before.getX());
                here.setZ(alongZ);
                ground = openZ;
            } else {
                here.setX(before.getX());
                here.setZ(before.getZ());
                ground = CompanionGround.at(world, before.getX(), feet, before.getZ());
                held = true;
            }
            if (distance > 5) walk.stuck += distance > 8 ? 2 : 1;
            if (walk.stuck >= 8) walk.ghost = true;
        } else walk.stuck = 0;
        double rise = afloat(here.getX(), ground, here.getZ()) - feet;
        if (Math.abs(rise) > .001) here.setY(before.getY() + (Math.abs(rise) < 2.5 ? rise : rise * .6));
        return held;
    }

    /** The height of the ground there, or of what has flooded it. */
    private double afloat(double x, double ground, double z) {
        if (duel == null) return ground;
        Location middle = center();
        return Math.max(ground, middle.getY() + duel.surface(x - middle.getX(), z - middle.getZ()));
    }

    /** From how near an enemy companions run to it for a plain blow. */
    private static final double CHARGE = 14;

    private int volleys;

    /**
     * The one of a team that runs to the enemy for its plain blow this time, or -1: one after another, so that there is
     * always something to be seen of them and never a crowd in front of the player.
     */
    private int striker(List<Integer> team) {
        int[] close = java.util.stream.IntStream.range(0, team.size())
                .filter(i -> CompanionStyle.of(team.get(i)).strike().runs())
                .toArray();
        int turn = volleys % Math.max(2, close.length);
        return turn < close.length ? close[turn] : -1;
    }

    /** Begins the plain blow of a companion if it has one now: the blow, or null when it only fires a shot. */
    private CompanionAttack strike(Member member, ItemDisplay model, int index, int hero, Entity victim, int striker) {
        Strikes.Kind kind = CompanionStyle.of(hero).strike();
        Walk walk = walks.get(model);
        if (walk == null || member.casts.waits(hero)) return null;
        if (kind.runs()
                // The floor and the view belong to a boss that winds up its blow.
                ? index != striker
                        || threatened()
                        || walk.middle(model).distanceSquared(victim.getLocation()) > CHARGE * CHARGE
                // Whoever is on its way to its place does not stop for a throw.
                : walk.speed > .1) return null;
        Fray.Focus enemy = fray.focus(victim);
        if (enemy == null) return null;
        boolean other = (volleys / 2 + index) % 2 == 1;
        var strike = CompanionAttack.plain(this, member, model, walk, hero, Strikes.of(kind, other), enemy);
        attacks.put(model, strike);
        return strike;
    }

    private void companionVolley() {
        int modelIndex = 0;
        volleys++;
        for (Member member : party) {
            List<Integer> team = heroes(member);
            int striker = striker(team);
            for (int i = 0; i < team.size(); i++) {
                ItemDisplay model = models.get(modelIndex++);
                boolean performing = attacks.containsKey(model);
                Location from = middle(model);
                if (member.fallen != null || battle.enemy <= 0) continue;
                Entity victim = companionTarget(member.player.getLocation(), i);
                if (victim == null) continue;
                Location to = victim.getLocation().add(0, pack == null ? victim.getHeight() * .6 : 1, 0);
                if (from.distanceSquared(to) > 20 * 20) continue;
                int id = team.get(i);
                int damage = member.bites.add(
                        Battle.companionDamage(member.roster, id, !battle.boss() && !battle.mini()),
                        member.satchel.companions());
                CompanionAttack strike = performing ? null : strike(member, model, i, id, victim, striker);
                if (strike != null) {
                    fray.heroStrike(member, id, i, strike, damage);
                    continue;
                }
                if (!performing) {
                    // A companion faces the enemy it strikes, whatever it was looking at a moment ago.
                    float aim = Facing.yaw(to.getX() - from.getX(), to.getZ() - from.getZ()) + 180;
                    model.setRotation(aim, 0);
                    Walk walk = walks.get(model);
                    if (walk != null) for (ItemDisplay leg : walk.legs) leg.setRotation(aim, 0);
                }
                int before = battle.enemy;
                battle.enemy -= damage;
                if (pack != null) target = pack.resolve(victim, 0);
                fray.heroHit(
                        member, id, i, victim, performing ? null : from, to, Math.min(before, before - battle.enemy));
                if (performing) continue;
                heroPose(model, member.roster.stars[id], true);
                casting.add(model);
            }
        }
    }

    /**
     * A hero's size by its stars; while casting it puffs up and leans at its target. The model faces -z, as an item
     * display draws its item turned half a circle.
     */
    void heroPose(ItemDisplay model, int stars, boolean cast) {
        Walk walk = walks.get(model);
        float size = walk != null ? walk.size : 1.3f + 0.18f * stars;
        boolean whole = walk != null && walk.whole();
        org.joml.Matrix4f base = cast
                ? new org.joml.Matrix4f()
                        .translate(0, .1f, whole ? -.35f : -.3f)
                        .scale(size * (whole ? 1.08f : 1.2f))
                : new org.joml.Matrix4f().scale(size);
        if (walk == null) {
            model.setInterpolationDelay(0);
            model.setInterpolationDuration(cast ? 2 : 4);
            model.setTransformationMatrix(base);
            return;
        }
        if (cast) walk.roam(model);
        walk.base = base;
        // With a full skeleton its own moves take this over in a moment (animate).
        if (!whole) walk.show(model, cast ? 2 : 4);
    }

    /**
     * What the legs, the body and the head of a companion are to do until the next frame.
     *
     * @param legs how far its legs go in this frame
     * @param turned degrees it turned to the right in it
     * @param looks where its player looks, or NaN when it is not to look the same way
     */
    private static void gait(Walk walk, Location at, double legs, float turned, float looks) {
        walk.goal = walk.whole()
                ? CompanionFollow.stride(legs)
                : legs > 5 ? 0 : (float) Math.clamp((legs - .03) / .25, 0, 1);
        walk.pace = walk.goal == 0 ? 0 : legs / 5;
        walk.leaning = (float) Math.clamp(turned / 45 * Math.min(1, legs) * .16, -.16, .16);
        float glance = 0;
        if (!Float.isNaN(looks) && walk.goal == 0) {
            float off = Facing.delta(at.getYaw() - 180, looks);
            if (Math.abs(off) < 100) glance = Math.clamp(off, -GLANCE, GLANCE);
        }
        if (glance == 0 || Math.abs(glance - walk.glancing) > 8) walk.glancing = glance;
    }

    /** How far the head of a companion that stands turns after its player's eyes, in degrees. */
    private static final float GLANCE = 38;

    private boolean shadeHint;

    private void summonShades(Location origin, boolean rage) {
        int count = Shades.wave(sequence, rage, show.shades.alive().size());
        if (count == 0) return;
        show.summon(count, origin, frame);
        for (Member m : party) {
            m.player.addPotionEffect(new org.bukkit.potion.PotionEffect(
                    org.bukkit.potion.PotionEffectType.DARKNESS, 70, 0, false, false, false));
            if (!shadeHint) m.tell("<dark_purple>Sługi cienia wychodzą z mroku • zetnij je bronią, zanim cię dopadną!");
        }
        shadeHint = true;
    }

    private void prowl(Location origin) {
        List<double[]> prey = new ArrayList<>();
        for (Member m : party) {
            Location pos = m.player.getLocation();
            prey.add(
                    m.fallen != null || frame <= m.chain.evade
                            ? null
                            : new double[] {pos.getX() - origin.getX(), pos.getZ() - origin.getZ()});
        }
        for (int index : show.prowl(prey, frame)) {
            Member m = party.get(index);
            m.damage(battle, Shades.BITE, frame, party.size());
            m.player.playHurtAnimation(0);
        }
    }

    /** Ticks in the ears of everybody who still stands in the red, higher and higher as the blow comes. */
    private void alarm(Location origin) {
        float pitch = 1 + .9f * tempo.windup(warnedAt, frame);
        for (Member m : party) {
            Location at = m.player.getLocation();
            if (m.fallen == null && struck.covers(at.getX() - origin.getX(), at.getZ() - origin.getZ()))
                m.player.playSound(m.player, Sound.BLOCK_NOTE_BLOCK_HAT, .9f, pitch);
        }
    }

    private void bossAttack() {
        if (duel != null) {
            duel.frame();
            return;
        }
        if ((!battle.mini() && bossModel == null) || battle.enemy <= 0) return;
        Location origin = center();
        boolean shadow = battle.boss() && battle.zone == 9;
        boolean rage = battle.awakened;
        if (battle.freeze > 0) {
            impactFrame++;
            nextWarning++;
            warnedAt++;
            world.spawnParticle(Particle.SNOWFLAKE, target.getLocation().add(0, 2, 0), 18, 1, 1, 1, .02);
            return;
        }
        prowl(origin);
        bossModel.expose(countering());
        if (warning == null) {
            Member focus = party.get((frame / 3) % party.size());
            if (focus.fallen != null) focus = party.get(1 - party.indexOf(focus));
            Location pos = focus.player.getLocation();
            pursue(origin, pos);
            if (frame < nextWarning) {
                bossModel.pose(aim, 0, 0);
                return;
            }
            int move = rage ? Hazard.secondMove(sequence++) : Hazard.attack(battle.wave, sequence++);
            if (move == Hazard.SIGNATURE) bossModel.echoes(origin);
            bossModel.prepare(move);
            if (shadow) {
                double angle = sequence * Math.PI / 2;
                Location next = origin.clone().add(4 * Math.sin(angle), 0, -4 * Math.cos(angle));
                Location previous = target.getLocation();
                if (target.teleport(next)) {
                    bossModel.warp(next);
                    world.spawnParticle(Particle.REVERSE_PORTAL, previous.add(0, 2, 0), 55, .65, 1, .65, .1);
                    world.spawnParticle(Particle.PORTAL, next, 65, .45, 1, .45, .2);
                    world.playSound(next, Sound.ENTITY_ENDERMAN_TELEPORT, 1, 1.4f);
                }
            }
            Location caster = target.getLocation();
            warning = new Hazard(
                    battle.zone,
                    pos.getX() - origin.getX(),
                    pos.getZ() - origin.getZ(),
                    rage,
                    move,
                    caster.getX() - origin.getX(),
                    caster.getZ() - origin.getZ());
            aim = (float) Math.atan2(pos.getX() - caster.getX(), pos.getZ() - caster.getZ());
            tempo = Tempo.of(move, rage, shadow);
            warnedAt = frame;
            impactFrame = tempo.impact(frame);
            bossModel.announce(impactFrame - frame);
            world.playSound(origin, Sound.BLOCK_NOTE_BLOCK_BASS, 1, .65f + .2f * (move % 3));
            struck = DangerShape.of(warning, impactFrame - frame);
            show.begin(warning, struck, origin, caster, frame, impactFrame);
            if (shadow) summonShades(origin, rage);
        }
        if (warning != null) {
            boolean impact = frame >= impactFrame;
            if (impact) show.impact(frame);
            else show.windup(frame, impactFrame);
            // Half a second before the hit a bright tick says "now": the last moment to step out.
            if (impactFrame - frame == 2) world.playSound(origin, Sound.BLOCK_NOTE_BLOCK_BELL, 1.2f, 1.6f);
            if (!impact) alarm(origin);
            // The floor marks announce the attack; particles only add sparkle during the windup.
            for (int x = -Staging.REACH; x <= Staging.REACH; x++)
                for (int z = -Staging.REACH; z <= Staging.REACH; z++) {
                    if (!Staging.inside(x, z) || !impact && (x + z + frame) % 3 != 0 || !warning.hits(x, z)) continue;
                    Location point = origin.clone().add(x, .15, z);
                    world.spawnParticle(
                            bossModel == null ? Particle.FLAME : bossModel.element(),
                            point,
                            impact ? 5 : 1,
                            .08,
                            impact ? .6 : .02,
                            .08,
                            impact ? .1 : 0);
                }
            if (impact) {
                boolean avoided = true;
                for (Member m : party) {
                    Location pos = m.player.getLocation();
                    if (m.fallen != null) continue;
                    if (frame <= m.chain.evade) {
                        if (m.chain.perfect == frame) flawless(m);
                        continue;
                    }
                    if (struck.covers(pos.getX() - origin.getX(), pos.getZ() - origin.getZ())) {
                        avoided = false;
                        m.damage(battle, battle.mini() ? 8 + battle.wave : 20, frame, party.size());
                        m.player.playHurtAnimation(0);
                    }
                }
                if (avoided) {
                    counterUntil = frame + 8;
                    for (Member m : party) m.player.playSound(m.player, Sound.BLOCK_BELL_RESONATE, .8f, 1.6f);
                }
                bossModel.clearEchoes();
                bossModel.recover(tempo.recover());
                world.playSound(
                        origin,
                        switch (battle.zone) {
                            case 0 -> Sound.ENTITY_GENERIC_EXPLODE;
                            case 1 -> Sound.BLOCK_BEACON_DEACTIVATE;
                            case 3 -> Sound.ENTITY_GENERIC_SPLASH;
                            case 4 -> Sound.BLOCK_SLIME_BLOCK_BREAK;
                            case 5 -> Sound.ENTITY_GENERIC_EXPLODE;
                            case 6 -> Sound.ENTITY_PLAYER_ATTACK_SWEEP;
                            case 7 -> Sound.BLOCK_AMETHYST_BLOCK_CHIME;
                            case 8 -> Sound.ENTITY_LIGHTNING_BOLT_THUNDER;
                            case 9 -> Sound.ENTITY_ENDERMAN_TELEPORT;
                            default -> Sound.BLOCK_GLASS_BREAK;
                        },
                        1.5f,
                        .7f);
                warning = null;
                nextWarning = tempo.next(frame);
            }
        }
        if (bossModel != null) bossModel.pose(aim, warning == null ? 0 : tempo.windup(warnedAt, frame), 0);
    }

    /** Somebody rolled under a blow at the last moment. */
    void flawless(Member m) {
        m.chain.charge(25);
        if (m.aegis) battle.shield = Math.min(35, battle.shield + 12);
        m.fighter.energize(40);
        m.player.playSound(m.player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1, 1.8f);
        m.tell("<aqua>Perfekcyjny unik!"
                + (Perk.ULTIMATE.open(m.weaponLevel()) ? " +25% ultimate •" : "")
                + (Perk.SKILL1.open(m.weaponLevel()) ? " +40 energii" : ""));
    }

    private final Retreat retreat = new Retreat();

    /** The star in a fight: asks whether to break it off and, when everybody agrees, takes the party to the plaza. */
    void retreat(Member m) {
        // The boss is beaten and the way back is about to begin by itself.
        if (battle == null || victoryFrames > 0) return;
        if (revival != null) {
            ask(m);
            return;
        }
        var all = party.stream().map(member -> member.player.getUniqueId()).toList();
        switch (retreat.use(m.player.getUniqueId(), m.player.isSneaking(), all, fray.now)) {
            case ASKED -> {
                // The button may be held: one question is enough.
                if (fray.now < m.askedUntil) return;
                m.askedUntil = fray.now + 40;
                m.tell("<gold>Przerwać i wrócić na plac? <white>Shift + PPM z gwiazdką potwierdza."
                        + " <gray>To, co już zdobyte, zostaje, nagroda za ukończenie przepada.");
                LegendsHud.notice(m.player, text("<gold>Shift + PPM • przerwij wyprawę"), 40);
                m.player.playSound(m.player, Sound.UI_BUTTON_CLICK, .5f, 1.2f);
            }
            case WAITING -> {
                m.tell("<yellow>Czekamy na zgodę partnera.");
                for (Member partner : party)
                    if (partner != m) {
                        partner.tell("<gold>" + m.player.getName() + " chce przerwać wyprawę. <white>Zgadzasz się?"
                                + " Weź gwiazdkę (slot 7) i kliknij Shift + PPM. <gray>Inaczej gracie dalej.");
                        partner.player.playSound(partner.player, Sound.BLOCK_NOTE_BLOCK_PLING, .7f, 1);
                    }
            }
            case LEAVE -> {
                party.forEach(Member::save);
                finish("<yellow>Wyprawa przerwana");
            }
        }
    }

    void cast(Member m) {
        if (revival != null) ask(m);
        if (m.fallen != null) return;
        int slot = m.player.getInventory().getHeldItemSlot();
        if (!open() && !(slot == 0 && resting()) || shifting()) return;
        if (slot == 0) {
            fray.press(m, m.player.isSneaking() ? Slot.SKILL2 : Slot.SKILL1);
            return;
        }
        slot--;
        if (slot >= heroes(m).size() || frame < m.ready[slot]) return;
        if (!free(m, companion(m, slot))) return;
        int hero = m.roster.team.get(slot);
        m.player.getInventory().setHeldItemSlot(0);
        // The thunder that stops an attack of the boss cannot wait until that attack is over.
        if (warning != null && breaks(hero)) launch(m, hero);
        else if (m.casts.order(hero, fray.now, pace(m)) || held(m, hero)) {
            m.player.playSound(m.player, Sound.UI_BUTTON_CLICK, .5f, 1.6f);
            m.tell("<gray>W kolejce • <white>" + Technique.of(hero).name());
        }
    }

    /** Whether the ability of this companion stops the attack a boss is about to make. */
    private static boolean breaks(int hero) {
        return Ultimate.of(hero) == null && hero % Roster.GROUP == 9;
    }

    /** The companion uses its ability now. */
    private void launch(Member m, int hero) {
        int slot = heroes(m).indexOf(hero);
        if (slot < 0) return;
        ItemDisplay model = companion(m, slot);
        if (!free(m, model)) return;
        // The classic companions whose ability changes more than the fight's numbers; no ultimate one does.
        int id = Ultimate.of(hero) != null ? -1 : hero % Roster.GROUP;
        if (CastQueue.commands(hero))
            for (Member ally : party) for (int i = 0; i < ally.ready.length; i++) ally.ready[i] -= CastQueue.COMMAND;
        if (breaks(hero) && warning != null) {
            show.cancel();
            warning = null;
            bossModel.calm();
            nextWarning = frame + 12;
        }
        if (Tutorial.active(m)) m.tutorial.called();
        var pair = m.link.trigger(hero, frame);
        int bond = 100 + 5 * m.bond;
        double more = m.satchel.companions();
        int strike = m.bites.add(m.roster.basePower(hero) * bond / 100, more);
        int damage = battle.prepareCast(hero, m.bites.add(m.roster.power(hero) * bond / 100, more), strike);
        startAttack(m, model, hero, battle.drawn, Math.max(strike, damage));
        int before = battle.enemy;
        Affinity.enhance(battle, m.roster, hero, m.chain, pair);
        battle.enemy = before - m.bites.add(before - battle.enemy, more);
        battle.atThreshold();
        m.tell("<aqua>" + Technique.of(hero).name() + " • "
                + (battle.outcome != null ? battle.outcome : Roster.SKILLS[hero]));
        int length =
                CombatData.acts().of(hero, m.roster.stars[hero], battle.drawn).end();
        int waited = m.casts.begun(hero, fray.now, length);
        m.ready[slot] = frame + Affinity.cooldown(m.roster, hero) - waited;
        m.player.playSound(m.player, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1, 1);
        if (pair != null) {
            if (m.resonance) m.fighter.energize(40);
            m.tell("<gold>✦ " + pair.name);
            Location at = target.getLocation();
            world.playSound(at, Sound.BLOCK_BEACON_POWER_SELECT, 1, 1.35f);
            Particle spark = switch (pair) {
                case TORNADO -> Particle.FLAME;
                case CHAIN -> Particle.ELECTRIC_SPARK;
                case ECLIPSE -> Particle.SNOWFLAKE;
            };
            for (int n = 0; n < 40; n += 2) {
                double angle = n * .48, radius = pair == Affinity.Pair.TORNADO ? .6 + n * .065 : 2;
                world.spawnParticle(
                        spark,
                        at.clone().add(radius * Math.cos(angle), n * .08, radius * Math.sin(angle)),
                        2,
                        .06,
                        .06,
                        .06,
                        .01);
            }
        }
        if (pack != null)
            target = pack.resolve(null, pair == Affinity.Pair.TORNADO || pair == Affinity.Pair.CHAIN ? 6 : 0);
    }

    /** Ticks until the ability this companion was called for begins, or 0 when none waits. */
    int waiting(Member m, int hero) {
        int left = m.casts.left(hero, fray.now, pace(m));
        if (!m.casts.waits(hero) || !held(m, hero)) return left;
        return Math.max(left, untilBlow());
    }

    private CastQueue.Pace pace(Member m) {
        return CastQueue.pace(m.roster, rosters());
    }

    private List<Roster> rosters() {
        return party.stream().map(m -> m.roster).toList();
    }

    private void nextFloor() {
        int hp = battle.health;
        boolean used = battle.rescueUsed;
        Challenge mode = battle.mode;
        clear();
        floor++;
        battle = new Battle(mode.level(floor), party.size(), mode, floor);
        battle.rescueUsed = used;
        battle.wear(armor());
        battle.health = Math.min(battle.vigor, hp + FLOOR_HEAL + battle.mend);
        started = frame;
        for (Member m : party) {
            m.stand();
            m.tell("<gold>" + mode.title + " • " + floor);
            m.player.setPlayerTime(Wilds.time(battle.zone), false);
        }
        String label = "<gold>" + mode.title + " • " + (mode == Challenge.TOWER ? "piętro " : "boss ") + floor;
        if (!arrive(label, spawn(), this::enemy)) {
            finish("<red>Błąd przejścia");
            return;
        }
        refresh();
        loadNext();
    }

    // ------------------------------------------------------------------------------- a fallen party

    /** The party is down: it may rise for mcoins where they are taken and somebody has enough, else the run is over. */
    private void fall(String end) {
        if (!Revival.sold(battle.mode, battle.lesson())) {
            finish(end);
            return;
        }
        if (party.stream().noneMatch(Expedition::affords)) {
            List<Member> poor = List.copyOf(party);
            finish(end);
            for (Member m : poor) {
                int price = Alchemy.price(m, Ware.REVIVAL, Money.MCOINS);
                if (price > 0 && Alchemy.purse(m, Money.MCOINS) >= 0)
                    m.tell("<gray>Odrodzenie w lochu kosztuje dziś <gold>" + Alchemy.mcoins(price)
                            + "<gray>. Za darmo wstaniesz z <white>Piórem feniksa<gray> z ogniska.");
            }
            return;
        }
        // What still flies must not hit anybody, and nothing the party did goes on behind the window.
        fray.clear();
        revival = new Revival(end);
        world.playSound(center(), Sound.BLOCK_BEACON_DEACTIVATE, 1, .6f);
        for (Member m : party) {
            if (m.fallen == null) m.fallen = m.player.getLocation();
            m.player.showTitle(Title.title(text("<red>Drużyna padła"), text("<gray>Walka stoi w miejscu")));
            ask(m);
        }
    }

    private static boolean affords(Member m) {
        int price = Alchemy.price(m, Ware.REVIVAL, Money.MCOINS);
        return price > 0 && Alchemy.purse(m, Money.MCOINS) >= price;
    }

    /** Opens the window of the fallen party, also for somebody who has closed it. */
    private void ask(Member m) {
        if (!(Screens.open(m) instanceof RevivalScreen))
            new RevivalScreen(LegendyPlugin.menus(), m, this, revival).open();
    }

    /** Whether the party has not decided yet. */
    boolean waits(Revival asked) {
        return asked != null && revival == asked;
    }

    /** One frame of the decision. */
    private void decide() {
        for (Member m : party) {
            Location at = m.player.getLocation();
            if (Math.hypot(at.getX() - m.fallen.getX(), at.getZ() - m.fallen.getZ()) < .3) continue;
            at.set(m.fallen.getX(), at.getY(), m.fallen.getZ());
            m.player.teleport(at);
        }
        if (revival.step()) {
            finish(revival.end);
            return;
        }
        if (!revival.tick()) return;
        for (Member m : party)
            if (Screens.open(m) instanceof RevivalScreen screen) screen.second();
            else
                LegendsHud.notice(
                        m.player,
                        text((revival.left(m.player.getUniqueId())
                                        ? "<gray>Partner jeszcze decyduje"
                                        : "<gold>PPM • odrodzenie")
                                + " <gray>• " + revival.seconds() + " s"),
                        25);
    }

    /** Somebody does not want to rise; the run is over when nobody does. */
    void giveUp(Member m) {
        if (revival == null) return;
        if (revival.leave(
                m.player.getUniqueId(),
                party.stream().map(member -> member.player.getUniqueId()).toList())) {
            finish(revival.end);
            return;
        }
        m.player.closeInventory();
        m.tell("<yellow>Czekamy na decyzję partnera. <gray>PPM otwiera okno jeszcze raz.");
    }

    /** Somebody pays exactly {@code price} and the whole party rises. False when nothing was bought. */
    boolean revive(Member m, int price) {
        if (revival == null || !Alchemy.buy(m, Ware.REVIVAL, Money.MCOINS, price)) return false;
        forgetRevival();
        battle.rise();
        for (Member ally : party) {
            ally.stand();
            ally.chain.evade = frame + 4 * Revival.CALM;
            if (ally != m)
                ally.player.sendMessage(LegendStyle.text(
                        "<gold><nick> <green>odradza drużynę!", Placeholder.unparsed("nick", m.player.getName())));
        }
        risen("<gold>Odrodzenie", "Pełne życie • walcz dalej");
        return true;
    }

    /** The party has decided or goes away: the fight may go on, and nobody can pay any more. */
    private void forgetRevival() {
        if (revival == null) return;
        revival = null;
        for (Member m : party) if (Screens.open(m) instanceof RevivalScreen) m.player.closeInventory();
    }

    /** Everybody sees and hears that the party is on its feet again. */
    private void risen(String title, String line) {
        for (Member m : party) {
            m.player.playEffect(EntityEffect.PROTECTED_FROM_DEATH);
            m.player.showTitle(Title.title(text(title), text("<green>" + line)));
            world.spawnParticle(
                    Particle.TOTEM_OF_UNDYING, m.player.getLocation().add(0, 1, 0), 60, .5, .8, .5, .4);
        }
    }

    private boolean rescue() {
        if (party.size() != 2 || battle == null) return false;
        for (Member m : party) {
            if (m.fallen == null) continue;
            Member partner = party.get(1 - party.indexOf(m));
            if (frame >= m.downUntil || battle.health <= 0) {
                fall("<red>Drużyna poległa");
                return true;
            }
            if (m.player.getLocation().distanceSquared(m.fallen) > .09) m.player.teleport(m.fallen);
            boolean helping =
                    partner.player.isSneaking() && partner.player.getLocation().distanceSquared(m.fallen) <= 9;
            m.rescue = helping ? m.rescue + 1 : 0;
            if (m.rescue >= 12) {
                m.stand();
                battle.heal(25);
                for (Member ally : party) {
                    ally.chain.evade = frame + 5;
                    ally.tell("<green>Ratunek udany! +25 ❤");
                }
                return false;
            }
            world.spawnParticle(Particle.HEART, m.fallen.clone().add(0, 2, 0), 1);
            if (frame % 2 == 0)
                LegendsHud.notice(
                        partner.player,
                        text("<gold>Przytrzymaj Shift do 3 bloków • " + m.rescue + "/12 • "
                                + ((m.downUntil - frame + 3) / 4) + " s"),
                        12);
            if (gate > 0) {
                gate++;
                return true;
            }
        }
        return false;
    }

    /** Pays what the party picked up from the floor and what a caught treasurer still had on him. */
    private void spoils(boolean won) {
        List<Location> hands = party.stream()
                .filter(m -> m.fallen == null)
                .map(m -> m.player.getLocation())
                .toList();
        int found = pack.loot.step(hands, frame, won);
        for (Member m : party) {
            if (found > 0) LegendsHud.whisper(m.player, "<gold>Mieszek skarbnika • +" + m.earn(found) + " ◆", 25);
            if (pack.treasure > 0) m.tell("<gold>Skarbnik • +" + m.earn(pack.treasure) + " ◆");
        }
        pack.treasure = 0;
    }

    void step() {
        if (revival != null) {
            decide();
            return;
        }
        frame++;
        if (graveyard != null && !graveyard.fade(frame)) graveyard = null;
        crowd();
        show.fade(frame);
        transientDisplays.entrySet().removeIf(entry -> {
            var label = entry.getKey();
            if (frame >= entry.getValue()) {
                label.remove();
                return true;
            }
            label.teleport(label.getLocation().add(0, .27, 0));
            return false;
        });
        for (Member m : List.copyOf(party)) if (m.tutorial != null) m.tutorial.step();
        if (battle != null)
            for (Member m : party)
                if (frame <= m.chain.evade)
                    world.spawnParticle(Particle.CLOUD, m.player.getLocation(), 6, .2, .3, .2, .01);
        if (battle != null && battle.rose) {
            battle.rose = false;
            risen("<gold>Pióro feniksa", "Wstajesz z " + Battle.FEATHER + " ❤");
        }
        if (arrival != null) {
            Arrival now = arrival;
            // What begins there may already take the party somewhere else.
            if (now.step() && arrival == now) arrival = null;
            // The server forgets whom it hid while the map loads, and the screen fades before the companions walk on.
            walks.forEach((model, walk) -> conceal(walk.owner, model, walk, attacks.get(model)));
            return;
        }
        theatre.step();
        if (theatre.telling()) {
            escort();
            theatre.veil();
            return;
        }
        if (victoryFrames > 0) {
            if (duel != null) duel.frame();
            else bossModel.pose(aim, 0, 1 - victoryFrames / 7f);
            // A giant takes as long to fall as he needs.
            if (duel != null && victoryFrames == 1 && !duel.over()) return;
            if (--victoryFrames == 0) {
                if (battle.mode.continues(floor)) floorWon();
                else finish("<gold>Zwycięstwo!");
            }
            return;
        }
        if (breach != null) breach.step(frame);
        if (rescue()) return;
        if (gate > 0) {
            transition();
            return;
        }
        escort();
        if (battle != null) plaza.clear();
        else {
            plaza.step(this);
            for (Member m : party) lesson(m);
            for (Member m : party)
                if (m.practice > 0) {
                    if (frame >= m.practice) {
                        m.tell("<gold>" + m.weapon().name() + " • " + m.score + " obrażeń • " + m.score / 10.0
                                + " DPS");
                        m.practice = 0;
                    } else
                        m.player.sendActionBar(text(
                                "<gold>Trening • " + m.score + " obrażeń • " + ((m.practice - frame + 3) / 4) + " s"));
                }
        }
        if (phaseStep()) return;
        if (pack != null) {
            pack.fade(frame);
            target = pack.resolve(null, 0);
            if (target != null || pack.pending()) {
                pack.step(party, frame);
                target = pack.resolve(null, 0);
            }
            spoils(pack.won());
        } else if (battle != null) bossAttack();
        if (frame % 4 != 0) return;
        if (battle == null) {
            for (Member m : party) {
                if (m.practice > 0 || m.tutorial != null && m.tutorial.pointing()) continue;
                if (plaza.hatchery.staged(m)) {
                    m.player.sendActionBar(text(plaza.hatchery.stage(m).hint()));
                    continue;
                }
                if (theatre.staged(m)) continue;
                if (plaza.hatchery.rainbow.busy(m)) {
                    m.player.sendActionBar(text(plaza.hatchery.rainbow.hint()));
                    continue;
                }
                int egg = plaza.hatchery.looked(m);
                String label = egg < 0
                        ? "Północ • Wylęgarnia z jajami"
                        : Atlas.egg(egg) + " • " + Atlas.cost(egg) + " ◆ • PPM pokaż zawartość";
                int station = Plaza.near(m, this);
                if (station >= 0) label = Plaza.NAMES[station] + " • PPM na opiekunie lub Shift+PPM na slocie 1";
                else if (egg < 0) label = "7 • menu Legend   8 • sklep";
                m.player.sendActionBar(text("<light_purple>◆ " + m.roster.gems + "   <white>" + label));
            }
            return;
        }
        if (pack == null) {
            // While the map still loads, what stands there counts as invalid; a duel waits for it and does not begin
            // anew.
            if (duel == null ? !target.isValid() : target.isDead()) enemy();
            if (duel == null) {
                target.setFireTicks(0);
                world.spawnParticle(Particle.CRIT, target.getLocation().add(0, 1, 0), 12, 0.4, 0.4, 0.4, 0.1);
            }
        }
        boolean mini = battle.mini();
        Battle.Result result = battle.tick(
                rosters(),
                !battle.boss() && !mini,
                pack != null || party.stream().allMatch(m -> frame <= m.chain.evade),
                this::companionVolley);
        if (battle.lesson() && battle.knockouts > 0) {
            battle.knockouts = 0;
            for (Member m : party) {
                m.tell("<green>W samouczku nie da się przegrać <gray>• życie wraca do pełna. Omijaj czerwone pola.");
                LegendsHud.whisper(m.player, "<green>Życie wraca do pełna", 40);
            }
        }
        if (practising()) {
            if (battle.knockouts > 0) {
                battle.knockouts = 0;
                party.forEach(
                        m -> m.tell("<red>Padłeś <gray>• na arenie testowej życie wraca do " + battle.vigor + " ❤"));
            }
            if (pack != null && pack.guarded() && pack.units.isEmpty() && !pack.pending()) {
                siegeOver();
                return;
            }
            if (pack == null && battle.enemy <= 0) {
                // He takes his time to fall.
                if (duel != null && !duel.over()) return;
                restArena();
                party.forEach(m -> m.tell("<gold>Pokonany • arena znów jest pusta"));
                return;
            }
        }
        if (result == Battle.Result.CLEAR || result == Battle.Result.WIN) {
            // The last blow may have been a companion's, a moment ago.
            if (pack != null) spoils(true);
            for (Member m : party) {
                if (pack != null && pack.crystal() > 0) {
                    int reward = Siege.reward(battle.zone, Roster.prize(battle.level, false));
                    m.tell("<aqua>Kryształ obroniony • zostało " + pack.crystal() + "% • +" + m.earn(reward) + " ◆");
                }
                // The battle has given the prize itself already.
                int prize =
                        Roster.prize(battle.level, result == Battle.Result.WIN) + (mini ? 12 * (battle.level + 1) : 0);
                int extra = m.satchel.extra(prize);
                m.roster.gems += extra;
                m.save();
                m.tell("<aqua>+" + (prize + extra) + " ◆" + (extra > 0 ? " <gray>(z miksturą)" : "") + "   <green>+"
                        + (result == Battle.Result.WIN ? 6 : mini ? 4 : 2) + " PD dla drużyny");
            }
            if (result == Battle.Result.WIN) {
                // The tutorial pays its own reward at the end. This dungeon in full can still be won for the first
                // time.
                if (battle.lesson()) party.stream().filter(Tutorial::active).forEach(m -> m.tutorial.won());
                else
                    for (Member m : party) {
                        m.tell("<gold>Ocena "
                                + Route.grade(frame - started - (delve != null ? Delve.PAR : 0), battle.taken) + " • "
                                + ((frame - started) / 4) + " s • strata " + battle.taken + " ❤");
                        if (battle.mode == Challenge.NORMAL) {
                            // A level beaten for the first time has no record yet: account XP, like progress in every
                            // game.
                            if (Plaza.get(m, "time_" + battle.level) == 0) accountXp(m, AccountXp.LEGENDY_NEW_LEVEL);
                            Plaza.victory(m, battle.level, frame - started);
                        }
                        fray.reward(m, battle.level);
                        if (battle.mode == Challenge.NORMAL || battle.mode == Challenge.NIGHTMARE)
                            armor(m, battle.level);
                        if (battle.mode == Challenge.TOWER)
                            Plaza.set(m, "tower", Math.max(floor, Plaza.get(m, "tower")));
                        Shells.won(m, battle.mode, battle.level, floor);
                        m.page = m.roster.unlocked / 5;
                        m.tell("<gold>Dostępne wyprawy do poziomu " + (m.roster.unlocked + 1) + " • Jajka 1–"
                                + (m.roster.unlocked * 2 + 2));
                    }
                try {
                    if (!battle.lesson()) guilds.reward(party, battle.mode, battle.level, raidDay);
                } catch (java.io.UncheckedIOException ex) {
                    org.bukkit.Bukkit.getLogger()
                            .log(java.util.logging.Level.SEVERE, "Could not save guild rewards", ex);
                    party.forEach(m -> m.tell("<red>Błąd zapisu punktów gildii. Zgłoś to administracji."));
                }
                if (bossModel != null) bossModel.clearEchoes();
                show.clear();
                if (gauge != null) gauge.setProgress(0);
                // A giant needs longer to fall.
                victoryFrames = duel != null ? 14 : 6;
                world.playSound(center(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1, 1);
                return;
            }
            party.forEach(m -> m.look.stir(ArmorStat.MEND));
            openGate();
            return;
        }
        if (pack != null) target = pack.resolve(null, 0);
        if (result == Battle.Result.LOSS) {
            fall("<red>Porażka");
            return;
        }
        if (warning != null || frame < counterUntil) return;

        for (Member m : party) {
            if (m.player.hasResourcePack()) continue;
            Entity selected = pack == null ? null : pack.aim(m.player.getEyeLocation(), 12, .92);
            Pack.Unit seen = pack == null || selected == null
                    ? null
                    : pack.units.stream()
                            .filter(u -> u.model == selected)
                            .findFirst()
                            .orElse(null);
            String targetName = pack == null
                    ? battle.name()
                    : seen != null
                            ? seen.name()
                            : (delve != null || pack.guarded() ? pack.progress() : "Sala " + battle.wave) + " • "
                                    + pack.units.size() + " wrogów";
            m.player.sendActionBar(text("<gold>" + targetName + " <red>"
                    + (seen != null ? seen.hp + "/" + seen.max : battle.enemy) + " ❤   <aqua>×"
                    + m.fighter.streak(fray.now) + "  Q " + remaining(m.chain.dash)
                    + "  <green>HP " + battle.health + "/" + battle.vigor));
        }
    }

    /** {x, z, radius} of the walkers a companion keeps off: those of its player, in a fight those of the whole party. */
    private List<double[]> walkers(Member owner, ItemDisplay self) {
        List<double[]> others = new ArrayList<>();
        int n = 0;
        for (Member m : party)
            for (int hero : heroes(m)) {
                ItemDisplay model = models.get(n++);
                if (model == self || CompanionOrbit.flies(hero) || battle == null && m != owner) continue;
                Location at = model.getLocation();
                double wide = m.size(hero, battle != null).width();
                others.add(new double[] {at.getX(), at.getZ(), CompanionWalk.radius(wide)});
            }
        return others;
    }

    /** Keeps players inside the playable area and their companions beside them. */
    private void escort() {
        int n = 0;
        for (Member m : party) {
            // Whoever watches a tale is not here; their companions wait.
            if (theatre.staged(m)) {
                n += heroes(m).size();
                continue;
            }
            Location p = m.player.getLocation();
            if ((battle == null
                            ? !Colosseum.contains(p.getX() - x - .5, p.getZ() - .5)
                            : delve != null
                                    ? !delve.contains(p)
                                    : hall != null
                                            ? hall.edge(p.getX() - center().getX(), p.getZ() - center().getZ())
                                                    > (hall == Wilds.Shape.HALL ? 4 : 1)
                                            : p.distanceSquared(center()) > 225)
                    || p.getY() < 64) m.player.teleport(spawn());
            stride(m.player, battle == null);
            hurry(m.player, m.wardrobe.bonus().get(ArmorStat.SPEED));
            p = m.player.getLocation();
            m.follow.update(p.getX(), p.getZ(), p.getYaw());
            List<Integer> team = heroes(m);
            double[][] places = battle == null ? formation(m, team) : new double[team.size()][];
            for (int i = 0; i < team.size(); i++) {
                ItemDisplay model = models.get(n++);
                veil(m, model, team.get(i));
                if (attacks.containsKey(model)) continue;
                Location at = moveCompanion(m, model, i, team.get(i), places[i], walkers(m, model));
                int tier = m.roster.stars[team.get(i)];
                if (casting.remove(model)) heroPose(model, tier, false);
                // Whoever opens eggs looks at the stage, and their companions are out of sight.
                if (tier > 0 && frame % 4 == i && !plaza.hatchery.staged(m)) {
                    double angle = frame * .32 + i, out = Ultimate.of(team.get(i)) != null ? 1.6 : .8;
                    Location spark =
                            at.clone().add(Math.cos(angle) * out, .4 + Math.sin(angle) * .45, Math.sin(angle) * out);
                    CompanionAir.glitter(
                            model,
                            spark,
                            switch (tier) {
                                case 1 -> Particle.WAX_ON;
                                case 2 -> Particle.WAX_OFF;
                                case 4 -> Particle.TOTEM_OF_UNDYING;
                                case 5 -> Particle.REVERSE_PORTAL;
                                default -> Particle.END_ROD;
                            },
                            tier);
                }
            }
        }
    }

    /**
     * Speed I in the Colosseum (Fiq 2026-12-21), taken away in a fight, where the weapons set the pace, and when the
     * player leaves Legendy. Only the effect this gives is touched: no particles, no icon.
     */
    static void stride(Player player, boolean on) {
        var speed = player.getPotionEffect(org.bukkit.potion.PotionEffectType.SPEED);
        boolean ours = speed != null && speed.getAmplifier() == 0 && speed.isInfinite() && !speed.hasIcon();
        if (on && speed == null)
            player.addPotionEffect(new org.bukkit.potion.PotionEffect(
                    org.bukkit.potion.PotionEffectType.SPEED,
                    org.bukkit.potion.PotionEffect.INFINITE_DURATION,
                    0,
                    true,
                    false,
                    false));
        else if (!on && ours) player.removePotionEffect(org.bukkit.potion.PotionEffectType.SPEED);
    }

    private static final NamespacedKey ARMOR_SPEED = new NamespacedKey("mchosting", "legendy_zbroja");

    /** The speed the armour gives, in the Colosseum and in a fight; 0 takes it away. */
    static void hurry(Player player, double share) {
        AttributeInstance speed = player.getAttribute(Attribute.MOVEMENT_SPEED);
        if (speed == null) return;
        AttributeModifier now = speed.getModifier(ARMOR_SPEED);
        if (share == (now == null ? 0 : now.getAmount())) return;
        speed.removeModifier(ARMOR_SPEED);
        if (share != 0)
            speed.addTransientModifier(
                    new AttributeModifier(ARMOR_SPEED, share, AttributeModifier.Operation.ADD_SCALAR));
    }

    private String remaining(int ready) {
        return ready <= frame ? "✔" : ((ready - frame + 3) / 4) + "s";
    }

    void finish(String title) {
        theatre.close();
        arena = null;
        hall = null;
        solo = false;
        retreat.clear();
        leaveDelve();
        clear();
        warning = null;
        victoryFrames = 0;
        battle = null;
        party.forEach(Member::stand);
        party.forEach(m -> m.satchel.end());
        // Back in front of the eggs and the quick stands, not at the gate (Fiq 2026-12-20, "Koloseum zbyt rozległe"):
        // the next steps of the loop are hatching, equipping and the next dungeon.
        Location back = at(Colosseum.spot(Colosseum.Stand.HATCHERY));
        ahead.release();
        party.forEach(m -> m.player.resetPlayerTime());
        arrive("<gold>Plac Legend", back, () -> {
            for (Member m : party) {
                String next = Tutorial.active(m) ? "samouczek prowadzi dalej" : "PPM otwiera menu";
                m.player.showTitle(Title.title(text(title), text("<aqua>" + m.roster.gems + " ◆  •  " + next)));
                if (Endgame.due(m)) m.lessonAt = frame + 14;
            }
        });
        refresh();
    }

    /** Whether a player looks at the hatching stage or at a tale: nothing they press means anything else then. */
    boolean watching(Member m) {
        return plaza.hatchery.staged(m) || theatre.staged(m);
    }

    /** Whether the loading screen is up: nothing else may write on the screen. */
    boolean arriving() {
        return arrival != null;
    }

    /** Once, after the first region: how the game goes on. It waits until nothing else asks for attention. */
    private void lesson(Member m) {
        if (m.lessonAt == 0 || frame < m.lessonAt || m.reveal != null || fray.revealing(m)) return;
        if (plaza.hatchery.busy(m)
                || theatre.staged(m)
                || m.player.getOpenInventory().getType() != org.bukkit.event.inventory.InventoryType.CRAFTING) return;
        m.lessonAt = 0;
        Endgame.show(m);
    }
}
