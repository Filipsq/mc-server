"""The set of the cherry blossom: the armour of a samurai in pink lacquer and white cord, with branches in full bloom."""

import math

import numpy as np
from PIL import Image

from gear3d_kit import MATERIALS, Piece, ramp, rgb, turned, unit
from gear3d_parts import CAPE_JOINTS, drape, falling_petals, flower, plume

MATERIALS.update({
    "rose": (("#5c1034", "#94265a", "#cc4c84", "#ee7aa8", "#ffaac8", "#ffe4ee"), "lacquer", 0.26, 0.9),
    "lace": (("#84486a", "#b87496", "#e4a8c4", "#f8d4e2", "#fff0f6", "#ffffff"), "laced", 0.2, 0.7),
    "plum": (("#1c0a1a", "#361432", "#54244c", "#783c6a", "#a05c8c", "#d494bc"), "scales", 0.22, 0.8),
    "branch": (("#1a0e12", "#301c20", "#4a3032", "#6a464a", "#8e686a", "#bc9694"), "wood", 0.16, 0.6),
    "cord": (("#5c0828", "#94103a", "#cc2050", "#ee4a78", "#ff86a8", "#ffd4e0"), "cloth", 0.2, 0.7),
    "blossom": (("#987888", "#c4a4b4", "#e4ccd8", "#f6e8ee", "#fffafc", "#ffffff"), "enamel", 0.2, 0.8),
})
DARK = "#2c0c22"
PINK = ("#d83a80", "#f884b4", "#ffd0e2")
PALE = ("#e85c98", "#ffb4d0", "#fff0f6")
DEEP = ("#a81c5c", "#e0508c", "#ff9cc0")
BLOWN = ("#ff9cc4", "#ffc4dc", "#f870a8")


def leaf(rnd, length, width):
    return plume(rnd, length, width, ("#2c7a28", "#4cae38", "#a4e060"), "#103c14", "#f0ffb0", skew=0.3, power=1.4, blunt=1.1, slits=0, barb=3, root=0.2, step=2)


def bough(p, points, wide, thin, n=8, flowers=(), buds=(), leaves=(), twigs=(), pair=False, face=(0, 0, 1)):
    """A branch of a cherry tree. flowers: (t, size, way out, colours); buds and leaves: (t, size, way); twigs: (t, way,
    length), each with a flower at its end."""
    spots = p.path(points, 24)
    p.horn("branch", tuple(spots[:: 24 // n]), wide, thin, pair=pair, tip=True)

    def at(t):
        return spots[min(24, round(t * 24))]

    for t, way, long in twigs:
        way = unit(way)
        a = at(t)
        end = a + way * long
        p.horn("branch", (a, a + way * long * 0.5 + np.cross(way, face) * long * 0.12, end), wide * 0.5, thin * 0.6, 3, pair)
        flower(p, end, 2.3 + 0.5 * p.rnd.random(), way * 0.6 + face, PALE if p.rnd.random() < 0.5 else PINK, spin=p.rnd.uniform(0, 72), pair=pair)
    for t, size, out, colours in flowers:
        out = unit(out)
        flower(p, at(t) + out * wide * 0.5, size, out, colours, spin=p.rnd.uniform(0, 72), pair=pair)
    for t, size, out in buds:
        out = unit(out)
        p.box("rose", at(t) + out * (wide * 0.5 + size * 0.4), (size, size, size), turned(p.rnd.uniform(0, 90), p.rnd.uniform(0, 90), 45), pair, light=4)
    for t, size, out in leaves:
        p.slice(leaf(p.rnd, size, size * 0.5), at(t), out, face, 0.25, sides="ns", pair=pair, lift=14)


def sakura_helm():
    """The helmet of a samurai: a ridged bowl, a neck guard in three laced rows, and instead of horns two branches of a
    cherry tree in bloom that rise from the brow."""
    p = Piece(181, DARK)
    # the bowl with its golden ridges
    p.box("rose", (0, 9.5, 0.4), (5.6, 1.6, 8.0))
    p.box("rose", (3.95, 8.5, 0.4), (3.6, 1.3, 8.2), (0, 0, -38), True)
    p.box("rose", (0, 8.4, 4.8), (6.8, 1.3, 3.0), (42, 0, 0))
    p.box("rose", (0, 8.6, -4.1), (6.6, 1.3, 3.2), (-36, 0, 0))
    for x, y, z in ((0, 10.35, 0), (1.9, 10.25, -3), (3.6, 9.35, -38), (4.9, 8.35, -38)):
        p.box("gold", (x, y, 0.3), (0.45, 0.5, 8.4 - x * 0.2), (0, 0, z), x > 0)
    p.round("gold", (0, 10.7, 0.4), 1.5, 0.8)
    p.round("cord", (0, 11.3, 0.4), 0.9, 0.7)
    p.box("rose", (0, 6.0, 5.2), (7.6, 4.6, 1.0))
    p.box("rose", (4.5, 6.0, 4.5), (2.0, 4.6, 1.0), (0, 45, 0), True)
    p.box("rose", (5.15, 6.2, 1.2), (1.0, 4.4, 6.4), (0, 0, 0), True)
    p.box("gold", (0, 7.3, -4.9), (8.6, 0.9, 1.0), (-4, 0, 0))
    p.box("gold", (5.4, 7.3, 0.4), (0.8, 0.9, 9.2), (0, 0, 0), True)
    # the brim
    p.box("rose", (0, 7.2, -6.0), (6.4, 0.7, 3.0), (-16, 0, 0), rim=("gold", "udew", 1))
    p.box("rose", (4.1, 7.0, -5.3), (3.2, 0.7, 3.0), turned(-14, 0, 0) @ turned(0, -38, 0), True)
    p.box("gold", (0, 6.8, -7.5), (6.4, 0.6, 0.5), (-16, 0, 0))
    p.box("gold", (4.75, 6.6, -6.35), (3.4, 0.6, 0.5), turned(-14, 0, 0) @ turned(0, -38, 0), True)
    # the plates that turn back beside the brow, a flower of gold on each
    p.box("rose", (6.5, 6.3, -3.9), (0.8, 3.4, 3.8), (0, -48, 0), True, rim=("gold", "udew", 1))
    for i in range(5):
        k = turned(0, -48, 0) @ turned(0, 0, 72 * i)
        p.box("gold", np.array((6.78, 6.3, -4.18)) + k @ (0, 0.72, 0), (0.75, 0.9, 0.35), k, True, sides="nsewud", edge=0.6)
    # the neck guard
    for k, (r, y, mat) in enumerate(((5.9, 4.4, "lace"), (6.7, 2.7, "rose"), (7.5, 1.0, "lace"))):
        for g in (47, 77, 106, 135, 165):
            a = math.radians(g)
            out = np.array((math.sin(a), 0, -math.cos(a)))
            p.box(mat, out * r + (0, y, 0.6), (2 * r * math.tan(math.radians(15)) + 0.4, 2.1, 0.6), turned(0, 180 - g, 0) @ turned(-24 - k * 4, 0, 0), True, rim=("gold", "d", 1))
    # the crest: a great flower between two boughs
    p.round("gold", (0, 8.6, -5.9), 2.0, 0.7, (76, 0, 0))
    flower(p, (0, 8.7, -6.3), 4.6, (0, 0.24, -1), PALE, spin=90, light=8)
    bough(p, ((1.2, 8.4, -5.6), (5.0, 9.4, -6.6), (6.6, 13.6, -4.6), (9.4, 17.4, -4.0)), 1.15, 0.45, 8,
          ((0.3, 2.6, (0.2, 0.4, -1), PINK), (0.52, 3.0, (0.5, 0.2, -1), PALE), (0.7, 2.6, (-0.3, 0.3, -1), PINK), (0.98, 3.0, (0.2, 0.6, -1), PALE)),
          ((0.42, 0.6, (1, 0.2, 0)), (0.62, 0.6, (1, -0.1, 0)), (0.86, 0.55, (1, 0, -0.4))), ((0.25, 1.9, (0.6, -0.7, -0.3)), (0.6, 2.0, (1, -0.3, 0)), (0.8, 1.8, (-1, 0.4, 0))),
          ((0.45, (0.9, 0.5, 0.2), 3.0), (0.6, (-0.5, 1, 0.2), 3.4), (0.78, (1, 0.4, 0.4), 2.6)), True, (0, 0, -1))
    # the cord under the chin
    p.horn("cord", ((5.0, 3.4, -3.4), (4.4, 0.6, -5.0), (0.6, -0.7, -5.4)), 0.7, 0.7, 5, True, tip=False)
    p.box("cord", (0, -0.7, -5.5), (1.5, 1.3, 1.1))
    for x in (-0.5, 0.5):
        p.horn("cord", ((x, -1.1, -5.6), (x * 1.6, -2.4, -5.9), (x * 1.9, -3.6, -5.7)), 0.6, 0.6, 2, tip=False)
        p.box("gold", (x * 1.9, -3.9, -5.7), (0.8, 0.6, 0.8))
    # petals in the air
    fall = falling_petals(p.rnd, 28, 44, 7, BLOWN)
    for x, z, y in ((7.0, 2.0, 45), (-7.4, 0.6, -40)):
        p.picture(fall, (x, 9.0, z), (7.0, 11.0, 0.0), (0, y, 0), sides="ns", light=8)
    return p


def rows(p, at, wide, count, mats, m, step=(0, -1.65, 0.0), high=2.0, thick=0.7, grow=0.0, pair=False, rim=("gold", "d", 1)):
    """Laced plates that hang one under the other; m: how they stand."""
    for i in range(count):
        p.box(mats[i % len(mats)], np.array(at, float) + m @ (np.array(step, float) * i + (0, 0, -0.12 * i)), (wide + grow * i, high, thick), m, pair, rim=rim)


def sakura_armour():
    """Pink lacquer and white cord: big laced plates over the arms, a bough in bloom from the hip to the shoulder, a sash
    with a knot and skirts of laced plates."""
    p = Piece(183, DARK)
    p.box("plum", (0, 18.4, -2.6), (8.4, 11.0, 1.0))
    p.box("rose", (0, 21.6, -3.5), (8.0, 4.4, 1.2), (6, 0, 0), rim=("gold", "udew", 1))
    for i, (y, mat) in enumerate(((18.9, "lace"), (17.2, "rose"), (15.5, "lace"), (13.9, "rose"))):
        p.box(mat, (0, y, -3.35 + i * 0.04), (8.0 - i * 0.2, 1.9, 1.1), (8, 0, 0), rim=("gold", "d", 1))
        p.box(mat, (4.25, y, -2.6), (1.5, 1.9, 1.0), (8, -50, 0), True)
    # straps and collar
    p.box("rose", (3.1, 24.2, -0.4), (2.2, 1.2, 6.8), (0, 0, -10), True, rim=("gold", "ew", 1))
    p.box("gold", (3.1, 23.7, -3.9), (2.4, 1.0, 0.9), (20, 0, 0), True)
    p.box("plum", (0, 24.2, 2.5), (8.6, 1.7, 0.8), (-10, 0, 0), rim=("gold", "u", 1))
    p.horn("cord", ((-3.1, 23.3, -4.4), (0, 21.8, -5.2), (3.1, 23.3, -4.4)), 0.6, 0.6, 6, tip=False)
    # the great plates over the arms
    arms = len(p.boxes)
    m = turned(0, -90, 0) @ turned(-10, 0, 0)
    p.box("rose", (6.7, 25.2, 0), (4.2, 1.1, 6.6), (0, 0, -24), True, rim=("gold", "udew", 1))
    p.box("rose", (9.3, 23.9, 0), (7.4, 2.0, 0.9), turned(0, -90, 0) @ turned(-22, 0, 0), True, rim=("gold", "udew", 1))
    rows(p, (9.75, 22.3, 0), 7.6, 5, ("lace", "rose"), m, grow=0.12, pair=True)
    for z in (-2.2, 2.2):
        p.horn("cord", ((9.6, 23.6, z), (10.8, 23.0, z), (10.9, 21.6, z)), 0.5, 0.5, 3, True, tip=False)
        p.box("cord", (10.9, 21.0, z), (0.7, 1.0, 1.0), (45, 0, 0), True)
        p.box("cord", (10.95, 19.8, z), (0.4, 1.8, 0.8), (0, 0, 4), True)
    # flowers on the shoulders
    for at, size, out, colours, spin in (((7.6, 25.7, -1.8), 3.4, (0.5, 1, -0.5), PALE, 10), ((8.8, 25.0, 0.8), 3.0, (0.8, 1, 0.2), PINK, 40), ((6.4, 26.2, 0.9), 2.8, (0.2, 1, 0.3), DEEP, 60),
                                         ((9.4, 24.4, -2.6), 2.4, (1, 0.6, -0.8), DEEP, 0)):
        flower(p, at, size, out, colours, spin=spin, pair=True)
    for at, way, size in (((7.2, 25.8, 2.6), (0.4, 0.5, 1), 2.6), ((9.6, 24.8, 2.4), (1, 0.4, 0.6), 2.4), ((6.6, 26.0, -3.0), (0.1, 0.5, -1), 2.4)):
        p.slice(leaf(p.rnd, size, size * 0.5), at, way, (0, 1, 0), 0.25, sides="ns", pair=True, lift=-10)
    p.shoulders(arms)
    # the bough over the breast
    bough(p, ((-4.2, 13.6, -4.2), (-1.6, 16.6, -4.9), (1.6, 18.4, -4.9), (4.4, 23.0, -5.0)), 1.0, 0.45, 8,
          ((0.18, 2.6, (-0.3, 0.1, -1), PINK), (0.4, 3.2, (0.1, 0.3, -1), PALE), (0.62, 2.7, (0.4, -0.2, -1), PINK), (0.84, 3.2, (0, 0.3, -1), PALE)),
          ((0.3, 0.6, (0.2, -1, -0.6)), (0.52, 0.55, (-0.4, 1, -0.6)), (0.72, 0.6, (1, -0.2, -0.5))), ((0.28, 1.9, (-0.8, 0.8, -0.2)), (0.55, 1.9, (0.9, -0.7, -0.2)), (0.75, 1.8, (-1, 0.6, -0.2))),
          ((0.45, (-0.6, 1, -0.1), 2.2), (0.68, (1, -0.5, -0.1), 2.0)), False, (0, 0, -1))
    # the sash with its knot
    p.box("cord", (0, 12.6, 0), (9.6, 2.0, 6.3))
    p.box("gold", (0, 12.6, 0), (9.8, 0.5, 6.5))
    p.box("cord", (0, 12.6, -3.7), (2.2, 2.2, 1.4), (0, 0, 45))
    for s in (-1, 1):
        p.horn("cord", ((s * 0.4, 12.6, -4.0), (s * 2.6, 13.8, -4.8), (s * 3.0, 11.6, -4.4), (s * 0.6, 12.2, -4.2)), 0.9, 0.8, 6, tip=False)
        p.horn("cord", ((s * 0.5, 12.0, -4.2), (s * 1.2, 9.4, -4.9), (s * 1.0, 6.6, -4.6)), 0.95, 0.85, 4, tip=False)
        p.box("gold", (s * 1.0, 6.1, -4.6), (1.2, 0.8, 1.2))
    # skirts of laced plates
    rows(p, (2.7, 11.0, -3.6), 3.4, 3, ("lace", "rose"), turned(-8, 0, 3), grow=0.2, pair=True)
    rows(p, (5.3, 11.0, 0), 5.0, 4, ("lace", "rose"), turned(0, -90, 0) @ turned(-12, 0, 0), grow=0.2, pair=True)
    rows(p, (2.4, 11.0, 3.6), 4.0, 3, ("lace", "rose"), turned(0, 180, 0) @ turned(-8, 0, -3), grow=0.2, pair=True)
    # the back lies flat, so that a cape and wings fit over it
    p.box("plum", (0, 18.4, 2.35), (8.2, 10.4, 0.7))
    for i, y in enumerate((21.6, 19.8, 18.0, 16.2, 14.6)):
        p.box(("rose", "lace")[i % 2], (0, y, 2.66), (7.8, 1.9, 0.6), rim=("gold", "d", 1))
    return p


def sakura_gauntlet():
    """White and pink plates laced with cord, a twig in bloom around the forearm."""
    p = Piece(187, DARK)
    p.box("plum", (1.3, -6.7, 0), (5.8, 4.8, 6.5))
    for s in (-1, 1):
        for i, y in enumerate((-5.4, -7.0)):
            p.box(("rose", "blossom")[i], (1.5, y, s * 3.4), (4.5, 1.8, 0.8), rim=("gold", "d", 1))
    for i, y in enumerate((-5.3, -6.9)):
        p.box(("rose", "blossom")[i], (4.45 - i * 0.05, y, 0), (0.9, 1.9, 6.0), (0, 0, 4), rim=("gold", "d", 1))
    # the cuff
    p.box("blossom", (4.6, -3.9, 0), (0.8, 2.2, 7.0), (0, 0, -16), rim=("gold", "ud", 1))
    for s in (-1, 1):
        p.box("blossom", (1.4, -3.9, s * 3.65), (6.0, 2.2, 0.8), (s * 14, 0, 0), rim=("gold", "ud", 1))
    p.horn("cord", ((4.9, -4.7, -3.4), (5.6, -4.9, 0), (4.9, -4.7, 3.4)), 0.6, 0.6, 4, tip=False)
    bough(p, ((3.6, -8.6, -4.0), (6.2, -7.4, -2.4), (6.0, -5.0, 2.0), (6.6, -0.6, 3.0)), 0.8, 0.35, 6,
          ((0.12, 2.3, (0.2, 0, -1), PINK), (0.36, 2.7, (1, 0.2, -0.5), PALE), (0.6, 2.4, (1, 0, 0.5), PINK), (0.98, 2.6, (0.7, 0.8, 0.2), PALE)), ((0.5, 0.5, (1, -0.6, 0)), (0.78, 0.5, (1, 0, 0.6))),
          ((0.3, 1.6, (0.5, 1, -0.6)), (0.7, 1.7, (0.8, 0.4, 0.9))), ((0.55, (0.9, 0.9, -0.3), 2.0),), False, (1, 0, 0))
    # the wrist and the hand
    p.box("gold", (1.3, -8.75, 0), (6.2, 0.7, 6.9))
    p.box("plum", (1.25, -10.1, 0), (5.7, 2.4, 6.4))
    p.box("rose", (4.25, -10.0, 0), (0.8, 2.3, 5.8), (0, 0, 3), rim=("gold", "d", 1))
    flower(p, (4.75, -9.9, 0), 2.3, (1, 0, 0), PALE, spin=18, light=8)
    for z in (-2.3, -0.77, 0.77, 2.3):
        p.box("blossom", (4.0, -11.4, z), (1.0, 1.4, 1.3), (0, 0, 8), rim=("gold", "u", 1))
        p.box("rose", (3.6, -12.4, z), (1.0, 1.2, 1.15), (0, 0, -12))
    p.box("blossom", (0.4, -11.4, -3.4), (1.2, 1.4, 1.1), (12, 0, 0))
    return p


def sakura_boot():
    """A pink boot with white laces on a white sole, a bough in bloom up its outer side."""
    p = Piece(189, DARK)
    p.box("blossom", (0.7, 0.7, -0.9), (5.6, 1.4, 8.4))
    p.box("rose", (0.7, 1.15, -0.9), (5.7, 0.4, 8.5), tone=-0.1)
    p.box("rose", (0.65, 2.7, 0.1), (5.3, 2.5, 6.5))
    p.box("blossom", (0.65, 2.2, -3.9), (5.2, 1.9, 2.8), (-8, 0, 0), rim=("gold", "u", 1))
    p.box("rose", (0.65, 3.6, -2.8), (4.4, 1.2, 3.4), (-26, 0, 0))
    p.box("rose", (0.6, 6.0, 0), (5.2, 5.0, 6.4))
    p.box("lace", (0.65, 6.0, -3.4), (3.0, 4.4, 0.8), (-4, 0, 0))
    for i, y in enumerate((4.2, 5.4, 6.6, 7.8)):
        for s in (-1, 1):
            p.box("blossom", (0.65, y, -3.95 + i * 0.05), (3.6, 0.55, 0.6), (0, 0, s * 13))
    for s in (-1, 1):  # the bow
        p.horn("blossom", ((0.65, 8.4, -4.0), (0.65 + s * 1.9, 9.6, -4.9), (0.65 + s * 2.2, 7.6, -4.7), (0.65, 8.3, -4.2)), 0.6, 0.55, 5, tip=False)
        p.horn("blossom", ((0.65, 8.2, -4.1), (0.65 + s * 1.2, 7.0, -4.8), (0.65 + s * 1.3, 5.9, -4.5)), 0.5, 0.45, 3, tip=False)
    p.box("rose", (3.35, 5.6, 0.1), (0.7, 4.0, 5.6), rim=("gold", "udew", 1))
    p.box("rose", (0.65, 5.6, 3.4), (4.2, 4.0, 0.8), rim=("gold", "udew", 1))
    p.box("cord", (0.65, 4.0, 3.9), (1.6, 1.6, 0.5), (0, 0, 45))
    # the collar
    for i, (y, wide) in enumerate(((8.4, 5.6), (9.5, 6.0))):
        p.box(("blossom", "rose")[i], (0.7, y, 0), (wide, 1.3, 7.0 + i * 0.4), rim=("gold", "u", 1))
    bough(p, ((3.8, 1.8, 2.2), (4.6, 4.4, 0.4), (4.4, 6.4, 0.6), (5.4, 11.4, -1.4)), 0.8, 0.35, 6,
          ((0.12, 2.4, (1, -0.2, 0.3), PINK), (0.4, 3.0, (1, 0, -0.3), PALE), (0.66, 2.6, (1, 0, 0.4), PINK), (0.98, 2.8, (0.8, 0.8, -0.2), PALE)), ((0.28, 0.5, (1, 0.2, 0.7)), (0.8, 0.5, (1, 0.3, 0.6))),
          ((0.3, 1.7, (0.5, 0.3, -1)), (0.6, 1.8, (0.6, 0.2, 1)), (0.8, 1.6, (0.5, 0.3, -1))), ((0.5, (0.5, 0.4, 1), 2.4),), False, (1, 0, 0))
    return p


def pink_cloth(rnd, w, h):
    """Pink silk that turns pale towards the hem, petals on it."""
    image = Image.new("RGBA", (w, h))
    px = image.load()
    grain = {(x // 2, y // 3): rnd.uniform(-1, 1) for x in range(w) for y in range(h)}
    petals = {}
    for _ in range(34):
        x, y, c = rnd.randrange(5, w - 6), rnd.randrange(4, h - 3), rnd.choice(("#ffffff", "#ffe0ec", "#ffc0d8"))
        for dx, dy in ((0, 0), (1, 0), (0, 1)):
            petals[x + dx, y + dy] = c
    for y in range(h):
        t = y / (h - 1)
        for x in range(w):
            c = ramp(("#b43a74", "#d85c94", "#f088b4", "#ffb0cc", "#ffd8e6"), t)
            f = 1 + 0.07 * grain[x // 2, y // 3]
            d = min(x, w - 1 - x)
            if d in (1, 2):
                c, f = ramp(("#fff0a0", "#f0b430", "#b87414"), 0.35 * (d - 1) + 0.4 * t), 1
            elif d in (0, 3):
                c, f = rgb("#8a4a1c" if d == 0 else "#94285c"), 1
            elif (x, y) in petals:
                c, f = rgb(petals[x, y]), 1
            px[x, y] = tuple(int(max(0, min(255, v * f))) for v in c[:3]) + (255,)
    return image


def sakura_cape():
    """Pink silk with a bough of a cherry tree across it, flowers and buds on every twig, and petals that sail down."""
    p = Piece(191, DARK)
    rnd = p.rnd
    place, at = drape(p, pink_cloth(rnd, 60, 80))
    from wings3d import petal

    for i in range(13):  # petals hang from the hem
        u = 0.045 + 0.91 * i / 12
        spot, out = place(u, 0.97, 0.05 + 0.3 * (i % 2))
        side = u * 2 - 1
        picture = petal(rnd, (PINK, PALE, DEEP)[i % 3], 14, 10)
        p.picture(picture, spot + np.array((side * 0.2, -1.5, 0.15)), (2.2, 3.4 - 0.5 * (i % 2), 0.0), turned(-8, 0, 180 + side * 9), sides="ns", light=3)

    def on(x, y, off):
        return at(x, y, off)[0]

    way = (0, 0.15, 1)
    bough(p, (on(-6.0, 17.8, 1.0), on(-3.0, 13.0, 1.7), on(1.0, 12.4, 1.7), on(5.4, 4.4, 1.0)), 1.5, 0.55, 12,
          ((0.08, 2.8, way, PINK), (0.27, 3.6, (-0.2, 0.3, 1), PALE), (0.47, 3.2, (0.2, -0.1, 1), PINK), (0.66, 3.8, way, PALE), (0.86, 3.0, (0.3, 0.2, 1), PINK), (0.99, 3.4, (0.3, 0.6, 1), PALE)),
          ((0.18, 0.7, (0, -1, 0.7)), (0.38, 0.7, (0.2, 1, 0.7)), (0.58, 0.65, (0.8, -0.6, 0.7)), (0.77, 0.7, (-0.8, 0.5, 0.7))),
          ((0.2, 2.4, (-0.9, 0.7, 0.2)), (0.42, 2.4, (0.5, -1, 0.2)), (0.62, 2.3, (1, -0.5, 0.2)), (0.8, 2.2, (-0.8, 0.8, 0.2))), (), False, (0, 0, 1))
    for (x0, y0), (x1, y1), (x2, y2), size, colours in (((-2.6, 13.4), (-3.6, 10.4), (-2.6, 7.0), 3.4, PALE), ((-0.4, 12.4), (0.4, 9.4), (-0.6, 6.0), 3.0, PINK), ((1.8, 11.2), (4.2, 11.8), (5.4, 13.6), 3.2, PALE),
                                                        ((-4.2, 15.2), (-1.6, 16.2), (0.6, 15.8), 3.2, PINK), ((3.6, 7.8), (2.4, 5.6), (2.8, 3.4), 2.8, DEEP)):
        p.horn("branch", (on(x0, y0, 1.4), on(x1, y1, 1.6), on(x2, y2, 1.3)), 0.8, 0.35, 5)
        flower(p, on(x2, y2, 1.6), size, (rnd.uniform(-0.3, 0.3), rnd.uniform(0, 0.4), 1), colours, spin=rnd.uniform(0, 72))
        flower(p, on((x0 + x1) / 2, (y0 + y1) / 2, 1.9), size * 0.7, (rnd.uniform(-0.4, 0.4), rnd.uniform(-0.2, 0.4), 1), DEEP if colours is not DEEP else PINK, spin=rnd.uniform(0, 72))
        p.box("rose", on((x1 + x2) / 2, (y1 + y2) / 2, 1.9), (0.65, 0.65, 0.65), turned(30, 40, 45), light=4)
    fall = falling_petals(rnd, 52, 72, 12, BLOWN)
    for v0, v1, off in ((0.1, 0.42, 2.8), (0.42, 0.72, 3.0), (0.72, 1.0, 3.2)):
        spot, out = place(0.5, (v0 + v1) / 2, off)
        p.picture(fall, spot, (12.6, 20.4 * (v1 - v0), 0.0), turned(-math.degrees(math.atan2(out[1], out[2])), 0, 0), sides="ns", light=8, rect=(0, round(72 * v0), 52, round(72 * v1)))
    # the yoke, held by two golden flowers
    p.horn("rose", ((-5.3, 0.2, 0.7), (-2.6, -1.4, 1.8), (2.6, -1.4, 1.8), (5.3, 0.2, 0.7)), 2.1, 2.1, 7, tip=False, flat=0.7)
    p.horn("cord", ((-4.7, -0.6, 1.8), (-2.0, -3.0, 2.4), (2.0, -3.0, 2.4), (4.7, -0.6, 1.8)), 0.7, 0.7, 9, tip=False)
    p.round("gold", (4.9, 0.2, 1.5), 1.8, 1.0, (90, 0, 0), True)
    flower(p, (4.9, 0.2, 2.1), 3.6, (0, 0, 1), PALE, spin=0, pair=True, light=6)
    return p


def sakura_coat(coat):
    """Under the plates: dark plum cloth with cords on the arms, white trousers with pink knees."""
    top, low = coat(5), coat(6)
    top.sleeve("plum", 7, "rose")
    low.all("chest", 0, 12, "plum").all("leg", 0, 12, "blossom", tone=-0.04)
    low.put("leg", "front", 0.5, 2, 3, 4, "rose", rim=("gold", "udew", 1)).put("leg", "outer", 1, 0, 2, 7, "rose", rim=("gold", "ew", 1))
    return top, low


PIECES = {
    "glowa_helm_sakury": (sakura_helm, "head"),
    "zbroja_sakury": (sakura_armour, "body"),
    "rekawice_sakury": (sakura_gauntlet, "arm"),
    "buty_sakury": (sakura_boot, "leg"),
    "peleryna_sakury": (sakura_cape, "cape"),
}
JOINTS = {"peleryna_sakury": CAPE_JOINTS}
COATS = {"zbroja_sakury": sakura_coat}
