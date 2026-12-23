"""Pairs from Polish legends among the ultimate companions: two who fight together (Fiq 2026-12-23: "Pary obok
obecnych dziesięciu"). Built like the others (ultimate.py).

A bone called ``1:head`` or ``2:head`` belongs to the first or the second of the two, so that an attack can move them
apart (Limbs.java); a bone without a number belongs to both. One who is carried is always the second.
"""
import numpy as np

from .sculpt import along, clouds, euler, noise, spline, unit
from .ultimate import FIRE, UP, crown, disc, flames, heap, orbiting, pine, summit


def dome(b, mat, at, r, high, n=4, power=2.2, down=False, twist=5, seed=0, t=(0, 1)):
    """Half of a ball: layers that get narrower upwards (or downwards)."""
    rng, at = np.random.default_rng(seed), np.asarray(at, float)
    for i in range(n):
        u = (i + .5) / n
        w = (1 - u ** power) ** (1 / power)
        y = (i + .5) * high / n * (-1 if down else 1)
        spin = rng.uniform(-twist, twist)
        for k, (fx, fz) in enumerate(((2, 1.1), (1.74, 1.66), (1.2, 2))):
            b.box(mat, at + (0, y, 0), (r[0] * fx * w, high / n * 1.14 - .03 * k, r[1] * fz * w), (0, spin, 0), t=t[0] + (t[1] - t[0]) * u)


def rocks(b, mat, at, r, count, size, arc=(0, 360), seed=0, tall=1.0):
    """Rough blocks around a rim."""
    rng = np.random.default_rng(seed)
    for k in range(count):
        a = np.radians(arc[0] + (arc[1] - arc[0]) * (k + .5) / count)
        d = np.array([np.sin(a), 0, np.cos(a)])
        s = size * rng.uniform(.82, 1.2)
        rx, rz = (r, r) if np.isscalar(r) else r
        out = np.degrees(np.arctan2(d[0] / rx, d[2] / rz))
        b.box(mat, np.asarray(at, float) + d * (rx, 0, rz), (s * 1.25 * max(rx, rz) / rz ** .5 / rx ** .5, s * tall * rng.uniform(.85, 1.15), s),
              (rng.uniform(-9, 9), out + rng.uniform(-9, 9), rng.uniform(-9, 9)))


def tower(b, at, w, h, roof, tip, turn=0, wall="brick", trim="cream", kind="spire"):
    with b.frame(at, (0, turn, 0)):
        b.box(wall, (0, h / 2, 0), (w, h, w))
        b.box(trim, (0, h, 0), (w * 1.26, .8, w * 1.26))
        b.box(trim, (0, h * .52, 0), (w * 1.1, .5, w * 1.1))
        for s in (0, 90, 180, 270):
            with b.frame((0, 0, 0), (0, s, 0)):
                b.box("lit", (0, h * .76, w * .5), (w * .3, h * .2, .3))
        if kind == "spire":
            for k in range(4):
                b.box(roof, (0, h + .6 + (k + .5) * tip / 4, 0), (w * 1.16 * (1 - k / 4.4), tip / 4 * 1.1, w * 1.16 * (1 - k / 4.4)), t=k / 4)
            b.box("gold", (0, h + tip + 1, 0), (.55, 1.8, .55))
        elif kind == "dome":
            b.ball(roof, (0, h + tip * .42, 0), (w * .66, tip * .5, w * .66), n=4, power=2.2)
            b.box("gold", (0, h + tip * 1.05, 0), (.55, 1.8, .55))
        else:
            for x in (-1, 0, 1):
                for z in (-1, 0, 1):
                    if x or z:
                        b.box(trim, (x * w * .46, h + 1, z * w * .46), (w * .26, 1.4, w * .26))


def den(b):
    """The dragon of Wawel carries its den like a snail its shell: a hill with a castle on top, whose mouth has teeth of
    stone and is full of eyes."""
    grand = b.stage > 1
    b.mat("rock", "stone", "ffffff", "f2e4e4", "b9a2cc", "6f5a9a", where=lambda p, t: 1 - (p[:, 1] - 8) / 30, base=.64, contrast=.36)
    b.mat("lip", "stone", "fff4ea", "d6bcd6", "9a80bc", where=lambda p, t: 1 - (p[:, 1] - 8) / 26, base=.62, contrast=.45)
    b.mat("tooth", "stone", "ffffff", "fff6e0", base=.8, contrast=.25, glow=9)
    b.mat("maw", "skin", "2a1240", "170a28", base=.42, contrast=.6)
    b.mat("throat", "skin", "5a1f5c", "2a1240", base=.45, contrast=.8)
    b.mat("moss", "leaf", "3f9a48", "86d84e", base=.56)
    b.mat("vine", "leaf", "2f8a4a", "6ac24a", base=.56)
    b.mat("brick", "stone", "d9694a", "b94a3c", base=.6, contrast=.6)
    b.mat("cream", "stone", "fff4dc", base=.62, contrast=.4)
    b.mat("copper", "metal", "35b5a0", "7fe0c4", base=.6)
    b.mat("tile", "scale", "e0563c", "b93a34", base=.6)
    b.mat("gold", "metal", "ffcb45", base=.64)
    b.mat("lit", "flat", "ffd766", base=.7, glow=14)
    b.mat("flag", "cloth", "ff4a5a", base=.62)
    b.mat("bark", "wood", "6b4a3a")
    b.mat("pine", "leaf", "23805a", "45b377", base=.56)
    b.mat("snow", "leaf", "8edc6a", base=.6)
    b.mat("skin", "scale", "58cf5c", "2fae62", "1b7f58", base=.6, contrast=1.1, where=lambda p, t: t)
    b.mat("limb", "scale", "2fae62", "58cf5c", base=.6, contrast=1.1)
    b.mat("under", "plate", "ffe79a", "ffc45a", base=.66)
    b.mat("fin", "vane", "ffb03a", "ff6a2e", base=.6)
    b.mat("horn", "plate", "fff3cf", "e0b070", base=.62)
    b.mat("claw", "flat", "fff3d6", base=.66)
    b.mat("ink", "flat", "15151f", base=.35)
    b.mat("tongue", "skin", "ff5d6c", base=.62)
    b.mat("wool", "fur", "ffffff", "f0ecff", base=.8, contrast=.8, glow=9)
    b.mat("ruby", "metal", "ff5a78", base=.6, glow=11)
    b.mat("emerald", "metal", "4ff08a", base=.6, glow=11)
    b.mat("sapphire", "metal", "5ab4ff", base=.6, glow=11)
    flames(b, fire=FIRE)

    # The dragon's strong hind legs and tail under the hill.
    def legs():
        p = .25 * b.side
        b.on("hind", (10.4, 9.6, -3), moves=[("x", 0, 25, .95, p), ("z", 0, 3, .95, p)])
        with b.frame((2, 0, 0)):
            b.ball("limb", (9.4, 7.4, -2.6), (4.4, 5, 5.4), n=5, power=2.4, round=3)
            b.on("shin", (10, 5, -3.4), "hind", moves=[("k", 0, 20, .95, p - .25)])
            b.tube("limb", [(10, 5.4, -3.8), (10.2, 2.2, -3)], [(2.8, 2.9), (2.5, 2.6)], n=2)
            b.box("limb", (10.3, 1.4, 0), (7, 2.8, 8), (0, 6, 0))
            for k in (-1, 0, 1):
                b.box("limb", (10.4 + k * 2.5, 1.2, 4), (2.3, 2.4, 3), (6, 6 + k * 9, 0))
                b.spike("claw", (10.5 + k * 2.7, 1.5, 5.2), (10.7 + k * 3.1, .3, 7.8), 1.4, 1.5, n=2, tip=.35)
    b.both(legs)
    b.on("tail", (0, 10, -12), moves=[("y", 9, 14, .5, 0), ("x", 2, 4, .5, .2)])
    b.tube("skin", [(0, 10, -11), (0, 7.4, -17), (1.4, 5.6, -22)], [3.8, 3, 2.2], n=5, t=(.4, .7))
    b.on("tail2", (1.4, 5.8, -21.6), "tail", moves=[("y", 13, 20, .5, -.15), ("x", 4, 6, .5, .1)])
    b.tube("skin", [(1.4, 5.6, -21.4), (3.6, 6.2, -25.6), (4.2, 9.6, -28.4)], [2.2, 1.6, 1], n=5, t=(.7, 1))
    for s in (1, -1):
        b.blade("fin", (4.2, 9.4, -28.2), (4.2 + s * 4.4, 13.8, -31), 3, .6, (0, .4, 1), n=2, tip=.3)
    b.blade("fin", (4.2, 9.4, -28.2), (4.4, 15.4, -31), 3, .6, (1, 0, 0), n=2, tip=.3)
    for k, (y, z) in enumerate(((13.2, -14), (10.6, -17.6), (8.4, -21))):
        b.on("tail" if k < 2 else "tail2")
        b.blade("fin", (.2 * k, y, z), (.2 * k, y + 3.6 - k * .4, z - 2.6), 3, .7, (1, 0, 0), n=2, tip=.3)

    # The lower half of the hill: a bowl of rock with a dark floor.
    b.on("hill", (0, 9, -2), moves=[("z", 0, 3, .95, .25), ("x", .8, 1.2, .24, 0)])
    dome(b, "rock", (0, 13.4, 0), (20.4, 15), 7.8, 4, 2.6, True, 3, 1)
    rocks(b, "lip", (0, 13, 0), (18.4, 13.8), 19, 4.6, (0, 360), 5, .95)
    b.ball("throat", (0, 14.2, 0), (16.6, 1.4, 12.4), n=1, power=4, round=3)
    b.box("maw", (0, 23, 0), (35, 22, 3))
    b.box("maw", (0, 23, -6), (33, 22, 3))

    def cheek():
        b.box("maw", (16.8, 21, 2), (3, 18, 8), (0, -24, 0))
        b.box("rock", (18.4, 20, -4), (5, 13, 9), (-8, 12, 3))
        b.box("rock", (19, 17.6, 2.8), (4.4, 7.4, 6), (-10, -4, -5))
        b.box("rock", (14, 20.4, -10.6), (9, 14, 5), (-10, 30, 0))
    b.both(cheek)
    b.box("rock", (0, 18.6, -12), (22, 13, 5), (-14, 0, 0))
    b.box("rock", (5, 22.6, -12.4), (13, 6, 5), (-18, 6, 4))

    def fang(a, y, long, w, z=0, up=1):
        d = np.array([np.sin(np.radians(a)), 0, np.cos(np.radians(a))])
        b.spike("tooth", d * (17.6, 0, 13) + (0, y, z), d * (16.4, 0, 11.6) + (0, y + up * long, z), w, w * .8, n=4, tip=.12, facing=tuple(d))
    for a, long, w in ((-86, 6, 4), (-62, 9.4, 5), (-40, 6.4, 4.2), (40, 6.4, 4.2), (62, 9.4, 5), (86, 6, 4)):
        fang(a, 13.8, long, w)
    if grand:
        # His hoard spills over the lip of the den.
        rng = np.random.default_rng(12)
        for side in (-1, 1):
            b.ball("gold", (side * 10.4, 15.4, 8.4), (5.2, 2.2, 3.4), n=3, power=2, round=3, turn=(6, 0, side * -6))
            for k in range(17):
                a, r = rng.uniform(0, 2 * np.pi), rng.uniform(.2, 1)
                x, z = side * 10.4 + 6 * r * np.cos(a), 8.8 + 4 * r * np.sin(a)
                b.box("gold", (x, 17.6 - 2.4 * r * r, z), (1.9, .5, 1.9), tuple(rng.uniform(-34, 34, 3)))
            for k, (x, y, z) in enumerate(((7.4, 17.4, 11), (11, 18.2, 9.6), (14, 16.4, 10.4), (9.2, 16, 12.6))):
                b.box(("ruby", "emerald", "sapphire")[(k + (side > 0)) % 3], (side * x, y, z), (1.9, 1.9, 1.9), (45, 20 * k, 35))
            # A torch at each end of the mouth.
            b.tube("bark", [(side * 17.6, 14, 9.4), (side * 19, 21, 11)], [.8, 1], n=2, round=1)
            b.box("gold", (side * 19.1, 21.4, 11.1), (2.7, 1, 2.7), (10, 0, side * -10))
            b.spike("fire", (side * 19.2, 21.8, 11.2), (side * 19.6, 28.6, 10.6), 3, 3, n=4, bend=(side * .5, 0, 0), tip=.2, t=(0, .95))
    heap(b, "moss", (-17.4, 14.8, 6.6), (3.6, 1.3, 3.8), 3, 7, 3, (0, 0, 10))
    heap(b, "moss", (18, 14.8, 4), (3.4, 1.3, 4), 3, 7, 4, (0, 0, -10))

    # The upper half opens like a lid; the castle rides on it.
    hinge = (0, 20, -11)
    b.on("lid", hinge, "hill", moves=[("x", 3.4, 5, .42, 0, 0)])
    with b.frame(hinge, (-29, 0, 0)):
        dome(b, "rock", (0, 5, 11), (20.6, 15), 8.6, 5, 2.3, False, 3, 2)
        rocks(b, "lip", (0, 4.4, 11), (18.6, 14), 19, 5, (0, 360), 6, 1)
        b.ball("maw", (0, 2.8, 11), (16.8, 1.4, 12.4), n=1, power=4, round=3)
        for a, long, w in ((-94, 5.6, 4), (-70, 8.4, 5), (-47, 6, 4.2), (-20, 9.6, 5.4), (20, 9.6, 5.4), (47, 6, 4.2), (70, 8.4, 5), (94, 5.6, 4)):
            fang(a, 3.6, long, w, 11, -1)
        # Moss and vines that hang over the brow, bushes and trees.
        for a, long in ((-82, 6), (-58, 5), (-34, 7), (-8, 4.4), (10, 5.6), (33, 5), (58, 7.6), (82, 5)):
            d = np.array([np.sin(np.radians(a)), 0, np.cos(np.radians(a))])
            for i in range(3):
                at = d * (20.4 - .2 * i, 0, 15.6) + (0, 9 - i * 2.6, 11)
                b.blade("moss" if i % 2 == 0 else "vine", at, at - (0, long * .5, 0) + d * .4, 4.4 - i, .8, tuple(d), n=1, t=(.9, .1))
        heap(b, "moss", (0, 12.6, 10.4), (13.6, 2, 9.6), 3.6, 15, 1, (8, 0, 0))
        heap(b, "moss", (-14.6, 8.8, 15.4), (4.8, 1.6, 4.4), 3.6, 8, 2, (14, 0, 20))
        heap(b, "moss", (14.8, 8.8, 14), (4.8, 1.6, 4.4), 3.4, 8, 6, (8, 0, -20))
        pine(b, (-11.6, 12, 15.4), .85, (24, 0, 8), 3)
        pine(b, (12.4, 11.8, 9), 1, (20, 30, -8), 3)
        pine(b, (-13, 11.4, 6.4), .95, (18, 20, 8), 3)
        pine(b, (9.6, 12.6, 16), .7, (24, 10, -4), 3)
        # The castle.
        with b.frame((0, 13.4, 9.6), (26, 0, 0), .92):
            b.box("cream", (0, .2, 0), (13.4, 5.6, 9.6))
            b.box("brick", (0, 1.8, 4.4), (10.4, 5.4, 2))
            for x in (-4.2, -1.4, 1.4, 4.2):
                b.box("cream", (x, 4.8, 4.5), (1.3, 1.3, 1.9))
            b.box("cream", (.2, 5.4, -1), (7, 5, 5))
            for s in (1, -1):
                b.box("tile", (.2, 8.7, -1 + s * 1.5), (7.8, .8, 4.6), (s * 44, 0, 0), t=.3)
            for x in (-1.8, .2, 2.2):
                b.box("lit", (x, 5.8, 1.5), (.9, 1.5, .4))
            b.box("ink", (0, 1.9, 5.5), (2.6, 3, .4))
            b.box("lit", (0, 1.5, 5.62), (1.4, 2.2, .4))
            tower(b, (-6, .4, 1.6), 4, 10.4, "copper", 6.4)
            tower(b, (6, .4, 2), 3.8, 7.4, "gold", 5, kind="dome", wall="cream", trim="gold")
            tower(b, (3.4, .4, -3.4), 4.2, 13.4, "copper", 7.4, 8)
            tower(b, (-4.4, .4, -3.4), 3.4, 8, "tile", 4.6, 0, "cream", "brick")
            b.box("flag", (-4.4, 19.4, 1.6), (3, 1.7, .3))
            if grand:
                # The highest form guards the whole castle: walls, more towers, a golden dome over the chapel.
                for x, z, turn, long in ((0, 7.4, 0, 17), (-9.6, 1.6, 90, 11), (9.6, 1.6, 90, 11)):
                    with b.frame((x, .6, z), (0, turn, 0)):
                        b.box("brick", (0, .6, 0), (long, 4, 1.7))
                        for k in range(5):
                            b.box("cream", ((k - 2) * long / 4.6, 3.1, 0), (long / 9, 1.3, 1.9))
                b.box("ink", (0, .7, 8.2), (2.8, 3.2, .5))
                b.box("lit", (0, .3, 8.36), (1.6, 2.4, .4))
                for x in (-9.2, 9.2):
                    tower(b, (x, -.4, 7), 3.4, 6.8, "tile", 4.8, 0, "brick", "gold")
                tower(b, (0, 6, -4.6), 3.8, 12, "gold", 6, 0, "cream", "gold", "dome")
                tower(b, (-9.4, -.4, -3.6), 3.2, 9, "copper", 5, 0, "cream", "gold")
                for x, y, z in ((-9.2, 12.8, 7), (9.2, 12.8, 7), (3.4, 23, -3.4)):
                    b.box("gold", (x, y, z), (.5, 4, .5))
                    b.box("flag", (x + 1.7, y + 1, z), (3, 1.8, .3))
        # The sheep full of sulphur that the cobbler left for him.
        with b.frame((-6, 13.7, 19.4), (38, -24, 6), 1.05):
            b.ball("wool", (0, 3, 0), (2.5, 2.1, 3), n=3, power=2.6, round=2)
            b.box("ink", (0, 4, 3.4), (1.7, 1.9, 2), (16, 0, 0))
            b.box("wool", (0, 5.2, 2.6), (2, 1, 1.6))
            for x in (-1, 1):
                b.box("ink", (x * 1.5, 4.5, 2.8), (1.4, .6, .7), (0, 0, x * -20))
                b.box("lit", (x * .5, 4.3, 4.4), (.5, .5, .3))
                for z in (-1.5, 1.5):
                    b.box("ink", (x * 1.2, .7, z), (.7, 1.8, .7))

    # Eyes in the dark.
    eye = "..oooooo.. .owwwwwwo. owwwwwwwwo owwkkkwwwo owkkkkkwwo owkkkkkwwo owwkkkwwwo owwwwwwwwo .owwwwwwo. ..oooooo.."
    for k, (x, y, z, s, c, dx) in enumerate((
            (-9.4, 23, 1.8, 6.8, "ffc52e", 1), (9.8, 23.4, 1.8, 6.2, "ffc52e", -1), (0, 27, 1.8, 5.4, "ff8a3a", 1),
            (5, 24.6, 1.8, 3, "ff8a3a", -1), (15, 20, 2.6, 4.2, "ff8a3a", -1), (-15.2, 19.6, 2.6, 4, "ff8a3a", 1),
            (-4.4, 23.8, 1.8, 3, "ffe27a", 1), (-15, 26, 2.2, 3.8, "ffe27a", 1), (14.8, 27, 2.2, 3.6, "ffe27a", -1),
            (6.4, 29.4, 1.8, 3.4, "ffc52e", -1), (-6.8, 29.4, 1.8, 3.2, "ffc52e", 1), (-9.6, 17.6, 2, 2.6, "ffe27a", 1), (9.8, 17.8, 2, 2.8, "ffe27a", -1))):
        b.on(f"eyes{k % 3}", (0, 24, 0), "hill", moves=[("dx", .3, .5, .11 + .03 * (k % 3), k * .37), ("dy", .15, .3, .09, k * .6)])
        art = eye if dx > 0 else " ".join(r[::-1] for r in eye.split())
        b.decal(art, dict(o=c, w="fffdf0", k="1a0a24"), (x, y, z), (s, s), (0, 0, 0), glow=15)

    # The dragon looks out of its den.
    b.on("2:neck", (0, 15, -4), "hill", moves=[("y", 5, 7, .27, 0), ("x", 1.5, 2.5, .4, .1)])
    line = [(0, 14.6, -2), (0, 15.6, 3), (0, 15, 9), (0, 16.2, 13.6)]
    b.tube("skin", line, [3.8, 3.7, 3.3, 3.1], n=8, t=(.7, .3), facing=UP, round=3)
    b.tube("under", [(p[0], p[1] - 2.2, p[2] + .5) for p in line], [(2.4, 1.6)] * 2, n=8, facing=UP, round=1)
    for k in range(4):
        y, z = 18.6 - k * .1, 9.6 - k * 3.6
        b.blade("fin", (0, y - .6, z), (0, y + 2.6, z - 2), 2.4, .6, (1, 0, 0), n=2, tip=.3)
    b.on("2:head", (0, 17, 13), "2:neck", moves=[("x", 2.5, 4, .4, .3), ("z", 2, 3, .27, .2), ("y", 5, 4, .19, .4)])
    with b.frame((0, 17.2, 16.4), (2, 0, 0), .86):
        b.ball("skin", (0, 2.6, 0), (5.2, 4.2, 4.6), n=5, power=2.7, t=(.2, .5), round=3)
        b.ball("skin", (0, 1.4, 5.4), (4, 2.7, 4.4), n=4, power=3, t=(.1, .4), round=3)
        b.ball("limb", (0, 3.6, 8), (3, 1.3, 1.8), n=2, power=3)

        def face():
            b.box("ink", (1.5, 4.1, 9.6), (1, .8, .5), (0, 0, 20))
            b.decal("..kkkkkk. .kwwoookk kwwwookko kwwoookko koooookko kkoookkok .kkkkkkk.", dict(k="16351f", w="ffffff", o="ffc52e"),
                    (3.3, 5, 4.6), (4, 3.4), (-6, 14, 0), glow=13)
            b.box("limb", (3.2, 7.1, 4.6), (5, 1.4, 2.4), (10, 12, -14))
            if grand:
                b.spike("horn", (2.8, 6.2, -1.6), (6.2, 14.6, -9.4), 2.7, n=5, bend=(1.6, -1.2, -1.4), tip=.2)
            else:
                b.spike("horn", (2.8, 6.2, -1.6), (5.2, 10.6, -6.4), 2.1, n=3, bend=(.8, -.4, -.8), tip=.25)
            b.spike("horn", (4.6, 4.4, -2.4), (8.2, 6.6, -5.6), 1.3, n=2, tip=.3)
            for i, (x, y, z) in enumerate(((9.6, 4.4, -3.4), (9.2, 1.4, -3.6), (7.6, -1, -3))):
                b.blade("fin", (4.4, 2.4 - i, -1), (x, y, z), 2.3, .5, (0, .2, 1), n=2, tip=.35)
            b.spike("tooth", (2.8, -.2, 7.8), (2.9, -2.2, 8), 1, n=2, tip=.3)
            b.spike("tooth", (3.4, 0, 5.4), (3.5, -1.5, 5.5), .8, n=1)
        b.both(face)
        for k in range(3):
            b.blade("fin", (0, 6.4 - k * .4, 1.8 - k * 2.4), (0, 9.6 - k * .6, .4 - k * 3), 2.2, .6, (1, 0, 0), n=2, tip=.3)
        if grand:
            crown(b, (0, 6.6, .6), 3.9, (-6, 0, 0), "ruby", 7, jewel=.22)
        b.on("2:jaw", (0, 0, .6), "2:head", moves=[("x", 4, 6, .4, 0, 7)])
        with b.frame((0, 0, 0), (12, 0, 0)):
            b.ball("under", (0, -1.6, 4.6), (3.5, 1.3, 4.8), n=2, power=3, round=3)
            b.box("tongue", (0, -.6, 5), (3.2, .7, 6.4))
            for x in (-1.2, 0, 1.2):
                b.box("tooth", (x * 1.6, -.4, 8.8), (.8, 1.3, .8), (0, 0, 45))
            for x, z in ((-1, 2.6), (1, 3.4), (0, 1.8)):
                b.box("fire", (x, .5, z), (1.8, 1.8, 1.8), (30, 40, 10), t=.3)
    if grand:
        # The best stones of the hoard fly around it.
        def stone(k):
            mat, y = ("ruby", "emerald", "sapphire")[k % 3], 2.2 * np.sin(k * 2 * np.pi / 3)
            for turn in (0, 45):
                b.box(mat, (0, y, 0), (2.9, 1.7 + .01 * turn, 2.9), (0, turn, 0))
                b.box(mat, (0, y - 1.5, 0), (1.7, 1.7, 1.7), (0, turn, 0), t=.3)
            b.box("gold", (0, y + .2, 0), (3.6, .6, 3.6), (0, 22, 0))
        orbiting(b, "orbit", (0, 34, -2), 27, 6, stone, .06, 5)
    return "Smocza Jama", "Smok Wawelski i jego jaskinia"


def noon(b):
    """Lady Midday and Lady Midnight chase each other around an eclipse, a wheel of day and night."""
    ring, middle = 13.5, np.array([0, 20., 0])      # the ring their bodies follow
    grand = b.stage > 1
    stars = lambda p: (noise(*np.floor(p.T / 1.1), seed=8) > .93).astype(float)
    grain = lambda p: (noise(*np.floor(p.T / 1.2), seed=3) > .9).astype(float)
    b.mat("day", "cloth", "ffffff", "fff3b0", "ffd23f", "ff9a2e", "ff5a4a", base=.74, contrast=.5, glow=8, marks=[(grain, "ffc83a")])
    b.mat("night", "cloth", "7a68ff", "4030c0", "221a78", "120d40", "2a56d8", base=.6, contrast=.7, glow=8, marks=[(stars, "f4f6ff")])
    b.mat("dayskin", "skin", "ffe2c4", base=.8, contrast=.4, glow=8)
    b.mat("nightskin", "skin", "c3ceff", base=.74, contrast=.4, glow=8)
    b.mat("wheat", "fur", "ffe27a", "ffb52e", "ff8a3a", base=.7, glow=8)
    b.mat("dusk", "fur", "1c1852", "2f2f96", "6f9bff", base=.55, glow=8)
    b.mat("gold", "metal", "ffcb45", base=.66)
    b.mat("silver", "metal", "dfe8ff", base=.68)
    b.mat("poppy", "leaf", "ff4a3d", "ff8a5a", base=.62)
    b.mat("bluet", "leaf", "7fa8ff", "bfd4ff", base=.62)
    b.mat("green", "leaf", "7fc84a", base=.6)
    b.mat("handle", "wood", "a8683c", base=.6)
    b.mat("void", "skin", "150f33", base=.4, contrast=.4)
    flames(b, sun=("fffdf0", "ffe27a", "ffb02e"), moon=("ffffff", "cfe0ff", "7f9bff"))
    at = lambda deg, r=ring: np.array([r * np.sin(np.radians(deg)), r * np.cos(np.radians(deg)), 0])

    b.on("eclipse", tuple(middle), moves=[("s", .03, .05, .4, 0)])
    disc(b, "void", tuple(middle), 4.6, 2.2, 8)
    for k in range(16):
        with b.frame(tuple(middle), (0, 0, 22.5 * k)):
            long = 3.4 if k % 2 else 2
            b.spike("sun" if k < 8 else "moon", (0, 4.4, 0), (0, 5.4 + long, 0), 1.9, 1.2, n=2, tip=.2)
    disc(b, "sun", tuple(middle - (0, 0, .5)), 5.3, 1.4, 8, t=.5)

    b.on("wheel", tuple(middle), moves=[("z", 7, 13, .2, 0), ("x", 2, 3, .27, 0), ("dy", .7, 1, .31, 0)])
    if grand:
        # The highest form: a wreath around both, rays of the sun on her half, stars on that of the night.
        with b.frame(tuple(middle - (0, 0, 3.4))):
            for k in range(32):
                a = 11.25 * (k + .5) - 30
                day = a < 150
                metal, light = ("gold", "sun") if day else ("silver", "moon")
                b.box(metal, at(a, 19.6), (4.1, 1.6, 1.2), (0, 0, -a))
                b.box(light, at(a, 18.4), (3.7, .7, .8), (0, 0, -a), t=.4)
                if day:
                    long = 3.8 if k % 2 else 6.8
                    b.spike(light, at(a, 20.2), at(a, 20.2 + long), 2.6 if k % 2 else 3.4, 1, n=3, tip=.2, t=(.1, 1))
                elif k % 2:
                    for turn, r in ((0, 3.6), (90, 2.8)):
                        for s in (0, 180):
                            with b.frame(at(a, 23.6), (0, 0, turn + s - a)):
                                b.spike(light, (0, 0, 0), (0, r, 0), 2.2, 1 - turn * .002, n=2, tip=.36, t=(0, .7))
                else:
                    b.box("bluet", at(a, 21.4), (1.7, 1.7, 1), (0, 0, 45 - a))

    def lady(day):
        who = "1:" if day else "2:"
        cloth, skin, hair, metal = ("day", "dayskin", "wheat", "gold") if day else ("night", "nightskin", "dusk", "silver")
        light, flower, beat = ("sun", "poppy", 0) if day else ("moon", "bluet", .5)
        # The dress: a long tail that sweeps around half of the ring and gets thin.
        b.on(who + "robe", (0, 0, 0), "wheel", moves=[("z", 3, 5, .33, beat)])
        path = [at(a, ring + (a > 90) * (a - 90) * .012) for a in (24, 48, 74, 100, 126, 150)]
        b.tube(cloth, path, [(3.4, 3), (4.6, 4), (5.2, 4.4), (4.4, 3.8), (3, 2.6), (1.4, 1.2)], n=12, round=3, facing=(0, 0, 1), t=(0, 1))
        # Layers of the hem flutter behind her.
        hems = [(92, 3.8, 34, 4.4), (84, -3.4, 40, 4), (100, .4, 48, 4.6), (74, 4.6, 30, 3.6), (70, -4.2, 26, 3.2)]
        for a0, out, long, w in hems + [(60, 4.4, 24, 3), (110, 2.6, 46, 3.4), (108, -1.8, 40, 3)] * grand:
            pts = [at(a0, ring + out), at(a0 + long * .5, ring + out + (1.6 if out > 0 else -.8)), at(a0 + long, ring + out + (3.4 if out > 0 else -.2))]
            b.tube(cloth, pts, [(w * .5, .7), (w * .36, .6), (w * .1, .4)], n=5, round=1, facing=(0, 0, 1), t=(.45, 1))
        # A sash and a chain of flowers.
        for a in (30, 34):
            b.box(metal, at(a), (7.4, 1, 6.6), (0, 0, -a))
        for k in range(5):
            p = at(40 + k * 11, ring + 1.2 * np.sin(k * 2)) + (0, 0, 4.4 - k * .1)
            b.box(flower, p, (1.7, 1.7, .9), (0, 0, 20 * k), t=.2)
            b.box(metal, p + (0, 0, .5), (.7, .7, .5), (0, 0, 45))
        # The upper body leans forward along the ring.
        with b.frame(at(8), (0, 0, 78)):
            b.on(who + "bust", (0, -4, 0), who + "robe", moves=[("x", 2, 3, .33, 0), ("z", 2, 4, .4, beat)])
            b.tube(cloth, [(0, -5, 0), (0, -1, 0), (0, 3, .2)], [(3.2, 2.8), (2.6, 2.2), (3.4, 2.4)], n=4, round=3)
            b.tube(metal, [(-3, 2.8, 0), (0, 1.8, 2.6), (3, 2.8, 0)], [(.5, .5)] * 2, n=5, round=1, facing=UP)
            b.box(light, (0, 1.7, 2.9), (1.5, 1.5, .7), (0, 0, 45), t=.2)
            b.tube(skin, [(0, 3.4, 0), (0, 5.4, .2)], [1.2, 1.1], n=2)

            def sleeve():
                b.on(who + "arm", (3.2, 3, 0), who + "bust", moves=[("z", 4, 7, .4, .2), ("x", 3, 6, .4, 0)])
                b.tube(cloth, [(3.2, 3, 0), (6.6, 4.6, 1.8), (8.4, 8.6, 3)], [1.5, 1.6, 2], n=4, t=(.1, .4))
                b.tube(metal, [(8.3, 8.2, 2.9), (8.5, 9, 3.1)], [2.1, 2.1], n=1)
                b.ball(skin, (8.7, 10, 3.3), (1.1, 1.3, 1.1), n=3)
                b.blade(cloth, (8, 7.4, 1.6), (10.6, 1.4, -2), 3.6, .7, (0, 0, 1), n=3, tip=.4, t=(.4, 1))
            b.both(sleeve)
            if grand:
                # She holds what they are known by: the sickle of the harvest and the thin new moon.
                b.on(who + "arm.L")
                with b.frame((9, 11, 3.6), (0, 0, -34)):
                    b.box("handle" if day else "silver", (0, .4, 0), (1.3, 6, 1.3))
                    b.box(metal, (0, 3.2, 0), (1.9, 1, 1.9))
                    for k in range(11):
                        a = np.radians(-128 + 25 * k)
                        b.box(light, (3 + 4.7 * np.sin(a), 6.4 + 4.7 * np.cos(a), 0), (2.3, 2.5 * np.sin(np.pi * (k + 1.6) / 12.6) ** .8, .9),
                              (0, 0, -np.degrees(a)), t=k / 12)
        # The head stays upright, whichever way she flies; hair and light trail behind her.
        lean = 12 if day else 172
        neck = np.array([-7.6, 16, 0]) - euler(0, 0, lean) @ np.array([0, 4., 0])
        back = 1 if day else -1
        with b.frame(neck, (0, 0, lean)):
            b.on(who + "head", (0, 0, 0), who + "bust", moves=[("z", 4, 6, .33, .3), ("x", 2, 3, .4, .1)])
            b.ball(skin, (0, 4, .8), (4.4, 4.5, 4), n=6, power=2.6, round=3)
            b.ball(hair, (0, 5.4, -1), (5.4, 5.2, 4.2), n=5, power=2.5, round=3)
            b.box(hair, (0, 8.6, 2.8), (8.2, 2, 3.2), (18, 0, 0))

            def look():
                b.spike(hair, (3.8, 8, 3), (5.4, .6, 3), 2.4, 1.8, n=3, tip=.4)
                art, colours = ((".kkkk. kwyykk kyykkk .kkkk.", dict(k="7a3a12", w="ffffff", y="ffb52e")) if day
                                else (".kkkk. kwwbbk kwbbkk .kkkk.", dict(k="141040", w="ffffff", b="7fd0ff")))
                b.decal(art, colours, (1.95, 4.4, 4.85), (2.7, 2), glow=14)
                b.box(hair, (2.1, 6.1, 4.7), (2.6, .6, .7), (0, 0, -8 if day else 10))
                b.box(flower, (3.1, 2.6, 4.5), (1.3, .8, .5), t=.7)
                b.box(light, (5, 2.2, .6), (.9, 2, .9), t=.4)
            b.both(look)
            b.box(flower, (0, 1.9, 4.8), (1.6, .7, .4), t=0)
            for k in range(6):
                y, long, w = 8.4 - k * 1.7, 15 - abs(k - 2) * 1.6, 3 - abs(k - 2) * .35
                b.tube(hair, [(back * 2.6, y, -2.4), (back * (long * .55), y + 1.6 * np.sin(k * 1.7), -3.6 - k % 2), (back * long, y - 2.6 + 2.4 * np.sin(k * 2.3), -3)],
                       [(w * .6, w * .5), (w * .5, w * .42), (w * .18, w * .2)], n=5, round=1, facing=(0, 0, 1), t=(0, 1))
            if day:
                for k in range(12):
                    with b.frame((0, 5, -2.8), (0, 0, 30 * k)):
                        b.spike("sun", (0, 6, 0), (0, 10.4 + 1.8 * (k % 2), 0), 2, 1, n=2, tip=.25)
                disc(b, "gold", (0, 5, -3), 6.8, .8, 6)
            else:
                for k in range(13):
                    a = np.radians(300 * k / 12)
                    w = .8 + 3 * np.sin(np.pi * (k + .5) / 13)
                    b.box("moon", (8 * np.sin(a), 5 + 8 * np.cos(a), -2.8), (3.8, w, 1), (0, 0, -np.degrees(a)), t=.3)
            for k in range(7):
                a = np.radians(-60 + 20 * k)
                q = np.array([5.2 * np.sin(a), 8.6 + 1.3 * np.cos(a), 1.8 + 2.4 * np.cos(a)])
                b.box(("poppy", "wheat", "green")[k % 3] if day else ("bluet", "moon", "silver")[k % 3], q, (1.7, 1.7, 1.6), (20, 30 * k, 45), t=.3)
            if grand:
                crown(b, (0, 10.2, .4), 3.9, (-4, 0, 0), light, 7, metal)
    with b.frame(tuple(middle)):
        lady(True)
    with b.frame(tuple(middle), (0, 0, 180)):
        lady(False)
    if grand:
        # Little suns and moons run around the wheel, one after the other.
        b.on("orbit", tuple(middle), "wheel", moves=[("oz", 0, 0, -.06, 0)])
        for k in range(8):
            with b.frame(tuple(middle + at(45 * k, 30)), (0, 0, 30 * k)):
                if k % 2:
                    for i in range(6):
                        a = np.radians(-100 + 40 * i)
                        b.box("moon", (1.7 * np.sin(a), 1.7 * np.cos(a), 0), (1.4, (.6, 1, 1.4, 1.4, 1, .6)[i], .9), (0, 0, -np.degrees(a)), t=.2)
                    continue
                for turn in (0, 45):
                    b.box("sun", (0, 0, 0), (2.4, 2.4, 1.3 - .003 * turn), (0, 0, turn), t=.15)
                for turn in range(0, 360, 90):
                    with b.frame((0, 0, 0), (0, 0, turn)):
                        b.spike("sun", (0, 1.2, 0), (0, 3, 0), 1, .7, n=1)
    return "Południca i Północnica", "Siostry Zaćmienia"


def brothers(b):
    """The twin giants: Waligora carries a mountain, Wyrwidab an oak he tore out with its roots."""
    grand = b.stage > 1
    b.mat("skinA", "skin", "ffd9bd", "f2b996", base=.68, contrast=.6)
    b.mat("skinB", "skin", "eeb084", "cf8a5e", base=.66, contrast=.6)
    b.mat("nose", "skin", "ff9d86", base=.64)
    b.mat("shirt", "cloth", "ffffff", "e8ecff", base=.72, contrast=.7)
    b.mat("wool", "cloth", "fbf4e6", base=.7, contrast=.7)
    stripes = lambda p, t: ((np.floor((p[:, 0] + 40) / .95) % 5) / 4)
    b.mat("stripes", "cloth", "ff8a2e", "3fae5a", "ffd23f", "d9333f", "ff8a2e", where=stripes, base=.62, contrast=.6)
    b.mat("vestA", "cloth", "2f5fd0", "244aa8", base=.6)
    b.mat("vestB", "cloth", "2f9a55", "20754a", base=.6)
    b.mat("wolf", "fur", "eef2ff", "b9c4e4", "8894c0", base=.62, contrast=1.1)
    b.mat("bear", "fur", "9a6238", "7a4a2c", "55321f", base=.6, contrast=1.1)
    b.mat("beardA", "fur", "ffffff", "cfdcff", base=.7, contrast=.8)
    b.mat("beardB", "fur", "ff9a3a", "e8541f", "b93216", base=.62)
    b.mat("leather", "wood", "a8683c", base=.6)
    b.mat("sole", "wood", "6b3f28", base=.55)
    b.mat("gold", "metal", "ffcb45", base=.64)
    b.mat("red", "cloth", "e8323f", base=.62)
    b.mat("ink", "flat", "1a1420", base=.4)
    b.mat("tooth", "flat", "fffdf0", base=.72)
    b.mat("rock", "stone", "a9b8e4", "7f90c8", "5f6fa8", where=lambda p, t: 1 - (p[:, 1] - 40) / 14, base=.58, contrast=.6)
    b.mat("dark", "stone", "5a639a", "464e80", base=.5)
    b.mat("snow", "skin", "c9e0ff", "f8fcff", "ffffff", base=.6, contrast=.4)
    b.mat("ice", "metal", "e4faff", "9fe6ff", base=.6, glow=8)
    b.mat("pine", "leaf", "23805a", "45b377", base=.56)
    b.mat("bark", "wood", "8a5a38", "6b4229", base=.58)
    b.mat("earth", "stone", "6b4632", "4e3226", base=.52)
    # The oak turns to gold in the highest form.
    b.mat("oak", "leaf", *(("d9581f", "ffa52e", "ffe05a") if grand else ("2f8a3a", "5fc042", "a8e04a")),
          where=lambda p, t: (p[:, 1] - 30) / 16, base=.62 if grand else .58)
    b.mat("acorn", "wood", "ffb04a", base=.62, glow=9 if grand else 0)
    b.mat("cloud", "skin", "ffffff", "dfeaff", base=.72, contrast=.3, glow=8)
    flames(b, runeA=("ffffff", "8fe6ff", "3f9cff"), runeB=("ffffe0", "c4ff6a", "4fc83a"), amber=("fff6c8", "ffc23a", "f0821e"))

    def giant(first, x, turn):
        kind, beat = ("A", 0) if first else ("B", .5)
        skin, pelt, beard, vest, pants = "skin" + kind, "wolf" if first else "bear", "beard" + kind, "vest" + kind, "wool" if first else "stripes"
        rune, eye = "rune" + kind, "35b8ff" if first else "5fd84a"
        n = lambda name: ("1:" if first else "2:") + name
        with b.frame((x, 0, 0), (0, turn, 0)):
            b.on(n("giant"), (0, 0, 0))

            def leg():
                p = .25 * b.side + beat
                b.on(n("leg"), (3.6, 10, 0), n("giant"), moves=[("x", 0, 24, .9, p)])
                b.tube(pants, [(3.4, 10.4, 0), (4.4, 4, .5)], [(3.7, 3.9), (3, 3.2)], n=3, round=3)
                if first:
                    b.decal(".rr.rr. rbbrbbr rbygybr rbgygbr .rbgbr. ..rbr.. ...r...", dict(r="e8323f", b="2f5fd0", y="ffd23f", g="3fae5a"),
                            (4, 7.8, 4.3), (4, 4), (-6, 4, 0))
                b.box("leather", (4.7, 1.8, 1), (5.4, 3.4, 7), (0, 8, 0))
                b.box("sole", (4.7, .5, 1.4), (5.9, 1, 8), (0, 8, 0))
                b.box("leather", (5, 1.7, 5), (4.6, 2.4, 2.6), (12, 8, 0))
                for y in (3.6, 5):
                    b.box("gold" if grand else "red", (4.5, y, .6), (6.3, .7, 6.6), (0, 4, 4))
            b.both(leg)
            b.on(n("torso"), (0, 9.6, 0), n("giant"), moves=[("z", 0, 3.4, .9, .25 + beat), ("x", 1, 1.4, .27, beat)])
            b.ball("shirt", (0, 17.4, 0), (8.6, 8, 6.2), n=7, power=2.6, round=3)
            b.ball("leather", (0, 10.8, .1), (7.2, 2.3, 5.7), n=2, power=6, round=3)
            for k in (-1, 0, 1):
                b.box("gold", (k * 3.6, 11.4 - (k == 0) * .2, 5.7 - abs(k) * .5), (2, 2.7, .8), (0, k * 14, 0))
                b.box(rune if grand else "leather", (k * 3.6, 11.4 - (k == 0) * .2, 6 - abs(k) * .5), (1, 1.5, .7), (0, k * 14, 0), t=.4)
            # The open shirt shows the chest; the vest has a fur edge.
            for k in range(4):
                b.box(skin, (0, 22 - k * 1.9, 4.9 + k * .32), (6.4 - k * 1.7, 2.1, 2.2), (-8, 0, 0))

            def side():
                b.box(vest, (6, 17, 3.6), (4.6, 11, 4.4), (-4, 24, 3))
                b.box(vest, (7.4, 16.6, -1.6), (3.6, 11.4, 7), (0, 0, 3))
                b.tube(pelt, [(3, 23, 4), (3.9, 17.4, 6.2), (4, 12.6, 5.9)], [(1.1, .8), (1.2, .8)], n=5, round=1)
                for i in range(3):
                    b.box("gold", (5.7, 20 - i * 2.4, 6.1 + (i == 1) * .1), (1.6, .8, .5), (0, 24, 0))
                b.ball(pelt, (8.8, 22.4, -.4), (4.2, 3, 4.4), n=3, power=2.6, round=3)
                # The paws of the pelt hang over the chest.
                b.tube(pelt, [(5.4, 24, 2.6), (5.6, 20.6, 6.2)], [1.6, 1.4], n=3)
                for i in (-1, 0, 1):
                    b.spike("tooth", (5.6 + i * .9, 19.8, 6.8), (5.6 + i, 18.2, 7.2), .7, n=1)
                if grand:
                    # What each of them lives in grows on his shoulders: ice of the peaks, amber of the woods.
                    for (p, q, w) in (((8.4, 23, -4.4), (11.4, 30, -7.8), 2.5), ((11, 22.4, -2.4), (15.8, 27, -5.6), 2.2), ((6, 23, -5.6), (6.8, 28.4, -10), 2.1)):
                        b.spike("ice" if first else "amber", p, q, w, n=2, tip=.5, t=(.2, .8))
            b.both(side)

            def fist(at, turn):
                with b.frame(at, turn):
                    b.ball(skin, (0, 0, 0), (3, 2.7, 2.9), n=3, power=3)
                    for i in range(4):
                        b.box(skin, (-2.1 + i * 1.4, -.5, 2.8), (1.3, 2.4, 1.9))
                    b.box(skin, (2.9, .4, 1.4), (1.5, 2.6, 1.7), (0, 0, -18))

            def bracer(p, q, r):
                b.tube("leather", [p, q], [r, r * 1.06], n=1, round=3)
                p, q = np.asarray(p, float), np.asarray(q, float)
                for u in (.06, .94):
                    b.tube("gold", [p + (q - p) * (u - .06), p + (q - p) * (u + .06)], [r * 1.12, r * 1.12], n=1, round=3)
                if grand:
                    b.tube(rune, [p + (q - p) * .44, p + (q - p) * .56], [r * 1.1, r * 1.1], n=1, round=3, t=(.3, .5))

            if first:
                def up():
                    b.on(n("arm"), (9, 22, 0), n("torso"), moves=[("z", 1.6, 3, .27, 0), ("x", 1, 2, .9, .25)])
                    b.tube(skin, [(9.6, 21.6, 0), (14.4, 27.6, .6)], [(3.4, 3.5), (3.1, 3.1)], n=3)
                    b.ball(skin, (14.4, 28, .6), (3.2, 3, 3.1), n=3, power=2.6)
                    b.tube(skin, [(14.2, 28.6, .6), (10.4, 37, 1)], [(3.1, 3.1), (2.8, 2.8)], n=3)
                    bracer((13.6, 30, .6), (11.2, 35.2, .9), 3.2)
                    b.ball(skin, (9.8, 38.6, 1), (3.2, 2.4, 3.2), n=3, power=3)
                    for i in range(4):
                        b.box(skin, (11 - i * .15, 40.6, -1.8 + i * 1.9), (1.8, 4, 1.6), (0, 0, 10))
                b.both(up)
                # The mountain with its forest, held high.
                b.on(n("load"), (0, 39.2, 0), n("torso"), moves=[("z", 1.2, 3, .27, .5), ("dy", .3, .8, .9, .1)])
                with b.frame((0, 4.2, 0)):
                    mountain(b, grand)
            else:
                # One hand holds the trunk on the outer shoulder, the other fist rests on the hip.
                straight, b.turn = b.turn, b.turn @ np.diag([-1., 1, 1])
                b.on(n("arm_oak"), (9, 22, 0), n("torso"), moves=[("x", 2, 4, .9, .25), ("z", 1, 2, .27, .3)])
                b.tube(skin, [(9.8, 21.6, .4), (13.4, 16.4, 3.4)], [(3.3, 3.4), (3, 3)], n=3)
                b.ball(skin, (13.4, 16, 3.6), (3, 2.9, 3), n=3, power=2.6)
                b.tube(skin, [(13.4, 16, 3.8), (12, 20.4, 9.4)], [(2.9, 2.9), (2.6, 2.6)], n=2)
                bracer((13.2, 16.8, 4.8), (12.4, 19.4, 8), 3)
                fist((11.8, 21.6, 10.4), (-50, -10, 0))
                b.on(n("load"), (11, 23, 6), n("arm_oak"), moves=[("x", 1.6, 4, .9, .1), ("z", 1, 2, .27, 0)])
                oak(b, grand)
                b.on(n("arm_hip"), (-9, 22, 0), n("torso"), moves=[("x", 0, 14, .9, .75), ("z", 1, 2, .27, 0)])
                b.tube(skin, [(-9.8, 21.6, 0), (-14, 16.2, -.6)], [(3.3, 3.4), (3, 3)], n=3)
                b.ball(skin, (-14, 15.8, -.4), (3, 2.9, 3), n=3, power=2.6)
                b.tube(skin, [(-14, 15.6, 0), (-9.8, 11.8, 5)], [(2.9, 2.9), (2.6, 2.6)], n=2)
                bracer((-13, 14.8, 1.2), (-10.8, 12.8, 3.8), 3)
                fist((-8.9, 11.4, 6.4), (0, -28, 0))
                b.turn = straight

            # The head under the hood of the beast.
            b.on(n("head"), (0, 23.4, .6), n("torso"), moves=[("y", 5, 4, .16, beat), ("x", 1.6, 3, .27, .2), ("z", 1, 2, .9, .1)])
            with b.frame((0, 23.4, 2)):
                b.ball(skin, (0, 4, 0), (4.9, 4.8, 4.4), n=6, power=3, round=3)
                b.ball("nose", (0, 3.2, 5), (1.5, 1.7, 1.4), n=3, power=2.6)

                def face():
                    b.decal(".kkkk. kwccwk kwcckk .kkkk.", dict(k="1a1420", w="ffffff", c=eye), (2.2, 5, 4.75), (2.7, 1.9), (0, 8, 0), glow=13)
                    b.spike(beard, (.8, 6.6, 5), (5, 7.2, 3.8), 1.7, 1.6, n=2, tip=.6, facing=UP)
                    b.spike(beard, (.4, 1.6, 5.8), (5.4, .2, 4.8), 1.9, 1.9, n=3, bend=(0, .7, .3), tip=.6, facing=UP)
                    b.spike(beard, (5, .3, 4.9), (7.4, 2, 4.2), 1.2, n=2, tip=.3, facing=UP)
                    b.tube(beard, [(3.8, 5.6, 1.6), (4.8, 1.4, 2), (3.6, -2, 3.4)], [(1.5, 1.8), (1.7, 2)], n=4, round=1)
                    b.tube(beard, [(1.9, -3, 5), (2.5, -7, 6.4), (2.3, -10.4, 6.4)], [1.7, 1.4, .8], n=5)
                    b.box("gold", (2.4, -7.8, 6.5), (2.6, 1.1, 2.6))
                b.both(face)
                b.ball(beard, (0, -1.6, 3.4), (4.6, 3.6, 3), n=4, power=2.5, round=3)
                b.box("ink", (0, .5, 5.9), (2.2, .7, .5))
                b.ball(pelt, (0, 7, -1), (6.2, 4.8, 5.4), n=5, power=2.6, round=3)
                b.box(pelt, (0, 3, -3.4), (11, 9, 4))
                b.ball(pelt, (0, 10, 4.2), (3.4 if first else 3.8, 1.9, 4), n=3, power=2.8)
                b.box("ink", (0, 11, 8), (1.9, 1.3, 1))

                def ears():
                    b.decal("kkkk .kk.", dict(k="1a1420"), (2.6, 11.4, 6.5), (1.8, .9), (-30, 14, -14))
                    b.spike("tooth", (1.7, 8.8, 7.2), (1.8, 6.6, 7.4), 1.1, n=2, tip=.3)
                    if first:
                        b.spike(pelt, (3.8, 10.6, -.4), (5, 15.4, -1.6), 2.9, 1.8, n=3, tip=.25)
                    else:
                        b.ball(pelt, (4.6, 12, -.4), (2, 2, 1.3), n=3, power=2.4)
                b.both(ears)
                if grand and not first:
                    crown(b, (0, 11, -1.4), 4.4, (-8, 0, 0), rune, 7, jewel=.2)
            # The pelt falls down the back.
            b.on(n("cape"), (0, 23, -4), n("torso"), moves=[("x", 3, 8, .9, beat, 5)])
            for k in range(5):
                w = 13 - k * .6
                for i in (-1, 0, 1):
                    b.box(pelt, (i * w * .34, 21.4 - k * 3.4, -6.2 - k * .5 - abs(i) * -.5), (w * .38, 4.2, 1.8), (8, i * -10, i * 3))
            b.spike(pelt, (0, 7, -8.4), (0, 1.4, -11.6), 3 if first else 1.6, n=3, bend=(0, -.6, -.8), tip=.5)
    giant(True, 13.6, 8)
    giant(False, -13.6, -8)
    return "Waligóra i Wyrwidąb", "Bracia Olbrzymi"


def mountain(b, grand):
    """What Waligora holds: a peak with its forest, clouds around it."""
    dome(b, "dark", (0, 37.6, .4), (11, 9), 3.6, 2, 2, True, 6, 2)
    rocks(b, "rock", (0, 38.4, .4), (9.6, 8), 12, 4.6, (0, 360), 4, 1.05)
    summit(b, (.6, 55, -.6), (0, 38, 0), 8.2, 3, 1)
    summit(b, (-7, 47.6, 1), (-6, 38, .6), 5, 2, 2)
    summit(b, (7.6, 45.8, 2), (6.4, 38, 1.4), 4.4, 2, 3)
    for x, y, z, size, turn in ((3.4, 40, 7.4, .8, (4, 0, 0)), (-2.6, 40, 7.6, .95, (4, 30, 0)), (-10, 39.6, 4, .75, (0, 10, 6)), (10.4, 39.6, 4.4, .7, (0, 10, -6))):
        pine(b, (x, y, z), size, turn, 3)
    if grand:
        # A crown for the king of the peaks, ice that shines and a chamois on the edge.
        crown(b, (.6, 50.6, -.6), 4.7, (0, 0, 0), "runeA", 9, jewel=.2)
        for p, q, w in (((-9.4, 39, 4.8), (-14.6, 45, 6.6), 2.6), ((-7.4, 38.4, 6.4), (-10, 43, 10.4), 2), ((9.8, 39, -4), (15, 46, -6.4), 2.7),
                        ((3, 39, -8), (5, 46.4, -12.4), 2.6), ((-5.4, 39, -7), (-9, 45, -11), 2.4)):
            b.spike("ice", p, q, w, n=2, tip=.5, t=(.2, .8))
        with b.frame((8.4, 41.2, 7.6), (0, 62, 0), .62):
            b.box("leather", (0, 3.4, 0), (2, 2, 4.4))
            for x in (-.6, .6):
                for z in (-1.6, 1.6):
                    b.box("sole", (x, 1.3, z), (.7, 2.6, .7))
                b.spike("ink", (x * .8, 6.8, 2.4), (x * 1.6, 9, 1.4), .5, n=2, bend=(0, .3, .5), tip=.6)
            b.box("leather", (0, 4.9, 2.2), (1.3, 2.6, 1.4), (24, 0, 0))
            b.box("tooth", (0, 6.2, 3.2), (1.4, 1.3, 2.3), (14, 0, 0))
        b.on("1:orbit", (.6, 46, 0), "1:load", moves=[("o", 0, 0, .07, 0)])
        for k in range(4):
            with b.frame((.6, 45.4 + 1.4 * (-1) ** k, 0), (0, 90 * k + 45, 0)):
                runestone(b, (0, 0, 17), "..w.. .www. w.w.w ..w.. .w.w. w...w", "8fe6ff")
    b.on("1:cloud", (0, 47, 0), "1:load", moves=[("dx", 1.4, 1.8, .13, 0), ("dy", .3, .4, .21, .2)])
    for x0, y0, z0, w in ((-8, 47.6, 6, 1), (9, 50.4, 4, .8)):
        for dx, dy, q in ((-2.6, 0, 1.6), (0, .6, 2.3), (2.6, 0, 1.7)):
            b.ball("cloud", (x0 + dx * w, y0 + dy * w, z0), (q * w * 1.2, q * w * .9, q * w), n=2, power=2.8)


def runestone(b, at, art, light):
    """A slab with a sign that shines on both of its sides."""
    with b.frame(at, (0, 0, 9)):
        b.box("dark", (0, 0, 0), (3.6, 4.8, 1.3))
        b.box("dark", (0, .3, 0), (4.1, 3, 1.1))
        for turn in (0, 180):
            b.decal(art, dict(w=light), (0, 0, .75 - turn / 120), (2.5, 3.2), (0, turn, 0), glow=15)


def oak(b, grand):
    """What Wyrwidab carries: the whole tree, from the earth in its roots to the acorns."""
    b.tube("bark", [(11.4, 16.6, 15.6), (11.2, 22, 9.6), (10.6, 28.6, 1), (9.8, 36, -6.4)], [(3, 3), (2.5, 2.5), (2.4, 2.4), (2.9, 2.9)], n=9, round=3)
    rng = np.random.default_rng(6)
    b.ball("earth", (11.4, 15.6, 16.4), (3.7, 3.4, 3.4), n=3, power=2.4)
    for k in range(9):
        a = 2 * np.pi * k / 9
        d = np.array([np.cos(a), np.sin(a) * .8 - .5, .7 + .3 * np.sin(a * 2)])
        q = np.array([11.4, 15.4, 16.6]) + d * 2.2
        b.spike("bark", q, q + unit(d) * rng.uniform(4.4, 7) + (0, -1.2, 0), 1.6, n=3, bend=tuple(rng.uniform(-.8, .8, 3)), tip=.25)
    top = np.array([9.4, 41.4, -9.4])
    for k, (dx, dy, dz, q) in enumerate(((0, 0, 0, 7), (-6.4, -2.4, 2, 5), (6, -2, .6, 5.2), (-.6, -2.6, 6, 5), (1.4, -1, -6.4, 5.2), (-3.4, 5.2, -.6, 4.8), (4, 5, 1.6, 4.6))):
        b.ball("oak", top + (dx, dy, dz), (q, q * .82, q), n=4, power=2.3, round=3, turn=(0, 17 * k, 0))
    for k in range(16):
        a, h = rng.uniform(0, 2 * np.pi), rng.uniform(-.5, .9)
        d = np.array([np.cos(a) * np.sqrt(1 - h * h), h, np.sin(a) * np.sqrt(1 - h * h)])
        b.box("oak", top + d * (9.4, 8, 9.4), (3, 2.2, 3), tuple(rng.uniform(-40, 40, 3)), t=.9)
    acorns = [(3.4, 36.8, -2.2), (13.4, 35.6, -4.4), (7.8, 34.6, -1.4)]
    for x, y, z in acorns + [(1.4, 40, -4), (16.6, 38.4, -7.4), (6.4, 41, 1), (12.6, 43.4, -2)] * grand:
        b.box("acorn", (x, y, z), (1.3, 1.9, 1.3))
        b.box("bark", (x, y + 1.1, z), (1.7, .8, 1.7))
    if grand:
        # Signs burn on the trunk, and an owl looks out of the leaves.
        line = spline([(11.4, 16.6, 15.6), (11.2, 22, 9.6), (10.6, 28.6, 1), (9.8, 36, -6.4)], 9)
        for k in range(1, 7):
            b.tube("runeB", [line[k] * .62 + line[k + 1] * .38, line[k] * .5 + line[k + 1] * .5], [(2.95, 2.95)] * 2, n=1, round=3, t=(.3, .5))
        with b.frame((5.6, 44.6, -1.6), (0, -8, 0)):
            b.ball("bear", (0, 2.4, 0), (2.4, 3, 2.1), n=3, power=2.6)
            for x in (-1, 1):
                b.decal(".yyy. yykyy ykkky yykyy .yyy.", dict(y="ffe27a", k="1a1420"), (x * 1.1, 3.4, 2.16), (1.9, 1.9), glow=15)
                b.spike("bear", (x * 1.4, 4.8, 0), (x * 2.2, 7, 0), 1.1, n=2, tip=.3)
            b.spike("amber", (0, 2.9, 2), (0, 1.9, 2.9), .8, n=1)
        b.on("2:orbit", tuple(top), "2:load", moves=[("o", 0, 0, -.07, 0)])
        for k in range(4):
            with b.frame(tuple(top + (0, 1.6 * (-1) ** k, 0)), (0, 90 * k, 0)):
                runestone(b, (0, 0, 16), "w.w.w .www. ..w.. .www. ..w.. ..w..", "c4ff6a")


def toadstool(b, at, size=1.0, turn=(0, 0, 0)):
    with b.frame(at, turn, size):
        b.box("stem", (0, 1.4, 0), (1.3, 3, 1.3))
        b.ball("cap", (0, 3.4, 0), (2.7, 1.5, 2.7), n=3, power=2.2)


def leshy(b):
    """The keeper of the forest, a giant of birch, and little one-eyed Licho in the nest between his antlers."""
    grand = b.stage > 1
    bark = lambda p: ((noise(np.floor(p[:, 1] / .84), np.floor((p[:, 0] + p[:, 2] * .8 + 40) / 3.4), seed=6) > .87)).astype(float)
    b.mat("birch", "wood", "ffffff", "f0ece0", "cfc6c4", where=lambda p, t: 1 - (p[:, 1] - 4) / 30, base=.7, contrast=.5, marks=[(bark, "2c2834")])
    b.mat("root", "wood", "d8cabc", "8d7468", "5a463f", where=lambda p, t: t, base=.6, marks=[(bark, "2c2834")])
    b.mat("mask", "wood", "f6d9a2", "d9a866", base=.66, contrast=.8)
    b.mat("dark", "skin", "1b1526", base=.4)
    b.mat("moss", "leaf", "3f9a48", "8edc52", base=.58)
    b.mat("beard", "fur", "9be05a", "4fae4a", "2a7a4a", base=.6, contrast=1.2)
    b.mat("leaf", "leaf", "3fae4a", "b6dc3a", "ffc52e", "ff8a2e", where=lambda p, t: t, base=.62)
    b.mat("antler", "wood", "f4e2c4", "c49a6c", base=.64, contrast=.8)
    b.mat("stem", "skin", "fff6e2", base=.7)
    b.mat("cap", "skin", "ff3f3a", base=.64, marks=[(lambda p: (clouds(p, .95, 17) > .7).astype(float), "ffffff")])
    b.mat("twig", "wood", "a8744a", "6f4a34", base=.56)
    b.mat("berry", "flat", "ff4a4a", base=.62)
    b.mat("bloom", "leaf", "ffffff", "ffd9f0", base=.72)
    b.mat("soot", "fur", "3a3150", "1d1730", "120e20", base=.55, contrast=1.5)
    b.mat("horn", "plate", "ffb04a", "d9662e", base=.62)
    b.mat("tooth", "flat", "fffdf0", base=.74, glow=8)
    b.mat("iron", "metal", "4a4660", base=.56)
    b.mat("gold", "metal", "ffcb45", base=.64)
    flames(b, glow=("f2ffd0", "b6ff5a", "5fd84a"), lamp=("fffbe0", "ffd766", "ff9a2e"), hex=("f6d0ff", "b05cff", "5a2fd0"),
           amber=("fff6c8", "ffb833", "ee7a1a"), petal=("ffffff", "ffb0e0", "ff5ab4"))

    def legs():
        p = .25 * b.side
        b.on("hind", (5, 13.4, -1), moves=[("x", 0, 22, .85, p), ("z", 0, 3, .85, p)])
        b.tube("root", [(4.6, 14, -1.4), (6.6, 8.4, .8), (6.6, 3, 0)], [(4, 4), (3.4, 3.4), (3.2, 3.2)], n=5, round=3, t=(0, .4))
        for k in range(6):
            a = np.radians(-150 + 60 * k)
            d = np.array([np.sin(a), 0, np.cos(a)])
            long = 5.4 + (k % 2) * 1.6
            b.spike("root", (6.6, 2.4, 0) + d * 1.6, (6.6, .5, 0) + d * long, 2.4, 2, n=3, bend=(0, .8, 0), tip=.35, facing=UP, t=(.4, .9))
        heap(b, "moss", (6.8, 6.4, 1.6), (3.2, 1.2, 3), 2, 6, 3, (30, 0, 0))
    b.both(legs)
    b.on("trunk", (0, 13, -1), moves=[("z", 0, 3.6, .85, .25), ("x", 1, 1.4, .23, 0)])
    b.tube("birch", [(0, 11, -1.4), (0, 18, -2.6), (0, 25.4, -1.4), (0, 30, 1)], [(7, 5.8), (8, 6.6), (9.4, 7.4), (7, 6)], n=8, round=3)
    # A knothole over the heart glows; in the highest form the flower of the fern is open in it.
    for k in range(9):
        a = 2 * np.pi * k / 9
        b.box("root", (3.6 + 2.1 * np.sin(a), 18.6 + 2.6 * np.cos(a), 4.4 - .1 * k % .3), (1.9, 1.5, 1.8), (0, 14, -np.degrees(a)), t=.3)
    b.box("glow", (3.6, 18.6, 4), (3.4, 4.2, 1.2), (0, 14, 0), t=.3)
    if grand:
        with b.frame((4, 18.6, 5), (0, 14, 0)):
            for k in range(12):
                a, far = np.radians(30 * k), 4.6 if k % 2 else 3.4
                b.blade("petal", (.6 * np.sin(a), .6 * np.cos(a), .5 + k % 2 * -.4), (far * np.sin(a), far * np.cos(a), 1.4 - k % 2), 1.9, .5,
                        (0, 0, 1), n=2, tip=.5, t=(.1, .9))
            b.box("amber", (0, 0, 1.2), (1.9, 1.9, 1.2), (0, 0, 45), t=0)
            for k in range(5):
                a = np.radians(-100 + 50 * k)
                b.spike("beard", (3 * np.sin(a), -3 * np.cos(a), 0), (6.4 * np.sin(a), -6.8 * np.cos(a) + .8, 1), 1.5, .6, n=3, tip=.3, t=(.2, .5))
        # Amber has grown on his back.
        for x, y, long, w in ((-4.6, 24, 7, 2.6), (3.4, 26, 8.4, 3), (-.6, 20, 8, 2.8), (6.4, 20.4, 6, 2.2), (-6.6, 18, 5.4, 2)):
            b.spike("amber", (x, y, -6.6), (x * 1.5, y + long * .62, -7 - long), w, n=2, tip=.5, t=(.8, .2))
    else:
        b.box("glow", (3.8, 18.4, 4.5), (1.7, 2.4, .8), (0, 14, 0), t=.05)

    def shoulder():
        # A cloak of leaves, green on the shoulders and golden at the hem.
        for row in range(5):
            for i in range(4):
                x = 1.6 + i * 3.1 + (row % 2) * .9
                y, z = 29.4 - row * 4 - i * .7, -7.4 - row * .9 + i * 1.5
                b.blade("leaf", (x, y, z), (x + .5 + i * .3, y - 5.6, z - 1.4), 3.8, .7, (.24 * i, .15, -1), n=2, tip=.5, t=(row * .2, row * .2 + .2))
        b.on("arm", (9.4, 26.4, 0), "trunk", moves=[("x", 0, 15, .85, .25 * b.side + .5), ("x", 2, 0, .29, 0), ("z", 1.6, 2, .29, .2 * b.side)])
        b.ball("birch", (10.4, 26, 0), (4.4, 4.2, 4.4), n=4, power=2.5, round=3)
        heap(b, "moss", (10.8, 29.6, -.2), (5, 1.8, 5), 3, 8, 2, (0, 0, -14))
        toadstool(b, (11.6, 31, 1.6), 1.15, (10, 0, -16))
        toadstool(b, (13.6, 29.8, -1), .75, (-6, 0, -34))
        b.tube("birch", [(11, 25, 0), (15.6, 18, 1.4)], [(3.2, 3.2), (2.7, 2.7)], n=4, round=2)
        b.on("arm2", (15.6, 18.4, 1.2), "arm", moves=[("k", 0, 12, .85, .25 * b.side + .3, 3), ("x", 2, 0, .29, .1)])
        b.ball("root", (15.8, 17.6, 1.4), (3.1, 3, 3.1), n=3, power=2.5, t=(.2, .3))
        b.tube("birch", [(15.8, 17, 1.6), (15.6, 9.6, 6)], [(2.7, 2.7), (3.1, 3.1)], n=4, round=2)
        for k in range(3):
            b.tube("moss", [(12.8, 15 - k * 1.9, 2.4 + k * 1.2), (15.8, 14 - k * 2, 5.4 + k * 1.2), (18.6, 15 - k * 1.9, 2.4 + k * 1.2)], [(.6, .6)] * 2, n=4, round=1, t=(.2, .9))
        b.ball("root", (15.4, 7.6, 7.2), (3.4, 2.8, 3.2), n=3, power=2.8, t=(.2, .4))
        for k, (dx, dz) in enumerate(((-2.4, 2.4), (-.7, 3.4), (1.2, 3.2), (2.8, 1.8))):
            b.spike("root", (15.4 + dx * .8, 7, 7.2 + dz * .7), (15.4 + dx * 1.5, .5, 9.6 + dz * 1.2), 1.7, n=4, bend=(dx * .3, .6, 1.4), tip=.35, t=(.3, 1))
        b.spike("root", (12.8, 7.6, 6.4), (11, 2.4, 7.6), 1.6, n=3, bend=(-.8, .4, .6), tip=.35, t=(.3, 1))
    b.both(shoulder)

    # A wooden face with a beard of moss.
    b.on("head", (0, 27.4, 3), "trunk", moves=[("x", 2, 3, .29, .1), ("z", 1.6, 3, .23, .3), ("y", 4, 2, .13, 0)])
    with b.frame((0, 27.6, 6.6), (6, 0, 0)):
        b.ball("birch", (0, 3, -2.6), (6.4, 6.4, 5), n=5, power=2.6, round=3)
        for k, (w, y, h) in enumerate(((9.6, 7, 3.4), (11.4, 4.2, 3.4), (10.8, 1.4, 3), (8.2, -1.2, 3))):
            b.box("mask", (0, y, 2.4 - .1 * k), (w, h, 3), t=.2 + .2 * k)
        b.spike("mask", (0, 4.6, 3.6), (0, -.2, 9.2), 2.6, 2.6, n=4, bend=(0, .6, .8), tip=.55, facing=(0, 1, 0), t=(.2, .9))
        b.box("leaf", (.8, 1.6, 8.4), (1.8, 2.6, .4), (20, 30, -30), t=.2)

        def face():
            def foliage(at, size):
                for q, (dx, dy, dz) in enumerate(((0, 1.6, 0), (2.2, .6, .6), (-2, .4, .8), (.6, 0, 2.2), (-.4, .2, -2.2), (1.4, -.9, -1.2), (-1.4, -1, -.6))):
                    d = np.array([dx, dy, dz]) * size
                    b.blade("leaf", np.array(at) + d * .35, np.array(at) + d * 1.75, 2.5 * size, .9, (d[0] * .4, 1, d[2] * .4 + .5), n=2, tip=.5,
                            t=(q * .16 % 1, q * .16 % 1 + .12))

            def blossom(at, size):
                with b.frame(at, (-14, 0, 12), size):
                    for k in range(5):
                        a = 2 * np.pi * k / 5
                        b.blade("petal", (0, 0, 0), (2.1 * np.sin(a), 2.1 * np.cos(a), .5), 1.7, .5, (0, 0, 1), n=1, t=(.2 + k % 2 * .3, .6))
                    b.box("amber", (0, 0, .5), (.9, .9, .7), (0, 0, 45), t=0)
            b.box("dark", (3, 4.2, 3.7), (4, 3.6, .9), (0, 0, -8))
            b.decal(".gggg. gwwwwg gwwwwg .gggg.", dict(g="8ee04a", w="f6ffd8"), (3, 4.1, 4.25), (2.6, 2.3), (0, 0, -8), glow=15)
            b.spike("beard", (.8, 6.8, 4.2), (7.2, 8.4, 2.6), 2.3, 2, n=3, bend=(0, .6, .4), tip=.45, facing=UP, t=(0, .5))
            b.box("mask", (4.6, .8, 4), (2.6, 1.6, 1.4), (0, 14, 0), t=.4)
            b.spike("beard", (.6, -.2, 4.8), (7.4, -4.4, 3.4), 2.7, 2.4, n=4, bend=(0, 1, .6), tip=.3, facing=UP, t=(0, .7))
            for i, (x, long) in enumerate(((1.4, 13), (3.8, 11), (5.8, 7.4))):
                b.spike("beard", (x, -2, 3.2 - i * .5), (x * 1.05, -2 - long, 3.6 - i * .8), 3.1, 2.4, n=4, bend=(.3, 0, 1.4), tip=.3, t=(0, 1))
            b.box("bloom", (2.6, -6.6, 5.6), (1.5, 1.5, .8), (0, 10, 30))
            b.box("lamp", (2.6, -6.6, 6), (.6, .6, .6), (0, 10, 30))
            # Antlers of living branches.
            line = [(3.6, 8.4, -1.4), (9, 12, -2), (13.4, 18.4, -2.6), (12.6, 25.6, -1.4)]
            b.tube("antler", line, [1.7, 1.4, 1.1, .6], n=9, t=(1, 0))
            for (x, y, z), (x2, y2, z2), w in (((8.4, 11.6, -2), (14.6, 11.4, 1.4), 1.5), ((11.6, 15, -2.4), (17.8, 18.4, -.6), 1.4), ((13.4, 18.8, -2.6), (18, 25, -4), 1.3),
                                               ((10, 13, -2), (8.4, 19.4, -4), 1.2), ((13.4, 21.4, -2.2), (9.8, 27, .4), 1.1)):
                b.spike("antler", (x, y, z), (x2, y2, z2), w, n=3, bend=(0, -.8, 0), tip=.35, t=(.6, 0))
                foliage((x2, y2, z2), 1)
                if grand:
                    blossom((x2, y2 + .6, z2 + 1.6), 1)
            foliage((12.4, 26.4, -1.4), 1.15)
            foliage((13.6, 17, -3.4), .8)
            foliage((9.4, 12.6, -3), .8)
            for q in ((15.6, 9.4, 2.2), (16.6, 9.8, 1.2), (18.8, 16.4, .4), (18, 15.8, 1), (12.6, 24, .4), (18.6, 23, -3)):
                b.box("berry", q, (1.25, 1.25, 1.25), (0, 20, 45))
            if grand:
                blossom((12.6, 27.4, .6), 1.2)
                blossom((9.6, 13.4, -.4), .9)
                blossom((3.6, 9.8, 3), 1)
        b.both(face)
        heap(b, "moss", (0, 9.4, -1.8), (5.6, 1.5, 4.6), 2, 8, 9)
        # The nest.
        rng = np.random.default_rng(5)
        for k in range(22):
            a = 2 * np.pi * k / 11
            d = np.array([np.sin(a), 0, np.cos(a)])
            b.box("twig", d * (5.9 + .5 * (k % 3)) + (0, 11.4 + (k // 11) * 1.3, -2.4), (5.4, 1.1, 1.1),
                  (rng.uniform(-14, 14), np.degrees(a) + rng.uniform(-22, 22), rng.uniform(-16, 16)), t=rng.uniform(0, 1))
        # The lantern on the right antler; the highest form has one on each side.
        for name, side in (("lamp", -1), ("lamp2", 1))[:1 + grand]:
            x = 14.6 * side
            b.on(name, (x, 11.4, 1.4), "head", moves=[("z", 7, 13, .45, .4 * (side > 0)), ("x", 5, 9, .45, .25)])
            b.box("iron", (x, 10, 1.4), (.4, 3, .4))
            b.box("iron", (x, 8.2, 1.4), (2.9, .8, 2.9))
            b.box("lamp" if side < 0 else "hex", (x, 6.2, 1.4), (2.3, 3.2, 2.3), t=.2)
            for sx in (-1, 1):
                for sz in (-1, 1):
                    b.box("iron", (x + sx * 1.2, 6.2, 1.4 + sz * 1.2), (.4, 3.4, .4))
            b.box("iron", (x, 4.4, 1.4), (2.9, .7, 2.9))

        # Licho never sleeps.
        nest, b.shift = b.shift, b.shift + b.turn @ np.array([0, 2.1, .3])
        b.on("2:licho", (0, 12, -2.4), "head", moves=[("dy", .4, .9, .5, 0), ("z", 3, 6, .37, 0), ("s", .012, .02, .5, .2)])
        b.ball("soot", (0, 17, -2.2), (5.9, 5.6, 5.4), n=6, power=2.4, round=3)
        for k in range(30):
            u = rng.uniform(-.6, .95)
            a = rng.uniform(0, 2 * np.pi)
            d = np.array([np.cos(a) * np.sqrt(1 - u * u), u, np.sin(a) * np.sqrt(1 - u * u)])
            if d[2] > .45 and abs(d[0]) < .8:
                continue
            q = np.array([0, 17, -2.2]) + d * (5.2, 5, 4.8)
            b.spike("soot", q, q + d * rng.uniform(2.2, 3.8) + (0, .9, -.6), 1.9, 1.5, n=2, tip=.25, t=(.2, .9))
        b.decal("...oooooo... ..owwwwwwo.. .owwwwwwwwo. owwwwwwwwwwo owwwwwwwwwwo owwwwwwwwwwo owwwwwwwwwwo owwwwwwwwwwo .owwwwwwwwo. ..owwwwwwo.. ...oooooo...",
                dict(o="ff9a2e", w="fff6d0"), (0, 18, 3.5), (8.4, 7.7), glow=15)
        b.on("2:pupil", (0, 18, 3.5), "2:licho", moves=[("dx", 1.1, 1.3, .17, 0), ("dy", .5, .6, .29, .3)])
        b.decal(".rrrr. rryyrr rykkyr rykkyr rykkyr rykkyr rryyrr .rrrr.", dict(r="e8541f", y="ffc52e", k="150e22"), (0, 18, 3.68), (4, 5), glow=15)
        b.on("2:licho")
        b.box("soot", (0, 22, 2.4), (8.6, 1.9, 2.6), (24, 0, 0), t=.1)
        b.decal("w.........w wwdwwdwwdww .wdwwdwwdw. ..dwwdwwd..", dict(w="fffdf0", d="2a1a3a"), (0, 13.2, 3.42), (6.4, 2.3), (6, 0, 0), glow=13)

        def paws():
            b.spike("horn", (2.8, 21.4, -2), (4.8, 26, -1.4), 1.8, n=3, bend=(.9, 0, 0), tip=.25)
            b.tube("soot", [(5.2, 16, .6), (8.4, 17.4, 2.4), (10.6, 14.8, 0)], [.9, .75, .7], n=5)
            for i in (-1, 0, 1):
                b.spike("soot", (10.6, 14.8 + i * .7, .4), (11.6, 14 + i * 1.1, 1.8), .8, n=2, tip=.5)
            b.tube("soot", [(3.6, 11.4, 2), (4.3, 11.5, 5)], [1.1, 1], n=2)
            b.box("soot", (4.4, 12.1, 6), (2.3, 3, 1.4), (-8, 14, 0), t=.05)
            for i in (-1, 0, 1):
                b.box("horn", (4.5 + i * .75, 13.3, 6.6), (.55, .9, .6), (-8, 14, 0))
        b.both(paws)
        if grand:
            # A crown that he has certainly stolen, and cold fire on his back.
            crown(b, (-1.6, 22, -2), 3.5, (-6, 12, 13), "hex", 7, jewel=.24)
            for x, y, z, long in ((0, 20.4, -7, 7), (-3.6, 18.4, -6.4, 6), (3.6, 18.4, -6.4, 6), (-2, 14.6, -6.8, 5), (2, 14.6, -6.8, 5)):
                b.spike("hex", (x, y, z), (x * 1.6, y + long * .8, z - long * .7), 2.6, 1.8, n=3, bend=(0, -.8, 0), tip=.25, t=(.1, .9))
        b.shift = nest
    # Glow-worms.
    for k, (x, y, z) in enumerate(((16, 34, 6), (-19, 22, 9), (9, 12, 12), (-10, 40, 9), (20, 14, -4))):
        b.on(f"fly{k}", (x, y, z), moves=[("dy", 1.4, 1.6, .23, k * .21), ("dx", 1.6, 1.8, .17, k * .37), ("s", .3, .3, .9, k * .3)])
        b.box("glow", (x, y, z), (1.1, 1.1, 1.1), (45, 30, 0), t=0)
    if grand:
        # Will-o'-the-wisps lead travellers astray.
        def wisp(k):
            mat = ("hex", "glow")[k % 2]
            y = 2.6 * np.sin(k * 2 * np.pi / 3)
            b.ball(mat, (0, y, 0), (1.7, 1.7, 1.7), n=2, t=(.1, .4))
            b.spike(mat, (0, y + .6, 0), (-2.4, y + 5, 0), 2.4, 2, n=3, bend=(0, -.6, 0), tip=.25, t=(.3, .95))
            for x in (-.6, .6):
                b.box("dark", (x, y + .2, 1.5), (.6, .9, .6))
        orbiting(b, "orbit", (0, 22, 0), 25, 6, wisp, .06, 6)
    return "Leszy i Licho", "Strażnik Puszczy i Jednooki"


FLOWER = "...ggg... ..rrrrr.. .rrppprr. grppypprg grpyoyprg grppypprg .rrppprr. ..rrrrr.. ...ggg..."


def rooster(b):
    """Master Twardowski, the sorcerer who escaped to the moon: he sits in its crescent on a giant rooster that looks as if
    cut out of folk paper."""
    grand = b.stage > 1
    b.mat("night", "feather", "2c2860", "1b1740", base=.52, contrast=.9)
    colours = dict(red=("ff4a5c", "c81f3f"), orange=("ffa23a", "f0691e"), yellow=("ffe65a", "ffb21e"), green=("7be04f", "2a9f4a"),
                   teal=("4fe6d2", "1597a8"), blue=("5aa6ff", "2a55d0"), violet=("b983ff", "6a35c8"), pink=("ff8ac8", "e0358f"))
    for name, c in colours.items():
        b.mat(name, "vane", *c, base=.66, contrast=.7, glow=7)
    b.mat("light", "vane", "fffbe8", "ffe9b0", base=.76, contrast=.5, glow=8)
    row = ["red", "orange", "yellow", "green", "teal", "blue", "violet", "pink"]
    b.mat("comb", "skin", "ff4652", "d41f3c", base=.62, glow=6)
    b.mat("cream", "feather", "fffbe8", "ffe9a8", "ffc84a", where=lambda p, t: 1 - (p[:, 1] - 24) / 7, base=.76, contrast=.5, glow=7)
    b.mat("beak", "skin", "ffd24a", "ff9f1e", base=.66)
    b.mat("scaly", "scale", "ffc23a", "e88a1a", base=.62)
    b.mat("claw", "flat", "2a2230", base=.5)
    b.mat("gold", "metal", "ffcf4a", base=.62)
    b.mat("moon", "skin", "fffbe0", "ffe58a", "ffc23a", where=lambda p, t: 1 - (p[:, 1] - 20) / 22, base=.74, contrast=.6, glow=12,
          marks=[(lambda p: (clouds(p, 1.5, 12) > .7).astype(float), "f0b040")])
    b.mat("robe", "cloth", "d8274a", "9c1838", base=.6)
    b.mat("coat", "cloth", "6a3ac8", "44218c", base=.58, contrast=.7,
          marks=[(lambda p: (noise(np.floor(p[:, 0] / .84), np.floor(p[:, 1] / .84), np.floor(p[:, 2] / .84), seed=8) > .93).astype(float), "ffd766")])
    b.mat("sash", "cloth", "ffd766", "27b0a0", "ffd766", "e8323f", "ffd766", where=lambda p, t: (np.floor((p[:, 1] + 40) / .84) % 5) / 4, base=.66)
    b.mat("sable", "fur", "8a5636", "5a3524", base=.55, contrast=1.3)
    b.mat("skin", "skin", "ffd3ab", "e8a678", base=.7, contrast=.5, glow=5)
    b.mat("hair", "fur", "3a2636", "1e131f", base=.5, contrast=1.2)
    b.mat("boot", "skin", "ff4a4a", "c81f33", base=.6, contrast=.6)
    b.mat("plume", "feather", "ffffff", "8ff0e6", base=.76, glow=8)
    b.mat("ink", "flat", "1a1420", base=.45)
    b.mat("thread", "flat", "ffffff", base=.8, glow=9)
    flames(b, glass=("ffffff", "9ff4ff", "3ac0f0"), spell=("fff6c0", "ffd23f", "ff9a2e"), fire=FIRE)
    flower = dict(r="ff4a5c", p="ffd0e4", y="ffe14a", o="ff8a1e", g="5fd04a")

    def feather(colour, line, w, face, steps):
        """A feather of three layers of paper: black, a colour and a light middle."""
        pts = spline(np.asarray(line, float), steps)
        for i in range(steps):
            p, q = pts[i], pts[i + 1]
            u = (i + .5) / steps
            wide = w * (.62 + .9 * u - .62 * u ** 3)
            turn = along(q - p, face)
            mid, long = (p + q) / 2, np.linalg.norm(q - p) * 1.1
            b.box("night", mid, (wide, long, .7), turn)
            b.box(colour, mid, (wide * .7, long, 1.15), turn, t=(u * .9, u * .9))
            if u < .6:
                b.box("light", mid, (.6, long, 1.4), turn)
        eye = pts[-2] * .75 + pts[-1] * .25
        turn = along(pts[-1] - pts[-2], face)
        other = {"red": "yellow", "orange": "blue", "yellow": "red", "green": "pink", "teal": "orange", "blue": "yellow", "violet": "green", "pink": "teal"}[colour]
        b.box("light", eye, (w * .52, w * .62, 1.6), turn)
        b.box(other, eye, (w * .28, w * .34, 1.95), turn, t=.2)

    # The bird.
    def leg():
        p = .25 * b.side
        b.on("leg", (4.6, 12, 0), moves=[("x", 0, 28, .95, p)])
        b.ball("night", (5, 10.6, -.4), (3.5, 4.8, 4.2), n=4, power=2.4, round=3)
        for i, (x, z) in enumerate(((7.2, 1.6), (5, 3.4), (2.9, 1.8), (7.4, -2), (4.8, -4.2))):
            b.blade("night", (x, 9.6, z), (5 + (x - 5) * .8, 4.2, z * .7), 2.8, .6, (x - 5 + .01, .2, z), n=2, tip=.6)
            b.blade(row[(i * 3 + 1) % 8], (x, 9.4, z * 1.04), (5 + (x - 5) * .86, 5, z * .76), 1.8, .95, (x - 5 + .01, .2, z), n=2, tip=.6)
        b.on("shin", (5, 6, -.6), "leg", moves=[("k", 0, 30, .95, p + .16)])
        b.tube("scaly", [(5, 6.6, -.6), (5.2, 3.8, -1.2), (5.2, 1.2, .2)], [1.25, 1.05, 1.15], n=4)
        if grand:
            b.box("gold", (5.2, 3.4, -1.2), (2.9, 1.3, 2.9))
            b.spike("gold", (5.2, 3.5, -2), (5.6, 6.4, -7), 1.5, 1.5, n=3, bend=(0, -.7, 0), tip=.25)
        else:
            b.spike("claw", (5.2, 3.6, -1.8), (5.2, 4.4, -5), 1, 1, n=2, tip=.3)
        for a in (-32, 0, 32):
            f = np.array([np.sin(np.radians(a)), 0, np.cos(np.radians(a))])
            at = np.array([5.2, 1, .4])
            b.tube("scaly", [at, at + f * 3 + (0, .3, 0), at + f * 5.4 - (0, .4, 0)], [1.1, .95, .8], n=3, round=1, facing=UP)
            b.spike("claw", at + f * 5.2, at + f * 7.4 - (0, .9, 0), .95, 1.1, n=2, tip=.35, bend=(0, .35, 0))
        b.tube("scaly", [(5.2, 1, -.4), (5.2, .6, -3.4)], [.9, .75], n=2, round=1, facing=UP)
    b.both(leg)
    b.on("bird", (0, 13, 0), moves=[("dy", .4, .9, .95, .1), ("z", 0, 4, .95, .25), ("x", 1, 1.4, .27, 0)])
    b.tube("night", [(0, 19.4, 8.6), (0, 15.6, 5), (0, 14.6, -2), (0, 18, -10)], [(5, 5.4), (7.4, 7.4), (7.4, 6.8), (4.4, 4.6)], n=9, round=3, facing=UP)
    heart, size = np.array([0, 15.4, 5.6]), np.array([7.6, 7.6, 7])
    b.ball("night", heart, size, n=6, power=2.2, round=3)
    skin = lambda x, y: heart[2] + size[2] * np.sqrt(max(0, 1 - ((x - heart[0]) / size[0]) ** 2 - ((y - heart[1]) / size[1]) ** 2))
    for k in range(5):
        n = 5 - k % 2
        for i in range(n):
            x = (i - (n - 1) / 2) * 2.8 * (1, 1, 1, .92, .8)[k]
            y = 18.9 - k * 2.5
            at = np.array([x, y, skin(x, y)])
            face = unit((at - heart) / size ** 2)
            to = np.array([x * 1.02, y - 3.2, skin(x * 1.02, y - 3.2)])
            b.blade("night", at + face * .5, to + face * 1.1, 3.1, .8, face, n=2, tip=.62)
            b.blade(row[(k * 2 + 7) % 8], at + face * .75, to * .86 + at * .14 + face * 1.3, 2.2, 1.1, face, n=2, tip=.62)
            b.box("light", at * .5 + to * .5 + face * 1.3, (.9, .9, 1), along(to - at, face))

    def wing():
        b.on("wing", (6.2, 19.4, 4), "bird", moves=[("z", 9, 9, .95, .2), ("y", 3, 3, .95, 0)])
        b.ball("night", (7.6, 16.8, 2.4), (2.1, 5.2, 5.4), n=4, power=2.5, round=2)
        for i in range(6):
            p, q = (8.4, 19.6 - i * 1.5, -.6 + i * .5), (12.2 - i * .3, 17.4 - i * 2.9, -13.4 + i * 2)
            feather(row[(i + 5) % 8], [p, ((p[0] + q[0]) / 2 + .6, (p[1] + q[1]) / 2 - .9, (p[2] + q[2]) / 2), q], 3.3, (1, .25, .1), 4)
        for i in range(5):
            b.blade("night", (9.2, 21 - i * 1.9, 2.6), (10.8, 18.6 - i * 2.3, -5.2 + i * .9), 2.9, 1.1, (1, .2, .1), n=2, tip=.6)
            b.blade(row[(i * 2 + 2) % 8], (9.3, 21 - i * 1.9, 2.4), (10.9, 18.8 - i * 2.25, -4.4 + i * .9), 1.9, 1.5, (1, .2, .1), n=2, tip=.6)
        b.ball("night", (9.2, 17, 3.8), (1.2, 3.9, 4), n=3, power=3, round=2)
        b.decal(FLOWER, flower, (10.6, 17, 3.8), (6.8, 6.8), (0, 90, 0), glow=9)
    b.both(wing)

    # The tail, a fan of sickle feathers.
    b.on("tail", (0, 18.6, -9.6), "bird", moves=[("x", 2, 4, .95, .3), ("y", 3, 6, .27, 0)])
    for i in range(9):
        a = np.radians(-66 + 16.5 * i)
        long = 33 - 9 * abs(i - 4) / 4
        out = np.array([np.sin(a) * .86, np.cos(a) * .97, -.2 * np.cos(a) - .12])
        root = np.array([np.sin(a) * 2.4, 18.6 + np.cos(a) * 2, -10.4 - .12 * (i % 2)])
        side = np.array([np.sin(a) * 1.0, -np.abs(np.sin(a)) * .5 - .25, -.5])
        line = [root, root + out * long * .5 + side * -1.4, root + out * long * .86 + side * 1.4, root + out * long + side * 5]
        feather(row[(i + 7) % 8] if i != 4 else "yellow", line, 5.6, (np.sin(a) * .3, .4, 1), 8)
        if grand:
            b.decal("..y.. .yyy. yywyy .yyy. ..y..", dict(y="ffd23f", w="ffffff"), line[-1] + out * 1.6 + (0, 0, .6), (4.4, 4.4), (0, 0, -np.degrees(a)), glow=15)
    for i in range(8 * grand):
        # The highest form spreads a second fan behind the first.
        a = np.radians(-66 + 8.25 + 16.5 * i)
        long = 38 - 9 * abs(i - 3.5) / 3.5
        out = np.array([np.sin(a) * .86, np.cos(a) * .97, -.2 * np.cos(a) - .16])
        root = np.array([np.sin(a) * 2.4, 18.6 + np.cos(a) * 2, -12])
        side = np.array([np.sin(a) * 1.0, -np.abs(np.sin(a)) * .5 - .25, -.5])
        line = [root + out * long * .45, root + out * long * .8 + side * .4, root + out * long + side * 3.6]
        feather(row[(i + 3) % 8], line, 5, (np.sin(a) * .3, .4, 1), 4)

    # Neck and head stretched forward, ready to peck.
    b.on("neck", (0, 19, 8), "bird", moves=[("x", 2, 6, .95, .3), ("y", 4, 2, .21, 0)])
    b.tube("night", [(0, 18.4, 7.6), (0, 22.4, 12), (0, 26, 15)], [(5, 5), (3.9, 4), (3.1, 3.3)], n=5, round=3)
    for k, colour in enumerate(("pink", "red", "orange", "yellow")):
        n = 11 - k
        for i in range(n):
            a = 2 * np.pi * (i + .5 * (k % 2)) / n
            d = np.array([np.sin(a), 0, np.cos(a)])
            at = np.array([0, 21 + k * 1.9, 10.2 + k * 1.7]) + d * (4.7, 1, 4.4) * (1 - k * .09)
            b.blade("night", at, at + d * 2.1 + (0, -5, -.4), 2.5 - k * .12, .5, d + (0, .3, 0), n=2, tip=.4)
            b.blade(colour, at + d * .1, at + d * 2.3 + (0, -4.4, -.3), 1.6 - k * .06, .8, d + (0, .3, 0), n=2, tip=.4)
    b.on("head", (0, 26, 15), "neck", moves=[("x", 2, 5, .95, .1), ("y", 9, 3, .17, .2), ("z", 5, 3, .23, 0)])
    with b.frame((0, 27.6, 17), (4, 0, 0), 1.2):
        b.ball("cream", (0, .6, -.4), (3.1, 3.2, 3.5), n=5, power=2.7, round=3)
        b.spike("beak", (0, .6, 2.4), (0, -1, 7.6), 2.8, 2, n=4, bend=(0, .9, 0), tip=.25, facing=UP)
        for k, (z, h) in enumerate(((3, 2.6), (1.4, 4.4), (-.6, 5.2), (-2.6, 4.6), (-4.2, 3))):
            b.spike("comb", (0, 2.2 - abs(k - 1.6) * .3, z), (0, 2.6 + h, z - 1), 1.5, 2.5, n=3, tip=.4)
            if grand:
                b.spike("fire", (0, 1.6 + h, z - .8), (0, 5.2 + h * 1.25, z - 3.2), 1.8, 2.2, n=4, bend=(0, .3, .6), tip=.2, t=(.05, .95))

        def face():
            b.decal("..kkkk.. .kyyyyk. kyywkkyk kyykkkyk kyykkkyk .kyyyyk. ..kkkk..", dict(k="150e22", y="ffd23f", w="ffffff"), (3.62, 1.5, 1.3), (3.1, 2.9), (0, 74, 0), glow=14)
            b.spike("cream", (1.5, 3.2, 3.2), (4, 4, -.4), 1.3, 1.2, n=2, tip=.6, facing=UP)
            b.ball("comb", (3, 1.4, 1.2), (.5, 2.1, 2.1), n=3, power=2.4)
        b.both(face)
        b.on("wattle", (0, -.6, 3), "head", moves=[("x", 0, 9, .95, .3), ("z", 4, 6, .33, 0)])
        b.both(lambda: b.ball("comb", (1.15, -2.8, 2.4), (1, 2, 1.2), n=3, power=2.2))
        b.on("jaw", (0, -.4, 2.6), "head", moves=[("x", 9, 6, .43, 0, 3)])
        b.spike("beak", (0, -.8, 2.2), (0, -2.4, 6), 2.2, 1.1, n=2, tip=.4, facing=UP, t=(.4, .9))

    # The moon is his saddle.
    b.on("2:moon", (0, 23, -2), "bird", moves=[("z", 1.6, 2.4, .95, .3), ("dy", .2, .5, .95, .2)])
    middle, r, inner = np.array([0, 36, -2.4]), 13.6, 11.2
    for i in range(21):
        a = np.radians(-122 + 12.2 * i)
        thick = r - (np.sqrt(inner ** 2 - (3.9 * np.sin(a)) ** 2) - 3.9 * np.cos(a))
        if thick < .5:
            continue
        d = np.array([np.sin(a), -np.cos(a), 0])
        b.box("moon", middle + d * (r - thick / 2), (2.95 + thick * .06, thick, 1.6 + thick * .74), (0, 0, np.degrees(a)))
    b.box("robe", (0, 28.6, -2.4), (9, 1.3, 7.2))
    b.both(lambda: b.box("gold", (4.6, 28.7, -2.4), (1, 1.7, 7.6)))

    # Twardowski.
    with b.frame((0, 29, -2.2)):
        def thigh():
            b.tube("coat", [(2.2, 1.6, .6), (4.6, 2, 5.6)], [(2, 2), (1.8, 1.8)], n=2, round=2)
            b.tube("boot", [(4.7, 2, 6), (5.6, -3.6, 6.6)], [(1.8, 1.8), (1.6, 1.6)], n=2, round=2)
            b.box("gold", (4.75, 1.6, 6), (3.9, .9, 3.9), (4, 0, 9))
            b.box("boot", (5.8, -4.6, 7.6), (2.9, 2, 5), (6, 10, 0))
            b.spike("boot", (6.2, -4.4, 10), (6.5, -2.6, 12), 1.8, 1.5, n=2, bend=(0, -.5, .4), tip=.4)
        b.both(thigh)
        b.on("2:man", (0, .6, 0), "2:moon", moves=[("z", 2, 3, .95, .05), ("x", 1.4, 2, .27, 0)])
        b.tube("robe", [(0, .8, 0), (0, 5, .2), (0, 9.8, 0)], [(3.7, 3), (3.5, 2.8), (3.9, 2.8)], n=4, round=3)
        for k in range(4):
            b.box("gold", (0, 9 - k * 1.7, 3 - (k == 3) * .1), (1.1, .9, .7))
        b.tube("sash", [(0, 2, .1), (0, 4.6, .2)], [(4.1, 3.4), (4, 3.3)], n=1, round=3)
        b.blade("sash", (-1.8, 3, 3.6), (-2.6, -1.4, 5.4), 2, .7, (0, .4, 1), n=2, tip=1)

        def coat():
            b.box("coat", (3, 6.2, 1.4), (2.6, 8.4, 4.2), (0, 18, 3))
            b.box("gold", (1.9, 6.4, 3), (.6, 8, .8), (0, 18, 5))
            b.box("coat", (2, 5.6, -2.5), (4.6, 10, 2), (-6, 6, 0))
            b.ball("coat", (4.2, 9, 0), (2.1, 1.9, 2.4), n=2, power=2.8)
            # The slit sleeves of the coat fly behind.
            b.spike("coat", (4.8, 8.8, -1.6), (9, 1.6, -7), 3, 2.2, n=4, bend=(1.2, 0, -.8), tip=.9)
            b.spike("robe", (8.6, 2.2, -6.6), (9.6, .6, -7.8), 3, 2.3, n=1)
            b.box("sable", (2.5, 10.4, .6), (3.4, 1.9, 5.6), (-6, 10, -16))
        b.both(coat)
        b.box("sable", (0, 10.6, -2), (6, 2.2, 2.4))
        if grand:
            # A cape cut out of the night sky.
            b.on("2:cape", (0, 10, -2.4), "2:man", moves=[("x", 6, 9, .95, .2, 8)])
            line = spline([(0, 10.4, -3), (0, 9, -8), (0, 4.4, -13), (0, 1.6, -19)], 5)
            for k in range(5):
                p, q = line[k], line[k + 1]
                wide = 8.4 + k * 1.5
                for i in (-1, 0, 1):
                    b.box("coat", (p + q) / 2 + (i * wide * .33, -abs(i) * .5, 0), (wide * .36, np.linalg.norm(q - p) * 1.16, .9),
                          np.array(along(q - p, (i * .3, 1, 0))))
                    if k == 4:
                        b.box("gold", q + (i * wide * .33, -abs(i) * .5, 0), (wide * .37, .9, 1.2), along(q - p, (i * .3, 1, 0)))
            b.on("2:man")
        b.on("2:arm_mirror", (4.4, 8.8, 0), "2:man", moves=[("z", 3, 5, .31, 0), ("x", 3, 5, .31, .25)])
        b.tube("robe", [(4.4, 8.6, 0), (7.6, 7, 2.6)], [(1.6, 1.6), (1.4, 1.4)], n=2, round=2)
        b.tube("robe", [(7.6, 6.8, 2.8), (9, 11, 4.6)], [(1.4, 1.4), (1.2, 1.2)], n=2, round=2)
        b.box("gold", (8.9, 10.8, 4.5), (2.9, .9, 2.9), (-20, 0, -16))
        b.ball("skin", (9.2, 12.4, 5), (1.3, 1.3, 1.3), n=2, power=3)
        b.box("gold", (9.4, 13.2, 5.1), (.9, 5, .9), (-4, 0, -4))
        with b.frame((9.8, 19.4, 5.2), (0, -6, -4)):
            for k in range(12):
                a = 2 * np.pi * k / 12
                b.box("gold", (4 * np.sin(a), 4 * np.cos(a), 0), (2.3, 1.3, 1.5), (0, 0, -np.degrees(a)))
            disc(b, "glass", (0, 0, 0), 3.7, .7)
            b.box("spell", (0, 0, .3), (3, .8, .7), (0, 0, 0), t=.1)
            b.box("spell", (0, 0, .3), (.8, 3, .7), (0, 0, 0), t=.1)
            b.box("spell", (0, 0, .35), (1.6, 1.6, .7), (0, 0, 45), t=.0)
        b.on("2:arm_rein", (-4.4, 8.8, 0), "2:man", moves=[("x", 2, 6, .95, .3)])
        b.tube("robe", [(-4.4, 8.6, 0), (-6.2, 5, 3)], [(1.6, 1.6), (1.4, 1.4)], n=2, round=2)
        b.tube("robe", [(-6.2, 4.8, 3), (-3.6, 4.6, 7)], [(1.4, 1.4), (1.2, 1.2)], n=2, round=2)
        b.box("gold", (-4, 4.6, 6.4), (2.7, 2.8, .9), (0, -32, 0))
        b.ball("skin", (-3, 4.7, 8), (1.4, 1.3, 1.3), n=2, power=3)
        b.on("2:head", (0, 11, 0), "2:man", moves=[("y", 8, 4, .17, 0), ("x", 2, 3, .95, .2), ("z", 2, 2, .23, .3)])
        with b.frame((0, 13.8, .8), (2, 0, 0), 1.16):
            b.ball("hair", (0, .2, -1.2), (3.5, 3.4, 2.8), n=4, power=2.8, round=3)
            b.box("hair", (0, -2, -1.9), (6.6, 3.4, 2.2), (-8, 0, 0))
            b.ball("skin", (0, 0, 0), (3, 3.1, 2.9), n=5, power=3, round=3)
            b.spike("skin", (0, .7, 2.8), (0, -.7, 4.4), 1.2, 1.2, n=2, tip=.9, facing=UP)

            def features():
                b.decal("kkkk kwvk .vv.", dict(k="1a1420", w="ffffff", v="a050ff"), (1.35, .6, 3.04), (1.7, 1.4), (0, 6, 0), glow=13)
                b.spike("hair", (.5, 1.5, 3.1), (2.8, 2.5, 2.6), .9, .9, n=2, tip=.5, facing=UP)
                b.tube("hair", [(.3, -1.1, 3.5), (2.4, -1.7, 3.6), (4.4, -.9, 3), (5, .7, 2.8), (4.1, 1.3, 2.9)], [.85, .8, .6, .45, .35], n=7, round=1, facing=UP)
                b.box("hair", (2.9, -.4, .2), (.9, 3.4, 2.4))
            b.both(features)
            b.spike("hair", (0, -2.4, 2.8), (0, -5.6, 3.8), 1.9, 1.5, n=3, tip=.25)
            b.box("ink", (0, -1.9, 3.1), (1.3, .5, .4))
            b.ball("sable", (0, 3.1, -.2), (3.9, 1.5, 3.8), n=2, power=3.4, round=3)
            for k in range(3):
                b.box("robe", (-.3 * k, 4.9 + k * 1.3, -.5 - k * .5), (5.8 - k * 1, 1.7, 5.6 - k * 1), (-8, 0, 6))
            b.box("gold", (0, 3.9, 3.7), (1.9, 2.1, .8))
            b.box("glass", (0, 3.9, 4), (1, 1.2, .7), t=.6)
            if grand:
                crown(b, (0, 3.4, -.2), 3.9, (-4, 0, 0), "glass", 9, jewel=.2)
            b.spike("plume", (.2, 4.6, 3.6), (2.6, 12.4, .4), 1.9, .9, n=4, bend=(-.7, 0, 1), tip=.45)
            b.spike("plume", (-.2, 4.6, 3.4), (-.6, 10.4, -1), 1.5, .8, n=3, bend=(-.5, 0, .8), tip=.45)

    # His spider hangs from the horn of the moon and listens to the news from the world.
    b.on("2:spider", (-12.4, 41, -1.4), "2:moon", moves=[("z", 6, 10, .37, 0), ("x", 5, 8, .37, .25)])
    b.box("thread", (-13.6, 34.4, 1), (.45, 14, .45))
    with b.frame((-13.6, 26.6, 1), (0, -14, 0), 1.25):
        b.ball("violet", (0, 0, 0), (1.9, 1.8, 1.8), n=3)
        b.box("light", (0, .4, 1.7), (.7, 1.9, .5))
        b.box("light", (0, .7, 1.7), (1.7, .7, .5))
        b.box("violet", (0, -1.8, .6), (1.9, 1.5, 1.7))
        for sx in (-1, 1):
            b.box("spell", (sx * .5, -1.8, 1.6), (.6, .7, .4), t=.1)
            for k in range(4):
                z = -1.4 + k * .95
                b.tube("ink", [(sx * 1.2, 0, z), (sx * 3.2, 1.9 - .5 * k, z + (k - 1.5) * .7), (sx * 4, -1.6 - .5 * k, z + (k - 1.5) * 1.1)], [.36, .34, .3], n=3, round=1)
    if grand:
        # His book of spells floats beside him, and stars go round the moon.
        b.on("2:book", (-11.4, 40, 7), "2:moon", moves=[("dy", .8, 1.2, .23, 0), ("z", 4, 6, .19, .3), ("y", 6, 8, .13, 0)])
        with b.frame((-11.4, 40, 7), (34, 26, 0)):
            for side in (-1, 1):
                b.box("coat", (side * 2.9, -.5, 0), (5.8, .7, 7.6), (0, 0, side * 12))
                b.box("light", (side * 2.7, .3, 0), (5, 1.2, 6.8), (0, 0, side * 12))
                b.decal(("v.vv. ..... vv.vv ..... .vvv. ..... vv.v.", "..v.. .vvv. ..v.. v.v.v ..... vv.vv .vv.v")[side > 0], dict(v="7a3ae0"),
                        (side * 2.75, 1, 0), (3.8, 5.4), (-90, side * 12, 0), glow=14)
                for z in (-3.5, 3.5):
                    b.box("gold", (side * 5.5, .1, z), (1.2, 1, 1.2), (0, 0, side * 12))
            for k in range(3):
                b.spike("spell", (-1.6 + 1.6 * k, 1.4, -.6 + k * .6), (-2 + 2 * k, 5.6 + k % 2 * 1.8, 0), 1.1, n=3, tip=.2, t=(0, .9))
        b.on("2:orbit", tuple(middle), "2:moon", moves=[("oz", 0, 0, .05, 0)])
        for k in range(8):
            a = 2 * np.pi * k / 8
            with b.frame(middle + (17.6 * np.sin(a), 17.6 * np.cos(a), 0), (0, 0, -np.degrees(a)), (1.25, .8)[k % 2]):
                for turn in (0, 72, 144, 216, 288):
                    with b.frame((0, 0, 0), (0, 0, turn)):
                        b.spike("spell", (0, .2, 0), (0, 2.9, 0), 1.7, 1, n=2, tip=.5, t=(0, .5))
    return "Twardowski i Kogut", "Czarownik z Księżyca"


DESIGNS = (noon, brothers, leshy, rooster, den)
