package pl.mchosting.server.lowisko;

import java.util.List;

/** The small places between the islands: wrecks, rocks and everything else that makes a voyage worth looking around. */
final class OpenSea implements Isle {

    private static final int SEA = Harbour.SEA;

    /**
     * A shoal that carries one of the places: its middle and half sizes, how high it rises above the water, how steeply
     * it falls under it, and its material.
     */
    record Bank(int x, int z, double wide, double deep, double tall, double fall, String top) {}

    private static final List<Bank> BANKS =
            List.of(NearSea.BONES, NearSea.LIGHT, NearSea.RING, NearSea.ICE, FarSea.CASTAWAY, FarSea.MUSHROOMS);

    private static Bank bank(int x, int z) {
        for (Bank bank : BANKS) {
            if (Math.abs(x - bank.x) < bank.wide * 2.6 + 8 && Math.abs(z - bank.z) < bank.deep * 2.6 + 8) {
                return bank;
            }
        }
        return null;
    }

    @Override
    public int height(int x, int z) {
        Bank bank = bank(x, z);
        if (bank == null) {
            return NONE;
        }
        double out = Math.hypot((x - bank.x) / bank.wide, (z - bank.z) / bank.deep)
                + (Harbour.noise(x, z, 5, 301) - 0.5) * 0.3;
        double rise = out < 1
                ? bank.tall * Math.pow(1 - out * out, 0.8)
                : (1 - out) * Math.min(bank.wide, bank.deep) * bank.fall;
        return rise < -18 ? NONE : SEA + (int) Math.floor(rise);
    }

    @Override
    public String ground(int x, int y, int z, int top) {
        String kind = bank(x, z).top;
        if (kind.equals("sand")) {
            return y == top ? "sand" : "sandstone";
        }
        if (top > SEA && (kind.equals("grass") || kind.equals("mycelium"))) {
            return y < top ? "dirt" : kind.equals("grass") ? "grass_block[snowy=false]" : "mycelium[snowy=false]";
        }
        return kind.equals("ice") ? "packed_ice" : Plan.rock(x, z, y);
    }

    @Override
    public void build(Plan plan) {
        wreck(plan, -55, -22);
        arch(plan, -52, 27);
        NearSea.build(plan);
        FarSea.build(plan);
    }

    @Override
    public List<Stand> stands() {
        return List.of(FarSea.PIRATE);
    }

    @Override
    public List<Sight> sights() {
        return List.of(
                new Sight("wrak_kutra", "Rozbity kuter", Mark.WRAK, -55, -22, 24, 40),
                new Sight("luk", "Skalny Łuk", Mark.SKALA, -52, 27, 24, 40),
                new Sight("szkielet", "Szkielet Olbrzyma", Mark.SKALA, NearSea.BONES.x, NearSea.BONES.z, 30, 60),
                new Sight(
                        "krzywa_latarnia", "Krzywa Latarnia", Mark.LATARNIA, NearSea.LIGHT.x, NearSea.LIGHT.z, 28, 70),
                new Sight("trzy_siostry", "Trzy Siostry", Mark.SKALA, NearSea.SISTERS_X, NearSea.SISTERS_Z, 30, 60),
                new Sight("kamienny_krag", "Szepczące Kamienie", Mark.RUINY, NearSea.RING.x, NearSea.RING.z, 28, 70),
                new Sight("lodowa_gora", "Statek w Lodzie", Mark.WRAK, NearSea.ICE.x, NearSea.ICE.z, 32, 90),
                new Sight("rozbitek", "Wyspa Rozbitka", Mark.SKALA, FarSea.CASTAWAY.x, FarSea.CASTAWAY.z, 26, 50),
                new Sight("balon", "Rozbity Balon", Mark.WRAK, FarSea.BALLOON_X, FarSea.BALLOON_Z, 28, 80),
                new Sight("piraci", "Tratwa Piratów", Mark.SKARB, FarSea.PIRATES_X, FarSea.PIRATES_Z, 26, 250),
                new Sight("grzyby", "Grzybowa Wyspa", Mark.SKALA, FarSea.MUSHROOMS.x, FarSea.MUSHROOMS.z, 34, 200),
                new Sight("dymiace_skaly", "Dymiące Kominy", Mark.SKALA, FarSea.SMOKERS_X, FarSea.SMOKERS_Z, 30, 350),
                new Sight("otchlan", "Czarna Otchłań", Mark.WIR, Sea.ABYSS_X, Sea.ABYSS_Z, 62, 1500),
                new Sight("reka", "Ręka z Głębin", Mark.RUINY, FarSea.HAND_X, FarSea.HAND_Z, 28, 700),
                new Sight("statek_widmo", "Statek Widmo", Mark.WRAK, FarSea.GHOST_X, FarSea.GHOST_Z, 32, 800));
    }

    /** A cutter that ran onto a shoal: its bow in the air, its stern drowned, and a lamp still on in the wheelhouse. */
    private static void wreck(Plan plan, int x, int z) {
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -10; dz <= 8; dz++) {
                int top = SEA - 3 - (int) (Math.hypot(dx, dz * 0.7) * 0.9);
                for (int y = Sea.floor(x + dx, z + dz) + 1; y <= top; y++) {
                    plan.set(x + dx, y, z + dz, Plan.rock(x + dx, z + dz, y));
                }
            }
        }
        // The rocks it ran onto.
        for (int[] rock : new int[][] {{-3, -10, 4, 6}, {3, -11, 3, 5}, {7, -7, 3, 4}}) {
            plan.boulder(
                    x + rock[0],
                    SEA - 2,
                    z + rock[1],
                    rock[2],
                    rock[3],
                    Sea.floor(x + rock[0], z + rock[1]) + 1,
                    rock[2] + rock[3]);
        }
        for (int along = -9; along <= 8; along++) {
            int half = (int) Math.round(3.3 * Math.sqrt(1 - Math.pow(Math.abs(along) / 9.6, 2.4)));
            int low = lift(along) - 2;
            boolean rib = Math.floorMod(along, 4) == 0;
            for (int across = -half; across <= half; across++) {
                int side = x + across;
                boolean edge = Math.abs(across) == half || along == -9 || along == 8;
                double worn = Harbour.chance(across, along, 74);
                plan.set(side, SEA + low, z + along, "dark_oak_planks");
                if (!edge) {
                    boolean board = worn < 0.8 || along >= 1 && along <= 5;
                    plan.box(
                            side,
                            SEA + low + 1,
                            z + along,
                            side,
                            SEA + low + 4,
                            z + along,
                            along > 5 ? "water" : "air");
                    plan.set(side, SEA + low + 2, z + along, board ? "spruce_planks" : "air");
                    continue;
                }
                // A hole on the side of the pier, through which one looks into the hold.
                boolean hole = across > 0 && along >= -5 && along <= -2;
                plan.set(side, SEA + low + 1, z + along, hole && along > -5 ? "air" : "red_terracotta");
                plan.set(side, SEA + low + 2, z + along, hole && !rib ? "air" : rib ? RIB : "white_concrete");
                plan.set(side, SEA + low + 3, z + along, rib ? RIB : worn < 0.25 ? "spruce_planks" : "white_concrete");
                if (rib || worn < 0.6 || along < -6) {
                    plan.set(side, SEA + low + 4, z + along, "stripped_dark_oak_log[axis=z]");
                }
            }
        }
        plan.set(x + 1, SEA + lift(-3) - 1, z - 3, Plan.lantern(false));
        plan.set(x, SEA + lift(-4) - 1, z - 4, "barrel[facing=up,open=false]");
        house(plan, x, z);
        // The mast leans to the port; the last rags of its sail hang from the yard.
        for (int h = 0; h <= 14; h++) {
            plan.set(x + h / 4, SEA + lift(-1) + h, z - 1, "stripped_spruce_log[axis=y]");
            if (h % 4 == 3) {
                plan.set(x + h / 4 + 1, SEA + lift(-1) + h, z - 1, "stripped_spruce_log[axis=y]");
            }
        }
        plan.set(x + 3, SEA + lift(-1) + 15, z - 1, Plan.lantern(false));
        int yard = SEA + lift(-1) + 11;
        int[] rags = {2, 4, 5, 3, 0, 0, 0, 1, 4, 3, 1};
        for (int at = 0; at < rags.length; at++) {
            // One end of the yard has come down.
            int here = yard + 2 - at / 2;
            plan.set(x + 3, here, z - 6 + at, "stripped_spruce_log[axis=z]");
            for (int down = 1; down <= rags[at]; down++) {
                plan.set(x + 3, here - down, z - 6 + at, down % 4 == 2 ? "red_wool" : "white_wool");
            }
        }
        // What the crew has left behind, and the light that somebody has put up to warn the others.
        for (int[] barrel : new int[][] {{8, 1}, {9, 2}, {-6, 6}}) {
            plan.set(x + barrel[0], SEA, z + barrel[1], "barrel[facing=up,open=false]");
        }
        int rock = SEA + 6;
        while (!Joins.solid(plan.at(x - 3, rock, z - 11))) {
            rock--;
        }
        plan.box(x - 3, rock + 1, z - 11, x - 3, rock + 3, z - 11, "spruce_fence");
        plan.set(x - 3, rock + 4, z - 11, Plan.lantern(false));
    }

    private static final String RIB = "stripped_dark_oak_log[axis=y]";

    /** How far the hull of the wreck stands up: the bow in the north is out of the water, the stern under it. */
    private static int lift(int along) {
        return (int) Math.round(-along * 0.45);
    }

    /** The wheelhouse, as crooked as the rest. */
    private static void house(Plan plan, int x, int z) {
        for (int along = 1; along <= 5; along++) {
            int deck = SEA + lift(along);
            for (int across = -2; across <= 2; across++) {
                boolean edge = Math.abs(across) == 2 || along == 1 || along == 5;
                boolean corner = Math.abs(across) == 2 && (along == 1 || along == 5);
                boolean door = across == 0 && along == 1;
                for (int h = 1; h <= 4; h++) {
                    String wall = corner
                            ? RIB
                            : h == 3 && (across == 0 || along == 3)
                                    ? "ochre_froglight[axis=y]"
                                    : h == 1 ? "red_terracotta" : "white_concrete";
                    plan.set(x + across, deck + h, z + along, edge && !(door && h < 3) ? wall : "air");
                }
            }
            plan.box(x - 3, deck + 5, z + along, x + 3, deck + 5, z + along, Plan.slab("dark_oak", false));
        }
        plan.box(x - 1, SEA + lift(4) + 5, z + 4, x - 1, SEA + lift(4) + 7, z + 4, "polished_blackstone");
    }

    /** A gate of rock west of the pier: the sun goes down behind it, and a race goes through it. */
    private static void arch(Plan plan, int x, int z) {
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -10; dz <= 11; dz++) {
                double shape = 1 - Math.pow(Math.abs(dz - 0.5) / 11.2, 2.2);
                double rough = (Harbour.noise(x + dx, z + dz, 4, 77) - 0.5) * 3.4;
                double thick = 3 + dz * 0.08 + rough * 0.5;
                if (shape <= 0 || Math.abs(dx) > thick) {
                    continue;
                }
                double round = 1 - Math.pow(Math.abs(dx) / (thick + 1.4), 2) * 0.5;
                int top = SEA + (int) Math.round(13.5 * Math.pow(shape, 0.6) * round + rough * 0.5 - dz * 0.1);
                int floor = Sea.floor(x + dx, z + dz);
                for (int y = floor + 1; y <= top; y++) {
                    // Under the water it stands on two plain legs; above it the gate is worn away in layers.
                    boolean wet = y < SEA;
                    double open = wet
                            ? Math.sqrt((SEA + 7 - y) / 0.35)
                            : y < SEA + 9
                                    ? (4.7 + Harbour.noise(y, dx + dz / 8 * 9, 3, 78) * 0.7)
                                            * Math.sqrt(1 - Math.pow((y - SEA) / 9.5, 2))
                                    : 0;
                    double out = wet
                            ? 3
                            : thick * (1.12 - 0.026 * (y - SEA)) + (Harbour.noise(x + dz, y * 2, 4, 83) - 0.5) * 1.8;
                    if (Math.abs(dz) < open || Math.abs(dx) > out && (wet || y < top - 1)) {
                        continue;
                    }
                    boolean band = Math.floorMod(y + (int) (Harbour.noise(x + dx, z + dz, 6, 79) * 3), 6) == 0;
                    boolean green = y == top && top > SEA + 6;
                    plan.set(
                            x + dx,
                            y,
                            z + dz,
                            green
                                    ? Harbour.noise(x + dx, z + dz, 3, 80) > 0.62
                                            ? "moss_block"
                                            : "grass_block[snowy=false]"
                                    : band && !wet ? "tuff" : Plan.rock(x + dx, z + dz, y));
                }
                double roll = Harbour.chance(x + dx, z + dz, 76);
                if (top > SEA + 6 && roll < 0.42) {
                    plan.set(
                            x + dx,
                            top + 1,
                            z + dz,
                            roll < 0.22
                                    ? "short_grass"
                                    : roll < 0.3
                                            ? "fern"
                                            : roll < 0.37 ? "cornflower" : "flowering_azalea_leaves[persistent=true]");
                }
            }
        }
        // Two lanterns in the gate, and roots that have grown through its roof.
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                int roof = SEA + 5;
                while (roof < SEA + 14 && !Joins.solid(plan.at(x + dx, roof, z + dz))) {
                    roof++;
                }
                if (roof < SEA + 7 || roof == SEA + 14) {
                    continue;
                }
                if (dx == 0 && (dz == -2 || dz == 2)) {
                    int down = dz < 0 ? 1 : 2;
                    plan.box(x, roof - down, z + dz, x, roof - 1, z + dz, "iron_chain[axis=y,waterlogged=false]");
                    plan.set(x, roof - down - 1, z + dz, Plan.lantern(true));
                } else if (Harbour.chance(x + dx, z + dz, 81) < 0.4) {
                    plan.set(x + dx, roof - 1, z + dz, "hanging_roots[waterlogged=false]");
                }
            }
        }
        needle(plan, x - 4, z + 18, 2.1, 8);
        Shore.spruce(plan, x, peak(plan, x, z + 7), z + 7, 7);
        Shore.spruce(plan, x - 1, peak(plan, x - 1, z - 8), z - 8, 5);
        lookout(plan, x, z);
    }

    /** The highest rock or grass of a column of the gate. */
    private static int peak(Plan plan, int x, int z) {
        int top = SEA + 20;
        while (!Joins.solid(plan.at(x, top, z))) {
            top--;
        }
        return top;
    }

    /** A single rock that the waves have left standing. */
    private static void needle(Plan plan, int x, int z, double wide, int tall) {
        int reach = (int) Math.ceil(wide) + 1;
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                int floor = Sea.floor(x + dx, z + dz);
                int highest = floor;
                for (int y = floor + 1; y <= SEA + tall; y++) {
                    double part = Math.max(0, (y - SEA) / (double) tall);
                    double here = wide * (1.05 - 0.45 * part) + (Harbour.noise(x + dx + y, z + dz, 3, 82) - 0.5) * 1.6;
                    if (Math.hypot(dx, dz) <= here) {
                        plan.set(x + dx, y, z + dz, Plan.rock(x + dx, z + dz, y));
                        highest = y;
                    }
                }
                if (highest > SEA + tall / 2) {
                    plan.set(x + dx, highest, z + dz, "moss_block");
                }
            }
        }
        plan.set(x, SEA + tall + 1, z, "flowering_azalea_leaves[persistent=true]");
    }

    /** A ladder out of the water and, on top, a seat with a view of the sunset. */
    private static void lookout(Plan plan, int x, int z) {
        int seat = peak(plan, x - 1, z);
        plan.box(x - 1, seat + 1, z - 1, x - 1, seat + 3, z + 1, "air");
        plan.box(x, seat + 1, z - 1, x, seat + 3, z + 1, "air");
        plan.box(x - 1, seat, z - 1, x, seat, z + 1, "grass_block[snowy=false]");
        plan.set(x - 1, seat + 1, z - 1, Plan.stairs("spruce", "east", false, false));
        plan.set(x - 1, seat + 1, z, Plan.stairs("spruce", "east", false, false));
        plan.set(x - 1, seat + 1, z + 1, "barrel[facing=up,open=false]");
        plan.set(x - 1, seat + 2, z + 1, Plan.lantern(false));
        int foot = z - 9;
        int top = peak(plan, x + 1, foot + 1);
        plan.pile(x + 1, foot, top, "cobblestone");
        for (int y = SEA - 1; y <= top; y++) {
            plan.set(x + 1, y, foot - 1, Plan.ladder("north", y <= SEA));
        }
        // The way from the ladder up to the seat stays free of leaves.
        for (int at = foot; at < z; at++) {
            for (int side = x; side <= x + 1; side++) {
                int ground = peak(plan, side, at);
                plan.box(side, ground + 1, at, side, ground + 3, at, "air");
            }
        }
        for (int y = SEA - 1; y <= top + 3; y++) {
            for (int out = foot - 3; out <= foot - 2; out++) {
                plan.set(x + 1, y, out, y <= SEA ? "water" : "air");
            }
        }
    }
}
