package pl.mchosting.server.lowy;

/** Buildings and bridges for the zones of the tunnel. */
final class LandHouses {

    private LandHouses() {}

    /**
     * What a house is built of.
     *
     * @param stairs the wood or stone of the roof's stairs, like {@code dark_oak}
     * @param ridge the full block along the top of the roof
     */
    record House(String post, String wall, String stairs, String ridge, String window, String stone) {}

    /** The highest ground under a rectangle: where a house on a slope has its floor. */
    static int floor(LandCanvas c, int x1, int z1, int x2, int z2) {
        int y = LandCanvas.DEEPEST;
        for (int x = x1; x <= x2; x++) {
            for (int z = z1; z <= z2; z++) y = Math.max(y, c.top(x, z));
        }
        return y;
    }

    /** Clears a rectangle down to its floor and fills the ground under it. */
    static int site(LandCanvas c, int x1, int z1, int x2, int z2, int high, String stone) {
        int y = floor(c, x1, z1, x2, z2);
        for (int x = x1; x <= x2; x++) {
            for (int z = z1; z <= z2; z++) {
                for (int at = c.top(x, z); at <= y; at++) c.set(x, at, z, stone);
                for (int at = y + 1; at <= y + high; at++) c.set(x, at, z, LandCanvas.AIR);
            }
        }
        return y;
    }

    /**
     * A house with a pitched roof and a door in the wall that looks at the hunters (north). With {@code along} the
     * roof's ridge runs into the tunnel, so its gable is what they see.
     */
    static int house(LandCanvas c, int x1, int z1, int x2, int z2, int walls, boolean along, House h) {
        int y = site(c, x1, z1, x2, z2, walls + 2, h.stone());
        for (int x = x1; x <= x2; x++) {
            for (int z = z1; z <= z2; z++) {
                boolean sideX = x == x1 || x == x2;
                boolean sideZ = z == z1 || z == z2;
                if (!sideX && !sideZ) continue;
                int step = sideX ? z - z1 : x - x1;
                int length = sideX ? z2 - z1 : x2 - x1;
                for (int at = 1; at <= walls; at++) {
                    boolean window = at == 2 && step % 3 == 0 && step > 0 && step < length;
                    c.set(x, y + at, z, sideX && sideZ ? h.post() : window ? h.window() : h.wall());
                }
            }
        }
        roof(c, x1, z1, x2, z2, y + walls + 1, along, h);
        int door = (x1 + x2) / 2;
        c.set(door, y + 1, z1, h.stairs() + "_door[facing=south,half=lower]");
        c.set(door, y + 2, z1, h.stairs() + "_door[facing=south,half=upper]");
        return y;
    }

    /** A pitched roof with its eaves one block out, and the gables under it. */
    static void roof(LandCanvas c, int x1, int z1, int x2, int z2, int y, boolean along, House h) {
        int from = (along ? x1 : z1) - 1;
        int to = (along ? x2 : z2) + 1;
        int first = (along ? z1 : x1) - 1;
        int last = (along ? z2 : x2) + 1;
        for (int i = 0; from + i <= to - i; i++) {
            for (int step = first; step <= last; step++) {
                boolean ridge = from + i == to - i;
                slab(c, along, from + i, y - 1 + i, step, ridge ? h.ridge() : stairs(h, along ? "east" : "south"));
                slab(c, along, to - i, y - 1 + i, step, ridge ? h.ridge() : stairs(h, along ? "west" : "north"));
                if ((step == first + 1 || step == last - 1) && i > 0) {
                    for (int across = from + i + 1; across < to - i; across++) {
                        slab(c, along, across, y - 1 + i, step, h.wall());
                    }
                }
            }
        }
    }

    private static String stairs(House h, String facing) {
        return h.stairs() + "_stairs[facing=" + facing + "]";
    }

    private static void slab(LandCanvas c, boolean along, int across, int y, int step, String block) {
        if (along) c.set(across, y, step, block);
        else c.set(step, y, across, block);
    }

    /** A rope bridge that hangs between two places; its middle sinks {@code sag} blocks. */
    static void ropeBridge(LandCanvas c, int x1, int y1, int x2, int y2, int z, int wide, double sag, String wood) {
        int from = Math.min(x1, x2);
        int to = Math.max(x1, x2);
        int start = x1 < x2 ? y1 : y2;
        int end = x1 < x2 ? y2 : y1;
        for (int x = from; x <= to; x++) {
            double t = (double) (x - from) / Math.max(1, to - from);
            double y = Noise.mix(start, end, t) - sag * 4 * t * (1 - t);
            int block = (int) Math.floor(y);
            boolean high = y - block >= .5;
            for (int dz = 0; dz < wide; dz++) {
                if (c.noise.grain(x, block, z + dz) < .06) continue;
                c.set(x, block, z + dz, wood + "_slab[type=" + (high ? "top" : "bottom") + "]");
            }
            for (int dz : new int[] {0, wide - 1}) {
                if ((x - from) % 3 == 0) c.set(x, block + 1, z + dz, wood + "_fence");
                c.set(x, block + 2, z + dz, (x - from) % 3 == 0 ? wood + "_fence" : "iron_chain[axis=x]");
            }
        }
    }

    /** A pointed tent, open to the hunters. */
    static void tent(LandCanvas c, int x, int z, int half, int deep, String cloth, String stripe) {
        int y = site(c, x - half, z, x + half, z + deep, half + 1, "coarse_dirt");
        for (int dz = 0; dz <= deep; dz++) {
            for (int i = 0; i <= half; i++) {
                String block = dz % 3 == 1 ? stripe : cloth;
                c.set(x - half + i, y + 1 + i, z + dz, block);
                c.set(x + half - i, y + 1 + i, z + dz, block);
                if (dz == deep) c.box(x - half + i, y + 1, z + dz, x + half - i, y + 1 + i, z + dz, cloth);
            }
        }
        for (int at = 1; at <= half + 2; at++) c.set(x, y + at, z - 1, "spruce_fence");
        c.set(x, y + 1, z + 1, "lantern");
    }

    /** A stone column, whole or broken. */
    static void column(LandCanvas c, int x, int z, int high, boolean broken, String base, String shaft) {
        int y = c.top(x, z);
        c.box(x - 1, y, z - 1, x + 1, y + 1, z + 1, base);
        for (int at = 2; at <= high; at++) c.set(x, y + at, z, shaft);
        if (!broken) c.box(x - 1, y + high + 1, z - 1, x + 1, y + high + 1, z + 1, base);
    }

    /** A round hut on a platform around the trunk of a big tree, its door towards the middle of the tunnel. */
    static void treeHouse(LandCanvas c, double x, double y, double z, String floor, String wall, String roof) {
        int by = (int) Math.round(y);
        for (int px = (int) x - 7; px <= x + 7; px++) {
            for (int pz = (int) z - 7; pz <= z + 7; pz++) {
                double far = Math.hypot(px - x, pz - z);
                double way = Math.atan2(pz - z, (px - x) * -Math.signum(x));
                boolean door = Math.abs(way) < .42;
                if (far <= 5.4) c.set(px, by, pz, floor + "_planks");
                if (far > 4.5 && far <= 5.4 && !door) c.set(px, by + 1, pz, floor + "_fence");
                if (far > 2.6 && far <= 3.6 && !door) {
                    boolean window = Math.floorMod((int) Math.round(way * 8 / Math.PI), 4) == 2;
                    c.box(px, by + 1, pz, px, by + 3, pz, wall);
                    if (window) c.set(px, by + 2, pz, "yellow_stained_glass");
                }
                for (int h = 0; h < 5; h++) {
                    if (far <= 4.7 - h && far > 3.2 - h) c.set(px, by + 4 + h, pz, h == 0 ? floor + "_planks" : roof);
                }
                if (far > 4.4 && far <= 5 && c.noise.grain(px, by, pz) < .16)
                    c.set(px, by - 1, pz, "lantern[hanging=true]");
            }
        }
    }

    /** Rock around the room of a machine, so it opens like a cave in a hillside. */
    static void cave(LandCanvas c, String... rock) {
        int side = c.machine;
        for (int z = Lands.MACHINE_Z - 17; z <= Lands.MACHINE_Z + 17; z++) {
            double along = Math.abs(z - Lands.MACHINE_Z);
            double high = 18 - 11 * LandCanvas.square(along / 17) + 2.4 * c.noise.at(z, 5, 4);
            for (int y = Math.min(0, c.top(side * LandCanvas.SIDE, z)); y <= high; y++) {
                double bulge = along < 8
                        ? .3
                        : Math.min(4.5, (along - 7) * .8) * (1 - LandCanvas.square(y / high)) + c.noise.at(z, y, 3);
                for (int x = LandCanvas.WALL - (int) Math.round(Math.max(0, bulge)); x <= LandCanvas.WALL + 3; x++) {
                    c.set(side * x, y, z, c.pickAt(x, y, z, rock));
                }
            }
        }
    }

    /** What a ship is built of; {@code wreck} from 0 to 1 is how much of it is gone. */
    record Ship(String hull, String trim, String deck, String sail, double wreck) {}

    /**
     * A sailing ship with its bow towards {@code turn} (0: into the tunnel, in radians to the east), leaning over by
     * {@code lean}. {@code y} is the height of its keel.
     */
    static void ship(LandCanvas c, double x, double y, double z, double turn, double lean, int length, Ship ship) {
        double half = length / 2.0;
        double beam = length * .17;
        double high = length * .24;
        for (double s = -half; s <= half; s += .5) {
            double part = s / half;
            // The bow is pointed, the stern is wide; both ends rise.
            double width = beam * (part > 0 ? Math.sqrt(1 - Math.pow(part, 2.4)) : 1 - .22 * part * part);
            double rail = high * (1 + .34 * part * part) + (part < -.55 ? 2 : 0);
            double keel = part > .7 ? (part - .7) * high * 1.6 : 0;
            for (double h = keel; h <= rail + 1; h += .5) {
                double side = width * Math.pow(Math.clamp((h - keel + .4) / (high * .62), 0, 1), .55);
                for (double w = -side; w <= side; w += .5) {
                    boolean shell = Math.abs(w) > side - .9 || h < keel + .6;
                    boolean deck = Math.abs(h - rail + 1.5) < .3;
                    if (h > rail - 1.2 && !shell || !shell && !deck) continue;
                    double[] at = afloat(x, y, z, turn, lean, s, h, w);
                    int px = (int) Math.round(at[0]);
                    int py = (int) Math.round(at[1]);
                    int pz = (int) Math.round(at[2]);
                    if (c.noise.at(px, py, pz, 3.4) * .5 + .5 < ship.wreck() && h > keel + 1) continue;
                    boolean band = shell && (h > rail || Math.abs(h - high * .55) < .3);
                    c.set(px, py, pz, deck && !shell ? ship.deck() : band ? ship.trim() : ship.hull());
                }
            }
        }
        for (int mast = -1; mast <= 1; mast++) {
            double s = mast * half * .52 + .4;
            double top = high + length * (mast == 0 ? .82 : .62) * (1 - ship.wreck() * (mast == 1 ? 1.4 : .5));
            for (double h = 1; h <= top; h += .5)
                put(
                        c,
                        afloat(x, y, z, turn, lean, s, h, 0),
                        "stripped_" + ship.hull().replace("_planks", "_log"));
            for (int yard = 0; yard < 2; yard++) {
                double at = high + length * (.3 + .26 * yard) * (mast == 0 ? 1.15 : .9);
                double wide = beam * (1.5 - .45 * yard);
                if (at + 1 > top) continue;
                for (double w = -wide; w <= wide; w += .5) {
                    put(c, afloat(x, y, z, turn, lean, s, at, w), ship.trim());
                    for (double down = .5; down < length * .2; down += .5) {
                        double[] cloth = afloat(
                                x,
                                y,
                                z,
                                turn,
                                lean,
                                s + .4 + 1.6 * Math.sin(down / (length * .2) * Math.PI),
                                at - down,
                                w * (1 + down * .03));
                        if (c.noise.at(cloth[0], cloth[1], cloth[2], 2.4) * .5 + .5 > ship.wreck() * 1.35)
                            put(c, cloth, ship.sail());
                    }
                }
            }
        }
    }

    private static void put(LandCanvas c, double[] at, String block) {
        c.set((int) Math.round(at[0]), (int) Math.round(at[1]), (int) Math.round(at[2]), block);
    }

    /** A spot of a ship: {@code s} along its keel, {@code h} up and {@code w} across. */
    private static double[] afloat(
            double x, double y, double z, double turn, double lean, double s, double h, double w) {
        double across = w * Math.cos(lean) - h * Math.sin(lean);
        double up = h * Math.cos(lean) + w * Math.sin(lean);
        return new double[] {
            x + s * Math.sin(turn) + across * Math.cos(turn), y + up, z + s * Math.cos(turn) - across * Math.sin(turn)
        };
    }

    /** A round tower with a crown of battlements; the upper part of a ruined one is missing on one side. */
    static void keep(
            LandCanvas c, int x, int z, double radius, int height, boolean ruined, String window, String... stone) {
        int y = c.top(x, z);
        int reach = (int) Math.ceil(radius) + 1;
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                double far = Math.hypot(dx, dz);
                double angle = Math.atan2(dz, dx);
                double limit = ruined
                        ? height * (.72 + .28 * Math.sin(angle * 1.5 + 1)) + 2.5 * c.noise.at(x + dx, z + dz, 2)
                        : height;
                for (int h = -3; h <= height + 2; h++) {
                    boolean crown = h > height - 2;
                    double edge = crown ? radius + 1 : radius;
                    if (far > edge + .2 || h > limit) continue;
                    boolean shell = far > edge - (crown ? 1.4 : 1);
                    boolean gap = h > height && Math.floorMod((int) Math.round(angle * radius * 1.1), 3) == 0;
                    boolean slit = h % 6 == 4 && !crown && Math.abs(Math.sin(angle * 2)) < .2;
                    boolean floor = h % 6 == 0;
                    if (!shell && !floor || gap || h > height && !shell) continue;
                    c.set(x + dx, y + h, z + dz, slit ? window : c.pickAt(x + dx, y + h, z + dz, stone));
                }
            }
        }
    }
}
