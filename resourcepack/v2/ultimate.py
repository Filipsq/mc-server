"""The ultimate companions and their egg, built with the sculpting kit (sculpt.py). Front is +z, feet at y = 0.

Every one mixes many colours, has a silhouette of its own and a skeleton: the bones named in ``on`` move in the game
(CompanionGait) by the moves given here. ``b.stage`` 0..2 is the form (two stars each): higher ones wear more.
"""
import numpy as np

from .sculpt import along, clouds, noise, unit

UP = (0, 1, 0)
FIRE = ("fff6c4", "ffd94a", "ff9a24", "f2481b", "a81a1a")
FROST = ("f2feff", "a6f1ff", "3fb4ff", "2c55f0", "2a2a9c")
STORM = ("fff2ff", "efb0ff", "b45bff", "6a28e0", "37128a")


def flames(b, **kinds):
    for name, colours in kinds.items():
        b.mat(name, "flame", *colours, glow=15)


def flame(b, mat, at, to, w, n=4, bend=(0, 0, 0)):
    b.spike(mat, at, to, w, n=n, bend=bend, tip=.18)


def cracks(size, width=.1, seed=0, only=None):
    """A mask of thin branching lines, like cooling lava."""
    def mask(p):
        q = p / size + 50
        cell = np.floor(q).astype(int)
        near = np.full((len(p), 2), 9.)
        for d in np.ndindex(3, 3, 3):
            c = cell + np.array(d) - 1
            at = c + np.stack([noise(c[:, 0], c[:, 1], c[:, 2], seed=seed + i) for i in range(3)], 1)
            r = np.linalg.norm(q - at, axis=1)
            near = np.sort(np.column_stack([near, r]), 1)[:, :2]
        on = (near[:, 1] - near[:, 0] < width).astype(float)
        return on if only is None else on * only(p)
    return mask


def spots(points, r):
    """A mask of round dots on the flanks, given by their height and depth."""
    points = np.asarray(points, float)
    return lambda p: (np.linalg.norm(p[:, None, 1:] - points[None], axis=2).min(1) < r).astype(float)


def crown(b, at, r, turn=(0, 0, 0), gem="lamp", points=7, metal="gold", jewel=.3):
    """The crown of the highest form; ``jewel``: size of the gems on its points, as a part of ``r``."""
    with b.frame(at, turn):
        for k in range(points):
            a = 2 * np.pi * k / points
            d = np.array([np.sin(a), 0, np.cos(a)])
            wide = 2 * r * np.tan(np.pi / points) * 1.12
            b.box(metal, d * r * .96 + (0, .5, 0), (wide, 1.2 * r / 2.4, .5), (0, np.degrees(a), 0))
            b.spike(metal, d * r + (0, .8, 0), d * r * 1.22 + (0, 1.15 * r, 0), wide * .62, .5, n=2, tip=.45, facing=tuple(d))
            b.box(gem, d * r * 1.24 + (0, 1.25 * r, 0), (jewel * r,) * 3, (45, np.degrees(a), 0), t=.3)
        b.box(gem, (0, .55 * r / 2.4, r * 1.04), (.42 * r, .42 * r, .5), (0, 0, 45), t=.3)


def orbiting(b, name, at, r, n, draw, speed=.12, lean=0, phase=0):
    """n things that circle around a middle; ``lean`` lowers the front of their ring."""
    middle = name + "_ring"
    b.on(middle, at, moves=[("x", 1, 2, .2, phase, lean)])
    b.on(name, at, middle, moves=[("o", 0, 0, speed, phase)])
    for k in range(n):
        a = 2 * np.pi * k / n
        with b.frame(np.asarray(at, float) + (r * np.sin(a), 0, r * np.cos(a)), (0, np.degrees(a), 0)):
            draw(k)


def paw(b, fur, at, size=1.0, claw="claw", t=.9, toes=3):
    with b.frame(at, scale=size):
        b.box(fur, (0, 1.25, .9), (3.5, 2.3, 4), t=t - .06)
        b.box(fur, (0, 1.95, .3), (2.9, 2.2, 3.4), (14, 0, 0), t=t - .12)
        for k in range(toes):
            x = (k - (toes - 1) / 2) * 1.14
            b.box(fur, (x, .95, 2.9), (1.06, 1.8, 1.9), (8, x * 6, 0), t=min(1, t + .08))
            b.spike(claw, (x * 1.05, 1, 3.7), (x * 1.15, .1, 4.8), .62, .72, n=2, tip=.4)


def step(side, hind=False):
    """Phases of a trotting leg and its knee: diagonal legs go together."""
    p = .25 * side + (.5 if hind else 0)
    return p, p - .25


def forelegs(b, fur, x, y, z, thick=1.0, size=1.0, shoulder=None):
    def leg():
        p, k = step(b.side)
        b.on("front", (x, y, z), moves=[("x", 0, 27, 1.15, p)])
        if shoulder:
            shoulder()
        b.tube(fur, [(x + .2, y - .8, z + .3), (x + .7, y * .61, z - .8)],
               [(1.9 * thick, 2.3 * thick), (1.45 * thick, 1.6 * thick)], t=(0, .35))
        b.on("wrist", (x + .7, y * .61, z - .8), "front", moves=[("k", 0, 34, 1.15, k)])
        b.tube(fur, [(x + .7, y * .63, z - .8), (x + .7, 2.2, z)], [(1.5 * thick, 1.6 * thick), (1.2 * thick, 1.3 * thick)],
               t=(.3, .8))
        paw(b, fur, (x + .7, 0, z), size)
    b.both(leg)


def hindlegs(b, fur, x, y, z, thick=1.0, size=1.0, haunch=None):
    def leg():
        p, k = step(b.side, True)
        b.on("hind", (x, y, z), moves=[("x", 0, 25, 1.15, p)])
        if haunch:
            haunch()
        knee, hock = (x + 1, y * .57, z + 2.2), (x + 1, y * .35, z - 1.7)
        b.tube(fur, [(x + .3, y - 1.2, z), knee], [(2 * thick, 3 * thick), (1.5 * thick, 1.9 * thick)], t=(0, .3))
        b.on("hock", (x + 1, y * .57, z + 2), "hind", moves=[("k", 0, 30, 1.15, k)])
        b.tube(fur, [(x + 1, y * .6, z + 2.2), hock], [(1.35 * thick, 1.6 * thick), (thick, 1.1 * thick)], t=(.3, .55))
        b.tube(fur, [(x + 1, y * .38, z - 1.7), (x + 1, 1.6, z - 1)], [(thick, 1.1 * thick), (1.1 * thick, 1.2 * thick)],
               t=(.55, .8), round=1)
        paw(b, fur, (x + 1, 0, z - 1.4), size)
        b.spike(fur, (x + 1, y * .37, z - 2.2), (x + 1, y * .5, z - 4), 1.1 * thick, .8 * thick, n=2, t=(.5, .4))
    b.both(leg)


# ------------------------------------------------------------------------------------------------------------ beasts

def wolf(b):
    """A wolf of embers with three heads; the mane of each burns with another fire."""
    lava = [(cracks(3.4, .085, 4, lambda p: np.clip((13.5 - p[:, 1]) / 5, 0, 1) * (p[:, 2] < 9)), "ff8a2a")]
    b.mat("coat", "fur", "453a55", contrast=1.15, base=.56, marks=lava)
    b.mat("mask", "fur", "8d7f9c", base=.55)
    b.mat("dark", "fur", "241d2e")
    b.mat("chest", "fur", "ffb04a", "e8501f", "8a2323", where=lambda p, t: 1 - t, base=.55)
    b.mat("leg", "fur", "453a55", "453a55", "7a2a26", "e0561f", "ffab33", base=.55, marks=lava)
    b.mat("nose", "skin", "1a1420")
    b.mat("tooth", "flat", "fff6e0", base=.65)
    b.mat("claw", "flat", "ffe9b8")
    flames(b, fire=FIRE, frost=FROST, storm=STORM)
    glow = dict(fire=("ffc93a", "ff7a1c", "fff7c0"), frost=("7deaff", "2f9dff", "f4ffff"),
                storm=("e59bff", "9a3df0", "ffeeff"))
    for name, (light, mid, _) in glow.items():
        b.mat("maw_" + name, "flame", mid, light, glow=14)
    b.tube("coat", [(0, 14.2, 9), (0, 15, 5.4), (0, 15.2, 0), (0, 15.1, -5), (0, 14.7, -9.8)],
           [(3.3, 3.9), (4.9, 5.5), (4.1, 4.4), (3.3, 3.6), (3.9, 4.2), (2.6, 3)], n=10, round=3, facing=UP)

    def coat():
        b.ball("coat", (4, 13.6, 5.2), (2.1, 4, 3), turn=(12, 0, 8))
        for k in range(4):
            b.spike("chest", (.9 + k * .95, 13.4 - k * .3, 9.8 - k * 1.1), (1.3 + k * 1.1, 7.6 + k * .6, 9.6 - k * 1.4),
                    2, 1.5, n=3, tip=.3, bend=(.2, 0, 1))
    b.both(coat)
    b.spike("chest", (0, 14, 10.8), (0, 6.9, 10.2), 2.4, 1.6, n=3, tip=.3, bend=(0, 0, 1))
    forelegs(b, "leg", 4.2, 13.4, 5)
    hindlegs(b, "leg", 3.7, 14, -8.2, haunch=lambda: b.ball("coat", (3.6, 13, -8.4), (2.2, 4, 3.4), turn=(-14, 0, 6)))

    def head(fl):
        light, mid, white = glow[fl]
        b.ball("coat", (0, 1.8, 1.5), (2.8, 2.5, 2.9), power=2.6)
        b.box("coat", (0, 3, 3), (3.4, 1.5, 2.8), (24, 0, 0))
        b.box("coat", (0, 2.15, 4.9), (2.5, 1.3, 3.4), (15, 0, 0))
        b.tube("mask", [(0, 1, 3.6), (0, .85, 8.6)], [(1.75, 1.15), (1.35, .95), (1.1, .8)], n=4, facing=UP)
        b.box("coat", (0, 1.95, 6.8), (1.4, .6, 3.8), (9, 0, 0))
        b.box("nose", (0, 1.35, 9), (1.5, 1.1, 1))
        b.box("maw_" + fl, (0, .12, 5.6), (2, .5, 5), t=.8)

        def side():
            b.box("coat", (1.5, 2.95, 4.2), (2.4, .9, 1.8), (18, 26, -22))
            b.decal("kkkkkkk kmlwwlk kkmlllk ..kkkk.", dict(k="140f1a", w=white, l=light, m=mid),
                    (1.72, 1.98, 4.66), (2.3, 1.35), (0, 32, 14), glow=15)
            for k, (dx, dy, dz) in enumerate(((1.7, -2, -1.8), (2.4, -.6, -2.4), (1.9, 1, -2.6))):
                b.spike("mask" if k < 2 else "coat", (2, .6 + k * .95, 2.6 - k * .4), (2 + dx, .6 + k * .95 + dy, 2.6 + dz),
                        1.8, 1.2, n=2)
            b.spike("coat", (1.7, 3.2, 1.2), (3, 8.6, -.8), 3.2, 1.3, n=3, tip=.3)
            b.spike("maw_" + fl, (1.8, 4, 1.75), (2.7, 7, .2), 1.6, .5, n=2, tip=.5)
            b.spike("tooth", (.95, .2, 8.1), (1, -1.3, 8.3), .55, n=2, tip=.4)
            b.spike("tooth", (1.2, .2, 6), (1.25, -.7, 6), .45, n=1)
            flame(b, fl, (1.1, 3.6, -.2), (2.4, 6.4, -4.2), 1.7, 2, (0, .4, 1))
        b.both(side)
        for k in range(3):
            flame(b, fl, (0, 3.6 - k * .3, 1.6 - k * 1.6), (0, 7.2 - k * .5, -2.8 - k * 1.7), 2.1, 3, (0, .3, 1.3))

    def jaw(name, parent, fl):
        b.on(name, (0, .1, 3.4), parent, moves=[("x", 4, 5, .35, .13 * len(name), 15)])
        b.tube("mask", [(0, -.7, 3), (0, -.85, 8)], [(1.45, .65), (1, .5)], round=1, facing=UP, n=3)
        b.box("maw_" + fl, (0, -.12, 5.5), (1.9, .4, 4.4), (2, 0, 0), t=.4)

        def teeth():
            b.spike("tooth", (.75, -.2, 7.6), (.8, 1.1, 7.8), .5, n=2, tip=.4)
            b.spike("tooth", (.95, -.2, 5.8), (.95, .6, 5.8), .4, n=1)
        b.both(teeth)

    def ruff(fl, at, to, w):
        """Flames down the back of a neck."""
        for k in range(4):
            p = np.asarray(at) + (np.asarray(to) - at) * k / 3
            flame(b, fl, p, p + (0, 3.6, -4.6), w * 1.1, 3, (0, .3, .9))
            b.both(lambda: flame(b, fl, p + (1.5, -.5, .1), p + (3, 2.2, -3.9), w, 2, (0, .3, .8)))
    b.on("neck", (0, 17, 6), moves=[("x", 2, 3, .45, .1)])
    b.tube("coat", [(0, 15.8, 5.4), (0, 19.6, 8.2), (0, 23, 10.4)], [3.8, 3, 2.5], round=3)
    ruff("frost", (0, 19.4, 4.4), (0, 24.2, 7.4), 2)
    for k in range(3):
        b.spike("chest", (0, 21.6 - k * 2.3, 11.3 - k * .6), (0, 18.2 - k * 2.3, 12 - k * .5), 2.6, 1.3, n=2, tip=.4,
                t=(.3 + .1 * k, 1))
    with b.frame((0, 23.4, 11), (4, 0, 0), 1.1):
        b.on("head", (0, 0, 0), "neck", moves=[("x", 2, 4, .45, .3), ("y", 5, 0, .17, 0)])
        head("frost")
        jaw("jaw", "head", "frost")

    def sidehead():
        fl = "fire" if b.side > 0 else "storm"
        p = .4 if b.side > 0 else .75
        b.on("neck2", (2.8, 15.4, 6.6), moves=[("x", 2, 3, .45, p)])
        b.tube("coat", [(2.4, 14.6, 6), (5.8, 16.8, 9.2), (8, 18.8, 11.2)], [3, 2.6, 2.2], round=3)
        ruff(fl, (4.6, 18.4, 6.2), (8.2, 20.6, 8.6), 1.7)
        with b.frame((8.2, 19.1, 11.4), (6, 32, 0), 1.0):
            b.on("head2", (0, 0, 0), "neck2", moves=[("x", 2, 4, .45, p + .15), ("y", 6, 0, .2, .3)])
            head(fl)
            jaw("jaw2", "head2", fl)
    b.both(sidehead)
    b.on("body")
    rng = np.random.default_rng(3)
    for k in range(8):
        z, y = 4.4 - k * 1.8, 18.4 - k * .1 - (k > 5) * .4
        w = 2.3 - k * .06
        flame(b, "fire", (0, y - .6, z), (rng.uniform(-.5, .5), y + 4.4 - k * .2, z - 4.4 - rng.uniform(0, 1)), w * 1.1, 3, (0, .4, 1))

        def row():
            fl = "fire" if b.side > 0 or k > 2 else "storm"
            flame(b, fl, (1.6, y - .9, z - .3), (3.5, y + 2.4 - k * .15, z - 4.2), w, 2, (0, .4, .7))
            if k % 2 == 0:
                flame(b, "fire", (2.9, y - 2.2, z), (5.2, y - .2, z - 4), w * .95, 2, (0, .3, .5))
        b.both(row)
    b.on("tail", (0, 15.6, -10.4), moves=[("y", 9, 14, .55, 0), ("x", 4, 4, .4, .2)])
    b.tube("coat", [(0, 15.2, -9.8), (0, 17.4, -13), (0, 20, -14.6)], [1.6, 1.8, 2.1])
    b.on("tail2", (0, 19.6, -14.4), "tail", moves=[("y", 12, 17, .55, -.16), ("x", 5, 5, .4, .05)])
    for x, y, z, fl, w in ((0, 31, -17.5, "fire", 3.6), (1.9, 28.4, -19.4, "fire", 2.8), (-1.9, 28.6, -19, "storm", 2.8),
                           (.9, 26.6, -21, "fire", 2.4), (-.9, 29.6, -15.6, "frost", 2.4), (2.6, 25.6, -17, "fire", 2.2),
                           (-2.6, 25.6, -17, "storm", 2.2)):
        flame(b, fl, (x * .35, 19.4, -14.6), (x, y, z), w, 4, (x * .3, -.6, -1.8))
    if b.stage > 1:
        b.mat("gold", "metal", "ffcb45", base=.64)
        b.on("neck")
        for k in range(9):
            a = 2 * np.pi * k / 9
            d = np.array([np.sin(a), 0, np.cos(a)])
            at = np.array([0, 18.6, 7.6]) + d * (3.9, 0, 3.7) + (0, -d[2] * 1.9, 0)
            b.box("gold", at, (2.9, 1.9, .7), (24, np.degrees(a), 0))
            b.spike("gold", at + d * .3, at + d * 1.9 + (0, .5, 0), .9, n=2, tip=.3)
        for x, fl in ((-1.9, "storm"), (0, "frost"), (1.9, "fire")):
            b.box(fl, (x, 16.2 + abs(x) * .3, 11.6 - abs(x) * .5), (1.5, 1.5, .8), (20, x * 12, 45), t=.35)

        def orb(k):
            fl = ("fire", "frost", "storm")[k]
            b.ball(fl, (0, 0, 0), (1.5, 1.5, 1.5), n=3, t=(.5, .1))
            for dx in (-.5, .5):
                flame(b, fl, (dx, .5, 0), (dx * 3 - 2.4, 3.4, 0), 1.5, 3, (.6, .4, 0))
        orbiting(b, "orbs", (0, 21, -1), 15.5, 3, orb, .16, 8)
    return "Trójpysk", "Wilk Trzech Ogni"


def lion(b):
    """A lion of the volcano: a mane of fire, blue where it is hottest, and plates of cooled lava."""
    ground = cracks(3.2, .1, 9)
    b.mat("coat", "fur", "f6a646", "dd6a26", "a83a1e", where=lambda p, t: (p[:, 1] - 9) / 11, contrast=1.05, base=.56)
    b.mat("leg", "fur", "d9642a", "e8812e", "ffc66a", base=.56)
    b.mat("cream", "fur", "ffeec4", base=.74, contrast=.7)
    b.mat("face", "fur", "ffb95c", "f0883a", where=lambda p, t: (p[:, 1] - 24) / 8, base=.68, contrast=.8)
    b.mat("rock", "stone", "40384c", marks=[(ground, "ff9430")], base=.58)
    b.mat("claw", "flat", "2a2230")
    b.mat("nose", "skin", "5a231f")
    b.mat("tooth", "flat", "fff6e0", base=.65)
    b.mat("maw", "flame", "ff7a1c", "ffd24a", glow=14)
    flames(b, blaze=("d8fff4", "4fe3e0", "ffd24a", "ff8a1f", "e8371b"), fire=FIRE,
           rust=("ffb63a", "f4581d", "b8201c", "6a1230"))
    b.tube("coat", [(0, 15.2, 9.4), (0, 15.8, 5), (0, 15.6, 0), (0, 15.4, -5), (0, 15.2, -9.6)],
           [(4, 4.6), (5.6, 6.2), (4.9, 5), (4.2, 4.4), (4.4, 4.9), (3, 3.6)], n=10, round=3, facing=UP)
    b.tube("cream", [(0, 10.8, 7.6), (0, 10.4, 3), (0, 11.2, -3), (0, 12, -6)], [(3, 1.4), (3.6, 1.3), (2.8, 1.1), (2, 1)],
           n=5, facing=UP)

    def armour():
        b.ball("coat", (4.7, 14, 5.4), (2.4, 4.4, 3.3), turn=(12, 0, 8))
    b.both(armour)

    def shoulder():
        for k in range(3):
            b.box("rock", (6.3 + k * .32, 16.4 - k * 2.3, 5.3 - k * .2), (1.1, 3, 5.6 - k * .9), (0, 0, 17 - k * 5))
        b.spike("rock", (6.6, 17.6, 5.6), (8.2, 20.4, 3.6), 1.6, 1.8, n=2, tip=.4)
        b.spike("rock", (6.9, 15.4, 6.8), (8.8, 17, 5.6), 1.2, 1.4, n=2, tip=.4)
    forelegs(b, "leg", 4.8, 14, 5.2, 1.25, 1.2, shoulder)

    def haunch():
        b.ball("coat", (4, 13.6, -8.2), (2.5, 4.4, 3.6), turn=(-14, 0, 6))
        for k in range(2):
            b.box("rock", (6.1 + k * .2, 15.4 - k * 2.4, -8.4), (1, 3, 4.8 - k), (0, 0, 14 - k * 6))
        b.spike("rock", (6.2, 16.6, -8.6), (7.4, 18.8, -10.4), 1.4, 1.6, n=2, tip=.4)
    hindlegs(b, "leg", 4, 14.6, -8, 1.2, 1.15, haunch)
    for k in range(7):
        z = 1.2 - k * 1.75
        b.spike("rock", (0, 19.2 - k * .22, z), (0, 23.4 - k * .3 - abs(k - 2) * .4, z - 2.6), 1.5, 2, n=3, tip=.25)
        b.both(lambda: (b.spike("rock", (1.9, 19 - k * .22, z), (3.4, 21.6 - k * .3, z - 2.2), 1.2, 1.6, n=2, tip=.3),
                        flame(b, "fire", (1, 18.8 - k * .2, z - .8), (1.7, 21.8 - k * .25, z - 3), 1.2, 3)))

    b.on("neck", (0, 18, 6.4), moves=[("x", 2, 3, .4, .1)])
    b.tube("coat", [(0, 17, 5.6), (0, 21.4, 8.6), (0, 24.4, 10)], [(4.4, 4.8), (3.8, 4), 3.4], n=5, round=3)
    for k in range(4):
        b.spike("cream", (0, 21.4 - k * 2.2, 11.4 - k * .4), (0, 17.6 - k * 2.4, 12 - k * .6), 3, 1.6, n=2, tip=.4)
        b.both(lambda: b.spike("cream", (1.7, 20.8 - k * 2.1, 11 - k * .5), (2.6, 17.4 - k * 2.2, 11 - k * .7), 2.4, 1.5,
                               n=2, tip=.4))
    with b.frame((0, 24.4, 10.6), (3, 0, 0), 1.16):
        b.on("head", (0, 0, 0), "neck", moves=[("x", 2, 4, .4, .3), ("y", 6, 0, .15, 0)])
        b.ball("face", (0, 2, 1.6), (3.1, 2.9, 3), power=2.7)
        b.box("face", (0, 3.2, 3.6), (3, 1.6, 2.4), (28, 0, 0))
        b.tube("face", [(0, 2.3, 3.8), (0, 1.5, 7)], [(1.35, .8), (1.15, .7)], n=3, facing=UP)
        b.box("cream", (0, .5, 5.2), (3.6, 1.9, 3.2))
        b.box("cream", (0, .25, 6.4), (2.7, 1.4, 1.6))
        b.box("nose", (0, 1.55, 7.2), (1.9, 1, 1), (-12, 0, 0))
        b.box("nose", (0, .9, 7.4), (.5, .9, .5))
        b.box("maw", (0, -.5, 5.2), (2.4, .5, 3.4))

        def face():
            b.box("cream", (1.15, .55, 6.3), (1.7, 1.5, 2.1), (0, 8, 0))
            b.box("cream", (2.2, .3, 3.8), (1.4, 2.6, 2.8), (0, 14, 0))
            b.box("face", (1.55, 3.35, 4.3), (2.5, .95, 1.7), (16, 24, -20))
            b.decal("kkkkkkk kmlwwlk kmlkllk .kmllk.", dict(k="1c1218", w="f2fffb", l="5ff0e2", m="17a8b8"),
                    (1.8, 2.35, 4.75), (2.8, 1.8), (0, 30, 10), glow=15)
            b.ball("face", (2.9, 4.8, .6), (1.15, 1.3, .7), n=3, turn=(0, 20, -24))
            b.box("cream", (2.95, 4.75, 1.1), (1.2, 1.4, .5), (0, 20, -24))
            b.spike("tooth", (1.15, -.1, 6.9), (1.2, -1.6, 7.1), .6, n=2, tip=.4)
            b.spike("tooth", (1.35, -.1, 5), (1.4, -.9, 5), .5, n=1)
        b.both(face)
        b.on("jaw", (0, -.4, 3), "head", moves=[("x", 3, 4, .3, .2, 12)])
        b.box("cream", (0, -1.15, 5), (2.9, 1.1, 3.8), (4, 0, 0))
        b.spike("cream", (0, -1.4, 6.2), (0, -3.6, 6), 2, 1.4, n=2, tip=.4)
        b.both(lambda: b.spike("tooth", (.95, -.7, 6.5), (1, .5, 6.7), .5, n=2, tip=.4))
        # Three rings of fire around the face, the innermost blue.
        b.on("mane", (0, 1.8, 1), "head", moves=[("s", .02, .035, .9, 0), ("z", 1.5, 2, .5, 0)])
        for fl, r, z, n, long, back, w, first in (("blaze", 2.7, 1.7, 13, 3.4, -1.2, 2, 0),
                                                  ("fire", 2.9, .1, 14, 5.4, -3, 2.7, .5),
                                                  ("rust", 2.7, -1.6, 14, 6.8, -5.6, 3.2, 0)):
            for k in range(n):
                a = (k + first) / n * 2 * np.pi
                d = np.array([np.sin(a), np.cos(a), 0])
                reach = long * (1 + .2 * np.sin(k * 2.4)) * (1.1 if d[1] < -.2 else 1)
                at = np.array([0, 1.9, z]) + d * r * (1, .95, 1)
                curl = np.array([d[1], -d[0], 0]) * (.8 if k % 2 else -.8)
                b.spike(fl, at, at + d * reach + curl + (0, .9, back), w, w * .8, n=3, bend=tuple(-curl * .8 + (0, 0, .6)), tip=.3)
    b.on("tail", (0, 16.8, -11), moves=[("y", 10, 15, .5, 0), ("x", 5, 4, .35, .2)])
    b.tube("coat", [(0, 16.4, -10.6), (0, 15.4, -14.6), (0, 17.2, -18)], [1.2, 1, .95], round=1)
    b.on("tail2", (0, 17.2, -18), "tail", moves=[("y", 13, 18, .5, -.18), ("x", 7, 6, .35, .05)])
    b.tube("coat", [(0, 16.8, -17.8), (0, 20.6, -19.6), (0, 24, -18.6)], [.95, .9, .9], round=1)
    for x, y, z, fl, w in ((0, 32, -17, "blaze", 3), (1.8, 30, -19.6, "fire", 2.4), (-1.8, 30, -19.4, "fire", 2.4),
                           (0, 28.4, -21.6, "rust", 2.3), (.6, 29.4, -15.4, "fire", 2.1)):
        flame(b, fl, (x * .3, 23.4, -18.8), (x, y, z), w, 4, (x * .4, -.4, (z + 18.6) * .4))
    if b.stage > 1:
        b.mat("gold", "metal", "ffcb45", base=.64)
        b.on("head")
        crown(b, (0, 30, 12.4), 2.7, (12, 0, 0), "blaze")

        def rock(k):
            b.ball("rock", (0, (k % 2) * 2.4, 0), (1.7 - k % 3 * .3, 1.4, 1.5), n=3, turn=(20 * k, 0, 24))
            flame(b, "fire", (.2, (k % 2) * 2.4 + .8, 0), (-1.4, (k % 2) * 2.4 + 3.4, 0), 1.4, 3, (.5, .3, 0))
        orbiting(b, "rocks", (0, 14, -2), 15, 6, rock, .1, 6)
    return "Żarogrzyw", "Lew Wulkanu"


def griffin(b):
    """The griffin of old tales: head, wings and talons of an eagle, the body of a lion."""
    b.mat("white", "feather", "ffffff", "fff6de", "f0cd8a", where=lambda p, t: (23 - p[:, 1]) / 9, base=.76, contrast=.8)
    b.mat("breast", "feather", "f8e6bd", "dca557", "b87432", where=lambda p, t: (19 - p[:, 1]) / 10, base=.57)
    b.mat("fur", "fur", "f0c987", "cf8d3e", "a9642a", where=lambda p, t: (p[:, 1] - 10) / 9, base=.56)
    b.mat("leg", "fur", "c9843a", "cf8d3e", "f0c987", base=.56)
    b.mat("covert", "feather", "e0a04a", "b06a2c", base=.56)
    b.mat("second", "vane", "fdf1d6", "f0d29a", base=.6)
    b.mat("flight", "vane", "fff1d0", "3d6fb5", "24407f", "e9b13e", where=lambda p, t: t, base=.56)
    b.mat("beak", "skin", "ffc23a", "f29a1c", "6b3c14", base=.6)
    b.mat("scaly", "scale", "f5ab2c", "d98717", base=.6)
    b.mat("claw", "flat", "2a2230")
    b.mat("tuft", "fur", "6b3f22", "3f2415")
    b.mat("gold", "metal", "ffcf4a", base=.6)
    b.mat("gem", "flame", "ff5a6e", "ff9fb0", glow=14)
    b.mat("jewel", "flame", "43e0d0", "b8fff4", glow=14)
    b.tube("fur", [(0, 15.4, 5), (0, 15.6, 0), (0, 15.2, -5), (0, 15, -9.6)], [(4.2, 4.9), (3.9, 4.3), (3.6, 3.9), (4.1, 4.5), (2.8, 3.2)],
           n=8, round=3, facing=UP)
    b.ball("breast", (0, 15.6, 6), (4.9, 5.8, 4), n=7)
    for k in range(4):
        y = 19 - k * 2.6
        for i in range(5 - k % 2):
            x = (i - (4 - k % 2) / 2) * 1.9
            z = 10.1 - abs(x) * .55 - abs(k - 1.4) * .5
            b.blade("breast", (x, y + .6, z - .4), (x * 1.06, y - 2.8, z + .35), 1.9, .5, (x * .3, .2, 1), n=2, tip=.6)
    hindlegs(b, "leg", 3.9, 14.4, -8, 1.1, 1.05,
             lambda: b.ball("fur", (3.8, 13.4, -8.2), (2.4, 4.3, 3.6), turn=(-14, 0, 6)))

    def talons():
        p, k = step(b.side)
        b.on("front", (4, 14.4, 6), moves=[("x", 0, 26, 1.15, p)])
        b.ball("breast", (4.4, 12.6, 6), (2, 4, 2.7), turn=(10, 0, 6))
        for i in range(3):
            b.blade("breast", (4.6 + (i - 1) * .3, 10.6, 7.6 - i * 1.6), (4.8 + (i - 1) * .4, 6.8, 7 - i * 1.7), 1.7, .6,
                    (1, 0, .4), n=2, tip=.5)
        b.on("wrist", (4.7, 9, 5.4), "front", moves=[("k", 0, 32, 1.15, k)])
        b.tube("scaly", [(4.7, 9.6, 5.5), (4.7, 5.4, 4.9), (4.7, 1.5, 5.6)], [1.15, .95, 1], round=2)
        b.box("gold", (4.7, 7, 5.05), (2.6, 1, 2.6), (-6, 0, 0))
        for a in (-26, 0, 26):
            f = unit((np.sin(np.radians(a)), 0, np.cos(np.radians(a))))
            at = np.array([4.7, 1.2, 5.8])
            b.tube("scaly", [at, at + f * 2.2 + (0, .25, 0), at + f * 4 - (0, .5, 0)], [.85, .75, .6], n=3, round=1, facing=UP)
            b.spike("claw", at + f * 3.8, at + f * 5.5 - (0, 1.15, 0), .75, 1, n=2, tip=.35, bend=(0, .35, 0))
        b.spike("claw", (4.7, 1, 4.6), (4.7, .1, 2.6), .7, .8, n=2, tip=.35, bend=(0, .3, 0))
    b.both(talons)
    b.on("neck", (0, 19, 6), moves=[("x", 2, 3, .45, .1)])
    b.tube("white", [(0, 18, 5.6), (0, 22.4, 8), (0, 26.4, 9.4)], [(4, 4.2), (3.2, 3.4), (2.7, 2.9)], n=5, round=3)
    for k in range(3):
        n = 11 - k
        for i in range(n):
            a = (i + .5 * (k % 2)) / n * 2 * np.pi
            d = np.array([np.sin(a), 0, np.cos(a)])
            r, y = (4, 3.5, 3)[k], (20.6, 23.2, 25.6)[k]
            at = np.array([0, y, 7 + k * 1.05]) + d * r * .85
            b.blade("white", at, at + d * 1.7 + (0, -3.6, 0), 2.1, .6, d + (0, .3, 0), n=2, tip=.55)
    b.tube("gold", [(0, 18.4, 2.4), (4.4, 18.2, 4.6), (4.1, 17.2, 9), (0, 16.4, 11.3)], [(.35, .85)] * 2, n=7, round=1, facing=UP)
    b.tube("gold", [(0, 18.4, 2.4), (-4.4, 18.2, 4.6), (-4.1, 17.2, 9), (0, 16.4, 11.3)], [(.35, .85)] * 2, n=7, round=1, facing=UP)
    b.box("gold", (0, 16, 11.5), (2.6, 2.6, .8), (-8, 0, 45))
    b.box("gem", (0, 16, 11.9), (1.5, 1.5, .8), (-8, 0, 45))
    b.both(lambda: b.box("jewel", (3.1, 16.9, 10.1), (1.1, 1.1, .8), (0, 38, 45)))
    with b.frame((0, 26.6, 9.8), (2, 0, 0), 1.12):
        b.on("head", (0, 0, 0), "neck", moves=[("x", 2, 4, .45, .3), ("y", 7, 0, .2, 0)])
        b.ball("white", (0, 1.7, 1.3), (2.6, 2.7, 3), n=6, power=2.5)
        b.box("white", (0, 3.6, 2.4), (3, 1.2, 3.4), (12, 0, 0))
        b.tube("beak", [(0, 1.9, 3.4), (0, 2, 5.4), (0, 1.1, 7.2), (0, -.9, 7.9)], [(1.6, 1.5), (1.4, 1.35), (1, 1), (.42, .5)],
               n=7, facing=UP)
        b.box("beak", (0, 2.5, 3.9), (2.6, 1.5, 1.6), (-8, 0, 0), t=.1)

        def face():
            b.box("white", (1.55, 3.3, 3.3), (2.2, .95, 2.9), (14, 16, -14))
            b.decal("kkkkkk kllwwk klkkwk klkklk .kllk.", dict(k="1c1218", w="ffffff", l="ffb521"), (2.1, 2.2, 3.66), (2.2, 2),
                    (0, 48, 8), glow=15)
            b.box("claw", (.85, 2.5, 5.2), (.9, .4, .7), (0, 12, 0))
            for k in range(3):
                b.blade("white" if k else "covert", (1.8 + k * .1, 3.4 - k * .9, .2 - k * .5),
                        (3 + k * .4, 7.2 - k * 2.4, -3.6 - k * .7), 1.7 - k * .15, .6, (1, .2, .5), n=2, tip=.5)
        b.both(face)
        for k in range(3):
            b.blade("covert" if k == 0 else "white", (0, 3.9 - k * .5, -.2 - k * .9), (0, 5.4 - k * 1.2, -4.6 - k * .6), 2, .7,
                    (0, 1, .3), n=2, tip=.5)
        b.on("jaw", (0, .4, 3), "head", moves=[("x", 3, 3, .35, .4, 7)])
        b.tube("beak", [(0, .45, 3), (0, .15, 5), (0, -.2, 6.6)], [(1.25, .6), (1, .5), (.5, .35)], n=4, round=1, facing=UP,
               t=(.2, .7))

    def wing():
        with b.frame((3.2, 19.4, 2.6), (-14, 38, 0)):
            b.on("wing", (0, 0, 0), moves=[("z", 4, 11, .8, 0), ("y", 2, 4, .8, .2)])
            elbow, wrist, tip = np.array([4.4, 6.6, 0]), np.array([10.2, 11.6, 0]), np.array([16.4, 14.4, 0])
            b.tube("covert", [(0, 0, 0), elbow, wrist], [(1.7, 1.3), (1.5, 1.1), (1.2, .95)], n=7, facing=(0, 0, 1))
            for k in range(7):
                at = elbow * .25 + (wrist - elbow * .25) * (k + .3) / 6.6
                a = np.radians(-104 + k * 3)
                d = np.array([np.cos(a), np.sin(a), 0])
                b.blade("second", at + (0, 0, -.12 - k * .05), at + d * (8.4 + k * .75) + (0, 0, -.9), 2.3, .34, n=3, tip=.7)
            for k in range(8):
                at = elbow * .1 + (wrist - elbow * .1) * (k + .2) / 7.4
                a = np.radians(-102 + k * 3)
                d = np.array([np.cos(a), np.sin(a), 0])
                b.blade("covert", at, at + d * (4.6 + k * .2) + (0, 0, .1), 2.2, 1.1, n=2, tip=.75)
            b.on("wing2", tuple(wrist), "wing", moves=[("z", 5, 13, .8, -.16), ("y", 2, 4, .8, .05)])
            b.tube("covert", [wrist, tip], [(1.15, .9), (.7, .6)], n=4, facing=(0, 0, 1))
            for k in range(9):
                at = wrist + (tip - wrist) * k / 8.4
                a = np.radians(-84 + k * 13.5)
                d = np.array([np.cos(a), np.sin(a), 0])
                b.blade("flight", at + (0, 0, .1 - k * .07), at + d * (13.4 + 2.6 * np.sin(k / 8 * np.pi)) + (0, 0, -1), 2, .34,
                        n=4, tip=.6)
            for k in range(6):
                at = wrist + (tip - wrist) * k / 5.6
                a = np.radians(-84 + k * 20)
                d = np.array([np.cos(a), np.sin(a), 0])
                b.blade("covert", at + (0, 0, .02), at + d * 4.6, 2.3, 1, n=2, tip=.75)
    b.both(wing)
    b.on("tail", (0, 16.6, -11), moves=[("y", 10, 15, .5, 0), ("x", 5, 4, .35, .2)])
    b.tube("fur", [(0, 16.2, -10.4), (0, 15, -14.4), (0, 16.6, -17.8)], [1.1, .95, .9], round=1)
    b.on("tail2", (0, 16.6, -17.8), "tail", moves=[("y", 13, 18, .5, -.18), ("x", 7, 6, .35, .05)])
    b.tube("fur", [(0, 16.2, -17.6), (0, 20, -19.6), (0, 23.6, -18.8)], [.9, .85, .85], round=1)
    for x, y, z in ((0, 30.4, -17.4), (1.5, 28.6, -19.6), (-1.5, 28.6, -19.6), (0, 27.4, -21.4), (0, 28, -16)):
        b.spike("tuft", (x * .3, 23, -18.8), (x, y, z), 2.3, n=3, bend=(x * .4, -.3, (z + 18.6) * .4), tip=.3)
    if b.stage > 1:
        b.on("head")
        crown(b, (0, 31.4, 11.2), 2.5, (6, 0, 0), "gem")
        b.mat("cape", "cloth", "c4283f", "8e1a3a", base=.62)
        b.on("body")
        for k in range(6):
            z = 1.6 - k * 2.1
            b.box("cape", (0, 20.6 - k * .16, z), (5.4, .6, 2.3), (4, 0, 0), t=k / 6)

            def half():
                b.box("cape", (3.6, 19.5 - k * .16, z), (3, .6, 2.3), (4, 0, -34), t=k / 6)
                b.box("cape", (4.9, 17 - k * .1, z), (.6, 3.6, 2.3), (0, 0, 6), t=k / 6)
                b.box("gold", (5.1, 15, z), (.7, .8, 2.3))
                if k % 2:
                    b.spike("gold", (5.1, 14.8, z), (5.2, 13, z), .8, n=2, tip=.5)
            b.both(half)
        b.box("gold", (0, 20.3, -10.4), (6, .8, .8))

        def plates():
            b.on("wing")
            with b.frame((3.2, 19.4, 2.6), (-14, 38, 0)):
                for k in range(3):
                    at = np.array([2 + k * 2.9, 3.6 + k * 3.1, .9])
                    b.box("gold", at, (2.6, 3.8, .8), (0, 0, -46))
                b.box("gem", (10, 11.6, 1.4), (1.6, 1.6, .8), (0, 0, 45), t=.4)
        b.both(plates)
    return "Hetman", "Gryf Królewski"


def stag(b):
    """A stag of the northern lights: antlers that freeze into crystal and a mane of aurora."""
    stars = [(21, -7), (23.2, -4.6), (18.4, -5), (21.4, -1.2), (23.8, -8), (18.8, -9.2), (23.2, 1.8), (19.4, 1.6), (17.2, -7.4),
             (22.4, 4.6), (19.2, 4.4), (17, 6.6)]
    dots = [(spots(stars, .62), "f4fbff")]
    b.mat("coat", "fur", "cfe0ff", "6f8fdc", "3f56ac", "2b3680", where=lambda p, t: (p[:, 1] - 14.4) / 10.5, marks=dots,
          contrast=.9, base=.58)
    b.mat("neck", "fur", "4a62ba", "33439a", "2b3680", base=.56)
    b.mat("snow", "fur", "f7fbff", "d6e6ff", base=.62)
    b.mat("leg", "fur", "4159ae", "5670c4", "dce8ff", "f7fbff", base=.58)
    b.mat("face", "fur", "3a4ca4", "5670c4", base=.57)
    b.mat("gold", "metal", "ffcf52", base=.62)
    b.mat("horn", "wood", "7a5138", "c98d45", "ffd873", base=.58)
    b.mat("nose", "skin", "1b1830")
    b.mat("ear", "fur", "f3b7d0", base=.6)
    flames(b, ice=("8fe4ff", "c9f6ff", "ffffff"), aurora=("eafff2", "6dffb4", "2fe0d0", "3f8dff", "9a4dff"),
           dusk=("e8fbff", "5fe8ff", "5a8dff", "a24dff", "ff5fc8"))
    b.tube("coat", [(0, 19.8, 8.6), (0, 20.2, 5), (0, 20.2, 0), (0, 20.4, -5), (0, 20.6, -9)],
           [(3, 3.6), (4, 4.9), (3.5, 4.1), (3.6, 4.1), (3.8, 4.3), (2.4, 2.9)], n=10, round=3, facing=UP)

    def coat():
        b.ball("coat", (3.5, 18.4, 5.6), (1.7, 3.8, 2.6), turn=(10, 0, 6))
    b.both(coat)

    def fore():
        p, k = step(b.side)
        b.on("front", (3.4, 18.6, 5.8), moves=[("x", 0, 27, 1.05, p)])
        b.tube("leg", [(3.6, 17.4, 5.8), (3.9, 10, 5)], [(1.5, 1.9), (.95, 1.1)], t=(0, .4))
        b.on("wrist", (3.9, 10, 5), "front", moves=[("k", 0, 38, 1.05, k)])
        b.tube("leg", [(3.9, 10.4, 5), (3.9, 2.6, 5.4)], [(.95, 1.1), (.75, .85), (.85, .95)], t=(.4, 1))
        hoof(3.9, 5.5)

    def hoof(x, z):
        b.box("gold", (x, 2.9, z), (2.1, .7, 2.3))
        for s in (-.52, .52):
            b.box("gold", (x + s, 1.2, z + .45), (.98, 2.4, 2.5), (-10, 0, 0), t=.9)
        for s in (-.6, .6):
            b.spike("snow", (x + s, 3.4, z - .9), (x + s * 1.4, 1.6, z - 2.2), .8, n=2)

    def hind():
        p, k = step(b.side, True)
        b.on("hind", (3.2, 20, -7.6), moves=[("x", 0, 25, 1.05, p)])
        b.ball("coat", (3.3, 19, -7.6), (2.1, 4.4, 3.4), turn=(-12, 0, 5))
        b.tube("leg", [(3.6, 17, -7.4), (4, 12, -5.4)], [(1.8, 2.6), (1.1, 1.4)], t=(0, .3))
        b.on("hock", (4, 12, -5.6), "hind", moves=[("k", 0, 32, 1.05, k)])
        b.tube("leg", [(4, 12.4, -5.4), (4, 8, -9.2)], [(1.1, 1.4), (.8, .95)], t=(.3, .5))
        b.tube("leg", [(4, 8.4, -9.2), (4, 2.6, -8.4)], [(.8, .95), (.85, .95)], t=(.5, 1))
        hoof(4, -8.3)
    b.both(fore)
    b.both(hind)
    b.on("neck", (0, 21.6, 7), moves=[("x", 2, 3, .4, .1)])
    b.tube("neck", [(0, 20.6, 6.4), (0, 25, 9), (0, 29.4, 10), (0, 32.4, 11)], [(3, 3.8), (2.4, 3), (1.9, 2.3), (1.7, 2)], n=8,
           round=3)
    rng = np.random.default_rng(5)
    for k in range(5):
        y, z = 28.6 - k * 2.3, 12.2 + .1 * k - (k > 2) * .5 * (k - 2)
        for i in range(5):
            x = (i - 2) * (.75 + .13 * k)
            long = 3.2 + k * .55 + rng.uniform(-.3, .5)
            b.spike("snow", (x, y, z - abs(x) * .75), (x * 1.35, y - long, z + .6 - abs(x) * .5), 1.5 + k * .08, 1.2, n=2, tip=.4)
    with b.frame((0, 32.8, 11.2), (10, 0, 0), 1.12):
        b.on("head", (0, 0, 0), "neck", moves=[("x", 2, 4, .4, .3), ("y", 7, 0, .17, 0)])
        b.ball("face", (0, .8, .8), (1.75, 1.8, 2.2), power=2.5)
        b.tube("face", [(0, .9, 2), (0, .1, 4.4), (0, -.5, 6.6)], [(1.4, 1.35), (1.05, 1), (.95, .85)], n=5, facing=UP, t=(1, 0))
        b.box("snow", (0, -.75, 5.6), (1.5, .8, 2.8), (14, 0, 0))
        b.box("nose", (0, -.2, 7), (1.45, .95, .7), (14, 0, 0))
        b.box("gold", (0, 2.35, 2.5), (1.3, 1.3, .6), (-24, 0, 45))
        b.box("ice", (0, 2.35, 2.75), (.75, .75, .5), (-24, 0, 45))

        def side():
            b.decal("kkkkk. kwllik klliik .kkkk.", dict(k="141632", w="ffffff", l="9ffcff", i="3cc4f0"), (1.42, 1.05, 2.55),
                    (1.7, 1.2), (0, 58, 6), glow=15)
            b.box("snow", (1.2, 1.95, 2.5), (1.1, .5, 1.5), (0, 30, -12))
            b.blade("face", (1.5, 1.9, -.2), (5.6, 3.3, -1.6), 1.9, .6, (.1, .2, 1), n=3, tip=.45)
            b.blade("ear", (1.9, 2.05, .1), (4.8, 3, -1), 1.1, .4, (.1, .2, 1), n=2, tip=.5)
            # Antlers: one long beam, four tines, every tip frozen.
            beam = [(1, 2.6, .2), (3.6, 5.8, -2.4), (7, 9.6, -2.8), (8.6, 14, -.4), (7.6, 18, 2.4)]
            b.tube("horn", beam, [.62, .56, .46, .36, .26], n=11, round=1, t=(0, 1))
            b.spike("ice", beam[-1], (6.4, 20.6, 4), .62, n=2, tip=.35)
            for at, mid, to, w in (((1.9, 3.8, -.9), (2.4, 5.2, 1.6), (2.2, 7.4, 4), .46),
                                   ((4.4, 6.8, -2.6), (5, 9, -.4), (4.6, 11.8, 1.2), .46),
                                   ((6.6, 9.2, -2.8), (9.6, 10.4, -3), (12, 13, -2), .44),
                                   ((8.2, 12.2, -1.6), (11, 14, -.4), (12.4, 17.2, 1), .4),
                                   ((8.5, 14.6, 0), (6, 16.4, -.8), (4.8, 19.4, 0), .36)):
                b.tube("horn", [at, mid, to], [w, w * .8, w * .6], n=4, round=1, t=(.45, 1))
                d = unit(np.subtract(to, mid))
                b.spike("ice", to, np.array(to) + d * 2.4, w * 1.5, n=2, tip=.3)
        b.both(side)
    b.on("mane", (0, 26, 6.6), "neck", moves=[("x", 3, 6, .6, 0), ("z", 3, 4, .45, .3)])
    for k in range(7):
        at = np.array([0, 32.6 - k * 2, 9 - k * .85])
        for i, fl in ((0, "aurora"), (1, "dusk" if k % 2 else "aurora")):
            if i == 0:
                flame(b, fl, at, at + (0, 1.6 - k * .3, -7.4 - k * .3), 1.9, 5, (0, 1, .4))
            else:
                b.both(lambda: flame(b, fl, at + (.8, -.4, .2), at + (2.4, -.6 - k * .3, -6 - k * .3), 1.5, 4, (.3, .8, 0)))
    b.on("tail", (0, 22.6, -10.2), moves=[("y", 8, 12, .5, 0), ("x", 5, 5, .4, .2)])
    b.spike("snow", (0, 22.6, -9.8), (0, 21.8, -13.4), 2.2, 2, n=2, tip=.7)
    b.on("tail2", (0, 21.8, -13), "tail", moves=[("y", 10, 15, .5, -.18), ("x", 6, 6, .4, .05)])
    for x, y, z, fl, w in ((0, 14.4, -24, "aurora", 2.4), (1.4, 17.4, -23.4, "dusk", 2.1), (-1.4, 17.4, -23.4, "dusk", 2.1),
                           (.5, 20.6, -23, "aurora", 2), (-.5, 11.8, -20.6, "dusk", 2)):
        flame(b, fl, (x * .4, 21.8, -12.8), (x, y, z), w, 6, (x * .4, 1.8, 0))
    if b.stage > 1:
        # A star between the antlers and a ribbon of light around the body.
        b.on("star", (0, 45, 9), "head", moves=[("oz", 0, 0, .1, 0), ("s", .06, .06, .5, 0)])
        for k in range(8):
            a = k * np.pi / 4
            d = np.array([np.sin(a), np.cos(a), 0])
            b.spike("ice", (0, 45, 9), d * (4.4 if k % 2 == 0 else 2.5) + (0, 45, 9), 1.5, 1.2, n=3, tip=.2, t=(.9, .1))

        def ribbon(k):
            b.box("aurora" if k % 2 else "dusk", (0, 1.4 * np.sin(k * np.pi / 4), 0), (6.4, 1.5 + .7 * np.cos(k * np.pi / 4), .3), (0, 0, 12 * np.cos(k * np.pi / 4)),
                  t=(0, 1))
        orbiting(b, "ribbon", (0, 17, -1), 14.6, 16, ribbon, .07, 7)
        b.on("neck")
        for k in range(9):
            a = 2 * np.pi * k / 9
            d = np.array([np.sin(a), 0, np.cos(a)])
            b.box("gold", np.array([0, 24.4, 8.6]) + d * (3.5, 0, 4) + (0, -d[2] * 1.5, 0), (2.5, 1.3, .6), (22, np.degrees(a), 0))
        b.box("ice", (0, 21.6, 13.3), (1.8, 1.8, .8), (16, 0, 45), t=.8)
    return "Kairon", "Jeleń Zorzy"


def dragon(b):
    """A cousin of Aurelion, the dragon above the Colosseum: a long body in waves, golden spikes, lanterns on its sides."""
    b.mat("scales", "scale", "e0323f", "d42a5c", "9c2fae", "5a34c4", base=.58)
    b.mat("dark", "scale", "a81f3a", "9c2160", "6c2594", "3d2796", base=.56)
    b.mat("belly", "plate", "fff0cb", "f6d79b", base=.6)
    b.mat("gold", "metal", "ffcb45", base=.62)
    b.mat("bronze", "metal", "c98a28", base=.58)
    b.mat("mane", "fur", "f2fff6", "8ff0d4", "2fbfb4", base=.6)
    b.mat("face", "scale", "e0323f", base=.6)
    b.mat("maw", "skin", "7a1430")
    b.mat("tongue", "skin", "ff6f7f", base=.6)
    b.mat("tooth", "flat", "fff6e0", base=.65)
    flames(b, lamp=("fff3b0", "ffc83d", "ff8a24"), fire=FIRE, pearl=("ffffff", "bff6ff", "6fd0ff"))
    turns, long = 1.18, 40.

    def path(s):
        """The body's middle line from the shoulders (0) to the tail (1)."""
        a = 2 * np.pi * (s * turns + .02)
        return np.array([4.6 * np.sin(a + .9) * (.25 + s) * 1.1 - 1, 15 + 5.2 * np.sin(a + 2.6) * (.5 + .5 * s) + 4.5 * s, 8 - long * s * (1 - .22 * s)])
    n = 9

    def ring(s, r, first=False):
        """A piece of the body with its belly, spikes and, on every other piece, a lantern on each side."""
        ds = .5 / n / 2
        for part in (0, 1):
            u = s + (part + .5) / n / 2
            p, q = path(u - ds), path(u + ds)
            d = unit(q - p)
            high = np.linalg.norm(q - p) * 1.25
            side = unit(np.cross(d, UP))
            up = np.cross(side, d)
            m = np.array([side, d, up]).T
            if np.linalg.det(m) < 0:
                m = np.array([-side, d, up]).T
            mid = (p + q) / 2
            w = r * (1 - .1 * part)
            t = (u, u + .5 / n)
            b.box("scales", mid, (2 * w, high, 1.44 * w), m, t)
            b.box("dark", mid, (1.5 * w, high * .96, 2 * w), m, t)
            b.box("scales", mid, (1.78 * w, high * .98, 1.78 * w), m, t)
            b.box("belly", mid - up * w * .82, (1.36 * w, high * 1.02, .62 * w), m, .2)
            tall = 3.4 * (.45 + .55 * w / 3.3) * (1 if part == 0 else .72)
            b.spike("gold", mid + up * w * .8, mid + up * (w * .9 + tall) + d * tall * .55, .85 * w / 3 + .3, 1.5 * w / 3 + .5, n=2,
                    tip=.45, facing=tuple(d))
            if part == 0 and round(s * n) % 2 == 0 and r > 1.3:
                for k in (1, -1):
                    c = mid + side * k * w
                    b.box("bronze", c, (.5, 2.5 * w / 3, 2.3 * w / 3), m)
                    b.box("gold", c + side * k * .12, (.5, 2 * w / 3, 1.8 * w / 3), m)
                    b.box("lamp", c + side * k * .24, (.5, 1.4 * w / 3, 1.2 * w / 3), m, t=.35)
    radius = lambda s: 3.4 * (1 - s) ** .62 + .75
    parent = None
    for i in range(n):
        s = i / n
        if i:
            b.on(f"tail{i}", tuple(path(s)), parent, moves=[("y", 5, 7, .4, -.11 * i), ("x", 4, 6, .4, .25 - .11 * i)])
            parent = f"tail{i}"
        ring(s, radius(s))
    end = path(1)
    d = unit(path(1) - path(.96))
    for k in range(9):
        a = k / 9 * 2 * np.pi
        off = np.array([np.sin(a), np.cos(a), 0])
        b.spike("mane", end - d, end + d * (6.5 + 1.5 * (k % 2)) + off * (2.4 + k % 3), 1.5, .9, n=3, bend=tuple(off * .9), tip=.25)
    b.spike("lamp", end - d * .6, end + d * 6.4, 1.8, n=4, tip=.2)

    def legs(at, name, phase):
        def leg():
            x, y, z = at
            b.on(name, (x + 2.2, y - 1.6, z), "body" if name == "front" else rear, moves=[("x", 7, 14, .5, phase + .25 * b.side), ("z", 3, 4, .4, phase)])
            b.tube("scales", [(x + 2, y - 1, z), (x + 4.4, y - 3.4, z - 1.4), (x + 4.6, y - 5.6, z + .8)], [1.5, 1.15, .95], n=4,
                   t=(phase, phase + .1))
            b.box("gold", (x + 4.6, y - 4.9, z + .2), (2.3, .8, 2.4), (-30, 0, 0))
            b.box("scales", (x + 4.6, y - 6.2, z + 1.5), (2.2, 1.3, 2.3), t=phase)
            for k in (-1, 0, 1):
                b.spike("gold", (x + 4.6 + k * .75, y - 6.2, z + 2.4), (x + 4.6 + k * 1.2, y - 7.4, z + 4.5), .65, .8, n=2, tip=.3,
                        bend=(0, .45, 0))
            b.spike("mane", (x + 4.8, y - 4, z - 1.8), (x + 5.8, y - 2.6, z - 4.6), 1.1, .7, n=2)
        b.both(leg)
    b.on("body")
    p = path(.06)
    with b.frame((p[0], 0, 0)):
        legs((0, p[1], p[2]), "front", 0)
    rear = "tail4"
    p = path(.5)
    with b.frame((p[0], 0, 0)):
        b.on(rear)
        legs((-.6, p[1] + .6, p[2]), "hind", .5)
    b.on("body")
    # A lantern hangs under the chest.
    p0 = path(0)
    neck = [p0 + (0, 0, .5), p0 + (.8, 1.8, 3.4), (0, 19.8, 12.6), (0, 23, 14.2)]
    b.on("neck", tuple(p0), moves=[("x", 3, 4, .4, .5), ("y", 4, 5, .4, .1)])
    pts = b.tube("scales", neck, [3.3, 3.1, 2.8, 2.5], n=6, round=3, facing=UP, t=(0, 0))
    b.tube("belly", [p + (0, -.9, 1.9) for p in np.asarray(neck, float)], [(2.1, 1.3), (2, 1.3), (1.9, 1.2), (1.6, 1.1)], n=6, round=1)
    for k in range(5):
        p = pts[0] + (pts[-1] - pts[0]) * (k + .5) / 5
        b.spike("gold", p + (0, 1.6, -1.9), p + (0, 5, -4), 1, 1.8, n=2, tip=.4)
    with b.frame((0, 23.4, 14.6), (8, 0, 0), .46):
        b.on("head", (0, 0, 0), "neck", moves=[("x", 3, 4, .4, .7), ("y", 5, 3, .25, 0)])
        b.box("face", (0, 1.8, 3), (17, 10.4, 12))
        b.box("face", (0, 2, 3), (14, 12.4, 14))
        b.box("face", (0, 7.6, 3), (11, 2.4, 10))
        b.tube("face", [(0, .6, 8), (0, .2, 16), (0, -.4, 24)], [(6.4, 4), (5.6, 3.5), (4.8, 2.9)], n=5, facing=UP)
        b.box("gold", (0, 2.9, 23.4), (5.8, 2.6, 2.8), (-10, 0, 0))
        b.box("bronze", (0, 4.4, 14), (3.4, 2, 9), (6, 0, 0))
        b.box("maw", (0, -3.3, 15), (9.6, 1.4, 15))

        def side():
            b.box("gold", (7.2, 7.5, 8.6), (4.8, 2.6, 9.4), (14, 16, -16))
            b.decal("kkkkkkkk kmllwwlk kmlkkllk .kmllkk. ..kkk...", dict(k="1c0a18", w="ffffff", l="7dfff0", m="17b8b0"), (7.4, 3.9, 11.4),
                    (6.6, 4.4), (0, 52, 10), glow=15)
            b.box("maw", (2.5, 1.2, 25.4), (1.5, 1.2, .8))
            for k, z in enumerate((11, 14, 17, 20)):
                b.spike("tooth", (4.6 - k * .2, -2.8, z), (4.7 - k * .2, -5.4 - (k == 3) * 1.6, z + .3), 1.3, n=2, tip=.4)
            b.spike("tooth", (2.2, -2.8, 23.4), (2.3, -5.2, 23.8), 1.2, n=2, tip=.4)
            for k in range(3):
                b.spike("gold", (8.4, 2 - k * 3, 1.5 - k), (13.4 - k, 4.4 - k * 5.4, -7 - k), 3, 1.6, n=3, tip=.35)
            # Antlers and the long whisker.
            beam = [(3.8, 7.6, 1), (5.4, 13, -3), (8, 17.4, -8), (8.6, 21.6, -14)]
            b.tube("gold", beam, [1.5, 1.25, 1, .7], n=8, round=1)
            for at, to in (((5.2, 12.4, -2.6), (6, 18.6, 1.4)), ((7.6, 16.6, -7), (11.6, 21.4, -5.6)), ((8.4, 19.8, -11.4), (7, 25.6, -10.6))):
                b.spike("gold", at, to, 1.7, n=3, tip=.35, bend=(.5, 0, 0))
            b.tube("gold", [(5, -.6, 22), (10, .6, 25), (13.6, -4, 21), (14, -11, 14), (16.6, -14, 8)], [.8, .7, .6, .5, .34], n=12, round=1)
            for k in range(6):
                a = k / 5
                b.spike("mane", (8.4, 7.4 - a * 13, -1.6), (15.6 - 3 * a, 13 - a * 22, -15 + abs(a - .5) * 6), 3.4, 2, n=4, tip=.25,
                        bend=(1.4, .6, 0))
        b.both(side)
        for k in range(4):
            b.spike("mane", (0, 8 - k * .6, 1 - k * 2.4), (0, 13.4 - k * 2, -9 - k * 3.4), 4, 2.6, n=4, tip=.25, bend=(0, 1.8, 0))
        b.on("jaw", (0, -3, 3), "head", moves=[("x", 4, 5, .3, .1, 13)])
        b.tube("face", [(0, -5.2, 3), (0, -5.4, 13), (0, -5.2, 22)], [(5.2, 2), (4.6, 1.7), (3.8, 1.4)], n=4, facing=UP)
        b.box("belly", (0, -7, 11), (7.4, 1.4, 15))
        b.box("tongue", (0, -3.3, 14), (3.4, .8, 14), (-2, 0, 0))
        b.both(lambda: (b.spike("tooth", (3, -3.8, 21), (3.1, -.8, 21.4), 1.3, n=2, tip=.4),
                        b.spike("tooth", (3.7, -3.8, 15), (3.8, -1.8, 15), 1.1, n=1)))
        for k in range(5):
            x = (k - 2) * 1.7
            b.spike("mane", (x, -7, 18 - abs(k - 2) * 1.4), (x * 1.5, -16.6 + abs(k - 2) * 2.2, 13), 1.9, 1.3, n=3, tip=.3,
                    bend=(0, 0, 1.4))
        if b.stage > 1:
            b.on("head")
            crown(b, (0, 9, 2.4), 5.6, (-6, 0, 0), "lamp")
    if b.stage > 1:
        # The burning pearl every dragon chases, and lanterns let free into the sky.
        b.on("pearl", (0, 14.6, 24), moves=[("dy", 1, 1.4, .3, 0), ("oz", 0, 0, .1, 0)])
        b.ball("pearl", (0, 14.6, 24), (2.4, 2.4, 2.4), n=5, power=2.3)
        for k in range(6):
            a = k * np.pi / 3
            d, e = np.array([np.sin(a), np.cos(a), 0]), np.array([np.cos(a), -np.sin(a), 0])
            flame(b, "fire", d * 2.2 + (0, 14.6, 24), d * 4.2 + e * 2.8 + (0, 14.6, 23), 1.6, 3, tuple(d * .7))

        def lantern(k):
            y = (k % 3 - 1) * 3.4
            b.box("lamp", (0, y, 0), (2.4, 3, 2.4), t=(0, .8))
            b.box("lamp", (0, y, 0), (2.8, 2, 2.8), t=(.1, .6))
            for h in (-1.7, 1.7):
                b.box("gold", (0, y + h, 0), (1.8, .6, 1.8))
            b.spike("scales", (0, y - 2, 0), (0, y - 4.2, 0), .8, n=2)
        orbiting(b, "lanterns", (0, 17, -6), 19, 6, lantern, .06, 0)
    return "Karmelo", "Smok Lampionów"


def whale(b):
    """A sky whale with an island on its back: a windmill, a cherry tree and a waterfall."""
    speck = lambda p: (noise(*np.floor(p.T * 1.1), seed=2) > .93).astype(float) * (p[:, 1] > 6)
    b.mat("back", "skin", "3f7fe0", "2c57b8", "223f8f", where=lambda p, t: (p[:, 1] - 5) / 9, marks=[(speck, "8fd8ff")], base=.58)
    groove = lambda p: ((np.abs(p[:, 0]) * .62 + .5) % 1 < .2).astype(float)
    b.mat("belly", "skin", "fff3d8", "e8f2ff", where=lambda p, t: (p[:, 1] - 2) / 6, marks=[(groove, "b9a488")], base=.62)
    b.mat("fin", "skin", "2c57b8", "3f7fe0", "6fd6ff", "ff9ad0", base=.58)
    b.mat("dark", "skin", "16224f")
    b.mat("rock", "stone", "9aa0b5", base=.58)
    b.mat("soil", "stone", "8d5f3e")
    b.mat("grass", "leaf", "63c04a", base=.58)
    b.mat("light", "leaf", "93df5c", base=.6)
    b.mat("bark", "wood", "6f4733")
    b.mat("bloom", "leaf", "ff9cc8", "ffc4e0", base=.62)
    b.mat("wall", "cloth", "fff0d2", base=.62)
    b.mat("roof", "scale", "e2483d", "b72d3a", base=.6)
    b.mat("beam", "wood", "8a5a36")
    b.mat("sail", "cloth", "fffaf0", base=.66)
    b.mat("stripe", "cloth", "ff6a5a", base=.62)
    flames(b, water=("eafcff", "9fe8ff", "4fb8f5"), lamp=("fff3b0", "ffd24a"))
    b.tube("back", [(0, 8, 15), (0, 8.4, 10), (0, 8.8, 3), (0, 9, -4), (0, 10, -9)],
           [(3.4, 3), (6.2, 5.2), (7.4, 6), (7.2, 5.8), (5.6, 4.8), (4, 3.6)], n=13, round=3, facing=UP)
    b.tube("belly", [(0, 5.4, 14.8), (0, 4.4, 9), (0, 4.2, 2), (0, 5.4, -5), (0, 7.2, -9)],
           [(3.6, 1.8), (6, 2.6), (6.6, 2.7), (5, 2.3), (2.6, 1.6)], n=12, round=2, facing=UP)

    def face():
        b.tube("dark", [(0, 6.4, 16.1), (3.8, 6.3, 14.4), (6.3, 6.6, 11), (7.2, 8, 7.4)], [.34, .34, .3, .24], n=9, round=1)
        b.box("dark", (7.05, 10.3, 7.6), (.9, .7, 3.4), (0, 4, 0))
        b.decal(".kkkk. kiwwik kwbbik kibbik kiiiik .kkkk.", dict(k="101a3d", w="ffffff", b="0d1226", i="57c8ff"), (7.35, 8.9, 7.6),
                (2.6, 2.6), (0, 84, 0), glow=13)
        b.box("bloom", (6.9, 7, 6), (.6, .8, 1.8), t=.1)
        for z, y in ((3, 9.6), (.4, 10.4), (-2.4, 9.8)):
            b.box("lamp", (7.45 - abs(z) * .05, y, z), (.5, .9, .9), (45, 0, 0), t=.3)

        def tip():
            b.tube("fin", [(12, 3, -1.2), (15.6, 1.8, -5.4), (17.6, 2.2, -9)], [(1.9, .42), (1.5, .36), (.7, .3)], n=5, round=1,
                   facing=UP, t=(.5, 1))
        b.on("fin", (6.4, 5.4, 4.4), moves=[("z", 9, 15, .42, 0), ("x", 4, 5, .42, .2)])
        b.tube("fin", [(5.6, 5.4, 4.4), (9.2, 4, 2), (12.4, 3, -1.6)], [(2.5, .75), (2.4, .6), (2, .46)], n=5, round=1, facing=UP,
               t=(0, .5))
        b.on("fin2", (12.2, 3, -1.4), "fin", moves=[("z", 10, 16, .42, -.16)])
        tip()
    b.both(face)
    b.on("tail", (0, 9.8, -7.6), moves=[("x", 5, 9, .42, .1)])
    b.tube("back", [(0, 9.8, -7), (0, 11, -12), (0, 12.6, -15)], [(4.2, 3.7), (3, 2.7), (2.2, 2)], n=6, round=3, facing=UP)
    b.on("tail2", (0, 12.4, -14.6), "tail", moves=[("x", 7, 12, .42, -.06)])
    b.tube("back", [(0, 12.2, -14), (0, 14.4, -17.6), (0, 16.4, -19.6)], [(2.2, 2), (1.5, 1.4), (1.2, .9)], n=4, round=2, facing=UP)
    b.on("fluke", (0, 16.2, -19.2), "tail2", moves=[("x", 9, 14, .42, -.22)])
    b.both(lambda: b.tube("fin", [(.2, 16.4, -19.4), (3.6, 17.4, -21), (6.8, 18.8, -23.4), (8.2, 19.8, -26.4)],
                          [(1.7, .6), (2.3, .5), (1.6, .4), (.5, .3)], n=7, round=1, facing=UP))
    b.on("body")
    # The island.
    b.ball("rock", (0, 14.6, 0), (6.4, 1.9, 7.6), n=3)
    b.ball("soil", (0, 16, 0), (7, 1.2, 8.2), n=2, power=4)
    b.ball("grass", (0, 17, 0), (7.4, .9, 8.6), n=2, power=5)
    b.ball("light", (.6, 17.8, .4), (5.2, .6, 6.4), n=1, power=4)
    rng = np.random.default_rng(4)
    for k in range(16):
        a = k / 16 * 2 * np.pi
        at = np.array([6.9 * np.sin(a), 16.9, 8 * np.cos(a)])
        if abs(a - np.pi / 2) > .35:
            b.spike("grass", at, at + (.6 * np.sin(a), -2.2 - rng.uniform(0, 1.6), .6 * np.cos(a)), 1.7, 1, n=2, tip=.4,
                    facing=(np.sin(a), 0, np.cos(a)))
    for x, y, h, w in ((7.2, 16.4, 2.4, 3.2), (8, 14, 3, 2.9), (8.3, 11, 3.4, 2.5)):
        b.box("water", (x, y, .2), (.9, h, w), (0, 0, 8), t=(0, 1))
    b.box("water", (5.4, 17.9, .2), (4.6, .4, 3), t=.2)
    for k in range(4):
        b.box("water", (8.5 + (k % 2) * .5, 9.3 - k * .2, -1 + k * .8), (.9, .9, .9), (20, 30, 45), t=.0)
    # The windmill with turning sails.
    with b.frame((.4, 17.6, 3.6)):
        for k in range(4):
            w = 5 - k * .62
            b.box("wall", (0, 1 + k * 1.9, 0), (w, 2, .72 * w))
            b.box("wall", (0, 1 + k * 1.9, 0), (.72 * w, 1.98, w))
        b.box("beam", (0, 7.7, 0), (3.9, .5, 3.9))
        for k in range(3):
            b.box("roof", (0, 8.6 + k * 1.05, 0), (4.4 - k * 1.35, 1.2, 4.4 - k * 1.35))
        b.box("lamp", (0, 11.9, 0), (.8, .8, .8), (0, 45, 0))
        b.box("beam", (0, 1.5, 2.6), (1.7, 2.8, .4))
        b.box("lamp", (0, 4.6, 2.15), (1.1, 1.2, .4), t=.5)
        b.both(lambda: b.box("lamp", (2.15, 3, 0), (.4, 1.2, 1.1), t=.5))
        b.on("sails", (0, 7, 2.6), moves=[("oz", 0, 0, .16, 0)])
        b.box("beam", (0, 7, 2.5), (.9, .9, 1.6))
        for k in range(4):
            with b.frame((0, 7, 3.1), (0, 0, 45 + 90 * k)):
                b.box("beam", (0, 3.4, 0), (.45, 6.8, .4))
                b.box("sail", (.95, 4.2, -.08), (1.7, 4.8, .22))
                b.box("stripe", (.95, 6.1, -.05), (1.74, .9, .26))
    b.on("tree", (-1.6, 17.6, -3.8), moves=[("z", 2, 3.5, .3, 0), ("x", 1.5, 3, .3, .25)])
    b.tube("bark", [(-1.4, 17.4, -3.8), (-2.4, 20.6, -4), (-1.4, 23.6, -4.2)], [1, .75, .6], n=4, round=1)
    b.spike("bark", (-2.2, 20.8, -4), (-4.6, 23.4, -2.8), .8, n=2)
    b.spike("bark", (-1.8, 21.6, -4.1), (.8, 23.6, -5.4), .7, n=2)
    for x, y, z, r in ((-1.4, 25.6, -4.2, 3.4), (-4.6, 24.4, -2.8, 2.4), (1.4, 24.2, -5.6, 2.3), (-2.2, 24, -6.6, 2.1),
                       (-1, 27.8, -4, 2.1)):
        b.ball("bloom", (x, y, z), (r, r * .72, r), n=3, power=2.4)
    b.on("spout", (0, 13.6, 10), moves=[("s", .22, .3, .5, 0)])
    b.spike("water", (0, 13.2, 10), (0, 17.6, 10), 1.2, n=2, tip=.8, t=(1, .3))
    for a in range(5):
        d = np.array([np.sin(a * 1.257), 0, np.cos(a * 1.257)])
        b.spike("water", (0, 17.4, 10), d * 2.6 + (0, 16.6, 10), .8, n=3, bend=(0, 1.2, 0), t=(.4, 0), tip=.6)
    if b.stage > 1:
        # A rainbow over the island and clouds that swim along.
        b.on("body")
        flames(b, red=("ff6a6a",) * 2, orange=("ffb04a",) * 2, yellow=("ffe86a",) * 2, green=("6fe07a",) * 2, azure=("5fc0ff",) * 2,
               violet=("b98aff",) * 2)
        for i, c in enumerate(("red", "orange", "yellow", "green", "azure", "violet")):
            r = 15.4 - i * .85
            for k in range(14):
                a = np.radians(-78 + 156 * (k + .5) / 14)
                b.box(c, (r * np.sin(a), 16 + r * np.cos(a), -1.6), (.9, r * np.radians(156 / 14) * 1.06, .7), (0, 0, 90 - np.degrees(a)))
        b.mat("cloud", "cloth", "ffffff", base=.78, contrast=.5)

        def cloud(k):
            for x, y, r in ((0, 0, 2.4), (2.6, -.4, 1.7), (-2.6, -.4, 1.8), (.8, 1.3, 1.6)):
                b.ball("cloud", (x, y + (k % 2) * 3, 0), (r, r * .62, r * .9), n=2, power=3)
        orbiting(b, "clouds", (0, 6, 0), 17.5, 4, cloud, .05, 4)
        b.on("body")
        b.mat("gold", "metal", "ffcb45", base=.64)
        crown(b, (0, 13.4, 13), 2.6, (18, 0, 0), "lamp")
    return "Walgar", "Wędrowna Wyspa"


def oval(x, y, rx, ry, front=-99):
    """A mask: an oval seen from the front (and its mirror image), only where z is above ``front``."""
    return lambda p: ((((np.abs(p[:, 0]) - x) / rx) ** 2 + ((p[:, 1] - y) / ry) ** 2 < 1) & (p[:, 2] > front)).astype(float)


def cap(b, mat, tip, r, high, steps=3, spin=0, thick=1.6, t=(1, .55), top=.4, seed=0):
    """A round roof around ``tip``, steps of eight flat sides that get wider. The game gives a side that leans less than
    halfway full light, and snow needs that to look white: keep ``high`` under ``r``."""
    rng = np.random.default_rng(seed)
    with b.frame(tip):
        for k in range(8):
            with b.frame((0, 0, 0), (0, spin + 45 * k, 0)):
                down, out = np.array([0, -high, r]) / steps, unit((0, r, high))
                for i in range(steps):
                    b.box(mat, down * (i + .5) - out * (thick / 2 + rng.uniform(-.2, .2)),
                          (.83 * r * (i + 1) / steps + top, np.linalg.norm(down) * 1.12, thick), along(-down, (0, 0, 1), rng.uniform(-3, 3)),
                          t=t[0] + (t[1] - t[0]) * i / steps)


def summit(b, tip, foot, r, steps=3, seed=0, snow=.86):
    """A mountain top: a rock that gets wider towards ``foot`` under a roof of snow that hangs down in tongues."""
    rng = np.random.default_rng(seed)
    tip, foot = np.asarray(tip, float), np.asarray(foot, float)
    high = snow * r
    line = tip + (foot - tip) * high / (tip - foot)[1]
    cap(b, "snow", tip, r, high, steps, 17 * seed, 1.7, seed=seed)
    n = max(3, int((line - foot)[1] / 3.4))
    for i in range(n):
        w = r * (.74 + .5 * (i + .5) / n)
        for k, (fx, fz) in enumerate(((2, 1.1), (1.6, 1.6), (1.1, 2))):
            b.box("rock", line + (foot - line) * (i + .4) / n, (w * fx, (line - foot)[1] / n * 1.3 - .05 * k, w * fz),
                  (0, rng.uniform(-22, 22), 0))
    for k in range(7):
        a = np.radians(51.4 * k + 20)
        d, long = np.array([np.sin(a), 0, np.cos(a)]), high * rng.uniform(.4, .9)
        b.spike("snow", line + d * r * .8 + (0, .6, 0), line + d * r * .92 - (0, long, 0), r * rng.uniform(.3, .55), 1.5, n=1,
                facing=tuple(d), t=(.6, .1))


def heap(b, mat, at, r, hang, n=8, seed=0, turn=(0, 0, 0), ice=0, steps=1):
    """A cushion of snow or grass that hangs over the edge of what it lies on; every ``ice``-th tongue ends in ice."""
    rng = np.random.default_rng(seed)
    r = np.asarray(r, float)
    with b.frame(at, turn):
        cap(b, mat, (0, r[1], 0), r[0] * 1.06, r[1] * 1.3, steps, seed=seed, top=.8, thick=1.1)
        b.ball(mat, (0, -.2, 0), r * (.86, .8, .86), n=1, t=(.8, .8))
        for k in range(n):
            a = (k + rng.uniform(-.2, .2)) / n * 2 * np.pi
            d, long = np.array([np.sin(a), 0, np.cos(a)]), hang * rng.uniform(.5, 1.1)
            at, end = d * r * .93, d * r * 1.02 - (0, r[1] + long, 0)
            b.spike(mat, at, end, 2 * np.pi * r[0] / n * rng.uniform(.55, .85), 1.3, n=1, facing=tuple(d), t=(.6, 0))
            if ice and k % ice == 0:
                b.spike("ice", end + (0, .6, 0), end - (0, 2.4, 0), 1, n=2, tip=.3)


def pine(b, at, size=1.0, turn=(0, 0, 0), tiers=4):
    with b.frame(at, turn, size):
        b.box("bark", (0, .6, 0), (.9, 2, .9))
        for k in range(tiers):
            w = 4.4 - k
            for spin in (0, 45):
                b.box("pine", (0, 1.9 + k * 1.5, 0), (w, 1.7, w * .86), (0, spin + 20 * k, 0), t=k / tiers)
        b.box("snow", (0, 2.4 + tiers * 1.5, 0), (1, 1.1, 1), (0, 30, 0), t=1)


def disc(b, mat, at, r, thick, sides=6, t=.5):
    """A round plate that looks towards +z."""
    for k in range(sides):
        b.box(mat, at, (2 * r, 2 * r * np.tan(np.pi / 2 / sides) * 1.02, thick), (0, 0, 180 * k / sides), t=t)


def golem(b):
    """A fat old mountain: granite under snow, a big white moustache and a lake with fish in its round belly."""
    lake, wide = np.array([0, 11.9]), 6.3
    height = lambda p, t: 1 - (p[:, 1] - 3) / 30
    shore = lambda p: np.hypot(p[:, 0] - lake[0], p[:, 1] - lake[1]) / wide
    swirl = lambda p: ((np.sin(np.arctan2(p[:, 1] - lake[1], p[:, 0]) * 3 + shore(p) * 7) > .72) * (shore(p) > .2)).astype(float)
    vein = (cracks(5.5, .05, 21), "3f4a78")
    b.mat("rock", "stone", "a8b6dc", "7d8cbe", "5b699c", "444e80", where=height, base=.56, contrast=.42, marks=[vein])
    b.mat("face", "stone", "bccaec", "93a4d4", where=lambda p, t: 1 - (p[:, 1] - 21) / 12, base=.56, contrast=.4)
    b.mat("belly", "stone", "b4c2e8", "8b9bcd", "6979ad", where=lambda p, t: 1 - (p[:, 1] - 4) / 18, base=.56, contrast=.4, marks=[vein])
    b.mat("stone", "stone", "ece8e6", "b9b7c8", base=.52, contrast=.8)
    b.mat("dark", "stone", "3e4876", "2d355c", base=.5)
    b.mat("moss", "leaf", "4c9f45", "7ed04c", base=.56)
    b.mat("snow", "skin", "bcdaff", "f4faff", "ffffff", base=.52, contrast=.4)
    b.mat("ice", "metal", "e4faff", "9fe6ff", "5cc4fa", base=.6, glow=8)
    b.mat("water", "flame", "1b62dc", "1f93ee", "2fd2ec", "8ff7ee", glow=14, where=lambda p, t: shore(p) ** 1.3,
          marks=[(swirl, "9af6f4")])
    b.mat("brook", "flame", "f2ffff", "8feaf6", "46b8f4", "8feaf6", glow=11)
    b.mat("koi", "scale", "ff8420", base=.6, glow=12)
    b.mat("pearl", "scale", "fff6ea", base=.6, glow=12, marks=[(cracks(1.7, .34, 4), "ff7a2a")])
    b.mat("fin", "vane", "ffd29a", "ff9a4a", base=.6, glow=12)
    b.mat("pine", "leaf", "23805a", "45b377", base=.56)
    b.mat("bark", "wood", "6b4a3a")
    b.mat("petal", "leaf", "9a5cf2", "d3a8ff", base=.6)
    b.mat("pollen", "flat", "ffc93c", base=.66)
    b.mat("reed", "leaf", "3fa85c", "9fe06a", base=.6)
    b.mat("ink", "flat", "1c2340", base=.4)
    b.mat("maw", "skin", "27304f")

    def crocus(at, turn=(0, 0, 0), size=1.0):
        with b.frame(at, turn, size):
            b.box("reed", (0, .7, 0), (.5, 1.8, .5), t=.2)
            b.box("pollen", (0, 2.4, 0), (.6, 2, .6))
            for k in range(4):
                with b.frame((0, 1.5, 0), (0, 90 * k, 0)):
                    b.box("petal", (0, 1.1, .75), (1.3, 2.4, .5), (14, 0, 0), t=(0, 1))

    # Hips and short legs.
    b.ball("dark", (0, 6.6, -.4), (8, 3.6, 7), n=3, power=2.8)

    def legs():
        p = .25 * b.side
        b.on("hind", (5.6, 7.6, 0), moves=[("x", 0, 24, .85, p), ("z", 0, 3, .85, p)])
        b.ball("rock", (6.2, 4.6, .4), (4.2, 4, 4.4), n=4, power=2.8)
        b.box("rock", (6.6, 1.7, 2), (7.6, 3.4, 7.6), (0, 10, 0))
        for k in (-1, 0, 1):
            b.box("stone", (7.3 + k * 2.5, 1.5, 5.9 - abs(k) * .5), (2.2, 2.8, 2.2), (4, 10 + k * 10, 0))
    b.both(legs)

    # The trunk rolls from side to side on the legs.
    b.on("trunk", (0, 7, 0), moves=[("z", 0, 3.4, .85, .25), ("x", .7, 0, .22, 0)])
    b.ball("rock", (0, 14, -.6), (14.6, 11.4, 11.8), n=9, power=2.2, round=3)
    b.ball("rock", (0, 22, -3), (11.6, 5.4, 8), n=4, power=2.5, round=3)
    b.on("belly", (0, lake[1], 2), "trunk", moves=[("s", .014, .024, .3, 0)])
    b.ball("belly", (0, 12.2, 3), (13, 10.2, 11), n=8, power=2.2, round=3)
    rng = np.random.default_rng(12)
    for k in range(14):
        a = (k + .5) / 14 * 2 * np.pi
        d = np.array([np.sin(a), np.cos(a)])
        r = wide + 1.2
        w, h, deep = rng.uniform(3.2, 3.8), rng.uniform(2.6, 3.2), rng.uniform(4.4, 5.4)
        at = (d[0] * r, lake[1] + d[1] * r, 13 - .8 * abs(d[0]))
        b.box("stone", at, (w, h, deep), (rng.uniform(-6, 6), rng.uniform(-6, 6) + 14 * d[0], -np.degrees(a) + rng.uniform(-7, 7)))
        if d[1] > .1:
            b.box("snow", (at[0] * 1.04, at[1] + h * .45, at[2] + .2), (w * 1.02, 1.5, deep * .94), (0, 14 * d[0], -np.degrees(a) * .8), t=.8)
            if abs(d[0]) > .3:
                b.spike("ice", (at[0] * .86, at[1] - 1, at[2] + 1.6), (at[0] * .86, at[1] - 3.6 - rng.uniform(0, 1.4), at[2] + 1.8), 1, n=2, tip=.3)

    def shoreline():
        for i in range(4):
            b.blade("reed", (3.4 + i * 1.2, 5.7 + i * .9, 14.8 - i * .2), (4.2 + i * 1.7, 9.4 + (i % 2) * 1.5 + i * .7, 16.4), .9, .5, n=2, tip=.6)
        crocus((7.8, 6.4, 14.6), (18, 0, -24), .9)
    b.both(shoreline)
    b.on("pool", (0, lake[1], 9), "belly", moves=[("oz", 0, 0, .035, 0)])
    disc(b, "water", (0, lake[1], 13.6), wide + .3, 2)
    b.on("fish", (0, lake[1], 12), "belly", moves=[("oz", 0, 0, -.07, 0)])
    for k in range(3):
        with b.frame((0, lake[1], 15.1), (0, 0, 120 * k), .86):
            skin = ("koi", "pearl", "koi")[k]
            b.spike(skin, (-1.7, 4.2, 0), (2.2, 3.9, 0), 2, 1.3, n=3, bend=(0, .5, 0), tip=.62)
            b.blade("fin", (-1.6, 4.2, 0), (-3.7, 3.2, 0), 2.1, .5, n=1)
            b.blade("fin", (-1.6, 4.2, .1), (-3.4, 5.1, .1), 1.4, .4, n=1)
            b.blade("fin", (.4, 4.8, .1), (-.6, 6.2, .1), 1.2, .4, n=1)
            b.blade("fin", (.4, 3.6, .1), (-.6, 2.4, .1), 1.2, .4, n=1)
            b.box("ink", (1.6, 4.5, .7), (.5, .5, .3))
            b.box("ink", (1.5, 3.6, .7), (.5, .5, .3))

    # Shoulders under snow, arms that hang to the ground.
    def arms():
        p = .25 * b.side + .5
        b.on("arm", (12, 21.6, -1.2), "trunk", moves=[("x", 0, 18, .85, p), ("x", 2, 0, .3, 0), ("z", 1.4, 2, .3, .2 * b.side)])
        b.ball("rock", (14.8, 21, -1.2), (5, 4.8, 5.2), n=5, power=2.4)
        heap(b, "snow", (15.1, 25.2, -1.2), (5.3, 2.3, 5.3), 2.6, 8, 2, (0, 0, -8), 3)
        b.tube("dark", [(15.4, 18.6, -.8), (17.6, 13.4, .4)], [3, 2.7], n=3)
        b.on("arm2", (17.6, 13.8, .2), "arm", moves=[("k", 0, 14, .85, p - .2, 4)])
        b.ball("rock", (18.6, 9.2, 1.2), (4.6, 5.2, 4.8), n=5, power=2.4)
        heap(b, "moss", (18.4, 13.9, 1), (4.9, 1.9, 4.9), 2.2, 8, 4, (-4, 0, -4))
        b.ball("stone", (19, 3.9, 2.4), (4, 3.4, 3.9), n=4, power=2.8)
        for k in (-1, 0, 1):
            b.box("stone", (19.2 + k * 2.6, 3.7, 6.2 - abs(k) * .4), (2.3, 3.6, 2.2), (-6, k * 8, 0))
            b.box("stone", (19.1 + k * 2.5, 1.5, 4.8), (2.2, 2, 3.4), (0, k * 8, 0))
        b.box("stone", (15.1, 4, 4.2), (2.3, 2.7, 4.2), (0, -28, 0))
    b.both(arms)

    # The mountains on the back, with a brook running down.
    b.on("trunk")
    summit(b, (0, 43.4, -5.4), (0, 23, -4.6), 8.2, 3, 1)
    summit(b, (10.8, 35.2, -6.6), (8, 21, -5), 5.4, 2, 2)
    summit(b, (-10.4, 37, -6.4), (-7.6, 21, -5), 6, 2, 3)
    b.tube("brook", [(-3.4, 31, -9.8), (-3, 27.4, -12), (-1, 21.6, -13.4), (.6, 15, -13.8), (-.4, 9, -12.8), (-.8, 5.4, -10.8)],
           [(1, .5), (1.3, .6), (1.3, .6), (1.7, .6), (2.3, .7)], n=10, round=1)
    for x, y, z in ((-2.6, 4.2, -11.6), (.2, 3.6, -12), (1.8, 4.4, -11.2)):
        b.box("brook", (x, y, z), (1.9, 1.7, 1.7), (20 * x, 30, 45), t=0)
    heap(b, "moss", (7.4, 18.6, -10.4), (4.6, 1.5, 3.6), 2.4, 7, 7, (-8, 0, -6))
    heap(b, "moss", (-8.2, 13.4, -10.6), (4.4, 1.5, 3.4), 2.2, 7, 8, (-6, 0, 8))
    pine(b, (6.4, 19.8, -12), 1.2, (-10, 0, 0))
    pine(b, (10.4, 19.2, -10), .85, (-4, 30, -10), 3)
    pine(b, (-9, 14.4, -11.4), 1.1, (-8, 10, 4))
    pine(b, (15.2, 24.4, -7), 1.15, (-4, 20, -8))
    pine(b, (-14.6, 24.4, -7.4), 1, (-4, 50, 8))
    for x, y, z, s in ((3.8, 10, -13, 3.4), (-5, 20.4, -11.6, 3.2), (10.4, 8.4, -9.6, 4), (-3.6, 7, -12.2, 2.8)):
        b.box("stone", (x, y, z), (s, s * .8, s * .8), (11 * x, 17 * y, 9 * x))
    crocus((4, 19.4, -13.8), (-24, 0, 0), .9)
    crocus((-5.8, 14, -13), (-24, 0, 0), .9)

    # The head sits low between the shoulders.
    up = (0, 1.25, 1)
    with b.frame((0, 26.2, 9), (2, 0, 0)):
        b.on("head", (0, -2, -4), "trunk", moves=[("x", 1.6, 3, .3, .1), ("y", 4, 0, .11, 0), ("z", 1, 3, .42, .1)])
        b.ball("face", (0, 1.6, 0), (8.2, 6.2, 6.6), n=6, power=3, round=3)
        b.box("face", (0, 4.4, 5.4), (13, 2.2, 3), (14, 0, 0))
        b.ball("stone", (0, 0, 7), (2, 1.7, 1.7), n=3, power=2.6)
        cap(b, "snow", (0, 13, -.8), 8.6, 6.2, 3, 0, 2, (1, .5), 1, 9)

        def face():
            b.decal(".kkkkkk. kbbbbbbk kbwwppbk kbwwppbk kbbpppbk kllbbllk .kkkkkk.",
                    dict(k="141a35", b="2fc4ee", l="8ff7ee", p="10254a", w="ffffff"), (4, 1.6, 6.7), (4.4, 3.8), (0, 12, 0), glow=15)
            b.spike("snow", (1, 4.7, 7.4), (8.6, 4.5, 4.6), 2.5, 2.5, n=4, bend=(0, 1.1, .9), tip=.7, facing=up, t=(1, .7))
            b.spike("snow", (7.6, 4.9, 5.4), (10.6, 5.8, 4), 1.7, 1.7, n=2, tip=.4, facing=up, t=(1, .7))
            b.spike("snow", (.6, -1.6, 8.1), (8.4, -3.6, 4.6), 2.8, 2.8, n=4, bend=(0, .9, 1.2), tip=.35, facing=up, t=(1, .6))
        b.both(face)
        b.on("jaw", (0, -2.6, 0), "head", moves=[("x", 2, 2, .3, .1, 2)])
        b.box("maw", (0, -3, 4), (9, 1, 5))
        b.ball("face", (0, -4.6, 1.8), (7, 2, 5.8), n=2, power=3, round=3)
        for k in range(-3, 4):
            long = 5 - abs(k) * .7 - (k % 2) * 1.2
            b.spike("ice", (k * 1.9, -5.8, 7.2 - abs(k) * .4), (k * 2, -6.4 - long, 8.8 - abs(k) * .4), 1.4, n=3, tip=.2)
    if b.stage > 1:
        # The highest form: crystals of ice grow out of him, the shore turns to gold and big snowflakes circle around.
        b.mat("gold", "metal", "ffcb45", base=.64)
        flames(b, gem=("dffcff", "4fdcf5", "2a8cf0"))
        crystal = lambda at, to, w: b.spike("ice", at, to, w, n=2, tip=.52)
        b.on("head")
        crown(b, (0, 35.8, 8.4), 4.7, (3, 0, 0), "gem", 9)
        b.on("trunk")
        crystal((3.6, 34, -6), (7.6, 44, -7.6), 3)
        crystal((-3.8, 34, -6), (-7.4, 45.4, -7), 3.2)
        crystal((0, 36, -8.4), (.6, 45, -13), 2.9)
        crystal((3.4, 24.6, -11.4), (5, 30.4, -17), 2.7)
        crystal((-7.4, 22, -11.6), (-11, 28, -16.6), 2.7)

        def crystals():
            b.on("arm")
            crystal((17.2, 24.6, -1.2), (22, 32.4, -2.2), 2.8)
            crystal((15.2, 25.6, 1.2), (17.2, 32.2, 3.2), 2.3)
            crystal((15.8, 25.2, -4.2), (18.8, 31.4, -7.4), 2.5)
            b.on("arm2")
            crystal((21.2, 10.6, .2), (27, 14.4, -1.4), 2.6)
            crystal((21.8, 7, 1.8), (27, 8, 1.6), 2.2)
        b.both(crystals)
        b.on("belly")
        for k in range(7):
            a = (2 * k + 1) / 14 * 2 * np.pi
            at = np.array([np.sin(a) * (wide + 1.5), lake[1] + np.cos(a) * (wide + 1.5), 15.8 - .8 * abs(np.sin(a))])
            b.box("gold", at, (2.4, 2.4, 1.6), (0, 14 * np.sin(a), 45 - np.degrees(a)))
            b.box("gem", at + (0, 0, .7), (1.2, 1.2, 1), (0, 14 * np.sin(a), 45 - np.degrees(a)))

        def flake(k):
            size = 6 if k % 2 else 4.8
            half = ".....w..... ...w.w.w... .w..www..w. ..ww.w.ww.. ...wwwww..."
            for turn in (0, 180):
                b.decal(f"{half} wwwwwcwwwww {half[::-1]}", dict(w="e8fbff", c="7fe4ff"), (0, k % 3 * 3 - 2, turn / 1500), (size, size),
                        (0, turn, 15 * k), glow=15)
        orbiting(b, "flakes", (0, 26, 0), 26, 6, flake, .06, 7)
    return "Giewont", "Golem z Gór"


def frog(b):
    """A toad who brews: a crooked hat, a cauldron on its back and a flask in the raised hand."""
    wart = lambda p: (clouds(p, 1.5, 21) > .73).astype(float)
    belly = oval(0, 6, 6.6, 7.4, 3)
    b.mat("skin", "skin", "4fae5e", "3c9a5c", "2b7a58", where=lambda p, t: (p[:, 1] - 3) / 14, contrast=1.2, base=.6,
          marks=[(wart, "8fdc6a"), (belly, "fff3c4")])
    b.mat("limb", "skin", "3c9a5c", "57b862", contrast=1.1, base=.6, marks=[(wart, "9be070")])
    b.mat("pale", "skin", "fff3c4", base=.78, contrast=.7)
    b.mat("toe", "skin", "ffb765", base=.66)
    b.mat("web", "skin", "8fdc6a", base=.6)
    b.mat("ink", "flat", "15151f", base=.35)
    b.mat("tongue", "skin", "ff7d8c")
    moon = lambda p: (noise(*np.floor(p.T / 1.05), seed=5) > .9).astype(float)
    b.mat("hat", "cloth", "6a3fb8", "4d2c96", base=.6, marks=[(moon, "ffe27a")])
    b.mat("band", "cloth", "ff9a3d", base=.62)
    b.mat("gold", "metal", "ffcb45", base=.62)
    b.mat("iron", "metal", "4a4a60", "33334a", base=.58)
    b.mat("strap", "wood", "8a5a36")
    b.mat("wood", "wood", "b9834e", base=.6)
    b.mat("cork", "wood", "d9a86a", base=.6)
    b.mat("cap", "skin", "ff5d5d", base=.62, marks=[(lambda p: (noise(*np.floor(p.T / .8), seed=9) > .8).astype(float), "ffffff")])
    b.mat("stem", "skin", "fff3dc", base=.66)
    swirl = lambda p, t: .5 + .5 * np.sin(np.hypot(p[:, 0], p[:, 2] + 9.6) * 1.5 + np.arctan2(p[:, 0], p[:, 2] + 9.6) * 2)
    b.mat("brew", "flame", "7dffb0", "3fe0e0", "a565ff", "ff6ad5", where=swirl, glow=15)
    flames(b, green=("eafff0", "7dffa0", "35d98a"), pink=("ffe9fb", "ff8fe0", "e84fc0"), blue=("eafdff", "7fe6ff", "3fa8ff"),
           amber=("fff6d0", "ffc34a", "ff8a2a"))
    b.ball("skin", (0, 7.6, -.6), (9, 6.8, 8.2), n=7, power=2.4, round=3)
    b.on("throat", (0, 9, 6), moves=[("s", .05, .08, .55, 0, .02)])
    b.ball("pale", (0, 8.6, 5.8), (5.4, 3.4, 3.6), n=4, power=2.4)
    b.on("head", (0, 11.6, 1), moves=[("x", 2, 3, .4, .2), ("z", 1.5, 2, .27, 0)])
    b.ball("skin", (0, 14.6, 2.4), (8.8, 4.4, 7), n=5, power=2.6, round=3)
    b.ball("pale", (0, 11.4, 2.8), (8, 1.5, 6.6), n=2, power=3, round=3)
    b.tube("ink", [(-8.4, 13.6, 2.6), (-6.2, 12.6, 7.4), (0, 12.2, 9.5), (6.2, 12.6, 7.4), (8.4, 13.6, 2.6)], [(.32, .32)] * 2, n=13, round=1)
    b.box("tongue", (1.9, 11.5, 9.1), (2.2, 2.2, .7), (10, 8, 0))

    def eye():
        b.ball("limb", (5.6, 18, 5), (3.4, 3.4, 3.4), n=5, power=2.5, round=3)
        b.decal("..oooo.. .oowwoo. ooowwooo okkkkkko okkkkkko oookkooo .oooooo. ..oooo..",
                dict(o="ffc83a", w="fffbe8", k="1a1420"), (5.9, 18.2, 8.5), (4.8, 4.8), (0, 9, 0), glow=12)
        b.box("skin", (5.8, 20.9, 7.2), (5.6, 1.3, 3.4), (14, 9, -10))
        b.box("ink", (1.1, 15.4, 9.55), (.6, .6, .3))
        b.box("tongue", (6.4, 14.2, 8.3), (1.6, .9, .5), (0, 38, 0))
    b.both(eye)
    # The hat bends to one side; a mushroom grows from its brim.
    b.on("hat", (0, 19, -1.4), "head", moves=[("z", 2, 4, .4, .1), ("x", 1, 2, .4, .3)])
    with b.frame((0, 19, -1.6), (-9, 0, 0)):
        b.ball("hat", (0, .4, 0), (6.8, .7, 6.4), n=1, power=6, round=3)
        b.ball("band", (0, 1.6, 0), (4.5, 1, 4.3), n=1, power=6, round=3)
        b.box("gold", (0, 1.6, 4.4), (2.2, 2.2, .7))
        b.box("ink", (0, 1.6, 4.6), (1.1, 1, .6))
        b.tube("hat", [(0, 2, 0), (.3, 5.2, -.4), (1.8, 8.4, -.8)], [(4.1, 3.9), (3.3, 3.1), (2.4, 2.2)], n=5, round=3, t=(0, .6))
        b.on("hat2", (1.6, 8, -.8), "hat", moves=[("z", 6, 11, .4, 0), ("x", 3, 5, .4, .25)])
        b.tube("hat", [(1.6, 7.8, -.8), (4.6, 10.6, -1.4), (8.2, 10.4, -1.6), (9.8, 8, -1.4)], [2.2, 1.7, 1.15, .7], n=6, t=(.5, 1))
        b.ball("amber", (9.9, 6.6, -1.3), (1.1, 1.1, 1.1), n=3)
        b.on("hat")
        for x, z, s in ((-5.2, 1.6, 1.15), (-5.6, -1.4, .85)):
            with b.frame((x, .6, z), (0, 0, 16), s):
                b.box("stem", (0, 1, 0), (1, 2, 1))
                b.box("cap", (0, 2.2, 0), (3, 1, 3))
                b.box("cap", (0, 2.9, 0), (2, .9, 2))
    b.on("body")

    def legs():
        b.on("hind", (6.6, 6, -3), moves=[("x", 0, 16, .9, .25), ("dy", 0, .5, .9, .1)])
        b.ball("limb", (8.6, 5, -2.4), (2.9, 3.9, 5.2), n=5, power=2.4, turn=(-24, 0, 0))
        b.on("foot", (8.8, 1.8, -5.4), "hind", moves=[("x", 0, 22, .9, .05)])
        b.tube("limb", [(8.8, 2.2, -6), (9.4, 1.1, -1), (9.8, .8, 3)], [(1.5, 1.4), (1.5, 1), (1.9, .8)], n=4, round=1, facing=UP)
        for k in (-1, 0, 1):
            b.tube("limb", [(9.8, .7, 2.2), (9.9 + k * 2.3, .55, 6 - abs(k) * .6)], [(.8, .55), (.62, .45)], n=3, round=1, facing=UP)
            b.ball("toe", (9.9 + k * 2.5, .7, 6.7 - abs(k) * .7), (.95, .7, .95), n=2, power=2.6)
        b.box("web", (9.9, .4, 4.3), (4, .3, 2.6))
    b.both(legs)
    b.on("arm", (6.8, 9.4, 4.4), moves=[("x", 0, 12, .9, .5)])
    b.tube("limb", [(6.6, 9.4, 4.4), (8.6, 5.6, 6.8), (7.6, 1.6, 8.2)], [1.9, 1.5, 1.35], n=5)
    for k in (-1, 0, 1):
        b.tube("limb", [(7.6, 1, 8.4), (7.6 + k * 2, .6, 10.8 - abs(k) * .5)], [(.7, .6), (.55, .45)], n=3, round=1, facing=UP)
        b.ball("toe", (7.6 + k * 2.2, .7, 11.4 - abs(k) * .6), (.85, .7, .85), n=2, power=2.6)
    b.on("flask", (-6.8, 9.4, 4.4), moves=[("x", 5, 7, .45, 0), ("z", 4, 5, .45, .25)])
    b.tube("limb", [(-6.6, 9.4, 4.4), (-10.4, 8, 7.4), (-11, 11.6, 9.6)], [1.9, 1.5, 1.3], n=5)
    b.ball("limb", (-11, 12.6, 9.8), (1.7, 1.4, 1.6), n=2, power=3)
    for k in (-1, 0, 1):
        b.tube("limb", [(-11 + k * .9, 13, 10.6), (-11 + k * 1.1, 14.8, 11.4)], [(.55, .55), (.5, .5)], n=2, round=1)
    with b.frame((-11, 15.4, 10), (0, 0, 10)):
        b.ball("green", (0, 1.4, 0), (2.6, 2.4, 2.6), n=4, power=2.3)
        b.box("green", (0, 4.4, 0), (1.4, 1.8, 1.4), t=.1)
        b.box("gold", (0, 4.1, 0), (1.8, .5, 1.8))
        b.box("cork", (0, 5.7, 0), (1.2, 1.1, 1.2))
    b.on("body")
    # The cauldron on straps, boiling.
    for x in (-3.6, 3.6):
        b.tube("strap", [(x, 10.4, 6.4), (x * 1.1, 14, 0), (x, 12, -6)], [(.75, .35)] * 2, n=5, round=1, facing=UP)
    with b.frame((0, 10.4, -9.6), (-8, 0, 0)):
        b.ball("iron", (0, 1.6, 0), (5.4, 4.6, 5.2), n=5, power=2.5, round=3)
        b.ball("iron", (0, 5.4, 0), (4.8, .9, 4.6), n=1, power=6, round=3)
        b.ball("gold", (0, 6.4, 0), (5.6, .5, 5.4), n=1, power=6, round=3)
        b.ball("brew", (0, 6.9, 0), (4.5, .4, 4.3), n=1, power=6, round=3)
        for x in (-5.5, 5.5):
            b.box("gold", (x, 3.6, 0), (.7, 2.4, 2.4), (45, 0, 0))
        b.spike("wood", (2, 6.4, .6), (5, 14, 2.6), 1, n=2, tip=1)
        b.ball("wood", (5.3, 14.8, 2.8), (1.2, 1.2, .8), n=2)
    for k, (x, z, r, c) in enumerate(((-1.8, -10, 1.2, "green"), (1.2, -11.6, 1.5, "pink"), (0, -8.4, .95, "blue"))):
        b.on(f"bubble{k}", (x, 18.4, z), moves=[("dy", 1.3, 1.6, .45, k * .33), ("s", .2, .25, .45, k * .33 + .2)])
        b.ball(c, (x, 18.4 + k * .9, z), (r, r, r), n=3)
    b.on("body")
    for k, c in enumerate(("pink", "blue", "amber")):
        for s in (1, -1):
            a = np.radians(s * (50 + k * 24))
            at = np.array([8.9 * np.sin(a), 6.2, 7.6 * np.cos(a) - .8])
            b.box(c, at, (1.4, 1.8, 1.4), (0, np.degrees(a), 0), t=(.8, .2))
            b.box("cork", at + (0, 1.2, 0), (.9, .7, .9), (0, np.degrees(a), 0))
    b.tube("strap", [(-9.2, 7.4, -2), (-7.4, 7.2, 5), (0, 6.6, 8.2), (7.4, 7.2, 5), (9.2, 7.4, -2)], [(.7, .5)] * 2, n=11, round=1, facing=UP)
    b.box("gold", (0, 6.6, 8.6), (2.2, 1.9, .6))
    if b.stage > 1:
        def potion(k):
            c = ("pink", "amber", "blue", "green", "pink")[k]
            y = (k % 2) * 3.4
            if k % 2:
                b.ball(c, (0, y, 0), (1.9, 1.8, 1.9), n=3, power=2.4)
            else:
                for i in range(3):
                    b.box(c, (0, y - 1 + i * 1.2, 0), (3.6 - i * 1.1, 1.3, 3.6 - i * 1.1), t=(.9 - i * .3, .6 - i * .3))
            b.box("gold", (0, y + 2.1, 0), (1.5, .5, 1.5))
            b.box("cork", (0, y + 2.8, 0), (1, 1, 1))
        orbiting(b, "potions", (0, 12, 0), 17, 5, potion, .09, 8)
        b.on("hat")
        with b.frame((0, 19, -1.6), (-9, 0, 0)):
            crown(b, (0, 1.9, 0), 4.7, gem="green", points=9)
    return "Rechot", "Ropuch Alchemik"


def jester(b):
    """The master of masks, dancing in the air; three faces circle around him."""
    def diamonds(p, t):
        u, v = np.floor((p[:, 0] + p[:, 1] * .62) / 2.3), np.floor((p[:, 0] - p[:, 1] * .62) / 2.3)
        return ((u + 2 * v) % 3) / 2
    lines = lambda p: ((((p[:, 0] + p[:, 1] * .62) / 2.3) % 1 < .1) | (((p[:, 0] - p[:, 1] * .62) / 2.3) % 1 < .1)).astype(float)
    b.mat("coat", "cloth", "e23a78", "17b1ac", "3b2a63", where=diamonds, base=.62, marks=[(lines, "ffd257")])
    b.mat("rose", "cloth", "e23a78", base=.62)
    b.mat("teal", "cloth", "17b1ac", base=.62)
    b.mat("ink", "cloth", "3b2a63", base=.6)
    b.mat("white", "cloth", "ffffff", base=.72)
    stripe = lambda p: (p[:, 1] % 2.2 < 1.1).astype(float)
    b.mat("stocking", "cloth", "fff7ee", base=.68, marks=[(stripe, "6a45b8")])
    b.mat("gold", "metal", "ffcb45", base=.64)
    b.mat("face", "flat", "fffaf4", base=.74, marks=[(lambda p: (p[:, 0] < 0).astype(float), "3a2f55")])
    flames(b, joy=("fffbe0", "ffd23f"), grief=("eafcff", "4fb8ff"), fury=("ffe6d6", "ff5a4a"), card=("ffffff", "e8f4ff"))
    b.tube("coat", [(0, 14.6, 0), (0, 18.4, .3), (0, 23.4, .2)], [(2.9, 2.2), (2.7, 2), (3.7, 2.7), (3.1, 2.3)], n=5, round=3)
    b.tube("gold", [(-2.9, 15.4, 0), (0, 15.2, 2.5), (2.9, 15.4, 0), (0, 15.6, -2.5), (-2.9, 15.4, 0)], [(.5, .55)] * 2, n=12, round=1, facing=UP)
    b.box("gold", (0, 15.2, 2.7), (1.8, 1.8, .7), (0, 0, 45))
    for y in (17.6, 19.6, 21.4):
        b.box("gold", (0, y, 2.75), (.8, .8, .6), (0, 0, 45))
    b.on("skirt", (0, 14.6, 0), moves=[("y", 3, 5, .5, 0), ("s", .012, .025, .5, .2)])
    for k in range(3):
        b.ball("coat", (0, 13.8 - k * 1.7, 0), (3.5 + k * .95, 1, 2.8 + k * .95), n=1, power=6, round=3)
    for k in range(10):
        a = k / 10 * 2 * np.pi
        d = np.array([np.sin(a), 0, np.cos(a) * .9])
        at, to = d * 4.6 + (0, 10.4, 0), d * 7.6 + (0, 5.8 - (k % 2) * 1.4, 0)
        b.blade(("rose", "teal", "ink")[k % 3], at, to, 3, .6, tuple(d + (0, .5, 0)), n=3, tip=.45, bend=tuple(d * .5))
        b.ball("gold", to + (0, -.6, 0), (.8, .8, .8), n=2)
    b.on("body")

    def leg():
        p = .25 * b.side
        b.on("hind", (1.6, 11.6, 0), moves=[("x", 9, 20, .5, p, -4), ("z", 2, 3, .5, p)])
        b.tube("stocking", [(1.7, 11.4, 0), (2.4, 6.6, 1.4)], [1.25, 1.05], n=3)
        b.on("shin", (2.4, 6.6, 1.4), "hind", moves=[("k", 12, 34, .5, p - .25, 6)])
        b.tube("stocking", [(2.4, 6.8, 1.4), (2.3, 1.8, .2)], [1.05, .8], n=3)
        c = "rose" if b.side > 0 else "teal"
        b.box("gold", (2.3, 2, .2), (2.2, .6, 2.2))
        b.tube(c, [(2.3, .9, -1), (2.3, .5, 2), (2.3, 1.2, 4.6), (2.3, 3.2, 5.6), (2.3, 4, 4.6)], [(1.1, .95), (1.15, .8), (.8, .6), (.5, .45), (.4, .35)], n=8,
               round=1, facing=UP)
        b.ball("gold", (2.3, 4, 4.2), (.75, .75, .75), n=2)
    b.both(leg)

    def hand(x, y, z, turn, fingers):
        with b.frame((x, y, z), turn):
            b.box("gold", (0, -1.5, 0), (2.6, .7, 2.4))
            b.box("white", (0, .1, 0), (2.7, 2.6, 1.6))
            for k, (length, lean) in enumerate(fingers):
                b.spike("white", ((k - 1) * .92, 1.2, 0), ((k - 1) * (1 + lean), 1.2 + length, .4), .8, .9, n=2, tip=.8)
            b.spike("white", (1.3, -.2, .2), (2.6, 1, .8), .8, n=2, tip=.8)

    def shoulder(c):
        b.ball(c, (4.4, 22.4, 0), (2.1, 2.2, 2.1), n=3, power=2.4)
        for k in range(4):
            b.blade("gold", (4 + k * .6, 24.4 - k * .35, 0), (5.4 + k * 1.1, 25 - k * 1.3, 0), 1.5, 1.8, (0, 0, 1), n=1)
    # Left arm up with a fan of cards, the right one offers a golden mask on a stick.
    b.on("arm", (4.2, 22.4, 0), moves=[("z", 5, 9, .5, 0), ("x", 4, 8, .5, .2)])
    shoulder("rose")
    b.tube("coat", [(4.4, 22.4, 0), (8.6, 20.2, 1), (10.6, 24, 3)], [1.45, 1.25, 1.1], n=5)
    hand(10.9, 26, 3.6, (0, -14, -10), ((1.9, 0), (2.2, 0), (1.9, 0)))
    for k in range(4):
        with b.frame((11, 27.6, 4.6), (0, -14, 24 - k * 19)):
            b.box("card", (0, 3.4, k * .14), (2.5, 3.9, .16), t=.1)
            b.box(("rose", "ink", "teal", "rose")[k], (0, 3.5, k * .14 + .06), (.95, .95, .2), (0, 0, 45))
    b.on("arm2", (-4.2, 22.4, 0), moves=[("z", 5, 9, .5, .3), ("x", 5, 9, .5, .55)])
    b.side = 0
    with b.frame((0, 0, 0)):
        b.turn = b.turn @ np.diag([-1., 1, 1])
        shoulder("teal")
        b.tube("coat", [(4.4, 22.4, 0), (8.4, 18.8, 1.4), (10.6, 19.4, 5)], [1.45, 1.25, 1.1], n=5)
        hand(11, 20.6, 6.4, (30, 0, 0), ((1.7, .1), (1.9, 0), (1.7, .1)))
        b.tube("gold", [(11, 18.6, 7.4), (11, 26, 8)], [.36, .36], n=2, round=1)
        mask(b, (11, 29.4, 8.1), (0, -8, 0), "joy", 1.05)
    b.on("head", (0, 24.2, .2), moves=[("z", 5, 7, .5, .1), ("y", 8, 4, .2, 0)])
    for k in range(16):
        a = k / 16 * 2 * np.pi
        d = np.array([np.sin(a), 0, np.cos(a)])
        b.blade("white" if k % 2 else "joy", d * 1.6 + (0, 24.3, .2), d * 4.7 + (0, 24.2 + (.9 if k % 2 else -.4), .2), 1.9, .5, UP, n=1)
    b.ball("face", (0, 28.8, .6), (3.6, 4, 3.4), n=6, power=2.6, round=3)
    b.spike("face", (0, 28.8, 3.8), (0, 27.8, 5.8), 1.1, n=2, tip=.5)
    b.decal(".r.....r. rrr...rrr .rrrrrrr. ...rrr...", dict(r="d6224f"), (0, 26.7, 4.12), (4.2, 1.8))
    b.decal("..k.. .kyk. kywyk .kyk. ..k..", dict(k="2a2145", y="ffb52e", w="ffffff"), (1.75, 29.3, 4.12), (2.3, 2.6), glow=14)
    b.decal("..p.. ..p.. ppwpp ..p.. ..p..", dict(p="8ff6ff", w="ffffff"), (-1.75, 29.3, 4.12), (2.3, 2.6), glow=14)
    b.box("rose", (1.8, 27.7, 4), (.5, 1.1, .3))
    b.tube("gold", [(-3.9, 31.2, .6), (0, 30.9, 4.2), (3.9, 31.2, .6), (0, 31.6, -3), (-3.9, 31.2, .6)], [(.55, .8)] * 2, n=14, round=1, facing=UP)
    b.ball("ink", (0, 32.4, .5), (3.9, 1.8, 3.6), n=2, power=3, round=3)
    for name, c, points, phase in (("horn", "rose", [(1.8, 32.4, .4), (5.4, 37, .2), (9.4, 36.2, 0), (11, 31.8, .2)], 0),
                                   ("horn2", "teal", [(-1.8, 32.4, .4), (-5.4, 37, .2), (-9.4, 36.2, 0), (-11, 31.8, .2)], .3),
                                   ("horn3", "ink", [(0, 32.8, -.6), (0, 37.6, -3), (0, 37, -7.6), (0, 32.4, -9.4)], .6)):
        b.on(name, points[0], "head", moves=[("z" if name != "horn3" else "x", 5, 10, .5, phase), ("x" if name != "horn3" else "z", 3, 5, .5, phase + .25)])
        b.tube(c, points, [2.5, 2, 1.4, .8], n=8)
        d = unit(np.subtract(points[-1], points[-2]))
        b.ball("gold", np.array(points[-1]) + d * .9, (1.3, 1.3, 1.3), n=3)
    b.on("masks", (0, 15, 0), moves=[("o", 0, 0, .11, 0), ("dy", .7, .7, .3, 0)])
    for k, (kind, a) in enumerate((("joy", 0), ("grief", 120), ("fury", 240))):
        r = np.radians(a)
        mask(b, (11.6 * np.sin(r), 14.6 + (k - 1) * .6, 11.6 * np.cos(r)), (0, a, 0), kind, 1.15)
    if b.stage > 1:
        def card(k):
            y = 1.6 * np.sin(k * 2 * np.pi / 3)
            b.box("card", (0, y, 0), (2.9, 4.4, .2), (0, 0, 14), t=.1)
            for z in (-.08, .08):
                b.box(("rose", "ink", "teal")[k % 3], (0, y, z), (1.2, 1.2, .14), (0, 0, 45))
        orbiting(b, "cards", (0, 9, 0), 14.6, 9, card, -.08, 10)
        b.on("head")
        crown(b, (0, 33.2, .5), 3.3, gem="fury")
        b.on("body")
        # A short cape with the colours of the suit.
        b.on("cape", (0, 23.6, -2.2), moves=[("x", 4, 9, .5, 0, 8)])
        for k in range(5):
            for i in range(-2 - (k > 1), 3 + (k > 1)):
                b.box("coat", (i * 1.7, 22.4 - k * 2.6, -2.9 - abs(i) * -.25 - k * .5), (1.8, 2.8, .5), (10, i * -7, 0))
    return "Arlekin", "Mistrz Masek"


def mask(b, at, turn, kind, size):
    """A theatre mask that shines."""
    light, dark = dict(joy=("ffd23f", "8a4b10"), grief=("5cc0ff", "17357f"), fury=("ff5f4f", "6e1024"))[kind]
    art = dict(joy="..lllllll.. .lllllllll. lllllllllll lddllllldd. dlldlllDlld lllllllllll lllllllllll ldllllllldl lddllllldd. .lddddddd.. ..lllllll..",
               grief="..lllllll.. .lllllllll. llldlllDlll ldddllldddl ddddllldddd lllllllllll lllllllllll lllddddllll lddlllldddl .dllllllld. ..lllllll..",
               fury="d.lllllll.d dllllllllld lddllllLddl lldddldddll lllddldd.ll lllllllllll lldddddddll ldwdwdwdwdl lldddddddll .lllllllll. ..lllllll..")[kind]
    art = art.replace("D", "d").replace("L", "l")
    rows = [row.ljust(11, "l").replace(".", "l") if 2 < i < 9 else row for i, row in enumerate(art.split())]
    with b.frame(at, turn, size):
        b.box(kind, (0, 0, 0), (3.4, 4.4, .7), t=.8)
        b.box(kind, (0, .3, 0), (4.2, 3.2, .6), t=.9)
        b.decal(" ".join(rows), dict(l=light, d=dark, w="fffbe8"), (0, 0, .42), (4.2, 4.6), glow=14)


def octopus(b):
    """A captain among the stars: a spacesuit with eight sleeves, and eight planets around it."""
    dots = lambda p: (clouds(p, 1.7, 13) > .74).astype(float)
    b.mat("coral", "skin", "ffb08a", "ff8a66", "f9626a", where=lambda p, t: (p[:, 1] - 10) / 18, base=.74, contrast=.6, marks=[(dots, "ffd3b4")])
    b.mat("arm", "skin", "f0505a", "ff7f5c", "ffb083", base=.66, marks=[(dots, "ffcfae")])
    b.mat("pale", "skin", "ffd9b8", base=.68)
    b.mat("suit", "cloth", "f3f6ff", base=.72)
    b.mat("teal", "cloth", "19b3b8", base=.62)
    b.mat("gold", "metal", "ffcb45", base=.64)
    b.mat("dark", "metal", "39406a", base=.58)
    b.mat("ink", "flat", "17122a", base=.4)
    b.mat("blush", "skin", "ff9fae", base=.62)
    flames(b, jet=FIRE, aqua=("ffffff", "8ff6ff", "3fc4f0"), rose=("ffe6ee", "ff5f86"), sun=("fff9d0", "ffd23f"), mint=("eafff2", "5fe8a0"),
           violet=("f6eaff", "b06bff"))
    bands = lambda p: (np.sin(p[:, 1] * 3.4) > .35).astype(float)
    land = lambda p: (clouds(p, 1.1, 31) > .52).astype(float)
    for name, base, other, mark in (("earth", "3f8fff", "5fd66a", land), ("mars", "e0653a", "b5432b", land), ("jove", "f0c795", "c98350", bands),
                                    ("saturn", "ffe09a", "e0ac55", bands), ("neptune", "4a6bff", "8fd0ff", bands), ("moon", "c9cede", "8d93a8", land),
                                    ("candy", "ff8fe0", "ffe0f6", bands), ("lava", "4a2a3a", "ff8a2a", land)):
        b.mat(name, "skin", base, base=.7, marks=[(mark, other)], contrast=.6)
    b.ball("suit", (0, 7.4, 0), (5.4, 3.8, 5.4), n=4, power=2.5, round=3)
    b.ball("gold", (0, 10.6, 0), (6.2, .7, 6.2), n=1, power=5, round=3)
    b.ball("teal", (0, 9.6, 0), (5.8, .5, 5.8), n=1, power=5, round=3)
    b.box("dark", (0, 7.4, 5.5), (4.2, 2.3, .7))
    for x, c in ((-1.3, "rose"), (0, "sun"), (1.3, "mint")):
        b.box(c, (x, 7.7, 5.85), (.75, .75, .4), t=.6)
    b.box("aqua", (0, 6.7, 5.85), (3, .4, .4), t=.7)
    for k in range(8):
        a = (k + .5) * np.pi / 4
        d = np.array([np.sin(a), 0, np.cos(a)])
        up = k % 2
        name = f"leg{k}"
        ph = (k * 3 % 8) / 8
        # Turn around the axis across the arm: lift and drop.
        lift, drift = 5, 6
        b.on(name, tuple(d * 3.6 + (0, 6.4, 0)), moves=[("x", lift * -d[2], 11 * -d[2], .55, ph), ("z", lift * d[0], 11 * d[0], .55, ph), ("y", 3, drift, .55, ph + .25)])
        pts = [d * 3.4 + (0, 6.6, 0), d * 6.6 + (0, 5.6, 0), d * 8.8 + (0, 2.4, 0), d * 11.4 + (0, 1.5, 0)]
        b.tube("suit", pts[:2] + [d * 7.7 + (0, 4.4, 0)], [2.1, 2, 1.85], n=3, facing=UP)
        b.tube("gold", [d * 7.5 + (0, 4.7, 0), d * 8.1 + (0, 3.8, 0)], [2.05, 2.05], n=1, facing=UP)
        b.tube("arm", [d * 7.6 + (0, 4.6, 0), pts[2], pts[3]], [1.7, 1.5, 1.35], n=4, facing=UP, t=(0, .4))
        b.on(name + "b", tuple(pts[3]), name, moves=[("x", 8 * -d[2], 16 * -d[2], .55, ph - .15), ("z", 8 * d[0], 16 * d[0], .55, ph - .15)])
        side = np.array([d[2], 0, -d[0]]) * (1 if up else -1)
        tip = [pts[3] - d * .2, d * 13.6 + (0, 3 + up * 1.4, 0), d * 13.4 + side * 1.4 + (0, 6 + up * 2.4, 0), d * 11.6 + side * 2.6 + (0, 7 + up * 2.6, 0)]
        b.tube("arm", tip, [1.35, 1.15, .85, .5], n=7, facing=UP, t=(.4, 1))
        for i in range(3):
            q = pts[3] + (np.array(tip[1]) - pts[3]) * (i / 2.4) + d * -.2
            b.box("pale", q + (0, -.75 if i < 2 else 0, 0) + d * (0 if i < 2 else -1), (1.1, .9, 1.1), (0, np.degrees(a), 0))
    b.on("head", (0, 11, 0), moves=[("x", 2, 4, .4, 0), ("z", 3, 4, .3, .2), ("s", .012, .02, .55, 0)])
    b.ball("coral", (0, 14.4, .2), (5.8, 4.4, 5.6), n=5, power=2.4, round=3)
    b.ball("coral", (0, 20.2, -.5), (6.7, 6, 5.9), n=6, power=2.3, round=3)

    def face():
        b.decal("..kkkkkk.. .kaaaaaak. kaawwaaaak kaawwkkaak kaaakkkkak kaaakkkkak kwaaakkaak .kwaaaaak. ..kkkkkk..",
                dict(k="2a1430", a="62e6ff", w="ffffff"), (2.7, 15.7, 5.9), (4, 3.9), (0, 8, 0), glow=14)
        b.box("blush", (4.5, 12.9, 5.1), (1.6, .9, .5), (0, 24, 0))
    b.both(face)
    b.decal("k....k .kkkk. ..rr..", dict(k="2a1430", r="ff8fa8"), (0, 12.7, 5.85), (2, 1.1))
    # The helmet: a shell behind, a golden rim around the face and a visor pushed up.
    b.on("helmet", (0, 11, 0), "head", moves=[])
    for low, n in ((-42, 8), (-17, 9), (8, 9), (33, 8), (57, 5)):
        for k in range(n):
            a, up = np.radians(95 + 170 * k / (n - 1)), np.radians(low)
            r = 9 * np.cos(up)
            b.box("suit", (r * np.sin(a), 19 + 8.6 * np.sin(up), -.4 + r * np.cos(a)), (r * 2.96 / (n - 1) + 1, 4.9, .8),
                  (-low, np.degrees(a), 0))
    b.box("suit", (0, 27.7, -2.4), (6.6, .8, 5.6))
    pts = [(np.sin(a) * 8.5, 18.8 + np.cos(a) * 8.6, .6) for a in np.linspace(-2.45, 2.45, 19)]
    b.tube("gold", pts, [(.75, .9)] * 2, n=18, round=1, facing=(0, 0, 1))
    b.tube("aqua", [(x * .93, 18.8 + (y - 18.8) * .93, 1.4) for x, y, _ in pts[5:14]], [(.3, .3)] * 2, n=9, round=1, facing=(0, 0, 1), t=(.6, .6))

    def ear():
        b.ball("teal", (9, 18, -1), (1.1, 2.6, 2.6), n=3, power=3)
        b.box("sun", (10.2, 18, -1), (.6, 1.6, 1.6), t=.6)
    b.both(ear)
    b.tube("gold", [(5.6, 26, -2), (6.4, 30.4, -2.4)], [.35, .3], n=2, round=1)
    b.ball("rose", (6.5, 31.4, -2.4), (1.2, 1.2, 1.2), n=3)
    b.box("gold", (0, 27.6, 1.3), (2.6, 2.6, .8), (-20, 0, 45))
    b.box("sun", (0, 27.6, 1.7), (1.4, 1.4, .8), (-20, 0, 45), t=.4)
    b.on("body")
    b.box("suit", (0, 10, -7.4), (7, 7.4, 3.4))
    b.box("teal", (0, 11.8, -9), (5, 2.4, .8))
    for x in (-2.1, 2.1):
        b.box("dark", (x, 6.2, -8), (2.6, 3, 2.6))
        b.box("gold", (x, 4.8, -8), (3, .8, 3))
        flame(b, "jet", (x, 4.6, -8), (x, -.4, -8.6), 2, 4)
    # The planets run on a leaning ring: low in front of the captain, high behind.
    b.on("orbit", (0, 13, 0), moves=[("x", 2, 3, .1, 0, 17), ("z", 3, 4, .13, 0)])
    b.on("planets", (0, 13, 0), "orbit", moves=[("o", 0, 0, .09, 0)])
    for k, (c, r) in enumerate((("earth", 1.9), ("mars", 1.4), ("jove", 2.3), ("moon", 1.2), ("saturn", 1.9), ("candy", 1.5), ("neptune", 1.8), ("lava", 1.5))):
        a = k * np.pi / 4
        at = np.array([16 * np.sin(a), 13 + .8 * np.sin(a * 2 + .6), 16 * np.cos(a)])
        b.ball(c, at, (r, r, r), n=4, power=2.3)
        if c == "saturn":
            for i in range(12):
                q = i * np.pi / 6
                b.box("gold", at + (3.2 * np.sin(q), .5 * np.sin(q), 3.2 * np.cos(q)), (1.75, .24, .9), (0, np.degrees(q), 9 * np.sin(q)))
        if c == "earth":
            b.box("moon", at + (2.6, 1.6, 0), (.9, .9, .9))
    if b.stage > 1:
        def comet(k):
            c = ("sun", "aqua", "rose", "mint", "violet")[k]
            for turn in (0, 45):
                b.box(c, (0, 0, 0), (2.1, 2.1, 1.1 - turn * .003), (0, 0, turn), t=.2)
            for i in range(3):
                flame(b, c, (-.6, (i - 1) * .5, 0), (-6 + abs(i - 1) * 1.6, (i - 1) * 1.5, -1.2), 1, 3)
        orbiting(b, "comets", (0, 24, 0), 14, 5, comet, .17, -12)
        b.on("helmet")
        crown(b, (0, 28.2, -1.4), 3.4, (-6, 0, 0), "rose")
    return "Kapitan Orbit", "Ośmiornica z Gwiazd"


EMBLEMS = dict(
    whale=("4fa8ff d9f4ff", ".......... ...w.w.... ....w..... .aaaaaa..a aaaaaaaa.a awaaaaaaaa aaaaaaaaa. .wwwwaaa.. ..wwww.... .........."),
    stag=("6dffc8 f2fff8", "a..a..a..a a.aa..aa.a aaa....aaa .aa....aa. ..aaaaaa.. ...wwww... ...waaw... ....ww.... ....ww.... .........."),
    dragon=("ff9a3a fff3b0", "....aa.... ..aaaaaa.. .aawwwwaa. aaawwwwaaa aawwwwwwaa aawwwwwwaa aaawwwwaaa .aawwwwaa. ..aaaaaa.. ....aa...."),
    frog=("63e06a f0ffd8", "...aaaa... ....aa.... ....aa.... ...a..a... ..a....a.. ..awwwwa.. .awwawwwa. .awwwwawa. .awwwwwwa. ..aaaaaa.."),
    jester=("ff5fa8 fff0f8", ".aaaaaaaa. aaaaaaaaaa awwaaaawwa aawwaawwaa aaaaaaaaaa aaaaaaaaaa awaaaaaawa aawwwwwwaa .aaaaaaaa. ..aaaaaa.."),
    griffin=("ffc83d ffffff", ".......... a...aa...a aa..aa..aa aaaaaaaaaa aawaaaawaa aaaawwaaaa aawaaaawaa aaaaaaaaaa wwwwwwwwww .........."),
    octopus=("9a7bff ffe9a0", ".......ww. ..aaaa..ww .aaaaaaww. aaaaaaww.. aaaawwaaa. aawwaaaaa. wwaaaaaa.. ww.aaaa... .ww....... .........."),
    wolf=("ff6a3a fff0b0", "....a..... .a..aa...a .a.aaa..a. aa.awa..aa aaa.waa.aa awa.wa.awa awaa..aawa aawa..awaa .aaa..aaa. .........."),
    lion=("ff8a1f fff0a8", "a...aa...a .a..aa..a. ..aaaaaa.. ..awaawa.. aaaaaaaaaa aaaawwaaaa ..awaawa.. ..aawwaa.. .a..aa..a. a...aa...a"),
    golem=("7fb0ff ffffff", "...w...... ..www..... ..wwww.w.. .wwaww.ww. .aaaawwwww aaaaaaawaw aaaaaaaaaa aaaaaaaaaa aaaaaaaaaa .........."),
    # The pairs (pairs.py): an eclipse, a mountain with an oak, one eye between antlers, a rooster, a den with teeth.
    noon=("ffe45c 8fa8ff", "....aw.... .a.aaww... ..aaa.ww.. .aaaa..ww. aaaaa..www aaaaa..www .aaaa..ww. ..aaa.ww.. .a.aaww... ....aw...."),
    brothers=("8fe6ff ffb04a", "...a...... ..aaa.www. ..a.awwwww .aa.awwwww .aaaawwwww aa.aaa.w.. aaaaaa.w.. aaaa.a.w.. aaaaaaawww .........."),
    leshy=("b6ff5a ff9a2e", "a..a..a..a aa.a..a.aa .aaa..aaa. ..a.aa.a.. ...awwa... ..aw..wa.. ..aw..wa.. ...awwa... ....aa.... .........."),
    rooster=("ff4a5c ffe65a", ".a.a...... .aaa....a. .awa...aaa waaa..aaaa ..aaa.aa.a ..aaaaaa.a ..aaaaaaa. ...aaaaa.. ....w.w... ...ww.ww.."),
    den=("d46bff ffd766", "..aaaaaa.. .aaaaaaaa. aaw.ww.waa aa......aa a.ww..ww.a a.ww..ww.a aa......aa aaw.ww.waa .aaaaaaaa. ..aaaaaa.."),
)


def egg(b):
    """The rainbow egg: a night sky under a golden net with fifteen windows, one for each companion."""
    star = lambda p: (noise(*np.floor(p.T * 1.35), seed=3) > .95).astype(float)
    b.mat("shell", "skin", "8a5cf0", "4a35b8", "221c66", where=lambda p, t: (30 - p[:, 1]) / 26, base=.66, marks=[(star, "fff3c4")])
    b.mat("gold", "metal", "ffcb45", base=.66)
    b.mat("bronze", "metal", "c98a28", base=.6)
    b.mat("night", "flat", "1a1440", base=.5)
    flames(b, lamp=("fff9d8", "ffe07a"), **{n: tuple(reversed(c.split())) for n, (c, _) in EMBLEMS.items()})
    names = list(EMBLEMS)
    middle, wide, low, high = 14.5, 11, 12.5, 18.5

    def spot(deg):
        """Radius, height and slope of the shell at a latitude."""
        a = np.radians(deg)
        tall = high if deg > 0 else low
        return wide * np.cos(a), middle + tall * np.sin(a), np.degrees(np.arctan2(wide * np.sin(a), tall * np.cos(a)))

    def shell(rows, first):
        for i, deg in enumerate(rows):
            r, y, slope = spot(deg)
            above, below = spot(deg + 9), spot(deg - 9)
            tall = np.hypot(above[0] - below[0], above[1] - below[1]) * 1.08
            for k in range(10):
                a = 2 * np.pi * k / 10
                d = np.array([np.sin(a), 0, np.cos(a)])
                turn = (-slope, np.degrees(a), 0)
                b.box("shell", d * r * .95 + (0, y, 0), (2 * r * np.tan(np.pi / 10) * 1.03, tall, 1.2), turn)
                e = a + np.pi / 10
                b.box("gold", np.array([np.sin(e), 0, np.cos(e)]) * r * 1.03 + (0, y, 0), (.75, tall * 1.01, .9), (-slope, np.degrees(e), 0))

    def windows(deg, which, first):
        r, y, slope = spot(deg)
        for k in range(5):
            a = 2 * np.pi * (2 * k + first) / 10
            d = np.array([np.sin(a), 0, np.cos(a)])
            name = names[which + k]
            wide_ = 2 * r * np.tan(np.pi / 10) * .86
            with b.frame(d * r * .98 + (0, y, 0), (0, np.degrees(a), 0)):
                with b.frame((0, 0, .25), (-slope, 0, 0)):
                    b.box("bronze", (0, 0, 0), (wide_ + .9, wide_ + 1.7, 1.2))
                    b.box("night", (0, 0, .15), (wide_, wide_ + .8, 1.2))
                    colours, art = EMBLEMS[name]
                    a_, w_ = colours.split()
                    b.decal(art, dict(a=a_, w=w_), (0, 0, .84), (wide_ * .94, wide_ * .94), glow=15)
                    for y_ in (-1, 1):
                        b.box("gold", (0, y_ * (wide_ / 2 + .75), .35), (1.2, 1.2, 1), (0, 0, 45))
    shell((-62, -44, -26, -8), 0)
    windows(-13, 0, 0)

    def ring(deg, thick, mat="gold", tall=1.1):
        r, y, slope = spot(deg)
        for k in range(20):
            a = 2 * np.pi * k / 20
            b.box(mat, (r * 1.05 * np.sin(a), y, r * 1.05 * np.cos(a)), (2 * r * 1.05 * np.tan(np.pi / 20) * 1.04, tall, thick), (-slope, np.degrees(a), 0))
    ring(-40, 1.1)
    # The nest: claws of gold on a round step.
    for r, y, h, m in ((8.6, .9, 1.8, "bronze"), (7.6, 2.2, 1.2, "gold")):
        for turn in range(0, 90, 18):
            w = 2 * r * np.tan(np.pi / 10)
            b.box(m, (0, y, 0), (w, h - turn * .002, 2 * r * .985), (0, turn, 0))
            b.box(m, (0, y, 0), (2 * r * .985, h - turn * .002 - .01, w), (0, turn, 0))
    for k in range(5):
        a = 2 * np.pi * (k + .5) / 5
        d = np.array([np.sin(a), 0, np.cos(a)])
        b.tube("gold", [d * 7.4 + (0, 2.4, 0), d * 11 + (0, 4.6, 0), d * 11.6 + (0, 9, 0), d * 11.9 + (0, 12.4, 0)], [(1, .8), (.9, .75), (.6, .55), (.3, .3)],
               n=7, round=1, facing=tuple(np.cross(d, UP)))
        b.box("lamp", d * 9.2 + (0, 2.4, 0), (1.5, 1.5, 1.5), (45, np.degrees(a), 0), t=.5)
    b.on("top", (0, middle, 0), moves=[])
    shell((10, 28, 46, 64), 0)
    windows(17, 5, 1)
    windows(45, 10, 0)
    ring(5, 1.3, tall=1.7)
    ring(64, 1)
    r, y, _ = spot(74)
    b.ball("gold", (0, y + .8, 0), (r + .5, 1.1, r + .5), n=2, power=3, round=3)
    for k in range(5):
        a = 2 * np.pi * k / 5
        d = np.array([np.sin(a), 0, np.cos(a)])
        b.spike("gold", d * r + (0, y + 1, 0), d * (r + 1.3) + (0, y + 5.4, 0), 1.6, .9, n=3, tip=.3, facing=tuple(d))
    b.on("jewel", (0, y + 7, 0), "top", moves=[("o", 0, 0, .15, 0), ("dy", .4, .4, .4, 0)])
    for k, (w, h) in enumerate(((1.5, 1.6), (2.8, 1.8), (2.8, 1.6), (1.6, 1.8))):
        b.box("lamp", (0, y + 4.4 + k * 1.7, 0), (w, h, w), (0, 45, 0), t=(k / 4, k / 4 + .3))

    def crystal(k):
        n = names[k]
        y = 2.2 * np.sin(k * 2 * np.pi / 5)
        for w, h, dy in ((.9, 1.3, -1.7), (1.9, 2.5, 0), (.9, 1.3, 1.7)):
            b.box(n, (0, y + dy, 0), (w, h, w), (0, 45, 0), t=(0, .8))
    orbiting(b, "crystals", (0, 18, 0), 17, len(names), crystal, .08, 6)
    return "Tęczowe jajko", ""


def shard(b):
    """Half of a rainbow egg's shell with a jagged edge; what was in it still glows. Ten of them are one egg."""
    star = lambda p: (noise(*np.floor(p.T * 1.5), seed=5) > .95).astype(float)
    b.mat("shell", "skin", "b78cff", "6a4be0", "2e2688", where=lambda p, t: (3 - p[:, 1]) / 14, base=.72, marks=[(star, "fff3c4")])
    b.mat("pearl", "skin", "ffe6f6", "d6ecff", base=.78)
    b.mat("gold", "metal", "ffcb45", base=.7)
    glows = ("ff5a5a", "ff9a3a", "ffe64a", "6dff8a", "5ac8ff", "b07aff")
    flames(b, lamp=("fff9d8", "ffe07a"), **{f"glow{i}": (c, "fff6d8") for i, c in enumerate(glows)})
    staves, wide, deep = 12, 10, 12
    teeth = (2.6, -.4, 3.8, .4, 2, -.6, 4.6, 0, 2.6, -.4, 3.4, .6)
    for i in range(staves):
        a = 2 * np.pi * i / staves
        d = np.array([np.sin(a), 0, np.cos(a)])
        rows = [(-78, -52), (-52, -28), (-28, -4)]
        for low, high in rows:
            (r0, y0), (r1, y1) = (((wide * np.cos(np.radians(v))), deep * np.sin(np.radians(v))) for v in (low, high))
            lean = np.degrees(np.arctan2(r1 - r0, y1 - y0))
            r, y, tall = (r0 + r1) / 2, (y0 + y1) / 2, np.hypot(r1 - r0, y1 - y0) * 1.08
            across = 2 * max(r0, r1) * np.tan(np.pi / staves) * 1.02
            b.box("shell", d * r + (0, y, 0), (across, tall, 1.1), (lean, np.degrees(a), 0))
            b.box("pearl", d * (r - .8) + (0, y + .2, 0), (across * .94, tall, .6), (lean, np.degrees(a), 0))
        # The teeth of the broken edge, each lit from inside in its own colour.
        top, across = teeth[i], 2 * wide * np.tan(np.pi / staves)
        with b.frame(d * wide, (0, np.degrees(a), 0)):
            for mat, z, w, thick in (("shell", 0, across, 1.1), (f"glow{i % 6}", -.8, across * .98, .5)):
                b.box(mat, (0, top / 2 - 1.2, z), (w, top + 1.4, thick), t=.2)
                b.box(mat, (0, top - .5, z), (w * .7, w * .7, thick - .02), (0, 0, 45), t=.2)
    b.ball("lamp", (0, -6, 0), (6.6, 3.4, 6.6), n=3, t=(.2, .9))
    for k, (x, y, z, r) in enumerate(((-3.4, 5.6, 1.5, 1.5), (2.6, 9.4, 0, 1.9), (4.6, 4.4, 2.4, 1.1), (-1.6, 12.4, -.6, 1))):
        for w, h in ((r * .5, r * 2.2), (r * 2.2, r * .5), (r, r)):
            b.box("lamp", (x, y, z), (w, h, r * .5 - .01 * w), t=.1 + .2 * k)
    b.decal("....a.... ....a.... ...aaa... .aaawaaa. aaawwwaaa .aaawaaa. ...aaa... ....a.... ....a....", dict(a="ffd94a", w="ffffff"),
            (0, -3.6, wide * .985 + .5), (5.4, 5.4), (17, 0, 0), glow=15)
    return "Tęczowa skorupka", ""


HEART = (1, 3, 5, 7, 9, 9)      # rows of a leaf from its stalk outwards; above them two round lobes


def clover(b):
    """The rainbow clover: four hearts, each with a border of its own colours."""
    b.mat("stalk", "leaf", "35a552", "1f7a3c", base=.62)
    b.mat("leaf", "leaf", "7df08e", "3fcf6a", "27a656", where=lambda p, t: 1 - np.hypot(p[:, 0], p[:, 1]) / 10, base=.68)
    b.mat("pale", "leaf", "d2ffc8", "a4f8a8", base=.72)
    flames(b, lamp=("fff9d8", "ffd94a"))
    for i, rim in enumerate((("ff5a5a", "ffa03a"), ("ffe64a", "7dff6a"), ("5ae0ff", "5a7aff"), ("c07aff", "ff7ac8"))):
        b.mat(f"rim{i}", "flat", *rim, base=.75, glow=12)
        with b.frame((0, 0, 0), (0, 0, -45 - 90 * i)):
            with b.frame((0, 0, 0), (-16, 0, 0)):
                for y, wide in enumerate(HEART):
                    b.box(f"rim{i}", (0, y + 1.3, -.1), (wide + 1.5, 1.7, .9), t=y / 8)
                    b.box("leaf", (0, y + 1.3, .1), (wide - .2, 1.04, 1.3))
                for side in (-1, 1):
                    for y, wide in ((6, 4), (7, 2)):
                        b.box(f"rim{i}", (side * 2.4, y + 1.3, -.1), (wide + 1.5, 1.7, .9), t=y / 8)
                        b.box("leaf", (side * 2.4, y + 1.3, .1), (wide - .2, 1.04, 1.3))
                    b.box("pale", (side * 1.5, 5, .2), (.6, 3.4, 1.34), (0, 0, -side * 40))
                b.box("pale", (0, 4, .25), (.8, 5.6, 1.4))
    b.tube("stalk", [(0, 0, -.6), (.5, -7, -1), (3.2, -12.6, 0)], [(.9, .8), (.8, .7), (1, .9)], n=6)
    for turn in (0, 45):
        b.box("lamp", (0, 0, .5), (2.5, 2.5, 1.9 - .002 * turn), (0, 0, turn), t=.3)
    for x, y, z, r in ((8.6, 8.8, 1.5, 1.6), (-9.6, 7.6, 1, 1.2), (9.6, -7.6, 1, 1.2)):
        for w, h in ((r * .5, r * 2.2), (r * 2.2, r * .5), (r, r)):
            b.box("lamp", (x, y, z), (w, h, r * .5 - .01 * w), t=.2)
    return "Tęczowa koniczyna", ""


DESIGNS = (whale, stag, dragon, frog, jester, griffin, octopus, wolf, lion, golem)
