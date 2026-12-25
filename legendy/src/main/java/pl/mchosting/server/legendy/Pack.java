package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.text;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.joml.Matrix4f;
import pl.mchosting.server.legendy.rig.Limb;
import pl.mchosting.server.legendy.rig.Skeleton;

final class Pack {
    static final String[] NAMES = {
        "Tarczownik",
        "Łucznik",
        "Szaman",
        "Skrytobójca",
        "Zapalnik",
        "Berserker",
        "Skarbnik",
        "Zaklinacz",
        "Tropiciel",
        "Gwardzista"
    };

    /**
     * Names of the enemies with a creature of their own (see {@link Breed}); the others go by their role. Shown over
     * the enemy and in the bestiary.
     */
    private static final java.util.Map<Integer, String> FAMILY_NAMES = java.util.Map.ofEntries(
            java.util.Map.entry(0, "Gobliński wojownik"),
            java.util.Map.entry(1, "Leśny łucznik"),
            java.util.Map.entry(2, "Szaman leśny"),
            java.util.Map.entry(3, "Gobliński zwiadowca"),
            java.util.Map.entry(9, "Kamienny strażnik"),
            java.util.Map.entry(10, "Tarczownik faraona"),
            java.util.Map.entry(11, "Pustynny łucznik"),
            java.util.Map.entry(12, "Mag słońca"),
            java.util.Map.entry(13, "Pustynny skorpion"),
            java.util.Map.entry(14, "Nosiciel urn"),
            java.util.Map.entry(15, "Kolos w bandażach"),
            java.util.Map.entry(16, "Kupiec z karawany"),
            java.util.Map.entry(17, "Kapłan słońca"),
            java.util.Map.entry(18, "Włócznik faraona"),
            java.util.Map.entry(19, "Strażnik faraona"),
            java.util.Map.entry(20, "Yeti z lodową tarczą"),
            java.util.Map.entry(21, "Łucznik z fiordu"),
            java.util.Map.entry(22, "Szaman zorzy"),
            java.util.Map.entry(23, "Śnieżny skrytobójca"),
            java.util.Map.entry(24, "Miotacz lodu"),
            java.util.Map.entry(25, "Yeti berserker"),
            java.util.Map.entry(26, "Handlarz futer"),
            java.util.Map.entry(27, "Wróżbita zorzy"),
            java.util.Map.entry(28, "Lodowy wilk"),
            java.util.Map.entry(29, "Strażnik lodowca"),
            java.util.Map.entry(30, "Żółw z muszlą"),
            java.util.Map.entry(31, "Rafowy łucznik"),
            java.util.Map.entry(32, "Meduza uzdrowicielka"),
            java.util.Map.entry(33, "Murena skrytobójczyni"),
            java.util.Map.entry(34, "Najeżka bombiarka"),
            java.util.Map.entry(35, "Rekin z kotwicami"),
            java.util.Map.entry(36, "Handlarz pereł"),
            java.util.Map.entry(37, "Ośmiornica wróżbita"),
            java.util.Map.entry(38, "Miecznik z trójzębem"),
            java.util.Map.entry(39, "Koralowy krab"),
            java.util.Map.entry(40, "Muchomor z tarczą"),
            java.util.Map.entry(41, "Leśnik z paprocią"),
            java.util.Map.entry(42, "Szaman smardz"),
            java.util.Map.entry(43, "Czernidłak skrytobójca"),
            java.util.Map.entry(44, "Purchawka bombiarka"),
            java.util.Map.entry(45, "Ożywiony pień"),
            java.util.Map.entry(46, "Handlarz ze skorupą"),
            java.util.Map.entry(47, "Zarodnikowa wiedźma"),
            java.util.Map.entry(48, "Omszały dzik"),
            java.util.Map.entry(49, "Grzybowy olbrzym"),
            java.util.Map.entry(50, "Obsydianowy rycerz"),
            java.util.Map.entry(51, "Diabelski łucznik"),
            java.util.Map.entry(52, "Ognisty żywiołak"),
            java.util.Map.entry(53, "Osmolony skrytobójca"),
            java.util.Map.entry(54, "Saper z kuźni"),
            java.util.Map.entry(55, "Magmowy brutal"),
            java.util.Map.entry(56, "Skarbnik kuźni"),
            java.util.Map.entry(57, "Ognisty zaklinacz"),
            java.util.Map.entry(58, "Piekielny ogar"),
            java.util.Map.entry(59, "Strażnik kuźni"),
            java.util.Map.entry(60, "Żabi samuraj"),
            java.util.Map.entry(61, "Żabi łucznik"),
            java.util.Map.entry(62, "Żółw mędrzec"),
            java.util.Map.entry(63, "Żabi ninja"),
            java.util.Map.entry(64, "Żaba z petardami"),
            java.util.Map.entry(65, "Panda berserker"),
            java.util.Map.entry(66, "Wędrowny kupiec"),
            java.util.Map.entry(67, "Nadworny pisarz"),
            java.util.Map.entry(68, "Jadeitowy tygrys"),
            java.util.Map.entry(69, "Mistrz bambusowego gaju"),
            java.util.Map.entry(70, "Kryształowy rycerz"),
            java.util.Map.entry(71, "Kret łucznik"),
            java.util.Map.entry(72, "Uzdrawiający pryzmat"),
            java.util.Map.entry(73, "Kryształowy pająk"),
            java.util.Map.entry(74, "Kret saper"),
            java.util.Map.entry(75, "Golem z geody"),
            java.util.Map.entry(76, "Kret poszukiwacz"),
            java.util.Map.entry(77, "Kret geomanta"),
            java.util.Map.entry(78, "Kryształowy wilk"),
            java.util.Map.entry(79, "Kryształowy gwardzista"),
            java.util.Map.entry(80, "Gwardzista gromu"),
            java.util.Map.entry(81, "Harpia łuczniczka"),
            java.util.Map.entry(82, "Tęczowa chmura"),
            java.util.Map.entry(83, "Czarna jaskółka"),
            java.util.Map.entry(84, "Chmura burzowa"),
            java.util.Map.entry(85, "Orzeł z młotami"),
            java.util.Map.entry(86, "Sroka złodziejka"),
            java.util.Map.entry(87, "Sowa gwiazdozbiorów"),
            java.util.Map.entry(88, "Burzowy gryf"),
            java.util.Map.entry(89, "Strażnik burzy"),
            java.util.Map.entry(90, "Strażnik otchłani"),
            java.util.Map.entry(91, "Astralny łucznik"),
            java.util.Map.entry(92, "Kapłanka księżyca"),
            java.util.Map.entry(93, "Widmowy żniwiarz"),
            java.util.Map.entry(94, "Gasnąca gwiazda"),
            java.util.Map.entry(95, "Berserker otchłani"),
            java.util.Map.entry(96, "Zbieracz gwiazd"),
            java.util.Map.entry(97, "Astralny wróżbita"),
            java.util.Map.entry(98, "Gwiezdna pantera"),
            java.util.Map.entry(99, "Halabardnik otchłani"));

    /** The name of an enemy model (10 × region + role). */
    static String name(int id) {
        return FAMILY_NAMES.getOrDefault(id, NAMES[Math.floorMod(id, 10)]);
    }

    /** Joints of every enemy model, read from {@code moby/rigi.txt} when the plugin starts. */
    private static volatile java.util.Map<Integer, Skeleton> rigs;

    static void loadRigs() {
        try (var in = new java.io.BufferedReader(new java.io.InputStreamReader(
                java.util.Objects.requireNonNull(Pack.class.getResourceAsStream("/moby/rigi.txt")),
                java.nio.charset.StandardCharsets.UTF_8))) {
            rigs = Skeleton.parse(in.lines().toList());
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    /** The skeleton of an enemy model (10 × region + role); an unknown one gets the region's shield bearer. */
    static Skeleton rig(int id) {
        if (rigs == null) loadRigs();
        Skeleton skeleton = rigs.get(id);
        if (skeleton == null) skeleton = rigs.get(id / 10 * 10);
        return skeleton != null ? skeleton : rigs.get(0);
    }

    static final class Unit {
        final int role, max, region;
        /**
         * The body of the enemy: the entity that stands for the whole unit (aiming, targets, sounds). Head, arms and
         * legs are separate models in {@link #limbs} that follow it and turn around their joints.
         */
        final ItemDisplay model;
        /** The other limbs by {@link Limb#ordinal()}; null for the body and for limbs the creature has not got. */
        private final ItemDisplay[] limbs = new ItemDisplay[Limb.values().length];

        private final Skeleton skeleton;
        /** The matrix each part got last, so an unchanged one is not sent again. */
        private final Matrix4f[] sent = new Matrix4f[Limb.values().length];

        final TextDisplay health;
        final float size;
        /** A spawner that later waves step out of: it stands still, never attacks and can be destroyed. */
        final boolean nest;
        /** A member of an elite guard: a bit bigger and marked with a star, so the harder fight is easy to see. */
        final boolean elite;

        int hp, ready;
        /** Frame until which the unit stands still: frozen, stunned or slowed by a weapon. */
        int held;

        Location mark;
        /** Whether it is after the crystal of the room and not after a player, and whether its blow is meant for it. */
        private boolean raider, atCrystal;
        /** The red circle where its blow will land, while it winds up. */
        private DangerMarks.Circle circle;
        /** Moves the model: walking, winding up, flinching, dying. Spawners do not move. */
        final Puppet puppet;
        /** Health at the last label, to tell a hit from a heal. */
        private int seen;
        /** Where the model stood in the previous frame, to tell how far and which way it went. */
        private Location last;
        /** The player the unit went after in the previous frame. */
        private Player prey;

        private boolean flash;
        /** Which side it circles round to, and the frame an assassin's next leap is ready. */
        private int flank = Math.random() < .5 ? 1 : -1;

        private int leap;
        /** Game time the model was created at. */
        private final long born;
        /** How it comes into the room, or null once it is in. */
        private Entrance entrance;
        /** The way and the purse of a treasurer; null for everyone else. */
        final Runaway thief;
        /** The frame the model of a treasurer who got away is removed in; 0 while he is around. */
        private int escaped;
        /** Pitch of the creature's voice: smaller creatures squeak, bigger ones growl. */
        private final float voice;

        Unit(Location at, int id, int health, int start) {
            this(at, id, health, start, false, false);
        }

        Unit(Location at, int id, int health, int start, boolean elite) {
            this(at, id, health, start, false, elite);
        }

        /** The spawner of an elite hall. */
        static Unit nest(Location at, int health) {
            return new Unit(at, 9, health, 0, true, false);
        }

        private Unit(Location at, int id, int health, int start, boolean nest, boolean elite) {
            this.nest = nest;
            this.elite = elite;
            role = id % 10;
            hp = max = health;
            ready = start;
            size = (nest ? 2.4f : role == 0 || role == 5 ? 2.1f : 1.6f) * (elite ? 1.15f : 1);
            region = id / 10;
            thief = role == 6 ? new Runaway(new java.util.Random()) : null;
            born = at.getWorld().getGameTime();
            puppet = new Puppet(region, role, (float) (Math.random() * 100));
            voice = pitch(region) * (size > 2 ? .85f : 1) * (float) (.92 + Math.random() * .16);
            skeleton = rig(id);
            Matrix4f first = matrix(nest ? Puppet.Pose.REST : puppet.start());
            model = part(at, nest ? null : "legendy/foe" + id + "_body", first, size);
            if (!nest) {
                for (Limb limb : Limb.values()) {
                    if (limb != Limb.BODY && skeleton.has(limb)) {
                        limbs[limb.ordinal()] = part(at, "legendy/foe" + id + "_" + limb.key(), first, size);
                    }
                }
            }
            this.health = at.getWorld().spawn(at.clone().add(0, top(), 0), TextDisplay.class, e -> {
                e.setPersistent(false);
                e.setBillboard(Display.Billboard.CENTER);
                e.setTeleportDuration(4);
                e.setShadowed(true);
                e.setViewRange(0.65f);
            });
            label();
        }

        /** Lets the unit come into the room its own way instead of just standing there. */
        void enter(Entrance way) {
            entrance = way;
            if (way.way == Entrance.Way.BURROW) puppet.burrow(way.start);
            health.setViewRange(0);
        }

        /** Whether the unit is still on its way in and nothing of it shows, so nobody can aim at it. */
        boolean hidden(int now) {
            return entrance != null && entrance.hidden(now);
        }

        /**
         * How far a unit reaches to every side and up from its feet in anything it does, in model heights. Whoever
         * looks another way does not have to draw it ({@link Plaza#inSight}).
         */
        static final float ROOM = 3;

        /** One piece of the model; a spawner block without an item model. */
        private static ItemDisplay part(Location at, String itemModel, Matrix4f matrix, float size) {
            ItemStack item = new ItemStack(itemModel == null ? Material.SPAWNER : Material.CARVED_PUMPKIN);
            if (itemModel != null) item.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", itemModel)));
            return at.getWorld().spawn(at, ItemDisplay.class, e -> {
                e.setPersistent(false);
                e.setItemStack(item);
                e.setTeleportDuration(4);
                e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                e.setBrightness(new Display.Brightness(15, 15));
                e.setInterpolationDuration(Puppet.FRAME);
                e.setTransformationMatrix(matrix);
                Plaza.inSight(e, ROOM * size, ROOM * size);
            });
        }

        /** Height of the health label above the unit's feet. */
        private double top() {
            return nest ? 2.2 : size * skeleton.height() + .4;
        }

        String name() {
            return nest ? "Gniazdo" : Pack.name(region * 10 + role);
        }

        void label() {
            seen = hp;
            int bars = (int) Math.ceil(8.0 * hp / max);
            health.text(text((nest ? "<light_purple>" : elite ? "<yellow>★ <gold>" : "<gold>") + name() + "  <white>"
                    + hp + "/" + max
                    + "<newline><red>" + "▰".repeat(bars) + "<dark_gray>" + "▰".repeat(8 - bars)
                    + (thief == null ? "" : "<newline>" + purse(thief.bags()))));
        }

        /** What a treasurer still carries, so everybody sees that his bags run out. */
        private static String purse(int bags) {
            return "<gold>" + "◆".repeat(bags) + "<dark_gray>" + "◆".repeat(Runaway.BAGS - bags);
        }

        void moveTo(Location to) {
            model.teleport(to);
            for (ItemDisplay limb : limbs) if (limb != null) limb.teleport(to);
            health.teleport(to.clone().add(0, top(), 0));
        }

        /**
         * Turns the unit a little towards a spot (its prey, or where its blow will land), the short way round, so it
         * never snaps about. The model is drawn turned half a circle from the entity's yaw (see {@link Posture}).
         */
        void face(Location spot, Location from) {
            float now = model.getLocation().getYaw();
            float yaw = turned(spot, from);
            if (Math.abs(Facing.delta(now, yaw)) < .5f) return;
            model.setRotation(yaw, 0);
            for (ItemDisplay limb : limbs) if (limb != null) limb.setRotation(yaw, 0);
        }

        /** The yaw after this frame's turn towards a spot, looking from {@code from}. */
        float turned(Location spot, Location from) {
            float now = model.getLocation().getYaw();
            double dx = spot.getX() - from.getX(), dz = spot.getZ() - from.getZ();
            if (dx * dx + dz * dz < .01) return now;
            return Facing.turn(now, Facing.yaw(dx, dz) + 180, Facing.ENEMY);
        }

        /** Marks the ground its blow will hit in frame {@link #ready}. */
        void aim(Location at, int now) {
            mark = at;
            circle = new DangerMarks.Circle(at, Pack.reach(this), now);
        }

        /** Prepares a blow at the crystal: nobody has to leave the ground there, so nothing turns red. */
        void aimAtCrystal(Location heart) {
            mark = heart;
            atCrystal = true;
        }

        /** Fills the circle a bit more. */
        void warn(int now) {
            if (circle != null) circle.step(now, ready);
        }

        /** The blow has fallen, or never will. */
        void lower() {
            mark = null;
            atCrystal = false;
            if (circle != null) circle.remove();
            circle = null;
        }

        void remove() {
            lower();
            model.remove();
            for (ItemDisplay limb : limbs) if (limb != null) limb.remove();
            health.remove();
        }

        private void glow(boolean on) {
            model.setGlowing(on);
            if (on) model.setGlowColorOverride(Color.RED);
            for (ItemDisplay limb : limbs) {
                if (limb == null) continue;
                limb.setGlowing(on);
                if (on) limb.setGlowColorOverride(Color.RED);
            }
        }

        /** The body's transformation for a pose (see {@link Posture#whole}). */
        private Matrix4f matrix(Puppet.Pose p) {
            // A block item is drawn half a block big, so the spawner sits on the floor at a quarter of its size.
            return Posture.whole(p, size, nest ? .25f : .5f);
        }

        private void show(Puppet.Pose pose, int ticks) {
            Matrix4f whole = matrix(pose);
            send(model, Limb.BODY, whole, ticks);
            if (nest) return;
            Puppet.Limbs now = puppet.limbs();
            Puppet.Bends bends = puppet.bends();
            for (Limb limb : Limb.values()) {
                ItemDisplay part = limbs[limb.ordinal()];
                if (part != null) send(part, limb, Posture.limb(whole, skeleton, limb, now, bends), ticks);
            }
        }

        /** Sends a part's new matrix, unless it is the one the players already have. */
        private void send(ItemDisplay part, Limb limb, Matrix4f matrix, int ticks) {
            Matrix4f last = sent[limb.ordinal()];
            if (last != null && last.equals(matrix, 1e-4f)) return;
            sent[limb.ordinal()] = matrix;
            part.setInterpolationDuration(ticks);
            part.setInterpolationDelay(0);
            part.setTransformationMatrix(matrix);
        }

        /** Shows this frame's pose; the client blends it in over the frame. */
        void animate(int now, boolean stopped) {
            if (flash) {
                glow(false);
                flash = false;
            }
            if (nest) {
                // A spawner slowly turns and throbs, so it reads as something alive that can be destroyed.
                float pulse = 1 + .05f * (float) Math.sin(now * .9);
                show(new Puppet.Pose(0, 0, 0, 0, now * .2f, 0, pulse, pulse, pulse), Puppet.FRAME);
                return;
            }
            // Waiting for its turn in a cave or on a cliff: nothing to show yet.
            if (entrance != null && entrance.way != Entrance.Way.BURROW && now < entrance.start) return;
            if (fresh()) return;
            Location at = model.getLocation();
            double moved = 0, forward = 0;
            if (last != null && last.getWorld() == at.getWorld()) {
                var delta = at.toVector().subtract(last.toVector()).setY(0);
                moved = delta.length();
                // The model is turned half a circle from the entity's yaw (see Pack.step), so its front is behind.
                var front = at.getDirection().setY(0).multiply(-1);
                forward = front.lengthSquared() > .001 ? delta.dot(front.normalize()) : moved;
            }
            last = at;
            Puppet.Pose pose = puppet.step(now, moved, forward, size, stopped);
            show(pose, puppet.blend());
        }

        /** A quick flinch and a red flash the moment a hit lands, without waiting for the next frame. */
        void flinch() {
            if (fresh()) return;
            show(nest ? new Puppet.Pose(0, 0, 0, .12f, 0, .1f, 1.08f, .9f, 1.08f) : puppet.hurt(), 2);
            glow(true);
            flash = true;
        }

        /**
         * Whether the model was created a moment ago: players would get its spawn pose and the next one together and
         * skip straight to the second, so it first shows the spawn pose for a while.
         */
        private boolean fresh() {
            return model.getWorld().getGameTime() - born < 2;
        }

        /** Goes after a player; a new target gets a hop of surprise. Returns whether the unit just saw the party. */
        boolean chase(Player player, int now) {
            if (player != prey) puppet.alert(now);
            boolean first = prey == null;
            prey = player;
            return first;
        }

        /** The creature's cry: when it notices the party and when it winds up for a blow. */
        void cry(float volume) {
            model.getWorld().playSound(model.getLocation(), Pack.cry(region), volume, voice);
        }
    }

    // Sounds are looked up in methods, not in static fields: the class is also loaded in tests, without a server.
    private static Sound cry(int region) {
        return switch (region) {
            case 1 -> Sound.ENTITY_HUSK_AMBIENT;
            case 2 -> Sound.ENTITY_POLAR_BEAR_WARNING;
            case 3 -> Sound.ENTITY_DROWNED_AMBIENT;
            case 4 -> Sound.ENTITY_SLIME_JUMP;
            case 5 -> Sound.ENTITY_BLAZE_AMBIENT;
            case 6 -> Sound.ENTITY_FROG_AMBIENT;
            case 7 -> Sound.ENTITY_ARMADILLO_AMBIENT;
            case 8 -> Sound.ENTITY_PHANTOM_SWOOP;
            case 9 -> Sound.ENTITY_VEX_CHARGE;
            default -> Sound.ENTITY_PILLAGER_AMBIENT;
        };
    }

    private static Sound deathCry(int region) {
        return switch (region) {
            case 1 -> Sound.ENTITY_HUSK_DEATH;
            case 2 -> Sound.ENTITY_POLAR_BEAR_DEATH;
            case 3 -> Sound.ENTITY_DROWNED_DEATH;
            case 4 -> Sound.ENTITY_SLIME_DEATH;
            case 5 -> Sound.ENTITY_BLAZE_DEATH;
            case 6 -> Sound.ENTITY_FROG_DEATH;
            case 7 -> Sound.ENTITY_ARMADILLO_DEATH;
            case 8 -> Sound.ENTITY_PHANTOM_DEATH;
            case 9 -> Sound.ENTITY_VEX_DEATH;
            default -> Sound.ENTITY_PILLAGER_DEATH;
        };
    }

    // Goblin, mummy, yeti, fish-man, mushroom, imp, frog, mole, harpy, wraith.
    private static final float[] PITCHES = {1.5f, .8f, .9f, 1f, 1.3f, 1.4f, 1f, 1.1f, 1.1f, .9f};

    private static float pitch(int region) {
        return PITCHES[Math.floorMod(region, PITCHES.length)];
    }

    /** Radius of the circle a unit's blow strikes, and is drawn with: the enchanter casts wide, slow spells. */
    private static double reach(Unit u) {
        return u.role == 7 ? 3.1 : 2.1;
    }

    /** The sound where a blow lands: a blade, an arrow, a spell or a blast. */
    private static Sound impact(int role) {
        return switch (role) {
            case 1 -> Sound.ENTITY_ARROW_HIT;
            case 2, 7 -> Sound.ENTITY_EVOKER_FANGS_ATTACK;
            case 4 -> Sound.ENTITY_GENERIC_EXPLODE;
            default -> Sound.ENTITY_PLAYER_ATTACK_STRONG;
        };
    }

    final List<Unit> units = new ArrayList<>();
    /** Defeated units playing their death; the model goes when it is over. */
    private final List<Unit> fallen = new ArrayList<>();

    final Location center;
    final Battle battle;
    int treasure;
    final int born;
    final boolean mimic = java.util.concurrent.ThreadLocalRandom.current().nextInt(4) == 0;
    private ItemDisplay relic;
    /** The crystal the party guards in this room (see {@link Siege}), or null. */
    private CrystalHeart heart;

    // Waves that have not arrived yet (mapped dungeons). Their health counts towards the room from the start.
    private final java.util.ArrayDeque<int[]> reserve = new java.util.ArrayDeque<>();
    private Location[] nests = {};
    // Elite halls: spawners stand on the nests, and destroying them all stops the waves still to come.
    private boolean spawners;
    private int[] incoming;
    private int unitHealth, reserveHealth, arriving, waveSize, waveBorn, wave = 1, waves = 1;
    // Half the size of a rectangular hall; negative in the old round halls.
    private double halfX = -1, halfZ;
    private Wilds.Shape shape = Wilds.Shape.ROUND;
    /** The dirt that flies when enemies break in. */
    private final Breach breach;
    /** The last frame this pack was stepped in. */
    private int clock;
    /** The belt of floor that burns next, in the hall of fire. */
    private DangerMarks belt;
    /** The bags a treasurer has lost on his run. */
    final Loot loot = new Loot();

    String hint() {
        return switch (battle.wave) {
            case 4 -> "Podejdź do skrzyni • uwaga na mimika!";
            case 5 -> Siege.HINT;
            case 7 -> "Unikaj płonących pasów";
            case 8 -> "Pokonaj elitarną gwardię";
            default -> units.size() + " wrogów";
        };
    }

    private void objective(List<Expedition.Member> party, int now) {
        if (battle.wave == 4 && relic != null) {
            Location box = relic.getLocation();
            if (party.stream().anyMatch(m -> m.player.getLocation().distanceSquared(box) < 4)) {
                relic.remove();
                relic = null;
                if (mimic) {
                    Unit beast = new Unit(
                            box.clone().subtract(0, .6, 0),
                            battle.zone * 10 + 4,
                            Math.max(14, battle.maxEnemy() / 3),
                            now + 2);
                    units.add(beast);
                    battle.enemy += beast.hp;
                    party.forEach(m -> m.tell("<red>Mimik!"));
                } else treasure += 10 * (battle.zone + 1);
            }
        }
        if (heart != null) heart.step(players(party), now);
        if (battle.wave == 7) {
            int elapsed = now - born, phase = elapsed % 16;
            if (phase < 10) return;
            int left = 15 - phase;
            // Wide halls get wider belts of fire, further apart, along the whole room.
            double width = halfX < 0 ? 1.6 : 3;
            int lane = (halfX < 0 ? 4 : 10) * ((elapsed / 16) % 3 - 1), span = halfX < 0 ? 9 : (int) halfZ;
            for (int i = -span; i <= span; i++)
                for (int side : new int[] {-1, 1})
                    center.getWorld()
                            .spawnParticle(
                                    Particle.FLAME, center.clone().add(lane + side * width, .15, i), 1, 0, 0, 0, 0);
            if (belt == null) belt = new DangerMarks(center, DangerShape.belt(lane, width, span, 3));
            belt.step(left, 5);
            if (left == 0) {
                belt.remove();
                belt = null;
            }
            if (phase == 15)
                for (var m : party)
                    if (now > m.chain.evade
                            && Math.abs(m.player.getLocation().getX() - center.getX() - lane) <= width) {
                        m.damage(battle, 5, now, party.size());
                        m.player.playHurtAnimation(0);
                    }
        }
    }

    Pack(Location center, Battle b, int players, int frame) {
        this.center = center;
        battle = b;
        breach = new Breach(center.getWorld(), b.zone);
        born = clock = frame;
        if (b.wave == 4) {
            relic = center.getWorld().spawn(center.clone().add(5, .6, 0), ItemDisplay.class, e -> {
                e.setPersistent(false);
                e.setGlowing(true);
                e.setItemStack(new ItemStack(Material.CHEST));
                e.setTransformationMatrix(new Matrix4f().scale(1.7f));
                e.setCustomNameVisible(true);
                e.customName(text("<gold>Skarb"));
            });
        }
        int count = Route.size(b.level, b.wave, players);
        int base = Math.max(8, b.maxEnemy() * 2 / count);
        if (b.wave == 8) base += base / 4;
        for (int i = 0; i < count; i++) {
            double angle = i * 2 * Math.PI / count;
            int role = Route.role(b.level, b.wave, i);
            // A crowd stands in two rings, so nobody spawns inside a neighbour.
            double ring = count > 12 && i % 2 == 1 ? .6 : 1;
            Unit unit = new Unit(
                    center.clone().add(7 * ring * Math.cos(angle), 0, 5 * ring * Math.sin(angle) - 2),
                    10 * b.zone + role,
                    role == 0 ? base * 2 : base,
                    frame + 6 + i % 8,
                    b.wave == 8);
            unit.enter(entrance(b.wave, i, unit.model.getLocation(), frame + Entrance.TREMBLE + i / 3));
            units.add(unit);
        }
        b.enemy = total();
    }

    /**
     * A room of a trial of ten rooms, all of its enemies at once; in the fifth the party guards a crystal, and they
     * come in three waves.
     */
    static Pack round(Location center, Battle b, int players, int frame) {
        if (b.wave != 5) return new Pack(center, b, players, frame);
        int count = Route.size(b.level, b.wave, players);
        int health = Math.max(8, b.maxEnemy() * 2 / count);
        return new Pack(center, b, frame, Siege.waves(b.level, b.wave, count), health, new Location[0], false, -1, 0);
    }

    /** A hall of a mapped dungeon: the first wave stands in the room, later ones step out of the nests. */
    Pack(
            Location center,
            Battle b,
            int frame,
            int[][] roles,
            int health,
            Location[] nests,
            boolean spawners,
            double halfX,
            double halfZ) {
        this.center = center;
        battle = b;
        breach = new Breach(center.getWorld(), b.zone);
        born = waveBorn = clock = frame;
        shape = halfX < 0 ? Wilds.Shape.ROUND : Wilds.Shape.HALL;
        this.nests = nests;
        this.spawners = spawners;
        this.halfX = halfX;
        this.halfZ = halfZ;
        unitHealth = health;
        waves = roles.length;
        waveSize = roles[0].length;
        if (b.wave == 5) {
            heart = new CrystalHeart(center, b.zone);
            for (int i = 1; i < waves; i++) {
                reserve.add(roles[i]);
                for (int role : roles[i]) reserveHealth += health(role);
            }
            march(roles[0], frame);
            return;
        }
        for (int i = 0; i < waveSize; i++) {
            double angle = i * 2 * Math.PI / waveSize;
            double ring = waveSize > 8 && i % 2 == 1 ? .65 : 1;
            Unit unit = unit(
                    free(center.clone().add(11 * ring * Math.cos(angle), 0, 8 * ring * Math.sin(angle) - 3)),
                    roles[0][i],
                    frame + 6 + i % 8);
            unit.enter(entrance(b.level, i, unit.model.getLocation(), frame + Entrance.TREMBLE + i / 3));
            units.add(unit);
        }
        if (spawners) for (Location nest : nests) units.add(Unit.nest(nest, health * 4));
        for (int i = 1; i < waves; i++) {
            reserve.add(roles[i]);
            for (int role : roles[i]) reserveHealth += health(role);
        }
        b.enemy = total();
    }

    /** The admin's test arena: an empty hall where enemies appear only when summoned. */
    static Pack empty(Location center, Battle b, int frame) {
        Pack pack = new Pack(
                center, b, frame, new int[][] {{}}, Surge.health(b.maxEnemy(), false), new Location[0], false, 18, 16);
        pack.shape = Wilds.Shape.ROUND;
        return pack;
    }

    /**
     * Summons enemies of one kind in a ring in front of a spot (test arena).
     *
     * @param id model of the enemy: 10 × region + kind
     */
    void summon(Location near, int id, int count, int now) {
        for (int i = 0; i < count; i++) {
            double angle = i * 2 * Math.PI / count;
            double radius = count == 1 ? 0 : 2.5;
            Location at = free(near.clone().add(radius * Math.cos(angle), 0, radius * Math.sin(angle)));
            Unit unit = new Unit(at, id, health(id % 10), now + 2 + i % 4);
            unit.enter(Entrance.burrow(
                    at.getX() - center.getX(), at.getZ() - center.getZ(), now + Entrance.TREMBLE + i % 3));
            join(unit);
        }
        battle.enemy = total();
    }

    private int health(int role) {
        return role == 0 ? unitHealth * 2 : unitHealth;
    }

    private Unit unit(Location at, int role, int ready) {
        return new Unit(at, 10 * battle.zone + role, health(role), ready, battle.wave == 8);
    }

    /**
     * How the i-th enemy of a wave comes in (see {@link Entrance#way}). Those that dig come out at {@code spot}; from
     * a spawner everyone does.
     */
    private Entrance entrance(int wave, int i, Location spot, int start) {
        var way = spawners && wave > 1 ? Entrance.Way.BURROW : Entrance.way(battle.zone, wave, i);
        return switch (way) {
            case CAVE -> {
                var dens = shape.dens();
                yield Entrance.cave(dens.get((wave + i / 3) % dens.size()), i % 3, start);
            }
            // Off the cliffs ahead and beside the party, never behind its back.
            case LEAP -> Entrance.leap(shape, Math.PI * (.12 + .76 * ((i * .38 + wave * .21) % 1)), battle.zone, start);
            case BURROW -> Entrance.burrow(spot.getX() - center.getX(), spot.getZ() - center.getZ(), start);
        };
    }

    /** One frame of an enemy on its way into the room. */
    private void arrive(Unit u, List<Expedition.Member> party, int now) {
        Entrance e = u.entrance;
        Location at = center.clone().add(e.x(now), e.y(now), e.z(now));
        // It looks where it is going, or at the nearest player while it climbs out.
        double dx = e.x(e.end) - e.x(e.start), dz = e.z(e.end) - e.z(e.start);
        if (e.way == Entrance.Way.BURROW) {
            Location look = party.stream()
                    .filter(m -> m.fallen == null)
                    .map(m -> m.player.getLocation())
                    .min(Comparator.comparingDouble(l -> Math.hypot(l.getX() - at.getX(), l.getZ() - at.getZ())))
                    .orElse(center);
            dx = look.getX() - at.getX();
            dz = look.getZ() - at.getZ();
        }
        at.setYaw(Facing.yaw(dx, dz) + 180);
        at.setPitch(0);
        u.moveTo(at);
        switch (e.way) {
            case BURROW -> {
                if (e.trembles(now)) breach.tremble(at, now);
                else if (now == e.start + 1) breach.burst(at, u.size > 2 ? 1.4 : 1, now);
            }
            case CAVE -> {
                if (now <= e.start && Math.random() < .4) breach.breathe(at);
            }
            case LEAP -> {
                if (e.done(now)) breach.land(at);
                else u.puppet.act(Breed.Act.LEAP, now);
            }
        }
        if (!e.done(now)) return;
        u.entrance = null;
        u.health.setViewRange(.65f);
        u.ready = Math.max(u.ready, now + 3);
    }

    /** A mimic jumps out of an opened chest and joins the fight. */
    void mimic(Location at, int now) {
        join(new Unit(at, 10 * battle.zone + 4, Math.max(14, unitHealth * 3), now + 2));
        battle.enemy = total();
    }

    /** Adds a fighter in front of the spawners, so hits that spread over the room reach the fighters first. */
    private void join(Unit unit) {
        int at = units.size();
        while (at > 0 && units.get(at - 1).nest) at--;
        units.add(at, unit);
    }

    /** Moves a spawn point towards the middle of the hall until it is not inside a pillar. */
    private Location free(Location at) {
        var step = center.toVector().subtract(at.toVector()).setY(0);
        if (step.lengthSquared() < .01) return at;
        step.normalize();
        for (int i = 0; i < 12 && blocked(at); i++) at.add(step);
        return at;
    }

    /** Where the next wave steps out: the floor nests, or the spawners still standing in an elite hall. */
    private List<Location> gates() {
        if (!spawners) return List.of(nests);
        return units.stream()
                .filter(u -> u.nest)
                .map(u -> u.model.getLocation())
                .toList();
    }

    /** True while enemies are still to come, even if nobody is standing in the room right now. */
    boolean pending() {
        return incoming != null || !reserve.isEmpty();
    }

    String progress() {
        return "fala " + wave + "/" + waves;
    }

    /** A wave sets out for the crystal from all four sides at once; until it is in, arrows show the ways. */
    private void march(int[] roles, int now) {
        heart.call(shape == Wilds.Shape.HALL ? 9.6 : 8, now + Siege.WARNING);
        for (int i = 0; i < roles.length; i++) {
            Entrance way = Siege.entrance(shape, battle.zone, battle.level + wave, i, now + Siege.WARNING);
            Unit unit = unit(center.clone().add(way.x(way.end), 0, way.z(way.end)), roles[i], way.end + 2);
            unit.enter(way);
            join(unit);
        }
        waveSize = roles.length;
        waveBorn = now;
        battle.enemy = total();
    }

    private static List<Player> players(List<Expedition.Member> party) {
        return party.stream().map(m -> m.player).toList();
    }

    private void reinforce(List<Expedition.Member> party, int now) {
        if (heart != null) {
            if (reserve.isEmpty() || !Siege.due(units.size(), waveSize, now - waveBorn)) return;
            int[] next = reserve.poll();
            for (int role : next) reserveHealth -= health(role);
            wave++;
            for (var m : party) LegendsHud.notice(m.player, text("<red>Nadchodzi fala " + wave + "/" + waves), 30);
            march(next, now);
            return;
        }
        List<Location> gates = gates();
        var world = center.getWorld();
        if (spawners && gates.isEmpty()) {
            if (!pending()) return;
            // Every spawner is destroyed: the waves that have not arrived never will.
            reserve.clear();
            incoming = null;
            reserveHealth = 0;
            waves = wave;
            world.playSound(center, Sound.BLOCK_BEACON_DEACTIVATE, 1, 1.2f);
            for (var m : party)
                LegendsHud.notice(m.player, text("<green>Gniazda zniszczone • posiłki nie nadejdą"), 50);
            return;
        }
        if (spawners && !pending()) {
            // The last wave is out, so the spawners burn out and need no more attention.
            units.removeIf(u -> {
                if (!u.nest) return false;
                world.spawnParticle(Particle.SMOKE, u.model.getLocation().add(0, 1, 0), 20, .4, .5, .4, .02);
                u.remove();
                return true;
            });
            return;
        }
        if (incoming == null) {
            int fighters = (int) units.stream().filter(u -> !u.nest).count();
            if (reserve.isEmpty() || !Surge.due(fighters, waveSize, now - waveBorn)) return;
            incoming = reserve.poll();
            // Their ground trembles for a while more once they are under it.
            arriving = now + Surge.WARNING - Entrance.TREMBLE;
            wave++;
            for (var m : party) {
                LegendsHud.notice(m.player, text("<red>Nadchodzi fala " + wave + "/" + waves), 30);
                m.player.playSound(m.player, Sound.BLOCK_PORTAL_TRIGGER, .35f, 1.6f);
            }
        }
        for (int n = 0; spawners && n < Math.min(3, incoming.length); n++) {
            Location nest = gates.get(Surge.nest(wave, n, gates.size()));
            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI / 8 + now * .4;
                world.spawnParticle(
                        Particle.WITCH, nest.clone().add(1.6 * Math.cos(a), .15, 1.6 * Math.sin(a)), 1, 0, 0, 0, 0);
            }
            world.spawnParticle(Particle.PORTAL, nest.clone().add(0, 1, 0), 10, .4, .7, .4, .3);
        }
        if (now < arriving) return;
        for (int i = 0; i < incoming.length; i++) {
            Location nest = gates.get(Surge.nest(wave, i, gates.size()));
            double a = i * 2.4;
            Unit unit = unit(nest.clone().add(1.6 * Math.cos(a), 0, 1.6 * Math.sin(a)), incoming[i], now + 4 + i % 6);
            unit.enter(entrance(battle.level + wave, i, unit.model.getLocation(), now + Entrance.TREMBLE + i / 3));
            join(unit);
            reserveHealth -= unit.max;
        }
        world.playSound(center, Sound.ENTITY_EVOKER_PREPARE_SUMMON, .8f, 1.2f);
        waveSize = incoming.length;
        waveBorn = now;
        incoming = null;
    }

    /** Whether an enemy can be seen and hit: not while it is still under the ground. */
    boolean shows(Unit u) {
        return !u.hidden(clock);
    }

    /** Whether a spot lies outside the part of the room enemies may stand in. */
    boolean outside(Location at) {
        return halfX < 0
                ? at.distanceSquared(center) > 90
                : Math.abs(at.getX() - center.getX()) > halfX || Math.abs(at.getZ() - center.getZ()) > halfZ;
    }

    /** The step of an enemy in a room with a crystal: past the base, and past a pillar on the way to it. */
    private Location round(Unit u, Location at, Location next) {
        double x = at.getX() - center.getX(), z = at.getZ() - center.getZ();
        double[] to = Siege.around(x, z, next.getX() - center.getX(), next.getZ() - center.getZ());
        next = center.clone().add(to[0], next.getY() - center.getY(), to[1]);
        if (!blocked(next) || blocked(at)) return next;
        // It bears off further and further to its side, and to the other one if there is no way there.
        var step = next.toVector().subtract(at.toVector());
        for (double turn = .5; turn < 2.2; turn += .5)
            for (int side : new int[] {u.flank, -u.flank}) {
                Location past = at.clone().add(step.clone().rotateAroundY(turn * side));
                if (blocked(past) || outside(past)) continue;
                u.flank = side;
                return past;
            }
        return next;
    }

    private static boolean blocked(Location at) {
        return !at.getBlock().isPassable()
                || !at.clone().add(0, 1, 0).getBlock().isPassable();
    }

    int total() {
        return units.stream().mapToInt(u -> u.hp).sum() + reserveHealth;
    }

    /** Whether the party has a crystal to guard here. */
    boolean guarded() {
        return heart != null;
    }

    /** What is left of the crystal, in percent. */
    int crystal() {
        return heart == null ? 0 : heart.health();
    }

    void remove() {
        if (relic != null) relic.remove();
        if (heart != null) heart.remove();
        heart = null;
        if (belt != null) belt.remove();
        loot.clear();
        breach.clear();
        units.forEach(Unit::remove);
        units.clear();
        fallen.forEach(Unit::remove);
        fallen.clear();
    }

    /** A defeated unit leaves the fight at once but keeps its model for the death. */
    private void bury(Unit u) {
        u.lower();
        u.health.remove();
        if (!u.nest) center.getWorld().playSound(u.model.getLocation(), deathCry(u.region), .8f, u.voice);
        if (u.nest) {
            u.remove();
            return;
        }
        u.show(u.puppet.die(), 3);
        fallen.add(u);
    }

    /** A treasurer with an empty purse jumps into a cloud of smoke and is gone; nobody gets anything for him. */
    private void escape(Unit u, int now) {
        u.lower();
        u.health.remove();
        battle.enemy -= u.hp;
        Location at = u.model.getLocation();
        var world = center.getWorld();
        world.spawnParticle(Particle.LARGE_SMOKE, at.clone().add(0, u.size * .5, 0), 25, .35, .5, .35, .02);
        world.spawnParticle(Particle.POOF, at.clone().add(0, .3, 0), 15, .4, .2, .4, .04);
        world.playSound(at, Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, 1, 1.3f);
        u.cry(.8f);
        u.show(new Puppet.Pose(0, .35f, 0, 0, 2.4f, 0, .05f, .05f, .05f), Puppet.FRAME);
        u.escaped = now + 1;
        fallen.add(u);
    }

    /**
     * Removes the living enemies and the room's props but lets the fallen finish their death, and the crystal its
     * farewell. Returns this pack while they still play (keep calling {@link #fade}), or null when nothing is left.
     */
    Pack retire() {
        List<Unit> dying = new ArrayList<>(fallen);
        CrystalHeart leaving = heart;
        fallen.clear();
        heart = null;
        remove();
        fallen.addAll(dying);
        heart = leaving;
        if (heart != null) heart.leave(clock);
        retired = true;
        return heart == null && fallen.isEmpty() ? null : this;
    }

    /** Whether the room is over and only {@link #fade} still runs. */
    private boolean retired;

    /**
     * Plays the deaths on; runs every frame, also after the last enemy of a room fell. Returns whether anything is left
     * to play.
     */
    boolean fade(int now) {
        breach.step(now);
        if (retired && heart != null && !heart.fade(now)) heart = null;
        fallen.removeIf(u -> {
            if (u.escaped > 0) {
                if (now < u.escaped) return false;
                u.remove();
                return true;
            }
            if (!u.puppet.gone(now)) {
                u.show(u.puppet.step(now, 0, 0, u.size, false), Puppet.FRAME);
                return false;
            }
            center.getWorld().spawnParticle(Particle.POOF, u.model.getLocation().add(0, .4, 0), 6, .25, .2, .25, .01);
            u.remove();
            return true;
        });
        return heart != null || !fallen.isEmpty();
    }

    Entity aim(Location eye, double reach) {
        return aim(eye, reach, -10);
    }

    Entity aim(Location eye, double reach, double minScore) {
        Entity best = null;
        double score = minScore;
        for (Unit u : units) {
            if (u.hidden(clock)) continue;
            var dir = u.model.getLocation().add(0, 1, 0).toVector().subtract(eye.toVector());
            double d = dir.length();
            if (d > reach) continue;
            double value = d < .1 ? 1 : dir.normalize().dot(eye.getDirection()) - .002 * d;
            if (value > score) {
                best = u.model;
                score = value;
            }
        }
        return best;
    }
    // Resolve changes from the shared combat rules against living units.
    Entity resolve(Entity focus, double radius) {
        if (units.isEmpty()) {
            battle.enemy = total();
            return null;
        }
        int damage = Math.max(0, total() - battle.enemy);
        Unit main = units.stream().filter(u -> u.model == focus).findFirst().orElse(units.getFirst());
        if (damage > 0) {
            if (radius > 0)
                for (Unit u : units)
                    if (u != main
                            && u.model.getLocation().distanceSquared(main.model.getLocation()) <= radius * radius) {
                        u.hp = Math.max(0, u.hp - damage / 2);
                        center.getWorld()
                                .spawnParticle(
                                        Particle.CRIT, u.model.getLocation().add(0, 1, 0), 8, .25, .25, .25, .1);
                    }
            int left = damage;
            for (Unit u : units)
                if (u == main || focus == null) {
                    int dealt = Math.min(left, u.hp);
                    u.hp -= dealt;
                    left -= dealt;
                }

            units.removeIf(u -> {
                if (u.hp > 0) {
                    if (u.hp < u.seen) {
                        u.flinch();
                        // Whoever is hit while it strikes the crystal has to start over.
                        if (u.atCrystal && Siege.staggers(u.role)) {
                            u.lower();
                            u.ready = clock + Siege.STAGGER;
                        }
                    }
                    u.label();
                    return false;
                }
                // Whoever catches the treasurer gets everything he has not lost yet.
                if (u.thief != null) treasure += u.thief.bags() * worth();
                center.getWorld().spawnParticle(Particle.CLOUD, u.model.getLocation(), 9, .3, .45, .3, .02);
                bury(u);
                return true;
            });
        }
        battle.enemy = total();
        return units.isEmpty() ? null : main.hp > 0 ? main.model : units.getFirst().model;
    }

    /** Crystals in one bag of the treasurer. */
    private int worth() {
        return battle.zone + 1;
    }

    /** Whether every enemy of the room is gone and nobody else will come. */
    boolean won() {
        return units.isEmpty() && !pending();
    }

    /** One frame of a treasurer: he runs about the hall and loses a bag every few seconds (see {@link Runaway}). */
    private void flee(Unit u, List<Expedition.Member> party, int now) {
        Location at = u.model.getLocation();
        // He glitters, so he is easy to spot and worth chasing.
        if (now % 2 == 0)
            center.getWorld().spawnParticle(Particle.WAX_ON, at.clone().add(0, u.size * .8, 0), 2, .3, .35, .3, 0);
        if (u.thief.drops()) {
            loot.drop(at, worth(), now);
            u.label();
        }
        Location next = at.clone();
        if (outside(at) || blocked(at))
            // Thrown out of the hall by a weapon, or not quite in it yet.
            next.add(center.toVector()
                    .subtract(at.toVector())
                    .setY(0)
                    .normalize()
                    .multiply(.7));
        else {
            List<Runaway.Spot> hunters = party.stream()
                    .filter(m -> m.fallen == null)
                    .map(m -> spot(m.player.getLocation()))
                    .toList();
            // The old round halls reach as far as outside() lets anybody go.
            Runaway.Spot to =
                    u.thief.run(spot(at), hunters, halfX < 0 ? 9.4 : halfX, halfX < 0 ? 9.4 : halfZ, (x, z) -> {
                        Location there = center.clone().add(x, 0, z);
                        return !outside(there) && !blocked(there) && (heart == null || Math.hypot(x, z) >= Siege.KEEP);
                    });
            next.setX(center.getX() + to.x());
            next.setZ(center.getZ() + to.z());
        }
        Location look = next.clone().add(next.toVector().subtract(at.toVector()));
        next.setYaw(u.turned(look, next));
        next.setPitch(0);
        u.moveTo(next);
    }

    private Runaway.Spot spot(Location at) {
        return new Runaway.Spot(at.getX() - center.getX(), at.getZ() - center.getZ());
    }

    void step(List<Expedition.Member> party, int now) {
        clock = now;
        objective(party, now);
        reinforce(party, now);
        if (battle.freeze > 0) {
            for (Unit u : units) {
                u.warn(now);
                u.animate(now, true);
            }
            return;
        }
        // One cry when enemies first see the party, not a whole choir at once.
        boolean cried = false;
        for (Unit u : units) {
            if (u.nest) continue;
            if (u.entrance != null) {
                arrive(u, party, now);
                continue;
            }
            // A blow held up by ice or a stun waits with a full circle and lands as soon as the enemy is free.
            u.warn(now);
            if (now <= u.held) continue;
            Location at = u.model.getLocation();
            var victim = party.stream()
                    .filter(m -> m.fallen == null)
                    .min(Comparator.comparingDouble(m -> m.player.getLocation().distanceSquared(at)))
                    .orElseThrow();
            if (u.chase(victim.player, now) && !cried) {
                u.cry(.6f);
                cried = true;
            }
            if (u.thief != null) {
                flee(u, party, now);
                continue;
            }
            u.raider = heart != null
                    && heart.whole()
                    && Siege.raids(u.role, victim.player.getLocation().distance(at), u.raider);
            Location goal = u.raider ? center : victim.player.getLocation();
            var dir = goal.toVector().subtract(at.toVector()).setY(0);
            double distance = dir.length();
            if (distance > .001) dir.normalize();
            else dir.setX(1);
            if (u.mark != null) {
                u.face(u.mark, at);
                double reach = reach(u);
                // A bomber's fuse burns on its head while it swells.
                if (u.role == 4)
                    center.getWorld()
                            .spawnParticle(Particle.SMOKE, at.clone().add(0, u.size * 1.1, 0), 4, .1, .1, .1, .02);
                if (now >= u.ready) {
                    // The shot is seen on its way: an arrow streak, or a spell that falls on the circle.
                    if (u.role == 1) {
                        var shot = u.mark.toVector().subtract(at.toVector().add(new org.bukkit.util.Vector(0, 1, 0)));
                        for (int j = 1; j <= 8; j++)
                            center.getWorld()
                                    .spawnParticle(
                                            Particle.CRIT,
                                            at.clone()
                                                    .add(0, 1, 0)
                                                    .add(shot.clone().multiply(j / 8.0)),
                                            1,
                                            0,
                                            0,
                                            0,
                                            0);
                    } else if (u.role == 2 || u.role == 7)
                        center.getWorld()
                                .spawnParticle(Particle.WITCH, u.mark.clone().add(0, 1.5, 0), 25, .3, 1.2, .3, 0);
                    if (u.atCrystal) {
                        heart.hit(Siege.damage(u.role), at, players(party), now);
                        if (!heart.whole())
                            party.forEach(m -> m.tell("<red>Kryształ rozbity • premia przepadła, pokonaj resztę"));
                    }
                    center.getWorld().playSound(u.mark, impact(u.role), .6f, .9f + .2f * (float) Math.random());
                    for (var m : party)
                        if (!u.atCrystal && m.player.getLocation().distanceSquared(u.mark) < reach * reach) {
                            if (now <= m.chain.evade) {
                                m.chain.charge(12);
                                continue;
                            }
                            m.damage(battle, u.role == 4 ? 6 : u.role == 5 ? 4 : 2, now, party.size());
                            m.player.playHurtAnimation(0);
                        }
                    if (!u.atCrystal) center.getWorld().spawnParticle(Particle.CRIT, u.mark, 15, .8, .2, .8, .1);
                    // A melee blow lunges as far as the prey stood, so the strike pose meets the circle it hits.
                    double gap = Math.hypot(u.mark.getX() - at.getX(), u.mark.getZ() - at.getZ());
                    u.puppet.strike(now, (float) Math.max(0, gap - (u.atCrystal ? Siege.KEEP : .9)) / u.size);
                    u.lower();
                    u.ready = now + 12 + u.role % 4;
                    if (u.role == 4) {
                        battle.enemy -= u.hp;
                        u.hp = 0;
                    }
                }
                continue;
            }
            if (u.role == 2 && now >= u.ready) {
                // The shaman mends fighters only: spawners of an elite hall have to stay destroyable.
                Unit ally = units.stream()
                        .filter(a -> !a.nest && a.hp > 0 && a.hp < a.max)
                        .min(Comparator.comparingInt(a -> a.hp))
                        .orElse(null);
                if (ally != null) {
                    int heal = Math.min(ally.max - ally.hp, Math.max(1, ally.max / 5));
                    ally.hp += heal;
                    battle.enemy += heal;
                    ally.label();
                    Location to = ally.model.getLocation().add(0, ally.size * .7, 0);
                    center.getWorld().spawnParticle(Particle.HEART, to.clone().add(0, ally.size * .6, 0), 3);
                    // A green beam from the shaman to the one it heals, so players see whom to take down first.
                    var beam = to.toVector().subtract(at.toVector().add(new org.bukkit.util.Vector(0, u.size, 0)));
                    for (int j = 1; j <= 8; j++)
                        center.getWorld()
                                .spawnParticle(
                                        Particle.HAPPY_VILLAGER,
                                        at.clone()
                                                .add(0, u.size, 0)
                                                .add(beam.clone().multiply(j / 8.0)),
                                        1,
                                        0,
                                        0,
                                        0,
                                        0);
                    center.getWorld().playSound(at, Sound.ENTITY_EVOKER_CAST_SPELL, .5f, 1.4f);
                    u.puppet.act(Breed.Act.HEAL, now);
                    u.ready = now + 18;
                    continue;
                }
            }
            boolean ranged = u.role == 1 || u.role == 7 || u.role == 2;
            // Only a few strike at once; the others wait for their turn.
            boolean turn = units.stream()
                            .filter(o -> o.mark != null
                                    && !o.atCrystal
                                    && (o.role == 1 || o.role == 7 || o.role == 2) == ranged)
                            .count()
                    < Crowd.turns(party.size());
            double close = ranged ? 12 : u.raider ? Siege.REACH : 2.7;
            if ((turn || u.raider) && now >= u.ready && distance < close) {
                goal = goal.clone();
                goal.setY(center.getY());
                if (u.raider) u.aimAtCrystal(goal);
                else u.aim(goal, now);
                u.ready = now + (u.role == 3 ? 3 : 5);
                u.puppet.windup(now, u.ready);
                u.cry(.7f);
                if (u.role == 4) center.getWorld().playSound(at, Sound.ENTITY_CREEPER_PRIMED, .9f, 1.1f);
                if (ranged)
                    for (int j = 1; j <= 10; j++)
                        center.getWorld()
                                .spawnParticle(
                                        Particle.ELECTRIC_SPARK,
                                        at.clone().add(0, 1, 0).add(dir.clone().multiply(distance * j / 10)),
                                        1);
                continue;
            }
            double speed = switch (u.role) {
                case 0 -> .36;
                case 3, 8 -> .94;
                case 5 -> distance > 5 ? 1.2 : .5;
                default -> .57;
            };
            if (u.raider && distance > 5) speed *= Siege.HURRY;
            if (u.role == 3) {
                if (now >= u.leap
                        && distance > 3
                        && distance < 6.5
                        && !blocked(at.clone().add(dir.clone().multiply(1.2)))) {
                    // An assassin closes the last few blocks in one leap.
                    speed = Math.min(2.4, distance - 1.4);
                    u.leap = now + 16;
                    center.getWorld().spawnParticle(Particle.CLOUD, at.clone().add(0, .3, 0), 6, .2, .1, .2, .02);
                    center.getWorld().playSound(at, Sound.ENTITY_BREEZE_SLIDE, .6f, 1.3f);
                    u.puppet.act(Breed.Act.LEAP, now);
                } else if (distance > 4) {
                    // Otherwise it circles round to the side instead of walking straight in.
                    dir.add(new org.bukkit.util.Vector(-dir.getZ(), 0, dir.getX()).multiply(.7 * u.flank))
                            .normalize();
                }
            }
            if (ranged && distance < 5) speed = -speed;
            else if (distance < (ranged ? 7 : u.raider ? Siege.HOLD : 1.6)) speed = 0;
            boolean waiting = Crowd.waits(u.role)
                    && !u.raider
                    && distance < Crowd.NEAR
                    && distance > .3
                    && (!turn || now < u.ready - 2);
            Location next = at.clone().add(dir.clone().multiply(speed));
            if (waiting) {
                double[] step = Crowd.circle(dir.getX(), dir.getZ(), distance, u.flank);
                next = at.clone().add(step[0], 0, step[1]);
                // Something is in the way: go round the other side from now on.
                if (outside(next) || blocked(next)) u.flank = -u.flank;
            }
            for (Unit other : units)
                if (other != u) {
                    var away = at.toVector().subtract(other.model.getLocation().toVector());
                    if (away.lengthSquared() < 1.6) next.add(away.multiply(.24));
                }
            if (outside(next))
                next = at.clone()
                        .add(center.toVector()
                                .subtract(at.toVector())
                                .normalize()
                                .multiply(.7));
            if (heart != null) next = round(u, at, next);
            if (blocked(next) && !blocked(at)) {
                // Slide along a pillar or wall instead of stopping in front of it. A unit that somehow stands
                // inside a block is let through, so it can walk out again.
                Location alongX = at.clone().add(next.getX() - at.getX(), 0, 0);
                Location alongZ = at.clone().add(0, 0, next.getZ() - at.getZ());
                next = !blocked(alongX) ? alongX : !blocked(alongZ) ? alongZ : at.clone();
            }
            next.setYaw(u.turned(goal, next));
            next.setPitch(0);
            u.moveTo(next);
        }
        units.removeIf(u -> {
            if (u.thief != null && u.thief.gone()) {
                escape(u, now);
                return true;
            }
            if (u.hp > 0) return false;
            bury(u);
            return true;
        });
        for (Unit u : units) u.animate(now, now <= u.held);
    }
}
