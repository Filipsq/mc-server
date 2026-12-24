"""Pictures of the cosmetics that have no model, because they are particles of the game: auras, trails and teleport
effects. A figure of ours stands in the effect, and every little picture around it (a flame, a petal, a star, all drawn
here) is where the plugin puts the particle: see AuraPattern and CosmeticLook.

    python3 resourcepack/sparks.py board.png     # all of them on one board
"""
import functools
import math
import random
import sys

import numpy as np
from PIL import Image, ImageFilter

import render3d

BLOCK = 16 / 0.9375     # pixels of a player's skin in one block
SIZE = 640              # of a picture
TEXEL = 0.8             # one pixel of a particle, in pixels of the skin

# Our own little pictures: a dot is clear, 1 the rim, 2 the middle, 3 the bright core.
SHAPES = {
    "flame": ("...1....", "..11.1..", "..121...", ".1221.1.", ".12321..", "1233211.", "12333321", ".1233321", ".1223221", "..11111."),
    "snow": ("....2....", "..2.2.2..", "...232...", ".2..3..2.", "223333322", ".2..3..2.", "...232...", "..2.2.2..", "....2...."),
    "petal": (".11..1.", "1221121", "1232221", "1233221", ".123221", "..1221.", "...11.."),
    "star": ("....1....", "....2....", "...232...", "..23332..", "123333321", "..23332..", "...232...", "....2....", "....1...."),
    "glint": ("...1...", "...2...", "...3...", "1233321", "...3...", "...2...", "...1..."),
    "heart": (".11.11.", "1221221", "1233221", "1222221", ".12221.", "..121..", "...1..."),
    "note": ("...111", "...122", "...1.2", "...1..", ".111..", "12231.", "12221.", ".111.."),
    "dust": (".111.", "12221", "12321", "12221", ".111."),
    "bolt": ("...22", "..23.", ".232.", "23332", "..232", ".232.", ".32..", "2...."),
    "puff": ("..111...", ".122211.", "12332221", "12322221", ".1222211", "..11111."),
    "leaf": ("...11", ".1221", "12321", "1221.", "11..."),
    "swirl": (".1111.", "12..21", "1.33.1", "1.3..2", "12..2.", ".122.."),
}


def rgb(value):
    return tuple(int(value[i:i + 2], 16) for i in (1, 3, 5))


def mix(a, b, t):
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


@functools.lru_cache(None)
def stamp(shape, colors, pixel):
    """A little picture with its rim, middle and core in three colours, every pixel of it that many pixels big."""
    rows = SHAPES[shape]
    out = np.zeros((len(rows), len(rows[0]), 4), np.uint8)
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != ".":
                out[y, x] = (*rgb(colors[int(c) - 1]), 255)
    return Image.fromarray(out).resize((max(1, round(out.shape[1] * pixel)), max(1, round(out.shape[0] * pixel))), Image.NEAREST)


# ---- the figure ----------------------------------------------------------------------------------

def _cloth(color, w, h, seed, rim=0.82):
    """A plain side of the figure: a little uneven, darker at its edges."""
    rng = np.random.default_rng(seed)
    out = np.zeros((h, w, 4), np.uint8)
    shade = np.ones((h, w)) * rng.uniform(0.95, 1.05, (h, w))
    shade[0], shade[-1] = shade[0] * 1.08, shade[-1] * rim
    shade[:, 0] *= rim
    shade[:, -1] *= rim
    out[..., :3] = np.clip(np.array(rgb(color)) * shade[..., None], 0, 255)
    out[..., 3] = 255
    return out


def body(stride=0.0, shirt="#2C7896", legs="#285E82", skin="#48A0BC", eyes="#A8FFFF"):
    """The faces of the figure, with its legs that many degrees apart."""
    look = np.zeros((8, 8, 4), np.uint8)
    look[4, [1, 2, 5, 6]] = (*rgb(eyes), 255)
    for name, picture in (("eyes", look), ("head", _cloth(skin, 8, 8, 1)), ("shirt", _cloth(shirt, 8, 12, 2)),
                          ("arm", _cloth(skin, 4, 12, 3)), ("leg", _cloth(legs, 4, 12, 4))):
        render3d._textures["sparks:" + name] = picture
    out = [{"from": (-4, 24, -4.05), "to": (4, 32, -4.05), "light_emission": 15, "faces": {"north": {"texture": "sparks:eyes"}}}]
    for low, high, name, about, turn in (
            ((-4, 24, -4), (4, 32, 4), "head", None, 0), ((-4, 12, -2), (4, 24, 2), "shirt", None, 0),
            ((4, 12, -2), (8, 24, 2), "arm", (0, 22, 0), stride), ((-8, 12, -2), (-4, 24, 2), "arm", (0, 22, 0), -stride),
            ((0, 0, -2), (4, 12, 2), "leg", (0, 12, 0), -stride), ((-4, 0, -2), (0, 12, 2), "leg", (0, 12, 0), stride)):
        box = {"from": low, "to": high, "faces": {side: {"texture": "sparks:" + name} for side in render3d.FACES}}
        if turn:
            box["rotation"] = {"axis": "x", "angle": turn, "origin": about}
        out.append(box)
    return render3d.faces_of({"elements": out})


# ---- where the particles are ---------------------------------------------------------------------

def ring(tick, points, radius, height, rising):
    """AuraPattern.ring, in blocks: first the points of the ring, then the ones that climb to the waist."""
    turn = tick * 0.08
    out = [(math.cos(turn + 2 * math.pi * i / points) * radius, height, math.sin(turn + 2 * math.pi * i / points) * radius)
           for i in range(points)]
    for i in range(rising):
        a, climb = -turn * 1.5 + 2 * math.pi * i / rising, ((tick + i * (40.0 / rising)) % 40) / 40.0
        r = radius * (1 - climb * 0.4)
        out.append((math.cos(a) * r, height + climb * 0.85, math.sin(a) * r))
    return out


class Cloud:
    """Particles around a figure, and the way one looks at them."""

    def __init__(self, seed, yaw=205, pitch=20):
        self.dice, self.turn, self.dots = random.Random(seed), render3d.rotation("x", pitch) @ render3d.rotation("y", yaw), []
        self.yaw, self.pitch = yaw, pitch

    def add(self, at, shape, colors, size=1.0, much=1.0):
        """A particle at a place in blocks; much: how much of it one sees."""
        self.dots.append((self.turn @ (np.array(at, float) * BLOCK), shape, colors, size, much))

    def swirl(self, points, radius, height, rising, look, life=22, way=1, size=1.0, sink=0.0):
        """An aura over its last moments: the older a particle, the smaller and paler. sink: how it falls (or rises,
        below zero) in blocks per tick."""
        for age in range(life, -1, -2):
            for i, at in enumerate(ring(way * (400 - age), points, radius, height, rising)):
                if i < points and age not in (0, 4):
                    continue    # on the ring they stand close enough
                old, spread = age / life, 0.02 + 0.03 * age / life
                at = (at[0] + self.dice.uniform(-spread, spread), max(0.02, at[1] - sink * age + self.dice.uniform(0, spread)),
                      at[2] + self.dice.uniform(-spread, spread))
                self.add(at, *look(i, age), size * ((0.62 if age else 1.0) if i < points else 1.1 - 0.65 * old), 1 - 0.6 * old)

    def picture(self, figure, middle, reach, melt=None):
        """The figure in its cloud and, apart, everything that gives light."""
        unit = SIZE / (2 * reach)
        spot = self.turn @ np.array(middle, float)
        fit = np.array((spot[0] - reach, spot[1] - reach, 0)), np.array((spot[0] + reach, spot[1] + reach, 0))
        out, lit = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0)), Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
        person = render3d.render(figure, SIZE, self.yaw, self.pitch, 0.0, 2, fit, lamp=(0.66, 0.44))[0]
        if melt:
            person = melt(person, unit)
        before = [d for d in self.dots if d[0][2] < 0]
        after = [d for d in self.dots if d[0][2] >= 0]
        for part, who in ((before, person), (after, None)):
            for at, shape, colors, size, much in sorted(part, key=lambda d: d[0][2]):
                mark = stamp(shape, colors, round(TEXEL * unit * size * 4) / 4)
                if much < 1:
                    mark = mark.copy()
                    mark.putalpha(mark.getchannel("A").point(lambda v, m=much: round(v * m)))
                x = round(SIZE / 2 + (at[0] - spot[0]) * unit - mark.width / 2)
                y = round(SIZE / 2 - (at[1] - spot[1]) * unit - mark.height / 2)
                whole = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
                whole.paste(mark, (x, y))
                out.alpha_composite(whole)
                lit.alpha_composite(whole)
            if who:
                out.alpha_composite(who)
                lit.paste((0, 0, 0, 0), (0, 0), who.getchannel("A"))
        return out, lit


# ---- the effects ---------------------------------------------------------------------------------

FIRE = ("#E8401E", "#FFA53A", "#FFF3A0")
SOUL = ("#3A1466", "#8A3AE0", "#E8B0FF")
ICE = ("#6AB4E8", "#C8F0FF", "#FFFFFF")
PINK = ("#F06A9A", "#FFB7D5", "#FFF0F6")
GOLD = ("#E89A1E", "#FFCB45", "#FFF6C0")
WHITE = ("#9CC8F0", "#E8F6FF", "#FFFFFF")
GREEN = ("#1E9A52", "#57E389", "#D8FFC8")
STORM = ("#FFB81E", "#FFF04D", "#FFFFFF")
RAINBOW = ("#FF4D4D", "#FFA64D", "#FFF04D", "#5CFF5C", "#4DC3FF", "#B44DFF")
AURORA = ("#00E5D4", "#58FFB0", "#4DC3FF", "#B44DFF")


def shades(color):
    """Rim, middle and core of one colour."""
    base = rgb(color)
    return tuple("#%02X%02X%02X" % tuple(round(v) for v in mix(base, other, t)) for other, t in
                 (((0, 0, 0), 0.25), (base, 0), ((255, 255, 255), 0.6)))


def always(shape, colors):
    return lambda _i, _age: (shape, colors)


def many(shape, colors):
    return lambda i, age: (shape, shades(colors[(i + age // 4) % len(colors)]))


AURAS = {
    "AURA_ZIELONA": lambda c: (c.swirl(7, 0.6, 0.1, 2, always("leaf", GREEN), size=0.95),),
    "AURA_NIEBIESKA": lambda c: (c.swirl(12, 0.75, 0.1, 3, always("dust", shades("#3FA9FF"))),),
    "AURA_OGNISTA": lambda c: (c.swirl(9, 0.75, 0.08, 3, always("flame", FIRE), size=0.85, sink=-0.006),),
    "AURA_CZARNA": lambda c: (c.swirl(12, 0.75, 0.1, 3, always("puff", ("#15131E", "#3A3450", "#8A5CFF")), size=0.9, sink=-0.004),),
    "AURA_SNIEZNA": lambda c: (c.swirl(9, 0.78, 0.1, 3, always("snow", ICE), size=0.72, sink=-0.004),),
    "AURA_TECZOWA": lambda c: (c.swirl(12, 0.78, 0.1, 3, many("dust", RAINBOW), size=1.1),),
    "AURA_SAKURY": lambda c: (c.swirl(8, 0.78, 0.1, 3, always("petal", PINK), size=1.0, sink=-0.003),
                              c.swirl(6, 0.55, 0.05, 0, always("dust", shades("#FFB7D5")), size=0.6)),
    "AURA_GALAKTYKI": lambda c: (c.swirl(12, 0.78, 0.1, 2, always("dust", shades("#7A4DFF"))),
                                 c.swirl(3, 0.55, 0.35, 2, always("star", ("#B44DFF", "#E8C8FF", "#FFFFFF")), life=8, way=-1, size=0.8)),
    "AURA_FENIKSA": lambda c: (c.swirl(8, 0.78, 0.08, 4, always("flame", ("#D82A1A", "#FF7A1E", "#FFE070")), size=0.95, sink=-0.006),
                               c.swirl(6, 0.55, 0.2, 0, always("glint", GOLD), life=8, way=-1, size=0.7)),
    "AURA_ZORZY": lambda c: (c.swirl(12, 0.78, 0.1, 4, many("dust", AURORA), size=1.05),),
    "AURA_BURZOWA": lambda c: (c.swirl(10, 0.78, 0.1, 0, always("puff", ("#3E4C68", "#6A7C9E", "#A8BAD8")), size=0.95),
                               c.swirl(4, 0.72, 0.25, 3, always("bolt", STORM), life=6, way=3, size=0.95)),
    "AURA_OTCHLANI": lambda c: (c.swirl(12, 0.75, 0.1, 3, always("dust", shades("#5A1E9E"))),
                                c.swirl(4, 0.55, 0.3, 2, always("swirl", SOUL), life=8, way=-1, size=0.95)),
}


def aura(name):
    cloud = Cloud(name)
    AURAS[name](cloud)
    return cloud.picture(body(), (0, 15, 0), 20)


TRAILS = {
    "SLAD_OGNISTY": (always("flame", FIRE), 0.95), "SLAD_LODOWY": (always("snow", ICE), 0.8),
    "SLAD_SERDUSZEK": (always("heart", ("#B81838", "#FF3A5A", "#FFC0CC")), 1.15),
    "SLAD_NUTEK": (many("note", ("#57E389", "#4DC3FF", "#C45CFF", "#FFCB45")), 1.15), "SLAD_GWIEZDNY": (always("star", GOLD), 0.8),
    "SLAD_TECZOWY": (many("dust", RAINBOW), 1.25), "SLAD_SAKURY": (always("petal", PINK), 1.0),
    "SLAD_CIENIA": (always("puff", ("#15131E", "#3A3450", "#7A6A9A")), 1.1), "SLAD_ISKIER": (always("bolt", STORM), 0.95),
    "SLAD_NATURY": (always("leaf", GREEN), 1.15),
}


def trail(name):
    """The figure on its way, with what it left behind over the last steps."""
    look, size = TRAILS[name]
    cloud = Cloud(name, yaw=232, pitch=24)
    few = name in ("SLAD_SERDUSZEK", "SLAD_NUTEK")
    for i in range(8 if few else 19):
        old = i / (8 if few else 19)
        side = (i % 2 * 2 - 1) * cloud.dice.uniform(0.05, 0.26)
        rise = cloud.dice.uniform(0.04, 0.12) + old * cloud.dice.uniform(0.15, 0.7 if few else 0.55)
        cloud.add((side, rise, 0.05 + 2.2 * old), *look(i, 0), size * (1.2 - 0.6 * old), 1 - 0.45 * old)
    return cloud.picture(body(26), (0, 11.5, 16), 21.5)


BURSTS = {
    "TELEPORT_BLYSK": ("glint", ("#FFD86A", "#FFF6C0", "#FFFFFF"), 1.15), "TELEPORT_PORTAL": ("swirl", SOUL, 1.0),
    "TELEPORT_FENIKSA": ("flame", FIRE, 0.9), "TELEPORT_MROZU": ("snow", ICE, 0.75), "TELEPORT_SAKURY": ("petal", PINK, 1.0),
    "TELEPORT_BURZY": ("bolt", STORM, 0.95), "TELEPORT_GWIAZD": ("star", ("#B48AFF", "#FFE8A0", "#FFFFFF"), 0.75),
    "TELEPORT_CHMURKA": ("puff", ("#B8C8D8", "#E8F0F8", "#FFFFFF"), 1.1),
}


def burst(name):
    """The figure as it vanishes: from the head down it falls apart into light."""
    shape, colors, size = BURSTS[name]
    cloud = Cloud(name)
    for i, at in enumerate(ring(0, 16, 0.9, 0.1, 0)):
        cloud.add(at, shape, colors, size * 0.9)
    for i in range(34):
        a, out = i * 2.4, 0.25 + 0.55 * cloud.dice.random()
        cloud.add((math.cos(a) * out, 0.3 + 1.75 * i / 33, math.sin(a) * out), shape, colors, size * cloud.dice.uniform(0.55, 1.1),
                  cloud.dice.uniform(0.75, 1))

    def melt(person, unit):
        seen, step = np.asarray(person).copy(), max(1, round(unit))
        rows = np.flatnonzero(seen[..., 3].max(axis=1))
        low, high = rows[0], rows[-1]
        rng = np.random.default_rng(7)
        grid = rng.random((SIZE // step + 1, SIZE // step + 1)).repeat(step, 0).repeat(step, 1)[:SIZE, :SIZE]
        down = np.clip((np.arange(SIZE) - low) / (high - low), 0, 1)[:, None]
        glow = np.clip(1.2 - down, 0, 1)[..., None]
        light = np.array(mix(rgb(colors[2]), rgb(colors[1]), 0.5)) * (0.6 + seen[..., 1:2] / 200)
        seen[..., :3] = np.clip(seen[..., :3] * (1 - glow * 0.9) + light * glow * 0.9, 0, 255)
        seen[..., 3] = np.where(grid < 0.12 + down * 1.25, seen[..., 3], 0)
        return Image.fromarray(seen)

    return cloud.picture(body(), (0, 17, 0), 21.5, melt=melt)


def draw(name):
    """The picture of an aura, a trail or a teleport effect and its glowing parts; None for anything else."""
    for things, drawing in ((AURAS, aura), (TRAILS, trail), (BURSTS, burst)):
        if name in things:
            return drawing(name)
    return None


def board(path, cell=300):
    names = [*AURAS, *TRAILS, *BURSTS]
    sheet = Image.new("RGBA", (6 * cell, -(-len(names) // 6) * cell), (16, 36, 58, 255))
    for i, name in enumerate(names):
        picture, lit = draw(name)
        halo = lit.resize((SIZE // 4, SIZE // 4)).filter(ImageFilter.GaussianBlur(2.4)).resize((SIZE, SIZE), Image.BILINEAR)
        halo.alpha_composite(picture)
        sheet.alpha_composite(halo.resize((cell, cell), Image.LANCZOS), ((i % 6) * cell, (i // 6) * cell))
    sheet.convert("RGB").save(path)


if __name__ == "__main__":
    board(sys.argv[1] if len(sys.argv) > 1 else "sparks.png")
