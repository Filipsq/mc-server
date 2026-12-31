"""Jak złowić Lewiatana: the pictures on the screen in a fight with a better fish (Java: TussleBar.java, the numbers must match).

They are signs of the font mchosting:lowisko_hol, and all of them stand in one line of words below the title: the game draws it
twice as big as other words, LINE pixels below the middle of the screen. One pixel of a picture is one of the window, as in the
windows of the game. Every picture says here how high on the screen it is; empty paper below it holds it up there.

Beside the fight stands a tube of water: the fish swims up and down in it, the green field follows the space bar, and the column
beside them says how far the angler has come. Above the fight are the keys that a jerk asks for. The words come from the fonts
mchosting:lowisko_slowa: the letters of the windows (lowisko_windows.py), once below the keys and once at the bottom of the screen.

Run it alone: python3 resourcepack/lowisko_hol.py
"""
import math
import os
import sys

from PIL import Image, ImageChops, ImageDraw

FOLDER = "lowisko_hol"

# Pixels between the middle of the screen and the line on which a subtitle stands, and pixels of the screen for one of the font.
LINE, TWICE = 24, 2

# The tube: where its frame begins on the screen, how big it is, and the water and the column for the way inside of it.
TUBE_TOP, TUBE_WIDE, TUBE_HIGH = -62, 50, 124
WATER_LEFT, WATER_WIDE, EDGE, DONE_LEFT, DONE_WIDE = 6, 28, 6, 38, 6
TRACK = TUBE_HIGH - 2 * EDGE
# The green field is put together from blocks that always lie at the same places, and from an upper and a lower end.
BLOCK, LEAST = 8, 3
# The fish has some empty paper above and below: so many pixels of it may leave the water.
FISH_WIDE, FISH_HIGH, SPARE = 24, 20, 3

# What the fish is worth, on a plate that hangs above the tube, and the button for the hard pull below it.
BADGE_TOP, BADGE_WIDE, BADGE_HIGH = -84, 46, 24
YANK_TOP, YANK_WIDE, YANK_HIGH = 65, 18, 20
LADDER = ("×1", "×1,1", "×1,2", "×1,35", "×1,5", "×1,75", "×2")
STEPS = ("#d8d2c4", "#8ff08a", "#7fdcff", "#8fa8ff", "#d596ff", "#ffc93c", "#ff7a9c")

# The keys, the light around the one that waits, the time that is left for it, and the arrow above one that is new.
KEYS_TOP, KEY_WIDE, KEY_HIGH, SPACE_WIDE = -100, 28, 30, 76
TIME_TOP, TIME_WIDE, TIME_HIGH = -66, 68, 8
ARROW_TOPS, ARROW_WIDE, ARROW_HIGH = (-116, -112), 14, 10
CHEST_TOP, CHEST_WIDE, CHEST_HIGH = -126, 28, 24

# Where the capitals of the words begin: below the keys and at the bottom of the screen.
WORDS, BOTTOM = -56, 96
# Pixels of the font from the capitals of the upper words down to their line.
RISE = (LINE - WORDS) // TWICE

INK, WOOD, WOOD_LIGHT, WOOD_DARK, GOLD = (24, 17, 20), (122, 78, 44), (176, 118, 66), (78, 48, 30), (232, 196, 110)
SURFACE, DEEP, WAVE = (52, 146, 190), (14, 42, 84), (104, 190, 224)

LETTERS = {
    "A": ("..#####..", ".#######.", "###...###", "##.....##", "##.....##", "#########", "#########", "##.....##", "##.....##", "##.....##"),
    "D": ("#######..", "########.", "##....###", "##.....##", "##.....##", "##.....##", "##.....##", "##....###", "########.", "#######.."),
    "W": ("##.....##", "##.....##", "##.....##", "##..#..##", "##.###.##", "##.###.##", "#########", "####.####", "###...###", "##.....##"),
    "S": (".#######.", "#########", "##.....##", "##.......", "########.", ".########", ".......##", "##.....##", "#########", ".#######."),
}
SMALL = {
    "S": (".#####.", "##...##", "##.....", "##.....", ".#####.", ".....##", ".....##", "##...##", ".#####."),
    "P": ("######.", "##...##", "##...##", "##...##", "######.", "##.....", "##.....", "##.....", "##....."),
    "A": ("..###..", ".##.##.", "##...##", "##...##", "#######", "##...##", "##...##", "##...##", "##...##"),
    "C": (".#####.", "##...##", "##.....", "##.....", "##.....", "##.....", "##.....", "##...##", ".#####."),
    "J": ("...####", ".....##", ".....##", ".....##", ".....##", ".....##", "##...##", "##...##", ".#####."),
}
DIGITS = {
    "×": (".......", ".......", "##...##", ".##.##.", "..###..", ".##.##.", "##...##", ".......", "......."),
    ",": ("...", "...", "...", "...", "...", "...", ".##", ".##", "##."),
    "1": ("..##.", ".###.", "####.", "..##.", "..##.", "..##.", "..##.", "..##.", "#####"),
    "2": (".#####.", "##...##", ".....##", "....##.", "...##..", "..##...", ".##....", "##.....", "#######"),
    "3": (".#####.", "##...##", ".....##", ".....##", "..####.", ".....##", ".....##", "##...##", ".#####."),
    "5": ("#######", "##.....", "##.....", "######.", ".....##", ".....##", ".....##", "##...##", ".#####."),
    "7": ("#######", ".....##", ".....##", "....##.", "...##..", "...##..", "..##...", "..##...", "..##..."),
}


def rgb(colour):
    return tuple(int(colour[i:i + 2], 16) for i in (1, 3, 5))


def mixed(a, b, k):
    return tuple(round(a[i] + (b[i] - a[i]) * k) for i in range(3))


def sheet(w, h):
    image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    return image, ImageDraw.Draw(image)


def dots(image, left, top, rows, colour):
    for y, row in enumerate(rows):
        for x, mark in enumerate(row):
            if mark == "#":
                image.putpixel((left + x, top + y), colour + (255,) if len(colour) == 3 else colour)


def written(table, words, gap=1):
    """Some letters of pixels beside each other."""
    rows = [""] * len(next(iter(table.values())))
    for i, letter in enumerate(words):
        rows = [row + ("." * gap if i else "") + more for row, more in zip(rows, table[letter])]
    return rows


def rimmed(image, colour, wide=1):
    """The picture on an edge of one colour, corners included."""
    out = Image.new("RGBA", image.size, (0, 0, 0, 0))
    mask = image.getchannel("A").point(lambda a: 255 if a else 0)
    for x in range(-wide, wide + 1):
        for y in range(-wide, wide + 1):
            if abs(x) + abs(y) < 2 * wide or wide == 1:
                out.paste(colour + (255,), (0, 0), ImageChops.offset(mask, x, y))
    return Image.alpha_composite(out, image)


def wood(d, box, corner=3):
    """A board with a light upper and a dark lower edge."""
    x0, y0, x1, y1 = box
    d.rounded_rectangle(box, corner, INK + (255,))
    d.rounded_rectangle((x0 + 1, y0 + 1, x1 - 1, y1 - 1), max(0, corner - 1), WOOD + (255,))
    d.line((x0 + 3, y0 + 1, x1 - 3, y0 + 1), WOOD_LIGHT + (255,))
    d.line((x0 + 1, y0 + 3, x0 + 1, y1 - 3), WOOD_LIGHT + (255,))
    d.line((x0 + 3, y1 - 1, x1 - 3, y1 - 1), WOOD_DARK + (255,))
    d.line((x1 - 1, y0 + 3, x1 - 1, y1 - 3), WOOD_DARK + (255,))


def tube():
    """The frame with the water, the sand on its ground and the empty column for the way."""
    image, d = sheet(TUBE_WIDE, TUBE_HIGH)
    wood(d, (0, 0, TUBE_WIDE - 1, TUBE_HIGH - 1), 4)
    # The grain of the wood.
    for x, y, long in ((2, 14, 9), (3, 40, 14), (2, 71, 11), (3, 96, 12), (46, 22, 12), (47, 58, 10), (46, 86, 15), (36, 30, 8), (35, 77, 13)):
        d.line((x, y, x, y + long), WOOD_DARK + (255,))
    for x in (3, TUBE_WIDE - 5):
        for y in (2, TUBE_HIGH - 4):
            d.rectangle((x, y, x + 1, y + 1), GOLD + (255,))
    left, right, top, low = WATER_LEFT, WATER_LEFT + WATER_WIDE - 1, EDGE, EDGE + TRACK - 1
    d.rectangle((left - 1, top - 1, right + 1, low + 1), INK + (255,))
    for y in range(TRACK):
        d.line((left, top + y, right, top + y), mixed(SURFACE, DEEP, (y / (TRACK - 1)) ** .8) + (255,))
    # Rays of the sun fade away on their way down.
    for ray, wide in ((5, 3), (13, 2), (21, 4)):
        for y in range(4, 46):
            for x in range(wide):
                at = left + ray + x - y // 7
                if left <= at <= right:
                    image.putpixel((at, top + y), mixed(image.getpixel((at, top + y)), WAVE, .32 * (1 - y / 46)) + (255,))
    for x in range(left, right + 1):
        image.putpixel((x, top), (214, 244, 255, 255))
        if (x - left) % 7 in (1, 2, 3, 4):
            image.putpixel((x, top + 1), (160, 220, 244, 255))
    for i, y in enumerate(range(12, TRACK - 16, 11)):
        x = left + (i * 11 + 3) % (WATER_WIDE - 6)
        d.line((x, top + y, x + 3, top + y), mixed(WAVE, DEEP, .25 + .5 * y / TRACK) + (255,))
    # Sand, weed and a few bubbles.
    for x in range(left, right + 1):
        high = 4 + round(1.2 * math.sin((x - left) * .5))
        for y in range(high):
            image.putpixel((x, low - y), ((214, 184, 120) if y == high - 1 else (176, 142, 88)) + (255,))
    for x, high in ((left + 3, 11), (left + 6, 8), (right - 4, 13), (right - 7, 7)):
        for y in range(high):
            sway = round(math.sin(y * .9 + x))
            image.putpixel((x + (sway > 0), low - 3 - y), ((66, 160, 96) if y % 3 else (104, 200, 120)) + (255,))
    for x, y in ((9, 88), (18, 74), (7, 52), (22, 98)):
        image.putpixel((left + x, top + y), WAVE + (255,))
    left, right = DONE_LEFT, DONE_LEFT + DONE_WIDE - 1
    d.rectangle((left - 1, top - 1, right + 1, low + 1), INK + (255,))
    for x in range(left, right + 1):
        light = (58, 44, 48) if x < right else (44, 33, 38)
        d.line((x, top, x, low), light + (255,))
    for part in (.25, .5, .75):
        y = low - round(part * TRACK)
        d.line((left, y, right, y), (84, 66, 66, 255))
    return image


def glass():
    """What shines on the tube, over everything that swims in it."""
    image, _ = sheet(WATER_WIDE, TRACK)
    for y in range(TRACK):
        for x, solid in ((1, 70), (2, 96), (3, 60), (WATER_WIDE - 3, 34)):
            if not (y < 2 or y > TRACK - 7 or x == 3 and (y // 5) % 9 == 4):
                image.putpixel((x, y), (255, 255, 255, solid))
    return image


# How much of the water one sees through the field.
SOLID = 176


def block():
    image, d = sheet(WATER_WIDE, BLOCK)
    d.rectangle((0, 0, WATER_WIDE - 1, BLOCK - 1), (214, 214, 214, SOLID))
    d.line((0, 0, 0, BLOCK - 1), (255, 255, 255, 235))
    d.line((WATER_WIDE - 1, 0, WATER_WIDE - 1, BLOCK - 1), (170, 170, 170, 235))
    return image


def end(high, upper):
    """The upper or the lower end of the field, as high as it takes to reach the next block."""
    image, d = sheet(WATER_WIDE, high)
    for y in range(high):
        d.line((0, y, WATER_WIDE - 1, y), (214, 214, 214, SOLID))
        image.putpixel((0, y), (255, 255, 255, 235))
        image.putpixel((WATER_WIDE - 1, y), (170, 170, 170, 235))
    rows = (0, 1) if upper else (high - 1, high - 2)
    for y, light in zip(rows, (255, 225) if upper else (165, 225)):
        d.line((0, y, WATER_WIDE - 1, y), (light, light, light, 255))
    # A little handle: one looks for it at once.
    for x in range(WATER_WIDE // 2 - 4, WATER_WIDE // 2 + 4):
        image.putpixel((x, rows[1]), (255, 255, 255, 255))
    return image


def done(high):
    """The column of the way, so many pixels of it."""
    image, d = sheet(DONE_WIDE, high)
    for x in range(DONE_WIDE):
        light = (255, 236, 222, 214, 200, 176)[x]
        d.line((x, 0, x, high - 1), (light, light, light, 255))
    d.line((0, 0, DONE_WIDE - 1, 0), (255, 255, 255, 255))
    return image


# The fish as it swims, to the left; light and dark come from here and the colour from the plugin.
FISH = (
    "........................",
    "........................",
    "........................",
    "...........oo...........",
    ".........oo++oo.........",
    "......ooo++++++oo.....o.",
    "....oo###########o...o+o",
    "...o###############oo++o",
    "..o#ee#######+######+++o",
    "..o#ek######++######++o.",
    "..o#########+++#####+++o",
    "...o--#######+-----oo++o",
    "....oo-----------o...o+o",
    "......oo------ooo.....o.",
    "........o++ooo..........",
    ".........oo.............",
    "........................",
    "........................",
    "........................",
    "........................",
)
LIGHTS = {"o": 34, "#": 214, "+": 236, "-": 255, "e": 255, "k": 14}


def fish(turn):
    """The fish from its side; it looks up or down where it swims there."""
    k = 8
    flat = Image.new("RGBA", (FISH_WIDE, FISH_HIGH), (0, 0, 0, 0))
    for y, row in enumerate(FISH):
        for x, mark in enumerate(row):
            if mark in LIGHTS and mark != "o":
                flat.putpixel((x, y), (LIGHTS[mark],) * 3 + (255,))
    if turn:
        big = flat.resize((FISH_WIDE * k, FISH_HIGH * k), Image.NEAREST)
        big = big.rotate(turn, Image.NEAREST, center=((FISH_WIDE / 2 - .5) * k, 9.5 * k))
        flat = Image.new("RGBA", flat.size, (0, 0, 0, 0))
        for y in range(FISH_HIGH):
            for x in range(FISH_WIDE):
                seen = [big.getpixel((x * k + i, y * k + j)) for i in range(0, k, 2) for j in range(0, k, 2)]
                solid = [each[0] for each in seen if each[3]]
                if len(solid) * 2 >= len(seen):
                    light = max(set(solid), key=lambda one: (solid.count(one), one))
                    flat.putpixel((x, y), (light,) * 3 + (255,))
    return rimmed(flat, (34, 28, 38))


def badge(words, colour):
    """A board on two ropes with what the fish is worth."""
    image, d = sheet(BADGE_WIDE, BADGE_HIGH)
    for x in (9, BADGE_WIDE - 11):
        for y in range(16, BADGE_HIGH):
            for i in range(2):
                image.putpixel((x + i, y), ((206, 176, 122) if (y + i) % 3 else (150, 116, 72)) + (255,))
    wood(d, (0, 0, BADGE_WIDE - 1, 18), 3)
    d.rectangle((3, 3, BADGE_WIDE - 4, 15), INK + (255,))
    d.rectangle((4, 4, BADGE_WIDE - 5, 14), (44, 32, 36, 255))
    rows = written(DIGITS, words, 1)
    wide = len(rows[0])
    dots(image, (BADGE_WIDE - wide) // 2, 6, [row for row in rows], mixed(rgb(colour), (0, 0, 0), .55))
    dots(image, (BADGE_WIDE - wide) // 2, 5, rows, rgb(colour))
    return image


def key(rows, wide, down):
    """A key of the keyboard; a pressed one has sunk into the board."""
    image, d = sheet(wide, KEY_HIGH)
    top = 5 if down else 2
    low = KEY_HIGH - 3
    d.rounded_rectangle((2, top, wide - 3, low), 4, INK + (255,))
    d.rounded_rectangle((3, top + 1, wide - 4, low - 1), 3, (146, 134, 124, 255))
    face = low - (2 if down else 5)
    d.rounded_rectangle((3, top + 1, wide - 4, face), 3, (238, 232, 218, 255))
    d.line((5, top + 1, wide - 6, top + 1), (255, 255, 255, 255))
    d.line((3, top + 3, 3, face - 3), (255, 255, 255, 255))
    d.line((5, face, wide - 6, face), (206, 196, 180, 255))
    tall = len(rows)
    dots(image, (wide - len(rows[0])) // 2, top + 1 + (face - top - tall + 1) // 2, rows, (44, 34, 44))
    return image


def shine(wide):
    """The light around the key that waits."""
    image, d = sheet(wide, KEY_HIGH)
    d.rounded_rectangle((0, 0, wide - 1, KEY_HIGH - 1), 5, (255, 255, 255, 120))
    d.rounded_rectangle((1, 1, wide - 2, KEY_HIGH - 2), 4, (255, 255, 255, 255))
    return image


def clock():
    image, d = sheet(TIME_WIDE, TIME_HIGH)
    d.rounded_rectangle((0, 0, TIME_WIDE - 1, TIME_HIGH - 1), 2, INK + (255,))
    d.rectangle((2, 2, TIME_WIDE - 3, TIME_HIGH - 3), (62, 46, 50, 255))
    return image


def arrow():
    """It jumps above a key that is new to the player."""
    image, d = sheet(ARROW_WIDE, ARROW_HIGH)
    for y in range(ARROW_HIGH - 2):
        wide = ARROW_WIDE - 2 - 2 * max(0, y - 1)
        if wide > 0:
            left = (ARROW_WIDE - wide) // 2
            d.line((left, 1 + y, left + wide - 1, 1 + y), ((255, 226, 120) if y < 2 else (255, 201, 60)) + (255,))
    return rimmed(image, INK)


def chest():
    """A chest hangs on the other key."""
    image, d = sheet(CHEST_WIDE, CHEST_HIGH)
    d.rounded_rectangle((2, 4, 25, 22), 3, INK + (255,))
    d.rounded_rectangle((3, 5, 24, 13), 2, (206, 132, 52, 255))
    d.line((5, 5, 22, 5), (240, 176, 92, 255))
    d.rectangle((3, 13, 24, 21), (156, 92, 34, 255))
    d.line((3, 21, 24, 21), (110, 62, 24, 255))
    for x in (5, 20):
        d.rectangle((x, 5, x + 2, 21), (232, 196, 110, 255))
    d.rectangle((3, 12, 24, 13), (232, 196, 110, 255))
    d.rectangle((11, 10, 16, 16), INK + (255,))
    d.rectangle((12, 11, 15, 15), (255, 240, 170, 255))
    d.rectangle((13, 13, 14, 14), INK + (255,))
    for x, y in ((1, 3), (26, 8), (22, 1)):
        for a, b in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
            if 0 <= x + a < CHEST_WIDE and 0 <= y + b < CHEST_HIGH:
                image.putpixel((x + a, y + b), (255, 250, 210, 255))
    return image


def yank():
    """A mouse whose right button waits for the hard pull."""
    image, d = sheet(YANK_WIDE, YANK_HIGH)
    d.rounded_rectangle((2, 1, 15, 18), 6, INK + (255,))
    d.rounded_rectangle((3, 2, 14, 17), 5, (238, 232, 218, 255))
    d.rounded_rectangle((3, 2, 14, 10), 5, (238, 232, 218, 255))
    for y in range(2, 9):
        for x in range(9, 15):
            if image.getpixel((x, y))[:3] == (238, 232, 218):
                image.putpixel((x, y), (107, 235, 107, 255))
    d.line((3, 9, 14, 9), INK + (255,))
    d.line((8, 2, 8, 9), INK + (255,))
    return image


class Signs:
    """Collects the pictures of the font."""

    def __init__(self, g):
        self.g = g
        self.providers = [{"type": "space", "advances": {chr(first + bit): sign * (1 << bit)
                                                         for first, sign in ((0xE030, 1), (0xE040, -1)) for bit in range(9)}}]

    def add(self, name, char, pictures):
        """
        One picture or many in one file, each with the pixel of the screen where it begins, one character after the other. All have the
        same width, and lie on paper that begins where the highest of them does and reaches down to the line at least.
        """
        wide = pictures[0][1].width
        top = min(y for y, _ in pictures)
        top -= top % TWICE
        low = max([LINE] + [y + image.height for y, image in pictures])
        high = low - top + (low - top) % TWICE
        assert wide % TWICE == 0 and wide <= 256 and high <= 256, (name, wide, high)
        columns = max(1, min(len(pictures), 1024 // wide))
        whole = Image.new("RGBA", (wide * columns, high * math.ceil(len(pictures) / columns)), (0, 0, 0, 0))
        rows = []
        for i, (y, image) in enumerate(pictures):
            assert image.width == wide, name
            cell = Image.new("RGBA", (wide, high), (0, 0, 0, 0))
            cell.paste(image, (0, y - top))
            # Every picture is as wide as its paper: a corner that nobody sees keeps the game from cutting it.
            if cell.getpixel((wide - 1, high - 1))[3] == 0:
                cell.putpixel((wide - 1, high - 1), (255, 255, 255, 1))
            whole.paste(cell, (i % columns * wide, i // columns * high))
            if i % columns == 0:
                rows.append("")
            rows[-1] += chr(char + i)
        rows[-1] += "\0" * (columns - len(rows[-1]))
        self.g.save(whole, "textures", "font", FOLDER, name + ".png")
        self.providers.append({"type": "bitmap", "file": f"mchosting:font/{FOLDER}/{name}.png", "height": high // TWICE,
                               "ascent": (LINE - top) // TWICE, "chars": rows})

    def moving(self, name, char, pictures, zones=4):
        """Pictures at many heights: those that are low on the screen need less paper and get a file of their own."""
        many = math.ceil(len(pictures) / zones)
        for zone in range(zones):
            part = pictures[zone * many:(zone + 1) * many]
            if part:
                self.add(f"{name}_{zone}", char + zone * many, part)


def letters(g):
    """The letters of the windows, as wide as there (lowisko_okna.txt), once below the keys and once at the bottom of the screen."""
    import lowisko_windows as windows
    from PIL import ImageFont

    k = windows.K
    steps = {chr(0xE000 + bit): 1 << bit for bit in range(9)} | {chr(0xE010 + bit): -(1 << bit) for bit in range(9)}
    steps |= {chr(0xE020 + quarter): quarter / 4 for quarter in range(1, 4)}
    for size, name, line in (("l", "gora", RISE), ("m", "dol", (LINE - BOTTOM) // TWICE)):
        points, air, _ = windows.SIZES[size]
        face = ImageFont.truetype(windows.FACE, points)
        cap = -face.getbbox("H", anchor="ls")[1]
        boxes = [face.getbbox(letter, anchor="ls") for letter in windows.LETTERS]
        wide = max(box[2] - box[0] for box in boxes) + 6
        # The upper words need paper down to their line.
        paper = max(line, air + math.ceil((cap + max(box[3] for box in boxes) + 4) / k))
        columns, high = 16, paper * k
        image, d = sheet(wide * columns, high * math.ceil(len(boxes) / columns))
        rows = []
        for i, (letter, box) in enumerate(zip(windows.LETTERS, boxes)):
            place = (i % columns * wide + 3 - box[0], i // columns * high + air * k + cap)
            d.text(place, letter, font=face, fill=(255, 255, 255, 255), anchor="ls", stroke_width=3, stroke_fill=(7, 20, 34, 255))
            d.text(place, letter, font=face, fill=(255, 255, 255, 255), anchor="ls")
            if i % columns == 0:
                rows.append("")
            rows[-1] += letter
        rows[-1] += "\0" * (columns - len(rows[-1]))
        g.save(image, "textures", "font", FOLDER, f"slowa_{name}.png")
        g.write_json({"providers": [{"type": "space", "advances": steps},
                                    {"type": "bitmap", "file": f"mchosting:font/{FOLDER}/slowa_{name}.png", "height": paper,
                                     "ascent": line, "chars": rows}]}, "font", "lowisko_slowa", f"{name}.json")


def build(g):
    signs = Signs(g)
    water = TUBE_TOP + EDGE
    signs.add("rurka", 0xE000, [(TUBE_TOP, tube())])
    signs.add("szklo", 0xE001, [(water, glass())])
    signs.add("skrzynia", 0xE002, [(CHEST_TOP, chest())])
    signs.add("zegar", 0xE003, [(TIME_TOP, clock())])
    signs.add("szarpniecie", 0xE004, [(YANK_TOP, yank())])
    signs.add("strzalka", 0xE005, [(top, arrow()) for top in ARROW_TOPS])
    for i, words in enumerate(LADDER):
        signs.add(f"mnoznik_{i}", 0xE008 + i, [(BADGE_TOP, badge(words, STEPS[i]))])
    for bit in range(6):
        strip, d = sheet(2 << bit, TIME_HIGH - 4)
        for y in range(strip.height):
            light = (255, 236, 214, 180)[y]
            d.line((0, y, strip.width, y), (light, light, light, 255))
        signs.add(f"czas_{2 << bit}", 0xE010 + bit, [(TIME_TOP + 2, strip)])
    keys = [(KEYS_TOP, key(LETTERS[letter], KEY_WIDE, down)) for letter in "ADWS" for down in (False, True)]
    signs.add("klawisze", 0xE020, keys + [(KEYS_TOP, shine(KEY_WIDE))])
    space = written(SMALL, "SPACJA", 2)
    signs.add("spacja", 0xE02A, [(KEYS_TOP, key(space, SPACE_WIDE, False)), (KEYS_TOP, key(space, SPACE_WIDE, True)), (KEYS_TOP, shine(SPACE_WIDE))])
    signs.add("pole", 0xE060, [(water + y, block()) for y in range(0, TRACK, BLOCK)])
    # An end reaches to the next place where a block begins, but is never lower than its own edge.
    uppers = [(water + y, end(-(-(y + LEAST) // BLOCK) * BLOCK - y, True)) for y in range(TRACK - LEAST + 1)]
    lowers = [(water + (y - LEAST) // BLOCK * BLOCK, end(y - (y - LEAST) // BLOCK * BLOCK, False)) for y in range(LEAST, TRACK + 1)]
    signs.moving("gora_pola", 0xE100, uppers)
    signs.moving("dol_pola", 0xE180, lowers)
    signs.moving("postep", 0xE200, [(water + TRACK - high, done(high)) for high in range(TRACK, 0, -1)], 2)
    for i, (name, turn) in enumerate((("ryba", 0), ("ryba_gora", -28), ("ryba_dol", 28))):
        signs.moving(name, 0xE280 + i * 0x80, [(water + y, fish(turn)) for y in range(-SPARE, TRACK - FISH_HIGH + SPARE + 1)])
    g.write_json({"providers": signs.providers}, "font", FOLDER + ".json")
    letters(g)
    print(sum(len(row.strip("\0")) for each in signs.providers[1:] for row in each["chars"]), "pictures of the fight")


if __name__ == "__main__":
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import generator

    build(generator)
