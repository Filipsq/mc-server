package pl.mchosting.server.lowisko;

import java.util.EnumMap;
import java.util.Map;

/** The little drawings on the map: what was found, what waits to be found, the rose and the frame. */
final class ChartMarks {

    private static final int INK = 0x2A1C10;
    private static final int CREAM = 0xFFF3CF;

    private static final Map<Isle.Mark, String[]> MARKS = new EnumMap<>(Isle.Mark.class);

    static {
        MARKS.put(Isle.Mark.WRAK, new String[] {
            "....k....",
            "...wk....",
            "..wwkw...",
            ".wwwkww..",
            "....kwww.",
            "kk..k..kk",
            "kbbkkbbbk",
            ".kbbbbbk.",
            "..kkkkk.."
        });
        MARKS.put(Isle.Mark.SKALA, new String[] {
            "..kkkkk..",
            ".kwwgggk.",
            "kwwggggdk",
            "kwgkkkgdk",
            "kggk.kgdk",
            "kggk.kddk",
            "kggk.kddk",
            "kkkk.kkkk",
            "........."
        });
        MARKS.put(Isle.Mark.LATARNIA, new String[] {
            "...kkk...",
            "..kyyyk..",
            "..kyyyk..",
            "...kkk...",
            "..krrrk..",
            "..kwwwk..",
            "..krrrk..",
            ".kkwwwkk.",
            ".kkkkkkk."
        });
        MARKS.put(Isle.Mark.SKARB, new String[] {
            ".........",
            ".kkkkkkk.",
            "kbbbbbbbk",
            "kbbbbbbbk",
            "kyyykyyyk",
            "kbbkykbbk",
            "kbbbkbbbk",
            "kbbbbbbbk",
            "kkkkkkkkk"
        });
        MARKS.put(Isle.Mark.RUINY, new String[] {
            ".kkkkkkk.",
            "kwwwwwwwk",
            "kkkkkkkkk",
            ".kwkkkwk.",
            ".kwk.kwk.",
            ".kwk.kgk.",
            ".kwk.kkk.",
            "kwwwkwwk.",
            "kkkkkkkk."
        });
        MARKS.put(Isle.Mark.WIR, new String[] {
            "..wwwww..",
            ".wk...kw.",
            "wk.www.kw",
            "w.wk.kw.w",
            "w.w.w.w.w",
            "w.wk.ww..",
            "wk.ww...k",
            ".wk...kw.",
            "..wwwww.."
        });
        MARKS.put(Isle.Mark.WYSPA, new String[] {
            "....k....",
            "...kyk...",
            "...kyk...",
            "kkkyyykkk",
            ".kyyyyyk.",
            "..kyyyk..",
            ".kyykyyk.",
            ".kykkkyk.",
            ".kk...kk."
        });
    }

    private static final String[] PENNANT = {
        ".kkkk...", //
        "kwrrrkk.", //
        "kwrrrrrk", //
        "kwrrrkk.", //
        "kwkkk...", //
        "kwk.....", //
        ".k......"
    };

    private static final String[] BIG_QUESTION = {
        ".#####.", "###.###", "##...##", "....###", "...###.", "...##..", ".......", "...##..", "...##.."
    };

    private static final String[] QUESTION = {".###.", "##.##", "...##", "..##.", "..#..", ".....", "..#.."};

    private ChartMarks() {}

    static void mark(MapLetters.Pen pen, Isle.Mark mark, int middleX, int middleY) {
        String[] rows = MARKS.get(mark);
        draw(pen, rows, middleX - rows[0].length() / 2, middleY - rows.length / 2);
    }

    /** A small red flag, its pole stands on the place: here is a jetty of the {@link Archipelago}. */
    static void pennant(MapLetters.Pen pen, int x, int y) {
        draw(pen, PENNANT, x - 1, y - PENNANT.length + 2);
    }

    private static void draw(MapLetters.Pen pen, String[] rows, int left, int top) {
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < rows[y].length(); x++) {
                int colour = switch (rows[y].charAt(x)) {
                    case 'k' -> INK;
                    case 'b' -> 0xB07A3C;
                    case 'w' -> 0xFFFFFF;
                    case 'g' -> 0xB4B4B4;
                    case 'd' -> 0x707070;
                    case 'y' -> 0xFFE04A;
                    case 'r' -> 0xE03A32;
                    default -> -1;
                };
                if (colour >= 0) {
                    pen.dot(left + x, top + y, colour);
                }
            }
        }
    }

    /** A small golden mark for a place on an island. */
    static void gem(MapLetters.Pen pen, int middleX, int middleY) {
        for (int y = -3; y <= 3; y++) {
            for (int x = -3; x <= 3; x++) {
                int away = Math.abs(x) + Math.abs(y);
                if (away <= 3) {
                    pen.dot(middleX + x, middleY + y, away == 3 ? INK : x + y < 0 ? 0xFFF3A0 : 0xFFC93C);
                }
            }
        }
    }

    /** A question mark: somewhere there is something nobody told you about. */
    static void question(MapLetters.Pen pen, int middleX, int middleY, boolean big, int colour) {
        String[] rows = big ? BIG_QUESTION : QUESTION;
        for (int pass = 0; pass < 2; pass++) {
            for (int y = 0; y < rows.length; y++) {
                for (int x = 0; x < rows[y].length(); x++) {
                    if (rows[y].charAt(x) != '#') {
                        continue;
                    }
                    int px = middleX - rows[y].length() / 2 + x;
                    int py = middleY - rows.length / 2 + y;
                    if (pass == 1) {
                        pen.dot(px, py, colour);
                        continue;
                    }
                    for (int dx = -1; dx <= 1; dx++) {
                        for (int dy = -1; dy <= 1; dy++) {
                            pen.dot(px + dx, py + dy, INK);
                        }
                    }
                }
            }
        }
    }

    /** A star that opens and closes over what was just found; {@code size} is its reach in pixels. */
    static void star(MapLetters.Pen pen, int x, int y, int size) {
        for (int i = -size; i <= size; i++) {
            int colour = Math.abs(i) > size / 2 ? 0xFFE04A : 0xFFFFFF;
            pen.dot(x + i, y, colour);
            pen.dot(x, y + i, colour);
            if (Math.abs(i) <= size / 2) {
                pen.dot(x + i, y + i, colour);
                pen.dot(x + i, y - i, colour);
            }
        }
    }

    /** The rose of the winds on its own small plate, with a red tip to the north. */
    static void rose(MapLetters.Pen pen, int middleX, int middleY) {
        int reach = 11;
        for (int dy = -reach; dy <= reach; dy++) {
            for (int dx = -reach; dx <= reach; dx++) {
                double away = Math.hypot(dx, dy);
                if (away > reach + 0.3) {
                    continue;
                }
                int ax = Math.abs(dx);
                int ay = Math.abs(dy);
                int colour = away > reach - 0.8 ? INK : away > reach - 1.9 ? 0xE8B23A : 0xF0DC98;
                if (ax * 3 + ay <= 9 || ay * 3 + ax <= 9) {
                    // Every point has a light and a dark side, so it looks folded.
                    boolean light = ax > ay ? dy < 0 : dx < 0;
                    boolean north = dy < 0 && ay > ax;
                    colour = north ? light ? 0xFF3A2A : 0x993333 : light ? 0x8F7748 : INK;
                } else if (ax + ay <= 8 && ax == ay) {
                    colour = 0xD87F33;
                }
                pen.dot(middleX + dx, middleY + dy, colour);
            }
        }
    }

    /** A wooden frame with a scale, as sailors need it to measure the way. */
    static void frame(MapLetters.Pen pen) {
        int last = ChartArt.SIDE - 1;
        for (int i = 0; i <= last; i++) {
            for (int deep = 0; deep < 4; deep++) {
                if (i < deep || i > last - deep) {
                    continue;
                }
                boolean corner = i < 6 || i > last - 6;
                boolean tick = (i - 6) / 8 % 2 == 0;
                int colour = deep == 0 || deep == 3 ? INK : corner ? 0xE8B23A : tick ? CREAM : 0x8A5A2C;
                pen.dot(i, deep, colour);
                pen.dot(i, last - deep, colour);
                pen.dot(deep, i, colour);
                pen.dot(last - deep, i, colour);
            }
        }
    }

    /** A plate with words, its middle at {@code middleX}. */
    static void plate(MapLetters.Pen pen, String words, int middleX, int top) {
        int width = MapLetters.width(words);
        int left = middleX - width / 2 - 3;
        for (int y = 0; y < MapLetters.HEIGHT + 4; y++) {
            for (int x = 0; x < width + 6; x++) {
                boolean edge = y == 0 || y == MapLetters.HEIGHT + 3 || x == 0 || x == width + 5;
                pen.dot(left + x, top + y, edge ? INK : 0xF0DC98);
            }
        }
        MapLetters.write(pen, words, left + 3, top + 2, INK, 0xF0DC98);
    }
}
