"""The set of the tree of life: bark with moss on it, golden roots around emeralds, branches with leaves instead of horns."""

import math

import numpy as np
from PIL import Image

from gear3d_kit import MATERIALS, Piece, ramp, rgb, turned, unit
from gear3d_parts import CAPE_JOINTS, drape, falling_petals, flower, plume
from wings3d import firefly

MATERIALS.update({
    "bark": (("#22130a", "#402614", "#623e20", "#865a30", "#b0804a", "#e4bc80"), "wood", 0.2, 0.45),
    "sprout": (("#4a2c10", "#7a4c1c", "#a8702c", "#d09848", "#eac480", "#fff0c8"), "wood", 0.2, 0.45),
    "moss": (("#10360e", "#1f5c18", "#358a20", "#5cb430", "#98dc50", "#e4ffa4"), "leafy", 0.2, 0.3),
    "canopy": (("#0c4420", "#147030", "#28a040", "#54cc50", "#9cf070", "#f0ffb8"), "leafy", 0.25, 0.3),
    "emerald": (("#005830", "#009850", "#14d070", "#58f8a0", "#b4ffd0", "#f4fff8"), "cut", 0.2, 0.25),
    "toadstool": (("#7c0c14", "#b81a1c", "#ec3428", "#ff6c50", "#ffb09c", "#ffffff"), "plain", 0.2, 0.4),
    "stem": (("#8c7858", "#b8a27c", "#dccaa4", "#f4e8cc", "#fffaec", "#ffffff"), "plain", 0.3, 0.3),
})
DARK = "#140c04"
DEEP, FRESH, LIME = ("#0f5428", "#1a8034", "#3cac3c"), ("#1c7a30", "#30ac44", "#84d850"), ("#58a428", "#94d43c", "#dcf878")
DAISY = ("#f4f0e4", "#ffffff", "#e4dcc8")


def leaf(rnd, length, width, colours=None, **more):
    """A leaf with a saw edge and veins."""
    look = {"skew": 0.3, "power": 1.4, "blunt": 1.15, "slits": 0, "barb": 3, "root": 0.18, "step": 4 if length > 3.5 else 3, "shaft": "#d8f088"}
    return plume(rnd, length, width, colours or rnd.choice((DEEP, FRESH, FRESH, LIME)), "#0c3414", "#f4ffb8", **{**look, **more})


def twigs(p, at, way, size=2.6, n=4, face=(0, 0, 1), pair=False, spread=0.9, sides="ns"):
    """A tuft of leaves that opens around `way`."""
    way, rnd = unit(way), p.rnd
    x = unit(np.cross(way, face))
    y = np.cross(x, way)
    for i in range(n):
        a = 2 * math.pi * i / n + rnd.uniform(-0.3, 0.3)
        out = way * (0.9 if i else 1.4) + (x * math.cos(a) + y * math.sin(a) * 0.7) * spread * (1 if i else 0.2)
        k = size * rnd.uniform(0.8, 1.15)
        p.slice(leaf(rnd, k, k * 0.56), at, out, np.cross(out, x * math.sin(a) - y * math.cos(a) + face * np.array(0.4)), 0.25, sides=sides, pair=pair, lift=12, light=3)


def limb(p, points, wide, thin, n=6, mat="bark", tufts=(), side=(), pair=False):
    """A branch: tufts are (t, way, size, leaves), side branches (t, way, length)."""
    spots = p.path(points, 24)
    p.horn(mat, tuple(spots[:: 24 // n]), wide, thin, pair=pair, tip=True)
    for t, way, long in side:
        a, way = spots[round(t * 24)], unit(way)
        p.horn(mat, (a, a + way * long * 0.5 + (0, long * 0.08, 0), a + way * long + (0, long * 0.3, 0)), wide * 0.5, thin * 0.7, 2, pair)
        twigs(p, a + way * long + (0, long * 0.3, 0), way + np.array((0, 0.6, 0)), 2.7, 4, pair=pair)
    for t, way, size, count in tufts:
        twigs(p, spots[round(t * 24)], way, size, count, pair=pair)
    return spots


def toadstool(p, at, size, up=(0, 1, 0), pair=False):
    """A red mushroom with white dots."""
    from gear3d_kit import along

    m, at = along(unit(up), (0, 0, 1)), np.array(at, float)
    p.box("stem", at + m @ (0, 0.6 * size, 0), (0.62 * size, 1.3 * size, 0.62 * size), m, pair)
    p.box("toadstool", at + m @ (0, 1.35 * size, 0), (2.0 * size, 0.62 * size, 2.0 * size), m, pair, light=4)
    p.box("toadstool", at + m @ (0, 1.8 * size, 0), (1.35 * size, 0.6 * size, 1.35 * size), m, pair, light=4)
    p.box("stem", at + m @ (0, 1.05 * size, 0), (1.5 * size, 0.16 * size, 1.5 * size), m, pair, sides="nsewd")
    for x, y, z in ((0.45, 2.02, -0.3), (-0.4, 2.02, 0.35), (1.0, 1.4, 0.4), (-1.0, 1.4, -0.35), (0.3, 1.4, -1.0), (-0.45, 1.4, 1.0)):
        p.box("stem", at + m @ (x * size, y * size, z * size), (0.42 * size,) * 3, m, pair, light=6)


def crest(p, at, size, m, pair=False):
    """An emerald in a double golden frame that stands on its corner, small points at its four ends; it looks along -z of m."""
    at = np.array(at, float)
    p.box("gold", at, (size * 0.8, size * 0.8, 0.9), m @ turned(0, 0, 45), pair)
    p.box("bark", at - m @ (0, 0, 0.22), (size * 0.62, size * 0.62, 0.9), m @ turned(0, 0, 45), pair)
    p.box("gold", at - m @ (0, 0, 0.36), (size * 0.52, size * 0.52, 0.9), m @ turned(0, 0, 45), pair)
    p.box("emerald", at - m @ (0, 0, 0.62), (size * 0.4, size * 0.4, 0.9), m @ turned(0, 0, 45), pair, light=13)
    p.box("emerald", at - m @ (0, 0, 0.9), (size * 0.22, size * 0.22, 0.7), m @ turned(0, 0, 45), pair, light=15, tone=0.16)
    for g in (0, 90, 180, 270):
        k = m @ turned(0, 0, g)
        p.box("gold", at + k @ (0, size * 0.62, 0), (size * 0.16, size * 0.3, 0.7), k, pair)


def lights(p, spots):
    for i, spot in enumerate(spots):
        p.picture(firefly(i * 3), spot, (2.6, 2.6, 0.0), (0, 40 * i, 0), sides="ns", light=15)


def tree_helm():
    """A head of bark with golden roots around the face; two branches with leaves grow from it like the antlers of a stag."""
    p = Piece(261, DARK)
    rnd = p.rnd
    p.box("moss", (0, 9.7, 0.6), (5.8, 1.5, 7.4))
    p.box("bark", (3.95, 8.6, 0.4), (3.6, 1.4, 8.0), (0, 0, -38), True)
    p.box("moss", (3.5, 9.2, 0.8), (3.0, 1.0, 6.0), (0, 0, -34), True)
    p.box("bark", (0, 8.4, 4.7), (6.8, 1.3, 3.0), (42, 0, 0))
    p.box("bark", (0, 8.7, -4.0), (6.6, 1.4, 3.0), (-36, 0, 0))
    p.box("bark", (0, 4.4, 5.1), (7.6, 7.8, 1.0))
    p.box("bark", (4.5, 4.4, 4.5), (2.0, 7.8, 1.0), (0, 45, 0), True)
    p.box("bark", (5.1, 4.8, 1.2), (1.0, 7.0, 6.0), (0, 0, 0), True)
    p.box("bark", (5.0, 2.9, -2.6), (1.1, 6.0, 3.6), (0, 0, 0), True)
    p.box("bark", (4.6, 1.2, -4.4), (1.0, 4.4, 2.4), (0, 28, -4), True)
    p.box("bark", (3.6, -0.6, -5.0), (1.0, 2.2, 2.0), (0, 36, 24), True)
    # the brow
    p.box("bark", (0, 7.9, -5.0), (8.8, 1.9, 1.2), (-6, 0, 0))
    p.box("bark", (2.9, 7.0, -5.3), (3.6, 1.2, 1.0), (0, -8, -18), True)
    crest(p, (0, 8.6, -5.8), 4.6, turned(-6, 0, 0))
    # golden roots from the stone around the face and over the head
    p.horn("gold", ((1.2, 8.4, -5.9), (3.2, 8.8, -5.9), (5.6, 7.6, -5.0), (6.0, 5.4, -2.6)), 0.75, 0.55, 6, True, tip=False)
    p.horn("gold", ((6.0, 5.4, -2.6), (6.0, 3.2, -3.4), (5.2, 1.6, -5.2), (4.4, -1.4, -5.8)), 0.6, 0.25, 6, True)
    p.horn("gold", ((6.0, 5.5, -2.6), (6.3, 5.2, 0.6), (5.8, 3.0, 2.6), (5.8, 1.4, 1.2)), 0.6, 0.25, 6, True)
    p.horn("gold", ((1.0, 9.6, -5.6), (1.6, 11.4, -3.2), (2.8, 10.8, 1.0), (2.0, 9.2, 5.6)), 0.7, 0.3, 7, True)
    # the branches
    limb(p, ((2.7, 9.2, -2.2), (7.4, 10.6, -3.2), (5.4, 16.4, -2.2), (9.4, 21.2, -1.2)), 2.1, 0.6, 8, pair=True,
         side=((0.3, (1, 0.35, -0.3), 4.2), (0.5, (-0.7, 1, -0.1), 3.6), (0.62, (1, 0.5, 0.3), 4.6), (0.8, (-0.5, 1, 0.1), 3.4)),
         tufts=((1.0, (0.4, 1, 0), 3.4, 5), (0.42, (0.2, 0.4, -1), 2.4, 3), (0.72, (0.3, 0.6, -0.8), 2.4, 3)))
    limb(p, ((3.0, 9.0, 1.4), (6.4, 10.4, 3.0), (6.6, 13.6, 4.0)), 1.4, 0.5, 4, pair=True, tufts=((1.0, (0.5, 1, 0.4), 3.2, 5), (0.6, (1, 0.2, 0.4), 2.6, 3)))
    # moss and leaves fall over the neck
    for i, (x, z, long) in enumerate(((0.9, 5.7, 5.4), (2.7, 5.6, 5.8), (4.4, 5.0, 5.4), (5.7, 3.4, 5.0), (5.8, 1.4, 4.4))):
        out = unit((x * 0.35 * (1 if z < 5.2 else 0.3), 0.15, max(0.2, z - 3)))
        p.slice(leaf(rnd, long, 2.5), (x, 3.4 + 0.3 * (i % 2), z), (out[0] * 0.22, -1, out[2] * 0.22), out, 0.35, pair=True, lift=8)
        p.slice(leaf(rnd, long * 0.62, 2.2), (x * 0.96, 5.0 + 0.3 * (i % 2), z + 0.15), (out[0] * 0.3, -1, out[2] * 0.3), out, 0.3, pair=True, sides="ns", lift=10)
    # what grows on the head
    toadstool(p, (-1.5, 10.2, -0.6), 0.95, (-0.2, 1, 0.1))
    toadstool(p, (-0.2, 10.3, 1.6), 0.7, (0.15, 1, 0.2))
    flower(p, (1.7, 10.7, -0.9), 2.4, (0.3, 1, -0.3), DAISY, ("#ffd040", "#d88810"))
    flower(p, (1.2, 10.6, 2.6), 2.0, (0.2, 1, 0.4), DAISY, ("#ffd040", "#d88810"))
    p.picture(falling_petals(rnd, 60, 56, 7, FRESH), (0, 11.5, 4.6), (21, 19.6, 0.0), sides="ns", light=8)
    lights(p, ((7.8, 14.0, -4.6), (-9.6, 12.0, -2.0), (-4.6, 19.0, 1.6), (10.0, 18.0, 2.0)))
    return p


def tree_armour():
    """Plates of bark; golden branches and roots spread from an emerald over the heart; a mantle of leaves, mushrooms on one
    shoulder, flowers on the other, a skirt of large leaves."""
    p = Piece(263, DARK)
    rnd = p.rnd
    p.box("bark", (0, 18.4, -2.6), (8.4, 11.0, 1.0))
    p.box("bark", (2.25, 20.9, -3.4), (4.6, 5.4, 1.5), (8, -15, 0), True)
    p.box("bark", (2.0, 16.4, -3.3), (4.0, 3.0, 1.1), (6, -10, 10), True)
    p.box("bark", (0, 14.4, -3.3), (6.8, 1.8, 1.1), (6, 0, 0))
    p.box("moss", (3.0, 23.6, -3.4), (3.4, 1.0, 1.5), (14, -14, -6), True)
    p.box("moss", (2.6, 14.9, -3.9), (2.6, 0.9, 0.8), (6, -8, 4), True)
    m = turned(5, 0, 0)
    heart = np.array((0, 19.6, -4.7))
    p.horn("gold", (heart, heart + (0.2, -2.0, 0.1), heart + (0, -4.0, 0.7)), 1.3, 0.9, 3, tip=False)
    for tail in (((0.2, -2.6, 0.2), (1.6, -3.6, 0.3), (1.2, -5.2, 0.8), (2.9, -5.6, 1.1)), ((0.2, -2.2, 0.1), (2.4, -2.4, 0.2), (2.6, -4.0, 0.6), (4.2, -3.9, 1.5)),
                 ((0.4, 1.6, 0.1), (0.8, 3.4, 0.4), (2.2, 2.9, 0.5), (2.6, 4.6, 1.1)), ((0.8, 1.0, 0.0), (2.6, 1.2, 0.2), (2.4, 2.6, 0.5), (4.3, 2.6, 1.4)),
                 ((0.8, 0.0, 0.0), (2.2, -0.6, 0.1), (3.0, 0.8, 0.5), (4.4, 0.3, 1.4))):
        p.horn("gold", tuple(heart + q for q in tail), 0.72, 0.28, 5, True)
    crest(p, heart, 5.0, m)
    for at, way in (((2.8, 24.0, -4.0), (0.6, 0.7, -0.4)), ((4.3, 22.3, -3.6), (1, 0.4, -0.5)), ((4.4, 15.6, -3.4), (1, -0.4, -0.6)), ((2.9, 14.0, -4.0), (0.6, -0.9, -0.5))):
        twigs(p, at, way, 1.9, 3, (0, 0, -1), True)
    # collar of moss and leaves
    p.box("moss", (4.7, 24.8, 0), (1.3, 1.9, 6.6), (0, 0, -22), True)
    p.box("moss", (0, 24.7, 2.6), (8.8, 1.9, 1.0), (-14, 0, 0))
    for i, z in enumerate((-2.6, -0.4, 1.8)):
        p.slice(leaf(rnd, 3.0, 1.7), (4.9, 25.2, z), (0.6, 1, -0.2 + 0.3 * i), (0.9, -0.5, 0), 0.3, pair=True, sides="ns", lift=14)
    # shoulders: bark, moss over it, a mantle of leaves under it
    arms = len(p.boxes)
    for at, size, z in (((6.5, 25.0, 0), (4.4, 1.5, 6.4), -20), ((8.4, 23.8, 0), (3.8, 1.5, 7.6), -46), ((9.5, 21.8, 0), (3.4, 1.4, 7.4), -72)):
        k = turned(0, 0, z)
        p.box("bark", at, size, (0, 0, z), True)
        for s in (-1, 1):
            p.box("bark", np.array(at) + k @ (0, -0.5, s * (size[2] / 2 + 0.25)), (size[0], 1.4, 1.2), k @ turned(-s * 38, 0, 0), True)
    p.box("moss", (6.7, 25.7, 0.4), (3.4, 0.9, 5.0), (0, 0, -20), True)
    p.box("moss", (8.9, 24.4, -0.4), (2.6, 0.9, 5.8), (0, 0, -46), True)
    for s in (-1, 1):
        p.horn("gold", ((5.6, 25.2, s * 3.8), (7.8, 25.8, s * 4.2), (9.6, 23.8, s * 4.4), (10.2, 20.8, s * 3.6)), 0.65, 0.3, 6, True)
    for row, (y, x, long, wide, n) in enumerate(((21.0, 9.9, 6.4, 2.9, 5), (22.4, 10.0, 4.6, 2.7, 4))):
        for i in range(n):
            z = (i - (n - 1) / 2) * 1.75
            p.slice(leaf(rnd, long - 0.3 * abs(z), wide), (x, y, z), (0.24 + 0.1 * row, -1, z * 0.07), (1, 0.25, z * 0.08), 0.4, pair=True, sides="nsewu" if row == 0 else "ns", lift=9)
    limb(p, ((7.4, 25.6, 1.6), (8.4, 28.2, 2.4), (11.0, 29.6, 2.2)), 1.2, 0.45, 4, pair=True, tufts=((1.0, (1, 0.8, 0), 3.0, 5), (0.55, (0, 1, 0.6), 2.4, 3)))
    toadstool(p, (6.4, 26.0, -1.6), 1.35, (0.1, 1, -0.15))
    toadstool(p, (8.6, 25.2, -2.7), 0.95, (0.5, 1, -0.3))
    toadstool(p, (8.3, 25.4, 0.3), 0.8, (0.45, 1, 0.1))
    for at, size, out in (((-6.4, 26.2, -1.7), 3.2, (-0.2, 1, -0.6)), ((-8.7, 25.2, -2.9), 2.8, (-0.6, 0.7, -0.7)), ((-8.6, 25.6, 0.2), 2.6, (-0.6, 1, 0))):
        flower(p, at, size, out, DAISY, ("#ffd040", "#d88810"))
    p.shoulders(arms)
    # a belt of twisted roots
    for s in (-1, 1):
        for i in range(5):
            x = -4.0 + 2.0 * i
            p.box("sprout" if i % 2 else "bark", (x, 12.7 + 0.12 * (-1) ** i, s * 3.15), (2.3, 1.2, 0.9), (0, 0, 14 * (-1) ** i))
    for z in (-2.0, 0.0, 2.0):
        p.box("sprout" if z else "bark", (4.95, 12.7, z), (0.9, 1.2, 2.3), (14 if z else -14, 0, 0), True)
    crest(p, (0, 12.7, -3.9), 3.2, np.eye(3))
    # a skirt of large leaves
    leaves = len(p.boxes)
    for x, z, long, out in ((1.4, -3.6, 7.4, (0.1, 0.1, -1)), (3.8, -3.4, 7.8, (0.35, 0.1, -1)), (5.2, -1.6, 7.6, (1, 0.1, -0.2)), (5.3, 0.9, 7.8, (1, 0.1, 0.15)), (4.9, 3.0, 7.4, (0.8, 0.1, 0.8)),
                            (3.0, 3.6, 7.6, (0.15, 0.1, 1)), (0.9, 3.7, 7.0, (0.05, 0.1, 1))):
        out = unit(out)
        p.slice(leaf(rnd, long, 3.5), (x, 12.2, z), out * 0.24 + (0, -1, 0), out, 0.45, pair=True, lift=6)
    for x, z, long, out in ((2.6, -3.8, 5.0, (0.2, 0.1, -1)), (4.9, -2.7, 5.2, (0.8, 0.1, -0.7)), (5.5, -0.3, 5.2, (1, 0.1, 0)), (4.3, 3.7, 5.0, (0.4, 0.1, 1)), (1.9, 3.9, 4.8, (0.1, 0.1, 1))):
        out = unit(out)
        p.slice(leaf(rnd, long, 2.9, LIME), (x, 12.3, z), out * 0.34 + (0, -1, 0), out, 0.35, pair=True, sides="ns", lift=9)
    p.skirt(leaves)
    # the back lies flat, so that a cape and wings fit over it
    p.box("bark", (0, 18.4, 2.35), (8.2, 10.4, 0.7))
    p.box("bark", (2.2, 19.4, 2.62), (3.7, 7.0, 0.6), (0, 0, 0), True)
    p.box("moss", (0, 18.4, 2.7), (0.9, 9.6, 0.6))
    lights(p, ((11.6, 28.0, -3.0), (-11.8, 27.4, 2.2), (-6.6, 14.0, -5.4)))
    return p


def tree_gauntlet():
    """A fist of bark with an emerald on its back, a green vine wound around the arm."""
    p = Piece(267, DARK)
    rnd = p.rnd
    p.box("bark", (1.3, -6.7, 0), (5.8, 4.8, 6.5))
    for s in (-1, 1):
        p.box("bark", (1.5, -6.6, s * 3.4), (4.4, 3.9, 0.9))
        p.box("moss", (0.4, -5.0, s * 3.7), (2.4, 1.0, 0.7), (0, 0, 8 * s))
    p.box("bark", (4.4, -6.6, 0), (1.1, 4.2, 5.7), (0, 0, 3))
    crest(p, (5.0, -6.7, 0), 4.0, turned(0, -90, 3))
    # the cuff
    p.box("bark", (4.6, -3.9, 0), (0.9, 2.8, 7.0), (0, 0, -18))
    p.box("moss", (5.0, -2.8, 0), (1.1, 0.9, 7.4), (0, 0, -18))
    for s in (-1, 1):
        p.box("bark", (1.4, -3.9, s * 3.65), (6.0, 2.8, 0.9), (s * 16, 0, 0))
        p.box("moss", (1.4, -2.8, s * 4.0), (6.2, 0.9, 1.1), (s * 16, 0, 0))
    for z, long in ((-2.6, 3.4), (-0.9, 4.4), (0.9, 4.6), (2.6, 3.6)):
        p.slice(leaf(rnd, long, 2.4), (5.2, -3.4, z), (0.62, 1, z * 0.16), (1, -0.6, z * 0.1), 0.35, lift=12)
    for z, long in ((-1.8, 3.0), (0.0, 3.4), (1.8, 3.0)):
        p.slice(leaf(rnd, long, 2.0, LIME), (5.6, -3.6, z), (1.0, 1, z * 0.16), (1, -0.9, z * 0.1), 0.3, sides="ns", lift=12)
    # the vine
    turns = [np.array((1.4 + math.cos(a) * 3.75, -9.0 + 5.4 * t, math.sin(a) * 4.2)) for t in np.linspace(0, 1, 22) for a in (t * 2 * math.pi * 1.6 - 0.9,)]
    for i, (a, b) in enumerate(zip(turns, turns[1:])):
        if (a + b)[0] / 2 < -1.6:
            continue  # inside, next to the body
        p.horn("canopy", (a, b), 0.75, 0.75, 1, tip=False)
        if i % 3 == 1:
            out = unit((a - (1.4, 0, 0)) * (1, 0, 1))
            p.slice(leaf(rnd, 2.2, 1.3), b, out + np.array((0, 0.8 * (-1) ** i, 0)), np.cross(out, (0, 1, 0)) + out * 0.4, 0.25, sides="ns", lift=14)
    # the wrist and the hand
    p.box("moss", (1.3, -8.95, 0), (6.2, 0.8, 6.9))
    p.box("bark", (1.25, -10.3, 0), (5.7, 2.3, 6.4))
    p.box("bark", (4.2, -10.1, 0), (0.9, 2.1, 5.9), (0, 0, 3))
    for z in (-2.3, -0.77, 0.77, 2.3):
        p.box("sprout", (4.2, -11.2, z), (1.0, 1.2, 1.3), (0, 0, 8))
        p.box("bark", (3.7, -12.4, z), (1.2, 1.5, 1.25), (0, 0, -12))
        p.horn("bark", ((3.7, -12.9, z), (3.5, -13.6, z), (2.9, -14.1, z)), 0.95, 0.3, 2)
    p.box("bark", (0.4, -11.4, -3.4), (1.2, 1.6, 1.2), (12, 0, 0))
    flower(p, (3.0, -4.8, -4.6), 2.2, (0.3, 0.2, -1), DAISY, ("#ffd040", "#d88810"))
    lights(p, ((7.6, -0.6, -1.8),))
    return p


def tree_boot():
    """A boot of leather and bark, moss on its toe, a collar of leaves with white flowers, a strap with a golden buckle."""
    p = Piece(269, DARK)
    rnd = p.rnd
    p.box("bark", (0.7, 0.55, -0.9), (5.6, 1.1, 8.5))
    p.box("leather", (0.65, 2.4, 0.1), (5.3, 2.8, 6.5))
    p.box("bark", (0.65, 2.0, -3.9), (5.2, 2.0, 2.7), (-6, 0, 0))
    p.box("moss", (0.65, 3.2, -3.4), (4.9, 1.0, 3.6), (-22, 0, 0))
    p.box("moss", (0.65, 2.5, -5.0), (4.6, 1.2, 0.9), (-10, 0, 0))
    p.box("moss", (3.4, 2.0, 1.6), (0.7, 1.4, 2.6), (8, 0, 0))
    p.box("leather", (0.6, 6.2, 0), (5.2, 5.4, 6.4))
    # laces and the strap
    p.box("bark", (0.65, 5.4, -3.4), (3.2, 4.2, 0.7), (-4, 0, 0))
    for y in (3.9, 5.0):
        for s in (-1, 1):
            p.box("stem", (0.65, y, -3.85), (3.2, 0.45, 0.4), (-4, 0, 28 * s), edge=0.3)
    p.box("bark", (0.65, 6.6, 0), (5.7, 1.3, 6.9))
    p.box("gold", (0.65, 6.6, -3.7), (2.3, 2.1, 0.6))
    p.box("leather", (0.65, 6.6, -3.85), (1.2, 1.0, 0.6))
    p.box("gold", (1.0, 6.6, -4.1), (1.3, 0.4, 0.4))
    crest(p, (3.55, 6.2, 0.2), 3.0, turned(0, -90, 0))
    p.horn("gold", ((3.7, 5.0, 0.6), (3.9, 3.6, 2.2), (3.6, 3.2, -0.6), (3.6, 1.4, -2.2)), 0.55, 0.25, 5)
    p.horn("gold", ((3.7, 5.0, 0.0), (3.9, 3.8, -1.4), (3.7, 2.8, 1.2), (3.6, 1.4, 2.8)), 0.55, 0.25, 5)
    # the collar
    p.box("moss", (0.65, 9.3, 0), (5.9, 1.5, 7.2))
    spots = [((3.8, 9.4, z), (1, 0.3, z * 0.12)) for z in (-2.6, -0.9, 0.9, 2.6)] + [((x, 9.4, s * 3.8), (0.1 * x, 0.3, s)) for s in (-1, 1) for x in (-1.0, 0.7, 2.4)]
    for i, (at, out) in enumerate(spots):
        out = unit(out)
        p.slice(leaf(rnd, 4.4 - 0.6 * (i % 2), 2.3), at, out * 0.42 + (0, -1, 0), out, 0.35, lift=12)
        p.slice(leaf(rnd, 2.8, 1.8, LIME if i % 2 else FRESH), np.array(at) + (0, 0.5, 0), out * 0.9 + (0, 0.7 * (-1) ** i, 0.3 * (-1) ** i), out + (0, 0.9, 0), 0.3, sides="ns", lift=12)
    flower(p, (3.7, 9.4, -3.6), 2.8, (0.7, 0.3, -1), DAISY, ("#ffd040", "#d88810"))
    flower(p, (4.3, 9.2, 1.7), 2.3, (1, 0.3, 0.2), DAISY, ("#ffd040", "#d88810"))
    toadstool(p, (2.4, 3.4, -4.2), 0.62, (0.2, 1, -0.2))
    toadstool(p, (3.6, 1.2, 3.3), 0.8, (0.6, 1, 0.3))
    lights(p, ((5.8, 11.4, -0.6),))
    return p


def green_cloth(rnd, w, h):
    """Deep green cloth with a wide golden border, golden corners and leaves woven into it."""
    image = Image.new("RGBA", (w, h))
    px = image.load()
    grain = {(x // 2, y // 3): rnd.uniform(-1, 1) for x in range(w) for y in range(h)}
    for y in range(h):
        t = y / (h - 1)
        for x in range(w):
            c = ramp(("#0c4028", "#0f5434", "#0c4a30", "#0a3a28"), t)
            f = 1 + 0.09 * grain[x // 2, y // 3]
            d, low = min(x, w - 1 - x), h - 1 - y
            corner = 6 < d < 15 and (low == 14 - (d - 7) or low == 9 and d < 11) or d == 7 and 14 < low < 22 or d == 11 and 9 < low < 14
            if d in (1, 2) or low in (1, 2) or corner or d == 4 and low > 5 or low == 5 and d > 4:
                c, f = ramp(("#fff0a0", "#f0b430", "#b87414"), 0.25 + 0.4 * t + 0.25 * (d == 2 or low == 1) + 0.12 * grain[x // 2, y // 3]), 1
            elif d == 0 or low == 0:
                c, f = rgb("#6a3c0c"), 1
            elif (x * 5 + y * 3) % 23 == 0 and grain[x // 2, y // 3] > 0.3:
                c = rgb("#3c9c3c")
            px[x, y] = tuple(int(max(0, min(255, v * f))) for v in c[:3]) + (255,)
    return image


def tree_cape():
    """Green cloth with the golden tree: its roots reach for the hem, its crown is full of leaves."""
    p = Piece(271, DARK)
    rnd = p.rnd
    place, at = drape(p, green_cloth(rnd, 60, 80))

    def on(x, y, off):
        return at(x, y, off)[0]

    def root(points, wide, thin, n=6, off=0.9):
        p.horn("gold", tuple(on(x, y, off + 0.06 * i) for i, (x, y) in enumerate(points)), wide, thin, n)

    p.horn("gold", (on(0.2, 13.4, 1.1), on(-0.3, 11.6, 1.3), on(0.3, 9.8, 1.3), on(0, 7.6, 1.2)), 2.3, 1.3, 5, tip=False)
    for x in (-0.55, 0.6):
        p.horn("gold", (on(x * 2.2, 13.9, 1.0), on(x, 11.8, 1.6), on(x * 1.1, 8.6, 1.5)), 0.7, 0.5, 5, tip=False)
    crown = (((-0.2, 9.0), (-2.6, 8.6), (-2.8, 6.4), (-5.4, 6.8)), ((-0.2, 8.2), (-1.6, 6.8), (-3.6, 6.0), (-3.8, 3.8)), ((0, 8.0), (-0.6, 6.0), (0.4, 4.6), (-0.6, 2.6)),
             ((0.2, 8.4), (1.8, 7.0), (2.6, 5.4), (3.0, 3.4)), ((0.3, 9.2), (2.6, 9.0), (3.4, 6.8), (5.6, 6.6)), ((-1.8, 8.4), (-3.6, 9.4), (-4.4, 8.8), (-5.6, 9.6)), ((1.8, 8.6), (3.8, 9.6), (4.2, 8.8), (5.8, 9.4)))
    for points in crown:
        root(points, 0.95, 0.4, 4)
    for points in (((-0.6, 13.0), (-2.2, 14.2), (-1.6, 16.0), (-3.8, 17.2)), ((-0.8, 12.8), (-3.0, 13.4), (-3.4, 15.2), (-5.8, 15.0)), ((-0.2, 13.4), (-0.9, 15.0), (0.4, 16.2), (-0.8, 18.2)),
                   ((0.4, 13.4), (1.4, 15.0), (1.0, 16.4), (2.4, 17.8)), ((0.8, 12.8), (2.6, 13.8), (2.8, 15.4), (5.0, 16.4)), ((0.9, 12.6), (3.0, 12.8), (4.0, 14.0), (6.0, 13.6))):
        root(points, 0.9, 0.3, 5, 0.75)
    # the leaves: blocks of green, single leaves at their edges
    for i, (x, y, size) in enumerate(((-5.3, 6.6, 2.2), (-3.9, 3.9, 2.4), (-0.6, 2.7, 2.6), (3.0, 3.4, 2.4), (5.4, 6.4, 2.2), (-5.5, 9.4, 1.8), (5.6, 9.2, 1.8), (-2.2, 5.6, 1.9), (1.4, 5.2, 1.9), (3.6, 7.0, 1.7), (-3.6, 7.4, 1.6),
                                      (-2.2, 2.9, 1.6), (1.4, 2.4, 1.6))):
        spot, out = at(x, y, 1.5 + 0.12 * (i % 4))
        p.box(("canopy", "moss")[i % 2], spot, (size * 1.15, size * 0.82, 1.2 + 0.2 * (i % 3)), (-12, 0, (-8, 6, 12, -4)[i % 4]), light=3)
        p.box(("moss", "canopy")[i % 2], spot + (0.3 * (-1) ** i, 0.12, 0.35), (size * 0.72, size * 1.15, 1.1), (-12, 0, (6, -10, 3, 9)[i % 4]), light=3)
        for g in (30 + 40 * (i % 3), 165 + 30 * (i % 4), 280 + 25 * (i % 3)):
            way = np.array((math.sin(math.radians(g)), math.cos(math.radians(g)), 0.25))
            p.slice(leaf(rnd, 2.0, 1.2), spot + way * size * 0.42 + (0, 0, 0.3), way, (0, 0.2, 1), 0.3, sides="ns", lift=12, light=3)
    back = turned(0, 180, 0)
    crest(p, on(0, 18.8, 1.4), 3.4, turned(-12, 0, 0) @ back)
    for i in range(7):  # leaves hang from the hem
        u = 0.07 + 0.86 * i / 6
        spot, out = place(u, 0.96, -0.3 + 0.25 * (i % 2))
        side = u * 2 - 1
        p.slice(leaf(rnd, (4.4, 3.6)[i % 2], 2.3), spot, (side * 0.24, -1, 0.25), (side * 0.12, 0.3, 1), 0.4, lift=-6)
    # the yoke
    p.horn("bark", ((-5.3, 0.2, 0.7), (-2.6, -1.4, 1.8), (2.6, -1.4, 1.8), (5.3, 0.2, 0.7)), 2.2, 2.2, 7, tip=False, flat=0.7)
    p.horn("gold", ((-4.7, -0.6, 1.8), (-2.0, -3.0, 2.4), (2.0, -3.0, 2.4), (4.7, -0.6, 1.8)), 0.6, 0.6, 9, tip=False)
    crest(p, (4.9, 0.0, 1.9), 3.0, back, True)
    crest(p, (0, -1.5, 2.5), 3.4, back)
    for x in (2.4, 3.6):
        twigs(p, (x, 0.6, 1.9), (0.3, 0.8, 0.6), 2.2, 3, (0, 0, 1), True)
    lights(p, [on(x, y, 2.6) for x, y in ((-4.2, 12.0), (4.4, 11.4), (0.6, 0.6))])
    return p


def tree_coat(coat):
    """Under the plates: moss-green cloth on the arms, trousers of leather with bark at the knees."""
    top, low = coat(5), coat(6)
    top.sleeve("bark", 7, "moss", drop=(2.6, 1.0, 0.0, 0.0))
    low.all("chest", 0, 12, "bark").all("leg", 0, 12, "leather")
    low.put("leg", "front", 0.5, 2, 3, 4, "bark").put("leg", "outer", 1, 0, 2, 7, "moss")
    return top, low


PIECES = {
    "glowa_helm_drzewa_zycia": (tree_helm, "head"),
    "zbroja_drzewa_zycia": (tree_armour, "body"),
    "rekawice_natury": (tree_gauntlet, "arm"),
    "buty_natury": (tree_boot, "leg"),
    "peleryna_drzewa_zycia": (tree_cape, "cape"),
}
JOINTS = {"peleryna_drzewa_zycia": CAPE_JOINTS}
COATS = {"zbroja_drzewa_zycia": tree_coat}
