"""Wielkie Łowisko: the windows of the sellers and of the album (Java: lowisko/WindowArt.java and the windows that use it).

A window is a chest of six rows whose title draws everything: the painted ground, plates, buttons, bars and letters that
change. Every picture is a character of the font mchosting:lowisko_okna. Its height in the window is fixed by the font, its
place from left to right by characters that only move the pen. The slots hold our own 3D icons, or nothing that can be seen.

Which characters there are, how far they move the pen and how wide letters are is written to
lowisko/src/main/resources/lowisko_okna.txt for the Java side; run this file after every change.

Sizes are pixels of the window (176 by 222); everything is drawn four times larger.

Run it alone (python3 resourcepack/lowisko_windows.py) to make only these files again; `podglad` as argument draws an example.
"""
import json
import math
import os
import random
import sys

from PIL import Image, ImageDraw, ImageFilter, ImageFont

import lowisko_barter
import lowisko_charms
import lowisko_crew
import lowisko_plots
import lowisko_skills
import lowisko_stats
import lowisko_travel
import lowisko_treasure

K = 4
W, H = 176, 222
FONT = "lowisko_okna"
FACE = "/usr/share/fonts/opentype/inter/Inter-ExtraBold.otf"
TABLE = os.path.join("..", "lowisko", "src", "main", "resources", "lowisko_okna.txt")
LETTERS = ("ABCDEFGHIJKLMNOPQRSTUVWXYZĄĆĘŁŃÓŚŹŻabcdefghijklmnopqrstuvwxyząćęłńóśźż0123456789"
           ".,:;!?+-–/%()×„”'=_")
# Size of the letters, air above the capitals for accents, height of the cell; all in pixels of the window but the first.
SIZES = {"s": (28, 2, 9), "m": (34, 2, 11), "l": (45, 3, 15)}
# The upper edge of the capitals, where the windows write. Every one more costs memory of the player's game.
TOPS = {"s": [23, 37, 41, 45, 50, 54, 55, 56, 59, 63, 64, 69, 73, 74, 78, 81, 87, 91, 92, 95, 96, 98, 99, 110, 113, 119, 123, 130, 132, 140, 144, 146, 156, 158, 162, 166, 176, 184],
        "m": [11, 24, 39, 44, 57, 58, 62, 75, 77, 80, 93, 95, 98, 113, 133, 147, 165, 183], "l": [10, 40, 47, 56]}

GOLD, GOLD_DARK, INK = "#ffc93c", "#8a5a14", "#071422"
RARITY = {"zwykla": "#9fb0bd", "niezwykla": "#6beb6b", "rzadka": "#5cb8ff", "bardzo_rzadka": "#4be3d0",
          "epicka": "#c77dff", "legendarna": "#ffc93c", "mityczna": "#ff5c8a", "pradawna": "#ff8a3c", "sekretna": "#f4f0ff"}


def rgb(value, alpha=255):
    value = value.lstrip("#")
    return tuple(int(value[i:i + 2], 16) for i in (0, 2, 4)) + (alpha,)


def mix(a, b, t):
    a, b = rgb(a), rgb(b)
    return "#%02x%02x%02x" % tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))


def s(v):
    return round(v * K)


def sheet(w, h):
    return Image.new("RGBA", (s(w), s(h)), (0, 0, 0, 0))


def fade(size, top, low):
    column = Image.new("RGBA", (1, size[1]))
    for y in range(size[1]):
        column.putpixel((0, y), rgb(mix(top, low, y / max(1, size[1] - 1))))
    return column.resize(size)


def plate(image, box, top, low, edge, radius=3, line=.75, gloss=0.):
    """A plate that gets darker to the bottom, with a bright edge and a dark one around it."""
    x0, y0, x1, y1 = (s(v) for v in box)
    size = (x1 - x0, y1 - y0)
    mask = Image.new("L", size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, size[0] - 1, size[1] - 1), radius=s(radius), fill=255)
    face = fade(size, top, low)
    if gloss:
        light = Image.new("RGBA", size, (0, 0, 0, 0))
        ImageDraw.Draw(light).rounded_rectangle((s(1.4), s(1.2), size[0] - s(1.4), size[1] * .46), radius=s(radius * .7),
                                                fill=(255, 255, 255, round(255 * gloss)))
        face.alpha_composite(light)
    image.paste(face, (x0, y0), mask)
    d = ImageDraw.Draw(image)
    d.rounded_rectangle((x0, y0, x1 - 1, y1 - 1), radius=s(radius), outline=rgb(INK), width=s(.75))
    d.rounded_rectangle((x0 + s(.75), y0 + s(.75), x1 - 1 - s(.75), y1 - 1 - s(.75)), radius=s(max(.5, radius - .75)), outline=rgb(edge),
                        width=max(2, s(line)))


def star(d, x, y, r, colour):
    points = []
    for i in range(8):
        a, rad = i * math.pi / 4, r if i % 2 == 0 else r * .24
        points.append((s(x + rad * math.cos(a)), s(y + rad * math.sin(a))))
    d.polygon(points, fill=colour)


# ---- the ground --------------------------------------------------------------------------------------------------------


def ground():
    """Deep water in a wooden frame: a bar with waves on top, a well for every thing of the hotbar below."""
    image = sheet(W, H)
    d = ImageDraw.Draw(image)
    d.rounded_rectangle((0, 0, s(W) - 1, s(H) - 1), radius=s(5), fill=rgb("#2a1608"))
    wood = Image.new("RGBA", image.size, (0, 0, 0, 0))
    wd = ImageDraw.Draw(wood)
    chance = random.Random(7)
    wd.rounded_rectangle((s(.75), s(.75), s(W - .75) - 1, s(H - .75) - 1), radius=s(4.5), fill=rgb("#9a6432"))
    for i in range(130):
        x, y, long = chance.random() * W, chance.random() * H, 8 + chance.random() * 22
        tone = rgb(chance.choice(("#7d4c22", "#b07a42", "#8a5628")), 150)
        if chance.random() < .5:
            wd.line((s(x), s(y), s(x + long), s(y)), fill=tone, width=2)
        else:
            wd.line((s(x), s(y), s(x), s(y + long)), fill=tone, width=2)
    mask = Image.new("L", image.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((s(.75), s(.75), s(W - .75) - 1, s(H - .75) - 1), radius=s(4.5), fill=255)
    image.paste(wood, (0, 0), mask)
    # The water inside.
    x0, y0, x1, y1 = 4, 4, W - 4, H - 4
    size = (s(x1 - x0), s(y1 - y0))
    sea = fade(size, "#14587a", "#061524")
    rays = Image.new("RGBA", size, (0, 0, 0, 0))
    rd = ImageDraw.Draw(rays)
    for x, wide in ((22, 12), (58, 18), (104, 10), (134, 20)):
        rd.polygon([(s(x), 0), (s(x + wide), 0), (s(x + wide - 34), size[1] * .8), (s(x - 48), size[1] * .8)], fill=rgb("#8fe9ff", 20))
    sea.alpha_composite(rays.filter(ImageFilter.GaussianBlur(10)))
    sd = ImageDraw.Draw(sea)
    for i in range(34):
        x, y, r = chance.random() * (x1 - x0), 34 + chance.random() * 180, .5 + chance.random() * 1.6
        sd.ellipse((s(x - r), s(y - r), s(x + r), s(y + r)), outline=rgb("#8fe9ff", 60), width=2)
    inner = Image.new("L", size, 0)
    ImageDraw.Draw(inner).rounded_rectangle((0, 0, size[0] - 1, size[1] - 1), radius=s(2.5), fill=255)
    image.paste(sea, (s(x0), s(y0)), inner)
    d = ImageDraw.Draw(image)
    d.rounded_rectangle((s(x0) - 3, s(y0) - 3, s(x1) + 2, s(y1) + 2), radius=s(3), outline=rgb("#2a1608"), width=3)
    d.rounded_rectangle((s(x0), s(y0), s(x1) - 1, s(y1) - 1), radius=s(2.5), outline=rgb(GOLD), width=2)
    # The bar: a bright sky of water with foam at its lower edge.
    top = fade((s(x1 - x0) - 4, s(29)), "#3fb2e6", "#1b6ea6")
    td = ImageDraw.Draw(top)
    for row, (tone, base, high) in enumerate((("#2f97cf", 19, 2.6), ("#57c4ee", 22.6, 2.2), ("#e8fbff", 26.4, 1.7))):
        points = [(x, s(base + high * math.sin(x / s(1) * .42 + row * 1.9) * .5 + high * .5)) for x in range(0, top.width + 1, 2)]
        td.polygon(points + [(top.width, top.height), (0, top.height)], fill=rgb(tone))
    points = [(x, s(27.4 + 1.5 * math.sin(x / s(1) * .42 + 3.8) * .5 + .8)) for x in range(0, top.width + 1, 2)]
    td.polygon(points + [(top.width, top.height), (0, top.height)], fill=rgb("#14587a"))
    bar = Image.new("L", top.size, 255)
    image.paste(top, (s(x0) + 2, s(y0) + 2), bar)
    d.rounded_rectangle((s(x0), s(y0), s(x1) - 1, s(y1) - 1), radius=s(2.5), outline=rgb(GOLD), width=2)
    for x, y, r in ((9, 9.5, 1.5), (101, 8.5, 1.2), (28, 25, 1)):
        star(d, x, y, r, rgb("#ffffff", 220))
    # Shells of the player.
    plate(image, (112, 7.5, 169, 20.5), "#0b2438", "#071827", GOLD, 3.4, .6)
    image.alpha_composite(shell(11), (s(114.4), s(8.6)))
    for i in range(9):
        x, y = 7 + i * 18, 196
        plate(image, (x + .4, y + .4, x + 17.6, y + 17.6), "#0c2b42", "#0a2236", "#2b6a8c", 1.8, .5)
    for x, y in ((2.1, 2.1), (W - 2.1, 2.1), (2.1, H - 2.1), (W - 2.1, H - 2.1)):
        d.ellipse((s(x - 1.3), s(y - 1.3), s(x + 1.3), s(y + 1.3)), fill=rgb(GOLD), outline=rgb("#2a1608"), width=2)
    return image


# ---- small pictures ----------------------------------------------------------------------------------------------------


def big(size, paint, k=4):
    """Paints in units of a hundredth and makes it smaller, so that edges are smooth."""
    n = s(size) * k
    image = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    paint(ImageDraw.Draw(image), n / 100)
    return image.resize((s(size), s(size)), Image.LANCZOS)


def shell(size):
    """A muszelka: a scallop with ribs."""
    def paint(d, u):
        d.ellipse((4 * u, 6 * u, 96 * u, 92 * u), fill=rgb(INK))
        d.polygon([(30 * u, 78 * u), (70 * u, 78 * u), (76 * u, 99 * u), (24 * u, 99 * u)], fill=rgb(INK))
        d.ellipse((10 * u, 12 * u, 90 * u, 86 * u), fill=rgb("#ffb347"))
        d.polygon([(34 * u, 78 * u), (66 * u, 78 * u), (70 * u, 93 * u), (30 * u, 93 * u)], fill=rgb("#ff9a3c"))
        for i, a in enumerate((-66, -40, -14, 14, 40, 66)):
            x = 50 + 41 * math.sin(math.radians(a))
            y = 50 - 34 * math.cos(math.radians(a))
            d.line((50 * u, 84 * u, x * u, y * u), fill=rgb("#ffe7a8" if i % 2 else "#fff6dc"), width=round(8 * u))
        d.arc((10 * u, 12 * u, 90 * u, 86 * u), 180, 360, fill=rgb("#fff6dc"), width=round(5 * u))
    return big(size, paint)


def tick(size):
    def paint(d, u):
        d.ellipse((2 * u, 2 * u, 98 * u, 98 * u), fill=rgb(INK))
        d.ellipse((8 * u, 8 * u, 92 * u, 92 * u), fill=rgb("#35b558"))
        d.line((27 * u, 52 * u, 44 * u, 69 * u, 74 * u, 33 * u), fill=rgb("#ffffff"), width=round(14 * u), joint="curve")
    return big(size, paint)


def hook(size):
    """In the hand now: a hook in gold."""
    def paint(d, u):
        d.ellipse((2 * u, 2 * u, 98 * u, 98 * u), fill=rgb(INK))
        d.ellipse((8 * u, 8 * u, 92 * u, 92 * u), fill=rgb(GOLD))
        star_points = []
        for i in range(10):
            a, r = -math.pi / 2 + i * math.pi / 5, 33 if i % 2 == 0 else 14
            star_points.append(((50 + r * math.cos(a)) * u, (52 + r * math.sin(a)) * u))
        d.polygon(star_points, fill=rgb("#ffffff"))
    return big(size, paint)


def lock(size):
    def paint(d, u):
        d.arc((26 * u, 6 * u, 74 * u, 62 * u), 180, 360, fill=rgb(INK), width=round(20 * u))
        d.arc((30 * u, 10 * u, 70 * u, 60 * u), 180, 360, fill=rgb("#c9d6e2"), width=round(11 * u))
        d.rounded_rectangle((14 * u, 40 * u, 86 * u, 96 * u), radius=10 * u, fill=rgb(INK))
        d.rounded_rectangle((20 * u, 46 * u, 80 * u, 90 * u), radius=7 * u, fill=rgb("#8fa3b5"))
        d.ellipse((42 * u, 56 * u, 58 * u, 72 * u), fill=rgb(INK))
        d.rectangle((46 * u, 66 * u, 54 * u, 82 * u), fill=rgb(INK))
    return big(size, paint)


def arrow(size, left):
    def paint(d, u):
        def f(points):
            return [((x if left else 100 - x) * u, y * u) for x, y in points]
        d.polygon(f(((2, 50), (54, 4), (54, 28), (98, 28), (98, 72), (54, 72), (54, 96))), fill=rgb(INK))
        d.polygon(f(((11, 50), (47, 18), (47, 35), (91, 35), (91, 65), (47, 65), (47, 82))), fill=rgb(GOLD))
        d.polygon(f(((11, 50), (47, 18), (47, 35), (91, 35), (91, 46), (40, 46))), fill=rgb("#fff0b8"))
    return big(size, paint)


def person(size):
    def paint(d, u):
        d.ellipse((30 * u, 4 * u, 70 * u, 46 * u), fill=rgb(INK))
        d.rounded_rectangle((14 * u, 44 * u, 86 * u, 98 * u), radius=26 * u, fill=rgb(INK))
        d.ellipse((36 * u, 10 * u, 64 * u, 40 * u), fill=rgb("#ffffff"))
        d.rounded_rectangle((21 * u, 51 * u, 79 * u, 98 * u), radius=20 * u, fill=rgb("#ffffff"))
        d.rectangle((14 * u, 92 * u, 86 * u, 100 * u), fill=rgb(INK))
    return big(size, paint)


def little_fish(size):
    """How many fish there is room for."""
    def paint(d, u):
        for more, tone in ((0, INK), (7, "#9fe0ff")):
            d.polygon([((64 + more) * u, 50 * u), ((99 - more) * u, (20 + more * 1.6) * u), ((99 - more) * u, (80 - more * 1.6) * u)],
                      fill=rgb(tone))
            d.ellipse(((1 + more) * u, (20 + more) * u, (77 - more * .6) * u, (80 - more) * u), fill=rgb(tone))
        d.ellipse((20 * u, 38 * u, 32 * u, 50 * u), fill=rgb(INK))
    return big(size, paint)


def sign(size, name, on):
    """The tabs of the album. The first five are the islands as one sees them from far away; the shipwright shows with them where
    a boat gets to, grey where it does not."""
    tone = {"latarnia": "#3a8fe0", "koral": "#1fb8a6", "snieg": "#58aef0", "ogien": "#ffb347", "burza": "#4b3a9e", "wielka": "#1d3f8a",
            "miejsca": "#c98414", "goscie": "#7a3fd0", "skarby": "#2b7a4a"}[name] if on else "#33475a"
    white, red, gold = ("#ffffff", "#ff5a46", "#ffe45a") if on else ("#8a9cab", "#6f8496", "#8a9cab")

    def paint(d, u):
        d.rounded_rectangle((2 * u, 2 * u, 98 * u, 98 * u), radius=22 * u, fill=rgb(INK))
        d.rounded_rectangle((8 * u, 8 * u, 92 * u, 92 * u), radius=17 * u, fill=rgb(tone))
        if name == "latarnia":
            d.polygon([(38 * u, 40 * u), (62 * u, 40 * u), (70 * u, 86 * u), (30 * u, 86 * u)], fill=rgb(white))
            d.polygon([(35.5 * u, 54 * u), (64.5 * u, 54 * u), (67 * u, 68 * u), (33 * u, 68 * u)], fill=rgb(red))
            d.rectangle((38 * u, 25 * u, 62 * u, 40 * u), fill=rgb(gold))
            d.polygon([(34 * u, 26 * u), (50 * u, 13 * u), (66 * u, 26 * u)], fill=rgb(red))
            d.polygon([(66 * u, 28 * u), (90 * u, 20 * u), (90 * u, 44 * u), (66 * u, 37 * u)], fill=rgb(gold))
        elif name == "koral":
            pink = "#ff7fb0" if on else "#8a9cab"
            for x, top in ((28, 42), (50, 20), (72, 36)):
                d.line((50 * u, 86 * u, x * u, 62 * u, x * u, top * u), fill=rgb(pink), width=round(12 * u), joint="curve")
                d.ellipse(((x - 9) * u, (top - 9) * u, (x + 9) * u, (top + 9) * u), fill=rgb(pink))
            d.ellipse((44 * u, 34 * u, 66 * u, 50 * u), fill=rgb(pink))
        elif name in ("snieg", "ogien", "burza"):
            def f(*points):
                return [(x * u, y * u) for x, y in points]

            def lit(colour, grey):
                return rgb(colour if on else grey)
            if name == "snieg":
                # An iceberg, most of it under water.
                d.rounded_rectangle((8 * u, 60 * u, 92 * u, 92 * u), radius=17 * u, fill=lit("#1f6fb8", "#263746"))
                d.rectangle((8 * u, 60 * u, 92 * u, 72 * u), fill=lit("#1f6fb8", "#263746"))
                d.polygon(f((22, 60), (80, 60), (66, 82), (40, 80)), fill=lit("#8fd0f7", "#51677a"))
                d.polygon(f((13, 60), (29, 33), (40, 42), (56, 13), (74, 38), (87, 60)), fill=lit("#ffffff", "#8a9cab"))
                d.polygon(f((56, 13), (74, 38), (87, 60), (62, 60), (52, 38)), fill=lit("#c4e8ff", "#6f8496"))
            elif name == "ogien":
                # A volcano that throws sparks.
                for x, y, r in ((36, 22, 5), (51, 14, 6.5), (66, 23, 5)):
                    d.ellipse(((x - r) * u, (y - r) * u, (x + r) * u, (y + r) * u), fill=lit("#ff4a24", "#8a9cab"))
                d.polygon(f((9, 90), (36, 34), (66, 34), (91, 90), (84, 92), (16, 92)), fill=lit("#5b2b2a", "#51677a"))
                d.polygon(f((36, 34), (66, 34), (74, 52), (66, 60), (61, 50), (54, 76), (46, 54), (38, 66), (30, 46)), fill=lit("#ff4a24", "#8a9cab"))
                d.polygon(f((41, 34), (61, 34), (62, 42), (54, 58), (48, 44), (40, 48)), fill=lit("#ffe45a", "#a9b8c4"))
            else:
                # A temple on the bottom of the sea.
                d.polygon(f((14, 40), (50, 15), (86, 40)), fill=lit("#6ff0d0", "#8a9cab"))
                d.rectangle((18 * u, 44 * u, 82 * u, 51 * u), fill=lit("#3fcbb0", "#6f8496"))
                for x, top in ((21, 54), (44, 54), (67, 64)):
                    d.rectangle((x * u, top * u, (x + 12) * u, 77 * u), fill=lit("#6ff0d0", "#8a9cab"))
                d.rectangle((14 * u, 79 * u, 86 * u, 87 * u), fill=lit("#3fcbb0", "#6f8496"))
                for x, y, r in ((22, 21, 5), (31, 13, 3.4)):
                    d.ellipse(((x - r) * u, (y - r) * u, (x + r) * u, (y + r) * u), fill=lit("#c9bcff", "#6f8496"))
        elif name == "wielka":
            d.ellipse((14 * u, 32 * u, 72 * u, 70 * u), fill=rgb(white))
            d.polygon([(64 * u, 51 * u), (90 * u, 28 * u), (84 * u, 51 * u), (90 * u, 74 * u)], fill=rgb(white))
            d.polygon([(36 * u, 36 * u), (52 * u, 16 * u), (56 * u, 38 * u)], fill=rgb(white))
            d.ellipse((24 * u, 44 * u, 32 * u, 52 * u), fill=rgb(INK))
        elif name == "goscie":
            for x, y in ((30, 12), (12, 38), (22, 22)):
                d.line((60 * u, 58 * u, x * u, y * u), fill=rgb("#c8a4ff" if on else "#51677a"), width=round(8 * u))
            points = [((58 + r * math.cos(a)) * u, (58 + r * math.sin(a)) * u)
                      for a, r in ((-math.pi / 2 + i * math.pi / 5, 33 if i % 2 == 0 else 14) for i in range(10))]
            d.polygon(points, fill=rgb(gold))
        elif name == "skarby":
            brown, lid = ("#8a4f22", "#b8703a") if on else ("#51677a", "#6f8496")
            d.rounded_rectangle((15 * u, 24 * u, 85 * u, 82 * u), radius=9 * u, fill=rgb(INK))
            d.rounded_rectangle((20 * u, 29 * u, 80 * u, 50 * u), radius=7 * u, fill=rgb(lid))
            d.rectangle((20 * u, 53 * u, 80 * u, 77 * u), fill=rgb(brown))
            for x in (27, 66):
                d.rectangle((x * u, 29 * u, (x + 7) * u, 77 * u), fill=rgb(gold))
            d.rounded_rectangle((42 * u, 43 * u, 58 * u, 63 * u), radius=3 * u, fill=rgb(INK))
            d.rounded_rectangle((45 * u, 46 * u, 55 * u, 60 * u), radius=2 * u, fill=rgb(gold))
        else:
            points = []
            for i in range(8):
                a, r = i * math.pi / 4, 38 if i % 2 == 0 else 11
                points.append(((50 + r * math.cos(a)) * u, (50 + r * math.sin(a)) * u))
            d.polygon(points, fill=rgb(white))
            d.polygon([(50 * u, 12 * u), (58 * u, 42 * u), (50 * u, 50 * u), (42 * u, 42 * u)], fill=rgb(red))
    return big(size, paint)


def simple(w, h, *args, **kw):
    image = sheet(w, h)
    plate(image, (0, 0, w, h), *args, **kw)
    return image


def gem(size, found):
    """A cut stone for a version of a fish: white, for the game to colour, or the empty place of one that is missing."""
    outline = ((50, 2), (96, 38), (50, 98), (4, 38))

    def paint(d, u):
        def f(points):
            return [(x * u, y * u) for x, y in points]
        d.polygon(f(outline), fill=rgb(INK) if found else rgb("#04101b", 210))
        if found:
            rim = 14 if size > 5 else 8
            d.polygon(f(((50, rim), (96 - rim, 39), (50, 98 - rim * 1.25), (4 + rim, 39))), fill=(225, 225, 225, 255))
            d.polygon(f(((50, rim), (68, 39), (50, 98 - rim * 1.25), (32, 39))), fill=(255, 255, 255, 255))
            d.polygon(f(((68, 39), (96 - rim, 39), (50, 98 - rim * 1.25))), fill=(178, 178, 178, 255))
        else:
            d.line(f(outline + outline[:1]), fill=rgb("#4d6b80", 150), width=round((7 if size > 5 else 9) * u), joint="curve")
    return big(size, paint)


def group():
    """A frame around the guests of one event, for the game to give it the colour of the event."""
    image = sheet(71.5, 26.5)
    d = ImageDraw.Draw(image)
    d.rounded_rectangle((0, 0, image.width - 1, image.height - 1), radius=s(3), fill=(255, 255, 255, 46), outline=(255, 255, 255, 225), width=s(.6))
    return image


def niche():
    """What stands behind a big picture: a round light in a dark well."""
    image = simple(54, 52, "#0d3450", "#071c2e", "#3f9cc4", 4, .7)
    glow = Image.new("RGBA", image.size, (0, 0, 0, 0))
    ImageDraw.Draw(glow).ellipse((s(9), s(8), s(45), s(44)), fill=rgb("#5fd0ff", 120))
    glow = glow.filter(ImageFilter.GaussianBlur(26))
    mask = Image.new("L", image.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((s(1.6), s(1.6), s(52.4), s(50.4)), radius=s(3), fill=255)
    clear = Image.new("RGBA", image.size, (0, 0, 0, 0))
    clear.paste(glow, (0, 0), mask)
    image.alpha_composite(clear)
    return image


def brush(size):
    """The painter: a brush with wet paint on it."""
    def paint(d, u):
        def f(points):
            return [(x * u, y * u) for x, y in points]
        d.line(f(((90, 10), (46, 54))), fill=rgb(INK), width=round(27 * u))
        d.ellipse((76 * u, -4 * u, 104 * u, 24 * u), fill=rgb(INK))
        d.polygon(f(((60, 62), (38, 40), (14, 58), (0, 100), (42, 86))), fill=rgb(INK))
        d.line(f(((88, 12), (52, 48))), fill=rgb("#ffc93c"), width=round(13 * u))
        d.polygon(f(((62, 48), (52, 38), (44, 46), (54, 56))), fill=rgb("#e8f4ff"))
        d.polygon(f(((52, 58), (42, 48), (22, 62), (10, 90), (38, 80))), fill=rgb("#ff5aa8"))
        d.polygon(f(((42, 48), (47, 53), (24, 74), (22, 62))), fill=rgb("#ffb0d8"))
    return big(size, paint)


def painter():
    """The button that leads to the painter: all colours of a rainbow and a brush."""
    image = simple(53, 18, "#a05cf0", "#5b2aa8", "#f0d0ff", 3.4, .8, .2)
    image.alpha_composite(brush(12), (s(5), s(3)))
    return image


def blob(size):
    """A drop of paint, white for the game to colour; its shine lies over it, see shine()."""
    def paint(d, u):
        d.ellipse((1 * u, 1 * u, 99 * u, 99 * u), fill=rgb(INK))
        d.ellipse((7 * u, 7 * u, 93 * u, 93 * u), fill=(196, 196, 196, 255))
        d.ellipse((7 * u, 7 * u, 93 * u, 84 * u), fill=(255, 255, 255, 255))
    return big(size, paint)


def shine(size):
    image = Image.new("RGBA", (s(size), s(size)), (0, 0, 0, 0))
    big_ = Image.new("RGBA", (s(size) * 4, s(size) * 4), (0, 0, 0, 0))
    d, u = ImageDraw.Draw(big_), s(size) * 4 / 100
    d.ellipse((22 * u, 15 * u, 62 * u, 38 * u), fill=(255, 255, 255, 150))
    d.ellipse((68 * u, 30 * u, 78 * u, 40 * u), fill=(255, 255, 255, 130))
    image.alpha_composite(big_.resize(image.size, Image.LANCZOS))
    return image


def strip(w, h):
    """White, for the game to colour: one step of a bar."""
    image = sheet(w, h)
    d = ImageDraw.Draw(image)
    d.rectangle((0, 0, s(w), s(h)), fill=(225, 225, 225, 255))
    d.rectangle((0, 0, s(w), s(h * .38)), fill=(255, 255, 255, 255))
    d.rectangle((0, s(h * .8), s(w), s(h)), fill=(170, 170, 170, 255))
    return image


def box(w, h, lit):
    image = sheet(w, h)
    d = ImageDraw.Draw(image)
    d.rounded_rectangle((0, 0, s(w) - 1, s(h) - 1), radius=s(1.6), fill=rgb(INK))
    d.rounded_rectangle((s(.8), s(.8), s(w - .8) - 1, s(h - .8) - 1), radius=s(1.1), fill=rgb("#ffc93c" if lit else "#1d3f57"))
    if lit:
        d.rounded_rectangle((s(1.4), s(1.3), s(w - 1.4) - 1, s(h * .45)), radius=s(.8), fill=rgb("#ffeaa6"))
    return image


def pearl(d, x, y, r):
    """A point for the tree of skills."""
    for more, tone, up in ((.7, INK, 0), (0, "#b98a2c", 0), (-.35, "#ffe9b0", -.12), (-r * .5, "#ffffff", -r * .3)):
        q = r + more
        d.ellipse((s(x + up - q), s(y + up - q), s(x + up + q), s(y + up + q)), fill=rgb(tone))


def points():
    """The upper right corner of the tree of skills: it lies over the shells."""
    image = sheet(57, 14)
    plate(image, (0, .5, 57, 13.5), "#0b2438", "#071827", GOLD, 3.4, .6)
    d = ImageDraw.Draw(image)
    pearl(d, 7.4, 7, 3.5)
    face = ImageFont.truetype(FACE, 26)
    d.text((s(13.5), s(9.4)), "Punkty", font=face, fill=rgb("#fff3b0"), anchor="ls")
    return image


def level():
    """The level of the player, with a groove for the bar."""
    image = simple(53.5, 18, "#17496a", "#0d2d44", "#2f7aa0", 3, .6)
    plate(image, (3, 11, 51, 17 - .5), "#061524", "#0a2236", "#28536e", 2, .5)
    return image


def speech(w, h, tip, x):
    """A bubble with its tip at the bottom, for somebody below."""
    image = sheet(w, h + tip)
    plate(image, (0, 0, w, h), "#3f9fe6", "#1d5fa4", "#d6f0ff", 5, .7, .16)
    d = ImageDraw.Draw(image)
    d.polygon([(s(x), s(h - .8)), (s(x + 9), s(h - .8)), (s(x + 2), s(h + tip - .4))], fill=rgb(INK))
    d.polygon([(s(x + 1), s(h - .8)), (s(x + 7.6), s(h - .8)), (s(x + 2.5), s(h + tip - 2))], fill=rgb("#d6f0ff"))
    d.polygon([(s(x + 1.9), s(h - 1.6)), (s(x + 6.6), s(h - 1.6)), (s(x + 3), s(h + tip - 3.4))], fill=rgb("#1d5fa4"))
    return image


def pot():
    """What the tree grows out of: a ring of coral around the head of the player."""
    image = sheet(18, 18)
    d = ImageDraw.Draw(image)
    for more, tone in ((0, INK), (-.75, "#1c8f86"), (-1.3, "#5fe0c8")):
        for i in range(12):
            a, r = i * math.pi / 6, 1.95 + more
            x, y = 9 + 7. * math.cos(a), 9 + 7. * math.sin(a)
            if r > 0:
                d.ellipse((s(x - r), s(y - r), s(x + r), s(y + r)), fill=rgb(tone))
        d.ellipse((s(9 - 7.6 - more), s(9 - 7.6 - more), s(9 + 7.6 + more), s(9 + 7.6 + more)), fill=rgb(tone))
    d.ellipse((s(2.9), s(2.9), s(15.1), s(15.1)), fill=rgb(INK))
    d.ellipse((s(3.4), s(3.4), s(14.6), s(14.6)), fill=rgb("#0e3a52"))
    return image


def stamp(size, found):
    """One stamp of the tavern: red ink with a fish in a ring, a little askew and worn; or the pale place for the next one."""
    ink = "#ff6a5a" if found else "#5b88a3"

    def paint(d, u):
        if found:
            d.ellipse((3 * u, 3 * u, 97 * u, 97 * u), fill=rgb("#fff1dc"))
        d.ellipse((7 * u, 7 * u, 93 * u, 93 * u), outline=rgb(ink), width=round(9 * u))
        d.ellipse((22 * u, 33 * u, 66 * u, 67 * u), fill=rgb(ink))
        d.polygon([(58 * u, 50 * u), (80 * u, 33 * u), (76 * u, 50 * u), (80 * u, 67 * u)], fill=rgb(ink))
        d.ellipse((31 * u, 42 * u, 39 * u, 50 * u), fill=rgb("#fff1dc" if found else "#0b2538"))
        if found:
            # Ink never covers everything.
            chance = random.Random(3)
            for _ in range(26):
                x, y, r = 8 + chance.random() * 84, 8 + chance.random() * 84, 1 + chance.random() * 2.2
                d.ellipse(((x - r) * u, (y - r) * u, (x + r) * u, (y + r) * u), fill=rgb("#fff1dc"))
    image = big(size, paint)
    if not found:
        image.putalpha(image.getchannel("A").point(lambda a: a * 120 // 255))
        return image
    return image.rotate(16, Image.BICUBIC)


def cooking(size):
    """A fish that waits for the cook: a pot that steams, on orange."""
    def paint(d, u):
        d.ellipse((2 * u, 2 * u, 98 * u, 98 * u), fill=rgb(INK))
        d.ellipse((8 * u, 8 * u, 92 * u, 92 * u), fill=rgb("#ff8a2e"))
        d.rounded_rectangle((26 * u, 46 * u, 74 * u, 77 * u), radius=9 * u, fill=rgb("#ffffff"))
        d.rounded_rectangle((16 * u, 40 * u, 84 * u, 50 * u), radius=4 * u, fill=rgb("#ffffff"))
        for x in (38, 58):
            d.line(((x + 3) * u, 33 * u, (x - 3) * u, 25 * u, (x + 3) * u, 17 * u), fill=rgb("#ffffff"), width=round(7 * u), joint="curve")
    return big(size, paint)


# name: (picture, upper edges in the window) and, if it does not begin where it is put, how far right and down of that. One
# character for every edge.
def pictures():
    rows = [17 + 18 * r for r in range(6)]
    all_ = {"okno": (ground(), [0])}
    button = {"zielony": ("#4fd06a", "#1f8a3c", "#b8ffb0"), "szary": ("#4a5b6b", "#2c3a47", "#7f93a5"), "niebieski": ("#3fa9ee", "#1a64a8", "#b4e6ff"),
              "czerwony": ("#f0604a", "#a82a22", "#ffc2b0"), "zloty": ("#ffcf4d", "#c98414", "#fff2b8")}
    for name, (top, low, edge) in button.items():
        all_[f"szeroki_{name}"] = (simple(144, 18, top, low, edge, 3.4, .8, .2), [rows[5]])
        all_[f"guzik_{name}"] = (simple(90, 18, top, low, edge, 3.4, .8, .2), [rows[5]])
        all_[f"pol_{name}"] = (simple(53, 18, top, low, edge, 3.4, .8, .2), [rows[5]])
        if name in ("zielony", "szary", "zloty"):
            all_[f"cztery_{name}"] = (simple(71.5, 18, top, low, edge, 3.4, .8, .2), [rows[5]])
    for name in ("zielony", "szary"):
        top, low, edge = button[name]
        all_[f"wielki_{name}"] = (simple(162, 34, top, low, edge, 5, 1, .2), [rows[1]])
    # The shelves of the shipwright and the coats of a boat are tabs in the first row.
    for name, look in {"tak": ("#ffcf4d", "#c98414", "#fff2b8"), "nie": ("#2f7fb0", "#164a70", "#8fd4f5")}.items():
        all_[f"polka_{name}"] = (simple(35.5, 13, *look, 3, .7, .16), [21])
        all_[f"polka_szeroka_{name}"] = (simple(53.5, 13, *look, 3, .7, .16), [21])
    all_["pol_malarz"] = (painter(), [rows[5]])
    for name in ("szary", "niebieski"):
        picture, tops = all_[f"pol_{name}"]
        all_[f"pol_{name}"] = (picture, [rows[4], *tops])
    all_["farba"] = (blob(13), [r + 2 for r in rows[1:5]])
    all_["polysk"] = (shine(13), [r + 2 for r in rows[1:5]])
    all_["kropka"] = (blob(9), [23])
    all_["zamek_duzy"] = (lock(16), [87])
    all_["dwa_zielony"] = (simple(35.5, 18, *button["zielony"], 3, .7, .1), [rows[5]])
    all_["cena"] = (shell(8), [r + 10 for r in rows[1:5]])
    all_["maly"] = (simple(17.5, 18, "#1f5f86", "#123c58", "#4fa9d4", 3, .7, .1), [rows[5]])
    all_["karta"] = (simple(17.5, 17.5, "#17496a", "#0d2d44", "#2f7aa0", 2.4, .6), rows[1:6])
    all_["wybrana"] = (simple(17.5, 17.5, "#d99a1e", "#7a4e0c", "#fff0b0", 2.4, .9), rows[1:6])
    all_["pusta"] = (simple(17.5, 17.5, "#0b2538", "#081b2b", "#17405a", 2.4, .5), rows[1:5])
    for name, tone in RARITY.items():
        all_[f"karta_{name}"] = (simple(17.5, 17.5, mix(tone, "#0d2d44", .52), mix(tone, "#0a2236", .8), tone, 2.4, .7), (rows[1:6] if name in ("legendarna", "niezwykla") else rows[1:5]) + lowisko_stats.BELOW)
    all_["nisza"] = (niche(), [35, 54])
    all_["opis"] = (simple(106, 52, "#113c58", "#0a2538", "#3f9cc4", 4, .7), [35, 54])
    all_["notatka"] = (simple(162, 65, "#113c58", "#0a2538", "#3f9cc4", 4, .7), [128])
    all_["tor"] = (simple(42, 6, "#061524", "#0a2236", "#28536e", 2, .5), [50, 59, 69, 78, 87])
    all_["tor_krotki"] = (simple(33, 6, "#061524", "#0a2236", "#28536e", 2, .5), [50, 59, 69, 78, 87])
    for bit in range(6):
        all_[f"pasek_{1 << bit}"] = (strip(1 << bit, 4), [51, 60, 70, 79, 88, 119])
    all_["tor_strony"] = (simple(150, 8, "#061524", "#0a2236", "#28536e", 2.6, .6), [146])
    for bit in range(7):
        all_[f"strona_{1 << bit}"] = (strip(1 << bit, 6), [147])
    all_["stopien_tak"] = (box(17, 11, True), [79])
    all_["stopien_nie"] = (box(17, 11, False), [79])
    for name in ("latarnia", "koral", "snieg", "ogien", "burza", "wielka", "miejsca"):
        tops = [rows[4] + 2] + ([lowisko_stats.BELOW[0] + 2] if name not in ("wielka", "miejsca") else [])
        all_[f"znak_{name}"] = (sign(14, name, True), tops)
        all_[f"szary_{name}"] = (sign(14, name, False), tops)
    # The album: nine tabs, the gems of the versions, a page for every fish and one for the whole klaser.
    for name in ("goscie", "skarby"):
        all_[f"znak_{name}"] = (sign(14, name, True), [rows[4] + 2])
    for name in ("latarnia", "koral", "snieg", "ogien", "burza", "goscie"):
        # The islands are also the sign of the first dish in the tavern.
        all_[f"strona_znak_{name}"] = (sign(14, name, True), [rows[1] + 2] if name == "goscie" else [rows[1] + 2, rows[2] + 2])
    all_["gem"] = (gem(3.75, True), [r + 13 for r in rows[1:5]])
    all_["gem_brak"] = (gem(3.75, False), [r + 13 for r in rows[1:4]])
    lines = [41, 50, 59, 69, 78, 87, 96, 123]
    all_["klejnot"] = (gem(6, True), lines)
    all_["klejnot_brak"] = (gem(6, False), [59, 69, 123])
    all_["grupa"] = (group(), [35, 62])
    all_["licznik"] = (simple(17.5, 53.5, "#0f3a56", "#0a2236", "#3f9cc4", 2.4, .6), [35])
    all_["tablica"] = (simple(162, 71.5, "#113c58", "#0a2538", "#3f9cc4", 4, .7), [35])
    all_["o_rybie"] = (simple(162, 44, "#113c58", "#0a2538", "#3f9cc4", 4, .7), [143])
    all_["cela_brak"] = (simple(53.5, 53.5, "#0d2a3f", "#081b2b", "#24506c", 4, .6), [35, 89])
    looks = {"zwykla": ("#8fa6b8", 35), "blyszczaca": ("#ff8fd8", 35), "lodowa": ("#5cc8ff", 35), "zlota": ("#ffb52e", 89), "widmowa": ("#4ff0b8", 89)}
    for name, (tone, top) in looks.items():
        all_[f"cela_{name}"] = (simple(53.5, 53.5, mix(tone, "#0d2d44", .5), mix(tone, "#0a2236", .82), tone, 4, .8), [top])
    all_["osoba"] = (person(9), [77])
    all_["rybka"] = (little_fish(9), [77])
    all_["muszelka"] = (shell(11), [55, 110])
    below = [top + 9 for top in lowisko_stats.BELOW]
    all_["mam"] = (tick(8), [r + 10 for r in rows[1:6]] + below)
    all_["w_rece"] = (hook(8), [r + 10 for r in rows[1:5]] + below)
    all_["zamek"] = (lock(8), [r + 10 for r in rows[1:5]])
    # The tavern: the card with the stamps, three dishes one below the other, and the sign of a fish that waits for the cook.
    all_["pieczatka"] = (stamp(14, True), [rows[1] + 2])
    all_["pieczatka_brak"] = (stamp(14, False), [rows[1] + 2])
    for name, look in {"czeka": ("#17496a", "#0d2d44", "#2f7aa0"), "gotowe": ("#4fd06a", "#1f8a3c", "#b8ffb0"), "wydane": ("#12374f", "#0a2234", "#24506c")}.items():
        all_[f"danie_{name}"] = (simple(143.5, 17.5, *look, 2.4, .7, .16 if name == "gotowe" else 0), rows[2:5])
    all_["karta_mutacja"] = (simple(17.5, 17.5, mix("#ff8fd8", "#0d2d44", .52), mix("#ff8fd8", "#0a2236", .8), "#ff8fd8", 2.4, .7), [rows[4]])
    all_["dla_kucharza"] = (cooking(8), [r + 10 for r in rows[3:5]])
    all_["w_lewo"] = (arrow(13, True), [rows[5] + 2])
    all_["w_prawo"] = (arrow(13, False), [rows[5] + 2])
    all_["punkty"] = (points(), [7])
    all_["poziom"] = (level(), [rows[5]])
    all_["glowa"] = (pot(), [rows[5]])
    # What the golden fish says, and its three wishes one below the other.
    all_["mowi"] = (speech(162, 14, 5, 24), [35])
    wishes = [54, 73, 91]
    for name, look in {"zwykle": ("#17496a", "#0d2d44", "#2f7aa0"), "wybrane": ("#d99a1e", "#7a4e0c", "#fff0b0"), "brak": ("#22384a", "#142634", "#48606f")}.items():
        all_[f"zyczenie_{name}"] = (simple(106, 15, *look, 3.4, .8, .14), wishes)
    for name, picture in {"muszelki": shell(12), "wiedza": lowisko_charms.knowledge(big, 12, rgb, INK), "ryba": lowisko_charms.unknown(big, 12, rgb, INK)}.items():
        all_[f"znak_{name}"] = (picture, [top + 1 for top in wishes])
    all_ |= lowisko_skills.pictures()
    all_ |= lowisko_treasure.pictures()
    all_ |= lowisko_stats.pictures(sys.modules[__name__])
    all_ |= lowisko_barter.pictures(sys.modules[__name__])
    all_ |= lowisko_crew.pictures(sys.modules[__name__])
    all_ |= lowisko_travel.pictures(sys.modules[__name__])
    all_ |= lowisko_plots.pictures(sys.modules[__name__])
    for name, tops in lowisko_crew.MORE.items():
        all_[name] = (all_[name][0], [*all_[name][1], *tops])
    return all_


# ---- the font ----------------------------------------------------------------------------------------------------------


def used(image):
    """The width the game measures: up to the last column that is not clear."""
    box_ = image.getchannel("A").getbbox()
    return box_[2] if box_ else 0


def build(g):
    here = os.path.dirname(os.path.abspath(__file__))
    providers, lines, code = [], ["# made by resourcepack/lowisko_windows.py"], 0xE100
    steps = {chr(0xE000 + bit): 1 << bit for bit in range(9)} | {chr(0xE010 + bit): -(1 << bit) for bit in range(9)}
    steps |= {chr(0xE020 + quarter): quarter / 4 for quarter in range(1, 4)}
    providers.append({"type": "space", "advances": steps})
    for name, (picture, tops, *place) in pictures().items():
        right, down = place[0] if place else (0, 0)
        parts = []
        # The game shows only pictures up to 256 pixels.
        for x in range(0, picture.width, 256):
            for y in range(0, picture.height, 256):
                part = picture.crop((x, y, min(picture.width, x + 256), min(picture.height, y + 256)))
                if part.getchannel("A").getbbox() is None:
                    continue
                # The height in the window has to be a whole number.
                high = math.ceil(part.height / K)
                whole = Image.new("RGBA", (part.width, high * K), (0, 0, 0, 0))
                whole.paste(part, (0, 0))
                if whole.getpixel((whole.width - 1, 0))[3] == 0:
                    whole.putpixel((whole.width - 1, 0), (0, 0, 0, 1))
                file = f"{name}_{len(parts)}"
                g.save(whole, "textures", "font", FONT, file + ".png")
                parts.append((file, x, y // K, high, int(.5 + whole.width / K) + 1))
        for top in tops:
            row = []
            for file, x, y, high, advance in parts:
                providers.append({"type": "bitmap", "file": f"mchosting:font/{FONT}/{file}.png", "height": high,
                                  "ascent": 13 - top - y - down, "chars": [chr(code)]})
                row.append(f"{code:X},{x / K + right:g},{advance}")
                code += 1
            lines.append(f"picture {name} {top} " + " ".join(row))
    for size, (points, air, high) in SIZES.items():
        face = ImageFont.truetype(FACE, points)
        cap = -face.getbbox("H", anchor="ls")[1]
        cells, widest = [], 0
        for letter in LETTERS:
            left, _, right, _ = face.getbbox(letter, anchor="ls")
            widest = max(widest, right - left + 6)
            cells.append((letter, left, right))
        columns = 16
        image = Image.new("RGBA", (widest * columns, high * K * math.ceil(len(cells) / columns)), (0, 0, 0, 0))
        rows = []
        for i, (letter, left, right) in enumerate(cells):
            x, y = i % columns * widest, i // columns * high * K
            # Every letter in a cell of its own: the edge below a "g" must not hang over the letter in the next row.
            cell = Image.new("RGBA", (widest, high * K), (0, 0, 0, 0))
            d = ImageDraw.Draw(cell)
            # A dark edge, so that words can be read on every plate; the picture begins 3 pixels before the letter.
            d.text((3 - left, air * K + cap), letter, font=face, fill=(255, 255, 255, 255), anchor="ls", stroke_width=3,
                   stroke_fill=(7, 20, 34, 255))
            d.text((3 - left, air * K + cap), letter, font=face, fill=(255, 255, 255, 255), anchor="ls")
            image.paste(cell, (x, y))
            if i % columns == 0:
                rows.append("")
            rows[-1] += letter
            wide = used(cell)
            lines.append(f"letter {size} {ord(letter):X} {face.getlength(letter) / K:.3f} {(left - 3) / K:g} {int(.5 + wide / K) + 1}")
        lines.append(f"letter {size} 20 {face.getlength(' ') / K:.3f} 0 0")
        rows[-1] += "\0" * (columns - len(rows[-1]))
        g.save(image, "textures", "font", FONT, f"litery_{size}.png")
        for top in TOPS[size]:
            g.write_json({"providers": [{"type": "space", "advances": steps},
                                        {"type": "bitmap", "file": f"mchosting:font/{FONT}/litery_{size}.png", "height": high,
                                         "ascent": 13 - top + air, "chars": rows}]}, "font", FONT, f"{size}{top}.json")
        lines.append(f"tops {size} " + " ".join(map(str, TOPS[size])))
    g.write_json({"providers": providers}, "font", FONT + ".json")
    with open(os.path.join(here, TABLE), "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")


if __name__ == "__main__":
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import generator

    build(generator)
