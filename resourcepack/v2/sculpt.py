"""Sculpting kit of the ultimate companions: boxes at any angle, hung on bones, with a texture painted for the model.

The other companions use one swatch per colour and turns by 22.5 degrees. Here every visible face gets a place of its
own in the texture, painted from its material (fur, feathers, scales...) at that spot of the body, with soft shadows
between the parts, so the boxes read as one animal. Boxes may turn around all three axes by any angle: the game allows
that since resource pack format 74 (Minecraft 1.21.11) and this pack asks for 90 or newer.

Design coordinates: +z is the front, +y is up, +x is the animal's left side, the feet stand at y = 0.
"""
from contextlib import contextmanager
from math import asin, atan2, cos, degrees, radians, sin

import numpy as np
from PIL import Image

DENSITY = 2.0     # texels per design unit; big bodies get fewer, so that all fits
SIZE = 256        # side of the texture
FACES = {         # normal axis, its sign, then the axes (index, sign) the texture's u and v run along
    "north": (2, -1, (0, -1), (1, -1)), "south": (2, 1, (0, 1), (1, -1)),
    "west": (0, -1, (2, 1), (1, -1)), "east": (0, 1, (2, -1), (1, -1)),
    "up": (1, 1, (0, 1), (2, 1)), "down": (1, -1, (0, 1), (2, -1)),
}
MIRROR = {"east": "west", "west": "east"}


def unit(v):
    v = np.asarray(v, float)
    return v / (np.linalg.norm(v) or 1)


def euler(x, y, z):
    """The game's order: first around x, then y, then z."""
    (cx, sx), (cy, sy), (cz, sz) = ((cos(radians(a)), sin(radians(a))) for a in (x, y, z))
    return (np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]) @ np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
            @ np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]]))


def angles(r):
    """The x, y, z angles whose euler() is the matrix."""
    y = asin(max(-1, min(1, -r[2][0])))
    if abs(r[2][0]) > .99999:
        return 0.0, degrees(y), degrees(atan2(-r[0][1], r[1][1]))
    return degrees(atan2(r[2][1], r[2][2])), degrees(y), degrees(atan2(r[1][0], r[0][0]))


def along(direction, facing=(0, 0, 1), roll=0):
    """A turn that lays a box's own y axis along ``direction`` and keeps its z axis close to ``facing``."""
    y = unit(direction)
    f = np.asarray(facing, float)
    if np.linalg.norm(np.cross(y, f)) < 1e-3:
        f = np.array([0, 0, 1.]) if abs(y[2]) < .9 else np.array([0, 1., 0])
    x = unit(np.cross(y, f))
    r = np.array([x, y, np.cross(x, y)]).T
    return r @ euler(0, roll, 0) if roll else r


def spline(points, n):
    """n + 1 points spaced evenly along a smooth curve through ``points``."""
    p = np.asarray(points, float)
    if len(p) == 2:
        return np.array([p[0] + (p[1] - p[0]) * i / n for i in range(n + 1)])
    ext = np.vstack([2 * p[0] - p[1], p, 2 * p[-1] - p[-2]])
    fine = []
    for i in range(len(p) - 1):
        a, b, c, d = ext[i:i + 4]
        for k in range(24):
            t = k / 24
            fine.append(.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3))
    fine = np.array(fine + [p[-1]])
    s = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(fine, axis=0), axis=1))])
    return np.array([[np.interp(s[-1] * i / n, s, fine[:, k]) for k in range(3)] for i in range(n + 1)])


# --------------------------------------------------------------------------------------------------------- colours

def rgb(h):
    return np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)], float)


def ramp(h):
    """Five shades of a colour as a painter picks them: cool deep shadows, warm lights."""
    c = rgb(h)
    lum = c @ (.3, .59, .11) / 255
    cool, warm = np.array([42, 22, 92.]), np.array([255, 244, 206.])
    return np.array([c * .34 * .8 + cool * .2, c * .62 * .9 + cool * .1, c * .97,
                     c * .82 + warm * (.18 + .05 * (1 - lum)), c * .58 + warm * .42])


def noise(*ints, seed=0):
    """White noise in 0..1 from whole numbers, the same on every machine."""
    h = np.full(np.broadcast(*ints).shape if len(ints) > 1 else ints[0].shape, 2166136261 + seed * 7919, np.uint64)
    for v in ints:
        h = (h ^ (np.asarray(v).astype(np.int64) & 0xffffffff).astype(np.uint64)) * np.uint64(1099511628211)
        h ^= h >> np.uint64(29)
    return ((h * np.uint64(0x9E3779B97F4A7C15)) >> np.uint64(40)).astype(float) / float(1 << 24)


def clouds(p, size, seed=0):
    """Smooth noise in 0..1 over space."""
    q = p / size
    i = np.floor(q).astype(int)
    f = q - i
    f = f * f * (3 - 2 * f)
    out = 0
    for dx in (0, 1):
        for dy in (0, 1):
            for dz in (0, 1):
                w = (f[:, 0] if dx else 1 - f[:, 0]) * (f[:, 1] if dy else 1 - f[:, 1]) * (f[:, 2] if dz else 1 - f[:, 2])
                out = out + w * noise(i[:, 0] + dx, i[:, 1] + dy, i[:, 2] + dz, seed=seed)
    return out


def daylight(normal):
    """How much lighter a face has to be painted. The game lights a face of an item as if it looked straight along the
    nearest axis: full light from above, about two thirds on the sides, less from below. Paint makes up for the steps in
    between, so a round back shows no stripes, and lifts the sides a little."""
    up = normal[1]
    side = .66
    want = side + (1 - side) * up if up > 0 else side + (side - .4) * up
    flat = abs(up) >= max(abs(normal[0]), abs(normal[2]))
    have = (1 if up > 0 else .4) if flat else side
    return .4 * (want / have - 1) + .1 * (1 - abs(up))


# Patterns: tone changes around 0 from the texel's place on its face (a across, b along the grain, in texels), its
# place on the body p and the seed of the box.

def _fur(a, b, p, seed):
    strand = noise(a, np.floor((b + 6 * noise(a, seed=seed)) / 4), seed=seed)
    return .34 * (strand - .5) + .22 * (clouds(p, 3.2, 5) - .5) + .08 * (noise(a, b, seed=seed + 1) - .5)


def _feather(a, b, p, seed):
    row = np.floor(b / 4)
    x, y = (a + 2 * (row % 2)) % 4, b % 4
    edge = (y == 3) | ((y == 2) & ((x == 0) | (x == 3)))
    return np.where(edge, -.26, .05 + .05 * (3 - y)) + .16 * (noise(np.floor((a + 2 * (row % 2)) / 4), row, seed=seed) - .5)


def _vane(a, b, p, seed):
    """A long flight feather: a light quill in the middle and slanted barbs."""
    return np.where((b + np.abs(a)) % 4 == 0, -.13, .03) + .14 * (noise(np.floor(b / 3), np.sign(a), seed=seed) - .5)


def _scale(a, b, p, seed):
    row = np.floor(b / 3)
    x, y = (a + 2 * (row % 2)) % 4, b % 3
    rim = (y == 2) | ((y == 1) & (x == 3))
    return np.select([rim, (y == 0) & (x > 0) & (x < 3)], [-.2, .16], .0) + .12 * (
        noise(np.floor((a + 2 * (row % 2)) / 4), row, seed=seed) - .5)


def _plate(a, b, p, seed):
    return np.select([b % 4 == 3, b % 4 == 0], [-.24, .12], .0) + .07 * (noise(a, b, seed=seed) - .5)


def _skin(a, b, p, seed):
    return .3 * (clouds(p, 2.6, 9) - .5) + .1 * (noise(a, b, seed=seed) - .5)


def _stone(a, b, p, seed):
    return .34 * (noise(np.floor(a / 2), np.floor(b / 2), seed=seed) - .5) + .3 * (clouds(p, 2.2, 3) - .5)


def _metal(a, b, p, seed):
    return np.where((a + b) % 9 < 2, .26, -.02) + .06 * (noise(a, b, seed=seed) - .5)


def _wood(a, b, p, seed):
    return .3 * (noise(a, np.floor(b / 7), seed=seed) - .5) + np.where(a % 4 == 3, -.12, .03)


def _cloth(a, b, p, seed):
    return np.where((a + b) % 2 == 0, .035, -.035) + .16 * (clouds(p, 3, 4) - .5)


def _leaf(a, b, p, seed):
    return .5 * (noise(np.floor(a / 2), np.floor(b / 2), seed=seed) - .5) + .12 * (noise(a, b, seed=seed) - .5)


def _flame(a, b, p, seed):
    return .22 * (noise(a, np.floor((b + 5 * noise(a, seed=seed)) / 5), seed=seed) - .5)


def _flat(a, b, p, seed):
    return .06 * (noise(a, b, seed=seed) - .5)


PATTERNS = dict(fur=_fur, feather=_feather, vane=_vane, scale=_scale, plate=_plate, skin=_skin, stone=_stone,
                metal=_metal, wood=_wood, cloth=_cloth, leaf=_leaf, flame=_flame, flat=_flat)


class Material:
    """colours: one or more; ``where`` (points, t) -> 0..1 says how far along them a spot is (t: how far along its limb
    or flame). marks: (mask of points, colour) painted on top. glow: light level."""

    def __init__(self, pattern, *colours, where=None, marks=(), glow=0, contrast=1.0, base=.5):
        self.pattern, self.contrast, self.glow, self.base = PATTERNS[pattern], contrast, glow, base
        self.ramps = np.array([ramp(c) for c in colours])
        self.where = where or (lambda p, t: t)
        self.marks = [(mask, ramp(c)) for mask, c in marks]


# -------------------------------------------------------------------------------------------------------- the model

# The moves of a bone, each (axis, rest, walk, speed, phase, middle): the bone turns around x, y or z by
#   middle + amplitude * sin(2 pi (speed * seconds + phase)) degrees, the amplitude between rest and walk;
# "k" turns around x only one way (a knee), "o" and "oz" keep turning around y and z (an orbit, a windmill), "s" grows
# and shrinks, "dx", "dy" and "dz" move it by design units. CompanionGait.java reads the same list.

class Bone:
    def __init__(self, parent, at, moves):
        self.parent, self.at, self.moves = parent, np.asarray(at, float), moves


class Box:
    __slots__ = "bone mat c h r t art twin n".split()


class Sculpt:
    """Collects the boxes. Shapes are drawn in the current frame (``frame``), limbs in pairs with ``both``."""

    def __init__(self, stage=2, size=SIZE):
        """``size``: how wide and high the texture is; smaller ones get coarser dots."""
        self.size = size
        self.stage, self.side, self.boxes, self.bones, self.mats = stage, 0, [], {}, {}
        self.bones["body"] = Bone(None, (0, 0, 0), [])
        self.active, self.sided = "body", set()
        self.turn, self.shift = np.eye(3), np.zeros(3)

    def mat(self, name, *args, **kw):
        self.mats[name] = Material(*args, **kw)
        return name

    # ---- frames and bones

    @contextmanager
    def frame(self, at=(0, 0, 0), turn=(0, 0, 0), scale=1.0):
        """Everything drawn inside is moved, turned and scaled."""
        before = self.turn, self.shift
        self.shift = self.shift + self.turn @ np.asarray(at, float)
        self.turn = self.turn @ euler(*turn) * scale
        yield self
        self.turn, self.shift = before

    def both(self, draw):
        """Draws something and its mirror image; bones made inside get .L or .R after their name."""
        first, bone, before, outer = len(self.boxes), self.active, self.turn, self.side
        for side in (1, -1):
            self.side, self.active = side * (outer or 1), bone
            self.turn = before @ np.diag([side, 1., 1])
            start = len(self.boxes)
            draw()
            if side < 0:
                assert len(self.boxes) - start == start - first, "the two sides differ"
                for i in range(start, len(self.boxes)):
                    self.boxes[i].twin = i - (start - first)
        self.side, self.active, self.turn = outer, bone, before

    def name(self, bone):
        return bone + (".L" if self.side > 0 else ".R") if bone in self.sided else bone

    def on(self, bone, at=None, parent=None, moves=()):
        """Draws on ``bone`` from now on. With ``at`` the bone is new: its joint, its parent and its moves
        (axis, rest, walk, speed, phase, middle): see MOVES."""
        if at is not None and self.side:
            self.sided.add(bone)
        name = self.name(bone)
        if at is not None and name not in self.bones:
            mirrored = np.linalg.det(self.turn) < 0
            sign = lambda axis: -1 if mirrored and axis in ("y", "z", "dx", "o") else 1
            self.bones[name] = Bone(self.name(parent) if parent else "body", self.turn @ np.asarray(at, float) + self.shift,
                                    [(m[0], m[1] * sign(m[0]), m[2] * sign(m[0]), m[3], m[4] if len(m) > 4 else 0,
                                      (m[5] if len(m) > 5 else 0) * sign(m[0])) for m in moves])
        assert name in self.bones, name
        self.active = name
        return self

    # ---- shapes

    def box(self, mat, at, size, turn=(0, 0, 0), t=.5, art=None):
        """A box with its middle at ``at``; ``turn`` in degrees around x, y, z or a matrix; ``t`` how far along its limb it
        is, or (start, end) along its own y axis."""
        b = Box()
        r = np.asarray(turn, float)
        r = euler(*r) if r.shape == (3,) else r
        scale = abs(np.linalg.det(self.turn)) ** (1 / 3)
        r = self.turn / scale @ r
        if np.linalg.det(r) < 0:
            r = r @ np.diag([-1., 1, 1])
        b.bone, b.mat, b.r, b.art, b.twin = self.active, mat, r, art, None
        b.c = self.turn @ np.asarray(at, float) + self.shift
        b.n = len(self.boxes)
        # A hair's breadth of difference in size keeps faces that would lie in one plane apart.
        b.h = np.maximum(np.asarray(size, float) * scale, .12) / 2 + (0 if art else .004 * (b.n * 5 % 9))
        b.t = t if isinstance(t, tuple) else (t, t)
        self.boxes.append(b)
        return b

    def tube(self, mat, points, radii, n=None, round=2, facing=(0, 0, 1), t=(0, 1), overlap=1.16):
        """A limb or a body along a smooth curve. radii: numbers or (x, z) pairs spread evenly along it; ``round`` boxes
        make its cross-section rounder. mat may be a function of the piece's number."""
        radii = np.array([(r, r) if np.isscalar(r) else r for r in radii], float)
        length = np.linalg.norm(np.diff(np.asarray(points, float), axis=0), axis=1).sum()
        n = n or max(2, int(length / 1.7 + .5))
        pts = spline(points, n)
        for i in range(n):
            u = (i + .5) / n * (len(radii) - 1)
            k = min(int(u), len(radii) - 2) if len(radii) > 1 else 0
            rx, rz = radii[k] + (radii[min(k + 1, len(radii) - 1)] - radii[k]) * (u - k)
            p, q = pts[i], pts[i + 1]
            turn = along(q - p, facing)
            high = np.linalg.norm(q - p) * overlap
            m = mat(i) if callable(mat) else mat
            span = (t[0] + (t[1] - t[0]) * i / n, t[0] + (t[1] - t[0]) * (i + 1) / n)
            shapes = {1: ((2, 2),), 2: ((2, 1.42), (1.42, 2)), 3: ((2, 1.2), (1.66, 1.66), (1.2, 2))}[round]
            for j, (fx, fz) in enumerate(shapes):
                self.box(m, (p + q) / 2, (rx * fx, high - .05 * j, rz * fz), turn, span)
        return pts

    def ball(self, mat, at, r, n=5, turn=(0, 0, 0), power=2.0, t=(1, 0), round=2):
        """A rounded body of n layers; power above 2 makes it boxier, ``round`` 3 is for big ones."""
        rot = euler(*turn)
        for i in range(n):
            y = (i + .5) / n * 2 - 1
            w = (1 - abs(y) ** power) ** (1 / power)
            c = np.asarray(at, float) + rot @ np.array([0, y * r[1], 0])
            high = 2 * r[1] / n * 1.12
            s = (t[1] + (t[0] - t[1]) * i / n, t[1] + (t[0] - t[1]) * (i + 1) / n)
            for j, (fx, fz) in enumerate(((2, 1.44), (1.44, 2)) if round == 2 else ((2, 1.1), (1.74, 1.66), (1.2, 2))):
                self.box(mat, c, (r[0] * fx * w, high - .03 * j, r[2] * fz * w), rot, s)

    def spike(self, mat, at, to, w, d=None, n=3, bend=(0, 0, 0), facing=(0, 0, 1), tip=.22, t=(0, 1)):
        """A tuft, a flame, a horn or a claw: gets thinner towards ``to``; ``bend`` moves its middle aside."""
        d = d or w
        a, z, m = (np.asarray(v, float) for v in (at, to, bend))
        curve = lambda u: a + (z - a) * u + m * 4 * u * (1 - u)
        for i in range(n):
            u, v = i / n, (i + 1) / n
            p, q = curve(u), curve(v)
            f = 1 - (1 - tip) * (u + v) / 2 if n > 1 else 1
            f = 1 - (1 - tip) * i / max(1, n - 1)
            self.box(mat, (p + q) / 2, (w * f, np.linalg.norm(q - p) * 1.18, d * f), along(q - p, facing),
                     (t[0] + (t[1] - t[0]) * u, t[0] + (t[1] - t[0]) * v))

    def blade(self, mat, at, to, w, thick=.3, face=(0, 0, 1), n=2, tip=.5, t=(0, 1), bend=(0, 0, 0)):
        """A flat feather, leaf or fin whose broad side looks towards ``face``."""
        a, z, m = (np.asarray(v, float) for v in (at, to, bend))
        curve = lambda u: a + (z - a) * u + m * 4 * u * (1 - u)
        for i in range(n):
            u, v = i / n, (i + 1) / n
            p, q = curve(u), curve(v)
            f = 1 if i < n - 1 or n == 1 else tip
            self.box(mat, (p + q) / 2, (w * f, np.linalg.norm(q - p) * 1.06, thick), along(q - p, face),
                     (t[0] + (t[1] - t[0]) * u, t[0] + (t[1] - t[0]) * v))

    def decal(self, art, palette, at, size, turn=(0, 0, 0), glow=0):
        """Pixel art on a thin plate that looks towards +z (after the turn). Dots stay empty."""
        rows = art.split()
        assert len({len(r) for r in rows}) == 1, art
        return self.box(None, at, (size[0], size[1], .12), turn, art=(rows, palette, glow))

    def keep(self, *bones):
        """Leaves only what belongs to these bones: a part of a companion as a thing of its own."""
        self.boxes = [b for b in self.boxes if b.bone in bones]
        number = {b.n: i for i, b in enumerate(self.boxes)}
        for i, b in enumerate(self.boxes):
            b.n, b.twin = i, number.get(b.twin)
        return self

    def turned(self, turn, at=(0, 0, 0)):
        """Turns the whole model, by degrees around x, y, z or by a matrix, and moves it."""
        r = np.asarray(turn, float)
        r = euler(*r) if r.shape == (3,) else r
        for b in self.boxes:
            b.c, b.r = r @ b.c + np.asarray(at, float), r @ b.r
        return self

    # ---- making the model

    def finish(self, key, folder, unit_scale=None):
        """Paints the texture; returns (elements, bones, unit) in item model coordinates."""
        boxes = self.boxes
        corners = [b.c + b.r @ (b.h * (x, y, z)) for b in boxes for x in (-1, 1) for y in (-1, 1) for z in (-1, 1)]
        lo, hi = np.min(corners, 0), np.max(corners, 0)
        w, h, d = hi - lo
        k = unit_scale or 17 / max(.906 * w + .423 * d, .966 * h + .11 * w + .235 * d)
        mid = (lo + hi) / 2
        place = lambda p: 8 + (p - mid) * k
        self.place = lambda p: place(np.asarray(p, float))
        self.density = DENSITY
        self._spheres = np.array([b.c for b in boxes]), np.linalg.norm([b.h for b in boxes], axis=1)
        while not (packed := self._pack(faces := self._visible())):
            # What can be seen hardly depends on the density: one that is clearly too high needs no second look.
            own = [k for k in faces if self._owner(k, faces)[0] == k]
            self.density *= .96
            while sum(np.prod(self._cells(self.boxes[n], f)) for n, f in own) > 1.04 * self.size ** 2:
                self.density *= .96
        spots, used = packed
        self._paint(faces, spots, lo, hi).save(folder / (key + ".png"))
        elements, number = [], {}
        for b in boxes:
            # The game refuses the whole model for one box without a face, so a box buried in others stays out.
            if not any((b.n, f) in faces for f in FACES):
                continue
            number[b.n] = len(elements)
            e = {"from": [round_(v) for v in place(b.c) - b.h * k], "to": [round_(v) for v in place(b.c) + b.h * k]}
            turn = [round_(v, 3) for v in angles(b.r)]
            if any(turn):
                origin = [round_(v) for v in place(b.c)]
                busy = [i for i in range(3) if turn[i]]
                e["rotation"] = ({"origin": origin, "axis": "xyz"[busy[0]], "angle": turn[busy[0]]} if len(busy) == 1
                                 else {"origin": origin, "x": turn[0], "y": turn[1], "z": turn[2]})
            glow = b.art[2] if b.art else self.mats[b.mat].glow
            if glow:
                e["light_emission"] = glow
            e["faces"] = {}
            for f in FACES:
                own = (b.n, f)
                if own not in faces:
                    continue
                owner, flip = self._owner(own, faces)
                x, y, fw, fh = spots[owner]
                uv = [x, y, x + fw, y + fh]
                if flip:
                    uv = [uv[2], uv[1], uv[0], uv[3]]
                e["faces"][f] = {"texture": "#skin", "uv": [round_(v * 16 / self.size, 4) for v in uv]}
            elements.append(e)
        bones = {n: dict(parent=b.parent, pivot=[round_(v) for v in place(b.at)] if n != "body" else [8, 8, 8],
                         moves=b.moves, elements=[number[x.n] for x in boxes if x.bone == n and x.n in number])
                 for n, b in self.bones.items()}
        self.used = used
        return elements, bones, k

    def _close(self, b, reach):
        """The boxes, but no pictures, that come within ``reach`` of box b."""
        middles, radii = self._spheres
        far = np.linalg.norm(middles - b.c, axis=1) - radii
        return [self.boxes[i] for i in np.flatnonzero(far < np.linalg.norm(b.h) + reach) if not self.boxes[i].art]

    def _inside(self, pts, skip, near):
        """Whether each point lies inside one of the boxes ``near``."""
        hit = np.zeros(len(pts), bool)
        for b in near:
            if b.n != skip:
                q = np.abs((pts - b.c) @ b.r)
                hit |= (q < b.h - 1e-4).all(1)
        return hit

    def _cells(self, b, f):
        """How many dots wide and high the picture of a face is."""
        if b.art:
            return len(b.art[0][0]), len(b.art[0])
        return tuple(max(1, min(48, int(2 * b.h[axis] * self.density + .5))) for axis, _ in FACES[f][2:])

    def _grid(self, b, f):
        axis, sign, (ua, us), (va, vs) = FACES[f]
        nu, nv = self._cells(b, f)
        u, v = np.meshgrid((np.arange(nu) + .5) / nu, (np.arange(nv) + .5) / nv)
        q = np.zeros((nu * nv, 3))
        q[:, axis] = sign * b.h[axis]
        q[:, ua] = us * (2 * u.ravel() - 1) * b.h[ua]
        q[:, va] = vs * (2 * v.ravel() - 1) * b.h[va]
        return nu, nv, q, b.r[:, axis] * sign

    def _visible(self):
        """The faces somebody can see: not those wholly inside other boxes of the same bone, nor those deep inside
        another bone, which stay covered when it moves."""
        out = {}
        for b in self.boxes:
            touching = self._close(b, 1)
            near = [o for o in touching if o.bone == b.bone]
            others = [o for o in touching if o.bone != b.bone]
            if b.art:
                out[(b.n, "south")] = self._grid(b, "south")
                continue
            grids = [self._grid(b, f) for f in FACES]
            pts = np.concatenate([b.c + q @ b.r.T + normal * .02 for _, _, q, normal in grids])
            far = np.concatenate([np.broadcast_to(normal * .9, q.shape) for _, _, q, normal in grids])
            hidden = self._inside(pts, b.n, near) | self._inside(pts + far, b.n, others)
            first = 0
            for f, grid in zip(FACES, grids):
                last = first + len(grid[2])
                if not hidden[first:last].all():
                    out[(b.n, f)] = grid
                first = last
        return out

    def _owner(self, k, faces):
        """The face whose picture face k shows, and whether it shows it mirrored."""
        flip = False
        while (twin := self.boxes[k[0]].twin) is not None:
            there, a, b = (twin, MIRROR.get(k[1], k[1])), self.boxes[k[0]], self.boxes[twin]
            if there not in faces or a.mat != b.mat or a.art != b.art:
                break
            k, flip = there, not flip
        return k, flip

    def _pack(self, faces):
        """Finds a place in the texture for every face, or None; mirrored faces share the place of their twin."""
        own = [k for k in faces if self._owner(k, faces)[0] == k]
        own.sort(key=lambda k: (-faces[k][1], str(self.boxes[k[0]].mat), -faces[k][0], k))
        spots, shelves, used = {}, [], 0
        for k in own:
            nu, nv = faces[k][:2]
            for s in shelves:
                if s[1] >= nv and s[2] + nu <= self.size and s[1] - nv <= 3:
                    break
            else:
                if used + nv > self.size:
                    return None
                s = [used, nv, 0]
                shelves.append(s)
                used += nv
            spots[k] = (s[2], s[0], nu, nv)
            s[2] += nu
        return spots, used

    def _paint(self, faces, spots, lo, hi):
        image = np.zeros((self.size, self.size, 4), np.uint8)
        # Soft shadows: how much of the space around a spot other parts take up.
        rng = np.random.default_rng(7)
        rays = rng.normal(size=(26, 3))
        rays /= np.linalg.norm(rays, axis=1)[:, None]
        steps = np.concatenate([rays * r for r in (.7, 1.7, 3.6)])
        for key, (x, y, nu, nv) in spots.items():
            b = self.boxes[key[0]]
            _, _, q, normal = faces[key]
            if b.art:
                rows, palette, _ = b.art
                for j, row in enumerate(rows):
                    for i, ch in enumerate(row):
                        if ch != ".":
                            image[y + j, x + i] = (*rgb(palette[ch]).astype(int), 255)
                continue
            m = self.mats[b.mat]
            p = b.c + q @ b.r.T
            t = b.t[0] + (b.t[1] - b.t[0]) * (q[:, 1] / b.h[1] + 1) / 2
            i, j = np.meshgrid(np.arange(nu), np.arange(nv))
            i, j = i.ravel(), j.ravel()
            # The grain runs along the box's own y axis.
            a, g = i - nu // 2, j
            tone = m.base + m.contrast * m.pattern(a, g, p, b.n * 31 + "nswe ud".find(key[1][0]))
            if m.glow < 8:
                probe = (p + normal * .06)[:, None, :] + steps[None]
                facing = (steps @ normal) > .05
                probe = probe[:, facing].reshape(-1, 3)
                taken = self._inside(probe, b.n, self._close(b, 3.8)).reshape(len(p), -1).mean(1)
                tone = tone - .62 * taken ** 1.1
                tone = tone + .1 * (p[:, 1] - lo[1]) / (hi[1] - lo[1]) - .05 + daylight(normal)
                # A light upper rim and a darker lower one, like the bevel of the other companions.
                if nv > 2 and nu > 2:
                    tone = tone + np.where(j == 0, .07, 0) - np.where(j == nv - 1, .08, 0)
            tone = np.clip(np.floor(tone * 12 + .5) / 12, 0, 1) * 4
            low = np.minimum(tone.astype(int), 3)
            part = (tone - low)[:, None]
            place = np.clip(m.where(p, t), 0, 1) * (len(m.ramps) - 1)
            first = np.minimum(place.astype(int), max(0, len(m.ramps) - 2))
            blend = (place - first)[:, None]
            pick = lambda r: m.ramps[r, low] * (1 - part) + m.ramps[r, low + 1] * part
            colour = pick(first)
            if len(m.ramps) > 1:
                colour = colour * (1 - blend) + pick(first + 1) * blend
            for mask, shades in m.marks:
                on = np.clip(mask(p), 0, 1)[:, None]
                colour = colour * (1 - on) + (shades[low] * (1 - part) + shades[low + 1] * part) * on
            image[y:y + nv, x:x + nu, :3] = colour.clip(0, 255).reshape(nv, nu, 3)
            image[y:y + nv, x:x + nu, 3] = 255
        return Image.fromarray(image)


def round_(v, digits=4):
    v = round(float(v), digits)
    return int(v) if v == int(v) else v
