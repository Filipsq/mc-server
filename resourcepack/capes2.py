"""Capes 2.0 (kosmetyki): pixel art drawn by code at 40x64, four times Minecraft's own 10x16 cape.

Every cape has a border, a collar with a clasp and its own picture. `draw(name, frame, height)`
returns the picture; with height=80 the same drawing fills one wing of the game's elytra shape
(see backwear.py). Our own drawings.
"""

import math
import random

import numpy as np
from PIL import Image

W, H = 40, 64
FRAMES = 8


def rgb(value):
    value = value.lstrip("#")
    return np.array([int(value[i:i + 2], 16) for i in (0, 2, 4)], dtype=np.float32)


def mix(a, b, t):
    t = np.clip(t, 0, 1)[..., None]
    return a * (1 - t) + b * t


def gradient(stops, t):
    """Colour along a list of (position, hex) stops; t is an array of 0..1."""
    out = np.zeros(t.shape + (3,), dtype=np.float32) + rgb(stops[0][1])
    for (p0, c0), (p1, c1) in zip(stops, stops[1:]):
        out = np.where((t >= p0)[..., None], mix(rgb(c0), rgb(c1), (t - p0) / (p1 - p0)), out)
    return out


def grid():
    y, x = np.mgrid[0:H, 0:W].astype(np.float32)
    return x, y


def folds(x, y, strength=0.1):
    """Cloth lit from the top left: soft vertical folds, darker towards the hem."""
    return 1 + strength * np.cos(x / W * math.pi * 3 + 0.6) - 0.16 * y / H - 0.06 * x / W


def to_image(color, alpha=None):
    out = np.zeros((H, W, 4), dtype=np.uint8)
    out[..., :3] = np.clip(color, 0, 255).astype(np.uint8)
    out[..., 3] = 255 if alpha is None else alpha
    return Image.fromarray(out, "RGBA")


def frame_border(color, x, y, outer, bright, inner, top=5):
    """A three-pixel border around the cape and a collar band across the top."""
    edge = np.minimum(np.minimum(x, W - 1 - x), H - 1 - y)
    for depth, tone in ((0, outer), (1, bright), (2, inner)):
        color[edge == depth] = rgb(tone)
    band = y < top
    color[band] = mix(rgb(bright), rgb(inner), (y / (top - 1)))[band]
    color[(y == top) | (y == 0)] = rgb(outer)
    color[band & ((x == 0) | (x == W - 1))] = rgb(outer)
    return color


def gem(color, cx, cy, r, dark, mid, light):
    """A cut gem: diamond shape, lit from the top left."""
    for yy in range(int(cy - r), int(cy + r) + 1):
        for xx in range(int(cx - r), int(cx + r) + 1):
            if 0 <= xx < W and 0 <= yy < H and abs(xx - cx) + abs(yy - cy) <= r:
                side = (xx - cx) + (yy - cy)
                color[yy, xx] = rgb(light if side < -r * 0.4 else mid if side < r * 0.5 else dark)
    return color


def star_mask(x, y, cx, cy, long_ray, short_ray, width):
    """An eight-pointed star: four long rays along the axes and four short ones between them.
    Returns (inside, lit) where lit marks the half of each ray that faces the light."""
    inside = np.zeros(x.shape, dtype=bool)
    lit = np.zeros(x.shape, dtype=bool)
    for i in range(8):
        a = math.radians(i * 45 - 90)
        length = long_ray if i % 2 == 0 else short_ray
        dx, dy = x - cx, y - cy
        along = dx * math.cos(a) + dy * math.sin(a)
        perp = -dx * math.sin(a) + dy * math.cos(a)
        ray = (along >= 0) & (np.abs(perp) <= width * (1 - along / length) + 0.3)
        lit |= ray & ~inside & ((perp < 0) == (i in (0, 1, 2, 7)))
        inside |= ray
    return inside, lit


def zorza_polarna(frame=0):
    """Northern lights over snowy peaks at night, in a frame of silver and ice."""
    x, y = grid()
    rnd = random.Random(11)
    color = gradient([(0, "#040820"), (0.5, "#0a1a44"), (1, "#143660")], y / H)
    phase = frame / FRAMES * math.pi * 2
    streak = np.array([rnd.uniform(0.55, 1.0) for _ in range(W)], dtype=np.float32)[None, :]
    glow = np.zeros((H, W), dtype=np.float32)
    for base, amp, speed, shift, width in ((11, 4.5, 0.11, 0.0, 4.2), (22, 5.5, 0.09, 2.1, 5.0), (31, 3.5, 0.13, 4.0, 3.6)):
        centre = base + amp * np.sin(y * speed + shift + phase) + 1.5 * np.sin(y * 0.3 + shift - phase)
        glow += np.exp(-((x - centre) / width) ** 2)
    curtain = np.clip((y - 6) / 10, 0, 1) * np.clip((H - 14 - y) / 16, 0, 1)
    glow = np.clip(glow, 0, 1.3) * curtain * streak
    aurora = gradient([(0, "#b05cff"), (0.35, "#3ad8d0"), (0.7, "#4dff9a"), (1, "#1c9c6a")], (y - 6) / (H - 20))
    color = color + aurora * glow[..., None] * 0.95
    for _ in range(26):  # stars, a few of them twinkling
        sx, sy = rnd.randrange(4, W - 4), rnd.randrange(7, H - 28)
        bright = 0.5 + 0.5 * math.sin(phase + sx)
        color[sy, sx] = mix(color[sy, sx], rgb("#f4fbff"), np.array(0.45 + 0.5 * bright))
    for sx, sy in ((8, 11), (30, 9), (19, 24)):
        for dx, dy in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
            color[sy + dy, sx + dx] = rgb("#ffffff" if (dx, dy) == (0, 0) else "#bfe8ff")
    color *= folds(x, y, 0.07)[..., None]
    # Two ridges of mountains with snow on the peaks.
    for ridge, rock, shade, snow, seed in ((H - 17, "#22386a", "#182a54", "#cfe6ff", 3),
                                           (H - 12, "#0e1a3a", "#08102a", "#f2fbff", 5)):
        r2 = random.Random(seed)
        peaks = sorted(r2.sample(range(4, W - 4), 4))
        height = np.full(W, float(ridge + 6))
        for px in peaks:
            top = ridge - r2.uniform(0, 5)
            height = np.minimum(height, top + np.abs(np.arange(W) - px) * r2.uniform(0.9, 1.4))
        line = height[None, :]
        rockmask = y >= line
        nearest = np.array([min(peaks, key=lambda p: abs(p - i)) for i in range(W)])[None, :]
        color[rockmask] = np.where((x > nearest)[..., None], rgb(shade), rgb(rock))[rockmask]
        cap = rockmask & (y < line + 3 - np.abs(x - nearest) * 0.25) & (np.abs(x - nearest) < 4)
        color[cap] = np.where((x > nearest)[..., None], rgb(snow) * 0.78, rgb(snow))[cap]
    lake = y >= H - 5
    color[lake] = mix(rgb("#bfe0f4"), rgb("#7fb4dc"), (y - (H - 5)) / 3)[lake]
    color = frame_border(color, x, y, "#0a1830", "#c8f4f0", "#4aa8b4")
    for cx in (3, W - 4):
        color = gem(color, cx, H - 4, 2, "#0c7a5a", "#2be0a0", "#c8ffe8")
    color = gem(color, W // 2 - 0.5, 2.5, 3, "#0c7a5a", "#2be0a0", "#e0fff2")
    return to_image(color)


def gwiazda_avalonu(frame=0):
    """Royal blue with a great golden star, a golden border and a pointed hem."""
    x, y = grid()
    phase = frame / FRAMES * math.pi * 2
    color = gradient([(0, "#2a4cd0"), (0.55, "#1a2e9a"), (1, "#0c1658")], y / H)
    color *= folds(x, y, 0.13)[..., None]
    lattice = ((x + y) % 8 == 0) & ((x - y) % 8 == 0)
    color[lattice] *= 1.35  # woven dots
    cx, cy = W / 2 - 0.5, round(H * 0.45)
    halo = np.exp(-(((x - cx) ** 2 + (y - cy) ** 2) / 90)) * (0.75 + 0.2 * math.sin(phase))
    color = color + rgb("#7ab4ff") * halo[..., None] * 0.7
    inside, lit = star_mask(x, y, cx, cy, 15, 7.5, 3.2)
    dist = np.sqrt((x - cx) ** 2 + (y - cy) ** 2)
    gold = np.where(lit[..., None], mix(rgb("#fff4b0"), rgb("#f0b82a"), dist / 14),
                    mix(rgb("#d89a1c"), rgb("#8a5606"), dist / 14))
    grown = np.zeros_like(inside)
    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        grown |= np.roll(np.roll(inside, dx, axis=1), dy, axis=0)
    color[grown & ~inside] = rgb("#0a1040")
    color[inside] = gold[inside]
    color = gem(color, cx, cy, 2.6, "#1a70c8", "#5cd0ff", "#ecfbff")
    small = ((8, 13, 2), (31, 15, 2), (7, H - 21, 2), (32, H - 19, 2), (12, 27, 1), (28, 34, 1), (20, H - 14, 1), (26, 11, 1))
    for i, (sx, sy, r) in enumerate(small):
        tone = "#fff4b0" if math.sin(phase + i * 1.7) > -0.3 else "#d89a1c"
        for d in range(-r, r + 1):
            color[sy + d, sx] = rgb(tone)
            color[sy, sx + d] = rgb(tone)
        color[sy, sx] = rgb("#ffffff")
    color = frame_border(color, x, y, "#5a3400", "#ffe066", "#c08a18")
    line = np.minimum(np.minimum(x, W - 1 - x), np.minimum(y - 6, H - 1 - y))
    color[(line == 5) & (y > 10)] = rgb("#f0b82a")  # a thin inner line
    for cx2, cy2 in ((5, 11), (W - 6, 11), (5, H - 12), (W - 6, H - 12)):
        color = gem(color, cx2, cy2, 1.5, "#c08a18", "#ffe066", "#fff6c0")
    color = gem(color, W // 2 - 0.5, 2.5, 3, "#1a50b8", "#4ca8ff", "#e4f6ff")
    # The hem: five golden points.
    point = 8
    depth = 6 * (1 - np.abs((x % point) - (point - 1) / 2) / ((point - 1) / 2))
    keep = y <= H - 7 + depth
    rim = keep & ~(y <= H - 9 + depth)
    color[rim] = np.where(((x % point) < point / 2)[..., None], rgb("#ffe066"), rgb("#c08a18"))[rim]
    return to_image(color, np.where(keep, 255, 0).astype(np.uint8))


CAPES = {"zorza_polarna": zorza_polarna, "gwiazda_avalonu": gwiazda_avalonu}


def draw(name, frame=0, height=64):
    global H
    H = height
    try:
        return CAPES[name](frame)
    finally:
        H = 64
