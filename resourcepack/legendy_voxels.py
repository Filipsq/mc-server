"""Landscapes of small cubes for the pictures in the windows of the Legends (the trials, the maps of the dungeons).

A World is a grid of cubes seen from above at 30 degrees: x runs to the right and down the picture, z to the left and
down, y up. World.paint() draws every side that the viewer sees, with sunlight that throws soft shadows, the light of the
whole sky, which gets lost in corners, the light of lamps, lava and crystals, and haze over what is far away.

Everything is numpy on whole layers, so a picture of 650 x 360 pixels with 120 000 visible sides takes a few seconds.
"""
import numpy as np
from PIL import Image

# Pixels of the drawn picture (OVER times larger than the finished one) that one cube goes: to the side, down, up.
OVER = 2
SIDE, DOWN, UP = 2 * OVER, 1 * OVER, 5 * OVER // 2


def rgb(value):
    value = value.lstrip("#")
    return np.array([int(value[i:i + 2], 16) for i in (0, 2, 4)], np.float32)


def linear(color):
    return (np.asarray(color, np.float32) / 255) ** 2.2


def noise(shape, cell, seed, octaves=3):
    """Smooth noise from 0 to 1 on a grid; ``cell`` is the size of its largest spots."""
    random = np.random.default_rng(seed)
    out, weight, total = np.zeros(shape, np.float32), 1., 0.
    for _ in range(octaves):
        small = random.random((max(2, round(shape[0] / cell) + 2), max(2, round(shape[1] / cell) + 2))).astype(np.float32)
        out += weight * np.asarray(Image.fromarray(small, "F").resize((shape[1], shape[0]), Image.BICUBIC))
        total += weight
        weight, cell = weight / 2, max(1., cell / 2)
    out /= total
    return np.clip((out - out.min()) / (out.max() - out.min() + 1e-9), 0, 1)


class World:
    def __init__(self, nx, ny, nz, seed=1):
        self.size = nx, ny, nz
        self.full = np.zeros((nx, ny, nz), bool)
        self.color = np.zeros((nx, ny, nz, 3), np.uint8)
        self.glow = np.zeros((nx, ny, nz), np.uint8)            # how brightly a cube shines itself
        self.gentle = 0.                                        # how much the steps of the ground look like slopes, up to 1
        self.soil = None
        self.random = np.random.default_rng(seed)

    # ---- building ----------------------------------------------------------------------------------------------------

    def put(self, mask, at, color, glow=0, rough=.05, only_air=False):
        """Sets the cubes of ``mask`` (a small grid) with its corner ``at``; ``color`` is one or a grid of them."""
        x, y, z = (int(round(v)) for v in at)
        lo = [max(0, -v) for v in (x, y, z)]
        hi = [min(m, n - v) for m, n, v in zip(mask.shape, self.size, (x, y, z))]
        if any(h <= l for l, h in zip(lo, hi)):
            return self
        part = tuple(slice(l, h) for l, h in zip(lo, hi))
        spot = tuple(slice(l + v, h + v) for l, h, v in zip(lo, hi, (x, y, z)))
        mask = mask[part]
        if only_air:
            mask = mask & ~self.full[spot]
        color = rgb(color) if isinstance(color, str) else np.asarray(color, np.float32)
        paint = np.broadcast_to(color, (*mask.shape, 3)) if color.ndim == 1 else color[part]
        shade = 1 + rough * (2 * self.random.random((*mask.shape, 1), np.float32) - 1)
        self.color[spot][mask] = np.clip(paint * shade, 0, 255)[mask].astype(np.uint8)
        self.full[spot] |= mask
        self.glow[spot][mask] = glow
        return self

    def box(self, x, y, z, w, h, d, color, glow=0, rough=.05):
        return self.put(np.ones((max(1, round(w)), max(1, round(h)), max(1, round(d))), bool), (x, y, z), color, glow, rough)

    def clear(self, x, y, z, w, h, d):
        x, y, z = (max(0, round(v)) for v in (x, y, z))
        self.full[x:x + round(w), y:y + round(h), z:z + round(d)] = False
        return self

    def ball(self, cx, cy, cz, r, color, glow=0, rough=.09, wild=0., ry=None, rz=None, low=None):
        """An ellipsoid; ``wild`` makes its surface uneven (leaves, rocks), ``low`` cuts off what is under it."""
        ry, rz = ry or r, rz or r
        n = [int(np.ceil(v)) + 1 for v in (r, ry, rz)]
        gx, gy, gz = np.ogrid[-n[0]:n[0] + 1, -n[1]:n[1] + 1, -n[2]:n[2] + 1]
        far = (gx / r) ** 2 + (gy / ry) ** 2 + (gz / rz) ** 2
        if wild:
            far = far + wild * (self.random.random(far.shape) - .5)
        mask = far <= 1
        if low is not None:
            mask &= (gy + round(cy)) >= low
        return self.put(mask, (round(cx) - n[0], round(cy) - n[1], round(cz) - n[2]), color, glow, rough)

    def tube(self, cx, cz, y0, y1, r0, color, r1=None, glow=0, rough=.05, hollow=0., square=False):
        """An upright cylinder or cone from y0 to y1 with the radius r0 below and r1 above."""
        r1, h = r0 if r1 is None else r1, int(round(y1)) - int(round(y0))
        if h <= 0:
            return self
        n = int(np.ceil(max(r0, r1))) + 1
        fx, fz = cx - round(cx), cz - round(cz)
        gx, gz = np.ogrid[-n:n + 1, -n:n + 1]
        far = np.maximum(abs(gx - fx), abs(gz - fz)) if square else np.sqrt((gx - fx) ** 2 + (gz - fz) ** 2)
        r = r0 + (r1 - r0) * (np.arange(h) + .5) / h
        mask = far[:, None, :] <= r[None, :, None]
        if hollow:
            mask &= far[:, None, :] > r[None, :, None] - hollow
        return self.put(mask, (round(cx) - n, round(y0), round(cz) - n), color, glow, rough)

    def line(self, a, b, r, color, r1=None, glow=0, rough=.05):
        """A thick line between two points (branches, masts, beams)."""
        a, b = np.array(a, float), np.array(b, float)
        steps = int(np.ceil(np.abs(b - a).max() / max(.6, .7 * r))) + 1
        for t in np.linspace(0, 1, steps):
            p = a + (b - a) * t
            self.ball(*p, max(.55, r + ((r if r1 is None else r1) - r) * t), color, glow, rough)
        return self

    def land(self, height, top, under, crust=1, rough=.05):
        """The ground: ``height`` cubes at every (x, z), the uppermost ``crust`` of them in the colours ``top``."""
        nx, ny, nz = self.size
        level = np.arange(ny)[None, :, None]
        tall = np.clip(np.round(height), 1, ny - 1).astype(int)[:, None, :]
        mask = level < tall
        shade = 1 + rough * (2 * self.random.random((nx, ny, nz, 1), np.float32) - 1)
        under = rgb(under) if isinstance(under, str) else under[:, None, :, :]
        colors = np.where((level >= tall - crust)[..., None], np.asarray(top, np.float32)[:, None, :, :], under)
        self.color[mask] = np.clip(colors * shade, 0, 255)[mask].astype(np.uint8)
        self.full |= mask
        if self.gentle:
            self.soil = mask
        return self

    def top(self, x, z):
        """The first free cube over the ground at (x, z)."""
        x, z = (int(np.clip(round(v), 0, n - 1)) for v, n in ((x, self.size[0]), (z, self.size[2])))
        column = np.nonzero(self.full[x, :, z])[0]
        return int(column[-1]) + 1 if len(column) else 0

    # ---- light -------------------------------------------------------------------------------------------------------

    def _through(self, sx, sz):
        """How much light from the direction (sx, 1, sz) gets to every cube, layer by layer from above."""
        nx, ny, nz = self.size
        out = np.empty((nx, ny, nz), np.float32)
        out[:, -1] = 1
        ix, iz = int(np.floor(sx)), int(np.floor(sz))
        fx, fz = sx - ix, sz - iz
        p = max(abs(ix), abs(iz)) + 2
        wide = np.ones((nx + 2 * p, nz + 2 * p), np.float32)
        x, z = slice(p + ix, p + ix + nx), slice(p + iz, p + iz + nz)
        x1, z1 = slice(p + ix + 1, p + ix + 1 + nx), slice(p + iz + 1, p + iz + 1 + nz)
        for y in range(ny - 2, -1, -1):
            wide[p:p + nx, p:p + nz] = out[:, y + 1] * ~self.full[:, y + 1]
            out[:, y] = (1 - fx) * ((1 - fz) * wide[x, z] + fz * wide[x, z1]) + fx * ((1 - fz) * wide[x1, z] + fz * wide[x1, z1])
        return out

    def _sky(self):
        directions = [(r * np.cos(a), r * np.sin(a)) for r, n, turn in ((.45, 3, .3), (1.25, 6, 0.)) for a in
                      (turn + 2 * np.pi * np.arange(n) / n)]
        total = np.zeros(self.size, np.float32)
        for sx, sz in directions:
            total += self._through(sx, sz)
        return total / len(directions)

    def _lamps(self, reach):
        """The light of everything that shines, spread around it (on a grid of half the size)."""
        nx, ny, nz = (n // 2 for n in self.size)
        light = np.zeros((nx + 1, ny + 1, nz + 1, 3), np.float32)
        x, y, z = np.nonzero(self.glow)
        if not len(x):
            return None
        power = linear(self.color[x, y, z]) * (self.glow[x, y, z, None] / 255.)
        np.add.at(light, (x // 2, y // 2, z // 2), power / 8)
        for axis in range(3):
            for r in (reach, reach, max(1, reach // 2)):
                sums = np.cumsum(np.pad(light, [(r + 1, r) if k == axis else (0, 0) for k in range(4)]), axis)
                n = light.shape[axis]
                light = (np.take(sums, np.arange(2 * r + 1, 2 * r + 1 + n), axis) - np.take(sums, np.arange(n), axis)) / (2 * r + 1)
        return light

    # ---- the picture -------------------------------------------------------------------------------------------------

    def paint(self, width, height, origin, sun=(-.55, .5), sunlight="#FFF1D2", skylight="#A9C6FF", bright=2.1, soft=.9, lamps=60.,
              reach=3, haze=None, bloom=.9, zoom=1):
        """An RGB picture. ``origin``: where the corner (0, 0, 0) of the grid lands on it; ``sun``: where the light comes
        from (x, z for one step up); ``bright``/``soft``: the power of the sun and of the sky; ``haze``: a colour and how
        much of it there is at the upper and the lower edge; ``zoom``: how many times larger the cubes are drawn."""
        nx, ny, nz = self.size
        side, down, up = SIDE * zoom, DOWN * zoom, UP * zoom
        w, h = width * OVER, height * OVER
        ox, oy = origin[0] * OVER, origin[1] * OVER
        air = np.ones((nx + 1, ny + 1, nz + 1), bool)
        air[:nx, :ny, :nz] = ~self.full
        parts = []
        for kind, free in enumerate((air[:nx, 1:, :nz], air[:nx, :ny, 1:], air[1:, :ny, :nz])):          # upper, left, right side
            x, y, z = np.nonzero(self.full & free)
            u, v = ox + (x - z) * side, oy + (x + z) * down - (y + 1) * up
            seen = (u > -side) & (u < w + side) & (v > -2 * down - up) & (v < h)
            parts.append((x[seen], y[seen], z[seen], u[seen], v[seen], np.full(int(seen.sum()), kind)))
        x, y, z, u, v, kind = (np.concatenate(p) for p in zip(*parts))
        order = np.argsort(x + y + z, kind="stable")
        x, y, z, u, v, kind = (a[order] for a in (x, y, z, u, v, kind))

        # Which side every pixel shows: the nearer ones are written last.
        ids = np.full(h * w, -1, np.int64)
        number = np.arange(len(x))
        shapes = _sides(side, down, up)
        # All three kinds in one go, in the order of their distance.
        most = max(len(s[0]) for s in shapes)
        su = np.array([np.pad(s[0], (0, most - len(s[0])), "edge") for s in shapes])
        sv = np.array([np.pad(s[1], (0, most - len(s[1])), "edge") for s in shapes])
        for start in range(0, len(x), 200000):
            cut = slice(start, start + 200000)
            pu, pv = np.round(u[cut]).astype(np.int64)[:, None] + su[kind[cut]], np.round(v[cut]).astype(np.int64)[:, None] + sv[kind[cut]]
            good = (pu >= 0) & (pu < w) & (pv >= 0) & (pv < h)
            ids[(pv * w + pu)[good]] = np.broadcast_to(number[cut][:, None], pu.shape)[good]
        used, back = np.unique(ids, return_inverse=True)
        if used[0] == -1:
            used = used[1:]
            back = back - 1
        x, y, z, kind = x[used], y[used], z[used], kind[used]

        # Light, taken from the free cube in front of the side.
        ax, ay, az = x + (kind == 2), y + (kind == 0), z + (kind == 1)
        inside = (ax < nx) & (ay < ny) & (az < nz)
        cx, cy, cz = np.minimum(ax, nx - 1), np.minimum(ay, ny - 1), np.minimum(az, nz - 1)
        ray = np.array([sun[0], 1, sun[1]]) / np.sqrt(sun[0] ** 2 + 1 + sun[1] ** 2)
        facing = np.maximum(0, np.array([ray[1], ray[2], ray[0]]))[kind]
        if self.soil is not None:
            facing = np.where(self.soil[x, y, z], facing + (ray[1] - facing) * self.gentle, facing)
        direct = np.where(inside, self._through(*sun)[cx, cy, cz], 1) * facing
        open_sky = np.where(inside, self._sky()[cx, cy, cz], 1) ** 1.15
        shine = self.glow[x, y, z] / 255.
        light = bright * direct[:, None] * linear(rgb(sunlight)) + soft * open_sky[:, None] * linear(rgb(skylight))
        around = self._lamps(reach)
        if around is not None:
            light = light + lamps * around[cx // 2, cy // 2, cz // 2]
        base = linear(self.color[x, y, z])
        # The rim of a step catches a little more light.
        rim = (kind == 0) & (air[x + 1, y, z] | air[x, y, z + 1])
        color = base * light * (1 + .16 * rim[:, None])
        own = base * (shine * 1.9)[:, None]
        color = color * (1 - .7 * shine[:, None]) + own

        canvas = np.zeros((h * w, 3), np.float32)
        shown = back.reshape(-1) >= 0
        canvas[shown] = color[back.reshape(-1)[shown]]
        canvas = canvas.reshape(h, w, 3)
        # The mean of OVER x OVER pixels.
        canvas = canvas.reshape(height, OVER, width, OVER, 3).mean((1, 3))
        self.empty = 1 - shown.reshape(height, OVER, width, OVER).mean((1, 3))
        if bloom:
            lit = np.zeros((h * w, 3), np.float32)
            lit[shown] = own[back.reshape(-1)[shown]]
            lit = lit.reshape(height, OVER, width, OVER, 3).mean((1, 3))
            canvas = canvas + bloom * _spread(lit, 5) + .6 * bloom * _spread(lit, 14)
        if haze:
            tone, far, near = haze
            amount = np.linspace(far, near, height, dtype=np.float32)[:, None, None]
            canvas = canvas * (1 - amount) + linear(rgb(tone)) * amount
        return canvas


def _sides(side, down, up):
    """The pixels of the upper, the left and the right side of a cube, from the far corner of its upper side."""
    n = max(side, 2 * down + up) + 1
    j, i = np.mgrid[0:n, -n:n]
    u, v = i + .5, j + .5
    upper = abs(u) / side + abs(v - down) / down < 1
    edge = 2 * down - abs(u) * down / side
    wall = (abs(u) < side) & (v > edge) & (v < edge + up)
    return [(i[m], j[m]) for m in (upper, wall & (u < 0), wall & (u > 0))]


def _spread(light, radius):
    """A soft blur of a float picture, done on a quarter of its size."""
    h, w = light.shape[:2]
    out = []
    for band in range(3):
        small = Image.fromarray(light[..., band], "F").resize((max(1, w // 4), max(1, h // 4)), Image.BOX)
        for _ in range(3):
            small = _box(small, max(1, round(radius / 4)))
        out.append(np.asarray(small.resize((w, h), Image.BICUBIC)))
    return np.maximum(0, np.dstack(out))


def _box(image, r):
    a = np.asarray(image, np.float32)
    for axis in (0, 1):
        sums = np.cumsum(np.pad(a, [(r + 1, r) if k == axis else (0, 0) for k in range(2)], mode="edge"), axis, dtype=np.float64)
        n = a.shape[axis]
        a = ((np.take(sums, np.arange(2 * r + 1, 2 * r + 1 + n), axis) - np.take(sums, np.arange(n), axis)) / (2 * r + 1)).astype(np.float32)
    return Image.fromarray(a, "F")


def develop(canvas, vivid=1.12, exposure=1.):
    """The finished picture: bright light rolls off softly instead of turning into flat white."""
    c = np.maximum(0, canvas * exposure)
    c = c * (1 + c / 6.) / (1 + c)
    c = np.clip(c * 1.5, 0, 1) ** (1 / 2.2)
    grey = c.mean(-1, keepdims=True)
    c = np.clip(grey + (c - grey) * vivid, 0, 1)
    return Image.fromarray((c * 255 + .5).astype(np.uint8), "RGB")
