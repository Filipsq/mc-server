"""Jak złowić Lewiatana: the clock that shows how fast a boat goes, beside the hotbar (Java: Dial.java, the numbers must match).

It is a font, mchosting:lowisko_licznik, in the line that the game writes above the hotbar. The pictures hang far below that line, so
that they stand on the lower edge of the screen: the face with its scale, one of NEEDLES hands, the digits and the three words for knots.
Every pixel of the screen has K x K pixels of a picture, as in the windows of the game.

Run it alone: python3 resourcepack/lowisko_dial.py
"""
import math
import os
import sys

from PIL import Image, ImageDraw, ImageFont

FOLDER = "lowisko_licznik"

# Pixels of a picture for one of the screen, and how many times finer it is drawn before that.
K, FINE = 3, 4

# The line above the hotbar stands so many pixels above the lower edge of the screen, and the clock so many.
LINE, FLOOR = 65, 1
WIDE, HIGH = 66, 48
# The middle of the hand, how long it is, and the plate for the number, counted from the upper left corner of the clock.
HUB, HAND, PLATE = (33, 32), 23, (5, 33, 61, 46)
# From the first to the last hand it turns nearly half a circle; at FULL of the way the boat goes as fast as it can by itself.
NEEDLES, FIRST, LAST, FULL = 25, 170, 10, .72

DIGIT_WIDE, DIGIT_TOP, WORDS = 7, 34, ("węzeł", "węzły", "węzłów")

INK, FACE, EDGE = (7, 20, 34), (13, 38, 62), (22, 62, 98)
GOLD, GOLD_LIGHT, GOLD_DARK = (222, 170, 84), (255, 222, 150), (140, 92, 40)
SLOW, FAIR, FAST, WILD = (95, 208, 255), (107, 235, 107), (255, 176, 58), (255, 92, 92)


def mixed(a, b, k):
    return tuple(round(a[i] + (b[i] - a[i]) * k) for i in range(3))


def sheet(w, h):
    image = Image.new("RGBA", (w * K * FINE, h * K * FINE), (0, 0, 0, 0))
    return image, ImageDraw.Draw(image)


def ready(image):
    """From the fine drawing to the picture; what is drawn over nothing keeps its colour at the edges."""
    w, h = image.width // FINE, image.height // FINE
    solid = image.getchannel("A")
    glued = Image.new("RGBa", image.size)
    glued = image.convert("RGBa")
    out = glued.resize((w, h), Image.BOX).convert("RGBA")
    out.putalpha(solid.resize((w, h), Image.BOX))
    return out


def at(place, angle, away):
    s = K * FINE
    return (place[0] + math.cos(math.radians(angle)) * away) * s, (place[1] - math.sin(math.radians(angle)) * away) * s


def disc(d, place, radius, colour):
    s = K * FINE
    x, y = place
    d.ellipse(((x - radius) * s, (y - radius) * s, (x + radius) * s, (y + radius) * s), colour + (255,))


def turn(part):
    return FIRST + (LAST - FIRST) * part


def scale(part):
    """The colours of the scale: blue, green, and from full speed on orange and red."""
    stops = ((0, SLOW), (.30, SLOW), (.46, FAIR), (FULL - .04, FAIR), (FULL + .04, FAST), (1, WILD))
    for (a, left), (b, right) in zip(stops, stops[1:]):
        if part <= b:
            return mixed(left, right, (part - a) / (b - a))
    return WILD


def face():
    image, d = sheet(WIDE, HIGH)
    s = K * FINE
    # The rim of brass, open at the bottom where the plate lies on it.
    for radius, colour in ((32, INK), (31, GOLD_DARK), (30.4, GOLD), (28.6, GOLD_DARK), (28, INK), (27.4, FACE)):
        disc(d, HUB, radius, colour)
    # Light falls on it from the upper left.
    d.arc([(HUB[0] - 30.4) * s, (HUB[1] - 30.4) * s, (HUB[0] + 30.4) * s, (HUB[1] + 30.4) * s], 195, 275, GOLD_LIGHT + (255,), round(1.1 * s))
    for i in range(24):
        disc(d, HUB, 27.4 - i * .9, mixed(FACE, EDGE, (i / 23) ** 1.4))
    steps = 160
    box = [(HUB[0] - 25.6) * s, (HUB[1] - 25.6) * s, (HUB[0] + 25.6) * s, (HUB[1] + 25.6) * s]
    for i in range(steps):
        a, b = turn(i / steps), turn((i + 1) / steps)
        d.arc(box, -a - .3, -b + .3, scale((i + .5) / steps) + (255,), round(3.4 * s))
    for i in range(13):
        part = i / 12
        long = 5.4 if i % 3 == 0 else 3.2
        d.line([at(HUB, turn(part), 25.8), at(HUB, turn(part), 25.8 - long)], (INK if i % 3 else (240, 248, 255)) + (255,), round((1.1 if i % 3 == 0 else .8) * s))
    x0, y0, x1, y1 = PLATE
    for grow, colour, corner in ((2, INK, 5), (1.2, GOLD_DARK, 4.4), (.8, GOLD, 4), (-.2, INK, 3), (-.8, (10, 28, 47), 2.6)):
        d.rounded_rectangle([(x0 - grow) * s, (y0 - grow) * s, (x1 + grow) * s, (y1 + grow) * s], corner * s, colour + (255,))
    d.line([(x0 + 2) * s, (y0 - .35) * s, (x1 - 14) * s, (y0 - .35) * s], GOLD_LIGHT + (255,), round(.6 * s))
    # Nothing of the disc shows below the plate.
    d.rectangle([0, (y1 + 2) * s, WIDE * s, HIGH * s], (0, 0, 0, 0))
    out = ready(image)
    # Beside the plate the lower half of the disc is cut off in a soft line.
    px = out.load()
    for y in range(round((HUB[1] + 7) * K), out.height):
        for x in list(range(0, round((x0 - 2) * K))) + list(range(round((x1 + 2) * K), out.width)):
            px[x, y] = (0, 0, 0, 0)
    return out


def needle(part):
    image, d = sheet(WIDE, PLATE[1] - 1)
    angle = turn(part)
    tip, left, right, tail = at(HUB, angle, HAND), at(HUB, angle + 90, 2.1), at(HUB, angle - 90, 2.1), at(HUB, angle + 180, 3)
    rim = [at(HUB, angle, HAND + 1.6), at(HUB, angle + 90, 3.1), at(HUB, angle - 90, 3.1)]
    d.polygon([rim[0], rim[1], rim[2]], INK + (255,))
    d.polygon([tip, left, tail], (255, 128, 104, 255))
    d.polygon([tip, right, tail], (214, 48, 52, 255))
    for radius, colour in ((4.6, INK), (3.9, GOLD_DARK), (3.4, GOLD), (1.6, GOLD_LIGHT)):
        disc(d, HUB, radius, colour)
    return ready(image)


def letters(text, high, colour=(255, 255, 255), wide=None, stroke=.9):
    """Words in the letters of the windows; ``high`` is how high the capitals are."""
    import lowisko_windows as windows

    s = K * FINE
    size = 10
    while True:
        face = ImageFont.truetype(windows.FACE, size)
        if -face.getbbox("H", anchor="ls")[1] >= high * s:
            break
        size += 1
    box = face.getbbox(text, anchor="ls")
    room = math.ceil((box[2] - box[0]) / s + 2 * stroke) if wide is None else wide
    low = max(0, box[3])
    tall = math.ceil((high * s + low) / s + 2 * stroke)
    image = Image.new("RGBA", (room * s, tall * s), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    place = ((room * s - (box[2] - box[0])) / 2 - box[0], (high + stroke) * s)
    d.text(place, text, font=face, fill=INK + (255,), anchor="ls", stroke_width=round(stroke * s), stroke_fill=INK + (255,))
    d.text(place, text, font=face, fill=colour + (255,), anchor="ls")
    return ready(image)


class Signs:
    """Collects the pictures of the font."""

    def __init__(self, g):
        self.g = g
        self.providers = [{"type": "space", "advances": {chr(first + bit): sign * (1 << bit)
                                                         for first, sign in ((0xE030, 1), (0xE040, -1)) for bit in range(9)}}]

    def add(self, name, first, top, pictures, columns=5):
        """Pictures of one size, one character after the other; ``top`` counts from the upper edge of the clock."""
        w, h = pictures[0].size
        assert w % K == 0 and w <= 256 and h <= 256, (name, w, h)
        # The game wants a whole number of pixels on the screen.
        paper = math.ceil(h / K) * K
        columns = min(columns, len(pictures))
        whole = Image.new("RGBA", (w * columns, paper * math.ceil(len(pictures) / columns)), (0, 0, 0, 0))
        rows = []
        for i, image in enumerate(pictures):
            assert image.size == (w, h), name
            cell = Image.new("RGBA", (w, paper), (0, 0, 0, 0))
            cell.paste(image, (0, 0))
            # Every picture is as wide as its paper: a corner that nobody sees keeps the game from cutting it.
            if cell.getpixel((w - 1, paper - 1))[3] == 0:
                cell.putpixel((w - 1, paper - 1), (255, 255, 255, 1))
            whole.paste(cell, (i % columns * w, i // columns * paper))
            if i % columns == 0:
                rows.append("")
            rows[-1] += chr(first + i)
        rows[-1] += "\0" * (columns - len(rows[-1]))
        self.g.save(whole, "textures", "font", FOLDER, name + ".png")
        # From the line down to the lower edge of the screen, and up again.
        ascent = HIGH + FLOOR - LINE - top
        self.providers.append({"type": "bitmap", "file": f"mchosting:font/{FOLDER}/{name}.png", "height": paper // K, "ascent": ascent,
                               "chars": rows})
        return w // K


def build(g):
    signs = Signs(g)
    signs.add("tarcza", 0xE000, 0, [face()])
    signs.add("wskazowka", 0xE100, 0, [needle(i / (NEEDLES - 1)) for i in range(NEEDLES)])
    signs.add("cyfry", 0xE010, DIGIT_TOP, [letters(str(digit), 8.4, wide=DIGIT_WIDE + 2) for digit in range(10)])
    words = [signs.add(f"wezly_{i}", 0xE020 + i, DIGIT_TOP + 2, [letters(word, 6, (143, 233, 255))]) for i, word in enumerate(WORDS)]
    g.write_json({"providers": signs.providers}, "font", FOLDER + ".json")
    print("clock:", NEEDLES, "hands, words", words, "wide")


if __name__ == "__main__":
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import generator

    build(generator)
