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


def stars(color, rnd, count, top, bottom, tone="#ffffff", phase=0.0):
    for _ in range(count):
        sx, sy = rnd.randrange(4, W - 4), rnd.randrange(top, bottom)
        color[sy, sx] = mix(color[sy, sx], rgb(tone), np.array(0.5 + 0.45 * math.sin(phase + sx * 1.3)))
    return color


def hem(color, x, y, point, depth_px, light, dark):
    """Cuts the bottom edge into points; returns the colour and the alpha."""
    depth = depth_px * (1 - np.abs((x % point) - (point - 1) / 2) / ((point - 1) / 2))
    keep = y <= H - depth_px - 1 + depth
    rim = keep & ~(y <= H - depth_px - 3 + depth)
    color[rim] = np.where(((x % point) < point / 2)[..., None], rgb(light), rgb(dark))[rim]
    return color, np.where(keep, 255, 0).astype(np.uint8)


def spektrum(frame=0):
    """White light split into a rainbow that runs down the cloth."""
    x, y = grid()
    phase = frame / FRAMES
    color = gradient([(0, "#16122c"), (1, "#080614")], y / H)
    band = (x + 6 * np.sin(y / 9.0 + phase * math.pi * 2)) / W
    rainbow = gradient([(0, "#ff4a5a"), (0.2, "#ff9a3a"), (0.4, "#ffe04a"), (0.6, "#4ae08a"), (0.8, "#4a9aff"),
                        (1, "#b45cff")], np.clip(band, 0, 1))
    spread = np.clip((y - 16) / 14, 0, 1)
    width = 2 + spread * 17
    beam = np.clip(1.2 - np.abs(x - (W / 2 - 0.5)) / width, 0, 1)
    color = color + (rgb("#ffffff") * (1 - spread[..., None]) + rainbow * spread[..., None]) * beam[..., None]
    tri = (y >= 8) & (y <= 20) & (np.abs(x - (W / 2 - 0.5)) <= (y - 8) * 0.75)
    edge = tri & ((np.abs(x - (W / 2 - 0.5)) > (y - 8) * 0.75 - 1.2) | (y >= 19))
    color[tri] = mix(rgb("#2a2850"), rgb("#6a68b0"), ((x - 12) / 16))[tri]
    color[edge] = rgb("#e8f0ff")
    color *= folds(x, y, 0.08)[..., None]
    return to_image(frame_border(color, x, y, "#0a0818", "#f4f4ff", "#8a88c0"))


def nocne_szczyty(frame=0):
    """Dusk over three ridges of mountains, a big moon and pines."""
    x, y = grid()
    rnd = random.Random(21)
    color = gradient([(0, "#140c34"), (0.35, "#3a1c5c"), (0.6, "#a84a6a"), (0.78, "#f09a5a"), (1, "#f8d088")], y / H)
    color = stars(color, rnd, 22, 7, 26, phase=frame / FRAMES * math.pi * 2)
    moon = (x - 28) ** 2 + (y - 15) ** 2
    color[moon <= 30] = rgb("#fff6d8")
    color[(moon <= 30) & ((x - 30) ** 2 + (y - 13) ** 2 <= 22)] = rgb("#ffe9a8")
    color = color + rgb("#ffe9a8") * (np.exp(-moon / 120) * 0.35)[..., None]
    for ridge, tone, seed in ((36, "#5a2a5a", 2), (44, "#34183e", 4), (52, "#180c22", 6)):
        r2 = random.Random(seed)
        peaks = sorted(r2.sample(range(3, W - 3), 4))
        height = np.full(W, float(ridge + 8))
        for px in peaks:
            height = np.minimum(height, ridge - r2.uniform(0, 7) + np.abs(np.arange(W) - px) * r2.uniform(0.8, 1.3))
        color[y >= height[None, :]] = rgb(tone)
    for px in (6, 11, 30, 34):   # pines in front
        tree = (np.abs(x - px) <= (y - (H - 16)) * 0.35 % 3 + (y - (H - 16)) * 0.12) & (y >= H - 16)
        color[tree] = rgb("#0c0614")
    color *= folds(x, y, 0.07)[..., None]
    return to_image(frame_border(color, x, y, "#0c0618", "#f0b070", "#7a3a5a"))


def bursztynowy_krysztal(frame=0):
    """Amber crystals growing from the hem on dark, warm cloth."""
    x, y = grid()
    rnd = random.Random(8)
    color = gradient([(0, "#2a1408"), (0.6, "#3c1c08"), (1, "#1c0c04")], y / H)
    color *= folds(x, y, 0.12)[..., None]
    glow = np.exp(-(((x - W / 2) / 16) ** 2 + ((y - H * 0.62) / 18) ** 2))
    color = color + rgb("#ff9a1c") * glow[..., None] * (0.5 + 0.1 * math.sin(frame / FRAMES * math.pi * 2))
    for cx, top, half in ((20, 16, 6.5), (10, 30, 4.5), (30, 27, 5), (15, 40, 3.5), (26, 42, 3.5), (5, 44, 2.5), (34, 43, 2.5)):
        body = (np.abs(x - cx) <= np.minimum(half, (y - top) * 0.8 + 0.5)) & (y >= top) & (y <= H - 5)
        left = body & (x < cx - half * 0.25)
        right = body & (x > cx + half * 0.3)
        color[body] = rgb("#ffb02a")
        color[left] = rgb("#ffe08a")
        color[right] = rgb("#c86a0c")
        color[body & (np.abs(x - cx) > np.minimum(half, (y - top) * 0.8 + 0.5) - 0.9)] = rgb("#7a3a04")
        color[body & (x == int(cx - half * 0.25)) & (y > top + 3)] = rgb("#fff4c8")
    for _ in range(14):
        color[rnd.randrange(8, 44), rnd.randrange(4, W - 4)] = rgb("#ffe08a")
    return to_image(frame_border(color, x, y, "#3a1c04", "#ffd060", "#b8741a"))


def feniks(frame=0):
    """A phoenix of fire rising with its wings spread; the hem burns."""
    x, y = grid()
    rnd = random.Random(5)
    phase = frame / FRAMES * math.pi * 2
    color = gradient([(0, "#141012"), (0.55, "#241416"), (1, "#3a0c08")], y / H)
    color *= folds(x, y, 0.1)[..., None]
    cx = W / 2 - 0.5
    d = np.abs(x - cx)
    wing = (y >= 14 + d * 0.15 - 9 * np.sin(np.clip(d / 15, 0, 1) * math.pi * 0.9)) & (y <= 30 + d * 0.9) & (d <= 16)
    feathers = wing & (((y + d * 1.6).astype(int) % 5) == 0)
    body = (d <= 2.6 - (y - 20) * 0.03) & (y >= 15) & (y <= 44)
    head = (x - cx) ** 2 + (y - 13) ** 2 <= 9
    tail = (y > 40) & (y < H - 8) & (np.abs(d - (y - 40) * 0.35) <= 1.4)
    fire = gradient([(0, "#fff6b0"), (0.3, "#ffc02a"), (0.65, "#ff6a10"), (1, "#c8200a")], np.clip(d / 16 + (y - 14) / 60, 0, 1))
    shape = wing | body | head | tail
    color = color + rgb("#ff7a1c") * (np.exp(-((d / 15) ** 2 + ((y - 26) / 20) ** 2)) * 0.5)[..., None]
    color[shape] = fire[shape]
    color[feathers] = rgb("#c8300a")
    color[(np.abs(x - cx - 1.5) < 0.6) & (y == 12)] = rgb("#2a0404")
    for _ in range(18):
        sx, sy = rnd.randrange(4, W - 4), rnd.randrange(8, H - 14)
        if not shape[sy, sx]:
            color[sy, sx] = rgb("#ffd060" if math.sin(phase + sx) > 0 else "#ff8a2a")
    flame = y >= H - 9 - 4 * np.abs(np.sin(x * 0.9 + phase)) - 2 * np.sin(x * 0.37)
    color[flame] = gradient([(0, "#ffe070"), (0.5, "#ff7a10"), (1, "#c8200a")], (y - (H - 14)) / 14)[flame]
    ragged = y <= H - 1 - np.round(3.5 * np.abs(np.sin(x * 1.37 + 0.6)) + 1.5 * np.abs(np.sin(x * 0.61)))
    return to_image(color, ragged * 255)


def otchlan(frame=0):
    """The Abyss: a violet eye in the dark, cracks of light running from it."""
    x, y = grid()
    rnd = random.Random(13)
    phase = frame / FRAMES * math.pi * 2
    color = gradient([(0, "#0c0818"), (0.5, "#140c26"), (1, "#06040c")], y / H)
    color *= folds(x, y, 0.1)[..., None]
    cx, cy = W / 2 - 0.5, 26
    dist = np.sqrt((x - cx) ** 2 + ((y - cy) * 0.75) ** 2)
    swirl = np.sin(np.arctan2(y - cy, x - cx) * 3 + dist * 0.55 - phase)
    color = color + rgb("#7a3ae0") * (np.clip(swirl, 0, 1) * np.exp(-dist / 9) * 0.9)[..., None]
    eye = (np.abs(y - cy) <= 6 * np.sqrt(np.clip(1 - ((x - cx) / 12) ** 2, 0, 1)))
    color[eye] = rgb("#e8d0ff")
    iris = (x - cx) ** 2 + (y - cy) ** 2 <= 22
    color[eye & iris] = mix(rgb("#c05cff"), rgb("#5a1cb0"), dist / 5)[eye & iris]
    color[eye & (np.abs(x - cx) <= 1) & (np.abs(y - cy) <= 4)] = rgb("#08040c")
    for _ in range(8):
        px, py = rnd.randrange(5, W - 5), rnd.randrange(36, 42)
        while py < H - 4 and 3 < px < W - 4:
            color[py, px] = rgb("#c880ff" if rnd.random() < 0.5 else "#8a4af0")
            px += rnd.choice((-1, 0, 0, 1))
            py += 1
            if rnd.random() < 0.06:
                break
    color = stars(color, rnd, 10, 7, 16, "#c880ff", phase)
    return to_image(frame_border(color, x, y, "#06040c", "#b070ff", "#4a2a8a"))


def lodowy_straznik(frame=0):
    """The Ice Guardian: a great snowflake on glacier blue, icicles for a hem."""
    x, y = grid()
    rnd = random.Random(17)
    color = gradient([(0, "#1a4a8a"), (0.5, "#2a78b8"), (1, "#124070")], y / H)
    color *= folds(x, y, 0.12)[..., None]
    cx, cy = W / 2 - 0.5, 27
    halo = np.exp(-(((x - cx) ** 2 + (y - cy) ** 2) / 110))
    color = color + rgb("#bfe8ff") * halo[..., None] * 0.55
    inside, lit = star_mask(x, y, cx, cy, 14, 10, 1.6)
    color[inside] = np.where(lit[..., None], rgb("#ffffff"), rgb("#a8d8f4"))[inside]
    for i in range(8):   # little branches on the rays
        a = math.radians(i * 45 - 90)
        for along in (6, 9):
            for side in (-1, 1):
                bx = cx + math.cos(a) * along + math.cos(a + side * 1.0) * 2
                by = cy + math.sin(a) * along + math.sin(a + side * 1.0) * 2
                if i % 2 == 0 or along == 6:
                    color[int(round(by)), int(round(bx))] = rgb("#e4f6ff")
    color = gem(color, cx, cy, 2.6, "#1a70c8", "#5cd0ff", "#ffffff")
    color = stars(color, rnd, 16, 7, H - 12, "#ffffff", frame / FRAMES * math.pi * 2)
    color = frame_border(color, x, y, "#0a2444", "#e4f6ff", "#6ab0dc")
    color, alpha = hem(color, x, y, 5, 7, "#ffffff", "#8ac8ec")
    return to_image(color, alpha)


def sakura(frame=0):
    """A cherry branch in bloom on soft pink, petals drifting down."""
    x, y = grid()
    rnd = random.Random(29)
    phase = frame / FRAMES
    color = gradient([(0, "#ffd6e4"), (0.6, "#f8a8c4"), (1, "#d87098")], y / H)
    color *= folds(x, y, 0.08)[..., None]
    sun = (x - 27) ** 2 + (y - 18) ** 2
    color[sun <= 60] = mix(rgb("#fff4f0"), rgb("#ffe0e8"), np.sqrt(sun) / 8)[sun <= 60]
    branch = np.abs(y - (20 + (x - 4) * 0.45 + 3 * np.sin(x / 6.0))) <= 1.1
    twig = (np.abs(y - (34 - (x - 14) * 0.6)) <= 0.8) & (x >= 14) & (x <= 26)
    color[(branch & (x >= 3) & (x <= 36)) | twig] = rgb("#5a2a2a")
    for bx in range(5, 36, 4):
        by = int(20 + (bx - 4) * 0.45 + 3 * math.sin(bx / 6.0)) + rnd.choice((-2, 2))
        for dx, dy in ((0, -1), (1, 0), (0, 1), (-1, 0), (1, -1), (-1, 1)):
            color[by + dy, bx + dx] = rgb("#ffffff" if (dx + dy) % 2 else "#ffc0d8")
        color[by, bx] = rgb("#ffd24a")
    for i in range(12):
        px = rnd.randrange(5, W - 5)
        py = 34 + (rnd.randrange(0, 22) + int(phase * 22)) % 22
        color[py, px] = rgb("#ffffff")
        color[py, px + 1] = rgb("#ffb0cc")
    return to_image(frame_border(color, x, y, "#7a2c4c", "#fff0f6", "#e88ab0"))


def smocza_luska(frame=0):
    """Dragon scales, green to deep teal, each with a lit edge; a golden claw clasp."""
    x, y = grid()
    row = ((y - 6) // 6).astype(int)
    sx = (x + np.where(row % 2 == 0, 0, 4)) % 8 - 3.5
    sy = (y - 6) % 6
    base = gradient([(0, "#3ac878"), (0.5, "#1a8a6a"), (1, "#0c4a50")], y / H)
    scale_dist = np.sqrt(sx ** 2 + (sy - 1.5) ** 2)
    color = base * (0.78 + 0.3 * np.clip(1 - scale_dist / 4.5, 0, 1))[..., None]
    rim = (np.abs(scale_dist - 4.0) < 0.6) & (sy > 1)
    color[rim] = (base * 0.45)[rim]
    shine = (np.abs(sx + 1.5) < 0.6) & (sy == 1)
    color[shine] = rgb("#c8ffd8")
    wave = 0.5 + 0.5 * np.sin((x + y) / 7.0 - frame / FRAMES * math.pi * 2)
    color = color + rgb("#ffe066") * (wave ** 6 * 0.25)[..., None]
    color *= folds(x, y, 0.1)[..., None]
    color = frame_border(color, x, y, "#3a2a04", "#ffe066", "#b88a18")
    color = gem(color, W // 2 - 0.5, 2.5, 3, "#8a1c1c", "#e83a3a", "#ffc0b0")
    color, alpha = hem(color, x, y, 10, 5, "#ffe066", "#b88a18")
    return to_image(color, alpha)


def mchosting(frame=0):
    """MCHOSTING Exclusive: the turquoise of the shop on deep navy, with the mcoin in the middle."""
    x, y = grid()
    rnd = random.Random(41)
    phase = frame / FRAMES * math.pi * 2
    color = gradient([(0, "#0c2238"), (0.5, "#0a1a2e"), (1, "#071321")], y / H)
    lines = ((x + y) % 8 == 0) | ((x - y) % 8 == 0)
    color[lines] = color[lines] + rgb("#17627b") * 0.5
    color *= folds(x, y, 0.1)[..., None]
    cx, cy = W / 2 - 0.5, 27
    dist = np.sqrt((x - cx) ** 2 + (y - cy) ** 2)
    color = color + rgb("#00e5d4") * (np.exp(-(dist / 13) ** 2) * (0.55 + 0.15 * math.sin(phase)))[..., None]
    ring = np.abs(dist - 13) < 0.8
    color[ring] = rgb("#58ffff")
    coin = dist <= 9.5
    color[coin] = mix(rgb("#ffe38a"), rgb("#e89a1e"), (x - cx + y - cy + 12) / 26)[coin]
    color[np.abs(dist - 9) < 0.7] = rgb("#a8641a")
    color[np.abs(dist - 7.2) < 0.5] = rgb("#fff4c0")
    # The letter M on the coin.
    m = (np.abs(y - cy) <= 4) & ((np.abs(x - cx) > 3) & (np.abs(x - cx) <= 4.6)
                                 | (np.abs(np.abs(x - cx) - (4 - (y - cy + 4) * 0.55)) < 0.9) & (y <= cy + 1))
    color[m & coin] = rgb("#7a4a08")
    color = stars(color, rnd, 14, 8, H - 8, "#58ffff", phase)
    for band in (44, 49):
        color[(y == band) & (x > 6) & (x < W - 7)] = rgb("#00e5d4")
    color[(y > 44) & (y < 49) & (x > 6) & (x < W - 7) & ((x // 2) % 2 == 0)] = rgb("#17627b")
    color = frame_border(color, x, y, "#04101c", "#58ffff", "#17627b")
    color = gem(color, W // 2 - 0.5, 2.5, 3, "#b86a12", "#ffcb45", "#fff4c0")
    return to_image(color)


# ---- the capes of the ten premium collections (boards P01-P10) ----

def point_hem(color, x, y, depth, rim=None):
    """One point in the middle of the bottom edge, like a banner; returns the colour and the alpha."""
    cut = H - 1 - depth * np.abs(x - (W - 1) / 2) / ((W - 1) / 2)
    keep = y <= cut
    if rim:
        for i, tone in enumerate(rim):
            color[keep & (y > cut - 1 - i) & (y <= cut - i)] = rgb(tone)
    return color, np.where(keep, 255, 0).astype(np.uint8)


def spark(color, sx, sy, tone="#ffffff", soft="#c8d8ff", big=True):
    """A four-pointed star."""
    color[sy, sx] = rgb(tone)
    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        if 0 <= sy + dy < H and 0 <= sx + dx < W:
            color[sy + dy, sx + dx] = mix(color[sy + dy, sx + dx], rgb(soft), np.array(0.8 if big else 0.4))
    return color


def nietoperz(frame=0):
    """Board P04: a violet bat on black cloth, the hem cut like a bat's wing."""
    x, y = grid()
    phase = frame / FRAMES * math.pi * 2
    color = gradient([(0, "#1c1626"), (0.5, "#120e1a"), (1, "#08060c")], y / H)
    color *= folds(x, y, 0.16)[..., None]
    cx, cy = (W - 1) / 2, 25
    d = np.abs(x - cx)
    # The bat: a small body with ears and two wings with three scallops underneath.
    top = cy - 5 + d * 0.12 - 5.5 * np.sin(np.clip(d / 17, 0, 1) * math.pi * 0.95)
    under = cy + 2.5 - 3.2 * np.abs(np.sin(d / 17 * math.pi * 1.5)) + np.clip(d - 13, 0, 9) * -0.9
    wing = (y >= top) & (y <= under) & (d <= 17) & (d > 1.5)
    body = (d <= 2) & (y >= cy - 5) & (y <= cy + 5.5 - d)
    ears = (np.abs(d - 1.5) <= 0.6) & (y >= cy - 7.5) & (y < cy - 5)
    bat = wing | body | ears
    grown = np.zeros_like(bat)
    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        grown |= np.roll(np.roll(bat, dx, 1), dy, 0)
    glow = np.exp(-(((x - cx) / 19) ** 2 + ((y - cy) / 9) ** 2))
    color = color + rgb("#7a2cff") * (glow * (0.3 + 0.08 * math.sin(phase)))[..., None]
    color[bat] = mix(rgb("#5a24a8"), rgb("#2a1058"), (y - top) / 9)[bat]
    color[grown & ~bat] = rgb("#c070ff")
    color[bat & (np.abs(d - 6) < 0.6) | bat & (np.abs(d - 11.5) < 0.6)] = rgb("#8a44e0")
    for sy in (9, 40, 49):   # the stars above and under the bat
        color = spark(color, int(cx + 0.5), sy, "#f0d8ff", "#b060ff")
        color[sy, int(cx - 0.5)] = rgb("#f0d8ff")
    # A violet band under the collar and along the sides.
    color[(y >= 2) & (y <= 4)] = mix(rgb("#8a44e0"), rgb("#4a1c8a"), (y - 2) / 2)[(y >= 2) & (y <= 4)]
    color[(y < 2) | (y == 5)] = rgb("#0c0814")
    side = ((x <= 1) | (x >= W - 2)) & (y > 5)
    color[side] = rgb("#5a24a8")
    # The hem: five points with round bays between them, edged in violet.
    bay = 7 * np.abs(np.sin((x + 0.5) / W * math.pi * 5)) ** 0.6
    cut = H - 2 - bay + 1.5 * np.abs(x - cx) / cx
    keep = y <= cut
    color[keep & (y > cut - 1.2)] = rgb("#b060ff")
    color[keep & (y > cut - 2.4) & (y <= cut - 1.2)] = rgb("#5a24a8")
    return to_image(color, np.where(keep, 255, 0).astype(np.uint8))


def niebiosa(frame=0):
    """Board P05: a golden sun on white cloth with golden ornaments."""
    x, y = grid()
    phase = frame / FRAMES * math.pi * 2
    color = gradient([(0, "#fffaf0"), (0.6, "#f2e8d8"), (1, "#d8c8b0")], y / H)
    color *= folds(x, y, 0.07)[..., None]
    cx, cy = (W - 1) / 2, 24
    dx, dy = x - cx, y - cy
    dist = np.sqrt(dx ** 2 + dy ** 2)
    angle = np.arctan2(dy, dx)
    color = color + rgb("#ffd870") * (np.exp(-(dist / 15) ** 2) * 0.35)[..., None]
    long_ray = (np.abs(((angle / (math.pi / 4) + 0.5) % 1) - 0.5) < 0.085 * 7 / np.maximum(dist, 1)) & (dist < 17)
    short_ray = (np.abs((((angle + math.pi / 8) / (math.pi / 4) + 0.5) % 1) - 0.5) < 0.06 * 7 / np.maximum(dist, 1)) & (dist < 11)
    rays = long_ray | short_ray
    color[rays] = mix(rgb("#ffd44a"), rgb("#c88a18"), dist / 17)[rays]
    disc = dist <= 6.2
    color[disc] = gradient([(0, "#fff6b8"), (0.5, "#ffd23a"), (1, "#d8941a")], np.clip((dx + dy + 7) / 16, 0, 1))[disc]
    color[(dist > 6.2) & (dist <= 7.1)] = rgb("#b87a14")
    for sx, sy in ((6, 44), (33, 44), (12, 52), (27, 52)):
        color = spark(color, sx, sy, "#fff6c8", "#e8b030", big=math.sin(phase + sx) > -0.3)
    color = gem(color, cx, 48, 2.6, "#c88a18", "#ffd44a", "#fff6c8")
    # Golden collar and border.
    edge = np.minimum(x, W - 1 - x)
    color[(edge == 1) & (y > 6)] = rgb("#e8b030")
    color[(edge == 0) & (y > 6)] = rgb("#fff4dc")
    band = y <= 5
    color[band] = mix(rgb("#fffaf0"), rgb("#e8dcc8"), y / 5)[band]
    color[(y == 3) | (y == 6)] = rgb("#e8b030")
    scal = (y == 4 + ((x + 2) % 6 == 0)) & (x > 2) & (x < W - 3)
    color[scal] = rgb("#c88a18")
    color, alpha = point_hem(color, x, y, 7, ("#c88a18", "#ffd44a", "#fff4dc"))
    return to_image(color, alpha)


def burza(frame=0):
    """Board P07: lightning in a night storm, in a frame of gold with blue crystals. Animated."""
    x, y = grid()
    rnd = random.Random(41)
    flash = (1.0, 0.55, 0.3, 0.2, 0.85, 0.4, 0.25, 0.2)[frame % FRAMES]
    color = gradient([(0, "#0c1c5a"), (0.5, "#0a2a8a"), (1, "#081a4a")], y / H)
    color *= folds(x, y, 0.1)[..., None]
    # Clouds low in the picture.
    for ccx, ccy, r in ((7, 47, 6), (15, 50, 7), (25, 48, 6.5), (33, 51, 6), (20, 54, 8), (8, 54, 6), (32, 56, 6)):
        cloud = (x - ccx) ** 2 + ((y - ccy) * 1.3) ** 2 <= r * r
        color[cloud] = mix(rgb("#2a4ab0"), rgb("#101e58"), (y - ccy + r) / (2 * r))[cloud]
    # The bolt: a zigzag from the top right to the clouds, with two branches.
    main = [(27, 7), (23, 15), (26, 19), (19, 28), (22, 32), (15, 43), (17, 46), (13, 53)]
    branches = [[(23, 15), (17, 19), (14, 25)], [(19, 28), (27, 34), (29, 41)], [(22, 32), (26, 38)],
                [(15, 43), (9, 46)]]
    glow = np.zeros((H, W), dtype=np.float32)
    core = np.zeros((H, W), dtype=bool)

    def stroke(points, width, light):
        nonlocal glow, core
        for (x0, y0), (x1, y1) in zip(points, points[1:]):
            steps = int(max(abs(x1 - x0), abs(y1 - y0)) * 2) + 1
            for i in range(steps + 1):
                px, py = x0 + (x1 - x0) * i / steps, y0 + (y1 - y0) * i / steps
                glow = np.maximum(glow, light * np.exp(-(((x - px) ** 2 + (y - py) ** 2) / (width * 2.4))))
                if width > 1:
                    core |= ((x - px) ** 2 + (y - py) ** 2) <= 0.7
    stroke(main, 2.4, 1.0)
    for i, branch in enumerate(branches):
        stroke(branch, 1.0, 0.75 if (frame + i) % 3 else 0.35)
    color = color + rgb("#3aa0ff") * (glow * (0.5 + 0.7 * flash))[..., None]
    color[glow > 0.62] = mix(rgb("#8ad8ff"), rgb("#ffffff"), np.array(flash))
    color[core] = rgb("#ffffff")
    color = stars(color, rnd, 10, 8, 30, "#bfe0ff", frame / FRAMES * math.pi * 2)
    # The golden frame with a notch at every corner, a crystal at the top and at the bottom point.
    cx = (W - 1) / 2
    cut = H - 1 - 8 * np.abs(x - cx) / cx
    edge = np.minimum(np.minimum(x, W - 1 - x), np.minimum(y, cut - y))
    for depth, tone in ((0, "#7a4a0c"), (1, "#ffd44a"), (2, "#c88a18"), (3, "#3a240a")):
        color[(edge >= depth) & (edge < depth + 1)] = rgb(tone)
    for gy in (4, H - 6):
        color = gem(color, cx, gy, 3.6, "#c88a18", "#ffd44a", "#fff0b0")
        color = gem(color, cx, gy, 2.2, "#0a3ac8", "#3a9cff", "#d8f0ff")
    return to_image(color, np.where(y <= cut, 255, 0).astype(np.uint8))


def galaktyka(frame=0):
    """Board P08: a ringed planet in a violet nebula."""
    x, y = grid()
    rnd = random.Random(53)
    phase = frame / FRAMES * math.pi * 2
    color = gradient([(0, "#1a0c44"), (0.5, "#2a1470"), (1, "#14083a")], y / H)
    # The nebula: a bright arm that winds from the top right down to the left.
    for i in range(46):
        t = i / 45
        ax = 20 + 15 * math.sin(t * 5.2 + 0.4) * (0.4 + t * 0.6)
        ay = 6 + t * 54
        cloud = np.exp(-(((x - ax) / 4.5) ** 2 + ((y - ay) / 3.4) ** 2))
        tone = rgb("#ff70d8") if i % 3 == 0 else rgb("#9a5cff")
        color = color + tone * (cloud * 0.16)[..., None]
    color *= folds(x, y, 0.07)[..., None]
    px, py, r = 19.5, 27, 7.5
    dist = np.sqrt((x - px) ** 2 + (y - py) ** 2)
    ring = np.abs(np.sqrt(((x - px) / 13.5) ** 2 + (((y - py) + (x - px) * 0.32) / 3.6) ** 2) - 1) < 0.13
    behind = ring & ((y - py) + (x - px) * 0.32 < 0)
    color[behind] = rgb("#c8a0ff")
    planet = dist <= r
    bands = np.sin((y - py) * 1.1 + (x - px) * 0.35)
    shade = gradient([(0, "#d8b0ff"), (0.45, "#8a4ce0"), (1, "#3a1a80")], np.clip(((x - px) + (y - py)) / (2 * r) + 0.5, 0, 1))
    color[planet] = (shade * (1 + 0.14 * bands)[..., None])[planet]
    color[(dist > r) & (dist <= r + 0.8)] = rgb("#1a0c44")
    front = ring & ~behind
    color[front] = np.where(((x + y) % 2 == 0)[..., None], rgb("#ffe0a0"), rgb("#e0b8ff"))[front]
    for _ in range(34):
        sx, sy = rnd.randrange(3, W - 3), rnd.randrange(7, H - 4)
        if not planet[sy, sx]:
            color[sy, sx] = mix(color[sy, sx], rgb("#ffffff"), np.array(0.4 + 0.5 * math.sin(phase + sx * 2.1) ** 2))
    for sx, sy in ((7, 12), (32, 44), (30, 14), (9, 50)):
        color = spark(color, sx, sy, "#ffffff", "#e0c8ff", big=math.sin(phase + sy) > -0.2)
    band = y <= 4
    color[band] = mix(rgb("#6a3cc8"), rgb("#2a1470"), y / 4)[band]
    color[(y == 5) | (y == 0)] = rgb("#0e0628")
    wave = y <= H - 1 - np.round(1.5 + 1.5 * np.sin((x + 0.5) / W * math.pi * 6 - math.pi / 2))
    return to_image(color, np.where(wave, 255, 0).astype(np.uint8))


def tecza(frame=0):
    """Board P09: a rainbow through the clouds on a blue sky, with stars."""
    x, y = grid()
    phase = frame / FRAMES * math.pi * 2
    color = gradient([(0, "#2a6ae8"), (0.5, "#3a94f4"), (1, "#5ab8ff")], y / H)
    color *= folds(x, y, 0.06)[..., None]
    # The bow rises from the lower left to the upper right.
    centre_x, centre_y = W + 14, H + 2
    radius = np.sqrt((x - centre_x) ** 2 + ((y - centre_y) * 0.92) ** 2)
    band = (radius - 34) / 21
    bow = (band >= 0) & (band < 1)
    stripes = ["#a04cf0", "#3a6cf8", "#2ac8f0", "#3ad860", "#ffe83a", "#ff9a2a", "#ff3a3a"]
    index = np.clip((band * 7).astype(int), 0, 6)
    palette = np.array([rgb(c) for c in stripes])
    lit = 1 + 0.1 * np.cos(band * 7 * 2 * math.pi)
    color[bow] = (palette[index] * lit[..., None])[bow]

    def cloud(parts):
        nonlocal color
        for ccx, ccy, r in parts:
            inside = (x - ccx) ** 2 + ((y - ccy) * 1.25) ** 2 <= r * r
            color[inside] = mix(rgb("#ffffff"), rgb("#b8d4f8"), (y - ccy + r * 0.5) / (r * 1.3))[inside]
    cloud(((5, 12, 4.5), (10, 10, 4.5), (14, 13, 3.5)))
    cloud(((33, 41, 4.5), (28, 43, 4), (36, 45, 3.5)))
    cloud(((6, 56, 5), (12, 58, 5), (18, 57, 4), (2, 59, 4)))
    for sx, sy in ((24, 9), (9, 27), (31, 30), (22, 50), (33, 58), (16, 40)):
        color = spark(color, sx, sy, "#ffffff", "#fff6b0", big=math.sin(phase + sx) > -0.3)
    top = y <= 4
    color[top] = mix(rgb("#ff7ad0"), rgb("#7a5cf0"), x / W)[top]
    color[(y == 5) | (y == 0)] = rgb("#1a3a9a")
    wave = y <= H - 1 - np.round(1 + 1.2 * np.sin((x + 0.5) / W * math.pi * 8 - math.pi / 2))
    return to_image(color, np.where(wave, 255, 0).astype(np.uint8))


def drzewo_zycia(frame=0):
    """Board P10: the golden Tree of Life on deep green, framed in gold with emeralds."""
    x, y = grid()
    rnd = random.Random(67)
    phase = frame / FRAMES * math.pi * 2
    color = gradient([(0, "#0e4a2a"), (0.5, "#0a3a22"), (1, "#062a18")], y / H)
    color *= folds(x, y, 0.1)[..., None]
    cx = (W - 1) / 2
    gold = np.zeros((H, W), dtype=bool)

    def limb(points, width):
        nonlocal gold
        for (x0, y0), (x1, y1) in zip(points, points[1:]):
            steps = int(max(abs(x1 - x0), abs(y1 - y0)) * 2) + 1
            for i in range(steps + 1):
                px, py = x0 + (x1 - x0) * i / steps, y0 + (y1 - y0) * i / steps
                gold |= ((x - px) ** 2 + (y - py) ** 2) <= width * width
    limb([(cx, 46), (cx, 26)], 1.5)
    for side in (-1, 1):
        limb([(cx, 34), (cx + side * 5, 27), (cx + side * 9, 20)], 0.9)
        limb([(cx, 29), (cx + side * 4, 21), (cx + side * 5, 14)], 0.8)
        limb([(cx + side * 5, 27), (cx + side * 11, 26)], 0.7)
        limb([(cx, 26), (cx + side * 1.5, 16)], 0.8)
        limb([(cx, 45), (cx + side * 4, 50), (cx + side * 10, 51), (cx + side * 13, 55)], 0.9)   # the roots
        limb([(cx + side * 1, 47), (cx + side * 3, 54), (cx + side * 7, 58)], 0.8)
        limb([(cx + side * 4, 50), (cx + side * 6, 55)], 0.6)
    crown = np.zeros((H, W), dtype=bool)
    for _ in range(46):
        lx, ly = rnd.uniform(5, W - 6), rnd.uniform(9, 30)
        if ((lx - cx) / 15) ** 2 + ((ly - 20) / 11) ** 2 <= 1:
            crown |= (np.abs(x - lx) + np.abs(y - ly)) <= 1.6
    leaf = gradient([(0, "#a8f070"), (0.5, "#4cc84a"), (1, "#1e8a34")], np.clip(((x * 7 + y * 13) % 11) / 10, 0, 1))
    color[crown] = leaf[crown]
    color[gold] = mix(rgb("#ffe27a"), rgb("#b87a14"), np.clip(((x - cx) + (y - 30) * 0.4 + 8) / 16, 0, 1))[gold]
    for i in range(7):   # fireflies
        fx, fy = rnd.randrange(5, W - 5), rnd.randrange(32, H - 10)
        if not gold[fy, fx]:
            color[fy, fx] = mix(color[fy, fx], rgb("#f4ff9a"), np.array(0.35 + 0.6 * math.sin(phase + i * 1.7) ** 2))
    cut = H - 1 - 8 * np.abs(x - cx) / cx
    edge = np.minimum(np.minimum(x, W - 1 - x), np.minimum(y, cut - y))
    for depth, tone in ((0, "#7a4a0c"), (1, "#ffd44a"), (2, "#c88a18"), (3, "#06200f")):
        color[(edge >= depth) & (edge < depth + 1)] = rgb(tone)
    for gy in (4, H - 6):
        color = gem(color, cx, gy, 3.6, "#c88a18", "#ffd44a", "#fff0b0")
        color = gem(color, cx, gy, 2.2, "#0a7a3a", "#2ae07a", "#d0ffe0")
    return to_image(color, np.where(y <= cut, 255, 0).astype(np.uint8))


CAPES = {"zorza_polarna": zorza_polarna, "gwiazda_avalonu": gwiazda_avalonu, "spektrum": spektrum,
         "nocne_szczyty": nocne_szczyty, "bursztynowy_krysztal": bursztynowy_krysztal, "feniks": feniks,
         "otchlan": otchlan, "lodowy_straznik": lodowy_straznik, "sakura": sakura, "smocza_luska": smocza_luska,
         "mchosting": mchosting, "nietoperz": nietoperz, "niebiosa": niebiosa, "burza": burza,
         "galaktyka": galaktyka, "tecza": tecza, "drzewo_zycia": drzewo_zycia}

# These move: their texture is a strip of FRAMES pictures (the outline is the same in every one).
ANIMATED = ("feniks", "zorza_polarna", "burza")

# Item model of every 40x64 cape (the lower-case name of its Cosmetic) and its drawing.
MODELS = {
    "peleryna_zorzy_polarnej": "zorza_polarna", "peleryna_gwiazdy_avalonu": "gwiazda_avalonu",
    "peleryna_spektrum": "spektrum", "peleryna_nocnych_szczytow": "nocne_szczyty",
    "peleryna_bursztynowa": "bursztynowy_krysztal", "peleryna_feniksa": "feniks", "peleryna_otchlani": "otchlan",
    "peleryna_lodowego_straznika": "lodowy_straznik", "peleryna_sakury": "sakura",
    "peleryna_smoczej_luski": "smocza_luska", "peleryna_mchosting": "mchosting",
    "peleryna_nocnego_nietoperza": "nietoperz", "peleryna_niebios": "niebiosa", "peleryna_burzy": "burza",
    "peleryna_galaktyki": "galaktyka", "peleryna_teczy": "tecza", "peleryna_drzewa_zycia": "drzewo_zycia",
}


def draw(name, frame=0, height=64):
    global H
    H = height
    try:
        return CAPES[name](frame)
    finally:
        H = 64
