"""The ultimate companions and their egg (design proposal, not wired into the game yet). Front is +Z, feet at y=0.

Every one mixes many colours and has a silhouette of its own. Same builder API as the other families:
b(color, x, y, z, width, height, depth[, (axis, angle)]), sizes in model units, x y z the middle of the box.
Colours listed in GLOW give light.
"""
from math import atan2, cos, pi, sin

from .skeleton import part

INK, WHITE, GOLD, DEEP = "17122a", "fffaff", "f7b733", "b5701f"
GLOW = {"8ff6ff", "ffe45c", "ff6ad5", "7dffb0", "ff9a3d", "b98bff", "ff5470", "5cc8ff", "fff6c2"}
AQUA, SUN, PINK, MINT, EMBER, VIOLET, ROSE, SKY, SHINE = (
    "8ff6ff", "ffe45c", "ff6ad5", "7dffb0", "ff9a3d", "b98bff", "ff5470", "5cc8ff", "fff6c2")


def pairs(b):
    def pair(c, x, y, z, w, h, d, turn=None):
        """Mirrored boxes; the turn is given for the +X side."""
        for side in (1, -1):
            box = [c, side * x, y, z, w, h, d]
            if turn:
                axis, angle = turn
                box.append((axis, angle if axis == "x" else side * angle))
            b(*box)
    return pair


def eyes(b, x, y, z, r, iris):
    pair = pairs(b)
    pair(INK, x, y, z, 1.5 * r, 1.9 * r, .4)
    pair(iris, x, y - .35 * r, z + .14, 1.05 * r, .95 * r, .4)
    pair(WHITE, x - .3 * r, y + .5 * r, z + .28, .55 * r, .55 * r, .4)


def disc(b, color, x, y, z, r, depth, steps=5):
    """A round plate facing +Z."""
    for i in range(steps):
        t = (i + .5) / steps
        b(color, x, y, z, 2 * r * cos(t * pi / 2 * .96), 2 * r * sin(t * pi / 2 * .96 + .1) * .98, depth + i * .01)


def ring(b, colors, x, y, z, r, thick, depth, count=16, start=0.0, sweep=2 * pi):
    for n in range(count):
        a = start + sweep * n / count
        # Boxes follow the arc in steps of 22.5 degrees.
        deg = (a * 180 / pi + 45) % 90 - 45
        snapped = max(-45, min(45, round(deg / 22.5) * 22.5))
        size = abs(sweep) * r / count * 1.12
        across = round((a * 180 / pi - deg) / 90) % 2 == 0
        box = [colors[n % len(colors)], x + r * cos(a), y + r * sin(a), z,
               thick if across else size, size if across else thick, depth]
        if snapped:
            box.append(("z", snapped))
        b(*box)


def whale(b):
    """A sky whale that carries an island: cherry tree, cottage and a waterfall."""
    pair = pairs(b)
    navy, blue, belly, pleat = "24346e", "3b62bd", "fff0d4", "e8c99a"
    grass, soil, stone = "67bf48", "8a5a3a", "8d93a8"
    shape = (.5, .72, .86, .95, 1, 1.02, 1, .96, .89, .79, .67, .54, .42, .32)
    for i, r in enumerate(shape):
        z = 13 - i * 1.75
        y = 6.4 + (max(0, i - 7) ** 1.6) * .34
        b(navy, 0, y + 2.5 * r, z, 8.2 * r, 3.4 * r, 1.85)
        b(blue, 0, y + .3 * r, z, 11.6 * r, 4 * r, 1.85)
        b(belly, 0, y - 2.3 * r, z, 10.4 * r, 2.6 * r, 1.85)
        b(belly, 0, y - 3.9 * r, z, 6.8 * r, 1.2 * r, 1.85)
        if i < 9:
            for k in (-1, 0, 1):
                b(pleat, k * 2.5 * r, y - 4.4 * r, z, .7, .6, 1.86)
            pair(pleat, 5.1 * r, y - 2.5 * r, z, .5, .6, 1.86)
        if i < 5:
            pair(INK, 5.5 * r, y - 1.15 * r, z, .8, .42, 1.88)
        elif i % 2:
            pair(AQUA, 5.75 * r, y + .7 * r, z, .45, .9, .9)
        if i in (6, 8, 10):
            pair(SHINE, 5.8 * r, y - .7 * r, z + .8, .4, .6, .6)
    b(INK, 0, 5.85, 13.85, 5.4, .4, .6)
    for k in (-1, 0, 1):
        b(pleat, k * 1.6, 4.7, 13.9, .5, 1.6, .4)
    part(b, "head")
    pair(INK, 5.35, 7.2, 8, 1, 2.3, 2)
    pair(SKY, 5.6, 6.9, 8.1, .9, 1.4, 1.4)
    pair(WHITE, 5.75, 7.75, 8.4, .8, .8, .7)
    pair(navy, 5.3, 8.6, 8, 1.2, .6, 2.6)
    pair("ff8fa8", 5.7, 5.3, 7, .5, .7, 1.5)
    b("5570c9", 0, 9.6, 9.2, 2.6, .8, 2.4)
    for x, y in ((0, 10.8), (0, 12.3), (0, 13.5)):
        b(AQUA, x, y, 9.2, 1 + (y > 12) * .5, 1.5, 1)
    for x in (-1.6, 1.6):
        b(WHITE, x, 13.7, 9.2, 1.3, .9, 1.2)
    part(b, "fin*")
    for i in range(6):
        pair((blue, blue, blue, navy, navy, PINK)[i], 6 + i * 1.5, 3.9 - i * .5, 4.4 - i * 1.05, 1.95, 1, 5 - i * .6,
             ("z", -22.5))
    part(b, "tail")
    y, z = 14.6, -10.6
    b(blue, 0, y - 1, z + .4, 3, 2.6, 2.6, ("x", 45))
    b(navy, 0, y + .5, z - 1, 2.4, 2, 2.6, ("x", 45))
    for i in range(6):
        pair((navy, blue, navy, blue, navy, PINK)[i], 1 + i * 1.35, y + 1.6 + i * .42, z - 2 - i * .35, 1.75, .95,
             4 - i * .5, ("z", 22.5))
    # The island on its back.
    part(b, "island")
    b(stone, 0, 10.2, .4, 7.2, 1.3, 10)
    b(soil, 0, 11.2, .4, 8.4, 1.2, 11)
    b(grass, 0, 12.1, .4, 9, .9, 11.6)
    b(grass, 0, 12.1, .4, 7, .9, 13)
    b("86d957", .6, 12.65, -.4, 5.6, .5, 8.4)
    for x, z in ((3.7, 4.6), (-3.8, 3.8), (3.8, -3.2), (-3.7, -3.6)):
        b(stone, x, 10.6, z, 1.9, 2.4, 1.9)
        b(grass, x * 1.12, 11.3, z, 1, 1.2, 1.2)
    b("5c3b2e", -1.9, 14.9, -2, 1.3, 5, 1.3)
    b("5c3b2e", -.8, 16.8, -2, 2.4, .8, .8, ("z", 22.5))
    b("5c3b2e", -3, 16.2, -2, 2, .7, .7, ("z", -22.5))
    for x, y, z, w, h, d, c in (
            (-2.1, 18.4, -2, 6.4, 2.2, 6, "ff9ec4"), (-2.1, 20.2, -2, 4.8, 1.8, 4.4, "ffb7d5"),
            (.7, 17.9, -1, 2.8, 1.8, 3, "ff7fb0"), (-4.9, 17.6, -2.8, 2.2, 1.7, 2.8, "ff7fb0"),
            (-2.5, 17.7, .9, 3, 1.6, 2, "ffc9df"), (-2.3, 21.5, -2, 2.4, 1, 2.2, "ffe3f0")):
        b(c, x, y, z, w, h, d)
    for x, z in ((-3.4, 2.4), (-.8, 4.8), (-3, -5), (1.6, -4.8)):
        b("ff9ec4", x, 12.95, z, .7, .5, .7)
    b("fff0d4", 2.2, 14, 1.8, 2.9, 2.8, 2.9)
    for i in range(4):
        b("d8433f" if i < 3 else "f0625a", 2.2, 15.6 + i * .75, 1.8, 4 - i * 1.05, .85, 3.8)
    b(DEEP, 2.2, 13.5, 3.3, 1, 1.8, .3)
    b(SUN, 3.7, 14.2, 1.8, .3, 1.1, 1.1)
    b(SUN, 2.2, 15.7, 3.75, .7, .7, .3)
    b(stone, 3, 17.6, .8, .8, 1.8, .8)
    b(DEEP, .4, 13.6, 5.9, .4, 2.6, .4)
    b(SUN, .4, 15.2, 5.9, 1, 1, 1)
    b(AQUA, 2, 12.95, -3.4, 4, .5, 1.8)
    b(AQUA, 4.6, 10, -3.4, .8, 6, 1.7)
    b(WHITE, 5.4, 7.2, -3.4, 1.4, 1.1, 2.8)
    return "Walgar", "Wędrowna Wyspa"


def stag(b):
    """A tall clockwork stag; its antlers hold the dial of a clock."""
    pair = pairs(b)
    ivory, shade, copper, teal, wine = "f6ead2", "d9c3a0", "c9733a", "1c9d96", "8a2148"
    b(ivory, 0, 13, 0, 5.2, 5, 11)
    b(shade, 0, 10.8, 0, 4.2, 1.2, 9.4)
    b(ivory, 0, 13, 4.4, 5.8, 5.8, 3.4)
    b(ivory, 0, 13.2, -4.4, 5.6, 5.4, 3)
    # Cape with gold hem over the back, an open gear in the flank.
    b(teal, 0, 15.8, -1.6, 5.8, .8, 6.4)
    pair(teal, 3.05, 13.6, -1.6, .7, 4.6, 6.4)
    pair(GOLD, 3.1, 11.2, -1.6, .8, .6, 6.8)
    for side in (1, -1):
        for k in range(4):
            b(copper, side * 3.5, 13.6, -1.6, .5, 3.6, 1, *([("x", (0, 45, -45, 22.5)[k])] if k else []))
        b(copper, side * 3.5, 13.6, -1.6, .55, 1, 3.6)
        b(SUN, side * 3.75, 13.6, -1.6, .5, 1.3, 1.3, ("x", 45))
    for end, z in (("front*", 4.4), ("hind*", -4.6)):
        part(b, end)
        pair(ivory, 2.1, 9.6, z, 2.2, 4.6, 2.6)
        pair(GOLD, 2.1, 7.1, z, 1.9, .8, 1.9)
        pair(copper, 2.1, 6.4, z, 1.5, 1.2, 1.5)
        pair(ivory, 2.1, 4, z + (.2 if z > 0 else -.3), 1.35, 4.2, 1.5)
        pair(teal, 2.1, 2, z, 1.7, .8, 1.8)
        pair(wine, 2.1, .8, z + .15, 1.8, 1.6, 2.2)
    part(b, "tail")
    b(wine, 0, 14.8, -6.6, 1.6, 2, 2.4, ("x", 45))
    b(copper, 0, 13, -7.8, .5, 3.6, .5)
    b(GOLD, 0, 10.8, -7.8, 2, 2, .8, ("z", 45))
    b(SUN, 0, 10.8, -7.4, 1, 1, .6, ("z", 45))
    part(b, "neck")
    for i in range(6):
        b(ivory, 0, 15.6 + i * 1.35, 5.2 + i * .42, 3.7 - i * .14, 1.8, 3.6 - i * .15)
        b(wine if i % 2 else "b5325c", 0, 16 + i * 1.35, 3.2 + i * .42, 2 + (i % 2) * .7, 1.7, 1.6)
    b(wine, 0, 14.6, 6.3, 5, 3, 1.6)
    b("b5325c", 0, 12.6, 6.4, 3.6, 2.4, 1.4)
    b(wine, 0, 10.8, 6.2, 2, 1.8, 1.2)
    pair(wine, 2.2, 15.4, 5.2, 1.4, 3.4, 2.4)
    b(GOLD, 0, 17.4, 5.9, 4.4, .8, 4.2)
    b(AQUA, 0, 16.5, 8, 1.4, 1.4, .7, ("z", 45))
    part(b, "head")
    b(ivory, 0, 24.4, 8, 4.4, 4, 4.4)
    b(ivory, 0, 23.6, 11, 2.8, 2.5, 3.4)
    b(shade, 0, 22.8, 11.2, 2.4, 1, 3.2)
    b(INK, 0, 24.5, 12.7, 1.5, .8, .4)
    b(GOLD, 0, 26.1, 10.3, 1.4, 1.4, .5, ("z", 45))
    pair(INK, 2.2, 24.8, 9.2, .5, 1.5, 1.2)
    pair(AQUA, 2.3, 24.6, 9.35, .5, .9, .8)
    pair(ivory, 3.5, 25.6, 6.8, 2.8, 1.2, 1.2, ("z", 22.5))
    pair("ff9fae", 3.6, 25.5, 7.35, 1.8, .6, .4, ("z", 22.5))
    # Antlers grow into a dial.
    pair(copper, 1.4, 27.2, 7, 1, 2.6, 1, ("z", -22.5))
    ring(b, [copper, DEEP], 0, 34.6, 7, 7, 1.3, 1.4, 20, -pi / 2 + .32, 2 * pi - .64 + .1)
    ring(b, [AQUA], 0, 34.6, 7, 4.1, .35, .4, 16)
    for k in range(12):
        a = k * pi / 6
        big = k % 3 == 0
        b(SUN if big else teal, 5.4 * sin(a), 34.6 + 5.4 * cos(a), 7, 1 if big else .6, 1 if big else .6, .9)
    b(SHINE, 0, 36.4, 7, .6, 4.2, .6)
    b(ROSE, 1.3, 35.3, 7.3, 3.6, .55, .5, ("z", 22.5))
    b(GOLD, 0, 34.6, 7.3, 1.3, 1.3, .9, ("z", 45))
    for x, y, a in ((7.7, 33, -45), (8.4, 36.5, -22.5), (6.6, 39.9, -45)):
        pair(copper, x + .6, y + .8, 7, .9, 3.4, .9, ("z", a))
        pair(ivory, x + 1.7, y + 1.9, 7, .8, 1.4, .8, ("z", a))
    return "Kairon", "Jeleń Czasu"


def dragon(b):
    """A parade dragon of paper lanterns, every segment another colour, with a firework for a tail."""
    pair = pairs(b)
    red, yellow, teal, violet = "e23a3a", "ffc83d", "16b3a6", "8a4fe0"
    order = [red, yellow, teal, violet]
    n = 19
    path = []
    for i in range(n):
        t = i / (n - 1)
        path.append((7.4 * sin(t * 1.75 * pi), 10.2 + 5 * cos(t * 2.75 * pi) + 4.4 * t * t, 4.4 - 20.5 * t))
    for i in reversed(range(n)):
        x, y, z = path[i]
        ahead, behind = path[max(0, i - 1)], path[min(n - 1, i + 1)]
        slope = -180 / pi * atan2(ahead[1] - behind[1], ahead[2] - behind[2])
        snapped = max(-45, min(45, round(slope / 22.5) * 22.5))
        turn = [("x", snapped)] if snapped else []
        # Three lanterns move together, so the body can wave with few display entities.
        part(b, f"coil{i // 3}" if i else "spine")
        r = 4.7 - 2.5 * (i / n) ** 1.3
        c, other = order[i % 4], order[(i + 2) % 4]
        b(c, x, y, z, r, r * 1.2, 2.1, *turn)
        b(c, x, y, z, r * 1.24, r * .72, 2.1, *turn)
        b(GOLD, x, y, z, r * .86, r * .9, 2.9, *turn)
        b(SHINE if i % 2 else SUN, x, y - r * .05, z, r * 1.3, r * .3, 1, *turn)
        # Fins stand up along the spine, tassels hang from every third lantern.
        b(other, x, y + r * .82, z, .7, r * .5, 1.3, *turn)
        b(SHINE, x, y + r * 1.12, z, .6, .6, .7, *turn)
        if i % 3 == 1 and 1 < i < 16:
            b(GOLD, x, y - r * .8, z, .5, 1, .5)
            b(ROSE, x, y - r * .8 - 1.2, z, .9, 1.6, .9)
    x, y, z = path[-1]
    part(b, "tail")
    for k in range(8):
        a = k * pi / 4
        for m, c in ((1.7, SUN), (3.1, (PINK, AQUA, EMBER, MINT)[k % 4]), (4.5, (AQUA, PINK, MINT, EMBER)[k % 4]),
                     (5.8, SHINE)):
            if m > 5 and k % 2:
                continue
            s = 1.3 - .13 * m
            b(c, x + m * cos(a), y + 1.4 + m * sin(a), z - 1.8, s, s, s, *([("z", 45)] if k % 2 else []))
    b(WHITE, x, y + 1.4, z - 1.8, 1.6, 1.6, 1.6, ("z", 45))
    for i, limb in ((3, "front"), (10, "hind")):
        x, y, z = path[i]
        for s in (1, -1):
            part(b, limb + (".L" if s > 0 else ".R"))
            b(yellow, x + s * 2.9, y - 2, z + .4, 1.6, 3, 1.8, ("x", -22.5))
            b(red, x + s * 3, y - 3.9, z + 1.4, 2.4, 1.2, 2.8)
            for k in (-1, 0, 1):
                b(WHITE, x + s * 3 + k * .75, y - 4.1, z + 3, .55, .7, .8)
    part(b, "head")
    hx, hy, hz = 0, 16.4, 8.2
    b(red, hx, hy, hz, 8, 6, 6)
    b(violet, hx, hy - .4, hz - 3, 7, 5.6, 1.4)
    b(yellow, hx, hy + 3, hz - .4, 8.6, 1.2, 6)
    b(red, hx, hy - .7, hz + 4, 6.4, 2.8, 3)
    b(GOLD, hx, hy + .8, hz + 5, 2.6, 1.2, 1.4)
    pair(INK, .8, hy + .8, hz + 5.8, .7, .6, .4)
    b(INK, hx, hy - 2.4, hz + 3.6, 5.6, .9, 3)
    pair(WHITE, 2.4, hy - 2.3, hz + 5.2, .8, 1.2, .6)
    b(WHITE, hx, hy - 2.1, hz + 5.2, 2.4, .6, .5)
    b(red, hx, hy - 3.4, hz + 3, 5.8, 1.2, 4)
    b("ff8fa8", hx, hy - 2.7, hz + 4, 2.6, .5, 2.6)
    for i, c in enumerate((WHITE, teal, WHITE)):
        b(c, (i - 1) * 1.7, hy - 5, hz + 4, 1.4, 2.6 + (i == 1), 1.2)
    pair(WHITE, 2.3, hy + 1.7, hz + 3.1, 3, 3, .8)
    eyes(b, 2.2, hy + 1.6, hz + 3.6, 1.15, SUN)
    pair(teal, 2.6, hy + 3.7, hz + 3, 3.6, 1, 1.4, ("z", 22.5))
    pair(WHITE, 4.4, hy - .6, hz + 2, 1.5, 3.8, 3.4)
    pair(teal, 4.9, hy - 1.4, hz, 1.6, 3.6, 3.4)
    pair(violet, 4.7, hy - .4, hz - 2.4, 2, 5, 2.6)
    pair(yellow, 5.4, hy + 2.6, hz - .8, 3, 1.6, 1.4, ("z", 22.5))
    pair(PINK, 7, hy + 3.4, hz - .8, 1.1, 1.1, 1.1)
    for i, c in enumerate((GOLD, SUN, GOLD, SHINE)):
        pair(c, 2 + i * .75, hy + 4.4 + i * 1.3, hz - .8 - i * .8, 1.4 - i * .2, 1.7, 1.4 - i * .2)
    b(teal, 0, hy + 4.6, hz + .6, 1.8, 2.2, 1.8)
    b(PINK, 0, hy + 6.8, hz + .6, 1.7, 1.7, 1.7, ("z", 45))
    for i in range(5):
        pair(GOLD, 3.6 + i * .85, hy - 1.2 + abs(i - 1.2) * .7, hz + 5.2 + i * .5, 1.1, .55, .6)
    return "Karmelo", "Smok Lampionów"


def frog(b):
    """A huge toad alchemist with a potion bubbling behind the glass of its belly."""
    pair = pairs(b)
    skin, dark, cream, plum = "4fae7b", "2c7a66", "f3e6b8", "6a2f7e"
    for y, w, d in ((1.6, 14, 10.5), (4, 15.6, 12), (7, 15, 11.6), (9.8, 13, 10.4), (12, 11.6, 9.2)):
        b(skin, 0, y, 0, w, 2.9, d)
    for x, y, z, r in ((6.9, 8.6, -2, 1.6), (6.4, 11.4, 1, 1.3), (7.4, 5.4, -3.4, 1.8), (5.4, 12.6, -2.6, 1.3)):
        pair("e8894a", x, y, z, r, r, r)
    # Belly window: brass rim, dark glass, three layers of potion.
    disc(b, DEEP, 0, 5.8, 5.9, 5, .9)
    disc(b, GOLD, 0, 5.8, 6.2, 4.6, .9)
    disc(b, "2a1746", 0, 5.8, 6.5, 3.9, .9)
    for c, y, w in ((VIOLET, 3.1, 4.8), (PINK, 4.5, 6.6), (EMBER, 5.9, 7.2)):
        b(c, 0, y, 7.05, w, 1.45, .4)
    for x, y, r, c in ((-1.7, 7.7, .9, SUN), (1.2, 8.4, .7, MINT), (.1, 7.2, .5, AQUA), (2, 6.9, .5, SUN), (-1.6, 4.4, .8, SUN)):
        b(c, x, y, 7.2, r, r, .4)
    b(WHITE, -2.6, 7.6, 7.4, .5, 1.7, .2)
    pair(GOLD, 5, 5.8, 6.3, .9, .9, 1.4)
    part(b, "hind*")
    pair(skin, 7.4, 3, -.6, 4.4, 5.8, 7.4)
    pair(dark, 8.2, 5.9, -.6, 2.8, .6, 5.4)
    pair(skin, 8, .8, 4.6, 4.6, 1.6, 4.8)
    for k in range(3):
        pair("e8894a", 6.6 + k * 1.5, .6, 7.3, 1.1, 1.2, 1.2)
    part(b, "front*")
    pair(skin, 6.9, 8.4, 4.4, 2.6, 4.4, 2.6, ("x", -22.5))
    pair(plum, 6.9, 6.6, 5.4, 3, 1.2, 3)
    pair(skin, 6.7, 5.6, 6.4, 2.4, 1.6, 2.6)
    part(b, "front.L")
    b(MINT, 7, 7.2, 8.4, 2.8, 2.6, 2.6)
    b(SHINE, 7.5, 7.8, 9.75, .7, .7, .2)
    b("d9f3ff", 7, 9, 8.4, 1.3, 1.4, 1.3)
    b(DEEP, 7, 10, 8.4, 1.5, .8, 1.5)
    part(b, "front.R")
    b(DEEP, -7, 8.4, 8, .9, 13, .9)
    b("c98a45", -7, 15.4, 8, 2.8, 3.2, 1)
    b(EMBER, -7, 15.6, 8.4, 1.7, 2, .5)
    b(skin, -6.9, 5.8, 8, 1.8, 1.7, 1.8)
    part(b, "head")
    b(skin, 0, 14.4, 1.2, 13, 3.6, 9.4)
    b(cream, 0, 12.6, 1.8, 13.4, 1.8, 9.2)
    b(INK, 0, 13.5, 1.9, 13.3, .4, 9.3)
    pair("ff8fa8", 4.9, 14.3, 5.9, 1.9, .9, .4)
    pair(dark, .8, 15.3, 5.9, .5, .4, .4)
    pair(skin, 4.1, 17.2, 2.4, 4.6, 3.8, 4.6)
    pair(cream, 4.1, 17.3, 4.6, 3.8, 3, .6)
    eyes(b, 4, 17.2, 4.9, 1.45, SUN)
    pair(dark, 4.1, 19.2, 2.6, 4.9, .7, 4.8)
    b(GOLD, 0, 17.2, 5.2, 1.2, .5, .5)
    # Mushroom wizard hat, crooked on purpose.
    part(b, "hat")
    b(cream, -.4, 18.2, -1, 5, 2.4, 4.6)
    b(plum, -.5, 19.8, -1, 12.4, 1.2, 10.6)
    b("85409c", -.5, 21, -1, 10.4, 1.6, 8.8)
    b("85409c", -.8, 22.6, -1.1, 7.6, 1.8, 6.4)
    b("a457bd", -1.4, 24.3, -1.3, 4.8, 1.8, 4.2)
    b("a457bd", -2.4, 25.9, -1.6, 2.8, 1.8, 2.6)
    b(GOLD, -.5, 21.6, -1, 10.6, .7, 9)
    b(MINT, -3.7, 26.9, -1.7, 1.6, 1.6, 1.6, ("z", 45))
    for x, y, z, w in ((3, 21.1, 3.3, 2), (-3.4, 21, 3.3, 1.5), (1, 23, 2, 1.5), (4.4, 21.1, -1, 1.2)):
        b(SHINE, x, y, z, w, w * .8, .8)
    # Rack of bottles on the back.
    part(b, "pack")
    b(DEEP, 0, 9, -6.4, 12, 1, 2.6)
    b(DEEP, 0, 4.6, -6.6, 12, 1, 2.6)
    for i, c in enumerate((SKY, ROSE, MINT, SUN)):
        x = -4.4 + i * 2.95
        for y in (6.1, 10.6):
            col = c if y > 8 else (EMBER, PINK, VIOLET, AQUA)[i]
            b(col, x, y, -6.9, 2.1, 2.2, 2.1)
            b(cream, x, y + 1.5, -6.9, .9, .9, .9)
    return "Rechot", "Ropuch Alchemik"


def jester(b):
    """A floating master of masks: diamond robe, ruff, horned cap, loose gloves and two spare masks."""
    pair = pairs(b)
    black, white, berry, teal = "221a38", "f4eefc", "d92a6b", "18a7a5"
    rows = 9
    for i in range(rows):
        w = 3.6 + 9.4 * (1 - i / (rows - 1)) ** 1.25
        y = 3 + i * 1.6
        count = 6
        for k in range(count):
            x = (k - (count - 1) / 2) * w / count
            c = (black, berry, white, teal)[(int(abs(k - 2.5)) + i) % 4]
            b(c, x, y, 0, w / count + .03, 1.65, w * .74 - abs(k - 2.5) * w * .07)
    for k in range(7):
        x = (k - 3) * 1.95
        c = (berry, GOLD, teal, black)[k % 4]
        b(c, x, 1.7, 0, 1.6, 1.9 + (k % 2), 7 - abs(k - 3) * .9)
        b(SUN, x, .5 - (k % 2) * .5, 2.8 - abs(k - 3) * .35, .8, .8, .8)
    b(GOLD, 0, 12.8, 0, 5.6, .8, 4.6)
    for y in (9, 11, 14.2):
        b(GOLD, 0, y, 3.5 if y < 10 else 2.7, 1, 1, .8, ("z", 45))
    # Ruff.
    for k in range(16):
        a = k * pi / 8
        b(white if k % 2 else berry, 4.2 * sin(a), 16.8 + (k % 2) * .4, 3.4 * cos(a), 2, .9, 2)
    b(white, 0, 17.1, 0, 7.2, .9, 5.6)
    part(b, "head")
    b(black, 0, 20.6, -.4, 6.6, 6.4, 5.6)
    b(white, -1.55, 20.4, 2.7, 3.1, 5.8, .8)
    b("cdbdf0", 1.55, 20.4, 2.7, 3.1, 5.8, .8)
    b(white, 0, 17.6, 2.7, 3.2, .8, .8)
    b(INK, -1.5, 21.3, 3.1, 1.6, 1, .4)
    b(SUN, -1.5, 21.2, 3.25, .9, .6, .4)
    b(INK, 1.5, 21.3, 3.1, 1.6, 1.5, .4)
    b(PINK, 1.5, 21.2, 3.25, .9, .9, .4)
    b(teal, 1.5, 19.6, 3.15, .8, 1.5, .3)
    b(berry, -1.5, 22.7, 3.15, 1.8, .5, .3, ("z", 22.5))
    b(berry, 0, 18.6, 3.15, 3, .5, .3)
    pair(berry, 1.75, 19.05, 3.15, .6, .6, .3)
    part(b, "hat")
    b(GOLD, 0, 23.7, 0, 7.6, 1.1, 6.6)
    b(berry, -1.8, 25, 0, 3.6, 2.2, 5.8)
    b(teal, 1.8, 25, 0, 3.6, 2.2, 5.8)
    for side, c in ((-1, berry), (1, teal)):
        for i, (x, y) in enumerate(((3, 26.8), (4.6, 28), (6.4, 28.2), (8, 27.2), (8.9, 25.5))):
            r = 3.1 - i * .4
            b(c if i % 2 == 0 else black, side * x, y, 0, r, r, r)
        b(SUN, side * 9.1, 23.8, 0, 1.6, 1.6, 1.6)
    for i, y in enumerate((27.2, 29, 30.6)):
        b(white if i % 2 else black, 0, y, -.6 - i * .5, 3 - i * .55, 2, 3 - i * .55)
    b(SUN, 0, 32.2, -1.9, 1.6, 1.6, 1.6)
    # Loose gloves, one with a fan of cards.
    part(b, "front*")
    pair(white, 8.8, 13.6, 3.4, 2.6, 2.6, 1.8)
    pair(GOLD, 8.4, 11.9, 3.2, 2.4, .8, 2)
    for k in range(3):
        pair(white, 8 + k * .95, 15.4, 3.4, .75, 1.6, 1)
    pair(white, 7.1, 13.8, 4, 1, 1.4, 1)
    part(b, "cards")
    for k, (c, a) in enumerate(((SKY, 22.5), (ROSE, 0), (MINT, -22.5))):
        b(white, 7.7 + k * 1.5, 18 - abs(k - 1) * .4, 3.2 - k * .3, 2, 3.2, .3, *([("z", a)] if a else []))
        b(c, 7.7 + k * 1.5, 18 - abs(k - 1) * .4, 3.4 - k * .3, .95, .95, .3, ("z", 45))
    # Spare masks: a sad one and a furious one.
    part(b, "masks")
    for x, y, z, c, e, mood in ((-10.6, 19.4, -1.4, SKY, INK, -1), (11.4, 9, -1.4, EMBER, INK, 1)):
        b(c, x, y, z, 4, 4, .9)
        b(c, x, y - 2.3, z, 2.4, .9, .9)
        for s in (1, -1):
            b(e, x + s * 1, y + .5, z + .4, 1, .8, .4, ("z", 22.5 * s * mood))
        b(e, x, y - 1.4, z + .4, 1.9, .55, .4)
        b(GOLD, x, y + 2.2, z, 4.4, .6, 1.1)
    return "Arlekin", "Mistrz Masek"


def griffin(b):
    """A griffin whose wings are stained glass."""
    pair = pairs(b)
    fur, dark, down, lead = "e9d3a4", "b08a57", "fbf4e6", "2b2740"
    b(fur, 0, 9, -1.6, 6, 5.6, 9.4)
    b(dark, 0, 11.7, -2, 3, .8, 8.6)
    b(down, 0, 9.6, 3.6, 6.8, 6.8, 4)
    b(down, 0, 7, 4.4, 5, 3, 3.4)
    for i in range(4):
        pair(("d9c8f2", down)[i % 2], 1.3 + (i % 2) * .9, 11.4 - i * 1.5, 5.8 - i * .1, 1.9, 1.7, .9)
    part(b, "hind*")
    pair(fur, 2.8, 6.6, -4.4, 2.9, 5.4, 4.4)
    pair(fur, 2.9, 3.2, -5, 2, 3.6, 2.2)
    pair(dark, 2.9, .9, -4.2, 2.5, 1.8, 3.6)
    pair("7a4fd0", 3.9, 7.9, -4.4, .9, 1.9, 3.2)
    pair(GOLD, 3, 4.6, -4.9, 2.4, .7, 2.6)
    part(b, "front*")
    pair(down, 2.6, 6, 3.8, 2.6, 4, 3)
    pair("18a7a5", 2.7, 4.6, 3.9, 2.8, .8, 3.2)
    pair(GOLD, 2.6, 2.9, 4, 1.7, 4, 1.7)
    for k in (-1, 0, 1):
        pair(GOLD, 2.6 + k * .9, .7, 5.3, .7, 1.3, 2.4)
        pair(INK, 2.6 + k * .9, .5, 6.7, .6, .8, .8)
    part(b, "neck")
    b(down, 0, 14, 4.6, 5.6, 4.6, 4.6)
    b("d9c8f2", 0, 14.6, 2.6, 4.6, 5, 1.6)
    b(GOLD, 0, 12.7, 6.6, 3.6, .8, 1)
    b(ROSE, 0, 11.7, 7, 1.5, 1.5, .7, ("z", 45))
    for i, c in enumerate(("7a4fd0", "18a7a5", "f7b733", "e23a5a")):
        pair(c, .8 + i * .95, 9.6 + i * .75, 6.2 - i * .35, 1, 2.4, .8)
    b(lead, 0, 9.4, -2.4, 6.5, 6.1, 1.6)
    b(GOLD, 0, 9.4, -2.4, 6.7, 6.3, .7)
    pair(SKY, 3.35, 9.8, -2.4, .7, 1.7, 1.7, ("x", 45))
    b(MINT, 0, 12.7, -2.4, 1.7, .7, 1.7, ("y", 45))
    part(b, "head")
    b(down, 0, 18, 5.4, 5.6, 5, 5.6)
    b(down, 0, 20.7, 5, 4.4, .8, 4.4)
    b(GOLD, 0, 17.2, 9, 2, 2.2, 2.8)
    b(GOLD, 0, 16.3, 10.3, 1.4, 1.9, 1.2)
    b(DEEP, 0, 15.8, 8.8, 1.6, .8, 2)
    pair(dark, 2, 19.7, 8, 2.4, .7, 1.4, ("z", 22.5))
    pair(INK, 2.05, 18.3, 7.75, 1.7, 1.7, 1.2)
    pair(EMBER, 2.15, 18.15, 7.95, 1.3, 1.1, 1.1)
    pair(WHITE, 1.75, 18.75, 8.4, .5, .5, .4)
    for i, c in enumerate(("7a4fd0", "18a7a5", "e23a5a")):
        pair(c, 1.9 + i * .3, 20.8 + i * .9, 4 - i * 1.7, 1.2, 3.2, 1.6, ("x", -22.5))
    # Wings: lead frames with glowing panes.
    glass = [ROSE, SUN, MINT, SKY, VIOLET, EMBER, AQUA, PINK]
    part(b, "wing*")
    pair(lead, 3.6, 13, -.6, 2, 2, 2.6)
    for i in range(8):
        x = 4.6 + i * 1.95
        top = 17 + 9.4 * sin((i + 1.2) / 9 * pi * .72)
        bottom = 12.4 - 1.2 * sin(i / 7 * pi) + max(0, i - 3) * 1.05
        z = -.8 - i * .55
        high = top - bottom
        pair(lead, x, (top + bottom) / 2, z, 1.95, high, .7)
        rows = max(2, round(high / 2.9))
        for k in range(rows):
            h = high / rows
            pair(glass[(i * 3 + k * 2) % 8], x, bottom + h * (k + .5), z, 1.45, h - .5, 1.05)
        pair(GOLD, x, top + .2, z, 2, .7, 1.2)
    # Tail with a rose window.
    part(b, "tail")
    for i in range(5):
        b(fur, 0, 10.5 + i * 1.1, -6.8 - i * 1.15, 1.3, 1.5, 1.7)
    disc(b, lead, 0, 18.4, -12.2, 3.6, .9)
    for k in range(8):
        a = k * pi / 4
        b(glass[k], 2.35 * cos(a), 18.4 + 2.35 * sin(a), -12.2, 1.25, 1.25, 1.3, *([("z", 45)] if k % 2 else []))
    b(SHINE, 0, 18.4, -12.2, 1.7, 1.7, 1.5, ("z", 45))
    return "Witraż", "Gryf z Katedry"


def octopus(b):
    """An octopus astronaut; every arm balances another planet."""
    pair = pairs(b)
    coral, light, suit, teal = "ff6f52", "ffb08f", "eef1fb", "1fb0b5"
    for a_i in range(8):
        a = (a_i + .5) * pi / 4
        side = "front" if cos(a) > 0 else "hind"
        part(b, f"{side}{a_i % 2 + 1 if side == 'hind' else ''}." + ("L" if sin(a) > 0 else "R"))
        up = a_i % 2
        for k in range(13):
            t = k / 12
            r = 2.6 + 8 * sin(t * pi * .56)
            y = 7.2 - 6.2 * sin(min(1, t * 1.9) * pi / 2) + (9.5 if up else 5) * max(0, t - .5) ** 1.35 * 2
            s = 3.3 - 1.7 * t
            b(coral if k % 4 else teal, r * sin(a), y, r * cos(a), s, s, s)
            b(light, (r + s * .2) * sin(a), y - s * .32, (r + s * .2) * cos(a), s * .8, s * .55, s * .8)
        px, py, pz = r * sin(a), y + 2.3, r * cos(a)
        c, d = ((SKY, MINT), ("e8894a", "b5552e"), (VIOLET, PINK), ("f3e6b8", GOLD),
                (ROSE, SUN), ("8d93a8", "c9cede"), (AQUA, WHITE), (SUN, EMBER))[a_i]
        q = 2.7 if up else 2.2
        b(c, px, py, pz, q, q * .72, q)
        b(c, px, py, pz, q * .72, q, q * .72)
        b(d, px, py + .1, pz, q * 1.05, q * .24, q * 1.05)
        if a_i in (2, 7, 3):
            for m in range(8):
                turn = m * pi / 4
                b(GOLD, px + q * .98 * sin(turn), py, pz + q * .98 * cos(turn), *((q * .86, .3, .5) if m % 4 == 0 else
                  (.5, .3, q * .86) if m % 4 == 2 else (q * .86, .3, .5)), *([("y", 45 if m % 4 == 1 else -45)] if m % 2 else []))
    part(b, "spine")
    b(suit, 0, 7.6, 0, 7.6, 3.4, 7.6)
    b(teal, 0, 7.4, 0, 8, 1, 8)
    b(GOLD, 0, 9.5, 0, 9.6, 1.2, 9.6)
    b(GOLD, 0, 9.5, 0, 7, 1.2, 11)
    b(GOLD, 0, 9.5, 0, 11, 1.2, 7)
    b("2a1746", 0, 7.7, 3.95, 3.4, 1.6, .4)
    for x, c in ((-1, ROSE), (0, SUN), (1, MINT)):
        b(c, x, 7.7, 4.15, .6, .6, .4)
    part(b, "head")
    for y, w in ((11, 7.4), (13.4, 9.4), (16, 10.2), (18.4, 9), (20.2, 6.4)):
        b(coral, 0, y, -.4, w, 2.7, w * .92)
    for x, y, z, r in ((3.6, 19.2, 2.6, 1.6), (-2.4, 20.6, 1.6, 1.8), (-4.2, 18.2, 2.2, 1.2)):
        b(light, x, y, z, r, r, r)
    eyes(b, 2.4, 14.8, 4.5, 1.7, AQUA)
    pair("ff9fae", 4.1, 12.7, 4.1, 1.3, .8, .4)
    b(INK, 0, 12.6, 4.3, 1.8, .9, .4)
    b("ff8fa8", 0, 12.4, 4.45, 1, .5, .4)
    # The helmet is a cage of hoops, so the face stays visible.
    part(b, "helmet")
    ring(b, [suit, suit, SKY], 0, 15.6, -.4, 7, .8, .9, 24, -.75, pi + 1.5)
    for k in range(12):
        a = -.5 + k * (pi * .5 + .5) / 11
        deg = max(-45, min(45, round((a * 180 / pi) / 22.5) * 22.5)) if a < pi / 4 else (
            round((a * 180 / pi - 90) / 22.5) * 22.5)
        tall = a < pi / 4
        b(suit if k % 3 else SKY, 0, 15.6 + 7 * sin(a), -.4 - 7 * cos(a), .9, 1.6 if tall else .8, .8 if tall else 1.6,
          *([("x", deg)] if deg else []))
    pair(teal, 7.2, 14.8, -.4, 1.4, 3.6, 3.6)
    pair(SUN, 8, 14.8, -.4, .5, 1.6, 1.6)
    pair(suit, 6.6, 18.4, -.4, .5, 5, .5)
    b(GOLD, 3.6, 23.6, -.4, .5, 3.4, .5)
    b(ROSE, 3.6, 25.7, -.4, 1.5, 1.5, 1.5)
    b(WHITE, -5.2, 19.4, 3.2, .5, 2, .5, ("z", -22.5))
    # Jet pack.
    part(b, "pack")
    b(suit, 0, 9.8, -6.2, 6, 5.4, 2.6)
    for x in (-1.9, 1.9):
        b(teal, x, 9.4, -7.9, 2.4, 5, 2)
        b(EMBER, x, 6.2, -7.9, 1.6, 1.8, 1.4)
        b(SUN, x, 5, -7.9, .9, 1.4, .8)
    return "Kapitan Orbit", "Ośmiornica z Gwiazd"


def hound(b):
    """Three heads, three storms: ember, frost and thunder share one body."""
    pair = pairs(b)
    coat, dark, plate = "453d61", "261f3a", "746c93"
    b(coat, 0, 9.6, -2, 7.6, 6.4, 11)
    b(coat, 0, 10.4, 3.4, 10.6, 7.4, 5)
    b(dark, 0, 6.8, -2, 6, 1.2, 9)
    b(plate, 0, 13.4, -3, 5, 1.2, 8)
    kinds = (("ff9a3d", "ffe45c", "c93a1e"), ("8ff6ff", "fffaff", "4a8fd6"), ("ffe45c", "b98bff", "6a3fc0"))
    order = ((-1, 0), (0, 1), (1, 2))
    # Mane runs down the back in three colours.
    part(b, "mane")
    for side, n in order:
        a, c, d = kinds[n]
        for i in range(6):
            b((d, a, c)[i % 3], side * 2.7, 14.6 + (.9 if i % 2 else 0) - i * .12, 2.2 - i * 1.7, 2.2 - i * .12, 3 - i * .15, 1.7,
              ("x", -22.5))
    for limb, z, h in (("front*", 4, 0), ("hind*", -5.6, 1)):
        part(b, limb)
        pair(coat, 4.2, 7, z, 3.4, 6, 4 + h)
        pair(dark, 4.3, 3, z - h * .4, 2.6, 4, 2.7)
        pair(GOLD, 4.3, 3.6, z - h * .4, 3, .9, 3.1)
        pair(coat, 4.3, .9, z + .6, 3.5, 1.8, 4.4)
        for k in (-1, 0, 1):
            pair(WHITE, 4.3 + k * 1.05, .5, z + 3, .7, .9, .8)
    for side, limb in ((1, 2), (-1, 0)):
        a, c, d = kinds[limb]
        part(b, "front.L" if side > 0 else "front.R")
        for y in (5.6, 7.4, 9.2):
            b(a, side * 5.95, y, 4, .5, .7, 3)
    part(b, "spine")
    for side, n in ((-1, 0), (1, 2)):
        a, c, d = kinds[n]
        for y, z, h, w, turn in ((10.6, 3.6, 3.6, .7, 22.5), (8.6, 2.9, 2.2, .7, -45), (11.6, 1.2, 2.6, .7, -22.5),
                                 (10, -1.6, 3.4, .6, 22.5), (8.4, -3.4, 2, .6, -22.5), (11, -4.4, 2.4, .6, 45)):
            b(a, side * (5.35 if z > 1.1 else 3.85), y, z, .4, h, w, ("x", turn))
    b("4a8fd6", 0, 9.6, 5.9, 4, 4.2, .6)
    for x, h, turn in ((-1.2, 2.6, 22.5), (0, 4, 0), (1.2, 2.6, -22.5)):
        b(AQUA, x, 9.4 + h * .1, 6.3, .9, h, .7, *([("z", turn)] if turn else []))
    for side, n in order:
        a, c, d = kinds[n]
        x, y, z = side * 5.6, 15.6 + (3.4 if side == 0 else 0), 6.6 + (1.4 if side == 0 else 0)
        part(b, {0: "head", 1: "head2.L", -1: "head2.R"}[side])
        b(coat, side * 4.2, y - 3.2, z - 2.6, 4, 5.4, 4.2)
        b(GOLD, side * 4.7, y - 2.6, z - 1.1, 4.7, 1, 4.6)
        b(a, side * 5, y - 3.4, z + 1.4, 1.4, 1.4, .8, ("z", 45))
        b(coat, x, y, z, 5, 4.6, 5)
        b(d, x, y + 1.9, z + .1, 3, 1.1, 5.1)
        b(plate, x, y - .8, z + 3.6, 3, 2, 3.4)
        b(INK, x, y + .1, z + 5.3, 1.5, .9, .6)
        b(dark, x, y - 2.3, z + 3.2, 2.7, 1, 3.2)
        b(c, x, y - 1.75, z + 3.6, 2.2, .5, 3)
        for s in (1, -1):
            b(WHITE, x + s * 1.15, y - 1.9, z + 5, .5, 1.1, .5)
            b(INK, x + s * 1.35, y + .8, z + 2.5, 1.5, 1.3, .4)
            b(a, x + s * 1.35, y + .7, z + 2.65, 1.1, .8, .4)
            b(coat, x + s * 1.7, y + 3.4, z - .8, 1.6, 2.8, 1.4)
            b(d, x + s * 1.7, y + 3.2, z - .05, .9, 1.9, .4)
            b(a, x + s * 1.7, y + 5, z - .8, 1.1, 1, 1)
        # Each brow carries its element.
        if n == 0:
            for q, (dx, h) in enumerate(((-1, 1.6), (0, 3), (1, 1.6))):
                b((a, c, a)[q], x + dx, y + 2.6 + h / 2, z + 1, 1, h, 1.2)
        elif n == 1:
            for dx, h, t in ((-1.2, 2.4, 22.5), (0, 4, 0), (1.2, 2.4, -22.5)):
                b(a if dx else c, x + dx, y + 2.4 + h / 2, z + 1, .9, h, .9, *([("z", t)] if t else []))
        else:
            for dx, dy, w in ((.5, 3, 1.6), (-.2, 4, 1.8), (.5, 5, 1.4)):
                b(a, x + dx, y + dy, z + 1, w, .9, .9)
    for side, n in order:
        a, c, d = kinds[n]
        part(b, {0: "tail", 1: "tail+1", -1: "tail-1"}[side])
        for i in range(6):
            r = 2 + .35 * i if i < 4 else 3.2 - (i - 3) * .85
            b((coat, coat, d, a, a, c)[i], side * (1.2 + i * 1.15), 11.2 + i * (1.5 if side else 2), -8 - i * (1.2 if side else 1), r, r, r)
    return "Trójpysk", "Ogar Trzech Żywiołów"


def egg(b):
    """The egg: eight panels, one per companion, held by gold and glowing from inside."""
    panels = ["3b62bd", "f6ead2", "e23a3a", "4fae7b", "d92a6b", "8a4fe0", "ff6f52", "3a3450"]
    n = 17
    part(b, "head")
    for i in range(n):
        t = (i + .5) / n
        r = 6.6 * (sin(pi * t ** .82)) ** .62
        y = 3.4 + i * 1.1
        for q, (w, d) in enumerate(((r * 2, r * 1.15), (r * 1.15, r * 2), (r * 1.68, r * 1.68))):
            pass
        band = (i // 4) % 4
        cells = 24
        for k in range(cells):
            a = (k + .5) * 2 * pi / cells
            seam = (k + (i // 4) * 3) % 6 == 0 or i % 4 == 3
            col = panels[((k + (i // 4) * 3) // 6 + band * 3) % 8]
            if seam:
                col = SHINE if (i * 5 + k * 3) % 7 == 0 else GOLD
            s = 2 * pi * r / cells * 1.5
            b(col, r * sin(a), y, r * cos(a), s, 1.12, s)
    b(GOLD, 0, 22.3, 0, 2.2, .8, 2.2)
    b(PINK, 0, 23.8, 0, 1.8, 1.8, 1.8, ("z", 45))
    part(b, "spine")
    b("2b2740", 0, .6, 0, 13, 1.2, 13)
    b(GOLD, 0, 1.5, 0, 11, .8, 11)
    b("2b2740", 0, 2.4, 0, 8, 1.2, 8)
    for k in range(8):
        a = k * pi / 4
        c = (ROSE, SUN, MINT, SKY, VIOLET, EMBER, AQUA, PINK)[k]
        b(c, 9.4 * sin(a), 12 + 2.4 * (k % 2), 9.4 * cos(a), 1.4, 2.2, 1.4, ("z", 45 if k % 2 else 22.5))
    return "Jajo Ultimate", ""


DESIGNS = (whale, stag, dragon, frog, jester, griffin, octopus, hound)
