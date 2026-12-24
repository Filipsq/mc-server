"""The six armour sets of Legendy as sculptures (measures and places: see legendy_armor_kit.py).

What a set looks like follows from what it gives: strength is heavy, wide and hot, speed is light cloth with lightning.
Every function fills the pieces of one set: head, body, arm (the right one; the left is its mirror image unless arm_l is
drawn too) and floats, parts of the body that move by themselves (ArmorLook.java): name -> piece.
"""

import math

from legendy_armor_kit import Piece, along, turned, unit

BACK = (0, 0, 1)


class Outfit:
    """arm_l: the left arm, where it is not the right one mirrored; cuff: how many boxes of an arm come before its gauntlet.
    hand, hand_l: the gauntlet as its wearer sees it, over a sleeve of the given cloth. It is always on their screen and
    very near, so it is hardly wider than a bare hand and nothing sticks out of it."""

    def __init__(self, sleeve):
        self.head, self.body, self.arm, self.arm_l, self.floats = Piece(), Piece(), Piece(), None, {}
        self.cuff, self.cuff_l, self.hand, self.hand_l, self.sleeve = None, None, Piece(), None, sleeve


def kragor():
    """Strength: a walking volcano. Boulders for shoulders, a furnace in the chest, a crater on the back."""
    s = Outfit("rock_kd")
    h = s.head
    # a great helm of slabs, lava between them
    h.box("lava", (0, 8.8, .6), (8.6, 1.3, 8.8))
    h.box("rock_k", (3.05, 9.6, .4), (4.7, 1.9, 10.2), (0, 0, -9), True)
    h.box("rock_kd", (0, 4.6, 5.2), (10, 8.4, 1.8))
    h.box("rock_k", (0, 7.4, 6), (8.4, 3.2, 1.6), (14, 0, 0))
    h.box("rock_k", (0, 3.4, 6), (7, 3, 1.4), (-6, 0, 0))
    h.box("rock_kd", (4.9, 4.8, .8), (1.8, 8, 8.6), pair=True)
    h.box("rock_k", (5.6, 3.2, -1.4), (1.4, 5.2, 6), (0, -8, 6), True)
    h.box("black", (0, 4.8, -4.4), (8.6, 3.6, .6))
    h.box("ember", (2.05, 5.05, -4.9), (2.7, 1.2, .5), (0, 0, 13), True)
    h.box("rock_k", (2.95, 7.5, -5.1), (6.3, 2.7, 3.1), (-8, 6, 11), True)     # a heavy frown
    h.box("steel", (0, 6.3, -6.5), (1.9, 4.6, 1.3), (-10, 0, 0))
    h.box("rock_kd", (0, 1.1, -4.9), (8.4, 3, 2.8), (10, 0, 0))                # the jaw
    h.box("steel_d", (0, .1, -6), (5.6, 2.4, 1.8), (16, 0, 0))
    h.box("rock_kd", (4.4, 1.7, -3), (2, 3.6, 4.4), (0, -10, 0), True)
    h.box("ember", (0, 2.75, -4.9), (7.2, .7, 1.5))
    h.horn(["tooth"], ((2.7, 1.9, -6.1), (3.3, 3.2, -6.9), (3, 5, -6.7)), 1.4, .6, 3, True)
    # horns of a bull: out, up, and forward at the tips
    h.horn(["horn_k"] * 7 + ["horn_h", "ember"], ((4.6, 7.2, .8), (10.6, 5.8, 2.2), (14.4, 10.4, .6), (11, 17.4, -5)), 4, 1, 13, True,
           bulge=.35, rings={1: "steel", 3: "steel_d"}, ribs=True)

    a = s.arm
    # shoulders: three slabs over a glowing core, a small crater on top
    a.box("lava", (3.2, 1, 0), (7.8, 5.6, 9), (0, 0, -11))
    a.box("rock_k", (3.3, 4.2, 0), (7.4, 2.3, 9.6), (0, 0, -9))
    a.box("rock_k", (3.9, 1.3, 0), (9.2, 2.1, 11), (0, 0, -13))
    a.box("rock_kd", (4.2, -1.6, 0), (8, 2, 9.8), (0, 0, -17))
    a.box("rock_kd", (3.1, 5.8, 0), (5.4, 1.5, 6.6), (0, 0, -9))
    a.box("lava", (3.1, 6.6, 0), (3.2, .3, 3.8), (0, 0, -9), whole=True)
    for z in (-2.6, 2.6):
        a.box("rock_k", (3.1, 6.8, z), (5, 1.5, 1.5), (0, 0, -9))
    a.box("rock_k", (1, 7, 0), (1.3, 1.5, 4.6), (0, 0, -9))
    a.box("lava", (6.3, 5.1, .5), (2.8, .7, 1.9), (0, 0, -40))                  # it runs over the edge
    a.box("lava", (8.45, 1.5, .5), (.5, 3.8, 1.9), (0, 0, -13))
    a.horn(["horn_k", "horn_k", "horn_k", "horn_h", "ember"], ((6.4, 2.6, -1.6), (10.2, 2.6, -2), (11.4, 8, -2.6)), 3, .9, 8, ribs=True)
    # arms: a cuff wide as a bucket and a fist of stone
    a.box("rock_kd", (1, -2.6, 0), (5.2, 5, 5.2))
    s.cuff = len(a.boxes)
    a.box("lava", (1, -6.8, 0), (6.6, 4.4, 6.6))
    a.box("rock_k", (1.1, -4.9, 0), (8.2, 2.1, 8.4), (0, 0, -3))
    for x, z, w, d in ((1.1, -3.5, 5.2, 1.2), (1.1, 3.5, 5.2, 1.2), (4.8, 0, 1.2, 5.6), (-2.7, 0, 1.2, 5.6)):
        a.box("rock_k", (x, -7.2, z), (w, 2.9, d))
    a.box("steel", (1.05, -9, 0), (7.8, 1.2, 8))
    a.box("rock_kd", (1, -10.9, 0), (6.3, 3, 6.5))
    for z in (-2.2, 0, 2.2):
        a.box("steel", (4.35, -11.2, z), (1.3, 2.2, 1.8), (0, 0, 8))
    a.horn(["horn_k", "horn_k", "horn_h", "ember"], ((4.6, -5.2, 1), (7.4, -5, 2.6), (8.2, -1.8, 4)), 2.1, .8, 6)
    o = s.hand
    o.box("rock_k", (1, -6, 0), (5.1, 1.2, 5.1))
    o.box("lava", (1, -7, 0), (4.5, 1.2, 4.5))
    o.box("rock_kd", (1, -8.7, 0), (4.8, 2.4, 4.8))
    o.box("steel", (1, -9.9, 0), (4.6, .8, 4.6))
    for z in (-1.5, 0, 1.5):
        o.box("rock_k", (3.35, -8.7, z), (.6, 1.7, 1.2))

    b = s.body
    # the breast: slabs around a furnace
    b.box("rock_kd", (0, 17.4, -3), (8.8, 9.6, 1.6))
    b.box("rock_k", (2.95, 21, -4.2), (5.7, 5.4, 3), (-7, 15, 3), True)
    b.box("steel", (2.9, 18.4, -4.7), (3.6, .9, 2.2), (-7, 15, 3), True)
    b.box("rock_kd", (4.8, 17.2, -1.6), (1.6, 8.6, 4.8), (0, 0, 3), True)
    b.round("steel_d", (0, 17.4, -4.4), 3.5, 1.7, (90, 0, 0))
    b.box("lava", (0, 17.4, -5.2), (4.4, 4.4, .5), whole=True)
    for x in (-1.45, 0, 1.45):
        b.box("steel", (x, 17.4, -5.7), (.62, 4.8, .6))
    b.box("steel", (0, 17.4, -5.75), (4.8, .6, .5))
    b.box("rock_k", (2.6, 14, -3.9), (4.6, 1.8, 1.9), (0, 10, -6), True)
    # collar
    b.box("rock_k", (0, 24.1, -4), (7.4, 2.4, 1.8), (18, 0, 0))
    b.box("rock_k", (4.2, 24.3, -.4), (1.7, 2.3, 7), (0, 0, -16), True)
    # belt with the face of the mountain
    b.box("steel_d", (0, 12.3, 0), (10.6, 2, 7.4))
    b.box("rock_k", (0, 12.1, -4.4), (4.6, 3.8, 1.8))
    b.box("ember", (1.05, 12.7, -5.35), (1.3, .7, .3), (0, 0, 14), True)
    b.box("ember", (0, 11.1, -5.35), (2.6, .5, .3))
    # plates on the hips, one over the other
    b.box("lava", (5.6, 8.4, 0), (.9, 5.2, 6), (0, 0, 13), True)
    b.box("rock_k", (5.8, 10, 0), (1.9, 3.2, 7.8), (0, 0, 13), True)
    b.box("rock_k", (6.5, 7.1, 0), (1.8, 3, 7.2), (0, 0, 17), True)
    b.box("rock_kd", (7, 4.6, 0), (1.5, 2.4, 6), (0, 0, 20), True)
    b.box("rock_k", (2.7, 9.9, -4), (4, 3.6, 1.5), (-9, 5, 3), True)
    b.box("rock_k", (2.7, 9.9, 4), (4, 3.6, 1.5), (9, -5, 3), True)

    # the volcano on the back leans away from the head: a core of lava in a coat of loose rocks
    v = Piece()
    tiers = ((5.6, 0, 4.2, 9), (4.4, 3.4, 3.6, 8), (3.2, 6.6, 3.4, 7))
    for i, (r, y, t, n) in enumerate(tiers):
        v.round("lava", (0, y, 0), r - .45, t + .6)
        for k in range(n):
            g = (k + (i % 2) * .5) * 360 / n
            c, sn = math.cos(math.radians(g)), math.sin(math.radians(g))
            wide = 2 * math.pi * r / n * (.98 if k % 3 else .8)
            up = (.5, -.3, .2, .7, -.1)[(k * 2 + i) % 5]
            v.box(("rock_k", "rock_kd", "rock_k")[(k + i) % 3], (r * c, y + up, r * sn), (2.1, t * (1.02 + .1 * (k % 2)), wide),
                  turned(0, -g, 0) @ turned(0, 0, 13 + (k % 3) * 3))
    v.box("lava", (0, 8.7, 0), (4.2, .4, 4.2), whole=True)
    v.horn(["horn_k", "horn_k", "horn_h", "ember"], ((5, .6, 0), (8.4, 1.8, .4), (9.2, 6.4, .8)), 2.5, .8, 7, True)
    v.horn(["horn_k", "horn_k", "horn_h", "ember"], ((3.8, 4.4, 1.4), (6.2, 5.4, 2.4), (6.6, 9, 3)), 2, .7, 6, True)
    b.extend(v.moved((0, 17.4, 6.4), turned(22)))
    b.box("rock_kd", (0, 18, 3.4), (8.8, 11, 1.6))
    return s


def veyra():
    """Speed: a storm dressed in silk. No plates at all: a deep hood, wide sleeves, coat tails and a ribbon that fly behind,
    lightning on the cloth and around the hands and feet."""
    s = Outfit("silk_w")
    h = s.head
    h.box("silk_n", (0, 8.8, .7), (9.2, 1, 9))
    h.box("silk_n", (0, 4.8, 4.9), (9.2, 8, 1))
    h.box("silk_n", (4.55, 4.5, .8), (1, 8.2, 8.6), pair=True)
    # the rim is an arch with a soft peak over the eyes, a seam of light runs along it
    arch = ((0, 10.5, -5.4), (3.6, 9.9, -5), (6.6, 9.2, -4.6), (5.2, 3.8, -4.6), (4.7, -.2, -3.2))
    h.band("silk_n", arch, 3, 1, 8, True, lambda t: (.2 + t, 1.1 - t, 0))
    h.band("run", tuple((x * .985, y - .1, z - 1.45) for x, y, z in arch), .5, .55, 8, True, lambda t: (.2 + t, 1.1 - t, 0))
    # its end is swept back by the wind
    h.horn(["silk_n", "silk_n", "silk_n", "silk_s", "volt"], ((0, 7.4, 3), (0, 10.8, 7.6), (0, 9, 12), (0, 5.6, 15.4)), 7.4, 1, 9, flat=.42, side=(0, 1, 0))
    h.box("black", (0, 5, -4.2), (8.4, 7.4, .3))
    h.box("volt", (1.95, 5, -4.5), (2.9, .95, .35), (0, 0, 17), True)
    h.box("volt", (3.25, 5.85, -4.45), (1.1, .6, .3), (0, 0, 36), True)
    # a scarf over the mouth
    h.box("silk_s", (0, 1.6, -4.7), (8, 3.4, 1), (5, 0, 0))
    h.box("silk_s", (2.05, 3.2, -4.85), (4.4, 1.2, .9), (4, 0, -14), True)
    h.box("silk_d", (0, 1.3, -5.28), (7.6, .35, .2), (5, 0, 0))
    # wings of lightning at the temples, swept back
    h.box("brass", (5.5, 6.1, -2), (.7, 2.5, 2.5), (45, 0, 0), True)
    h.box("star", (5.95, 6.1, -2), (.3, 1.2, 1.2), (45, 0, 0), True)
    for y, up, long, mat in ((6.9, .74, 11, "silk_s"), (6.2, .4, 9.4, "silk_w"), (5.5, .08, 7.4, "silk_s")):
        way = unit((.3, up, 1))
        base = (5.8, y, -1.6)
        h.horn([mat, mat, mat, "volt"], (base, tuple(base[i] + way[i] * long * .5 + (0, .5, 0)[i] for i in range(3)),
                                         tuple(base[i] + way[i] * long for i in range(3))), 1.9, .8, 5, True, flat=.22, side=(1, 0, 0))

    a = s.arm
    # a short drape instead of a shoulder plate, a sleeve that opens towards the hand
    a.box("silk_n", (1, 3, 0), (4.9, .8, 5))
    a.flare("silk_n", (1.1, 3.2, 0), (4.6, 4.8), (7.6, 7.4), 4.4, .45, hem=("run", .55), sides="nse", turn=(0, 0, 5), folds=3)
    a.box("brass", (2.2, 3.5, 0), (2.2, .6, 2.2), (0, 45, -4))
    a.box("star", (2.2, 3.8, 0), (1.1, .6, 1.1), (0, 45, -4))
    a.box("silk_w", (1, -3.4, 0), (4.5, 11, 4.5))
    s.cuff = len(a.boxes)
    a.flare("silk_n", (1, -2, .1), (5, 5), (7, 6.8), 7, .4, lining="silk_w", hem=("run", .55), sides="new", turn=(-4, 0, 0), folds=3)
    a.flare("silk_n", (1, -2, .1), (5, 5), (7, 14), 9.4, .4, lining="silk_w", hem=("run", .55), sides="s", turn=(-4, 0, 0), folds=3)
    for x in (-2, 4):
        a.box("silk_n", (x, -7.6, 3.7), (.4, 6.4, 3.8), (-24, 0, 0))
    a.flare("silk_w", (1, -7.6, 0), (4.7, 4.7), (6, 6), 3.2, .35, folds=2)
    a.box("vein1", (4.75, -5.6, 0), (0, 7, 7), (0, 0, 8), whole=True, only=("east",))
    a.box("vein2", (1, -5.6, -3.6), (7, 7, 0), (8, 0, 0), whole=True, only=("north",))
    o = s.hand
    o.flare("silk_n", (1, -3, 0), (4.5, 4.5), (5, 5), 5.6, .3, hem=("run", .45), folds=2)
    o.box("silk_w", (1, -8.4, 0), (4.1, 3.6, 4.1))

    b = s.body
    b.box("silk_s", (0, 24.2, 0), (9, 1.8, 7), (4, 0, 0))                          # the scarf around the neck
    b.box("silk_s", (0, 23.1, -3.2), (7, 1.5, 1.3), (22, 0, 0))
    b.box("silk_w", (0, 18.4, -2.7), (7, 10.8, .9))                                 # white silk under an open coat
    b.box("silk_d", (.5, 21, -3.2), (.4, 6, .2), (0, 0, -34))
    b.box("silk_d", (-.7, 20.6, -3.2), (.4, 5, .2), (0, 0, 34))
    b.box("silk_n", (3.5, 18.6, -3.2), (3.2, 10.6, .7), (0, 6, 9), True)
    b.box("run", (1.95, 18.8, -3.45), (.5, 10.6, .7), (0, 6, 9), True)
    b.box("silk_n", (4.7, 18.4, 0), (.7, 11, 6), pair=True)
    b.box("silk_n", (0, 18.6, 3), (9.8, 11, .7))
    b.round("silk_w", (0, 19.2, 3.5), 3.5, .5, (90, 0, 0))                          # a bolt in a white field on the back
    for at, size, z in (((.95, 20.7, 3.95), (1.3, 3.4, .5), -30), ((0, 19.2, 3.98), (3.4, 1, .5), 8), ((-.95, 17.7, 3.95), (1.1, 3.6, .5), -30)):
        b.box("volt", at, size, (0, 0, z))
    b.box("vein2", (0, 18.4, 4.35), (10, 11, 0), whole=True, only=("south",))
    b.box("silk_y", (0, 13.4, 0), (10.4, 2.6, 6.8))                                 # sash
    b.box("silk_w", (0, 13.4, 0), (10.6, .7, 7))
    b.box("brass", (0, 13.4, -3.8), (3, 3, .8), (0, 0, 45))
    b.box("star", (0, 13.4, -4.25), (1.7, 1.7, .7), (0, 0, 45))
    b.box("silk_y", (-2.2, 9.9, -3.9), (1.5, 6, .4), (-7, 0, -8))
    b.box("silk_y", (-3.5, 10.6, -3.8), (1.3, 4.6, .4), (-7, 0, -18))
    b.flare("silk_n", (0, 12.8, .3), (9.8, 6), (14, 9.6), 8.6, .45, lining="silk_s", hem=("run", .55), sides="ew", folds=3)
    b.box("vein1", (7.1, 8.4, .3), (0, 8, 8.4), (0, 0, 14), True, whole=True, only=("east",))

    # coat tails: they hang down the back and rise when the player runs
    t = Piece()
    for x, n, z in ((1.2, 10.6, 0), (3.4, 11.6, .3), (5.2, 9.6, -.1)):
        g = 2 + x * 1.7
        m, own = (turned(lean, 5 if z else -5, g) for lean in (-6, 0))              # its wearer does not look at it from above
        t.box("silk_n", (x + n * .07, 12.8 - n / 2, 3.6 + z), (2.5, n, .4), m, True, own=own)
        t.box("run", (x + n * .07 + math.sin(math.radians(g)) * n * .48, 12.9 - n, 3.6 + z + n * .05), (2.6, .6, .55), m, True, own=own)
    s.floats["tails"] = t

    # a ribbon that floats behind the shoulders in an arch, its ends fly; its wearer sees one side only, turned to the back
    def turning(first, last):
        return lambda t: tuple(first[i] + (last[i] - first[i]) * t for i in range(3))
    way, own = turning((0, -.3, 1), (.8, 0, .6)), turning((0, -.3, 1), (.25, 0, 1))
    r = Piece()
    r.band("silk_w", ((0, 35.4, 9.6), (6.4, 35.6, 9.6), (14, 32.4, 8.6), (14.4, 23, 7)), 2.3, .35, 14, True, way, own=own)
    r.band("run", ((0, 36.5, 9.9), (7, 36.7, 9.9), (15.2, 33.2, 8.9), (15.3, 23, 7)), .45, .5, 14, True, way, own=own)
    s.floats["ribbon"] = r
    way, own = turning((.8, 0, .6), (1, .3, .2)), turning((.25, 0, 1), (.6, -.3, .8))
    e = Piece()
    e.band("silk_w", ((14.4, 23.4, 7.1), (14.4, 18, 5.6), (10.4, 14, 7), (13, 9, 11), (11.8, 4.4, 16)), 2.3, .35, 15, True,
           way, ["silk_w", "silk_w", "silk_s", "silk_s", "volt"], 1, own)
    e.band("run", ((15.3, 23.4, 7.1), (15.3, 18, 5.6), (11.3, 14, 7), (13.8, 9, 11), (12.2, 4.6, 16)), .45, .5, 15, True, way, own=own)
    s.floats["ends"] = e
    for i in (1, 2, 3):
        k = s.floats["spark%d" % i] = Piece()
        k.box("bolt%d" % i, (0, 0, 0), (13, 13, 0), whole=True, only=("north",))
    return s


def skeld():
    """Skills and ULT: a frost dragon. His jaws hold the face, his spine stands on the back, power gathers in crystals."""
    s = Outfit("scale_d")
    h = s.head
    h.box("scale", (0, 8.7, .8), (9.4, 1.5, 9.6))
    h.box("scale", (0, 4.8, 5), (9.6, 7.8, 1.2))
    h.box("scale", (4.75, 4.9, 1.2), (1.2, 7.6, 7.8), pair=True)
    # the upper jaw is the visor
    h.box("scale", (0, 8.3, -4.9), (8.4, 2.4, 3), (6, 0, 0))
    h.box("scale", (0, 7.5, -7.6), (5.6, 2, 4), (9, 0, 0))
    h.box("frost", (0, 8.6, -7.2), (3.2, 1, 4.6), (9, 0, 0))
    h.box("black", (1.35, 7.9, -9.6), (.9, .8, .3), pair=True)
    h.box("core", (3.5, 8.7, -5.6), (1.7, 1.1, 1.8), (0, 24, 10), True)
    h.box("frost", (3.4, 9.6, -5), (2.6, .9, 3.6), (4, 20, 14), True)
    for x, z, n in ((2.2, -9.1, 1.8), (2.45, -7.6, 1.4), (2.6, -6.2, 1.6), (3.8, -4.9, 1.3)):
        h.horn(["tooth"], ((x, 6.7, z), (x, 6.7 - n, z + .1)), 1, .4, 2, True)
    h.shard("cryst", (0, 8.8, -8), (0, 1, .35), 3.2, 1.3, "core")
    # the lower jaw
    h.box("scale_d", (0, .2, -4.9), (7.2, 1.6, 3), (-8, 0, 0))
    h.box("scale_d", (4.3, 1.2, -2.4), (1.3, 2.6, 5), pair=True)
    for x, z in ((2.7, -6), (1.1, -6.3)):
        h.horn(["tooth"], ((x, .8, z), (x, 2.2, z)), .8, .35, 2, True)
    # horns swept back
    h.horn(["frost", "frost", "cryst", "core"], ((3.2, 8.6, -.6), (4.4, 13, .8), (6.4, 15.6, 6.4), (8.8, 14.4, 12.4)), 2.7, .7, 9, True, rings={1: "silver"})
    h.horn(["frost", "cryst"], ((4.9, 5.4, 1.6), (7.6, 5.6, 4.4), (9.2, 7.6, 8.6)), 1.9, .6, 5, True)
    for i, (z, n) in enumerate(((-1.6, 3.4), (1.2, 3.8), (4, 3.2))):
        h.shard("cryst", (0, 9.2 - i * .1, z), (0, 1, .7), n, 1.5, "core")
    # fins of the cheeks
    h.box("web", (5.9, 3.4, 3.2), (.35, 4.2, 4.6), (0, 30, -8), True)
    h.box("frost", (6, 5.3, 3.4), (.7, .7, 5.4), (14, 30, 0), True)

    a = s.arm
    a.box("scale", (2.2, 3, 0), (6.6, 2.2, 7.2), (0, 0, -9))
    a.box("scale", (2.9, .9, 0), (7.2, 2.2, 8), (0, 0, -13))
    a.box("scale_d", (3.2, -1.3, 0), (6.4, 2, 7.2), (0, 0, -17))
    a.box("frost", (6, .2, 0), (.8, 1.5, 8.3), (0, 0, -13))
    a.box("frost", (5.9, -2, 0), (.7, 1.3, 7.4), (0, 0, -17))
    a.tufts("fluff", [(-.2 + (i % 2) * .9, 3.9, z) for i, z in enumerate((-3, -1.4, .2, 1.8, 3.2))], (2.6, 2, 2.2), 3)
    for at, way, n, w, m in (((2.6, 3.4, -.6), (.35, 1, -.1), 7.4, 2.6, "cryst"), ((4.2, 2.8, 1.6), (.8, .8, .5), 5.8, 2.2, "cryst"),
                             ((3.8, 2.8, -2.4), (.65, .8, -.6), 5, 2, "cryst_l"), ((2, 3.2, 2.2), (.1, 1, .7), 4.6, 1.8, "cryst_l"),
                             ((5.6, 1.6, -.6), (1, .3, -.2), 3.8, 1.7, "cryst")):
        a.shard(m, at, way, n, w, "core", root="cryst_d")
    a.box("scale_d", (1, -2.2, 0), (4.8, 7, 4.8))
    s.cuff = len(a.boxes)
    a.box("scale", (1, -7.2, 0), (6, 4.8, 6))
    a.tufts("fluff", [(x, -4.6, z) for x, z in ((-1.4, -2.8), (1, -3.1), (3.2, -2.8), (-1.4, 2.8), (1, 3.1), (3.2, 2.8), (-2.2, 0), (4.2, 0))], (2.5, 1.7, 2.3), 5)
    a.box("frost", (4.3, -7.3, 0), (.9, 4.4, 4), (0, 0, 3))
    a.box("core", (4.75, -7.2, 0), (.5, 2.2, 1.2), (0, 0, 3))
    a.shard("cryst", (4, -6, 1.8), (.7, .7, .8), 4.6, 1.7, "core")
    a.shard("cryst", (3.8, -8, 2), (.6, .3, .9), 3.4, 1.4, "core")
    a.box("scale_d", (1, -10.6, 0), (5.1, 2.4, 5.1))
    for z in (-1.7, 0, 1.7):
        a.horn(["cryst"], ((3.4, -10.4, z), (4.8, -11.2, z), (4.6, -13, z)), 1.1, .45, 3)
    o = s.hand
    o.box("scale", (1, -8.2, 0), (4.6, 3.8, 4.6))
    o.tufts("fluff", [(x, -6, z) for x, z in ((-.6, -1.9), (1, -2), (2.6, -1.9), (-.6, 1.9), (1, 2), (2.6, 1.9), (-1, 0), (3, 0))], (1.7, 1, 1.5), 5)
    o.box("frost", (3.35, -8.3, 0), (.5, 2.9, 2.8))
    o.box("core", (3.65, -8.2, 0), (.3, 1.5, .8))

    b = s.body
    b.box("scale_d", (0, 17.6, -3), (8.8, 9.6, 1.2))
    for x, y, w, m, z in ((2.55, 21.2, 5.4, "scale", -9), (2.4, 18.2, 5, "scale", -11), (2.15, 15.4, 4.5, "scale_d", -13)):
        b.box(m, (x, y, -3.9), (w, 3.5, 1.5), (-5, 9, z), True)
        b.box("frost", (x, y - 1.6, -4.25), (w, .7, 1.4), (-5, 9, z), True)
    b.box("scale_d", (4.8, 17.4, 0), (1.2, 9, 6), pair=True)
    b.box("silver", (0, 20.2, -4.8), (4, 4, 1.2), (0, 0, 45))
    b.box("core", (0, 20.2, -5.4), (2.7, 2.7, .8), (0, 0, 45), whole=True)
    for x, y in ((0, 2.7), (0, -2.7), (2.7, 0), (-2.7, 0)):
        b.shard("cryst", (x * .8, 20.2 + y * .8, -4.9), (x, y, -.4), 2.4, 1.1)
    # a mantle of snow
    b.tufts("fluff", [(x, 24.1 - abs(x) * .06, -3.5) for x in (-3.6, -1.8, 0, 1.8, 3.6)], (2.6, 2.4, 2.2), 7)
    b.tufts("fluff", [(4.8, 24.2, z) for z in (-1.8, .2, 2.2)], (2.2, 2.2, 2.4), 8, True)
    b.tufts("fluff", [(x, y, 3.9 + (24 - y) * .06) for y, xs in ((23.8, (-3.4, -1.2, 1.2, 3.4)), (21.8, (-3.9, -1.9, 1.9, 3.9)),
                                                                (19.8, (-3.4, 3.4))) for x in xs], (2.7, 2.8, 1.9), 9, hang=.5)
    # his spine
    b.box("scale_d", (0, 18, 3.3), (8.6, 11, 1.3))
    b.box("frost", (0, 18, 4), (2.4, 11, 1))
    for y, n, w in ((22.4, 6.8, 2.7), (20, 6.2, 2.5), (17.6, 5.2, 2.2), (15.4, 4.2, 1.9), (13.4, 3.2, 1.6)):
        b.shard("cryst", (0, y, 3.9), (0, .62, .8), n, w, "core", root="cryst_d")
    for y, n in ((21.2, 3.8), (18.6, 3.4), (16.2, 2.8)):
        b.shard("cryst_l", (1.7, y, 3.9), (.6, .5, .75), n, 1.4, "core", True, root="cryst_d")
    b.box("silver", (0, 12.8, 0), (10.2, 1.7, 6.8))
    b.box("cryst", (0, 12.8, -3.7), (2.4, 2.4, .8), (0, 0, 45))
    b.box("core", (0, 12.8, -4.1), (1.2, 1.2, .4), (0, 0, 45))
    b.box("scale", (5.5, 10, 0), (1.3, 4.4, 6.8), (0, 0, 13), True)
    b.box("scale_d", (6.2, 7.2, 0), (1.2, 3, 6.2), (0, 0, 17), True)
    b.box("frost", (6.75, 5.7, 0), (1.3, .7, 6.4), (0, 0, 17), True)
    b.box("scale", (2.6, 10.2, -3.6), (3.9, 3.4, 1.1), (-8, 5, 3), True)
    b.box("frost", (2.6, 8.7, -3.85), (3.9, .7, 1.1), (-8, 5, 3), True)
    b.box("scale", (2.6, 10.2, 3.6), (3.9, 3.4, 1.1), (8, -5, 3), True)

    # crystals that circle around the player
    o, c = Piece(), Piece()
    c.shard("cryst_l", (0, 0, 0), (0, 1, 0), 3.4, 1.9, "core")
    c.shard("cryst_l", (0, .6, 0), (0, -1, 0), 3, 1.9, "core")
    for g in (0, 120, 240):
        o.extend(c.moved((12, 14, 0), turned(0, 0, -10)).moved(m=turned(0, g, 0)))
    s.floats["crystals"] = o
    return s


def _shroom(p, at, way, size, cap="cap_r", dots=3, seed=1):
    """A mushroom standing at a place and leaning some way; size is the radius of its cap."""
    way = unit(way)
    m = along(way)
    at = tuple(float(v) for v in at)

    def spot(x, y, z):
        return tuple(at[k] + (m @ (x, y, z))[k] for k in range(3))
    r = size
    p.box("stalk", spot(0, r * .6, 0), (r * .7, r * 1.3, r * .7), m)
    p.round("gill", spot(0, r * 1.2, 0), r * .82, r * .16, m)
    p.round(cap, spot(0, r * 1.42, 0), r, r * .36, m)
    p.round(cap, spot(0, r * 1.74, 0), r * .74, r * .32, m)
    p.box(cap, spot(0, r * 1.98, 0), (r * .8, r * .2, r * .8), m)
    for i in range(dots):
        g = i * 2.4 + seed
        f = .78 if i % 2 else .5
        p.box("pearl", spot(r * f * math.cos(g), r * (1.62 if i % 2 else 1.92), r * f * math.sin(g)), (r * .3, r * .2, r * .3), m)


def zarodnik():
    """Life: the forest grew a ribcage of bark around a beating heart."""
    s = Outfit("bark_l")
    h = s.head
    # the cap: round, warm, a little askew
    c = Piece()
    c.round("gill", (0, -1.3, 0), 8, .9)
    c.round("cap_r", (0, .1, 0), 9, 2.1)
    c.round("cap_r", (0, 2, 0), 7.6, 1.9)
    c.round("cap_r", (0, 3.7, 0), 5.4, 1.6)
    c.round("cap_r", (0, 5, 0), 2.9, 1.1)
    for g, r, y, n in ((-95, 8.3, 1.1, 2.6), (-40, 8.5, .9, 2), (10, 8.2, 1.1, 2.4), (62, 8.4, .9, 1.9), (118, 8.2, 1.1, 2.6), (170, 8.4, 1, 2.1), (222, 8.3, 1, 2.3),
                       (-70, 6.2, 2.9, 2.2), (28, 6.3, 2.9, 2), (140, 6.2, 2.9, 2.3), (205, 6, 2.9, 1.7), (-10, 3.6, 4.5, 2), (110, 3.8, 4.4, 1.7), (230, 3.6, 4.5, 1.9)):
        q = math.radians(g)
        c.box("pearl", (r * math.cos(q) * .93, y, r * math.sin(q) * .93), (n, 1.1, n), (0, -g, 0))
    _shroom(c, (3.4, 3.6, 3), (.35, 1, .3), 1.9, "cap_o", 2)
    _shroom(c, (-1.6, 5, .6), (-.25, 1, .1), 1.5, "cap_o", 2, 2)
    for g, n in ((-128, 2.8), (-52, 2), (-14, 3.4), (40, 2.4), (92, 3.2), (150, 2.2), (196, 3)):
        q = math.radians(g)
        x, z = 8 * math.cos(q), 8 * math.sin(q)
        c.box("moss_d", (x, -1.6 - n / 2, z), (.4, n, .4))
        c.box("spore", (x, -1.8 - n, z), (1.1, 1.3, 1.1), (0, 30, 0))
    h.extend(c.moved((0, 10.3, .3), turned(5, 0, -6)))
    h.box("moss", (0, 8.2, .2), (9, 1, 9))
    h.box("moss", (0, 4.6, 4.6), (9, 7, 1))
    h.box("moss", (4.55, 5, 1.2), (.9, 6.4, 7), pair=True)
    h.tufts("moss", [(4.7, 2, z) for z in (-1, 1.4, 3.6)], (1.2, 2.6, 2), 2, True)
    h.tufts("moss_d", [(x, .8, 4.8) for x in (-3.4, -1.2, 1.1, 3.3)], (2.4, 2.8, 1.2), 4)
    h.box("leaf", (5.6, 6.4, -1.4), (.4, 1.7, 3.4), (18, 34, 0), True)

    a = s.arm
    # a mushroom instead of a shoulder plate
    c = Piece()
    c.round("gill", (0, -1, 0), 4.6, .8)
    c.round("cap_r", (0, 0, 0), 5.2, 1.6)
    c.round("cap_r", (0, 1.4, 0), 4.2, 1.5)
    c.round("cap_r", (0, 2.5, 0), 2.6, 1)
    for g, r, y, n in ((-60, 4.7, .8, 1.8), (0, 4.8, .8, 1.5), (55, 4.7, .8, 1.9), (125, 4.7, .8, 1.6), (-120, 4.7, .8, 1.6), (25, 3, 2.1, 1.6), (-100, 3, 2.1, 1.4), (160, 2.8, 2.1, 1.5)):
        q = math.radians(g)
        c.box("pearl", (r * math.cos(q) * .93, y, r * math.sin(q) * .93), (n, .9, n), (0, -g, 0))
    a.extend(c.moved((2.6, 3, 0), turned(0, 0, -20)))
    _shroom(a, (4.4, -.6, 2), (.9, .8, .6), 1.8, "cap_o", 2)
    _shroom(a, (4.2, -1, -1.6), (1, .55, -.5), 1.4, "cap_o", 2, 3)
    a.box("bark_l", (1, -1.8, 0), (4.7, 6.4, 4.7))
    a.tufts("moss", [(3.4, -3.8, -1.6), (3.5, -4.2, 1), (-.6, -4, -2.4), (1.4, -4.1, 2.5)], (1.7, 1.9, 1.7), 6)
    s.cuff = len(a.boxes)
    a.box("bark_l", (1, -7.4, 0), (5.7, 4.6, 5.7))
    a.box("bark", (1, -5.2, 0), (6.5, 1.3, 6.5), (0, 0, -3))
    a.box("bark", (1, -9.4, 0), (6.2, 1, 6.2), (0, 0, 3))
    a.tufts("moss", [(x, -4.9, z) for x, z in ((-1.4, -2.7), (1, -3), (3.3, -2.6), (3.6, 1.4), (1.6, 3))], (1.8, 1.3, 1.6), 8)
    for y, z in ((-6.8, -1.4), (-8, .8), (-6.9, 1.9)):
        a.box("spore", (3.95, y, z), (.5, 1, 1), (45, 0, 0))
    a.box("bark", (1, -10.9, 0), (4.8, 2, 4.8))
    o = s.hand
    o.box("bark_l", (1, -8, 0), (4.4, 3.8, 4.4))
    o.box("bark", (1, -6.4, 0), (4.8, .9, 4.8), (0, 0, -3))
    o.box("bark", (1, -9.7, 0), (4.6, .9, 4.6), (0, 0, 2))
    o.tufts("moss", [(x, -6.1, z) for x, z in ((-.7, -2), (1, -2.1), (2.8, -1.9), (3, 1.2), (1.4, 2.1))], (1.3, .9, 1.2), 8)
    for y, z in ((-7.6, -1.2), (-8.6, .5), (-7.7, 1.4)):
        o.box("spore", (3.25, y, z), (.4, .8, .8), (45, 0, 0))

    b = s.body
    b.box("black", (0, 18.6, -3.1), (7.4, 8.4, .5))
    b.box("bark_l", (4.5, 18, -.6), (1.4, 10.4, 6), pair=True)
    # ribs of bark hold it
    b.horn(["bark", "bark_l"], ((5, 22, -1.8), (4.2, 23, -5), (.3, 22.8, -4.5)), 1.7, 1.3, 5, True)
    for y, drop, w in ((16.2, -.5, 1.6), (14.3, -.5, 1.4)):
        b.horn(["bark", "bark_l"], ((5, y + .4, -1.8), (4.4, y, -5.2), (.3, y - drop, -4.4)), w, w * .8, 5, True)
    b.horn(["bark", "bark_l"], ((5, 20.8, -2), (5.2, 20.6, -4.8), (3.4, 20.2, -5.3)), 1.3, .7, 4, True)
    b.horn(["bark", "bark_l"], ((5, 18, -2), (5, 18.2, -4.8), (3, 18.2, -5.3)), 1.3, .7, 4, True)
    b.tufts("moss", [(x, 24.1, -3.4) for x in (-3.4, -1.5, .4, 2.2, 3.8)], (2.5, 2, 2), 3)
    b.tufts("moss", [(4.7, 24.2, z) for z in (-1.6, .6, 2.6)], (2, 2, 2.4), 5, True)
    # the skirt of a mushroom
    b.box("leather", (0, 13, 0), (9.8, 1.6, 6.4))
    b.round("cap_r", (0, 12, 0), 6.3, 1.3)
    for layer, (n, r, y, long, lean, mat) in enumerate(((8, 5, 9.8, 4.4, 24, "gill"), (8, 5.3, 10.4, 3.6, 34, "petal"))):
        for i in range(n):
            g = (i + layer * .5) * 360 / n
            q = math.radians(g)
            m, own = (turned(0, -g, 0) @ turned(0, 0, k) for k in (lean, 12))         # its wearer does not look at it from above
            b.box(mat, ((r + 1) * math.cos(q) * 1.06, y, (r - .2) * math.sin(q)), (.5, long, 4.3), m, own=own)
            if layer:
                b.box("pearl", ((r + 2.1) * math.cos(q) * 1.06, y - long * .44, (r + .9) * math.sin(q)), (.7, .7, 3.4), m)
    for x, z in ((6.6, -3.4), (7.2, 1.4), (3, -6), (3.4, 6)):
        b.box("spore", (x, 7.4, z), (1, 1.2, 1), (0, 35, 0), True)
    # the back is a small wood
    b.box("moss", (0, 18.2, 3.6), (8.8, 11.4, 1.4))
    b.tufts("moss", [(x, y, 4.4) for y, xs in ((23, (-3, 0, 3)), (17, (-3.6, 3.4)), (13.2, (-3, -.8, 1.6, 3.6))) for x in xs], (3, 3, 1.6), 11, hang=.6)
    _shroom(b, (-1.9, 18.6, 4.4), (-.28, 1, .75), 3.9, "cap_r", 5)          # all lean so far back that their caps never
    _shroom(b, (2.7, 16.6, 4.4), (.35, .85, 1), 2.7, "cap_o", 4, 2)         # look at the eyes of the wearer
    _shroom(b, (.6, 14.2, 4.4), (.05, .5, 1), 1.9, "cap_r", 3, 4)
    _shroom(b, (-3.2, 14.6, 4.2), (-.5, .5, .8), 1.6, "cap_o", 2, 5)

    # the heart has the shape of the hearts on the screen and beats, so it is a part of its own
    c, p = Piece(), .8
    for y, x, w, n in ((2, 1.5, 2, 1), (.5, 0, 7, 2), (-1, 0, 5, 1), (-2, 0, 3, 1), (-3, 0, 1, 1)):
        c.box("heart", (x * p, 19.7 + y * p, -4.3), (w * p, n * p + .02, 1.7), pair=x > 0)
    c.box("petal", (2 * p, 19.7 + p, -5.2), (p, p, .15))
    s.floats["heart"] = c
    # two rings of spores that rise around the player
    for name, spots in (("spores1", ((0, 8, 0, 1.1), (85, 10.5, 2.5, .8), (190, 7.5, 1, .9), (265, 11, 3.5, 1.2))),
                        ("spores2", ((40, 10, 1.5, 1), (130, 8, 3, 1.2), (225, 11, 0, .8), (310, 8.5, 2.5, 1)))):
        o = s.floats[name] = Piece()
        for g, r, y, n in spots:
            q = math.radians(g)
            o.box("spore", (r * math.cos(q), y, r * math.sin(q)), (n, n, n), (0, 45 - g, 0))
    return s


def nox():
    """Critical hits: an assassin of the void. Everything is a blade: shoulders, crown, and six more hang in the air."""
    s = Outfit("void")
    h = s.head
    h.box("void", (0, 8.7, .6), (9.4, 1.2, 9.2))
    h.box("void", (0, 4.4, 4.9), (9.4, 8.2, 1))
    h.box("void", (4.75, 4.4, .7), (1, 8.2, 8.2), pair=True)
    h.box("void", (2.5, 8.4, -4.7), (5.6, 1.8, 2.2), (-6, 0, -15), True)
    h.box("void", (5, 4.2, -4.2), (1.2, 8, 1.8), (0, -14, 3), True)
    h.box("void_d", (0, 8.6, 5.6), (7, 2.4, 3.6), (-24, 0, 0))
    h.box("void_d", (0, 6.6, 7.8), (5, 2.4, 3.4), (-52, 0, 0))
    h.box("void_d", (0, 3.8, 9), (3.2, 2, 3.4), (-74, 0, 0))
    # a mask as pale as the moon
    h.box("black", (0, 4.4, -4.2), (8.4, 8, .4))
    h.box("silver", (0, 5.9, -4.65), (6.6, 3.4, .7))
    h.box("silver", (0, 3, -4.7), (5.4, 3.4, .7))
    h.box("silver", (0, .9, -4.75), (3.4, 1.6, .7))
    h.box("silver", (0, 3.9, -5.1), (.9, 3.2, .6))
    h.box("black", (1.75, 5, -4.95), (2.6, 1.6, .3), (0, 0, 16), True)
    h.box("curse", (1.75, 5, -5.05), (1.8, .8, .3), (0, 0, 16), True)
    h.box("curse", (-1.8, 2.4, -5), (.5, 3, .25))
    h.box("night_d", (0, 1.6, -5.05), (2, .4, .2))
    # a crown of blades
    h.box("brass", (0, 7.9, -5.5), (3.4, 1, .9))
    h.box("brass", (3.2, 8.2, -5), (3.4, .9, .9), (0, -16, 10), True)
    h.horn(["silver", "silver", "curse"], ((0, 8, -5.6), (0, 11.4, -6.4), (0, 15.2, -5)), 1.7, .5, 5, flat=.45)
    for x, y, lean in ((2.2, 13.4, 1), (4.3, 11.8, 2.6)):
        h.horn(["silver", "silver", "curse"], ((x, 8.2, -5.3 + x * .12), (x + lean, 10.6, -5.8 + x * .2), (x + lean * 1.2, y, -4.4 + x * .3)), 1.4, .4, 4, True, flat=.45)

    a = s.arm
    a.box("night", (1.9, 2.9, 0), (5.8, 1.6, 6.4), (0, 0, -10))
    a.box("night", (2.7, 1.2, 0), (5.6, 1.8, 7), (0, 0, -15))
    a.box("silver", (2.6, 2.15, 0), (6.4, .5, 7.2), (0, 0, -12))
    a.box("curse", (3.9, 2.7, 0), (1.6, .9, 1.6), (0, 45, -10))
    # three curved blades
    for z, z2, n, w in ((-2.2, -4.4, 1, 2.6), (.3, .2, 1.16, 2.8), (2.6, 4.8, .9, 2.4)):
        a.horn(["night", "silver", "silver", "curse"], ((3.2, 2.4, z), (3.2 + 5.6 * n, 2.6, z2 * .8), (3.2 + 6.6 * n, 2.4 + 6 * n, z2), (3.2 + 2.6 * n, 2.4 + 9.6 * n, z2 * 1.05)),
               w, .4, 9, flat=.3, side=(0, 0, 1))
    a.box("void", (1, -1.8, 0), (4.7, 6.4, 4.7))
    s.cuff = len(a.boxes)
    a.box("night", (1, -7, 0), (5.4, 4.8, 5.4))
    a.box("silver", (1, -4.8, 0), (5.9, .7, 5.9))
    a.box("silver", (1, -9.2, 0), (5.8, .6, 5.8))
    a.box("curse", (3.8, -7, 0), (.4, 3.2, .8))
    a.horn(["silver", "silver", "curse"], ((3.7, -8.8, -.6), (7.8, -7.4, .4), (7.2, -.6, 2.6)), 2.6, .4, 7, flat=.28, side=(0, 0, 1))
    a.box("night_d", (1, -10.5, 0), (4.8, 2.2, 4.8))
    for z in (-1.6, 0, 1.6):
        a.horn(["silver"], ((3, -10.8, z), (4.2, -11.8, z), (3.8, -13.6, z)), 1, .35, 3)
    a.box("void", (1, -6.4, 3.4), (4, 5.6, .4), (-16, 0, 0))
    a.box("void_d", (2, -9.6, 4.6), (1.6, 3.4, .4), (-16, 0, 0))
    a.box("void_d", (-.2, -9, 4.4), (1.6, 2.2, .4), (-16, 0, 0))
    o = s.hand
    o.box("night", (1, -7.6, 0), (4.5, 3.6, 4.5))
    o.box("silver", (1, -6, 0), (4.8, .6, 4.8))
    o.box("silver", (1, -9.3, 0), (4.7, .5, 4.7))
    o.box("curse", (3.2, -7.6, 0), (.4, 2.7, .7))
    o.box("night_d", (1, -9.8, 0), (4.3, .9, 4.3))

    b = s.body
    b.box("night_d", (0, 17.8, -2.9), (8.6, 10.6, 1))
    b.box("night", (2.35, 21.2, -3.7), (4.7, 4.4, 1.5), (-6, 13, 7), True)
    b.box("silver", (2.4, 23.2, -3.6), (4.6, .6, 1.7), (-6, 13, 7), True)
    for y, n in ((18.4, 1), (16.4, .96), (14.6, .9)):       # ribs of silver
        b.horn(["silver"], ((.7, y - .5, -4), (3.4 * n, y - .3, -4.5), (5.1 * n, y + 1.2, -1.4)), 1.05, .7, 5, True)
    b.box("night", (0, 17, -3.7), (1.6, 7, 1))
    b.box("silver", (0, 20.6, -4.4), (3.3, 3.3, .8), (0, 0, 45))
    b.box("curse", (0, 20.6, -4.8), (2.1, 2.1, .7), (0, 0, 45), whole=True)
    b.box("night_d", (4.6, 17.6, 0), (1, 9.6, 5.8), pair=True)
    # a tall collar behind the head
    b.box("void", (0, 25.6, 5), (8.6, 4.6, .8), (-16, 0, 0))
    b.box("void", (5, 25.2, 3), (.8, 4, 4.4), (-8, 24, -12), True)
    b.box("silver", (0, 27.9, 5.6), (8.8, .6, 1), (-16, 0, 0))
    b.box("brass", (0, 13, 0), (9.8, 1.4, 6.4))
    b.horn(["silver", "silver"], ((-1.9, 14.6, -3.9), (-3.4, 11.4, -4), (1.4, 10.4, -4), (1.9, 13.2, -3.9)), 1.2, .6, 7, flat=.6)      # a crescent
    b.box("curse", (0, 13, -3.7), (1.2, 1.2, .5), (0, 0, 45))
    # torn cloth on the hips
    for x, z, n, g in ((5.1, -2.2, 7.4, 10), (5.4, 0, 9.4, 13), (5.2, 2.3, 8, 11)):
        b.box("void", (x + n * .1, 12.4 - n / 2, z), (.4, n, 2.3), (0, 0, g), True)
        b.box("curse", (x + n * .2, 12.6 - n, z), (.45, .6, 1.2), (0, 0, g), True)
    b.box("void_d", (0, 18.2, 3.2), (8.4, 10.8, .9))
    cape = Piece()
    for x, n in ((-3.6, 15), (-1.5, 18.5), (.8, 16.5), (2.9, 19), (4.4, 13.6)):
        cape.box("void" if n > 15.5 else "void_d", (x, 23.4 - n / 2, 4 + n * .06), (2.5, n, .4), (-7, 0, x * .5))
        cape.box("curse", (x + .1, 23.6 - n, 4.1 + n * .125), (1.1, .7, .5), (-7, 0, x * .5))
    s.floats["cape"] = cape
    k = Piece()
    k.box("brass", (0, 0, 0), (2.6, .8, 1))
    k.box("night", (0, -1.5, 0), (.9, 2.4, .8))
    k.box("silver", (0, 4, 0), (1.9, 7.4, .45))
    k.box("curse", (0, 4, 0), (.6, 6.4, .62))
    k.box("silver", (0, 8.3, 0), (1.35, 1.35, .44), (0, 0, 45))
    k.box("curse", (0, 9.1, 0), (.7, .9, .46))
    s.floats["blade"] = k
    return s


def goblin():
    """The first set: loot of the goblin king. One shoulder too big, a crown askew, a sack of coins."""
    s = Outfit("linen_d")
    h = s.head
    h.box("leather", (0, 8.4, .3), (9, 1, 9))
    h.box("leather", (0, 5.6, 4.6), (9, 6, .9))
    h.box("leather", (4.5, 6, .8), (.9, 5, 7.6), pair=True)
    h.tufts("fur", [(x, 7.6, -4.7) for x in (-3.6, -1.8, 0, 1.8, 3.6)], (2.3, 1.7, 1.4), 2)
    h.tufts("fur", [(4.9, 7.5, z) for z in (-2.8, -.8, 1.2, 3.2)], (1.4, 1.7, 2.3), 3, True)
    h.tufts("fur", [(x, 7.4, 5) for x in (-3.4, -1.2, 1, 3.3)], (2.4, 1.8, 1.4), 4)
    # ears of a goblin
    h.horn(["skin", "skin", "skin_d"], ((4.6, 5, .6), (8, 4.6, 1.6), (12.2, 8.2, 3.4)), 3.2, .7, 6, True, flat=.32, side=(0, 0, 1))
    h.horn(["coral"], ((5.4, 5, .2), (7.8, 4.8, .9), (10, 6.4, 1.9)), 1.4, .4, 4, True, flat=.3, side=(0, 0, 1))
    h.box("brass", (8.6, 3.7, 1.8), (.9, 1.8, .5))
    # the crown of the king: far too big
    c = Piece()
    for i in range(8):
        g = i * 45
        q = math.radians(g)
        x, z = 4.5 * math.cos(q), 4.5 * math.sin(q)
        c.box("brass", (x, 0, z), (.9, 2, 3.9), (0, -g, 0))
        n = (2.8, 2.1, 3.2, 1.2, 2.8, 2.2, 3.4, 2.4)[i]
        c.box("brass", (x * 1.03, 1 + n / 2, z * 1.03), (.8, n, 1.5), (0, -g, 0))
        if n > 2:
            c.box("brass", (x * 1.05, 1.4 + n, z * 1.05), (1.1, 1.1, 1.1), (0, -g, 45))
    c.box("ruby", (0, 0, -5), (1.7, 1.7, .6), (0, 0, 45))
    c.box("aqua", (3.6, 0, -3.6), (1.1, 1.1, .8), (0, 45, 0))
    c.box("aqua", (-3.6, 0, -3.6), (1.1, 1.1, .8), (0, -45, 0))
    h.extend(c.moved((-.5, 9.9, .4), turned(4, 0, 9)))
    h.horn(["tooth"], ((2.7, 1.2, -4.4), (3.4, 2.2, -5.4), (3.1, 4, -5.3)), 1.3, .5, 3, True)
    h.box("leather", (0, .6, -4.3), (8.6, 1.5, .8))
    h.box("leather", (4.4, 2.2, -2.6), (.7, 4.4, 1.6), (0, 0, 0), True)

    a = s.arm
    # half a cauldron serves as a shoulder plate
    a.box("scrap", (2.6, 3.4, 0), (6, 2.2, 7.4), (0, 0, -10))
    a.box("scrap", (3.4, 1.3, 0), (7.4, 2.4, 9), (0, 0, -14))
    a.box("rust", (3.7, -.9, 0), (7.2, 1.2, 9.4), (0, 0, -16))
    for z in (-3.2, 0, 3.2):
        a.box("brass", (7.15, .4, z), (.7, 1, 1), (0, 0, -14))
    a.horn(["tooth"], ((3.6, 4, -2.6), (5, 6, -3.2), (5, 8.6, -3.6)), 1.9, .6, 4)
    a.horn(["tooth"], ((4.4, 3.8, .2), (6.6, 5.6, .2), (7, 8.4, .2)), 2.1, .6, 4)
    a.horn(["tooth"], ((3.6, 4, 2.8), (5, 5.8, 3.4), (5, 8, 3.8)), 1.8, .6, 4)
    a.box("linen_d", (1, -1.6, 0), (4.5, 6.4, 4.5))
    s.cuff = len(a.boxes)
    a.box("leather", (1, -7.4, 0), (5.3, 4.8, 5.3))
    a.box("scrap", (1, -5.4, 0), (5.8, 1, 5.8))
    a.box("scrap", (1, -9.2, 0), (5.8, 1, 5.8))
    for z in (-1.4, 1.4):
        a.box("brass", (3.8, -7.3, z), (.6, 1, 1))
    o = s.hand
    o.box("leather", (1, -8, 0), (4.4, 3.8, 4.4))
    o.box("scrap", (1, -6.3, 0), (4.8, .8, 4.8))
    o.box("scrap", (1, -9.8, 0), (4.7, .8, 4.7))
    for z in (-1.2, 1.2):
        o.box("brass", (3.2, -8, z), (.5, .9, .9))
    q = s.arm_l = Piece()
    q.tufts("fur", [(x, 2.6 - x * .25, z) for x in (.2, 2, 3.4) for z in (-2.2, 0, 2.2)], (2.6, 2.2, 2.8), 5)
    q.tufts("fur", [(3.8, .6, z) for z in (-2, .2, 2.2)], (1.6, 2.6, 2.6), 6)
    q.box("linen_d", (1, -1.6, 0), (4.5, 6.4, 4.5))
    q.box("leather", (1, -.9, 0), (4.9, 1, 4.9))
    s.cuff_l = len(q.boxes)
    q.box("linen", (1, -7.2, 0), (4.9, 5.4, 4.9))
    q.box("leather", (1, -5, 0), (5.3, .8, 5.3))
    q.box("linen", (1.4, -9.8, 2.8), (1.3, 3, .4), (-10, 0, 8))
    o = s.hand_l = Piece()
    o.box("linen", (1, -8.1, 0), (4.4, 4.2, 4.4))
    o.box("leather", (1, -6.2, 0), (4.7, .7, 4.7))

    b = s.body
    b.box("leather", (2.2, 18.4, -3.3), (4.1, 9.4, 1), (0, 4, 0), True)
    b.box("linen_d", (0, 18.4, -3.1), (1.4, 9.4, .6))
    for y in (15.4, 17.4, 19.4, 21.4):
        b.box("linen", (0, y, -3.8), (2.2, .5, .5), (0, 0, 22))
        b.box("linen", (0, y, -3.75), (2.2, .5, .5), (0, 0, -22))
    b.box("leaf", (3, 16, -3.95), (2.4, 2.4, .3), (0, 4, 8))                      # a patch
    # a strap with a pouch, a necklace of teeth
    b.box("leather", (0, 18.6, -4.2), (1.5, 13, .5), (0, 0, 38))
    b.box("leather", (3.4, 14.6, -4.7), (2.6, 2.6, 1.6), (0, 0, 8))
    b.box("brass", (3.4, 14.8, -5.6), (.8, .8, .3))
    for x, y in ((-2.8, 22.6), (-1.5, 21.8), (0, 21.5), (1.5, 21.8), (2.8, 22.6)):
        b.horn(["tooth"], ((x, y, -4.4), (x, y - 1.7, -4.6)), .9, .4, 2)
    b.box("wood", (-1.9, 22.7, -4.2), (3.8, .5, .5), (0, 0, -20))
    b.box("wood", (1.9, 22.7, -4.2), (3.8, .5, .5), (0, 0, 20))
    b.tufts("fur", [(4.4, 24, z) for z in (-1.8, .2, 2.2)] + [(3, 24, -3)], (2, 1.7, 2.4), 7, True)
    b.box("leather", (0, 13, 0), (9.9, 2, 6.6))
    b.box("bone", (0, 13.2, -3.8), (3, 2.7, 1.2))                                   # a skull for a buckle
    b.box("bone", (0, 11.7, -3.8), (1.9, .9, 1.1))
    b.box("black", (.75, 13.2, -4.45), (.8, .9, .2), pair=True)
    for x, z, n, g, m in ((5, -2.1, 4.6, 12, "leaf"), (5.2, 0, 6, 15, "leather"), (5, 2.1, 5, 12, "leaf")):
        b.box(m, (x + n * .12, 12.2 - n / 2, z), (.6, n, 2.2), (0, 0, g), True)
    for x, n, m in ((-3, 4, "leather"), (-.9, 5, "leaf"), (1.2, 3.6, "leather"), (3.2, 4.8, "leaf")):
        b.box(m, (x, 12.2 - n / 2, -3.5), (2, n, .5), (-8, 0, 0))
        b.box(m, (x, 12.2 - n / 2, 3.5), (2, n, .5), (8, 0, 0))
    # the loot
    b.box("linen_d", (.4, 17.4, 6), (7.2, 7.8, 5.2), (0, 0, -6))
    b.box("linen_d", (.4, 14, 6), (8, 3, 5.8), (0, 0, -6))
    b.box("linen_d", (1, 21.6, 6), (4.8, 1.6, 4), (0, 0, -6))
    b.box("leather", (1.1, 20.9, 6), (5.4, .7, 4.6), (0, 0, -6))
    b.box("leaf", (-2, 16, 8.65), (2.4, 2.4, .2), (0, 0, 6))
    for x, y, z, g in ((-.4, 23, 5), (1.6, 23.2, 6.8), (2.4, 22.8, 5)) and ((-.4, 23, 5, 20), (1.6, 23.3, 6.8, -30), (2.6, 22.8, 5, 50)):
        b.box("gold", (x, y, z), (2.2, 2.2, .5), (0, g, 20))
    b.box("ruby", (.8, 23.4, 5.2), (1.5, 1.9, 1.5), (0, 30, 20))
    b.horn(["wood"], ((3, 20, 6.4), (4.6, 26, 7)), .8, .8, 2)
    b.box("scrap", (4.8, 27, 7.1), (1.7, 2.6, .6), (0, 0, -12))                      # and a spoon
    return s


SETS = {"goblin": goblin, "skeld": skeld, "zarodnik": zarodnik, "kragor": kragor, "veyra": veyra, "nox": nox}
