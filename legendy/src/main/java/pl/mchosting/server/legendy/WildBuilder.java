package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Wilds.noise;
import static pl.mchosting.server.legendy.Wilds.random;

import pl.mchosting.server.legendy.Wilds.Cave;
import pl.mchosting.server.legendy.Wilds.Shape;

/**
 * Builds one room: ground, cliffs, caves, pillars, plants and a landmark, all in the style of its region. Every
 * dungeon and every room of it gets other numbers, so no two look the same, but the flat ground, the caves and the
 * pillars always stand where {@link Wilds} and {@link Vault} say, because the fight relies on them.
 */
final class WildBuilder {
    private final WildCanvas c = new WildCanvas();
    private final WildTheme theme;
    private final Shape shape;
    private final int region, variant, seed;

    private WildBuilder(int level, Shape shape, int variant) {
        this.shape = shape;
        this.variant = variant;
        region = level / 5;
        theme = WildTheme.of(region);
        seed = level * 100 + shape.ordinal() * 40 + variant;
    }

    /** The lowest layer under the ground of an ordinary room. */
    static final int FLOOR = -4;

    static WildCanvas build(int level, Shape shape, int variant) {
        if (shape == Shape.SHELF) return FrostLair.build(level);
        if (shape == Shape.CRATER) return CraterLair.build(level);
        if (shape == Shape.SUMMIT) return SummitLair.build(level);
        if (shape == Shape.CAMP) return CampLair.build(level);
        if (shape == Shape.COURT) return CourtLair.build(level);
        if (shape == Shape.REEF) return ReefLair.build(level);
        if (shape == Shape.GLADE) return GladeLair.build(level);
        if (shape == Shape.SHRINE) return ShrineLair.build(level);
        if (shape == Shape.CAVERN) return CavernLair.build(level);
        if (shape == Shape.RUINS) return RuinsLair.build(level);
        WildBuilder b = new WildBuilder(level, shape, variant);
        b.land();
        b.landmark();
        b.woods();
        b.caves();
        if (shape == Shape.HALL) b.pillars();
        b.plants();
        b.light();
        return b.c;
    }

    /** Distance from the open ground, with a ragged edge: the cliffs only ever step back, never in. */
    private double edge(int x, int z) {
        double d = shape.edge(x, z);
        double ragged = 2.6 * noise(x, z, 6, seed + 1);
        return d <= 0 ? d : d - ragged;
    }

    /** Height of the cliffs, or 0 on the open ground. */
    private int height(int x, int z) {
        double d = edge(x, z);
        if (d <= 0) return 0;
        // The old round rooms stand 48 blocks apart, so their hills are lower and end sooner.
        double reach = shape == Shape.ROUND ? 6 : 10;
        double climb = Math.min(1, d / reach);
        double hills = noise(x, z, 11, seed + 2) * .65 + noise(x, z, 5, seed + 3) * .35;
        // Lower behind the party, highest straight ahead, so the entrance looks into the room.
        double north = 1 - .28 * Math.clamp(z / 20.0, -1, 1);
        double h = theme.steep() + climb * (theme.tall() - theme.steep()) * (.45 + hills) * north;
        // Ledges: rock breaks in steps.
        double ledge = 3 * Math.floor(h / 3) + Math.min(3, 1.6 * (h - 3 * Math.floor(h / 3)));
        for (Cave cave : shape.dens())
            if (cave.covers(x, z, 2.5)) ledge = Math.max(ledge, 7 + 2 * noise(x, z, 4, seed + 4));
        // The landmark stands on a hill of its own.
        if (shape != Shape.ROUND) {
            double hill = 1 - Math.hypot(x / 15.0, (z - landmarkZ()) / 9.0);
            if (hill > 0) ledge = Math.max(ledge, Math.min(LANDMARK, 6 + 16 * hill));
        }
        return Math.max(2, (int) ledge);
    }

    /** Height of the hill under the landmark. */
    private static final int LANDMARK = 11;

    private int landmarkZ() {
        return shape == Shape.HALL ? -31 : -28;
    }

    private void land() {
        for (int x = -WildCanvas.HALF_X; x < WildCanvas.HALF_X; x++)
            for (int z = -WildCanvas.HALF_Z; z < WildCanvas.HALF_Z; z++) {
                if (shape == Shape.ROUND && Math.abs(z) > 24) continue;
                int top = height(x, z);
                c.fill(FLOOR, -1, x, z, "stone");
                if (top == 0) {
                    c.set(x, 0, z, ground(x, z));
                    continue;
                }
                for (int h = 0; h <= top; h++) c.set(x, h, z, rock(x, h, z));
                boolean ledge = height(x, z - 1) >= top || height(x, z + 1) >= top || edge(x, z) > 2;
                if (ledge) c.set(x, top, z, crust(x, z));
            }
    }

    private String ground(int x, int z) {
        if (shape == Shape.HALL)
            for (int[] nest : Vault.NESTS) {
                double r = Math.hypot(x - nest[0], z + nest[1]) + .7 * random(x, z, seed + 5);
                if (r < 1.8) return theme.burrow()[0];
                if (r < 3) return theme.burrow()[1];
            }
        double bend = 3 * (noise(z, 0, 9, seed + 6) - .5) * (shape == Shape.HALL ? 1.6 : .6);
        double way = Math.abs(x - bend);
        // The path fades out at its edges.
        if (way + 1.6 * random(x, z, seed + 7) < 2.7)
            return WildTheme.pick(theme.path(), .25 * random(x, z, seed + 8) + .75 * noise(x, z, 4, seed + 8));
        if (shape != Shape.HALL) {
            double r = Math.hypot(x, z);
            if (r > 7.6 && r < 8.7) return theme.path()[0];
            if (r > 11.2 && random(x, z, seed + 9) < .7) return theme.path()[2];
        }
        // Broad patches with slightly frayed edges; the rare last block shows only where the noise peaks.
        double patch = noise(x, z, 8, seed + 10) * .7 + noise(x, z, 4, seed + 27) * .3;
        return WildTheme.pick(theme.floor(), Math.clamp(1.7 * patch - .32 + .08 * random(x, z, seed + 11), 0, 1));
    }

    private String rock(int x, int h, int z) {
        String[] rock = theme.rock();
        // Layers that wave a little, broken up by single blocks of another kind.
        if (random(x * 3 + h, z * 5 - h, seed + 12) < .05)
            return rock[(int) (random(x, z + 31 * h, seed + 13) * rock.length)];
        int layer = (int) Math.floor((h + 3.5 * noise(x, z, 12, seed + 14)) / 2.5);
        return rock[Math.floorMod(layer, rock.length)];
    }

    private String crust(int x, int z) {
        return WildTheme.pick(theme.crust(), .85 * noise(x, z, 6, seed + 15) + .15 * random(x, z, seed + 16));
    }

    /** Carves the tunnels, frames their mouths and leaves a lamp in each chamber. */
    private void caves() {
        for (Cave cave : shape.dens()) {
            for (int x = -WildCanvas.HALF_X; x < WildCanvas.HALF_X; x++)
                for (int z = -WildCanvas.HALF_Z; z < WildCanvas.HALF_Z; z++) {
                    if (!cave.covers(x, z, 0)) continue;
                    double in = cave.in(x, z), aside = cave.aside(x, z);
                    double chamber = Math.hypot(in - cave.length(), aside);
                    int roof = chamber <= Wilds.CHAMBER ? 5 - (int) (chamber / 2) : aside > 1.5 ? 3 : 4;
                    c.fill(1, roof, x, z, WildCanvas.AIR);
                    c.set(x, 0, z, WildTheme.pick(theme.burrow(), random(x, z, seed + 17)));
                    if (in > 1.5 && c.air(x, roof + 1, z)) c.set(x, roof + 1, z, rock(x, roof + 1, z));
                }
            mouth(cave);
            // Nobody has time to look around in a challenge, so those caves are only for the enemies.
            if (shape == Shape.ROUND) gate(cave);
            int x = (int) Math.round(cave.axisX(cave.length() + 3)),
                    z = (int) Math.round(cave.axisZ(cave.length() + 3));
            c.set(x, 4, z, theme.lamp());
            int side = (int) Wilds.HALF_WIDTH + 1;
            for (int s : new int[] {-side, side})
                c.set((int) cave.axisX(6) + s * cave.dz(), 3, (int) cave.axisZ(6) + s * cave.dx(), theme.lamp());
        }
    }

    private void gate(Cave cave) {
        for (int s = -2; s <= 2; s++)
            c.fill(
                    1,
                    4,
                    cave.x() + Wilds.GATE * cave.dx() + s * cave.dz(),
                    cave.z() + Wilds.GATE * cave.dz() + s * cave.dx(),
                    "barrier");
    }

    /** Two posts and a beam, standing just inside the edge of the cliff. */
    private void mouth(Cave cave) {
        for (int in = 1; in <= 2; in++) {
            int x = cave.x() + in * cave.dx(), z = cave.z() + in * cave.dz();
            for (int s = -3; s <= 3; s++) {
                int px = x + s * cave.dz(), pz = z + s * cave.dx();
                if (in == 2 && Math.abs(s) == 3) continue;
                if (Math.abs(s) == 3) c.fill(0, 5, px, pz, post());
                else if (in == 1) {
                    c.fill(1, 4, px, pz, WildCanvas.AIR);
                    c.set(px, 5, pz, beam(cave.dx() != 0 ? "z" : "x"));
                } else if (c.air(px, 5, pz)) c.set(px, 5, pz, rock(px, 5, pz));
            }
            if (in == 1) for (int s : new int[] {-3, 3}) c.set(x + s * cave.dz(), 6, z + s * cave.dx(), theme.lamp());
        }
    }

    private String post() {
        return beam("y");
    }

    private String beam(String axis) {
        String frame = theme.frame();
        return frame.endsWith("_log") || frame.endsWith("_pillar") || frame.endsWith("basalt")
                ? frame + "[axis=" + axis + "]"
                : frame;
    }

    /** The pillars of a hall (see {@link Vault#obstacle}): trunks, ruins, crystals or columns, some broken. */
    private void pillars() {
        for (int x = -Vault.HALF_X; x <= Vault.HALF_X; x++)
            for (int z = -Vault.HALF_Z; z <= Vault.HALF_Z; z++) {
                if (!Vault.obstacle(variant, Math.abs(x), Math.abs(z))) continue;
                // The four blocks of one pillar share its corner, so they get the same height.
                int u = x - (Vault.obstacle(variant, Math.abs(x - 1), Math.abs(z)) ? 1 : 0);
                int v = z;
                while (Vault.obstacle(variant, Math.abs(x), Math.abs(v - 1))) v--;
                int top = 3 + (int) (5 * random(u, v, seed + 18));
                boolean corner = x == u && z == v;
                for (int h = 0; h <= top; h++) c.set(x, h, z, h == top && corner ? theme.lamp() : pillar(x, h, z, top));
                if (corner && top > 4) WildFlora.crown(c, region, x, top, z, seed);
            }
    }

    private String pillar(int x, int h, int z, int top) {
        return switch (region) {
            case 1 -> h % 3 == 1 ? "chiseled_sandstone" : "cut_sandstone";
            case 2 -> h == top ? "snow_block" : h > 2 ? "blue_ice" : "packed_ice";
            case 3 -> h % 3 == 0 ? "dark_prismarine" : "prismarine_bricks";
            case 7 -> h > 2 ? "amethyst_block" : "smooth_basalt";
            case 8 -> h == 1 || h == top ? "chiseled_quartz_block" : "quartz_pillar[axis=y]";
            case 9 -> random(x, z + h, seed + 19) < .25 ? "crying_obsidian" : "obsidian";
            default -> post();
        };
    }

    /** Trees and rocks on the cliffs: one try per 6 by 6 blocks, kept off the mouths of the caves. */
    private void woods() {
        int step = 6;
        for (int i = -WildCanvas.HALF_X / step; i <= WildCanvas.HALF_X / step; i++)
            for (int j = -WildCanvas.HALF_Z / step; j <= WildCanvas.HALF_Z / step; j++) {
                int x = i * step + (int) (random(i, j, seed + 20) * step),
                        z = j * step + (int) (random(j, i, seed + 21) * step);
                double d = edge(x, z);
                if (d < 2 || shape == Shape.ROUND && (d > 9 || Math.abs(z) > 21)) continue;
                boolean mouth = false;
                for (Cave cave : shape.dens()) mouth |= cave.in(x, z) < 6 && cave.aside(x, z) < 5 && cave.in(x, z) > -4;
                if (mouth || random(i, j, seed + 22) < .22) continue;
                // The middle of the north side belongs to the landmark.
                if (shape != Shape.ROUND && z < -18 && Math.abs(x) < 9) continue;
                int top = c.top(x, z);
                if (top < 1) continue;
                WildFlora.grow(c, region, x, top, z, random(j, i, seed + 23), seed + i * 31 + j);
            }
    }

    private void landmark() {
        if (shape == Shape.ROUND) return;
        WildFlora.landmark(c, region, landmarkZ(), LANDMARK, seed);
    }

    /** Grass and flowers. Few on the ground, so they never hide the marks of an attack. */
    private void plants() {
        String[] plants = theme.plants();
        if (plants.length == 0) return;
        boolean soft = region != 7 && region != 9;
        for (int x = -WildCanvas.HALF_X; x < WildCanvas.HALF_X; x++)
            for (int z = -WildCanvas.HALF_Z; z < WildCanvas.HALF_Z; z++) {
                double d = edge(x, z);
                int top = d <= 0 ? 0 : c.top(x, z);
                if (top < 0 || top > 30 || !c.air(x, top + 1, z)) continue;
                double wild = noise(x, z, 4, seed + 24);
                double share = d > 0 ? .3 * wild : d > -5 ? .22 * wild : .06 * wild;
                if (d <= 0 && (!soft || shape != Shape.HALL && d < -3)) continue;
                if (!soft) share *= .4;
                if (random(x, z, seed + 25) >= share || !fertile(c.get(x, top, z))) continue;
                String plant = plants[(int) (random(z, x, seed + 26) * plants.length)];
                c.set(x, top + 1, z, plant);
            }
    }

    private boolean fertile(String soil) {
        return switch (region) {
            case 0, 6 -> soil.equals("grass_block") || soil.equals("moss_block") || soil.equals("podzol");
            case 1 -> soil.equals("sand") || soil.equals("red_sand");
            case 4 -> soil.equals("mycelium") || soil.equals("podzol");
            case 5 -> soil.equals("netherrack") || soil.equals("blackstone") && variant % 2 == 0;
            case 7 -> soil.equals("smooth_basalt") || soil.equals("calcite");
            default -> soil.startsWith("end_stone") || soil.equals("obsidian");
        };
    }

    /** Invisible lights over the ground and in the caves, so a fight is never in the dark. */
    private void light() {
        for (int x = -36; x <= 36; x += 6)
            for (int z = -40; z <= 40; z += 6) {
                if (shape == Shape.ROUND && Math.abs(z) > 22) continue;
                int top = c.top(x, z);
                if (edge(x, z) <= 0) c.add(x, 4, z, "light[level=14]");
                else if (top > 0) c.add(x, top + 2, z, "light[level=11]");
            }
        for (Cave cave : shape.dens())
            for (int in : new int[] {3, 8, cave.length()})
                c.add((int) cave.axisX(in), 3, (int) cave.axisZ(in), "light[level=9]");
    }
}
