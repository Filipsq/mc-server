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

    /** A broken hull on a shoal north-west of the pier, its bow in the air. */
    private static void wreck(Plan plan, int x, int z) {
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -8; dz <= 8; dz++) {
                int top = SEA - 3 - (int) (Math.hypot(dx, dz * 0.7) * 0.9);
                for (int y = Sea.floor(x + dx, z + dz) + 1; y <= top; y++) {
                    plan.set(x + dx, y, z + dz, Plan.rock(x + dx, z + dz, y));
                }
            }
        }
        for (int along = -7; along <= 7; along++) {
            int half = (int) Math.round(2.4 * Math.sqrt(1 - Math.pow(along / 8.0, 2)));
            int lift = (int) Math.round(-along * 0.45);
            for (int across = -half; across <= half; across++) {
                boolean edge = Math.abs(across) == half || Math.abs(along) == 7;
                plan.set(x + across, SEA - 2 + lift, z + along, "dark_oak_planks");
                if (edge) {
                    boolean rib = along % 3 == 0;
                    plan.set(
                            x + across,
                            SEA - 1 + lift,
                            z + along,
                            rib ? "stripped_dark_oak_log[axis=y]" : "dark_oak_planks");
                    plan.set(
                            x + across, SEA + lift, z + along, rib ? "stripped_dark_oak_log[axis=y]" : "spruce_planks");
                    if (rib || Harbour.chance(across, along, 74) < 0.5) {
                        plan.set(
                                x + across,
                                SEA + 1 + lift,
                                z + along,
                                rib ? "stripped_dark_oak_log[axis=y]" : "dark_oak_planks");
                    }
                }
            }
        }
        for (int h = 0; h <= 9; h++) {
            plan.set(x + h / 3, SEA - 1 + h, z + 1, "stripped_spruce_log[axis=y]");
            plan.set(x + (h + 1) / 3, SEA - 1 + h, z + 1, "stripped_spruce_log[axis=y]");
        }
        plan.box(x + 2, SEA + 6, z - 1, x + 2, SEA + 6, z + 3, "spruce_fence");
    }

    /** A wall of rock with a hole worn through it, south-west of the pier. */
    private static void arch(Plan plan, int x, int z) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -10; dz <= 10; dz++) {
                double shape = 1 - Math.pow(dz / 10.5, 2);
                if (shape <= 0) {
                    continue;
                }
                int top = SEA
                        + (int) (12 * Math.sqrt(shape) * (1 - dx * dx / 13.0 * 0.6)
                                + Harbour.chance(x + dx, z + dz, 75) * 1.5)
                        - 1;
                for (int y = Sea.floor(x + dx, z + dz) + 1; y <= top; y++) {
                    boolean hole = y < SEA + 7 - dz * dz * 0.35;
                    if (!hole) {
                        plan.set(
                                x + dx,
                                y,
                                z + dz,
                                y == top && top > SEA + 7 ? "grass_block[snowy=false]" : Plan.rock(x + dx, z + dz, y));
                    }
                }
                if (top > SEA + 8 && Harbour.chance(x + dx, z + dz, 76) < 0.3) {
                    plan.set(x + dx, top + 1, z + dz, "short_grass");
                }
            }
        }
        Shore.spruce(plan, x, SEA + 9, z + 6, 5);
    }
}
