package pl.mchosting.server.lowy;

import java.util.Map;

/**
 * The building that makes each level of a pen look like nothing else: from the wooden gate of the
 * first one to the northern lights over the last. Drawn as pictures out of letters; they leave
 * the spots of the animals, the aisle, the stairs and the shooting lane free.
 */
final class PenLandmark {

    private static final int GATE = PenBuild.GATE;

    private PenLandmark() {}

    static void raise(PenBuild build, PenStyle style) {
        switch (style) {
            case LAKA -> meadow(build);
            case LAS -> forest(build);
            case SAD -> orchard(build);
            case BURSZTYN -> amberFort(build);
            case MORZE -> reef(build);
            case LOD -> iceCrown(build);
            case OGIEN -> forge(build);
            case KRYSZTAL -> crystalPalace(build);
            case KOSMOS -> citadel(build);
            case AURORA -> aurora(build);
        }
    }

    /** Level 1: hay for the winter, nothing more. */
    private static void meadow(PenBuild b) {
        b.pair(1, 1, 1, "hay_block[axis=x]");
        b.set(1, 2, 1, "hay_block[axis=y]");
    }

    /** Level 2: trees in the corners, a giant mushroom and a gate of logs and leaves. */
    private static void forest(PenBuild b) {
        b.ownGate();
        var key = Map.of(
                'W',
                "dark_oak_log",
                '=',
                "dark_oak_log[axis=x]",
                'o',
                "oak_leaves",
                'd',
                "dark_oak_leaves",
                's',
                "shroomlight");
        b.front(
                GATE,
                1,
                key,
                "....oo.d.......",
                "..oodddoooddo..",
                ".d===========o.",
                "..doWs...sWdo..",
                "....W.....W.d..",
                "....W.....W....",
                "....W.....W....");
        b.front(GATE + 1, 5, key, "...dd...oo.....", "...oo.....dd...");
        // A big oak on the left, a spruce on the right.
        b.column(1, 1, 1, 6, "oak_log");
        b.ball(1.8, 8, 1.8, 3.4, 2.4, 3.4, .35, "oak_leaves");
        b.column(1, 1, 5, 7, "oak_log");
        b.column(13, 1, 1, 12, "spruce_log");
        double[] cone = {2.7, 2.2, 1.5, 2.3, 1.7, 1.1, 1.7, 1.1, .8, .8};
        for (int i = 0; i < cone.length; i++) {
            b.ball(13.5, 4.5 + i, 1.5, cone[i], .6, cone[i], 0, "spruce_leaves");
        }
        b.column(13, 1, 1, 12, "spruce_log");
        // Small ones by the gate, where nobody stands under them.
        b.column(0, 13, 1, 4, "birch_log");
        b.ball(.9, 5.6, 13.4, 2.2, 1.7, 2.2, .3, "birch_leaves");
        b.column(0, 13, 1, 5, "birch_log");
        b.column(14, 12, 1, 3, "dark_oak_log");
        b.ball(13.8, 5, 12.5, 2.3, 1.7, 2.4, .3, "dark_oak_leaves");
        b.column(14, 12, 1, 4, "dark_oak_log");
        // The mushroom behind the aisle.
        b.column(7, 0, 1, 5, "mushroom_stem");
        b.ball(7.5, 4.6, .5, 3.4, 3.1, 3.2, 0, "red_mushroom_block");
        for (int x = 0; x < PenBuild.WIDTH; x++) {
            for (int z = 0; z < 5; z++) {
                for (int y = 1; y <= 4; y++) {
                    if ("red_mushroom_block".equals(b.at(x, y, z))) {
                        b.set(x, y, z, null);
                    }
                }
            }
        }
        b.column(7, 0, 1, 5, "mushroom_stem");
        b.lamp(4);
        yardPosts(b, "dark_oak_log", "dark_oak_log", "shroomlight", "moss_block");
    }

    /** Level 3: a red gate as in a shrine and a pink cloud of cherry trees. */
    private static void orchard(PenBuild b) {
        b.ownGate();
        var key = Map.of(
                'T',
                "deepslate_tiles",
                'R',
                "red_concrete",
                'r',
                "stripped_mangrove_log",
                'G',
                "gold_block",
                'K',
                "polished_blackstone",
                '=',
                "stripped_mangrove_log[axis=x]");
        b.front(
                GATE,
                1,
                key,
                "T.............T",
                "TTTTTTTTTTTTTTT",
                ".=============.",
                "...r...G...r...",
                "..===========..",
                "...r.......r...",
                "...r.......r...",
                "...r.......r...",
                "...K.......K...");
        for (int z : new int[] {GATE - 1, GATE + 1}) {
            b.front(z, 8, key, "T.............T", ".TTTTTTTTTTTTT.");
        }
        b.column(1, 1, 1, 6, "cherry_log");
        b.column(13, 1, 1, 6, "cherry_log");
        b.column(7, 0, 1, 7, "cherry_log");
        b.ball(2.2, 7.6, 1.6, 3.8, 2.3, 3.6, .3, "cherry_leaves");
        b.ball(12.8, 7.6, 1.6, 3.8, 2.3, 3.6, .3, "cherry_leaves");
        b.ball(7.5, 9.2, .8, 4.2, 2.3, 3, .3, "cherry_leaves");
        b.ball(0, 5.6, 7.5, 2, 1.6, 2.6, .3, "cherry_leaves");
        b.ball(15, 5.6, 7.5, 2, 1.6, 2.6, .3, "cherry_leaves");
        b.columns(0, 7, 1, 5, "cherry_log");
        b.lamp(4);
        yardPosts(b, "polished_blackstone", "stripped_mangrove_log", "stripped_mangrove_log", "deepslate_tiles");
        for (int[] at :
                new int[][] {{1, 3}, {3, 1}, {5, 3}, {3, 5}, {9, 1}, {11, 3}, {13, 5}, {9, 5}, {1, 7}, {13, 8}}) {
            b.set(at[0], 1, at[1], "pink_petals[flower_amount=" + (2 + at[0] % 3) + "]");
        }
    }

    /** Level 4: a desert fort of sandstone and amber. */
    private static void amberFort(PenBuild b) {
        b.ownGate();
        var key = Map.of(
                'S',
                "cut_sandstone",
                's',
                "smooth_sandstone",
                'R',
                "resin_bricks",
                'r',
                "chiseled_resin_bricks",
                'a',
                "orange_stained_glass",
                '(',
                "sandstone_stairs[facing=west,half=top]",
                ')',
                "sandstone_stairs[facing=east,half=top]",
                'L',
                "shroomlight");
        b.front(
                GATE,
                1,
                key,
                "...S.S.S.S.S...",
                "...sssssssss...",
                "...SRaRrRaRS...",
                "...sssssssss...",
                "...SS(...)SS...",
                "...SR.....RS...",
                "...SR.....RS...",
                "...SR.....RS...",
                "...RR.....RR...");
        b.front(GATE - 1, 6, key, "...S.S.S.S.S...", "...sssssssss...", "...SRaRrRaRS...", "...sssssssss...");
        b.front(0, 1, key, "..S.S.S.S.S.S..", "..SSSSSSSSSSS..", "..SRRRSRSRRRS..", "..SSSSSSSSSSS..");
        b.sides(0, 1, key, "...S.S.S.S.....", "..SSSSSSSSSS...", "..RRRRRRRRRR...");
        for (int cornerZ : new int[] {0, GATE}) {
            int in = cornerZ == 0 ? 1 : -1;
            for (int y = 1; y <= 6; y++) {
                String wall = y == 1 ? "resin_bricks" : y == 4 ? "smooth_sandstone" : "cut_sandstone";
                b.pair(0, y, cornerZ, wall);
                b.pair(1, y, cornerZ, wall);
                b.pair(0, y, cornerZ + in, wall);
            }
            for (int x = 0; x <= 2; x++) {
                for (int dz = 0; dz <= 2; dz++) {
                    b.pair(x, 7, cornerZ + dz * in, "smooth_sandstone");
                    if ((x + dz) % 2 == 0 && (x != 1 || dz != 1)) {
                        b.pair(x, 8, cornerZ + dz * in, "cut_sandstone");
                    }
                }
            }
            b.pair(1, 8, cornerZ + in, "shroomlight");
            b.pair(1, 9, cornerZ + in, "orange_stained_glass");
            b.pair(1, 10, cornerZ + in, "orange_stained_glass");
        }
        b.lamp(5);
        yardPosts(b, "resin_bricks", "cut_sandstone", "cut_sandstone", "shroomlight", "orange_stained_glass");
    }

    /** Level 5: the bones of a sea monster over a reef. */
    private static void reef(PenBuild b) {
        b.ownGate();
        for (int z : new int[] {2, 5, 8, 11}) {
            double rx = z == 2 ? 5.6 : 7.4;
            double top = z == 2 ? 8 : 10;
            int last = -1;
            for (int d = 0; d <= 7; d++) {
                double k = d / rx;
                int y = k >= 1 ? 1 : (int) Math.round(top * Math.sqrt(1 - k * k));
                if (k < 1.02) {
                    for (int h = Math.max(1, y); h <= Math.max(y, last < 0 ? y : last - 1); h++) {
                        b.pair(7 - d, h, z, "bone_block[axis=" + (d < 4 ? "x" : "y") + "]");
                    }
                    last = y;
                }
                if (d == 7) {
                    for (int h = 1; h < last; h++) {
                        b.pair(0, h, z, "bone_block[axis=y]");
                    }
                }
            }
        }
        for (int z = 1; z <= 12; z++) {
            int y = z <= 2 ? 7 + z / 2 : 10;
            b.set(7, y, z, "bone_block[axis=z]");
            if (z % 3 == 2) {
                b.set(7, y + 1, z, "bone_block");
            }
        }
        var key = Map.of(
                'b',
                "bone_block[axis=x]",
                'B',
                "smooth_quartz",
                'E',
                "black_concrete",
                'e',
                "sea_lantern",
                't',
                "quartz_pillar",
                'n',
                "black_concrete");
        b.front(
                13,
                6,
                key,
                "....bbbbbbb....",
                "...bbbbbbbbb...",
                "...bbbbbbbbb...",
                "...bbbbbbbbb...",
                "....bbbbbbb....");
        b.front(
                14,
                6,
                key,
                "....bbbbbbb....",
                "...bbbbbbbbb...",
                "...bEEbbbEEb...",
                "...bEebbbeEb...",
                "...bbbbbbbbb...");
        b.front(
                15,
                6,
                key,
                "...............",
                "....bbbbbbb....",
                "...b--bbb--b...",
                "...b--bbb--b...",
                "....bbbnbbb....");
        b.front(
                16,
                5,
                key,
                "...............",
                "...............",
                "......bbb......",
                "....bbbnbbb....",
                "....t.t.t.t....");
        String[] coral = {
            "tube_coral_block", "brain_coral_block", "bubble_coral_block", "fire_coral_block", "horn_coral_block"
        };
        int[][] heads = {{1, 1, 3}, {13, 1, 4}, {0, 13, 3}, {14, 13, 2}, {4, 0, 2}, {10, 0, 3}};
        for (int i = 0; i < heads.length; i++) {
            int[] at = heads[i];
            for (int y = 1; y <= at[2]; y++) {
                b.set(at[0], y, at[1], coral[(i + y / 2) % coral.length]);
            }
        }
        b.lamp(5);
        yardPosts(b, "prismarine_bricks", "prismarine_bricks", "sea_lantern", "fire_coral_block");
    }

    /** Level 6: a crown of ice. */
    private static void iceCrown(PenBuild b) {
        b.ownGate();
        var key = Map.of(
                'i',
                "packed_ice",
                'L',
                "blue_ice",
                'q',
                "light_blue_stained_glass",
                'S',
                "sea_lantern",
                'w',
                "white_stained_glass");
        b.front(
                0,
                1,
                key,
                ".......q.......",
                ".......i.......",
                ".......i.......",
                "......iii......",
                "...q..iLi..q...",
                "...i..iLi..i...",
                "...i..iLi..i...",
                "q.iii.iLi.iii.q",
                "i.iLi.iSi.iLi.i",
                "i.iLiiiLiiiLi.i",
                "iiiSiiiLiiiSiii",
                "iLiLiiiLiiiLiLi",
                "iLiiiiiiiiiiiLi",
                "iiiiiiiiiiiiiii",
                "iiiiiiiiiiiiiii");
        b.front(
                1,
                1,
                key,
                ".......q.......",
                "......iii......",
                "......iii......",
                "......iii......",
                "...i..iii..i...",
                "...i..iii..i...",
                "i..i..iii..i..i",
                "i..i..iii..i..i",
                "i..i..iii..i..i");
        b.sides(
                0,
                1,
                key,
                "...............",
                "...q..........q",
                "...i...q......i",
                "...i...i..q..ii",
                "..iii..i..i..ii",
                "..iLi.iii.i..ii",
                "iiiLiiiLiiiiiii");
        b.front(
                GATE,
                1,
                key,
                "...q.......q...",
                "...i..qqq..i...",
                "..ii.iiiii.ii..",
                "..iLiiiSiiiLi..",
                "..iLiw.w.wiLi..",
                "..iii.....iii..",
                "..ii.......ii..",
                "..ii.......ii..",
                "..ii.......ii..");
        b.lamp(4);
        yardPosts(b, "packed_ice", "packed_ice", "packed_ice", "sea_lantern", "light_blue_stained_glass");
    }

    /** Level 7: a forge with two chimneys and an anvil over the gate. */
    private static void forge(PenBuild b) {
        b.ownGate();
        var key = Map.ofEntries(
                Map.entry('b', "polished_blackstone_bricks"),
                Map.entry('B', "blackstone"),
                Map.entry('g', "gilded_blackstone"),
                Map.entry('m', "magma_block"),
                Map.entry('l', "shroomlight"),
                Map.entry('o', "orange_stained_glass"),
                Map.entry('c', "campfire"),
                Map.entry('h', "hay_block"),
                Map.entry('r', "red_nether_bricks"),
                Map.entry('A', "polished_deepslate"),
                Map.entry('I', "iron_block"),
                Map.entry('d', "deepslate_tiles"),
                Map.entry('C', "iron_chain"));
        b.front(
                0,
                1,
                key,
                "..c.........c..",
                ".bbb.......bbb.",
                "..b.........b..",
                "..r.........r..",
                "..b.........b..",
                "..r..rrrrr..r..",
                "..b.rbbbbbr.b..",
                ".brrbbglgbbrrb.",
                ".bbbbllollbbbb.",
                "bbbblloomllbbbb",
                "bbgbllomollbgbb",
                "bbbblmoomllbbbb",
                "bbbbbbbbbbbbbbb",
                "BBBBBBBBBBBBBBB");
        b.sides(0, 1, key, "b......b.......", "bb.....r......b", "bb....rbr....bb", "bbb...bbb....bb");
        for (int z = GATE - 1; z <= GATE + 1; z++) {
            b.front(
                    z,
                    6,
                    key,
                    "..IIIIIIIIIIII.",
                    z == GATE ? "AAAAAAAAAAAAAA." : "...AAAAAAAAAAA.",
                    z == GATE ? "...AAAAAAAAAA.." : "....AAAAAAAA...",
                    ".....AAAAA.....",
                    ".....AAAAA.....",
                    "...AAAAAAAAA...");
        }
        b.front(
                GATE,
                1,
                key,
                "..bbbrrrrrbbb..",
                "..bb..C.C..bb..",
                "..bb.......bb..",
                "..bb.......bb..",
                "..BB.......BB..");
        b.lamp(4);
        yardPosts(
                b,
                "blackstone",
                "polished_blackstone_bricks",
                "polished_blackstone_bricks",
                "shroomlight",
                "iron_trapdoor[facing=north,half=bottom,open=false]");
    }

    /** Level 8: towers of crystal and a rose window over the second floor. */
    private static void crystalPalace(PenBuild b) {
        var key = Map.ofEntries(
                Map.entry('p', "purpur_block"),
                Map.entry('P', "purpur_pillar"),
                Map.entry('a', "amethyst_block"),
                Map.entry('m', "magenta_stained_glass"),
                Map.entry('v', "purple_stained_glass"),
                Map.entry('k', "pink_stained_glass"),
                Map.entry('w', "white_stained_glass"),
                Map.entry('q', "calcite"),
                Map.entry('L', "pearlescent_froglight"),
                Map.entry('(', "purpur_stairs[facing=west,half=top]"),
                Map.entry(')', "purpur_stairs[facing=east,half=top]"));
        b.front(
                0,
                8,
                key,
                ".......v.......",
                "......aLa......",
                ".....pavap.....",
                "....pmmkmmp....",
                "...pmkkwkkmp...",
                "...pmkwLwkmp...",
                "...pmkkwkkmp...",
                "...ppmmkmmpp...",
                "...ppppppppp...");
        towers(b, "purpur_pillar", "purpur_block", 11);
        for (int z : new int[] {0, GATE}) {
            int in = z == 0 ? 1 : -1;
            b.pair(0, 12, z, "amethyst_block");
            b.pair(1, 12, z, "amethyst_block");
            b.pair(0, 12, z + in, "amethyst_block");
            b.pair(1, 12, z + in, "amethyst_block");
            b.pair(0, 13, z, "purple_stained_glass");
            b.pair(1, 13, z, "magenta_stained_glass");
            b.pair(0, 13, z + in, "magenta_stained_glass");
            b.pair(1, 13, z + in, "purple_stained_glass");
            b.pair(0, 14, z, "magenta_stained_glass");
            b.pair(1, 14, z, "pink_stained_glass");
            b.pair(0, 14, z + in, "pink_stained_glass");
            b.pair(1, 14, z + in, "magenta_stained_glass");
            b.pair(1, 15, z + in, "pink_stained_glass");
            b.pair(0, 15, z, "amethyst_block");
            b.pair(0, 16, z, "purple_stained_glass");
            b.pair(0, 17, z, "end_rod[facing=up]");
        }
        b.ownGate();
        b.front(
                GATE,
                1,
                key,
                "p)...(pap)...(p",
                ")....pavap....(",
                ".....av.va.....",
                ".....P...P.....",
                ".....P...P.....",
                ".....a...a.....");
        b.lamp(5);
        yardPosts(b, "purpur_block", "purpur_pillar", "purpur_pillar", "amethyst_block", "magenta_stained_glass");
    }

    /** Level 9: a planet with its ring over the citadel. */
    private static void citadel(PenBuild b) {
        towers(b, "polished_deepslate", "obsidian", 10);
        for (int z : new int[] {0, GATE}) {
            b.pair(0, 11, z, "ochre_froglight");
            b.pair(0, 12, z, "end_rod[facing=up]");
        }
        String[] bands = {
            "purple_concrete",
            "magenta_concrete",
            "pink_concrete",
            "magenta_concrete",
            "purple_concrete",
            "blue_concrete",
            "purple_concrete"
        };
        for (int dy = -3; dy <= 3; dy++) {
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    if (dx * dx + dy * dy + dz * dz <= 10.5) {
                        b.set(7 + dx, 15 + dy, 5 + dz, bands[dy + 3]);
                    }
                }
            }
        }
        for (int x = 0; x < PenBuild.WIDTH; x++) {
            for (int z = 0; z < PenBuild.DEPTH; z++) {
                double far = Math.hypot(x - 7, (z - 5) * 1.35);
                if (far >= 5.2 && far <= 7.2) {
                    int y = 15 + (int) Math.round((x - 7) * .36);
                    b.set(x, y, z, far > 6.3 ? "yellow_stained_glass" : "ochre_froglight");
                }
            }
        }
        b.ownGate();
        var key = Map.of('O', "obsidian", 'c', "crying_obsidian", 'L', "ochre_froglight", 'v', "purple_stained_glass");
        b.front(
                GATE,
                1,
                key,
                ".....OcLcO.....",
                "....Oc...cO....",
                "....c.....c....",
                "....L.....L....",
                "....c.....c....",
                "....Oc...cO....");
        b.lamp(5);
        yardPosts(b, "obsidian", "polished_deepslate", "polished_deepslate", "ochre_froglight", "end_rod[facing=up]");
    }

    /** Level 10: a white temple under the northern lights. */
    private static void aurora(PenBuild b) {
        towers(b, "quartz_pillar", "smooth_quartz", 13);
        for (int z : new int[] {0, GATE}) {
            b.pair(0, 14, z, "pearlescent_froglight");
            b.pair(0, 15, z, "end_rod[facing=up]");
        }
        b.ownGate();
        var key = Map.of(
                'q',
                "quartz_pillar",
                's',
                "smooth_quartz",
                'L',
                "pearlescent_froglight",
                '(',
                "quartz_stairs[facing=west,half=top]",
                ')',
                "quartz_stairs[facing=east,half=top]");
        b.front(
                GATE,
                1,
                key,
                ".)...(sLs)...(.",
                ".....)s.s(.....",
                ".....q...q.....",
                ".....q...q.....",
                ".....q...q.....",
                ".....s...s.....");
        String[] lights = {
            "lime_stained_glass",
            "cyan_stained_glass",
            "light_blue_stained_glass",
            "blue_stained_glass",
            "purple_stained_glass",
            "magenta_stained_glass"
        };
        for (int curtain = 0; curtain < 2; curtain++) {
            for (int x = 0; x < PenBuild.WIDTH; x++) {
                int z = (int) Math.round(curtain * 4 + 2 + 1.8 * Math.sin(x / 2.1 + curtain * 2));
                int from = 13 + (int) Math.round(1.2 * Math.sin(x / 2.7 + curtain));
                for (int dy = 0; dy < lights.length; dy++) {
                    b.set(x, from + dy + curtain, z, lights[dy]);
                }
            }
        }
        b.lamp(5);
        yardPosts(b, "smooth_quartz", "quartz_pillar", "quartz_pillar", "pearlescent_froglight", "end_rod[facing=up]");
    }

    /** The two posts where the yard opens to the plaza, from the ground up; bought lanterns stand on them. */
    private static void yardPosts(PenBuild b, String... blocks) {
        for (int i = 0; i < blocks.length; i++) {
            b.pair(0, i + 1, PenBuild.DEPTH - 1, blocks[i]);
        }
        boolean lamp = b.has(PenDecor.LATARNIE) && !blocks[blocks.length - 1].contains("rod");
        if (lamp) {
            b.pair(0, blocks.length + 1, PenBuild.DEPTH - 1, "lantern");
        }
    }

    /** Towers on the four corners, on the rim only: away from animals, stairs and the entrance. */
    private static void towers(PenBuild b, String shaft, String trim, int top) {
        for (int z : new int[] {0, GATE}) {
            int in = z == 0 ? 1 : -1;
            for (int y = 1; y <= top; y++) {
                String block = y == 6 || y == top ? trim : shaft;
                b.pair(0, y, z, block);
                b.pair(1, y, z, block);
                b.pair(0, y, z + in, block);
            }
        }
    }
}
