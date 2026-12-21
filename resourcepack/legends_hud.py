"""Pixel art of the Legends combat HUD: the three weapon skill slots right of the hotbar.

Everything is drawn on the game's own pixel grid without smoothing, so it stays sharp at every GUI scale.
"""
from PIL import Image

HEIGHT, PLATE, BOX = 30, 7, 22
#: Glyph widths of the PPM, Shift+PPM and F slots; LegendsHud.WIDTHS must match.
WIDTHS = (24, 40, 24)
LABELS = ("PPM", "SHIFT+PPM", "F")

SMALL = {
    "P": ("###", "#.#", "###", "#..", "#.."),
    "M": ("#.#", "###", "###", "#.#", "#.#"),
    "S": ("###", "#..", "###", "..#", "###"),
    "H": ("#.#", "#.#", "###", "#.#", "#.#"),
    "I": ("###", ".#.", ".#.", ".#.", "###"),
    "F": ("###", "#..", "##.", "#..", "#.."),
    "T": ("###", ".#.", ".#.", ".#.", ".#."),
    "+": ("...", ".#.", "###", ".#.", "..."),
}
DIGITS = {
    "0": (".###.", "#...#", "#..##", "#.#.#", "##..#", "#...#", ".###."),
    "1": ("..#..", ".##..", "..#..", "..#..", "..#..", "..#..", ".###."),
    "2": (".###.", "#...#", "....#", "...#.", "..#..", ".#...", "#####"),
    "3": (".###.", "#...#", "....#", "..##.", "....#", "#...#", ".###."),
    "4": ("...#.", "..##.", ".#.#.", "#..#.", "#####", "...#.", "...#."),
    "5": ("#####", "#....", "####.", "....#", "....#", "#...#", ".###."),
    "6": (".###.", "#....", "#....", "####.", "#...#", "#...#", ".###."),
    "7": ("#####", "....#", "...#.", "..#..", "..#..", "..#..", "..#.."),
    "8": (".###.", "#...#", "#...#", ".###.", "#...#", "#...#", ".###."),
    "9": (".###.", "#...#", "#...#", ".####", "....#", "....#", ".###."),
}
SWORD = (
    "...........##.",
    "..........###.",
    ".........###..",
    "........###...",
    ".......###....",
    "......###.....",
    ".+...###......",
    ".++.###.......",
    "..++##........",
    "..+++.........",
    ".++.++........",
    "++...+........",
    "+.............",
    "..............",
)

#: (top of the fill, bottom of the fill, rim, picture, shade of the picture)
READY = (
    ("#ffc266", "#e07a22", "#fff0c2", "#ffffff", "#ffe2ad"),
    ("#7fe6ff", "#1f95d6", "#d9f8ff", "#ffffff", "#c4f1ff"),
    ("#dca6ff", "#8748d4", "#f4e0ff", "#ffffff", "#ecd2ff"),
)
DRY = ("#8d93a6", "#595f72", "#b9bfd0", "#d5d9e3", "#b3b8c6")
COOLING = ("#3b3948", "#25232e", "#6e6b84", "#5f5c72", "#4c495c")
FLASH = ("#ffffff", "#e3c4ff", "#ffffff", "#8748d4", "#b98cf0")
EDGE, PLATE_FILL, PLATE_TEXT = "#120e1a", "#1b1626", "#ffe9a8"


def rgb(color):
    return tuple(int(color[i:i + 2], 16) for i in (1, 3, 5)) + (255,)


def blend(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3)) + (255,)


def stamp(image, rows, left, top, color, marks="#"):
    for y, row in enumerate(rows):
        for x, mark in enumerate(row):
            if mark in marks:
                image.putpixel((left + x, top + y), rgb(color))


SPIN = (
    ".....####.....",
    "...########...",
    "..###....###..",
    ".###......##.#",
    ".##.......####",
    ".##......#####",
    "..............",
    "..............",
    "#####......##.",
    "####.......##.",
    "#.##......###.",
    "..###....###..",
    "...########...",
    ".....####.....",
)
STAR = (
    "......##......",
    "......##......",
    "......##......",
    "..+..####..+..",
    "...+######+...",
    "...########...",
    "##############",
    "##############",
    "...########...",
    "...+######+...",
    "..+..####..+..",
    "......##......",
    "......##......",
    "......##......",
)
PICTURES = (SWORD, SPIN, STAR)


def slot(kind, palette, fill=None):
    """One skill slot: the key on a small plate and the picture in a box under it.

    ``fill`` is for the ultimate: how many of the 18 inner rows are already charged, from the bottom.
    """
    width = WIDTHS[kind]
    image = Image.new("RGBA", (width, HEIGHT))
    label = LABELS[kind]
    text = len(label) * 4 - 1
    left = (width - text - 4) // 2
    for y in range(PLATE):
        for x in range(left, left + text + 4):
            corner = y in (0, PLATE - 1) and x in (left, left + text + 3)
            if not corner:
                image.putpixel((x, y), rgb(PLATE_FILL))
    for i, letter in enumerate(label):
        stamp(image, SMALL[letter], left + 2 + i * 4, 1, PLATE_TEXT)

    top_color, bottom_color, rim, picture, shade = palette
    x0, y0 = (width - BOX) // 2, HEIGHT - BOX
    for y in range(BOX):
        for x in range(BOX):
            corner = (x in (0, BOX - 1)) and (y in (0, BOX - 1))
            border = x in (0, BOX - 1) or y in (0, BOX - 1)
            inner = x in (1, BOX - 2) or y in (1, BOX - 2)
            if corner:
                continue
            if border:
                color = rgb(EDGE)
            elif inner:
                color = rgb(EDGE) if (x in (1, BOX - 2) and y in (1, BOX - 2)) else rgb(rim)
            else:
                source = (top_color, bottom_color)
                if fill is not None and y - 2 < 18 - fill:
                    source = COOLING[:2]
                color = blend(rgb(source[0]), rgb(source[1]), (y - 2) / 17)
                if y == 2:
                    color = blend(color, (255, 255, 255, 255), .35)
            image.putpixel((x0 + x, y0 + y), color)
    art = PICTURES[kind]
    if fill is None:
        stamp(image, art, x0 + 5, y0 + 5, EDGE, "#+")
        stamp(image, art, x0 + 4, y0 + 4, shade, "+")
        stamp(image, art, x0 + 4, y0 + 4, picture, "#")
    else:
        # Charged rows show the bright picture, the rest the dim one.
        for y, row in enumerate(art):
            lit = y + 2 >= 18 - fill
            colors = (palette[3], palette[4]) if lit else (COOLING[3], COOLING[4])
            for x, mark in enumerate(row):
                if mark != ".":
                    image.putpixel((x0 + 4 + x, y0 + 4 + y), rgb(colors[0] if mark == "#" else colors[1]))
    # A barely visible pixel in the last column: the game measures a glyph up to its last painted column.
    image.putpixel((width - 1, HEIGHT - 1), (0, 0, 0, 1))
    return image


def seconds(kind, value):
    """The seconds left of a cooldown, laid over a slot; as wide as the slot so both advance alike."""
    width = WIDTHS[kind]
    image = Image.new("RGBA", (width, HEIGHT))
    text = str(value)
    span = len(text) * 6 - 1
    left, top = (width - span) // 2, HEIGHT - BOX + 8
    for dx, dy in ((-1, 0), (1, 0), (0, -1), (0, 1), (1, 1), (-1, 1), (1, -1), (-1, -1)):
        for i, digit in enumerate(text):
            stamp(image, DIGITS[digit], left + i * 6 + dx, top + dy, EDGE)
    for i, digit in enumerate(text):
        stamp(image, DIGITS[digit], left + i * 6, top, "#ffffff")
    image.putpixel((width - 1, HEIGHT - 1), (0, 0, 0, 1))
    return image


def sheet():
    """Every state side by side on a grass-like backdrop, enlarged, for a look without the game."""
    states = [slot(0, READY[0]), slot(1, READY[1]), slot(2, READY[2], 9), slot(0, DRY), slot(1, COOLING),
              slot(2, FLASH), slot(2, READY[2])]
    overlay = {4: seconds(1, 12)}
    image = Image.new("RGBA", (sum(s.width + 3 for s in states) + 3, HEIGHT + 6), (74, 104, 52, 255))
    x = 3
    for index, state in enumerate(states):
        image.alpha_composite(state, (x, 3))
        if index in overlay:
            image.alpha_composite(overlay[index], (x, 3))
        x += state.width + 3
    return image.resize((image.width * 6, image.height * 6), Image.NEAREST)


if __name__ == "__main__":
    import sys

    sheet().save(sys.argv[1])
