"""The small letters under the crosshair of the Legends: the name of an attack and the seconds until it is ready, and
other short hints (font ``mchosting:legendy_szept``, Java: LegendsHud.whisper).

They are the pixel letters of the board (sidebar_letters.SHAPES), one square to one GUI pixel, with the shadow of the
game's own text drawn in. The game shows a subtitle at twice the size, so the font is half as high as its picture; that
way a square is a whole number of screen pixels at every GUI scale.

After a picture the game moves its pen by whole pixels of the font, two GUI pixels each, which is too far. The font has
two characters that take it back, and the Java side puts one behind every letter: ODD behind a letter with an odd number
of columns, EVEN behind the others.

Until 2027-01-02 these were smooth letters drawn at four times the size, which a subtitle at GUI scale 3 stretched by a
half, with wide gaps and a shadow two pixels away. Fiq: "trochę słabej jakości jest ten napis".

    python3 resourcepack/legendy_whisper.py [out.png]     writes the font, or only a sheet to look at
"""
import json
import os
import sys

from PIL import Image

import sidebar_letters as letters

ODD, EVEN = "\uE000", "\uE001"
ABOVE = 2                       # rows over the capitals, for accents
CELL_W, CELL_H = 9, 12          # the last column and row are for the shadow
TOP = 5                         # how far down the letters stand: in a low window they must end above the line over the hotbar
COLUMNS = 16
SHADOW = 63                     # a quarter of the colour of the text, as the game does it
PACK = os.path.join(os.path.dirname(os.path.abspath(__file__)), "pack", "assets", "mchosting")

MORE = {
    "•": "../../../##/##/../..",
    "#": ".#.#./.#.#./#####/.#.#./#####/.#.#./.#.#.",
    "$": "..#../.####/#..../.###./....#/####./..#..",
    "*": ".../#.#/.#./#.#/.../.../...",
    "<": "...#/..#./.#../#.../.#../..#./...#",
    "=": "...../...../#####/...../#####/...../.....",
    ">": "#.../.#../..#./...#/..#./.#../#...",
    "@": ".###./#...#/#.###/#.#.#/#.###/#..../.####",
    "[": "###/#../#../#../#../#../###",
    "\\": "#..../.#.../.#.../..#../...#./...#./....#",
    "]": "###/..#/..#/..#/..#/..#/###",
    "^": "..#../.#.#./#...#/...../...../...../.....",
    "_": "...../...../...../...../...../...../#####",
    "`": "#./.#/../../../../..",
    "{": "..#/.#./.#./#../.#./.#./..#",
    "|": "#/#/#/#/#/#/#",
    "}": "#../.#./.#./..#/.#./.#./#..",
    "~": "....../....../.##..#/#..##./....../....../......",
    "✓": "......./......#/.....#./#...#../.#.#.../..#..../.......",
    "✗": "...../#...#/.#.#./..#../.#.#./#...#/.....",
    "★": "...#.../...#.../#######/.#####./..###../.##.##./.#...#.",
    "…": "...../...../...../...../...../...../#.#.#",
    "—": "......./......./......./#######/......./......./.......",
    "·": "./././#/././.",
    "→": "......./....#../.....#./#######/.....#./....#../.......",
    "←": "......./..#..../.#...../#######/.#...../..#..../.......",
    "↑": "..#../.###./#.#.#/..#../..#../..#../..#..",
    "▸": "#.../##../###./####/###./##../#...",
    "◆": "...#.../..###../.#####./#######/.#####./..###../...#...",
}
CHARS = ("".join(chr(c) for c in range(33, 127)) + "ąćęłńóśźżĄĆĘŁŃÓŚŹŻ" + "•✓✗★…–—·→←×↑▸◆")


def squares(char):
    """(columns, {(column, row)}) of a letter; row 0 is the top of a capital."""
    if char in MORE:
        rows = MORE[char].split("/")
        return len(rows[0]), {(x, y) for y, row in enumerate(rows) for x, c in enumerate(row) if c == "#"}
    return letters.step(char) // 2 - 1, letters.pixels(char)


def sheet():
    rows = -(-len(CHARS) // COLUMNS)
    image = Image.new("RGBA", (COLUMNS * CELL_W, rows * CELL_H), (0, 0, 0, 0))
    for i, char in enumerate(CHARS):
        left, top = i % COLUMNS * CELL_W, i // COLUMNS * CELL_H + ABOVE
        filled = squares(char)[1]
        for down, tone in ((1, SHADOW), (0, 255)):
            for x, y in filled:
                image.putpixel((left + x + down, top + y + down), (tone, tone, tone, 255))
    return image


def pen(char):
    """The character that puts the pen one GUI pixel behind the letter and its gap."""
    return ODD if squares(char)[0] % 2 else EVEN


def build(_=None):
    os.makedirs(os.path.join(PACK, "textures", "font"), exist_ok=True)
    sheet().save(os.path.join(PACK, "textures", "font", "legendy_szept.png"), optimize=True)
    rows = [CHARS[i:i + COLUMNS].ljust(COLUMNS, "\0") for i in range(0, len(CHARS), COLUMNS)]
    with open(os.path.join(PACK, "font", "legendy_szept.json"), "w", encoding="utf-8") as f:
        json.dump({"providers": [
            {"type": "space", "advances": {" ": 2, ODD: -1, EVEN: -1.5}},
            {"type": "bitmap", "file": "mchosting:font/legendy_szept.png", "height": CELL_H // 2, "ascent": -TOP, "chars": rows},
        ]}, f, indent=1)
        f.write("\n")
    return "".join(c for c in CHARS if pen(c) == EVEN)


if __name__ == "__main__":
    if len(sys.argv) > 1:
        picture = sheet()
        back = Image.new("RGBA", picture.size, (110, 120, 110, 255))
        back.alpha_composite(picture)
        back.resize((picture.width * 6, picture.height * 6), Image.NEAREST).save(sys.argv[1])
    else:
        print("even:", build())
