"""The tree of skills (Java: lowisko/SkillWindow.java): a coral that grows out of the head of the player, one bough for every
branch. The bare coral is one picture; what the player has learned is painted over it piece by piece, and so are the
medals with the signs of the skills.

lowisko_windows.py puts these pictures into the font of the windows. Run this file alone to look at them: it writes
build/drzewko.png beside this folder.

Sizes are pixels of the window like there. A skill lies in a slot: column 0 to 8, row 1 to 4.
"""
import math
import os
import random

from PIL import Image, ImageChops, ImageDraw, ImageFilter

K = 4
FINE = 3  # everything is painted so many times larger first
INK = "#071422"
LEFT, TOP, WIDE, HIGH = 7, 30, 162, 98  # where the whole tree lies in the window

BRANCHES = {
    "sila": {"colour": "#ff6b57", "low": "#b52f3a", "light": "#ffc0a8", "way": [(1, 4), (0, 3), (1, 2), (0, 1)], "twig": "thorn"},
    "szczescie": {"colour": "#5fdc6a", "low": "#1f8a4a", "light": "#d6ffb8", "way": [(3, 4), (2, 3), (3, 2), (2, 1)], "twig": "leaf"},
    "zegluga": {"colour": "#4fb4f5", "low": "#1f62b8", "light": "#c4efff", "way": [(5, 4), (6, 3), (5, 2), (6, 1)], "twig": "bubble"},
    "handel": {"colour": "#ffc93c", "low": "#c07a14", "light": "#fff3b4", "way": [(7, 4), (8, 3), (7, 2), (8, 1)], "twig": "pearl"},
}
CROWN = {"colour": "#5fe0c8", "low": "#1c8f86", "light": "#d8fff2"}
BARE = {"colour": "#2f5b74", "low": "#1c3d52", "light": "#4c8099"}
# The signs, in the order of the skills of every branch.
SIGNS = {
    "sila": ("chwyt", "zylka", "szarpniecie", "zaciecie"),
    "szczescie": ("zaneta", "haczyk", "oko", "lawica"),
    "zegluga": ("wiatr", "luneta", "zryw", "rog"),
    "handel": ("targowanie", "skarby", "mewa", "rybka"),
}


def rgb(value, alpha=255):
    value = value.lstrip("#")
    return tuple(int(value[i:i + 2], 16) for i in (0, 2, 4)) + (alpha,)


def mix(a, b, t):
    a, b = rgb(a), rgb(b)
    return "#%02x%02x%02x" % tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))


def middle(column, row):
    """The middle of a slot in the window."""
    return 16 + 18 * column, 26 + 18 * row


def clear(w, h):
    return Image.new("RGBA", (round(w * K * FINE), round(h * K * FINE)), (0, 0, 0, 0))


def done(image):
    return image.resize((image.width // FINE, image.height // FINE), Image.LANCZOS)


# ---- the coral ---------------------------------------------------------------------------------------------------------


def curve(points, steps):
    """A line through four guide points, soft at both ends."""
    (ax, ay), (bx, by), (cx, cy), (dx, dy) = points
    for i in range(steps + 1):
        t = i / steps
        u = 1 - t
        yield (t, u * u * u * ax + 3 * u * u * t * bx + 3 * u * t * t * cx + t * t * t * dx,
               u * u * u * ay + 3 * u * u * t * by + 3 * u * t * t * cy + t * t * t * dy)


def grow():
    """All pieces of the coral: (bough, step, balls); a ball is x, y, radius. Step 0 leads from the trunk to the first skill."""
    pieces = []
    chance = random.Random(11)
    roots = {"sila": [(86, 106), (72, 111), (36, 110), (34, 98)], "szczescie": [(87, 106), (82, 99), (74, 106), (70, 98)],
             "zegluga": [(89, 106), (94, 99), (102, 106), (106, 98)], "handel": [(90, 106), (104, 111), (140, 110), (142, 98)]}
    for bough, look in BRANCHES.items():
        stops = [middle(*slot) for slot in look["way"]]
        for step in range(4):
            if step == 0:
                line, thick, thin = roots[bough], 3.7, 3.0
            else:
                (x0, y0), (x1, y1) = stops[step - 1], stops[step]
                line = [(x0, y0), (x0 + (x1 - x0) * -.12, y0 - 13), (x1 + (x1 - x0) * .12, y1 + 13), (x1, y1)]
                thick, thin = 3.05 - .32 * step, 2.75 - .32 * step
            balls = []
            for t, x, y in curve(line, 90):
                r = thick + (thin - thick) * t
                r *= 1 + .1 * math.sin(t * 23 + step * 2) + .05 * math.sin(t * 51)
                balls.append((x, y, r))
            pieces.append((bough, step, "stem", balls))
            # Small twigs to both sides, away from the medals.
            for t in ((.3, .42, .5, .6, .72) if step == 0 else (.42, .58)):
                if step == 0 and bough in ("szczescie", "zegluga") and t != .5:
                    continue
                i = round(t * 90)
                (x, y, r), (xa, ya, _), (xb, yb, _) = balls[i], balls[max(0, i - 3)], balls[min(90, i + 3)]
                way = math.atan2(yb - ya, xb - xa)
                side = (1 if chance.random() < .5 else -1) if step else (-1 if xb > xa else 1)
                angle = way + side * (1.15 + chance.random() * .35)
                long = (5.2 if step == 0 else 5.6) + chance.random() * 2.2
                twig = []
                for j in range(26):
                    u = j / 25
                    bend = angle + side * -.55 * u
                    twig.append((x + math.cos(bend) * long * u, y + math.sin(bend) * long * u, (1.5 - .75 * u) * (1 - .12 * step)))
                pieces.append((bough, step, look["twig"], twig))
    # The trunk up to the crown, in four steps: one for every bough that is full.
    for step in range(4):
        balls = []
        for i in range(61):
            t = (step + i / 60) / 4
            y = 107 - 63 * t
            x = 88 + 1.5 * math.sin(t * 9.4)
            balls.append((x, y, (4.6 - 1.9 * t) * (1 + .09 * math.sin(t * 40) + .04 * math.sin(t * 90))))
        pieces.append(("pien", step, "stem", balls))
        for side in (-1, 1):
            t = (step + (.42 if side < 0 else .74)) / 4
            if t < .22 or t > .86:
                continue
            x, y = 88 + 1.5 * math.sin(t * 9.4), 107 - 63 * t
            twig = [(x + side * 6.4 * u, y - 4.6 * u - 1.6 * u * u, 1.75 - .8 * u) for u in (j / 25 for j in range(26))]
            pieces.append(("pien", step, "bubble", twig))
    return pieces


PIECES = grow()


def draw(chosen, look, glow):
    """Paints pieces of the coral in the place of the whole tree."""
    image = clear(WIDE, HIGH)
    f = K * FINE

    def dots(tone, more, dx=0., dy=0., part=1., kinds=None):
        layer = clear(WIDE, HIGH)
        d = ImageDraw.Draw(layer)
        for _, _, kind, balls in chosen:
            if kinds and kind not in kinds:
                continue
            for x, y, r in balls:
                q = r * part + more
                x_, y_ = (x - LEFT + dx) * f, (y - TOP + dy) * f
                d.ellipse((x_ - q * f, y_ - q * f, x_ + q * f, y_ + q * f), fill=tone)
        return layer

    if glow:
        halo = dots(rgb(look["colour"], 210), 1.6).filter(ImageFilter.GaussianBlur(2.6 * f))
        image.alpha_composite(halo)
    image.alpha_composite(dots(rgb(INK), .95))
    tips = clear(WIDE, HIGH)
    d = ImageDraw.Draw(tips)
    for _, _, kind, balls in chosen:
        x, y, _ = balls[-1]
        x, y = (x - LEFT) * f, (y - TOP) * f
        if kind in ("bubble", "pearl"):
            big = (1.9 if kind == "pearl" else 1.6) * f
            d.ellipse((x - big - .8 * f, y - big - .8 * f, x + big + .8 * f, y + big + .8 * f), fill=rgb(INK))
        elif kind == "leaf":
            (xa, ya, _) = balls[-8]
            a = math.atan2(balls[-1][1] - ya, balls[-1][0] - xa)
            for size, tone in ((1.35, INK),):
                leaf(d, x, y, a, f, size, rgb(tone))
    image.alpha_composite(tips)
    image.alpha_composite(dots(rgb(look["low"]), 0))
    image.alpha_composite(dots(rgb(look["colour"]), -.28, -.28, -.34))
    image.alpha_composite(dots(rgb(look["light"], 235), 0, -.62, -.7, .3, ("stem",)))
    tips = clear(WIDE, HIGH)
    d = ImageDraw.Draw(tips)
    for _, _, kind, balls in chosen:
        x, y, _ = balls[-1]
        x, y = (x - LEFT) * f, (y - TOP) * f
        if kind == "leaf":
            (xa, ya, _) = balls[-8]
            a = math.atan2(balls[-1][1] - ya, balls[-1][0] - xa)
            leaf(d, x, y, a, f, 1, rgb(look["colour"]))
            leaf(d, x - .35 * f, y - .4 * f, a, f, .5, rgb(look["light"]))
        elif kind in ("bubble", "pearl"):
            big = (1.9 if kind == "pearl" else 1.6) * f
            d.ellipse((x - big, y - big, x + big, y + big), fill=rgb(look["low"]))
            d.ellipse((x - big, y - big, x + big * .7, y + big * .7), fill=rgb(look["colour"]))
            d.ellipse((x - big * .65, y - big * .7, x + big * .1, y + big * .05), fill=rgb(look["light"]))
    # Little pores along the stems.
    chance = random.Random(3)
    for _, _, kind, balls in chosen:
        if kind != "stem":
            continue
        for x, y, r in balls[4::7]:
            a, q = chance.random() * 6.3, chance.random() * r * .55
            x_, y_ = (x - LEFT + math.cos(a) * q) * f, (y - TOP + math.sin(a) * q) * f
            s = (.28 + chance.random() * .22) * f
            d.ellipse((x_ - s, y_ - s, x_ + s, y_ + s), fill=rgb(look["low"], 190))
    image.alpha_composite(tips)
    return image


def leaf(d, x, y, angle, f, size, tone):
    points = []
    for i in range(25):
        t = i / 24 * 2 * math.pi
        along, aside = 2.7 * size * f * math.cos(t), 1.45 * size * f * math.sin(t) * (1 - .25 * math.cos(t))
        points.append((x + along * math.cos(angle) - aside * math.sin(angle), y + along * math.sin(angle) + aside * math.cos(angle)))
    d.polygon(points, fill=tone)


def water():
    """What the coral stands in: a dark window of water with light from above and sand below."""
    image = clear(WIDE, HIGH)
    f = K * FINE
    column = Image.new("RGBA", (1, HIGH))
    for y in range(HIGH):
        column.putpixel((0, y), rgb(mix("#0f4664", "#041019", (y / (HIGH - 1)) ** .8)))
    ground = column.resize(image.size, Image.BICUBIC)
    rays = clear(WIDE, HIGH)
    d = ImageDraw.Draw(rays)
    for x, wide in ((30, 9), (62, 16), (96, 8), (118, 14), (150, 8)):
        d.polygon([(x * f, 0), ((x + wide) * f, 0), ((x + wide * 1.5 - 26) * f, 88 * f), ((x - 34) * f, 88 * f)], fill=rgb("#8fe9ff", 26))
    ground.alpha_composite(rays.filter(ImageFilter.GaussianBlur(3 * f)))
    d = ImageDraw.Draw(ground)
    for row, (tone, base, high) in enumerate((("#123246", 82, 3.2), ("#1d3a45", 87, 2.4), ("#3f4a44", 91, 1.8))):
        points = [(x * f, (base + high * math.sin(x * .055 + row * 2.1) + .8 * math.sin(x * .19 + row)) * f) for x in range(WIDE + 1)]
        d.polygon(points + [(WIDE * f, HIGH * f), (0, HIGH * f)], fill=rgb(tone))
    chance = random.Random(5)
    for _ in range(26):
        x, y, r = chance.random() * WIDE, chance.random() * 78, .35 + chance.random() * .95
        d.ellipse(((x - r) * f, (y - r) * f, (x + r) * f, (y + r) * f), outline=rgb("#8fe9ff", 95), width=round(.3 * f))
    mask = Image.new("L", image.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, image.width - 1, image.height - 1), radius=4 * f, fill=255)
    image.paste(ground, (0, 0), mask)
    d = ImageDraw.Draw(image)
    d.rounded_rectangle((0, 0, image.width - 1, image.height - 1), radius=4 * f, outline=rgb(INK), width=round(.8 * f))
    d.rounded_rectangle((.8 * f, .8 * f, image.width - 1 - .8 * f, image.height - 1 - .8 * f), radius=3.4 * f, outline=rgb("#3f9cc4"),
                        width=round(.6 * f))
    return image


def cut(image):
    """Only the part with something in it, with where it lies in whole pixels of the window."""
    x0, y0, x1, y1 = image.getchannel("A").point(lambda a: 255 if a > 5 else 0).getbbox()
    x0, y0 = x0 // K * K, y0 // K * K
    return image.crop((x0, y0, x1, y1)), (x0 // K, y0 // K)


# ---- the medals --------------------------------------------------------------------------------------------------------


def medal(size, face, low, ring, radius, petals=None, halo=None):
    """A round plate in the middle of a square."""
    image = clear(size, size)
    f = K * FINE
    c = size / 2 * f

    def disc(d, r, tone, dx=0., dy=0.):
        d.ellipse((c + dx * f - r * f, c + dy * f - r * f, c + dx * f + r * f, c + dy * f + r * f), fill=tone)

    if halo:
        light = clear(size, size)
        disc(ImageDraw.Draw(light), radius + 1.2, rgb(halo, 235))
        image.alpha_composite(light.filter(ImageFilter.GaussianBlur(1.5 * f)))
    d = ImageDraw.Draw(image)
    if petals:
        for tone, more in ((INK, .8), (petals[1], 0), (petals[0], -.75)):
            for i in range(10):
                a = i * math.pi / 5 + math.pi / 10
                x, y, r = math.cos(a) * (radius + .5), math.sin(a) * (radius + .5), 2.4 + more
                d.ellipse((c + (x - r) * f, c + (y - r) * f, c + (x + r) * f, c + (y + r) * f), fill=rgb(tone))
    disc(d, radius + .8, rgb(INK))
    disc(d, radius, rgb(ring))
    disc(d, radius - 1.15, rgb(INK))
    inside = radius - 1.55
    column = Image.new("RGBA", (1, 64))
    for y in range(64):
        column.putpixel((0, y), rgb(mix(face, low, y / 63)))
    plate = column.resize((round(inside * 2 * f), round(inside * 2 * f)))
    mask = Image.new("L", plate.size, 0)
    ImageDraw.Draw(mask).ellipse((0, 0, plate.width - 1, plate.height - 1), fill=255)
    image.paste(plate, (round(c - inside * f), round(c - inside * f)), mask)
    shine = clear(size, size)
    ImageDraw.Draw(shine).ellipse((c - inside * .72 * f, c - inside * .94 * f, c + inside * .72 * f, c - inside * .05 * f),
                                  fill=(255, 255, 255, 46))
    image.alpha_composite(shine)
    return image


def ringed(size, radius, tone, line):
    image = clear(size, size)
    f = K * FINE
    c = size / 2 * f
    light = clear(size, size)
    ImageDraw.Draw(light).ellipse((c - radius * f, c - radius * f, c + radius * f, c + radius * f), outline=rgb(tone, 255), width=round(2.2 * f))
    image.alpha_composite(light.filter(ImageFilter.GaussianBlur(1.1 * f)))
    d = ImageDraw.Draw(image)
    d.ellipse((c - radius * f, c - radius * f, c + radius * f, c + radius * f), outline=rgb("#ffffff"), width=round(line * f))
    return image


def flash():
    """The light on a skill that was learned just now; white, for the game to colour."""
    size = 36
    image = clear(size, size)
    f = K * FINE
    c = size / 2 * f
    glow = clear(size, size)
    d = ImageDraw.Draw(glow)
    d.ellipse((c - 13 * f, c - 13 * f, c + 13 * f, c + 13 * f), fill=(255, 255, 255, 235))
    image.alpha_composite(glow.filter(ImageFilter.GaussianBlur(2.2 * f)))
    d = ImageDraw.Draw(image)
    for i in range(16):
        a, r = i * math.pi / 8, 17.2 if i % 2 == 0 else 14.2
        side = .16
        d.polygon([(c + r * f * math.cos(a), c + r * f * math.sin(a)), (c + 9 * f * math.cos(a + side), c + 9 * f * math.sin(a + side)),
                   (c + 9 * f * math.cos(a - side), c + 9 * f * math.sin(a - side))], fill=(255, 255, 255, 255))
    return image


def plus():
    """This skill can be learned now."""
    image = clear(8, 8)
    f = K * FINE
    d = ImageDraw.Draw(image)
    d.ellipse((.3 * f, .3 * f, 7.7 * f, 7.7 * f), fill=rgb(INK))
    d.ellipse((1 * f, 1 * f, 7 * f, 7 * f), fill=rgb("#2fbf55"))
    d.ellipse((1.5 * f, 1.3 * f, 6.5 * f, 4.4 * f), fill=(255, 255, 255, 60))
    for box in ((3.35, 1.9, 4.65, 6.1), (1.9, 3.35, 6.1, 4.65)):
        d.rounded_rectangle([v * f for v in box], radius=.4 * f, fill=(255, 255, 255, 255))
    return image


def pip(on):
    image = clear(5, 5)
    f = K * FINE
    d = ImageDraw.Draw(image)
    d.ellipse((.3 * f, .3 * f, 4.7 * f, 4.7 * f), fill=rgb(INK))
    d.ellipse((1. * f, 1. * f, 4. * f, 4. * f), fill=rgb("#ffe27a" if on else "#48606f"))
    if on:
        d.ellipse((1.4 * f, 1.3 * f, 2.9 * f, 2.6 * f), fill=rgb("#ffffff"))
    return image


# ---- the signs ---------------------------------------------------------------------------------------------------------


def sign(name, size=12):
    """A white sign with a dark edge, painted in hundredths."""
    n = round(size * K * FINE)
    image = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    u = n / 100
    white, grey, ink = rgb("#ffffff"), rgb("#c2d4e0"), rgb(INK)

    def poly(points, tone=white):
        d.polygon([(x * u, y * u) for x, y in points], fill=tone)

    def oval(x0, y0, x1, y1, tone=white):
        d.ellipse((x0 * u, y0 * u, x1 * u, y1 * u), fill=tone)

    def plate(x0, y0, x1, y1, r, tone=white):
        d.rounded_rectangle((x0 * u, y0 * u, x1 * u, y1 * u), radius=r * u, fill=tone)

    def stroke(points, wide, tone=white):
        points = [(x * u, y * u) for x, y in points]
        d.line(points, fill=tone, width=round(wide * u), joint="curve")
        for x, y in (points[0], points[-1]):
            d.ellipse((x - wide * u / 2, y - wide * u / 2, x + wide * u / 2, y + wide * u / 2), fill=tone)

    def arc(x, y, r, start, end, wide, tone=white, flat=1.):
        stroke([(x + r * math.cos(math.radians(start + (end - start) * i / 24)),
                 y + r * flat * math.sin(math.radians(start + (end - start) * i / 24))) for i in range(25)], wide, tone)

    def fishy(x, y, s, tone=white, eye=True):
        oval(x - 20 * s, y - 13 * s, x + 14 * s, y + 13 * s, tone)
        poly([(x + 9 * s, y), (x + 27 * s, y - 13 * s), (x + 22 * s, y), (x + 27 * s, y + 13 * s)], tone)
        if eye:
            oval(x - 13 * s, y - 6 * s, x - 7 * s, y, ink)

    if name == "chwyt":
        for i, top in enumerate((23, 17, 19, 27)):
            plate(19 + i * 16, top, 33 + i * 16, 58, 7)
        plate(19, 46, 81, 84, 13)
        plate(10, 44, 56, 60, 8, grey)
        for i in range(1, 4):
            d.line((18 * u + i * 16 * u, 30 * u, 18 * u + i * 16 * u, 43 * u), fill=rgb(INK, 150), width=round(3 * u))
    elif name == "zylka":
        plate(16, 10, 84, 26, 6)
        plate(16, 74, 84, 90, 6)
        plate(27, 24, 73, 76, 3, grey)
        for y in (32, 44, 56, 68):
            stroke([(28, y + 4), (72, y - 4)], 7)
        stroke([(72, 64), (92, 56), (90, 40)], 5)
    elif name == "szarpniecie":
        poly([(50, 6), (86, 44), (64, 44), (64, 66), (36, 66), (36, 44), (14, 44)])
        plate(36, 72, 64, 80, 3, grey)
        plate(36, 85, 64, 93, 3, grey)
    elif name == "zaciecie":
        poly([(60, 4), (20, 55), (45, 55), (34, 96), (82, 39), (55, 39)])
    elif name == "zaneta":
        points = [(12 + i * 1.62, 58 + 19 * math.sin(i * .245 + .6)) for i in range(46)]
        stroke(points, 21)
        oval(72, 28, 98, 56)
        oval(82, 36, 90, 45, ink)
        for i in (9, 18, 27, 36):
            x, y = points[i]
            stroke([(x - 2, y - 7), (x + 2, y + 7)], 3.4, rgb(INK, 120))
    elif name == "haczyk":
        stroke([(51, 52), (56, 76), (68, 92)], 8, grey)
        for i in range(4):
            a = math.pi / 4 + i * math.pi / 2
            x, y = 50 + 23 * math.cos(a), 43 + 23 * math.sin(a)
            for side in (-1, 1):
                q = a + side * .62
                x_, y_ = x + 9 * math.cos(q), y + 9 * math.sin(q)
                oval(x_ - 14, y_ - 14, x_ + 14, y_ + 14)
        oval(44, 37, 56, 49, grey)
    elif name == "oko":
        poly([(50 + 46 * math.cos(t), 50 + (30 if math.sin(t) < 0 else 26) * math.sin(t) * (1 - .32 * math.cos(t) ** 2))
              for t in (i / 40 * 2 * math.pi for i in range(40))])
        oval(30, 29, 70, 69, ink)
        oval(35, 34, 65, 64, grey)
        oval(42, 41, 58, 57, ink)
        oval(38, 35, 50, 47)
    elif name == "lawica":
        fishy(36, 26, 1.02)
        fishy(62, 53, 1.02)
        fishy(33, 78, 1.02)
    elif name == "wiatr":
        stroke([(6, 36), (58, 36)], 10)
        arc(58, 24, 12, 90, -170, 10)
        stroke([(16, 55), (78, 55)], 10)
        arc(78, 43, 12, 90, -170, 10)
        stroke([(6, 74), (50, 74)], 10)
        arc(50, 85, 11, -90, 150, 9)
    elif name == "luneta":
        poly([(8, 60), (30, 82), (48, 68), (24, 44)])
        poly([(27, 41), (51, 65), (70, 51), (43, 24)], grey)
        poly([(46, 20), (75, 49), (94, 36), (62, 5)])
    elif name == "zryw":
        for y in (12, 44):
            poly([(50, y), (90, y + 36), (90, y + 50), (50, y + 21), (10, y + 50), (10, y + 36)], white if y == 12 else grey)
    elif name == "rog":
        outer = [(50 + 44 * math.cos(math.radians(a)), 40 + 46 * math.sin(math.radians(a))) for a in range(-20, 196, 8)]
        inner = [(47 + (15 + 14 * (a + 20) / 216) * math.cos(math.radians(a)), 32 + (17 + 13 * (a + 20) / 216) * math.sin(math.radians(a)))
                 for a in range(196, -20, -8)]
        poly(outer + inner)
        oval(60, 6, 98, 34, grey)
        oval(68, 12, 90, 28, ink)
        stroke([(24, 64), (38, 52)], 5, rgb(INK, 130))
    elif name == "targowanie":
        oval(8, 12, 92, 86)
        poly([(34, 78), (66, 78), (72, 96), (28, 96)])
        for a in (-62, -31, 0, 31, 62):
            x, y = 50 + 40 * math.sin(math.radians(a)), 52 - 36 * math.cos(math.radians(a))
            d.line((50 * u, 84 * u, x * u, y * u), fill=rgb(INK, 150), width=round(4 * u))
    elif name == "skarby":
        plate(10, 14, 90, 56, 18)
        plate(10, 46, 90, 90, 5, grey)
        d.rectangle((10 * u, 44 * u, 90 * u, 51 * u), fill=ink)
        plate(40, 38, 60, 64, 4)
        oval(46, 46, 54, 54, ink)
    elif name == "mewa":
        poly([(50, 52), (40, 34), (24, 22), (4, 26), (22, 36), (32, 50), (44, 68)])
        poly([(50, 52), (60, 34), (76, 22), (96, 26), (78, 36), (68, 50), (56, 68)])
        oval(37, 44, 63, 78)
        poly([(44, 74), (56, 74), (62, 94), (38, 94)], grey)
        oval(42, 34, 60, 53)
        poly([(57, 41), (74, 46), (57, 50)], grey)
        oval(51, 40, 56, 45, ink)
    elif name == "rybka":
        fishy(45, 64, 1.55)
        poly([(20, 40), (15, 12), (31, 25), (40, 6), (49, 25), (65, 12), (60, 40)])
        for x, y in ((15, 12), (40, 6), (65, 12)):
            oval(x - 5, y - 5, x + 5, y + 5, grey)
    elif name == "korona":
        # A neck out of the water with two humps behind it.
        stroke([(30, 86), (24, 66), (30, 46), (40, 34)], 21)
        poly([(28, 24), (52, 12), (86, 22), (97, 34), (80, 42), (52, 46), (34, 44)])
        poly([(38, 22), (22, 4), (52, 14)], grey)
        poly([(15, 46), (4, 38), (12, 60)], grey)
        oval(56, 20, 66, 30, ink)
        arc(62, 86, 13, 180, 360, 11)
        arc(86, 88, 9, 180, 330, 9, grey)
        for x in (6, 34, 62):
            arc(x + 14, 86, 14, 20, 160, 6, grey, .5)
    else:
        raise ValueError(name)
    # The dark edge: the shape made wider.
    wide = round(5.5 * u) | 1
    room = Image.new("RGBA", (n + 2 * wide, n + 2 * wide), (0, 0, 0, 0))
    room.paste(image, (wide, wide))
    edge = room.getchannel("A").filter(ImageFilter.GaussianBlur(wide * .42)).point(lambda a: min(255, a * 7))
    out = Image.new("RGBA", room.size, rgb(INK, 0))
    out.putalpha(ImageChops.lighter(edge, Image.new("L", room.size, 0)))
    out.alpha_composite(room)
    return out


def fitted(image, size):
    """In the middle of a square of whole pixels."""
    whole = Image.new("RGBA", (size * K, size * K), (0, 0, 0, 0))
    small = done(image)
    whole.alpha_composite(small, ((whole.width - small.width) // 2, (whole.height - small.height) // 2))
    return whole


# ---- for the font ------------------------------------------------------------------------------------------------------

# Squares the medals and the signs lie in; the middle of each is the middle of the slot.
MEDAL, PEAK, SIGN = 22, 30, 16
ROWS = [26 + 18 * row for row in range(1, 5)]


def pictures():
    """name: (picture, upper edges in the window, how far right and down of that it begins)."""
    all_ = {}
    bare = water()
    bare.alpha_composite(draw([p for p in PIECES if p[0] == "pien"], BARE, False))
    bare.alpha_composite(draw([p for p in PIECES if p[0] != "pien"], BARE, False))
    all_["koral"] = (done(bare), [TOP], (0, 0))
    for bough in (*BRANCHES, "pien"):
        for step in range(4):
            # Of the trunk every picture holds the ones before it: nothing lies over its joints.
            part, place = cut(done(draw([p for p in PIECES if p[0] == bough and (p[1] == step or bough == "pien" and p[1] < step)],
                                        BRANCHES.get(bough, CROWN), True)))
            all_[f"galaz_{bough}_{step + 1}"] = (part, [TOP], place)
    low = [middle_ - MEDAL // 2 for middle_ in ROWS[1:]]
    peak = [ROWS[0] - PEAK // 2]
    all_["medal_zamkniety"] = (done(medal(MEDAL, "#1c3a4e", "#0d2230", "#48697e", 7.6)), low, (0, 0))
    all_["szczyt_zamkniety"] = (done(medal(PEAK, "#1c3a4e", "#0d2230", "#48697e", 8.6, ("#27485c", "#183344"))), peak, (0, 0))
    for bough, look in {**BRANCHES, "korona": CROWN}.items():
        dark = mix(look["low"], "#0b2538", .55)
        if bough != "korona":
            all_[f"medal_otwarty_{bough}"] = (done(medal(MEDAL, dark, "#0b2030", "#ffffff", 7.6, None, look["colour"])), low, (0, 0))
            all_[f"medal_mam_{bough}"] = (done(medal(MEDAL, look["colour"], look["low"], look["light"], 7.6)), low, (0, 0))
            all_[f"medal_pelny_{bough}"] = (done(medal(MEDAL, look["colour"], look["low"], "#ffd34d", 7.6, None, look["colour"])), low, (0, 0))
        all_[f"szczyt_otwarty_{bough}"] = (
            done(medal(PEAK, dark, "#0b2030", "#ffffff", 8.6, (mix(look["colour"], "#0b2538", .45), look["low"]), look["colour"])), peak, (0, 0))
        all_[f"szczyt_mam_{bough}"] = (
            done(medal(PEAK, look["colour"], look["low"], "#ffd34d", 8.6, (look["light"], look["colour"]), look["colour"])), peak, (0, 0))
    all_["wybor"] = (done(ringed(MEDAL, 9.4, "#ffe27a", 1.1)), low, (0, 0))
    all_["wybor_szczyt"] = (done(ringed(PEAK, 11.9, "#ffe27a", 1.1)), peak, (0, 0))
    all_["plus"] = (done(plus()), [y - 10 for y in ROWS], (0, 0))
    all_["blysk"] = (done(flash()), [y - 18 for y in ROWS], (0, 0))
    for on in (True, False):
        all_["kropka_" + ("tak" if on else "nie")] = (done(pip(on)), [y + 5 for y in ROWS[1:]], (0, 0))
    for bough, names in SIGNS.items():
        for name, (_, row) in zip(names, BRANCHES[bough]["way"]):
            size = 13.5 if row == 1 else 10.5
            all_["umie_" + name] = (fitted(sign(name, size), SIGN), [ROWS[row - 1] - SIGN // 2], (0, 0))
    all_["umie_korona"] = (fitted(sign("korona", 14), SIGN), [ROWS[0] - SIGN // 2], (0, 0))
    return all_


def look_at(all_, learned):
    """A picture of the tree for the eye; learned: skill (bough, step) to level and most."""
    image = Image.new("RGBA", (WIDE * K, HIGH * K), rgb("#0a2538"))

    def put(name, x, y, tone=None):
        picture, _, (dx, dy) = all_[name]
        if tone:
            solid = Image.new("RGBA", picture.size, rgb(tone))
            solid.putalpha(255)
            picture = ImageChops.multiply(picture, solid)
        image.alpha_composite(picture, (round((x + dx) * K), round((y + dy) * K)))

    put("koral", 0, 0)
    full = 0
    for bough, names in SIGNS.items():
        levels = learned.get(bough, (0, 0, 0, 0))
        full += levels[3] > 0
        for step in range(4):
            if levels[step]:
                put(f"galaz_{bough}_{step + 1}", 0, 0)
    if full:
        put(f"galaz_pien_{full}", 0, 0)
    most = {"sila": (3, 3, 2, 1), "szczescie": (3, 3, 1, 1), "zegluga": (3, 2, 2, 1), "handel": (3, 2, 1, 1)}
    for bough, names in SIGNS.items():
        levels = learned.get(bough, (0, 0, 0, 0))
        for step, name in enumerate(names):
            x, y = middle(*BRANCHES[bough]["way"][step])
            x, y = x - LEFT, y - TOP
            level, top = levels[step], most[bough][step]
            ready = step == 0 or levels[step - 1] > 0 and (step < 3 or all(levels[i] == most[bough][i] for i in range(3)))
            state = "pelny_" + bough if level == top else "mam_" + bough if level else "otwarty_" + bough if ready else "zamkniety"
            if step == 3:
                state = "mam_" + bough if level else "otwarty_" + bough if ready else "zamkniety"
                put("szczyt_" + state, x - PEAK / 2, y - PEAK / 2)
            else:
                put("medal_" + state, x - MEDAL / 2, y - MEDAL / 2)
            put("umie_" + name, x - SIGN / 2, y - SIGN / 2, None if level else "#dcebf5" if ready else "#5f7f92")
            if top > 1:
                for i in range(top):
                    put("kropka_" + ("tak" if i < level else "nie"), x - top * 2 + i * 4 - .5, y + 5)
    x, y = 88 - LEFT, 44 - TOP
    state = "mam_korona" if learned.get("korona") else "otwarty_korona" if full == 4 else "zamkniety"
    put("szczyt_" + state, x - PEAK / 2, y - PEAK / 2)
    put("umie_korona", x - SIGN / 2, y - SIGN / 2, None if learned.get("korona") else "#dcebf5" if full == 4 else "#5f7f92")
    return image


if __name__ == "__main__":
    pics = pictures()
    folder = os.path.join(os.path.dirname(os.path.abspath(__file__)), "build")
    os.makedirs(folder, exist_ok=True)
    empty = look_at(pics, {})
    some = look_at(pics, {"sila": (3, 2, 1, 0), "szczescie": (1, 0, 0, 0), "handel": (3, 2, 1, 1), "zegluga": (2, 0, 0, 0)})
    full = look_at(pics, {"sila": (3, 3, 2, 1), "szczescie": (3, 3, 1, 1), "zegluga": (3, 2, 2, 1), "handel": (3, 2, 1, 1), "korona": True})
    sheet = Image.new("RGB", (empty.width + 20, empty.height * 3 + 40), (60, 60, 60))
    for i, one in enumerate((empty, some, full)):
        sheet.paste(one.convert("RGB"), (10, 10 + i * (empty.height + 10)))
    sheet.save(os.path.join(folder, "drzewko.png"))
