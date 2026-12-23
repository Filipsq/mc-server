"""Shapes of the five pairs out of Polish legends (175 to 179) in the rainbow egg. See `legendy_companion_attacks.py`.

What one could touch is sculpted the way the companions themselves are (`v2/sculpt.py`), much of it out of their own
models (`v2/pairs.py`): the mountain that flies is the one Waligora carries, the thing on the enemy's head is Licho.
Light, fire and paper are drawn.
"""

import functools
import math
import os
import pathlib
import random
import tempfile

import numpy as np
from PIL import Image

from legendy_attack_kit import (TURN, UPRIGHT, blur, cracks, crossed, drawn, fbm, flame, flat, grid, halo, noise, over, paint, plane, puff, shining, soft,
                                standing, star, swath, swept, tone)
from legendy_companion_attacks_geoda import beamed
from v2 import pairs
from v2.sculpt import Sculpt, along
from v2.ultimate import disc, flames, heap

WHITE, BLACK = (255, 255, 255), (24, 22, 30)


# ---------------------------------------------------------------- things with a body

def colours(b, design):
    """An empty model with the materials of a companion."""
    design(b)
    b.boxes.clear()
    return b.on("body")


def mountain(b):
    """What Waligora carries, forest, snow, clouds and all."""
    pairs.brothers(b)
    b.keep("1:load", "1:cloud")
    return "foot"


def oak(b):
    """What Wyrwidab carries, put upright."""
    pairs.brothers(b)
    b.keep("2:load")
    middle = lambda mat: np.mean([x.c for x in b.boxes if x.mat == mat], axis=0)
    root, top = middle("earth"), middle("oak")
    r = along(top - root).T
    b.turned(r, np.array([0, 38, 0]) - r @ top)
    return "foot"


def acorn(b):
    colours(b, pairs.brothers)
    b.ball("acorn", (0, 3.2, 0), (2.5, 3.6, 2.5), n=5, power=2.3, round=3)
    b.spike("acorn", (0, .2, 0), (0, -1.4, 0), 1, n=1)
    b.ball("bark", (0, 5.9, 0), (3.1, 1.7, 3.1), n=3, power=2.4, round=3)
    b.spike("bark", (0, 7, 0), (.9, 9.4, .3), 1, n=2, tip=.7)


def hand(b):
    """A fist of the keeper of the forest: an arm of birch that ends in claws of root, pointing up."""
    pairs.leshy(b)
    b.keep("arm2.L")
    r = along(np.array([15.4, 7.6, 7.2]) - (15.8, 17.6, 1.4)).T
    b.turned(r)
    return "foot"


def licho(b):
    pairs.leshy(b)
    b.keep("2:licho", "2:pupil")
    return "foot"


def birch(b):
    colours(b, pairs.leshy)
    rng = np.random.default_rng(4)
    b.tube("birch", [(0, 0, 0), (.9, 9, .2), (-.5, 19, .6), (.5, 30, 0)], [2.1, 1.7, 1.4, .9], n=11, round=2)
    for a, y, long in ((40, 13, 7), (170, 17, 6.4), (290, 15, 6.6), (100, 22, 5.4), (230, 23, 5)):
        d = np.array([np.sin(np.radians(a)), .8, np.cos(np.radians(a))])
        b.tube("birch", [(0, y, .3), tuple(np.array([0, y, .3]) + d * long)], [.8, .45], n=3, round=1)
    for k in range(6):
        a = np.radians(60 * k + 12)
        b.spike("root", (np.sin(a), 1.4, np.cos(a)), (4.6 * np.sin(a), -.6, 4.6 * np.cos(a)), 1.6, n=2, bend=(0, .7, 0), tip=.4, t=(.3, .9))
    for k, (x, y, z, q) in enumerate(((0, 33, 0, 5.4), (-5, 27, 2, 4.8), (5.4, 27.4, 1, 4.6), (0, 25, -5, 4.6), (1.4, 24.4, 5.4, 4.4), (-2.6, 37.4, -.6, 3.6))):
        b.ball("leaf", (x, y, z), (q, q * .9, q), n=4, power=2.3, round=3, turn=(0, 23 * k, 0), t=(.06 + .05 * k, .5 + .05 * k))
    for k in range(18):
        a, y = rng.uniform(0, 2 * np.pi), rng.uniform(21, 38)
        r = 8.6 - abs(y - 28) * .42
        x, z = r * np.sin(a), r * np.cos(a)
        b.spike("leaf", (x, y, z), (x * 1.12, y - rng.uniform(2.6, 5), z * 1.12), 2, 1.2, n=2, tip=.5, t=(rng.uniform(0, .5), rng.uniform(.5, 1)))
    return "foot"


def toadstools(b):
    colours(b, pairs.leshy)
    pairs.toadstool(b, (0, 0, 0), 1.6)
    pairs.toadstool(b, (4.4, 0, 1.6), 1, (0, 0, -10))
    pairs.toadstool(b, (-3.6, 0, 2.6), .8, (6, 0, 12))
    return "foot"


def moon(b):
    """The moon Twardowski rides on."""
    pairs.rooster(b)
    b.keep("2:moon")


def seal(b):
    """Red wax with a moon and a star pressed into it."""
    b.mat("wax", "skin", "ff6a5e", "d9263a", "a01232", where=lambda p, t: np.hypot(p[:, 0], p[:, 2]) / 17, base=.6, contrast=.7)
    b.mat("deep", "skin", "a01232", "7c0c2a", base=.55, contrast=.6)
    b.mat("high", "skin", "ffa08a", "ff5a55", base=.68, contrast=.4)
    rng = np.random.default_rng(3)
    lying = lambda mat, r, y, high, n: [b.box(mat, (0, y, 0), (2 * r, high - .02 * k, 2 * r * np.tan(np.pi / 2 / n) * 1.02), (0, 180 * k / n, 0)) for k in range(n)]
    lying("wax", 14, 1.4, 2.8, 8)
    for k in range(18):
        a = 2 * np.pi * (k + rng.uniform(-.3, .3)) / 18
        far, q = 14 + rng.uniform(-.4, 1.6), rng.uniform(2.4, 4.4)
        b.box("wax", (far * np.sin(a), 1.2, far * np.cos(a)), (q * 1.3, 2.2, q), (0, np.degrees(a) + rng.uniform(-20, 20), 0))
    for k in range(24):
        a = 2 * np.pi * k / 24
        b.box("high", (11.6 * np.sin(a), 3, 11.6 * np.cos(a)), (3.2, 1.6, 1.5), (0, np.degrees(a), 0))
    lying("deep", 10, 2.7, .5, 8)
    for k in range(13):
        a = np.radians(28 + 304 * k / 12)
        w = 1 + 3.4 * np.sin(np.pi * (k + .5) / 13)
        b.box("high", (-.6 + 6 * np.sin(a), 3.3, 6 * np.cos(a)), (2.4, 1.4, w), (0, np.degrees(a), 0))
    for k in range(5):
        a = np.radians(72 * k)
        b.spike("high", (3.4, 3.3, 0), (3.4 + 3.2 * np.sin(a), 3.2, 3.2 * np.cos(a)), 1.7, 1.2, n=2, tip=.3, facing=(0, 1, 0))
    return "foot"


def sheep(b):
    """The sheep the cobbler Skuba stuffed with sulphur: seams, yellow lumps that smoke and a burning fuse."""
    colours(b, pairs.den)
    b.mat("fleece", "fur", "ffffff", "f6f0ff", "e2d8f4", where=lambda p, t: 1 - p[:, 1] / 15, base=.8, contrast=.9, glow=8)
    b.mat("face", "skin", "5a4c68", "3a2f4a", base=.55, contrast=.6)
    b.mat("sulphur", "stone", "fff48a", "e6cf2a", base=.66, glow=11)
    b.mat("thread", "flat", "c8324a", base=.55)
    b.mat("rope", "wood", "d9b27a", base=.6)
    rng = np.random.default_rng(9)
    b.ball("fleece", (0, 9.4, -.6), (6.2, 5.6, 7.4), n=6, power=2.6, round=3)
    for k in range(34):
        u, a = rng.uniform(-.75, .98), rng.uniform(0, 2 * np.pi)
        d = np.array([np.cos(a) * np.sqrt(1 - u * u), u, np.sin(a) * np.sqrt(1 - u * u)])
        if d[2] > .72:
            continue
        q = rng.uniform(2.6, 3.8)
        b.box("fleece", np.array([0, 9.4, -.6]) + d * (6, 5.4, 7.2), (q, q, q), tuple(rng.uniform(-40, 40, 3)))
    for x, y, z, q in ((5.6, 11, 1.4, 2.4), (-5.8, 9.4, -3, 2.7), (2.4, 14.4, -4.6, 2.5), (5.6, 7.4, -5, 2.2), (-3.4, 13.8, 2.2, 2.2)):
        b.box("sulphur", (x, y, z), (q, q, q), (30, 24 * q, 40))
        b.box("sulphur", (x * 1.06, y + 1, z), (q * .6,) * 3, (10, 60, 20))
    # The seam where he sewed it up.
    for k in range(6):
        z = 3.6 - k * 1.9
        b.box("thread", (6.4 - abs(k - 2.4) * .3, 9.6, z), (.7, 2.6, .5), (16 * (-1) ** k, 0, 0))
        b.box("thread", (-6.4 + abs(k - 2.4) * .3, 9.6, z), (.7, 2.6, .5), (16 * (-1) ** k, 0, 0))
    with b.frame((0, 11.4, 7), (8, 0, 0)):
        b.ball("face", (0, 0, 1.4), (3, 3.3, 3.4), n=5, power=2.7, round=3)
        b.ball("face", (0, -1.4, 3.8), (2.3, 1.8, 2.2), n=3, power=2.8)
        b.ball("fleece", (0, 3.4, .2), (3.2, 1.9, 2.8), n=3, power=2.4)
        b.decal("p.p", dict(p="ff9aa8"), (0, -1.1, 6.1), (1.4, .6))
        b.decal("m...m .mmm.", dict(m="ffb0b8"), (0, -2.4, 6.05), (2.2, .8))

        def side():
            b.decal(".www. wwwww wwkkw wwkkw .www.", dict(w="ffffff", k="15101f"), (1.65, .9, 4.65), (2.6, 2.6), (0, 6, 0), glow=13)
            b.spike("face", (2.6, 1.4, .4), (6.2, .2, -.4), 1.9, 1.1, n=2, tip=.6)
        b.both(side)

    def legs():
        for z in (3.6, -4.8):
            b.box("face", (3, 2.6, z), (2.1, 5.2, 2.1))
            b.box("ink", (3, .6, z + .2), (2.4, 1.3, 2.7))
    b.both(legs)
    b.ball("fleece", (0, 10.4, -8.4), (1.7, 1.7, 1.7), n=2)
    b.tube("rope", [(0, 14.4, -1.4), (.6, 17.4, -2.4), (2.4, 19, -2)], [.6, .5], n=5, round=1)
    for d in ((0, 2.6, 0), (2, 1.2, .6), (-1.6, 1.4, 1), (.6, 1, -2)):
        b.spike("fire", (2.6, 19.2, -2), tuple(np.array([2.6, 19.2, -2]) + d), 1.6, n=2, tip=.3, t=(0, .8))
    return "foot"


def jaws(up):
    """Half of a den that bites: a bowl of rock with teeth of stone around it, or the lid to it."""
    def draw(b):
        colours(b, pairs.den)
        b.mat("rock", "stone", "ffffff", "f2e4e4", "b9a2cc", "6f5a9a", where=lambda p, t: (8 - p[:, 1] if up else p[:, 1] + 2) / 12, base=.64, contrast=.36)
        b.mat("tooth", "stone", "ffffff", "fff6e6", base=1, contrast=.3, glow=9)
        s = 1 if up else -1
        pairs.dome(b, "rock", (0, 0, 0), (20, 17), 8, 4, 2.4, up, 3, 1)
        pairs.rocks(b, "lip", (0, 0, 0), (18.2, 15.4), 19, 4.8, (0, 360), 5, .95)
        b.ball("throat", (0, .8 * s, 0), (16.6, 1.4, 14), n=1, power=4, round=3)
        for k in range(12):
            a, long, w = np.radians(30 * k + 15 * (not up)), (14, 8.4, 11.4)[k % 3], (6.6, 4.8, 5.8)[k % 3]
            d = np.array([np.sin(a), 0, np.cos(a)])
            b.spike("tooth", d * (17.4, 0, 14.6), d * (15.6, 0, 13) + (0, s * long, 0), w, w * .8, n=4, tip=.12, facing=tuple(d))
        for x, z, y in ((-15, 9, 2), (15.6, 6, 2), (-13, -10, 2), (9, -13, 2)) if up else ((0, 0, 7), (-11, 6, 3.6), (11, 5, 3.6), (4, -10, 4)):
            heap(b, "moss", (x, y, z), (4.6, 1.5, 4.2) if up else (6, 1.7, 5.4), 3, 7, int(x) + 20)
    return draw


def dragon(part):
    """The head of the dragon of Wawel looking straight up, seen from its side: the snout with the crown, or the jaw."""
    def draw(b):
        pairs.den(b)
        hinge = np.array(b.bones["2:jaw"].at)
        b.keep(part)
        b.turned(np.array([[0, -1., 0], [0, 0, 1], [-1, 0, 0]]))
        return np.array([-hinge[1], hinge[2], -hinge[0]])
    return draw


def bone(b):
    b.mat("bone", "stone", "fffaf0", "e4d2c4", base=.7, contrast=.4)
    b.tube("bone", [(0, -4, 0), (0, 4, 0)], [.9, .8, .9], n=4)
    for y in (-4.6, 4.6):
        for x in (-1, 1):
            b.box("bone", (x, y, 0), (1.9, 1.9, 1.7), (0, 0, 20 * x))



# name -> (what it is, the side of its picture, the form of the companion it is taken from, how many units make a block)
SCULPTED = {
    "pary_gora": (mountain, 96, 1, 24), "pary_gora_wielka": (mountain, 128, 2, 24),
    "pary_dab": (oak, 96, 1, 40), "pary_dab_zloty": (oak, 128, 2, 40),
    "pary_zoladz": (acorn, 32, 2, 11),
    "pary_dlon": (hand, 64, 1, 18), "pary_licho": (licho, 80, 1, 20), "pary_licho_krol": (licho, 96, 2, 20),
    "pary_brzoza": (birch, 80, 1, 40), "pary_muchomory": (toadstools, 32, 1, 12),
    "pary_ksiezyc": (moon, 80, 1, 26), "pary_pieczec": (seal, 80, 1, 32),
    "pary_owca": (sheep, 80, 1, 20), "pary_szczeki_d": (jaws(True), 80, 1, 40), "pary_szczeki_g": (jaws(False), 80, 1, 40),
    "pary_leb_g": (dragon("2:head"), 64, 2, 20), "pary_leb_d": (dragon("2:jaw"), 32, 2, 20), "pary_kosc": (bone, 16, 1, 11),
}


@functools.cache
def sculpted(name):
    """The picture and the boxes of a sculpted shape. Its front looks ahead (-z); what stands has its foot in the middle of
    the model, everything else its own middle or the point its maker names."""
    make, side, form, units = SCULPTED[name]
    b = Sculpt(form, side)
    at = make(b)
    b.turned((0, 180, 0))
    with tempfile.TemporaryDirectory() as folder:
        elements, _, _ = b.finish(name, pathlib.Path(folder), 16 / units)
        with Image.open(os.path.join(folder, name + ".png")) as image:
            picture = np.asarray(image.convert("RGBA")).astype(float) / 255
    if isinstance(at, str):
        low = min(b.place(x.c + x.r @ (x.h * (i, j, k)))[1] for x in b.boxes for i in (-1, 1) for j in (-1, 1) for k in (-1, 1))
        move = np.array([0, 8 - low, 0])
    else:
        move = np.zeros(3) if at is None else 8 - b.place(np.asarray(at, float) * (-1, 1, -1))
    for e in elements:
        turn = e.get("rotation", {})
        for key, of in (("from", e), ("to", e), ("origin", turn)):
            if key in of:
                of[key] = [round(float(v + m), 4) for v, m in zip(of[key], move)]
        for f in e["faces"].values():
            f["tintindex"] = 0
        if "light_emission" in e:                       # teeth, eyes and fire stay as bright from the side as from above
            e["shade"] = False
    return picture, elements


# ---------------------------------------------------------------- brushes of this file

def ramp(*stops):
    """The colours heat runs through, for `paint`: (heat, (red, green, blue, how solid 0..255)), ..."""
    return tuple((at, *colour[:3], colour[3] / 255) for at, colour in stops)


def turned(parts, degrees, x=0.0, y=0.0):
    """Parts of a drawing turned to the right around a point."""
    c, s = math.cos(math.radians(degrees)), math.sin(math.radians(degrees))
    at = lambda p, q: (x + (p - x) * c - (q - y) * s, y + (p - x) * s + (q - y) * c)
    out = []
    for colour, shape, *how in parts:
        if isinstance(shape[0], (int, float)):
            px, py, rx, ry = shape[:4]
            shape = (*at(px, py), rx, ry, (shape[4] if len(shape) > 4 else 0) + degrees)
        else:
            shape = [at(*q) for q in shape]
        out.append((colour, shape, *how))
    return out


def day_and_night(day, night, u, soft_edge=.04):
    """One picture whose left half comes from the one and whose right half comes from the other."""
    k = soft(u, -soft_edge, soft_edge)[..., None]
    return day * (1 - k) + night * k


SUNLIGHT = ramp((0, (255, 150, 30, 0)), (.18, (255, 140, 36, 150)), (.42, (255, 180, 50, 230)), (.68, (255, 222, 110, 255)), (1, (255, 253, 232, 255)))
MOONLIGHT = ramp((0, (60, 70, 220, 0)), (.18, (70, 86, 232, 150)), (.42, (110, 150, 255, 230)), (.68, (190, 214, 255, 255)), (1, (250, 252, 255, 255)))


# ---------------------------------------------------------------- 175 Lady Midday and Lady Midnight

RIPE, STRAW, STALK, GRAIN = (255, 200, 70), (226, 156, 48), (196, 150, 62), (255, 236, 160)
POPPY, BLUET = (244, 66, 54), (92, 120, 255)
NIGHT, DEEP, MIST, PALE = (40, 40, 130), (20, 18, 72), (120, 150, 255), (222, 232, 255)


def ear(x0, x, y, long=.34, wide=.085):
    """An ear of wheat on its stalk, bent over at the top."""
    way = [(x0, .99), (x0 + (x - x0) * .3, .4 + y * .3), (x, y)]
    side = 1 if x >= x0 else -1
    tip = (x + side * .1, y - long)
    dx, dy = tip[0] - x, tip[1] - y
    parts = [(STALK, way, (.05, .035)), *((GRAIN, [(x + dx * k, y + dy * k), (x + dx * (k + .5) + side * .1 * (1 if j else -.2), y + dy * (k + .62))], (.018, .01))
                                          for k in (.45, .8) for j in (0, 1))]
    for k in range(5):
        for s in (-1, 1):
            f = (k + .3 * (s > 0)) / 5
            parts.append((RIPE if (k + s) % 2 else STRAW, (x + dx * f + s * wide * .55 * (1 - .5 * f), y + dy * f, wide * .62, wide * .95, s * 24 + side * 14)))
    return parts + [(GRAIN, (tip[0], tip[1], wide * .5, wide * .9, side * 16))]


def pary_zboze():
    """Ripe wheat with a poppy and a cornflower in it."""
    ears = [(-.62, -.86, .02), (.6, .84, -.06), (-.34, -.5, -.3), (.36, .52, -.36), (-.1, -.2, -.5), (.14, .2, -.58), (-.02, .02, -.16)]
    leaves = [((150, 170, 66), [(x, .99), (x + d * .3, .5), (x + d, .34 + abs(d) * .3)], (.09, .02)) for x, d in ((-.4, -.44), (.42, .46), (0, .28), (-.1, -.3))]
    bloom = lambda x, y, c, r: [((90, 140, 60), [(x * .7, .99), (x, y)], .035), *((c, (x + r * .8 * math.cos(a), y + r * .8 * math.sin(a), r * .8, r * .66)) for a in (0, 1.57, 3.14, 4.71)),
                                (BLACK if c == POPPY else PALE, (x, y, r * .5, r * .5))]
    return drawn(64, leaves + [q for e in ears for q in ear(*e)] + bloom(-.62, .5, POPPY, .13) + bloom(.66, .56, BLUET, .11) + bloom(.2, .7, POPPY, .1))


def pary_klos():
    """A single ear, for what flies off when the sickle strikes."""
    return drawn(48, turned(ear(-.05, 0, .15, .85, .2), 40))


def _sickle(outer, inner, start, end, thick=1.0, n=26):
    """A blade between two arcs around the middle: angles in degrees from the top to the right."""
    a = [math.radians(start + (end - start) * k / n) for k in range(n + 1)]
    out = [(outer * math.sin(q), -outer * math.cos(q)) for q in a]
    into = []
    for k, q in enumerate(a):
        deep = outer - (outer - inner) * thick * math.sin(math.pi * min(k / n, 1)) ** .8 if 0 < k < n else outer
        into.append((deep * math.sin(q), -deep * math.cos(q)))
    return out + into[::-1]


def pary_sierp_slonca():
    """The sickle of Lady Midday: sunlight on a wooden handle."""
    blade = _sickle(.84, .44, -62, 176)
    parts = [((255, 170, 40), blade), ((255, 224, 110), _sickle(.84, .6, -56, 168)), ((255, 253, 226), _sickle(.84, .74, -48, 156)),
             ((168, 104, 60), [(-.66, -.36), (-.86, .52)], (.15, .19)), ((255, 203, 69), [(-.67, -.36), (-.7, -.2)], .2), ((255, 74, 61), (-.86, .6, .07, .07)),
             ((112, 66, 40), [(-.79, .1), (-.72, .12)], .05), ((112, 66, 40), [(-.82, .28), (-.75, .3)], .05)]
    rays = np.zeros((96, 96))
    u, v = grid(96)
    r, a = np.hypot(u, v), np.degrees(np.arctan2(u, -v))
    rays = np.where((a > -50) & (r > .84), np.clip(1 - (r - .84) / .14, 0, 1) * (np.sin(np.radians(a * 11)) > .1), 0) * .8
    return halo(over(drawn(96, parts, glow=((255, 224, 110), (255, 253, 226), (255, 170, 40)), line=.5), paint(rays, SUNLIGHT, 5)), (255, 170, 50), 5, .7)


def pary_sierp_ksiezyca():
    """The thin new moon Lady Midnight throws, stars in its wake."""
    parts = [((96, 120, 240), _sickle(.88, .34, -20, 200)), ((170, 196, 255), _sickle(.88, .52, -14, 194)), ((240, 246, 255), _sickle(.88, .72, -6, 186)),
             ((120, 146, 246), (.56, -.1, .06, .05)), ((120, 146, 246), (.5, .3, .045, .04)), ((130, 156, 250), (.42, -.42, .04, .035))]
    for x, y, r in ((-.42, -.5, .12), (-.66, .02, .09), (-.4, .52, .1), (-.16, -.02, .07)):
        parts += [((255, 255, 255), [(x, y - r), (x + r * .24, y - r * .24), (x + r, y), (x + r * .24, y + r * .24), (x, y + r), (x - r * .24, y + r * .24), (x - r, y), (x - r * .24, y - r * .24)])]
    return halo(drawn(96, parts, glow=((240, 246, 255), (170, 196, 255), (255, 255, 255), (96, 120, 240)), line=.45), (90, 110, 255), 5, .75)


def pary_tarcza():
    """The sky on the ground: day on its left half, night on its right one."""
    n = 128
    u, v = grid(n)
    r, a = np.hypot(u, v), np.degrees(np.arctan2(v, u))
    rays = .5 + .5 * np.cos(np.radians(a * 12))
    wavy = .5 + .5 * np.cos(np.radians(a * 12) + 7 * r)
    day = np.where(r < .3, 1, np.where(r < .76, .42 + .34 * (wavy > .5) - .16 * r, 0))
    day = np.maximum(day, np.where((r > .3) & (r < .35), .3, 0))
    day = np.maximum(day, np.where((r > .76) & (r < .82), 1, 0))
    day = np.maximum(day, np.where((r >= .82) & (r < .82 + .16 * rays), .66, 0))
    rng = np.random.default_rng(12)
    night = np.where(r < .76, .26 + .1 * fbm((n, n), (6, 6), 5), 0)
    disc_ = np.hypot(u - .02, v) < .3
    bite = np.hypot(u - .2, v + .06) < .25
    night = np.where(disc_, np.where(bite, .34, .92 - .1 * (fbm((n, n), (12, 12), 8) > .55)), night)
    for _ in range(26):
        angle, away, size = rng.uniform(-80, 80), rng.uniform(.38, .72), rng.choice((.018, .026, .04))
        x, y = away * math.cos(math.radians(angle)), away * math.sin(math.radians(angle))
        night = np.maximum(night, np.where(np.abs(u - x) + np.abs(v - y) < size, 1, 0))
        night = np.maximum(night, np.where((np.abs(u - x) * 4 + np.abs(v - y) < size * 2) | (np.abs(u - x) + np.abs(v - y) * 4 < size * 2), .8, 0))
    night = np.maximum(night, np.where((r > .76) & (r < .82), .9, 0))
    beads = np.hypot(((a + 7.5) % 15 - 7.5) / 57.3 * .89, r - .89) < .045
    night = np.maximum(night, np.where(beads, .72, 0))
    whole = day_and_night(paint(day, ramp((0, (255, 150, 30, 0)), (.2, (240, 110, 34, 170)), (.45, (255, 158, 44, 215)), (.7, (255, 206, 84, 240)), (1, (255, 250, 214, 255))), 9),
                          paint(night, ramp((0, (20, 18, 72, 0)), (.2, (26, 24, 96, 200)), (.42, (54, 56, 170, 220)), (.7, (140, 166, 255, 240)), (1, (244, 248, 255, 255))), 9),
                          u + .035 * np.sin(v * 14) + .02 * np.sin(v * 31))
    seam = np.clip(1 - np.abs(u + .035 * np.sin(v * 14) + .02 * np.sin(v * 31)) / .03, 0, 1) * (r < .8)
    return over(tone(seam, WHITE), whole)


def pary_slonce():
    """The sun in the sky over the enemies."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    reach = .62 + .3 * np.clip(np.cos(a * 8 + 2.2 * r), 0, 1) ** 1.4 + .1 * np.clip(np.cos(a * 8 + math.pi + 2.2 * r), 0, 1)
    heat = np.where(r < .5, 1 - .3 * soft(r, .3, .5), np.where(r < reach, .72 - .5 * soft(r, .5, reach), 0))
    heat = np.where((r > .47) & (r < .52), .5, heat)
    return over(paint(heat, SUNLIGHT, 9), tone(np.clip(blur((r < .6).astype(float), 9) * .7, 0, 1), (255, 150, 40), .7))


def pary_now():
    """The dark side of the moon that slides over the sun, its edge in silver light."""
    n = 96
    u, v = grid(n)
    r = np.hypot(u, v)
    grain = fbm((n, n), (7, 7), 31)
    spots = np.zeros((n, n))
    for x, y, q in ((-.3, -.2, .2), (.26, .3, .16), (.1, -.42, .12), (-.2, .4, .13), (.46, -.12, .1)):
        d = np.hypot(u - x, v - y) / q
        spots = np.maximum(spots, np.where(d < 1, .5, np.where((d < 1.25) & (v - y < 0), .95, 0)))
    rgb = np.stack([22 + 26 * grain + 12 * spots, 18 + 24 * grain + 14 * spots, 58 + 52 * grain + 30 * spots], -1) / 255
    body = np.concatenate([np.round(rgb * 24) / 24, (r < .9)[..., None].astype(float)], -1)
    rim = np.where((r > .84) & (r < .95), .55 + .45 * np.clip(-(u * .5 + v * .86) / np.maximum(r, .1), -1, 1), 0)
    return halo(over(paint(rim, MOONLIGHT, 6), body), (80, 90, 255), 3, .5)


def pary_korona():
    """The eclipse: a black sun, gold light on the side of the day and silver on that of the night."""
    n = 128
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    threads = np.array([noise((1, 512), (1, c), 40 + c)[0] for c in (18, 41, 90)])
    at = ((a / TURN) % 1 * 512).astype(int) % 512
    wild = threads[0][at] * .5 + threads[1][at] * .32 + threads[2][at] * .18
    reach = .44 + .5 * np.clip(wild * 1.5 - .22, .1, 1)
    heat = np.where(r < reach, np.clip(1 - (r - .4) / (reach - .4), 0, 1) ** .8 * (.78 + .22 * threads[2][at]), 0)
    heat = np.maximum(heat, np.where((r > .38) & (r < .45), 1, 0))
    light = day_and_night(paint(heat, SUNLIGHT, 9), paint(heat, MOONLIGHT, 9), u, .22)
    diamond = np.maximum(np.clip(1 - np.hypot(u - .3, v + .3) / .1, 0, 1), np.clip(1 - (np.abs(u - .3) * 5 + np.abs(v + .3)) / .3, 0, 1))
    diamond = np.maximum(diamond, np.clip(1 - (np.abs(u - .3) + np.abs(v + .3) * 5) / .3, 0, 1))
    core = np.concatenate([np.broadcast_to(np.array((10, 6, 28)) / 255, (n, n, 3)), (r < .4)[..., None].astype(float)], -1)
    return over(tone(np.clip(diamond * 1.6, 0, 1), WHITE), over(core, light))


def pary_promien(phase=0.0):
    """What falls out of the eclipse: a shaft that is black inside, gold on its left edge and silver on its right one."""
    w, h = 48, 96
    u, v = plane(w, h)
    wide = .62 + .1 * v + .06 * np.sin(v * 9 + phase * TURN)
    d = np.abs(u) / wide
    streaks = noise((h, w), (3, 9), 5, phase)
    edge = np.where(d < 1, np.clip(1 - np.abs(d - .74) / .26, 0, 1) * (.7 + .45 * streaks), 0)
    light = day_and_night(paint(edge, SUNLIGHT, 8), paint(edge, MOONLIGHT, 8), u, .1)
    dark = tone(np.where(d < .72, .8 + .2 * streaks, 0), (14, 8, 36), .92)
    whole = over(light, dark)
    whole[..., 3] *= soft(v, -1, -.8)
    return whole


def pary_blysk():
    """The flash of a blow of both sisters."""
    u, _ = grid(64)
    return day_and_night(star(SUNLIGHT, 5, 7, 64), star(MOONLIGHT, 5, 7, 64), u, .06)


# ---------------------------------------------------------------- 176 Waligora and Wyrwidab

BARK, LEAF, SUMMER, AMBER = (122, 80, 48), (62, 150, 62), (168, 224, 84), (255, 176, 74)


def pary_zamach():
    """The way of an oak that sweeps from left to right: wind full of leaves, seen from above."""
    n = 128
    u, v, r, behind = swept(n, 118)
    fade = np.clip(1 - behind, 0, 1)
    lanes = .55 + .45 * noise((1, 256), (1, 22), 9)[0][np.clip((r * 255).astype(int), 0, 255)]
    heat = np.where((behind < 1) & (r > .3) & (r < .98), fade ** .8 * lanes * soft(r, .3, .52) * soft(.99 - r, 0, .06), 0)
    wind = paint(heat, ramp((0, (120, 200, 90, 0)), (.2, (110, 190, 84, 70)), (.5, (170, 226, 110, 150)), (.8, (232, 250, 178, 215)), (1, (255, 255, 236, 245))), 8)
    rng = random.Random(4)
    leaves = []
    for k in range(26):
        t = rng.random() ** 1.3
        a, away, q = -math.radians(6 + 98 * t), rng.uniform(.5, .92), rng.uniform(.05, .085) * (1.15 - .5 * t)
        x, y = away * math.sin(a), -away * math.cos(a)
        colour = rng.choice((LEAF, SUMMER, (110, 190, 70), AMBER))
        leaves += turned([(colour, (0, -q * .7, q * .62, q * .6)), (colour, (0, q * .2, q * .82, q * .7)), (colour, (0, q, q * .5, q * .55)), (BARK, [(0, -q), (0, q * 2)], .02)],
                         rng.uniform(0, 360), 0, 0)
        for i in range(len(leaves) - 4, len(leaves)):
            colour_, shape, *how = leaves[i]
            leaves[i] = (colour_, (shape[0] + x, shape[1] + y, *shape[2:]) if isinstance(shape[0], (int, float)) else [(p + x, q_ + y) for p, q_ in shape], *how)
    return over(drawn(n, leaves, line=.4), wind)


# ---------------------------------------------------------------- 177 Leszy and Licho

SOOT, EMBER, YOLK, CREAM = (42, 34, 60), (255, 122, 40), (255, 197, 46), (255, 246, 214)


def pary_oko():
    """The evil eye, open on the ground between eyelids of thorn: who stands in it has no luck any more."""
    n = 128
    u, v = grid(n)
    lid = np.clip(1 - np.abs(u / .95) ** 2.1, 0, 1) * .62
    inside = np.abs(v) < lid
    r = np.hypot(u, v)
    a = np.arctan2(v, u)
    veins = (noise((1, 512), (1, 46), 7)[0][(((a / TURN) % 1) * 511).astype(int)] > .74) & (r > .56 + .1 * np.sin(a * 5))
    eye = np.zeros((n, n, 4))
    eye[inside] = (*(np.array(CREAM) / 255), 1)
    eye[inside & veins] = (.98, .62, .4, 1)
    eye[inside & (lid - np.abs(v) < .07)] = (.86, .7, .62, 1)
    spokes = noise((1, 512), (1, 64), 11)[0][(((a / TURN) % 1) * 511).astype(int)]
    iris = np.where(r < .5, .35 + .5 * soft(r, .5, .16) + .2 * (spokes - .5), 0)
    eye = over(np.where(inside[..., None], paint(iris, ramp((0, (200, 60, 20, 0)), (.2, (206, 66, 24, 255)), (.5, (*EMBER, 255)), (.8, (*YOLK, 255)), (1, (255, 240, 150, 255))), 8), 0), eye)
    slit = np.abs(u) < .135 * np.sqrt(np.clip(1 - (v / .46) ** 2, 0, 1))
    eye = over(tone((slit & inside).astype(float), (22, 12, 34)), eye)
    eye = over(tone(((np.hypot(u + .2, v + .24) < .075) & inside).astype(float), WHITE), eye)
    rim, thorns = [], []
    for s in (-1, 1):
        line = [(x, s * (.03 + .62 * (1 - min(1, abs(x / .95)) ** 2.1))) for x in np.linspace(-.93, .93, 19)]
        rim.append((SOOT, line, .1))
        rim.append(((92, 72, 128), [(x, y - .02) for x, y in line], .025))
        for k in range(1, 18):
            x, y = line[k]
            long = .3 if k % 2 else .19
            dx = x * .42
            tip = (x + dx * long * 1.8, y + s * long)
            thorns.append((SOOT, [(x - .05, y), tip, (x + .05, y)]))
    lids = drawn(n, thorns + rim, line=.3)
    glow = tone(np.clip(blur(lids[..., 3], 7) * 1.3, 0, 1), (255, 140, 40), .55)
    return over(lids, over(eye, glow))


def pary_chmurka():
    """Bad luck: a little black cloud that follows an enemy and has the eye of Licho."""
    lumps = [(-.5, .02, .34, .3), (-.16, -.24, .4, .36), (.28, -.2, .38, .34), (.58, .06, .3, .26), (.05, .12, .6, .26)]
    parts = [((58, 48, 84), (x, y + .05, rx, ry)) for x, y, rx, ry in lumps] + [((86, 74, 122), (x - .02, y - .06, rx * .86, ry * .72)) for x, y, rx, ry in lumps[:4]]
    parts += [((255, 154, 46), (.04, -.08, .25, .23)), (CREAM, (.04, -.08, .19, .175)), ((255, 197, 46), (.04, -.07, .1, .13)), ((22, 14, 34), (.04, -.07, .045, .1)),
              ((58, 48, 84), [(-.24, -.3), (.3, -.24), (.28, -.14), (.04, -.18), (-.22, -.2)])]
    for x, y in ((-.5, .5), (-.12, .6), (.36, .52), (.62, .66), (-.32, .82), (.16, .86)):
        parts += [((120, 170, 255), [(x, y - .1), (x + .05, y + .03), (x, y + .08), (x - .05, y + .03)], "soft")]
    return drawn(64, parts, glow=(CREAM, (255, 154, 46), (255, 197, 46)))


# ---------------------------------------------------------------- 178 Pan Twardowski and the rooster

RED, PINK, GOLDEN, GREEN, BLUE, CREAMY = (230, 40, 62), (255, 108, 150), (255, 206, 60), (46, 164, 86), (48, 108, 226), (255, 246, 226)
VIOLET = (132, 66, 208)


def pary_piorko():
    """A feather out of coloured paper."""
    return drawn(48, turned([(BLACK, [(0, -.95), (.3, -.5), (.32, .1), (.12, .5), (-.12, .5), (-.32, .1), (-.3, -.5)], "soft"),
                             (RED, [(0, -.86), (.23, -.48), (.24, .06), (.08, .42), (-.08, .42), (-.24, .06), (-.23, -.48)], "soft"),
                             (GOLDEN, [(0, -.72), (.15, -.44), (.15, .02), (0, .3), (-.15, .02), (-.15, -.44)], "soft"),
                             (GREEN, (0, -.36, .09, .16)), (CREAMY, [(0, -.6), (0, .94)], (.03, .07)),
                             *((BLACK, [(s * .3, y), (s * .1, y - .07), (s * .3, y - .13)]) for s in (-1, 1) for y in (-.2, .1))], 28))


def pary_rozeta():
    """A round paper cut from the Mazovian plain: eight times the same flower around a sun."""
    n = 128
    parts = [(BLACK, (0, 0, .985, .985)), (CREAMY, (0, 0, .945, .945))]
    for k in range(32):
        parts += turned([(BLACK, (0, -.93, .085, .07)), (RED if k % 2 else GOLDEN, (0, -.93, .055, .042))], 11.25 * k)
    parts += [(GREEN, (0, 0, .83, .83)), (BLACK, (0, 0, .79, .79))]
    for k in range(8):
        petal = [(GOLDEN, [(0, -.77), (.2, -.62), (.2, -.36), (0, -.2), (-.2, -.36), (-.2, -.62)], "soft"), (RED, [(0, -.71), (.15, -.58), (.15, -.38), (0, -.26), (-.15, -.38), (-.15, -.58)], "soft"),
                 (PINK, [(0, -.64), (.09, -.55), (.09, -.42), (0, -.34), (-.09, -.42), (-.09, -.55)], "soft"), (CREAMY, (0, -.49, .035, .06))]
        parts += turned(petal, 45 * k)
    for k in range(8):
        between = [(GREEN, [(0, -.3), (.1, -.52), (.14, -.7), (0, -.62), (-.14, -.7), (-.1, -.52)], "soft"), (BLUE, (0, -.68, .075, .07)), (CREAMY, (0, -.68, .032, .03)),
                   (GOLDEN, [(0, -.4), (0, -.56)], .025)]
        parts += turned(between, 45 * k + 22.5)
    parts += [(BLACK, (0, 0, .27, .27)), (GOLDEN, (0, 0, .235, .235))]
    for k in range(8):
        parts += turned([(RED, [(0, -.22), (.06, -.1), (-.06, -.1)])], 45 * k)
    parts += [(RED, (0, 0, .11, .11)), (CREAMY, (0, 0, .055, .055))]
    return drawn(n, parts, light=.12, line=.4)


def pary_promien_lustra():
    """Moonlight out of a magic mirror; the picture repeats along the beam."""
    n = 64
    u, v = grid(n)
    d = np.abs(u)
    wave = .05 * np.sin(v * math.pi * 2)
    core = np.where(d < .2, 1, 0) + np.where((d >= .2) & (d < .5 + wave), .7 - .8 * (d - .2), 0)
    rails = np.clip(1 - np.abs(d - .72 - wave) / .07, 0, 1) * .8
    heat = np.maximum(core, rails)
    for x, y, q in ((-.42, -.5, .15), (.46, .1, .17), (-.5, .62, .13), (.34, -.84, .1)):
        heat = np.maximum(heat, np.where((np.abs(u - x) * 3.4 + np.abs(v - y) < q) | (np.abs(u - x) + np.abs(v - y) * 3.4 < q), 1, 0))
    return paint(heat, ramp((0, (150, 90, 230, 0)), (.25, (170, 110, 240, 140)), (.5, (255, 214, 120, 215)), (.75, (255, 244, 190, 245)), (1, (255, 255, 250, 255))), 8)


def pary_cyrograf():
    """The pact Twardowski signed: a long scroll full of writing, his name at the bottom and a red seal on ribbons."""
    paper, old, dark, ink = (250, 232, 188), (232, 206, 150), (170, 128, 84), (92, 60, 70)
    parts = [(paper, [(-.72, -1.14), (.72, -1.14), (.7, -.4), (.74, .3), (.7, 1.1), (-.7, 1.1), (-.74, .3), (-.7, -.4)]), (old, [(-.72, -1.14), (-.6, -1.14), (-.6, 1.1), (-.7, 1.1), (-.74, .3), (-.7, -.4)]),
             (old, [(.6, -1.14), (.72, -1.14), (.7, -.4), (.74, .3), (.7, 1.1), (.6, 1.1)])]
    # The text begins with a painted moon.
    parts += [(RED, (-.36, -.77, .17, .17)), (paper, (-.29, -.8, .14, .14)), (GOLDEN, (-.25, -.78, .05, .05))]
    rng = random.Random(6)
    for row in range(9):
        y = -.92 + row * .145
        x = -.1 if row < 3 else -.5
        while x < .5:
            long = min(rng.uniform(.08, .22), .54 - x)
            parts.append((ink, [(x, y), (x + long * .35, y - .03), (x + long * .65, y + .025), (x + long, y)], .032))
            x += long + .06
    parts += [((176, 30, 60), [(-.46, .56), (-.38, .42), (-.34, .6), (-.24, .46), (-.16, .58), (-.06, .5), (.04, .6), (.12, .54)], (.045, .025)), ((176, 30, 60), [(-.48, .7), (.14, .66)], .025)]
    parts += [(RED, [(.3, .62), (.2, 1.05), (.32, .98), (.38, 1.08), (.42, .66)]), (RED, [(.4, .62), (.5, 1.06), (.56, .96), (.66, 1.02), (.5, .6)]),
              ((150, 16, 44), (.4, .56, .23, .215)), (RED, (.4, .55, .185, .17)), ((255, 130, 120), (.38, .54, .1, .1)), (RED, (.43, .52, .085, .09))]
    for y in (-1.17, 1.14):
        parts += [(dark, (0, y, .84, .1)), (paper, (0, y - .015, .8, .075)), (old, (0, y + .03, .78, .035)), (dark, (-.84, y, .06, .1)), (dark, (.84, y, .06, .1)), (GOLDEN, (-.9, y, .05, .06)), (GOLDEN, (.9, y, .05, .06))]
    return drawn(96, parts, h=128, light=.14)


def pary_swit():
    """The sun comes up behind the rooster: a half of a paper cut, rays in the colours of a skirt from Lowicz."""
    w, h = 128, 64
    u, v = plane(w, h)
    x, y = u * 2, 1 - v
    r, a = np.hypot(x, y) / 2, np.degrees(np.arctan2(y, x))
    stripe = np.floor(a / 9).astype(int)
    tones = np.array([RED, GOLDEN, PINK, (255, 150, 50), GREEN, GOLDEN, BLUE, (255, 150, 50)]) / 255
    out = np.zeros((h, w, 4))
    edge = .9 + .06 * np.abs(np.sin(np.radians(a * 10)))
    out[..., :3], out[..., 3] = tones[stripe % len(tones)], (r < edge) & (r > .3)
    near = np.abs((a / 9) % 1 - .5) > .5 - .5 / np.maximum(r * 9, 1)
    out[(r < edge) & (r > .3) & near, :3] = np.array(CREAMY) / 255
    out[(r < edge) & (r > edge - .035), :3] = np.array(CREAMY) / 255
    out[np.abs(r - .62) < .02, :3] = np.array(CREAMY) / 255
    out[(r < .3), :] = (*(np.array(GOLDEN) / 255), 1)
    out[(r < .3) & (r > .26), :3] = np.array(CREAMY) / 255
    out[(r < .2), :3] = np.array((255, 236, 150)) / 255
    dim = .84 + .16 * soft(r, .9, .35)
    out[..., :3] *= dim[..., None]
    return halo(out, (255, 190, 70), 3, .6)


def pary_kogut():
    """The rooster as a giant of layered paper, seen from its side while it crows at the sky."""
    b = BLACK
    parts = []
    # The tail: one feather of every colour, each with a dark sheet of paper under it.
    fan = [(GREEN, 14, .98), (BLUE, 32, 1.02), (GOLDEN, 50, 1.0), (RED, 67, .94), (VIOLET, 84, .84), (PINK, 100, .7)]
    for colour, turn, long in fan:
        feather = lambda c, w, q: (c, [(-.1, .14), (-.1 - w * .8, .14 - long * .4), (-.1 - w, .14 - long * .72), (-.1, .14 - long * q), (-.1 + w, .14 - long * .72), (-.1 + w * .8, .14 - long * .4)], "soft")
        eye = (-.1, .14 - long * .76)
        parts += turned([feather(b, .165, 1.03), feather(colour, .13, .98), (CREAMY, (*eye, .068, .09)), (b, (*eye, .036, .055)), (CREAMY, [(-.1, 0), (-.1, .14 - long * .58)], (.012, .02))], -turn, -.1, .14)
    # Legs, body and neck.
    for x in (.0, .2):
        parts += [(b, [(x, .55), (x + .03, .88)], .085), (GOLDEN, [(x, .55), (x + .03, .88)], .05), (GOLDEN, [(x - .09, .93), (x + .03, .87), (x + .17, .93)], .05), (GOLDEN, [(x + .03, .87), (x + .06, .94)], .05)]
    body = lambda k: [(-.38 * k, .1), (-.24 * k, .46 * k), (.12, .64 * k), (.42 * k, .42 * k), (.52 * k, .02), (.55 * k, -.36), (.5, -.62 * k), (.3 * k, -.6 * k), (.2, -.26), (.02, .0)]
    parts += [(b, body(1.05), "soft"), (RED, body(.97), "soft")]
    # A collar of long feathers, in three sheets.
    for colour, y, k in ((GOLDEN, .1, 1), (GREEN, -.04, .84), (CREAMY, -.17, .7)):
        parts += [(b, [(.2, -.44), (.56, -.4), (.36 + .28 * k, y), *((.36 + .28 * k - .56 * k * i / 6, y + (.08 if i % 2 else 0)) for i in range(1, 6)), (.36 - .28 * k, y)]),
                  (colour, [(.23, -.44), (.54, -.4), (.36 + .24 * k, y - .03), *((.36 + .24 * k - .48 * k * i / 6, y - .03 + (.07 if i % 2 else 0)) for i in range(1, 6)), (.36 - .24 * k, y - .03)])]
    # The wing is a flower.
    parts += [(b, [(-.3, .06), (-.1, -.1), (.22, .04), (.26, .24), (.02, .44), (-.24, .34)], "soft"), (BLUE, [(-.26, .07), (-.09, -.05), (.18, .06), (.21, .23), (.01, .39), (-.2, .31)], "soft")]
    for k in range(6):
        parts += turned([(GOLDEN if k % 2 else CREAMY, (0, .06, .05, .07))], 60 * k + 10, 0, .17)
    parts += [(RED, (0, .17, .05, .05))]
    # Head, thrown back: comb, open beak, wattle, eye.
    comb = [(.28, -.66), (.24, -.9), (.36, -.8), (.42, -.99), (.5, -.82), (.62, -.94), (.62, -.72)]
    parts += [(b, [(x * 1.02 - .01, y * 1.02 - .01) for x, y in comb] + [(.5, -.6)]), (RED, comb + [(.5, -.62)]),
              (b, [(.6, -.7), (.93, -.8), (.7, -.6)]), (GOLDEN, [(.6, -.69), (.89, -.77), (.68, -.61)]), (b, [(.6, -.58), (.88, -.52), (.62, -.48)]), (GOLDEN, [(.6, -.57), (.83, -.52), (.62, -.5)]),
              (b, (.46, -.6, .185, .17)), (RED, (.46, -.6, .15, .14)), (PINK, [(.52, -.46), (.62, -.46), (.6, -.28), (.52, -.26)], "soft"),
              (CREAMY, (.5, -.63, .06, .06)), (b, (.51, -.63, .03, .035))]
    dots = [(CREAMY, (x, y, .022, .022)) for x, y in ((-.12, .5), (.02, .53), (.16, .52), (.28, .44), (.36, .32))]
    return drawn(128, parts + dots, light=.13, line=.35)


# ---------------------------------------------------------------- 179 the dragon of Wawel and its den

HOARD = ramp((0, (120, 40, 200, 0)), (.16, (120, 46, 214, 160)), (.36, (206, 80, 244, 230)), (.58, (255, 128, 130, 250)), (.78, (255, 206, 84, 255)), (1, (255, 252, 226, 255)))
SULPHUR = ramp((0, (120, 130, 20, 0)), (.2, (132, 140, 30, 225)), (.5, (204, 204, 44, 245)), (.8, (246, 238, 96, 255)), (1, (255, 254, 206, 255)))


def pary_ogien(phase=0.0):
    """A pillar of the dragon's fire: violet outside, gold inside."""
    w, h = 64, 96
    u, v = plane(w, h)
    heat = np.maximum(flame((h, w), 5, phase, .8), .9 * flame((h, w), 9, phase + .5, .5))
    return paint(np.maximum(heat, blur(heat, 3) * .5), HOARD, 10)


def pary_jezor():
    """One breath of it that flies: a round front that eats its way ahead, tongues of fire behind."""
    n = 96
    u, v = grid(n)
    along = (v + 1) / 2
    grain = fbm((n, n), (6, 5), 21)
    wide = .62 * np.where(along < .3, np.clip(1 - ((along - .3) / .24) ** 2, 0, 1) ** .5, np.clip(1 - ((along - .3) / .7) ** 2, 0, 1) ** .7)
    front = np.hypot(u / .66, (v + .42) / .5) < 1
    d = np.abs(u + .1 * np.sin(v * 8) * along) / np.maximum(wide * (.55 + .8 * grain), 1e-3)
    heat = np.where(d < 1, np.clip(1 - d, 0, 1) ** .55 * (1.15 - .85 * along), 0)
    heat = np.where(front, np.maximum(heat, 1.12 - .75 * np.hypot(u / .66, (v + .42) / .5) - .3 * (grain > .6)), heat)
    return paint(np.maximum(heat, blur(heat, 3) * .5), HOARD, 10)


def pary_siarka():
    """A cloud of sulphur."""
    return puff(64, 8, SULPHUR, 11)


def pary_zar():
    """What is left on the ground: black stone with fire in its cracks, melted gold between it."""
    n = 96
    u, v = grid(n)
    r = np.hypot(u, v)
    torn = r + .16 * (fbm((n, n), (7, 7), 3) - .5)
    net = cracks(n, 5, 1.5, .9)
    ground = tone(np.where(torn < .8, .75 * soft(.84 - torn, 0, .2), 0), (38, 18, 46))
    heat = np.maximum(net, blur(net, 3) * .8) * soft(.95 - r, 0, .3)
    gold = np.where((fbm((n, n), (11, 11), 14) > .64) & (torn < .72), .8, 0)
    return over(paint(np.maximum(heat, gold), HOARD, 9), ground)


PICTURES = {
    **{name: ((lambda name=name: sculpted(name)[0]), 1, 0) for name in SCULPTED},
    "pary_zboze": (pary_zboze, 1, 0), "pary_klos": (pary_klos, 1, 0), "pary_sierp_slonca": (pary_sierp_slonca, 1, 0), "pary_sierp_ksiezyca": (pary_sierp_ksiezyca, 1, 0),
    "pary_tarcza": (pary_tarcza, 1, 0), "pary_slonce": (pary_slonce, 1, 0), "pary_now": (pary_now, 1, 0), "pary_korona": (pary_korona, 1, 0),
    "pary_promien": (pary_promien, 3, 2), "pary_blysk": (pary_blysk, 1, 0),
    "pary_zamach": (pary_zamach, 1, 0), "pary_oko": (pary_oko, 1, 0), "pary_chmurka": (pary_chmurka, 1, 0),
    "pary_piorko": (pary_piorko, 1, 0), "pary_rozeta": (pary_rozeta, 1, 0), "pary_promien_lustra": (pary_promien_lustra, 1, 0),
    "pary_cyrograf": (pary_cyrograf, 1, 0), "pary_swit": (pary_swit, 1, 0), "pary_kogut": (pary_kogut, 1, 0),
    "pary_ogien": (pary_ogien, 3, 2), "pary_jezor": (pary_jezor, 1, 0), "pary_siarka": (pary_siarka, 1, 0), "pary_zar": (pary_zar, 1, 0),
}


def models():
    """Model name -> (its pictures, its elements) or (its pictures, its elements, its transform)."""
    made = {name: ({"skin": name, "particle": name}, sculpted(name)[1]) for name in SCULPTED}
    for name in ("pary_sierp_slonca", "pary_sierp_ksiezyca", "pary_tarcza", "pary_oko", "pary_rozeta", "pary_zar"):
        made[name] = ({"t": name}, flat("t"))
    made["pary_zamach"] = ({"t": "pary_zamach"}, swath("t"))
    for name in ("pary_slonce", "pary_now", "pary_korona", "pary_blysk", "pary_klos", "pary_chmurka", "pary_piorko", "pary_siarka"):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    # What stands on the ground: how far it reaches to the left and to the right, and how high.
    for name, wide, high in (("pary_zboze", 8, 16), ("pary_promien", 6, 24), ("pary_ogien", 8, 24), ("pary_cyrograf", 8, 21.333), ("pary_swit", 16, 16), ("pary_kogut", 12, 24)):
        made[name] = ({"t": name}, standing("t", 8 - wide, 8 + wide, 8, 8 + high, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["pary_jezor"] = ({"t": "pary_jezor"}, crossed("t", .5))
    made["pary_promien_lustra"] = ({"t": "pary_promien_lustra"}, beamed("t", .5))
    return made
