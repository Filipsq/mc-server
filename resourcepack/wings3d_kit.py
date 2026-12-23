"""Tools for wings made of real 3D parts (see wings3d.py): feathers, shards, blades, horns, ribbons and panels that
stand at any angle, one over the other, and a sheet that holds the pictures of all of them.

Measures are units of a Minecraft model (16 of them are half of the span, CosmeticLook.wingScale). The zero is the
joint with the body; +x points away from the body, +y up and +z away from the back, towards whoever walks behind.
Everything is made for the wing of the +x side; the other wing is its mirror image and uses the same pictures.

Since 1.21.11 a box of a model may turn around all three axes by any angle, around x first, then y, then z.
"""

import math
import random

import numpy as np
from PIL import Image, ImageDraw

PX = 5  # texture pixels per unit
JOINT = (0, 10, 8)  # the joint in the model's own space; Wearers.WING_HINGE_HEIGHT is the same point
SHEET = 256


def rgb(color):
    if isinstance(color, str):
        color = color.lstrip("#")
        return tuple(int(color[i : i + 2], 16) for i in (0, 2, 4))
    return tuple(color[:3])


def mix(a, b, t):
    a, b, t = rgb(a), rgb(b), max(0.0, min(1.0, t))
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def ramp(stops, t):
    """A colour between several stops spread evenly over 0..1."""
    t = max(0.0, min(1.0, t)) * (len(stops) - 1)
    i = min(int(t), len(stops) - 2)
    return mix(stops[i], stops[i + 1], t - i)


def smooth(a, b, t):
    t = max(0.0, min(1.0, (t - a) / (b - a)))
    return t * t * (3 - 2 * t)


def lit(color, f, shadow, light, steps=9):
    """A colour made darker (f under 1) or lighter, in a few clear steps, as in pixel art."""
    f = round(f * steps) / steps
    c = mix(color, shadow, 1 - f) if f < 1 else mix(color, light, f - 1)
    return tuple(int(max(0, min(255, round(v)))) for v in c) + (255,)


def turn(axis, degrees):
    c, s = math.cos(math.radians(degrees)), math.sin(math.radians(degrees))
    return np.array(
        {
            "x": ((1, 0, 0), (0, c, -s), (0, s, c)),
            "y": ((c, 0, s), (0, 1, 0), (-s, 0, c)),
            "z": ((c, -s, 0), (s, c, 0), (0, 0, 1)),
        }[axis],
        float,
    )


def angles(m):
    """The angles around x, y and z of a turn made in that order."""
    y = math.asin(max(-1.0, min(1.0, -m[2][0])))
    if abs(math.cos(y)) < 1e-6:
        return [math.degrees(math.atan2(-m[1][2], m[1][1])), math.degrees(y), 0.0]
    return [math.degrees(v) for v in (math.atan2(m[2][1], m[2][2]), y, math.atan2(m[1][0], m[0][0]))]


def towards(angle, pitch=0.0, roll=0.0):
    """The turn of a part whose tip points to `angle` (0 = away from the body, 90 = up), raised by `pitch` off the
    wing towards the viewer and rolled around its own length."""
    return turn("z", angle - 90) @ turn("x", pitch) @ turn("y", roll)


def bezier(points, n):
    """n + 1 places on a smooth curve through the given control points."""
    pts = [np.array(tuple(p) + (0,) * (3 - len(p)), float) for p in points]
    out = []
    for i in range(n + 1):
        t, row = i / n, pts
        while len(row) > 1:
            row = [a + (b - a) * t for a, b in zip(row, row[1:])]
        out.append(row[0])
    return out


class Tile:
    """A picture on the sheet; a live one has a list of frames instead."""

    def __init__(self, frames):
        self.live = isinstance(frames, list)
        self.frames = frames if self.live else [frames]
        self.width, self.height = self.frames[0].size
        self.at = None


class Part:
    __slots__ = ("tile", "rect", "at", "half", "m", "sides", "light")

    def __init__(self, tile, rect, at, size, m, sides, light):
        self.tile, self.rect, self.at, self.half = tile, rect, np.array(at, float), np.array(size, float) / 2
        self.m, self.sides, self.light = m, sides, light


class Wing:
    """The parts of one wing."""

    def __init__(self, seed=1):
        self.parts, self.tiles, self.rnd = [], [], random.Random(seed)

    def tile(self, frames):
        self.tiles.append(Tile(frames))
        return self.tiles[-1]

    def box(self, tile, at, size, m=None, rect=None, sides="nsewud", light=0):
        """A box: its middle, its size (across, along, deep), its turn. rect: the piece of the picture that its two
        broad sides show; the narrow ones repeat the picture's outer pixels."""
        rect = rect or (0, 0, tile.width, tile.height)
        self.parts.append(Part(tile, rect, at, size, np.eye(3) if m is None else m, sides, light))

    def slice(
        self,
        picture,
        at,
        angle,
        thick=0.3,
        pitch=0.0,
        roll=0.0,
        curve=0.0,
        lift=0.0,
        sides="nsewu",
        light=0,
        scale=1.0,
        longest=14,
        thin=0.35,
    ):
        """A shape with one run of pixels in every row (a feather, a blade, a petal), drawn with its tip up: it is cut
        into boxes of equal width, so it has the exact outline of the picture and a real thickness. It starts at `at`
        and points to `angle`; `curve` bends it by that many degrees up to the tip and `lift` raises the tip off the
        wing the same way. Returns where the tip is."""
        tile = picture if isinstance(picture, Tile) else self.tile(picture)
        alpha = np.asarray(tile.frames[0])[..., 3] > 0
        h, w = alpha.shape
        unit = scale / PX
        spine, axis = [np.array(at, float)], []
        for d in range(h):  # from the root to the tip, a pixel at a time
            t = (d + 0.5) / h
            m = towards(angle + curve * t**1.4, pitch + lift * t**1.4, roll)
            axis.append(m)
            spine.append(spine[-1] + m @ (0, unit, 0))
        rows = []
        for y in range(h):
            run = np.flatnonzero(alpha[y])
            rows.append((run[0], run[-1] + 1) if len(run) else None)
        y = 0
        limit = longest if curve or lift else 999
        while y < h:
            end = y + 1
            while end < h and rows[end] == rows[y] and end - y < limit:
                end += 1
            if rows[y]:
                x0, x1 = rows[y]
                near, far = h - end, h - y
                m = axis[(near + far - 1) // 2]
                middle = (spine[near] + spine[far]) / 2 + m @ (((x0 + x1) / 2 - w / 2) * unit, 0, 0)
                over = 0.06 if limit < 999 else 0.0
                wider = y == 0 or rows[y - 1] is None or rows[y - 1][0] > x0 or rows[y - 1][1] < x1
                t = (near + far) / 2 / h
                self.box(
                    tile,
                    middle,
                    ((x1 - x0) * unit, (end - y) * unit + over, thick * (1 - thin * t)),
                    m,
                    (x0, y, x1, end),
                    sides if wider else sides.replace("u", ""),
                    light,
                )
            y = end
        return spine[-1]

    def panel(self, picture, at, m=None, pivot=(0, 0), thick=0.3, light=0, edges=True, scale=1.0, grain=1, sides="ns"):
        """A flat picture of any shape: two broad sides with clear pixels around it and, with `edges`, a rim of narrow
        faces along its outline. `pivot` is the pixel that lies at `at`. grain: outline steps finer than this many
        pixels get no rim of their own."""
        tile = picture if isinstance(picture, Tile) else self.tile(picture)
        m = np.eye(3) if m is None else m
        w, h = tile.width, tile.height
        unit = scale / PX
        at = np.array(at, float)

        def place(x, y):
            return at + m @ ((x - pivot[0]) * unit, (pivot[1] - y) * unit, 0)

        self.box(tile, place(w / 2, h / 2), (w * unit, h * unit, thick), m, None, sides, light)
        if not edges:
            return
        solid = np.pad(np.asarray(tile.frames[0])[..., 3] > 0, 1)
        for side, dx, dy in (("u", 0, -1), ("d", 0, 1), ("w", -1, 0), ("e", 1, 0)):
            open_ = solid[1:-1, 1:-1] & ~solid[1 + dy : h + 1 + dy, 1 + dx : w + 1 + dx]
            lines = open_ if side in "ud" else open_.T
            for i, line in enumerate(lines):
                x = 0
                while x < len(line):
                    if not line[x]:
                        x += 1
                        continue
                    end = x
                    while end < len(line) and line[end]:
                        end += 1
                    if end - x >= grain:
                        r = (x, i, end, i + 1) if side in "ud" else (i, x, i + 1, end)
                        size = ((r[2] - r[0]) * unit, (r[3] - r[1]) * unit, thick)
                        self.box(tile, place((r[0] + r[2]) / 2, (r[1] + r[3]) / 2), size, m, r, side, light)
                    x = end

    def horn(self, picture, points, wide, thin, n=8, flat=1.0, light=0, ribs=False, sides="nsew", bulge=0.0):
        """A bent rod that gets thinner towards its end: a bone, a claw, a vine. The picture runs along it, its root at
        the bottom. ribs: eight edges instead of four."""
        tile = picture if isinstance(picture, Tile) else self.tile(picture)
        spots = bezier(points, n) if len(points) > 2 else [np.array(tuple(p) + (0,) * (3 - len(p)), float) for p in points]
        n = len(spots) - 1
        for i, (a, b) in enumerate(zip(spots, spots[1:])):
            t = i / max(1, n - 1)
            size = wide + (thin - wide) * t + bulge * math.sin(math.pi * t)
            way = b - a
            long = float(np.linalg.norm(way))
            y = way / long
            x = np.cross(y, (0, 0, 1))
            x = x / np.linalg.norm(x) if np.linalg.norm(x) > 1e-3 else np.array((1.0, 0, 0))
            m = np.stack([x, y, np.cross(x, y)], 1)
            top, low = round(tile.height * (1 - (i + 1) / n)), round(tile.height * (1 - i / n))
            for roll in (0, 45) if ribs else (0,):
                k = 0.92 if ribs else 1.0
                self.box(
                    tile,
                    (a + b) / 2,
                    (size * k, long + size * 0.2 - roll * 0.001, size * k * flat),
                    m @ turn("y", roll),
                    (0, top, tile.width, max(low, top + 1)),
                    sides + ("u" if i == n - 1 else ""),
                    light,
                )
        return spots

    def sprite(self, picture, at, m=None, light=15, scale=1.0):
        """A small flat picture around `at`, seen from both sides."""
        tile = picture if isinstance(picture, Tile) else self.tile(picture)
        self.panel(tile, at, m, (tile.width / 2, tile.height / 2), 0.04, light, False, scale)


# ---- from parts to a model --------------------------------------------------------------------------


def _pack(tiles, width):
    """Puts the tiles on a sheet in rows, a clear pixel apart; returns the height they take."""
    x = y = tall = 0
    for tile in sorted(tiles, key=lambda t: (-t.height, -t.width)):
        if x + tile.width + 2 > width:
            x, y, tall = 0, y + tall, 0
        tile.at = (x + 1, y + 1)
        x += tile.width + 2
        tall = max(tall, tile.height + 2)
    return y + tall


def _power(n):
    p = 16
    while p < n:
        p *= 2
    return p


def _draw(tiles, width, height, frame=0):
    sheet = Image.new("RGBA", (width, height), (0, 0, 0, 0))
    for tile in tiles:
        picture = tile.frames[frame % len(tile.frames)]
        x, y = tile.at
        # The outer pixels once more around the picture, so no clear line shows where the game rounds a corner.
        for dx, dy in ((-1, 0), (1, 0), (0, -1), (0, 1)):
            sheet.paste(picture, (x + dx, y + dy), picture)
        sheet.paste(picture, (x, y))
    return sheet


def sheets(wing):
    """The still sheet and the live one (a list of frames) of a wing, either may be None."""
    out = []
    for live in (False, True):
        tiles = [t for t in wing.tiles if t.live == live]
        if not tiles:
            out.append(None)
            continue
        side = 16
        while _pack(tiles, side) > side:
            side *= 2
        tall = side if live or _pack(tiles, side) > side / 2 else side // 2  # frames of a live sheet are square
        frames = max(len(t.frames) for t in tiles)
        assert all(frames % len(t.frames) == 0 for t in tiles), "a live picture would jump at the end of its loop"
        pictures = [_draw(tiles, side, tall, i) for i in range(frames)]
        for tile in tiles:
            tile.sheet = (side, tall)
        out.append(pictures if live else pictures[0])
    return out


SIDES = {"n": "north", "s": "south", "e": "east", "w": "west", "u": "up", "d": "down"}


def _r(values, digits=3):
    return [int(v) if v == int(v) else v for v in (round(float(v), digits) + 0.0 for v in values)]


def elements(wing, mirrored=False):
    """The boxes of the model. Call sheets() first: it gives the pictures their places."""
    out = []
    for part in wing.parts:
        (ox, oy), (sw, sh) = part.tile.at, part.tile.sheet
        x0, y0, x1, y1 = part.rect

        def uv(a, b, c, d, flip):
            if flip:
                a, c = c, a
            return _r(((ox + a) * 16 / sw, (oy + b) * 16 / sh, (ox + c) * 16 / sw, (oy + d) * 16 / sh), 4)

        at, m = part.at, part.m
        if mirrored:
            at = at * (-1, 1, 1)
            f = np.diag((-1.0, 1.0, 1.0))
            m = f @ m @ f
        place = np.array((16 if mirrored else JOINT[0], JOINT[1], JOINT[2])) + at
        faces = {}
        for side in part.sides:
            to = {"e": "w", "w": "e"}.get(side, side) if mirrored else side
            box = {
                "s": (x0, y0, x1, y1, mirrored),
                "n": (x0, y0, x1, y1, not mirrored),
                "e": (x1 - 1, y0, x1, y1, False),
                "w": (x0, y0, x0 + 1, y1, False),
                "u": (x0, y0, x1, y0 + 1, mirrored),
                "d": (x0, y1 - 1, x1, y1, mirrored),
            }[side]
            faces[SIDES[to]] = {"uv": uv(*box), "texture": "#b" if part.tile.live else "#a"}
        e = {"from": _r(place - part.half), "to": _r(place + part.half)}
        around = _r(angles(m), 2)
        if any(around):
            e["rotation"] = {"origin": _r(place), **dict(zip("xyz", around))}
        if part.light:
            e["light_emission"] = part.light
        out.append({**e, "faces": faces})
    return out


def quads(wing):
    return sum(len(p.sides) for p in wing.parts)


# ---- pictures ----------------------------------------------------------------------------------------


def shape(length, width, blunt=0.6, neck=0.5, skew=0.0, neck_at=0.25, power=2.0):
    """The outline of a feather, tip up: for every row the first pixel and the one after the last. blunt: how long the
    rounded end is, in widths; neck: how wide the root is; skew: how far the point leans to the right (-1..1)."""
    w, h = max(3, round(width * PX)), max(4, round(length * PX))
    rows = []
    start = 1 - min(0.9, blunt * w / h)
    for y in range(h):
        t = 1 - (y + 0.5) / h
        half = neck + (1 - neck) * smooth(0, neck_at, t)
        lean = 0.0
        if t > start:
            q = (t - start) / (1 - start)
            half *= max(0.0, 1 - q**power) ** (1 / power)
            lean = skew * q**2 * w * 0.45 * (1 - half * 0.4)
        middle = w / 2 + lean
        a, b = middle - half * w / 2, middle + half * w / 2
        a, b = max(0, round(a)), min(w, round(b))
        if b <= a:
            a = min(w - 1, max(0, int(middle)))
            b = a + 1
        rows.append((a, b))
    return w, h, rows


def feather(
    rnd,
    length,
    width,
    colors,
    shadow,
    light,
    tip=None,
    tip_at=0.8,
    shaft=None,
    blunt=0.7,
    skew=0.3,
    neck=0.5,
    root=0.5,
    contrast=1.0,
    power=2.0,
    slits=2,
    barb=5,
    slant=0.14,
):
    """One feather, tip up. colors: stops from the root to the tip; tip: another colour of the end from `tip_at` on, cut
    off by `slant`; root: how dark the part is that hides under the next row of feathers."""
    w, h, rows = shape(length, width, blunt, neck, skew, power=power)
    image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    px = image.load()
    phase, fall = rnd.randrange(barb), rnd.uniform(0.7, 1.1)
    cuts = [(rnd.uniform(0.35, 0.8), rnd.choice((-1, 1))) for _ in range(slits)]
    tone = rnd.uniform(-0.06, 0.06)
    for y, (a, b) in enumerate(rows):
        t = 1 - (y + 0.5) / h
        axis = (w - 1) / 2 + (((a + b - 1) / 2) - (w - 1) / 2) * 0.85
        half = max(1.0, (b - a) / 2)
        for x in range(a, b):
            s = (x - axis) / half
            color = ramp(colors, t)
            border = tip_at - slant * s * 0.5 + (0.025 if (x + y) % 3 == 0 else 0)
            tipped = tip and t > border
            if tipped:
                color = rgb(tip)
            f = 1.02 + tone - root * (1 - smooth(0.0, 0.55, t))
            f += contrast * (0.14 * -s)  # lit from above: the left side of a feather that
            line = (y - abs(x - axis) * fall + phase) % barb  # points out is its upper one
            if line < 1:
                f -= 0.12 * contrast
            elif line < 2:
                f += 0.07 * contrast
            for at, side in cuts:
                if side * (x - axis) > half * 0.3 and abs((1 - at) * h - y + abs(x - axis) * fall) < 0.7:
                    f -= 0.34 * contrast
            if x == b - 1 or rows[max(0, y - 1)][1] <= x:
                f -= 0.32 * contrast
            elif x == a or rows[max(0, y - 1)][0] > x:
                f += 0.24 * contrast
            if tip and not tipped and t > border - 1.6 / h:  # the shade under the coloured end
                f -= 0.22
            f += rnd.uniform(-0.03, 0.03)
            color = lit(color, f, shadow, light)
            if abs(x - axis) < 0.6 and 0.1 < t < 0.9 and not tipped:
                color = lit(mix(color, shaft or light, 0.35 * (1 - t) + (0.4 if shaft else 0.2)), 1.0, shadow, light)
            px[x, y] = color
    return image


def bar(width, length, colors, shadow, light, rnd, seams=0, edge=0.2, grain=0.05):
    """The picture of a rod or an arm: lit on its left, dark on its right, from the root (below) to the end."""
    image = Image.new("RGBA", (width, length))
    px = image.load()
    for y in range(length):
        for x in range(width):
            s = (x + 0.5) / width * 2 - 1
            f = 1 - 0.28 * s + rnd.uniform(-grain, grain)
            if seams and y % seams == seams - 1:
                f -= 0.35
            elif seams and y % seams == 0:
                f += edge
            px[x, y] = lit(ramp(colors, 1 - (y + 0.5) / length), f, shadow, light)
    return image


def gem(plate, dark, bright, stone, stone_dark, stone_light, size=13):
    """The right half of the jewel between the wings: a rhomb of metal with a cut stone in it."""
    w, h = size // 2 + 1, size
    image, inner = Image.new("RGBA", (w, h), (0, 0, 0, 0)), Image.new("RGBA", (w, h), (0, 0, 0, 0))
    c = size // 2
    for y in range(h):
        for x in range(w):
            d = x + abs(y - c)
            if d <= c:
                metal = bright if y < c and d in (c, c - 1) else dark if d == c or d == c - 3 else plate
                image.putpixel((x, y), rgb(metal) + (255,))
            if d <= c - 4:
                rim = d == c - 4
                color = stone_light if y < c and (x < 2 or rim) else stone_dark if y > c and (rim or x > 1) else stone
                inner.putpixel((x, y), rgb("#ffffff" if (x, y) in ((1, c - 2), (0, c - 2), (1, c - 1)) else color) + (255,))
    return image, inner


def jewel(wing, *colors, size=17, thick=1.2, depth=1.5):
    plate, stone = gem(*colors, size=size)
    wing.panel(plate, (0, 0, depth), None, (0, size / 2), thick)
    wing.panel(stone, (0, 0, depth + 0.25), None, (0, size / 2), thick, 12)


def sparkle(core, arm, frames=8, size=9, phase=0):
    """A four-pointed star that twinkles."""
    out = []
    c = size // 2
    for i in range(frames):
        wave = 0.5 + 0.5 * math.cos(2 * math.pi * (i + phase) / frames)
        reach = 1.2 + (c - 0.8) * wave
        image = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        for y in range(size):
            for x in range(size):
                dx, dy = abs(x - c), abs(y - c)
                if min(dx, dy) == 0 and max(dx, dy) <= reach or dx + dy <= 2 and wave > 0.55 and dx < 2 and dy < 2:
                    far = max(dx, dy) / max(1.0, reach)
                    image.putpixel((x, y), tuple(int(v) for v in mix(core, arm, far * 1.1)) + (255,))
        out.append(image)
    return out


def mask(outline, box, soft=4):
    """The pixels inside an outline given in units. box: left, top, right, bottom of the picture in units (top > bottom)."""
    left, top, right, bottom = box
    w, h = round((right - left) * PX), round((top - bottom) * PX)
    big = Image.new("L", (w * soft, h * soft), 0)
    ImageDraw.Draw(big).polygon([((x - left) * PX * soft, (top - y) * PX * soft) for x, y in outline], fill=255)
    return np.asarray(big.resize((w, h), Image.BOX)) > 127


def curve(points, n=12, closed=True):
    """A soft outline through the given points (Catmull-Rom)."""
    pts = [np.array(p, float) for p in points]
    out = []
    count = len(pts)
    for i in range(count if closed else count - 1):
        p0, p1, p2, p3 = (pts[(i + k) % count] if closed else pts[max(0, min(count - 1, i + k))] for k in (-1, 0, 1, 2))
        for j in range(n):
            t = j / n
            out.append(
                tuple(
                    0.5 * (2 * p1 + (p2 - p0) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t * t + (3 * p1 - p0 - 3 * p2 + p3) * t**3)
                )
            )
    if not closed:
        out.append(tuple(pts[-1]))
    return out


def inside_by(solid, reach=20):
    """How many pixels every solid pixel is away from the edge."""
    out = np.zeros(solid.shape, int)
    left = solid.copy()
    for _ in range(reach):
        out += left
        p = np.pad(left, 1)
        left = left & p[:-2, 1:-1] & p[2:, 1:-1] & p[1:-1, :-2] & p[1:-1, 2:]
    return out


def paint(solid, color):
    """A picture of the solid pixels; color(x, y) gives red, green, blue, or None for a clear one."""
    h, w = solid.shape
    image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    px = image.load()
    for y, x in zip(*np.nonzero(solid)):
        c = color(int(x), int(y))
        if c is not None:
            px[int(x), int(y)] = tuple(int(max(0, min(255, round(v)))) for v in c[:3]) + (255,)
    return image
