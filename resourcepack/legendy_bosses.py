"""Detailed boss models for Legendy: plated, studded brick look with glowing accents.

Every boss is built from four parts (body, head, left, right) that the plugin animates separately.
Design coordinates: x is centred (right arm on +x), y starts at the feet, z is centred and the face looks at +z.
Arms pivot around x=±9, y=19; the head pivots around y=21.6.
"""
import math
import random

HUES = dict(
    coal="1d1b22", char="2e2c36", slate="444a5c", stone="6d7385", pale="a9b3c6", white="eef4ff",
    gold="f4b93a", gold_d="b8791e", brass="d99a2b", bronze_d="7c4a1f", leather="6a4327", wood="8a5a2e",
    red="b9272e", red_d="761824", crimson="8f1f3a",
    orange="ff7a1a", lava="ffb21e", molten="ffe14d",
    sand="e8c56a", sand_m="c99a45", sand_d="8a6230",
    green="5fa83a", green_d="3c6e2a", jade="2fb98a", jade_d="1c7a63", lime="b6f23c", toxic="7dff3a",
    teal="21d6c8", cyan="5ff3ff", ice="7fd8f7", frost="d4fbff", blue="2a5fc4", blue_d="1b3a80", navy="141f4d",
    purple="7a3fd0", purple_d="4a2590", plum="2b1647", magenta="ff3df0", pink="ff9ad1",
    bone="efe3c2", bone_d="c9b68f", cream="fff1cf",
    coral="ff6f5a", shell="d8423a", shell_d="8e2430",
    cap="c7332f", stem="e9d9b5", storm="ffe95c",
)
GLOW = {"molten", "lava", "lime", "toxic", "cyan", "magenta", "storm", "frost", "white"}


def textures(g):
    """One 16x16 tile per hue: a bevelled plate, so every box reads as a separate brick."""
    from PIL import Image
    rng = random.Random(91)
    for name, value in HUES.items():
        base = bytes.fromhex(value)
        tile = Image.new("RGB", (16, 16))
        for x in range(16):
            for y in range(16):
                light = rng.uniform(.96, 1.04)
                if name in GLOW:
                    light *= 1.08 - .012 * (abs(x - 7.5) + abs(y - 7.5))
                elif x == 0 or y == 0:
                    light *= 1.22
                elif x == 15 or y == 15:
                    light *= .72
                elif x == 1 or y == 1:
                    light *= 1.08
                elif x == 14 or y == 14:
                    light *= .86
                tile.putpixel((x, y), tuple(min(255, int(v * light)) for v in base))
        g.save(tile, "textures", "item", "legendy", "x_" + name + ".png")


class Kit:
    def __init__(self, swap=None):
        self.parts = {k: [] for k in ("body", "head", "left", "right")}
        self.swap = swap or {}

    def _element(self, hue, x, y, z, w, h, d, r):
        hue = self.swap.get(hue, hue)
        faces = {f: {"texture": "#" + hue, "uv": [0, 0, 16, 16]}
                 for f in ("north", "south", "east", "west", "up", "down")}
        e = {"from": [round(8 + x, 3), round(y - 8, 3), round(z + 8, 3)],
             "to": [round(8 + x + w, 3), round(y + h - 8, 3), round(z + d + 8, 3)], "faces": faces}
        if r and r[1]:
            axis, angle = r[0], r[1]
            o = r[2] if len(r) > 2 else (x + w / 2, y + h / 2, z + d / 2)
            e["rotation"] = {"origin": [round(8 + o[0], 3), round(o[1] - 8, 3), round(o[2] + 8, 3)],
                             "axis": axis, "angle": angle}
        return e

    @staticmethod
    def _mirror(e):
        m = {"from": [16 - e["to"][0], e["from"][1], e["from"][2]],
             "to": [16 - e["from"][0], e["to"][1], e["to"][2]], "faces": e["faces"]}
        if "rotation" in e:
            r = e["rotation"]
            m["rotation"] = {"origin": [16 - r["origin"][0], r["origin"][1], r["origin"][2]], "axis": r["axis"],
                             "angle": r["angle"] if r["axis"] == "x" else -r["angle"]}
        return m

    def b(self, part, hue, x, y, z, w, h, d, r=None):
        self.parts[part].append(self._element(hue, x, y, z, w, h, d, r))

    def p(self, part, hue, x, y, z, w, h, d, r=None):
        """A mirrored pair. With part None the two halves go to the right and left arm."""
        e = self._element(hue, x, y, z, w, h, d, r)
        self.parts[part or "right"].append(e)
        self.parts[part or "left"].append(self._mirror(e))

    def arc(self, part, hues, pts, width, thick, at=0.0, plane="yz", pair=False):
        """A chain of boxes along a bent line: tails, necks, horns, wing bones.

        In the yz plane points are (y, z) and the chain is centred on x=at; in the xy plane points are (x, y)
        and it is centred on z=at. width and thick may be lists to taper the chain.
        """
        n = len(pts) - 1
        for i in range(n):
            (a0, b0), (a1, b1) = pts[i], pts[i + 1]
            hue = hues[i % len(hues)] if isinstance(hues, (list, tuple)) else hues
            w = width[min(i, len(width) - 1)] if isinstance(width, (list, tuple)) else width
            t = thick[min(i, len(thick) - 1)] if isinstance(thick, (list, tuple)) else thick
            if plane == "yz":
                dy, dz = a1 - a0, b1 - b0
            else:
                dz, dy = a1 - a0, b1 - b0  # dz stands for the horizontal axis (x)
            length = math.hypot(dy, dz) + .7
            theta = math.degrees(math.atan2(dy, dz))
            flat = abs(theta) <= 45 or abs(theta) >= 135
            if flat:
                tilt = theta if abs(theta) <= 45 else theta - math.copysign(180, theta)
            else:
                tilt = theta - math.copysign(90, theta)
            tilt = round(tilt / 22.5) * 22.5
            if plane == "yz":
                my, mz = (a0 + a1) / 2, (b0 + b1) / 2
                dims = (at - w / 2, my - t / 2, mz - length / 2, w, t, length) if flat else \
                       (at - w / 2, my - length / 2, mz - t / 2, w, length, t)
                rot = ("x", -tilt) if tilt else None
            else:
                mx, my = (a0 + a1) / 2, (b0 + b1) / 2
                dims = (mx - length / 2, my - t / 2, at - w / 2, length, t, w) if flat else \
                       (mx - t / 2, my - length / 2, at - w / 2, t, length, w)
                rot = ("z", tilt) if tilt else None
            (self.p if pair else self.b)(part, hue, *dims, r=rot)

    def studs(self, part, hue, x, y, z, w, d, step=3, size=1.4):
        """Round-ish bumps on top of a plate."""
        nx, nz = max(1, int(w // step)), max(1, int(d // step))
        for i in range(nx):
            for j in range(nz):
                self.b(part, hue, x + (i + .5) * w / nx - size / 2, y, z + (j + .5) * d / nz - size / 2, size, .7, size)

    def models(self):
        out = {}
        for part, elements in self.parts.items():
            hues = sorted({e["faces"]["up"]["texture"][1:] for e in elements})
            out[part] = {"textures": {h: "mchosting:item/legendy/x_" + h for h in hues}, "elements": elements}
        return out


def king(k, phase):
    """Goblin king: hunched, armoured, with a crown and a huge axe in the right hand."""
    b, p = k.b, k.p
    p("body", "coal", 1.5, 0, -4, 6, 3, 9.5)
    p("body", "slate", 2, 3, -3.5, 5, 4, 7)
    p("body", "gold", 1.6, 2.6, 4.6, 5.8, 1.2, 1)
    p("body", "green_d", 2.5, 6, -2.5, 4, 3, 5)
    p("body", "stone", 2, 6.4, 1.8, 5, 2.6, 2)
    b("body", "leather", -7.5, 8.5, -4.5, 15, 3, 10)
    b("body", "gold", -2.5, 8.3, 5, 5, 3.4, 1.2)
    b("body", "red", -1.2, 9.2, 5.9, 2.4, 1.6, .8)
    for i in (-2, -1, 1, 2):
        b("body", "slate", i * 3 - 1.4, 5.2 - abs(i) * .5, 4.7, 2.8, 3.6, 1)
        b("body", "gold_d", i * 3 - 1.4, 5 - abs(i) * .5, 4.8, 2.8, .7, 1.05)
    b("body", "green_d", -7, 11, -4, 14, 4, 9)
    b("body", "slate", -8, 14, -5, 16, 7, 11)
    b("body", "stone", -6.5, 15, 5.6, 13, 5, 1)
    b("body", "gold", -8.2, 20.2, -5.2, 16.4, 1.2, 11.4)
    b("body", "gold", -.8, 14.5, 6.4, 1.6, 6, .8)
    for i in range(3):
        p("body", "gold_d", 1.6 + i * .5, 18.4 - i * 1.6, 6.5, 4.4 - i, .9, .7)
    b("body", "red_d", -8.5, 6, -6.8, 17, 15, 1.8)
    for i in range(6):
        b("body", "red", -8.5 + i * 2.9, 1.5 + (i * 5) % 4, -7.1, 2.5, 6, 1.3)
    b("body", "bone", -9, 19.6, -7.4, 18, 2.2, 3)
    k.studs("body", "bone_d", -9, 21.8, -7.4, 18, 3, 3)
    # arms
    p(None, "slate", 8, 17, -4.5, 7, 6, 9)
    p(None, "stone", 8.5, 23, -3.5, 6, 1.2, 7)
    p(None, "gold", 7.8, 16.4, -4.8, 7.4, 1.2, 9.6)
    p(None, "bone", 10, 23.6, -1, 1.6, 3.4, 1.6, r=("z", -22.5))
    p(None, "bone", 13, 23, -1, 1.5, 2.6, 1.5, r=("z", -22.5))
    p(None, "green", 9.5, 10, -2.5, 4.5, 7, 5)
    p(None, "gold_d", 9, 7.6, -3, 5.5, 3.2, 6)
    p(None, "gold", 8.8, 9.4, -3.2, 5.9, .9, 6.4)
    p(None, "green", 9.3, 4, -2.7, 5, 4, 5.4)
    # axe
    b("right", "wood", 11.3, -1, 2.8, 1.8, 33, 1.8)
    b("right", "gold", 10.9, 24.5, 2.4, 2.6, 1.4, 2.6)
    b("right", "gold", 10.9, 6, 2.4, 2.6, 1, 2.6)
    b("right", "bone", 11.5, 32, 3, 1.4, 3, 1.4)
    for i in range(5):
        b("right", "stone", 13 + i * 1.6, 26.2 - i * 1.5, 3.1, 1.7, 4.6 + i * 2.8, 1.2)
    b("right", "pale", 21, 18.6, 3.2, 1.2, 18.6, 1)
    b("right", "white", 22.1, 20.6, 3.3, .6, 14.6, .8)
    b("right", "red", 13.4, 27.4, 2.9, 2, 2, 1.6)
    b("right", "slate", 8.6, 26.6, 3.1, 2.8, 2.6, 1.2)
    b("right", "pale", 7.2, 27.3, 3.2, 1.6, 1.2, 1)
    # head
    b("head", "green", -6.5, 20.5, -4, 13, 9, 10)
    b("head", "green_d", -5.5, 19, -2, 11, 2.5, 8.6)
    b("head", "green", -1.4, 22, 6, 2.8, 3.4, 2.6)
    b("head", "green_d", -1, 21.5, 8.3, 2, 1.6, .8)
    p("head", "bone", 3, 19.6, 5.8, 1.5, 3.8, 1.4)
    b("head", "coal", -4, 20.3, 5.9, 8, 1.2, .8)
    p("head", "coal", 1.7, 24.4, 5.7, 4, 2.2, .6)
    p("head", "molten", 2.3, 24.7, 6, 2.4, 1.3, .6)
    p("head", "green_d", 1.2, 26.3, 5.3, 4.8, 1.2, 1.4, r=("z", -22.5))
    k.arc("head", ["green", "green", "green_d"], [(6, 25), (9.5, 26.5), (13, 29)], [3, 2.4, 1.6], [3.4, 2.6, 1.6],
          at=1, plane="xy", pair=True)
    p("head", "gold", 9.6, 23.6, .5, 1.2, 2, 1.2)
    b("head", "gold_d", -7, 28.8, -4.5, 14, 1.6, 11)
    b("head", "gold", -7.2, 29.7, -4.7, 14.4, 1.2, 11.4)
    for i in range(5):
        tall = 2.4 + (1.6 if i % 2 == 0 else 0) + (1.4 if i == 2 else 0)
        b("head", "gold", -7 + i * 3.1, 30.8, 5.2, 1.7, tall, 1.5)
        b("head", "gold", -7 + i * 3.1, 30.8, -4.7, 1.7, tall - 1, 1.5)
    for z in (-1.6, 1.6):
        p("head", "gold", 5.7, 30.8, z, 1.5, 3, 1.7)
    b("head", "red", -1, 29.5, 6.7, 2, 1.4, .6)
    p("head", "cyan", 2.6, 29.6, 6.7, 1.2, 1, .5)
    if phase:
        for i in range(5):
            b("head", "molten", -6.6 + i * 3.1, 33 + (i % 2) * 1.6, 5.4, .9, 3, .9)
            b("head", "orange", -6.9 + i * 3.1, 32.4 + (i % 2) * 1.6, 5.2, 1.5, 1.6, 1.3)
        p("head", "white", 3, 16.8, 5.9, 1.3, 3, 1.3)
        p(None, "orange", 9.2, 15.6, -4.2, 6.6, .8, 8.6)
        b("body", "molten", -1.6, 15.6, 6.9, 3.2, 3.2, .6)
        b("right", "molten", 22.6, 21.6, 3.4, .5, 12.6, .6)


def caldera(k, phase):
    """Kragor: a hunched rock giant carrying an erupting volcano on its back."""
    b, p = k.b, k.p
    p("body", "char", 2, 0, -5, 8, 7, 10)
    for x in (2.4, 5.2, 7.8):
        p("body", "bone_d", x, 0, 4.6, 2, 2.2, 2.2)
    p("body", "orange", 2.6, 3.6, 5.05, 6.8, .8, .4)
    p("body", "lava", 5.4, 3.6, 5.1, .8, 3.2, .4)
    tiers = [(9, 6, 3.4, 6, "slate"), (11, 9, 4.4, 7, "char"), (12, 13, 5.2, 7.4, "slate"), (10.5, 18, 3, 6.6, "char")]
    for half, y, h, deep, hue in tiers:
        b("body", hue, -half, y, -deep, half * 2, h, deep * 2)
        b("body", "orange", -half + .5, y - .4, -deep + .5, half * 2 - 1, .8, deep * 2 - .4)
    for x, y, h in ((-7, 9.5, 5), (-5.6, 14, 4), (6.4, 10, 6), (4.8, 15.4, 3), (-9.6, 13.4, 3), (8.8, 14.6, 3)):
        b("body", "orange", x, y, 7.42, .9, h, .5)
        b("body", "lava", x + .2, y + h * .3, 7.5, .5, h * .45, .5)
    b("body", "coal", -4.6, 10.2, 7, 9.2, 8, .9)
    b("body", "orange", -3.4, 11.2, 7.6, 6.8, 6, .7)
    b("body", "lava", -2.4, 12, 7.9, 4.8, 4.4, .6)
    b("body", "molten", -1.2, 13, 8.1, 2.4, 2.4, .6)
    for i in range(3):
        b("body", "coal", -3.8, 12.4 + i * 1.9, 8.2, 7.6, .7, .6)
    # the volcano cone on the back
    cone = [(9.5, 21, 3.2), (8, 24.2, 3), (6.4, 27.2, 2.8), (4.8, 30, 2.6), (3.4, 32.6, 2)]
    for i, (r, y, h) in enumerate(cone):
        b("body", ("char", "slate")[i % 2], -r, y, -3.5 - r * .75, r * 2, h, r * 1.5)
        b("body", "orange", -r + .4, y - .3, -3.3 - r * .75, r * 2 - .8, .6, r * 1.5 - .2)
        for j in range(3):
            x = (-r + 1.2 + j * (r - 1.2)) * (1 if (i + j) % 2 else -1) * .8
            b("body", "orange", x, y + .2, -3.5 + r * .75 - .1, .8, h - .2, .5)
    b("body", "lava", -3, 34.4, -5.6, 6, .8, 4.2)
    b("body", "molten", -2, 34.8, -5, 4, .8, 3)
    for x, z in ((-3.6, -6.2), (2.4, -6.2), (-3.6, -2.4), (2.4, -2.4)):
        b("body", "coal", x, 34, z, 1.4, 1.8, 1.4)
    for x, y, h in ((-6, 22, 8), (5, 25, 6), (-2.4, 27, 6), (7.6, 21.4, 4)):
        b("body", "lava", x, y, -3.5 - 1.6, .8, h, .6)
    # head
    b("head", "char", -5, 17.5, 2, 10, 7, 7.5)
    b("head", "coal", -5.6, 22.6, 1.4, 11.2, 2.4, 8.8)
    b("head", "slate", -4.6, 15.6, 3.4, 9.2, 2.6, 6.8)
    b("head", "lava", -3.6, 17.7, 9.3, 7.2, 1.6, .6)
    for x in (-3.2, -1.2, .6, 2.4):
        b("head", "bone", x, 18.5, 9.5, 1, 1, .7)
        b("head", "bone", x + .9, 17.6, 9.5, 1, .9, .7)
    p("head", "coal", 1.3, 20.2, 9.2, 3.4, 2.4, .7)
    p("head", "orange", 1.7, 20.6, 9.5, 2.6, 1.5, .6)
    p("head", "molten", 2.3, 20.9, 9.7, 1.3, .9, .5)
    p("head", "coal", 1, 22.2, 8.8, 4, 1.2, 1.8, r=("z", -22.5))
    k.arc("head", ["slate", "stone", "pale"], [(4.6, 23.6), (7.6, 25), (9.4, 27.6), (9, 30.4)], [2.6, 2.2, 1.6],
          [2.6, 2.1, 1.5], at=4.5, plane="xy", pair=True)
    b("head", "orange", -.4, 23.4, 10.2, .8, 1.5, .4)
    # arms
    p(None, "char", 9, 14, -5, 9, 9, 10)
    p(None, "coal", 9.6, 23, -4, 7.6, 1.4, 8)
    p(None, "slate", 11, 24, -2.6, 2.6, 3.4, 2.6, r=("z", -22.5))
    p(None, "slate", 14.6, 23.2, 0, 2.2, 2.8, 2.2, r=("z", -22.5))
    p(None, "slate", 12, 23.6, -4.6, 2, 2.4, 2, r=("x", -22.5))
    p(None, "orange", 9.4, 13.3, -4.6, 8.2, .8, 9.2)
    p(None, "slate", 10.5, 8, -3.5, 6, 6, 7)
    p(None, "orange", 13, 8.6, 3.52, .8, 4.6, .4)
    p(None, "char", 9.5, 0.4, -5, 9, 7.6, 10)
    p(None, "coal", 10, 8, -4.4, 8, 1.2, 8.8)
    p(None, "orange", 10, 3.2, 5.02, 8, .8, .4)
    p(None, "lava", 12, 1.2, 5.06, .8, 6, .4)
    p(None, "lava", 15.4, 2, 5.06, .7, 4, .4)
    for i in range(3):
        p(None, "coal", 10 + i * 2.9, 0, 5, 2.3, 2.6, 1.3)
    if phase:
        for i, h in enumerate((4, 4.4, 3.4, 4.4)):
            b("body", ("molten", "lava")[i % 2], -2.4 + i * 1.3, 35.4, -5 + (i * 3) % 3, 1.2, h, 1.2)
        b("body", "white", -.7, 35.4, -4.2, 1.4, 4.5, 1.4)
        b("body", "molten", -4, 10.8, 7.75, 8, 7, .8)
        p(None, "molten", 10.4, 7.6, -3.7, 6.2, .8, 7.4)


def lancer(k, phase):
    """Avar: a sun knight in white and gold with a winged helm, a halo and a long lance."""
    b, p = k.b, k.p
    p("body", "gold_d", 1.4, 0, -3, 5, 2.4, 8)
    p("body", "white", 1.8, 2.4, -2.6, 4.2, 6, 5.6)
    p("body", "gold", 1.6, 7.4, -2.8, 4.6, 2, 6.4)
    p("body", "gold", 3, 8.6, 3.4, 1.8, 2.4, 1)
    p("body", "pale", 2, 9.4, -2.4, 4, 2.6, 5)
    b("body", "gold", -6, 11.4, -3.6, 12, 1.8, 7.6)
    b("body", "molten", -1.2, 11.6, 3.9, 2.4, 1.4, .6)
    b("body", "blue", -2.8, 2.6, 3.6, 5.6, 9, .8)
    b("body", "gold", -2.8, 2.4, 3.7, 5.6, .8, .8)
    b("body", "gold", -1, 6, 4.2, 2, 2, .5)
    for dx, dy in ((-2, 0), (2, 0), (0, -2), (0, 2)):
        b("body", "molten", -.4 + dx * .9, 6.6 + dy * .9, 4.2, .8, .8, .5)
    b("body", "white", -6.5, 13, -4, 13, 7.6, 8.4)
    b("body", "pale", -5.4, 13.4, 4.2, 10.8, 3, .7)
    b("body", "gold", -6.8, 16.6, -4.3, 13.6, 1, 9)
    b("body", "gold", -3, 17.6, 4.3, 6, 2.6, .7)
    b("body", "molten", -1.2, 18.2, 4.7, 2.4, 1.4, .6)
    b("body", "gold", -6.8, 20.4, -4.3, 13.6, 1.2, 9)
    b("body", "blue_d", -7, 3, -5.6, 14, 17.6, 1.6)
    for i in range(5):
        b("body", "blue", -7 + i * 2.9, 1 + (i * 3) % 3, -5.9, 2.5, 5, 1.2)
    b("body", "gold", -7, 4.6, -5.9, 14, .8, 1.3)
    # arms
    for i, (w, y) in enumerate(((7.6, 17.4), (6.4, 20.2), (4.8, 22.6))):
        p(None, ("gold", "gold_d")[i % 2], 8, y, -4.4 + i * .6, w, 3, 8.8 - i * 1.2)
        p(None, "white", 8 + w - .4, y + 1, -3.4 + i * .6, 2, 1.4, 6.8 - i * 1.2, r=("z", 22.5))
    p(None, "white", 9.2, 10.4, -2.4, 4.4, 7, 4.8)
    p(None, "gold", 8.9, 8, -2.8, 5, 3, 5.6)
    p(None, "pale", 9.2, 4.4, -2.5, 4.4, 3.6, 5)
    # lance
    b("right", "gold_d", 10.6, -2, 2.8, 1.6, 30, 1.6)
    b("right", "gold", 9, 8.6, 1.2, 4.8, 1.2, 4.8)
    b("right", "gold", 9.6, 9.8, 1.8, 3.6, 1.6, 3.6)
    b("right", "blue", 10.2, 13, 2.4, 2.4, 3, 2.4)
    for i, (w, h) in enumerate(((3.4, 3), (2.8, 3.4), (2.2, 3.6), (1.6, 3.6), (1, 3))):
        b("right", ("white", "pale")[i % 2], 11.4 - w / 2, 19 + i * 3.2, 3.6 - w / 2, w, h, w)
    b("right", "molten", 11.1, 34.8, 3.3, .6, 4, .6)
    b("right", "gold", 9.8, 18.4, 2, 3.2, 1, 3.2)
    b("right", "blue", 12.2, 14, 2.9, 4, 3, .5)
    b("right", "blue", 12.2, 12.4, 2.9, 2.4, 1.6, .5)
    # shield
    b("left", "gold", -16, 5.6, 2.6, 8.4, 12.6, 1)
    b("left", "blue", -15.3, 6.6, 3, 7, 10.6, 1)
    b("left", "gold", -14.2, 3.6, 2.6, 4.8, 2, 1)
    b("left", "gold", -12.8, 2, 2.6, 2, 1.6, 1)
    b("left", "molten", -13, 10.4, 3.6, 2.4, 2.4, .7)
    for dx, dy in ((-2.6, 0), (2.6, 0), (0, -2.6), (0, 2.6)):
        b("left", "gold", -12.3 + dx, 11.1 + dy, 3.6, 1, 1, .7)
    # head
    b("head", "white", -4.6, 21.6, -4, 9.2, 8.4, 8.6)
    b("head", "pale", -4.2, 21, -3.4, 8.4, 1.4, 7.6)
    b("head", "gold", -4.9, 26.2, -4.3, 9.8, 1, 9.2)
    b("head", "coal", -3.4, 24, 4.4, 6.8, 1.6, .5)
    b("head", "molten", -2.8, 24.3, 4.7, 5.6, 1, .4)
    b("head", "gold", -.7, 21.4, 4.5, 1.4, 6.6, .8)
    for i in range(3):
        p("head", "coal", 1.4 + i * 1.1, 22, 4.6, .5, 1.4, .4)
    for i in range(6):
        b("head", ("blue", "gold")[i % 2], -.8, 30 + (2.4 if 0 < i < 5 else 0) + (1 if 1 < i < 4 else 0) - 1,
          3 - i * 1.5, 1.6, 2.6, 1.6)
    b("head", "gold", -1.1, 28.8, -5.4, 2.2, 1.6, 10)
    k.arc("head", ["gold", "white", "white"], [(4.4, 25), (7.6, 27.4), (9.4, 31), (9, 34.4)], [2.4, 2, 1.4], [3, 2.4, 1.6],
          at=-1, plane="xy", pair=True)
    p("head", "pale", 6.6, 23.6, -1.6, 2.6, 3, 1.2, r=("z", 22.5))
    p("head", "pale", 8.6, 26.4, -1.6, 2.4, 3, 1.2, r=("z", 22.5))
    for i in range(12):
        a = i * math.pi / 6
        x, y = 7.4 * math.cos(a), 26 + 7.4 * math.sin(a)
        b("head", "gold", x - 1.1, y - 1.1, -6, 2.2, 2.2, .9, r=("z", (i % 4) * 22.5 - 22.5, (x, y, -5.5)))
        if phase or i % 3 == 0:
            xr, yr = 10.4 * math.cos(a), 26 + 10.4 * math.sin(a)
            b("head", "molten", xr - .6, yr - .6, -5.9, 1.2, 1.2, .7, r=("z", 45, (xr, yr, -5.5)))
    if phase:
        for i in range(4):
            k.arc("body", ["molten", "lava", "white"], [(6, 18 - i * 3.4), (12, 21 - i * 3), (18, 20 - i * 4.4)],
                  [.8], [3.4, 2.8, 2], at=-6.4, plane="xy", pair=True)
        b("body", "molten", -2, 17.8, 4.75, 4, 2.2, .6)


def wyrm(k, phase, c):
    """A four-legged dragon. Wings are the two arm parts."""
    b, p = k.b, k.p
    b("body", c["hide"], -5, 8, -6, 10, 9, 13)
    b("body", c["dark"], -5.6, 14, -5.4, 11.2, 3.6, 11)
    b("body", c["belly"], -3.6, 7, -4.6, 7.2, 1.6, 11.6)
    for i in range(6):
        b("body", c["belly_d"], -3.9, 6.8, -4.2 + i * 1.9, 7.8, .7, .8)
    b("body", c["belly"], -3.4, 8.6, 6.6, 6.8, 6.4, 1)
    b("body", c["belly_d"], -3.6, 11.6, 6.8, 7.2, .7, 1)
    for i in range(4):
        b("body", c["glow"], (-5.06, 4.5)[i % 2], 9.6 + i * 1.1, -4 + i * 2.6, .6, .7, 3.4, r=("x", 22.5))
    p("body", c["dark"], 4, 3, -6.4, 4.8, 7.4, 5.8)
    p("body", c["hide"], 4.4, 0, -5.4, 4, 3.4, 6.6)
    p("body", c["dark"], 4.2, 3, 2.2, 4.2, 7, 4.6)
    p("body", c["hide"], 4.4, 0, 2.6, 3.8, 3.2, 5.8)
    for i in range(3):
        p("body", c["spike"], 4.5 + i * 1.3, 0, 1, 1, 1.3, 1.6)
        p("body", c["spike"], 4.5 + i * 1.3, 0, 8.2, 1, 1.3, 1.6)
    k.arc("body", [c["hide"], c["dark"]], [(11.5, -5), (9.5, -10), (8.6, -14.5), (10.4, -18.4), (14, -21)],
          [6.4, 5.2, 4, 3], [5.6, 4.6, 3.6, 2.6])
    for i, (y, z) in enumerate(((17.2, 3.4), (17.6, .4), (17.6, -2.6), (16.4, -6), (13.4, -9.8), (11.6, -13.6),
                                (12, -17.4))):
        b("body", c["spike"], -.7, y, z, 1.4, 3 - i * .2, 1.8, r=("x", 22.5))
    b("body", c["glow"], -2.6, 13.4, -23, 5.2, 1.2, 3.4, r=("x", -45))
    b("body", c["spike"], -1, 14.4, -23.6, 2, 3, 1.6, r=("x", -45))
    k.arc("body", [c["hide"], c["dark"]], [(13, 4.6), (17.6, 7.2), (21.4, 7.8)], [5.4, 4.8], [5.4, 4.8])
    b("body", c["belly"], -1.8, 12.6, 8.6, 3.6, 7.4, 1, r=("x", 22.5))
    # head
    b("head", c["hide"], -3.7, 21, 5, 7.4, 5.6, 6.6)
    b("head", c["dark"], -2.9, 21.6, 11, 5.8, 3.6, 5.2)
    b("head", c["hide"], -2.7, 19.8, 9.6, 5.4, 1.7, 6.2)
    b("head", c["belly"], -2.2, 19.6, 10, 4.4, .5, 5.4)
    for i in range(4):
        p("head", c["spike"], 2, 20.6, 11.4 + i * 1.2, .8, 1.2, .7)
    b("head", c["spike"], -1.4, 20.6, 15.8, .8, 1.3, .6)
    b("head", c["spike"], .6, 20.6, 15.8, .8, 1.3, .6)
    p("head", c["glow"], 1.2, 23.6, 16, .9, .8, .4)
    p("head", "coal", 2.6, 23.6, 9, 1.4, 2, 2.4)
    p("head", c["glow"], 3, 23.9, 9.4, 1.1, 1.3, 1.7)
    p("head", c["dark"], 2, 25.8, 8, 2.4, 1.2, 4, r=("z", -22.5))
    b("head", c["dark"], -1.2, 26.4, 5.6, 2.4, 1.4, 7)
    for side in (-1, 1):
        k.arc("head", [c["horn"], c["horn"], c["spike"]], [(26, 6.4), (28.6, 2.6), (31.8, .4), (34, 1.4)],
              [2.2, 1.8, 1.3], [2.2, 1.8, 1.3], at=side * 2.9)
    p("head", c["spike"], 3.6, 21.4, 5.6, 1.4, 1.4, 3.4, r=("y", 22.5))
    p("head", c["spike"], 3.6, 23.6, 4.6, 1.4, 1.2, 4, r=("y", 22.5))
    for i in range(c["beard"]):
        b("head", c["glow"], -1.6 + i * 1.2, 18.4 - (i % 2), 10.4 + i * .8, .8, 1.6 + (i % 2), .8)
    # wings
    bone = [(8, 19), (12.4, 25), (18, 29.4), (23.4, 27.6)]
    k.arc(None, [c["dark"], c["hide"], c["dark"]], bone, [2, 1.8, 1.5], [2.2, 1.9, 1.5], at=-1.5, plane="xy", pair=True)
    p(None, c["spike"], 17.4, 30.4, -2.2, 1.4, 2.6, 1.4)
    for i in range(8):
        x = 8.6 + i * 1.9
        top = 19.4 + (x - 8) * 1.36 if x < 12.4 else 25 + (x - 12.4) * .78 if x < 18 else 29.4 - (x - 18) * .33
        drop = 9.5 + 3.4 * math.sin(i * 1.05) - (i > 5) * (i - 5) * 2.2
        p(None, (c["wing"], c["wing_d"])[i % 2], x, top - drop, -1.6, 2, drop, .6)
        p(None, c["glow"], x, top - drop - .6, -1.62, 2, .7, .64)
    for x, top, h in ((12.6, 24.6, 12), (18, 29, 11)):
        p(None, c["dark"], x, top - h, -1.9, 1, h, 1.2)
    if phase:
        for i in range(5):
            b("body", c["glow"], -.5, 18.6 - i * .3, 3.6 - i * 3, 1, 4.6 - i * .5, 1, r=("x", 22.5))
        p("head", c["glow"], 2.6, 27.6, 2, 1, 3.6, 1, r=("x", 22.5))
        p(None, c["glow"], 12.2, 26.4, -1.4, 1.2, 1.2, 1.2)
        for i in range(4):
            p("body", c["glow"], 5.06, 9 + i * 1.4, -3.4 + i * 2.4, .5, 2.6, .8, r=("x", -22.5))


def glacier(k, phase):
    wyrm(k, phase, dict(hide="blue", dark="blue_d", belly="ice", belly_d="frost", glow="cyan", spike="frost",
                        horn="pale", wing="ice", wing_d="teal", beard=4))
    for x, z, h in ((-3.6, -2, 4.4), (2.2, 1, 3.6), (-2.6, 3.6, 3), (2.6, -4.6, 4)):
        k.b("body", "frost", x, 17.2, z, 1.4, h, 1.4, r=("z", 22.5 if x > 0 else -22.5))
        k.b("body", "white", x + .3, 17.2 + h - .6, z + .3, .8, 1.4, .8, r=("z", 22.5 if x > 0 else -22.5))


def tempest(k, phase):
    wyrm(k, phase, dict(hide="navy", dark="plum", belly="purple", belly_d="purple_d", glow="storm", spike="pale",
                        horn="gold", wing="purple_d", wing_d="blue_d", beard=0))
    for side in (-1, 1):
        k.arc("head", ["gold", "storm"], [(28.6, 2.6), (30, 5.6), (33, 6.4)], [1.3, 1], [1.3, 1], at=side * 2.9)
    for i, (y, z) in enumerate(((10, 4), (12, 1), (9.6, -2), (11.6, -4.6))):
        k.p("body", "storm", 5.06, y, z, .5, .8, 2.6, r=("x", 45 if i % 2 else -45))
        k.p("body", "cyan", 5.1, y + 1.4, z + 1.6, .5, .7, 1.6)


def crab(k, phase):
    """Crowned crab: a wide layered shell, six legs, eye stalks and two heavy pincers."""
    b, p = k.b, k.p
    b("body", "cream", -8, 5, -4.4, 16, 1.6, 10.4)
    b("body", "shell_d", -11, 6.4, -6, 22, 4.6, 12.6)
    b("body", "shell", -10, 10.6, -6.8, 20, 3.6, 13)
    b("body", "coral", -8, 14, -5.6, 16, 2.4, 10.6)
    b("body", "shell", -5.6, 16.2, -4.4, 11.2, 1.4, 8)
    for i in range(5):
        b("body", "shell_d", -9.4 + i * 4.2, 13.4, -7.2, 2.6, 1.6, 1)
        b("body", "bone", -8.8 + i * 4.2, 14.6, -7.6, 1.4, 2.2, 1.2, r=("x", 22.5))
    k.studs("body", "bone_d", -9.6, 14.2, -6.4, 3.4, 12, 3.2, 1.3)
    k.studs("body", "bone_d", 6.2, 14.2, -6.4, 3.4, 12, 3.2, 1.3)
    b("body", "coal", -3.6, 7.4, 6.2, 7.2, 2.4, .7)
    for x in (-3, -1.4, .2, 1.8):
        b("body", "cream", x, 8.6, 6.5, 1, 1.2, .6)
    p("body", "cream", 1.2, 5.6, 6.2, 1.5, 3, 1.5, r=("z", 22.5))
    p("body", "cyan", 6.4, 10.4, 6.25, 2.2, .8, .5)
    p("body", "cyan", 8.6, 8.8, 6.65, .8, 1.6, .5)
    for i, z in enumerate((-5, -1.6, 1.8)):
        k.arc("body", ["shell_d", "shell", "coral", "bone"],
              [(9.4, 8.4), (13.4, 10.6 - i * .5), (16.6, 6), (17.6 + i * .4, 1.4), (18.2 + i * .4, -.4)],
              [3, 2.6, 2.2, 1.6], [3, 2.6, 2.1, 1.4], at=z - i * .5, plane="xy", pair=True)
    # eyes and crown
    p("head", "shell", 2.4, 15, 4.6, 1.7, 5, 1.7)
    p("head", "white", 1.8, 19.6, 4, 2.9, 2.9, 2.9)
    p("head", "coal", 2.5, 20.2, 6.6, 1.5, 1.7, .5)
    p("head", "cyan", 2.9, 20.6, 6.8, .7, .9, .4)
    b("head", "gold_d", -3.8, 17.4, -2.8, 7.6, 1.4, 6.2)
    b("head", "gold", -4, 18.6, -3, 8, 1.2, 6.6)
    for i in range(4):
        b("head", "gold", -3.9 + i * 2.2, 19.8, 2.2, 1.4, 2.2 + (i in (1, 2)) * 1.6, 1.4)
        b("head", "gold", -3.9 + i * 2.2, 19.8, -3, 1.4, 2.2 + (i in (1, 2)) * 1.6, 1.4)
    p("head", "gold", 2.6, 19.8, -.6, 1.4, 2.6, 1.4)
    b("head", "cyan", -1, 18.7, 3.5, 2, 1.1, .5)
    p("head", "red", 2, 18.8, 3.5, 1, .9, .5)
    b("head", "red_d", -3, 19.4, -2, 6, 1.6, 4.6)
    # pincers
    p(None, "shell_d", 9, 9, .4, 4.6, 4.2, 5)
    p(None, "coral", 11.6, 8.4, 3.6, 4.4, 5.2, 4.4)
    p(None, "shell", 11.4, 5.4, 6.6, 8.6, 5, 9.6)
    p(None, "shell_d", 12, 4.6, 7.4, 7.4, 1, 8.4)
    p(None, "coral", 11.6, 12.2, 7.6, 8.2, 3.6, 8.4)
    p(None, "shell", 12.4, 15.6, 8.4, 6.6, 1.4, 6.4)
    p(None, "bone", 13, 10.4, 15.8, 5.4, 1, 1.2)
    p(None, "bone", 13, 12.4, 15.8, 5.4, 1.2, 1.2)
    for i in range(4):
        p(None, "cream", 12 + i * 1.9, 10.2, 11 + (i % 2), 1.2, 1.3, 1.2)
        p(None, "cream", 12.9 + i * 1.9, 11.3, 11 + (i % 2), 1.2, 1.3, 1.2)
    k.studs("right", "bone_d", 12.6, 17, 9, 6, 5, 2.6, 1.2)
    k.studs("left", "bone_d", -18.6, 17, 9, 6, 5, 2.6, 1.2)
    if phase:
        b("head", "cyan", -.6, 21.4, -.6, 1.2, 7, 1.2)
        p("head", "cyan", 1.6, 24.4, -.5, 1, 3.4, 1, r=("z", -22.5))
        b("head", "gold", -2.6, 24.4, -.5, 5.2, 1, 1)
        for i in range(5):
            b("body", "cyan", -8.6 + i * 4.2, 11.6, 6.24, 1.2, 1.6, .5)
        p(None, "cyan", 13.4, 7, 16.22, 4.6, .8, .5)


def mushroom(k, phase):
    """Spore mother: a living giant mushroom with a layered cap, glowing gills and tendril arms."""
    b, p = k.b, k.p
    b("body", "bone_d", -6, 0, -6, 12, 3, 12)
    b("body", "stem", -4.6, 2, -4.6, 9.2, 14, 9.2)
    for i in range(8):
        a = i * math.pi / 4 + .4
        b("body", ("bone_d", "stem")[i % 2], 6.6 * math.cos(a) - 1.4, 0, 6.6 * math.sin(a) - 1.4, 2.8, 1.6 + i % 3, 2.8)
    for i in range(6):
        b("body", "bone_d", -4.9 + (i * 3.7) % 8.6, 4 + (i * 2.9) % 8, 4.4, 1, 3.4, .5)
    b("body", "cream", -6.6, 12.4, -6.6, 13.2, 1.4, 13.2)
    for i in range(8):
        a = i * math.pi / 4
        b("body", "cream", 6 * math.cos(a) - 1, 9.6 + i % 2, 6 * math.sin(a) - 1, 2, 3, 2)
    for x, y in ((-2.6, 5.4), (1.6, 7.6), (-.6, 3.6), (2.4, 4)):
        b("body", "lime", x, y, 4.5, 1.3, 1.3, .5)
    p("body", "cap", 4.4, 14, -3.4, 4, 2, 4.4)
    p("body", "cream", 5.4, 16, -2.2, 1.4, .7, 1.4)
    # head: face and cap
    b("head", "stem", -5, 15.6, -5, 10, 5.4, 10)
    p("head", "coal", 1.2, 17.6, 4.9, 3, 2.4, .5)
    p("head", "lime", 1.7, 18, 5.2, 2, 1.5, .5)
    p("head", "bone_d", .8, 20, 4.6, 3.8, 1, 1, r=("z", -22.5))
    b("head", "coal", -2.6, 16, 4.9, 5.2, 1.1, .5)
    for x in (-2.2, -.6, 1):
        b("head", "cream", x, 16.4, 5.1, 1, .8, .4)
    b("head", "pink", -11, 20.4, -11, 22, 1.2, 22)
    for i in range(12):
        a = i * math.pi / 6
        b("head", "lime", 8.4 * math.cos(a) - .5, 20.1, 8.4 * math.sin(a) - .5, 1, .6, 1)
    for i, (r, y, h) in enumerate(((12, 21.4, 3), (10.6, 24.4, 2.8), (8.2, 27.2, 2.4), (5.2, 29.6, 2))):
        b("head", ("cap", "red_d")[i % 2] if i else "cap", -r, y, -r, r * 2, h, r * 2)
        for j in range(4 + (i < 2) * 2):
            a = j * 2 * math.pi / (4 + (i < 2) * 2) + i * .7
            s = 2.6 - i * .4
            b("head", "cream", (r - .9) * math.cos(a) * .82 - s / 2, y + h - .3, (r - .9) * math.sin(a) * .82 - s / 2, s, .8, s)
    for sx, sz in ((1, 1), (-1, 1), (1, -1), (-1, -1)):
        b("head", "cream", sx * 9.6 - 1.3, 21.9, sz * 12 - .35 * (sz + 1) - .2, 2.6, 1.8, .7)
        b("head", "cream", sx * 12 - .35 * (sx + 1) - .2, 21.9, sz * 6 - 1.3, .7, 1.8, 2.6)
    for i in range(10):
        a = i * math.pi / 5 + .3
        h = 2.4 + (i * 7) % 4
        b("head", "green_d", 10.6 * math.cos(a) - .4, 20.4 - h, 10.6 * math.sin(a) - .4, .8, h, .8)
        b("head", "lime", 10.6 * math.cos(a) - .8, 19.2 - h, 10.6 * math.sin(a) - .8, 1.6, 1.4, 1.6)
    b("head", "stem", 1.6, 31.4, -2, 1.4, 2.6, 1.4)
    b("head", "cap", .6, 33.6, -3, 3.4, 1.6, 3.4)
    b("head", "stem", -3, 31.4, 1, 1.2, 1.6, 1.2)
    b("head", "cap", -3.8, 32.8, .2, 2.8, 1.3, 2.8)
    # arms
    k.arc(None, ["stem", "bone_d", "stem", "green_d"], [(8.4, 17), (12.4, 15), (14.4, 10.4), (13.4, 5.6)], [3.4, 3, 2.6],
          [3.4, 3, 2.6], at=0, plane="xy", pair=True)
    p(None, "cap", 10.6, 1.4, -3, 6, 3.4, 6)
    p(None, "red_d", 11.4, 4.6, -2.2, 4.4, 1.4, 4.4)
    p(None, "cream", 11.2, 0.6, -2.4, 4.8, 1, 4.8)
    for x, z in ((11, -2.6), (14.4, .6), (12.4, 1.4)):
        p(None, "cream", x, 4.6, z, 1.4, .7, 1.4)
    p(None, "lime", 12.6, .2, -1, 2, .6, 2)
    if phase:
        for i in range(6):
            a = i * math.pi / 3
            b("head", "lime", 3.6 * math.cos(a) - .6, 31.4, 3.6 * math.sin(a) - .6, 1.2, 3 + i % 2 * 1.6, 1.2)
        b("head", "white", -1, 31.4, -1, 2, 2.4, 2)
        p("body", "lime", 4.9, 14.6, -2.9, 3, .7, 3.4)


def fox(k, phase):
    """Jade kitsune: a slender fox spirit in a jade robe with nine tails fanned out behind."""
    b, p = k.b, k.p
    p("body", "cream", 1.4, 0, -1.6, 3.6, 2, 5.6)
    p("body", "coal", 1.6, 0, 3.2, 3.2, 1.2, 1)
    p("body", "cream", 1.6, 2, -2, 3.4, 5.4, 4)
    for i, (hw, y, h) in enumerate(((6.4, 5.4, 2.6), (5.8, 8, 2.6), (5.2, 10.6, 2.4))):
        b("body", ("jade_d", "jade")[i % 2], -hw, y, -hw * .62, hw * 2, h, hw * 1.3)
        b("body", "gold", -hw, y - .25, -hw * .62 - .1, hw * 2, .5, hw * 1.3 + .2)
    b("body", "gold_d", -5, 12.6, -3.4, 10, 2, 7.2)
    b("body", "red", -1.6, 12.4, 3.7, 3.2, 2.4, 1)
    b("body", "red", -.7, 9.6, 3.9, 1.4, 3, .6)
    b("body", "jade", -4.8, 14.6, -3.1, 9.6, 6, 6.6)
    b("body", "white", -4, 16.6, 3.3, 3.6, 4, .6, r=("z", -22.5))
    b("body", "white", .4, 16.6, 3.3, 3.6, 4, .6, r=("z", 22.5))
    b("body", "cream", -3.4, 18.6, 2.2, 6.8, 2.8, 2.6)
    for i in range(5):
        b("body", "white", -3.6 + i * 1.5, 17.4 + (i % 2) * .6, 3.4, 1.3, 2.4, 1.6)
    for i in range(5):
        b("body", ("teal", "gold")[i % 2], -2.4 + i * 1.05, 15.4 - abs(i - 2) * .5, 3.6, .9, .9, .7)
    for i in range(9):
        a = math.radians(90 + (i - 4) * 23)
        pts = [(r * math.cos(a) * (1 + r * .012), 11 + r * math.sin(a) + (r > 9) * 1.4) for r in (2.4, 7, 12, 16.4)]
        k.arc("body", ["cream", "cream", "teal" if not phase else "molten"], pts, [3.2, 3.6, 2.6], [3.2, 3.6, 2.6],
              at=-5.4 - (i % 2) * 1.4, plane="xy")
    # head
    b("head", "cream", -5, 21.2, -3.6, 10, 7.6, 8.8)
    p("head", "white", 4.4, 20.8, -.6, 2.6, 4, 5.4)
    p("head", "white", 6.6, 21.6, 0, 1.4, 2.2, 3.4)
    b("head", "white", -2.3, 21.4, 5.2, 4.6, 3.2, 4.2)
    b("head", "cream", -1.9, 24.4, 5.2, 3.8, 1, 3.6)
    b("head", "coal", -.9, 23.8, 9.2, 1.8, 1.2, .7)
    b("head", "coal", -1.6, 21.9, 9.42, 3.2, .5, .3)
    p("head", "coal", 1.5, 25.2, 5.24, 3.2, 1.7, .4, r=("z", 22.5))
    p("head", "teal", 2, 25.5, 5.4, 2.2, 1.1, .4, r=("z", 22.5))
    p("head", "red", 4.4, 26.6, 5.26, 1.6, .7, .4, r=("z", 22.5))
    p("head", "red", 3.2, 22.6, 5.26, 1.6, .8, .4)
    b("head", "teal", -.8, 27, 5.26, 1.6, 1.6, .4, r=("z", 45))
    p("head", "cream", 1.8, 28.2, -1.6, 3.8, 3.4, 2.8)
    p("head", "cream", 2.4, 31.4, -1.4, 2.6, 2.4, 2.4)
    p("head", "jade_d", 2.9, 33.6, -1.2, 1.6, 1.6, 2)
    p("head", "pink", 2.5, 28.6, 1.22, 2.4, 3.6, .4)
    p("head", "gold", 5.4, 27.4, -.4, .9, 2.2, .9)
    # arms
    p(None, "gold", 7.8, 19.6, -3, 5, 1.6, 6)
    p(None, "jade", 8, 13, -2.8, 4.6, 6.8, 5.6)
    p(None, "jade_d", 7.6, 8.6, -3.4, 5.6, 4.6, 6.8)
    p(None, "gold", 7.5, 8.2, -3.5, 5.8, .7, 7)
    p(None, "jade_d", 8, 4.6, -4, 4.6, 4.2, 2.4)
    p(None, "cream", 8.8, 5.6, -.6, 3.2, 3.2, 3.6)
    for i in range(3):
        p(None, "white", 9 + i * 1, 4.6, 2.4, .7, 1.2, .8)
    if phase:
        for i in range(9):
            a = math.radians(90 + (i - 4) * 23)
            x, y = 18.6 * math.cos(a) * 1.2, 12.4 + 18.6 * math.sin(a)
            b("body", "lava", x - .9, y - .9, -6 - (i % 2) * 1.4, 1.8, 3, 1.8)
            b("body", "white", x - .4, y + 1.6, -5.6 - (i % 2) * 1.4, .8, 2.4, .8)
        b("head", "molten", -.6, 28.6, 5.3, 1.2, 2.6, .5)


def geode(k, phase):
    """Geode guardian: a cracked stone shell with glowing crystals growing out of it."""
    b, p = k.b, k.p
    p("body", "slate", 2, 0, -4, 6.4, 3, 8.6)
    p("body", "stone", 2.4, 3, -3.4, 5.6, 5.4, 7)
    p("body", "purple", 3.6, 5.4, 3.4, 2.4, 3.4, 1.6, r=("z", 22.5))
    p("body", "pink", 4.2, 8.2, 3.6, 1.2, 1.4, 1.2, r=("z", 22.5))
    b("body", "plum", -4.6, 8.4, -4, 9.2, 12.4, 8)
    p("body", "stone", 4, 8, -5, 5.4, 13.4, 11)
    p("body", "slate", 3.4, 8, 4.6, 2.2, 13, 1.8)
    p("body", "slate", 8.6, 10.6, -4.2, 1.4, 8, 9.4)
    b("body", "slate", -9, 20.6, -5.4, 18, 2.4, 11)
    b("body", "stone", -7, 7.4, -5.6, 14, 1.6, 11.6)
    k.studs("body", "pale", -9, 23, -5.4, 18, 11, 3.6, 1.6)
    for x, y, h, hue in ((-1.2, 9.4, 9.4, "magenta"), (-3.6, 9.4, 6, "purple"), (1.6, 9.4, 7.2, "purple"),
                         (-2.4, 9.4, 4, "pink"), (2.6, 9.4, 3.6, "pink")):
        b("body", hue, x, y, 2.4, 2.2, h, 2.2, r=("y", 45))
    b("body", "white", -.5, 13, 4.3, 1, 3, .6)
    for i, (x, z, h, tilt) in enumerate(((-5, -5.6, 8, -22.5), (-1.4, -6.4, 11, 0), (2.6, -5.8, 7, 22.5),
                                         (5.6, -5, 5, 22.5), (-7.4, -4.6, 5, -22.5))):
        b("body", ("purple", "purple_d")[i % 2], x, 19, z, 2.6, h, 2.6, r=("z", -tilt, (x + 1.3, 19, z + 1.3)))
        b("body", "pink", x + .6, 19 + h - .4, z + .6, 1.4, 2, 1.4, r=("z", -tilt, (x + 1.3, 19, z + 1.3)))
    for x, y in ((5.6, 11), (-7.2, 15.4), (6.6, 17), (-6, 9.6)):
        b("body", "magenta", x, y, 6.02, .7, 2.6, .4, r=("z", 22.5))
    # head
    b("head", "purple", -2.6, 22.4, -2.6, 5.2, 9.4, 5.2, r=("y", 45))
    b("head", "pink", -1.5, 31.4, -1.5, 3, 2.6, 3, r=("y", 45))
    b("head", "white", -.7, 33.6, -.7, 1.4, 1.6, 1.4, r=("y", 45))
    b("head", "slate", -4.4, 23, 2.4, 8.8, 4.8, 1.8)
    b("head", "stone", -4.8, 27.2, 2, 9.6, 1.6, 2.4)
    b("head", "stone", -3.4, 21.6, 2.6, 6.8, 1.6, 1.6)
    b("head", "coal", -3.4, 24.6, 4.1, 6.8, 1.5, .4)
    b("head", "magenta", -3, 24.9, 4.3, 6, .9, .4)
    b("head", "white", -1, 25.1, 4.5, 2, .5, .3)
    for i, (x, z, h, tilt) in enumerate(((3.6, -1, 6, 22.5), (-6, -1, 5, -22.5), (2.6, -4, 4.4, 22.5), (-4.6, -4, 5.4, -22.5))):
        b("head", "purple_d", x, 24, z, 2.2, h, 2.2, r=("z", -tilt, (x + 1.1, 24, z + 1.1)))
        b("head", "pink", x + .5, 24 + h - .3, z + .5, 1.2, 1.6, 1.2, r=("z", -tilt, (x + 1.1, 24, z + 1.1)))
    # arms
    p(None, "stone", 9.4, 15, -4.6, 7, 7, 9.2)
    p(None, "slate", 9, 14.4, -5, 7.8, 1.4, 10)
    for i, (x, z, h, tilt) in enumerate(((10, -3, 7, 0), (13, -1, 5.4, 22.5), (11.4, 1.6, 4.4, 22.5), (14.4, -3.6, 3.6, 22.5))):
        p(None, ("purple", "purple_d")[i % 2], x, 21.6, z, 2.2, h, 2.2, r=("z", -tilt, (x + 1.1, 21.6, z + 1.1)))
        p(None, "pink", x + .5, 21.6 + h - .3, z + .5, 1.2, 1.6, 1.2, r=("z", -tilt, (x + 1.1, 21.6, z + 1.1)))
    p(None, "slate", 10.4, 9.4, -3, 5, 5.6, 6)
    p(None, "magenta", 12, 10.4, 3.02, .7, 3.6, .4)
    p(None, "stone", 9.8, 4.4, -3.8, 6.2, 5, 7.6)
    p(None, "purple", 11, -1, -1.4, 3.6, 6, 3.6, r=("y", 45))
    p(None, "pink", 11.9, -3.4, -.5, 1.8, 2.6, 1.8, r=("y", 45))
    p(None, "purple_d", 10.2, 1.6, 2.6, 2, 3.4, 2, r=("x", 22.5))
    if phase:
        for i in range(6):
            a = i * math.pi / 3
            b("head", "cyan", 6.4 * math.cos(a) - .7, 28 + 2 * math.sin(a * 2), 6.4 * math.sin(a) - .7, 1.4, 2.6, 1.4, r=("y", 45))
        b("body", "cyan", -.6, 11.4, 4.5, 1.2, 6, .5)
        p(None, "cyan", 12.2, -3.9, -.2, 1.2, 1.2, 1.2, r=("y", 45))


def shade(k, phase):
    """Nox: a hovering hooded assassin of shadow with twin daggers and a ragged cloak."""
    b, p = k.b, k.p
    k.arc("body", ["plum", "coal", "plum", "coal"], [(8, 0), (4.6, -1.6), (2, -5), (.8, -8.6), (2.2, -11.4)],
          [7, 5.4, 3.6, 2], [5, 4, 2.8, 1.6])
    b("body", "plum", -5.6, 8, -3.6, 11.2, 11, 7.6)
    b("body", "coal", -6.2, 6.4, -4, 12.4, 2.6, 8.4)
    for i in range(8):
        h = 4 + (i * 5) % 5
        b("body", ("coal", "plum", "purple_d")[i % 3], -6.4 + i * 1.6, 6.6 - h, 3.2 + (i % 2) * .8, 1.5, h, 1)
        b("body", ("plum", "coal")[i % 2], -6.4 + i * 1.6, 7.6 - h * .8, -4.6 - (i % 2) * .6, 1.5, h * .8, 1)
    for i in range(4):
        p("body", ("coal", "purple_d")[i % 2], 5.4 + (i % 2) * .8, 2.6 + i * 1.1, -3 + i * 1.9, 1, 5, 1.5)
    b("body", "leather", -5.8, 10.4, -3.8, 11.6, 1.5, 8)
    b("body", "pale", -1.2, 10.2, 3.9, 2.4, 1.9, .7)
    b("body", "leather", -5.4, 13.4, 3.7, 12, 1.3, .7, r=("z", 22.5))
    b("body", "leather", -6.6, 13.4, 3.75, 12, 1.3, .7, r=("z", -22.5))
    for i, (x, y, w) in enumerate(((-2.4, 16.6, 1.2), (-1.8, 15.6, 1.2), (-.8, 15, 1.6), (.8, 15.6, 1.2), (1.4, 16.6, 1))):
        b("body", "magenta", x, y, 4.1, w, 1, .5)
    b("body", "purple_d", -7.2, 18, -4.6, 14.4, 2.8, 9.6)
    b("body", "purple", -7.4, 20.2, -4.8, 14.8, .8, 10)
    for i in range(6):
        b("body", "purple_d", -7 + i * 2.5, 15.4 + (i % 2), 4.6, 2, 3 - (i % 2), .7)
    for side in (-1, 1):
        k.arc("body", ["purple_d", "purple", "plum"], [(19, -4.4), (17, -8.4), (13, -11), (9.6, -14.6)], [2.6, 2.2, 1.6],
              [1, .9, .8], at=side * 3.4)
    # head
    b("head", "coal", -5, 21, -4.6, 10, 9, 9.6)
    b("head", "plum", -5.5, 28.6, -5, 11, 1.8, 9.6)
    k.arc("head", ["plum", "coal", "purple_d"], [(29.4, -1), (31.4, -4.6), (30.4, -8), (27.6, -10)], [8, 5.4, 3], [2.6, 2.2, 1.6])
    p("head", "purple_d", 4.4, 21, 3.6, 1.4, 8.6, 1.8)
    b("head", "purple_d", -5.8, 28, 3.6, 11.6, 1.6, 1.8)
    b("head", "purple", -1, 28.4, 5, 2, 2.4, .8)
    b("head", "magenta", -.5, 29, 5.5, 1, 1.2, .5)
    p("head", "magenta", .9, 24.4, 5.02, 2.8, 1, .4, r=("z", 22.5))
    p("head", "white", 1.6, 24.7, 5.1, 1, .5, .4, r=("z", 22.5))
    b("head", "plum", -3, 20.4, 4.4, 6, 2.4, 1.4)
    b("head", "purple_d", -2.6, 21.8, 5.5, 5.2, .7, .5)
    for i in range(5):
        a = math.radians(30 + i * 30)
        b("head", "magenta", 5 * math.cos(a) - .6, 32.6 + 2.6 * math.sin(a), -1.4, 1.2, 1.2, 1, r=("z", 45))
    # arms
    p(None, "purple_d", 8, 17.6, -4, 6.4, 4.4, 8)
    p(None, "purple", 7.8, 21.6, -3.6, 6, .8, 7.2)
    k.arc(None, ["plum", "purple_d", "magenta"], [(12.4, 21.6), (15.6, 24.6), (17.4, 28.4), (16.4, 31)], [1.8, 1.4, 1],
          [1.8, 1.4, 1], at=-1.6, plane="xy", pair=True)
    p(None, "plum", 9.4, 10, -2.4, 4, 8, 4.8)
    p(None, "coal", 9, 6.6, -2.8, 4.8, 4, 5.6)
    p(None, "purple", 8.9, 9.6, -2.9, 5, .8, 5.8)
    p(None, "magenta", 10.6, 7.4, 2.82, 1.6, 1.6, .4, r=("z", 45))
    p(None, "plum", 9.6, 3.4, -2, 3.6, 3.4, 4.4)
    p(None, "leather", 10.6, 3.8, 2, 1.6, 1.6, 3.4)
    p(None, "gold", 9.6, 3.4, 5.2, 3.6, 2.4, 1)
    for i, w in enumerate((2.6, 2.2, 1.8, 1.3, .8)):
        p(None, ("pale", "stone")[i % 2], 11.4 - w / 2, 4.2, 6.2 + i * 2.2, w, .9, 2.3)
    p(None, "magenta", 11.1, 4.9, 6.2, .6, .4, 10.4)
    for i in range(3):
        p(None, ("coal", "plum")[i % 2], 8.6 + i * 1.8, 2.4 - i, -3.4, 1.4, 5, 1)
    if phase:
        for side in (-1, 1):
            x = side * 8.6
            b("head", "bone", x - 2.4, 22, -1, 4.8, 6, 1.4, r=("y", side * -45))
            b("head", "magenta", x - 1.6, 25, .1, 1.2, .8, .6, r=("y", side * -45, (x, 25, -.3)))
            b("head", "magenta", x + .4, 25, .1, 1.2, .8, .6, r=("y", side * -45, (x, 25, -.3)))
        b("head", "bone", -2.4, 22.6, 4.9, 4.8, 5.4, .8)
        p("head", "magenta", .5, 25.2, 5.6, 1.4, .8, .5)
        for i in range(7):
            a = math.radians(i * 30)
            b("head", "cyan", 6.4 * math.cos(a) - .5, 33 + 3.4 * math.sin(a), -1.6, 1, 1, .8, r=("z", 45))


DESIGNS = (king, lancer, glacier, crab, mushroom, caldera, fox, geode, tempest, shade)
SWAPS = (
    dict(slate="coal", stone="slate", green="crimson", green_d="red_d", red="orange", red_d="coal", bone="pale"),
    dict(blue="orange", blue_d="red_d", pale="gold"),
    dict(blue="pale", blue_d="ice", ice="white", teal="frost"),
    dict(shell="blue", shell_d="navy", coral="teal", red_d="navy"),
    dict(cap="purple", red_d="purple_d", lime="magenta", pink="plum", green_d="purple_d"),
    dict(char="bronze_d", slate="red_d", stone="orange", pale="molten"),
    dict(jade="crimson", jade_d="red_d", teal="molten"),
    dict(stone="char", slate="coal", pale="slate", plum="navy"),
    dict(navy="coal", plum="char", purple="crimson", purple_d="red_d", blue_d="plum"),
    dict(plum="navy", purple_d="blue_d", purple="blue", leather="coal"),
)


def parts(zone, phase=False):
    k = Kit(SWAPS[zone] if phase else None)
    DESIGNS[zone](k, phase)
    return k.models()
