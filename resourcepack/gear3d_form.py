"""Rounded shapes made of flat plates: a skin stretched over rings of points. Every plate is one picture with a cut-out
outline, so a dome, a brim or the body of an animal costs one side for every plate (tools: gear3d_kit.py)."""

import math

import numpy as np
from PIL import Image, ImageDraw

from gear3d_kit import T, dress, mix, rgb, unit


def spread(corners, lap=0.05):
    """Lays a plate out flat: its middle, its turn (z looks at who sees its outer side), its size, which of its pixels lie
    inside its outline and the place of every pixel. Its corners are counted against the clock when one looks at its outer
    side, its lower edge first; lap: how far it reaches over its edges."""
    c = np.array(corners, float)
    middle = c.mean(0)
    z = unit(sum(np.cross(a - middle, b - middle) for a, b in zip(c, np.roll(c, -1, 0))))
    x = c[1] - c[0]
    x = unit(x - z * (x @ z))
    y = np.cross(z, x)
    flat = np.stack([(c - middle) @ x, (c - middle) @ y], 1)
    low, high = flat.min(0) - lap, flat.max(0) + lap
    centre, size = (low + high) / 2, high - low
    w, h = (max(1, round(q * T)) for q in size)  # its pixels are a little stretched, so that its edges end with it
    k = 6
    pen = ImageDraw.Draw(big := Image.new("L", (w * k, h * k), 0))
    spots = [((u - low[0]) / size[0] * w * k, (high[1] - v) / size[1] * h * k) for u, v in flat]
    pen.polygon(spots, fill=255)
    pen.line([*spots, spots[0]], fill=255, width=round(2 * lap * T * k))
    inside = np.asarray(big.resize((w, h), Image.BOX)) > 44
    across, over = np.meshgrid(low[0] + (np.arange(w) + 0.5) / w * size[0], high[1] - (np.arange(h) + 0.5) / h * size[1])
    return middle + x * centre[0] + y * centre[1], np.stack([x, y, z], 1), size, inside, middle + across[..., None] * x + over[..., None] * y


def plate(p, mat, corners, tone=0.0, span=(0.62, 0.5), light=0, pair=False, sides="s", thick=0.0, lap=0.05, edge=0.0, paint=None):
    """A plate with three or more corners (see spread). span: how light it is at its upper and its lower end; paint(picture,
    spot): draws on it, spot being the places of its pixels."""
    middle, m, size, inside, spot = spread(corners, lap)
    h, w = inside.shape
    picture = dress(mat, w, h, "s", p.rnd, edge, tone, span)
    if paint:
        picture = paint(picture, spot)
    image = Image.fromarray(np.concatenate([np.clip(picture, 0, 255), inside[..., None] * 255.0], 2).astype(np.uint8), "RGBA")
    return p.picture(image, middle, (size[0], size[1], thick), m, pair, sides, light)


def glass(p, rings, tint="#c8f0ff", clear=46, frames=16, light=6, sides="s"):
    """Clear glass over rings of points (skin): one sees through it, and a streak of light wanders over it. The game draws what
    can be seen through after everything else as long as it lies on a sheet of its own; pictures that move have one."""
    rings = [[np.array(q, float) for q in ring] for ring in rings]
    rows = len(rings) - 1
    for r, (low, high) in enumerate(zip(rings, rings[1:])):
        n = len(low)
        for i in range(n):
            j = (i + 1) % n
            corners = [low[j], low[i], high[i], high[j]]
            if np.linalg.norm(high[j] - high[i]) < 0.02:
                corners.pop()
            middle, m, size, inside, _ = spread(corners, 0.02)
            h, w = inside.shape
            y, x = np.mgrid[0:h, 0:w]
            pictures = []
            for f in range(frames):
                around = ((i + (x + 0.5) / w + 0.55 * (r + 1 - (y + 0.5) / h)) / n - f / frames) % 1  # one streak on every side of it
                k = np.maximum(np.clip(1 - np.abs(around - 0.12) * 26, 0, 1), np.clip(1 - np.abs(around - 0.19) * 60, 0, 1) * 0.6)
                still = 0.55 * np.exp(-(((i + (x + 0.5) / w) / n - 0.4) * 22) ** 2) * (r >= rows / 2)
                k = np.round(np.maximum(k, still) * 4)[..., None] / 4
                colour = np.array(rgb(tint)) * (1 - k) + 255 * k
                pictures.append(Image.fromarray(np.concatenate([colour, inside[..., None] * (clear + (225 - clear) * k)], 2).astype(np.uint8), "RGBA"))
            p.picture(pictures, middle, (size[0], size[1], 0.0), m, False, sides, light)


def skin(p, mat, rings, closed=True, span=(0.66, 0.46), tone=None, lids="", **more):
    """A skin over rings of points, from the first ring to the last. Every ring has the same number of points and runs with
    the clock when one looks at it from the side of the last ring; closed: whether the last point joins the first one. For
    the inner side of something hollow turn the order of the rings around, or their points, but not both.
    mat: a material or a function of the row and the column; tone: the same for how light a plate is; lids: "a" closes the
    first ring, "z" the last one."""
    rings = [[np.array(q, float) for q in ring] for ring in rings]
    rows = len(rings) - 1
    for r, (low, high) in enumerate(zip(rings, rings[1:])):
        n = len(low)
        b, a = (span[1] + (span[0] - span[1]) * k / rows for k in (r, r + 1))  # how light it is there
        for i in range(n if closed else n - 1):
            j = (i + 1) % n
            corners, light = [low[j], low[i], high[i], high[j]], (a, b)
            if np.linalg.norm(low[j] - low[i]) < 0.02:  # its lower edge has no length: it is drawn upside down
                corners, light = [high[i], high[j], low[i]], (b, a)
            elif np.linalg.norm(high[j] - high[i]) < 0.02:
                corners.pop()
            what = mat(r, i) if callable(mat) else mat
            wide = np.linalg.norm(np.cross(corners[2] - corners[0], corners[-1] - corners[1])) if len(corners) == 4 else np.linalg.norm(np.cross(corners[1] - corners[0], corners[2] - corners[0]))
            if what and wide > 0.01:
                plate(p, what, corners, tone(r, i) if tone else 0.0, light, **more)
    for lid, ring, k in (("a", rings[0], 0), ("z", rings[-1], 1)):
        if lid in lids:
            ring = ring[::-1] if k else ring
            what = mat(0 if lid == "a" else rows - 1, 0) if callable(mat) else mat
            plate(p, what, ring, span=(span[1 - k],) * 2, **more)


def squircle(g, r, k=4.0, wide=1.0, long=1.0):
    """A place on a ring between a circle (k = 2) and a square (k large), r from its middle to a side. g in degrees: 0 is
    in front, 90 at the right."""
    s, c = math.sin(math.radians(g)), math.cos(math.radians(g))
    return math.copysign(abs(s) ** (2 / k), s) * r * wide, -math.copysign(abs(c) ** (2 / k), c) * r * long


def around(y, r, k=4.0, n=16, at=(0, 0), wide=1.0, long=1.0, part=(0, 360), spin=0.0):
    """A ring at a height, for skin(): r and y may be functions of the direction in degrees."""
    out = []
    whole = part[1] - part[0] == 360
    for i in range(n if whole else n + 1):
        g = part[0] + (part[1] - part[0]) * i / n + spin
        x, z = squircle(g, r(g) if callable(r) else r, k, wide, long)
        out.append((x + at[0], y(g) if callable(y) else y, z + at[1]))
    return out


def tube(p, mat, spine, sizes, n=8, up=(0, 1, 0), k=2.0, lids="az", spin=None, **more):
    """A skin around a bent line: a body, a neck, a tail. sizes: for every place of the line half of the width and half of
    the height there, or one number for both; up: which way the height is measured; k: how square it is (squircle)."""
    spine = [np.array(q, float) for q in spine]
    rings = []
    for i, at in enumerate(spine):
        way = unit(spine[min(i + 1, len(spine) - 1)] - spine[max(i - 1, 0)])
        top = np.array(up, float)
        top = unit(top - way * (top @ way))
        side = np.cross(top, way)
        a, b = sizes[i] if isinstance(sizes[i], tuple) else (sizes[i], sizes[i])
        ring = []
        for j in range(n):
            x, z = squircle(360 / n * j + (180 / n if spin is None else spin), 1, k)
            ring.append(at + side * x * a - top * z * b)
        rings.append(ring)
    skin(p, mat, rings, True, lids=lids, **more)
    return rings


def solid(p, at, size, turn=None, pair=False, mat=None):
    """What the plates close in: nobody sees it, but it throws their shade. mat: draws it, so that no light falls through
    the pixel stairs between slanted plates."""
    return p.box(mat or "black", at, size, np.eye(3) if turn is None else turn, pair, sides="nsewud" if mat else "", edge=0)


def rope(p, mat, spots, wide=0.6, thick=0.6, face=(0, 1, 0), closed=False, pair=False, light=0, edge=0.5, lap=0.12, ghost=False):
    """A thin rod or an edging from place to place; face: which way its flat side looks; ghost: it throws no shade."""
    from gear3d_kit import along

    spots = [np.array(q, float) for q in spots]
    if closed:
        spots.append(spots[0])
    for i, (a, b) in enumerate(zip(spots, spots[1:])):
        long = float(np.linalg.norm(b - a))
        if long > 0.02:
            p.box(mat, (a + b) / 2, (wide, long + lap, thick), along(b - a, face), pair, light=light, edge=edge, ghost=ghost)


def thick_star(p, at, r, m, mats=("gold", "bloom"), points=5, deep=0.9, light=10, dent=0.42):
    """A star with a ridge in every arm, like cut metal; it looks along -z of m. r: how long its arms are, one number or one
    for every arm; dent: how far from its middle they part."""
    at = np.array(at, float)
    top = at + m @ (0, 0, -deep)
    arms = r if isinstance(r, tuple) else (r,) * points
    long = [arms[i // 2] if i % 2 == 0 else min(arms) * dent for i in range(2 * points)]
    ring = [at + m @ np.array((math.sin(a), math.cos(a), 0)) * q for q, a in zip(long, np.linspace(0, 2 * math.pi, 2 * points, False))]
    for i in range(2 * points):
        a, b = ring[i], ring[(i + 1) % (2 * points)]
        tip, dent = (a, b) if i % 2 == 0 else (b, a)
        corners = [top, tip, dent] if i % 2 == 0 else [tip, top, dent]  # the pixels lie along the ridge
        if np.cross(corners[1] - corners[0], corners[2] - corners[0]) @ (m @ (0, 0, -1)) < 0:
            corners = [corners[1], corners[0], corners[2]]
        plate(p, mats[i % 2], corners, light=light, tone=0.12 if i % 2 else -0.08, span=(0.6, 0.6))
    return top


def evenly(ring, n, turn=0.0):
    """n places at the same distance from each other along a closed ring; turn: how far the first one is moved on, 1 being
    one such distance."""
    ring = np.array([*ring, ring[0]], float)
    far = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(ring, axis=0), axis=1))])
    want = ((np.arange(n) + turn) / n % 1) * far[-1]
    return np.stack([np.interp(want, far, ring[:, i]) for i in range(3)], 1)


def tinted(colour, strength):
    """A paint() for plate() that lays a colour over it; strength(places) says how much of it, from 0 to 1."""
    colour = np.array(rgb(colour), float)

    def paint(picture, spot):
        k = np.clip(strength(spot), 0, 1)[..., None]
        return picture * (1 - k) + colour * k

    return paint


__all__ = ["around", "evenly", "glass", "mix", "plate", "rope", "skin", "solid", "spread", "squircle", "thick_star", "tinted", "tube"]
