"""ARCANUM, the Archmage's Staff: white light goes into a crystal and comes out in colours.

Everything here is one of three things. Light is white with a violet edge until it meets glass; then it is a rainbow,
always in the same order, red outside and violet inside. Glass is solid and has facets. And gold is a mechanism: circles
with teeth and marks that turn and fall into place like the dials of a lock. One weapon of `legendy_attacks.py`;
`PICTURES` and `models()` are what that file asks for.
"""

import math

import numpy as np

import legendy_weapons
from legendy_attack_kit import UPRIGHT, blur, crossed, flat, over, paint, pen, plane, sheet_of, shining, soft, standing, swath, swept, tone

GOLD = [(0, 84, 36, 0, 0), (.22, 170, 88, 14, .6), (.5, 230, 152, 36, .96), (.76, 255, 214, 98, 1), (1, 255, 251, 220, 1)]
MANA = [(0, 70, 20, 150, 0), (.22, 124, 60, 224, .55), (.5, 184, 120, 255, .92), (.76, 226, 190, 255, 1), (1, 255, 252, 255, 1)]
HUES = ((255, 62, 112), (255, 140, 44), (255, 220, 70), (92, 228, 122), (76, 204, 255), (168, 96, 255))  # from red to violet


def lit(hue):
    """One colour of the rainbow as a ramp that ends in white."""
    dark, half = [c * .62 for c in hue], [(c + 255) / 2 for c in hue]
    return [(0, *[c * .4 for c in hue], 0), (.22, *dark, .55), (.52, *hue, .95), (.8, *half, 1), (1, 255, 255, 255, 1)]


SPECTRUM = [lit(hue) for hue in HUES]
BETWEEN = [lit((255, 84, 196)), lit((92, 130, 255))]  # pink before the red and blue before the violet: the split ray has eight colours


def at_angle(u, v, degrees):
    """Coordinates turned so that `x` runs outwards along a direction, 0 up and 90 to the right, and `y` across it."""
    a = math.radians(degrees)
    return u * math.sin(a) - v * math.cos(a), u * math.cos(a) + v * math.sin(a)


# ---------------------------------------------------------------- light

def pryzmat_blysk():
    """The flash of a hit: a white heart whose six rays have the six colours."""
    n = 96
    u, v = plane(n, n)
    r = np.hypot(u, v)
    out = np.zeros((n, n, 4))
    for k in range(6):
        x, y = at_angle(u, v, 60 * k + 22)
        long = .96 if k % 2 == 0 else .8
        s = x / long
        heat = np.where((s > 0) & (s < 1) & (np.abs(y) < .13 * np.clip(1 - s, 0, 1) ** .8 * np.clip(s * 5, .4, 1)), 1.0 - .42 * s, 0)
        out = over(paint(np.maximum(heat, blur(heat, 2.2) * .5), SPECTRUM[k], 8), out)
        x, y = at_angle(u, v, 60 * k + 52)
        thin = np.where((x > 0) & (x < .5) & (np.abs(y) < .05 * (1 - x / .5)), .95, 0)
        out = over(paint(thin, MANA, 6), out)
    corners = np.max([np.abs(at_angle(u, v, 60 * k + 52)[0]) for k in range(3)], axis=0)
    out = over(paint(np.where(np.abs(corners - .4) < .022, .8, 0), MANA, 6), out)
    return over(paint(np.clip(1.5 - r / .2, 0, 1), MANA, 6), out)


def pryzmat_iskry(phase):
    """Small loose diamonds of every colour, each with its own twinkle."""
    n = 48
    rng = np.random.default_rng(11)
    u, v = plane(n, n)
    out = np.zeros((n, n, 4))
    for k in range(12):
        x, y, size = rng.uniform(-.82, .82), rng.uniform(-.82, .82), rng.uniform(.08, .17)
        shine = .5 + .5 * math.sin(2 * math.pi * (phase + rng.random()))
        off = np.abs(u - x) / size + np.abs(v - y) / (size * 1.6)
        out = over(paint(np.where(off < .55 + .45 * shine, .52 + .55 * np.clip(1 - off, 0, 1), 0), SPECTRUM[k % 6], 7), out)
    return out


def beam(ramp, seed):
    """A stretch of a ray that runs to the top of the picture: a white core, its colour outside, knots of light in it."""
    def draw(phase):
        w, h = 32, 64
        u, v = plane(w, h)
        way = (v + 1) / 2 + phase
        rng = np.random.default_rng(seed)
        a, b = rng.random(2)
        knots = .5 + .5 * np.sin(2 * math.pi * (2 * way + a)) * np.sin(2 * math.pi * (3 * way + b))
        wide = .1 + .12 * knots
        x = np.abs(u)
        heat = np.where(x < wide, 1, 0)
        heat = np.maximum(heat, np.where(x < wide + .1, .78, 0))
        heat = np.maximum(heat, np.where(x < .52 + .08 * knots, .55, 0))
        heat = np.maximum(heat, soft(.96 - x, 0, .5) * (.28 + .16 * knots))
        thread = np.abs(u - .66 * np.sin(2 * math.pi * (way + a)))
        heat = np.maximum(heat, np.where(thread < .07, .74, 0))
        return paint(heat, ramp, 9)
    return draw


def spill(ramp):
    """Coloured light on the floor: it comes out of the glass (at the bottom) as a point and grows as wide as the picture."""
    def picture():
        u, v = plane(16, 128)
        way = (1 - v) / 2  # 0 at the glass, 1 at the far end
        across = np.abs(u) / (.1 + .86 * way)
        heat = np.clip(1 - across, 0, 1) ** .55 * (.42 + .4 * np.clip(1 - way * 1.4, 0, 1)) * np.clip((1.02 - way) / .22, 0, 1)
        heat = np.maximum(heat, np.clip(1 - across * 3.4, 0, 1) * .8 * np.clip((1 - way) / .5, 0, 1))
        return paint(heat, ramp, 9)
    return picture


def pryzmat_luk():
    """Where the crystal has been: a rainbow, red outside. All the colours come out of one white point, where the crystal is."""
    n = 128
    u, v, r, t = swept(n, 116)
    out = np.zeros((n, n, 4))
    inner, outer = .6 + .22 * np.clip(t, 0, 1) ** 1.3, .975
    middle, open_ = (inner + outer) / 2, np.clip(.12 + t / .16, 0, 1) ** .7
    inner, outer = middle + (inner - middle) * open_, middle + (outer - middle) * open_
    s = (outer - r) / np.maximum(outer - inner, 1e-6)  # 0 outside, 1 inside
    left = np.where((t >= 0) & (t < 1), np.clip(1.25 - 1.25 * t, 0, 1), 0)
    for k in range(6):
        there = (s >= k / 6) & (s < (k + 1) / 6)
        heat = np.where(there, .66 + .26 * np.clip(1 - np.abs(s * 6 - k - .5) * 2, 0, 1), 0) * left
        out = over(paint(np.maximum(heat, np.where(there & (t >= 0), 1.15 - t / .1, 0)), SPECTRUM[k], 9), out)
    return out


def pryzmat_tecza():
    """A ring on the floor, like the halo around the moon: red outside, violet inside."""
    n = 192
    u, v = plane(n, n)
    r = np.hypot(u, v)
    out = np.zeros((n, n, 4))
    for k in range(6):
        middle = .945 - .03 * k
        heat = np.clip(1 - np.abs(r - middle) / .026, 0, 1)
        out = over(paint(np.where(heat > 0, .45 + .4 * heat, 0), SPECTRUM[k], 7), out)
    out = over(paint(np.where(np.abs(r - .765) < .012, 1, 0), MANA, 5), out)
    glow = np.where(r < .76, soft(r, .52, .76) * .34, 0)
    return over(out, paint(glow, MANA, 8))


def pryzmat_krzyz(phase):
    """The light that breaks out of the floor under the crystal: four long rays ahead, behind and to the sides, exactly
    where the blow falls, and four short ones between them."""
    n = 192
    u, v = plane(n, n)
    r = np.hypot(u, v)
    out = np.zeros((n, n, 4))
    for k in range(4):
        x, y = at_angle(u, v, 90 * k + 45)
        heat = np.where((x > 0) & (np.abs(y) < .11 * np.clip(1 - x / .62, 0, 1)), .66, 0)
        out = over(paint(np.maximum(heat, blur(heat, 3) * .4), MANA, 7), out)
    for k in range(4):
        x, y = at_angle(u, v, 90 * k)
        t = x / .985
        wide = .3 * np.where(t < .3, np.clip(t / .3, 0, 1) ** .7, np.clip((1 - t) / .7, 0, 1) ** .85)
        s = y / np.maximum(wide, 1e-6)
        there = (t > 0) & (t < 1) & (np.abs(s) < 1)
        # Every ray is split along its length: six colours side by side, white where they start.
        band = np.clip(((s + 1) / 2 * 6).astype(int), 0, 5)
        for c in range(6):
            heat = np.where(there & (band == c), np.clip(1.12 - .62 * t - .06 * np.sin(2 * math.pi * (phase + 2 * t)), .5, 1), 0)
            out = over(paint(heat, SPECTRUM[c], 9), out)
        rim = np.where(there & (np.abs(s) > 1 - .028 / np.maximum(wide, .028)), .95, 0)
        out = over(paint(rim, MANA, 6), out)
    return over(paint(np.clip(1.35 - r / .2, 0, 1), MANA, 6), out)


def pryzmat_kolumna(phase):
    """Light that stands on the floor for a moment: white, gold at its sides, thinning out upwards."""
    w, h = 48, 96
    u, v = plane(w, h)
    up = (1 - v) / 2
    x = np.abs(u) / (1 - .25 * up)
    rays = .5 + .5 * np.sin(u * 21 + 2 * math.pi * phase) * np.sin(u * 13 - 2 * math.pi * phase)
    tall = np.clip(1.05 - up * (.8 + .5 * rays) - .25 * x, 0, 1)
    heat = np.where(x < .92, tall * (1.15 - .75 * x), 0)
    heat = np.maximum(heat, np.where((np.abs(x - .84) < .06) & (up < .7), .7 * (1 - up), 0))
    out = paint(heat, GOLD, 9)
    return over(paint(np.where(x < .34, tall * (1.2 - 1.2 * x), 0), MANA, 7), out)


# ---------------------------------------------------------------- gold

RUNES = (((-.6, -1, -.6, 1), (-.6, -1, .6, -.3), (.6, -.3, -.6, .2)), ((0, -1, 0, 1), (-.7, -.4, .7, .4)), ((-.6, 1, 0, -1), (0, -1, .6, 1), (-.3, .2, .3, .2)),
         ((-.6, -1, .6, 0), (.6, 0, -.6, 1)), ((-.6, -1, -.6, 1), (.6, -1, .6, 1), (-.6, 0, .6, 0)), ((0, -1, 0, 1), (0, -1, .6, -.3), (0, 0, .6, .7)),
         ((-.6, -1, .6, 1), (.6, -1, -.6, 1)), ((-.6, 1, -.6, -.4), (-.6, -.4, .1, -1), (.1, -1, .6, -.4), (.6, -.4, .6, 1)))


def ring_line(r, at, wide, bright=1.0):
    return np.where(np.abs(r - at) < wide, bright, 0)


def marks(n, middle, half, count, thick, seed=0, wide=None):
    """Letters around a circle, `half` high, their feet towards the middle."""
    def draw(d, to, scale):
        for k in range(count):
            a = 2 * math.pi * k / count
            for x0, y0, x1, y1 in RUNES[(k * 3 + seed) % len(RUNES)]:
                ends = []
                for x, y in ((x0, y0), (x1, y1)):
                    away, side = middle - y * half, x * (wide or half * .8)
                    ends.append(to(away * math.sin(a) + side * math.cos(a), -away * math.cos(a) + side * math.sin(a)))
                d.line(ends, fill=255, width=max(1, round(thick * scale)))
    return pen(n, draw)


def polygon(n, corners, radius, thick, turn=0, skip=1):
    """A star or a polygon: every corner is joined with the one `skip` further on."""
    def draw(d, to, scale):
        for k in range(corners):
            ends = [to(radius * math.sin(a), -radius * math.cos(a)) for a in (turn + 2 * math.pi * k / corners, turn + 2 * math.pi * (k + skip) / corners)]
            d.line(ends, fill=255, width=max(1, round(thick * scale)))
    return pen(n, draw)


def cogs(r, a, count, inner, outer, share=.5, shift=0.0):
    """Teeth on a circle: `share` of every step is tooth."""
    return (r > inner) & (r < outer) & (((a / 360 * count + shift) % 1) < share)


def gilded(heat, halo=2.4, loud=.42):
    return paint(np.maximum(heat, blur(heat, halo) * loud), GOLD, 9)


def pryzmat_krag_1():
    """The outer dial: a scale of forty marks and eight teeth that point inwards."""
    n = 256
    u, v = plane(n, n)
    r, a = np.hypot(u, v), np.degrees(np.arctan2(u, -v)) % 360
    heat = np.maximum(ring_line(r, .975, .009), ring_line(r, .885, .006, .85))
    heat = np.maximum(heat, np.where(cogs(r, a, 40, .925, .97, .16, .08), .85, 0))
    heat = np.maximum(heat, np.where(cogs(r, a, 8, .895, .97, .05, .025), 1, 0))
    heat = np.maximum(heat, np.where(cogs(r, a, 8, .8, .885, .22, .11) & ~cogs(r, a, 8, .82, .885, .16, .08), .95, 0))
    heat = np.maximum(heat, marks(n, .84, .03, 24, .008, 1) * .9 * ~cogs(r, a, 8, .78, .9, .3, .15))
    return gilded(heat)


def pryzmat_krag_2():
    """The middle dial: twelve signs between two lines, and a star of two triangles."""
    n = 192
    u, v = plane(n, n)
    r = np.hypot(u, v)
    heat = np.maximum(ring_line(r, .965, .013), ring_line(r, .77, .009, .85))
    heat = np.maximum(heat, marks(n, .867, .062, 12, .016, 3))
    heat = np.maximum(heat, polygon(n, 6, .765, .011, 0, 2) * .72)
    heat = np.maximum(heat, ring_line(r, .44, .009, .7))
    return gilded(heat)


def pryzmat_krag_3():
    """The inner dial: six claws around a keyhole of light."""
    n = 128
    u, v = plane(n, n)
    r, a = np.hypot(u, v), np.degrees(np.arctan2(u, -v)) % 360
    heat = np.maximum(ring_line(r, .95, .022), ring_line(r, .8, .013, .85))
    heat = np.maximum(heat, np.where(cogs(r, a, 24, .84, .92, .3, .15), .8, 0))
    t = np.clip((r - .42) / .38, 0, 1)
    claw = np.abs(((a / 60 + .5 + .32 * (1 - t) ** 1.5) % 1) - .5) * math.radians(60) * r
    heat = np.maximum(heat, np.where((r > .42) & (r < .8) & (claw < .02 + .06 * t), .9, 0))
    out = gilded(heat, 1.6)
    hole = (np.hypot(u, v + .09) < .13) | ((np.abs(u) < .05 + .06 * np.clip((v + .02) / .26, 0, 1)) & (v > -.02) & (v < .26))
    return over(paint(np.maximum(np.where(hole, 1, 0), blur(hole.astype(float), 3) * .7), MANA, 7), out)


def pryzmat_rygiel():
    """What lights up when the dials have fallen into place: the part of the floor that is struck."""
    n = 160
    u, v = plane(n, n)
    r, a = np.hypot(u, v), np.degrees(np.arctan2(u, -v)) % 360
    rng = np.random.default_rng(21)
    long = rng.uniform(.45, .98, 36)[(a / 10).astype(int) % 36]
    off = np.abs((a / 10) % 1 - .5) * math.radians(10) * r
    rays = np.where((r < long) & (off < .026 * (1 - r / long) + .006), .74 - .3 * r, 0)
    out = tone(np.where(r < .95, .1 + .2 * r ** 3, 0), (255, 226, 150))
    heat = np.maximum.reduce([rays, ring_line(r, .955, .026), ring_line(r, .87, .011, .8), polygon(n, 6, .86, .014, 0, 1) * .9])
    out = over(gilded(heat, 2.2, .5), out)
    return over(paint(np.clip(1.25 - r / .16, 0, 1), MANA, 6), out)


def pryzmat_obrecz():
    """A gold hoop that a shot flies through."""
    n = 128
    u, v = plane(n, n)
    r, a = np.hypot(u, v), np.degrees(np.arctan2(u, -v)) % 360
    heat = np.maximum(ring_line(r, .94, .026), ring_line(r, .72, .014, .85))
    heat = np.maximum(heat, marks(n, .832, .06, 14, .02, 5))
    heat = np.maximum(heat, np.where((r < .72) & (r > .58) & (np.abs(((a / 120) % 1) - .5) * 120 < 10 * soft(r, .56, .72)), .95, 0))
    return gilded(heat, 2)


def pryzmat_pieczec():
    """The great seal of the ultimate: six mounts for six crystals, and room in the middle for the dial that turns there."""
    n = 256
    u, v = plane(n, n)
    r, a = np.hypot(u, v), np.degrees(np.arctan2(u, -v)) % 360
    heat = np.maximum.reduce([ring_line(r, .8, .012), ring_line(r, .7, .007, .85), ring_line(r, .6, .009, .9)])
    heat = np.maximum(heat, marks(n, .75, .034, 36, .009, 2) * .9)
    heat = np.maximum(heat, np.where(cogs(r, a, 12, .6, .7, .1, .05), .8, 0))
    heat = np.maximum(heat, np.where(cogs(r, a, 36, .815, .85, .3, .15), .75, 0))
    for k in range(6):
        x, y = u - .8 * math.sin(math.radians(60 * k)), v + .8 * math.cos(math.radians(60 * k))
        away = np.hypot(x, y)
        out_, side = at_angle(x, y, 60 * k)
        heat = np.where(away < .165, 0, heat)
        heat = np.maximum(heat, ring_line(away, .165, .013))
        heat = np.maximum(heat, np.where((np.abs(np.abs(side) - .1) < .016) & (out_ > .12) & (away < .2), 1, 0))
    return gilded(heat, 2.6, .5)


def pryzmat_aureola(phase):
    """The circle that opens around the crystal of the staff. Its middle stays free: the player looks through it."""
    n = 96
    u, v = plane(n, n)
    r, a = np.hypot(u, v), (np.degrees(np.arctan2(u, -v)) - 60 * phase) % 360
    heat = np.maximum(ring_line(r, .93, .024), ring_line(r, .74, .012, .7))
    heat = np.maximum(heat, np.where(cogs(r, a, 18, .78, .9, .3), .7, 0))
    heat = np.maximum(heat, np.where(cogs(r, a, 6, .62, .9, .1, .05), 1, 0))
    return gilded(heat, 1.6)


# ---------------------------------------------------------------- glass

FACETS = (  # corners of the facets of a long crystal seen from the side, and how much light each of them has
    ((0, -1), (-.62, -.52), (-.2, -.4), .9), ((0, -1), (-.2, -.4), (.26, -.4), 1.0), ((0, -1), (.26, -.4), (.62, -.52), .74),
    ((-.62, -.52), (-.2, -.4), (-.2, .46), (-.62, .56), .72), ((-.2, -.4), (.26, -.4), (.26, .46), (-.2, .46), .88), ((.26, -.4), (.62, -.52), (.62, .56), (.26, .46), .54),
    ((0, 1), (-.62, .56), (-.2, .46), .5), ((0, 1), (-.2, .46), (.26, .46), .66), ((0, 1), (.26, .46), (.62, .56), .42))


def inside(u, v, corners):
    """Where a point lies in a convex shape, whichever way round its corners are given."""
    signs = [(b[0] - a[0]) * (v - a[1]) - (b[1] - a[1]) * (u - a[0]) for a, b in zip(corners, corners[1:] + corners[:1])]
    return np.all([s >= -1e-9 for s in signs], axis=0) | np.all([s <= 1e-9 for s in signs], axis=0)


def gem(w, h, ramp, wide=1.0, halo=2.6):
    """A crystal from the side, with light around it."""
    u, v = plane(w, h)
    u, v = u / wide / .92, v / .9
    heat, whole = np.zeros((h, w)), np.zeros((h, w), bool)
    for *corners, light in FACETS:
        there = inside(u, v, tuple(corners))
        shade = light + .12 * np.sin(4 * v + 6 * u)
        heat = np.where(there & ~whole, shade, heat)
        whole |= there
    glint = np.abs(u + .32 - .1 * v) < .06
    heat = np.where(whole & glint & (np.abs(v) < .4), 1, heat)
    glow = blur(whole.astype(float), halo) * .5
    return paint(np.where(whole, np.clip(heat, .3, 1), glow), ramp, 10)


def pryzmat_odlamek():
    return gem(32, 64, MANA, .8, 1.8)


def crystal(k):
    return lambda: gem(48, 80, SPECTRUM[k], .8, 3.4)


def away_from(u, v, x0, y0, x1, y1):
    """Distance from a stretch of a line."""
    dx, dy = x1 - x0, y1 - y0
    s = np.clip(((u - x0) * dx + (v - y0) * dy) / max(dx * dx + dy * dy, 1e-9), 0, 1)
    return np.hypot(u - x0 - s * dx, v - y0 - s * dy)


GROWN = ((-.44, .98, -27, .26, .8), (.46, .98, 24, .24, .92), (0, 1.0, 0, .5, 2.0), (-.2, 1.0, -9, .24, .66), (.28, 1.0, 11, .2, .5))  # foot, lean, width, height


def pillar(cracked):
    """The great crystal that has grown out of the floor, with small ones at its foot. Broken, it leaks light."""
    def draw(phase=0.0):
        w, h = 96, 144
        u, v = plane(w, h)
        u, v = u, v * h / w  # as many pixels to a step to the side as upwards
        foot = h / w
        out, whole = np.zeros((h, w, 4)), np.zeros((h, w), bool)
        for x, y, lean, wide, tall in GROWN:
            a = math.radians(lean)
            tall = tall * foot * .97
            up = (u - x) * math.sin(a) - (v - y * foot) * math.cos(a)
            side = ((u - x) * math.cos(a) + (v - y * foot) * math.sin(a)) / wide
            t = up / tall
            tip = np.clip((1 - t) / (.3 * min(1, 1.2 * wide / tall + .55)), 0, 1)  # 1 along the body, 0 at the point
            there = (t > -.12) & (t < 1) & (np.abs(side) < tip)
            s = side / np.maximum(tip, 1e-6)
            left, right = s < -.38, s > .3
            heat = np.where(left, .68, np.where(right, .44, .84)) + np.where(tip < 1, .12, 0) - .22 * np.clip(.35 - t, 0, 1)
            heat = heat + np.where(np.abs((side * .7 + t * 5) % 1.7 - .4) < .11, .16, 0)
            edge = (np.abs(s + .38) < .06) | (np.abs(s - .3) < .06) | (np.abs(s) > .9)
            heat = np.where(edge, 1, heat)
            piece = paint(np.where(there, np.clip(heat, .3, 1), 0), MANA, 10)
            band = np.clip(((s + 1) / 2 * 6).astype(int), 0, 5)  # the rainbow already lies in the shaded side
            for k in range(6):
                piece[..., :3] = np.where((there & right & ~edge & (((t * 7 + s * 2).astype(int) % 6) == k))[..., None], piece[..., :3] * .62 + np.array(HUES[k]) / 255 * .38, piece[..., :3])
            out, whole = over(piece, out), whole | there
        if cracked:
            # From one spot in its middle the glass breaks to all sides, and a colour comes out of every crack.
            rng = np.random.default_rng(33)
            for k in range(6):
                x, y, way = 0, -foot * .02, math.radians(60 * k + 18)
                for step in range(6):
                    turn = way + rng.uniform(-.75, .75)
                    long = rng.uniform(.13, .2)
                    nx, ny = x + long * math.sin(turn), y - long * math.cos(turn) * 1.5
                    off = away_from(u, v, x, y, nx, ny)
                    wide = (.085 - .009 * step) * (.86 + .14 * math.sin(2 * math.pi * (phase + k / 6)))
                    out = over(paint(np.where(whole, np.clip(1.1 - off / wide, 0, 1), 0), SPECTRUM[k], 7), out)
                    out = over(tone((off < .026 - .003 * step) & whole, (255, 255, 255)), out)
                    x, y = nx, ny
            out = over(paint(np.where(whole, np.clip(1.4 - np.hypot(u, v + foot * .02) / .16, 0, 1), 0), MANA, 6), out)
        glow = blur(whole.astype(float), 4) * (.62 if cracked else .42) * ~whole
        return over(out, paint(glow, MANA, 8))
    return draw


def pryzmat_drzazga():
    """A splinter of glass: three sides, one of them in the light, and a coloured edge."""
    n = 32
    u, v = plane(n, n)
    corners = ((-.1, -.95), (.62, .5), (-.5, .9))
    whole, light = inside(u, v, corners), inside(u, v, ((-.1, -.95), (.12, .3), (-.5, .9)))
    out = paint(np.where(light, .92, np.where(whole, .6, 0)), MANA, 8)
    for k, (a, b) in enumerate(zip(corners, corners[1:] + corners[:1])):
        out = over(paint(np.where(whole & (away_from(u, v, *a, *b) < .13), .66, 0), SPECTRUM[(0, 4, 2)[k]], 6), out)
    return over(tone(whole & (away_from(u, v, -.1, -.95, .12, .3) < .06), (255, 255, 255)), out)


def pryzmat_graniastoslup(phase):
    """A prism of glass seen from the front: white edges, and the colours lie in it already."""
    n = 64
    u, v = plane(n, n)
    corners = ((0, -.86), (-.92, .7), (.92, .7))
    whole = inside(u, v, corners)
    small = inside(u, v, tuple((x * .82, .12 + (y - .12) * .82) for x, y in corners))
    out = tone(np.where(whole, .3, 0), (214, 184, 255))
    way = (u / np.maximum(.92 * (v + .86) / 1.56, .05) + 1) / 2
    for k in range(6):
        there = small & (way * 6 >= k) & (way * 6 < k + 1)
        shine = .56 + .16 * math.sin(2 * math.pi * (phase + k / 6))
        out = over(paint(np.where(there, shine * np.clip(.55 + .5 * v, .35, 1), 0), SPECTRUM[k], 8), out)
    edge = np.where(whole & ~small, .96, 0)
    return over(paint(np.maximum(edge, blur(edge, 2) * .5 * ~small), MANA, 8), out)


# ---------------------------------------------------------------- the staff, awake

CLAWS = (8.5, 23)  # the middle of its crystal in the model: (16.5, 39) of the sprite


def looks():
    """The awake staff: its crystal shines, and a gold circle stands across the shaft around it, so the player sees it from
    behind. `blask` is the crystal alone, for the attack in which the player must see what is in front of it."""
    x, y = CLAWS
    crystal = [sheet_of("k", "z", x - 5, x + 5, y - 8.4, y + 8.4, at=8), sheet_of("k", "x", 8 - 5, 8 + 5, y - 8.4, y + 8.4, at=x)]
    circle = sheet_of("o", "y", x - 13, x + 13, 8 - 13, 8 + 13, at=y)
    return {"reka_arcanum_moc": ({"o": "pryzmat_aureola", "k": "pryzmat_krysztal_6"}, [circle] + crystal),
            "reka_arcanum_blask": ({"k": "pryzmat_krysztal_6"}, crystal)}


def empty_claws():
    """The staff after its crystal has left: everything of it but what floats between the claws."""
    sprite = legendy_weapons.finish("arcanum", legendy_weapons.arcanum())
    parts = [p for p in legendy_weapons.relief(sprite) if not (p["from"][0] > 4.4 and p["to"][0] < 12.6 and p["from"][1] > 17.9)]
    return parts, legendy_weapons.held("arcanum", sprite)


def models():
    made = {}
    for name in ("pryzmat_tecza", "pryzmat_krzyz", "pryzmat_krag_1", "pryzmat_krag_2", "pryzmat_krag_3", "pryzmat_rygiel", "pryzmat_obrecz"):
        made[name] = ({"t": name}, flat("t"))
    made["pryzmat_luk"] = ({"t": "pryzmat_luk"}, swath("t"))
    for name in ("pryzmat_blysk", "pryzmat_iskry", "pryzmat_pieczec", "pryzmat_graniastoslup"):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    for k in range(6):
        name = f"pryzmat_krysztal_{k + 1}"
        made[name] = ({"t": name}, standing("t", 3.2, 12.8, 0, 16, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    # Both are one block long and lie along their way; a flat sheet between the two that cross is what the player sees.
    for k in range(9):
        name = f"pryzmat_wiazka_{k}"
        made[name] = ({"t": name}, [sheet_of("t", "y", 0, 16, 0, 16)] + crossed("t", .8))
    for k in range(1, 9):  # the same colours on the floor
        made[f"pryzmat_smuga_{k}"] = ({"t": f"pryzmat_smuga_{k}"}, flat("t"))
    made["pryzmat_kolumna"] = ({"t": "pryzmat_kolumna"}, standing("t", 4, 12, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    for name, texture in (("pryzmat_odlamek", "pryzmat_odlamek"), ("pryzmat_odlamek_1", "pryzmat_krysztal_1"), ("pryzmat_odlamek_5", "pryzmat_krysztal_5")):
        made[name] = ({"t": texture}, crossed("t", .5))
    made["pryzmat_tarcza"] = ({"t": "pryzmat_krag_2"}, shining("t"), UPRIGHT)
    for name in ("pryzmat_filar", "pryzmat_filar_p"):  # two thirds of a block wide and one high, on the floor
        made[name] = ({"t": name}, standing("t", 8 - 16 / 3, 8 + 16 / 3, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["pryzmat_drzazga"] = ({"t": "pryzmat_drzazga"}, flat("t") + [sheet_of("t", "x", 0, 16, 0, 16)])
    parts, pose = empty_claws()
    made["reka_arcanum_pusta"] = ({"t": "../bron/arcanum"}, parts, pose)
    return made


PICTURES = {
    "pryzmat_blysk": (pryzmat_blysk, 1, 1), "pryzmat_iskry": (pryzmat_iskry, 4, 2), "pryzmat_luk": (pryzmat_luk, 1, 1), "pryzmat_tecza": (pryzmat_tecza, 1, 1),
    "pryzmat_krzyz": (pryzmat_krzyz, 3, 2), "pryzmat_kolumna": (pryzmat_kolumna, 3, 2), "pryzmat_krag_1": (pryzmat_krag_1, 1, 1), "pryzmat_krag_2": (pryzmat_krag_2, 1, 1),
    "pryzmat_krag_3": (pryzmat_krag_3, 1, 1), "pryzmat_rygiel": (pryzmat_rygiel, 1, 1), "pryzmat_obrecz": (pryzmat_obrecz, 1, 1), "pryzmat_pieczec": (pryzmat_pieczec, 1, 1),
    "pryzmat_aureola": (pryzmat_aureola, 4, 1), "pryzmat_odlamek": (pryzmat_odlamek, 1, 1), "pryzmat_filar": (pillar(False), 1, 1), "pryzmat_filar_p": (pillar(True), 3, 1), "pryzmat_drzazga": (pryzmat_drzazga, 1, 1), "pryzmat_graniastoslup": (pryzmat_graniastoslup, 4, 1),
    **{f"pryzmat_krysztal_{k + 1}": (crystal(k), 1, 1) for k in range(6)},
    **{f"pryzmat_wiazka_{k}": (beam(([MANA] + SPECTRUM + BETWEEN)[k], 40 + k), 4, 1) for k in range(9)},
    **{f"pryzmat_smuga_{k + 1}": (spill((SPECTRUM + BETWEEN)[k]), 1, 1) for k in range(8)},
}
