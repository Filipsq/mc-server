package pl.mchosting.server.lowy;

/** Tundra: a canyon of blue ice with a ship frozen in it, igloos, spikes of ice and northern lights over the snow. */
final class LandTundra implements Land {

    private static final Noise NOISE = new Noise(1010);
    private static final int LAKE_X = -3;
    private static final int LAKE_Z = 58;

    private static double bend(double z) {
        return 3.5 * Math.sin(z / 14 + .8);
    }

    private static double lake(int x, int z) {
        return Math.hypot((x - LAKE_X) / 1.25, (z - LAKE_Z) / 1.7) + 1.2 * NOISE.at(x, z, 5);
    }

    @Override
    public int height(int x, int z) {
        double land = 1.5 + 1.4 * NOISE.at(x, z, 9);
        double foot = Math.abs(x - bend(z)) - 18 - 3.4 * NOISE.at(x < 0 ? 0 : 60, z, 7);
        // The ship lies in a bay of the ice.
        if (x > 0) foot -= 8 * (1 - Noise.rise(Math.abs(z - 55), 11, 17));
        if (foot > 0) land += 9 * Noise.rise(foot, 0, 1.4) + 6 * Noise.rise(foot, 3, 4.6) + 2.4 * NOISE.at(x, z, 4);
        if (Math.abs(x) == LandCanvas.SIDE) land = Math.max(land, 13 + 2 * NOISE.at(x, z, 6));
        land = Math.min(land, Math.max(0, (lake(x, z) - 8) * .7) + (Math.abs(x) > 26 ? 13 : 0));
        land = LandMeadow.pad(land, x, z, -17, 22, 4, 2);
        land = LandMeadow.pad(land, x, z, -16, 34, 4, 2);
        if (z < 5) land = Math.min(land, Math.max(1, (Math.abs(x) - 16) * 1.4));
        return (int) Math.round(Math.clamp(land, 0, Math.abs(x) <= LandCanvas.OPEN_SIDE ? 3 : 20));
    }

    @Override
    public String biome() {
        return "ice_spikes";
    }

    @Override
    public void draw(LandCanvas c) {
        c.ground(this, (x, y, z, depth, top) -> {
            boolean cliff = c.slope(x, z) > 2;
            double spot = NOISE.at(x, y * 2.2, z, 7);
            if (cliff && depth > 0) return spot > .25 ? "blue_ice" : spot > -.3 ? "packed_ice" : "snow_block";
            return depth > 1 ? "packed_ice" : "snow_block";
        });
        c.walls((side, y, z) -> y <= c.top(side * LandCanvas.SIDE, z) ? "packed_ice" : LandCanvas.SKY);
        c.ceiling((x, y, z) -> LandCanvas.SKY);
        c.gate(
                LandCanvas.Arch.pointed(20, 5, 28),
                26,
                "blue_ice",
                "sea_lantern",
                "packed_ice",
                "snow_block",
                "packed_ice",
                "blue_ice");
        ice(c);
        arch(c, 26);
        LandHouses.ship(
                c,
                19,
                0,
                56,
                .24,
                .13,
                25,
                new LandHouses.Ship("dark_oak_planks", "spruce_planks", "oak_planks", "white_wool", .16));
        drift(c);
        igloo(c, -17, 22, 4.4);
        igloo(c, -16, 34, 3.6);
        for (double[] spike : new double[][] {
            {-22, 46, 19, 3},
            {14, 15, 12, 2.2},
            {22, 26, 21, 3.2},
            {-19, 72, 23, 3.4},
            {-13, 79, 10, 2},
            {15, 77, 16, 2.6},
            {23, 35, 11, 2},
            {-24, 10, 15, 2.6},
            {13, 36, 7, 1.6},
            {-13, 50, 6, 1.5},
            {-24, 60, 12, 2.2}
        }) spike(c, spike);
        lights(c);
        for (int[] pole : new int[][] {{-6, 14}, {4, 30}, {-7, 44}, {7, 74}}) {
            int y = c.top(pole[0], pole[1]);
            c.box(pole[0], y + 1, pole[1], pole[0], y + 2, pole[1], "spruce_fence");
            c.set(pole[0], y + 3, pole[1], "soul_lantern");
        }
        c.meadow(
                4,
                (x, z) -> NOISE.at(x, z, 7) > -.1 && lake(x, z) > 8,
                "snow[layers=2]",
                "snow[layers=1]",
                "snow[layers=3]",
                "snow[layers=4]");
    }

    private static void ice(LandCanvas c) {
        for (int x = -LandCanvas.SIDE; x <= LandCanvas.SIDE; x++) {
            for (int z = 3; z < LandCanvas.DEPTH; z++) {
                if (c.top(x, z) > 0) continue;
                double crack = Math.abs(NOISE.at(x, z, 5));
                c.set(
                        x,
                        0,
                        z,
                        crack < .07
                                ? "light_blue_stained_glass"
                                : NOISE.at(x + 50, z, 4) > .25 ? "blue_ice" : "packed_ice");
                c.set(x, -1, z, "blue_ice");
            }
        }
    }

    /** An arch of ice that the wind has left standing over the way. */
    private static void arch(LandCanvas c, int z) {
        double[][] line = {
            {-25, 6, z - 3}, {-15, 16, z - 1}, {-2, 20.5, z}, {12, 18.5, z + 1}, {20, 12, z + 2}, {25, 3, z + 3}
        };
        for (double t = 0; t <= 1; t += .008) {
            double[] at = LandCanvas.along(line, t);
            double size = 2.1 + 2.2 * LandCanvas.square(2 * t - 1);
            c.blob(at[0], at[1], at[2], size, size * .9, size * 1.4, .5, "packed_ice", "packed_ice", "blue_ice");
        }
        for (int x = -20; x <= 20; x++) {
            for (int dz = -3; dz <= 3; dz++) {
                for (int y = 26; y > 14; y--) {
                    if (c.get(x, y, z + dz) == null) continue;
                    c.set(x, y + 1, z + dz, "snow[layers=3]");
                    c.set(x, y, z + dz, "snow_block");
                    break;
                }
            }
        }
        for (int i = 0; i < 26; i++)
            icicle(c, -17 + c.random.nextInt(34), z - 2 + c.random.nextInt(5), 1 + c.random.nextInt(3));
    }

    private static void icicle(LandCanvas c, int x, int z, int length) {
        for (int y = 15; y < 26; y++) {
            if (c.get(x, y, z) == null || c.get(x, y - 1, z) != null) continue;
            for (int i = 1; i <= length; i++) c.set(x, y - i, z, i == length ? "light_blue_stained_glass" : "blue_ice");
            return;
        }
    }

    private static void spike(LandCanvas c, double[] at) {
        int y = c.top((int) at[0], (int) at[1]);
        double lean = c.random(-1.6, 1.6);
        for (int h = -1; h <= at[2]; h++) {
            double part = Math.max(0, h) / at[2];
            double radius = at[3] * Math.pow(1 - part, .8) + .25;
            c.blob(
                    at[0] + lean * part,
                    y + h,
                    at[1] + lean * .5 * part,
                    radius,
                    .5,
                    radius,
                    .4,
                    h % 5 == 0 ? "blue_ice" : "packed_ice");
        }
    }

    /** Snow the wind has piled up against the ship. */
    private static void drift(LandCanvas c) {
        for (int z = 42; z <= 70; z++) {
            for (int x = 12; x <= LandCanvas.SIDE; x++) {
                double high = 1.2 + 2.3 * NOISE.at(x, z, 6) + 1.6 * (1 - Noise.rise(Math.abs(x - 14), 0, 4));
                for (int y = c.top(x, z) + 1; y <= high; y++) c.add(x, y, z, "snow_block");
            }
        }
    }

    private static void igloo(LandCanvas c, int x, int z, double radius) {
        int y = c.top(x, z);
        int reach = (int) Math.ceil(radius);
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach - 3; dz <= reach; dz++) {
                for (int h = 1; h <= reach; h++) {
                    double far = Math.sqrt(dx * dx + dz * dz + h * h);
                    boolean tunnel = dz < 0 && Math.abs(dx) <= 1 && h <= 2;
                    boolean porch = dz < -radius + 1 && Math.abs(dx) <= 2 && h <= 3;
                    if (tunnel) c.set(x + dx, y + h, z + dz, LandCanvas.AIR);
                    else if (porch) c.set(x + dx, y + h, z + dz, "snow_block");
                    else if (far <= radius + .2 && far > radius - .9)
                        c.set(
                                x + dx,
                                y + h,
                                z + dz,
                                h == 2 && Math.abs(dz) < 1
                                        ? "light_blue_stained_glass"
                                        : h % 2 == 0 ? "packed_ice" : "snow_block");
                }
            }
        }
        c.set(x, y + 1, z + 1, "campfire[lit=true]");
        c.set(x + 3, y + 1, z - reach - 1, "soul_lantern");
        c.box(x, y + reach + 1, z, x, y + reach + 3, z, "spruce_fence");
        c.box(x + 1, y + reach + 2, z, x + 2, y + reach + 3, z, "red_wool");
    }

    /** Ribbons of light high up, one colour running into the next. */
    private static void lights(LandCanvas c) {
        String[] colors = {
            "lime_stained_glass",
            "green_stained_glass",
            "cyan_stained_glass",
            "light_blue_stained_glass",
            "purple_stained_glass",
            "magenta_stained_glass"
        };
        for (int ribbon = 0; ribbon < 3; ribbon++) {
            for (double z = 3; z < LandCanvas.DEPTH; z += .5) {
                double x = -14 + ribbon * 14 + 6 * Math.sin(z / 9 + ribbon * 2) + 2.5 * Math.sin(z / 3.7 + ribbon);
                double strength = c.noise.at(z, ribbon * 50, 9);
                if (strength < -.3) continue;
                int high = 3 + (int) (3 * (strength + .3));
                for (int h = 0; h < high; h++) {
                    int color =
                            Math.min(colors.length - 1, h + (int) Math.floor(1.2 + 1.2 * Math.sin(z / 14 + ribbon)));
                    c.set((int) Math.round(x), 26 + ribbon + h, (int) z, colors[color]);
                }
            }
        }
    }
}
