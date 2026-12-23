"""The look of the Legends menus after Fiq's picture (2026-12-23): a night blue window, tiles in the colour of their part
of the game with a big bright picture, sparkles, a thin line and the name under it.

Drawn on top of legendy_gui (palette, font, slots). Coordinates are GUI pixels; pictures are RGBA images of any size.
"""
import math
import os

from PIL import Image, ImageDraw, ImageFilter

import legendy_gui as G

NIGHT, FRAME = "#091124", "#4668A1"
WELL, WELL_EDGE, HAND, HAND_EDGE = "#101D35", "#273C60", "#172749", "#3C5C90"
HEAD, HEAD_LOW, HEAD_EDGE = "#233661", "#142342", "#46659A"
PILL, PILL_EDGE = "#080F23", "#34507F"
TILE_LOW = "#121B34"                        # every tile fades into it
WHITE, SOFT, SKY = "#F1F5FF", "#9FB3DA", "#7FE3FF"
# The colour at the top of a tile and of its frame.
MAP, HELPERS, EGGS, WEAPONS = ("#186295", "#64E5FF"), ("#18726C", "#55E6B4"), ("#5D3C8F", "#CE9DFF"), ("#8A3F2A", "#FF9A6A")
ARMOR, TRIALS, GUILD, STATS = ("#7B4D35", "#FFC070"), ("#7E2B4C", "#FF8392"), ("#264E95", "#7DA9FF"), ("#164D65", "#51CEDC")
DUO, ALCHEMY, SLATE, TEAL = ("#633776", "#E9A0FF"), ("#2C6A3A", "#9BF07A"), ("#2B3654", "#536687"), ("#105672", "#56CFFF")


def s(v):
    return round(v * G.SCALE)


def mix(a, b, t):
    return "#%02x%02x%02x" % G.mix(a, b, t)[:3]


# ---- pieces ----------------------------------------------------------------------------------------


def _fade(size, top, low):
    column = Image.new("RGBA", (1, size[1]))
    for y in range(size[1]):
        column.putpixel((0, y), G.mix(top, low, y / max(1, size[1] - 1)))
    return column.resize(size)


def panel(image, box, top, low, edge, radius=3, width=.5, picture=None):
    """A plate that fades from ``top`` to ``low`` in a thin frame; ``picture`` (a function of image and box) paints on it."""
    x0, y0, x1, y1 = (s(v) for v in box)
    size = (x1 - x0, y1 - y0)
    mask = Image.new("L", size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, size[0] - 1, size[1] - 1), radius=s(radius), fill=255)
    plate = _fade(size, top, low)
    if picture is not None:
        picture(plate)
    layer = Image.new("RGBA", image.size, (0, 0, 0, 0))
    layer.paste(plate, (x0, y0), mask)
    image.alpha_composite(layer)
    ImageDraw.Draw(image).rounded_rectangle((x0, y0, x1 - 1, y1 - 1), radius=s(radius), outline=G.rgb(edge), width=max(2, s(width)))


def text(image, xy, value, size=6, color=WHITE, anchor="mm"):
    G.text(ImageDraw.Draw(image), xy, value, size, color, anchor)


def width_of(value, size):
    return ImageDraw.Draw(Image.new("RGBA", (1, 1))).textlength(value, font=G.font(size)) / G.SCALE


def fitting(value, width, size, least=3.6):
    """The biggest size up to ``size`` at which the words are not wider than ``width``."""
    while size > least and width_of(value, size) > width:
        size -= .1
    return size


def spaced(image, xy, value, size, color, gap):
    """Capitals with air between them, from the left."""
    x, y = xy
    for letter in value:
        text(image, (x, y), letter, size, color, "lm")
        x += width_of(letter, size) + gap


def spark(image, x, y, r, color=SKY, alpha=230):
    """A four-pointed star."""
    k = 4
    n = s(r) * 2 * k
    star = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    points = []
    for i in range(8):
        a, rad = i * math.pi / 4, n / 2 * (1 if i % 2 == 0 else .22)
        points.append((n / 2 + rad * math.cos(a), n / 2 + rad * math.sin(a)))
    ImageDraw.Draw(star).polygon(points, fill=G.rgb(color, alpha))
    star = star.resize((n // k, n // k), Image.LANCZOS)
    image.alpha_composite(star, (s(x) - star.width // 2, s(y) - star.height // 2))


def put(image, picture, center, w, h, glow=None, shadow=True, inside=None):
    """A picture as big as fits into w x h, with a dark edge below and a soft light behind it (only inside the box)."""
    if inside is not None:
        x0, y0, x1, y1 = (s(v) for v in inside)
        part = image.crop((x0, y0, x1, y1))
        put(part, picture, (center[0] - x0 / G.SCALE, center[1] - y0 / G.SCALE), w, h, glow, shadow)
        image.paste(part, (x0, y0))
        return
    picture = picture.crop(picture.getbbox())
    f = min(s(w) / picture.width, s(h) / picture.height)
    picture = picture.resize((max(1, round(picture.width * f)), max(1, round(picture.height * f))), Image.LANCZOS)
    x, y = round(s(center[0]) - picture.width / 2), round(s(center[1]) - picture.height / 2)
    if glow:
        r = s(max(w, h) * .62)
        small = Image.new("RGBA", (r // 2, r // 2), G.rgb(glow, 0))
        ImageDraw.Draw(small).ellipse((r * .13, r * .13, r * .37, r * .37), fill=G.rgb(glow, 170))
        small = small.filter(ImageFilter.GaussianBlur(r / 22)).resize((r * 2, r * 2), Image.BILINEAR)
        _over(image, small, (s(center[0]) - r, s(center[1]) - r))
    if shadow:
        dark = Image.new("RGBA", picture.size, G.rgb("#050A18"))
        dark.putalpha(picture.getchannel("A").point(lambda v: v * 170 // 255))
        _over(image, dark, (x, y + 3))
    _over(image, picture, (x, y))


def _over(image, picture, at):
    """alpha_composite that lets the picture stand partly outside."""
    x, y = at
    left, top = max(0, -x), max(0, -y)
    picture = picture.crop((left, top, min(picture.width, image.width - x), min(picture.height, image.height - y)))
    if picture.width > 0 and picture.height > 0:
        image.alpha_composite(picture, (x + left, y + top))


# ---- windows ---------------------------------------------------------------------------------------


def window():
    """A blank window with the wells of the player's inventory."""
    image = Image.new("RGBA", (s(G.W), s(G.H)), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    d.rounded_rectangle((0, 0, s(G.W) - 1, s(G.H) - 1), radius=s(4), fill=G.rgb(NIGHT), outline=G.rgb("#0B1730"), width=s(.5))
    d.rounded_rectangle((s(.5), s(.5), s(G.W - .5) - 1, s(G.H - .5) - 1), radius=s(3.5), outline=G.rgb(FRAME), width=s(.5))
    text(image, (8, 132), "Ekwipunek", 5, "#8296C4", "lm")
    d.line((s(42), s(132.2), s(G.W - 7), s(132.2)), fill=G.rgb("#23345B"), width=2)
    for i in range(36):
        x, y = 7 + i % 9 * 18, 139 + i // 9 * 18 + (4 if i >= 27 else 0)
        fill, edge = (HAND, HAND_EDGE) if i >= 27 else (WELL, WELL_EDGE)
        d.rounded_rectangle((s(x + .5), s(y + .5), s(x + 17.5) - 1, s(y + 17.5) - 1), radius=s(1.6), fill=G.rgb(fill),
                            outline=G.rgb(edge), width=2)
    return image


def head(image, title, under, emblem, accent=SKY, tone=None, size=9.4):
    """The bar at the top (the title line and row 0)."""
    top, low, edge = (HEAD, HEAD_LOW, HEAD_EDGE) if tone is None else (mix(HEAD, tone, .42), mix(HEAD_LOW, tone, .16), mix(HEAD_EDGE, tone, .6))
    panel(image, (4, 4, G.W - 4, 33), top, low, edge, 3.4)
    for x, y, r in ((8.6, 11, 1.4), (24.5, 9.6, 1.3), (11, 27.4, 1), (29.2, 22, 1.1)):
        spark(image, x, y, r, accent, 210)
    put(image, emblem, (18.8, 18.2), 19, 18)
    text(image, (32, 15.4), title, fitting(title, 51, size), WHITE, "lm")
    spaced(image, (32.4, 25.6), under, 4.2, accent, .9)


def pills(image, pictures, left=85, labels=(None, None)):
    """Two counters in the bar; Java writes the numbers, right-aligned at x = 165."""
    for i, picture in enumerate(pictures):
        y = 6.3 + 14 * i
        panel(image, (left, y, 169, y + 11.7), PILL, PILL, PILL_EDGE, 2)
        put(image, picture, (left + 9, y + 5.9), 10, 9, shadow=False)
        if labels[i]:
            text(image, (left + 17, y + 6), labels[i], 5, "#B7C7EC", "lm")


def box_of(first, last):
    """The box of a tile over the slots ``first``..``last``."""
    x0, y0, x1, y1 = G.slots_box(first, last)
    return x0 + .75, y0 + .75, x1 + .25, y1 + .25


def tile(image, slots, name, picture, tone, size=5.6, art=(28, 21), scene=None, line=True, seed=0):
    """A tile of the main menu: the picture, a thin line, the name."""
    box = x0, y0, x1, y1 = box_of(*slots)
    top, edge = tone
    panel(image, box, top, TILE_LOW, edge, 2.6, picture=scene)
    mid = (x0 + x1) / 2
    for x, y, r in (((x0 + 4.5, y0 + 6, 1.2), (x1 - 4.5, y0 + 15, 1.1)), ((x1 - 5, y0 + 5, 1.2), (x0 + 4.5, y0 + 15.5, 1.1)))[seed % 2]:
        spark(image, x, y, r, edge, 220)
    put(image, picture, (mid, y0 + 12.8), art[0], art[1], edge, inside=(x0 + .5, y0 + .5, x1 - .5, y1 - .5))
    if line:
        ImageDraw.Draw(image).line((s(x0 + 3), s(y0 + 24.6), s(x1 - 3), s(y0 + 24.6)), fill=G.rgb(mix(top, edge, .35)), width=2)
    text(image, (mid, y1 - 5.1), name, fitting(name, x1 - x0 - 3, size))


def bar(image, slots, name, picture, tone, size=6, color=WHITE, art=(12, 13)):
    """A button one row high: a picture and words."""
    x0, y0, x1, y1 = box_of(*slots)
    top, edge = tone
    panel(image, (x0, y0, x1, y1), top, mix(top, TILE_LOW, .55), edge, 2.4)
    put(image, picture, (x0 + 2.5 + art[0] / 2, (y0 + y1) / 2), art[0], art[1])
    left = x0 + art[0] + (4.5 if x1 - x0 > 40 else 3.4)
    text(image, (left, (y0 + y1) / 2 + .3), name, fitting(name, x1 - left - 1.4, size), color, "lm")


# ---- pictures --------------------------------------------------------------------------------------


def _drawing(w, h, paint, k=6):
    """A flat picture drawn big and shrunk: paint(d, unit) works in units of 1/100 of the height."""
    image = Image.new("RGBA", (w * k, h * k), (0, 0, 0, 0))
    paint(ImageDraw.Draw(image), h * k / 100)
    return image.resize((w, h), Image.LANCZOS)


def poly(d, u, points, color):
    d.polygon([(x * u, y * u) for x, y in points], fill=color)


def crown():
    def paint(d, u):
        gold, light, dark = "#FFC846", "#FFE79A", "#D98A1E"
        poly(d, u, ((8, 30), (33, 52), (60, 8), (87, 52), (112, 30), (100, 84), (20, 84)), gold)
        poly(d, u, ((60, 8), (87, 52), (112, 30), (100, 84), (60, 84)), "#F2AE33")
        poly(d, u, ((60, 8), (46, 31), (60, 84), (74, 31)), light)
        d.rectangle((20 * u, 82 * u, 100 * u, 96 * u), fill=dark)
        d.rectangle((20 * u, 82 * u, 100 * u, 88 * u), fill=light)
        for x, y in ((8, 28), (112, 28), (60, 8)):
            d.ellipse(((x - 6) * u, (y - 6) * u, (x + 6) * u, (y + 6) * u), fill=light)
        poly(d, u, ((60, 40), (78, 56), (60, 80), (42, 56)), "#2AA8F0")
        poly(d, u, ((60, 40), (78, 56), (60, 60)), "#9BE8FF")
        poly(d, u, ((60, 40), (42, 56), (60, 60)), "#D6F8FF")
    return _drawing(168, 140, paint)


def crystal():
    """The crystals of the game."""
    def paint(d, u):
        poly(d, u, ((28, 8), (92, 8), (118, 38), (60, 96), (2, 38)), "#23A6F0")
        poly(d, u, ((28, 8), (60, 38), (2, 38)), "#A8F0FF")
        poly(d, u, ((28, 8), (92, 8), (60, 38)), "#E8FCFF")
        poly(d, u, ((92, 8), (118, 38), (60, 38)), "#62D2FF")
        poly(d, u, ((2, 38), (60, 38), (60, 96)), "#3CC4FF")
        poly(d, u, ((36, 38), (84, 38), (60, 96)), "#7FE3FF")
    return _drawing(120, 100, paint)


def door_sign():
    """A gate in the pill of the dungeons."""
    def paint(d, u):
        d.rectangle((6 * u, 4 * u, 94 * u, 96 * u), fill="#A9C4F2")
        d.rounded_rectangle((26 * u, 22 * u, 74 * u, 120 * u), radius=22 * u, fill="#5A46C8")
        d.rounded_rectangle((38 * u, 36 * u, 62 * u, 120 * u), radius=11 * u, fill="#B48CFF")
        d.rectangle((0, 97 * u, 100 * u, 130 * u), fill=(0, 0, 0, 0))
    return _drawing(100, 100, paint)


def gate():
    def paint(d, u):
        stone, light, dark = "#9DB2CC", "#D5E4F5", "#5F7695"
        d.rectangle((4 * u, 88 * u, 116 * u, 97 * u), fill=dark)
        d.rectangle((12 * u, 82 * u, 108 * u, 90 * u), fill=stone)
        d.rectangle((24 * u, 20 * u, 96 * u, 84 * u), fill="#23307E")
        for x in (12, 84):
            for i in range(5):
                d.rounded_rectangle((x * u, (20 + i * 12.6) * u, (x + 24) * u, (31.6 + i * 12.6) * u), radius=2 * u, fill=stone if i % 2 else light)
        d.rectangle((6 * u, 6 * u, 114 * u, 20 * u), fill=light)
        d.rectangle((6 * u, 15 * u, 114 * u, 20 * u), fill=dark)
        d.rounded_rectangle((38 * u, 24 * u, 82 * u, 110 * u), radius=8 * u, fill="#5B62F0")
        d.rounded_rectangle((44 * u, 32 * u, 76 * u, 110 * u), radius=6 * u, fill="#8C5CFF")
        d.rectangle((0, 90 * u, 120 * u, 97 * u), fill=dark)
        star = [(60 + r * math.cos(a), 56 + r * math.sin(a)) for a, r in ((i * math.pi / 4, 15 if i % 2 == 0 else 3.6) for i in range(8))]
        poly(d, u, star, "#FFFFFF")
        gem = [(60 + r * math.cos(a), 8 + r * math.sin(a)) for a, r in ((i * math.pi / 4, 11 if i % 2 == 0 else 3) for i in range(8))]
        poly(d, u, gem, "#FFE07A")
    return _drawing(168, 140, paint)


def forest(plate, color="#35C98C", dark="#1F8F78", part=1.):
    """Trees on both sides of the gate, on the left ``part`` of the plate."""
    d = ImageDraw.Draw(plate)
    w, h = round(plate.width * part), plate.height
    d.rectangle((0, h * .66, plate.width, h), fill=G.rgb("#15756F", 150))
    for x, y, r, c in ((.05, .66, .15, dark), (.15, .67, .19, color), (.25, .66, .15, dark), (.76, .66, .16, dark), (.85, .67, .2, color),
                       (.95, .66, .15, dark)):
        for k in range(3):
            cy, half = h * (y - r * 2.1 + k * r * .75), w * (.022 + .013 * k)
            d.polygon([(w * x, cy), (w * x - half, cy + h * r * 1.05), (w * x + half, cy + h * r * 1.05)], fill=G.rgb(c, 215))


def spikes(plate, color="#D8455A"):
    d = ImageDraw.Draw(plate)
    w, h = plate.size
    for x, tall in ((.06, .24), (.12, .4), (.18, .27), (.23, .16), (.77, .16), (.82, .3), (.88, .42), (.94, .24)):
        d.polygon([(w * (x - .035), h * .66), (w * x, h * (.66 - tall)), (w * (x + .035), h * .66)], fill=G.rgb(color, 190))


def blade(d, u, turn, long=62):
    """A short sword whose tip points up and to the right (or left)."""
    def p(x, y):
        a = math.radians(turn)
        return (60 + x * math.cos(a) - y * math.sin(a), 50 + x * math.sin(a) + y * math.cos(a))
    for part, color in ((((-8, 14), (-8, -long + 12), (0, -long), (0, 14)), "#F4FAFF"),
                        (((8, 14), (8, -long + 12), (0, -long), (0, 14)), "#8FC4F5"),
                        (((-19, 13), (19, 13), (22, 22), (-22, 22)), "#FFC846"), (((-19, 13), (0, 13), (0, 22), (-22, 22)), "#FFE58F"),
                        (((-4.5, 22), (4.5, 22), (4.5, 40), (-4.5, 40)), "#C9831F"), (((-7, 38), (7, 38), (5, 47), (-5, 47)), "#FFC846")):
        poly(d, u, [p(x, y) for x, y in part], color)


def crossed():
    def paint(d, u):
        blade(d, u, 45)
        blade(d, u, -45)
        star = [(60 + r * math.cos(a), 45 + r * math.sin(a)) for a, r in ((i * math.pi / 4, 13 if i % 2 == 0 else 3.5) for i in range(8))]
        poly(d, u, star, "#FFF3C4")
    return _drawing(168, 140, paint)


def helm():
    def paint(d, u):
        for flip in (1, -1):
            def f(points):
                return [(60 + flip * (x - 60), y) for x, y in points]
            poly(d, u, f(((38, 60), (2, 10), (0, 42), (16, 76), (40, 82))), "#FFC04D")
            poly(d, u, f(((38, 60), (2, 10), (10, 40), (22, 62))), "#FFE6A0")
            poly(d, u, f(((38, 82), (16, 76), (30, 92), (44, 92))), "#E08A28")
        poly(d, u, ((60, 6), (92, 24), (94, 66), (60, 98), (26, 66), (28, 24)), "#C4D9F2")
        poly(d, u, ((60, 6), (28, 24), (26, 66), (60, 98)), "#F6FAFF")
        poly(d, u, ((32, 44), (56, 50), (56, 80), (60, 84), (64, 80), (64, 50), (88, 44), (86, 58), (70, 62), (70, 86), (60, 95),
                    (50, 86), (50, 62), (34, 58)), "#172243")
        poly(d, u, ((60, 8), (76, 20), (60, 34), (44, 20)), "#2AA8F0")
        poly(d, u, ((60, 8), (44, 20), (60, 21)), "#D6F8FF")
        poly(d, u, ((60, 8), (76, 20), (60, 21)), "#8FE3FF")
    return _drawing(168, 140, paint)


def shield():
    def paint(d, u):
        poly(d, u, ((50, 2), (94, 16), (94, 56), (76, 82), (50, 98), (24, 82), (6, 56), (6, 16)), "#FFC04D")
        poly(d, u, ((50, 2), (6, 16), (6, 56), (24, 82), (50, 98)), "#FFE08A")
        poly(d, u, ((50, 13), (84, 24), (84, 54), (70, 75), (50, 87), (30, 75), (16, 54), (16, 24)), "#2F6FE0")
        poly(d, u, ((50, 13), (16, 24), (16, 54), (30, 75), (50, 87)), "#4C8CF5")
        star = [(50 + r * math.cos(a), 50 + r * math.sin(a)) for a, r in ((i * math.pi / 4, 28 if i % 2 == 0 else 8) for i in range(8))]
        poly(d, u, star, "#FFE08A")
    return _drawing(140, 140, paint)


def chart():
    def paint(d, u):
        for x, y, c, top in ((14, 62, "#3FE8B0", "#C5FFE8"), (48, 48, "#3FA8FF", "#CBE8FF"), (82, 32, "#FFC846", "#FFF0B8")):
            d.rounded_rectangle((x * u, y * u, (x + 24) * u, 96 * u), radius=3 * u, fill=c)
            d.rounded_rectangle((x * u, y * u, (x + 24) * u, (y + 8) * u), radius=3 * u, fill=top)
        d.line([(x * u, y * u) for x, y in ((10, 46), (34, 28), (52, 36), (88, 12))], fill="#EAF6FF", width=round(5 * u), joint="curve")
        poly(d, u, ((80, 2), (106, 0), (98, 24)), "#EAF6FF")
    return _drawing(168, 140, paint)


def flask(color="#5BE36B", light="#C9FF9A", sign=None):
    """A round flask of a glowing potion."""
    def paint(d, u):
        glass, rim = (214, 240, 255, 235), "#F4FBFF"
        d.rounded_rectangle((40 * u, 14 * u, 60 * u, 46 * u), radius=3 * u, fill=glass)
        d.ellipse((12 * u, 30 * u, 88 * u, 98 * u), fill=glass)
        d.ellipse((17 * u, 35 * u, 83 * u, 94 * u), fill=mix(color, "#0A1020", .55))
        d.chord((17 * u, 35 * u, 83 * u, 94 * u), -14, 194, fill=color)
        d.chord((17 * u, 35 * u, 83 * u, 94 * u), 20, 160, fill=mix(color, "#0A1020", .16))
        d.ellipse((20 * u, 50 * u, 80 * u, 63 * u), fill=light)
        d.rounded_rectangle((34 * u, 12 * u, 66 * u, 20 * u), radius=3 * u, fill=rim)
        d.rounded_rectangle((39 * u, 1 * u, 61 * u, 14 * u), radius=3 * u, fill="#A8703A")
        d.rounded_rectangle((39 * u, 1 * u, 50 * u, 14 * u), radius=3 * u, fill="#CF9558")
        d.arc((21 * u, 38 * u, 79 * u, 90 * u), 150, 215, fill=(255, 255, 255, 235), width=round(5 * u))
        for x, y, r in ((68, 70, 3.5), (61, 80, 2.4), (72, 60, 2)):
            d.ellipse(((x - r) * u, (y - r) * u, (x + r) * u, (y + r) * u), fill=light)
    picture = _drawing(140, 140, paint)
    if sign:
        _stamp(picture, sign, (70, 97), 52, mix(color, "#0A1020", .7))
    return picture


def medal(color, sign):
    """A gold medallion with an enamel face on a ribbon of its colour."""
    def paint(d, u):
        poly(d, u, ((26, 0), (46, 0), (58, 34), (44, 38)), mix(color, "#0A1020", .25))
        poly(d, u, ((74, 0), (54, 0), (42, 34), (56, 38)), color)
        for i in range(16):
            a = i * math.pi / 8
            x, y = 50 + 33 * math.cos(a), 63 + 33 * math.sin(a)
            d.ellipse(((x - 5) * u, (y - 5) * u, (x + 5) * u, (y + 5) * u), fill="#E8A530")
        d.ellipse((16 * u, 29 * u, 84 * u, 97 * u), fill="#FFC846")
        d.chord((16 * u, 29 * u, 84 * u, 97 * u), 135, 315, fill="#FFE79A")
        d.ellipse((23 * u, 36 * u, 77 * u, 90 * u), fill="#B87416")
        d.ellipse((25 * u, 38 * u, 75 * u, 88 * u), fill=mix(color, "#0A1020", .3))
        d.chord((25 * u, 38 * u, 75 * u, 88 * u), 135, 315, fill=color)
    picture = _drawing(140, 140, paint)
    _stamp(picture, sign, (70, 88), 44, mix(color, "#0A1020", .7))
    return picture


def coin():
    """An mcoin: the gold coin of the mcoin shop."""
    def paint(d, u):
        d.ellipse((0, 5 * u, 100 * u - 1, 100 * u - 1), fill="#A8641A")
        d.ellipse((0, 0, 100 * u - 1, 94 * u), fill="#FFCB45")
        d.ellipse((12 * u, 10 * u, 88 * u, 84 * u), fill="#FFE38A", outline="#E89A1E", width=round(4.5 * u))
        d.line([(x * u, y * u) for x, y in ((29, 67), (29, 27), (50, 50), (71, 27), (71, 67))], fill="#B86A12", width=round(11 * u), joint="curve")
        d.arc((7 * u, 5 * u, 93 * u, 89 * u), 200, 290, fill="#FFFFFF", width=round(5 * u))
    return _drawing(100, 100, paint)


def clock():
    def paint(d, u):
        d.ellipse((4 * u, 4 * u, 96 * u, 96 * u), fill="#7FB4FF")
        d.ellipse((13 * u, 13 * u, 87 * u, 87 * u), fill="#F4FAFF")
        d.line((50 * u, 52 * u, 50 * u, 26 * u), fill="#1B2A52", width=round(8 * u))
        d.line((50 * u, 52 * u, 69 * u, 60 * u), fill="#1B2A52", width=round(8 * u))
    return _drawing(100, 100, paint)


def forever():
    """The sign of infinity."""
    def paint(d, u):
        points = []
        for i in range(121):
            t = i * math.pi / 60
            q = 1 + math.sin(t) ** 2
            points.append(((80 + 68 * math.cos(t) / q) * u, (50 + 96 * math.sin(t) * math.cos(t) / q) * u))
        d.line(points, fill="#FFC846", width=round(17 * u), joint="curve")
    return _drawing(160, 100, paint)


def emblem(kind, n, color="#FFFFFF"):
    """A flat sign, ``n`` texture pixels wide and high."""
    k = 6
    m = n * k
    image = Image.new("RGBA", (m, m), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    fill, hollow = G.rgb(color), (0, 0, 0, 70)

    def shape(points, paint=fill):
        d.polygon([(x * m, y * m) for x, y in points], fill=paint)

    def disc(x, y, r):
        d.ellipse(((x - r) * m, (y - r) * m, (x + r) * m, (y + r) * m), fill=fill)
    if kind == "sword":
        shape(((.98, .02), (.93, .27), (.46, .74), (.26, .54), (.73, .07)))
        d.line((.13 * m, .49 * m, .51 * m, .87 * m), fill=fill, width=round(.13 * m))
        d.line((.32 * m, .68 * m, .1 * m, .9 * m), fill=fill, width=round(.14 * m))
    elif kind == "paw":
        for x, y, r in ((.15, .42, .125), (.38, .2, .135), (.62, .2, .135), (.85, .42, .125)):
            disc(x, y, r)
        shape(((.5, .42), (.74, .6), (.82, .8), (.68, .93), (.5, .87), (.32, .93), (.18, .8), (.26, .6)))
        disc(.5, .6, .19)
    elif kind == "clover":
        for x, y in ((.3, .3), (.7, .3), (.3, .68), (.7, .68)):
            disc(x, y, .215)
        disc(.5, .49, .16)
        d.line((.5 * m, .5 * m, .62 * m, .98 * m), fill=fill, width=round(.09 * m))
    elif kind == "gem":
        shape(((.28, .12), (.72, .12), (.97, .4), (.5, .95), (.03, .4)))
        d.line((.05 * m, .41 * m, .95 * m, .41 * m), fill=hollow, width=round(.05 * m))
    elif kind == "shield":
        shape(((.5, .02), (.9, .16), (.88, .55), (.72, .8), (.5, .98), (.28, .8), (.12, .55), (.1, .16)))
        shape(((.5, .16), (.77, .26), (.75, .53), (.63, .71), (.5, .82)), hollow)
    return image.resize((n, n), Image.LANCZOS)


def _stamp(picture, kind, center, size, shade):
    """The sign ``kind`` on a picture, with a dark edge round it."""
    x, y = round(center[0] - size / 2), round(center[1] - size / 2)
    dark = emblem(kind, size, shade)
    for dx, dy in ((-3, 0), (3, 0), (0, -3), (0, 3), (2, 4), (-2, 4), (0, 5)):
        picture.alpha_composite(dark, (x + dx, y + dy))
    picture.alpha_composite(emblem(kind, size), (x, y))


_models = {}


def model(name, yaw=25, pitch=16, turn=0, size=320):
    """A picture of a model of the pack (``h45``, ``egg100``, ``bron/ignar``), turned in the picture by ``turn`` degrees."""
    key = name, yaw, pitch, turn
    if key not in _models:
        import render3d
        picture = render3d.render(render3d.faces_of(render3d.load_model("mchosting:item/legendy/" + name)), size, yaw, pitch)[0]
        # Brighter than in the world: these are signs.
        picture = Image.merge("RGBA", [*(band.point(lambda v: min(255, round(v * 1.24 + 16))) for band in picture.split()[:3]), picture.getchannel("A")])
        if turn:
            picture = picture.rotate(turn, Image.BICUBIC, expand=True)
        _models[key] = picture.crop(picture.getbbox())
    return _models[key]


def pair(left, right, gap=.72):
    """Two pictures side by side, the right one a little higher and behind."""
    h = 300
    a, b = (p.resize((round(p.width * h / p.height * f), round(h * f)), Image.LANCZOS) for p, f in ((left, .82), (right, .82)))
    out = Image.new("RGBA", (round(a.width * gap) + b.width, round(h * 1.05)), (0, 0, 0, 0))
    out.alpha_composite(b, (out.width - b.width, 0))
    out.alpha_composite(a, (0, out.height - a.height))
    return out
