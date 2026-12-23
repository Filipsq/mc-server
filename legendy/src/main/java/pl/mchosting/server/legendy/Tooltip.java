package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.Style;

/**
 * Descriptions under the cursor that can be read at a glance: a line wider than {@link #WIDTH} pixels continues on the
 * next one (the game never breaks a line itself, a long one covered half of the screen), and there are never two empty
 * lines in a row, nor one at the end. Colours are kept; text that came from a player stays plain text.
 */
final class Tooltip {
    /** Widest line in pixels of the game's font: about 38 letters. */
    static final int WIDTH = 220;
    /** The part of a line that did not fit starts a little to the right. */
    private static final String INDENT = "  ";

    private Tooltip() {}

    /** The lines of a description, wrapped and with single empty lines. */
    static List<Component> lines(List<Component> lines) {
        List<Component> all = new ArrayList<>();
        for (Component line : lines)
            for (Component part : wrap(line, WIDTH)) {
                boolean empty = width(part) == 0;
                if (!empty || (!all.isEmpty() && width(all.getLast()) > 0)) all.add(part);
            }
        while (!all.isEmpty() && width(all.getLast()) == 0) all.removeLast();
        return all;
    }

    /** {@code line} cut at spaces so that no part is wider than {@code width} (a single longer word stays whole). */
    static List<Component> wrap(Component line, int width) {
        if (width(line) <= width) return List.of(line);
        List<Word> words = words(line);
        List<Component> lines = new ArrayList<>();
        List<Word> current = new ArrayList<>();
        int used = 0;
        for (Word word : words) {
            int space = current.isEmpty() ? 0 : width(" ");
            if (!current.isEmpty() && used + space + word.width() > width) {
                // A separator dot never starts a line and never ends one.
                if (current.getLast().dot()) current.removeLast();
                lines.add(join(current, !lines.isEmpty()));
                current = new ArrayList<>();
                used = width(INDENT);
                space = 0;
                if (word.dot()) continue;
            }
            current.add(word);
            used += space + word.width();
        }
        if (!current.isEmpty()) lines.add(join(current, !lines.isEmpty()));
        return lines;
    }

    /** A piece of a word in one style. */
    private record Run(String text, Style style) {}

    /**
     * Letters between two spaces; the style may change inside. A number stays with the word before it ("zasięg 16,0")
     * and a single letter with the word after it ("z partnerem"): such a pair is one word here.
     */
    private record Word(List<Run> runs) {
        int width() {
            int width = 0;
            for (Run run : runs) width += Tooltip.width(run.text());
            return width;
        }

        /** A preposition or a conjunction: "i", "w", "z"... */
        boolean letter() {
            return runs.size() == 1
                    && runs.getFirst().text().length() == 1
                    && Character.isLetter(runs.getFirst().text().charAt(0));
        }

        boolean number() {
            return Character.isDigit(runs.getFirst().text().charAt(0));
        }

        boolean dot() {
            return runs.size() == 1 && runs.getFirst().text().equals("•");
        }
    }

    private static List<Word> words(Component line) {
        List<Run> runs = new ArrayList<>();
        flatten(line, Style.empty(), runs);
        List<Word> words = new ArrayList<>();
        List<Run> word = new ArrayList<>();
        for (Run run : runs) {
            String[] parts = run.text().split(" ", -1);
            for (int i = 0; i < parts.length; i++) {
                if (i > 0 && !word.isEmpty()) {
                    words.add(new Word(word));
                    word = new ArrayList<>();
                }
                if (!parts[i].isEmpty()) word.add(new Run(parts[i], run.style()));
            }
        }
        if (!word.isEmpty()) words.add(new Word(word));
        return pairs(words);
    }

    private static List<Word> pairs(List<Word> words) {
        List<Word> all = new ArrayList<>();
        for (Word word : words) {
            Word before = all.isEmpty() ? null : all.getLast();
            if (before != null && !before.dot() && !word.dot() && (before.letter() || word.number())) {
                List<Run> pair = new ArrayList<>(before.runs());
                pair.add(new Run(" ", word.runs().getFirst().style()));
                pair.addAll(word.runs());
                all.set(all.size() - 1, new Word(pair));
            } else all.add(word);
        }
        return all;
    }

    private static void flatten(Component part, Style inherited, List<Run> runs) {
        Style style = inherited.merge(part.style());
        if (part instanceof TextComponent text && !text.content().isEmpty()) runs.add(new Run(text.content(), style));
        for (Component child : part.children()) flatten(child, style, runs);
    }

    private static Component join(List<Word> words, boolean indent) {
        var line = Component.text();
        Style last = Style.empty();
        StringBuilder text = new StringBuilder(indent ? INDENT : "");
        boolean first = true;
        for (Word word : words) {
            for (int i = 0; i < word.runs().size(); i++) {
                Run run = word.runs().get(i);
                if (!first && i == 0) text.append(' ');
                if (!run.style().equals(last)) {
                    if (!text.isEmpty()) line.append(Component.text(text.toString(), last));
                    text.setLength(0);
                    last = run.style();
                }
                text.append(run.text());
                first = false;
            }
        }
        return line.append(Component.text(text.toString(), last)).build();
    }

    /** Width of a component in pixels of the game's normal font (bold letters are not used in descriptions). */
    static int width(Component line) {
        List<Run> runs = new ArrayList<>();
        flatten(line, Style.empty(), runs);
        int width = 0;
        for (Run run : runs) width += width(run.text());
        return width;
    }

    /** Width of {@code text}: every letter with the empty pixel after it. */
    static int width(String text) {
        int width = 0;
        for (char c : text.toCharArray())
            width += switch (c) {
                case 'i', '!', ',', '.', ':', ';', '|', '\'' -> 2;
                case 'l', '`' -> 3;
                case ' ', 'I', 't', '[', ']', '"', '*', '(', ')', '{', '}', 'ł' -> 4;
                case 'f', 'k', '<', '>', '•' -> 5;
                case '@', '~', '→', '✓', '✗', '◆', '▲', '▼', '○', '✦', '–', '—' -> 7;
                default -> 6;
            };
        return width;
    }
}
