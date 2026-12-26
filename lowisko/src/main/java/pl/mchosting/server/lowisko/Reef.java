package pl.mchosting.server.lowisko;

import java.util.List;

/**
 * Koralowa Zatoka: a warm lagoon inside a ring of reef with two wide gaps, islets with palms, gardens of coral, a
 * {@link StiltVillage} in the middle and a {@link Turtle} of stone that hides a cave.
 */
final class Reef implements Isle {

    static final int X = Island.ZATOKA.x;
    static final int Z = Island.ZATOKA.z;

    private static final int SEA = Harbour.SEA;
    private static final int DECK = Harbour.DECK;

    /** How far from the middle this isle has any ground of its own. */
    private static final int REACH = 88;

    /** The ways into the lagoon as angles from the middle: towards the port and towards the volcano. */
    private static final double[] GAPS = {Math.atan2(-150, 270), Math.atan2(20, -370)};

    /** Sand above the water: the middle, the half sizes and the height. */
    private static final double[][] ISLETS = {
        {5, 43, 33, 15, 6.5},
        {-33, 47, 13, 8, 3},
        {48, 25, 12, 10, 3.4},
        {28, -56, 12, 7, 3},
        {-60, 28, 8, 7, 2.6},
        {60, 1, 7, 6, 2.4},
        {-9, -60, 11, 6, 2.6}
    };

    private static final String[] CORALS = {"tube", "brain", "bubble", "fire", "horn"};

    @Override
    public int height(int x, int z) {
        int dx = x - X;
        int dz = z - Z;
        if (Math.abs(dx) > REACH || Math.abs(dz) > REACH) {
            return NONE;
        }
        double away = Math.hypot(dx, dz);
        if (away > REACH) {
            return NONE;
        }
        double from = away - ring(dx, dz);
        double lagoon = SEA - 7.5 + Harbour.noise(x, z, 9, 201) * 3;
        double top = from < 0 ? lagoon : 40;
        double flat = 5 + Harbour.noise(x, z, 11, 202) * 5;
        double slope = from < 0 ? 7 : 13;
        double part = Site.smooth(1 - (Math.abs(from) - flat) / slope) * channel(dx, dz);
        double reef = SEA - 2.4 + Harbour.noise(x, z, 5, 203) * 2.6;
        top += (reef - top) * part;
        if (from >= 0 && part <= 0) {
            top = NONE;
        }
        for (double[] islet : ISLETS) {
            double out = Math.hypot((dx - islet[0]) / islet[2], (dz - islet[1]) / islet[3])
                    + (Harbour.noise(x, z, 6, 204) - 0.5) * 0.22;
            double rise = out < 1
                    ? SEA + islet[4] * Math.pow(1 - out * out, 0.8)
                    : SEA - (out - 1) * Math.min(islet[2], islet[3]) * 0.55;
            top = Math.max(top, rise);
        }
        return (int) Math.floor(top);
    }

    /** How far from the middle the ring of the reef lies in the direction of a place. */
    private static double ring(int dx, int dz) {
        double angle = Math.atan2(dz, dx);
        return 62 + 4.5 * Math.sin(angle * 3 + 1) + 2.5 * Math.sin(angle * 5 + 2);
    }

    /** From 0 in the two ways through the reef to 1 beside them. */
    private static double channel(int dx, int dz) {
        double free = 1;
        for (double gap : GAPS) {
            double along = dx * Math.cos(gap) + dz * Math.sin(gap);
            double beside = Math.abs(dz * Math.cos(gap) - dx * Math.sin(gap));
            if (along > 0) {
                free = Math.min(free, Site.smooth((beside - 13) / 7));
            }
        }
        return free;
    }

    @Override
    public String ground(int x, int y, int z, int top) {
        return top >= SEA + 4 && y < top ? "dirt" : y > top - 3 ? "sand" : "sandstone";
    }

    @Override
    public void build(Plan plan) {
        Site site = new Site(plan, X, Z);
        shores(site);
        gardens(site);
        heads(site);
        palms(site);
        Turtle.build(site);
        StiltVillage.build(site);
        camp(site);
    }

    /** Grass on the high ground of the islets, and what the sea has thrown on their beaches. */
    private static void shores(Site site) {
        for (int dx = -REACH; dx <= REACH; dx++) {
            for (int dz = -REACH; dz <= REACH; dz++) {
                int top = site.floor(dx, dz);
                if (top < SEA + 1 || Math.hypot(dx, dz) > REACH) {
                    continue;
                }
                double roll = Harbour.chance(X + dx, Z + dz, 211);
                double green = Harbour.noise(X + dx, Z + dz, 5, 212);
                if (top >= SEA + 4 || top == SEA + 3 && green > 0.5) {
                    site.set(dx, top, dz, "grass_block[snowy=false]");
                    if (roll < 0.2) {
                        site.set(dx, top + 1, dz, "short_grass");
                    } else if (roll < 0.3) {
                        site.set(dx, top + 1, dz, "fern");
                    } else if (roll < 0.36) {
                        site.set(dx, top + 1, dz, roll < 0.32 ? "pink_tulip" : roll < 0.34 ? "orange_tulip" : "allium");
                    } else if (roll > 0.965) {
                        bush(site, dx, top + 1, dz);
                    }
                } else if (roll < 0.012) {
                    site.set(dx, top + 1, dz, "dead_bush");
                } else if (roll > 0.93 && green > 0.6) {
                    site.set(dx, top, dz, "smooth_sandstone");
                }
            }
        }
    }

    private static void bush(Site site, int dx, int y, int dz) {
        String leaf = Harbour.chance(X + dx, Z + dz, 213) < 0.4
                ? "flowering_azalea_leaves[persistent=true]"
                : "jungle_leaves[persistent=true]";
        site.set(dx, y, dz, leaf);
        for (int[] way : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            if (site.floor(dx + way[0], dz + way[1]) == y - 1
                    && Harbour.chance(X + dx + way[0], Z + dz + way[1], 214) < 0.6) {
                site.set(dx + way[0], y, dz + way[1], leaf);
            }
        }
    }

    /** Coral of one colour beside coral of another, all over the reef and in patches on the floor of the lagoon. */
    private static void gardens(Site site) {
        for (int dx = -REACH; dx <= REACH; dx++) {
            for (int dz = -REACH; dz <= REACH; dz++) {
                int top = site.floor(dx, dz);
                int x = X + dx;
                int z = Z + dz;
                double from = Math.hypot(dx, dz) - ring(dx, dz);
                if (top > SEA - 1 || top < SEA - 13 || from > 24) {
                    continue;
                }
                double field = Harbour.noise(x, z, 9, 221) + (Math.abs(from) < 13 ? 0.22 : 0);
                double roll = Harbour.chance(x, z, 222);
                boolean room = top <= SEA - 2;
                if (field > 0.55 && roll < 0.62) {
                    String kind = Site.patch(x, z, 5, 223, CORALS);
                    site.set(dx, top, dz, kind + "_coral_block");
                    if (room && roll < 0.36) {
                        site.set(dx, top + 1, dz, kind + (roll < 0.2 ? "_coral" : "_coral_fan") + "[waterlogged=true]");
                    }
                } else if (room && roll < 0.1) {
                    site.set(dx, top + 1, dz, "seagrass");
                } else if (room && roll > 0.985) {
                    site.set(dx, top + 1, dz, "sea_pickle[pickles=3,waterlogged=true]");
                } else if (roll > 0.93) {
                    site.set(dx, top, dz, "smooth_sandstone");
                }
            }
        }
    }

    /** Big heads and branches of coral; those on the ring break the water, those in the lagoon stay deep. */
    private static void heads(Site site) {
        for (int cellX = -10; cellX <= 10; cellX++) {
            for (int cellZ = -10; cellZ <= 10; cellZ++) {
                int dx = cellX * 8 + (int) (Harbour.chance(cellX, cellZ, 231) * 6);
                int dz = cellZ * 8 + (int) (Harbour.chance(cellX, cellZ, 232) * 6);
                double from = Math.hypot(dx, dz) - ring(dx, dz);
                double luck = Harbour.chance(cellX, cellZ, 233);
                int top = site.floor(dx, dz);
                if (top > SEA - 1 || from > 18 || channel(dx, dz) < 1) {
                    continue;
                }
                String kind = CORALS[(int) (Harbour.chance(cellX, cellZ, 234) * 5)];
                String other = CORALS[(int) (Harbour.chance(cellX, cellZ, 235) * 5)];
                if (from > -9 && luck < 0.62) {
                    tree(site, dx, top, dz, SEA + 1 + (int) (luck * 6), kind, other);
                } else if (from <= -9 && luck < 0.3 && Math.hypot(dx, dz) > 14) {
                    double wide = 1.6 + luck * 5;
                    site.lump(dx, top, dz, wide, 2.4, wide, Site.of(kind + "_coral_block"));
                }
            }
        }
    }

    /** A coral like a small tree: a stem and two or three round plates, the highest one above the water. */
    private static void tree(Site site, int dx, int floor, int dz, int top, String stem, String plate) {
        site.box(dx, floor + 1, dz, dx, top, dz, stem + "_coral_block");
        site.round(dx, top, dz, 0, 1.5 + Harbour.chance(X + dx, Z + dz, 236) * 1.2, plate + "_coral_block");
        int second = top - 2;
        if (second > floor + 1) {
            site.round(dx + 1, second, dz - 1, 0, 1.6, stem + "_coral_block");
        }
        int third = top - 4;
        if (third > floor + 1) {
            site.round(dx - 1, third, dz + 1, 0, 2.3, plate + "_coral_block");
        }
    }

    private static void palms(Site site) {
        int[][] palms = {
            {-6, 37, 11, -4, -3}, {-1, 33, 9, 2, -4}, {17, 35, 12, 4, -3}, {24, 40, 10, 4, 1}, {30, 45, 8, 4, 2},
            {20, 47, 13, 1, 3}, {8, 50, 11, -2, 4}, {-10, 49, 12, -3, 3}, {-18, 45, 9, -4, 1}, {-34, 46, 10, -4, -2},
            {-29, 49, 8, 3, 2}, {-38, 49, 7, -3, 2}, {47, 24, 11, 4, -3}, {52, 28, 9, 3, 3}, {43, 28, 8, -4, 1},
            {27, -56, 10, -3, 3}, {33, -57, 8, 4, 1}, {-61, 28, 9, -3, -2}, {60, 1, 9, 3, 2}, {-10, -60, 10, -3, -2},
            {-5, -61, 7, 4, 1}
        };
        for (int[] palm : palms) {
            site.palm(palm[0], palm[1], palm[2], palm[3], palm[4]);
        }
    }

    /** The beach where the village sits by the fire at night. */
    private static void camp(Site site) {
        int fireX = -13;
        int fireZ = 34;
        int ground = SEA + 1;
        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                if (Math.hypot(dx / 7.0, dz / 6.0) <= 1) {
                    level(site, fireX + dx, fireZ + dz, ground);
                }
            }
        }
        site.set(fireX, ground + 1, fireZ, "campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]");
        for (int[] stone : new int[][] {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}}) {
            site.set(
                    fireX + stone[0],
                    ground + 1,
                    fireZ + stone[1],
                    Plan.slab(stone[0] == stone[1] ? "cobblestone" : "mossy_cobblestone", false));
        }
        site.box(fireX - 1, ground + 1, fireZ + 3, fireX + 1, ground + 1, fireZ + 3, "jungle_log[axis=x]");
        site.box(fireX - 1, ground + 1, fireZ - 3, fireX + 1, ground + 1, fireZ - 3, "jungle_log[axis=x]");
        site.box(fireX - 4, ground + 1, fireZ - 1, fireX - 4, ground + 1, fireZ + 1, "jungle_log[axis=z]");
        for (int[] torch : new int[][] {{5, 3}, {5, -3}, {-5, -3}, {-5, 3}}) {
            site.box(
                    fireX + torch[0],
                    ground + 1,
                    fireZ + torch[1],
                    fireX + torch[0],
                    ground + 2,
                    fireZ + torch[1],
                    "bamboo_fence");
            site.set(fireX + torch[0], ground + 3, fireZ + torch[1], "torch");
        }
        // A canoe pulled up the sand.
        for (int along = 0; along <= 6; along++) {
            int dx = fireX - 5 + along;
            int dz = fireZ - 7;
            boolean end = along == 0 || along == 6;
            level(site, dx, dz, ground);
            site.set(dx, ground + 1, dz, end ? "jungle_planks" : Plan.slab("jungle", false));
            if (!end) {
                for (int side : new int[] {-1, 1}) {
                    level(site, dx, dz + side, ground);
                    site.set(
                            dx,
                            ground + 1,
                            dz + side,
                            along % 2 == 0 ? "stripped_jungle_log[axis=x]" : "jungle_planks");
                }
            }
        }
    }

    /** Makes the ground of a column end at {@code top}. */
    static void level(Site site, int dx, int dz, int top) {
        int now = site.floor(dx, dz);
        for (int y = Math.min(now, top); y <= Math.max(now, top) + 1; y++) {
            site.set(dx, y, dz, y <= top ? "sand" : "air");
        }
    }

    @Override
    public List<Dock> docks() {
        return List.of(new Dock(Island.ZATOKA, X + 20.5, DECK + 1, Z - 0.5, 180, X + 20.5, Z - 7.5, -90));
    }

    @Override
    public List<Stand> stands() {
        return StiltVillage.stands();
    }

    @Override
    public List<Harbour.Place> fishing() {
        return List.of(
                new Harbour.Place("end of the plank pier", X + 38.5, DECK + 1, Z + 0.5, -90),
                new Harbour.Place("south side of the market deck", X + 6.5, DECK + 1, Z + 7.5, -45),
                new Harbour.Place("porch of the hut in the north", X + 8.5, DECK + 1, Z - 30.5, 180),
                new Harbour.Place("beach by the fire", X - 21.5, SEA + 1, Z + 31.5, 125));
    }

    @Override
    public List<Sight> sights() {
        return List.of(
                new Sight(Island.ZATOKA.id(), Island.ZATOKA.label, Mark.WYSPA, X, Z, 105, 150),
                new Sight("kamienny_zolw", "Grota Kamiennego Żółwia", Mark.SKARB, X - 36, Z - 34, 9, 80),
                new Sight("plaza_ognisk", "Plaża z Ogniskiem", Mark.SKALA, X - 13, Z + 34, 8, 50));
    }
}
