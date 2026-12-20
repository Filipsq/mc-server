"""Eggs of the Legendy hatchery: an own model for every egg, ten region families, plus region sigils and banners.

Egg ids are region * 10 + number (the order of Atlas.REGIONS); eggs 2c and 2c + 1 of a region come from one
dungeon and are drawn as a pair, the second one richer. Models keep the ids `mchosting:legendy/egg<id>`.

How an egg is put together (kit in this file, the hundred recipes in legendy_eggs_art.py):
  * a voxel shell drawn on a grid 16 cells tall and 12 or 14 wide, covered with as few boxes as possible; the
    finished model is shrunk by SHRINK, so the shell is 14 px tall (y = 1..15) and 10.5 or 12.25 px wide;
  * one texture per egg (128x64): six flat views of the shell at 2 texels per pixel, painted from a pattern
    that wraps around the egg, and swatches and sprites for the ornaments;
  * decals: pixel art put on one side of the shell; parts of a decal can be lifted, they become thin plates;
  * ornaments: loose boxes (gems, hoops, horns, crystals, crowns) standing on the shell.

Conventions shared with the plugin: the front of an egg looks towards +z in the file (an item display turns it
half a circle), the shell stands on y = 1 and is 14 px tall (y = 1..15) around x = z = 8, so a display scale of
EGG_HEIGHT * 16 / 14 draws an egg EGG_HEIGHT blocks tall and its foot is scale * 7 / 16 below the display. Ornaments
(crowns, horns, hoops) reach a little outside that envelope.

    python3 -c "import generator, legendy_eggs; legendy_eggs.build(generator)"
"""

import math
import os

import numpy as np
from PIL import Image

REGIONS = ("Zielona Dolina", "Złote Wydmy", "Kraina Lodu", "Koralowa Rafa", "Grzybowy Las", "Kuźnia Magmy",
           "Bambusowy Gaj", "Kryształowe Groty", "Wyspy Burz", "Astralne Ruiny")
# The same table as HatcheryDecor.COLOR in the plugin (docs/legendy-wylegarnia.md).
REGION_COLORS = ("4CAF50", "E6B422", "7FD4FF", "FF7FA8", "C0503C", "FF6A1A", "8BC34A", "A46BFF", "4F8DFF", "6A4BD8")
PER_REGION = 10
BASE, TALL = 1, 16          # the shell stands on y = BASE and is drawn TALL grid cells high
SHRINK = 14 / 16            # the drawn egg is shrunk around (8, BASE, 8): the shell is 14 px tall in the model
TEX = 2                     # texels per model pixel
VIEW = 16 * TEX             # one view of the shell is VIEW x VIEW texels
ATLAS = (128, 64)
SWATCH = 8
SIDES = ("south", "east", "north", "west")       # the face that looks out on side k (k * 90 degrees from the front)
LEFTS = ("east", "north", "west", "south")       # the face that looks towards growing angle on side k
COLORS_FILE = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "legendy", "src", "main", "resources",
                           "jajka", "kolory.properties")


def rgb(color):
    if isinstance(color, str):
        return tuple(bytes.fromhex(color.lstrip("#")))
    return tuple(color)


def tone(color, factor):
    """The colour made lighter (factor > 1) or darker."""
    return "%02x%02x%02x" % tuple(max(0, min(255, int(round(v * factor)))) for v in rgb(color))


def mix(a, b, t):
    a, b = rgb(a), rgb(b)
    return "%02x%02x%02x" % tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def noise(i, j, seed=0):
    """A fixed pseudo random number in 0..1 for a pair of whole numbers."""
    n = (int(i) * 374761393 + int(j) * 668265263 + seed * 2147483647) & 0xffffffff
    n = ((n ^ (n >> 13)) * 1274126177) & 0xffffffff
    return ((n ^ (n >> 16)) & 0xffff) / 65535.0


# ---------------------------------------------------------------------------------------------- pixel art


class Art:
    """A small picture for a decal or a sprite: a colour (or nothing) and a lift in pixels for every texel."""

    def __init__(self, w, h):
        self.w, self.h = w, h
        self.pix = [[None] * w for _ in range(h)]
        self.lift = [[0.0] * w for _ in range(h)]
        self.flat = False       # lifted parts form one flat plate instead of following the shell

    @staticmethod
    def of(rows, legend, lift=None):
        """From text: one character per texel, `legend` gives the colours, `lift` the lifted characters."""
        art = Art(max(len(r) for r in rows), len(rows))
        for y, row in enumerate(rows):
            for x, ch in enumerate(row):
                if ch in legend:
                    art.pix[y][x] = legend[ch]
                    if lift and ch in lift:
                        art.lift[y][x] = lift[ch]
        return art

    def dot(self, x, y, color, lift=None):
        x, y = int(math.floor(x)), int(math.floor(y))
        if 0 <= x < self.w and 0 <= y < self.h:
            self.pix[y][x] = color
            if lift is not None:
                self.lift[y][x] = lift
        return self

    def rect(self, x0, y0, x1, y1, color, lift=None):
        for y in range(y0, y1):
            for x in range(x0, x1):
                self.dot(x, y, color, lift)
        return self

    def disc(self, cx, cy, r, color, lift=None, ry=None):
        ry = r if ry is None else ry
        for y in range(self.h):
            for x in range(self.w):
                if ((x + .5 - cx) / r) ** 2 + ((y + .5 - cy) / ry) ** 2 <= 1:
                    self.dot(x, y, color, lift)
        return self

    def ring(self, cx, cy, r, color, width=1.0, lift=None):
        for y in range(self.h):
            for x in range(self.w):
                d = math.hypot(x + .5 - cx, y + .5 - cy)
                if r - width <= d <= r:
                    self.dot(x, y, color, lift)
        return self

    def line(self, x0, y0, x1, y1, color, lift=None, width=1):
        steps = int(max(abs(x1 - x0), abs(y1 - y0)) * 2) + 1
        for i in range(steps + 1):
            t = i / steps
            x, y = x0 + (x1 - x0) * t, y0 + (y1 - y0) * t
            for dx in range(width):
                for dy in range(width):
                    self.dot(x + dx, y + dy, color, lift)
        return self

    def leaf(self, x0, y0, x1, y1, width, color, vein=None, lift=None, edge=None):
        """A leaf from its stalk (x0, y0) to its tip."""
        length = math.hypot(x1 - x0, y1 - y0)
        ax, ay = (x1 - x0) / length, (y1 - y0) / length
        for y in range(self.h):
            for x in range(self.w):
                px, py = x + .5 - x0, y + .5 - y0
                t = (px * ax + py * ay) / length
                side = abs(-px * ay + py * ax)
                if 0 <= t <= 1:
                    half = width * math.sin(math.pi * min(1, t * 1.1 + .05)) ** .75
                    if side <= half:
                        rim = edge and side > half - 1 and half > 1.2
                        self.dot(x, y, edge if rim else color, lift)
        if vein:
            self.line(x0, y0, x0 + (x1 - x0) * .85, y0 + (y1 - y0) * .85, vein, lift)
        return self

    def poly(self, points, color, lift=None):
        for y in range(self.h):
            for x in range(self.w):
                px, py, inside = x + .5, y + .5, False
                for i in range(len(points)):
                    (ax, ay), (bx, by) = points[i], points[i - 1]
                    if (ay > py) != (by > py) and px < (bx - ax) * (py - ay) / (by - ay) + ax:
                        inside = not inside
                if inside:
                    self.dot(x, y, color, lift)
        return self

    def star(self, cx, cy, outer, inner, points, color, lift=None, turn=-90):
        pts = []
        for i in range(points * 2):
            r = outer if i % 2 == 0 else inner
            a = math.radians(turn + i * 180 / points)
            pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
        return self.poly(pts, color, lift)

    def paste(self, other, x, y):
        for j in range(other.h):
            for i in range(other.w):
                if other.pix[j][i] is not None:
                    self.dot(x + i, y + j, other.pix[j][i], other.lift[j][i])
        return self

    def mirror(self):
        """Copies the left half over the right half."""
        for y in range(self.h):
            for x in range(self.w // 2):
                self.pix[y][self.w - 1 - x] = self.pix[y][x]
                self.lift[y][self.w - 1 - x] = self.lift[y][x]
        return self

    def flipped(self):
        out = Art(self.w, self.h)
        for y in range(self.h):
            out.pix[y] = self.pix[y][::-1]
            out.lift[y] = self.lift[y][::-1]
        return out

    def outline(self, color, lift=None):
        """A rim of one texel around everything drawn so far."""
        todo = []
        for y in range(self.h):
            for x in range(self.w):
                if self.pix[y][x] is None and any(
                        0 <= x + dx < self.w and 0 <= y + dy < self.h and self.pix[y + dy][x + dx] is not None
                        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                    todo.append((x, y))
        for x, y in todo:
            self.dot(x, y, color, lift)
        return self

    def raise_all(self, lift):
        for y in range(self.h):
            for x in range(self.w):
                if self.pix[y][x] is not None:
                    self.lift[y][x] = lift
        return self

    def image(self):
        out = Image.new("RGBA", (self.w, self.h), (0, 0, 0, 0))
        for y in range(self.h):
            for x in range(self.w):
                if self.pix[y][x] is not None:
                    out.putpixel((x, y), rgb(self.pix[y][x]) + (255,))
        return out


# ---------------------------------------------------------------------------------------------- patterns
# A pattern is a function (angle in degrees from the front, row in texels from the top) -> colour or None.


def layers(*fns):
    """The first layer that answers wins."""
    def pattern(th, v):
        for fn in fns:
            color = fn(th, v)
            if color is not None:
                return color
        return "ff00ff"
    return pattern


def plain(color):
    return lambda th, v: color


def mottled(colors, seed=0, cell=2, weights=None):
    """Voxel sized patches picked from a few close colours."""
    total = weights or [1] * len(colors)

    def pattern(th, v):
        n = noise(int(th / 360 * 88) // cell, int(v) // cell, seed) * sum(total)
        for color, w in zip(colors, total):
            n -= w
            if n <= 0:
                return color
        return colors[-1]
    return pattern


def fade(top, bottom, seed=0, steps=5):
    """From one colour at the top to another at the bottom, in dithered steps."""
    def pattern(th, v):
        t = v / 32 + (noise(int(th / 360 * 88), int(v), seed) - .5) * .12
        t = round(max(0, min(1, t)) * steps) / steps
        return mix(top, bottom, t)
    return pattern


def band(v0, v1, color):
    return lambda th, v: color if v0 <= v < v1 else None


def wave(center, half, color, n=4, amp=2.0, phase=0.0, zigzag=False):
    """A band that goes up and down n times around the egg."""
    def pattern(th, v):
        t = (th / 360 * n + phase) % 1
        off = (abs(t * 2 - 1) * 2 - 1) if zigzag else math.sin(t * 2 * math.pi)
        return color if abs(v - (center + amp * off)) <= half else None
    return pattern


def above(edge, color, n=0, amp=0.0, phase=0.0, seed=None, drip=0.0):
    """Everything above a wavy (or dripping) edge."""
    def pattern(th, v):
        e = edge
        if n:
            e += amp * math.sin((th / 360 * n + phase) * 2 * math.pi)
        if seed is not None:
            k = int(th / 360 * 22)
            e += drip * noise(k, 7, seed) ** 2
        return color if v < e else None
    return pattern


def below(edge, color, n=0, amp=0.0, phase=0.0, seed=None, drip=0.0):
    up = above(edge, color, n, amp, phase, seed, -drip)
    return lambda th, v: None if up(th, v) is not None else color


def stripes(n, duty, color, phase=0.0, v0=0, v1=32):
    """Upright stripes, n around the egg."""
    def pattern(th, v):
        return color if v0 <= v < v1 and (th / 360 * n + phase) % 1 < duty else None
    return pattern


def spots(n, step, radius, color, seed=0, chance=1.0, v0=0, v1=32, jitter=.25, inner=None):
    """Round spots on a brick grid: n around the egg, a row every `step` texels."""
    def pattern(th, v):
        if not v0 <= v < v1:
            return None
        row = int(v // step)
        s = (th / 360 * n + (.5 if row % 2 else 0)) % n
        col = int(s)
        if noise(col, row, seed) > chance:
            return None
        cx = col + .5 + (noise(col, row, seed + 1) - .5) * jitter
        cy = row * step + step / 2 + (noise(col, row, seed + 2) - .5) * jitter * step
        d = math.hypot((s - cx) * 88 / n, v - cy)
        if inner and d <= radius * .45:
            return inner
        return color if d <= radius else None
    return pattern


def scales(n, step, color, v0=0, v1=32):
    """The dark lower rim of fish scales."""
    def pattern(th, v):
        if not v0 <= v < v1:
            return None
        row = int(v // step)
        s = (th / 360 * n + (.5 if row % 2 else 0)) % 1
        y = (v % step) / step
        arc = 1 - (abs(s * 2 - 1)) ** 2
        return color if abs(y - arc * .8 - .1) < 1 / step * .6 else None
    return pattern


def cracks(color, seed=0, n=9, v0=2, v1=30, width=.9, glow=None):
    """Jagged lines running down the shell."""
    lines = []
    for k in range(n):
        th = (k + noise(k, 1, seed)) * 360 / n
        pts, v = [], v0 + noise(k, 2, seed) * 8
        end = v + 8 + noise(k, 3, seed) * (v1 - v0 - 8)
        while v < min(end, v1):
            pts.append((th, v))
            th += (noise(k, int(v), seed + 5) - .5) * 26
            v += 2 + noise(k, int(v), seed + 6) * 2
        lines.append(pts)

    def pattern(th, v):
        for pts in lines:
            for (a0, v0_), (a1, v1_) in zip(pts, pts[1:]):
                if v0_ <= v <= v1_:
                    t = (v - v0_) / max(.01, v1_ - v0_)
                    a = a0 + (a1 - a0) * t
                    d = abs((th - a + 180) % 360 - 180) / 360 * 88
                    if d <= width:
                        return glow if glow and d <= width * .45 else color
        return None
    return pattern


def facets(colors, n=8, step=8, seed=0):
    """Triangles like a cut stone."""
    def pattern(th, v):
        row = int(v // step)
        s = (th / 360 * n + (.5 if row % 2 else 0)) % n
        col, f = int(s), s % 1
        y = (v % step) / step
        up = y > abs(f * 2 - 1)
        return colors[int(noise(col * 2 + up, row, seed) * len(colors)) % len(colors)]
    return pattern


def sprinkle(color, chance, seed=0, v0=0, v1=32):
    """Single texels here and there."""
    def pattern(th, v):
        if v0 <= v < v1 and noise(int(th / 360 * 88), int(v), seed) < chance:
            return color
        return None
    return pattern


# ---------------------------------------------------------------------------------------------- the egg


def profile(radius, widest=.4, top=2.0, round_=2.0):
    """The radius of the shell at a height (model y), as a smooth curve."""
    def r(y):
        t = (y - BASE) / TALL
        if t <= 0 or t >= 1:
            return 0.0
        if t < widest:
            return radius * (1 - ((widest - t) / widest) ** 2.6) ** .5
        return radius * (1 - ((t - widest) / (1 - widest)) ** top) ** (1 / round_)
    return r


def _cover(occ):
    """Boxes that fill the voxels, as few as a greedy pick finds: (x0, y0, z0, x1, y1, z1)."""
    found = set()
    for y in range(16):
        layer = occ[:, y, :]
        for z in range(16):
            xs = np.where(layer[:, z])[0]
            if not len(xs):
                continue
            x0, x1 = int(xs.min()), int(xs.max()) + 1
            z0, z1 = z, z + 1
            while z0 > 0 and layer[x0:x1, z0 - 1].all():
                z0 -= 1
            while z1 < 16 and layer[x0:x1, z1].all():
                z1 += 1
            y0, y1 = y, y + 1
            while y0 > 0 and occ[x0:x1, y0 - 1, z0:z1].all():
                y0 -= 1
            while y1 < 16 and occ[x0:x1, y1, z0:z1].all():
                y1 += 1
            found.add((x0, y0, z0, x1, y1, z1))
    order = sorted(found, key=lambda b: -(b[3] - b[0]) * (b[4] - b[1]) * (b[5] - b[2]))
    count = np.zeros(occ.shape, int)
    kept = []
    for b in order:
        if (count[b[0]:b[3], b[1]:b[4], b[2]:b[5]] == 0).any():
            kept.append(b)
            count[b[0]:b[3], b[1]:b[4], b[2]:b[5]] += 1
    for b in list(reversed(kept)):
        if (count[b[0]:b[3], b[1]:b[4], b[2]:b[5]] > 1).all():
            kept.remove(b)
            count[b[0]:b[3], b[1]:b[4], b[2]:b[5]] -= 1
    return kept


def _rects(mask):
    """Rectangles (x0, y0, x1, y1) that together cover exactly the set cells of the mask."""
    left = mask.copy()
    out = []
    h, w = mask.shape
    while left.any():
        best, heights = None, np.zeros(w, int)
        for y in range(h):
            heights = np.where(left[y], heights + 1, 0)
            for x in range(w):
                if not heights[x]:
                    continue
                low = heights[x]
                for x1 in range(x, w):
                    if not heights[x1]:
                        break
                    low = min(low, heights[x1])
                    area = low * (x1 - x + 1)
                    if best is None or area > best[0]:
                        best = (area, x, y - low + 1, x1 + 1, y + 1)
        _, x0, y0, x1, y1 = best
        # Grow over cells already covered: fewer, larger boxes.
        while x0 > 0 and mask[y0:y1, x0 - 1].all():
            x0 -= 1
        while x1 < w and mask[y0:y1, x1].all():
            x1 += 1
        while y0 > 0 and mask[y0 - 1, x0:x1].all():
            y0 -= 1
        while y1 < h and mask[y1, x0:x1].all():
            y1 += 1
        left[y0:y1, x0:x1] = False
        out.append((x0, y0, x1, y1))
    return out


class Egg:
    def __init__(self, number, radius=7.0, widest=.4, top=2.0, round_=2.0):
        self.number = number
        self.curve = profile(radius, widest, top, round_)
        self.occ = np.zeros((16, 16, 16), bool)
        for y in range(TALL):
            r = self.curve(BASE + y + .5) + .2
            for x in range(16):
                for z in range(16):
                    self.occ[x, y, z] = math.hypot(x + .5 - 8, z + .5 - 8) <= r
        # The shell seen from side k: [across, height, depth], depth 15 is the outermost cell.
        self.local = (self.occ, self.occ.transpose(2, 1, 0)[::-1], self.occ[::-1, :, ::-1],
                      self.occ.transpose(2, 1, 0)[:, :, ::-1])
        self.depth = [self._depth(k) for k in range(4)]
        self.pattern = plain("cccccc")
        self.decals = []        # (side, art, x, y) with x, y the top left texel in the view
        self.loose = []         # ornament boxes: dict(from, to, color, glow, rotation, sprite)
        self.swatches = {}
        self.sprites = []
        self.shards = None
        self.seed = number * 17 + 3

    def _depth(self, k):
        """For every texel of side view k: how far the shell reaches from the egg's axis (pixels), -1 for none."""
        occ = self.local[k]
        out = np.full((VIEW, VIEW), -1.0)
        for h in range(VIEW):
            for v in range(VIEW):
                column = occ[h // TEX, 15 - v // TEX, :]
                hit = np.where(column)[0]
                if len(hit):
                    out[v, h] = hit.max() + 1 - 8
        return out

    # ------------------------------------------------------------------ where the shell is

    def surf(self, phi, y):
        """How far the shell reaches from the axis in direction phi (degrees from the front) at height y."""
        a = math.radians(phi)
        r = 9.0
        while r > 0:
            x, z = 8 + math.sin(a) * r, 8 + math.cos(a) * r
            iy = int(math.floor(y - BASE))
            if 0 <= iy < 16 and 0 <= int(x) < 16 and 0 <= int(z) < 16 and self.occ[int(x), iy, int(z)]:
                return r
            r -= .25
        return 0.0

    def face(self, y, lat=0.0, side=0):
        """The depth of the shell's flat step on a side, at a height and a sideways offset."""
        h = int(min(VIEW - 1, max(0, (lat + 8) * TEX)))
        v = int(min(VIEW - 1, max(0, (BASE + TALL - y) * TEX)))
        return max(0.0, self.depth[side][v, h])

    # ------------------------------------------------------------------ painting

    def paint(self, *fns):
        self.pattern = layers(*fns)
        return self

    def decal(self, art, side=0, x=None, y=0, cx=None, cy=None, flat=None):
        """Puts a picture on a side of the shell; by its centre (cx, cy) or its top left texel.

        flat: the lifted parts make one flat plate (cheap for thin lines) instead of following the shell.
        """
        if flat is not None:
            art.flat = flat
        if cx is not None:
            x = int(round(cx - art.w / 2))
        if cy is not None:
            y = int(round(cy - art.h / 2))
        self.decals.append((side, art, VIEW // 2 - art.w // 2 if x is None else x, y))
        return self

    # ------------------------------------------------------------------ ornaments

    def box(self, x, y, z, w, h, d, color, glow=False, rotation=None, sprite=None, faces=None):
        """A loose box in centred coordinates (x and z from the egg's axis)."""
        self.loose.append(dict(lo=[8 + x, y, 8 + z], hi=[8 + x + w, y + h, 8 + z + d], color=color, glow=glow,
                               rotation=rotation, sprite=sprite, faces=faces))
        return self

    def orn(self, phi, lat0, lat1, y0, y1, r0, r1, color, glow=False, sprite=None, tilt=None):
        """A box in the frame of direction phi (a multiple of 22.5): sideways, height, distance from the axis."""
        k = int(math.floor(phi / 90 + .5)) % 4
        rest = ((phi - k * 90 + 180) % 360) - 180
        if k == 0:
            x0, x1, z0, z1 = lat0, lat1, r0, r1
        elif k == 1:
            x0, x1, z0, z1 = r0, r1, -lat1, -lat0
        elif k == 2:
            x0, x1, z0, z1 = -lat1, -lat0, -r1, -r0
        else:
            x0, x1, z0, z1 = -r1, -r0, lat0, lat1
        rotation = None
        if abs(rest) > .01:
            rotation = {"axis": "y", "angle": rest, "origin": [8, 8, 8]}
        elif tilt:
            rotation = tilt
        faces = {"out": SIDES[k]} if sprite else None
        self.box(x0, y0, z0, x1 - x0, y1 - y0, z1 - z0, color, glow, rotation, sprite, faces)
        return self

    def stud(self, phi, y, color, w=1.0, h=1.0, out=.5, lat=0.0, glow=False, sink=.5):
        r = self.surf(phi, y) if phi % 90 else self.face(y, lat, int(phi // 90) % 4)
        return self.orn(phi, lat - w / 2, lat + w / 2, y - h / 2, y + h / 2, r - sink, r + out, color, glow)

    def gem(self, phi, y, color, w=2.0, h=2.0, out=.6, lat=0.0, rim=None):
        """A cut stone on the shell: an optional setting, the stone and a lighter facet."""
        if rim:
            self.stud(phi, y, rim, w + 1, h + 1, out * .5, lat)
        self.stud(phi, y, color, w, h, out, lat, glow=True)
        self.stud(phi, y + h * .12, tone(color, 1.35), max(.5, w - 1), max(.5, h - 1), out + .35, lat, glow=True)
        return self

    def hoop(self, y, color, thick=1.0, tall=1.0, gap=0.0, r=None, glow=False, corner=None):
        """An eight sided hoop around the shell at a height."""
        if r is None:
            r = max(self.surf(a, y) for a in (0, 45, 90)) + gap
        half = (r + thick) * math.tan(math.radians(22.5))
        for i in range(8):
            c = corner if corner and i % 2 else color
            self.orn(i * 45, -half, half, y - tall / 2, y + tall / 2, r - .6, r + thick, c, glow)
        return self

    def spike(self, phi, y, length, color, w=1.0, h=1.0, glow=False, lat=0.0):
        r = self.surf(phi, y)
        self.orn(phi, lat - w / 2, lat + w / 2, y - h / 2, y + h / 2, r - .5, r + length * .6, color, glow)
        if w > 1:
            self.orn(phi, lat - w / 2 + .5, lat + w / 2 - .5, y - h / 2 + .25, y + h / 2 - .25, r, r + length,
                     tone(color, 1.2), glow)
        return self

    def crystal(self, phi, y, height, color, w=1.5, out=.8, glow=True, tip=None):
        """An upright crystal standing on the shell's shoulder."""
        r = self.surf(phi, y) + out
        self.orn(phi, -w / 2, w / 2, y, y + height * .7, r - w, r, color, glow)
        self.orn(phi, -w / 2 + .4, w / 2 - .4, y + height * .7, y + height, r - w + .4, r - .4,
                 tip or tone(color, 1.3), glow)
        return self

    def horn(self, sign, y, color, tip=None, size=1.0, lean=22.5):
        """A horn on the left (sign -1) or right shoulder, bent up."""
        r = self.surf(90, y)
        x = lambda a, w: (sign * a if sign > 0 else -a - w)  # noqa: E731
        turn = {"axis": "z", "angle": -sign * lean, "origin": [8 + sign * r, y, 8]}
        self.box(x(r - 1, 3 * size), y - 1, -1, 3 * size, 2, 2, color, rotation=turn)
        self.box(x(r + 2 * size - .5, 2), y, -1, 2, 2 * size + 1, 2, color, rotation=turn)
        self.box(x(r + 2 * size, 1), y + 2 * size + 1, -.5, 1, 1.5 * size, 1, tip or tone(color, 1.3), rotation=turn)
        return self

    def top(self, w, h, color, d=None, y=None, glow=False, x=0.0, z=0.0, sprite=None, faces=None):
        """A box standing on the crown of the egg, centred."""
        d = w if d is None else d
        y = BASE + TALL if y is None else y
        return self.box(x - w / 2, y, z - d / 2, w, h, d, color, glow, None, sprite, faces)

    def disk(self, y, r, h, color, glow=False):
        """A chunky round slab centred on the axis (three boxes)."""
        a, b = round(r * .45 * 2) / 2, round(r * .78 * 2) / 2
        self.box(-r, y, -a, 2 * r, h, 2 * a, color, glow)
        self.box(-a, y, -r, 2 * a, h, 2 * r, color, glow)
        self.box(-b, y, -b, 2 * b, h, 2 * b, color, glow)
        return self

    def tilted_ring(self, y, r, color, axis="z", angle=22.5, thick=1.0, tall=1.0, glow=False, corner=None):
        """A square ring with cut corners around the egg, leaning around one axis."""
        turn = {"axis": axis, "angle": angle, "origin": [8, y, 8]}
        a = r * .62
        for sx, sz in ((0, 1), (0, -1), (1, 0), (-1, 0)):
            if sx:
                x0 = r - thick if sx > 0 else -r
                self.box(x0, y - tall / 2, -a, thick, tall, 2 * a, color, glow, turn)
            else:
                z0 = r - thick if sz > 0 else -r
                self.box(-a, y - tall / 2, z0, 2 * a, tall, thick, color, glow, turn)
        c = corner or color
        for sx in (-1, 1):
            for sz in (-1, 1):
                side = r - a - thick * .6 + .2
                self.box(a - .2 if sx > 0 else -r + thick * .6, y - tall / 2,
                         a - .2 if sz > 0 else -r + thick * .6, side, tall, side, c, glow, turn)
        return self

    def orbit(self, y, r, color, amp=1.5, phase=0.0, thick=1.2, tall=1.0, glow=False, corner=None):
        """A ring around the egg that leans: eight pieces, each a step higher or lower than its neighbour."""
        half = (r + thick) * math.tan(math.radians(22.5))
        for i in range(8):
            lift = amp * math.sin(math.radians(i * 45 + phase))
            c = corner if corner and i % 2 else color
            self.orn(i * 45, -half, half, y + lift - tall / 2, y + lift + tall / 2, r, r + thick, c, glow)
        return self

    def shroom(self, phi, y, color, size=1.0, stem="efe3c8", dots=None, glow=False):
        """A little mushroom growing out of the shell, standing upright."""
        r = self.surf(phi, y) + .3 * size
        self.orn(phi, -.5 * size, .5 * size, y, y + 1.6 * size, r - size, r, stem)
        self.orn(phi, -1.5 * size, 1.5 * size, y + 1.6 * size, y + 2.6 * size, r - 2 * size, r + size, color, glow)
        self.orn(phi, -size, size, y + 2.6 * size, y + 3.2 * size, r - 1.5 * size, r + .5 * size,
                 dots or tone(color, 1.2), glow)
        return self

    # ------------------------------------------------------------------ writing

    def _swatch(self, color):
        if color not in self.swatches:
            self.swatches[color] = len(self.swatches)
        return self.swatches[color]

    def _sample(self, k, h, v):
        """The angle and row of the pattern for a texel of side view k."""
        d = self.depth[k][v, h]
        lat = (h + .5) / TEX - 8
        th = (math.degrees(math.atan2(lat, max(.5, d))) + k * 90) % 360
        return th, v + .5

    def _views(self):
        """Paints the six views: the wrapped pattern, then the decals; returns pictures and lift maps."""
        base = [[None] * VIEW for _ in range(VIEW)]
        views = {}
        lifts = {}
        for k, name in enumerate(SIDES):
            img = [row[:] for row in base]
            for v in range(VIEW):
                for h in range(VIEW):
                    if self.depth[k][v, h] >= 0:
                        img[v][h] = self.pattern(*self._sample(k, h, v))
            views[name] = img
            lifts[name] = np.zeros((VIEW, VIEW))
        for name in ("up", "down"):
            img = [row[:] for row in base]
            for vt in range(VIEW):
                for ut in range(VIEW):
                    x = (ut + .5) / TEX
                    z = (vt + .5) / TEX if name == "up" else 16 - (vt + .5) / TEX
                    column = np.where(self.occ[int(x), :, int(z)])[0]
                    if not len(column):
                        continue
                    rho = math.hypot(x - 8, z - 8)
                    th = math.degrees(math.atan2(x - 8, z - 8)) % 360
                    if name == "up":
                        ledge = BASE + column.max() + 1
                        lo, hi = ledge, BASE + TALL
                        for _ in range(18):          # the height at which the smooth curve has this radius
                            mid = (lo + hi) / 2
                            lo, hi = (mid, hi) if self.curve(mid) > rho else (lo, mid)
                        yv = min(ledge + .49, max(ledge - .5, lo))
                    else:
                        yv = BASE + .25
                    img[vt][ut] = self.pattern(th, (BASE + TALL - yv) * TEX)
            views[name] = img
        for side, art, x0, y0 in self.decals:
            name = "up" if side == "top" else SIDES[side]
            for j in range(art.h):
                for i in range(art.w):
                    h, v = x0 + i, y0 + j
                    if art.pix[j][i] is None or not (0 <= h < VIEW and 0 <= v < VIEW) or views[name][v][h] is None:
                        continue
                    views[name][v][h] = art.pix[j][i]
                    if name != "up":
                        lifts[name][v, h] = art.lift[j][i] + (100 if art.flat and art.lift[j][i] else 0)
        return views, lifts

    def _texture(self, views):
        atlas = Image.new("RGBA", ATLAS, (0, 0, 0, 0))
        fill = rgb(self.pattern(0, 16))
        for n, name in enumerate(SIDES + ("up", "down")):
            ox, oy = (n % 3) * VIEW, (n // 3) * VIEW
            for v in range(VIEW):
                for h in range(VIEW):
                    color = views[name][v][h]
                    c = rgb(color) if color else fill
                    # Shading painted in: voxel sized grain, lighter towards the crown, darker at the foot.
                    grain = 1 + (noise((ox + h) // TEX, (oy + v) // TEX, self.seed) - .5) * .09 \
                        + (noise(ox + h, oy + v, self.seed + 1) - .5) * .05
                    if name in SIDES:
                        grain *= 1.07 - .16 * (v / VIEW) ** 1.5
                    elif name == "up":
                        grain *= 1.06
                    atlas.putpixel((ox + h, oy + v), tuple(max(0, min(255, int(x * grain))) for x in c) + (255,))
        return atlas

    def _slot(self, index):
        return 3 * VIEW + (index % 4) * SWATCH, (index // 4) * SWATCH

    def _uv(self, x0, y0, x1, y1):
        return [round(x0 / ATLAS[0] * 16, 4), round(y0 / ATLAS[1] * 16, 4),
                round(x1 / ATLAS[0] * 16, 4), round(y1 / ATLAS[1] * 16, 4)]

    def _view_uv(self, name, h0, v0, h1, v1):
        n = (SIDES + ("up", "down")).index(name)
        ox, oy = (n % 3) * VIEW, (n // 3) * VIEW
        return self._uv(ox + h0, oy + v0, ox + h1, oy + v1)

    def _shell_elements(self):
        elements = []
        for x0, y0, z0, x1, y1, z1 in _cover(self.occ):
            faces = {}

            def open_(sl):
                return sl.size == 0 or not sl.all()
            top, bottom = BASE + TALL - y1, BASE + TALL - y0     # rows from the top, in pixels
            if open_(self.occ[x0:x1, y0:y1, z1:z1 + 1]):
                faces["south"] = self._view_uv("south", x0 * TEX, (top - BASE) * TEX, x1 * TEX, (bottom - BASE) * TEX)
            if open_(self.occ[x0:x1, y0:y1, z0 - 1:z0] if z0 else np.zeros(0)):
                faces["north"] = self._view_uv("north", (16 - x1) * TEX, (top - BASE) * TEX, (16 - x0) * TEX,
                                               (bottom - BASE) * TEX)
            if open_(self.occ[x1:x1 + 1, y0:y1, z0:z1]):
                faces["east"] = self._view_uv("east", (16 - z1) * TEX, (top - BASE) * TEX, (16 - z0) * TEX,
                                              (bottom - BASE) * TEX)
            if open_(self.occ[x0 - 1:x0, y0:y1, z0:z1] if x0 else np.zeros(0)):
                faces["west"] = self._view_uv("west", z0 * TEX, (top - BASE) * TEX, z1 * TEX, (bottom - BASE) * TEX)
            if open_(self.occ[x0:x1, y1:y1 + 1, z0:z1]):
                faces["up"] = self._view_uv("up", x0 * TEX, z0 * TEX, x1 * TEX, z1 * TEX)
            if open_(self.occ[x0:x1, y0 - 1:y0, z0:z1] if y0 else np.zeros(0)):
                faces["down"] = self._view_uv("down", x0 * TEX, (16 - z1) * TEX, x1 * TEX, (16 - z0) * TEX)
            elements.append({"from": [x0, BASE + y0, z0], "to": [x1, BASE + y1, z1],
                             "faces": {f: {"texture": "#t", "uv": uv} for f, uv in faces.items()}})
        return elements

    def _plates(self, views, lifts):
        """Lifted parts of the decals as thin boxes that carry the same picture."""
        elements = []
        for k, name in enumerate(SIDES):
            lift, depth, img = lifts[name], self.depth[k], views[name]
            # A lift of 100 and more marks a flat plate (one front plane); otherwise the plate follows the shell.
            groups = []
            for level in sorted(set(lift[lift > 0].tolist())):
                if level >= 100:
                    mask = lift == level
                    groups.append((mask, depth[mask].max() + level - 100))
                else:
                    for d in sorted(set(depth[lift == level].tolist())):
                        groups.append(((lift == level) & (depth == d), d + level))
            for mask, front in groups:
                for h0, v0, h1, v1 in _rects(mask):
                    back = max(0.0, depth[v0:v1, h0:h1].min() - 1)

                    def texel(cells):
                        # The most common colour along an edge paints the plate's side.
                        tally = {}
                        for h, v in cells:
                            tally.setdefault(img[v][h], []).append((h, v))
                        h, v = max(tally.values(), key=len)[0]
                        return self._view_uv(name, h + .1, v + .1, h + .9, v + .9)
                    rows, cols = range(v0, v1), range(h0, h1)
                    faces = {
                        SIDES[k]: self._view_uv(name, h0, v0, h1, v1),
                        LEFTS[k]: texel([(h1 - 1, v) for v in rows]),
                        LEFTS[(k + 2) % 4]: texel([(h0, v) for v in rows]),
                        "up": texel([(h, v0) for h in cols]),
                        "down": texel([(h, v1 - 1) for h in cols]),
                    }
                    lat0, lat1 = h0 / TEX - 8, h1 / TEX - 8
                    y0, y1 = BASE + TALL - v1 / TEX, BASE + TALL - v0 / TEX
                    if k == 0:
                        lo, hi = [8 + lat0, y0, 8 + back], [8 + lat1, y1, 8 + front]
                    elif k == 1:
                        lo, hi = [8 + back, y0, 8 - lat1], [8 + front, y1, 8 - lat0]
                    elif k == 2:
                        lo, hi = [8 - lat1, y0, 8 - front], [8 - lat0, y1, 8 - back]
                    else:
                        lo, hi = [8 - front, y0, 8 + lat0], [8 - back, y1, 8 + lat1]
                    elements.append({"from": lo, "to": hi,
                                     "faces": {f: {"texture": "#t", "uv": uv} for f, uv in faces.items()}})
        return elements

    def _loose_elements(self, atlas):
        elements = []
        cursor = [None]

        def sprite_uv(art):
            for known, uv in self.sprites:
                if known is art:
                    return uv
            # Sprites fill whole swatch slots from the end of the swatch area.
            cols, rows = -(-art.w // SWATCH), -(-art.h // SWATCH)
            if cursor[0] is None:
                cursor[0] = [0, ATLAS[1] // SWATCH, 0]       # x in slots, y in slots (bottom up), row height
            cx, cy, rh = cursor[0]
            if cx + cols > 4:
                cx, cy, rh = 0, cy - rh, 0
            x, y = 3 * VIEW + cx * SWATCH, (cy - rows) * SWATCH
            cursor[0] = [cx + cols, cy, max(rh, rows)]
            self._sprite_floor = min(getattr(self, "_sprite_floor", ATLAS[1]), y)
            atlas.alpha_composite(art.image(), (x, y))
            uv = self._uv(x, y, x + art.w, y + art.h)
            self.sprites.append((art, uv))
            return uv

        for b in self.loose:
            lo, hi = b["lo"], b["hi"]
            size = [hi[i] - lo[i] for i in range(3)]
            assert min(size) > 0, (self.number, b)
            sx, sy = self._slot(self._swatch(b["color"]))
            spans = {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}
            faces = {}
            for f, (a, c) in spans.items():
                w = min(SWATCH, max(1, round(size[a] * TEX)))
                h = min(SWATCH, max(1, round(size[c] * TEX)))
                faces[f] = {"texture": "#t", "uv": self._uv(sx, sy, sx + w, sy + h)}
            if b["sprite"] is not None:
                uv = sprite_uv(b["sprite"])
                for f in (b["faces"] or {"out": "south"}).values():
                    faces[f] = {"texture": "#t", "uv": uv}
            # A hair larger than drawn, so an ornament never lies in the plane of the shell.
            e = {"from": [round(v - .01, 3) for v in lo], "to": [round(v + .01, 3) for v in hi], "faces": faces}
            if b["rotation"]:
                e["rotation"] = b["rotation"]
            if b["glow"]:
                e["light_emission"] = 12
            elements.append(e)
        for color, index in self.swatches.items():
            sx, sy = self._slot(index)
            assert sy + SWATCH <= getattr(self, "_sprite_floor", ATLAS[1]), ("too many colours", self.number)
            for j in range(SWATCH):
                for i in range(SWATCH):
                    grain = 1 + (noise(i // 2, j // 2, self.seed + index) - .5) * .1 \
                        + (noise(i, j, self.seed + index + 9) - .5) * .05 + .05 - .1 * j / SWATCH
                    atlas.putpixel((sx + i, sy + j),
                                   tuple(max(0, min(255, int(x * grain))) for x in rgb(color)) + (255,))
        return elements

    def build(self):
        """The model's elements and its texture."""
        views, lifts = self._views()
        atlas = self._texture(views)
        elements = self._shell_elements() + self._plates(views, lifts) + self._loose_elements(atlas)
        foot = (8, BASE, 8)
        for e in elements:
            e["from"] = [round((float(v) - foot[a]) * SHRINK + foot[a], 3) for a, v in enumerate(e["from"])]
            e["to"] = [round((float(v) - foot[a]) * SHRINK + foot[a], 3) for a, v in enumerate(e["to"])]
            if "rotation" in e:
                e["rotation"] = dict(e["rotation"], origin=[round((float(v) - foot[a]) * SHRINK + foot[a], 3)
                                                            for a, v in enumerate(e["rotation"]["origin"])])
            for v in e["from"] + e["to"]:
                assert -16 <= v <= 32, (self.number, e)
        return elements, atlas


# ---------------------------------------------------------------------------------------------- display


def _turn(axis, degrees):
    a = math.radians(degrees)
    c, s = math.cos(a), math.sin(a)
    if axis == "x":
        return np.array([[1, 0, 0], [0, c, -s], [0, s, c]])
    if axis == "y":
        return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])
    return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])


def corners(elements):
    """Every corner of every element, with the element's own rotation applied."""
    out = []
    for e in elements:
        lo, hi = np.array(e["from"], float), np.array(e["to"], float)
        turn, origin = np.eye(3), np.zeros(3)
        if "rotation" in e:
            turn = _turn(e["rotation"]["axis"], e["rotation"]["angle"])
            origin = np.array(e["rotation"]["origin"], float)
        for i in range(8):
            p = np.array([(hi if i >> a & 1 else lo)[a] for a in range(3)])
            out.append(turn @ (p - origin) + origin)
    return np.array(out)


GUI_TURN = (15, 30, 0)


def gui_display(elements, fill=15.0, angles=GUI_TURN):
    """The inventory pose: turned a little, as large as the slot allows and centred in it."""
    turn = _turn("x", angles[0]) @ _turn("y", angles[1])
    pts = (corners(elements) - 8) @ turn.T
    lo, hi = pts.min(axis=0), pts.max(axis=0)
    scale = min(fill / (hi[0] - lo[0]), fill / (hi[1] - lo[1]))
    cx, cy = (lo[0] + hi[0]) / 2 * scale, (lo[1] + hi[1]) / 2 * scale
    return {"rotation": list(angles), "translation": [round(-cx, 2), round(-cy, 2), 0],
            "scale": [round(scale, 3)] * 3}


# ---------------------------------------------------------------------------------------------- output


def eggs(g, only=None):
    import legendy_eggs_art as art
    lines = ["# Shell shard colours of every egg for the hatch animation (generated by resourcepack/legendy_eggs.py).",
             "# egg id=#main,#second,#accent"]
    report = []
    for number in range(len(art.RECIPES) * PER_REGION):
        if only is not None and number not in only:
            continue
        egg = art.make(number)
        elements, atlas = egg.build()
        key = "egg" + str(number)
        g.save(atlas, "textures", "item", "legendy", "jajka", key + ".png")
        model = {"textures": {"t": "mchosting:item/legendy/jajka/" + key, "particle": "mchosting:item/legendy/jajka/"
                              + key},
                 "elements": elements,
                 # No fixed or head pose on purpose: item displays show the model as it is in the file, so the
                 # size convention above holds whatever transform the plugin picks.
                 "display": {"gui": gui_display(elements),
                             "ground": {"translation": [0, 2, 0], "scale": [.5, .5, .5]}}}
        g.write_json(model, "models", "item", "legendy", key + ".json", compact=True)
        g.write_json({"model": {"type": "minecraft:model", "model": "mchosting:item/legendy/" + key}},
                     "items", "legendy", key + ".json")
        lines.append("%d=%s" % (number, ",".join("#" + rgb_hex(c) for c in egg.shards)))
        report.append((number, len(elements)))
    if only is None:
        os.makedirs(os.path.dirname(COLORS_FILE), exist_ok=True)
        with open(COLORS_FILE, "w", encoding="utf-8") as f:
            f.write("\n".join(lines) + "\n")
    return report


def rgb_hex(color):
    return "%02X%02X%02X" % rgb(color)


def build(g):
    import legendy_eggs_regions
    report = eggs(g)
    legendy_eggs_regions.build(g)
    counts = [n for _, n in report]
    print("legendy_eggs: %d eggs, boxes per egg %d..%d (mean %.0f)" % (len(report), min(counts), max(counts),
                                                                      sum(counts) / len(counts)))
