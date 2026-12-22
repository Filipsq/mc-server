"""Shapes of the book of spells (Grimor): parchment, ink, strokes of a quill and runes. See `legendy_attacks.py`.

The idea: whatever it does is written. Its blades are pages torn out of it, its chains are made of letters and its blasts
are drawings that come alive. Paper is cream and matte, ink is nearly black with a violet rim, and only magic glows, in
the cyan of the rune on the cover.
"""

import math

import numpy as np
from PIL import Image, ImageDraw

import legendy_weapons
from legendy_attack_kit import (LEAN, UPRIGHT, alongside, bands, blur, box, crossed, facing, fbm, flat, gliding, GLIDING, grid, lying, noise, over, paint,
                                plane, puff, sheet_of, shining, soft, standing, star, swatches, tone)

CREAM, SHADE, EDGE = (250, 243, 222), (214, 194, 152), (142, 108, 70)
DARK = (38, 18, 78)
INK = ((0, 176, 132, 244, 0), (.1, 164, 118, 236, .5), (.24, 116, 68, 196, .92), (.44, 60, 28, 122, 1), (1, 30, 12, 70, 1))
RUNE = ((0, 10, 84, 160, 0), (.14, 14, 110, 186, .35), (.34, 44, 176, 236, .75), (.58, 106, 240, 255, .95), (.8, 196, 252, 255, 1), (1, 255, 255, 255, 1))
SPELL = ((0, 70, 24, 160, 0), (.14, 92, 40, 190, .35), (.36, 140, 84, 232, .75), (.6, 184, 140, 255, .95), (.82, 228, 208, 255, 1), (1, 255, 255, 255, 1))
MIST = ((0, 60, 30, 110, 0), (.2, 66, 34, 122, .5), (.5, 96, 58, 164, .72), (.8, 146, 108, 214, .82), (1, 206, 180, 250, .88))


# ---------------------------------------------------------------- letters

def curl(cx, cy, r, a0=0, a1=360, n=28):
    return [(cx + r * math.cos(math.radians(a0 + (a1 - a0) * k / n)), cy + r * math.sin(math.radians(a0 + (a1 - a0) * k / n))) for k in range(n + 1)]


def lid(way):
    return [(-.85 + 1.7 * k / 20, way * .52 * math.sin(math.pi * k / 20) ** .8) for k in range(21)]


# The big runes: an eye, lightning, the moon, the sun, a spiral, a tree and an hourglass, as strokes in -1..1.
RUNES = (
    [lid(-1), lid(1), curl(0, 0, .2), [(0, -.68), (0, -1)], [(-.42, -.58), (-.6, -.9)], [(.42, -.58), (.6, -.9)], [(0, .56), (0, .72)], [(-.2, .78), (0, 1), (.2, .78)]],
    [[(.32, -1), (-.44, .1), (.4, -.04), (-.3, 1)], curl(-.64, -.52, .16), curl(.64, .52, .16)],
    [curl(0, 0, .86, 50, 310), curl(.42, 0, .672, 78.6, 281.4), curl(.62, 0, .13), [(.62, -.5), (.62, -.3)], [(.62, .3), (.62, .5)]],
    [curl(0, 0, .36), curl(0, 0, .06)] + [[(math.cos(a) * .52, math.sin(a) * .52), (math.cos(a) * f, math.sin(a) * f)] for a, f in ((k * math.pi / 4, (.98, .78)[k % 2]) for k in range(8))],
    [[((.06 + .7 * k / 60) * math.cos(math.radians(810 * k / 60)), (.06 + .7 * k / 60) * math.sin(math.radians(810 * k / 60)) - .1) for k in range(61)] + [(.1, .88), (.36, .94)]],
    [[(0, 1), (0, -.95)], [(0, .1), (-.64, -.6)], [(0, .1), (.64, -.6)], [(0, .58), (-.44, .14)], [(0, .58), (.44, .14)], [(-.4, .98), (.4, .98)]],
    [[(-.62, -.88), (.62, -.88), (-.62, .88), (.62, .88), (-.62, -.88)], [(-.26, 0), (.26, 0)], curl(-.62, 0, .09), curl(.62, 0, .09)],
)
# Small letters, .8 wide and 1.4 high.
LETTERS = (
    [[(0, 0), (0, 1.4)], [(.8, 0), (0, .65), (.8, 1.4)]], [[(0, 1.4), (0, 0), (.8, 0), (.8, .65), (0, .65)], [(.35, .65), (.8, 1.4)]],
    [[(.4, 0), (.4, 1.4)], [(0, .35), (.8, .2)], [(0, 1.0), (.8, .85)]], [[(0, 0), (.8, .45), (0, .9), (.8, 1.4)]],
    [curl(.4, .4, .38), [(.4, .78), (.4, 1.4), (.75, 1.4)]], [[(0, 0), (.4, .7), (.8, 0)], [(.4, .7), (.4, 1.4)]],
    [[(0, .1), (0, 1.3), (.8, 1.3), (.8, .1)], [(.4, .35), (.4, .95)]], [[(0, 1.4), (.4, 0), (.8, 1.4)], [(.1, .95), (.9, .95)]],
    [[(.8, .05), (.1, .4), (.1, 1.0), (.8, 1.35)], [(.1, .7), (.65, .7)]], [[(0, 0), (.8, 0)], [(.4, 0), (.4, 1.0), (0, 1.4)]],
    [[(.4, 0), (.8, .7), (.4, 1.4), (0, .7), (.4, 0)], curl(.4, .7, .06)], [[(0, 0), (.8, 1.4)], [(.8, 0), (0, 1.4)]],
)


class Quill:
    """Draws lines on a picture of `w` x `h` pixels; places and widths are in pixels."""

    def __init__(self, w, h, scale=4):
        self.w, self.h, self.s = w, h, scale
        self.image = Image.new("L", (w * scale, h * scale), 0)
        self.d = ImageDraw.Draw(self.image)

    def line(self, points, wide, dark=255):
        points = [(x * self.s, y * self.s) for x, y in points]
        self.d.line(points, fill=dark, width=max(1, round(wide * self.s)), joint="curve")
        r = wide * self.s / 2
        for x, y in (points[0], points[-1]):  # round ends
            self.d.ellipse([x - r, y - r, x + r, y + r], fill=dark)

    def ring(self, x, y, r, wide, dark=255):
        x, y, a, b = x * self.s, y * self.s, (r + wide / 2) * self.s, wide * self.s
        self.d.ellipse([x - a, y - a, x + a, y + a], outline=dark, width=max(1, round(b)))

    def sign(self, strokes, x, y, size, wide, turn=0.0, dark=255):
        c, s = math.cos(math.radians(turn)), math.sin(math.radians(turn))
        for stroke in strokes:
            self.line([(x + (a * c - b * s) * size, y + (a * s + b * c) * size) for a, b in stroke], wide, dark)

    def rune(self, k, x, y, size, wide, turn=0.0, dark=255):
        self.sign(RUNES[k % len(RUNES)], x, y, size, wide, turn, dark)

    def letter(self, k, x, y, high, wide, turn=0.0, dark=255):
        """A letter around (x, y), `high` pixels high."""
        self.sign([[(a - .4, b - .7) for a, b in stroke] for stroke in LETTERS[k % len(LETTERS)]], x, y, high / 1.4, wide, turn, dark)

    def circle_of_letters(self, x, y, r, count, high, wide, seed=0, dark=255):
        for k in range(count):
            a = 360 * k / count
            self.letter((k * 5 + seed) % len(LETTERS), x + r * math.cos(math.radians(a)), y + r * math.sin(math.radians(a)), high, wide, a + 90, dark)

    def heat(self):
        return np.asarray(self.image.resize((self.w, self.h), Image.BOX)).astype(float) / 255


def glowing(lines, ramp, halo=2.2, strength=.5):
    """Lines of light with a glow around them."""
    return paint(np.maximum(lines, blur(lines, halo) * strength), ramp, 9)


def script(w, h, rows, seed):
    """Handwriting too small to read, sharp to the pixel: words with a few tall and a few hanging letters."""
    rng = np.random.default_rng(seed)
    mask = np.zeros((h, w))
    for y, x0, x1 in rows:
        x = x0
        while x < x1 - 2:
            long = min(int(rng.integers(3, 9)), x1 - x)
            mask[y, x:x + long] = np.where(rng.random(long) < .86, 1, .4)
            mask[y - 1, x:x + long] = np.where(rng.random(long) < .5, .9, 0)
            tall = x + int(rng.integers(0, long))
            mask[y - 2, tall] = .9
            if rng.random() < .4:
                mask[y + 1, x + int(rng.integers(0, long))] = .8
            x += long + 2
    return mask


# ---------------------------------------------------------------- paper

def parchment(w, h, seed, torn="", spine=""):
    """A sheet with uneven edges; the sides in `torn` (l, r, t, b) are ragged, the one in `spine` lies in shadow."""
    x, y = np.meshgrid(np.arange(w) + .5, np.arange(h) + .5)
    rough = {"l": noise((h, w), (18, 1), seed), "r": noise((h, w), (16, 1), seed + 1), "t": noise((h, w), (1, 15), seed + 2), "b": noise((h, w), (1, 17), seed + 3)}
    fine = fbm((h, w), (24, 20), seed + 4)
    cut = {side: (1 + 6.5 * rough[side] + 3 * fine if side in torn else .2 + 1.5 * rough[side]) for side in "lrtb"}
    inside = np.minimum.reduce([x - cut["l"], w - x - cut["r"], y - cut["t"], h - y - cut["b"]])
    if spine:
        inside = np.where((x if spine == "l" else w - x) < 4, np.minimum(y, h - y) - 1, inside)
    age = .4 * fbm((h, w), (5, 4), seed + 9) + .75 * soft(inside, 0, 11)
    light = bands(age, 6)[..., None]
    rgb = (np.array(SHADE) * (1 - light) + np.array(CREAM) * light) / 255
    if spine:
        near = (x if spine == "l" else w - x) / w
        rgb = rgb * (1 - .42 * bands(1 - soft(near, 0, .2), 5))[..., None]
    rgb = np.where((inside < 1.3)[..., None], np.array(EDGE) / 255, rgb)
    return np.concatenate([rgb, (inside > 0)[..., None].astype(float)], axis=-1)


def written(sheet, ink, light=None, ramp=RUNE):
    """Ink on a sheet, and a drawing that shines."""
    out = over(tone(ink, DARK, .92), sheet)
    if light is not None:
        out = over(over(paint(light, ramp, 9), paint(blur(light, 2.6) * .7, ramp, 8)), out)
    out[..., 3] *= sheet[..., 3]
    return out


def atrament_lewa():
    """The left page of the open book: text around a drawing."""
    q = Quill(64, 80)
    q.ring(31, 43, 15.5, 1.3)
    q.ring(31, 43, 11.6, .8)
    q.sign([[(0, -1), (.87, .5), (-.87, .5), (0, -1)]], 31, 43, 11.4, 1)
    q.circle_of_letters(31, 43, 13.5, 9, 3, .7)
    light = Quill(64, 80)
    light.rune(3, 31, 43.6, 5.6, 1.4)
    light.letter(4, 11, 11, 9, 1.6)
    rows = [(9, 19, 54), (14, 19, 56), (19, 8, 55), (24, 8, 44), (64, 8, 55), (69, 8, 56), (74, 8, 38)]
    return written(parchment(64, 80, 31, spine="r"), np.maximum(q.heat(), script(64, 80, rows, 5)), light.heat())


def atrament_prawa():
    """The right page: the rune from the cover, and what it does."""
    light = Quill(64, 80)
    light.rune(0, 33, 28, 18, 2.6)
    q = Quill(64, 80)
    q.line([(14, 51), (52, 51)], .9)
    rows = [(8, 11, 52), (57, 10, 56), (62, 10, 54), (67, 10, 56), (72, 10, 40)]
    return written(parchment(64, 80, 47, spine="l"), np.maximum(q.heat(), script(64, 80, rows, 8)), light.heat())


def atrament_kartka():
    """A page that was torn out: its left side is ragged."""
    light = Quill(64, 80)
    light.rune(1, 34, 40, 15, 2.6)
    rows = [(9, 14, 56), (14, 13, 54), (19, 13, 40), (62, 13, 56), (67, 13, 54), (72, 13, 44)]
    return written(parchment(64, 80, 12, torn="l"), script(64, 80, rows, 3), light.heat())


def karta(k):
    """One of the five spells: a page with a border and a big rune in its own colour."""
    ramp = colour(((74, 226, 255), (255, 196, 62), (255, 108, 176), (92, 236, 148), (176, 122, 255))[k])

    def draw():
        q = Quill(64, 80)
        for a, wide in ((5.5, 1.2), (8.5, .7)):
            q.line([(a, a), (64 - a, a), (64 - a, 80 - a), (a, 80 - a), (a, a)], wide)
        for x, y in ((12, 13), (52, 13), (12, 67), (52, 67)):
            q.ring(x, y, 1.6, 1)
        for j in range(5):
            q.letter(k * 3 + j * 2, 18 + 7 * j, 66, 6, .9)
        light = Quill(64, 80)
        light.rune(k, 32, 35, 19, 3.4)
        return written(parchment(64, 80, 60 + k), q.heat(), light.heat(), ramp)
    return draw


def colour(c):
    """A ramp of light from a deep shade of `c` over `c` to white."""
    deep, pale = [x * .55 for x in c], [x + (255 - x) * .6 for x in c]
    return ((0, *deep, 0), (.14, *deep, .5), (.42, *c, .95), (.7, *c, 1), (.88, *pale, 1), (1, 255, 255, 255, 1))


def atrament_skrawek():
    """A scrap of paper."""
    x, y = np.meshgrid(np.arange(32) + .5, np.arange(32) + .5)
    out = parchment(32, 32, 77, torn="lrtb")
    shape = (x - 4) * .5 + y > 9
    ink = script(32, 32, [(12, 8, 24), (17, 7, 25), (22, 8, 20)], 4)
    out = written(out, ink)
    out[..., 3] *= shape
    return out


def shaded(w, h, facets, extra=None):
    """Folded paper: polygons (points in -1..1) with a brightness each, and dark lines where they meet."""
    out = np.zeros((h, w, 4))
    lines = Quill(w, h)
    for points, light in facets:
        q = Quill(w, h)
        at = [((x + 1) / 2 * w, (y + 1) / 2 * h) for x, y in points]
        q.d.polygon([(x * q.s, y * q.s) for x, y in at], fill=255)
        rgb = (np.array(SHADE) * (1 - light) + np.array(CREAM) * light) * (.8 + .2 * light)
        out = over(tone(q.heat() > .5, rgb), out)
        lines.line(at + at[:1], .9)
    out = over(tone(lines.heat() * out[..., 3], EDGE, .8), out)
    if extra is not None:
        out = over(extra * out[..., 3:4], out)
    return out


def atrament_skrzydlo():
    """A wing of folded paper: hinged at the left, its front edge at the top."""
    ink = tone(script(64, 64, [(14, 6, 40), (20, 6, 46), (26, 8, 50), (32, 10, 44)], 6), DARK, .55)
    edge = Quill(64, 64)
    edge.line([(1, 12), (62, 30)], 1.8)
    light = glowing(edge.heat(), RUNE, 1.6, .5)
    folded = shaded(64, 64, [([(-1, -.72), (.98, -.1), (-.1, .06), (-1, -.05)], 1), ([(-1, -.05), (-.1, .06), (.62, .5), (-.4, .5)], .62), ([(-1, -.05), (-.4, .5), (-.86, .98), (-1, .8)], .28)], ink)
    return over(light, folded)


def atrament_ptak():
    """The body of the bird from the side, its beak at the right: neck, breast and a pointed tail."""
    eye = Quill(96, 64)
    eye.ring(80, 13, 1.6, 2.4)
    body = [([(-.96, -.72), (-.3, .12), (-.62, .3)], .5), ([(-.62, .3), (-.3, .12), (.34, .1), (.1, .74), (-.3, .5)], .92), ([(-.3, .5), (.1, .74), (.34, .1), (-.05, .3)], .55),
            ([(.34, .1), (.1, .3), (.56, -.72), (.7, -.62)], .8), ([(.52, -.84), (.98, -.52), (.6, -.44)], 1)]
    return over(glowing(eye.heat(), RUNE, 1.4, .6), shaded(96, 64, body))


def atrament_zgiecie():
    """The page half way to a bird: folded over once along the middle, both corners in."""
    ink = tone(script(64, 64, [(30, 18, 46), (36, 14, 50), (42, 12, 52), (48, 10, 54)], 9), DARK, .6)
    return shaded(64, 64, [([(0, -.96), (.94, .84), (0, .84)], .95), ([(0, -.96), (0, .84), (-.94, .84)], .55), ([(-.94, .84), (0, .3), (.94, .84)], .2)], ink)


# ---------------------------------------------------------------- ink

def atrament_smuga():
    """What a page leaves on its way: a stroke of ink, dry at the edges, with a line of light in it."""
    u, v = plane(32, 64)
    dry = noise((64, 32), (3, 14), 5) * .7 + noise((64, 32), (6, 22), 6) * .3
    body = soft(.78 - np.abs(u + .1 * np.sin(v * 3.1)) - .55 * dry, 0, .5)
    ink = paint(body, INK, 8)
    ink[..., 3] *= .9
    light = paint(np.maximum(soft(.12 - np.abs(u), 0, .07), .5 * soft(.05 - np.abs(np.abs(u) - .5), 0, .05) * (dry < .5)), RUNE, 8)
    return over(light, ink)


def atrament_plama(seed=4, spikes=15):
    """A splash of ink: arms and drops thrown out of a pool, wet and dark, lit at the rim."""
    n = 128
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    rng = np.random.default_rng(seed)
    edge = .26 + .07 * np.sin(a * 3 + 1) + .04 * np.sin(a * 7 + 2)
    drops = np.zeros((n, n))
    for k in range(spikes):
        at = 2 * math.pi * (k + rng.uniform(-.35, .35)) / spikes
        far, thin = rng.uniform(.38, .84), rng.uniform(.07, .13)
        off = np.abs((a - at + math.pi) % (2 * math.pi) - math.pi)
        edge = np.maximum(edge, np.where(off < thin * 3, far * np.exp(-(off / thin) ** 2 * .8), 0))
        for out, size in ((far + rng.uniform(.03, .07), rng.uniform(.035, .06)), (far + rng.uniform(.12, .2), rng.uniform(.018, .032))):
            if out + size < .97:
                drops = np.maximum(drops, soft(size - np.hypot(u - math.cos(at) * out, v - math.sin(at) * out), 0, .05))
    heat = np.maximum(soft(edge - r, 0, .13), drops)
    wet = soft(.05 - np.hypot((u + .1) * .6, v + .14), 0, .03) * .8 + soft(.02 - np.hypot(u + .02, v + .05), 0, .015)
    return over(tone(wet, (214, 190, 255), .8), paint(heat, INK, 8))


def atrament_plama2():
    return atrament_plama(21, 9)


def atrament_kropla():
    u, v = plane(32, 32)
    drop = soft(.34 - np.hypot(u, (v - .18)) * np.where(v < .18, 1 - .2 * v, 1), 0, .22)
    tip = soft(.3 * np.clip(v + .95, 0, 1) - np.abs(u), 0, .16) * (v < .2)
    return over(tone(soft(.09 - np.hypot(u + .12, v - .1), 0, .04), (226, 206, 255), .9), paint(np.maximum(drop, tip), INK, 7))


def atrament_kreska():
    """One stroke of the quill, from the bottom to the top: thick where it was set down, and light runs in it."""
    w, h = 32, 96
    u, v = plane(w, h)
    s = (1 - v) / 2  # 0 at the bottom
    rough = noise((h, w), (12, 1), 9) * .22
    wide = (.72 - .34 * s - rough) * soft(1.01 - s, 0, .07) * soft(s, -.015, .03)
    ink = paint(soft(wide - np.abs(u), 0, .3), INK, 8)
    return over(paint(soft(.2 * wide / .6 - np.abs(u), 0, .1), RUNE, 8), ink)


def atrament_fala():
    """A ring of ink that is thrown outwards."""
    n = 192
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(v, u) / (2 * math.pi)) % 1
    tongue = noise((n, n), (1, 1), 1) * 0
    for count, seed, much in ((13, 3, .6), (29, 4, .4)):
        table = np.random.default_rng(seed).random(count)
        at = a * count
        i = np.floor(at).astype(int)
        f = at - i
        f = f * f * (3 - 2 * f)
        tongue = tongue + much * (table[i % count] * (1 - f) + table[(i + 1) % count] * f)
    outer, inner = .8 + .16 * tongue, .72 - .1 * tongue
    band = np.minimum(soft(outer - r, 0, .1), soft(r - inner, 0, .16))
    light = soft(.014 - np.abs(r - (outer - .03)), 0, .012)
    return over(paint(light * .8, SPELL, 7), paint(band, INK, 8))


def atrament_dym():
    return puff(96, 5, MIST)


# ---------------------------------------------------------------- light

def atrament_blysk():
    return star(RUNE, 6, 7)


def atrament_ciecie():
    """A cut by a sheet of paper: as thin as a hair, with a rim of violet."""
    u, v = plane(128, 32)
    lens = np.clip(1 - u ** 2, 0, 1) ** 1.3
    core = soft(.2 * lens - np.abs(v), 0, .1)
    rim = soft(.72 * lens - np.abs(v), 0, .6) * .5
    return over(paint(core * (lens > 0), RUNE, 9), paint(rim, SPELL, 8))


def atrament_litery(seed=2):
    """Letters that have come loose."""
    n = 96
    rng = np.random.default_rng(seed)
    q, p = Quill(n, n), Quill(n, n)
    for k in range(9):
        a, r = 2 * math.pi * (k * .382 + .1), 8 + 34 * math.sqrt((k + .5) / 9)
        (p if k % 3 == 2 else q).letter(k * 7 + seed, 48 + r * math.cos(a), 48 + r * math.sin(a), rng.uniform(11, 17), 2.1, rng.uniform(-50, 50))
    return over(glowing(q.heat(), RUNE), glowing(p.heat(), SPELL))


def atrament_litery2():
    return atrament_litery(5)


def znak(k):
    """A rune of light on its own."""
    def draw():
        q = Quill(64, 64)
        q.rune(k, 32, 32, 25, 4.6)
        return glowing(q.heat(), RUNE, 3, .6)
    return draw


def atrament_trojkat():
    """The triangle on the floor: two lines with letters between them, a circle at every corner and the sun in the middle."""
    n = 224
    c = n / 2
    q, p = Quill(n, n), Quill(n, n)
    corner = [(c + math.cos(math.radians(a)) * 92, c + 10 + math.sin(math.radians(a)) * 92) for a in (-90, 30, 150)]
    inner = [(c + (x - c) * .62, c + 10 + (y - c - 10) * .62) for x, y in corner]
    q.line([*corner, corner[0], corner[1]], 4.4)
    q.line([*inner, inner[0], inner[1]], 2.2)
    for k in range(3):
        (x0, y0), (x1, y1) = corner[k], corner[(k + 1) % 3]
        turn = math.degrees(math.atan2(y1 - y0, x1 - x0))
        way = math.radians(turn + 90)  # inwards
        for j in range(8):
            t = .2 + .6 * j / 7
            p.letter(k * 3 + j * 5, x0 + (x1 - x0) * t + math.cos(way) * 9, y0 + (y1 - y0) * t + math.sin(way) * 9, 10, 2, turn)
    for k, (x, y) in enumerate(corner):
        q.ring(x, y, 16, 3)
        p.rune((0, 1, 2)[k], x, y, 10, 2.2)
    q.ring(c, c + 10, 30, 2.4)
    q.rune(3, c, c + 10, 22, 3.4)
    lines, letters = q.heat(), p.heat()
    for x, y in corner:  # the sides end at the circles
        u, v = np.meshgrid(np.arange(n) + .5, np.arange(n) + .5)
        lines = np.where(np.hypot(u - x, v - y) < 14, 0, lines)
    return over(glowing(letters, SPELL), glowing(lines, RUNE, 3))


def atrament_mur():
    """Light that rises from a drawn line, with letters in it. Its foot is at the bottom."""
    w, h = 128, 64
    u, v = plane(w, h)
    s = (1 - v) / 2
    streak = noise((h, w), (1, 26), 4)
    ends = soft(1 - np.abs(u), 0, .1)
    heat = np.clip((1 - s) ** 1.7 * (.45 + .4 * streak) + .75 * soft(.09 - s, 0, .08), 0, 1) * ends * soft(1 - s, 0, .4)
    q = Quill(w, h)
    for k in range(11):
        q.letter(k * 5 + 1, 9 + 11 * k, 46 - (k * 17) % 34, 9 - (k * 17) % 34 * .06, 1.7, (k * 37) % 30 - 15)
    return over(glowing(q.heat() * .95, RUNE, 1.6, .4), paint(heat, SPELL, 8))


def stamped(q, n):
    """The mark of the great stamp: two rings, the spell between them and the eye in the middle."""
    c = n / 2
    q.ring(c, c, c * .925, n * .028)
    q.ring(c, c, c * .8, n * .012)
    q.circle_of_letters(c, c, c * .68, 18, n * .068, n * .0135)
    q.ring(c, c, c * .55, n * .018)
    q.rune(0, c, c, c * .42, n * .026)


def atrament_odcisk():
    """The same mark in ink: pressed hard, but not everywhere alike."""
    n = 224
    q = Quill(n, n)
    stamped(q, n)
    worn = soft(fbm((n, n), (22, 22), 8), .28, .44)
    smear = soft(blur(q.heat(), 5) - .1, 0, .5) * .55
    return paint(np.maximum(q.heat() * (.45 + .55 * worn), smear * worn), INK, 8)


def atrament_odcisk_blask():
    n = 224
    q = Quill(n, n)
    stamped(q, n)
    u, v = grid(n)
    return over(glowing(q.heat(), RUNE, 4, .7), paint(.34 * soft(.93 - np.hypot(u, v), 0, .6), SPELL, 6))


def atrament_krag():
    """The circle that is written on the floor: a ring of letters around a star with seven points, a rune in each."""
    n = 224
    c = n / 2
    q, p = Quill(n, n), Quill(n, n)
    q.ring(c, c, c * .95, 3.4)
    q.ring(c, c, c * .77, 1.8)
    p.circle_of_letters(c, c, c * .86, 26, 13, 2.4)
    point = lambda k, r: (c + math.cos(2 * math.pi * k / 7 - math.pi / 2) * c * r, c + math.sin(2 * math.pi * k / 7 - math.pi / 2) * c * r)
    q.line([point(2 * k, .76) for k in range(9)], 2.4)
    q.ring(c, c, c * .3, 2.6)
    for k in range(7):
        p.rune(k, *point(k + .5, .62), 9, 2)
    return over(glowing(p.heat(), SPELL), glowing(q.heat(), RUNE, 3))


def pieczec(k):
    """One of the seven seals: a rune in a ring with marks."""
    def draw():
        n = 96
        c = n / 2
        q, p = Quill(n, n), Quill(n, n)
        q.ring(c, c, c * .9, 3)
        q.ring(c, c, c * .74, 1.6)
        for j in range(12):
            a = math.radians(30 * j)
            q.line([(c + math.cos(a) * c * .76, c + math.sin(a) * c * .76), (c + math.cos(a) * c * .88, c + math.sin(a) * c * .88)], 1.8)
        p.rune(k, c, c, c * .54, 4.4)
        u, v = grid(n)
        ground = paint(.42 * soft(.9 - np.hypot(u, v), 0, .5), SPELL, 6)
        return over(glowing(p.heat(), RUNE, 2.6, .6), over(glowing(q.heat(), SPELL), ground))
    return draw


def atrament_kolumna():
    """A seal on its way down: a column of light, brightest at its foot, and the letters it is made of."""
    w, h = 64, 128
    u, v = plane(w, h)
    s = (1 - v) / 2
    streak = noise((h, w), (2, 12), 6)
    side = np.clip(1 - np.abs(u) / .92, 0, 1)
    heat = (side ** .7 * (.2 + .34 * streak) + .5 * soft(.12 - np.abs(np.abs(u) - .8), 0, .08)) * (1 - s) ** .8 + soft(.06 - s, 0, .05) * side
    q = Quill(w, h)
    for k in range(12):
        q.letter(k * 5 + 2, 14 + (k * 23) % 37, 118 - 9.6 * k, 11, 2, (k * 41) % 40 - 20, 255 - 14 * k)
    return over(glowing(q.heat(), RUNE, 1.8, .45), paint(np.clip(heat, 0, 1), SPELL, 8))


def links(q, along, high, k):
    """A link of the chain, then a letter that holds the next one."""
    x, y, turn = along(k)
    if k % 2 == 0:
        c, s = math.cos(math.radians(turn)), math.sin(math.radians(turn))
        oval = [(math.cos(a) * high * .34, math.sin(a) * high * .62) for a in (2 * math.pi * j / 24 for j in range(26))]
        q.line([(x + a * c - b * s, y + a * s + b * c) for a, b in oval], high * .19)
    else:
        q.letter(k * 5, x, y, high * 1.05, high * .17, turn)


def atrament_lancuch():
    """A chain of letters, from the bottom to the top; it repeats."""
    w, h, step = 32, 128, 16
    ring, text = Quill(w, h), Quill(w, h)
    for k in range(-1, 10):
        links(text if k % 2 else ring, lambda j: (16, h - step * (j + .5), 0), 15, k)
    dark = blur(np.maximum(ring.heat(), text.heat()), 1.2) * 1.6
    return over(glowing(text.heat(), RUNE, 1.6, .4), over(glowing(ring.heat(), SPELL, 1.6, .3), tone(np.clip(dark, 0, 1), DARK, .8)))


def atrament_petla():
    """The same chain closed around something."""
    n, count = 160, 24
    ring, text = Quill(n, n), Quill(n, n)
    way = lambda j: (80 + 66 * math.cos(2 * math.pi * j / count), 80 + 66 * math.sin(2 * math.pi * j / count), 360 * j / count)
    for k in range(count):
        links(text if k % 2 else ring, way, 17, k)
    dark = blur(np.maximum(ring.heat(), text.heat()), 1.2) * 1.6
    return over(glowing(text.heat(), RUNE, 1.6, .4), over(glowing(ring.heat(), SPELL, 1.6, .3), tone(np.clip(dark, 0, 1), DARK, .8)))


# ---------------------------------------------------------------- things with a body

(VIOLET, COVER, DEEP, LIGHT_GOLD, GOLD, BRONZE, SHEET, PAGE, OLD, CYAN, WHITE, BLACK, STRAP, WOOD, RIBBON, GLOW) = range(16)


def atrament_barwy():
    """Swatches: the cover in three shades, gold in three, paper in three, cyan and white light, ink, strap, wood, the ribbon, violet light."""
    return swatches(((160, 112, 224), (106, 58, 168), (52, 26, 96), (255, 226, 140), (226, 170, 62), (140, 92, 30), (252, 245, 226), (232, 219, 184), (184, 164, 122),
                     (106, 240, 255), (236, 255, 255), (34, 16, 72), (160, 98, 42), (92, 54, 26), (216, 58, 122), (184, 144, 255)), .07, 6, glow=(9, 10, 15))


def shell(side, wide=11.4, low=-7.0, high=8.0, open_=0.0, reader=-1):
    """Half of the open book, from its spine at x = 8 to the `side` (1 right, -1 left): cover, pages and gold corners. The
    reader is at -z. `open_` bends it towards the reader, in degrees."""
    turn = ("y", side * open_) if open_ else None
    x = lambda a, b: (8 + side * a, 8 + side * b) if side > 0 else (8 + side * b, 8 + side * a)

    def part(a, b, y0, y1, z0, z1, patch, **k):
        x0, x1 = x(a, b)
        return box((x0, y0, z0), (x1, y1, z1), patch, turn=turn, origin=(8, 0, 9), **k)
    parts = [part(.4, wide, low, high, 8.6, 9.6, COVER), part(.4, wide - .8, low + .8, high - .8, 6.5, 8.6, PAGE), part(.3, wide - 1.2, low + 1.1, high - 1.1, 6.2, 6.5, SHEET),
             part(wide - 1.3, wide - .75, low + .85, high - .85, 6.7, 8.4, OLD), part(3, wide - 3, low + 3, high - 3, 9.6, 9.8, DEEP)]
    for y0, y1 in ((low - .25, low + 2.4), (high - 2.4, high + .25)):
        parts.append(part(wide - 2.4, wide + .25, y0, y1, 8.35, 9.9, GOLD))
        parts.append(part(wide - 1.2, wide - .3, (y0 + y1) / 2 - .45, (y0 + y1) / 2 + .45, 9.9, 10.15, LIGHT_GOLD))
    return parts, x, turn


def leaf(texture, side, wide, low, high, z, turn):
    """The written side of a page, towards the reader."""
    x0, x1 = (8 + .3, 8 + wide - 1.2) if side > 0 else (8 - wide + 1.2, 8 - .3)
    sheet = {"from": [round(x0, 3), low + 1.1, z], "to": [round(x1, 3), high - 1.1, z], "shade": False, "light_emission": 15, "faces": {
        "north": {"uv": [0, 0, 16, 16], "texture": "#" + texture, "tintindex": 0}}}
    if turn:
        sheet["rotation"] = {"axis": turn[0], "angle": turn[1], "origin": [8, 0, 9]}
    return sheet


def open_book(bend=20.0, flying=0):
    """The book in the hand, open towards its reader. `flying` pages stand up from the middle, on their way over."""
    parts = []
    for side, page in ((1, "l"), (-1, "p")):  # the reader looks along +z, so x runs to the left
        half, _, turn = shell(side, open_=bend)
        parts += half + [leaf(page, side, 11.4, -7, 8, 6.15, turn)]
    parts += [box((7, -7, 8.7), (9, 8, 10.2), DEEP)] + [box((6.8, y, 8.6), (9.2, y + .8, 10.45), GOLD) for y in (-5.4, .1, 5.6)]
    parts += [box((7.7, -9.6, 6.6), (8.5, -5.6, 6.8), RIBBON)]
    for k in range(flying):
        for side, angle in ((1, 52 + 16 * k), (-1, 60 + 16 * k)):
            sheet = leaf("l" if side > 0 else "p", side, 10.6, -6.8, 7.8, 8.2, ("y", 0))
            sheet["faces"]["south"] = {"uv": [16, 0, 0, 16], "texture": sheet["faces"]["north"]["texture"], "tintindex": 0}
            sheet["rotation"] = {"axis": "y", "angle": side * min(angle, 85), "origin": [8, 0, 9]}
            parts.append(sheet)
    return parts


def octagon(y0, y1, r, patch, glow=False):
    """A round slab around the vertical axis, out of four boxes."""
    half = r * .4142
    return [box((8 - (r if k % 2 == 0 else half), y0 + .012 * k, 8 - (half if k % 2 == 0 else r)), (8 + (r if k % 2 == 0 else half), y1 + .012 * k, 8 + (half if k % 2 == 0 else r)), patch,
                turn=("y", 45) if k > 1 else None, glow=glow) for k in range(4)]


def stamp():
    """The great stamp: as wide as a block at its foot, its foot on the ground (y = 8)."""
    parts = octagon(8, 8.5, 8.1, CYAN, True) + octagon(8.5, 9.6, 7.6, BLACK) + octagon(9.6, 11, 8, GOLD) + octagon(11, 13.4, 6.8, COVER) + octagon(13.4, 14.2, 7.1, LIGHT_GOLD)
    parts += octagon(14.2, 15.4, 5, DEEP) + octagon(15.4, 18.6, 2.6, VIOLET) + octagon(18.6, 19.5, 3.6, GOLD) + octagon(19.5, 24.5, 2.3, COVER) + octagon(24.5, 25.3, 3, LIGHT_GOLD)
    parts += octagon(25.3, 28.4, 3.7, VIOLET) + octagon(28.4, 29.3, 2.4, GOLD) + [box((7.2, 29.3, 7.2), (8.8, 30.9, 8.8), CYAN, glow=True, turn=("y", 45))]
    for x, z, w, d in ((8, .95, 1.5, .4), (8, 15.05, 1.5, .4), (.95, 8, .4, 1.5), (15.05, 8, .4, 1.5)):
        parts.append(box((x - w / 2, 11.5, z - d / 2), (x + w / 2, 13, z + d / 2), CYAN, glow=True))
    # What it prints, for those who stand below it.
    parts += [box((8 - 7.2, 7.96, 8 - 2.98), (8 + 7.2, 8.1, 8 + 2.98), BLACK, turn=("y", a)) for a in (0, 45, -45)] + [box((8 - 2.98, 7.96, 8 - 7.2), (8 + 2.98, 8.1, 8 + 7.2), BLACK)]
    mark = sheet_of("m", "y", .4, 15.6, .4, 15.6, at=7.9)
    mark["faces"].pop("up")
    return parts + [mark]


OPEN = 10  # degrees each half of the giant book is turned towards the reader


def cover(side):
    """Half of the giant book: the cover and its block of pages, hinged on the model's vertical axis, the reader at +z. The
    pages themselves are pictures of their own (`atrament_strona_*`), so that they stay bright. 16 pixels are the height of
    a page."""
    x = lambda a, b: (8 + a, 8 + b) if side > 0 else (8 - b, 8 - a)
    part = lambda a, b, y0, y1, z0, z1, patch: box((x(a, b)[0], y0, 16 - z1), (x(a, b)[1], y1, 16 - z0), patch)
    parts = [part(0, 14, -.9, 16.9, 9.2, 10.1, COVER), part(.1, 12.9, -.1, 16.1, 8.1, 9.2, PAGE), part(12.6, 13.05, 0, 16, 8.25, 9.1, OLD), part(0, 1, -.9, 16.9, 9.3, 10.6, DEEP),
             part(2.5, 11.5, 2, 14, 10.1, 10.35, DEEP), part(5.6, 8.4, 6.6, 9.4, 10.35, 10.6, GOLD), part(6.2, 7.8, 7.2, 8.8, 10.6, 10.8, CYAN)]
    for y0, y1 in ((-1.2, 2), (14, 17.2)):
        parts += [part(11.4, 14.3, y0, y1, 8.9, 10.4, GOLD), part(12.6, 13.6, (y0 + y1) / 2 - .5, (y0 + y1) / 2 + .5, 8.65, 10.6, LIGHT_GOLD)]
    return parts


def bent(texture):
    """A loose page, curled like a sheet that flies: three strips, one after another."""
    parts = []
    for k, angle in enumerate((-24, 0, 24)):
        z0, z1 = 5.33 * k, 5.33 * (k + 1) + .02
        lift = 0 if k == 1 else .02
        sheet = sheet_of(texture, "y", 1.6, 14.4, z0, z1, at=8 + lift, uv=(0, 5.333 * k, 16, 5.333 * (k + 1)), turn=("x", angle), origin=(8, 8, 5.33 if k == 0 else 10.67))
        if angle == 0:
            sheet.pop("rotation")
        parts.append(sheet)
    return parts


def models():
    made = {name: ({"t": name}, flat("t")) for name in ("atrament_trojkat", "atrament_odcisk", "atrament_odcisk_blask", "atrament_krag", "atrament_fala", "atrament_petla")}
    made.update({f"atrament_pieczec_{k + 1}": ({"t": f"atrament_pieczec_{k + 1}"}, flat("t")) for k in range(7)})
    for name in ("atrament_plama", "atrament_plama2", "atrament_kropla", "atrament_blysk", "atrament_litery", "atrament_litery2", "atrament_znak_1", "atrament_znak_2", "atrament_znak_4"):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    made["atrament_trojkat_s"] = ({"t": "atrament_trojkat"}, shining("t"), UPRIGHT)
    made["atrament_plama_p"] = ({"t": "atrament_plama"}, flat("t"))
    for k in range(5):
        made[f"atrament_karta_{k + 1}"] = ({"t": f"atrament_karta_{k + 1}"}, standing("t", 1.6, 14.4, 0, 16, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["atrament_dym"] = ({"t": "atrament_dym"}, facing("t"))
    # Nearly flat: whoever throws the page looks along this line, and would see a wide cross instead of a stroke.
    made["atrament_smuga"] = ({"t": "atrament_smuga"}, [sheet_of("t", "y", 1.6, 14.4, 0, 16, turn=("z", a)) for a in (14, -14)])
    made["atrament_lancuch"] = ({"t": "atrament_lancuch"}, crossed("t", .25))
    made["atrament_kreska"] = ({"t": "atrament_kreska"}, [sheet_of("t", "y", 5.4, 10.6, 0, 16)])
    made["atrament_ciecie"] = ({"t": "atrament_ciecie"}, standing("t", 0, 16, 6, 10, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["atrament_mur"] = ({"t": "atrament_mur"}, standing("t", 0, 16, 8, 16, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["atrament_kolumna"] = ({"t": "atrament_kolumna"}, standing("t", 4, 12, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    # Paper.
    made["atrament_kartka"] = ({"t": "atrament_kartka"}, bent("t"))
    made["atrament_kartka_plasko"] = ({"t": "atrament_kartka"}, [sheet_of("t", "y", 1.6, 14.4, 0, 16)])
    made["atrament_kartka_stoi"] = ({"t": "atrament_kartka"}, standing("t", 1.6, 14.4, 0, 16, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["atrament_skrawek"] = ({"t": "atrament_skrawek"}, flat("t"))
    made["atrament_zgiecie"] = ({"t": "atrament_zgiecie"}, shining("t"), UPRIGHT)
    made["atrament_ptak"] = ({"t": "atrament_ptak"}, *alongside("t", 1.2, .8))
    for side, name in ((1, "p"), (-1, "l")):
        made["atrament_skrzydlo_" + name] = ({"t": "atrament_skrzydlo"}, gliding("t", side, 14, 2, 16), GLIDING)
    # The book.
    book = {"s": "atrament_barwy", "l": "atrament_lewa", "p": "atrament_prawa"}
    sprite = legendy_weapons.finish("grimor", legendy_weapons.grimor())
    held = {"fixed": {"translation": [round(-c, 3) + 0.0 for c in legendy_weapons.handle_end(sprite)]}}
    made["reka_grimor_otwarta"] = (book, open_book(), held)
    made["reka_grimor_kartkuje"] = (book, open_book(14, 2), held)
    made["atrament_stempel"] = ({"s": "atrament_barwy", "m": "atrament_odcisk_blask"}, stamp())
    # Its halves stand open a little towards the reader; `z` is the left one while the book is closed.
    for side, name, page, turn in ((1, "p", "atrament_prawa", -OPEN), (-1, "l", "atrament_lewa", OPEN), (-1, "z", "atrament_lewa", 180 - OPEN)):
        made["atrament_okladka_" + name] = ({"s": "atrament_barwy"}, cover(side), {"fixed": {"rotation": [0, turn, 0]}})
        x0, x1 = (8, 20.8) if side > 0 else (-4.8, 8)
        made["atrament_strona_" + name] = ({"t": page}, standing("t", x0, x1, 0, 16, (0, 0, 16, 16), (16, 16, 0, 0)), {"fixed": {"rotation": [0, turn, 0], **UPRIGHT["fixed"]}})
    return made


PICTURES = {
    "atrament_lewa": (atrament_lewa, 1, 1), "atrament_prawa": (atrament_prawa, 1, 1), "atrament_kartka": (atrament_kartka, 1, 1),
    **{f"atrament_karta_{k + 1}": (karta(k), 1, 1) for k in range(5)},
    "atrament_skrawek": (atrament_skrawek, 1, 1), "atrament_skrzydlo": (atrament_skrzydlo, 1, 1), "atrament_ptak": (atrament_ptak, 1, 1), "atrament_zgiecie": (atrament_zgiecie, 1, 1),
    "atrament_smuga": (atrament_smuga, 1, 1), "atrament_plama": (atrament_plama, 1, 1), "atrament_plama2": (atrament_plama2, 1, 1), "atrament_kropla": (atrament_kropla, 1, 1),
    "atrament_kreska": (atrament_kreska, 1, 1), "atrament_fala": (atrament_fala, 1, 1), "atrament_dym": (atrament_dym, 1, 1),
    "atrament_blysk": (atrament_blysk, 1, 1), "atrament_ciecie": (atrament_ciecie, 1, 1), "atrament_litery": (atrament_litery, 1, 1), "atrament_litery2": (atrament_litery2, 1, 1),
    "atrament_znak_1": (znak(0), 1, 1), "atrament_znak_2": (znak(1), 1, 1), "atrament_znak_4": (znak(3), 1, 1),
    "atrament_trojkat": (atrament_trojkat, 1, 1), "atrament_mur": (atrament_mur, 1, 1), "atrament_odcisk": (atrament_odcisk, 1, 1), "atrament_odcisk_blask": (atrament_odcisk_blask, 1, 1),
    "atrament_krag": (atrament_krag, 1, 1), **{f"atrament_pieczec_{k + 1}": (pieczec(k), 1, 1) for k in range(7)},
    "atrament_kolumna": (atrament_kolumna, 1, 1), "atrament_lancuch": (atrament_lancuch, 1, 1), "atrament_petla": (atrament_petla, 1, 1), "atrament_barwy": (atrament_barwy, 1, 1),
}
