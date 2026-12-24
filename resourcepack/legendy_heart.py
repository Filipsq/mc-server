"""The crystal a party guards in a dungeon (`CrystalHeart`): a cluster as tall as two players on a stone base.

Models `mchosting:legendy/krysztal/<name>`; `<r>` is the region, 0 to 9, and every region has a stone of a colour that
stands out from its ground:

- `rdzen_<r>_<s>`: the great stone, 1.6 blocks tall at its own size; `s` counts the cracks, 0 whole to 3 almost broken.
- `odlamek_<r>`: one of the smaller stones round it, which break off as the crystal loses health.
- `cokol_<r>`: the base.
- `krag_<r>`: the circle on the floor. `strzalka`: the sign on the floor for the way a wave comes.

Everything but the two flat signs is made of flat polygons that turn freely, each with its own piece of one picture.
The pictures are painted in space, point by point, so cracks and light run on from one face to the next.

    cd resourcepack && python3 legendy_heart.py
"""

import math

import numpy as np
from PIL import Image, ImageDraw

from legendy_armor_kit import along, angles, unit

AXIS = np.array((8., 0., 8.))
STAGES = 4
# From the deepest shade to the light. No stone is red: red on the floor means a blow is coming.
STONES = [
    ((8, 58, 70), (14, 128, 132), (38, 206, 186), (148, 250, 218), (240, 255, 248)),   # valley: sea green
    ((10, 44, 104), (16, 104, 172), (34, 178, 220), (138, 232, 248), (238, 254, 255)),  # desert: turquoise
    ((52, 18, 104), (110, 46, 176), (172, 92, 232), (224, 170, 255), (252, 240, 255)),  # ice: violet
    ((104, 20, 74), (178, 46, 116), (244, 104, 160), (255, 184, 208), (255, 244, 248)),  # reef: pink
    ((12, 70, 40), (24, 138, 62), (84, 214, 90), (184, 252, 142), (246, 255, 230)),    # mushrooms: green
    ((12, 40, 112), (22, 96, 190), (52, 170, 246), (150, 222, 255), (242, 252, 255)),  # volcano: cold blue
    ((104, 24, 92), (182, 60, 140), (246, 128, 190), (255, 196, 224), (255, 246, 251)),  # bamboo: cherry
    ((112, 58, 6), (188, 112, 12), (248, 180, 34), (255, 226, 118), (255, 252, 226)),  # geode: gold
    ((44, 26, 124), (84, 64, 200), (132, 122, 250), (190, 190, 255), (246, 246, 255)),  # storm: indigo
    ((4, 66, 78), (8, 140, 142), (30, 220, 200), (142, 255, 230), (240, 255, 251)),    # the End: teal
]
# Stone of the base, dark to light.
BASES = [
    ((50, 58, 52), (74, 84, 74), (98, 110, 95), (124, 136, 117)), ((112, 78, 44), (152, 112, 66), (188, 146, 92), (216, 180, 124)),
    ((62, 78, 102), (92, 112, 140), (126, 150, 178), (170, 194, 216)), ((26, 60, 62), (38, 86, 84), (56, 112, 106), (84, 144, 134)),
    ((58, 46, 42), (84, 68, 60), (110, 92, 80), (138, 118, 102)), ((26, 23, 30), (42, 38, 48), (60, 55, 67), (84, 78, 91)),
    ((66, 72, 62), (94, 102, 88), (122, 132, 114), (152, 162, 142)), ((38, 36, 48), (56, 54, 70), (76, 74, 93), (102, 100, 122)),
    ((104, 112, 138), (142, 152, 176), (178, 188, 208), (214, 222, 236)), ((30, 20, 46), (48, 34, 70), (70, 52, 96), (98, 76, 128)),
]
GOLD = (96, 58, 16), (166, 110, 30), (226, 168, 58), (255, 224, 128)


class Sheet:
    """One picture for a whole model. Pieces are laid on shelves, the tallest first, when all of them are known."""

    def __init__(self, width, height):
        self.data, self.pieces = np.zeros((height, width, 4), np.uint8), []

    def add(self, piece):
        """Returns where the piece will be; the numbers come with `lay`."""
        self.pieces.append((piece, []))
        return self.pieces[-1][1]

    def lay(self):
        x = y = row = 0
        for piece, place in sorted(self.pieces, key=lambda one: -one[0].shape[0]):
            h, w = piece.shape[:2]
            if x + w > self.data.shape[1]:
                x, y, row = 0, y + row + 1, 0
            assert y + h <= self.data.shape[0], "the sheet is too small"
            self.data[y:y + h, x:x + w] = piece
            place[:] = [round(16 * v / self.data.shape[1 - i % 2], 4) for i, v in enumerate((x, y, x + w, y + h))]
            x, row = x + w + 1, max(row, h)
        return self.data


class Body:
    """A model under construction: `density` pixels of the picture for a pixel of the model."""

    def __init__(self, sheet, density):
        self.sheet, self.density, self.parts = sheet, density, []

    def element(self, low, high, turn, origin, faces, glow):
        x, y, z = angles(turn)
        part = {"from": [round(float(v), 4) for v in low], "to": [round(float(v), 4) for v in high],
                "rotation": {"x": round(x, 3), "y": round(y, 3), "z": round(z, 3), "origin": [round(float(v), 4) for v in origin]},
                "faces": faces}
        if glow:
            part |= {"shade": False, "light_emission": 15}
        self.parts.append(part)

    def shrink(self, share):
        """Makes the whole model smaller, towards the foot of its axis: no box may reach further than 32 pixels, and
        a long face lies along the axes before it is turned."""
        foot = (8, 0, 8)
        for part in self.parts:
            for spot in part["from"], part["to"], part["rotation"]["origin"]:
                spot[:] = [round(f + (v - f) * share, 4) for v, f in zip(spot, foot)]

    def polygon(self, points, heart, paint, glow=True, lift=0.):
        """A flat convex face, seen from outside. `paint(places, normal, inside)` colours it; `inside` is how far, in
        pixels of the picture, a place is from the nearest side."""
        p = np.array(points, float)
        middle = p.mean(0)
        normal = unit(np.cross(p[1] - p[0], p[2] - p[0]))
        if normal @ (middle - heart) < 0:
            p, normal = p[::-1], -normal
        up = np.array((0, 1, 0)) - normal[1] * normal
        y = unit(up if np.linalg.norm(up) > .05 else np.array((0, 0, -1)) + normal[2] * normal)
        x = np.cross(y, normal)
        flat = np.stack([(p - middle) @ x, (p - middle) @ y], 1)
        size = np.ceil((flat.max(0) - flat.min(0)) * self.density + 1.4).astype(int)
        low = (flat.max(0) + flat.min(0)) / 2 - size / 2 / self.density
        u, v = np.meshgrid(low[0] + (np.arange(size[0]) + .5) / self.density, low[1] + (size[1] - np.arange(size[1]) - .5) / self.density)
        inside = np.full(u.shape, 1e9)
        for a, b in zip(flat, np.roll(flat, -1, 0)):
            way = unit(b - a)
            inside = np.minimum(inside, way[0] * (v - a[1]) - way[1] * (u - a[0]))
        inside *= self.density
        places = middle + u[..., None] * x + v[..., None] * y
        colour = paint(places, normal, inside)
        if colour.shape[-1] == 3:
            # A little more than the face: its neighbours and the bright edges hide it, and no gap can open.
            colour = np.dstack([colour, np.where(inside > -.75, 255, 0)])
        uv = self.sheet.add(np.clip(np.round(colour), 0, 255).astype(np.uint8))
        middle = middle + normal * lift
        self.element(middle + (*low, 0), middle + (*(low + size / self.density), 0), np.stack([x, y, normal], 1), middle,
                     {"south": {"uv": uv, "texture": "#t"}}, glow)

    def bar(self, a, b, heart, thick, uv):
        """A thin bright edge."""
        a, b = np.array(a, float), np.array(b, float)
        middle, half = (a + b) / 2, np.linalg.norm(b - a) / 2
        size = np.array((thick / 2, half, thick / 2))
        self.element(middle - size, middle + size, along(b - a, middle - heart), middle,
                     {side: {"uv": uv, "texture": "#t"} for side in ("north", "south", "east", "west")}, True)


# ------------------------------------------------------------------------------------------------ the painter's tools
def ramp(colours, value, steps=15):
    value = np.round(np.clip(value, 0, 1) * steps) / steps
    stops = np.linspace(0, 1, len(colours))
    return np.stack([np.interp(value, stops, [c[i] for c in colours]) for i in range(3)], -1)


def cells(places, seeds):
    """For every place the nearest seed, and how much further the next one is."""
    far = np.linalg.norm(places[..., None, :] - seeds, axis=-1)
    order = np.sort(far, -1)
    return far.argmin(-1), order[..., 1] - order[..., 0]


def scatter(seed, count, low, high):
    return np.random.default_rng(seed).uniform(low, high, (count, 3))


def grain(places, seed, size):
    """Smooth noise in space, 0 to 1."""
    p = places / size + 100
    base, f = np.floor(p).astype(np.int64), p - np.floor(p)
    f = f * f * (3 - 2 * f)
    total = 0
    for corner in np.ndindex(2, 2, 2):
        h = (base + corner) @ np.array((73856093, 19349663, 83492791)) + seed * 1000003
        h = (h ^ h >> 13) * 1274126177 & 0x7fffffff
        value = ((h ^ h >> 16) & 0xffff) / 0xffff
        total = total + value * np.prod(np.where(corner, f, 1 - f), -1)
    return total


# ------------------------------------------------------------------------------------------------ the crystal
LIGHT = unit((-.5, .75, .6))
GAIN = 1.32   # the game draws the sides of an item a quarter to a half darker, also of one that shines
FACETS = scatter(11, 34, (-2, 0, -2), (18, 32, 18))   # planes of growth inside the stone
BREAKS = scatter(29, 46, (-3, -1, -3), (19, 33, 19))  # what it breaks into


def gem(colours, stage, seed, top=32., still=0.):
    """The painter of a stone with this many cracks."""
    share = (0, .3, .55, .85)[stage]

    def paint(places, normal, inside):
        rng = np.random.default_rng(seed + int(1000 * abs(normal @ (3, 5, 7))))
        near, _ = cells(places, FACETS)
        heat = .36 + .22 * (normal @ LIGHT) + rng.uniform(-.1, .1) + still
        heat = heat + .17 * (np.random.default_rng(5).random(len(FACETS))[near] - .5)
        heat = heat + .2 * (places[..., 1] / top - .45)                         # lighter towards the tip
        heat = heat + .2 * np.exp(-(np.maximum(inside, 0) - 5.5) ** 2 / 14)      # light caught inside the face
        slant = (places @ unit((.6, 1., .35))) % 9.5
        heat = heat + .15 * (slant < 1.1) + .08 * ((slant > 2) & (slant < 2.7))  # gleams
        heat = heat + .3 * np.clip(1 - inside / 1.6, 0, 1)                       # bright rims
        heat = heat - .045 * stage
        colour = ramp(colours, heat) * GAIN
        if stage:
            _, gap = cells(places, BREAKS)
            open_ = grain(places, 7, 6.5) * .75 + grain(places, 8, 2.5) * .25 < .24 + .56 * share
            deep = np.array(colours[0]) * .72
            colour = np.where((open_ & (gap < .5 + .16 * stage))[..., None], deep, colour)
            if stage == 3:   # the light inside gets out
                wide = grain(places, 9, 5) < .5
                colour = np.where((open_ & wide & (gap < .3))[..., None], colours[4], colour)
        return colour

    return paint


def ring(middle, way, radius, sides, first):
    m = along(way)
    return [middle + m @ np.array((radius * math.cos(a), 0, radius * math.sin(a)))
            for a in (math.radians(first + 360 / sides * i) for i in range(sides))]


def grown(body, foot, way, length, radius, paint, uv, first=0, sides=6, shoulder=.7, tail=0., lean=(0, 0), thick=.3):
    """A stone that grows from `foot` along `way`: a waist, a slimmer shoulder and a tip; with a `tail` it is pointed
    below too (the part of its length that is the lower point)."""
    foot, way = np.array(foot, float), unit(way)
    heart = foot + way * length / 2
    low = ring(foot + way * length * tail, way, radius, sides, first)
    high = ring(foot + way * length * shoulder, way, radius * .8, sides, first)
    m = along(way)
    tip = foot + way * length + m @ np.array((lean[0], 0, lean[1]))
    for i in range(sides):
        n = (i + 1) % sides
        body.polygon([low[i], low[n], high[n], high[i]], heart, paint)
        body.polygon([high[i], high[n], tip], heart, paint)
        lines = [(low[i], high[i]), (high[i], high[n]), (high[i], tip)]
        if tail:
            body.polygon([low[i], low[n], foot], heart, paint)
            lines += [(low[i], low[n]), (low[i], foot)]
        for a, b in lines:
            body.bar(a, b, heart, thick, uv)


def rim(sheet, colours):
    """The bit of the picture the bright edges use."""
    piece = np.zeros((10, 3, 4), np.uint8)
    piece[...] = (*[min(255, round(1.15 * a)) for a in colours[3]], 255)
    return sheet.add(piece)


def core(region, stage):
    colours, sheet = STONES[region], Sheet(256, 64)
    body, uv = Body(sheet, 2.05), rim(sheet, STONES[region])
    grown(body, (8, 0, 8), (0, 1, 0), 32, 6.2, gem(colours, stage, 1), uv, first=8, shoulder=.72, tail=.3, lean=(1.1, -.7), thick=.36)
    # Smaller stones on its sides, so it is a piece of nature and not a cut jewel.
    for angle, height, way, length, radius in ((40, 9.5, .62, 13, 2.5), (165, 13.5, .5, 11.5, 2.2), (285, 8, .72, 11, 2.1)):
        a = math.radians(angle)
        out = np.array((math.cos(a), 0, math.sin(a)))
        grown(body, AXIS + (0, height, 0) + out * 3, out * way + (0, 1, 0), length, radius, gem(colours, stage, 2 + angle, still=.07), uv,
              first=angle, sides=5, shoulder=.66, tail=0, thick=.26)
    body.shrink(.8)
    return body


def splinter(region):
    colours, sheet = STONES[region], Sheet(128, 48)
    body, uv = Body(sheet, 2.2), rim(sheet, STONES[region])
    grown(body, (8, 0, 8), (0, 1, 0), 16, 3, gem(colours, 0, 40, top=16.), uv, first=0, shoulder=.62, lean=(.5, .4), thick=.32)
    grown(body, (9.6, 0, 8.6), (.42, 1, .2), 8.6, 1.7, gem(colours, 0, 41, top=16., still=.05), uv, first=20, sides=5, shoulder=.6, thick=.24)
    return body


# ------------------------------------------------------------------------------------------------ the base
GLYPHS = ("#..#.##.#..#..#", ".#.#.##.#.#.###", "###..#.#.#..###", "#.##.####.##.#.", ".#.###.#.#.##.#", "##..#.###.#..##", "#.#.#.#.##.#.#.", ".##..##.#.##..#")


def stone(colours, seed, seam=None):
    """Hewn stone: worn, darker at the foot of a face, light on its upper rim. `seam(places)` is where blocks meet."""
    def paint(places, normal, inside):
        value = .28 + .3 * grain(places, seed, 2.6) + .26 * grain(places, seed + 1, .9) + .12 * normal[1]
        _, crack = cells(places, scatter(seed, 60, (-6, 0, -6), (22, 9, 22)))
        value = value - .2 * ((crack < .12) & (grain(places, seed + 2, 4) > .62))
        if seam is not None:
            value = np.where(seam(places), value - .3, value)
        value = value + .24 * ((inside < 1.1) & (inside >= 0)) - .1 * (inside > 1.1) * (inside < 2)
        return ramp(colours, value, 9)
    return paint


def metal(places, normal, inside):
    return ramp(GOLD, .42 + .34 * normal[1] + .25 * (normal @ LIGHT) + .3 * (inside < 1) + .12 * grain(places, 3, 1.1), 7)


def octagon(radius, height):
    """`radius`: from the axis to the middle of a side."""
    return [AXIS + (radius / math.cos(math.pi / 8) * math.cos(a), height, radius / math.cos(math.pi / 8) * math.sin(a))
            for a in (math.radians(22.5 + 45 * i) for i in range(8))]


def glyph(index, colours):
    """A sign that shines on a side of the base."""
    rows = [GLYPHS[index % len(GLYPHS)][i:i + 3] for i in range(0, 15, 3)]
    piece = np.zeros((7, 5, 4), np.uint8)
    piece[..., :3] = colours[2]
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c == "#":
                piece[y + 1, x + 1] = (*colours[3], 255)
    return piece


def base(region):
    colours, sheet = BASES[region], Sheet(128, 112)
    body = Body(sheet, 2.)
    heart = AXIS + (0, 2, 0)

    def rays(places):
        x, z = places[..., 0] - 8, places[..., 2] - 8
        r, a = np.hypot(x, z), np.degrees(np.arctan2(z, x)) % 45
        return np.abs(a - 22.5) * np.pi / 180 * r < .28

    def joints(places):
        a = np.degrees(np.arctan2(places[..., 2] - 8, places[..., 0] - 8)) % 45
        return np.abs(a - 22.5) > 21.3

    levels = ((12., 0., 2.6), (9.3, 2.6, 5.6))
    for step, (radius, low, high) in enumerate(levels):
        down, up = octagon(radius, low), octagon(radius - .35, high)
        body.polygon(up, heart, stone(colours, 20 + step, rays), glow=False)
        for i in range(8):
            n = (i + 1) % 8
            body.polygon([down[i], down[n], up[n], up[i]], heart, stone(colours, 30 + step + 5 * i, joints), glow=False)
    # A golden collar under the stone.
    low, high = octagon(6.2, 5.6), octagon(5.2, 7.4)
    body.polygon(high, heart, metal, glow=False)
    for i in range(8):
        n = (i + 1) % 8
        body.polygon([low[i], low[n], high[n], high[i]], heart, metal, glow=False)
    # Shining signs on the upper step, and four horns that hold the stone in its place.
    for i in range(8):
        a = math.radians(45 * i)
        out = np.array((math.cos(a), 0, math.sin(a)))
        n = unit(out + (0, .12, 0))
        uv = sheet.add(glyph(i, STONES[region]))
        y = unit(np.array((0, 1, 0)) - n[1] * n)
        middle = AXIS + (0, 4.1, 0) + out * 9.18
        body.element(middle - (.95, 1.3, 0), middle + (.95, 1.3, 0), np.stack([np.cross(y, n), y, n], 1), middle, {"south": {"uv": uv, "texture": "#t"}}, True)
    for i in range(4):
        a = math.radians(45 + 90 * i)
        out = np.array((math.cos(a), 0, math.sin(a)))
        path = [AXIS + out * r + (0, y, 0) for r, y in ((7.7, 5.2), (8.9, 8.6), (8.3, 11.6), (6.7, 13.8))]
        for k, (p, q) in enumerate(zip(path, path[1:])):
            wide = 1.15 - .28 * k
            one, two = ring(p, q - p, wide, 4, 45), ring(q, q - p, wide - .28 if k < 2 else .12, 4, 45)
            for j in range(4):
                n = (j + 1) % 4
                body.polygon([one[j], one[n], two[n], two[j]], (p + q) / 2, metal if k == 2 else stone(colours, 60 + k), glow=False)
    return body


# ------------------------------------------------------------------------------------------------ signs on the floor
def circle(colours, n=128):
    """The ground that belongs to the crystal: two rings, small signs between them and a point to every side."""
    big = n * 4
    image = Image.new("RGBA", (big, big), (*colours[2], 0))
    d = ImageDraw.Draw(image)
    middle = big / 2

    def round_(r, width, colour):
        d.ellipse((middle - r * middle, middle - r * middle, middle + r * middle, middle + r * middle), outline=colour, width=round(width * big / n))

    def spot(r, a):
        return middle + r * middle * math.cos(a), middle + r * middle * math.sin(a)

    soft, clear = (*colours[2], 120), (*colours[3], 235)
    round_(.985, 1.6, clear)
    round_(.92, .9, soft)
    round_(.74, 1.1, clear)
    for i in range(48):
        a = 2 * math.pi * i / 48
        if i % 12:
            d.line((*spot(.76, a), *spot(.80 if i % 4 else .86, a)), fill=soft if i % 4 else clear, width=round(1.1 * big / n))
    for i in range(4):
        a = math.pi / 2 * i
        d.polygon([spot(.90, a), spot(.70, a - .1), spot(.63, a), spot(.70, a + .1)], fill=clear)
    for i in range(8):
        a, b = math.pi / 4 * i + math.pi / 8, math.pi / 4 * (i + 3) + math.pi / 8
        d.line((*spot(.74, a), *spot(.74, b)), fill=soft, width=round(.8 * big / n))
    # All four quarters are alike: the picture is one of them, and `ROUND` lays it out four times.
    return image.resize((n, n), Image.LANCZOS).crop((n // 2, n // 2, n, n))


def arrow(n=32):
    """An amber chevron that points up in the picture, to the north of the model."""
    big = n * 8
    image = Image.new("RGBA", (big, big), (120, 44, 6, 0))
    d = ImageDraw.Draw(image)
    shape = [(.5, .08), (.95, .56), (.95, .9), (.5, .44), (.05, .9), (.05, .56)]
    d.polygon([(x * big, y * big) for x, y in shape], fill=(120, 44, 6, 255))
    d.polygon([((.5 + (x - .5) * .84) * big, (.5 + (y - .5) * .86 + .015) * big) for x, y in shape], fill=(255, 158, 40, 255))
    d.polygon([((.5 + (x - .5) * .84) * big, (.5 + (y - .5) * .86 + .015) * big) for x, y in
               [(.5, .08), (.95, .56), (.95, .66), (.5, .2), (.05, .66), (.05, .56)]], fill=(255, 218, 116, 255))
    return image.resize((n, n), Image.LANCZOS)


# ------------------------------------------------------------------------------------------------ into the pack
def write(g, name, picture, elements=None, shape=None):
    """One item: its picture and its model, or, with `shape`, the model of that name in other colours."""
    path = "item", "legendy", "krysztal"
    g.save(picture, "textures", *path, name + ".png")
    model = {"textures": {"t": f"mchosting:item/legendy/krysztal/{name}", "particle": "#t"}}
    g.write_json({"parent": f"mchosting:item/legendy/krysztal/{shape}", **model} if shape else model | {"elements": elements},
                 "models", *path, name + ".json", compact=True)
    g.write_json({"model": {"type": "minecraft:model", "model": f"mchosting:item/legendy/krysztal/{name}"}},
                 "items", "legendy", "krysztal", name + ".json")


def small(sheet):
    """The same picture with at most 255 colours: a third of the size."""
    image = Image.fromarray(sheet, "RGBA")
    return image.quantize(255, Image.Quantize.FASTOCTREE, dither=Image.Dither.NONE).convert("RGBA")


FLAT = [{"from": [0, 8, 0], "to": [16, 8, 16], "shade": False, "light_emission": 15, "faces": {
    "up": {"uv": [0, 0, 16, 16], "texture": "#t"}, "down": {"uv": [0, 0, 16, 16], "texture": "#t"}}}]

ROUND = [{"from": [x, 8, z], "to": [x + 8, 8, z + 8], "shade": False, "light_emission": 15, "faces": {
    "up": {"uv": [0 if x else 16, 0 if z else 16, 16 if x else 0, 16 if z else 0], "texture": "#t"}}} for x in (0, 8) for z in (0, 8)]


def build(g):
    for region in range(len(STONES)):
        for stage in range(STAGES):
            body = core(region, stage)
            write(g, f"rdzen_{region}_{stage}", small(body.sheet.lay()), body.parts, None if region == stage == 0 else "rdzen_0_0")
        for name, body in (("odlamek", splinter(region)), ("cokol", base(region))):
            write(g, f"{name}_{region}", small(body.sheet.lay()), body.parts, name + "_0" if region else None)
        write(g, f"krag_{region}", circle(STONES[region]), ROUND, "krag_0" if region else None)
    write(g, "strzalka", arrow(), FLAT)


if __name__ == "__main__":
    import generator
    build(generator)
