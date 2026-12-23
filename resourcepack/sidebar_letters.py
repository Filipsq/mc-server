"""The letters of the board: our own pixel letters on the game's grid (one square = one GUI pixel), so they sit
next to the rest of Minecraft, but a bit heavier, shaded and with a dark outline. sidebar_art.py puts them in the
panel font.

    python3 resourcepack/sidebar_letters.py out.png     a sheet to look at
"""
import sys

from PIL import Image, ImageDraw, ImageFilter

S = 4  # picture pixels in one GUI pixel, as in sidebar_art.py
CELL_W, CELL_H, CELL_ASCENT = 11, 13, 10
OUTLINE = (30, 18, 12, 255)
WEIGHT = 2    # picture pixels added to the right of every stroke
BORDER = 3    # picture pixels of outline
CROWDED = "MWmw%&"  # letters with no room for a heavier stroke
SHADE = 226   # brightness of the lower part of a letter; the game multiplies it by the colour of the text

# Rows from the top, "/" between them. Capitals and digits have 7 rows and stand on the line; small letters
# are listed with 7 rows too, or 8 when they go below it.
SHAPES = {
    "A": ".###./#...#/#####/#...#/#...#/#...#/#...#",
    "B": "####./#...#/####./#...#/#...#/#...#/####.",
    "C": ".###./#...#/#..../#..../#..../#...#/.###.",
    "D": "####./#...#/#...#/#...#/#...#/#...#/####.",
    "E": "#####/#..../###../#..../#..../#..../#####",
    "F": "#####/#..../###../#..../#..../#..../#....",
    "G": ".####/#..../#..##/#...#/#...#/#...#/.###.",
    "H": "#...#/#...#/#####/#...#/#...#/#...#/#...#",
    "I": "###/.#./.#./.#./.#./.#./###",
    "J": "....#/....#/....#/....#/....#/#...#/.###.",
    "K": "#...#/#..#./###../#..#./#...#/#...#/#...#",
    "L": "#..../#..../#..../#..../#..../#..../#####",
    "M": "#...#/##.##/#.#.#/#...#/#...#/#...#/#...#",
    "N": "#...#/##..#/#.#.#/#..##/#...#/#...#/#...#",
    "O": ".###./#...#/#...#/#...#/#...#/#...#/.###.",
    "P": "####./#...#/####./#..../#..../#..../#....",
    "Q": ".###./#...#/#...#/#...#/#...#/#..#./.##.#",
    "R": "####./#...#/####./#...#/#...#/#...#/#...#",
    "S": ".####/#..../.###./....#/....#/#...#/.###.",
    "T": "#####/..#../..#../..#../..#../..#../..#..",
    "U": "#...#/#...#/#...#/#...#/#...#/#...#/.###.",
    "V": "#...#/#...#/#...#/#...#/.#.#./.#.#./..#..",
    "W": "#...#/#...#/#...#/#...#/#.#.#/##.##/#...#",
    "X": "#...#/.#.#./..#../.#.#./#...#/#...#/#...#",
    "Y": "#...#/.#.#./..#../..#../..#../..#../..#..",
    "Z": "#####/....#/...#./..#../.#.../#..../#####",
    "a": "...../...../.###./....#/.####/#...#/.####",
    "b": "#..../#..../#.##./##..#/#...#/#...#/####.",
    "c": "..../..../.###/#.../#.../#.../.###",
    "d": "....#/....#/.##.#/#..##/#...#/#...#/.####",
    "e": "...../...../.###./#...#/#####/#..../.####",
    "f": "..##/.#../####/.#../.#../.#../.#..",
    "g": "...../...../.####/#...#/#...#/.####/....#/####.",
    "h": "#..../#..../#.##./##..#/#...#/#...#/#...#",
    "i": "#/./#/#/#/#/#",
    "j": "..#/.../..#/..#/..#/..#/#.#/.#.",
    "k": "#.../#.../#..#/#.#./##../#.#./#..#",
    "l": "#./#./#./#./#./#./.#",
    "m": "...../...../##.#./#.#.#/#.#.#/#...#/#...#",
    "n": "...../...../####./#...#/#...#/#...#/#...#",
    "o": "...../...../.###./#...#/#...#/#...#/.###.",
    "p": "...../...../#.##./##..#/#...#/####./#..../#....",
    "q": "...../...../.##.#/#..##/#...#/.####/....#/....#",
    "r": "..../..../#.##/##../#.../#.../#...",
    "s": "...../...../.####/#..../.###./....#/####.",
    "t": ".#./.#./###/.#./.#./.#./..#",
    "u": "...../...../#...#/#...#/#...#/#...#/.####",
    "v": "...../...../#...#/#...#/#...#/.#.#./..#..",
    "w": "...../...../#...#/#...#/#.#.#/#.#.#/.#.##",
    "x": "...../...../#...#/.#.#./..#../.#.#./#...#",
    "y": "...../...../#...#/#...#/#...#/.####/....#/####.",
    "z": "...../...../#####/...#./..#../.#.../#####",
    "Ł": ".#.../.#.../.#.#./.##../##.../.#.../.####",
    "ł": ".#./.#./.##/.#./##./.#./.##",
    "0": ".###./#...#/#..##/#.#.#/##..#/#...#/.###.",
    "1": "..#../.##../..#../..#../..#../..#../#####",
    "2": ".###./#...#/....#/..##./.#.../#..../#####",
    "3": ".###./#...#/....#/..##./....#/#...#/.###.",
    "4": "...##/..#.#/.#..#/#...#/#####/....#/....#",
    "5": "#####/#..../####./....#/....#/#...#/.###.",
    "6": "..##./.#.../#..../####./#...#/#...#/.###.",
    "7": "#####/#...#/....#/...#./..#../..#../..#..",
    "8": ".###./#...#/#...#/.###./#...#/#...#/.###.",
    "9": ".###./#...#/#...#/.####/....#/...#./.##..",
    ".": "././././././#",
    ",": "../../../../../.#/.#/#.",
    ":": "./././#/././#",
    ";": "../../../.#/../.#/.#/#.",
    "!": "#/#/#/#/#/./#",
    "?": ".###./#...#/....#/...#./..#../...../..#..",
    "/": "....#/...#./...#./..#../.#.../.#.../#....",
    "+": "...../...../..#../..#../#####/..#../..#..",
    "-": "..../..../..../..../####/..../....",
    "–": "...../...../...../...../#####/...../.....",
    "%": "#...#/#..#./...#./..#../.#.../.#..#/#...#",
    "•": ".../.../.../.#./###/.#./...",
    "×": "...../...../#...#/.#.#./..#../.#.#./#...#",
    "(": ".##/#../#../#../#../#../.##",
    ")": "##./..#/..#/..#/..#/..#/##.",
    "'": "#/#/./././.",
    '"': "#.#/#.#/.../.../.../...",
    "&": "..#../.#.#./..#../.##.#/#.##./#..#./.##.#",
}
ACUTE = {"Ć": "C", "Ń": "N", "Ó": "O", "Ś": "S", "Ź": "Z", "ć": "c", "ń": "n", "ó": "o", "ś": "s", "ź": "z"}
DOT = {"Ż": "Z", "ż": "z"}
TAIL = {"Ą": "A", "Ę": "E", "ą": "a", "ę": "e"}


def pixels(char):
    """The filled squares of a letter as (column, row); row 0 is the top of a capital, row 6 stands on the line."""
    base = {**ACUTE, **DOT, **TAIL}.get(char, char)
    rows = SHAPES[base].split("/")
    out = {(x, y) for y, row in enumerate(rows) for x, square in enumerate(row) if square == "#"}
    width = len(rows[0])
    if char in TAIL:
        return out | {(width - 2, 7), (width - 1, 8)} if char in "Ąą" else out | {(width - 3, 7), (width - 2, 8)}
    if char not in ACUTE and char not in DOT:
        return out
    top = 2
    if base.isupper():  # one row shorter, which leaves a gap under the accent
        out = {(x, y) for x, y in out if y != 4} if base != "Z" else {(x, y) for x, y in out if y != 1}
        out = {(x, y + 1 if y < (4 if base != "Z" else 1) else y) for x, y in out}
        top = 1
    middle = width // 2
    return out | ({(middle, top - 2)} if char in DOT else {(middle + 1, top - 3), (middle, top - 2)})


def step(char):
    """How far the next letter starts, in half GUI pixels."""
    return 2 * len(SHAPES[{**ACUTE, **DOT, **TAIL}.get(char, char)].split("/")[0]) + 2


def squares(d, char, left, top, block, weight):
    """Draws the squares of a letter; top is the height of its row 0."""
    weight = 0 if char in CROWDED else weight
    for x, y in pixels(char):
        at = left + x * block, top + y * block
        d.rectangle((at[0], at[1], at[0] + block - 1 + weight, at[1] + block - 1), fill=255)


def thick(mask, border):
    """The mask grown by border pixels on every side, with square corners."""
    return mask.filter(ImageFilter.MaxFilter(2 * border + 1))


def title(text, block):
    """A mask of a whole word for the banner; three rows are left above the capitals for accents."""
    width = sum(step(char) if char != " " else 8 for char in text) * block // 2
    mask = Image.new("L", (width, 12 * block))
    d = ImageDraw.Draw(mask)
    x = 0
    for char in text:
        if char != " ":
            squares(d, char, x, 3 * block, block, block // 3)
        x += (step(char) if char != " " else 8) * block // 2
    return mask


def draw(char):
    size = (CELL_W * S, CELL_H * S)
    body = Image.new("L", size)
    squares(ImageDraw.Draw(body), char, BORDER, (CELL_ASCENT - 7) * S, S, WEIGHT)
    around = thick(body, BORDER)
    white = Image.new("RGBA", size, (255, 255, 255, 255))
    lower = (CELL_ASCENT - 3) * S  # the last three rows above the line and everything below it
    white.paste((SHADE, SHADE, SHADE, 255), (0, lower, size[0], size[1]))
    out = Image.new("RGBA", size, (0, 0, 0, 0))
    out.paste(OUTLINE, (0, 0), around)
    out.paste(white, (0, 0), body)
    return out


if __name__ == "__main__":
    chars = list(SHAPES) + list(ACUTE) + list(DOT) + list(TAIL)
    sheet = Image.new("RGBA", (20 * CELL_W * S, -(-len(chars) // 20) * CELL_H * S), (70, 90, 80, 255))
    for i, char in enumerate(chars):
        sheet.alpha_composite(draw(char), (i % 20 * CELL_W * S, i // 20 * CELL_H * S))
    sheet.resize((sheet.width * 2, sheet.height * 2), Image.NEAREST).save(sys.argv[1])
