"""Backpacks with an animal that looks out of them. They are drawn like the animals, looking to -z, and turned around at the
end, because the friend looks behind its player. y = 0 is the height of the shoulders, z = 0 the back; over the shoulders the
head of the player takes all the room up to z = -2. Tools: gear3d_beasts.py, gear3d_form.py."""

import math

import numpy as np
from PIL import Image

import wings3d_kit
from gear3d_beasts import coat_of, ear, eyes, gaze, lock, orb, tube
from gear3d_cloaks import dragonfly, lantern
from gear3d_critters import axolotl_head, bubble, frog_head
from gear3d_form import around, glass, plate, rope, skin, solid, spread, thick_star
from gear3d_hats import card, glints, moon, sewn_star
from gear3d_hoods import bamboo, fox_fire, long_ear
from gear3d_kit import CORNER, GRAINS, Piece, along, rgb, turned, unit
from gear3d_parts import flower, plume, wing
from gear3d_pets import cat_head, collar, fox_head, panda_head, rabbit_head
from gear3d_skies import pixels_of, waterfall
from gear3d_storm import MATERIALS


def _coins(v, w, h, rnd, side):
    """Coins in a heap: round ones that lie over each other, each with a bright rim."""
    y, x = np.mgrid[0:h, 0:w]
    out = v - 0.32
    for _ in range(max(2, w * h // 6)):
        cx, cy, r = rnd.uniform(0, w), rnd.uniform(0, h), rnd.uniform(1.5, 2.5)
        d = np.hypot(x - cx, (y - cy) * rnd.uniform(1.1, 1.9)) / r
        tone = v + rnd.uniform(-0.1, 0.16) - 0.12 * ((x - cx) + (y - cy)) / r
        out = np.where(d < 0.62, tone, np.where(d < 1, tone + 0.2, np.where(d < 1.25, out - 0.1, out)))
    return out


def _woven(v, w, h, rnd, side):
    """Strips of bamboo that run over and under each other."""
    y, x = np.mgrid[0:h, 0:w]
    lying = (x // 4 + y // 3) % 2 == 0
    k = np.where(lying, y % 3, x % 4)
    v = v + np.where(lying, 0.06, -0.08) + np.where(k == 0, 0.16, np.where(k == np.where(lying, 2, 3), -0.2, 0))
    return v + _specks(w, h, rnd)


def _specks(w, h, rnd):
    return np.array([[rnd.uniform(-0.04, 0.04) for _ in range(w)] for _ in range(h)])


GRAINS["coins"] = _coins
GRAINS["woven"] = _woven
MATERIALS.update({
    "hoard": (("#5c2c04", "#a05c0c", "#dc981c", "#ffc83c", "#ffe880", "#ffffe0"), "coins", 0.1, 0.2),
})


def friend(p, animal, at, size=1.0, m=None, part="glowa"):
    """Lets an animal, or a part of one, that was drawn on its own look out of a pack."""
    m, at = np.eye(3) if m is None else m, np.array(at, float)
    for b in animal.boxes:
        b.at, b.half, b.m, b.part = m @ b.at * size + at, b.half * size, m @ b.m, part
        b.card = b.card and (part, b.card)
    p.boxes += animal.boxes


def straps(p, mat="leather", metal="gold"):
    """Two straps over the shoulders and down the chest."""
    p.box(mat, (2.75, 0.18, 1.8), (1.25, 0.36, 5.0), pair=True, edge=0.6)
    p.box(mat, (2.75, -3.5, 4.2), (1.25, 7.8, 0.36), pair=True, edge=0.6)
    rope(p, mat, ((2.75, -7.1, 4.18), (4.2, -8.8, 3.9)), 1.2, 0.36, (0, 0, 1), pair=True)
    p.box(metal, (2.75, -3.0, 4.34), (1.6, 1.2, 0.3), pair=True)
    p.box(mat, (2.75, -3.0, 4.42), (0.8, 0.55, 0.3), pair=True, edge=0)


def behind(p):
    """The finished pack looks behind the player."""
    return p.moved(m=turned(0, 180, 0))


def spot(x, y, z):
    """A place of a drawing on the finished pack."""
    return -x, y, -z


def jewel(p, at, r, stone, m=None, light=11):
    """A cut stone, standing on its corner."""
    p.box(stone, at, (r,) * 3, (np.eye(3) if m is None else m) @ CORNER, light=light, edge=0.6)


def small_coin(p, at, m, r=0.75):
    """A coin of eight sides; its broad sides look along y of m."""
    for turn in (0, 45):
        p.box("gold", at, (r * 1.85, 0.26 - turn * 0.0005, r * 0.77 * 1.0), m @ turned(0, turn, 0), edge=0.8, light=3)
        p.box("gold", at, (r * 0.77, 0.25 - turn * 0.0005, r * 1.85), m @ turned(0, turn, 0), edge=0.8, light=3)


def dragonet_head(p, head):
    """The head of a green dragon that is still small: golden horns, great eyes, a frill at its cheeks."""
    pale = ("#ffec9c", lambda x, y, z: ((y < head[1] - 0.95 - 0.05 * (z - head[2])) & (z < head[2] + 0.4)) * 1.0)
    orb(p, "greenscale", head, (2.8, 2.35, 2.45), 12, 6, 2.6, paint=coat_of([pale], 110))
    tube(p, "greenscale", [head + (0, -0.5, -1.7), head + (0, -0.72, -2.9), head + (0, -0.85, -3.8), head + (0, -0.95, -4.3)], [(1.8, 1.3), (1.55, 1.05), (1.3, 0.85), (0.8, 0.5)], 9, k=2.7, paint=coat_of([pale], 110))
    for s in (-1, 1):
        orb(p, "greenscale", head + (s * 0.72, -0.2, -3.85), (0.46, 0.4, 0.5), 6, 3, 2.2)
        p.box("inkblack", head + (s * 0.74, -0.2, -4.32), (0.32, 0.3, 0.16), edge=0)
        rope(p, "inkblack", [head + (s * x, y, z) for x, y, z in ((0.1, -1.12, -4.28), (0.95, -1.15, -3.95), (1.5, -1.05, -3.0), (1.85, -0.62, -2.2))], 0.2, 0.16, (s, 0, -0.4), edge=0)
        p.horn("ivory", (head + (s * 0.95, -1.05, -3.98), head + (s * 0.98, -1.75, -4.0)), 0.36, 0.14, 1)
    eyes(p, head + (1.5, 0.55, -2.22), 1.85, gaze(7, 8, "#ffc428", slit=True, bright=0.75), (0, -24, 0), light=12)
    for (x, y, z), bend, tip, wide in (((1.25, 1.75, -0.2), (2.0, 3.5, 0.2), (2.0, 5.2, 1.5), 1.1), ((2.3, 0.9, 0.5), (3.7, 1.7, 0.9), (4.3, 2.9, 1.9), 0.8)):
        p.horn(["horn", "horn", "ivory"], (head + (x, y, z), head + bend, head + tip), wide, 0.2, 5, True)
    for y, z, r in ((2.2, -1.3, 0.9), (2.5, -0.2, 1.15), (2.2, 0.95, 1.1), (1.4, 1.9, 1.0)):
        p.box("amber", head + (0, y, z), (0.42, r, r), (45 - 14 * z, 0, 0), light=8, edge=0.5)
    ear(p, "greenscale", "amber", head + (2.35, -0.3, 0.6), (1, 0.1, 0.35), 2.3, 2.9, 0.5, (0, 0.1, -1), 0.36, True, light=0, glow=8)


def dragon_hoard():
    """A small dragon and its hoard: a chest full of gold with its lid half open, the tail hangs over the edge."""
    p = Piece(801, "#1c0c08")
    straps(p)
    # the chest
    p.box("timber", (0, -8.0, -3.1), (7.0, 6.2, 5.1), edge=0.4)
    for i, y in enumerate((-10.0, -7.95, -5.9)):
        p.box("timber", (0, y, -5.72), (7.3, 1.96, 0.5), edge=0.9, tone=0.05 * (-1) ** i)
        p.box("timber", (3.6, y, -3.1), (0.5, 1.96, 5.2), pair=True, edge=0.9, tone=0.05 * (-1) ** i)
    for y in (-11.05, -4.75):
        rope(p, "gold", ((-3.75, y, -0.45), (-3.75, y, -5.85), (3.75, y, -5.85), (3.75, y, -0.45)), 0.75, 0.75, (0, 1, 0), closed=y < -9, edge=0.9)
    for x in (-2.35, 2.35):
        p.box("gold", (x, -7.9, -6.0), (0.95, 5.8, 0.45), edge=0.9)
        for y in (-9.9, -7.9, -5.9):
            p.box("bloom", (x, y, -6.24), (0.42, 0.42, 0.3), edge=0.3, light=5)
        p.box("gold", (x * 1.62, -7.9, -3.1), (0.45, 5.8, 1.0), edge=0.9)
    for x in (-3.65, 3.65):
        p.box("gold", (x, -10.6, -5.75), (1.35, 1.5, 1.35), edge=0.9)
        p.box("gold", (x, -5.3, -5.75), (1.2, 1.3, 1.2), edge=0.9)
    p.round("gold", (0, -6.0, -6.15), 1.45, 0.7, (90, 0, 0))
    p.gem((0, -5.75, -6.45), 1.35, stone="ruby", light=13)
    p.box("inkblack", (0, -6.95, -6.46), (0.34, 0.7, 0.2), edge=0)
    # its lid
    m = along((0, 0.95, -0.31), (0, -0.31, -0.95))
    hinge = np.array((0, -4.6, -0.75))
    p.box("timber", hinge + m @ (0, 2.45, 0), (7.6, 4.9, 0.9), m, edge=0.8)
    p.box("cherry", hinge + m @ (0, 2.45, 0.5), (6.6, 4.0, 0.25), m, edge=0.6)
    rope(p, "gold", [hinge + m @ q for q in ((-3.8, 0, 0.1), (-3.8, 4.9, 0.1), (3.8, 4.9, 0.1), (3.8, 0, 0.1))], 0.75, 1.1, m[:, 2], edge=0.9)
    for x in (-2.1, 0, 2.1):
        for y in (1.4, 3.4):
            p.box("bloom", hinge + m @ (x, y, 0.68), (0.4, 0.4, 0.2), m @ turned(0, 0, 45), light=6, edge=0.3)
    # the hoard
    heap = lambda y, r, z=0.0: around(y, r, 3.0, 12, (0, -3.2 + z), long=0.74)  # noqa: E731
    skin(p, "hoard", [heap(-5.0, 3.5), heap(-4.1, 3.4), heap(-3.2, 2.5, 0.1), heap(-2.7, 1.2, 0.2)], lids="z", span=(0.95, 0.7), light=5)
    solid(p, (0, -4.5, -3.2), (5.6, 1.6, 3.8))
    for (x, y, z), turn in (((2.9, -3.75, -4.6), (24, 10, -18)), ((1.0, -3.7, -5.4), (52, 0, 8)), ((-2.6, -3.9, -5.2), (40, 30, 14)), ((-0.9, -4.3, -6.35), (84, 0, 20)), ((3.0, -3.1, -2.6), (10, 0, -34)),
                            ((-3.2, -3.2, -3.4), (-6, 0, 30)), ((1.9, -4.5, -6.3), (70, 12, 0))):
        small_coin(p, (x, y, z), turned(*turn))
    jewel(p, (2.1, -3.35, -4.9), 1.25, "azurite", turned(0, 20, 0))
    jewel(p, (-2.3, -2.9, -4.3), 1.45, "ruby", turned(10, 40, 0))
    jewel(p, (3.2, -2.9, -3.4), 1.05, "amethyst", turned(0, 10, 20))
    at = np.array((-2.7, -2.0, -2.9))  # a crown, thrown on the heap
    tilt = turned(-14, 0, 26)
    ring = [at + tilt @ np.array((math.sin(a) * 1.35, 0, -math.cos(a) * 1.35)) for a in np.linspace(0, 2 * math.pi, 8, False)]
    rope(p, "gold", ring, 0.8, 0.36, tilt[:, 1] @ np.eye(3), closed=True, edge=0.8)
    for q in ring:
        p.box("bloom", q + tilt @ (0, 0.75, 0), (0.42, 1.0, 0.36), tilt @ turned(0, 0, 0), light=7, edge=0.5)
    line = p.path(((-3.0, -3.6, -5.4), (-2.6, -4.6, -6.6), (-1.9, -8.8, -6.9), (-0.2, -6.0, -6.8), (0.6, -4.2, -6.2)), 11)
    for q in line:
        p.box("snowball", q, (0.6, 0.6, 0.6), (45, 0, 45), light=6, edge=0.2)
    glints(p, ((-2.9, -1.1, -4.6), (2.6, -2.4, -5.6), (0.2, -5.4, -7.3), (3.7, -10.2, -6.6)), "#ffd84c", 1.7)
    # the dragon: its neck and front feet, small wings, the tail
    tube(p, "greenscale", [(0, -3.6, -2.9), (0, -2.0, -3.6), (0, -0.4, -4.6)], [(2.0, 1.7), (1.7, 1.45), (1.45, 1.3)], 9, (0, 0, 1), 2.3, "a", paint=coat_of([("#ffec9c", lambda x, y, z: ((z < -4.2 + 0.4 * (y + 1.4)) & (np.abs(x) < 0.9)) * 1.0)], 110))
    for s in (-1, 1):
        tube(p, "greenscale", [(s * 1.5, -2.5, -3.7), (s * 1.95, -3.0, -5.0), (s * 1.8, -4.0, -5.9)], [0.72, 0.64, 0.6], 7, (0, 0, -1))
        foot = np.array((s * 1.8, -4.3, -6.2))
        orb(p, "greenscale", foot, (0.82, 0.55, 0.75), 8, 3, 2.6)
        for x in (-0.5, 0, 0.5):
            p.horn("horn", (foot + (x, 0.05, -0.55), foot + (x * 1.1, -0.35, -0.95), foot + (x * 1.1, -0.9, -0.9)), 0.4, 0.14, 2)
    p.part = "skrzydlo_p"
    wrist = (4.6, 2.6, -3.1)
    p.horn("greenscale", ((1.5, -2.0, -3.0), (3.0, 1.6, -3.0), wrist), 0.95, 0.7, 4, True, tip=False)
    wing(p, wrist, ((9.0, 4.2, -2.4), (9.4, 0.4, -2.0), (7.2, -2.8, -2.2)), ("#a83c04", "#f0801c", "#ffc448", "#fff0a0"), "greenscale", "horn", 0.62, (1.9, -3.0, -2.9), 0.28, "#fff4b0", bend=0.4)
    p.part = "ogon"
    tail = p.path(((2.4, -3.6, -4.4), (4.0, -2.0, -5.0), (5.2, -4.4, -6.6), (4.6, -8.4, -7.2), (2.4, -9.6, -7.6), (3.4, -11.6, -7.8)), 9)
    tube(p, "greenscale", tail, [0.95, 0.92, 0.88, 0.82, 0.74, 0.66, 0.56, 0.46, 0.36, 0.26], 7, (0, 0, -1), 2.2, "z")
    end, way = tail[-1], unit(tail[-1] - tail[-2])
    for turn in (0, 90):
        p.box("amber", end + way * 0.7, (1.35, 1.35, 0.36), along(way, (0, 0, -1)) @ turned(0, turn, 0) @ turned(0, 0, 45), light=8, edge=0.5)
    for i in (2, 4, 6):
        p.box("amber", tail[i] + (0, 0, -0.8 + 0.06 * i), (0.36, 0.95 - 0.06 * i, 0.95 - 0.06 * i), along(tail[i + 1] - tail[i - 1], (0, 0, -1)) @ turned(45, 0, 0), light=8, edge=0.5)
    # its head
    head = Piece(802, "#042410")
    dragonet_head(head, np.zeros(3))
    friend(p, head, (0, 1.5, -5.3), 0.94)
    return behind(p)


def scarves(p, path, colours, wide=1.7):
    """Silk scarves tied to each other, one between every two places of the path."""
    for i, (a, b) in enumerate(zip(path, path[1:])):
        way, middle = b - a, (a + b) / 2
        for turn in (15, 105):
            side = along(way, (0.2, 0, -1)) @ turned(0, turn, 0) @ np.array((wide / 2, 0, 0))
            plate(p, colours[i % len(colours)], [a, middle + side, b, middle - side], 0.06 * (-1) ** i, (0.8, 0.45), sides="ns", light=2)
        p.box(colours[(i + 1) % len(colours)], b, (0.75, 0.6, 0.75), along(way, (0, 0, -1)) @ turned(0, 45, 0), edge=0.4)


def magic_hat():
    """A rabbit out of a magician's hat: silk scarves without an end, playing cards, a wand whose star still sparkles."""
    p = Piece(803, "#14081c")
    straps(p, "band")

    def ring(y, r, n=16, **more):
        return [(x, h, min(z, -0.3)) for x, h, z in around(y, r, 2.2, n, (0, -3.6), long=0.86, **more)]

    rows = [ring(-11.3, 3.2), ring(-11.0, 3.5), ring(-6.5, 3.45), ring(-2.3, 3.75)]
    skin(p, "coal", rows, lids="a", span=(0.95, 0.6), tone=lambda r, i: 0.06 * (-1) ** i)
    solid(p, (0, -7.6, -3.5), (5.0, 6.0, 4.4))
    edge = lambda g: -2.35 - 0.95 * math.sin(math.radians(g)) ** 2  # noqa: E731
    skin(p, "coal", [ring(edge, 5.7), ring(-2.2, 3.7)], span=(0.95, 0.8), tone=lambda r, i: 0.05 * (-1) ** i)
    skin(p, "coal", [ring(-2.3, 3.75), ring(edge, 5.7)], span=(0.6, 0.5))
    rope(p, "gold", ring(edge, 5.7), 0.42, 0.42, closed=True, edge=0.7)
    skin(p, "cherry", [ring(-2.2, 3.65), ring(-4.4, 3.3)], span=(0.4, 0.85))
    plate(p, "cosmos", ring(-4.3, 3.35)[::-1], light=12)
    skin(p, "cherry", [ring(-5.2, 3.68), ring(-2.9, 3.86)], span=(0.85, 0.55), tone=lambda r, i: 0.06 * (-1) ** i)
    for y, r in ((-5.2, 3.72), (-2.9, 3.9)):
        rope(p, "gold", ring(y, r), 0.42, 0.36, closed=True, edge=0.7)
    for turn in (0, 180):
        thick_star(p, (0, -4.05, -7.05), 1.75, turned(0, turn, 0), deep=0.75, light=12)
    p.gem((0, -4.05, -7.55), 0.9, stone="amethyst", light=14)
    for x, turn, kind in ((-2.35, 16, "heart"), (-1.35, -8, "spade"), (2.2, -14, "heart")):
        p.picture(card(kind), (x, -6.3 + 0.2 * abs(x), -6.62 + 0.24 * abs(x) - 0.1 * (kind == "spade")), (2.1, 3.03, 0.14), (0, 16 * x / 2.3, turn), sides="nsewud", light=3)
    sewn = sewn_star()
    for g, y, size in ((-52, -8.3, 1.5), (-20, -9.6, 1.2), (14, -8.4, 1.0), (46, -9.4, 1.6), (78, -7.4, 1.2), (-84, -9.8, 1.1), (30, -10.4, 0.8), (-38, -6.6, 0.8)):
        a, b, low = ring(y, 3.62, 1, spin=g)[0], ring(y, 3.62, 1, spin=g + 8)[0], ring(y - 1, 3.62, 1, spin=g)[0]
        out = unit(np.cross(np.array(low) - a, np.array(b) - a))
        p.picture(sewn, a, (size, size, 0.0), along((0, 1, 0), out if out[2] < 0 or abs(g) > 80 and out[0] * g > 0 else -out), sides="s", light=13)
    # the rabbit
    tube(p, "snowy", [(0, -4.2, -3.6), (0, -2.4, -3.9), (0, -0.6, -4.4)], [(2.1, 1.8), (1.9, 1.7), (1.5, 1.4)], 9, (0, 0, 1), 2.3, "a", paint=coat_of([], 215))
    for spots, foot in (((( -1.5, -2.0, -4.2), (-2.2, -1.9, -5.4), (-2.1, -2.0, -6.2)), (-2.1, -1.95, -6.8)), (((1.5, -2.0, -4.2), (2.7, -1.9, -5.0), (3.3, -0.9, -5.7)), (3.45, -0.55, -6.1))):
        tube(p, "snowy", spots, [0.78, 0.72, 0.66], 7, (0, 1, 0), 2.3)
        orb(p, "snowy", foot, (0.85, 0.66, 0.95), 8, 4, 2.4)
    for s in (-1, 1):
        plate(p, "cherry", [np.array(q) for q in ((s * 1.7, -1.75, -6.0), (0, -1.0, -6.1), (s * 1.7, -0.2, -6.0))][:: -s], sides="ns", thick=0.35, span=(0.85, 0.5))
    p.box("gold", (0, -1.0, -6.2), (0.75, 0.75, 0.6), (0, 0, 45), edge=0.7)
    # the wand
    low, high = np.array((2.7, -2.4, -6.7)), np.array((5.6, 4.6, -5.6))
    rope(p, "inkblack", (low, high), 0.55, 0.55, (0, 0, -1), edge=0.8)
    for a, b in ((0, 0.12), (0.86, 1.0)):
        rope(p, "ivory", (low + (high - low) * a, low + (high - low) * b), 0.7, 0.7, (0, 0, -1), edge=0.6)
    for turn in (0, 180):
        thick_star(p, high + (0.25, 0.7, 0), 1.5, turned(0, 10 + turn, -12), deep=0.6, light=15)
    light = wings3d_kit.sparkle("#ffffff", "#ffe07c")
    for i, at in enumerate(((7.2, 6.6, -5.0), (3.6, 7.0, -6.4), (7.4, 3.4, -6.4), (-4.6, 1.6, -6.8))):
        for turn in (0, 90):
            p.picture(light[i * 2 :] + light[: i * 2], at, (1.7 - 0.15 * i, 1.7 - 0.15 * i, 0.0), (0, turn + 45, 0), light=15)
    p.part = "ogon"
    scarves(p, p.path(((-2.9, -2.6, -6.2), (-5.6, -0.2, -7.0), (-7.4, -3.6, -6.4), (-5.4, -8.0, -7.0), (-6.4, -13.4, -6.6)), 6), ("hue0", "hue2", "hue3", "hue4", "hue5", "hue6"))
    head = Piece(804, "#24143c")
    rabbit_head(head, np.zeros(3), "#ff4c84")
    long_ear(head, head.path(((1.15, 1.7, 0.2), (1.4, 4.4, 0.7), (2.0, 6.9, 0.7), (2.3, 8.6, 0.0)), 5), 1.12, (0.15, 0, -1), "snowy", 0.42)
    long_ear(head, head.path(((-1.15, 1.7, 0.2), (-1.3, 5.6, 0.9), (-2.4, 7.8, 0.2), (-4.2, 5.0, -0.7), (-4.5, 3.6, -1.0)), 6), 1.12, (-0.15, 0, -1), "snowy", 0.42)
    friend(p, head, (0, 1.75, -5.2), 0.95)
    return behind(p)


MATERIALS.update({
    "deepwater": (("#083c74", "#0c5ca0", "#1484cc", "#28acec", "#70d8ff", "#d8f8ff"), "damp", 0.0, 0.0),
    "stave": (("#3c1c0c", "#643414", "#945424", "#c07c3c", "#e4ac68", "#fce0b0"), "wood", 0.16, 0.9),
    "lilypad": (("#0c4c24", "#147434", "#24a048", "#4ccc60", "#94ec84", "#e0ffc8"), "plain", 0.14, 0.4),
    "cattail": (("#2c1408", "#4c2410", "#743c1c", "#9c5c30", "#c48854", "#ecc498"), "fur", 0.14, 0.4),
    "rucksack": (("#3c1c0c", "#5e3014", "#8a4c20", "#b06a30", "#d49450", "#f4cc94"), "cloth", 0.2, 0.8),
    "basket": (("#5c3c10", "#8c6020", "#c09038", "#e8bc5c", "#ffdc90", "#fff8dc"), "woven", 0.1, 0.4),
    "glossy": (("#5c0614", "#940c20", "#d01c34", "#f84858", "#ff9ca0", "#ffffff"), "lacquer", 0.2, 0.9),
    "witchcloth": (("#1c0a40", "#301468", "#4c2498", "#6c3cc8", "#9468f0", "#d0b8ff"), "cloth", 0.24, 0.6),
    "mossrock": (("#24342c", "#3c5444", "#5c785c", "#809c78", "#acc498", "#dcecc0"), "stone", 0.2, 0.5),
    "wrought": (("#0c1018", "#18202c", "#283444", "#3c4e66", "#647c9c", "#b0c8e4"), "metal", 0.26, 1.0),
})


def dial(size=11):
    """The face of a gauge: white, marks around it, a red needle."""
    image, c = Image.new("RGBA", (size, size), (0, 0, 0, 0)), (size - 1) / 2
    for y in range(size):
        for x in range(size):
            r, a = math.hypot(x - c, y - c), math.degrees(math.atan2(x - c, c - y))
            if r <= c + 0.4:
                mark = r > c - 1.4 and abs((a + 22.5) % 45 - 22.5) < 11 and abs(a) < 140
                image.putpixel((x, y), rgb("#28d070" if mark and a < 40 else "#e03030" if mark else "#f4f8ff") + (255,))
    for t in np.linspace(0, c - 0.8, 12):
        image.putpixel((round(c + t * 0.7), round(c - t * 0.71)), rgb("#e02020") + (255,))
    image.putpixel((round(c), round(c)), rgb("#302018") + (255,))
    return image


def ripples(w=24, h=20, frames=8, tones=("#1890c8", "#40c0ec", "#c8f8ff")):
    """Water seen from above, its rings run outwards: live frames."""
    out = []
    for f in range(frames):
        image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        for y in range(h):
            for x in range(w):
                u, v = (x + 0.5) / w * 2 - 1, (y + 0.5) / h * 2 - 1
                r = math.hypot(u, v)
                if abs(u) ** 2.6 + abs(v) ** 2.6 <= 1:
                    wave = (r * 2.6 - f / frames + 0.05 * math.sin(math.atan2(v, u) * 5)) % 1
                    image.putpixel((x, y), rgb(tones[2] if wave < 0.14 else tones[1] if wave < 0.5 else tones[0]) + (255,))
        out.append(image)
    return out


def diving_tank():
    """An axolotl in a tank of brass and glass: corals, sea weed and bubbles, a pressure gauge and a red valve."""
    p = Piece(805, "#08283c")
    straps(p, metal="brass")

    def ring(y, r, n=16, **more):
        return around(y, r, 2.7, n, (0, -3.5), long=0.83, **more)

    for rows in ((ring(-12.0, 3.2), ring(-11.6, 3.95), ring(-10.4, 3.95), ring(-10.1, 3.6)), (ring(-3.9, 3.75), ring(-3.6, 4.05), ring(-2.7, 4.05), ring(-2.45, 3.75))):
        skin(p, "brass", rows, lids="a" if rows[0][0][1] < -9 else "", span=(0.85, 0.5), tone=lambda r, i: 0.05 * (-1) ** i)
    skin(p, "brass", [ring(-2.45, 3.75), ring(-3.9, 3.6)], span=(0.4, 0.6))
    for y in (-11.7, -10.3, -3.7, -2.55):
        rope(p, "gold", ring(y, 4.05), 0.42, 0.4, closed=True, edge=0.8)
    for g in (42, 138, 222, 318):
        a, b = (np.array(ring(y, 3.95, 1, spin=g)[0]) for y in (-10.4, -3.6))
        rope(p, "brass", (a, b), 0.7, 0.7, (0, 0, -1), edge=0.9)
        for q in (a, b):
            p.round("gold", q + (0, 0.3 if q is a else -0.3, 0), 0.62, 0.5)
    for i, q in enumerate(ring(-11.0, 4.0, 16)):
        if i % 2 and q[2] < -1:
            p.box("bloom", q, (0.4, 0.4, 0.4), edge=0.3, light=4)
    # what is in the water, and the water
    skin(p, "deepwater", [ring(-10.0, 3.5, 12)[3:10][::-1], ring(-3.4, 3.5, 12)[3:10][::-1]], False, span=(0.95, 0.35), light=7)
    skin(p, "sand", [ring(-10.2, 3.5, 12), ring(-9.3, 3.1, 12), ring(-8.8, 1.6, 12)], lids="z", span=(0.95, 0.7), light=3)
    for x, z, high, bend in ((-2.6, -4.2, 4.6, 0.3), (-2.1, -2.2, 5.4, 0.3), (2.7, -2.4, 4.8, -0.3), (1.0, -1.6, 5.6, 0.1)):
        for spin in (10, 100):
            p.slice(plume(p.rnd, high, 1.1, ("#0c8058", "#28c88c", "#a0ffd4"), "#04402c", "#e0fff4", slits=2), (x, -9.4, z), (bend * 0.3, 1, 0), turned(0, spin, 0) @ (0, 0, 1), 0.0, sides="ns", curve=bend * 30, light=5)
    for foot, ways, mat in (((2.0, -9.4, -5.0), ((0.4, 1, -0.1), (-0.5, 1, 0.1), (0.95, 0.7, 0.2)), "coral"), ((-1.7, -9.4, -5.4), ((-0.3, 1, 0), (0.5, 1, -0.1)), "talon")):
        for way in ways:
            foot = np.array(foot)
            p.horn(mat, (foot, foot + unit(way) * 1.2, foot + unit(way) * 2.0 + (0, 0.4, 0)), 0.62, 0.4, 2, light=8)
    shell = np.array((0.1, -8.9, -5.3))
    for turn, y in ((14, 0), (-52, 0.15)):
        orb(p, "blush", shell + (0, y, 0.35 * (turn < 0)), (0.95, 0.3, 0.8), 8, 3, 2.2, turned(turn, 0, 0))
    orb(p, "snowball", shell + (0, 0.35, -0.25), (0.42, 0.42, 0.42), 7, 4, 2.0, light=14)
    line = [(0, -2.6, -4.0), (0, -4.2, -3.6), (0.3, -5.8, -3.3), (0.9, -7.2, -3.4), (0.5, -8.4, -3.9)]
    belly = ("#fff0f8", lambda x, y, z: np.clip((-3.7 - z) * 1.6, 0, 1))
    tube(p, "axolotl", line, [(1.7, 1.45), (1.75, 1.5), (1.3, 1.2), (0.7, 0.75), (0.16, 0.2)], 9, (0, 0, 1), 2.3, "az", paint=coat_of([belly], 205), light=4)
    for a, b, c, d in ((line[2], line[3], (2.5, -7.4, -3.3), (1.7, -5.7, -3.1)), (line[3], line[4], (1.4, -9.2, -4.2), (2.5, -7.4, -3.3)), (line[2], line[3], (-0.6, -7.6, -3.7), (-0.9, -5.9, -3.5)), (line[3], line[4], (0.5, -8.9, -4.2), (-0.6, -7.6, -3.7))):
        plate(p, "gill", (a, b, c, d), light=12, sides="ns", span=(0.9, 0.5))
    for s in (-1, 1):
        tube(p, "axolotl", [(s * 1.3, -5.0, -4.4), (s * 1.9, -5.7, -5.0), (s * 1.8, -6.5, -5.3)], [0.5, 0.42, 0.36], 6, (0, 0, -1), light=4)
        tube(p, "axolotl", [(s * 1.3, -2.7, -4.6), (s * 2.1, -2.0, -5.6), (s * 2.1, -2.2, -6.5)], [0.62, 0.55, 0.5], 7, (0, 1, 0), light=2)
        orb(p, "axolotl", (s * 2.1, -2.25, -6.8), (0.72, 0.5, 0.6), 7, 3, 2.4)
        for i in (-1, 0, 1):
            p.box("gill", (s * 2.1 + i * 0.45, -2.6, -7.25), (0.36, 0.75, 0.34), (0, 0, i * 12), light=8, edge=0.3)
    rise = bubble()
    for i, (x, y, z, size) in enumerate(((-2.5, -5.0, -5.0, 1.1), (2.6, -6.6, -4.6, 0.9), (-0.9, -6.8, -5.6, 0.8), (2.4, -4.7, -5.2, 1.2), (-2.4, -7.6, -4.9, 0.7))):
        p.picture(rise[i % 8 :] + rise[: i % 8], (x, y, z), (size, size, 0.0), sides="ns", light=14)
    glass(p, [ring(-10.2, 3.75, 14), ring(-7.0, 3.8, 14), ring(-3.8, 3.75, 14)], "#a8ecff", 44, 8, 7)
    p.picture(ripples(), (0, -3.15, -3.5), (7.2, 6.0, 0.0), (90, 0, 0), sides="ns", light=9)
    # the gauge, the valve, a pipe
    p.round("brass", (0, -10.9, -6.9), 1.45, 0.8, (90, 0, 0))
    p.picture(dial(), (0, -10.9, -7.42), (2.3, 2.3, 0.1), sides="n", light=8)
    rope(p, "gold", [(math.sin(a) * 1.3, -10.9 + math.cos(a) * 1.3, -7.4) for a in np.linspace(0, 2 * math.pi, 8, False) + math.pi / 8], 0.36, 0.5, (0, 0, -1), True, edge=0.8)
    pipe = p.path(((3.6, -11.0, -5.6), (4.9, -11.2, -5.2), (4.75, -9.0, -5.0), (4.75, -5.0, -5.0), (4.75, -3.0, -5.0), (3.7, -3.1, -5.2)), 9)
    tube(p, "copper", pipe, [0.4] * 10, 6, (0, 0, -1), lids="")
    for i in (2, 4, 7):
        p.round("gold", pipe[i], 0.64, 0.42, along(pipe[i + 1] - pipe[i - 1], (0, 0, -1)))
    hub, m = np.array((-4.7, -3.2, -4.9)), along((-1, 0, -0.45), (0, 1, 0))
    rope(p, "copper", (hub - m @ (0, 0.9, 0), hub + m @ (0, 0.35, 0)), 0.5, 0.5, edge=0.6)
    wheel = [hub + m @ np.array((math.sin(a) * 1.25, 0.2, math.cos(a) * 1.25)) for a in np.linspace(0, 2 * math.pi, 8, False)]
    rope(p, "cherryred", wheel, 0.42, 0.42, m[:, 1], True, edge=0.7)
    for turn in (0, 90):
        p.box("cherryred", hub + m @ (0, 0.2, 0), (0.34, 0.34, 2.4), m @ turned(0, turn, 0), edge=0.6)
    p.box("gold", hub + m @ (0, 0.36, 0), (0.6, 0.4, 0.6), m, edge=0.7)
    head = Piece(806, "#5c1840")
    axolotl_head(head, np.zeros(3))
    thick_star(head, (-1.5, 2.15, -0.4), 1.7, along((0.25, 0.1, -1), (-0.35, 1, -0.2)) @ turned(0, 180, 0), ("talon", "bloom"), deep=0.6, light=6)
    friend(p, head, (0, 0.2, -5.0), 0.9)
    return behind(p)


def lotus(p, at, size, out=(0, 1, -0.3)):
    """A lily of the water that glows."""
    at = np.array(at, float)
    flower(p, at, size, out, ("#b01868", "#f04ca0", "#ff9cd0"), petals=8, cup=34, light=11)
    flower(p, at + (0, 0.06 * size, 0), size * 0.7, out, ("#e83c94", "#ff8cc8", "#ffe0f0"), petals=6, cup=58, spin=20, light=11)
    p.box("bloom", at + (0, 0.17 * size, 0), (0.17 * size,) * 3, (20, 45, 20), light=15)


def lily_leaf(p, at, r, turn, tilt=(0, 0, 0)):
    """A leaf that swims, with its cut."""
    m = turned(*tilt) @ turned(0, turn, 0)
    ring = [np.array(at) + m @ np.array((math.sin(a) * r, 0.05 * r, -math.cos(a) * r)) for a in np.radians(np.linspace(342, 18, 11))]
    plate(p, "lilypad", [np.array(at) + m @ np.array((0, 0, -0.2 * r)), *ring], sides="ns", span=(0.85, 0.6), paint=lambda picture, spot: picture + 26.0 * (np.linalg.norm(spot - np.array(at), axis=-1) > 0.84 * r)[..., None])


def lily_pond():
    """A frog and its pond: a barrel whose water runs over into a bowl of moss, lilies that glow, cattails, a dragonfly. It
    holds a leaf over its head."""
    p = Piece(807, "#08240c")
    straps(p, metal="bronze")

    def ring(y, r, n=16, **more):
        return around(y, r, 2.5, n, (0, -3.7), long=0.86, **more)

    girth = lambda y: 3.5 + 0.55 * (1 - ((y + 7.4) / 4.4) ** 2)  # noqa: E731
    skin(p, "stave", [ring(y, girth(y)) for y in (-11.8, -10.0, -7.4, -4.8, -3.0)], lids="a", span=(0.95, 0.55), tone=lambda r, i: (0.08, -0.06, 0.03, -0.1)[i % 4])
    skin(p, "stave", [ring(-3.0, 3.3), ring(-4.2, 3.4)], span=(0.4, 0.7))
    solid(p, (0, -7.8, -3.6), (5.4, 6.6, 4.8))
    rope(p, "stave", ring(-2.95, 3.4), 0.62, 0.5, closed=True, edge=0.6)
    for y in (-11.2, -8.7, -4.6):
        rope(p, "bronze", ring(y, girth(y) + 0.1), 0.36, 0.95, closed=True, edge=0.9)
    for y in (-11.2, -8.7, -4.6):
        for g in (-32, 32, 90, -90):
            q = np.array(ring(y, girth(y) + 0.3, 1, spin=g)[0])
            p.box("bloom", q, (0.4, 0.4, 0.4), edge=0.3, light=4)
    p.picture(ripples(), (0, -3.5, -3.7), (6.7, 5.8, 0.0), (90, 0, 0), sides="ns", light=7)
    # the water that runs over
    water = waterfall(9, 30)
    p.box("stave", (1.5, -3.1, -7.1), (2.9, 0.4, 1.7), (10, 0, 0), edge=0.7)
    for x in (0.2, 2.8):
        p.box("stave", (x, -2.8, -7.1), (0.4, 0.75, 1.7), (10, 0, 0), edge=0.7)
    p.picture(water, (1.5, -2.86, -7.1), (2.1, 1.9, 0.0), (100, 0, 0), sides="ns", light=8, rect=(0, 4, 9, 12))
    p.picture(water, (1.5, -6.65, -7.95), (2.2, 7.3, 0.0), sides="ns", light=8)
    p.picture(water, (1.5, -6.75, -8.2), (1.3, 7.1, 0.0), sides="ns", light=8)
    at = (1.5, -7.6)
    skin(p, "mossrock", [around(y, r, 2.3, 10, at) for y, r in ((-12.1, 1.3), (-11.6, 2.0), (-10.4, 2.3))], lids="a", span=(0.9, 0.5))
    skin(p, "mossrock", [around(-10.4, 2.0, 2.3, 10, at), around(-11.0, 1.8, 2.3, 10, at)], span=(0.5, 0.6))
    rope(p, "moss", around(-10.4, 2.2, 2.3, 10, at), 0.6, 0.55, closed=True, edge=0.5)
    p.picture(ripples(14, 14, tones=("#58b8f0", "#a0e4ff", "#ffffff")), (at[0], -10.7, at[1]), (3.8, 3.8, 0.0), (90, 0, 0), sides="ns", light=8)
    # moss and leaves on its edge
    green = ("#1c5c1c", "#3c9828", "#a8e058")
    for g, wide, long, y in ((-62, 2.0, 3.4, -2.8), (-86, 1.7, 2.4, -2.8), (-40, 1.5, 1.8, -2.8), (64, 1.9, 2.8, -2.8), (88, 1.5, 3.6, -2.8)):
        q = np.array(ring(y, 3.85, 1, spin=g)[0])
        out = unit(q - (0, y, -3.7))
        p.slice(lock(wide, long, green), q + out * 0.2, (out[0] * 0.12, -1, out[2] * 0.12), out, 0.0, sides="ns", light=2)
        orb(p, "moss", q + (0, 0.05, 0), (0.95, 0.42, 0.7), 7, 3, 2.2, turned(0, -g, 0))
    for (x, z), r, turn in (((-2.0, -5.6), 1.35, 40), ((2.2, -2.4), 1.2, 200), ((-2.4, -2.6), 1.1, 120)):
        lily_leaf(p, (x, -3.4, z), r, turn)
    lotus(p, (-3.0, -2.8, -6.0), 3.4, (-0.35, 0.8, -0.75))
    lotus(p, (2.4, -3.3, -2.6), 2.0, (0.3, 1, 0.1))
    # cattails
    for (x, z), high, bend in (((-3.0, -3.9), 5.6, -0.7), ((-2.2, -3.3), 3.4, 0.2), ((-3.6, -4.6), 2.2, -0.9)):
        foot, tip = np.array((x, -3.6, z)), np.array((x + bend, high, z - 0.3))
        rope(p, "lilypad", (foot, tip), 0.32, 0.32, (0, 0, -1), edge=0.4)
        way = unit(tip - foot)
        p.round("cattail", tip - way * 0.9, 0.62, 2.3, along(way, (0, 0, -1)))
        p.box("cattail", tip + way * 0.7, (0.26, 1.0, 0.26), along(way, (0, 0, -1)), edge=0.5)
    for x, z, high, way in ((-3.5, -4.1, 5.0, (-0.5, 1, -0.1)), (-2.6, -3.0, 4.6, (0.1, 1, 0.1)), (-3.2, -4.9, 3.6, (-0.7, 1, -0.2))):
        p.slice(plume(p.rnd, high, 0.9, ("#1c7430", "#48b848", "#c0f078"), "#0c3414", "#f0ffc0", slits=0), (x, -3.4, z), way, (0, 0, -1), 0.0, sides="ns", curve=10, light=2)
    m = along((0.35, 0.8, -0.5), (0.5, 0.35, 0.8)) @ turned(0, 0, 0)
    flying = [dragonfly(("#1048b8", "#30a8ff", "#80f0ff"), pair) for pair in (("#80d8ff", "#ffffff"), ("#48a8e8", "#c0f0ff"))]
    p.picture([flying[i % 2] for i in range(8)], (-4.9, 4.4, -5.2), (3.2, 3.43, 0.0), m, sides="ns", light=12)
    # the frog
    belly = ("#fff4a8", lambda x, y, z: ((z < -4.6) & (np.abs(x) < 1.7)) * 1.0)
    orb(p, "frog", (0, -2.7, -4.3), (2.3, 2.1, 1.9), 12, 5, 2.3, paint=coat_of([belly], 105))
    for s, spots in ((-1, ((-1.6, -2.4, -4.8), (-1.9, -1.9, -6.0), (-1.1, -2.5, -6.8))), (1, ((1.7, -2.4, -4.8), (2.9, -2.0, -5.4), (3.4, -0.7, -6.2)))):
        tube(p, "frog", spots, [0.72, 0.6, 0.52], 7, (0, 1, 0), 2.3)
        hand = np.array(spots[-1])
        for a in (-34, 0, 34) if s < 0 else (-60, 0, 60):
            way = np.array((math.sin(math.radians(a)), -0.25, -math.cos(math.radians(a)))) if s < 0 else turned(0, a, 0) @ np.array((0, 0.1, -1))
            rope(p, "frog", (hand, hand + way * 0.85), 0.42, 0.36, edge=0.3)
            p.box("frogbelly", hand + way * 1.05, (0.62, 0.5, 0.62), (0, a + 45, 0), edge=0.6)
    # its leaf
    stem = p.path(((3.3, -3.0, -6.6), (3.6, 0.6, -6.6), (3.5, 3.6, -6.0), (1.6, 5.5, -5.7)), 7)
    tube(p, "lilypad", stem, [0.3] * 8, 6, (0, 0, -1), tone=lambda r, i: -0.12)
    m = turned(10, 0, -9)
    top = np.array((0.9, 5.7, -5.9))
    leaf = lambda r, y, n=12: [top + m @ np.array((math.sin(a) * r * (1 - 0.1 * math.cos(2 * a)), y - 0.35 * (r / 3.6) ** 2 * math.cos(3 * a), -math.cos(a) * r)) for a in np.linspace(0, 2 * math.pi, n, False)]  # noqa: E731
    veins = lambda picture, spot: picture + 30.0 * ((np.degrees(np.arctan2(spot[..., 0] - top[0], top[2] - spot[..., 2])) % 60 < 7) | (np.linalg.norm(spot - top, axis=-1) > 3.35))[..., None]  # noqa: E731
    rows = [leaf(3.7, -0.7), leaf(2.2, 0.05), leaf(0.02, 0.35)]
    skin(p, "lilypad", rows, span=(0.95, 0.72), paint=veins)
    skin(p, "lilypad", [[q - (0, 0.08, 0) for q in row] for row in rows[::-1]], span=(0.6, 0.4), paint=veins)
    for x, z, r in ((-1.6, -1.2, 0.5), (1.4, -1.8, 0.4), (0.4, 1.7, 0.45), (-2.4, 0.7, 0.35)):
        p.box("snowball", top + m @ (x, 0.25 - 0.06 * (x * x + z * z), z), (r, r * 0.7, r), (0, 45, 0), light=9, edge=0.2)
    light = wings3d_kit.sparkle("#ffffff", "#c8ff50")
    for i, at in enumerate(((-5.0, 0.4, -5.8), (4.7, 1.9, -7.4), (-1.2, 7.8, -6.2), (4.3, -6.0, -6.8))):
        for turn in (0, 90):
            p.picture(light[i * 2 :] + light[: i * 2], at, (1.3, 1.3, 0.0), (0, turn + 45, 0), light=15)
    head = Piece(808, "#04240c")
    frog_head(head, np.zeros(3))
    friend(p, head, (0, 0.95, -5.1), 0.95)
    return behind(p)


RUNES = tuple(tuple(q.split("/")) for q in ("x...x/xx..x/x.x.x/x..xx/x...x/..x../..x..", "..x../.x.x./x...x/..x../..x../xxxxx/..x..", "xxxx./x...x/x...x/xxxx./x.x../x..x./x...x", "x.x.x/x.x.x/.xxx./..x../.x.x./x...x/x...x"))


def link(tones=("#1c2838", "#8ca8c8", "#e0f0ff")):
    """One link of a chain."""
    image = pixels_of((".mmmmm.", "mhhhhmd", "mh...md", "md...md", "mddddmd", ".ddddd."), {"m": tones[1], "h": tones[2], "d": tones[0]})
    return image


def haunted_lantern():
    """A ghost that lives in an old lantern of iron and blue glass. Its chain is open, for it has the key; its fire burns on
    below it."""
    p = Piece(809, "#0c1c44")
    straps(p, "band", "silver")

    def ring(y, r, n=8, **more):
        return around(y, r, 2.0, n, (0, -3.75), long=0.92, **{"spin": 22.5, **more})

    skin(p, "wrought", [ring(-12.3, 2.7), ring(-11.9, 4.0), ring(-10.7, 4.0), ring(-10.2, 3.4), ring(-9.7, 3.4)], lids="az", span=(0.6, 0.3), tone=lambda r, i: 0.05 * (-1) ** i)
    skin(p, "wrought", [ring(-3.9, 3.35), ring(-3.5, 3.45), ring(-3.2, 4.05), ring(-2.4, 4.05), ring(-2.1, 3.6)], span=(0.62, 0.36), tone=lambda r, i: 0.05 * (-1) ** i)
    skin(p, "wrought", [ring(-2.1, 3.6), ring(-3.9, 3.3)], span=(0.35, 0.6), light=5)
    for y, r in ((-11.9, 4.02), (-10.7, 4.02), (-3.2, 4.07), (-2.4, 4.07)):
        rope(p, "silver", ring(y, r), 0.3, 0.3, closed=True, edge=0.9)
    low, high = ring(-9.8, 3.4), ring(-3.8, 3.4)
    for i in range(8):
        rope(p, "wrought", (low[i], high[i]), 0.55, 0.55, (0, 0, -1), edge=0.9)
        for y in (-9.6, -4.0):
            p.box("silver", np.array(low[i]) * (1, 0, 1) + (0, y, 0), (0.85, 0.5, 0.85), (0, 45 * i + 22.5, 0), edge=0.8)
        a, b = np.array(high[i]) - (0, 1.9, 0), np.array(high[(i + 1) % 8]) - (0, 1.9, 0)
        rope(p, "wrought", (a, (a * 3 + b) / 4 + (0, 1.0, 0), (a + b) / 2 + (0, 1.7, 0), (a + b * 3) / 4 + (0, 1.0, 0), b), 0.3, 0.36, unit((a + b) / 2 * (1, 0, 1) + (0, 0, 3.75)), edge=0.7)
        corner = np.array(ring(-2.3, 4.0)[i])
        out = unit((corner[0], 0, corner[2] + 3.75))
        if corner[2] < -2.4:
            p.horn(["wrought", "wrought", "silver"], (corner, corner + out * 0.75 + (0, 0.7, 0), corner + out * 0.55 + (0, 2.3, 0)), 0.8, 0.18, 4)
        _, m, *_ = spread([ring(-11.9, 4.0)[(i + 1) % 8], ring(-11.9, 4.0)[i], ring(-10.7, 4.0)[i], ring(-10.7, 4.0)[(i + 1) % 8]])
        middle = (np.array(ring(-11.3, 4.0)[i]) + ring(-11.3, 4.0)[(i + 1) % 8]) / 2
        if middle[2] < -1:
            p.picture(pixels_of(RUNES[i % 4], {"x": "#a0f4ff"}), middle + m[:, 2] * 0.08, (0.8, 1.05, 0.0), m, sides="s", light=15)
    glass(p, [ring(-9.7, 3.25), ring(-3.8, 3.25)], "#90dcff", 24, 16, 9)
    # its fire
    for turn in (0, 60, 120):
        fire = fox_fire(12, 20, 16, ("#ffffff", "#c4fbff", "#5cd8ff", "#2c80ff"))
        k = turn // 12
        p.picture(fire[k:] + fire[:k], (0, -6.9, -3.75), (4.9, 5.9, 0.0), (0, turn, 0), light=15)
    skin(p, "slate", [ring(-9.9, 1.8, 7), ring(-9.0, 1.3, 7), ring(-8.6, 0.5, 7)], lids="z", span=(0.9, 0.5), light=7)
    # the ghost: its body and the end of it in the fire
    glow = ("#58c8ff", lambda x, y, z: np.clip((-1.0 - y) * 0.3, 0, 1) * 0.8)
    line = p.path(((0, -0.4, -4.7), (0, -2.6, -4.2), (0.9, -4.6, -3.6), (-0.6, -6.4, -3.7), (0.5, -8.2, -3.9)), 8)
    tube(p, "shroud", line, [(2.5, 2.1), (2.35, 2.0), (1.95, 1.7), (1.3, 1.2), (0.9, 0.85), (0.66, 0.62), (0.48, 0.45), (0.3, 0.3), (0.08, 0.08)], 10, (0, 0, -1), 2.2, "z", light=9, paint=coat_of([glow], 220))
    for spots in (((-1.9, -1.0, -5.2), (-3.0, -0.6, -6.1), (-2.7, -1.5, -7.2), (-2.6, -2.6, -7.6)), ((1.9, -1.0, -5.2), (3.6, -0.6, -6.0), (4.6, 0.9, -6.5))):
        tube(p, "shroud", spots, [0.95, 0.85, 0.72, 0.6][: len(spots)], 7, (0, 1, 0.3), 2.3, "z", light=6, paint=coat_of([], 220))
    # the key in its hand
    hand = np.array((4.7, 1.3, -6.7))
    m = turned(0, 24, 18)
    rope(p, "gold", (hand - m @ (0, 0.9, 0), hand + m @ (0, 2.6, 0)), 0.5, 0.5, m[:, 2], edge=0.9, light=4)
    rope(p, "gold", [hand + m @ (0, 3.4, 0) + m @ np.array((math.sin(a), math.cos(a), 0)) * 0.95 for a in np.linspace(0, 2 * math.pi, 8, False)], 0.45, 0.5, m[:, 2], True, edge=0.9, light=4)
    for y, long in ((2.1, 1.2), (1.2, 0.95)):
        p.box("gold", hand + m @ (0.25 + long / 2, 3.4 - y - 3.4 + 0.45, 0), (long, 0.42, 0.42), m, edge=0.8, light=4)
    p.gem(hand + m @ (0, 3.4, 0), 0.8, m, "azure", light=14)
    # the chain that did not hold it
    chain = p.path(((-4.3, -4.6, -5.6), (-2.4, -7.4, -7.6), (0.6, -8.6, -7.9), (2.6, -7.4, -7.6), (4.2, -6.4, -6.2), (4.5, -7.6, -5.4)), 13)
    ring_ = link()
    for i, (a, b) in enumerate(zip(chain, chain[1:])):
        m = along(b - a, (0, 0, -1)) @ turned(0, 90 * (i % 2) + 20, 0) @ turned(0, 0, 90)
        p.picture(ring_, (a + b) / 2, (float(np.linalg.norm(b - a)) * 1.5, 0.95, 0.22), m, sides="ns", light=2)
    lock_at = chain[0] + (-0.1, -1.0, -0.3)
    m = turned(0, 32, 8)
    p.box("gold", lock_at + m @ (0, -0.75, 0), (1.9, 1.6, 0.8), m, edge=0.9)
    p.box("inkblack", lock_at + m @ (0, -0.7, -0.42), (0.4, 0.7, 0.1), m, edge=0)
    rope(p, "silver", [lock_at + m @ np.array(q) for q in ((0.6, 0.0, 0), (0.6, 1.2, 0), (0.2, 1.65, 0), (-0.4, 1.6, 0), (-0.7, 1.1, 0))], 0.34, 0.34, m[:, 2], edge=0.8)
    wisp = fox_fire(tones=("#ffffff", "#c4fbff", "#5cd8ff", "#2c80ff"))
    for i, at in enumerate(((-5.2, 1.8, -5.8), (5.2, -4.0, -6.8))):
        for turn in (45, 135):
            p.picture(wisp[5 * i + 3 :] + wisp[: 5 * i + 3], at, (1.8 - 0.2 * i, 2.7 - 0.3 * i, 0.0), (0, turn, 0), light=15)
    # its head
    head = Piece(810, "#24487c")
    blush = ("#ff9cc4", lambda x, y, z: np.clip(1.5 - np.hypot((np.abs(x) - 1.85) / 0.66, (y + 0.35) / 0.42), 0, 1) * (z < -1.6))
    rows = [around(y, r, 2.3, 12) for y, r in ((-2.2, 2.35), (-0.8, 2.8), (0.6, 2.85), (1.9, 2.35), (2.8, 1.35), (3.1, 0.5))]
    skin(head, "shroud", rows, lids="az", span=(0.85, 0.55), paint=coat_of([blush], 220), light=6)
    solid(head, (0, 0.2, 0), (3.6, 3.8, 3.6), mat="shroud")
    curl = head.path(((0, 2.7, 0.1), (0.1, 3.9, 0.3), (1.0, 4.6, 0.2), (1.9, 4.0, -0.1), (1.6, 3.3, -0.2)), 6)
    tube(head, "shroud", curl, [1.0, 0.8, 0.6, 0.45, 0.34, 0.24, 0.1], 7, (0, 0, -1), light=7, paint=coat_of([("#58c8ff", lambda x, y, z: np.clip(x - 0.8, 0, 1) * 0.5)], 220))
    eyes(head, (1.12, 0.75, -2.68), 1.5, gaze(7, 9, "#38a0ff", "#0c1430", bright=0.2), (0, -15, 0), light=8)
    mouth = pixels_of(("xx....xx", "xxxxxxxx", "xwxxxxwx", ".xxrrxx.", "..xrrx..", "...rr..."), {"x": "#0c1430", "r": "#ff6c94", "w": "#ffffff"})
    head.picture(mouth, (0, -0.75, -2.92), (1.75, 1.3, 0.16), sides="n", light=5)
    for s in (-1, 1):
        head.box("inkblack", (s * 1.35, 1.95, -2.36), (0.95, 0.24, 0.24), (-14, 0, s * 16), edge=0)
    friend(p, head, (0, 1.35, -5.0), 0.95)
    return behind(p)


def maple(tones=("#8c1c08", "#e04c14", "#ffa03c")):
    """A leaf of a maple in autumn."""
    rows = ("....x....", "...xhx...", "x..xhx..x", "xx.xhx.xx", ".xhhhhhx.", "xhhhhhhhx", ".xxhhhxx.", "..x.d.x..", "....d....")
    return pixels_of(rows, {"x": tones[1], "h": tones[2], "d": tones[0]})


def hanging(p, mat, spots, wide, metal="gold", drop=1.0, face=(0, 0, -1)):
    """A strap with a buckle that hangs loose."""
    rope(p, mat, spots, wide, 0.32, face, edge=0.6)
    a, b = np.array(spots[-2]), np.array(spots[-1])
    p.box(metal, a + (b - a) * 0.35 * drop, (wide + 0.5, 0.95, 0.5), along(b - a, face), edge=0.9)
    p.box(mat, a + (b - a) * 0.35 * drop, (wide * 0.55, 0.45, 0.62), along(b - a, face), edge=0.3)


def rolled(p, mat, core, a, b, r, **more):
    """A roll of cloth or paper: at its ends one sees how it is wound up."""
    a, b = np.array(a, float), np.array(b, float)
    tube(p, mat, [a, a + (b - a) * 0.5, b], [r * 0.97, r, r * 0.97], 10, (0, 0.2, 1), lids="", tone=lambda q, i: 0.05 * (-1) ** i, **more)
    size = max(5, round(r * 8))
    image = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    c = (size - 1) / 2
    for y in range(size):
        for x in range(size):
            d, g = math.hypot(x - c, y - c), math.atan2(y - c, x - c) / 2 / math.pi
            if d <= c + 0.35:
                image.putpixel((x, y), rgb(core[0] if (d / 1.9 + g) % 1 < 0.42 else core[1]) + (255,))
    way = unit(b - a)
    for end, out in ((a, -way), (b, way)):
        p.picture(image, end + out * 0.02, (2 * r, 2 * r, 0.0), along((0, 1, 0.02), out), sides="s")


def explorer_pack():
    """A fox that has seen the world: a rucksack with a compass, a rolled map, a lantern, a rope and a red blanket, leaves of
    the autumn on it. It wears the goggles of a pilot."""
    p = Piece(811, "#241008")
    straps(p, metal="brass")

    def ring(y, r, n=16, **more):
        return around(y, r, 3.4, n, (0, -3.2), long=0.8, **more)

    skin(p, "rucksack", [ring(-11.6, 3.2), ring(-11.2, 3.8), ring(-8.0, 4.15), ring(-4.6, 3.95), ring(-2.9, 3.6)], lids="a", span=(0.85, 0.5), tone=lambda r, i: 0.03 * (-1) ** i)
    skin(p, "rucksack", [ring(-2.9, 3.6), ring(-4.2, 3.3)], span=(0.35, 0.6))
    solid(p, (0, -7.4, -3.2), (6.4, 7.4, 5.0))
    plate(p, "inkblack", ring(-4.1, 3.35)[::-1])
    rope(p, "leather", ring(-2.85, 3.62), 0.5, 0.55, closed=True, edge=0.8)
    # seams and corners of leather
    rope(p, "leather", ring(-10.9, 3.95), 0.36, 0.8, closed=True, edge=0.8)
    for g in (-46, 46):
        rope(p, "leather", [ring(y, r + 0.08, 1, spin=g)[0] for y, r in ((-10.9, 3.88), (-8.0, 4.15), (-4.6, 3.95), (-2.9, 3.62))], 0.7, 0.36, (math.sin(math.radians(g)), 0, -1), edge=0.7)
    # the pocket with its compass
    pocket = lambda y, r: around(y, r, 3.6, 12, (0, -5.9), long=0.62)  # noqa: E731
    skin(p, "rucksack", [pocket(-10.9, 2.3), pocket(-10.5, 2.75), pocket(-7.4, 2.75), pocket(-6.9, 2.4)], lids="az", span=(0.95, 0.6), tone=lambda r, i: 0.05)
    solid(p, (0, -8.8, -5.9), (4.4, 3.2, 2.4))
    lid = [[(x, y, z) for x in (-2.9, -1.0, 1.0, 2.9)] for y, z in ((-6.7, -5.0), (-6.75, -7.4), (-7.3, -7.95), (-8.5, -8.05))]
    skin(p, "leather", lid[::-1], False, span=(0.8, 0.5), sides="ns", thick=0.25)
    p.round("brass", (0, -8.6, -8.05), 1.5, 0.75, (90, 0, 0))
    face = compass()
    p.picture(face, (0, -8.6, -8.55), (2.4, 2.4, 0.1), sides="n", light=7)
    rope(p, "gold", [(math.sin(a) * 1.35, -8.6 + math.cos(a) * 1.35, -8.5) for a in np.linspace(0, 2 * math.pi, 8, False) + math.pi / 8], 0.36, 0.5, (0, 0, -1), True, edge=0.8)
    p.box("gold", (0, -7.0, -8.35), (0.8, 0.5, 0.5), edge=0.7)
    # straps that hang from its open lid
    for s in (-1, 1):
        hanging(p, "leather", ((s * 2.6, -2.8, -6.2), (s * 2.7, -3.6, -6.75), (s * 2.95, -6.6, -6.95)), 0.95)
    # the blanket: behind the bag, where a leg that swings back does not reach it
    low, back, thick = -11.1, -6.6, 1.2
    rolled(p, "cherrywool", ("#700818", "#e8505c"), (-5.0, low, back), (5.0, low, back), thick, paint=coat_of([("#ffffff", lambda x, y, z: (np.abs(np.abs(np.abs(x) - 4.0) - 0.42) < 0.17) * 1.0)], 135))
    for s in (-1, 1):
        rope(p, "leather", [(s * 2.4, low + math.cos(a) * (thick + 0.13), back - math.sin(a) * (thick + 0.13)) for a in np.linspace(0, 2 * math.pi, 10, False)], 0.85, 0.3, (s, 0, 0), True, edge=0.7)
        p.box("gold", (s * 2.4, low + 0.2, back - thick - 0.2), (1.15, 0.8, 0.3), edge=0.8)
    # the map, a coil of rope, the lantern
    a, b = np.array((3.0, -6.4, -4.4)), np.array((4.9, 4.2, -4.6))
    rolled(p, "parchment", ("#8c5c20", "#fce4b0"), a, b, 0.92)
    way = unit(b - a)
    p.round("cherry", a + way * 8.0, 1.0, 0.7, along(way, (0, 0, -1)))
    p.box("gold", a + way * 8.0 + (0.1, 0, -1.0), (0.7, 0.7, 0.4), along(way, (0, 0, -1)) @ turned(0, 0, 45), edge=0.6)
    rope(p, "leather", ((4.35, -5.4, -4.9), (4.2, -5.2, -5.3), (3.2, -5.0, -5.6)), 0.7, 0.3, (0, 0, -1), edge=0.7)
    coil = np.array((-3.85, -7.0, -5.3))
    k = along((0, 1, 0), (-0.8, 0, -0.6))
    for i, r in enumerate((1.75, 1.5, 1.7)):
        rope(p, "straw", [coil + k @ np.array((math.sin(a) * r, math.cos(a) * r, 0.36 * i - 0.1)) for a in np.linspace(0, 2 * math.pi, 9, False) + 0.3 * i], 0.42, 0.42, k[:, 2], True, edge=0.8)
    rope(p, "leather", (coil + k @ (0, 2.3, 0.2), coil + k @ (0, 1.0, 0.75)), 0.6, 0.3, k[:, 2], edge=0.6)
    rope(p, "copper", ((3.7, -4.4, -5.6), (4.4, -4.0, -6.9), (4.4, -4.5, -7.4)), 0.34, 0.34, (1, 0, 0), edge=0.8)
    lantern(p, (4.4, -4.7, -7.3), 1.45)
    # leaves
    for (x, y, z), size, turn, out, tones in (((0.4, -4.9, -6.62), 2.1, 24, (0.05, 0.15, -1), ("#8c1c08", "#f05818", "#ffb04c")), ((0.3, -10.9, -7.95), 1.9, 150, (0.1, 0.3, -1), ("#a05408", "#ffb81c", "#fff080")), ((-3.7, -9.2, -6.0), 1.8, -40, (-0.6, 0.2, -0.8), ("#7c1010", "#d8242c", "#ff8068"))):
        p.picture(maple(tones), (x, y, z), (size, size, 0.0), along((math.sin(math.radians(turn)), math.cos(math.radians(turn)), 0.01), -np.array(out)), sides="ns", light=3)
    # the fox: neck, scarf, paws
    white = ("#ffffff", lambda x, y, z: ((z < -4.6) & (np.abs(x) < 1.4)) * 1.0)
    tube(p, "ginger", [(0, -4.4, -3.6), (0, -2.4, -4.0), (0, -0.4, -4.7)], [(2.1, 1.8), (1.95, 1.7), (1.5, 1.4)], 10, (0, 0, 1), 2.3, "a", paint=coat_of([white], 135))
    for spots in (((-1.5, -2.4, -4.4), (-2.2, -1.9, -5.6), (-1.9, -2.5, -6.6)), ((1.5, -2.4, -4.4), (2.0, -1.9, -5.6), (1.5, -2.5, -6.7))):
        tube(p, "inky", spots, [0.78, 0.72, 0.64], 7, (0, 1, 0), 2.3)
        orb(p, "inky", np.array(spots[-1]) + (0, -0.05, -0.25), (0.88, 0.62, 0.85), 8, 4, 2.4)
    ring_ = [(math.sin(a) * 2.15, -0.75 - 0.35 * math.cos(a), -4.6 - math.cos(a) * 1.95) for a in np.linspace(0, 2 * math.pi, 12, False)]
    rope(p, "cherryred", ring_, 1.15, 0.75, (0, 1, -0.2), closed=True, edge=0.5)
    p.box("cherryred", (-1.5, -1.3, -6.3), (1.2, 1.3, 0.8), (0, 25, -12), edge=0.6)
    for path in (((-1.6, -1.5, -6.5), (-2.5, -2.6, -7.0), (-3.6, -3.0, -6.6), (-5.0, -2.6, -6.4)), ((-1.5, -1.7, -6.6), (-1.7, -3.2, -7.3), (-2.3, -4.6, -7.5))):
        path = p.path(path, 4)
        for i, (a, b) in enumerate(zip(path, path[1:])):
            p.box("cherryred", (a + b) / 2, (1.15, float(np.linalg.norm(b - a)) + 0.12, 0.3), along(b - a, (-0.2, 0.3, -1)), tone=0.06 * (-1) ** i, edge=0.4)
    p.part = "ogon"
    tip = ("#ffffff", lambda x, y, z: np.clip((y - 3.1) * 1.6, 0, 1))
    tail = p.path(((-2.0, -3.4, -3.9), (-4.4, -2.0, -4.6), (-6.2, 0.4, -4.9), (-6.2, 3.2, -4.8), (-4.9, 5.4, -4.7)), 8)
    tube(p, "ginger", tail, [0.7, 0.95, 1.3, 1.6, 1.75, 1.7, 1.4, 0.9, 0.12], 9, (0, 0, -1), 2.2, paint=coat_of([tip], 135))
    for i, turn in ((3, 30), (4, -40), (5, 35)):
        way = unit(tail[i + 1] - tail[i - 1])
        p.slice(lock(1.6, 2.2, ("#e07418", "#ffb85c", "#ffe0a8")), tail[i] + unit(np.cross(way, (0, 0, 1))) * math.copysign(1.1, turn), way + unit(np.cross(way, (0, 0, 1))) * math.copysign(0.7, turn), (0, 0, -1), 0.0, sides="ns")
    head = Piece(812, "#3c1404")
    fox_head(head, np.zeros(3))
    goggles(head, np.array((0, 2.05, -1.75)), turned(34, 0, 0))
    friend(p, head, (0, 1.75, -5.3), 0.92)
    return behind(p)


def compass(size=11):
    """The face of a compass: white, a rose of four winds, a needle red and blue."""
    image, c = Image.new("RGBA", (size, size), (0, 0, 0, 0)), (size - 1) / 2
    for y in range(size):
        for x in range(size):
            u, v = x - c, y - c
            if math.hypot(u, v) <= c + 0.4:
                star_ = abs(u) * abs(v) < 1.1 and abs(u) + abs(v) < c - 0.4
                image.putpixel((x, y), rgb("#c89850" if star_ else "#fff8e0") + (255,))
    for t in np.linspace(-c + 1.2, c - 1.2, 16):
        image.putpixel((round(c + t * 0.6), round(c - t * 0.8)), rgb("#e02020" if t > 0 else "#2458c8") + (255,))
    image.putpixel((round(c), round(c)), rgb("#3c2008") + (255,))
    return image


def goggles(p, at, m, r=1.15):
    """Goggles of a pilot, pushed up on a brow; they look along -z of m."""
    for s in (-1, 1):
        k = m @ turned(0, -16 * s, 0)
        middle = at + m @ (s * 1.35, 0, 0)
        p.round("brass", middle, r + 0.28, 0.9, k @ turned(90, 0, 0))
        ring = [middle + k @ np.array((math.sin(a) * (r + 0.05), math.cos(a) * (r + 0.05), -0.55)) for a in np.linspace(0, 2 * math.pi, 8, False) + math.pi / 8]
        rope(p, "copper", ring, 0.34, 0.4, k[:, 2], True, edge=0.8)
        pane = Image.new("RGBA", (9, 9), (0, 0, 0, 0))
        for y in range(9):
            for x in range(9):
                if math.hypot(x - 4, y - 4) < 4.4:
                    gleam = x + y in (5, 6, 9)
                    pane.putpixel((x, y), rgb("#ffffff" if gleam else "#38c8f0" if y < 5 else "#1c80c8") + (255,))
        p.picture(pane, middle + k @ (0, 0, -0.5), (2 * r - 0.1, 2 * r - 0.1, 0.1), k, sides="n", light=9)
        rope(p, "leather", (middle + m @ (s * 1.2, 0, 0.1), middle + m @ (s * 1.75, -0.1, 1.2), middle + m @ (s * 1.75, -0.3, 2.9)), 0.36, 0.8, m[:, 1], edge=0.6)
    p.box("brass", at + m @ (0, 0, -0.2), (0.9, 0.4, 0.5), m, edge=0.8)


def bamboo_basket():
    """A panda in a basket of woven bamboo: fresh stalks, a red lantern of paper that swings, steamed buns for the way."""
    p = Piece(813, "#1c140c")
    straps(p, "glossy")

    def ring(y, r, n=16, **more):
        return around(y, r, 3.0, n, (0, -3.6), long=0.86, **more)

    skin(p, "basket", [ring(-11.8, 3.1), ring(-11.2, 3.5), ring(-7.6, 4.05), ring(-3.0, 4.2)], lids="a", span=(0.95, 0.6))
    skin(p, "basket", [ring(-3.0, 4.05), ring(-4.3, 3.8)], span=(0.4, 0.7))
    solid(p, (0, -7.6, -3.6), (6.0, 7.0, 5.2))
    plate(p, "inkblack", ring(-4.2, 3.85)[::-1])
    for i in range(20):  # a plait around its edge
        g = 18 * i
        a, b = np.array(ring(-3.35, 4.2, 1, spin=g - 13)[0]), np.array(ring(-2.55, 4.2, 1, spin=g + 13)[0])
        rope(p, "straw" if i % 2 else "basket", (a, b), 0.62, 0.62, unit((a + b) / 2 - (0, -3, -3.6)), edge=0.7)
    for y, r in ((-11.0, 3.62), (-5.9, 4.14)):
        rope(p, "glossy", ring(y, r), 0.36, 0.7, closed=True, edge=0.8)
    for g in (-58, 58):
        rope(p, "straw", [ring(y, r + 0.1, 1, spin=g)[0] for y, r in ((-11.4, 3.5), (-7.6, 4.05), (-3.2, 4.2))], 0.6, 0.4, (math.sin(math.radians(g)), 0, -1), edge=0.8)
    # a red cloth with a golden seal
    cloth = [[(x * k, y, z) for x in (-2.7, -0.9, 0.9, 2.7)] for y, z, k in ((-2.4, -6.2, 1.0), (-2.45, -7.35, 1.0), (-3.2, -7.65, 0.98), (-6.2, -7.6, 0.72), (-8.6, -7.55, 0.36), (-9.6, -7.5, 0.1))]
    skin(p, "berry", cloth[::-1], False, span=(0.6, 0.4), sides="ns", tone=lambda r, i: (0, 0.06, 0)[i])
    edge = [np.array(row[0]) for row in cloth[2:]] + [np.array(row[-1]) for row in cloth[:1:-1]]
    rope(p, "gold", [q + (0, 0, -0.06) for q in edge], 0.36, 0.3, (0, 0, -1), edge=0.8)
    p.round("gold", (0, -5.4, -7.75), 1.5, 0.4, (90, 0, 0))
    seal = pixels_of(("..xx.xx..", ".x..x..x.", "x.xxxxx.x", "x...x...x", ".xxxxxxx.", "x...x...x", "x..x.x..x", ".xx...xx.", "..xxxxx.."), {"x": "#b01424"})
    p.picture(seal, (0, -5.4, -7.98), (2.0, 2.0, 0.0), sides="n", light=4)
    tail = np.array((0, -9.6, -7.55))
    p.box("gold", tail + (0, -0.2, 0), (0.62, 0.62, 0.62), (0, 45, 0), edge=0.7)
    for turn in (0, 60, 120):
        p.slice(lock(0.9, 2.0, ("#a01024", "#e03040", "#ff8080"), 3), tail + (0, -0.4, 0), (0, -1, 0), turned(0, turn, 0) @ (0, 0, 1), 0.0, sides="ns")
    # bamboo
    for (x, z), high, bend, r in (((-3.0, -3.0), 7.8, -1.6, 0.62), ((-2.0, -4.3), 5.4, -2.0, 0.5), ((-3.4, -4.4), 3.6, -1.6, 0.5)):
        foot = np.array((x, -4.2, z))
        tip = np.array((x + bend, high, z - 0.6))
        spots = [foot + (tip - foot) * t for t in np.linspace(0, 1, 5 if high > 5 else 4)]
        bamboo(p, spots, r, ((tip, (-0.6, 1, -0.2)), (tip, (0.5, 1, -0.3)), (spots[-2], (-1, 0.5, -0.3)), (spots[-2], (0.6, 0.8, -0.5))))
    # steamed buns in the arms' reach
    for x, z, turn in ((-3.5, -6.9, 20), (3.6, -6.8, -30)):
        at = np.array((x, -1.6, z))
        orb(p, "snowball", at, (1.05, 0.8, 1.0), 10, 4, 2.1, span=(0.75, 0.45))
        for k in range(5):
            a = math.radians(72 * k + turn)
            p.box("snowball", at + (math.sin(a) * 0.36, 0.72, -math.cos(a) * 0.36), (0.3, 0.36, 0.6), (0, -72 * k - turn, 0), edge=0.3)
        p.box("cherryred", at + (0, 0.86, 0), (0.34, 0.3, 0.34), (0, 45, 0), edge=0.2, light=4)
    # the panda: its body, its paws on the edge
    black = ("#1a1a26", lambda x, y, z: (y > -2.6) * 1.0)
    tube(p, "plush", [(0, -4.6, -3.7), (0, -2.6, -3.9), (0, -0.6, -4.5)], [(2.7, 2.2), (2.5, 2.1), (1.9, 1.7)], 11, (0, 0, 1), 2.3, "a", paint=coat_of([black], 215))
    for s in (-1, 1):
        tube(p, "inky", [(s * 1.8, -2.0, -4.6), (s * 2.6, -1.6, -5.8), (s * 2.0, -2.0, -7.0)], [1.05, 0.98, 0.9], 8, (0, 1, 0), 2.3)
        orb(p, "inky", (s * 1.9, -2.1, -7.3), (1.1, 0.75, 0.95), 9, 4, 2.4)
        for x in (-0.45, 0.45):
            p.box("ashen", (s * 1.9 + x, -2.0, -8.25), (0.36, 0.42, 0.2), edge=0.3)
    # the lantern on its pole
    p.part = ""
    pole = p.path(((3.0, -4.2, -3.4), (3.9, 2.6, -3.9), (5.0, 5.8, -4.8), (6.6, 6.2, -5.8)), 6)
    tube(p, "bamboo", pole, [0.4, 0.38, 0.36, 0.33, 0.3, 0.27, 0.24], 6, (0, 0, -1), tone=lambda r, i: -0.1)
    for i in (2, 4):
        p.round("bamboo", pole[i], 0.48, 0.32, along(pole[i + 1] - pole[i - 1], (0, 0, -1)), tone=0.2)
    p.part = "ogon"
    hook = pole[-1]
    rope(p, "gold", (hook + (0, 0.1, 0), hook + (0, -1.2, 0)), 0.22, 0.22, (0, 0, -1), edge=0.6)
    at = hook + (0, -3.0, 0)
    ribs = lambda r, i: ("glossy" if i % 2 else "cherryred")  # noqa: E731
    skin(p, ribs, [[at + (q[0], q[1], q[2]) for q in around(y, r, 2.0, 12)] for y, r in ((-1.55, 0.9), (-1.0, 1.55), (0.0, 1.8), (1.0, 1.55), (1.55, 0.9))], span=(0.42, 0.3), light=13)
    solid(p, at, (2.0, 2.4, 2.0))
    for y in (-1.65, 1.65):
        p.round("gold", at + (0, y, 0), 1.0, 0.45, edge=0.8)
    p.box("gold", at + (0, -2.1, 0), (0.42, 0.5, 0.42), (0, 45, 0), edge=0.6)
    for turn in (0, 90):
        p.slice(lock(0.8, 1.9, ("#c88410", "#ffc83c", "#ffeca0"), 3), at + (0, -2.2, 0), (0, -1, 0), turned(0, turn, 0) @ (0, 0, 1), 0.0, sides="ns", light=4)
    head = Piece(814, "#1c1824")
    panda_head(head, np.zeros(3), (2.45, 2.35, 0.6))
    flower(head, (2.0, 2.45, -1.5), 2.3, (0.45, 0.8, -0.75), ("#e85c98", "#ffa8cc", "#ffe4f0"), light=6)
    flower(head, (3.0, 1.75, -1.2), 1.5, (0.8, 0.5, -0.7), ("#f078ac", "#ffc0dc", "#fff4fa"), light=6)
    friend(p, head, (0, 1.75, -5.4), 0.92)
    return behind(p)


def potion(p, at, r, brew, m=None, light=13):
    """A small round bottle with a cork."""
    m = np.eye(3) if m is None else m
    at = np.array(at, float)
    orb(p, brew, at, (r, r * 0.95, r), 8, 5, 2.0, m, light=light, span=(0.95, 0.3))
    p.round("snowball", at + m @ (0, r * 1.15, 0), r * 0.42, r * 0.7, m, light=light - 4)
    p.round("snowball", at + m @ (0, r * 1.5, 0), r * 0.58, r * 0.24, m, light=light - 4)
    p.round("straw", at + m @ (0, r * 1.85, 0), r * 0.4, r * 0.55, m)
    p.box("snowball", at + m @ (-r * 0.42, r * 0.42, -r * 0.78), (r * 0.3, r * 0.42, 0.12), m, light=15, edge=0)


def witch_bag():
    """A black kitten in the bag of a witch: velvet with a moon and stars that glow, potions, a book of spells, a broom."""
    p = Piece(815, "#10062c")
    straps(p, "band")

    def ring(y, r, n=16, **more):
        return around(y, r, 2.3, n, (0, -3.7), long=0.88, **more)

    skin(p, "witchcloth", [ring(-12.0, 2.2), ring(-11.4, 3.4), ring(-9.4, 4.25), ring(-7.0, 4.1), ring(-5.0, 3.3), ring(-4.0, 2.75)], lids="a", span=(0.72, 0.42), tone=lambda r, i: 0.07 * (-1) ** i)
    solid(p, (0, -8.4, -3.7), (5.4, 6.0, 4.8))
    wave = lambda y, k: lambda g: y + k * math.cos(math.radians(g * 4))  # noqa: E731
    skin(p, "witchcloth", [ring(-4.0, 2.75), ring(-3.3, 3.2), ring(wave(-2.3, 0.3), 4.2)], span=(0.95, 0.55), tone=lambda r, i: 0.07 * (-1) ** i)
    skin(p, "iris", [ring(wave(-2.3, 0.3), 4.2), ring(-3.3, 3.1), ring(-4.4, 2.5)], span=(0.35, 0.8))
    rope(p, "gold", ring(wave(-2.25, 0.3), 4.22), 0.36, 0.36, closed=True, edge=0.8)
    # the cord with its tassels
    for y in (-4.25, -3.75):
        rope(p, "gold", ring(y, 2.95), 0.5, 0.48, closed=True, edge=0.8)
    for s, low in ((-1, -5.9), (1, -6.6)):
        line = p.path(((s * 0.5, -4.0, -6.6), (s * 1.6, -4.6, -7.1), (s * 2.2, low, -7.5)), 4)
        rope(p, "gold", line, 0.32, 0.32, (0, 0, -1), edge=0.7)
        p.round("gold", line[-1], 0.5, 0.6, edge=0.8)
        for turn in (0, 90):
            p.slice(lock(1.0, 1.7, ("#c88410", "#ffc83c", "#ffeca0"), 3), line[-1] - (0, 0.2, 0), (0, -1, 0), turned(0, turn, 0) @ (0, 0, 1), 0.0, sides="ns", light=4)
    p.box("gold", (0, -4.0, -6.65), (1.3, 1.1, 0.8), (0, 0, 45), edge=0.9)
    p.gem((0, -4.0, -7.1), 1.0, stone="amethyst", light=14)
    # the moon and stars on it
    p.picture(moon(15), (0.0, -8.6, -7.85), (4.2, 4.2, 0.4), (4, 0, 0), sides="nsewud", light=14)
    sewn = sewn_star()
    for g, y, r, size in ((-44, -7.4, 4.2, 1.5), (-34, -10.6, 3.95, 1.1), (42, -10.4, 4.0, 1.4), (30, -6.4, 3.95, 1.0), (-78, -9.4, 4.3, 1.3), (84, -7.8, 4.25, 1.5), (-66, -5.9, 3.85, 0.9), (66, -10.9, 3.85, 0.9)):
        q = np.array(ring(y, r + 0.08, 1, spin=g)[0])
        out = np.array((math.sin(math.radians(g)), 0.35 if y > -8 else -0.15, -math.cos(math.radians(g))))
        p.picture(sewn, q, (size, size, 0.0), along((0, 1, 0.01), out), sides="s", light=14)
    # potions at its belt
    for x, y, z, r, brew, tilt in ((-3.2, -5.6, -6.2, 0.95, "jade", 14), (-4.5, -6.6, -5.0, 0.8, "ruby", 22), (3.4, -5.5, -6.1, 1.05, "sapphire", -12)):
        potion(p, (x, y, z), r, brew, turned(0, 0, tilt))
        rope(p, "gold", ((x, y + r * 1.3, z), (x * 0.8, -4.0, z + 0.2)), 0.22, 0.22, (0, 0, -1), edge=0.5)
    # the book
    m = along((0.12, 1, 0), (0.92, 0.0, -0.4)) @ turned(0, 0, 8)
    book = np.array((4.55, -9.6, -4.6))
    p.box("glossy", book + m @ (0, 0, 0), (3.1, 3.9, 1.3), m, edge=0.8, sides="nsew")
    p.box("ivory", book + m @ (0.12, 0, 0), (3.0, 3.6, 0.95), m, edge=0.2)
    for z in (-0.6, 0.6):
        p.box("glossy", book + m @ (0, 0, z), (3.3, 4.1, 0.28), m, edge=0.8)
    p.box("glossy", book + m @ (-1.6, 0, 0), (0.3, 4.1, 1.45), m, edge=0.8)
    for x in (-1.3, 1.4):
        for y in (-1.75, 1.75):
            p.box("gold", book + m @ (x, y, 0.7), (0.75, 0.75, 0.25), m, edge=0.8)
    thick_star(p, book + m @ (0.05, 0, 0.7), 1.15, m @ turned(0, 180, 0), deep=0.36, light=13)
    p.box("gold", book + m @ (1.65, 0, 0), (0.3, 0.8, 1.6), m, edge=0.8)
    # the broom
    a, b = np.array((5.4, -8.4, -1.6)), np.array((-6.4, 5.4, -3.4))
    way = unit(b - a)
    m = along(way, (0, 0, -1))
    rope(p, "branch", [a, a + (b - a) * 0.5 + (0.2, 0.2, 0), b], 0.62, 0.62, (0, 0, -1), edge=0.7)
    tube(p, "straw", [b - way * 0.6, b + way * 0.6, b + way * 2.6, b + way * 4.4], [0.55, 0.95, 1.35, 1.15], 9, (0, 0, -1), 2.0, "", tone=lambda r, i: 0.12 * (-1) ** i)
    for g in range(0, 360, 45):
        k = m @ turned(0, g, 0)
        p.slice(lock(1.3, 3.2, ("#a06c30", "#d8a458", "#f4d898"), 3), b + way * 2.4 + k @ (0, 0, 1.0), way + k @ (0, 0, 0.16), k @ (0, 0, 1), 0.0, sides="ns")
    for t in (0.2, 1.0):
        p.round("iris", b + way * t, 0.8 + 0.22 * t, 0.42, m, edge=0.5)
    # magic in the air
    light = wings3d_kit.sparkle("#ffffff", "#c878ff")
    for i, at in enumerate(((5.6, 1.8, -6.2), (-5.2, -2.2, -7.2), (3.6, 6.6, -5.2), (5.4, -5.0, -7.2))):
        for turn in (0, 90):
            p.picture(light[i * 2 :] + light[: i * 2], at, (1.6, 1.6, 0.0), (0, turn + 45, 0), light=15)
    # the kitten: neck, collar with a moon, paws
    tube(p, "inky", [(0, -4.2, -3.8), (0, -2.4, -4.1), (0, -0.5, -4.6)], [(1.9, 1.7), (1.8, 1.6), (1.45, 1.35)], 10, (0, 0, 1), 2.3, "a")
    front = collar(p, "glossy", (0, -1.1, -4.5), 1.85, turned(10, 0, 0), 0.6, 0.7, 12, 0.92)
    p.picture(moon(9), front + (0, -1.0, -0.35), (1.6, 1.6, 0.3), (0, 0, -20), sides="nsewud", light=13)
    for spots in (((-1.4, -2.2, -4.6), (-2.2, -1.5, -5.8), (-2.0, -2.0, -7.2)), ((1.4, -2.2, -4.6), (2.0, -1.5, -5.8), (1.7, -2.0, -7.3))):
        tube(p, "inky", spots, [0.75, 0.68, 0.6], 7, (0, 1, 0), 2.3)
        foot = np.array(spots[-1]) + (0, -0.1, -0.3)
        orb(p, "inky", foot, (0.85, 0.6, 0.85), 8, 4, 2.4)
        for x in (-0.36, 0.36):
            p.box("rosy", foot + (x, -0.1, -0.86), (0.28, 0.32, 0.2), edge=0.2)
    p.part = "ogon"
    tail = p.path(((2.0, -3.4, -4.0), (4.6, -1.6, -5.0), (5.4, 1.8, -5.2), (4.6, 4.6, -5.2), (5.6, 6.2, -5.2), (6.6, 5.2, -5.2)), 10)
    tube(p, "inky", tail, [0.62, 0.62, 0.6, 0.58, 0.56, 0.56, 0.58, 0.6, 0.58, 0.46, 0.2], 7, (0, 0, -1), 2.2)
    rope(p, "gold", [tail[8] + along(tail[9] - tail[7], (0, 0, -1)) @ np.array((math.sin(a) * 0.7, 0, math.cos(a) * 0.7)) for a in np.linspace(0, 2 * math.pi, 8, False)], 0.3, 0.42, unit(tail[9] - tail[7]), True, edge=0.7)
    head = Piece(816, "#0c0820")
    cat_head(head, np.zeros(3), "inky")
    friend(p, head, (0, 1.75, -5.3), 0.92)
    return behind(p)


PIECES = {
    "plecak_maly_smok": (dragon_hoard, "pack"),
    "plecak_aksolotl": (diving_tank, "pack"),
    "plecak_krolik": (magic_hat, "pack"),
    "plecak_zabka": (lily_pond, "pack"),
    "plecak_duszek": (haunted_lantern, "pack"),
    "plecak_lisek": (explorer_pack, "pack"),
    "plecak_panda": (bamboo_basket, "pack"),
    "plecak_czarny_kotek": (witch_bag, "pack"),
}
JOINTS = {
    "plecak_maly_smok": {"glowa": ("friend", spot(0, 0.2, -4.6)), "skrzydlo_p": ("flutter_p", spot(1.5, -2.0, -3.0)), "ogon": ("wag", spot(2.9, -3.0, -4.6))},
    "plecak_aksolotl": {"glowa": ("friend", spot(0, -1.4, -4.4))},
    "plecak_krolik": {"glowa": ("friend", spot(0, 0.2, -4.6)), "ogon": ("wag", spot(-3.4, -2.2, -6.2))},
    "plecak_zabka": {"glowa": ("friend", spot(0, -0.4, -4.4))},
    "plecak_duszek": {"glowa": ("friend", spot(0, -0.6, -4.7))},
    "plecak_lisek": {"glowa": ("friend", spot(0, 0.2, -4.6)), "ogon": ("wag", spot(-2.6, -3.0, -4.2))},
    "plecak_panda": {"glowa": ("friend", spot(0, 0.0, -4.4)), "ogon": ("wag", spot(6.6, 6.2, -5.8))},
    "plecak_czarny_kotek": {"glowa": ("friend", spot(0, 0.2, -4.5)), "ogon": ("wag", spot(2.4, -3.0, -4.2))},
}
