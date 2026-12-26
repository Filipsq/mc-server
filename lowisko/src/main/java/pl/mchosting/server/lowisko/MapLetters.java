package pl.mchosting.server.lowisko;

import java.util.HashMap;
import java.util.Map;

/** Small capitals for the map, five pixels high, with an edge so that they can be read on every colour. */
final class MapLetters {

    /** The rows of a letter from the top, seven of them: an accent, five for the letter, a tail. */
    private static final int ROWS = 7;

    static final int HEIGHT = 5;

    private static final Map<Character, String[]> SHAPES = new HashMap<>();

    static {
        shape('A', "...", ".#.", "#.#", "###", "#.#", "#.#", "...");
        shape('B', "...", "##.", "#.#", "##.", "#.#", "##.", "...");
        shape('C', "...", ".##", "#..", "#..", "#..", ".##", "...");
        shape('D', "...", "##.", "#.#", "#.#", "#.#", "##.", "...");
        shape('E', "...", "###", "#..", "##.", "#..", "###", "...");
        shape('F', "...", "###", "#..", "##.", "#..", "#..", "...");
        shape('G', "...", ".##", "#..", "#.#", "#.#", ".##", "...");
        shape('H', "...", "#.#", "#.#", "###", "#.#", "#.#", "...");
        shape('I', ".", "#", "#", "#", "#", "#", ".");
        shape('J', "...", "..#", "..#", "..#", "#.#", ".#.", "...");
        shape('K', "...", "#.#", "#.#", "##.", "#.#", "#.#", "...");
        shape('L', "...", "#..", "#..", "#..", "#..", "###", "...");
        shape('M', ".....", "#...#", "##.##", "#.#.#", "#...#", "#...#", ".....");
        shape('N', "....", "#..#", "##.#", "#.##", "#..#", "#..#", "....");
        shape('O', "...", ".#.", "#.#", "#.#", "#.#", ".#.", "...");
        shape('P', "...", "##.", "#.#", "##.", "#..", "#..", "...");
        shape('R', "...", "##.", "#.#", "##.", "#.#", "#.#", "...");
        shape('S', "...", ".##", "#..", ".#.", "..#", "##.", "...");
        shape('T', "...", "###", ".#.", ".#.", ".#.", ".#.", "...");
        shape('U', "...", "#.#", "#.#", "#.#", "#.#", "###", "...");
        shape('W', ".....", "#...#", "#...#", "#.#.#", "##.##", "#...#", ".....");
        shape('X', "...", "#.#", "#.#", ".#.", "#.#", "#.#", "...");
        shape('Y', "...", "#.#", "#.#", ".#.", ".#.", ".#.", "...");
        shape('Z', "...", "###", "..#", ".#.", "#..", "###", "...");
        shape('Ł', "....", ".#..", ".##.", "##..", ".#..", ".###", "....");
        shape('Ę', "...", "###", "#..", "##.", "#..", "###", "..#");
        shape('Ą', "...", ".#.", "#.#", "###", "#.#", "#.#", "..#");
        shape('Ó', "..#", ".#.", "#.#", "#.#", "#.#", ".#.", "...");
        shape('Ń', "..#.", "#..#", "##.#", "#.##", "#..#", "#..#", "....");
        shape('Ś', "..#", ".##", "#..", ".#.", "..#", "##.", "...");
        shape('Ż', ".#.", "###", "..#", ".#.", "#..", "###", "...");
        shape('Ć', "..#", ".##", "#..", "#..", "#..", ".##", "...");
        shape('0', "...", "###", "#.#", "#.#", "#.#", "###", "...");
        shape('1', "..", ".#", "##", ".#", ".#", ".#", "..");
        shape('2', "...", "##.", "..#", ".#.", "#..", "###", "...");
        shape('3', "...", "###", "..#", ".##", "..#", "###", "...");
        shape('4', "...", "#.#", "#.#", "###", "..#", "..#", "...");
        shape('5', "...", "###", "#..", "##.", "..#", "##.", "...");
        shape('6', "...", ".##", "#..", "###", "#.#", "###", "...");
        shape('7', "...", "###", "..#", ".#.", ".#.", ".#.", "...");
        shape('8', "...", "###", "#.#", "###", "#.#", "###", "...");
        shape('9', "...", "###", "#.#", "###", "..#", "##.", "...");
        shape('%', "...", "#.#", "..#", ".#.", "#..", "#.#", "...");
        shape(' ', "..", "..", "..", "..", "..", "..", "..");
    }

    /** Sets a pixel of a picture; pixels outside are left out. */
    interface Pen {
        void dot(int x, int y, int rgb);
    }

    private MapLetters() {}

    private static void shape(char letter, String... rows) {
        SHAPES.put(letter, rows);
    }

    static boolean knows(char letter) {
        return SHAPES.containsKey(letter);
    }

    static int width(String words) {
        int width = -1;
        for (char letter : words.toCharArray()) {
            width += SHAPES.get(letter)[0].length() + 1;
        }
        return width;
    }

    /** Writes words with their top left corner at a place, first the edge and then the letters. */
    static void write(Pen pen, String words, int left, int top, int colour, int edge) {
        for (int pass = 0; pass < 2; pass++) {
            int x = left;
            for (char letter : words.toCharArray()) {
                String[] rows = SHAPES.get(letter);
                for (int row = 0; row < ROWS; row++) {
                    for (int column = 0; column < rows[row].length(); column++) {
                        if (rows[row].charAt(column) != '#') {
                            continue;
                        }
                        if (pass == 1) {
                            pen.dot(x + column, top + row - 1, colour);
                            continue;
                        }
                        for (int dx = -1; dx <= 1; dx++) {
                            for (int dy = -1; dy <= 1; dy++) {
                                pen.dot(x + column + dx, top + row - 1 + dy, edge);
                            }
                        }
                    }
                }
                x += rows[0].length() + 1;
            }
        }
    }
}
